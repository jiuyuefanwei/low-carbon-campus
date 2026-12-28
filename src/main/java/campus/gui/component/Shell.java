package campus.gui.component;

import campus.gui.Labels;
import campus.gui.Services;
import campus.gui.UiTheme;
import campus.item.Category;
import campus.item.Item;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagLayout;

/**
 * 设计稿共用的页面宽度、标题、色块和滚动容器。
 */
public final class Shell {

    public static JPanel page(JComponent inner) {
        return new Canvas(inner, false, UiTheme.WRAP);
    }

    /**
     * 铺满可用宽度的页面：首页、分类、我的。窗口放大或全屏时跟着变宽，
     * 只保留 24 留白，不出现两侧大片空白。
     */
    public static JPanel pageWide(JComponent inner) {
        return new Canvas(inner, false, 0);
    }

    /**
     * 占满可视高度的页面：内容自己滚动时使用（例如分类页左侧固定筛选）。
     */
    public static JPanel fill(JComponent inner) {
        return new Canvas(inner, true, 0);
    }

    /**
     * 页面画布：统一 24 留白。maxWidth 为 0 时铺满可用宽度，否则不超过该宽度并居中。
     */
    private static final class Canvas extends JPanel {

        private static final int PAD = 28;
        private final JComponent inner;
        private final boolean stretch;
        private final int maxWidth;

        private Canvas(JComponent inner, boolean stretch, int maxWidth) {
            super(null);
            this.inner = inner;
            this.stretch = stretch;
            this.maxWidth = maxWidth;
            setBackground(UiTheme.CANVAS);
            add(inner);
        }

        private int contentWidth() {
            int available = Math.max(0, getWidth() - PAD * 2);
            return maxWidth > 0 ? Math.min(maxWidth, available) : available;
        }

        @Override
        public void doLayout() {
            int width = contentWidth();
            int x = Math.max(PAD, (getWidth() - width) / 2);
            inner.setBounds(x, PAD, width, 1);
            int height = stretch ? Math.max(0, getHeight() - PAD * 2) : inner.getPreferredSize().height;
            inner.setBounds(x, PAD, width, height);
        }

        @Override
        public Dimension getPreferredSize() {
            boolean sized = getWidth() > 0;
            int available = sized ? Math.max(0, getWidth() - PAD * 2) : (maxWidth > 0 ? maxWidth : UiTheme.WRAP);
            int width = maxWidth > 0 ? Math.min(maxWidth, available) : available;
            int height = stretch
                    ? Math.max(640, getHeight())
                    : inner.getPreferredSize().height + PAD * 2;
            return new Dimension(width + PAD * 2, height);
        }
    }

