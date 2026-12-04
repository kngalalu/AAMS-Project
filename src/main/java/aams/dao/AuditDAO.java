package aams.dao;

import java.sql.*;

public class AuditDAO {
    public void recordEvent(Connection con, int userId, String action, String tableName, Long recordId, String oldVal, String newVal, boolean success) throws SQLException {
        String sql = "INSERT INTO AuditLog(user_id, action, table_name, record_id, old_value, new_value, success) VALUES(?,?,?,?,?,?,?)";
        try (PreparedStatement p = con.prepareStatement(sql)) {
            p.setInt(1, userId);
            p.setString(2, action);
            p.setString(3, tableName);
            if (recordId != null) p.setLong(4, recordId); else p.setNull(4, Types.BIGINT);
            p.setString(5, oldVal);
            p.setString(6, newVal);
            p.setBoolean(7, success);
            p.executeUpdate();
        }
    }
}