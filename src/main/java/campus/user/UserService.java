package campus.user;

import campus.common.BusinessException;
import campus.common.OperationLogger;
import campus.common.Passwords;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 用户业务。负责注册、登录、资料维护和信用分更新，
 * 所有非法输入和权限判断都在这里拦截，DAO 只执行 SQL。
 */
public class UserService {

    public static final int CREDIT_MIN = 0;
    public static final int CREDIT_MAX = 100;
    public static final int CREDIT_INITIAL = 100;

    private final UserDAO userDAO;

    public UserService(Connection connection) {
        this.userDAO = new SqliteUserDAO(connection);
    }

    /**
     * 注册新用户。账号唯一、非空，两次密码必须一致。
     * 昵称默认与账号相同，新用户信用分为 100，角色为学生。
     */
    public User register(String username, String password, String confirmPassword) {
        String name = username == null ? "" : username.trim();
        if (name.isEmpty()) {
            throw new BusinessException("用户名不能为空");
        }
        if (password == null || password.isEmpty()) {
            throw new BusinessException("密码不能为空");
        }
        if (!password.equals(confirmPassword)) {
            throw new BusinessException("两次输入的密码不一致");
        }
        try {
            if (userDAO.findByUsername(name) != null) {
                throw new BusinessException("用户名已被注册");
            }
            User user = new User();
            user.setUsername(name);
            user.setPasswordHash(Passwords.hash(password));
            user.setDisplayName(name);
            userDAO.insert(user);
            return user;
        } catch (SQLException e) {
            throw new BusinessException("注册失败，请稍后重试", e);
        }
    }

    /**
     * 登录校验。账号不存在、密码不正确、账号已禁用都登录失败。
     */
    public User login(String username, String password) {
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new BusinessException("用户名和密码不能为空");
        }
        try {
            User user = userDAO.findByUsername(username.trim());
            if (user == null) {
                throw new BusinessException("账号不存在");
            }
            if (User.STATUS_DISABLED.equals(user.getStatus())) {
                throw new BusinessException("账号已被禁用，请联系管理员");
            }
            if (!Passwords.matches(password, user.getPasswordHash())) {
                throw new BusinessException("密码不正确");
            }
            return user;
        } catch (SQLException e) {
            throw new BusinessException("登录失败，请稍后重试", e);
        }
    }

    public User getUserById(long userId) {
        try {
            User user = userDAO.findById(userId);
            if (user == null) {
                throw new BusinessException("用户不存在");
            }
            return user;
        } catch (SQLException e) {
            throw new BusinessException("查询用户失败", e);
        }
    }

    /**
     * 修改昵称、电话、邮箱等基础资料，不涉及角色和信用分。
     */
    public void updateUserInfo(long userId, String displayName, String phone, String email) {
        try {
            User user = userDAO.findById(userId);
            if (user == null) {
                throw new BusinessException("用户不存在");
            }
            if (displayName != null && !displayName.trim().isEmpty()) {
                user.setDisplayName(displayName.trim());
            }
            user.setPhone(phone);
            user.setEmail(email);
            userDAO.update(user);
        } catch (SQLException e) {
            throw new BusinessException("保存资料失败", e);
        }
    }

    /**
     * 修改密码。需要验证当前密码，新密码至少 6 位且两次输入一致，
     * 并且不能与当前密码相同。
     */
    public void changePassword(long userId, String oldPassword, String newPassword, String confirmPassword) {
        if (newPassword == null || newPassword.isEmpty()) {
            throw new BusinessException("新密码不能为空");
        }
        if (newPassword.length() < 6) {
            throw new BusinessException("新密码至少 6 位");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        try {
            User user = userDAO.findById(userId);
            if (user == null) {
                throw new BusinessException("用户不存在");
            }
            if (oldPassword == null || !Passwords.matches(oldPassword, user.getPasswordHash())) {
                throw new BusinessException("当前密码不正确");
            }
            if (Passwords.matches(newPassword, user.getPasswordHash())) {
                throw new BusinessException("新密码不能与当前密码相同");
            }
            user.setPasswordHash(Passwords.hash(newPassword));
            userDAO.update(user);
        } catch (SQLException e) {
            throw new BusinessException("修改密码失败，请稍后重试", e);
        }
    }

    /**
     * 更新信用分。结果限制在 0 到 100，超出边界时取边界值。
     */
    public void updateCreditScore(long userId, int creditScore) {
        try {
            if (userDAO.findById(userId) == null) {
                throw new BusinessException("用户不存在");
            }
            userDAO.updateCreditScore(userId, clampCredit(creditScore));
        } catch (SQLException e) {
            throw new BusinessException("更新信用分失败", e);
        }
    }

    public static int clampCredit(int creditScore) {
        return Math.max(CREDIT_MIN, Math.min(CREDIT_MAX, creditScore));
    }

    /**
     * 管理员查看全部用户。
     */
    public List<User> listUsers(long adminId) {
        try {
            Admins.require(userDAO, adminId);
            return userDAO.findAll();
        } catch (SQLException e) {
            throw new BusinessException("查询用户失败", e);
        }
    }

    /**
     * 管理员禁用账号。禁用后不能登录。不能禁用自己。
     */
    public void disableUser(long adminId, long userId) {
        try {
            Admins.require(userDAO, adminId);
            if (adminId == userId) {
                throw new BusinessException("不能禁用当前登录的管理员");
            }
            User target = userDAO.findById(userId);
            if (target == null) {
                throw new BusinessException("用户不存在");
            }
            target.setStatus(User.STATUS_DISABLED);
            userDAO.update(target);
            OperationLogger.getInstance().admin("禁用用户", target.getUsername());
        } catch (SQLException e) {
            throw new BusinessException("禁用用户失败", e);
        }
    }

    /**
     * 管理员恢复账号，使其可以再次登录。
     */
    public void enableUser(long adminId, long userId) {
        try {
            Admins.require(userDAO, adminId);
            User target = userDAO.findById(userId);
            if (target == null) {
                throw new BusinessException("用户不存在");
            }
            target.setStatus(User.STATUS_ACTIVE);
            userDAO.update(target);
            OperationLogger.getInstance().admin("恢复用户", target.getUsername());
        } catch (SQLException e) {
            throw new BusinessException("恢复用户失败", e);
        }
    }
}
