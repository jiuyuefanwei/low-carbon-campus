package campus.transfer;

import campus.jdbc.Jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class SqliteConversationDAO implements ConversationDAO {

    private final Connection connection;

    public SqliteConversationDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public Conversation findById(long id) throws SQLException {
        String sql = "SELECT * FROM conversation WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        }
    }

    @Override
    public Conversation findByItemAndBuyer(long itemId, long buyerId) throws SQLException {
        String sql = "SELECT * FROM conversation WHERE item_id = ? AND buyer_id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, itemId, buyerId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? map(resultSet) : null;
            }
        }
    }

    @Override
    public Conversation insert(Conversation conversation) throws SQLException {
        String sql = "INSERT INTO conversation (item_id, buyer_id, seller_id, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Jdbc.bind(statement, conversation.getItemId(), conversation.getBuyerId(), conversation.getSellerId(),
                    conversation.getCreatedAt(), conversation.getUpdatedAt());
            statement.executeUpdate();
            conversation.setId(Jdbc.generatedId(statement));
        }
        return conversation;
    }

    @Override
    public void touch(long conversationId, String at) throws SQLException {
        String sql = "UPDATE conversation SET updated_at = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, at, conversationId);
            statement.executeUpdate();
        }
    }

    @Override
    public List<ConversationSummary> listSummaries(long userId) throws SQLException {
        String sql = "SELECT c.id AS cid, c.item_id AS item_id, i.name AS item_name, "
                + "i.image_path AS item_image, i.status AS item_status, "
                + "u.id AS other_id, u.display_name AS other_name, "
                + "(SELECT m.content FROM conversation_message m WHERE m.conversation_id = c.id "
                + " ORDER BY m.id DESC LIMIT 1) AS last_content, "
                + "(SELECT m.created_at FROM conversation_message m WHERE m.conversation_id = c.id "
                + " ORDER BY m.id DESC LIMIT 1) AS last_at, "
                + "(SELECT COUNT(*) FROM conversation_message m WHERE m.conversation_id = c.id "
                + " AND m.sender_id <> ? AND m.read_at IS NULL) AS unread "
                + "FROM conversation c "
                + "JOIN item i ON i.id = c.item_id "
                + "JOIN user u ON u.id = CASE WHEN c.buyer_id = ? THEN c.seller_id ELSE c.buyer_id END "
                + "WHERE c.buyer_id = ? OR c.seller_id = ? "
                + "ORDER BY COALESCE(last_at, c.updated_at) DESC, c.id DESC";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, userId, userId, userId, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<ConversationSummary> summaries = new ArrayList<>();
                while (resultSet.next()) {
                    ConversationSummary summary = new ConversationSummary();
                    summary.setConversationId(resultSet.getLong("cid"));
                    summary.setItemId(resultSet.getLong("item_id"));
                    summary.setItemName(resultSet.getString("item_name"));
                    summary.setItemImagePath(resultSet.getString("item_image"));
                    summary.setItemStatus(resultSet.getString("item_status"));
                    summary.setOtherId(resultSet.getLong("other_id"));
                    summary.setOtherName(resultSet.getString("other_name"));
                    summary.setLastContent(resultSet.getString("last_content"));
                    summary.setLastAt(resultSet.getString("last_at"));
                    summary.setUnread(resultSet.getInt("unread"));
                    summaries.add(summary);
                }
                return summaries;
            }
        }
    }

    @Override
    public List<ConversationMessage> findMessages(long conversationId) throws SQLException {
        String sql = "SELECT * FROM conversation_message WHERE conversation_id = ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, conversationId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return messages(resultSet);
            }
        }
    }

    @Override
    public List<ConversationMessage> findMessagesAfter(long conversationId, long afterId) throws SQLException {
        String sql = "SELECT * FROM conversation_message WHERE conversation_id = ? AND id > ? ORDER BY id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, conversationId, afterId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return messages(resultSet);
            }
        }
    }

    @Override
    public ConversationMessage insertMessage(ConversationMessage message) throws SQLException {
        String sql = "INSERT INTO conversation_message (conversation_id, sender_id, content, created_at) "
                + "VALUES (?, ?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            Jdbc.bind(statement, message.getConversationId(), message.getSenderId(),
                    message.getContent(), message.getCreatedAt());
            statement.executeUpdate();
            message.setId(Jdbc.generatedId(statement));
        }
        return message;
    }

    @Override
    public int markRead(long conversationId, long readerId, String at) throws SQLException {
        String sql = "UPDATE conversation_message SET read_at = ? "
                + "WHERE conversation_id = ? AND sender_id <> ? AND read_at IS NULL";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, at, conversationId, readerId);
            return statement.executeUpdate();
        }
    }

    @Override
    public int unreadTotal(long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM conversation_message m "
                + "JOIN conversation c ON c.id = m.conversation_id "
                + "WHERE m.sender_id <> ? AND m.read_at IS NULL "
                + "AND (c.buyer_id = ? OR c.seller_id = ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, userId, userId, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    @Override
    public int unreadOf(long conversationId, long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM conversation_message "
                + "WHERE conversation_id = ? AND sender_id <> ? AND read_at IS NULL";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            Jdbc.bind(statement, conversationId, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getInt(1) : 0;
            }
        }
    }

    private List<ConversationMessage> messages(ResultSet resultSet) throws SQLException {
        List<ConversationMessage> list = new ArrayList<>();
        while (resultSet.next()) {
            ConversationMessage message = new ConversationMessage();
            message.setId(resultSet.getLong("id"));
            message.setConversationId(resultSet.getLong("conversation_id"));
            message.setSenderId(resultSet.getLong("sender_id"));
            message.setContent(resultSet.getString("content"));
            message.setCreatedAt(resultSet.getString("created_at"));
            message.setReadAt(resultSet.getString("read_at"));
            list.add(message);
        }
        return list;
    }

    private Conversation map(ResultSet resultSet) throws SQLException {
        Conversation conversation = new Conversation();
        conversation.setId(resultSet.getLong("id"));
        conversation.setItemId(resultSet.getLong("item_id"));
        conversation.setBuyerId(resultSet.getLong("buyer_id"));
        conversation.setSellerId(resultSet.getLong("seller_id"));
        conversation.setCreatedAt(resultSet.getString("created_at"));
        conversation.setUpdatedAt(resultSet.getString("updated_at"));
        return conversation;
    }
}