package campus.gui;

import campus.gui.panel.AdminPanel;
import campus.gui.panel.BrowsePanel;
import campus.gui.panel.DetailPanel;
import campus.gui.panel.HomePanel;
import campus.gui.panel.MessagesPanel;
import campus.gui.panel.MinePanel;
import campus.gui.panel.PublishPanel;
import campus.item.Item;

import javax.swing.JComponent;

/**
 * 按菜单或顶栏命令创建内容区。主窗口只负责切换。
 */
public class PanelFactory {

    public static final String HOME = "home";
    public static final String BROWSE = "browse";
    public static final String DETAIL = "detail";
    public static final String PUBLISH = "publish";
    public static final String MINE = "mine";
    public static final String FAVORITE = "favorite";
    public static final String TRADES_OPEN = "trades-open";
    public static final String TRADES_DONE = "trades-done";
    public static final String STATS = "stats";
    public static final String STATS_ALL = "stats-all";
    public static final String CREDIT = "credit";
    public static final String ADMIN = "admin";
    public static final String MESSAGES = "messages";

    private final MainFrame frame;

    public PanelFactory(MainFrame frame) {
        this.frame = frame;
    }

    public JComponent create(String key) {
        if (HOME.equals(key)) {
            return new HomePanel(frame);
        }
        if (BROWSE.equals(key)) {
            return new BrowsePanel(frame);
        }
        if (PUBLISH.equals(key)) {
            return new PublishPanel(frame, null);
        }
        if (MINE.equals(key) || FAVORITE.equals(key) || TRADES_OPEN.equals(key)
                || TRADES_DONE.equals(key) || STATS.equals(key) || CREDIT.equals(key)) {
            MinePanel mine = new MinePanel(frame);
            if (FAVORITE.equals(key)) {
                mine.showTab("favorite");
            } else if (TRADES_OPEN.equals(key)) {
                mine.showTab("trades-open");
            } else if (TRADES_DONE.equals(key)) {
                mine.showTab("trades-done");
            } else if (CREDIT.equals(key)) {
                mine.showTab("credit");
            } else if (STATS.equals(key)) {
                mine.showTab("stats");
            }
            return mine;
        }
        if (STATS_ALL.equals(key)) {
            AdminPanel admin = new AdminPanel(frame);
            admin.selectTab(3);
            return admin;
        }
        if (ADMIN.equals(key)) {
            return new AdminPanel(frame);
        }
        if (MESSAGES.equals(key)) {
            return new MessagesPanel(frame);
        }
        throw new IllegalArgumentException("未知界面：" + key);
    }

    public JComponent createPublish(Item item) {
        return new PublishPanel(frame, item);
    }

    public JComponent createDetail(Item item) {
        return new DetailPanel(frame, item);
    }
}
