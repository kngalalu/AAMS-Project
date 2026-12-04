package aams.service;

import aams.config.DatabaseConfig;
import aams.dao.*;
import aams.model.*;
import java.sql.*;

public class GradingService {
    private final EnrolmentDAO enrolmentDAO = new EnrolmentDAO();
    private final CourseDAO courseDAO = new CourseDAO();
    private final AuditDAO auditDAO = new AuditDAO();

    public boolean recordGrade(int enrolmentId, double grade, UserSession session) throws SQLException {
        if (!"LECTURER".equals(session.roleName())) {
            throw new SecurityException("Access denied: Only Lecturers may record marks.");
        }
        if (grade < 0.0 || grade > 100.0) {
            throw new IllegalArgumentException("Invalid grade value. Mark must be between 0.0 and 100.0.");
        }
        
        try (Connection con = DatabaseConfig.getConnection()) {
            con.setAutoCommit(false);
            try {
                int courseId = enrolmentDAO.getCourseIdByEnrolment(con, enrolmentId);
                int assignedStaffId = courseDAO.getAssignedStaffId(con, courseId);
                int currentStaffId = session.staffId();
                
                if (assignedStaffId != currentStaffId) {
                    auditDAO.recordEvent(con, session.userId(), "UNAUTHORIZED_GRADE_ATTEMPT", "Enrolment", (long)enrolmentId, null, String.valueOf(grade), false);
                    con.commit();
                    throw new SecurityException("Lecturer is not assigned to this course.");
                }
                
                Double oldGrade = enrolmentDAO.getGrade(con, enrolmentId);
                enrolmentDAO.updateGrade(con, enrolmentId, grade, "COMPLETED");
                auditDAO.recordEvent(con, session.userId(), "GRADE_UPDATE", "Enrolment", (long)enrolmentId, String.valueOf(oldGrade), String.valueOf(grade), true);
                
                con.commit();
                return true;
            } catch (Exception ex) {
                con.rollback();
                throw ex;
            }
        }
    }
}