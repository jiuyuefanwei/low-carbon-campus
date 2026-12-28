package campus.gui.panel;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.MainFrame;
import campus.gui.ReviewDialog;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.GhostButton;
import campus.gui.component.PrimaryButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.SegmentBar;
import campus.gui.component.Shell;
import campus.item.Item;
import campus.transfer.ConversationSummary;
import campus.transfer.Trade;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 「流转记录」：先按我发起的 / 我收到的筛选，再按进行中 / 已完成分段。
 */
public class TradePanel extends JPanel implements DataChangeListener, SegmentBar.Host {

    private static final String ALL = "all";
    private static final String SENT = "sent";
    private static final String RECEIVED = "received";

    private final MainFrame frame;
    private final JPanel list = new JPanel();
    private final JPanel body = new JPanel(new java.awt.CardLayout());
    private final JPanel emptyBox = new JPanel(new BorderLayout());
    private final SegmentBar segment;
    private final Chip allChip = new Chip("全部");
    private final Chip sentChip = new Chip("我发起的");
    private final Chip receivedChip = new Chip("我收到的");
    private boolean completedOnly;
    private String direction = ALL;
    /** 各物品对应的会话未读条数，打开消息页后归零。 */
    private Map<Long, Integer> unread = Collections.emptyMap();

    public TradePanel(MainFrame frame) {
        this.frame = frame;
        this.segment = new SegmentBar(this);
        setOpaque(false);
        setLayout(new BorderLayout());
        RoundedPanel panel = Shell.paper(24);
        panel.add(header(), BorderLayout.NORTH);
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        body.setOpaque(false);
        body.add(Shell.scrollPaper(list), "list");
        emptyBox.setOpaque(false);
        body.add(emptyBox, "empty");
        panel.add(body, BorderLayout.CENTER);
        add(panel, BorderLayout.CENTER);

        allChip.addActionListener(e -> filter(ALL));
        sentChip.addActionListener(e -> filter(SENT));
        receivedChip.addActionListener(e -> filter(RECEIVED));
        DataChangeBus.get().add(this);
        reload();
    }

    private JPanel header() {
        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        head.setBorder(UiTheme.pad(0, 0, 8, 0));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.add(Shell.h2("流转记录"), BorderLayout.WEST);
        titleRow.add(Shell.meta("接受、完成或评价对方的意向"), BorderLayout.EAST);
        head.add(titleRow);
        head.add(Box.createVerticalStrut(12));

        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        chips.setOpaque(false);
        chips.add(allChip);
        chips.add(sentChip);
        chips.add(receivedChip);
        head.add(chips);
        head.add(Box.createVerticalStrut(4));
        head.add(segment);
        markChips();
        return head;
    }

    private void filter(String value) {
        direction = value;
        markChips();
        reload();
    }

    private void markChips() {
        allChip.mark(ALL.equals(direction));
        sentChip.mark(SENT.equals(direction));
        receivedChip.mark(RECEIVED.equals(direction));
    }

    @Override
    public void showCompleted(boolean completed) {
        this.completedOnly = completed;
        segment.mark(completed);
        reload();
    }

    @Override
    public void onDataChanged(String event) {
        if (DataChangeBus.TRADES.equals(event) || DataChangeBus.ITEMS.equals(event)
                || DataChangeBus.ALL.equals(event)) {
            reload();
        }
    }

