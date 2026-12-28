package campus.gui.panel;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.MainFrame;
import campus.gui.PanelFactory;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.GhostButton;
import campus.gui.component.ItemRow;
import campus.gui.component.MineSidebar;
import campus.gui.component.PrimaryButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.item.Item;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * 「我的」：左侧个人与菜单，右侧我发布的 / 收藏 / 流转 / 信用 / 统计 / 个人资料。
 */
public class MinePanel extends JPanel implements DataChangeListener, MineSidebar.Host {

    private final MainFrame frame;
    private final MineSidebar side;
    private final JPanel published = new JPanel();
    private final JPanel favorite = new JPanel();
    private final TradePanel trades;
    private final StatsPanel stats;
    private final CreditPanel credit = new CreditPanel();
    private final ProfilePanel profile = new ProfilePanel();
    private final JPanel cards = new JPanel(new java.awt.CardLayout());
    private String tab = "published";

    public MinePanel(MainFrame frame) {
        this.frame = frame;
        this.side = new MineSidebar(this);
        this.trades = new TradePanel(frame);
        this.stats = new StatsPanel(false);
        setLayout(new BorderLayout(20, 0));
        setOpaque(false);
        add(side, BorderLayout.WEST);
        cards.setOpaque(false);
        cards.add(wrapList("published", "我发布的", "管理在架、流转中与已完成的物品", published, true), "published");
        cards.add(wrapList("favorite", "我的收藏", "感兴趣但还在犹豫的闲置", favorite, false), "favorite");
        cards.add(trades, "trade");
        cards.add(stats, "stats");
        cards.add(credit, "credit");
        cards.add(profile, "profile");
        add(cards, BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        showTab("published");
    }

    public void showTab(String tab) {
        String key = tab == null ? "published" : tab;
        if ("trades-open".equals(key)) {
            key = "trade";
            trades.showCompleted(false);
        } else if ("trades-done".equals(key)) {
            key = "trade";
            trades.showCompleted(true);
        }
        this.tab = key;
        side.mark(this.tab);
        side.refresh();
        ((java.awt.CardLayout) cards.getLayout()).show(cards, this.tab);
        reloadLists();
    }

    @Override
    public void goPublish() {
        frame.showPanel(PanelFactory.PUBLISH);
    }

    @Override
    public void goMine(String tab) {
        frame.goMine(tab);
    }

    @Override
    public void onDataChanged(String event) {
        side.refresh();
        reloadLists();
        if ("profile".equals(tab)) {
            profile.reload();
        }
    }

    private JPanel wrapList(String key, String title, String subtitle, JPanel list, boolean canPublish) {
        RoundedPanel panel = Shell.paper(24);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.setBorder(UiTheme.pad(0, 0, 14, 0));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);
        JLabel heading = Shell.h2(title);
        JLabel sub = Shell.meta(subtitle);
        sub.setBorder(UiTheme.pad(4, 0, 0, 0));
        titles.add(heading);
        titles.add(sub);
        head.add(titles, BorderLayout.WEST);
        if (canPublish) {
            PrimaryButton add = new PrimaryButton("发布闲置");
            add.setPreferredSize(new Dimension(108, 36));
            add.addActionListener(e -> goPublish());
            JPanel right = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
            right.setOpaque(false);
            right.add(add);
            head.add(right, BorderLayout.EAST);
        }
        panel.add(head, BorderLayout.NORTH);
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        panel.add(Shell.scrollPaper(list), BorderLayout.CENTER);
        panel.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentShown(java.awt.event.ComponentEvent e) {
                reloadLists();
            }
        });
        return panel;
    }

    private void reloadLists() {
        fillPublished();
        fillFavorite();
    }

    private void fillPublished() {
        published.removeAll();
        try {
            List<Item> items = Services.get().items().listMyItem(Session.getInstance().currentUser().getId());
            if (items.isEmpty()) {
                published.add(Shell.empty("还没有发布闲置", "点右上角发布一件，让它在校园里继续被使用"));
            }
            for (final Item item : items) {
                List<GhostButton> buttons = new ArrayList<GhostButton>();
                if (Item.STATUS_AVAILABLE.equals(item.getStatus())) {
                    GhostButton edit = new GhostButton("修改");
                    edit.addActionListener(e -> frame.openPublish(item));
                    buttons.add(edit);
                }
                if (Item.STATUS_AVAILABLE.equals(item.getStatus())
                        || Item.STATUS_RESERVED.equals(item.getStatus())) {
                    GhostButton down = new GhostButton("下架");
                    down.addActionListener(e -> withdraw(item));
                    buttons.add(down);
                }
                if (buttons.isEmpty()) {
                    GhostButton detail = new GhostButton("查看详情");
                    detail.addActionListener(e -> frame.openDetail(item));
                    buttons.add(detail);
                }
                published.add(new ItemRow(item,
                        ItemRow.actions(buttons.toArray(new GhostButton[buttons.size()]))));
            }
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
        published.add(Box.createVerticalGlue());
        published.revalidate();
        published.repaint();
    }

    private void fillFavorite() {
        favorite.removeAll();
        try {
            List<Item> items = Services.get().items().listMyCollect(Session.getInstance().currentUser().getId());
            if (items.isEmpty()) {
                favorite.add(Shell.empty("收藏夹还是空的", "在分类页看到喜欢的闲置，点一下收藏就会出现在这里"));
            }
            for (final Item item : items) {
                GhostButton cancel = new GhostButton("取消收藏");
                GhostButton detail = new GhostButton("查看详情");
                cancel.addActionListener(e -> uncollect(item));
                detail.addActionListener(e -> frame.openDetail(item));
                favorite.add(new ItemRow(item, ItemRow.actions(detail, cancel)));
            }
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
        favorite.add(Box.createVerticalGlue());
        favorite.revalidate();
        favorite.repaint();
    }

    private void withdraw(Item item) {
        if (!Ui.confirm(this, "确定下架「" + item.getName() + "」吗？进行中的流转会一并取消。")) {
            return;
        }
        try {
            Services.get().items().withdrawItem(Session.getInstance().currentUser().getId(), item.getId());
            OperationLogger.getInstance().takeDown(item.getId());
            DataChangeBus.get().fireAll();
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void uncollect(Item item) {
        try {
            Services.get().items().cancelCollect(Session.getInstance().currentUser().getId(), item.getId());
            DataChangeBus.get().fire(DataChangeBus.ITEMS);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}