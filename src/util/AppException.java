package util;

/** Lỗi nghiệp vụ có thông báo thân thiện. View hiển thị trực tiếp getMessage() cho người dùng. */
public class AppException extends Exception {
    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
