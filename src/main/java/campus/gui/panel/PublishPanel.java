package campus.gui.panel;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.MainFrame;
import campus.gui.PanelFactory;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.FieldLabel;
import campus.gui.component.GhostButton;
import campus.gui.component.Images;
import campus.gui.component.PrimaryButton;
import campus.gui.component.Shell;
import campus.item.Category;
import campus.item.Item;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.io.File;

/**
 * 发布或修改物品。左侧表单卡、右侧预览卡。分类只列出已启用类别；价格不填按 0 保存。
 */
public class PublishPanel extends JPanel implements DataChangeListener {

    private final MainFrame frame;
    private final Item editing;
    private final JTextField name = new JTextField();
    private final JTextField price = new JTextField();
    private final JTextField tags = new JTextField();
    private final JTextField imagePath = new JTextField();
    private final JTextArea description = new JTextArea(3, 20);
    private final JComboBox categoryBox = new JComboBox();
    private final JRadioButton sale = new JRadioButton("出售", true);
    private final JRadioButton exchange = new JRadioButton("交换");
    private final JRadioButton free = new JRadioButton("赠送");
    private final JLabel previewName = new JLabel("物品名称");
    private final JLabel previewPrice = new JLabel("¥0");
    private final JLabel previewMeta = new JLabel(" ");
    private final JPanel previewImage = new JPanel(new BorderLayout());
    private final JPanel imagePreview = new JPanel(new BorderLayout());
    private final JLabel imageName = new JLabel("未选择图片");

