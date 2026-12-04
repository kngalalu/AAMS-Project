package aams.dao;

import aams.config.Database;
import aams.model.Session;
import aams.security.PasswordUtil;
import java.sql.*;
import java.math.BigDecimal;
import java.util.*;

public class AamsDao {
    public boolean hasAdministrator() throws SQLException {
        try (Connection c=Database.getConnection(); PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM Administrator");
             ResultSet r=p.executeQuery()) { r.next(); return r.getInt(1)>0; }
    }

    public void createFirstAdmin(String username, char[] password, String first, String last, String email) throws SQLException {
        try (Connection c=Database.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p=c.prepareStatement("SELECT COUNT(*) FROM Administrator FOR UPDATE"); ResultSet r=p.executeQuery()) {
                    r.next(); if(r.getInt(1)>0) throw new SQLException("An administrator already exists.");
                }
                int roleId=roleId(c,"ADMINISTRATOR");
                int uid;
                try(PreparedStatement p=c.prepareStatement("INSERT INTO `User`(username,password_hash,role_id) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                    p.setString(1,username); p.setString(2,PasswordUtil.hash(password)); p.setInt(3,roleId); p.executeUpdate();
                    try(ResultSet k=p.getGeneratedKeys()){k.next();uid=k.getInt(1);}
                }
                try(PreparedStatement p=c.prepareStatement("INSERT INTO Administrator(user_id) VALUES(?)")){p.setInt(1,uid);p.executeUpdate();}
                try(PreparedStatement p=c.prepareStatement("INSERT INTO AuditLog(user_id,action,table_name,success) VALUES(?,'FIRST_ADMIN_CREATED','Administrator',TRUE)")){p.setInt(1,uid);p.executeUpdate();}
                c.commit();
            } catch(Exception ex){c.rollback(); if(ex instanceof SQLException se)throw se; throw new SQLException(ex);}
        }
    }

    public Session login(String username, char[] password) throws SQLException {
        String sql="SELECT u.user_id,u.username,u.password_hash,r.role_name,s.student_id,l.staff_id FROM `User` u JOIN Role r ON r.role_id=u.role_id LEFT JOIN Student s ON s.user_id=u.user_id LEFT JOIN Lecturer l ON l.user_id=u.user_id WHERE u.username=?";
        try(Connection c=Database.getConnection();PreparedStatement p=c.prepareStatement(sql)){
            p.setString(1,username);
            Session session = null;
            Integer attemptedUserId = null;
            try(ResultSet r=p.executeQuery()){
                if(r.next()){
                    attemptedUserId = r.getInt("user_id");
                    if(PasswordUtil.verify(password,r.getString("password_hash"))){
                        int uid=r.getInt("user_id"); String role=r.getString("role_name");
                        Integer sid=(Integer)r.getObject("student_id"), staff=(Integer)r.getObject("staff_id");
                        session = new Session(uid,r.getString("username"),role,sid,staff);
                    }
                }
            }
            auditLogin(c, session == null ? attemptedUserId : session.userId(), session != null);
            return session;
        }
    }
    private void auditLogin(Connection c,Integer uid,boolean ok) throws SQLException {
        try(PreparedStatement p=c.prepareStatement("INSERT INTO AuditLog(user_id,action,success) VALUES(?,?,?)")){
            if(uid==null)p.setNull(1,Types.INTEGER);else p.setInt(1,uid);
            p.setString(2,ok?"LOGIN_SUCCESS":"LOGIN_FAILED");p.setBoolean(3,ok);p.executeUpdate();
        }
    }
    private int roleId(Connection c,String role)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("SELECT role_id FROM Role WHERE role_name=?")){p.setString(1,role);try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Missing role "+role);return r.getInt(1);}}
    }

    public void createStudent(Session actor,String username,char[] password,String first,String last,String email)throws SQLException{
        if(!"ADMINISTRATOR".equals(actor.role()))throw new SQLException("Administrator access required.");
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
            int uid;try(PreparedStatement p=c.prepareStatement("INSERT INTO `User`(username,password_hash,role_id) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                p.setString(1,username);p.setString(2,PasswordUtil.hash(password));p.setInt(3,roleId(c,"STUDENT"));p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){k.next();uid=k.getInt(1);}}
            int sid;try(PreparedStatement p=c.prepareStatement("INSERT INTO Student(first_name,last_name,email,user_id) VALUES(?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                p.setString(1,first);p.setString(2,last);p.setString(3,email);p.setInt(4,uid);p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){k.next();sid=k.getInt(1);}}
            audit(c,actor.userId(),"STUDENT_CREATE","Student",sid,null,email);c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }

    public void createLecturer(Session actor,String username,char[] password,String first,String last,String email,String dept)throws SQLException{
        if(!"ADMINISTRATOR".equals(actor.role()))throw new SQLException("Administrator access required.");
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
            int uid;try(PreparedStatement p=c.prepareStatement("INSERT INTO `User`(username,password_hash,role_id) VALUES(?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                p.setString(1,username);p.setString(2,PasswordUtil.hash(password));p.setInt(3,roleId(c,"LECTURER"));p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){k.next();uid=k.getInt(1);}}
            int id;try(PreparedStatement p=c.prepareStatement("INSERT INTO Lecturer(first_name,last_name,email,department,user_id) VALUES(?,?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
                p.setString(1,first);p.setString(2,last);p.setString(3,email);p.setString(4,dept);p.setInt(5,uid);p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){k.next();id=k.getInt(1);}}
            audit(c,actor.userId(),"LECTURER_CREATE","Lecturer",id,null,email);c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }

    public void createCourse(Session actor,String code,String name,int credits,Integer staffId)throws SQLException{
        requireAdmin(actor);
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try(PreparedStatement p=c.prepareStatement("INSERT INTO Course(course_code,course_name,credits,staff_id) VALUES(?,?,?,?)",Statement.RETURN_GENERATED_KEYS)){
            p.setString(1,code);p.setString(2,name);p.setInt(3,credits);if(staffId==null)p.setNull(4,Types.INTEGER);else p.setInt(4,staffId);p.executeUpdate();
            try(ResultSet k=p.getGeneratedKeys()){k.next();audit(c,actor.userId(),"COURSE_CREATED","Course",k.getInt(1),null,code);}c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }
    public void createSemester(Session actor,int year,String term)throws SQLException{
        requireAdmin(actor);
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try(PreparedStatement p=c.prepareStatement("INSERT INTO Semester(year,term,status) VALUES(?,?,'OPEN')",Statement.RETURN_GENERATED_KEYS)){
            p.setInt(1,year);p.setString(2,term);p.executeUpdate();try(ResultSet k=p.getGeneratedKeys()){k.next();audit(c,actor.userId(),"SEMESTER_CREATED","Semester",k.getInt(1),null,year+" "+term);}c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }

    public List<Object[]> courses()throws SQLException{return query("SELECT c.course_id,c.course_code,c.course_name,c.credits,COALESCE(CONCAT(l.first_name,' ',l.last_name),'Unassigned') lecturer FROM Course c LEFT JOIN Lecturer l ON l.staff_id=c.staff_id ORDER BY c.course_code");}
    public List<Object[]> semesters()throws SQLException{return query("SELECT semester_id,year,term,status FROM Semester ORDER BY year DESC,semester_id DESC");}
    public List<Object[]> lecturers()throws SQLException{return query("SELECT staff_id,CONCAT(first_name,' ',last_name) name,department FROM Lecturer ORDER BY last_name");}
    public List<Object[]> students()throws SQLException{return query("SELECT student_id,first_name,last_name,email FROM Student ORDER BY last_name");}
    public List<Object[]> report(Session s)throws SQLException{
        if("STUDENT".equals(s.role())) return query("SELECT e.enrolment_id,c.course_code,c.course_name,se.year,se.term,e.status,e.grade FROM Enrolment e JOIN Course c ON c.course_id=e.course_id JOIN Semester se ON se.semester_id=e.semester_id WHERE e.student_id="+s.studentId()+" ORDER BY se.year DESC");
        if("LECTURER".equals(s.role())) return query("SELECT e.enrolment_id,st.student_id,st.first_name,st.last_name,c.course_code,se.year,se.term,e.status,e.grade FROM Enrolment e JOIN Student st ON st.student_id=e.student_id JOIN Course c ON c.course_id=e.course_id JOIN Semester se ON se.semester_id=e.semester_id WHERE c.staff_id="+s.staffId()+" ORDER BY se.year DESC");
        return query("SELECT e.enrolment_id,st.student_id,st.first_name,st.last_name,c.course_code,se.year,se.term,e.status,e.grade FROM Enrolment e JOIN Student st ON st.student_id=e.student_id JOIN Course c ON c.course_id=e.course_id JOIN Semester se ON se.semester_id=e.semester_id ORDER BY se.year DESC");
    }
    public void register(Session actor,int courseId,int semesterId)throws SQLException{
        if(!"STUDENT".equals(actor.role())||actor.studentId()==null)throw new SQLException("Student access required.");
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
            try(PreparedStatement p=c.prepareStatement("SELECT status FROM Semester WHERE semester_id=? FOR UPDATE")){p.setInt(1,semesterId);try(ResultSet r=p.executeQuery()){if(!r.next()||!"OPEN".equals(r.getString(1)))throw new SQLException("Selected semester is not open.");}}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO Enrolment(student_id,course_id,semester_id,status) VALUES(?,?,?,'REGISTERED')")){
                p.setInt(1,actor.studentId());p.setInt(2,courseId);p.setInt(3,semesterId);p.executeUpdate();}
            audit(c,actor.userId(),"COURSE_REGISTERED","Enrolment",null,null,"course="+courseId+", semester="+semesterId);c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }
    public void enterGrade(Session actor,int enrolmentId,BigDecimal grade)throws SQLException{
        if(!"LECTURER".equals(actor.role())||actor.staffId()==null)throw new SQLException("Lecturer access required.");
        if(grade.compareTo(BigDecimal.ZERO)<0||grade.compareTo(new BigDecimal("100"))>0)throw new SQLException("Grade must be between 0 and 100.");
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try{
            String old=null;try(PreparedStatement p=c.prepareStatement("SELECT e.grade FROM Enrolment e JOIN Course co ON co.course_id=e.course_id WHERE e.enrolment_id=? AND co.staff_id=? FOR UPDATE")){
                p.setInt(1,enrolmentId);p.setInt(2,actor.staffId());try(ResultSet r=p.executeQuery()){if(!r.next())throw new SQLException("Enrolment not found or course is not assigned to you.");old=r.getString(1);}}
            try(PreparedStatement p=c.prepareStatement("UPDATE Enrolment SET grade=?,status='GRADED' WHERE enrolment_id=?")){p.setBigDecimal(1,grade);p.setInt(2,enrolmentId);p.executeUpdate();}
            audit(c,actor.userId(),"GRADE_UPDATED","Enrolment",enrolmentId,old,grade.toPlainString());c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }
    public void closeSemester(Session actor,int id)throws SQLException{
        requireAdmin(actor);
        try(Connection c=Database.getConnection()){c.setAutoCommit(false);try(PreparedStatement p=c.prepareStatement("UPDATE Semester SET status='CLOSED' WHERE semester_id=? AND status='OPEN'")){
            p.setInt(1,id);if(p.executeUpdate()!=1)throw new SQLException("Semester not found or already closed.");audit(c,actor.userId(),"SEMESTER_CLOSED","Semester",id,"OPEN","CLOSED");c.commit();
        }catch(Exception e){c.rollback();if(e instanceof SQLException se)throw se;throw new SQLException(e);}}
    }
    private void requireAdmin(Session s)throws SQLException{if(!"ADMINISTRATOR".equals(s.role()))throw new SQLException("Administrator access required.");}
    private void audit(Connection c,int uid,String action,String table,Integer id,String old,String now)throws SQLException{
        try(PreparedStatement p=c.prepareStatement("INSERT INTO AuditLog(user_id,action,table_name,record_id,old_value,new_value,success) VALUES(?,?,?,?,?,?,TRUE)")){
            p.setInt(1,uid);p.setString(2,action);p.setString(3,table);if(id==null)p.setNull(4,Types.BIGINT);else p.setInt(4,id);
            p.setString(5,old);p.setString(6,now);p.executeUpdate();}
    }
    private List<Object[]> query(String sql)throws SQLException{
        List<Object[]> rows=new ArrayList<>();try(Connection c=Database.getConnection();Statement s=c.createStatement();ResultSet r=s.executeQuery(sql)){
            int n=r.getMetaData().getColumnCount();while(r.next()){Object[] row=new Object[n];for(int i=0;i<n;i++)row[i]=r.getObject(i+1);rows.add(row);}}
        return rows;
    }
}

