package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JLabel;
import java.awt.Font;

public class FieldLabel extends JLabel {

    public FieldLabel(String text) {
        super(text);
        setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        setForeground(UiTheme.INK);
    }
}
