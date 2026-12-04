package aams.service;

import aams.config.DatabaseConfig;
import aams.dao.AuditDAO;
import aams.dao.UserDAO;
import aams.model.UserSession;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;


public class ManagementService {
    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    public void createLecturer(UserSession actor, String username, String password, String first, String last, String email, String dept) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection()) {
            con.setAutoCommit(false);
            try {
                int uid = userDAO.insertUser(con, username, BCrypt.hashpw(password, BCrypt.gensalt(12)), 2); 
                
                // Generate Staff Number (e.g., LEC-2026-0001)
                String staffNumber = "LEC-" + java.time.Year.now().getValue() + "-" + String.format("%04d", uid);

                try (PreparedStatement p = con.prepareStatement("INSERT INTO Lecturer(staff_number, first_name,last_name,email,department,user_id) VALUES(?,?,?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    p.setString(1, staffNumber);
                    p.setString(2, first); 
                    p.setString(3, last); 
                    p.setString(4, email); 
                    p.setString(5, dept); 
                    p.setInt(6, uid); 
                    p.executeUpdate();
                }
                auditDAO.recordEvent(con, actor.userId(), "LECTURER_CREATE", "Lecturer", null, null, email, true);
                con.commit();
            } catch (Exception e) { con.rollback(); throw e; }
        }
    }

    public void createCourse(UserSession actor, String code, String name, int credits, Integer staffId) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection()) {
            try (PreparedStatement p = con.prepareStatement("INSERT INTO Course(course_code,course_name,credits,staff_id) VALUES(?,?,?,?)")) {
                p.setString(1, code); p.setString(2, name); p.setInt(3, credits); 
                if (staffId != null) p.setInt(4, staffId); else p.setNull(4, Types.INTEGER);
                p.executeUpdate();
            }
        }
    }

    public void updateCourse(UserSession actor, int courseId, String code, String name, int credits, Integer staffId) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection();
             PreparedStatement p = con.prepareStatement("UPDATE Course SET course_code=?, course_name=?, credits=?, staff_id=? WHERE course_id=?")) {
            p.setString(1, code); p.setString(2, name); p.setInt(3, credits);
            if (staffId != null) p.setInt(4, staffId); else p.setNull(4, Types.INTEGER);
            p.setInt(5, courseId); p.executeUpdate();
        }
    }

    public void createSemester(UserSession actor, int year, String term) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection();
             PreparedStatement p = con.prepareStatement("INSERT INTO Semester(year,term,status) VALUES(?,?,'ACTIVE')")) {
            p.setInt(1, year); p.setString(2, term); p.executeUpdate();
        }
    }

    public void closeSemester(UserSession actor, int id) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection();
             PreparedStatement p = con.prepareStatement("UPDATE Semester SET status='CLOSED' WHERE semester_id=?")) {
            p.setInt(1, id); p.executeUpdate();
        }
    }

    public void registerStudent(UserSession actor, int courseId, int semesterId) throws SQLException {
        if (!"STUDENT".equals(actor.roleName())) throw new SecurityException("Student access required.");
        try (Connection con = DatabaseConfig.getConnection();
             PreparedStatement p = con.prepareStatement("INSERT INTO Enrolment(student_id,course_id,semester_id,status) VALUES(?,?,?,'REGISTERED')")) {
            p.setInt(1, actor.studentId()); p.setInt(2, courseId); p.setInt(3, semesterId); p.executeUpdate();
        }
    }

    public void dropCourse(UserSession actor, int enrolmentId) throws SQLException {
        if (!"STUDENT".equals(actor.roleName())) throw new SecurityException("Student access required.");
        try (Connection con = DatabaseConfig.getConnection();
             PreparedStatement p = con.prepareStatement("DELETE FROM Enrolment WHERE enrolment_id=? AND student_id=? AND grade IS NULL")) {
            p.setInt(1, enrolmentId); p.setInt(2, actor.studentId());
            if (p.executeUpdate() == 0) throw new SQLException("Cannot drop: Course is already graded or does not belong to you.");
        }
    }

    public int rolloverSemester(UserSession actor, int sourceSemesterId, int targetSemesterId) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        if (sourceSemesterId == targetSemesterId) throw new SQLException("Source and target semesters must be different.");
        try (Connection con = DatabaseConfig.getConnection()) {
            con.setAutoCommit(false);
            try {
                String sql = "INSERT IGNORE INTO Enrolment (student_id, course_id, semester_id, status) " +
                             "SELECT student_id, course_id, ?, 'REGISTERED' FROM Enrolment WHERE semester_id = ? AND grade IS NULL AND status = 'REGISTERED'";
                int rolledOverCount;
                try (PreparedStatement p = con.prepareStatement(sql)) {
                    p.setInt(1, targetSemesterId); p.setInt(2, sourceSemesterId); rolledOverCount = p.executeUpdate();
                }
                auditDAO.recordEvent(con, actor.userId(), "SEMESTER_ROLLOVER", "Semester", (long)targetSemesterId, "Source=" + sourceSemesterId, "Rolled over " + rolledOverCount + " enrolments", true);
                con.commit();
                return rolledOverCount;
            } catch (Exception ex) { con.rollback(); throw new SQLException("Rollover failed: " + ex.getMessage(), ex); }
        }
    }

    public void deleteStudent(UserSession actor, int userId) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection(); PreparedStatement p = con.prepareStatement("DELETE FROM `User` WHERE user_id=?")) {
            p.setInt(1, userId); p.executeUpdate();
        }
    }

    public void updateStudent(UserSession actor, int studentId, String first, String last, String email) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
    
        try (Connection con = DatabaseConfig.getConnection()) {
            try (PreparedStatement p = con.prepareStatement("UPDATE Student SET first_name=?, last_name=?, email=? WHERE student_id=?")) {
                p.setString(1, first);
                p.setString(2, last);
                p.setString(3, email);
                p.setInt(4, studentId);
                p.executeUpdate();
            }
        }
    }

    public void deleteCourse(UserSession actor, int courseId) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection(); PreparedStatement p = con.prepareStatement("DELETE FROM Course WHERE course_id=?")) {
            p.setInt(1, courseId); p.executeUpdate();
        } catch (SQLException ex) {
            if (ex.getErrorCode() == 1451) throw new SQLException("Cannot delete course: Students are currently enrolled in it.");
            throw ex;
        }
    }

    public void deleteLecturer(UserSession actor, int userId) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        try (Connection con = DatabaseConfig.getConnection(); PreparedStatement p = con.prepareStatement("DELETE FROM `User` WHERE user_id=?")) {
            p.setInt(1, userId); p.executeUpdate();
        }
    }

        public void updateLecturer(UserSession actor, int staffId, String first, String last, String email, String dept) throws SQLException {
        if (!"ADMINISTRATOR".equals(actor.roleName())) throw new SecurityException("Admin access required.");
        
        try (Connection con = DatabaseConfig.getConnection()) {
            try (PreparedStatement p = con.prepareStatement("UPDATE Lecturer SET first_name=?, last_name=?, email=?, department=? WHERE staff_id=?")) {
                p.setString(1, first);
                p.setString(2, last);
                p.setString(3, email);
                p.setString(4, dept);
                p.setInt(5, staffId);
                p.executeUpdate();
            }
        }
    }
}
