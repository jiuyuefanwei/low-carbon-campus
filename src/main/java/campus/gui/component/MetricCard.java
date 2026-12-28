package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;

public class MetricCard extends RoundedPanel {

    private final JLabel valueLabel;

    public MetricCard(String title, String value, Color accent) {
        super(UiTheme.PAPER, UiTheme.RADIUS);
        setLayout(new BorderLayout(0, 8));
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 3, 0, 0, accent),
                UiTheme.pad(16, 16, 16, 16)));
        setPreferredSize(new Dimension(200, 88));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setForeground(UiTheme.MUTED);
        titleLabel.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));

        valueLabel = new JLabel(value);
        valueLabel.setForeground(UiTheme.INK);
        valueLabel.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));

        add(titleLabel, BorderLayout.NORTH);
        add(valueLabel, BorderLayout.CENTER);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }
}
