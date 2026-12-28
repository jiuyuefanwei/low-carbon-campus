package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;

/**
 * 顶部轻提示：贴在窗口顶栏下方居中，淡入、2.4 秒后淡出，不抢焦点也不阻塞操作。
 * 只有在找不到窗口时才退回系统消息框。
 */
public final class Toast {

    private static final int DURATION = 2400;
    private static final int FADE = 160;
    private static ToastPanel current;

    public static void show(Component parent, String message) {
        JRootPane root = parent == null ? null : SwingUtilities.getRootPane(parent);
        if (root == null || root.getLayeredPane() == null || message == null) {
            JOptionPane.showMessageDialog(parent, message, "完成", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        dismissCurrent();
        final JLayeredPane layers = root.getLayeredPane();
        final ToastPanel panel = new ToastPanel(message);
        current = panel;
        layers.add(panel, JLayeredPane.POPUP_LAYER);
        final ComponentAdapter resizer = new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                place(layers, panel);
            }
        };
        layers.addComponentListener(resizer);
        panel.attach(layers, resizer);
        place(layers, panel);
        panel.start();
    }

    private static void place(JLayeredPane layers, ToastPanel panel) {
        Dimension size = panel.getPreferredSize();
        int x = Math.max(8, (layers.getWidth() - size.width) / 2);
        panel.setBounds(x, 76, size.width, size.height);
    }

    private static void dismissCurrent() {
        if (current != null) {
            current.dismiss();
            current = null;
        }
    }

    /**
     * 提示条本体：白底圆角、细描边、左侧对勾，文字 14。
     */
    private static final class ToastPanel extends JPanel {

        private final String message;
        private final Timer timer;
        private float alpha;
        private int elapsed;
        private JLayeredPane host;
        private ComponentAdapter resizer;

        private ToastPanel(String message) {
            this.message = message;
            setOpaque(false);
            setFocusable(false);
            setRequestFocusEnabled(false);
            timer = new Timer(24, e -> tick());
        }

        private void attach(JLayeredPane host, ComponentAdapter resizer) {
            this.host = host;
            this.resizer = resizer;
        }

        private void start() {
            timer.start();
        }

        private void tick() {
            elapsed += 24;
            if (elapsed <= FADE) {
                alpha = elapsed / (float) FADE;
            } else if (elapsed >= DURATION) {
                alpha = Math.max(0f, 1f - (elapsed - DURATION) / (float) FADE);
                if (alpha <= 0f) {
                    dismiss();
                    return;
                }
            } else {
                alpha = 1f;
            }
            repaint();
        }

        private void dismiss() {
            timer.stop();
            if (host != null) {
                host.remove(this);
                if (resizer != null) {
                    host.removeComponentListener(resizer);
                }
                host.repaint();
            }
            if (current == this) {
                current = null;
            }
        }

        @Override
        public Dimension getPreferredSize() {
            Font font = UiTheme.font(Font.PLAIN, UiTheme.BODY);
            FontMetrics fm = getFontMetrics(font);
            return new Dimension(fm.stringWidth(message) + 66, 42);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, alpha));
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.setColor(UiTheme.CARD_BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

            new LineIcon(LineIcon.Kind.CHECK, UiTheme.PRIMARY).paintIcon(this, g2, 16, (getHeight() - 16) / 2);

            g2.setColor(UiTheme.INK);
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(message, 40, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    private Toast() {
    }
}