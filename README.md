# Academic Administration Managemnet System (AAMS)
**VS code / NetBeans | Java 17 | Swing | JDBC | MySQL 8 | BCrypt**

This is a fully functional implementation aligned with Phase 5 of the project. It features a tier architecture (Swing UI, Service, JDBC/DAO). robust role-based access control (Student, Lecturer, Administrator), and a normalized MySQL 8 relational schema.

## 1. Requirements
- **JDK 17** (Eclipse Temurin or OpenJDK 17 is recommended)
- **VS code** (with the extension Pack for Java) *or* **Apache NetBeans** with Maven support.
- **MySQL Server 8.0.16+** and MySQL Workbench.

## 2. Database Setup
1. Start MySQL Server
2. Open MySQL workebench ad open `database/aams_schema.sql`.
3. Execute the entire script. It creates the `aams_db` schema, the required 3NF tables, inserts the base roles and creates performanxe indexes.
4. The script generates a local development accound `aams_app` with the password `ChangeMe_123!`.
5. *Security Note:* Change this password immediately for you own environment.

## 3. Configure JDBC
Edit `src/main/resources/db.properties` to match your local database setup:
```properties
db.url=jdbc:mysql://localhost:3306/aams_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Africa/Johannesburg
db.username=aams_app
db.password=ChangeMe_123!