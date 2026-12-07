package campus.stats;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 统计模块测试点（docs/03-模块与接口.md 第 4 节）。
 */
class StatsServiceTest extends ServiceTestBase {

    @Test
    void 新增成交后统计总数同步更新() {
        assertEquals(0, statsService.getTotalTransferCount());

        long sellerId = registerUser("seller-a");
        long buyerId = registerUser("buyer-a");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        completeOneTrade(sellerId, buyerId, itemId);

        assertEquals(1, statsService.getTotalTransferCount());
    }

    @Test
    void 个人统计只算自己参与的流转() {
        long sellerA = registerUser("seller-b1");
        long buyerA = registerUser("buyer-b1");
        long sellerB = registerUser("seller-b2");
        long buyerB = registerUser("buyer-b2");

        // 第一单：书籍教材，系数 0.5
        completeOneTrade(sellerA, buyerA, publishItem(sellerA, "教材", 1L, 10.0));
        // 第二单：电子产品，系数 2.0，和 buyerA 无关
        completeOneTrade(sellerB, buyerB, publishItem(sellerB, "键盘", 2L, 100.0));

        UserStats statsA = statsService.getUserStats(buyerA);
        assertEquals(1, statsA.getCompletedCount());
        assertEquals(0.5, statsA.getCarbonTotal(), 1e-6);
        assertEquals(2, statsService.getTotalTransferCount());
    }

    @Test
    void 按分类汇总成交数量和减排估算() {
        long sellerId = registerUser("seller-c");
        long buyerId = registerUser("buyer-c");
        completeOneTrade(sellerId, buyerId, publishItem(sellerId, "教材", 1L, 10.0));
        long buyer2 = registerUser("buyer-c2");
        completeOneTrade(sellerId, buyer2, publishItem(sellerId, "键盘", 2L, 100.0));

        List<CategoryStats> stats = statsService.statsByCategory(null);
        assertEquals(2, stats.size());
        assertEquals("书籍教材", stats.get(0).getCategoryName());
        assertEquals(1, stats.get(0).getTradeCount());
        assertEquals(0.5, stats.get(0).getCarbonTotal(), 1e-6);
        assertEquals("电子产品", stats.get(1).getCategoryName());
        assertEquals(2.0, stats.get(1).getCarbonTotal(), 1e-6);
        // 全平台减排估算 = 0.5 + 2.0
        assertEquals(2.5, statsService.calcCarbonSave(null), 1e-6);
    }

    @Test
    void 导出CSV到非法路径抛出业务异常() {
        long sellerId = registerUser("seller-d");
        long buyerId = registerUser("buyer-d");
        completeOneTrade(sellerId, buyerId, publishItem(sellerId, "教材", 1L, 10.0));

        Path illegal = java.nio.file.Paths.get("不存在的目录", "子目录", "out.csv");
        assertThrows(BusinessException.class,
                () -> statsService.exportTransferToCSV(illegal, null));
    }

    @Test
    void 导出CSV成功且内容正确() throws Exception {
        long sellerId = registerUser("seller-e");
        long buyerId = registerUser("buyer-e");
        completeOneTrade(sellerId, buyerId, publishItem(sellerId, "教材", 1L, 10.0));

        Path csv = Files.createTempDirectory("campus-csv-").resolve("trades.csv");
        statsService.exportTransferToCSV(csv, null);

        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        assertEquals(2, lines.size());
        assertTrue(lines.get(0).contains("流转ID"));
        assertTrue(lines.get(1).contains("教材"));
        assertTrue(lines.get(1).contains("COMPLETED"));
        assertTrue(lines.get(1).contains("0.5"));
    }
}
