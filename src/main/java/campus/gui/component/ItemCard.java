package campus.gui.component;

import campus.gui.Labels;
import campus.gui.Services;
import campus.gui.UiTheme;
import campus.item.Category;
import campus.item.Item;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.BoxLayout;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 搜索结果卡片：4:3 图片、价格、两行标题、类别与状态，高度固定不随列数拉伸。
 * 非在架物品在图片左上角显示状态角标。
 */
public class ItemCard extends RoundedPanel {

    public static final int BODY_H = 112;
    private static final int IMAGE_MIN = 140;
    private static final int IMAGE_MAX = 280;
    private static final int PAD_X = 14;

    private final Item item;
    private final String badge;
    private final JLabel price = new JLabel();
    private final JLabel titleFirst = new JLabel();
    private final JLabel titleSecond = new JLabel();
    private final JLabel meta = new JLabel();
    private boolean hover;

    public ItemCard(Item item, final Runnable onOpen) {
        super(UiTheme.PAPER, 10);
        this.item = item;
        this.badge = Item.STATUS_AVAILABLE.equals(item.getStatus()) ? null : Labels.itemStatus(item.getStatus());
        setOpaque(false);
        setLayout(new BorderLayout());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        add(image(item), BorderLayout.CENTER);
        add(body(), BorderLayout.SOUTH);
        fitTo(256);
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

            @Override
            public void mouseClicked(MouseEvent e) {
                if (onOpen != null) {
                    onOpen.run();
                }
            }
        });
    }

    /**
     * 按网格给出的列宽计算图片高度和标题折行，卡片高度只由宽度决定。
     */
    public void fitTo(int width) {
        int w = Math.max(180, width);
        int avail = w - PAD_X * 2 - 2;
        FontMetrics fm = getFontMetrics(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        String[] lines = wrap(item.getName(), fm, avail);
        titleFirst.setText(lines[0]);
        titleSecond.setText(lines[1]);
        setPreferredSize(new Dimension(w, imageHeightFor(w) + BODY_H));
    }

    public static int imageHeightFor(int width) {
        return Math.max(IMAGE_MIN, Math.min(IMAGE_MAX, Math.round(width * 0.75f)));
    }

    public static int heightFor(int width) {
        return imageHeightFor(width) + BODY_H;
    }

    private JPanel image(Item item) {
        JPanel thumb = Shell.thumb(item.getImagePath(), 240, 180, Shell.thumbColor(item.getId()));
        thumb.setBorder(null);
        return thumb;
    }

    private JPanel body() {
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(UiTheme.pad(12, PAD_X, 12, PAD_X));

        price.setFont(UiTheme.font(Font.BOLD, 18));
        price.setForeground(UiTheme.PRICE);
        price.setText(Labels.price(item.getExpectedPrice()));
        stretch(price, 24);

        Font titleFont = UiTheme.font(Font.PLAIN, UiTheme.BODY);
        JLabel[] lines = {titleFirst, titleSecond};
        for (JLabel line : lines) {
            line.setFont(titleFont);
            line.setForeground(UiTheme.INK);
            stretch(line, 20);
        }

        meta.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        meta.setForeground(UiTheme.MUTED);
        meta.setText(metaText(item));
        stretch(meta, 16);

        body.add(price);
        body.add(javax.swing.Box.createVerticalStrut(4));
        body.add(titleFirst);
        body.add(titleSecond);
        body.add(javax.swing.Box.createVerticalStrut(4));
        body.add(meta);
        body.setPreferredSize(new Dimension(10, BODY_H));
        return body;
    }

    private static void stretch(JLabel label, int height) {
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setPreferredSize(new Dimension(10, height));
        label.setMinimumSize(new Dimension(10, height));
        label.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
    }

    private static String metaText(Item item) {
        Category category = Services.get().items().getCategory(item.getCategoryId());
        String name = category == null ? "未分类" : category.getName();
        return name + " · " + Labels.itemStatus(item.getStatus());
    }

    /**
     * 标题最多两行，超出部分省略，保证每张卡片标题区等高。
     */
    private static String[] wrap(String text, FontMetrics fm, int maxWidth) {
        String[] lines = {"", ""};
        if (text == null || text.isEmpty()) {
            return lines;
        }
        int line = 0;
        int used = 0;
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            int charWidth = fm.charWidth(ch);
            if (used + charWidth > maxWidth && used > 0) {
                if (line == 1) {
                    current.append('…');
                    lines[line] = current.toString();
                    return lines;
                }
                lines[line] = current.toString();
                line = 1;
                current.setLength(0);
                used = 0;
            }
            current.append(ch);
            used += charWidth;
        }
        lines[line] = current.toString();
        return lines;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(UiTheme.PAPER);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        g2.dispose();
    }

    @Override
    protected void paintChildren(Graphics g) {
        super.paintChildren(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(hover ? UiTheme.MID : UiTheme.CARD_BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        if (badge != null) {
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
            FontMetrics fm = g2.getFontMetrics();
            int boxWidth = fm.stringWidth(badge) + 14;
            int boxHeight = 20;
            g2.setColor(UiTheme.TAG_GOLD_BG);
            g2.fillRoundRect(10, 10, boxWidth, boxHeight, 6, 6);
            g2.setColor(UiTheme.TAG_GOLD_FG);
            g2.drawString(badge, 17, 10 + (boxHeight - fm.getHeight()) / 2 + fm.getAscent());
        }
        g2.dispose();
    }
}