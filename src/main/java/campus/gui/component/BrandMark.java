package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JLabel;
import javax.swing.SwingConstants;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 顶栏与登录卡上的「青」字标。
 */
public class BrandMark extends JLabel {

    private final int size;

    public BrandMark(int size) {
        super("青", SwingConstants.CENTER);
        this.size = size;
        setOpaque(false);
        setForeground(java.awt.Color.WHITE);
        setFont(UiTheme.font(Font.BOLD, Math.max(12, size / 2)));
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(UiTheme.ACCENT);
        int arc = Math.max(8, size / 5);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
        g2.dispose();
        super.paintComponent(g);
    }
}
