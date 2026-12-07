package campus.transfer;

import campus.common.BusinessException;
import campus.common.Transactions;
import campus.item.Category;
import campus.item.CategoryDAO;
import campus.item.Item;
import campus.item.ItemDAO;
import campus.item.SqliteCategoryDAO;
import campus.item.SqliteItemDAO;
import campus.user.SqliteUserDAO;
import campus.user.User;
import campus.user.UserDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 流转业务。发起意向、发布者接受或拒绝、发起人确认完成、取消，
 * 跨表的状态同步在事务中完成，失败全部回滚。
 */
public class TradeService {

    private final Connection connection;
    private final TradeDAO tradeDAO;
    private final ItemDAO itemDAO;
    private final CategoryDAO categoryDAO;
    private final UserDAO userDAO;

    public TradeService(Connection connection) {
        this.connection = connection;
        this.tradeDAO = new SqliteTradeDAO(connection);
        this.itemDAO = new SqliteItemDAO(connection);
        this.categoryDAO = new SqliteCategoryDAO(connection);
        this.userDAO = new SqliteUserDAO(connection);
    }

    /**
     * 发起流转意向。只有在架物品可以发起，不能对自己的物品发起，
     * 同一物品同一时刻只能有一条进行中的意向。
     * 写入流转记录和把物品改为流转处理中在同一事务中完成。
     */
    public Trade createTransfer(long initiatorId, long itemId, String message) {
        try {
            Item item = itemDAO.findById(itemId);
            if (item == null) {
                throw new BusinessException("物品不存在");
            }
            if (!Item.STATUS_AVAILABLE.equals(item.getStatus())) {
                throw new BusinessException("物品当前不在架，不能发起流转意向");
            }
            if (item.getSellerId().equals(initiatorId)) {
                throw new BusinessException("不能对自己发布的物品发起流转意向");
            }
            for (Trade existing : tradeDAO.findByItemId(itemId)) {
                if (Trade.STATUS_PENDING.equals(existing.getStatus())
                        || Trade.STATUS_ACCEPTED.equals(existing.getStatus())) {
                    throw new BusinessException("该物品已有进行中的流转意向");
                }
            }
            return Transactions.run(connection, () -> {
                Trade trade = new Trade();
                trade.setItemId(itemId);
                trade.setInitiatorId(initiatorId);
                trade.setOwnerId(item.getSellerId());
                trade.setTradeType(item.getTradeType());
                trade.setMessage(message);
                tradeDAO.insert(trade);
                itemDAO.updateStatus(itemId, Item.STATUS_RESERVED);
                return trade;
            });
        } catch (SQLException e) {
            throw new BusinessException("发起流转失败，请稍后重试", e);
        }
    }

    /**
     * 发布者处理意向：接受或拒绝。拒绝后物品恢复在架。
     */
    public void respondTransfer(long ownerId, long tradeId, boolean accept) {
        try {
            Trade trade = mustFind(tradeId);
            if (!Trade.STATUS_PENDING.equals(trade.getStatus())) {
                throw new BusinessException("该意向已被处理过");
            }
            if (!trade.getOwnerId().equals(ownerId)) {
                throw new BusinessException("只有物品发布者可以处理流转意向");
            }
            if (accept) {
                trade.setStatus(Trade.STATUS_ACCEPTED);
                tradeDAO.update(trade);
            } else {
                Transactions.run(connection, () -> {
                    trade.setStatus(Trade.STATUS_REJECTED);
                    tradeDAO.update(trade);
                    restoreItemIfReserved(trade.getItemId());
                    return null;
                });
            }
        } catch (SQLException e) {
            throw new BusinessException("处理流转意向失败，请稍后重试", e);
        }
    }

    /**
     * 发起人确认完成。流转和物品都改为已完成，写入完成时间，
     * 并按物品类别的减排系数记录本次减排估算值，两步在同一事务中完成。
     */
    public void completeTransfer(long initiatorId, long tradeId) {
        try {
            Trade trade = mustFind(tradeId);
            if (!trade.getInitiatorId().equals(initiatorId)) {
                throw new BusinessException("只有流转发起人可以确认完成");
            }
            if (!Trade.STATUS_ACCEPTED.equals(trade.getStatus())) {
                throw new BusinessException("意向未被接受，不能确认完成");
            }
            Item item = itemDAO.findById(trade.getItemId());
            Category category = categoryDAO.findById(item.getCategoryId());
            double carbonReduction = category == null || category.getCarbonFactor() == null
                    ? 0.0 : category.getCarbonFactor();
            Transactions.run(connection, () -> {
                tradeDAO.complete(tradeId, carbonReduction);
                itemDAO.updateStatus(trade.getItemId(), Item.STATUS_COMPLETED);
                return null;
            });
        } catch (SQLException e) {
            throw new BusinessException("确认完成失败，请稍后重试", e);
        }
    }

    /**
     * 取消流转意向。发起人、物品所有者、管理员都可以取消；
     * 取消后物品尚未成交的恢复为在架。
     */
    public void cancelTransfer(long operatorId, long tradeId) {
        try {
            Trade trade = mustFind(tradeId);
            if (!Trade.STATUS_PENDING.equals(trade.getStatus())
                    && !Trade.STATUS_ACCEPTED.equals(trade.getStatus())) {
                throw new BusinessException("当前状态的流转不能取消");
            }
            User operator = userDAO.findById(operatorId);
            boolean isParty = trade.getInitiatorId().equals(operatorId) || trade.getOwnerId().equals(operatorId);
            boolean isAdmin = operator != null && User.ROLE_ADMIN.equals(operator.getRole());
            if (!isParty && !isAdmin) {
                throw new BusinessException("只有流转双方或管理员可以取消流转");
            }
            Transactions.run(connection, () -> {
                trade.setStatus(Trade.STATUS_CANCELLED);
                tradeDAO.update(trade);
                restoreItemIfReserved(trade.getItemId());
                return null;
            });
        } catch (SQLException e) {
            throw new BusinessException("取消流转失败，请稍后重试", e);
        }
    }

    /**
     * 查询和自己相关的流转记录（作为发起人或物品所有者）。
     */
    public List<Trade> listMyTransfer(long userId) {
        try {
            return tradeDAO.findByUserId(userId);
        } catch (SQLException e) {
            throw new BusinessException("查询流转记录失败", e);
        }
    }

    private Trade mustFind(long tradeId) throws SQLException {
        Trade trade = tradeDAO.findById(tradeId);
        if (trade == null) {
            throw new BusinessException("流转记录不存在");
        }
        return trade;
    }

    private void restoreItemIfReserved(long itemId) throws SQLException {
        Item item = itemDAO.findById(itemId);
        if (item != null && Item.STATUS_RESERVED.equals(item.getStatus())) {
            itemDAO.updateStatus(itemId, Item.STATUS_AVAILABLE);
        }
    }
}
