package db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBCon {
    private static Connection connection;
    private static final String HOST = envOrDefault("CYBER_DB_HOST", "localhost");
    private static final String PORT = envOrDefault("CYBER_DB_PORT", "3306");
    private static final String DB_NAME = envOrDefault("CYBER_DB_NAME", "cyber_shadow");
    private static final String USER = envOrDefault("CYBER_DB_USER", "root");
    private static final String PASS = envOrDefault("CYBER_DB_PASS", "");

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val == null || val.isBlank()) ? fallback : val;
    }

    public static Connection getConnection() {
        if (connection == null) {
            String url = "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB_NAME
                    + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
            try {
                connection = DriverManager.getConnection(url, USER, PASS);
            } catch (SQLException e) {
                throw new IllegalStateException("Failed to connect to MySQL database", e);
            }
        }
        return connection;
    }
}