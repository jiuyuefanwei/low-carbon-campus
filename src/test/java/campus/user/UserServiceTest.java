package campus.user;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用户模块测试点（docs/03-模块与接口.md 第 4 节）。
 */
class UserServiceTest extends ServiceTestBase {

    @Test
    void 注册成功_信用分初始为100_昵称为账号() {
        User user = userService.register("student-a", "secret123", "secret123");
        assertNotNull(user.getId());
        assertEquals(Integer.valueOf(100), user.getCreditScore());
        assertEquals("student-a", user.getDisplayName());
        assertEquals(User.ROLE_STUDENT, user.getRole());
    }

    @Test
    void 已存在的用户名注册失败() {
        userService.register("student-b", "secret123", "secret123");
        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.register("student-b", "other456", "other456"));
        assertEquals("用户名已被注册", e.getMessage());
    }

    @Test
    void 两次密码不一致注册失败() {
        assertThrows(BusinessException.class,
                () -> userService.register("student-c", "secret123", "different"));
    }

    @Test
    void 用户名或密码为空注册失败() {
        assertThrows(BusinessException.class,
                () -> userService.register("  ", "secret123", "secret123"));
        assertThrows(BusinessException.class,
                () -> userService.register("student-d", "", ""));
    }

    @Test
    void 密码不匹配登录失败() {
        userService.register("student-e", "secret123", "secret123");
        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.login("student-e", "wrong-pass"));
        assertEquals("密码不正确", e.getMessage());
    }

    @Test
    void 账号不存在登录失败() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.login("nobody", "secret123"));
        assertEquals("账号不存在", e.getMessage());
    }

    @Test
    void 已禁用账号登录失败() throws Exception {
        User user = userService.register("student-f", "secret123", "secret123");
        user.setStatus(User.STATUS_DISABLED);
        new SqliteUserDAO(connection).update(user);

        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.login("student-f", "secret123"));
        assertEquals("账号已被禁用，请联系管理员", e.getMessage());
    }

    @Test
    void 密码只保存摘要() throws Exception {
        userService.register("student-g", "secret123", "secret123");
        User stored = new SqliteUserDAO(connection).findByUsername("student-g");
        assertNotNull(stored.getPasswordHash());
        org.junit.jupiter.api.Assertions.assertNotEquals("secret123", stored.getPasswordHash());
    }

    @Test
    void 信用分不能低于0() {
        long userId = registerUser("student-h");
        userService.updateCreditScore(userId, 0);
        userService.updateCreditScore(userId, -5);
        assertEquals(Integer.valueOf(0), userService.getUserById(userId).getCreditScore());
    }

    @Test
    void 信用分不能高于100() {
        long userId = registerUser("student-i");
        userService.updateCreditScore(userId, 150);
        assertEquals(Integer.valueOf(100), userService.getUserById(userId).getCreditScore());
    }

    @Test
    void 修改基础资料() {
        long userId = registerUser("student-j");
        userService.updateUserInfo(userId, "小王", "13800000000", "s@campus.edu");
        User user = userService.getUserById(userId);
        assertEquals("小王", user.getDisplayName());
        assertEquals("13800000000", user.getPhone());
        assertEquals("s@campus.edu", user.getEmail());
    }

    @Test
    void 修改密码后旧密码失效新密码可登录() {
        User user = userService.register("student-pw", "secret123", "secret123");
        userService.changePassword(user.getId(), "secret123", "newpass6", "newpass6");

        BusinessException old = assertThrows(BusinessException.class,
                () -> userService.login("student-pw", "secret123"));
        assertEquals("密码不正确", old.getMessage());
        assertEquals(user.getId(), userService.login("student-pw", "newpass6").getId());
    }

    @Test
    void 修改密码校验当前密码与两次输入() {
        User user = userService.register("student-pw2", "secret123", "secret123");

        BusinessException wrong = assertThrows(BusinessException.class,
                () -> userService.changePassword(user.getId(), "wrong", "newpass6", "newpass6"));
        assertEquals("当前密码不正确", wrong.getMessage());

        BusinessException mismatch = assertThrows(BusinessException.class,
                () -> userService.changePassword(user.getId(), "secret123", "newpass6", "newpass7"));
        assertEquals("两次输入的新密码不一致", mismatch.getMessage());

        BusinessException shortPassword = assertThrows(BusinessException.class,
                () -> userService.changePassword(user.getId(), "secret123", "123", "123"));
        assertEquals("新密码至少 6 位", shortPassword.getMessage());

        BusinessException same = assertThrows(BusinessException.class,
                () -> userService.changePassword(user.getId(), "secret123", "secret123", "secret123"));
        assertEquals("新密码不能与当前密码相同", same.getMessage());
    }

    @Test
    void 学生不能查看全部用户() {
        long studentId = registerUser("student-k");
        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.listUsers(studentId));
        assertEquals("只有管理员可以执行该操作", e.getMessage());
    }

    @Test
    void 管理员可以禁用和恢复用户() throws Exception {
        long adminId = registerAdmin("admin-l");
        User student = userService.register("to-disable", "secret123", "secret123");

        userService.disableUser(adminId, student.getId());
        assertEquals(User.STATUS_DISABLED, userService.getUserById(student.getId()).getStatus());
        BusinessException login = assertThrows(BusinessException.class,
                () -> userService.login("to-disable", "secret123"));
        assertEquals("账号已被禁用，请联系管理员", login.getMessage());

        userService.enableUser(adminId, student.getId());
        assertEquals(User.STATUS_ACTIVE, userService.getUserById(student.getId()).getStatus());
        assertEquals(student.getId(), userService.login("to-disable", "secret123").getId());
    }

    @Test
    void 管理员不能禁用自己() throws Exception {
        long adminId = registerAdmin("admin-m");
        BusinessException e = assertThrows(BusinessException.class,
                () -> userService.disableUser(adminId, adminId));
        assertEquals("不能禁用当前登录的管理员", e.getMessage());
    }

    @Test
    void 管理员可以列出全部用户() throws Exception {
        long adminId = registerAdmin("admin-n");
        registerUser("student-n");
        assertTrue(userService.listUsers(adminId).size() >= 2);
    }
}
