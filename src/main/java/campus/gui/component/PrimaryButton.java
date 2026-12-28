package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * 主按钮：实色底、白字、圆角，不用渐变。
 */
public class PrimaryButton extends JButton {

    private final Color fill;
    private final Color hover;
    private final Color press;

    public PrimaryButton(String text) {
        this(text, UiTheme.PRIMARY);
    }

    public PrimaryButton(String text, Color fill) {
        super(text);
        this.fill = fill;
        this.hover = fill.darker();
        this.press = fill.darker().darker();
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setForeground(Color.WHITE);
        setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(120, 36));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (!isEnabled()) {
            g2.setColor(new Color(0xB7EBC8));
        } else if (getModel().isPressed()) {
            g2.setColor(press);
        } else if (getModel().isRollover()) {
            g2.setColor(hover);
        } else {
            g2.setColor(fill);
        }
        setForeground(Color.WHITE);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), UiTheme.RADIUS_CTRL, UiTheme.RADIUS_CTRL);
        g2.dispose();
        super.paintComponent(g);
    }
}
