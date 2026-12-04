package aams.dao;

import java.sql.*;

public class EnrolmentDAO {
    public int getCourseIdByEnrolment(Connection con, int enrolmentId) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT course_id FROM Enrolment WHERE enrolment_id = ?")) {
            p.setInt(1, enrolmentId);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) return rs.getInt(1);
                throw new SQLException("Enrolment not found.");
            }
        }
    }
    
    public Double getGrade(Connection con, int enrolmentId) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("SELECT grade FROM Enrolment WHERE enrolment_id = ?")) {
            p.setInt(1, enrolmentId);
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next()) {
                    double d = rs.getDouble(1);
                    return rs.wasNull() ? null : d;
                }
                return null;
            }
        }
    }

    public void updateGrade(Connection con, int enrolmentId, double grade, String status) throws SQLException {
        try (PreparedStatement p = con.prepareStatement("UPDATE Enrolment SET grade = ?, status = ? WHERE enrolment_id = ?")) {
            p.setDouble(1, grade);
            p.setString(2, status);
            p.setInt(3, enrolmentId);
            p.executeUpdate();
        }
    }
}
