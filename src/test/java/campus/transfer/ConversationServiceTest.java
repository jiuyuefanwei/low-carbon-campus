package campus.transfer;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 物品会话：从详情页发起、双方可收发、第三方不可见、物品结束流转后只读。
 */
class ConversationServiceTest extends ServiceTestBase {

    private ConversationService conversations;

    @BeforeEach
    void setUp() {
        conversations = new ConversationService(connection);
    }

    @Test
    void 同一件物品重复打开返回同一条会话() {
        long sellerId = registerUser("conv-seller-a");
        long buyerId = registerUser("conv-buyer-a");
        long itemId = publishItem(sellerId, "台灯", 1L, 20.0);

        Conversation first = conversations.open(itemId, buyerId);
        Conversation again = conversations.open(itemId, buyerId);

        assertEquals(first.getId(), again.getId());
        assertEquals(sellerId, first.getSellerId().longValue());
        assertEquals(1, conversations.listMine(buyerId).size());
    }

    @Test
    void 不能和自己发起对话() {
        long sellerId = registerUser("conv-seller-b");
        long itemId = publishItem(sellerId, "教材", 1L, 10.0);

        BusinessException e = assertThrows(BusinessException.class,
                () -> conversations.open(itemId, sellerId));
        assertEquals("不能和自己发起对话", e.getMessage());
    }

    @Test
    void 双方可以收发第三方不能读写() {
        long sellerId = registerUser("conv-seller-c");
        long buyerId = registerUser("conv-buyer-c");
        long thirdId = registerUser("conv-third-c");
        long itemId = publishItem(sellerId, "羽毛球拍", 1L, 40.0);
        long conversationId = conversations.open(itemId, buyerId).getId();

        conversations.send(conversationId, buyerId, "今晚六点在图书馆门口可以吗");
        conversations.send(conversationId, sellerId, "可以，我在门口等你");

        List<ConversationMessage> list = conversations.messages(conversationId, sellerId);
        assertEquals(2, list.size());
        assertEquals("今晚六点在图书馆门口可以吗", list.get(0).getContent());
        assertEquals(buyerId, list.get(0).getSenderId().longValue());

        BusinessException read = assertThrows(BusinessException.class,
                () -> conversations.messages(conversationId, thirdId));
        assertEquals("只有会话双方可以查看这段对话", read.getMessage());
        BusinessException write = assertThrows(BusinessException.class,
                () -> conversations.send(conversationId, thirdId, "插一句"));
        assertEquals("只有会话双方可以查看这段对话", write.getMessage());
    }

    @Test
    void 物品完成流转后只能查看不能发送() {
        long sellerId = registerUser("conv-seller-d");
        long buyerId = registerUser("conv-buyer-d");
        long itemId = publishItem(sellerId, "鼠标", 1L, 30.0);
        long conversationId = conversations.open(itemId, buyerId).getId();
        conversations.send(conversationId, buyerId, "我先看看");
        completeOneTrade(sellerId, buyerId, itemId);

        BusinessException e = assertThrows(BusinessException.class,
                () -> conversations.send(conversationId, sellerId, "还在吗"));
        assertEquals("该物品已结束流转，对话只能查看", e.getMessage());
        assertEquals(1, conversations.messages(conversationId, sellerId).size());
    }

    @Test
    void 空消息和超长消息都会被拒绝() {
        long sellerId = registerUser("conv-seller-e");
        long buyerId = registerUser("conv-buyer-e");
        long itemId = publishItem(sellerId, "水杯", 1L, 5.0);
        long conversationId = conversations.open(itemId, buyerId).getId();

        BusinessException empty = assertThrows(BusinessException.class,
                () -> conversations.send(conversationId, buyerId, "   "));
        assertEquals("消息不能为空", empty.getMessage());

        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < ConversationService.MAX_LENGTH + 1; i++) {
            longText.append('字');
        }
        BusinessException tooLong = assertThrows(BusinessException.class,
                () -> conversations.send(conversationId, buyerId, longText.toString()));
        assertEquals("单条消息不能超过 200 字", tooLong.getMessage());
    }

    @Test
    void 未读数按对方消息统计且打开后清零() {
        long sellerId = registerUser("conv-seller-f");
        long buyerId = registerUser("conv-buyer-f");
        long itemId = publishItem(sellerId, "耳机", 1L, 60.0);
        long conversationId = conversations.open(itemId, buyerId).getId();

        conversations.send(conversationId, buyerId, "你好");
        conversations.send(conversationId, buyerId, "什么时候方便");

        assertEquals(2, conversations.unreadTotal(sellerId));
        assertEquals(0, conversations.unreadTotal(buyerId));

        conversations.markRead(conversationId, sellerId);
        assertEquals(0, conversations.unreadTotal(sellerId));
        assertEquals(2, conversations.messages(conversationId, sellerId).size());
    }

    @Test
    void 会话列表带对方昵称和最后一条消息并按最近消息排序() {
        long sellerId = registerUser("conv-seller-g");
        long buyerA = registerUser("conv-buyer-g1");
        long buyerB = registerUser("conv-buyer-g2");
        long firstItem = publishItem(sellerId, "高等数学", 1L, 12.0);
        long secondItem = publishItem(sellerId, "护眼台灯", 2L, 25.0);

        long firstConversation = conversations.open(firstItem, buyerA).getId();
        conversations.send(firstConversation, buyerA, "书还在吗");
        long secondConversation = conversations.open(secondItem, buyerB).getId();
        conversations.send(secondConversation, buyerB, "台灯能便宜点吗");

        List<ConversationSummary> summaries = conversations.listMine(sellerId);
        assertEquals(2, summaries.size());
        assertEquals(secondConversation, summaries.get(0).getConversationId().longValue());
        assertEquals("台灯能便宜点吗", summaries.get(0).getLastContent());
        assertTrue(summaries.get(0).getOtherName().startsWith("conv-buyer-g2"));
        assertEquals(1, summaries.get(0).getUnread());
    }
}