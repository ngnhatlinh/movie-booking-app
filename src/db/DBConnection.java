package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Creates short-lived JDBC connections; callers own and close each connection. */
public final class DBConnection {
    private DBConnection() {}

    public static Connection getConnection() throws SQLException {
        String username = DBConfig.getUsername();
        String password = DBConfig.getPassword();
        if (username == null) return DriverManager.getConnection(DBConfig.getUrl());

        Properties properties = new Properties();
        properties.setProperty("user", username);
        if (password != null) properties.setProperty("password", password);
        return DriverManager.getConnection(DBConfig.getUrl(), properties);
    }
}
