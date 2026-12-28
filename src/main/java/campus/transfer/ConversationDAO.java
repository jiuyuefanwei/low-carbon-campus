package campus.transfer;

import java.sql.SQLException;
import java.util.List;

public interface ConversationDAO {

    Conversation findById(long id) throws SQLException;

    Conversation findByItemAndBuyer(long itemId, long buyerId) throws SQLException;

    Conversation insert(Conversation conversation) throws SQLException;

    /**
     * 有新消息时把会话顶到列表最前。
     */
    void touch(long conversationId, String at) throws SQLException;

    /**
     * 当前用户参与的所有会话，按最近消息时间倒序。
     */
    List<ConversationSummary> listSummaries(long userId) throws SQLException;

    List<ConversationMessage> findMessages(long conversationId) throws SQLException;

    List<ConversationMessage> findMessagesAfter(long conversationId, long afterId) throws SQLException;

    ConversationMessage insertMessage(ConversationMessage message) throws SQLException;

    int markRead(long conversationId, long readerId, String at) throws SQLException;

    int unreadTotal(long userId) throws SQLException;

    int unreadOf(long conversationId, long userId) throws SQLException;
}