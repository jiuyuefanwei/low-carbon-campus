package campus.gui.panel;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.ItemDetailDialog;
import campus.gui.Labels;
import campus.gui.MainFrame;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.GhostButton;
import campus.gui.component.PrimaryButton;
import campus.gui.component.Tables;
import campus.item.Category;
import campus.item.Item;
import campus.item.ItemQuery;
import campus.user.User;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * 物品列表。浏览、我的发布、我的收藏共用一张表。
 */
public class ItemListPanel extends JPanel implements DataChangeListener {

    public enum Mode {
        BROWSE, MINE, FAVORITE
    }

    private final MainFrame frame;
    private final Mode mode;
    private final JComboBox categoryBox = new JComboBox();
    private final JTextField keyword = new JTextField(16);
    private final JTextField minPrice = new JTextField(6);
    private final JTextField maxPrice = new JTextField(6);
    private final DefaultTableModel model = Tables.model("名称", "分类", "价格", "状态", "发布人");
    private final JTable table = Tables.table(model);
    private final JLabel empty = new JLabel(" ");
    private final List<Item> rows = new ArrayList<Item>();

    public ItemListPanel(MainFrame frame, Mode mode) {
        this.frame = frame;
        this.mode = mode;
        setLayout(new BorderLayout(16, 12));
        setBackground(UiTheme.CANVAS);
        setBorder(UiTheme.pad(20, 24, 16, 24));
        add(buildHeader(), BorderLayout.NORTH);
        JPanel tableCard = new JPanel(new BorderLayout());
        tableCard.setBackground(UiTheme.PAPER);
        tableCard.setBorder(UiTheme.cardBorder());
        tableCard.add(Tables.scroll(table), BorderLayout.CENTER);
        tableCard.add(buildFooter(), BorderLayout.SOUTH);
        if (mode == Mode.BROWSE) {
            add(buildSideFilter(), BorderLayout.WEST);
        }
        add(tableCard, BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        reload();
    }

    public void applyKeyword(String text) {
        keyword.setText(text == null ? "" : text);
        reload();
    }

    private JPanel buildSideFilter() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(UiTheme.PAPER);
        side.setBorder(UiTheme.cardBorder());
        side.setPreferredSize(new Dimension(200, 400));
        JLabel title = new JLabel("筛选");
        title.setFont(UiTheme.font(Font.BOLD, UiTheme.SECTION));
        title.setForeground(UiTheme.INK);
        side.add(title, BorderLayout.NORTH);
        JPanel filters = new JPanel(new GridLayout(0, 1, 0, 8));
        filters.setOpaque(false);
        filters.setBorder(UiTheme.pad(12, 0, 0, 0));
        fillCategories();
        filters.add(new JLabel("分类"));
        filters.add(categoryBox);
        filters.add(new JLabel("最低价"));
        filters.add(minPrice);
        filters.add(new JLabel("最高价"));
        filters.add(maxPrice);
        PrimaryButton search = new PrimaryButton("确定");
        search.setPreferredSize(new Dimension(160, 36));
        search.addActionListener(e -> reload());
        GhostButton clear = new GhostButton("清空");
        clear.addActionListener(e -> clearFilters());
        filters.add(search);
        filters.add(clear);
        side.add(filters, BorderLayout.NORTH);
        return side;
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        JLabel title = new JLabel(titleText());
        title.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        title.setForeground(UiTheme.INK);
        header.add(title, BorderLayout.NORTH);
        if (mode != Mode.BROWSE) {
            header.add(buildFilters(), BorderLayout.SOUTH);
        } else {
            JPanel keywordRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            keywordRow.setOpaque(false);
            keyword.setPreferredSize(new Dimension(220, 32));
            keywordRow.add(new JLabel("关键词"));
            keywordRow.add(keyword);
            PrimaryButton search = new PrimaryButton("搜索");
            search.setPreferredSize(new Dimension(88, 32));
            search.addActionListener(e -> reload());
            keywordRow.add(search);
            keyword.addActionListener(e -> reload());
            header.add(keywordRow, BorderLayout.SOUTH);
        }
        return header;
    }

