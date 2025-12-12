import java.sql.*;
import java.util.Scanner;

class Student {
    int roll;
    String name;
    int age;

    Student(int roll, String name, int age) {
        this.roll = roll;
        this.name = name;
        this.age = age;
    }
}

public class StudentManagement {

    // === change these to match your MySQL setup ===
    private static final String DB_URL = "jdbc:mysql://localhost:3306/student_db?useSSL=false&serverTimezone=UTC";
    private static final String DB_USER = "root";
    private static final String DB_PASS = ""; // XAMPP default often empty

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        // load driver (optional with modern drivers but safe)
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC Driver not found. Add connector jar to classpath.");
            return;
        }

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS)) {

            // ensure table exists (safe even if already created)
            ensureTableExists(conn);

            while (true) {
                System.out.println("\n--- STUDENT MANAGEMENT ---");
                System.out.println("1. Add Student");
                System.out.println("2. View Students");
                System.out.println("3. Search Student");
                System.out.println("4. Delete Student");
                System.out.println("5. Exit");
                System.out.print("Enter choice: ");

                String line = sc.nextLine().trim();
                int ch;
                try {
                    ch = Integer.parseInt(line);
                } catch (NumberFormatException ex) {
                    System.out.println("Please enter a valid number.");
                    continue;
                }

                switch (ch) {
                    case 1:
                        try {
                            System.out.print("Roll No: ");
                            int r = Integer.parseInt(sc.nextLine().trim());
                            System.out.print("Name: ");
                            String n = sc.nextLine().trim();
                            System.out.print("Age: ");
                            int a = Integer.parseInt(sc.nextLine().trim());

                            if (r <= 0 || a <= 0 || n.isEmpty()) {
                                System.out.println("Invalid input. Roll and Age must be positive, Name cannot be empty.");
                                break;
                            }

                            if (addStudent(conn, new Student(r, n, a))) {
                                System.out.println("Student added!");
                            } else {
                                System.out.println("A student with that roll already exists.");
                            }
                        } catch (NumberFormatException ex) {
                            System.out.println("Invalid number input.");
                        }
                        break;

                    case 2:
                        viewStudents(conn);
                        break;

                    case 3:
                        System.out.print("Enter roll to search: ");
                        try {
                            int sr = Integer.parseInt(sc.nextLine().trim());
                            Student s = findStudent(conn, sr);
                            if (s != null) {
                                System.out.println(s.roll + "  " + s.name + "  " + s.age);
                            } else {
                                System.out.println("Not found");
                            }
                        } catch (NumberFormatException ex) {
                            System.out.println("Invalid roll number.");
                        }
                        break;

                    case 4:
                        System.out.print("Enter roll to delete: ");
                        try {
                            int dr = Integer.parseInt(sc.nextLine().trim());
                            if (deleteStudent(conn, dr)) {
                                System.out.println("Deleted.");
                            } else {
                                System.out.println("No student with that roll.");
                            }
                        } catch (NumberFormatException ex) {
                            System.out.println("Invalid roll number.");
                        }
                        break;

                    case 5:
                        System.out.println("Exiting. Bye!");
                        sc.close();
                        return;

                    default:
                        System.out.println("Invalid choice!");
                }
            }

        } catch (SQLException e) {
            System.err.println("Database error:");
            e.printStackTrace();
        }
    }

    private static void ensureTableExists(Connection conn) throws SQLException {
        String ddl = "CREATE TABLE IF NOT EXISTS students ("
                + "roll INT PRIMARY KEY, "
                + "name VARCHAR(100) NOT NULL, "
                + "age INT NOT NULL)";
        try (Statement st = conn.createStatement()) {
            st.execute(ddl);
        }
    }

    private static boolean addStudent(Connection conn, Student s) throws SQLException {
        // first try insert; if duplicate roll -> return false
        String sql = "INSERT INTO students (roll, name, age) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, s.roll);
            ps.setString(2, s.name);
            ps.setInt(3, s.age);
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException ex) {
            // primary key duplicate
            return false;
        }
    }

    private static void viewStudents(Connection conn) throws SQLException {
        String sql = "SELECT roll, name, age FROM students ORDER BY roll";
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            boolean any = false;
            while (rs.next()) {
                any = true;
                System.out.println(rs.getInt("roll") + "  " + rs.getString("name") + "  " + rs.getInt("age"));
            }
            if (!any) System.out.println("No students found.");
        }
    }

    private static Student findStudent(Connection conn, int roll) throws SQLException {
        String sql = "SELECT roll, name, age FROM students WHERE roll = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roll);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return new Student(rs.getInt("roll"), rs.getString("name"), rs.getInt("age"));
            }
        }
        return null;
    }

    private static boolean deleteStudent(Connection conn, int roll) throws SQLException {
        String sql = "DELETE FROM students WHERE roll = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roll);
            int affected = ps.executeUpdate();
            return affected > 0;
        }
    }
}
