package db;

/** SQL Server connection settings. Credentials are read from environment variables. */
public final class DBConfig {
    private static final String DEFAULT_URL =
            "jdbc:sqlserver://localhost:1433;databaseName=MovieBookingDB;encrypt=true;trustServerCertificate=true";

    private DBConfig() {}

    public static String getUrl() {
        String configured = firstNonBlank("MOVIE_BOOKING_JDBC_URL", "DB_URL");
        return configured == null ? DEFAULT_URL : configured;
    }

    public static String getUsername() {
        return firstNonBlank("MOVIE_BOOKING_DB_USER", "DB_USER");
    }

    public static String getPassword() {
        return firstNonBlank("MOVIE_BOOKING_DB_PASSWORD", "DB_PASSWORD");
    }

    private static String firstNonBlank(String first, String second) {
        String value = System.getenv(first);
        if (value == null || value.isBlank()) value = System.getenv(second);
        return value == null || value.isBlank() ? null : value.trim();
    }
}
