package aams.service;

import aams.config.DatabaseConfig;
import aams.dao.AuditDAO;
import aams.dao.UserDAO;
import aams.model.UserSession;
import org.mindrot.jbcrypt.BCrypt;
import java.sql.*;

public class AuthService {
    private final UserDAO userDAO = new UserDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    public boolean hasAdministrator() throws SQLException {
        try (Connection con = DatabaseConfig.getConnection();
             PreparedStatement p = con.prepareStatement("SELECT COUNT(*) FROM Administrator");
             ResultSet rs = p.executeQuery()) {
            rs.next();
            return rs.getInt(1) > 0;
        }
    }

    public UserSession login(String username, char[] password) throws SQLException {
        String sql = "SELECT u.user_id, u.username, u.password_hash, r.role_name, s.student_id, l.staff_id " +
                     "FROM `User` u JOIN Role r ON r.role_id=u.role_id " +
                     "LEFT JOIN Student s ON s.user_id=u.user_id " +
                     "LEFT JOIN Lecturer l ON l.user_id=u.user_id " +
                     "WHERE u.username = ? OR s.student_number = ? OR l.staff_number = ?";
                     
        try (Connection con = DatabaseConfig.getConnection(); PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, username);
            p.setString(2, username);
            p.setString(3, username);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) {
                    String hashedPwd = rs.getString("password_hash");
                    if (BCrypt.checkpw(new String(password), hashedPwd)) {
                        UserSession session = new UserSession(rs.getInt("user_id"), username, rs.getString("role_name"), (Integer) rs.getObject("student_id"), (Integer) rs.getObject("staff_id"));
                        auditLogin(con, session.userId(), true);
                        return session;
                    }
                }
            }
        }
        auditLogin(null, null, false); 
        return null; 
    }

    public void createFirstAdmin(String username, char[] password, String first, String last, String email) throws SQLException {
        try (Connection con = DatabaseConfig.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement p = con.prepareStatement("SELECT COUNT(*) FROM Administrator FOR UPDATE"); ResultSet rs = p.executeQuery()) {
                    rs.next();
                    if (rs.getInt(1) > 0) throw new SQLException("An administrator already exists.");
                }
                int roleId = getRoleId(con, "ADMINISTRATOR");
                int userId = userDAO.insertUser(con, username, BCrypt.hashpw(new String(password), BCrypt.gensalt(12)), roleId);
                try (PreparedStatement p = con.prepareStatement("INSERT INTO Administrator(user_id) VALUES(?)")) {
                    p.setInt(1, userId);
                    p.executeUpdate();
                }
                auditDAO.recordEvent(con, userId, "FIRST_ADMIN_CREATED", "Administrator", null, null, username, true);
                con.commit();
            } catch (Exception ex) { con.rollback(); throw new SQLException(ex.getMessage(), ex); }
        }
    }

    public void changePassword(UserSession session, String oldPass, String newPass) throws SQLException {
        try (Connection con = DatabaseConfig.getConnection()) {
            String storedHash = null;
            try (PreparedStatement p = con.prepareStatement("SELECT password_hash FROM `User` WHERE user_id=?")) {
                p.setInt(1, session.userId());
                try (ResultSet rs = p.executeQuery()) { if (rs.next()) storedHash = rs.getString(1); }
            }
            if (storedHash == null || !BCrypt.checkpw(oldPass, storedHash)) throw new SQLException("Incorrect current password.");
            if (newPass.length() < 10) throw new SQLException("New password must be at least 10 characters.");
            
            try (PreparedStatement p = con.prepareStatement("UPDATE `User` SET password_hash=? WHERE user_id=?")) {
                p.setString(1, BCrypt.hashpw(newPass, BCrypt.gensalt(12)));
                p.setInt(2, session.userId());
                p.executeUpdate();
            }
        }
    }

    private int getRoleId(Connection con, String roleName) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT role_id FROM Role WHERE role_name=?")) {
            p.setString(1, roleName);
            try (ResultSet rs = p.executeQuery()) { if (rs.next()) return rs.getInt(1); throw new SQLException("Role not found"); }
        }
    }
    
    private void auditLogin(Connection con, Integer userId, boolean success) throws SQLException {
        if (con == null) { try (Connection newCon = DatabaseConfig.getConnection()) { auditLogin(newCon, userId, success); } return; }
        try (PreparedStatement p = con.prepareStatement("INSERT INTO AuditLog(user_id, action, success) VALUES(?,?,?)")) {
            if (userId != null) p.setInt(1, userId); else p.setNull(1, Types.INTEGER);
            p.setString(2, success ? "LOGIN_SUCCESS" : "LOGIN_FAILED");
            p.setBoolean(3, success); p.executeUpdate();
        }
    }
}
