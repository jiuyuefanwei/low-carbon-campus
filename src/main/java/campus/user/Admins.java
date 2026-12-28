package campus.user;

import campus.common.BusinessException;

import java.sql.SQLException;

/**
 * 管理员权限校验。业务层在做用户管理、类别维护、全量查询前调用。
 */
public final class Admins {

    private Admins() {
    }

    public static User require(UserDAO userDAO, long operatorId) throws SQLException {
        User operator = userDAO.findById(operatorId);
        if (operator == null) {
            throw new BusinessException("用户不存在");
        }
        if (!User.ROLE_ADMIN.equals(operator.getRole())) {
            throw new BusinessException("只有管理员可以执行该操作");
        }
        if (User.STATUS_DISABLED.equals(operator.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }
        return operator;
    }
}
