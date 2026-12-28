package campus.gui.component;

import campus.item.Item;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.LayoutManager;
import java.util.List;

/**
 * 物品卡片网格：按可用宽度自动排列 1–4 列，卡片等宽等高，不被拉伸。
 * 首页最多 4 列，分类页最多 3 列；空结果时整行显示空状态。
 */
public class CardGrid extends JPanel {

    private static final int GAP = 16;
    private static final int MIN_CARD = 250;

    private final int maxColumns;
    private final ItemHandler handler;
    private int lastContentHeight = -1;
    private int lastWidth = -1;

    public CardGrid(int maxColumns, ItemHandler handler) {
        this.maxColumns = maxColumns;
        this.handler = handler;
        setOpaque(false);
        setLayout(new Wrap());
        addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                if (getWidth() != lastWidth) {
                    lastWidth = getWidth();
                    lastContentHeight = -1;
                }
            }
        });
    }

    public void showItems(List<Item> items) {
        removeAll();
        for (final Item item : items) {
            add(new ItemCard(item, new Runnable() {
                @Override
                public void run() {
                    handler.open(item);
                }
            }));
        }
        if (items.isEmpty()) {
            add(Shell.empty("没有符合条件的物品", "换个关键词，或清空筛选条件再试试"));
        }
        revalidate();
        repaint();
    }

    private int columns(int width) {
        if (width <= 0) {
            return maxColumns;
        }
        int fit = (width + GAP) / (MIN_CARD + GAP);
        return Math.max(1, Math.min(maxColumns, fit));
    }

    @Override
    public Dimension getPreferredSize() {
        int width = getWidth();
        if (width <= 0) {
            width = maxColumns * 260 + (maxColumns - 1) * GAP;
        }
        int cols = columns(width);
        int cardWidth = (width - (cols - 1) * GAP) / cols;
        int count = getComponentCount();
        int rows = (count + cols - 1) / cols;
        int height = rows == 0 ? 0 : rows * ItemCard.heightFor(cardWidth) + (rows - 1) * GAP;
        return new Dimension(width, height);
    }

    private final class Wrap implements LayoutManager {

        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return CardGrid.this.getPreferredSize();
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return new Dimension(0, 0);
        }

        @Override
        public void layoutContainer(Container parent) {
            int width = parent.getWidth();
            int count = parent.getComponentCount();
            if (width <= 0 || count == 0) {
                return;
            }
            Component first = parent.getComponent(0);
            if (!(first instanceof ItemCard)) {
                first.setBounds(0, 0, width, first.getPreferredSize().height);
                return;
            }
            int cols = columns(width);
            int cardWidth = (width - (cols - 1) * GAP) / cols;
            int y = 0;
            for (int start = 0; start < count; start += cols) {
                int end = Math.min(count, start + cols);
                int rowHeight = 0;
                for (int i = start; i < end; i++) {
                    Component card = parent.getComponent(i);
                    if (card instanceof ItemCard) {
                        ((ItemCard) card).fitTo(cardWidth);
                    }
                    rowHeight = Math.max(rowHeight, card.getPreferredSize().height);
                    card.setBounds((i - start) * (cardWidth + GAP), y, cardWidth,
                            card.getPreferredSize().height);
                }
                y += rowHeight + GAP;
            }
            int contentHeight = y - GAP;
            if (contentHeight != parent.getHeight() && contentHeight != lastContentHeight) {
                lastContentHeight = contentHeight;
                relayoutPage();
            }
        }
    }

    /**
     * 卡片高度由列宽决定，列宽变了页面高度也要跟着变。这里把整条祖先链标记为失效，
     * 让页面画布重新按内容高度排版，避免卡片下半部分被裁掉。
     */
    private void relayoutPage() {
        Component root = javax.swing.SwingUtilities.getRoot(this);
        if (root != null) {
            root.revalidate();
        } else {
            revalidate();
        }
    }

    public interface ItemHandler {
        void open(Item item);
    }
}