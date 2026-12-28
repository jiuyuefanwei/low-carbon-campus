package campus.gui;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.component.GhostButton;
import campus.gui.component.PrimaryButton;
import campus.item.Category;
import campus.item.Item;
import campus.user.User;

import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Window;

/**
 * 物品详情。在架且不是自己发布的物品可以收藏或发起意向。
 */
public class ItemDetailDialog extends JDialog {

    public ItemDetailDialog(Window owner, Item item) {
        super(owner instanceof Frame ? (Frame) owner : null, "物品详情", true);
        setSize(520, 420);
        setMinimumSize(new Dimension(460, 360));
        setLocationRelativeTo(owner);
        setContentPane(build(item));
    }

    private JPanel build(final Item item) {
        Category category = Services.get().items().getCategory(item.getCategoryId());
        User seller = Services.get().users().getUserById(item.getSellerId());
        User me = Session.getInstance().currentUser();
        boolean own = item.getSellerId().equals(me.getId());

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiTheme.PAPER);
        root.setBorder(UiTheme.pad(20, 24, 16, 24));

        JLabel title = new JLabel(item.getName());
        title.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        title.setForeground(UiTheme.INK);
        JLabel price = new JLabel(Labels.price(item.getExpectedPrice()));
        price.setFont(UiTheme.font(Font.BOLD, UiTheme.TITLE));
        price.setForeground(UiTheme.PRIMARY);

        JPanel meta = new JPanel(new GridLayout(0, 1, 0, 6));
        meta.setOpaque(false);
        meta.add(price);
        meta.add(line("分类", category == null ? "" : category.getName()));
        meta.add(line("方式", Labels.tradeType(item.getTradeType())));
        meta.add(line("状态", Labels.itemStatus(item.getStatus())));
        meta.add(line("发布人", seller.getDisplayName()));
        if (item.getTags() != null && !item.getTags().trim().isEmpty()) {
            meta.add(line("标签", item.getTags()));
        }

        JTextArea description = new JTextArea(item.getDescription() == null ? "" : item.getDescription());
        description.setEditable(false);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        description.setForeground(UiTheme.INK);
        description.setBackground(UiTheme.PAPER);
        JScrollPane scroll = new JScrollPane(description);

        JPanel north = new JPanel(new BorderLayout(0, 12));
        north.setOpaque(false);
        north.add(title, BorderLayout.NORTH);
        north.add(meta, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        GhostButton collect = new GhostButton(Services.get().items().isCollected(me.getId(), item.getId()) ? "取消收藏" : "收藏");
        collect.setPreferredSize(new Dimension(100, 34));
        collect.addActionListener(e -> collect(item, collect));
        actions.add(collect);
        if (!own && Item.STATUS_AVAILABLE.equals(item.getStatus())) {
            PrimaryButton offer = new PrimaryButton("发起意向");
            offer.setPreferredSize(new Dimension(110, 34));
            offer.addActionListener(e -> offer(item));
            actions.add(offer);
        }

        root.add(north, BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private JLabel line(String label, String value) {
        JLabel text = new JLabel(label + "：" + value);
        text.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        text.setForeground(UiTheme.INK);
        return text;
    }

    private void offer(Item item) {
        String message = Ui.input(this, "发起意向", "给发布者留一句话，可空");
        if (message == null) {
            return;
        }
        try {
            Services.get().trades().createTransfer(Session.getInstance().currentUser().getId(), item.getId(), message);
            OperationLogger.getInstance().tradeStatus(item.getId(), "PENDING");
            DataChangeBus.get().fireAll();
            Ui.showInfo(this, "已发出意向，可在「进行中的意向」里查看");
            dispose();
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }

    private void collect(Item item, GhostButton button) {
        long userId = Session.getInstance().currentUser().getId();
        try {
            if (Services.get().items().isCollected(userId, item.getId())) {
                Services.get().items().cancelCollect(userId, item.getId());
                button.setText("收藏");
            } else {
                Services.get().items().collectItem(userId, item.getId());
                button.setText("取消收藏");
            }
            DataChangeBus.get().fire(DataChangeBus.ITEMS);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}
