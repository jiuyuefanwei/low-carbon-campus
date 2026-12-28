package campus.item;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 物品模块测试点（docs/03-模块与接口.md 第 4 节）。
 */
class ItemServiceTest extends ServiceTestBase {

    @Test
    void 发布成功_默认在架_未填价格按0保存() {
        long sellerId = registerUser("seller-a");
        Item item = itemService.publishItem(sellerId, 1L, "Java 教材", "九成新",
                null, Item.TRADE_SALE, "教材", null);
        assertNotNull(item.getId());
        assertEquals(Item.STATUS_AVAILABLE, item.getStatus());
        assertEquals(Double.valueOf(0.0), item.getExpectedPrice());
    }

    @Test
    void 负数价格发布失败() {
        long sellerId = registerUser("seller-b");
        BusinessException e = assertThrows(BusinessException.class,
                () -> itemService.publishItem(sellerId, 1L, "教材", null,
                        -1.0, Item.TRADE_SALE, null, null));
        assertEquals("物品价格不能为负数", e.getMessage());
    }

    @Test
    void 空名称发布失败() {
        long sellerId = registerUser("seller-c");
        assertThrows(BusinessException.class,
                () -> itemService.publishItem(sellerId, 1L, "  ", null,
                        10.0, Item.TRADE_SALE, null, null));
    }

    @Test
    void 非法交易方式发布失败() {
        long sellerId = registerUser("seller-d");
        assertThrows(BusinessException.class,
                () -> itemService.publishItem(sellerId, 1L, "教材", null,
                        10.0, "RENT", null, null));
    }

    @Test
    void 非发布者下架他人物品被拦截() {
        long sellerId = registerUser("seller-e");
        long otherId = registerUser("other-e");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> itemService.withdrawItem(otherId, itemId));
        assertEquals("只有发布者本人或管理员可以下架物品", e.getMessage());
    }

    @Test
    void 管理员可以下架他人物品() throws Exception {
        long sellerId = registerUser("seller-f");
        long itemId = publishItem(sellerId, "违规物品", 1L, 10.0);

        campus.user.User admin = userService.register("admin-f", "secret123", "secret123");
        admin.setRole(campus.user.User.ROLE_ADMIN);
        new campus.user.SqliteUserDAO(connection).update(admin);

        itemService.withdrawItem(admin.getId(), itemId);
        Item item = itemService.listMyItem(sellerId).get(0);
        assertEquals(Item.STATUS_OFFLINE, item.getStatus());
        assertNotNull(item.getTakenDownAt());
    }

    @Test
    void 发布者可以下架自己的物品() {
        long sellerId = registerUser("seller-g");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        itemService.withdrawItem(sellerId, itemId);
        Item item = itemService.listMyItem(sellerId).get(0);
        assertEquals(Item.STATUS_OFFLINE, item.getStatus());
        assertNotNull(item.getTakenDownAt());
    }

    @Test
    void 关键词分类价格区间组合检索() {
        long sellerId = registerUser("seller-h");
        publishItem(sellerId, "Java 教材", 1L, 20.0);
        publishItem(sellerId, "机械键盘", 2L, 150.0);
        publishItem(sellerId, "Java 编程思想", 1L, 60.0);

        ItemQuery query = new ItemQuery();
        query.setKeyword("Java");
        query.setCategoryId(1L);
        query.setMinPrice(10.0);
        query.setMaxPrice(50.0);
        List<Item> result = itemService.searchItem(query);

        assertEquals(1, result.size());
        assertEquals("Java 教材", result.get(0).getName());
    }

    @Test
    void 检索默认只看在架物品() {
        long sellerId = registerUser("seller-i");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        itemService.withdrawItem(sellerId, itemId);
        assertTrue(itemService.searchItem(new ItemQuery()).isEmpty());
    }

    @Test
    void 最低价高于最高价检索失败() {
        ItemQuery query = new ItemQuery();
        query.setMinPrice(100.0);
        query.setMaxPrice(10.0);
        assertThrows(BusinessException.class, () -> itemService.searchItem(query));
    }

    @Test
    void 重复收藏同一物品失败() {
        long sellerId = registerUser("seller-j");
        long buyerId = registerUser("buyer-j");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        itemService.collectItem(buyerId, itemId);
        BusinessException e = assertThrows(BusinessException.class,
                () -> itemService.collectItem(buyerId, itemId));
        assertEquals("已经收藏过该物品了", e.getMessage());
    }

    @Test
    void 收藏与取消收藏() {
        long sellerId = registerUser("seller-k");
        long buyerId = registerUser("buyer-k");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        itemService.collectItem(buyerId, itemId);
        assertEquals(1, itemService.listMyCollect(buyerId).size());

        itemService.cancelCollect(buyerId, itemId);
        assertTrue(itemService.listMyCollect(buyerId).isEmpty());
    }

    @Test
    void 取消未收藏的物品失败() {
        long sellerId = registerUser("seller-l");
        long buyerId = registerUser("buyer-l");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        assertThrows(BusinessException.class, () -> itemService.cancelCollect(buyerId, itemId));
    }

    @Test
    void 学生不能查看全部物品() {
        long studentId = registerUser("seller-m");
        BusinessException e = assertThrows(BusinessException.class,
                () -> itemService.listAllItems(studentId));
        assertEquals("只有管理员可以执行该操作", e.getMessage());
    }

    @Test
    void 下架进行中的物品会取消对应流转() {
        long sellerId = registerUser("seller-n");
        long buyerId = registerUser("buyer-n");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);
        campus.transfer.Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");

        itemService.withdrawItem(sellerId, itemId);

        assertEquals(Item.STATUS_OFFLINE, itemService.listMyItem(sellerId).get(0).getStatus());
        assertEquals(campus.transfer.Trade.STATUS_CANCELLED,
                tradeService.listMyTransfer(buyerId).get(0).getStatus());
        assertEquals(trade.getId(), tradeService.listMyTransfer(buyerId).get(0).getId());
    }
}
