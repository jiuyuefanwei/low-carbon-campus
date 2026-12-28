package campus.gui.panel;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.MainFrame;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.GhostButton;
import campus.gui.component.ImagePanel;
import campus.gui.component.Images;
import campus.gui.component.PrimaryButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.item.Category;
import campus.item.Item;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;

/**
 * 设计稿物品详情页：左侧图片、右侧价格、卖家信息、字段与操作。
 */
public class DetailPanel extends JPanel implements DataChangeListener {

    /**
     * 圆形头像：主色浅底加昵称首字。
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

    private final MainFrame frame;
    private Item item;

    public DetailPanel(MainFrame frame, Item item) {
        this.frame = frame;
        this.item = item;
        setOpaque(false);
        setLayout(new BorderLayout(0, 16));
        DataChangeBus.get().add(this);
        rebuild();
    }

    @Override
    public void onDataChanged(String event) {
        if (item == null) {
            return;
        }
        Item fresh = Services.get().items().getItem(item.getId());
        if (fresh != null && !fresh.getStatus().equals(item.getStatus())) {
            item = fresh;
            rebuild();
        }
    }

    public void showItem(Item item) {
        this.item = item;
        rebuild();
    }

    private void rebuild() {
        removeAll();
        Category category = Services.get().items().getCategory(item.getCategoryId());
        User seller = Services.get().users().getUserById(item.getSellerId());
        User me = Session.getInstance().currentUser();
        boolean own = item.getSellerId().equals(me.getId());
        String categoryName = category == null ? "" : category.getName();

        add(Shell.meta("闲置 / " + categoryName), BorderLayout.NORTH);

        // 详情页铺满窗口：左图右信息，两栏按窗口宽度 56 : 44 分配。
        JPanel split = new JPanel(new GridBagLayout());
        split.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = 0;
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.gridx = 0;
        c.weightx = 0.56;
        c.insets = new java.awt.Insets(0, 0, 0, 20);
        split.add(picture(), c);
        c.gridx = 1;
        c.weightx = 0.44;
        c.insets = new java.awt.Insets(0, 0, 0, 0);
        split.add(infoCard(seller, own, me, categoryName), c);
        add(split, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    /**
     * 左侧大图：按可用空间等比铺满并居中裁剪。
     */
    private javax.swing.JComponent picture() {
        java.awt.Image image = Images.load(item.getImagePath());
        javax.swing.JComponent pic = image == null
                ? new RoundedPanel(Shell.thumbColor(item.getId()), UiTheme.RADIUS)
                : new ImagePanel(image, Shell.thumbColor(item.getId()), UiTheme.RADIUS);
        pic.setPreferredSize(new Dimension(560, 460));
        pic.setMinimumSize(new Dimension(320, 280));
        return pic;
    }

