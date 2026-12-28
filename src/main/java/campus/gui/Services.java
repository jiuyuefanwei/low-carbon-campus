package campus.gui;

import campus.common.DatabaseManager;
import campus.item.CategoryService;
import campus.item.ItemService;
import campus.stats.StatsService;
import campus.transfer.ConversationService;
import campus.transfer.ReviewService;
import campus.transfer.TradeService;
import campus.user.UserService;

import java.sql.Connection;

/**
 * 界面共用的业务入口。连接来自 DatabaseManager 单例。
 */
public final class Services {

    private static Services instance;

    private final UserService users;
    private final ItemService items;
    private final CategoryService categories;
    private final TradeService trades;
    private final ConversationService messages;
    private final ReviewService reviews;
    private final StatsService stats;

    private Services(Connection connection) {
        this.users = new UserService(connection);
        this.items = new ItemService(connection);
        this.categories = new CategoryService(connection);
        this.trades = new TradeService(connection);
        this.messages = new ConversationService(connection);
        this.reviews = new ReviewService(connection);
        this.stats = new StatsService(connection);
    }

    public static synchronized Services get() {
        if (instance == null) {
            instance = new Services(DatabaseManager.getInstance().getConnection());
        }
        return instance;
    }

    public static synchronized void reset() {
        instance = null;
    }

    public UserService users() {
        return users;
    }

    public ItemService items() {
        return items;
    }

    public CategoryService categories() {
        return categories;
    }

    public TradeService trades() {
        return trades;
    }

    public ReviewService reviews() {
        return reviews;
    }

    public ConversationService messages() {
        return messages;
    }

    public StatsService stats() {
        return stats;
    }
}
