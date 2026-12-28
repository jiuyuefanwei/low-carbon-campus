package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JButton;
import java.awt.Cursor;
import java.awt.Font;

/**
 * 设计稿里的文字链：查看更多、退出、注册。
 */
public class LinkButton extends JButton {

    public LinkButton(String text) {
        super(text);
        setBorderPainted(false);
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setForeground(UiTheme.PRIMARY);
        setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMargin(new java.awt.Insets(6, 4, 6, 4));
    }
}
