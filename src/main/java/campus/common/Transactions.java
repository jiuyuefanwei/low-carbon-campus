package campus.common;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * 事务模板。发起意向、确认完成、提交评价等跨表操作在这里统一提交或回滚。
 */
public final class Transactions {

    private Transactions() {
    }

    @FunctionalInterface
    public interface SqlWork<T> {
        T run() throws Exception;
    }

    public static <T> T run(java.sql.Connection connection, SqlWork<T> work) {
        try {
            connection.setAutoCommit(false);
            T result = work.run();
            connection.commit();
            return result;
        } catch (Exception e) {
            rollbackQuietly(connection);
            if (e instanceof BusinessException) {
                throw (BusinessException) e;
            }
            throw new BusinessException("数据库操作失败，已回滚：" + e.getMessage(), e);
        } finally {
            restoreAutoCommit(connection);
        }
    }

    private static void rollbackQuietly(Connection connection) {
        try {
            connection.rollback();
        } catch (SQLException ignore) {
            // 回滚失败无法再补救，保留原始异常
        }
    }

    private static void restoreAutoCommit(Connection connection) {
        try {
            connection.setAutoCommit(true);
        } catch (SQLException ignore) {
            // 连接可能已关闭，忽略
        }
    }
}