    public PublishPanel(MainFrame frame, Item editing) {
        this.frame = frame;
        this.editing = editing;
        setLayout(new BorderLayout());
        setOpaque(false);
        categoryBox.setUI(new javax.swing.plaf.basic.BasicComboBoxUI() {
            @Override
            protected JButton createArrowButton() {
                JButton arrow = new JButton() {
                    @Override
                    protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(UiTheme.MUTED);
                        int cx = getWidth() / 2;
                        int cy = getHeight() / 2;
                        g2.fillPolygon(new int[]{cx - 4, cx + 4, cx},
                                new int[]{cy - 2, cy - 2, cy + 3}, 3);
                        g2.dispose();
                    }
                };
                arrow.setBorder(null);
                arrow.setContentAreaFilled(false);
                arrow.setFocusable(false);
                arrow.setPreferredSize(new Dimension(26, 40));
                return arrow;
            }
        });
        categoryBox.setBackground(UiTheme.PAPER);
        categoryBox.setForeground(UiTheme.INK);
        categoryBox.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        categoryBox.setBorder(UiTheme.fieldBorder());
        categoryBox.setPreferredSize(new Dimension(240, 40));
        for (JRadioButton choice : new JRadioButton[]{sale, exchange, free}) {
            choice.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
            choice.setForeground(UiTheme.INK);
            choice.setOpaque(false);
        }
        add(buildBody(), BorderLayout.CENTER);
        fillCategories();
        if (editing != null) {
            fill(editing);
        }
        bindPreview();
        refreshPreview();
        DataChangeBus.get().add(this);
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(24, 0));
        body.setOpaque(false);
        body.add(buildFormCard(), BorderLayout.CENTER);
        body.add(buildPreviewCard(), BorderLayout.EAST);
        return body;
    }

    private JPanel buildFormCard() {
        campus.gui.component.RoundedPanel card = new campus.gui.component.RoundedPanel(UiTheme.PAPER, UiTheme.RADIUS_CTRL);
        card.setLayout(new BorderLayout());
        card.setBorder(UiTheme.formBorder());

        JLabel title = new JLabel(editing == null ? "发布物品" : "修改物品");
        title.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        title.setForeground(UiTheme.INK);
        title.setBorder(UiTheme.pad(0, 0, 16, 0));
        card.add(title, BorderLayout.NORTH);
        card.add(buildForm(), BorderLayout.CENTER);
        card.add(buildActions(), BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(0, 0, 12, 12);

        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        form.add(buildImageRow(), c);

        c.gridwidth = 1;
        c.gridy = 1;
        c.gridx = 0;
        form.add(labeled("名称", name), c);
        c.gridx = 1;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(labeled("分类", categoryBox), c);

        c.insets = new Insets(0, 0, 12, 12);
        c.gridy = 2;
        c.gridx = 0;
        form.add(labeled("期望价格（可不填）", price), c);
        c.gridx = 1;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(labeled("标签", tags), c);

        c.gridx = 0;
        c.gridy = 3;
        c.gridwidth = 2;
        c.insets = new Insets(0, 0, 12, 0);
        form.add(buildTradeType(), c);

        c.gridy = 4;
        c.weighty = 1;
        c.fill = GridBagConstraints.BOTH;
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        description.setBorder(UiTheme.fieldBorder());
        JScrollPane scroll = new JScrollPane(description);
        scroll.setBorder(BorderFactory.createLineBorder(UiTheme.LINE, 1));
        scroll.setPreferredSize(new Dimension(480, 96));
        form.add(labeled("描述", scroll), c);
        UiTheme.styleField(name);
        UiTheme.styleField(price);
        UiTheme.styleField(tags);
        UiTheme.styleField(imagePath);
        return form;
    }

    private JPanel buildImageRow() {
        JPanel row = new JPanel(new BorderLayout(16, 0));
        row.setOpaque(false);

        imagePreview.setOpaque(false);
        imagePreview.setPreferredSize(new Dimension(104, 104));
        imagePreview.setMinimumSize(new Dimension(104, 104));
        row.add(imagePreview, BorderLayout.WEST);

        JPanel right = new JPanel(new BorderLayout(0, 8));
        right.setOpaque(false);
        right.add(new FieldLabel("物品图片（可选）"), BorderLayout.NORTH);
        imageName.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        imageName.setForeground(UiTheme.MUTED);
        right.add(imageName, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttons.setOpaque(false);
        GhostButton choose = new GhostButton("选择图片");
        choose.setPreferredSize(new Dimension(104, 34));
        choose.addActionListener(e -> chooseImage());
        GhostButton clear = new GhostButton("移除");
        clear.setPreferredSize(new Dimension(72, 34));
        clear.addActionListener(e -> setImagePath(""));
        buttons.add(choose);
        buttons.add(clear);
        right.add(buttons, BorderLayout.SOUTH);
        row.add(right, BorderLayout.CENTER);
        refreshImagePreview();
        return row;
    }

    private void chooseImage() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("选择物品图片");
        chooser.setFileFilter(new FileNameExtensionFilter("图片文件", "png", "jpg", "jpeg", "gif", "webp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            File source = chooser.getSelectedFile();
            setImagePath(Images.importFile(source));
        } catch (RuntimeException ex) {
            Ui.showError(this, ex.getMessage());
        }
    }

    private void setImagePath(String path) {
        imagePath.setText(path == null ? "" : path);
        refreshImagePreview();
        refreshPreview();
    }

    private void refreshImagePreview() {
        imagePreview.removeAll();
        imagePreview.add(Shell.thumb(imagePath.getText(), 104, 104, UiTheme.PRIMARY), BorderLayout.CENTER);
        String path = imagePath.getText();
        if (path == null || path.trim().isEmpty()) {
            imageName.setText("未选择图片，默认显示纯色封面");
        } else {
            String name = path.replace('\\', '/');
            imageName.setText("已选择：" + name.substring(name.lastIndexOf('/') + 1));
        }
        imagePreview.revalidate();
        imagePreview.repaint();
    }

    private JPanel buildTradeType() {
        JPanel box = new JPanel(new BorderLayout(0, 6));
        box.setOpaque(false);
        box.add(new FieldLabel("流转方式"), BorderLayout.NORTH);
        JPanel opts = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        opts.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        styleRadio(sale);
        styleRadio(exchange);
        styleRadio(free);
        group.add(sale);
        group.add(exchange);
        group.add(free);
        opts.add(sale);
        opts.add(exchange);
        opts.add(free);
        box.add(opts, BorderLayout.CENTER);
        sale.addActionListener(e -> refreshPreview());
        exchange.addActionListener(e -> refreshPreview());
        free.addActionListener(e -> refreshPreview());
        categoryBox.addActionListener(e -> refreshPreview());
        return box;
    }

    private void styleRadio(JRadioButton button) {
        button.setOpaque(false);
        button.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        button.setForeground(UiTheme.INK);
    }

    private JPanel labeled(String label, java.awt.Component field) {
        JPanel wrap = new JPanel(new BorderLayout(0, 6));
        wrap.setOpaque(false);
        wrap.add(new FieldLabel(label), BorderLayout.NORTH);
        wrap.add(field, BorderLayout.CENTER);
        return wrap;
    }

    private JPanel buildActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.LINE),
                UiTheme.pad(16, 0, 0, 0)));
        GhostButton cancel = new GhostButton("取消");
        cancel.setPreferredSize(new Dimension(88, 36));
        cancel.addActionListener(e -> frame.showPanel(PanelFactory.MINE));
        PrimaryButton save = new PrimaryButton(editing == null ? "发布" : "保存修改");
        save.setPreferredSize(new Dimension(110, 36));
        save.addActionListener(e -> save());
        actions.add(cancel);
        actions.add(save);
        if (editing != null && !Item.STATUS_COMPLETED.equals(editing.getStatus())
                && !Item.STATUS_OFFLINE.equals(editing.getStatus())) {
            GhostButton down = new GhostButton("下架");
            down.setPreferredSize(new Dimension(88, 36));
            down.addActionListener(e -> withdraw());
            actions.add(down);
        }
        return actions;
    }

    private JPanel buildPreviewCard() {
        campus.gui.component.RoundedPanel card = new campus.gui.component.RoundedPanel(UiTheme.PAPER, UiTheme.RADIUS_CTRL);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(UiTheme.pad(16, 16, 16, 16));
        card.setPreferredSize(new Dimension(320, 360));
        JLabel heading = new JLabel("预览");
        heading.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        heading.setForeground(UiTheme.MUTED);
        JPanel thumb = campus.gui.component.Shell.thumb(280, 120, UiTheme.PRIMARY);
        previewImage.setOpaque(false);
        previewImage.add(thumb, BorderLayout.CENTER);
        previewPrice.setFont(UiTheme.font(Font.BOLD, UiTheme.SECTION));
        previewPrice.setForeground(UiTheme.PRIMARY);
        previewName.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        previewName.setForeground(UiTheme.INK);
        previewMeta.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        previewMeta.setForeground(UiTheme.MUTED);
        JPanel text = new JPanel(new GridLayout(3, 1, 0, 4));
        text.setOpaque(false);
        text.add(previewPrice);
        text.add(previewName);
        text.add(previewMeta);
        card.add(heading, BorderLayout.NORTH);
        JPanel body = new JPanel(new BorderLayout(0, 8));
        body.setOpaque(false);
        body.add(previewImage, BorderLayout.NORTH);
        body.add(text, BorderLayout.CENTER);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    private void bindPreview() {
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                refreshPreview();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                refreshPreview();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                refreshPreview();
            }
        };
        name.getDocument().addDocumentListener(listener);
        price.getDocument().addDocumentListener(listener);
        imagePath.getDocument().addDocumentListener(listener);
    }

    private void refreshPreview() {
        String title = name.getText() == null || name.getText().trim().isEmpty() ? "物品名称" : name.getText().trim();
        previewName.setText(title);
        try {
            previewPrice.setText(Labels.price(Ui.parsePrice(price.getText())));
        } catch (RuntimeException ex) {
            previewPrice.setText("¥—");
        }
        previewImage.removeAll();
        previewImage.add(campus.gui.component.Shell.thumb(
                imagePath.getText(), 280, 120, UiTheme.PRIMARY), BorderLayout.CENTER);
        previewImage.revalidate();
        previewImage.repaint();
        String category = categoryBox.getSelectedItem() == null ? "分类" : categoryBox.getSelectedItem().toString();
        UserName user = new UserName();
        previewMeta.setText(user.value + " · " + category + " · " + selectedTradeLabel());
    }

    private String selectedTradeLabel() {
        if (exchange.isSelected()) {
            return "交换";
        }
        if (free.isSelected()) {
            return "赠送";
        }
        return "出售";
    }

    private String selectedTradeCode() {
        return Labels.tradeTypeCode(selectedTradeLabel());
    }

    @Override
    public void onDataChanged(String event) {
        if (DataChangeBus.ITEMS.equals(event) || DataChangeBus.ALL.equals(event)) {
            fillCategories();
        }
    }

    private void fillCategories() {
        Object previous = categoryBox.getSelectedItem();
        categoryBox.removeAllItems();
        for (Category category : Services.get().items().listActiveCategories()) {
            categoryBox.addItem(new CategoryOption(category.getId(), category.getName()));
        }
        if (previous != null) {
            categoryBox.setSelectedItem(previous);
        }
    }

    private void fill(Item item) {
        name.setText(item.getName());
        price.setText(item.getExpectedPrice() == null ? "" : String.valueOf(item.getExpectedPrice()));
        tags.setText(item.getTags());
        imagePath.setText(item.getImagePath());
        description.setText(item.getDescription());
        String type = Labels.tradeType(item.getTradeType());
        sale.setSelected("出售".equals(type));
        exchange.setSelected("交换".equals(type));
        free.setSelected("赠送".equals(type));
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            CategoryOption option = (CategoryOption) categoryBox.getItemAt(i);
            if (item.getCategoryId().equals(option.id)) {
                categoryBox.setSelectedIndex(i);
            }
        }
        refreshImagePreview();
    }

    private void save() {
        try {
            CategoryOption selectedCategory = (CategoryOption) categoryBox.getSelectedItem();
            if (selectedCategory == null) {
                Ui.showError(this, "请选择分类");
                return;
            }
            Double expected = Ui.parsePrice(price.getText());
            String tradeType = selectedTradeCode();
            long userId = Session.getInstance().currentUser().getId();
            if (editing == null) {
                Item created = Services.get().items().publishItem(
                        userId,
                        selectedCategory.id,
                        name.getText(),
                        description.getText(),
                        expected,
                        tradeType,
                        tags.getText(),
                        blankToNull(imagePath.getText()));
                OperationLogger.getInstance().publish(created.getId(), created.getName());
                Ui.showInfo(this, "已发布");
            } else {
                editing.setName(name.getText());
                editing.setDescription(description.getText());
                editing.setExpectedPrice(expected);
                editing.setTradeType(tradeType);
                editing.setTags(tags.getText());
                editing.setImagePath(blankToNull(imagePath.getText()));
                editing.setCategoryId(selectedCategory.id);
                Services.get().items().updateItem(userId, editing);
                Ui.showInfo(this, "已保存");
            }
            DataChangeBus.get().fireAll();
            frame.showPanel(PanelFactory.MINE);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void withdraw() {
        if (editing == null) {
            return;
        }
        if (!Ui.confirm(this, "确定下架「" + editing.getName() + "」吗？进行中的流转会一并取消。")) {
            return;
        }
        try {
            Services.get().items().withdrawItem(Session.getInstance().currentUser().getId(), editing.getId());
            OperationLogger.getInstance().takeDown(editing.getId());
            DataChangeBus.get().fireAll();
            frame.showPanel(PanelFactory.MINE);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private static String blankToNull(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return text.trim();
    }

    private static final class UserName {
        private final String value;

        private UserName() {
            campus.user.User user = Session.getInstance().currentUser();
            this.value = user == null ? "" : user.getDisplayName();
        }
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
            return id.equals(option.id);
        }

        @Override
        public int hashCode() {
            return id.hashCode();
        }
    }
}
