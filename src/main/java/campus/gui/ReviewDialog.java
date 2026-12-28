package campus.gui;

import campus.common.OperationLogger;
import campus.common.Session;
import campus.gui.component.FieldLabel;
import campus.gui.component.PrimaryButton;
import campus.item.Item;
import campus.transfer.Review;
import campus.transfer.Trade;
import campus.user.User;

import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.Window;

/**
 * 已完成流转的互评。分数 1–5，短评可选。
 */
public class ReviewDialog extends JDialog {

    private final Trade trade;
    private final MainFrame frame;
    private final JComboBox rating = new JComboBox(new Integer[]{5, 4, 3, 2, 1});
    private final JTextField content = new JTextField();

    public ReviewDialog(Window owner, MainFrame frame, Trade trade) {
        super(owner instanceof Frame ? (Frame) owner : null, "提交评价", true);
        this.frame = frame;
        this.trade = trade;
        setSize(420, 280);
        setMinimumSize(new Dimension(380, 240));
        setLocationRelativeTo(owner);
        setContentPane(build());
    }

    private JPanel build() {
        User me = Session.getInstance().currentUser();
        Item item = Services.get().items().getItem(trade.getItemId());
        long otherId = trade.getInitiatorId().equals(me.getId()) ? trade.getOwnerId() : trade.getInitiatorId();
        User other = Services.get().users().getUserById(otherId);

        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(UiTheme.PAPER);
        root.setBorder(UiTheme.pad(20, 24, 16, 24));

        JPanel meta = new JPanel(new GridLayout(2, 1, 0, 6));
        meta.setOpaque(false);
        JLabel itemLabel = new JLabel("物品：" + item.getName());
        JLabel otherLabel = new JLabel("对方：" + other.getDisplayName());
        itemLabel.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        otherLabel.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        meta.add(itemLabel);
        meta.add(otherLabel);

        JPanel form = new JPanel(new GridLayout(4, 1, 0, 6));
        form.setOpaque(false);
        form.add(new FieldLabel("评分（5 最好）"));
        rating.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        rating.setBackground(UiTheme.PAPER);
        rating.setBorder(UiTheme.fieldBorder());
        rating.setPreferredSize(new Dimension(360, 34));
        form.add(rating);
        form.add(new FieldLabel("短评（可选）"));
        content.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        content.setBorder(UiTheme.fieldBorder());
        content.setPreferredSize(new Dimension(360, 34));
        form.add(content);

        PrimaryButton submit = new PrimaryButton("提交评价");
        submit.addActionListener(e -> submit());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(submit);

        root.add(meta, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        return root;
    }

    private void submit() {
        try {
            int score = (Integer) rating.getSelectedItem();
            Review saved = Services.get().reviews().addComment(
                    Session.getInstance().currentUser().getId(),
                    trade.getId(),
                    score,
                    content.getText());
            OperationLogger.getInstance().review(saved.getTradeId(), score);
            frame.refreshCredit();
            DataChangeBus.get().fireAll();
            Ui.showInfo(this, "评价已提交");
            dispose();
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}
