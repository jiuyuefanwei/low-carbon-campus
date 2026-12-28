package campus.gui;

import campus.common.Session;
import campus.gui.component.AppHeader;
import campus.gui.component.Shell;
import campus.gui.panel.AdminPanel;
import campus.gui.panel.BrowsePanel;
import campus.gui.panel.DetailPanel;
import campus.gui.panel.MinePanel;
import campus.item.Item;
import campus.user.User;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录后的主界面面板：整窗只有一条顶部导航；管理后台作为独立控制台整屏展示，
 * 通过用户菜单进入、在后台内返回学生端。它挂在 AppFrame 的卡片里，
 * 退出登录只是切回登录卡，不会关窗。
 */
public class MainFrame extends JPanel implements DataChangeListener, AppHeader.Host {

    private final AppFrame app;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, javax.swing.JComponent> pages = new LinkedHashMap<String, javax.swing.JComponent>();
    private final PanelFactory factory = new PanelFactory(this);
    private final AppHeader header = new AppHeader(this);
    private String current = PanelFactory.HOME;

    public MainFrame(AppFrame app) {
        this.app = app;
        setLayout(new BorderLayout());
        setBackground(UiTheme.CANVAS);
        add(header, BorderLayout.NORTH);
        content.setBackground(UiTheme.CANVAS);
        add(content, BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        User user = Session.getInstance().currentUser();
        if (user != null && User.ROLE_ADMIN.equals(user.getRole())) {
            showPanel(PanelFactory.ADMIN);
        } else {
            showPanel(PanelFactory.HOME);
        }
    }

    @Override
    public void onDataChanged(String event) {
        header.refreshUser();
        header.refreshMessages();
    }

    @Override
    public void goHome() {
        showPanel(PanelFactory.HOME);
    }

    @Override
    public void goBrowse(Long categoryId, String keyword) {
        showPanel(PanelFactory.BROWSE);
        javax.swing.JComponent page = pages.get(PanelFactory.BROWSE);
        if (page instanceof BrowsePanel) {
            ((BrowsePanel) page).apply(categoryId, keyword);
        }
        if (keyword != null) {
            header.setSearchText(keyword);
        }
    }

    @Override
    public void goPublish() {
        showPanel(PanelFactory.PUBLISH);
    }

    @Override
    public void goMine(String tab) {
        showPanel(PanelFactory.MINE);
        javax.swing.JComponent page = pages.get(PanelFactory.MINE);
        if (page instanceof MinePanel) {
            ((MinePanel) page).showTab(tab);
        }
    }

    @Override
    public void goMessages() {
        openMessages(null);
    }

    /**
     * 打开消息页；conversationId 为空时只切页，否则选中指定会话。
     */
    public void openMessages(Long conversationId) {
        showPanel(PanelFactory.MESSAGES);
        javax.swing.JComponent page = pages.get(PanelFactory.MESSAGES);
        if (page instanceof campus.gui.panel.MessagesPanel) {
            campus.gui.panel.MessagesPanel messages = (campus.gui.panel.MessagesPanel) page;
            if (conversationId == null) {
                messages.refresh();
            } else {
                messages.openConversation(conversationId);
            }
        }
    }

    public void refreshMessagesBadge() {
        header.refreshMessages();
    }

    @Override
    public void goAdmin() {
        showPanel(PanelFactory.ADMIN);
    }

    public void clearHeaderSearch() {
        header.setSearchText("");
    }

    public void openDetail(Item item) {
        String key = PanelFactory.DETAIL;
        javax.swing.JComponent page = pages.get(key);
        if (page == null) {
            page = factory.createDetail(item);
            addPage(key, page);
        } else {
            ((DetailPanel) page).showItem(item);
        }
        cards.show(content, key);
        current = key;
        header.setVisible(true);
        header.mark(AppHeader.BROWSE);
    }

    public void openPublish(Item item) {
        String key = "publish-" + item.getId();
        if (!pages.containsKey(key)) {
            addPage(key, factory.createPublish(item));
        }
        cards.show(content, key);
        current = key;
        header.setVisible(true);
        header.mark(AppHeader.PUBLISH);
    }

    public void showPanel(String key) {
        if (!pages.containsKey(key)) {
            addPage(key, factory.create(key));
        }
        cards.show(content, key);
        current = key;
        boolean admin = PanelFactory.ADMIN.equals(key);
        header.setVisible(!admin);
        if (PanelFactory.HOME.equals(key)) {
            header.mark(AppHeader.HOME);
        } else if (PanelFactory.BROWSE.equals(key) || PanelFactory.DETAIL.equals(key)) {
            header.mark(AppHeader.BROWSE);
        } else if (PanelFactory.PUBLISH.equals(key)) {
            header.mark(AppHeader.PUBLISH);
        } else if (PanelFactory.MESSAGES.equals(key)) {
            header.mark(AppHeader.MESSAGES);
        } else {
            header.mark(AppHeader.MINE);
        }
    }

    public void showAdmin(int tab) {
        showPanel(PanelFactory.ADMIN);
        javax.swing.JComponent page = pages.get(PanelFactory.ADMIN);
        if (page instanceof AdminPanel) {
            ((AdminPanel) page).selectTab(tab);
        }
    }

    public void refreshCredit() {
        header.refreshUser();
    }

    /**
     * 内容区统一加页。管理台自带侧栏和顶栏，占满整块；首页、分类、我的铺满窗口宽度；
     * 详情和发布这类表单页保留 1120 宽度便于阅读；其余页面套滚动容器。
     */
    private void addPage(String key, javax.swing.JComponent page) {
        pages.put(key, page);
        if (PanelFactory.ADMIN.equals(key) || PanelFactory.STATS_ALL.equals(key)) {
            content.add(page, key);
        } else if (PanelFactory.BROWSE.equals(key) || PanelFactory.DETAIL.equals(key)
                || PanelFactory.MESSAGES.equals(key) || PanelFactory.MINE.equals(key)) {
            content.add(Shell.fill(page), key);
        } else if (isWide(key)) {
            content.add(Shell.scroll(Shell.pageWide(page)), key);
        } else {
            content.add(Shell.scroll(Shell.page(page)), key);
        }
    }

    private boolean isWide(String key) {
        return PanelFactory.HOME.equals(key)
                || PanelFactory.MINE.equals(key)
                || PanelFactory.FAVORITE.equals(key)
                || PanelFactory.TRADES_OPEN.equals(key)
                || PanelFactory.TRADES_DONE.equals(key)
                || PanelFactory.STATS.equals(key)
                || PanelFactory.CREDIT.equals(key);
    }

    public void logout() {
        if (app != null) {
            app.logout();
        }
    }
}