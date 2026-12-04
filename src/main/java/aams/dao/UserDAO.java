package aams.dao;

import java.sql.*;

public class UserDAO {
    public int insertUser(Connection con, String username, String hashedPwd, int roleId) throws SQLException {
        String sql = "INSERT INTO `User`(username, password_hash, role_id) VALUES(?,?,?)";
        try (PreparedStatement p = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, username);
            p.setString(2, hashedPwd);
            p.setInt(3, roleId);
            p.executeUpdate();
            try (ResultSet rs = p.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
    
    public String getHashedPassword(Connection con, String username) throws SQLException {
        String sql = "SELECT password_hash FROM `User` WHERE username = ?";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setString(1, username);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

        public int getUserIdByUsername(Connection con, String username) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT user_id FROM `User` WHERE username = ?")) {
            p.setString(1, username);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
                return -1;
            }
        }
    }
}