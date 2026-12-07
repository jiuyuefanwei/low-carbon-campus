package campus;

import campus.common.BusinessException;
import campus.item.Item;
import campus.item.ItemQuery;
import campus.stats.CategoryStats;
import campus.stats.UserStats;
import campus.transfer.Review;
import campus.transfer.Trade;
import campus.user.User;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 第 4 周末贯穿测试（见 docs/会议记录/2026-11-16.md）：
 * 注册、登录、发布、检索、收藏、发起意向、确认完成、评价、查出统计，一条链路走通。
 */
class EndToEndFlowTest extends ServiceTestBase {

    @Test
    void 注册到统计的完整链路() throws Exception {
        // 注册
        User seller = userService.register("seller-flow", "secret123", "secret123");
        User buyer = userService.register("buyer-flow", "secret123", "secret123");
        assertEquals(Integer.valueOf(100), seller.getCreditScore());

        // 登录
        User loggedIn = userService.login("seller-flow", "secret123");
        assertEquals(seller.getId(), loggedIn.getId());

        // 发布
        Item item = itemService.publishItem(seller.getId(), 1L, "Java 教材", "九成新",
                20.0, Item.TRADE_SALE, "教材", null);
        assertEquals(Item.STATUS_AVAILABLE, item.getStatus());

        // 检索
        ItemQuery query = new ItemQuery();
        query.setKeyword("Java");
        query.setCategoryId(1L);
        query.setMinPrice(10.0);
        query.setMaxPrice(50.0);
        List<Item> found = itemService.searchItem(query);
        assertEquals(1, found.size());
        assertEquals(item.getId(), found.get(0).getId());

        // 收藏
        itemService.collectItem(buyer.getId(), item.getId());
        assertEquals(1, itemService.listMyCollect(buyer.getId()).size());
        assertThrows(BusinessException.class,
                () -> itemService.collectItem(buyer.getId(), item.getId()));

        // 发起意向
        Trade trade = tradeService.createTransfer(buyer.getId(), item.getId(), "想要这本书");
        assertEquals(Trade.STATUS_PENDING, trade.getStatus());

        // 发布者接受，发起人确认完成
        tradeService.respondTransfer(seller.getId(), trade.getId(), true);
        tradeService.completeTransfer(buyer.getId(), trade.getId());
        Trade completed = tradeService.listMyTransfer(buyer.getId()).get(0);
        assertEquals(Trade.STATUS_COMPLETED, completed.getStatus());
        assertEquals(Double.valueOf(0.5), completed.getCarbonReduction());

        // 双方互评
        userService.updateCreditScore(seller.getId(), 90);
        reviewService.addComment(buyer.getId(), trade.getId(), 5, "卖家很好");
        Review back = reviewService.addComment(seller.getId(), trade.getId(), 4, "买家爽快");
        assertEquals(buyer.getId(), back.getRevieweeId());
        assertEquals(Integer.valueOf(92), userService.getUserById(seller.getId()).getCreditScore());
        assertEquals(2, reviewService.getCommentByTransferId(trade.getId()).size());

        // 统计
        assertEquals(1, statsService.getTotalTransferCount());
        UserStats buyerStats = statsService.getUserStats(buyer.getId());
        assertEquals(1, buyerStats.getCompletedCount());
        assertEquals(0.5, buyerStats.getCarbonTotal(), 1e-6);
        List<CategoryStats> byCategory = statsService.statsByCategory(null);
        assertEquals(1, byCategory.size());
        assertEquals("书籍教材", byCategory.get(0).getCategoryName());

        // 导出 CSV
        Path csv = Files.createTempDirectory("campus-flow-").resolve("trades.csv");
        statsService.exportTransferToCSV(csv, buyer.getId());
        List<String> lines = Files.readAllLines(csv, StandardCharsets.UTF_8);
        assertEquals(2, lines.size());
        assertTrue(lines.get(1).contains("Java 教材"));
    }
}
