package campus.gui.component;

import campus.common.Session;
import campus.gui.Services;
import campus.gui.UiTheme;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 单栏顶栏：品牌、主导航、搜索、发布主按钮、用户菜单。
 * 「发布」独立成主按钮，不再混在导航文字里；管理员从用户菜单进入管理后台。
 */
public class AppHeader extends JPanel {

    public static final String HOME = "home";
    public static final String BROWSE = "browse";
    public static final String MESSAGES = "messages";
    public static final String MINE = "mine";
    public static final String PUBLISH = "publish";

    private final NavTab home = new NavTab("闲置");
    private final NavTab browse = new NavTab("分类");
    private final NavTab messages = new NavTab("消息");
    private final NavTab mine = new NavTab("我的");
    private final JTextField search = new SearchField();
    private final PrimaryButton publish = new PrimaryButton("发布闲置");
    private final UserButton userButton = new UserButton();
    private final Host host;

    public AppHeader(final Host host) {
        this.host = host;
        setLayout(new BorderLayout());
        setBackground(UiTheme.PAPER);
        setPreferredSize(new Dimension(1100, UiTheme.TOP));
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE));

        add(buildLeft(), BorderLayout.WEST);
        add(buildRight(), BorderLayout.EAST);

        home.onClick(host::goHome);
        browse.onClick(() -> host.goBrowse(null, null));
        messages.onClick(host::goMessages);
        mine.onClick(() -> host.goMine("published"));
        publish.addActionListener(e -> host.goPublish());
        userButton.addActionListener(e -> showUserMenu());
        refreshUser();
        refreshMessages();
        mark(HOME);
    }

    private JPanel buildLeft() {
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.X_AXIS));
        left.setOpaque(false);
        left.setBorder(UiTheme.pad(0, 24, 0, 0));
        left.add(brand());
        left.add(Box.createHorizontalStrut(22));
        left.add(home);
        left.add(Box.createHorizontalStrut(8));
        left.add(browse);
        left.add(Box.createHorizontalStrut(8));
        left.add(messages);
        left.add(Box.createHorizontalStrut(8));
        left.add(mine);
        return left;
    }

    private JPanel brand() {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.add(new BrandMark(32));
        row.add(Box.createHorizontalStrut(10));
        JLabel word = new JLabel("青叶");
        word.setFont(UiTheme.font(Font.BOLD, 20));
        word.setForeground(UiTheme.PRIMARY);
        row.add(word);
        row.setMaximumSize(new Dimension(92, 40));
        return row;
    }

    private JPanel buildRight() {
        JPanel right = new JPanel();
        right.setLayout(new BoxLayout(right, BoxLayout.X_AXIS));
        right.setOpaque(false);
        right.setBorder(UiTheme.pad(0, 0, 0, 20));
        right.add(searchBox());
        right.add(Box.createHorizontalStrut(10));
        publish.setPreferredSize(new Dimension(108, 36));
        publish.setMaximumSize(new Dimension(108, 36));
        right.add(publish);
        right.add(Box.createHorizontalStrut(14));
        right.add(userButton);
        return right;
    }

    private JPanel searchBox() {
        JPanel box = new JPanel(new BorderLayout(4, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UiTheme.CANVAS);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.setColor(UiTheme.LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        box.setOpaque(false);
        box.setPreferredSize(new Dimension(268, 36));
        box.setMaximumSize(new Dimension(268, 36));
        box.setBorder(UiTheme.pad(0, 14, 0, 8));

        JPanel icon = new SearchGlyph();
        box.add(icon, BorderLayout.WEST);

        search.setBorder(BorderFactory.createEmptyBorder());
        search.setOpaque(false);
        search.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        search.setForeground(UiTheme.INK);
        search.addActionListener(e -> host.goBrowse(null, search.getText()));
        box.add(search, BorderLayout.CENTER);

        JLabel go = new JLabel("搜索");
        go.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        go.setForeground(UiTheme.PRIMARY);
        go.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        go.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                host.goBrowse(null, search.getText());
            }
        });
        box.add(go, BorderLayout.EAST);
        return box;
    }

    private void showUserMenu() {
        JPopupMenu menu = new JPopupMenu();
        menu.setUI(new javax.swing.plaf.basic.BasicPopupMenuUI());
        menu.setOpaque(true);
        menu.setBackground(UiTheme.PAPER);
        menu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(UiTheme.LINE, 1),
                UiTheme.pad(6, 6, 6, 6)));
        menu.add(menuItem("个人资料", () -> host.goMine("profile")));
        menu.add(menuItem("我的信用", () -> host.goMine("credit")));
        User user = Session.getInstance().currentUser();
        if (user != null && User.ROLE_ADMIN.equals(user.getRole())) {
            menu.addSeparator();
            menu.add(menuItem("管理后台", host::goAdmin));
        }
        menu.addSeparator();
        menu.add(menuItem("退出登录", host::logout));
        menu.show(userButton, Math.max(0, userButton.getWidth() - 184), userButton.getHeight() + 6);
    }

    private JMenuItem menuItem(String text, Runnable action) {
        JMenuItem item = new JMenuItem(text);
        item.setUI(new javax.swing.plaf.basic.BasicMenuItemUI());
        item.setOpaque(true);
        item.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        item.setForeground(UiTheme.INK);
        item.setBackground(UiTheme.PAPER);
        item.setBorder(UiTheme.pad(8, 14, 8, 14));
        item.setPreferredSize(new Dimension(172, 34));
        item.addActionListener(e -> action.run());
        return item;
    }

    public void mark(String key) {
        home.mark(HOME.equals(key));
        browse.mark(BROWSE.equals(key));
        messages.mark(MESSAGES.equals(key));
        mine.mark(MINE.equals(key));
    }

    /**
     * 刷新消息未读角标。
     */
    public void refreshMessages() {
        User user = Session.getInstance().currentUser();
        int unread = 0;
        if (user != null) {
            try {
                unread = Services.get().messages().unreadTotal(user.getId());
            } catch (RuntimeException ignored) {
                unread = 0;
            }
        }
        messages.setBadge(unread);
    }

    public void setSearchText(String text) {
        search.setText(text == null ? "" : text);
    }

    public void refreshUser() {
        User sessionUser = Session.getInstance().currentUser();
        if (sessionUser == null) {
            userButton.setUserName("");
            return;
        }
        User fresh = Services.get().users().getUserById(sessionUser.getId());
        Session.getInstance().login(fresh);
        userButton.setUserName(fresh.getDisplayName());
    }

    public interface Host {
        void goHome();

        void goBrowse(Long categoryId, String keyword);

        void goPublish();

        void goMessages();

        void goMine(String tab);

        void goAdmin();

        void logout();
    }

    /**
     * 搜索框：没有内容且未聚焦时显示浅色占位提示。
     */
    private static final class SearchField extends JTextField {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!getText().isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(UiTheme.MUTED);
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            g2.drawString("搜索闲置物品", 2, getHeight() / 2 + 5);
            g2.dispose();
        }
    }

    /**
     * 搜索放大镜：用线条绘制，避免字体缺少符号时出现方块。
     */
    private static final class SearchGlyph extends JPanel {
        private SearchGlyph() {
            setOpaque(false);
            setPreferredSize(new Dimension(18, 18));
            setMaximumSize(new Dimension(18, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.MUTED);
            g2.setStroke(new java.awt.BasicStroke(1.6f));
            g2.drawOval(2, 2, 10, 10);
            g2.drawLine(11, 11, 15, 15);
            g2.dispose();
        }
    }

    /**
     * 头像按钮：圆形首字 + 昵称 + 下拉箭头。
     */
    private static final class UserButton extends JButton {
        private String name = "";

        private UserButton() {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(156, 40));
            setMaximumSize(new Dimension(156, 40));
            setToolTipText("账号菜单");
        }

        private void setUserName(String name) {
            this.name = name == null ? "" : name;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (getModel().isRollover() || getModel().isPressed()) {
                g2.setColor(UiTheme.HOVER);
                g2.fillRoundRect(0, 2, getWidth() - 1, getHeight() - 4, 10, 10);
            }
            int d = 30;
            int y = (getHeight() - d) / 2;
            g2.setColor(UiTheme.PRIMARY);
            g2.fillOval(6, y, d, d);
            g2.setColor(Color.WHITE);
            g2.setFont(UiTheme.font(Font.BOLD, 13));
            String mark = name.isEmpty() ? "青" : name.substring(0, 1);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(mark, 6 + (d - fm.stringWidth(mark)) / 2,
                    y + (d - fm.getHeight()) / 2 + fm.getAscent());

            g2.setColor(UiTheme.INK);
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            String shown = name.isEmpty() ? "未登录" : name;
            fm = g2.getFontMetrics();
            int max = getWidth() - 56;
            while (!shown.isEmpty() && fm.stringWidth(shown) > max) {
                shown = shown.substring(1);
            }
            g2.drawString(shown, 44, getHeight() / 2 + 5);

            g2.setColor(UiTheme.MUTED);
            int ax = getWidth() - 16;
            int ay = getHeight() / 2 - 1;
            g2.fillPolygon(new int[]{ax, ax + 8, ax + 4}, new int[]{ay, ay, ay + 5}, 3);
            g2.dispose();
        }
    }
}