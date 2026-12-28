package campus.gui.panel;

import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.MainFrame;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.CardGrid;
import campus.gui.component.GhostButton;
import campus.gui.component.LineIcon;
import campus.gui.component.PrimaryButton;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.item.Category;
import campus.item.Item;
import campus.item.ItemQuery;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 「分类」：左侧固定的类别与价格筛选，右侧结果头（数量、已选条件、排序）加卡片网格。
 * 结果区自己滚动，筛选始终可见。
 */
public class BrowsePanel extends JPanel implements DataChangeListener {

    private static final String[] SORTS = {"最新发布", "价格从低到高", "价格从高到低"};

    private final MainFrame frame;
    private final CardGrid grid;
    private final JLabel count = Shell.h3("共 0 件在架物品");
    private final JComboBox<String> sort = new JComboBox<String>(SORTS);
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JTextField minPrice = new JTextField();
    private final JTextField maxPrice = new JTextField();
    private final JPanel categoryStack = new JPanel();
    private final List<FilterLink> links = new ArrayList<FilterLink>();
    private Long categoryId;
    private String keyword;
    private boolean loading;

    public BrowsePanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout(20, 0));
        setOpaque(false);
        grid = new CardGrid(5, new CardGrid.ItemHandler() {
            @Override
            public void open(Item item) {
                frame.openDetail(item);
            }
        });
        add(filter(), BorderLayout.WEST);
        add(results(), BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        reload();
    }

    public void apply(Long categoryId, String keyword) {
        this.categoryId = categoryId;
        this.keyword = blankToNull(keyword);
        markCategory();
        reload();
    }

    private RoundedPanel filter() {
        RoundedPanel side = Shell.paper(20);
        side.setPreferredSize(new Dimension(210, 520));
        JPanel stack = new JPanel();
        stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS));
        stack.setOpaque(false);

        JLabel catTitle = Shell.h3("分类");
        catTitle.setAlignmentX(LEFT_ALIGNMENT);
        stack.add(catTitle);
        stack.add(Box.createVerticalStrut(10));

        categoryStack.setLayout(new BoxLayout(categoryStack, BoxLayout.Y_AXIS));
        categoryStack.setOpaque(false);
        categoryStack.setAlignmentX(LEFT_ALIGNMENT);
        stack.add(categoryStack);
        stack.add(Box.createVerticalStrut(14));

        JLabel priceTitle = Shell.h3("价格区间");
        priceTitle.setAlignmentX(LEFT_ALIGNMENT);
        stack.add(priceTitle);
        stack.add(Box.createVerticalStrut(8));

        JPanel prices = new JPanel(new BorderLayout(6, 0));
        prices.setOpaque(false);
        prices.setAlignmentX(LEFT_ALIGNMENT);
        prices.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        stylePrice(minPrice, "最低价");
        stylePrice(maxPrice, "最高价");
        prices.add(minPrice, BorderLayout.WEST);
        JLabel dash = new JLabel("—", javax.swing.SwingConstants.CENTER);
        dash.setForeground(UiTheme.MUTED);
        prices.add(dash, BorderLayout.CENTER);
        prices.add(maxPrice, BorderLayout.EAST);
        stack.add(prices);
        stack.add(prices);
        stack.add(Box.createVerticalStrut(10));

        PrimaryButton ok = new PrimaryButton("应用筛选");
        ok.setAlignmentX(LEFT_ALIGNMENT);
        ok.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        ok.addActionListener(e -> reload());
        stack.add(ok);
        stack.add(Box.createVerticalStrut(6));

        GhostButton clear = new GhostButton("清空条件");
        clear.setAlignmentX(LEFT_ALIGNMENT);
        clear.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        clear.addActionListener(e -> {
            categoryId = null;
            keyword = null;
            resetPrice(minPrice);
            resetPrice(maxPrice);
            frame.clearHeaderSearch();
            markCategory();
            reload();
        });
        stack.add(clear);

        side.add(stack, BorderLayout.NORTH);
        reloadCategories();
        return side;
    }

    /**
     * 价格输入框：用灰色占位提示「最低价 / 最高价」，聚焦后清空、失焦为空时恢复。
     */
    private void stylePrice(final JTextField field, final String hint) {
        field.setPreferredSize(new Dimension(76, 34));
        field.setBorder(UiTheme.fieldBorder());
        field.setBackground(UiTheme.PAPER);
        field.setForeground(UiTheme.MUTED);
        field.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        field.setToolTipText(hint);
        field.putClientProperty("hint", hint);
        field.setText(hint);
        field.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                if (hint.equals(field.getText())) {
                    field.setText("");
                    field.setForeground(UiTheme.INK);
                }
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                if (field.getText() == null || field.getText().trim().isEmpty()) {
                    resetPrice(field);
                }
            }
        });
    }

    private void resetPrice(JTextField field) {
        Object hint = field.getClientProperty("hint");
        field.setText(hint == null ? "" : hint.toString());
        field.setForeground(UiTheme.MUTED);
    }

    private static String priceText(JTextField field) {
        String text = field.getText() == null ? "" : field.getText().trim();
        Object hint = field.getClientProperty("hint");
        return hint != null && hint.equals(text) ? "" : text;
    }

    private JPanel results() {
        JPanel block = new JPanel(new BorderLayout(0, 12));
        block.setOpaque(false);
        block.add(head(), BorderLayout.NORTH);
        JScrollPane scroll = Shell.scroll(grid);
        scroll.setOpaque(false);
        block.add(scroll, BorderLayout.CENTER);
        return block;
    }

    private JPanel head() {
        JPanel head = new JPanel(new BorderLayout(0, 10));
        head.setOpaque(false);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(count, BorderLayout.WEST);

        JPanel sortRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        sortRow.setOpaque(false);
        sortRow.add(Shell.meta("排序"));
        sort.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        sort.setBackground(UiTheme.PAPER);
        sort.setForeground(UiTheme.INK);
        sort.setPreferredSize(new Dimension(136, 32));
        sort.addActionListener(e -> {
            if (!loading) {
                reload();
            }
        });
        sortRow.add(sort);
        top.add(sortRow, BorderLayout.EAST);
        head.add(top, BorderLayout.NORTH);

        chips.setOpaque(false);
        head.add(chips, BorderLayout.CENTER);
        return head;
    }

    /**
     * 类别由管理员维护，数据变化时重建筛选列表；当前类别被停用时回到「全部」。
     */
    private void reloadCategories() {
        categoryStack.removeAll();
        links.clear();
        FilterLink all = new FilterLink("全部", null);
        links.add(all);
        categoryStack.add(all);
        List<Category> active = Services.get().items().listActiveCategories();
        for (Category category : active) {
            FilterLink link = new FilterLink(category.getName(), category.getId());
            links.add(link);
            categoryStack.add(link);
        }
        markCategory();
        categoryStack.revalidate();
        categoryStack.repaint();
    }

    @Override
    public void onDataChanged(String event) {
        reloadCategories();
        reload();
    }

    private void reload() {
        loading = true;
        try {
            ItemQuery query = new ItemQuery();
            query.setKeyword(keyword);
            query.setStatus(Item.STATUS_AVAILABLE);
            query.setCategoryId(categoryId);
            query.setMinPrice(Ui.parsePrice(priceText(minPrice)));
            query.setMaxPrice(Ui.parsePrice(priceText(maxPrice)));
            List<Item> items = Services.get().items().searchItem(query);
            applySort(items);
            count.setText("共 " + items.size() + " 件在架物品");
            refreshChips();
            grid.showItems(items);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        } finally {
            loading = false;
        }
    }

    private void applySort(List<Item> items) {
        if (sort.getSelectedIndex() == 0) {
            return;
        }
        final boolean asc = sort.getSelectedIndex() == 1;
        Collections.sort(items, new Comparator<Item>() {
            @Override
            public int compare(Item left, Item right) {
                int result = Double.compare(priceOf(left), priceOf(right));
                return asc ? result : -result;
            }
        });
    }

    private static double priceOf(Item item) {
        Double price = item.getExpectedPrice();
        return price == null ? 0 : price;
    }

    /**
     * 已选条件：分类、关键词、价格区间各一枚可关闭的胶囊。
     */
    private void refreshChips() {
        chips.removeAll();
        if (categoryId != null) {
            Category category = Services.get().items().getCategory(categoryId);
            chips.add(new Chip(category == null ? "已选分类" : category.getName(), new Runnable() {
                @Override
                public void run() {
                    categoryId = null;
                    markCategory();
                    reload();
                }
            }));
        }
        if (keyword != null) {
            chips.add(new Chip("“" + keyword + "”", new Runnable() {
                @Override
                public void run() {
                    keyword = null;
                    frame.clearHeaderSearch();
                    reload();
                }
            }));
        }
        String min = priceText(minPrice);
        String max = priceText(maxPrice);
        if (!min.isEmpty() || !max.isEmpty()) {
            chips.add(new Chip("¥" + (min.isEmpty() ? "不限" : min) + " — ¥" + (max.isEmpty() ? "不限" : max),
                    new Runnable() {
                        @Override
                        public void run() {
                            resetPrice(minPrice);
                            resetPrice(maxPrice);
                            reload();
                        }
                    }));
        }
        chips.revalidate();
        chips.repaint();
    }

    private void markCategory() {
        for (FilterLink link : links) {
            link.mark(categoryId == null ? link.id == null : link.id != null && link.id.equals(categoryId));
        }
    }

    private static String blankToNull(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }

    /**
     * 已选条件胶囊：浅绿底、主色字，右侧叉号可一键移除。
     */
    private static final class Chip extends JPanel {
        private Chip(String text, final Runnable onRemove) {
            setOpaque(false);
            setLayout(new FlowLayout(FlowLayout.LEFT, 6, 0));
            setBorder(UiTheme.pad(0, 10, 0, 6));
            JLabel label = new JLabel(text);
            label.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
            label.setForeground(UiTheme.PRIMARY);
            label.setPreferredSize(new Dimension(label.getPreferredSize().width,
                    label.getPreferredSize().height));
            add(label);

            JLabel close = new JLabel("×");
            close.setFont(UiTheme.font(Font.PLAIN, 14));
            close.setForeground(UiTheme.MUTED);
            close.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            close.setToolTipText("移除该条件");
            close.addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseClicked(java.awt.event.MouseEvent e) {
                    if (onRemove != null) {
                        onRemove.run();
                    }
                }
            });
            add(close);
            setPreferredSize(new Dimension(getPreferredSize().width, 26));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(UiTheme.TINT);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 13, 13);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * 分类筛选行：16px 线性图标 + 文案，圆角选中态，悬停浅底。
     */
    private final class FilterLink extends JButton {
        private final Long id;
        private final String name;
        private boolean on;

        private FilterLink(String text, Long id) {
            super(text);
            this.id = id;
            this.name = text;
            setHorizontalAlignment(LEFT);
            setBorderPainted(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(UiTheme.pad(0, 12, 0, 12));
            setIconTextGap(8);
            setPreferredSize(new Dimension(178, 34));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
            addActionListener(e -> {
                categoryId = id;
                markCategory();
                reload();
            });
            mark(false);
        }

        private void mark(boolean on) {
            this.on = on;
            setForeground(on ? UiTheme.PRIMARY : UiTheme.INK);
            setFont(UiTheme.font(on ? Font.BOLD : Font.PLAIN, UiTheme.BODY));
            setIcon(new LineIcon(LineIcon.Kind.of(name), on ? UiTheme.PRIMARY : UiTheme.MUTED));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (on) {
                g2.setColor(UiTheme.TINT);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            } else if (getModel().isRollover()) {
                g2.setColor(UiTheme.HOVER);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}