package campus.transfer;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import campus.item.Item;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 流转模块测试点（docs/03-模块与接口.md 第 4 节）。
 */
class TradeServiceTest extends ServiceTestBase {

    @Test
    void 发起意向后物品进入流转处理中() {
        long sellerId = registerUser("seller-a");
        long buyerId = registerUser("buyer-a");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");
        assertEquals(Trade.STATUS_PENDING, trade.getStatus());
        assertEquals(Item.STATUS_RESERVED, itemService.listMyItem(sellerId).get(0).getStatus());
        assertEquals(sellerId, trade.getOwnerId().longValue());
        assertEquals(buyerId, trade.getInitiatorId().longValue());
    }

    @Test
    void 不能对自己的物品发起意向() {
        long sellerId = registerUser("seller-b");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        BusinessException e = assertThrows(BusinessException.class,
                () -> tradeService.createTransfer(sellerId, itemId, "想要"));
        assertEquals("不能对自己发布的物品发起流转意向", e.getMessage());
    }

    @Test
    void 同一物品不能同时有两条进行中的意向() {
        long sellerId = registerUser("seller-c");
        long buyerA = registerUser("buyer-c1");
        long buyerB = registerUser("buyer-c2");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        tradeService.createTransfer(buyerA, itemId, "想要");
        BusinessException e = assertThrows(BusinessException.class,
                () -> tradeService.createTransfer(buyerB, itemId, "我也想要"));
        // 意向发起后物品进入流转处理中，第二位买家被拦截
        assertEquals("物品当前不在架，不能发起流转意向", e.getMessage());
    }

    @Test
    void 已成交物品不能再次发起意向() {
        long sellerId = registerUser("seller-d");
        long buyerA = registerUser("buyer-d1");
        long buyerB = registerUser("buyer-d2");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        completeOneTrade(sellerId, buyerA, itemId);
        assertThrows(BusinessException.class,
                () -> tradeService.createTransfer(buyerB, itemId, "还想要"));
    }

    @Test
    void 无关第三方不能处理意向() {
        long sellerId = registerUser("seller-e");
        long buyerId = registerUser("buyer-e");
        long thirdId = registerUser("third-e");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");

        BusinessException e = assertThrows(BusinessException.class,
                () -> tradeService.respondTransfer(thirdId, trade.getId(), true));
        assertEquals("只有物品发布者可以处理流转意向", e.getMessage());
    }

    @Test
    void 发布者拒绝后物品恢复在架() {
        long sellerId = registerUser("seller-f");
        long buyerId = registerUser("buyer-f");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");

        tradeService.respondTransfer(sellerId, trade.getId(), false);
        assertEquals(Item.STATUS_AVAILABLE, itemService.listMyItem(sellerId).get(0).getStatus());
        assertEquals(Trade.STATUS_REJECTED, tradeService.listMyTransfer(buyerId).get(0).getStatus());
    }

    @Test
    void 取消意向后物品恢复在架() {
        long sellerId = registerUser("seller-g");
        long buyerId = registerUser("buyer-g");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");

        tradeService.cancelTransfer(buyerId, trade.getId());
        assertEquals(Item.STATUS_AVAILABLE, itemService.listMyItem(sellerId).get(0).getStatus());
        assertEquals(Trade.STATUS_CANCELLED, tradeService.listMyTransfer(sellerId).get(0).getStatus());
    }

    @Test
    void 确认完成写入减排估算并把物品标记为已成交() {
        long sellerId = registerUser("seller-h");
        long buyerId = registerUser("buyer-h");
        // 书籍教材的减排系数为 0.5
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        long tradeId = completeOneTrade(sellerId, buyerId, itemId);

        List<Trade> trades = tradeService.listMyTransfer(buyerId);
        assertEquals(1, trades.size());
        Trade trade = trades.get(0);
        assertEquals(Trade.STATUS_COMPLETED, trade.getStatus());
        assertEquals(Double.valueOf(0.5), trade.getCarbonReduction());
        assertNotNull(trade.getCompletedAt());
        assertEquals(Item.STATUS_COMPLETED, itemService.listMyItem(sellerId).get(0).getStatus());
    }

    @Test
    void 意向未被接受时不能确认完成() {
        long sellerId = registerUser("seller-i");
        long buyerId = registerUser("buyer-i");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");

        BusinessException e = assertThrows(BusinessException.class,
                () -> tradeService.completeTransfer(buyerId, trade.getId()));
        assertEquals("意向未被接受，不能确认完成", e.getMessage());
    }

    @Test
    void 发布者不能替发起人确认完成() {
        long sellerId = registerUser("seller-j");
        long buyerId = registerUser("buyer-j");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");
        tradeService.respondTransfer(sellerId, trade.getId(), true);

        BusinessException e = assertThrows(BusinessException.class,
                () -> tradeService.completeTransfer(sellerId, trade.getId()));
        assertEquals("只有流转发起人可以确认完成", e.getMessage());
    }
}
