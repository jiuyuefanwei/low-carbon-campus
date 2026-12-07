package campus.common;

/**
 * 业务层可预期的失败，例如未登录、非法输入。界面只需要展示 {@link #getMessage()}。
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }

    public AppException(String message, Throwable cause) {
        super(message, cause);
    }
}