    private JPanel buildFilters() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);
        fillCategories();
        categoryBox.setPreferredSize(new Dimension(140, 32));
        keyword.setPreferredSize(new Dimension(180, 32));
        minPrice.setPreferredSize(new Dimension(72, 32));
        maxPrice.setPreferredSize(new Dimension(72, 32));
        row.add(new JLabel("分类"));
        row.add(categoryBox);
        row.add(new JLabel("关键词"));
        row.add(keyword);
        row.add(new JLabel("最低价"));
        row.add(minPrice);
        row.add(new JLabel("最高价"));
        row.add(maxPrice);
        PrimaryButton search = new PrimaryButton("搜索");
        search.setPreferredSize(new Dimension(88, 32));
        search.addActionListener(e -> reload());
        GhostButton clear = new GhostButton("清空");
        clear.setPreferredSize(new Dimension(72, 32));
        clear.addActionListener(e -> clearFilters());
        row.add(search);
        row.add(clear);
        keyword.addActionListener(e -> reload());
        minPrice.addActionListener(e -> reload());
        maxPrice.addActionListener(e -> reload());
        return row;
    }

    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        empty.setForeground(UiTheme.MUTED);
        footer.add(empty, BorderLayout.WEST);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(action("查看详情", e -> withSelected(this::openDetail)));
        if (mode == Mode.BROWSE) {
            actions.add(action("收藏", e -> withSelected(this::collect)));
            actions.add(action("取消收藏", e -> withSelected(this::uncollect)));
            actions.add(action("发起意向", e -> withSelected(this::offer)));
        } else if (mode == Mode.MINE) {
            actions.add(action("修改", e -> withSelected(item -> frame.openPublish(item))));
            actions.add(action("下架", e -> withSelected(this::withdraw)));
        } else {
            actions.add(action("取消收藏", e -> withSelected(this::uncollect)));
            actions.add(action("发起意向", e -> withSelected(this::offer)));
        }
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private GhostButton action(String text, java.awt.event.ActionListener listener) {
        GhostButton button = new GhostButton(text);
        button.setPreferredSize(new Dimension(100, 34));
        button.addActionListener(listener);
        return button;
    }

    private String titleText() {
        if (mode == Mode.MINE) {
            return "我的发布";
        }
        if (mode == Mode.FAVORITE) {
            return "我的收藏";
        }
        return "浏览物品";
    }

    @Override
    public void onDataChanged(String event) {
        if (DataChangeBus.ITEMS.equals(event) || DataChangeBus.TRADES.equals(event)
                || DataChangeBus.ALL.equals(event)) {
            fillCategories();
            reload();
        }
    }

    private void clearFilters() {
        categoryBox.setSelectedIndex(0);
        keyword.setText("");
        minPrice.setText("");
        maxPrice.setText("");
        reload();
    }

    private void reload() {
        rows.clear();
        model.setRowCount(0);
        try {
            List<Item> items = loadItems();
            for (Item item : items) {
                rows.add(item);
                Category category = Services.get().items().getCategory(item.getCategoryId());
                User seller = Services.get().users().getUserById(item.getSellerId());
                model.addRow(new Object[]{
                        item.getName(),
                        category == null ? "" : category.getName(),
                        Labels.price(item.getExpectedPrice()),
                        Labels.itemStatus(item.getStatus()),
                        seller.getDisplayName()
                });
            }
            empty.setText(rows.isEmpty() ? "没有符合条件的物品" : "共 " + rows.size() + " 件");
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private List<Item> loadItems() {
        if (mode == Mode.MINE) {
            return filterLocal(Services.get().items().listMyItem(Session.getInstance().currentUser().getId()));
        }
        if (mode == Mode.FAVORITE) {
            return filterLocal(Services.get().items().listMyCollect(Session.getInstance().currentUser().getId()));
        }
        ItemQuery query = new ItemQuery();
        query.setKeyword(blankToNull(keyword.getText()));
        query.setStatus(Item.STATUS_AVAILABLE);
        CategoryOption selected = (CategoryOption) categoryBox.getSelectedItem();
        if (selected != null) {
            query.setCategoryId(selected.id);
        }
        query.setMinPrice(Ui.parsePrice(minPrice.getText()));
        query.setMaxPrice(Ui.parsePrice(maxPrice.getText()));
        return Services.get().items().searchItem(query);
    }

    private List<Item> filterLocal(List<Item> source) {
        String word = blankToNull(keyword.getText());
        CategoryOption selected = (CategoryOption) categoryBox.getSelectedItem();
        Long categoryId = selected == null ? null : selected.id;
        Double min = Ui.parsePrice(minPrice.getText());
        Double max = Ui.parsePrice(maxPrice.getText());
        List<Item> result = new ArrayList<Item>();
        for (Item item : source) {
            if (categoryId != null && !categoryId.equals(item.getCategoryId())) {
                continue;
            }
            if (word != null) {
                String blob = (nullToEmpty(item.getName()) + " "
                        + nullToEmpty(item.getDescription()) + " "
                        + nullToEmpty(item.getTags())).toLowerCase();
                if (!blob.contains(word.toLowerCase())) {
                    continue;
                }
            }
            double price = item.getExpectedPrice() == null ? 0 : item.getExpectedPrice();
            if (min != null && price < min) {
                continue;
            }
            if (max != null && price > max) {
                continue;
            }
            result.add(item);
        }
        return result;
    }

    private void fillCategories() {
        Object previous = categoryBox.getSelectedItem();
        categoryBox.removeAllItems();
        categoryBox.addItem(new CategoryOption(null, "全部"));
        for (Category category : Services.get().items().listActiveCategories()) {
            categoryBox.addItem(new CategoryOption(category.getId(), category.getName()));
        }
        if (previous != null) {
            categoryBox.setSelectedItem(previous);
        }
    }

    private void withSelected(ItemAction action) {
        int row = table.getSelectedRow();
        if (row < 0 || row >= rows.size()) {
            Ui.showError(this, "请先选择一件物品");
            return;
        }
        try {
            action.run(rows.get(row));
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void openDetail(Item item) {
        new ItemDetailDialog(SwingUtilities.getWindowAncestor(this), item).setVisible(true);
    }

    private void collect(Item item) {
        Services.get().items().collectItem(Session.getInstance().currentUser().getId(), item.getId());
        DataChangeBus.get().fire(DataChangeBus.ITEMS);
        Ui.showInfo(this, "已收藏");
    }

    private void uncollect(Item item) {
        Services.get().items().cancelCollect(Session.getInstance().currentUser().getId(), item.getId());
        DataChangeBus.get().fire(DataChangeBus.ITEMS);
    }

    private void offer(Item item) {
        new ItemDetailDialog(SwingUtilities.getWindowAncestor(this), item).setVisible(true);
    }

    private void withdraw(Item item) {
        if (!Ui.confirm(this, "确定下架「" + item.getName() + "」吗？进行中的流转会一并取消。")) {
            return;
        }
        Services.get().items().withdrawItem(Session.getInstance().currentUser().getId(), item.getId());
        OperationLogger.getInstance().takeDown(item.getId());
        DataChangeBus.get().fireAll();
    }

    private static String blankToNull(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }

    private static String nullToEmpty(String text) {
        return text == null ? "" : text;
    }

    private interface ItemAction {
        void run(Item item);
    }

    private static final class CategoryOption {
        private final Long id;
        private final String name;

        private CategoryOption(Long id, String name) {
            this.id = id;
            this.name = name;
        }

        @Override
        public String toString() {
            return name;
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof CategoryOption)) {
                return false;
            }
            CategoryOption option = (CategoryOption) other;
            if (id == null) {
                return option.id == null;
            }
            return id.equals(option.id);
        }

        @Override
        public int hashCode() {
            return id == null ? 0 : id.hashCode();
        }
    }
}
