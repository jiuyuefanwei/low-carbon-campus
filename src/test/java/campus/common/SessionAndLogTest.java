package campus.common;

import campus.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SessionAndLogTest {

    @BeforeEach
    void isolateLog() throws Exception {
        Path directory = Files.createTempDirectory("campus-log-");
        OperationLogger.getInstance().setLogFile(directory.resolve("operation.log"));
        OperationLogger.getInstance().clear();
        Session.getInstance().logout();
    }

    @AfterEach
    void logout() {
        Session.getInstance().logout();
        OperationLogger.getInstance().clear();
    }

    @Test
    void sessionKeepsOneUserAndRejectsEmptyLogin() {
        User user = new User();
        user.setId(3L);
        user.setUsername("zhang");
        Session.getInstance().login(user);

        assertTrue(Session.getInstance().isLoggedIn());
        assertEquals("zhang", Session.getInstance().currentUser().getUsername());
        assertThrows(AppException.class, () -> Session.getInstance().login(new User()));

        Session.getInstance().logout();
        assertFalse(Session.getInstance().isLoggedIn());
    }

    @Test
    void loggerRecordsRequiredActions() {
        OperationLogger logger = OperationLogger.getInstance();
        logger.login("zhang");
        logger.publish(8L, "高等数学");
        logger.takeDown(8L);
        logger.tradeStatus(2L, "COMPLETED");
        logger.review(2L, 5);
        logger.admin("禁用用户", "zhang");

        assertEquals(6, logger.entries().size());
        assertTrue(logger.entries().get(0).contains("登录 zhang"));
        assertTrue(logger.entries().get(1).contains("发布 8 高等数学"));
        assertTrue(logger.entries().get(2).contains("下架 8"));
        assertTrue(logger.entries().get(3).contains("流转 2 COMPLETED"));
        assertTrue(logger.entries().get(4).contains("评价 2 5"));
        assertTrue(logger.entries().get(5).contains("管理 禁用用户 zhang"));
    }
}
