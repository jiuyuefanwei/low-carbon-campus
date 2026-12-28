package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;

/**
 * 16px 单色线性图标。按类别名称挑选图形，统一 1.3px 描边、圆角端点，
 * 不依赖字体符号，缩放到任意倍数都不会糊。
 */
public final class LineIcon implements Icon {

    public enum Kind {
        BOOK, DEVICE, LIFE, SPORT, MORE, CHECK;

        public static Kind of(String categoryName) {
            String name = categoryName == null ? "" : categoryName;
            if (name.contains("书") || name.contains("教材")) {
                return BOOK;
            }
            if (name.contains("电子") || name.contains("数码") || name.contains("手机") || name.contains("电脑")) {
                return DEVICE;
            }
            if (name.contains("生活") || name.contains("家居") || name.contains("日用")) {
                return LIFE;
            }
            if (name.contains("体育") || name.contains("运动") || name.contains("健身")) {
                return SPORT;
            }
            return MORE;
        }
    }

    private final Kind kind;
    private final int size;
    private final Color color;

    public LineIcon(Kind kind, Color color) {
        this(kind, 16, color);
    }

    public LineIcon(Kind kind, int size, Color color) {
        this.kind = kind;
        this.size = size;
        this.color = color;
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.translate(x, y);
        g2.scale(size / 16.0, size / 16.0);
        g2.setColor(color);
        if (kind == Kind.CHECK) {
            drawCheck(g2);
        } else {
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            switch (kind) {
                case BOOK:
                    drawBook(g2);
                    break;
                case DEVICE:
                    drawDevice(g2);
                    break;
                case LIFE:
                    drawLife(g2);
                    break;
                case SPORT:
                    drawSport(g2);
                    break;
                default:
                    drawMore(g2);
                    break;
            }
        }
        g2.dispose();
    }

    private void drawBook(Graphics2D g2) {
        g2.drawRoundRect(2, 3, 12, 10, 2, 2);
        g2.drawLine(6, 3, 6, 13);
        g2.drawLine(9, 6, 11, 6);
        g2.drawLine(9, 9, 11, 9);
    }

    private void drawDevice(Graphics2D g2) {
        g2.drawRoundRect(3, 2, 10, 8, 2, 2);
        g2.drawLine(1, 13, 15, 13);
    }

    private void drawLife(Graphics2D g2) {
        g2.drawRoundRect(3, 5, 8, 8, 2, 2);
        g2.drawArc(10, 6, 5, 6, -90, 180);
    }

    private void drawSport(Graphics2D g2) {
        g2.drawLine(4, 8, 12, 8);
        g2.drawLine(4, 5, 4, 11);
        g2.drawLine(12, 5, 12, 11);
        g2.drawLine(1, 6, 1, 10);
        g2.drawLine(15, 6, 15, 10);
    }

    private void drawMore(Graphics2D g2) {
        g2.drawRoundRect(2, 3, 12, 10, 2, 2);
        g2.setColor(UiTheme.MUTED);
        g2.fill(new Ellipse2D.Float(5, 7, 2, 2));
        g2.fill(new Ellipse2D.Float(9, 7, 2, 2));
    }

    private void drawCheck(Graphics2D g2) {
        g2.fill(new Ellipse2D.Float(0, 0, 16, 16));
        Graphics2D line = (Graphics2D) g2.create();
        line.setColor(Color.WHITE);
        line.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        line.drawLine(4, 8, 7, 11);
        line.drawLine(7, 11, 12, 5);
        line.dispose();
    }
}