    /**
     * 页面级滚动容器。隐藏滚动条，改为监听滚轮驱动滚动条模型，
     * 这样右侧不出现滚动条，但滚轮仍然可以上下浏览。
     */
    public static JScrollPane scroll(JComponent inner) {
        final JScrollPane pane = new JScrollPane(inner);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        pane.getViewport().setBackground(UiTheme.CANVAS);
        final javax.swing.JScrollBar bar = pane.getVerticalScrollBar();
        bar.setUnitIncrement(20);
        bar.setBlockIncrement(140);
        pane.addMouseWheelListener(new java.awt.event.MouseWheelListener() {
            @Override
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                int delta = e.getUnitsToScroll() * bar.getUnitIncrement();
                bar.setValue(bar.getValue() + delta);
            }
        });
        return pane;
    }

    /**
     * 卡片内部列表的滚动区：白底、隐藏滚动条、行宽跟随卡片宽度。
     * 「我的」页整页铺满窗口后，列表在这里自己滚动，不会把卡片撑破。
     */
    public static JScrollPane scrollPaper(JComponent inner) {
        WideHolder holder = new WideHolder();
        holder.setOpaque(false);
        holder.add(inner);
        final JScrollPane pane = new JScrollPane(holder);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(true);
        pane.setBackground(UiTheme.PAPER);
        pane.getViewport().setOpaque(true);
        pane.getViewport().setBackground(UiTheme.PAPER);
        pane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        pane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
        final javax.swing.JScrollBar bar = pane.getVerticalScrollBar();
        bar.setUnitIncrement(20);
        bar.setBlockIncrement(140);
        pane.addMouseWheelListener(new java.awt.event.MouseWheelListener() {
            @Override
            public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
                bar.setValue(bar.getValue() + e.getUnitsToScroll() * bar.getUnitIncrement());
            }
        });
        return pane;
    }

    /**
     * 卡片内滚动区的承载面板：宽度跟随视口，高度由内容决定。
     */
    private static final class WideHolder extends JPanel implements javax.swing.Scrollable {

        private WideHolder() {
            super(new BorderLayout());
            setOpaque(true);
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 20;
        }

        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle visibleRect, int orientation, int direction) {
            return 140;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    public static RoundedPanel paper(int pad) {
        RoundedPanel panel = new RoundedPanel(UiTheme.PAPER, UiTheme.RADIUS);
        panel.setLayout(new BorderLayout());
        panel.setBorder(UiTheme.pad(pad, pad, pad, pad));
        return panel;
    }

    public static JLabel h2(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        label.setForeground(UiTheme.INK);
        return label;
    }

    /**
     * 统一的空状态：一行主文案加一行浅色提示，居中留白。
     */
    public static JPanel empty(String title, String hint) {
        JPanel box = new JPanel(new GridBagLayout());
        box.setOpaque(false);
        box.setBorder(UiTheme.pad(40, 0, 40, 0));
        JPanel stack = new JPanel(new java.awt.GridLayout(2, 1, 0, 6));
        stack.setOpaque(false);
        JLabel head = new JLabel(title, javax.swing.SwingConstants.CENTER);
        head.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        head.setForeground(UiTheme.INK);
        JLabel sub = new JLabel(hint, javax.swing.SwingConstants.CENTER);
        sub.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        sub.setForeground(UiTheme.MUTED);
        stack.add(head);
        stack.add(sub);
        box.add(stack);
        return box;
    }

    public static JLabel h3(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, UiTheme.SECTION));
        label.setForeground(UiTheme.INK);
        return label;
    }

    public static JLabel meta(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        label.setForeground(UiTheme.MUTED);
        return label;
    }

    public static JLabel price(String text, int size) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.font(Font.BOLD, size));
        label.setForeground(UiTheme.PRIMARY);
        return label;
    }

    public static JPanel thumb(int width, int height, Color fill) {
        RoundedPanel block = new RoundedPanel(fill, UiTheme.RADIUS_CTRL);
        block.setPreferredSize(new Dimension(width, height));
        block.setMinimumSize(new Dimension(width, height));
        return block;
    }

    /**
     * 有图片时显示圆角图片，没有图片时回退为色块。
     */
    public static JPanel thumb(String imagePath, int width, int height, Color fill) {
        java.awt.Image image = Images.load(imagePath);
        JPanel block;
        if (image == null) {
            block = thumb(width, height, fill);
        } else {
            block = new ImagePanel(image, fill, UiTheme.RADIUS_CTRL);
        }
        block.setPreferredSize(new Dimension(width, height));
        block.setMinimumSize(new Dimension(width, height));
        return block;
    }

    public static Color thumbColor(Long id) {
        Color[] colors = {UiTheme.PRIMARY, UiTheme.ACCENT, UiTheme.MID};
        if (id == null) {
            return UiTheme.PRIMARY;
        }
        return colors[(int) (Math.abs(id) % colors.length)];
    }

    public static String categoryMark(String name) {
        if (name == null || name.isEmpty()) {
            return "其";
        }
        if (name.contains("书")) {
            return "书";
        }
        if (name.contains("电子")) {
            return "电";
        }
        if (name.contains("生活")) {
            return "生";
        }
        if (name.contains("体育")) {
            return "体";
        }
        return name.substring(0, 1);
    }

    public static String itemMeta(Item item) {
        Category category = Services.get().items().getCategory(item.getCategoryId());
        User seller = Services.get().users().getUserById(item.getSellerId());
        String categoryName = category == null ? "" : category.getName();
        return seller.getDisplayName() + " · " + categoryName + " · " + Labels.itemStatus(item.getStatus());
    }

    public static String firstChar(String text) {
        if (text == null || text.trim().isEmpty()) {
            return "青";
        }
        return text.trim().substring(0, 1);
    }

    private Shell() {
    }
}
