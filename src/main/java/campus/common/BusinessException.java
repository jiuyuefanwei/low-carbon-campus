package campus.common;

/**
 * 统一业务异常。业务层校验失败、权限拦截时抛出，
 * 界面层捕获后直接把消息展示给用户。
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
