package dao;

/** Unchecked wrapper for JDBC errors; services translate it to a user-safe message. */
public class DatabaseException extends RuntimeException {
    public DatabaseException(String operation, Throwable cause) {
        super("Không thể " + operation + ". Hãy kiểm tra kết nối cơ sở dữ liệu.", cause);
    }

    public DatabaseException(String message) {
        super(message);
    }
}
