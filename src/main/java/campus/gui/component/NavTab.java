package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JButton;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

/**
 * 顶栏主导航：闲置 / 分类 / 我的。悬停浅底，选中主色字加下划线。
 */
public class NavTab extends JButton {

    private static final int WIDTH = 82;
    private static final int BADGE_EXTRA = 20;

    private boolean on;
    private int badge;
    private Runnable onClick;

    public NavTab(String text) {
        super(text);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new Insets(0, 0, 0, 0));
        setPreferredSize(new Dimension(WIDTH, 40));
        setMinimumSize(new Dimension(WIDTH, 40));
        setMaximumSize(new Dimension(WIDTH, 40));
        addActionListener(e -> {
            if (onClick != null) {
                onClick.run();
            }
        });
        mark(false);
    }

    /**
     * 右上角未读数。有未读时按钮变宽，给角标留出位置，避免压住文字。
     */
    public void setBadge(int count) {
        this.badge = Math.max(0, count);
        int width = badge > 0 ? WIDTH + BADGE_EXTRA : WIDTH;
        setPreferredSize(new Dimension(width, 40));
        setMinimumSize(new Dimension(width, 40));
        setMaximumSize(new Dimension(width, 40));
        revalidate();
        repaint();
    }

    public void onClick(Runnable onClick) {
        this.onClick = onClick;
    }

    public void mark(boolean on) {
        this.on = on;
        setForeground(on ? UiTheme.PRIMARY : UiTheme.INK);
        setFont(UiTheme.font(on ? Font.BOLD : Font.PLAIN, UiTheme.NAV));
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (getModel().isRollover() && !on) {
            g2.setColor(UiTheme.HOVER);
            g2.fillRoundRect(0, 4, getWidth() - 1, getHeight() - 8, 8, 8);
        }
        g2.dispose();
        super.paintComponent(g);
        paintBadge(g);
        if (!on) {
            return;
        }
        Graphics2D line = (Graphics2D) g.create();
        line.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        line.setColor(UiTheme.PRIMARY);
        line.fillRoundRect(16, getHeight() - 4, getWidth() - 32, 3, 3, 3);
        line.dispose();
    }

    private void paintBadge(Graphics g) {
        if (badge <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int d = 17;
        int x = getWidth() - d - 5;
        int y = (getHeight() - d) / 2 - 6;
        g2.setColor(UiTheme.DANGER);
        g2.fillOval(x, y, d, d);
        String text = badge > 9 ? "9+" : String.valueOf(badge);
        g2.setColor(java.awt.Color.WHITE);
        g2.setFont(UiTheme.font(Font.BOLD, 10));
        java.awt.FontMetrics fm = g2.getFontMetrics();
        g2.drawString(text, x + (d - fm.stringWidth(text)) / 2, y + (d - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }
}