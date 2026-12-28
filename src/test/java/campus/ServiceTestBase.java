package campus;

import campus.item.CategoryService;
import campus.item.Item;
import campus.item.ItemService;
import campus.stats.StatsService;
import campus.transfer.ReviewService;
import campus.transfer.Trade;
import campus.transfer.TradeService;
import campus.user.SqliteUserDAO;
import campus.user.User;
import campus.user.UserService;
import org.junit.jupiter.api.BeforeEach;

import java.util.UUID;

/**
 * Service 测试基类。每个测试使用一份临时数据库（见 DaoTestBase），
 * 并预先构造好五个业务 Service。
 */
public abstract class ServiceTestBase extends DaoTestBase {

    protected UserService userService;
    protected ItemService itemService;
    protected CategoryService categoryService;
    protected TradeService tradeService;
    protected ReviewService reviewService;
    protected StatsService statsService;

    @BeforeEach
    void buildServices() {
        userService = new UserService(connection);
        itemService = new ItemService(connection);
        categoryService = new CategoryService(connection);
        tradeService = new TradeService(connection);
        reviewService = new ReviewService(connection);
        statsService = new StatsService(connection);
    }

    /**
     * 注册一个账号并返回其 ID。用户名带随机后缀，避免测试间冲突。
     */
    protected long registerUser(String username) {
        User user = userService.register(username + "-" + UUID.randomUUID().toString().substring(0, 8),
                "secret123", "secret123");
        return user.getId();
    }

    protected long registerAdmin(String username) throws Exception {
        User user = userService.register(username + "-" + UUID.randomUUID().toString().substring(0, 8),
                "secret123", "secret123");
        user.setRole(User.ROLE_ADMIN);
        new SqliteUserDAO(connection).update(user);
        return user.getId();
    }

    /**
     * 发布一件物品并返回其 ID。默认分类为书籍教材（id 1），出售方式。
     */
    protected long publishItem(long sellerId, String name, long categoryId, double price) {
        Item item = itemService.publishItem(sellerId, categoryId, name, "测试物品",
                price, Item.TRADE_SALE, null, null);
        return item.getId();
    }

    /**
     * 走完整条流转：发起意向、发布者接受、发起人确认完成，返回流转 ID。
     */
    protected long completeOneTrade(long sellerId, long buyerId, long itemId) {
        Trade trade = tradeService.createTransfer(buyerId, itemId, "想要");
        tradeService.respondTransfer(sellerId, trade.getId(), true);
        tradeService.completeTransfer(buyerId, trade.getId());
        return trade.getId();
    }
}
