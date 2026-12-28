package campus.gui.component;

import campus.common.Session;
import campus.gui.Labels;
import campus.gui.Services;
import campus.gui.UiTheme;
import campus.user.User;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 「我的」左侧栏：个人卡片 + 发布入口 + 紧凑菜单列表。
 * 菜单项是轻量胶囊，不再是描边大盒子。
 */
public class MineSidebar extends RoundedPanel {

    private final SideLink published = new SideLink("我发布的");
    private final SideLink favorite = new SideLink("我的收藏");
    private final SideLink trade = new SideLink("流转记录");
    private final SideLink credit = new SideLink("信用与评价");
    private final SideLink stats = new SideLink("低碳统计");
    private final SideLink profile = new SideLink("个人资料");
    private final JLabel name = new JLabel();
    private final JLabel creditText = new JLabel();
    private final BrandMark avatar = new BrandMark(44);
    private final PrimaryButton publish = new PrimaryButton("发布闲置");

    public MineSidebar(final Host host) {
        super(UiTheme.PAPER, UiTheme.RADIUS);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(UiTheme.pad(18, 14, 18, 14));
        setPreferredSize(new Dimension(216, 480));

        add(profileCard());
        add(Box.createVerticalStrut(16));

        publish.setAlignmentX(LEFT_ALIGNMENT);
        publish.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        publish.setPreferredSize(new Dimension(188, 38));
        publish.addActionListener(e -> host.goPublish());
        add(publish);
        add(Box.createVerticalStrut(18));

        JLabel section = new JLabel("我的空间");
        section.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        section.setForeground(UiTheme.MUTED);
        section.setAlignmentX(LEFT_ALIGNMENT);
        section.setBorder(UiTheme.pad(0, 10, 8, 0));
        add(section);

        add(link(published, "published", host));
        add(Box.createVerticalStrut(2));
        add(link(favorite, "favorite", host));
        add(Box.createVerticalStrut(2));
        add(link(trade, "trade", host));
        add(Box.createVerticalStrut(2));
        add(link(credit, "credit", host));
        add(Box.createVerticalStrut(2));
        add(link(stats, "stats", host));
        add(Box.createVerticalStrut(12));
        add(divider());
        add(Box.createVerticalStrut(12));
        add(link(profile, "profile", host));
        add(Box.createVerticalGlue());

        refresh();
        mark("published");
    }

    private JPanel profileCard() {
        JPanel row = new JPanel();
        row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
        row.setOpaque(false);
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        row.setBorder(UiTheme.pad(2, 8, 2, 8));
        row.add(avatar);
        row.add(Box.createHorizontalStrut(12));

        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);
        name.setFont(UiTheme.font(Font.BOLD, 15));
        name.setForeground(UiTheme.INK);
        name.setAlignmentX(LEFT_ALIGNMENT);
        creditText.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        creditText.setForeground(UiTheme.PRIMARY);
        creditText.setAlignmentX(LEFT_ALIGNMENT);
        info.add(name);
        info.add(Box.createVerticalStrut(4));
        info.add(creditText);
        row.add(info);
        return row;
    }

    private JButton link(final SideLink link, final String tab, final Host host) {
        link.setAlignmentX(LEFT_ALIGNMENT);
        link.addActionListener(e -> host.goMine(tab));
        return link;
    }

    private JPanel divider() {
        JPanel line = new JPanel();
        line.setBackground(UiTheme.LINE);
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        line.setAlignmentX(LEFT_ALIGNMENT);
        return line;
    }

    public void mark(String tab) {
        published.mark("published".equals(tab));
        favorite.mark("favorite".equals(tab));
        trade.mark("trade".equals(tab));
        credit.mark("credit".equals(tab));
        stats.mark("stats".equals(tab));
        profile.mark("profile".equals(tab));
    }

    public void refresh() {
        User sessionUser = Session.getInstance().currentUser();
        if (sessionUser == null) {
            return;
        }
        User user = Services.get().users().getUserById(sessionUser.getId());
        name.setText(user.getDisplayName());
        creditText.setText("信用 " + user.getCreditScore() + " · " + Labels.role(user.getRole()));
        avatar.setText(Shell.firstChar(user.getDisplayName()));
    }

    public interface Host {
        void goPublish();

        void goMine(String tab);
    }

    /**
     * 侧栏菜单项：透明底、圆角选中、悬停反馈。
     */
    private static final class SideLink extends JButton {
        private boolean on;
        private boolean hover;

        private SideLink(String text) {
            super(text);
            setHorizontalAlignment(LEFT);
            setBorderPainted(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(UiTheme.pad(0, 14, 0, 14));
            setPreferredSize(new Dimension(188, 38));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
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
            });
            mark(false);
        }

        private void mark(boolean on) {
            this.on = on;
            setForeground(on ? UiTheme.PRIMARY : UiTheme.INK);
            setFont(UiTheme.font(on ? Font.BOLD : Font.PLAIN, UiTheme.BODY));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (on) {
                g2.setColor(UiTheme.TINT);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            } else if (hover) {
                g2.setColor(UiTheme.HOVER);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}