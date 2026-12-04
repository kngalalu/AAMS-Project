package aams.dao;

import aams.config.DatabaseConfig;
import aams.model.UserSession;
import java.sql.*;
import java.util.*;

public class ReportDAO {
    public List<Object[]> courses() throws SQLException {
        return query("SELECT c.course_id, c.course_code, c.course_name, c.credits, COALESCE(CONCAT(l.first_name,' ',l.last_name),'Unassigned') FROM Course c LEFT JOIN Lecturer l ON l.staff_id=c.staff_id ORDER BY c.course_code");
    }
    
    public List<Object[]> semesters() throws SQLException {
        return query("SELECT semester_id, year, term, status FROM Semester ORDER BY year DESC, semester_id DESC");
    }

    public List<Object[]> activeSemesters() throws SQLException {
        return query("SELECT semester_id, CONCAT(year, ' - ', term) FROM Semester WHERE status='ACTIVE' ORDER BY year DESC");
    }
    
    public List<Object[]> lecturers() throws SQLException {
        return query("SELECT l.staff_id, l.staff_number, CONCAT(l.first_name,' ',l.last_name), l.department, u.user_id FROM Lecturer l JOIN `User` u ON u.user_id=l.user_id ORDER BY l.last_name");
    }
    
    public Map<Integer, String> getLecturerMap() throws SQLException {
        Map<Integer, String> map = new LinkedHashMap<>();
        try (Connection c = DatabaseConfig.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT staff_id, CONCAT(first_name, ' ', last_name) FROM Lecturer ORDER BY last_name");
             ResultSet r = p.executeQuery()) {
            while (r.next()) {
                map.put(r.getInt(1), r.getString(2));
            }
        }
        return map;
    }
    
    public List<Object[]> students() throws SQLException {
        return query("SELECT s.student_id, s.student_number, s.first_name, s.last_name, s.email, u.user_id FROM Student s JOIN `User` u ON u.user_id=s.user_id ORDER BY s.last_name");
    }
    
    public List<Object[]> report(UserSession s) throws SQLException {
        if ("STUDENT".equals(s.roleName())) {
            return queryWithId("SELECT e.enrolment_id, c.course_code, c.course_name, se.year, se.term, e.status, e.grade FROM Enrolment e JOIN Course c ON c.course_id=e.course_id JOIN Semester se ON se.semester_id=e.semester_id WHERE e.student_id=? ORDER BY se.year DESC", s.studentId());
        } else if ("LECTURER".equals(s.roleName())) {
            return queryWithId("SELECT e.enrolment_id, st.student_number, st.first_name, st.last_name, c.course_code, se.year, se.term, e.status, e.grade FROM Enrolment e JOIN Student st ON st.student_id=e.student_id JOIN Course c ON c.course_id=e.course_id JOIN Semester se ON se.semester_id=e.semester_id WHERE c.staff_id=? ORDER BY se.year DESC", s.staffId());
        }
        return query("SELECT e.enrolment_id, st.student_number, st.first_name, st.last_name, c.course_code, se.year, se.term, e.status, e.grade FROM Enrolment e JOIN Student st ON st.student_id=e.student_id JOIN Course c ON c.course_id=e.course_id JOIN Semester se ON se.semester_id=e.semester_id ORDER BY se.year DESC");
    }

    private List<Object[]> query(String sql) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = DatabaseConfig.getConnection(); Statement s = c.createStatement(); ResultSet r = s.executeQuery(sql)) {
            int n = r.getMetaData().getColumnCount();
            while (r.next()) {
                Object[] row = new Object[n];
                for (int i = 0; i < n; i++) row[i] = r.getObject(i + 1);
                rows.add(row);
            }
        }
        return rows;
    }

    private List<Object[]> queryWithId(String sql, Integer id) throws SQLException {
        List<Object[]> rows = new ArrayList<>();
        try (Connection c = DatabaseConfig.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet r = p.executeQuery()) {
                int n = r.getMetaData().getColumnCount();
                while (r.next()) {
                    Object[] row = new Object[n];
                    for (int i = 0; i < n; i++) row[i] = r.getObject(i + 1);
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
