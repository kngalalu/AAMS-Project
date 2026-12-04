package aams.config;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DatabaseConfig {
    private static final Properties PROPS = new Properties();
    static {
        try (InputStream in = DatabaseConfig.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) throw new IllegalStateException("db.properties not found");
            PROPS.load(in);
        } catch (Exception ex) { throw new ExceptionInInitializerError(ex); }
    }
    private DatabaseConfig() {}
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(PROPS.getProperty("db.url"),
                PROPS.getProperty("db.username"), PROPS.getProperty("db.password"));
    }
}
