import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import javax.swing.JOptionPane;

public class DBUtil {

    // --- Database Configuration (Change these to your MySQL setup) ---
    private static final String DB_URL = "jdbc:mysql://localhost:3306/lms_db?allowMultiQueries=true&autoReconnect=true&useSSL=false";
    private static final String USER = "root";
    private static final String PASS = "your_mysql_password"; 
    private static final String DRIVER = "com.mysql.cj.jdbc.Driver";
    private static final String DB_NAME = "lms_db";

    /**
     * Static block to initialize the database: create the database if it doesn't exist,
     * create all necessary tables, and insert sample data. This runs ONCE when the class is loaded.
     */
    static {
        try {
            // 1. Load the JDBC Driver
            Class.forName(DRIVER);

            // 2. Try to connect to MySQL without specifying a database to create it if necessary
            try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/", USER, PASS);
                 Statement stmt = conn.createStatement()) {

                // Create the database if it doesn't exist
                String createDB = "CREATE DATABASE IF NOT EXISTS " + DB_NAME;
                stmt.executeUpdate(createDB);

                // Now connect to the specific database for table creation and data insertion
                initializeTablesAndData();
                System.out.println("Database initialization complete: Tables created and sample data inserted.");

            } catch (SQLException e) {
                // If this fails, it often means the connection URL or credentials are wrong
                JOptionPane.showMessageDialog(null, 
                    "FATAL DB INIT ERROR: Could not connect to MySQL Server. Check config and status.", 
                    "Database Error", JOptionPane.ERROR_MESSAGE);
                e.printStackTrace();
            }

        } catch (ClassNotFoundException e) {
            JOptionPane.showMessageDialog(null, 
                "JDBC Driver not found. Ensure 'mysql-connector-java.jar' is in the classpath.", 
                "Driver Error", JOptionPane.ERROR_MESSAGE);
            e.printStackTrace();
        }
    }

    /**
     * Creates all tables and inserts sample data into the initialized database.
     */
    private static void initializeTablesAndData() throws SQLException {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            // --- SQL to Create Tables ---
            String createTablesSQL = 
                "CREATE TABLE IF NOT EXISTS students (" +
                "  student_id VARCHAR(10) PRIMARY KEY," +
                "  name VARCHAR(100) NOT NULL," +
                "  email VARCHAR(100) UNIQUE" +
                ");" +
                "CREATE TABLE IF NOT EXISTS courses (" +
                "  course_id VARCHAR(10) PRIMARY KEY," +
                "  course_name VARCHAR(100) NOT NULL," +
                "  credits INT" +
                ");" +
                "CREATE TABLE IF NOT EXISTS enrollments (" +
                "  enrollment_id INT AUTO_INCREMENT PRIMARY KEY," +
                "  student_id VARCHAR(10)," +
                "  course_id VARCHAR(10)," +
                "  grade VARCHAR(2)," +
                "  FOREIGN KEY (student_id) REFERENCES students(student_id)," +
                "  FOREIGN KEY (course_id) REFERENCES courses(course_id)," +
                "  UNIQUE KEY unique_enrollment (student_id, course_id)" +
                ");";
            
            // Execute the table creation. Note: Use a separate statement for multi-query execution if needed,
            // or simply execute them one by one if the driver doesn't support multi-query without specific flags.
            // For simplicity and compatibility, we'll ensure IF NOT EXISTS is used and rely on autoReconnect.
            
            String[] queries = createTablesSQL.split(";");
            for (String query : queries) {
                 if (!query.trim().isEmpty()) {
                     stmt.execute(query);
                 }
            }
            
            // --- SQL to Insert Sample Data (Only if tables are empty) ---
            if (!stmt.executeQuery("SELECT 1 FROM students LIMIT 1").next()) {
                String insertStudents = "INSERT INTO students (student_id, name, email) VALUES " +
                    "('S101', 'Alice Johnson', 'alice.j@uni.edu')," +
                    "('S102', 'Bob Williams', 'bob.w@uni.edu')," +
                    "('S103', 'Charlie Brown', 'charlie.b@uni.edu');";
                stmt.executeUpdate(insertStudents);
            }
            
            if (!stmt.executeQuery("SELECT 1 FROM courses LIMIT 1").next()) {
                String insertCourses = "INSERT INTO courses (course_id, course_name, credits) VALUES " +
                    "('CS101', 'Object-Oriented Programming', 4)," +
                    "('MA201', 'Discrete Mathematics', 3)," +
                    "('IS305', 'Database Management Systems', 4);";
                stmt.executeUpdate(insertCourses);
            }

            if (!stmt.executeQuery("SELECT 1 FROM enrollments LIMIT 1").next()) {
                String insertEnrollments = "INSERT INTO enrollments (student_id, course_id, grade) VALUES " +
                    "('S101', 'CS101', 'A')," +
                    "('S102', 'CS101', 'B+')," +
                    "('S101', 'MA201', 'A+')," +
                    "('S103', 'IS305', 'A-');";
                stmt.executeUpdate(insertEnrollments);
            }

        }
    }

    /**
     * Establishes and returns a database connection to the configured LMS database.
     */
    public static Connection getConnection() throws SQLException {
        // No need to load driver here, done in static block.
        return DriverManager.getConnection(DB_URL, USER, PASS);
    }
    
    // --- Core CRUD Operations ---

    /**
     * Adds a new student record to the 'students' table.
     */
    public static void addStudent(String id, String name, String email) throws SQLException {
        String SQL_INSERT = "INSERT INTO students (student_id, name, email) VALUES (?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(SQL_INSERT)) {
            
            stmt.setString(1, id);
            stmt.setString(2, name);
            stmt.setString(3, email);
            
            stmt.executeUpdate();
            
        } 
    }

    /**
     * Updates an existing student record.
     */
    public static void updateStudent(String id, String name, String email) throws SQLException {
        String SQL_UPDATE = "UPDATE students SET name = ?, email = ? WHERE student_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(SQL_UPDATE)) {
            
            stmt.setString(1, name);
            stmt.setString(2, email);
            stmt.setString(3, id);
            
            stmt.executeUpdate();
        }
    }

    /**
     * Deletes a student record.
     */
    public static void deleteStudent(String id) throws SQLException {
        String SQL_DELETE = "DELETE FROM students WHERE student_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(SQL_DELETE)) {
            
            stmt.setString(1, id);
            stmt.executeUpdate();
        }
    }
    
    /**
     * Fetches all courses for populating a combo box (for enrollment).
     */
    public static ResultSet getAllCourses() throws SQLException {
        String SQL_SELECT = "SELECT course_id, course_name FROM courses ORDER BY course_id";
        Connection conn = getConnection();
        // NOTE: The caller (frontend) is responsible for closing the connection and statement/result set
        PreparedStatement stmt = conn.prepareStatement(SQL_SELECT);
        return stmt.executeQuery();
    }
}