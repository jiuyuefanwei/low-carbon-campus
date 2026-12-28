package campus.transfer;

import campus.common.BusinessException;
import campus.item.Item;
import campus.item.ItemDAO;
import campus.item.SqliteItemDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 物品会话业务。买家从物品详情发起对话，双方约时间地点；
 * 只有会话双方能读写，物品结束流转后只读，不涉及任何站内支付。
 */
public class ConversationService {

    public static final int MAX_LENGTH = 200;

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ConversationDAO conversationDAO;
    private final ItemDAO itemDAO;

    public ConversationService(Connection connection) {
        this.conversationDAO = new SqliteConversationDAO(connection);
        this.itemDAO = new SqliteItemDAO(connection);
    }

    /**
     * 物品还在架或在流转中时可以继续约时间，已完成或已下架只能回看。
     */
    public static boolean canSend(String itemStatus) {
        return Item.STATUS_AVAILABLE.equals(itemStatus) || Item.STATUS_RESERVED.equals(itemStatus);
    }

    /**
     * 打开（必要时创建）当前买家与物品发布者的会话，重复点击返回同一条。
     */
    public Conversation open(long itemId, long buyerId) {
        try {
            Item item = itemDAO.findById(itemId);
            if (item == null) {
                throw new BusinessException("物品不存在");
            }
            if (item.getSellerId().equals(buyerId)) {
                throw new BusinessException("不能和自己发起对话");
            }
            Conversation existing = conversationDAO.findByItemAndBuyer(itemId, buyerId);
            if (existing != null) {
                return existing;
            }
            String now = LocalDateTime.now().format(TIME);
            Conversation conversation = new Conversation();
            conversation.setItemId(itemId);
            conversation.setBuyerId(buyerId);
            conversation.setSellerId(item.getSellerId());
            conversation.setCreatedAt(now);
            conversation.setUpdatedAt(now);
            try {
                return conversationDAO.insert(conversation);
            } catch (SQLException duplicate) {
                // 同一买家同时点两次时唯一键会冲突，回读已经建好的那条。
                Conversation again = conversationDAO.findByItemAndBuyer(itemId, buyerId);
                if (again != null) {
                    return again;
                }
                throw duplicate;
            }
        } catch (SQLException e) {
            throw new BusinessException("打开对话失败，请稍后重试", e);
        }
    }

    public List<ConversationSummary> listMine(long userId) {
        try {
            return conversationDAO.listSummaries(userId);
        } catch (SQLException e) {
            throw new BusinessException("读取会话列表失败", e);
        }
    }

    public List<ConversationMessage> messages(long conversationId, long viewerId) {
        try {
            mustParty(conversationId, viewerId);
            return conversationDAO.findMessages(conversationId);
        } catch (SQLException e) {
            throw new BusinessException("读取对话失败，请稍后重试", e);
        }
    }

    /**
     * 只取 id 大于 afterId 的新消息，供会话窗口轮询。
     */
    public List<ConversationMessage> messagesAfter(long conversationId, long viewerId, long afterId) {
        try {
            mustParty(conversationId, viewerId);
            return conversationDAO.findMessagesAfter(conversationId, afterId);
        } catch (SQLException e) {
            throw new BusinessException("读取对话失败，请稍后重试", e);
        }
    }

    public ConversationMessage send(long conversationId, long senderId, String content) {
        try {
            Conversation conversation = mustParty(conversationId, senderId);
            Item item = itemDAO.findById(conversation.getItemId());
            if (item == null || !canSend(item.getStatus())) {
                throw new BusinessException("该物品已结束流转，对话只能查看");
            }
            String text = content == null ? "" : content.trim();
            if (text.isEmpty()) {
                throw new BusinessException("消息不能为空");
            }
            if (text.length() > MAX_LENGTH) {
                throw new BusinessException("单条消息不能超过 " + MAX_LENGTH + " 字");
            }
            String now = LocalDateTime.now().format(TIME);
            ConversationMessage message = new ConversationMessage();
            message.setConversationId(conversationId);
            message.setSenderId(senderId);
            message.setContent(text);
            message.setCreatedAt(now);
            ConversationMessage stored = conversationDAO.insertMessage(message);
            conversationDAO.touch(conversationId, now);
            return stored;
        } catch (SQLException e) {
            throw new BusinessException("发送消息失败，请稍后重试", e);
        }
    }

    /**
     * 打开会话即把对方发来的未读消息标记为已读。
     */
    public void markRead(long conversationId, long viewerId) {
        try {
            mustParty(conversationId, viewerId);
            conversationDAO.markRead(conversationId, viewerId, LocalDateTime.now().format(TIME));
        } catch (SQLException e) {
            throw new BusinessException("更新已读状态失败", e);
        }
    }

    public int unreadTotal(long userId) {
        try {
            return conversationDAO.unreadTotal(userId);
        } catch (SQLException e) {
            throw new BusinessException("查询未读消息失败", e);
        }
    }

    private Conversation mustParty(long conversationId, long userId) throws SQLException {
        Conversation conversation = conversationDAO.findById(conversationId);
        if (conversation == null) {
            throw new BusinessException("会话不存在");
        }
        boolean party = conversation.getBuyerId().equals(userId) || conversation.getSellerId().equals(userId);
        if (!party) {
            throw new BusinessException("只有会话双方可以查看这段对话");
        }
        return conversation;
    }
}