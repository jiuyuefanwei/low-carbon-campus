package campus.gui.component;

import campus.gui.Labels;
import campus.gui.Services;
import campus.gui.UiTheme;
import campus.item.Category;
import campus.item.Item;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * 「我的」列表行：色块、标题、价格、操作按钮。
 */
public class ItemRow extends JPanel {

    public ItemRow(Item item, JPanel actions) {
        setLayout(new BorderLayout(12, 0));
        setOpaque(false);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE),
                UiTheme.pad(12, 0, 12, 0)));
        add(cover(item), BorderLayout.WEST);

        Category category = Services.get().items().getCategory(item.getCategoryId());
        JPanel text = new JPanel(new GridLayout(3, 1, 0, 4));
        text.setOpaque(false);
        JLabel title = new JLabel(item.getName());
        title.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        title.setForeground(UiTheme.INK);
        text.add(title);
        text.add(Shell.price(Labels.price(item.getExpectedPrice()), UiTheme.BODY));
        String categoryName = category == null ? "" : category.getName();
        text.add(Shell.meta(Labels.itemStatus(item.getStatus()) + " · " + categoryName));
        add(text, BorderLayout.CENTER);

        if (actions != null) {
            actions.setOpaque(false);
            add(actions, BorderLayout.EAST);
        }
        setPreferredSize(new Dimension(600, 106));
        setMinimumSize(new Dimension(400, 106));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));
    }

    private JPanel cover(Item item) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.setPreferredSize(new Dimension(72, 72));
        holder.add(Shell.thumb(item.getImagePath(), 72, 72, Shell.thumbColor(item.getId())),
                BorderLayout.NORTH);
        return holder;
    }

    public static JPanel actions(GhostButton... buttons) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 16));
        row.setOpaque(false);
        for (GhostButton button : buttons) {
            row.add(button);
        }
        return row;
    }
}
