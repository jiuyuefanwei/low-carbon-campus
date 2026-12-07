package campus.common;

import campus.user.User;

/**
 * 当前登录用户。一次运行只保留一名用户。
 */
public final class Session {

    private static final Session INSTANCE = new Session();

    private User currentUser;

    private Session() {
    }

    public static Session getInstance() {
        return INSTANCE;
    }

    public synchronized void login(User user) {
        if (user == null || user.getId() == null) {
            throw new AppException("登录用户无效");
        }
        this.currentUser = user;
    }

    public synchronized void logout() {
        currentUser = null;
    }

    public synchronized User currentUser() {
        return currentUser;
    }

    public synchronized boolean isLoggedIn() {
        return currentUser != null;
    }
}
