package aams.dao;

import java.sql.*;

public class CourseDAO {
    public int getAssignedStaffId(Connection con, int courseId) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT staff_id FROM Course WHERE course_id = ?")) {
            p.setInt(1, courseId);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
                return -1;
            }
        }
    }
}