    /**
     * 右侧信息卡：标题、价格、卖家、字段、描述与操作，描述区在空间不足时内部滚动。
     */
    private JPanel infoCard(User seller, boolean own, User me, String categoryName) {
        RoundedPanel card = Shell.paper(28);
        card.setLayout(new BorderLayout(0, 18));

        JPanel head = new JPanel();
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        head.setOpaque(false);
        JLabel title = Shell.h2(item.getName());
        JLabel price = Shell.price(Labels.price(item.getExpectedPrice()), UiTheme.HERO);
        JPanel dl = new JPanel(new GridLayout(1, 3, 16, 8));
        dl.setOpaque(false);
        dl.add(pair("分类", categoryName));
        dl.add(pair("方式", Labels.tradeType(item.getTradeType())));
        dl.add(pair("状态", Labels.itemStatus(item.getStatus())));

        title.setAlignmentX(LEFT_ALIGNMENT);
        price.setAlignmentX(LEFT_ALIGNMENT);
        dl.setAlignmentX(LEFT_ALIGNMENT);
        JPanel sellerCard = sellerCard(seller, own);
        sellerCard.setAlignmentX(LEFT_ALIGNMENT);
        head.add(title);
        head.add(Box.createVerticalStrut(8));
        head.add(price);
        head.add(Box.createVerticalStrut(18));
        head.add(sellerCard);
        head.add(Box.createVerticalStrut(16));
        head.add(dl);
        card.add(head, BorderLayout.NORTH);

        JPanel desc = new WrapPanel();
        desc.setOpaque(false);
        desc.setLayout(new BorderLayout(0, 10));
        desc.add(Shell.h3("描述"), BorderLayout.NORTH);
        JLabel body = new JLabel();
        body.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        body.setForeground(UiTheme.INK);
        desc.add(body, BorderLayout.CENTER);
        wrapDescription(body, desc);

        javax.swing.JScrollPane descScroll = Shell.scroll(desc);
        descScroll.getViewport().setBackground(UiTheme.PAPER);
        card.add(descScroll, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 6));
        bottom.setOpaque(false);
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.LINE),
                UiTheme.pad(14, 0, 0, 0)));
        if (!own && Item.STATUS_RESERVED.equals(item.getStatus())) {
            bottom.add(Shell.meta("这件闲置已有进行中的意向，暂时不能再次发起"), BorderLayout.NORTH);
        } else if (!own && Item.STATUS_COMPLETED.equals(item.getStatus())) {
            bottom.add(Shell.meta("这件闲置已经完成流转"), BorderLayout.NORTH);
        } else if (own) {
            bottom.add(Shell.meta("这是你发布的闲置，可在「我的发布」中修改或下架"), BorderLayout.NORTH);
        }
        bottom.add(actions(own, me), BorderLayout.CENTER);
        card.add(bottom, BorderLayout.SOUTH);
        return card;
    }

    /**
     * 描述按容器宽度自动换行，窗口变宽变窄时重排。
     */
    private void wrapDescription(final JLabel body, final JPanel holder) {
        final String raw = item.getDescription() == null ? "" : item.getDescription();
        holder.addComponentListener(new java.awt.event.ComponentAdapter() {
            private int width;

            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                int current = Math.max(160, holder.getWidth() - 6);
                if (current == width) {
                    return;
                }
                width = current;
                String text = raw.replace("&", "&amp;").replace("<", "&lt;")
                        .replace(">", "&gt;").replace("\n", "<br>");
                body.setText("<html><div style='width:" + current + "px'>" + text + "</div></html>");
            }
        });
    }

    /**
     * 描述容器：宽度跟随滚动区域，高度由文字决定。
     */
    private static final class WrapPanel extends JPanel implements javax.swing.Scrollable {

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
            return false;
        }
    }

    /**
     * 卖家信息卡：头像、昵称、信用分与身份，让买家先认识人再决定联系。
     */
    private JPanel sellerCard(User seller, boolean own) {
        RoundedPanel card = new RoundedPanel(UiTheme.HOVER, 10);
        card.setLayout(new BorderLayout(10, 0));
        card.setBorder(UiTheme.pad(10, 12, 10, 12));
        card.add(new Avatar(Shell.firstChar(seller.getDisplayName())), BorderLayout.WEST);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);
        JLabel name = new JLabel(seller.getDisplayName());
        name.setFont(UiTheme.font(Font.BOLD, UiTheme.BODY));
        name.setForeground(UiTheme.INK);
        name.setAlignmentX(LEFT_ALIGNMENT);
        int credit = seller.getCreditScore() == null ? 100 : seller.getCreditScore();
        JLabel sub = Shell.meta("信用 " + credit + " · " + Labels.role(seller.getRole())
                + (own ? " · 你自己" : " · 同校同学"));
        sub.setAlignmentX(LEFT_ALIGNMENT);
        text.add(name);
        text.add(Box.createVerticalStrut(3));
        text.add(sub);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JPanel pair(String label, String value) {
        JPanel cell = new JPanel(new BorderLayout());
        cell.setOpaque(false);
        cell.add(Shell.meta(label), BorderLayout.NORTH);
        JLabel text = new JLabel(value);
        text.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        text.setForeground(UiTheme.INK);
        cell.add(text, BorderLayout.CENTER);
        return cell;
    }

    private JPanel actions(boolean own, final User me) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 16));
        row.setOpaque(false);
        final boolean collected = Services.get().items().isCollected(me.getId(), item.getId());
        GhostButton collect = new GhostButton(collected ? "取消收藏" : "收藏");
        collect.addActionListener(e -> toggleCollect(collect, me.getId()));
        row.add(collect);
        boolean onShelf = Item.STATUS_AVAILABLE.equals(item.getStatus())
                || Item.STATUS_RESERVED.equals(item.getStatus());
        if (!own && onShelf) {
            GhostButton contact = new GhostButton("联系卖家");
            contact.addActionListener(e -> contactSeller());
            row.add(contact);
        }
        if (!own && Item.STATUS_AVAILABLE.equals(item.getStatus())) {
            PrimaryButton offer = new PrimaryButton("发起意向");
            offer.setPreferredSize(new Dimension(110, 36));
            offer.addActionListener(e -> offer());
            row.add(offer);
        }
        return row;
    }

    /**
     * 打开与发布者的会话。重复点击会回到同一条会话，不会产生多条。
     */
    private void contactSeller() {
        try {
            long me = Session.getInstance().currentUser().getId();
            long conversationId = Services.get().messages().open(item.getId(), me).getId();
            frame.openMessages(conversationId);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void toggleCollect(GhostButton button, long userId) {
        try {
            if (Services.get().items().isCollected(userId, item.getId())) {
                Services.get().items().cancelCollect(userId, item.getId());
                button.setText("收藏");
            } else {
                Services.get().items().collectItem(userId, item.getId());
                button.setText("取消收藏");
            }
            DataChangeBus.get().fire(DataChangeBus.ITEMS);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void offer() {
        String message = Ui.input(this, "发起意向", "给发布者留一句话，可空");
        if (message == null) {
            return;
        }
        try {
            campus.transfer.Trade trade = Services.get().trades().createTransfer(
                    Session.getInstance().currentUser().getId(), item.getId(), message);
            OperationLogger.getInstance().tradeStatus(trade.getId(), "PENDING");
            DataChangeBus.get().fireAll();
            Ui.showInfo(this, "已发出意向，可在「我的 / 流转记录」里查看");
            javax.swing.SwingUtilities.invokeLater(() -> frame.goMine("trade"));
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}
