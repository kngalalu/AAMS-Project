package aams.service;

import aams.config.DatabaseConfig;
import aams.dao.*;
import aams.model.*;
import java.sql.*;
import org.mindrot.jbcrypt.BCrypt;


public class StudentService {
    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    public boolean createStudentProfile(StudentDTO dto, UserSession session) throws SQLException {
        if (!"ADMINISTRATOR".equals(session.roleName())) throw new SecurityException("Administrator role required.");
        
        try (Connection con = DatabaseConfig.getConnection()) {
            con.setAutoCommit(false);
            try {
                int userId = userDAO.insertUser(con, dto.getUsername(), BCrypt.hashpw(dto.getPassword(), BCrypt.gensalt(12)), 1);
                String studentNumber = "STU-" + java.time.Year.now().getValue() + "-" + String.format("%04d", userId);

                String sql = "INSERT INTO Student(student_number, first_name, last_name, email, user_id) VALUES(?,?,?,?,?)";
                try (PreparedStatement p = con.prepareStatement(sql)) {
                    p.setString(1, studentNumber); p.setString(2, dto.getFirstName()); p.setString(3, dto.getLastName());
                    p.setString(4, dto.getEmail()); p.setInt(5, userId); p.executeUpdate();
                }
                auditDAO.recordEvent(con, session.userId(), "STUDENT_CREATE", "Student", (long)userId, null, dto.getEmail(), true);
                con.commit(); 
                return true;
            } catch (Exception ex) { con.rollback(); throw new SQLException("Student creation failed: " + ex.getMessage(), ex); }
        }
    }
}
