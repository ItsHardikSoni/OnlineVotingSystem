import java.sql.*;
import java.util.Scanner;

public class Main {
    static final String DB_URL = "jdbc:mysql://127.0.0.1:3306/voting_system";
    static final String USER = "root";
    static final String PASS = "root";

    static Connection conn;
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        try {
            // Load MySQL JDBC Driver
            Class.forName("com.mysql.cj.jdbc.Driver");

            conn = DriverManager.getConnection(DB_URL, USER, PASS);

            while (true) {
                System.out.println("\n=== Online Voting System ===");
                System.out.println("1. Voter Registration");
                System.out.println("2. Voter Login & Vote");
                System.out.println("3. View Profile");
                System.out.println("4. Admin Login");
                System.out.println("5. Exit");
                System.out.print("Choose an option: ");
                int choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1 -> registerVoter();
                    case 2 -> loginAndVote();
                    case 3 -> viewProfile();
                    case 4 -> adminLogin();
                    case 5 -> {
                        conn.close();
                        System.exit(0);
                    }
                    default -> System.out.println("Invalid option.");
                }
            }

        } catch (SQLException | ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    static void registerVoter() throws SQLException {
        try {
            System.out.print("Enter your name: ");
            String name = sc.nextLine();

            System.out.println("Enter your Voter ID: ");
            String voterID = sc.nextLine();
            if (!voterID.matches("^[A-Z]{3}[0-9]{7}$")) {
                System.err.println("Invalid Voter ID! It must contain 3 uppercase letters followed by 7 digits (e.g., ABC1234567)");
                return;
            }

            System.out.println("Enter your State: ");
            String state = sc.nextLine();

            System.out.println("Enter your Aadhaar ID: ");
            String aadhaar = sc.nextLine();
            if (!aadhaar.matches("^\\d{12}$")) {
                System.err.println("Invalid Aadhaar! It must be 12 digits. Please try again.");
                return;
            }

            System.out.println("Enter your Phone Number: ");
            String number = sc.nextLine();
            if (!number.matches("^\\d{10}$")) {
                System.err.println("Invalid Phone Number! It must be 10 digits. Please try again.");
                return;
            }

            System.out.print("Enter email: ");
            String email = sc.nextLine();
            if (!email.matches("^[A-Za-z0-9._%+-]+@gmail\\.com$")) {
                System.err.println("Invalid email format! Example: user@example.com");
                return;
            }

            System.out.print("Enter password: ");
            String password = sc.nextLine();
            if (!password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!]).{8,}$")) {
                System.err.println("Invalid password! It must include:");
                System.err.println("- At least 8 characters");
                System.err.println("- One uppercase letter");
                System.err.println("- One lowercase letter");
                System.err.println("- One digit");
                System.err.println("- One special character (@#$%^&+=!)");
                return;
            }

            String sql = "INSERT INTO voters (name, email, number, state, aadhaar, password, voter_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, name);
            pstmt.setString(2, email);
            pstmt.setString(3, number);
            pstmt.setString(4, state);
            pstmt.setString(5, aadhaar);
            pstmt.setString(6, password);
            pstmt.setString(7, voterID);
            pstmt.executeUpdate();

            System.out.println("Registration successful!");

        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Email already registered.");
        }
    }

    static void loginAndVote() throws SQLException {
        System.out.print("Enter email: ");
        String email = sc.nextLine();
        System.out.print("Enter password: ");
        String password = sc.nextLine();

        String sql = "SELECT * FROM voters WHERE email = ? AND password = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, email);
        pstmt.setString(2, password);
        ResultSet rs = pstmt.executeQuery();

        if (rs.next()) {
            int voterId = rs.getInt("id");
            boolean hasVoted = rs.getBoolean("has_voted");

            if (hasVoted) {
                System.out.println("You have already voted.");
                return;
            }

            vote(voterId);
        } else {
            System.err.println("Invalid credentials.");
        }
    }

    static void vote(int voterId) throws SQLException {
        System.out.println("\n--- Candidates ---");

        Statement stmt = conn.createStatement();
        ResultSet rs = stmt.executeQuery("SELECT * FROM candidates");

        while (rs.next()) {
            System.out.println(rs.getInt("id") + ". " + rs.getString("name") + " (" + rs.getString("party") + ")");
        }

        System.out.print("Enter candidate ID to vote: ");
        int candidateId = sc.nextInt();

        // Cast vote
        String insertVote = "INSERT INTO votes (voter_id, candidate_id) VALUES (?, ?)";
        PreparedStatement voteStmt = conn.prepareStatement(insertVote);
        voteStmt.setInt(1, voterId);
        voteStmt.setInt(2, candidateId);
        voteStmt.executeUpdate();

        // Update has_voted
        PreparedStatement updateStmt = conn.prepareStatement("UPDATE voters SET has_voted = TRUE WHERE id = ?");
        updateStmt.setInt(1, voterId);
        updateStmt.executeUpdate();

        System.out.println("Vote cast successfully!");
    }

    private static void viewProfile() throws SQLException {
        try {
            System.out.println("Enter your E-mail: ");
            String email = sc.nextLine();

            System.out.println("Enter your Password: ");
            String password = sc.nextLine();

            String sql = "SELECT * FROM voters WHERE email = ? AND password = ?";
            PreparedStatement pstmt = conn.prepareStatement(sql);
            pstmt.setString(1, email);
            pstmt.setString(2, password);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                System.out.println("\n--- Profile ---");
                System.out.println("Name: " + rs.getString("name").toUpperCase() + "\n" + "State: " + rs.getString("state").toUpperCase() + "\n" + "Aadhaar: " + rs.getString("aadhaar") + "\n" + "Phone No.: " + rs.getInt("number") + "\n" + "Voter Id: " + rs.getString("voter_id"));
            }else {
                System.err.println("User does not exist.");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

    }

    static void adminLogin() throws SQLException {
        System.out.print("Admin username: ");
        String username = sc.nextLine();
        System.out.print("Password: ");
        String password = sc.nextLine();

        String sql = "SELECT * FROM admin WHERE username = ? AND password = ?";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, username);
        pstmt.setString(2, password);
        ResultSet rs = pstmt.executeQuery();

        if (rs.next()) {
            adminPanel();
        } else {
            System.err.println("Invalid admin credentials.");
        }
    }

    static void adminPanel() throws SQLException {
        while (true) {
            System.out.println("\n--- Admin Panel ---");
            System.out.println("1. Add Candidate");
            System.out.println("2. View Results");
            System.out.println("3. Logout");
            System.out.print("Choose option: ");
            int choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1 -> {
                    System.out.print("Enter candidate name: ");
                    String name = sc.nextLine();
                    System.out.print("Enter party: ");
                    String party = sc.nextLine();

                    String sql = "INSERT INTO candidates (name, party) VALUES (?, ?)";
                    PreparedStatement pstmt = conn.prepareStatement(sql);
                    pstmt.setString(1, name);
                    pstmt.setString(2, party);
                    pstmt.executeUpdate();

                    System.out.println("Candidate added.");
                }
                case 2 -> {
                    System.out.println("--- Voting Results ---");

                    String resultSql = "SELECT candidates.name, candidates.party, COUNT(votes.id) as vote_count FROM candidates " +
                                       "LEFT JOIN votes ON candidates.id = votes.candidate_id GROUP BY candidates.id";

                    Statement stmt = conn.createStatement();
                    ResultSet rs = stmt.executeQuery(resultSql);

                    while (rs.next()) {
                        System.out.println(rs.getString("name") + " (" + rs.getString("party") + ") - " +
                                           rs.getInt("vote_count") + " votes");
                    }
                }
                case 3 -> {
                    System.out.println("Logging out...");
                    return;
                }
                default -> System.err.println("Invalid option.");
            }
        }
    }
}