    private void reload() {
        list.removeAll();
        User me = Session.getInstance().currentUser();
        List<Trade> trades = Services.get().trades().listMyTransfer(me.getId());
        unread = new HashMap<Long, Integer>();
        for (ConversationSummary summary : Services.get().messages().listMine(me.getId())) {
            unread.put(summary.getItemId(), summary.getUnread());
        }
        int shown = 0;
        for (final Trade trade : trades) {
            boolean finished = Trade.STATUS_COMPLETED.equals(trade.getStatus())
                    || Trade.STATUS_REJECTED.equals(trade.getStatus())
                    || Trade.STATUS_CANCELLED.equals(trade.getStatus());
            if (completedOnly != finished) {
                continue;
            }
            boolean sent = trade.getInitiatorId().equals(me.getId());
            if (SENT.equals(direction) && !sent) {
                continue;
            }
            if (RECEIVED.equals(direction) && sent) {
                continue;
            }
            list.add(row(trade, me));
            shown++;
        }
        if (shown == 0) {
            emptyBox.removeAll();
            emptyBox.add(Shell.empty(completedOnly ? "还没有已完成的流转" : "没有进行中的流转",
                    "去分类页逛逛，或者等待对方处理你的意向"), BorderLayout.CENTER);
            ((java.awt.CardLayout) body.getLayout()).show(body, "empty");
        } else {
            ((java.awt.CardLayout) body.getLayout()).show(body, "list");
        }
        list.revalidate();
        list.repaint();
        emptyBox.revalidate();
    }

