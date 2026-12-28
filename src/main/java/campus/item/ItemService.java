package campus.item;

import campus.common.BusinessException;
import campus.common.OperationLogger;
import campus.common.Transactions;
import campus.transfer.SqliteTradeDAO;
import campus.transfer.Trade;
import campus.transfer.TradeDAO;
import campus.user.Admins;
import campus.user.SqliteUserDAO;
import campus.user.User;
import campus.user.UserDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 物品业务。发布、修改、下架、检索和收藏的校验都在这里，
 * 下架需要发布者本人或管理员权限。
 */
public class ItemService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final List<String> TRADE_TYPES = Arrays.asList(
            Item.TRADE_SALE, Item.TRADE_EXCHANGE, Item.TRADE_FREE);

    private final Connection connection;
    private final ItemDAO itemDAO;
    private final CategoryDAO categoryDAO;
    private final FavoriteDAO favoriteDAO;
    private final UserDAO userDAO;
    private final TradeDAO tradeDAO;

    public ItemService(Connection connection) {
        this.connection = connection;
        this.itemDAO = new SqliteItemDAO(connection);
        this.categoryDAO = new SqliteCategoryDAO(connection);
        this.favoriteDAO = new SqliteFavoriteDAO(connection);
        this.userDAO = new SqliteUserDAO(connection);
        this.tradeDAO = new SqliteTradeDAO(connection);
    }

    /**
     * 发布闲置物品。名称必填、价格非负（未填按 0）、分类必须已启用、交易方式合法。
     */
    public Item publishItem(long sellerId, long categoryId, String name, String description,
                            Double expectedPrice, String tradeType, String tags, String imagePath) {
        Item item = new Item();
        item.setSellerId(sellerId);
        item.setCategoryId(categoryId);
        item.setName(name);
        item.setDescription(description);
        item.setExpectedPrice(expectedPrice == null ? 0.0 : expectedPrice);
        item.setTradeType(tradeType);
        item.setTags(tags);
        item.setImagePath(imagePath);
        validate(item);
        try {
            itemDAO.insert(item);
            return item;
        } catch (SQLException e) {
            throw new BusinessException("发布失败，请稍后重试", e);
        }
    }

    /**
     * 修改已发布的物品。仅发布者本人可修改，已成交或已下架的物品不能再改。
     */
    public void updateItem(long operatorId, Item changes) {
        if (changes == null || changes.getId() == null) {
            throw new BusinessException("要修改的物品不存在");
        }
        try {
            Item stored = itemDAO.findById(changes.getId());
            if (stored == null) {
                throw new BusinessException("要修改的物品不存在");
            }
            if (!stored.getSellerId().equals(operatorId)) {
                throw new BusinessException("只能修改自己发布的物品");
            }
            if (Item.STATUS_COMPLETED.equals(stored.getStatus())
                    || Item.STATUS_OFFLINE.equals(stored.getStatus())) {
                throw new BusinessException("已成交或已下架的物品不能修改");
            }
            changes.setSellerId(stored.getSellerId());
            changes.setStatus(stored.getStatus());
            changes.setTakenDownAt(stored.getTakenDownAt());
            if (changes.getExpectedPrice() == null) {
                changes.setExpectedPrice(0.0);
            }
            validate(changes);
            itemDAO.update(changes);
        } catch (SQLException e) {
            throw new BusinessException("保存修改失败", e);
        }
    }

    /**
     * 下架物品。仅发布者本人或管理员可下架，已成交的物品不能下架。
     */
    public void withdrawItem(long operatorId, long itemId) {
        try {
            Item item = itemDAO.findById(itemId);
            if (item == null) {
                throw new BusinessException("物品不存在");
            }
            User operator = userDAO.findById(operatorId);
            boolean isSeller = item.getSellerId().equals(operatorId);
            boolean isAdmin = operator != null && User.ROLE_ADMIN.equals(operator.getRole());
            if (!isSeller && !isAdmin) {
                throw new BusinessException("只有发布者本人或管理员可以下架物品");
            }
            if (Item.STATUS_COMPLETED.equals(item.getStatus())) {
                throw new BusinessException("已成交的物品不能下架");
            }
            if (Item.STATUS_OFFLINE.equals(item.getStatus())) {
                throw new BusinessException("物品已经下架了");
            }
            Transactions.run(connection, () -> {
                item.setStatus(Item.STATUS_OFFLINE);
                item.setTakenDownAt(LocalDateTime.now().format(TIME_FORMAT));
                itemDAO.update(item);
                for (Trade trade : tradeDAO.findByItemId(itemId)) {
                    if (Trade.STATUS_PENDING.equals(trade.getStatus())
                            || Trade.STATUS_ACCEPTED.equals(trade.getStatus())) {
                        trade.setStatus(Trade.STATUS_CANCELLED);
                        tradeDAO.update(trade);
                    }
                }
                return null;
            });
            if (isAdmin) {
                OperationLogger.getInstance().admin("违规下架", item.getName());
            }
        } catch (SQLException e) {
            throw new BusinessException("下架失败，请稍后重试", e);
        }
    }

    /**
     * 管理员查看全部物品，用于违规下架。不默认过滤状态。
     */
    public List<Item> listAllItems(long adminId) {
        try {
            Admins.require(userDAO, adminId);
            return itemDAO.findByCondition(new ItemQuery());
        } catch (SQLException e) {
            throw new BusinessException("查询物品失败", e);
        }
    }

    /**
     * 检索物品。关键词、分类、价格区间可以组合；未指定状态时默认只看在架物品。
     */
    public List<Item> searchItem(ItemQuery query) {
        ItemQuery condition = query == null ? new ItemQuery() : query;
        if (condition.getMinPrice() != null && condition.getMinPrice() < 0) {
            throw new BusinessException("最低价不能为负数");
        }
        if (condition.getMaxPrice() != null && condition.getMaxPrice() < 0) {
            throw new BusinessException("最高价不能为负数");
        }
        if (condition.getMinPrice() != null && condition.getMaxPrice() != null
                && condition.getMinPrice() > condition.getMaxPrice()) {
            throw new BusinessException("最低价不能高于最高价");
        }
        if (condition.getStatus() == null || condition.getStatus().trim().isEmpty()) {
            condition.setStatus(Item.STATUS_AVAILABLE);
        }
        try {
            return itemDAO.findByCondition(condition);
        } catch (SQLException e) {
            throw new BusinessException("检索失败，请稍后重试", e);
        }
    }

    /**
     * 收藏物品。同一用户对同一物品只能收藏一次。
     */
    public void collectItem(long userId, long itemId) {
        try {
            if (itemDAO.findById(itemId) == null) {
                throw new BusinessException("物品不存在");
            }
            if (favoriteDAO.findByUserAndItem(userId, itemId) != null) {
                throw new BusinessException("已经收藏过该物品了");
            }
            Favorite favorite = new Favorite();
            favorite.setUserId(userId);
            favorite.setItemId(itemId);
            favoriteDAO.insert(favorite);
        } catch (SQLException e) {
            throw new BusinessException("收藏失败，请稍后重试", e);
        }
    }

    public void cancelCollect(long userId, long itemId) {
        try {
            if (favoriteDAO.findByUserAndItem(userId, itemId) == null) {
                throw new BusinessException("还没有收藏该物品");
            }
            favoriteDAO.delete(userId, itemId);
        } catch (SQLException e) {
            throw new BusinessException("取消收藏失败，请稍后重试", e);
        }
    }

    public List<Item> listMyItem(long userId) {
        ItemQuery query = new ItemQuery();
        query.setSellerId(userId);
        try {
            return itemDAO.findByCondition(query);
        } catch (SQLException e) {
            throw new BusinessException("查询我的发布失败", e);
        }
    }

    public List<Category> listActiveCategories() {
        try {
            return categoryDAO.findActive();
        } catch (SQLException e) {
            throw new BusinessException("查询分类失败", e);
        }
    }

    public Item getItem(long itemId) {
        try {
            Item item = itemDAO.findById(itemId);
            if (item == null) {
                throw new BusinessException("物品不存在");
            }
            return item;
        } catch (SQLException e) {
            throw new BusinessException("查询物品失败", e);
        }
    }

    public Category getCategory(long categoryId) {
        try {
            return categoryDAO.findById(categoryId);
        } catch (SQLException e) {
            throw new BusinessException("查询分类失败", e);
        }
    }

    public boolean isCollected(long userId, long itemId) {
        try {
            return favoriteDAO.findByUserAndItem(userId, itemId) != null;
        } catch (SQLException e) {
            throw new BusinessException("查询收藏失败", e);
        }
    }

    public List<Item> listMyCollect(long userId) {
        try {
            List<Item> items = new ArrayList<>();
            for (Favorite favorite : favoriteDAO.findByUserId(userId)) {
                Item item = itemDAO.findById(favorite.getItemId());
                if (item != null) {
                    items.add(item);
                }
            }
            return items;
        } catch (SQLException e) {
            throw new BusinessException("查询我的收藏失败", e);
        }
    }

    private void validate(Item item) {
        if (item.getName() == null || item.getName().trim().isEmpty()) {
            throw new BusinessException("物品名称不能为空");
        }
        item.setName(item.getName().trim());
        if (item.getExpectedPrice() != null && item.getExpectedPrice() < 0) {
            throw new BusinessException("物品价格不能为负数");
        }
        if (!TRADE_TYPES.contains(item.getTradeType())) {
            throw new BusinessException("交易方式只能是出售、交换或赠送");
        }
        try {
            Category category = categoryDAO.findById(item.getCategoryId());
            if (category == null || !Boolean.TRUE.equals(category.getIsActive())) {
                throw new BusinessException("请选择有效的物品分类");
            }
        } catch (SQLException e) {
            throw new BusinessException("校验分类失败", e);
        }
    }
}
