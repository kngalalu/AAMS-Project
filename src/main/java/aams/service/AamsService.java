package aams.service;

import aams.dao.AamsDao;
import aams.model.Session;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;

public class AamsService {
    private final AamsDao dao = new AamsDao();
    public boolean hasAdministrator() throws SQLException { return dao.hasAdministrator(); }
    public void createFirstAdmin(String u,char[] p,String f,String l,String e)throws SQLException{validate(u,p,f,l,e);dao.createFirstAdmin(u,p,f,l,e);}
    public Session login(String u,char[] p)throws SQLException{if(blank(u)||p==null||p.length==0)throw new SQLException("Enter username and password.");return dao.login(u,p);}
    public void createStudent(Session s,String u,char[] p,String f,String l,String e)throws SQLException{validate(u,p,f,l,e);dao.createStudent(s,u,p,f,l,e);}
    public void createLecturer(Session s,String u,char[] p,String f,String l,String e,String d)throws SQLException{validate(u,p,f,l,e);if(blank(d))throw new SQLException("Department is required.");dao.createLecturer(s,u,p,f,l,e,d);}
    public void createCourse(Session s,String c,String n,String cr,String staff)throws SQLException{
        if(blank(c)||blank(n))throw new SQLException("Course code and name are required.");
        int credits;try{credits=Integer.parseInt(cr);}catch(Exception ex){throw new SQLException("Credits must be a whole number.");}
        if(credits<1)throw new SQLException("Credits must be greater than zero.");
        Integer sid=blank(staff)?null:Integer.valueOf(staff);dao.createCourse(s,c,n,credits,sid);
    }
    public void createSemester(Session s,String y,String t)throws SQLException{
        int year;try{year=Integer.parseInt(y);}catch(Exception ex){throw new SQLException("Enter a valid year.");}
        if(year<2000||year>2100||blank(t))throw new SQLException("Enter a valid year and term.");dao.createSemester(s,year,t);
    }
    public void register(Session s,int c,int sem)throws SQLException{dao.register(s,c,sem);}
    public void grade(Session s,String id,String g)throws SQLException{
        int enrol;BigDecimal grade;try{enrol=Integer.parseInt(id);grade=new BigDecimal(g);}catch(Exception e){throw new SQLException("Enter a valid enrolment ID and numeric grade.");}
        dao.enterGrade(s,enrol,grade);
    }
    public void closeSemester(Session s,int id)throws SQLException{dao.closeSemester(s,id);}
    public List<Object[]> courses()throws SQLException{return dao.courses();}
    public List<Object[]> semesters()throws SQLException{return dao.semesters();}
    public List<Object[]> lecturers()throws SQLException{return dao.lecturers();}
    public List<Object[]> students()throws SQLException{return dao.students();}
    public List<Object[]> report(Session s)throws SQLException{return dao.report(s);}
    private void validate(String u,char[] p,String f,String l,String e)throws SQLException{
        if(blank(u)||p==null||p.length<10||blank(f)||blank(l)||blank(e))throw new SQLException("Complete all fields. Password must contain at least 10 characters.");
        if(!e.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$"))throw new SQLException("Enter a valid email address.");
    }
    private boolean blank(String s){return s==null||s.trim().isEmpty();}
}

