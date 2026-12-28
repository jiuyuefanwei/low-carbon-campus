package campus.gui.panel;

import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.MainFrame;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.GhostButton;
import campus.gui.component.PrimaryButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.item.Item;
import campus.transfer.ConversationMessage;
import campus.transfer.ConversationSummary;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 「消息」：左侧会话列表，右侧对话。会话来自物品详情页的「联系卖家」，
 * 只用于约时间地点，物品结束流转后只读，不提供任何站内支付入口。
 */
public class MessagesPanel extends JPanel implements DataChangeListener {

    private static final int LIST_WIDTH = 320;
    private static final int POLL_MS = 2000;

    private final MainFrame frame;
    private final JPanel rows = new JPanel();
    private final JPanel chatHolder = new JPanel(new BorderLayout());
    private final Timer timer;
    private List<ConversationSummary> summaries;
    private long selectedId;
    private ChatView chat;

    public MessagesPanel(MainFrame frame) {
        this.frame = frame;
        setOpaque(false);
        setLayout(new BorderLayout(16, 0));
        add(listPane(), BorderLayout.WEST);
        chatHolder.setOpaque(false);
        add(chatHolder, BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        timer = new Timer(POLL_MS, e -> poll());
        timer.start();
        refresh();
    }

    /**
     * 从物品详情或流转记录进入：打开（必要时创建）会话并选中。
     */
    public void openWithSeller(long itemId) {
        try {
            long me = Session.getInstance().currentUser().getId();
            long conversationId = Services.get().messages().open(itemId, me).getId();
            refresh(conversationId);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    public void openConversation(long conversationId) {
        refresh(conversationId);
    }

    /**
     * 只刷新左侧列表，不打断正在输入的对话。
     */
    public void refresh() {
        refresh(selectedId);
    }

    private void refresh(long selectId) {
        try {
            long me = Session.getInstance().currentUser().getId();
            summaries = Services.get().messages().listMine(me);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
            return;
        }
        rebuildRows();
        ConversationSummary picked = null;
        for (ConversationSummary summary : summaries) {
            if (summary.getConversationId().longValue() == selectId) {
                picked = summary;
                break;
            }
        }
        if (picked == null && !summaries.isEmpty()) {
            picked = summaries.get(0);
        }
        if (picked == null) {
            selectedId = 0;
            chat = null;
            chatHolder.removeAll();
            chatHolder.add(placeholder("还没有会话", "在物品详情页点「联系卖家」即可开始沟通"), BorderLayout.CENTER);
            chatHolder.revalidate();
            chatHolder.repaint();
            frame.refreshMessagesBadge();
            return;
        }
        selectedId = picked.getConversationId();
        if (chat == null || !chat.conversationId.equals(selectedId)) {
            chat = new ChatView(picked);
            chatHolder.removeAll();
            chatHolder.add(chat, BorderLayout.CENTER);
            chatHolder.revalidate();
            chat.repaint();
        }
        markSelected();
        frame.refreshMessagesBadge();
    }

    private JPanel listPane() {
        RoundedPanel pane = Shell.paper(16);
        pane.setPreferredSize(new Dimension(LIST_WIDTH, 480));
        pane.setMinimumSize(new Dimension(LIST_WIDTH, 200));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Shell.h3("消息"), BorderLayout.WEST);
        JLabel total = Shell.meta("按最近消息排序");
        head.add(total, BorderLayout.EAST);
        pane.add(head, BorderLayout.NORTH);

        rows.setOpaque(false);
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        JScrollPane scroll = Shell.scroll(rows);
        scroll.setBorder(UiTheme.pad(8, 0, 0, 0));
        pane.add(scroll, BorderLayout.CENTER);
        return pane;
    }

    private void rebuildRows() {
        rows.removeAll();
        if (summaries == null || summaries.isEmpty()) {
            rows.add(Box.createVerticalStrut(8));
            rows.add(Shell.empty("还没有会话", "在物品详情页点「联系卖家」"));
        }
        for (ConversationSummary summary : summaries) {
            rows.add(new ConversationRow(summary));
            rows.add(Box.createVerticalStrut(2));
        }
        rows.add(Box.createVerticalGlue());
        rows.revalidate();
        rows.repaint();
    }

    private void markSelected() {
        for (java.awt.Component component : rows.getComponents()) {
            if (component instanceof ConversationRow) {
                ((ConversationRow) component).markSelected();
            }
        }
        rows.repaint();
    }

    private JPanel placeholder(String title, String hint) {
        return Shell.empty(title, hint);
    }

    private void poll() {
        if (chat == null || !chat.isShowing()) {
            return;
        }
        chat.pull();
    }

    @Override
    public void onDataChanged(String event) {
        if (DataChangeBus.ITEMS.equals(event) || DataChangeBus.TRADES.equals(event)
                || DataChangeBus.ALL.equals(event)) {
            refresh();
        }
    }

    /**
     * 左侧一条会话：头像、对方昵称、物品与最后一条消息、时间、未读角标。
     */
    private final class ConversationRow extends JPanel {

        private final ConversationSummary summary;
        private boolean selected;
        private boolean hover;

        private ConversationRow(ConversationSummary summary) {
            this.summary = summary;
            setOpaque(false);
            setLayout(new BorderLayout(10, 0));
            setBorder(UiTheme.pad(9, 10, 9, 10));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 74));
            setPreferredSize(new Dimension(LIST_WIDTH - 32, 74));

            add(new Avatar(Shell.firstChar(summary.getOtherName())), BorderLayout.WEST);

            JPanel text = new JPanel();
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.setOpaque(false);
            JLabel name = new JLabel(summary.getOtherName());
            name.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            name.setForeground(UiTheme.INK);
            name.setAlignmentX(LEFT_ALIGNMENT);
            text.add(name);
            text.add(Box.createVerticalStrut(3));
            String preview = summary.getLastContent() == null ? "还没有消息"
                    : shortText(summary.getLastContent().replace('\n', ' '), 18);
            JLabel line = Shell.meta(preview);
            line.setAlignmentX(LEFT_ALIGNMENT);
            text.add(line);
            add(text, BorderLayout.CENTER);

            JPanel side = new JPanel();
            side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
            side.setOpaque(false);
            JLabel time = Shell.meta(clock(summary.getLastAt()));
            time.setAlignmentX(RIGHT_ALIGNMENT);
            side.add(time);
            if (summary.getUnread() > 0) {
                side.add(Box.createVerticalStrut(4));
                Badge badge = new Badge(summary.getUnread());
                badge.setAlignmentX(RIGHT_ALIGNMENT);
                side.add(badge);
            }
            add(side, BorderLayout.EAST);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseClicked(MouseEvent e) {
                    if (selectedId == summary.getConversationId()) {
                        return;
                    }
                    selectedId = summary.getConversationId();
                    chat = new ChatView(summary);
                    chatHolder.removeAll();
                    chatHolder.add(chat, BorderLayout.CENTER);
                    chatHolder.revalidate();
                    chatHolder.repaint();
                    markSelected();
                }
            });
        }

        private void markSelected() {
            selected = selectedId == summary.getConversationId();
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                g2.setColor(UiTheme.TINT);
            } else if (hover) {
                g2.setColor(UiTheme.HOVER);
            } else {
                g2.setColor(UiTheme.PAPER);
            }
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * 右侧对话区：物品与对方信息、消息气泡、输入框。
     */
    private final class ChatView extends JPanel {

        private final Long conversationId;
        private final ConversationSummary summary;
        private final JPanel bubbles = new BubbleList();
        private final JTextArea input = new JTextArea(2, 16);
        private final PrimaryButton send = new PrimaryButton("发送");
        private final JScrollPane scroll;
        private final boolean readOnly;
        private long lastId;

        private ChatView(ConversationSummary summary) {
            this.summary = summary;
            this.conversationId = summary.getConversationId();
            this.readOnly = !campus.transfer.ConversationService.canSend(summary.getItemStatus());
            setOpaque(false);
            setLayout(new BorderLayout());

            RoundedPanel card = Shell.paper(0);
            card.setLayout(new BorderLayout());
            card.add(header(), BorderLayout.NORTH);

            bubbles.setOpaque(false);
            bubbles.setLayout(new BoxLayout(bubbles, BoxLayout.Y_AXIS));
            bubbles.add(Box.createVerticalGlue());
            scroll = Shell.scroll(bubbles);
            scroll.getViewport().setBackground(UiTheme.PAPER);
            scroll.setBorder(UiTheme.pad(12, 16, 6, 16));
            card.add(scroll, BorderLayout.CENTER);
            card.add(composer(), BorderLayout.SOUTH);
            add(card, BorderLayout.CENTER);

            send.addActionListener(e -> submit());
            input.addKeyListener(new java.awt.event.KeyAdapter() {
                @Override
                public void keyPressed(java.awt.event.KeyEvent e) {
                    if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ENTER && !e.isShiftDown()) {
                        e.consume();
                        submit();
                    }
                }
            });
            loadAll();
        }

        private JPanel header() {
            JPanel head = new JPanel(new BorderLayout(12, 0));
            head.setOpaque(false);
            head.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE),
                    UiTheme.pad(14, 16, 12, 16)));

            JPanel stack = new JPanel();
            stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
            stack.setOpaque(false);
            JLabel title = new JLabel(summary.getItemName());
            title.setFont(UiTheme.font(Font.BOLD, UiTheme.SECTION));
            title.setForeground(UiTheme.INK);
            title.setAlignmentX(LEFT_ALIGNMENT);
            stack.add(title);
            stack.add(Box.createVerticalStrut(4));
            JLabel meta = Shell.meta("对方 " + summary.getOtherName() + " · " + Labels.itemStatus(summary.getItemStatus()));
            meta.setAlignmentX(LEFT_ALIGNMENT);
            stack.add(meta);
            stack.add(Box.createVerticalStrut(4));
            JLabel hint;
            if (readOnly) {
                hint = Shell.meta("该物品已结束流转，对话只能查看");
            } else {
                hint = new JLabel("约好时间地点后线下当面交接，请勿在线转账");
                hint.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
                hint.setForeground(UiTheme.TAG_GOLD_FG);
            }
            hint.setAlignmentX(LEFT_ALIGNMENT);
            stack.add(hint);
            head.add(stack, BorderLayout.CENTER);

            GhostButton view = new GhostButton("查看物品");
            view.addActionListener(e -> {
                Item item = Services.get().items().getItem(summary.getItemId());
                if (item != null) {
                    frame.openDetail(item);
                }
            });
            JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            right.setOpaque(false);
            right.add(view);
            head.add(right, BorderLayout.EAST);
            return head;
        }

        private JPanel composer() {
            input.setLineWrap(true);
            input.setWrapStyleWord(true);
            input.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            input.setForeground(UiTheme.INK);
            input.setBackground(readOnly ? UiTheme.HOVER : UiTheme.PAPER);
            input.setBorder(UiTheme.pad(6, 8, 6, 8));
            input.setEnabled(!readOnly);

            JScrollPane box = new JScrollPane(input);
            box.setBorder(BorderFactory.createLineBorder(UiTheme.LINE));
            box.setPreferredSize(new Dimension(200, 62));
            box.getVerticalScrollBar().setUnitIncrement(16);

            send.setPreferredSize(new Dimension(76, 40));
            send.setEnabled(!readOnly);

            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.setOpaque(false);
            row.add(box, BorderLayout.CENTER);
            row.add(send, BorderLayout.EAST);

            JPanel panel = new JPanel(new BorderLayout());
            panel.setOpaque(false);
            panel.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.LINE),
                    UiTheme.pad(12, 16, 14, 16)));
            panel.add(row, BorderLayout.CENTER);
            return panel;
        }

        private void submit() {
            if (readOnly) {
                return;
            }
            String content = input.getText();
            if (content == null || content.trim().isEmpty()) {
                return;
            }
            try {
                Services.get().messages().send(conversationId, Session.getInstance().currentUser().getId(), content);
                input.setText("");
                pull();
                refresh();
            } catch (RuntimeException ex) {
                Ui.handle(this, ex);
            }
        }

        private void loadAll() {
            try {
                long me = Session.getInstance().currentUser().getId();
                List<ConversationMessage> list = Services.get().messages().messages(conversationId, me);
                for (ConversationMessage message : list) {
                    append(message);
                    lastId = Math.max(lastId, message.getId());
                }
                if (list.isEmpty()) {
                    bubbles.add(Box.createVerticalStrut(18));
                    bubbles.add(Shell.meta("还没有消息，先问一句吧"));
                }
                Services.get().messages().markRead(conversationId, me);
                revalidate();
                toBottom();
            } catch (RuntimeException ex) {
                Ui.handle(this, ex);
            }
        }

        private void pull() {
            try {
                long me = Session.getInstance().currentUser().getId();
                List<ConversationMessage> list = Services.get().messages().messagesAfter(conversationId, me, lastId);
                if (list.isEmpty()) {
                    return;
                }
                if (lastId == 0) {
                    bubbles.removeAll();
                    bubbles.add(Box.createVerticalGlue());
                }
                for (ConversationMessage message : list) {
                    append(message);
                    lastId = Math.max(lastId, message.getId());
                }
                Services.get().messages().markRead(conversationId, me);
                revalidate();
                toBottom();
                frame.refreshMessagesBadge();
            } catch (RuntimeException ignored) {
                // 轮询失败不打扰输入，下一次定时器会重试。
            }
        }

        private void append(ConversationMessage message) {
            boolean mine = message.getSenderId().equals(Session.getInstance().currentUser().getId());
            RoundedPanel bubble = new RoundedPanel(mine ? UiTheme.TINT : UiTheme.HOVER, 10);
            bubble.setLayout(new BorderLayout());
            bubble.setBorder(UiTheme.pad(8, 12, 8, 12));
            JLabel text = bubbleText(message.getContent());
            text.setForeground(UiTheme.INK);
            bubble.add(text, BorderLayout.CENTER);

            JPanel column = new JPanel();
            column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
            column.setOpaque(false);
            bubble.setAlignmentX(mine ? RIGHT_ALIGNMENT : LEFT_ALIGNMENT);
            column.add(bubble);
            column.add(Box.createVerticalStrut(3));
            JLabel time = Shell.meta(clock(message.getCreatedAt()));
            time.setAlignmentX(mine ? RIGHT_ALIGNMENT : LEFT_ALIGNMENT);
            column.add(time);

            JPanel row = new JPanel(new FlowLayout(mine ? FlowLayout.RIGHT : FlowLayout.LEFT, 0, 0));
            row.setOpaque(false);
            row.setBorder(UiTheme.pad(3, 0, 3, 0));
            row.add(column);
            row.setAlignmentX(LEFT_ALIGNMENT);
            bubbles.add(row);
        }

        /**
         * 气泡宽度跟着内容走，短句不撑满整行，超过上限自动换行。
         */
        private JLabel bubbleText(String content) {
            Font font = UiTheme.font(Font.PLAIN, UiTheme.BODY);
            FontMetrics metrics = getFontMetrics(font);
            String text = content == null ? "" : content;
            int widest = 0;
            for (String line : text.split("\n")) {
                widest = Math.max(widest, metrics.stringWidth(line));
            }
            int width = Math.min(280, Math.max(36, widest + 2));
            JLabel label = new JLabel("<html><div style='width:" + width + "px'>" + html(text) + "</div></html>");
            label.setFont(font);
            return label;
        }

        private void toBottom() {
            SwingUtilities.invokeLater(() -> {
                JScrollBar bar = scroll.getVerticalScrollBar();
                bar.setValue(bar.getMaximum());
            });
        }
    }

    /**
     * 消息区：内容不满一屏时贴底显示，多了以后从底部往上滚。
     */
    private static final class BubbleList extends JPanel implements javax.swing.Scrollable {

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 140;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof javax.swing.JViewport
                    && getPreferredSize().height < getParent().getHeight();
        }
    }

    /**
     * 会话列表预览：过长截断，避免撑破一行。
     */
    private static String shortText(String text, int max) {
        String value = text == null ? "" : text.trim();
        return value.length() > max ? value.substring(0, max) + "…" : value;
    }

    /**
     * 会话头像：主色浅底圆形加对方昵称首字。
     */
    private static final class Avatar extends JPanel {

        private final String mark;

        private Avatar(String mark) {
            this.mark = mark;
            setOpaque(false);
            setPreferredSize(new Dimension(40, 40));
            setMinimumSize(new Dimension(40, 40));
            setMaximumSize(new Dimension(40, 40));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.TINT);
            g2.fillOval(0, 0, 38, 38);
            g2.setColor(UiTheme.PRIMARY);
            g2.setFont(UiTheme.font(Font.BOLD, 15));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(mark, (38 - fm.stringWidth(mark)) / 2, (38 - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    /**
     * 未读角标。
     */
    private static final class Badge extends JLabel {

        private Badge(int count) {
            super(count > 99 ? "99+" : String.valueOf(count));
            setOpaque(false);
            setForeground(Color.WHITE);
            setFont(UiTheme.font(Font.BOLD, 11));
            setHorizontalAlignment(CENTER);
            setPreferredSize(new Dimension(count > 9 ? 30 : 20, 18));
            setMinimumSize(new Dimension(count > 9 ? 30 : 20, 18));
            setMaximumSize(new Dimension(count > 9 ? 30 : 20, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.DANGER);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * 消息时间：当天只显示时分，跨天显示月-日。
     */
    private static String clock(String at) {
        if (at == null || at.length() < 16) {
            return "";
        }
        String day = at.substring(0, 10);
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        return day.equals(today) ? at.substring(11, 16) : at.substring(5, 10);
    }

    private static String html(String content) {
        String text = content == null ? "" : content;
        text = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return text.replace("\n", "<br>");
    }
}