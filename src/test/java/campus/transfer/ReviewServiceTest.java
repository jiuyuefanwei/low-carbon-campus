package campus.transfer;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 评价模块测试点（docs/03-模块与接口.md 第 4 节）。
 * 信用分规则：评分 5 加 2 分，4 加 1 分，3 分不变，2 减 2 分，1 减 5 分，结果限制在 0 到 100。
 */
class ReviewServiceTest extends ServiceTestBase {

    @Test
    void 流转未完成不能评价() {
        long sellerId = registerUser("seller-a");
        long buyerId = registerUser("buyer-a");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");

        BusinessException e = assertThrows(BusinessException.class,
                () -> reviewService.addComment(buyerId, trade.getId(), 5, "好评"));
        assertEquals("流转还未完成，不能评价", e.getMessage());
    }

    @Test
    void 同一条流转不能重复评价() {
        long sellerId = registerUser("seller-b");
        long buyerId = registerUser("buyer-b");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);

        reviewService.addComment(buyerId, tradeId, 5, "好评");
        BusinessException e = assertThrows(BusinessException.class,
                () -> reviewService.addComment(buyerId, tradeId, 4, "再评一次"));
        assertEquals("已经评价过这条流转了", e.getMessage());
    }

    @Test
    void 评分超出范围校验失败() {
        long sellerId = registerUser("seller-c");
        long buyerId = registerUser("buyer-c");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);

        assertThrows(BusinessException.class,
                () -> reviewService.addComment(buyerId, tradeId, 0, "零分"));
        assertThrows(BusinessException.class,
                () -> reviewService.addComment(buyerId, tradeId, 6, "六分"));
    }

    @Test
    void 流转双方以外的人不能评价() {
        long sellerId = registerUser("seller-d");
        long buyerId = registerUser("buyer-d");
        long thirdId = registerUser("third-d");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);

        BusinessException e = assertThrows(BusinessException.class,
                () -> reviewService.addComment(thirdId, tradeId, 5, "路人"));
        assertEquals("只有流转双方可以评价", e.getMessage());
    }

    @Test
    void 五分好评被评价人加2分() {
        long sellerId = registerUser("seller-e");
        long buyerId = registerUser("buyer-e");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);
        // 先把卖家信用分调到 90，方便观察 +2
        userService.updateCreditScore(sellerId, 90);

        reviewService.addComment(buyerId, tradeId, 5, "好评");
        assertEquals(Integer.valueOf(92), userService.getUserById(sellerId).getCreditScore());
    }

    @Test
    void 一分差评被评价人减5分() {
        long sellerId = registerUser("seller-f");
        long buyerId = registerUser("buyer-f");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);
        userService.updateCreditScore(sellerId, 90);

        reviewService.addComment(buyerId, tradeId, 1, "差评");
        assertEquals(Integer.valueOf(85), userService.getUserById(sellerId).getCreditScore());
    }

    @Test
    void 信用分扣减不低于0() {
        long sellerId = registerUser("seller-g");
        long buyerId = registerUser("buyer-g");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);
        userService.updateCreditScore(sellerId, 3);

        reviewService.addComment(buyerId, tradeId, 1, "差评");
        assertEquals(Integer.valueOf(0), userService.getUserById(sellerId).getCreditScore());
    }

    @Test
    void 收到的评价按最近优先返回() {
        long sellerId = registerUser("seller-i");
        long buyerId = registerUser("buyer-i");
        long firstItem = publishItem(sellerId, "教材一", 1L, 10.0);
        long secondItem = publishItem(sellerId, "教材二", 1L, 12.0);
        long firstTrade = completeOneTrade(sellerId, buyerId, firstItem);
        long secondTrade = completeOneTrade(sellerId, buyerId, secondItem);

        reviewService.addComment(buyerId, firstTrade, 5, "第一次很顺利");
        reviewService.addComment(buyerId, secondTrade, 4, "第二次也不错");

        java.util.List<Review> received = reviewService.listReceivedReviews(sellerId);
        assertEquals(2, received.size());
        assertEquals("第二次也不错", received.get(0).getContent());
        assertEquals("第一次很顺利", received.get(1).getContent());
        assertEquals(0, reviewService.listReceivedReviews(buyerId).size());
    }

    @Test
    void 双方各评价一次() {
        long sellerId = registerUser("seller-h");
        long buyerId = registerUser("buyer-h");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        long tradeId = completeOneTrade(sellerId, buyerId, itemId);

        reviewService.addComment(buyerId, tradeId, 5, "卖家很好");
        reviewService.addComment(sellerId, tradeId, 4, "买家爽快");
        assertEquals(2, reviewService.getCommentByTransferId(tradeId).size());
    }
}
