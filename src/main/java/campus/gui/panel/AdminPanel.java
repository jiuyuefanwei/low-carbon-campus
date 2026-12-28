package campus.gui.panel;

import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.MainFrame;
import campus.gui.PanelFactory;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.BrandMark;
import campus.gui.component.FieldLabel;
import campus.gui.component.GhostButton;
import campus.gui.component.PrimaryButton;
import campus.gui.component.Shell;
import campus.gui.component.Tables;
import campus.item.Category;
import campus.item.Item;
import campus.user.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理控制台：独立整屏，自带顶栏与侧栏，右上有返回学生端和退出入口。
 * 用户、物品审核、类别维护、全平台统计各自带筛选。
 */
public class AdminPanel extends JPanel implements DataChangeListener {

    /** 侧栏底色：主色压暗并降饱和，和用户端的绿同族，但更沉稳。 */
    private static final Color ASIDE = new Color(0x1F4F43);
    /** 侧栏宽 216，左右内边距各 16，导航项正好占满 184。 */
    private static final int NAV_WIDTH = 184;

    private final MainFrame frame;
    private final CardLayout pages = new CardLayout();
    private final JPanel body = new JPanel(pages);
    private final UserTab users = new UserTab();
    private final ItemTab items = new ItemTab();
    private final CategoryTab categories = new CategoryTab();
    private final StatsPanel stats = new StatsPanel(true);
    private final AdminNav usersBtn = new AdminNav("用户管理");
    private final AdminNav itemsBtn = new AdminNav("物品审核");
    private final AdminNav catsBtn = new AdminNav("类别维护");
    private final AdminNav statsBtn = new AdminNav("全平台统计");

