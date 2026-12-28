package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

/**
 * 流转「进行中 / 已完成」分段，对应设计稿底边主色线。
 */
public class SegmentBar extends JPanel {

    private final JButton open = tab("进行中");
    private final JButton done = tab("已完成");

    public SegmentBar(final Host host) {
        setLayout(new FlowLayout(FlowLayout.LEFT, 6, 0));
        setOpaque(false);
        setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE));
        open.addActionListener(e -> {
            mark(false);
            host.showCompleted(false);
        });
        done.addActionListener(e -> {
            mark(true);
            host.showCompleted(true);
        });
        add(open);
        add(done);
        mark(false);
    }

    public void mark(boolean completed) {
        paintTab(open, !completed);
        paintTab(done, completed);
    }

    private JButton tab(String text) {
        JButton button = new JButton(text);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setOpaque(false);
        button.setPreferredSize(new Dimension(96, 36));
        return button;
    }

    private void paintTab(JButton button, boolean on) {
        button.setForeground(on ? UiTheme.PRIMARY : UiTheme.MUTED);
        button.setFont(UiTheme.font(on ? Font.BOLD : Font.PLAIN, UiTheme.BODY));
        button.setBorder(on
                ? BorderFactory.createMatteBorder(0, 0, 2, 0, UiTheme.PRIMARY)
                : BorderFactory.createEmptyBorder(0, 0, 2, 0));
    }

    public interface Host {
        void showCompleted(boolean completed);
    }
}
