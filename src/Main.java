import java.sql.*;
import java.util.Scanner;

public class Main {
    static final String DB_URL = "jdbc:mysql://localhost:3306/voting_system";
    static final String USER = "root";
    static final String PASS = "root";

    static Connection conn;
    static Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        try {
            conn = DriverManager.getConnection(DB_URL, USER, PASS);

            while (true) {
                System.out.println("\n=== Online Voting System ===");
                System.out.println("1. Voter Registration");
                System.out.println("2. Voter Login & Vote");
                System.out.println("3. Admin Login");
                System.out.println("4. Exit");
                System.out.print("Choose an option: ");
                int choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1 -> registerVoter();
                    case 2 -> loginAndVote();
                    case 3 -> adminLogin();
                    case 4 -> {
                        conn.close();
                        System.exit(0);
                    }
                    default -> System.out.println("Invalid option.");
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    static void registerVoter() throws SQLException {
        System.out.print("Enter your name: ");
        String name = sc.nextLine();
        System.out.print("Enter email: ");
        String email = sc.nextLine();
        System.out.print("Enter password: ");
        String password = sc.nextLine();

        String sql = "INSERT INTO voters (name, email, password) VALUES (?, ?, ?)";
        PreparedStatement pstmt = conn.prepareStatement(sql);
        pstmt.setString(1, name);
        pstmt.setString(2, email);
        pstmt.setString(3, password);

        try {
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
            System.out.println("Invalid credentials.");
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
            System.out.println("Invalid admin credentials.");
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

                    String resultSql = "SELECT c.name, c.party, COUNT(v.id) as vote_count FROM candidates c " +
                                       "LEFT JOIN votes v ON c.id = v.candidate_id GROUP BY c.id";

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
                default -> System.out.println("Invalid option.");
            }
        }
    }
}