    public AdminPanel(MainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());
        setBackground(UiTheme.CANVAS);
        add(buildAside(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(UiTheme.CANVAS);
        main.add(buildBar(), BorderLayout.NORTH);
        body.setBackground(UiTheme.CANVAS);
        body.add(wrapPage("用户管理", "启用、禁用校园账号", users), "0");
        body.add(wrapPage("物品审核", "查看全平台物品，违规内容可直接下架", items), "1");
        body.add(wrapPage("类别维护", "类别停用后不再出现在发布选项中", categories), "2");
        body.add(wrapPage("", "", stats), "3");
        main.add(body, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);

        usersBtn.addActionListener(e -> selectTab(0));
        itemsBtn.addActionListener(e -> selectTab(1));
        catsBtn.addActionListener(e -> selectTab(2));
        statsBtn.addActionListener(e -> selectTab(3));
        DataChangeBus.get().add(this);
        selectTab(0);
        reload();
    }

    public void selectTab(int index) {
        pages.show(body, String.valueOf(index));
        usersBtn.mark(index == 0);
        itemsBtn.mark(index == 1);
        catsBtn.mark(index == 2);
        statsBtn.mark(index == 3);
    }

    private JPanel buildBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(UiTheme.PAPER);
        bar.setPreferredSize(new Dimension(800, 60));
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE),
                UiTheme.pad(0, 24, 0, 24)));

        JPanel title = new JPanel();
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.setOpaque(false);
        JLabel name = new JLabel("管理控制台");
        name.setFont(UiTheme.font(Font.BOLD, 18));
        name.setForeground(UiTheme.INK);
        User user = Session.getInstance().currentUser();
        JLabel who = new JLabel((user == null ? "管理员" : user.getDisplayName())
                + " · 管理员账号");
        who.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        who.setForeground(UiTheme.MUTED);
        title.add(Box.createVerticalGlue());
        title.add(name);
        title.add(Box.createVerticalStrut(2));
        title.add(who);
        title.add(Box.createVerticalGlue());
        bar.add(title, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 12));
        actions.setOpaque(false);
        GhostButton back = new GhostButton("返回学生端");
        back.setPreferredSize(new Dimension(112, 34));
        back.addActionListener(e -> frame.showPanel(PanelFactory.HOME));
        GhostButton logout = new GhostButton("退出登录");
        logout.setPreferredSize(new Dimension(96, 34));
        logout.addActionListener(e -> frame.logout());
        actions.add(back);
        actions.add(logout);
        bar.add(actions, BorderLayout.EAST);
        return bar;
    }

    private JPanel buildAside() {
        JPanel column = new JPanel();
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        column.setBackground(ASIDE);
        column.setPreferredSize(new Dimension(216, 400));
        column.setBorder(UiTheme.pad(22, 16, 18, 16));
        column.add(brand());
        column.add(Box.createVerticalStrut(16));
        column.add(divider());
        column.add(Box.createVerticalStrut(14));
        column.add(usersBtn);
        column.add(Box.createVerticalStrut(4));
        column.add(itemsBtn);
        column.add(Box.createVerticalStrut(4));
        column.add(catsBtn);
        column.add(Box.createVerticalStrut(4));
        column.add(statsBtn);
        column.add(Box.createVerticalGlue());
        column.add(identity());
        return column;
    }

    private JPanel brand() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        row.add(new BrandMark(34));
        JPanel words = new JPanel();
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.setOpaque(false);
        JLabel word = new JLabel("青叶");
        word.setFont(UiTheme.font(Font.BOLD, 17));
        word.setForeground(Color.WHITE);
        JLabel sub = new JLabel("管理后台");
        sub.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        sub.setForeground(new Color(255, 255, 255, 170));
        words.add(word);
        words.add(sub);
        row.add(words);
        return row;
    }

    private JPanel divider() {
        JPanel line = new JPanel();
        line.setBackground(new Color(255, 255, 255, 34));
        line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        line.setPreferredSize(new Dimension(10, 1));
        return line;
    }

    /**
     * 侧栏底部身份块：当前登录的管理员，半透明圆角底。
     */
    private JPanel identity() {
        JPanel box = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 26));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
                g2.dispose();
            }
        };
        box.setOpaque(false);
        box.setBorder(UiTheme.pad(10, 12, 10, 12));
        box.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        box.setPreferredSize(new Dimension(10, 62));

        JLabel avatar = new JLabel("管", SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 46));
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setOpaque(false);
        avatar.setForeground(Color.WHITE);
        avatar.setFont(UiTheme.font(Font.BOLD, 14));
        avatar.setPreferredSize(new Dimension(32, 32));
        box.add(avatar, BorderLayout.WEST);

        User user = Session.getInstance().currentUser();
        JPanel words = new JPanel();
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.setOpaque(false);
        JLabel name = new JLabel(user == null ? "管理员" : user.getDisplayName());
        name.setFont(UiTheme.font(Font.BOLD, UiTheme.META));
        name.setForeground(Color.WHITE);
        JLabel role = new JLabel("管理员账号");
        role.setFont(UiTheme.font(Font.PLAIN, UiTheme.META - 1));
        role.setForeground(new Color(255, 255, 255, 170));
        words.add(name);
        words.add(role);
        box.add(words, BorderLayout.CENTER);
        return box;
    }

    private JPanel wrapPage(String title, String subtitle, JPanel page) {
        JPanel wrap = new JPanel(new BorderLayout(0, 14));
        wrap.setBackground(UiTheme.CANVAS);
        wrap.setBorder(UiTheme.pad(22, 28, 22, 28));
        if (title != null && !title.isEmpty()) {
            wrap.add(head(title, subtitle), BorderLayout.NORTH);
        }
        wrap.add(card(page), BorderLayout.CENTER);
        return wrap;
    }

    /**
     * 页面标题：主色竖条 + 标题 + 一句说明，和用户端的区块标题写法一致。
     */
    private JPanel head(String title, String subtitle) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        row.setOpaque(false);

        JPanel accent = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UiTheme.PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 3, 3);
                g2.dispose();
            }
        };
        accent.setOpaque(false);
        accent.setPreferredSize(new Dimension(4, 38));
        row.add(accent);

        JPanel words = new JPanel();
        words.setLayout(new BoxLayout(words, BoxLayout.Y_AXIS));
        words.setOpaque(false);
        JLabel heading = new JLabel(title);
        heading.setFont(UiTheme.font(Font.BOLD, 20));
        heading.setForeground(UiTheme.INK);
        words.add(heading);
        if (subtitle != null && !subtitle.isEmpty()) {
            JLabel sub = new JLabel(subtitle);
            sub.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
            sub.setForeground(UiTheme.MUTED);
            sub.setBorder(UiTheme.pad(3, 0, 0, 0));
            words.add(sub);
        }
        row.add(words);
        return row;
    }

    /**
     * 内容卡片：白底圆角 + 细描边，表格和筛选都收在卡片里。
     */
    private JPanel card(final JPanel content) {
        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(UiTheme.PAPER);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(UiTheme.CARD_BORDER);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(UiTheme.pad(20, 20, 20, 20));
        card.add(content, BorderLayout.CENTER);
        return card;
    }

    @Override
    public void onDataChanged(String event) {
        reload();
    }

    private void reload() {
        users.reload();
        items.reload();
        categories.reload();
    }

    private long adminId() {
        return Session.getInstance().currentUser().getId();
    }

    private JComboBox<String> combo(String... items) {
        JComboBox<String> box = new JComboBox<String>(items);
        box.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        box.setBackground(UiTheme.PAPER);
        box.setForeground(UiTheme.INK);
        box.setPreferredSize(new Dimension(120, 34));
        return box;
    }

    private JTextField search(String hint, final Runnable onChange) {
        JTextField field = new HintField(hint);
        field.setPreferredSize(new Dimension(220, 34));
        field.setBorder(UiTheme.fieldBorder());
        field.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        field.setToolTipText(hint);
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                onChange.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                onChange.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                onChange.run();
            }
        });
        return field;
    }

    /**
     * 工具栏：左侧筛选与计数，右侧页面级操作按钮，表格占满剩余高度。
     */
    private JPanel toolbar(JTextField keyword, JComboBox<String> status, JLabel count, JComponent... right) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        if (keyword != null) {
            left.add(keyword);
        }
        if (status != null) {
            left.add(status);
        }
        if (count != null) {
            left.add(count);
        }
        row.add(left, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        for (JComponent component : right) {
            actions.add(component);
        }
        row.add(actions, BorderLayout.EAST);
        return row;
    }

    private final class UserTab extends JPanel {
        private final DefaultTableModel model = Tables.model("账号", "昵称", "角色", "信用", "状态");
        private final JTable table = Tables.table(model);
        private final JTextField keyword = search("按账号或昵称搜索", new Runnable() {
            @Override
            public void run() {
                reload();
            }
        });
        private final JComboBox<String> status = combo("全部状态", "正常", "已禁用");
        private final JLabel count = Shell.meta(" ");
        private final List<User> rows = new ArrayList<User>();

        private UserTab() {
            setLayout(new BorderLayout(0, 10));
            setOpaque(false);
            add(toolbar(keyword, status, count,
                    button("禁用账号", e -> withSelected(this::disable)),
                    button("恢复账号", e -> withSelected(this::enable))), BorderLayout.NORTH);
            add(Tables.scroll(table), BorderLayout.CENTER);
            status.addActionListener(e -> reload());
        }

        private void reload() {
            rows.clear();
            model.setRowCount(0);
            try {
                String key = keyword.getText() == null ? "" : keyword.getText().trim().toLowerCase();
                for (User user : Services.get().users().listUsers(adminId())) {
                    if (!key.isEmpty()
                            && !user.getUsername().toLowerCase().contains(key)
                            && !user.getDisplayName().toLowerCase().contains(key)) {
                        continue;
                    }
                    if (status.getSelectedIndex() == 1 && !User.STATUS_ACTIVE.equals(user.getStatus())) {
                        continue;
                    }
                    if (status.getSelectedIndex() == 2 && !User.STATUS_DISABLED.equals(user.getStatus())) {
                        continue;
                    }
                    rows.add(user);
                    model.addRow(new Object[]{
                            user.getUsername(),
                            user.getDisplayName(),
                            Labels.role(user.getRole()),
                            user.getCreditScore(),
                            Labels.accountStatus(user.getStatus())
                    });
                }
                count.setText("共 " + rows.size() + " 个账号");
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void withSelected(UserAction action) {
            int row = table.getSelectedRow();
            if (row < 0 || row >= rows.size()) {
                Ui.showError(AdminPanel.this, "请先选择一个用户");
                return;
            }
            try {
                action.run(rows.get(row));
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void disable(User user) {
            if (!Ui.confirm(AdminPanel.this, "确定禁用账号「" + user.getUsername() + "」吗？")) {
                return;
            }
            Services.get().users().disableUser(adminId(), user.getId());
            DataChangeBus.get().fire(DataChangeBus.USERS);
        }

        private void enable(User user) {
            Services.get().users().enableUser(adminId(), user.getId());
            DataChangeBus.get().fire(DataChangeBus.USERS);
        }
    }

    private final class ItemTab extends JPanel {
        private final DefaultTableModel model = Tables.model("名称", "发布人", "分类", "状态");
        private final JTable table = Tables.table(model);
        private final JTextField keyword = search("按物品名称搜索", new Runnable() {
            @Override
            public void run() {
                reload();
            }
        });
        private final JComboBox<String> status = combo("全部状态", "在架", "流转中", "已完成", "已下架");
        private final JLabel count = Shell.meta(" ");
        private final List<Item> rows = new ArrayList<Item>();

        private ItemTab() {
            setLayout(new BorderLayout(0, 10));
            setOpaque(false);
            add(toolbar(keyword, status, count,
                    button("违规下架", e -> withSelected(this::withdraw))), BorderLayout.NORTH);
            add(Tables.scroll(table), BorderLayout.CENTER);
            status.addActionListener(e -> reload());
        }

        private void reload() {
            rows.clear();
            model.setRowCount(0);
            try {
                String key = keyword.getText() == null ? "" : keyword.getText().trim().toLowerCase();
                for (Item item : Services.get().items().listAllItems(adminId())) {
                    if (!key.isEmpty() && !item.getName().toLowerCase().contains(key)) {
                        continue;
                    }
                    if (!matchesStatus(item)) {
                        continue;
                    }
                    rows.add(item);
                    Category category = Services.get().items().getCategory(item.getCategoryId());
                    User seller = Services.get().users().getUserById(item.getSellerId());
                    model.addRow(new Object[]{
                            item.getName(),
                            seller.getDisplayName(),
                            category == null ? "" : category.getName(),
                            Labels.itemStatus(item.getStatus())
                    });
                }
                count.setText("共 " + rows.size() + " 件物品");
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private boolean matchesStatus(Item item) {
            switch (status.getSelectedIndex()) {
                case 1:
                    return Item.STATUS_AVAILABLE.equals(item.getStatus());
                case 2:
                    return Item.STATUS_RESERVED.equals(item.getStatus());
                case 3:
                    return Item.STATUS_COMPLETED.equals(item.getStatus());
                case 4:
                    return Item.STATUS_OFFLINE.equals(item.getStatus());
                default:
                    return true;
            }
        }

        private void withSelected(ItemAction action) {
            int row = table.getSelectedRow();
            if (row < 0 || row >= rows.size()) {
                Ui.showError(AdminPanel.this, "请先选择一件物品");
                return;
            }
            try {
                action.run(rows.get(row));
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void withdraw(Item item) {
            if (Item.STATUS_OFFLINE.equals(item.getStatus())) {
                Ui.showError(AdminPanel.this, "该物品已经下架");
                return;
            }
            if (Item.STATUS_COMPLETED.equals(item.getStatus())) {
                Ui.showError(AdminPanel.this, "已成交的物品不能下架");
                return;
            }
            if (!Ui.confirm(AdminPanel.this, "确定下架「" + item.getName() + "」吗？进行中的流转会一并取消。")) {
                return;
            }
            Services.get().items().withdrawItem(adminId(), item.getId());
            DataChangeBus.get().fireAll();
        }
    }

    private final class CategoryTab extends JPanel {
        private final DefaultTableModel model = Tables.model("名称", "减排系数", "状态");
        private final JTable table = Tables.table(model);
        private final JComboBox<String> status = combo("全部状态", "启用", "已停用");
        private final JLabel count = Shell.meta(" ");
        private final List<Category> rows = new ArrayList<Category>();

        private CategoryTab() {
            setLayout(new BorderLayout(0, 10));
            setOpaque(false);
            PrimaryButton add = new PrimaryButton("新增类别");
            add.setPreferredSize(new Dimension(104, 34));
            add.addActionListener(e -> create());
            add(toolbar(null, status, count, add,
                    button("修改", e -> withSelected(this::update)),
                    button("停用", e -> withSelected(this::deactivate)),
                    button("启用", e -> withSelected(this::activate))), BorderLayout.NORTH);
            add(Tables.scroll(table), BorderLayout.CENTER);
            status.addActionListener(e -> reload());
        }

        public void reload() {
            rows.clear();
            model.setRowCount(0);
            try {
                for (Category category : Services.get().categories().listAll(adminId())) {
                    boolean active = Boolean.TRUE.equals(category.getIsActive());
                    if (status.getSelectedIndex() == 1 && !active) {
                        continue;
                    }
                    if (status.getSelectedIndex() == 2 && active) {
                        continue;
                    }
                    rows.add(category);
                    model.addRow(new Object[]{
                            category.getName(),
                            category.getCarbonFactor(),
                            active ? "启用" : "已停用"
                    });
                }
                count.setText("共 " + rows.size() + " 个类别");
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void withSelected(CategoryAction action) {
            int row = table.getSelectedRow();
            if (row < 0 || row >= rows.size()) {
                Ui.showError(AdminPanel.this, "请先选择一个类别");
                return;
            }
            try {
                action.run(rows.get(row));
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void create() {
            CategoryForm form = new CategoryForm(null, null, "0");
            if (!form.show("新增类别")) {
                return;
            }
            try {
                Services.get().categories().createCategory(adminId(), form.name, form.description, form.factor);
                DataChangeBus.get().fireAll();
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void update(Category category) {
            CategoryForm form = new CategoryForm(
                    category.getName(),
                    category.getDescription(),
                    category.getCarbonFactor() == null ? "0" : String.valueOf(category.getCarbonFactor()));
            if (!form.show("修改类别")) {
                return;
            }
            try {
                Services.get().categories().updateCategory(
                        adminId(), category.getId(), form.name, form.description, form.factor);
                DataChangeBus.get().fireAll();
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void deactivate(Category category) {
            if (!Ui.confirm(AdminPanel.this, "确定停用类别「" + category.getName() + "」吗？已有物品仍保留该分类。")) {
                return;
            }
            try {
                Services.get().categories().deactivateCategory(adminId(), category.getId());
                DataChangeBus.get().fireAll();
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }

        private void activate(Category category) {
            try {
                Services.get().categories().activateCategory(adminId(), category.getId());
                DataChangeBus.get().fireAll();
            } catch (RuntimeException ex) {
                Ui.handle(AdminPanel.this, ex);
            }
        }
    }

    private GhostButton button(String text, java.awt.event.ActionListener listener) {
        GhostButton ghost = new GhostButton(text);
        ghost.setPreferredSize(new Dimension(100, 34));
        ghost.addActionListener(listener);
        return ghost;
    }

    private interface UserAction {
        void run(User user);
    }

    private interface ItemAction {
        void run(Item item);
    }

    private interface CategoryAction {
        void run(Category category);
    }

    private final class CategoryForm {
        private String name;
        private String description;
        private Double factor;
        private final JTextField nameField;
        private final JTextField descField;
        private final JTextField factorField;

        private CategoryForm(String name, String description, String factor) {
            this.nameField = new JTextField(name == null ? "" : name);
            this.descField = new JTextField(description == null ? "" : description);
            this.factorField = new JTextField(factor == null ? "0" : factor);
        }

        private boolean show(String title) {
            JPanel form = new JPanel(new GridLayout(6, 1, 0, 4));
            form.add(new FieldLabel("名称"));
            form.add(nameField);
            form.add(new FieldLabel("说明"));
            form.add(descField);
            form.add(new FieldLabel("减排系数"));
            form.add(factorField);
            int result = JOptionPane.showConfirmDialog(AdminPanel.this, form, title, JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) {
                return false;
            }
            this.name = nameField.getText();
            this.description = descField.getText();
            try {
                this.factor = factorField.getText() == null || factorField.getText().trim().isEmpty()
                        ? 0.0
                        : Double.parseDouble(factorField.getText().trim());
            } catch (NumberFormatException ex) {
                Ui.showError(AdminPanel.this, "减排系数必须是非负数字");
                return false;
            }
            return true;
        }
    }

    /**
     * 带占位提示的搜索框。
     */
    private static final class HintField extends JTextField {
        private final String hint;

        private HintField(String hint) {
            this.hint = hint;
            setOpaque(true);
            setBackground(UiTheme.PAPER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (!getText().isEmpty()) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(UiTheme.MUTED);
            g2.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            g2.drawString(hint, getInsets().left + 2, getHeight() / 2 + 5);
            g2.dispose();
        }
    }

    /**
     * 侧栏导航项：选中为半透明白底 + 左侧浅绿指示条，和深色底自然融合。
     */
    private static final class AdminNav extends JButton {
        private boolean on;

        private AdminNav(String text) {
            super(text);
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorderPainted(false);
            setFocusPainted(false);
            setContentAreaFilled(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(UiTheme.pad(0, 12, 0, 12));
            // 三档尺寸都给死：只设 preferred + 无限 maximum 时，BoxLayout 在竖直排列里
            // 会把宽度压到文本宽度附近并贴右，导航项就看着偏右。
            setMinimumSize(new Dimension(NAV_WIDTH, 42));
            setPreferredSize(new Dimension(NAV_WIDTH, 42));
            setMaximumSize(new Dimension(NAV_WIDTH, 42));
            setAlignmentX(CENTER_ALIGNMENT);
            mark(false);
        }

        private void mark(boolean on) {
            this.on = on;
            setForeground(on ? Color.WHITE : new Color(255, 255, 255, 200));
            setFont(UiTheme.font(on ? Font.BOLD : Font.PLAIN, UiTheme.BODY));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (on) {
                g2.setColor(new Color(255, 255, 255, 38));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
                g2.setColor(UiTheme.TINT);
                g2.fillRoundRect(0, (getHeight() - 18) / 2, 3, 18, 3, 3);
            } else if (getModel().isRollover()) {
                g2.setColor(new Color(255, 255, 255, 20));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 9, 9);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}