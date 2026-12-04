package aams.dao;

import java.sql.*;

public class StudentDAO {
    public int insertStudent(Connection con, String firstName, String lastName, String email, int userId) throws SQLException {
        String sql = "INSERT INTO Student(first_name, last_name, email, user_id) VALUES(?,?,?,?)";
        try (PreparedStatement p = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            p.setString(1, firstName);
            p.setString(2, lastName);
            p.setString(3, email);
            p.setInt(4, userId);
            p.executeUpdate();
            try (ResultSet rs = p.getGeneratedKeys()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }
}