    private JPanel row(final Trade trade, final User me) {
        final Item item = Services.get().items().getItem(trade.getItemId());
        long otherId = trade.getInitiatorId().equals(me.getId()) ? trade.getOwnerId() : trade.getInitiatorId();
        User other = Services.get().users().getUserById(otherId);
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setBackground(UiTheme.PAPER);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE),
                UiTheme.pad(12, 0, 12, 0)));
        row.add(cover(item), BorderLayout.WEST);

        JPanel text = new JPanel(new GridLayout(3, 1, 0, 3));
        text.setOpaque(false);
        JLabel title = new JLabel(item.getName());
        title.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        title.setForeground(UiTheme.INK);
        text.add(title);
        text.add(Shell.meta("对方 " + other.getDisplayName() + " · " + Labels.tradeType(trade.getTradeType())
                + " · " + Labels.tradeStatus(trade.getStatus())));
        String third;
        if (trade.getMessage() != null && !trade.getMessage().trim().isEmpty()) {
            third = "留言：" + trade.getMessage().trim();
        } else if (trade.getCarbonReduction() != null && trade.getCarbonReduction() > 0) {
            third = "减排估算 " + Labels.carbon(trade.getCarbonReduction());
        } else if (Trade.STATUS_ACCEPTED.equals(trade.getStatus())) {
            third = "线下交接后由发起人确认完成";
        } else {
            third = " ";
        }
        text.add(Shell.meta(third));
        row.add(text, BorderLayout.CENTER);
        row.add(actions(trade, me), BorderLayout.EAST);
        row.setPreferredSize(new Dimension(600, 112));
        row.setMinimumSize(new Dimension(400, 104));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 104));
        row.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                frame.openDetail(item);
            }
        });
        return row;
    }

    private JPanel cover(Item item) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.setPreferredSize(new Dimension(72, 72));
        holder.add(Shell.thumb(item.getImagePath(), 72, 72, Shell.thumbColor(item.getId())),
                BorderLayout.NORTH);
        return holder;
    }

    private JPanel actions(final Trade trade, final User me) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
        row.setOpaque(false);
        boolean owner = trade.getOwnerId().equals(me.getId());
        boolean initiator = trade.getInitiatorId().equals(me.getId());
        boolean chattable = Trade.STATUS_PENDING.equals(trade.getStatus())
                || Trade.STATUS_ACCEPTED.equals(trade.getStatus())
                || Trade.STATUS_COMPLETED.equals(trade.getStatus());
        if (chattable) {
            Integer fresh = unread.get(trade.getItemId());
            String label = fresh != null && fresh > 0 ? "对话 · " + fresh : "对话";
            GhostButton chat = new GhostButton(label);
            chat.addActionListener(e -> openChat(trade));
            row.add(chat);
        }
        if (Trade.STATUS_PENDING.equals(trade.getStatus()) && owner) {
            PrimaryButton accept = new PrimaryButton("接受");
            accept.setPreferredSize(new Dimension(72, 36));
            accept.addActionListener(e -> run(trade, this::accept));
            GhostButton reject = new GhostButton("拒绝");
            reject.addActionListener(e -> run(trade, this::reject));
            row.add(accept);
            row.add(reject);
        } else if (Trade.STATUS_PENDING.equals(trade.getStatus())) {
            GhostButton cancel = new GhostButton("取消");
            cancel.addActionListener(e -> run(trade, this::cancel));
            row.add(cancel);
        } else if (Trade.STATUS_ACCEPTED.equals(trade.getStatus())) {
            if (initiator) {
                PrimaryButton complete = new PrimaryButton("确认完成");
                complete.setPreferredSize(new Dimension(100, 36));
                complete.addActionListener(e -> run(trade, this::complete));
                row.add(complete);
            } else {
                row.add(Shell.meta("等待对方确认完成"));
            }
            GhostButton cancel = new GhostButton("取消");
            cancel.addActionListener(e -> run(trade, this::cancel));
            row.add(cancel);
        } else if (Trade.STATUS_COMPLETED.equals(trade.getStatus())) {
            if (Services.get().reviews().hasReviewed(me.getId(), trade.getId())) {
                row.add(Shell.meta("已评价"));
            } else {
                GhostButton review = new GhostButton("评价");
                review.addActionListener(e -> run(trade, this::review));
                row.add(review);
            }
        }
        return row;
    }

    /**
     * 跳到消息页并选中这单对应的会话；会话不存在时按需创建。
     */
    private void openChat(Trade trade) {
        try {
            long conversationId = Services.get().messages()
                    .open(trade.getItemId(), trade.getInitiatorId()).getId();
            frame.openMessages(conversationId);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void run(Trade trade, TradeAction action) {
        try {
            action.run(trade);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void accept(Trade trade) {
        Services.get().trades().respondTransfer(Session.getInstance().currentUser().getId(), trade.getId(), true);
        OperationLogger.getInstance().tradeStatus(trade.getId(), Trade.STATUS_ACCEPTED);
        DataChangeBus.get().fireAll();
    }

    private void reject(Trade trade) {
        Services.get().trades().respondTransfer(Session.getInstance().currentUser().getId(), trade.getId(), false);
        OperationLogger.getInstance().tradeStatus(trade.getId(), Trade.STATUS_REJECTED);
        DataChangeBus.get().fireAll();
    }

    private void complete(Trade trade) {
        Services.get().trades().completeTransfer(Session.getInstance().currentUser().getId(), trade.getId());
        OperationLogger.getInstance().tradeStatus(trade.getId(), Trade.STATUS_COMPLETED);
        DataChangeBus.get().fireAll();
    }

    private void cancel(Trade trade) {
        Services.get().trades().cancelTransfer(Session.getInstance().currentUser().getId(), trade.getId());
        OperationLogger.getInstance().tradeStatus(trade.getId(), Trade.STATUS_CANCELLED);
        DataChangeBus.get().fireAll();
    }

    private void review(Trade trade) {
        new ReviewDialog(SwingUtilities.getWindowAncestor(this), frame, trade).setVisible(true);
    }

    private interface TradeAction {
        void run(Trade trade);
    }

    /**
     * 圆角筛选胶囊，选中主色浅底。
     */
    private static final class Chip extends JButton {
        private boolean on;

        private Chip(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(88, 30));
            mark(false);
        }

        private void mark(boolean on) {
            this.on = on;
            setForeground(on ? UiTheme.PRIMARY : UiTheme.MUTED);
            setFont(UiTheme.font(on ? Font.BOLD : Font.PLAIN, UiTheme.META));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (on) {
                g2.setColor(UiTheme.TINT);
            } else if (getModel().isRollover()) {
                g2.setColor(UiTheme.HOVER);
            } else {
                g2.setColor(UiTheme.PAPER);
            }
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
            if (!on) {
                g2.setColor(UiTheme.LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 15, 15);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}