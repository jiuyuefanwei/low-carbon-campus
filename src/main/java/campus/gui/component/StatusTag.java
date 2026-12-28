package campus.gui.component;

import campus.gui.Labels;
import campus.gui.UiTheme;
import campus.item.Item;
import campus.transfer.Trade;

import javax.swing.JLabel;
import java.awt.Color;
import java.awt.Font;

/**
 * Ant Design Tag：浅色底 + 深色字，按状态上色。
 */
public class StatusTag extends JLabel {

    public StatusTag(String text, Color background, Color foreground) {
        super(" " + text + " ");
        setOpaque(true);
        setBackground(background);
        setForeground(foreground);
        setFont(UiTheme.font(Font.PLAIN, 12));
    }

    public static StatusTag item(String status) {
        if (Item.STATUS_AVAILABLE.equals(status)) {
            return new StatusTag(Labels.itemStatus(status), UiTheme.TAG_GREEN_BG, UiTheme.TAG_GREEN_FG);
        }
        if (Item.STATUS_RESERVED.equals(status)) {
            return new StatusTag(Labels.itemStatus(status), UiTheme.TAG_GOLD_BG, UiTheme.TAG_GOLD_FG);
        }
        if (Item.STATUS_COMPLETED.equals(status)) {
            return new StatusTag(Labels.itemStatus(status), UiTheme.TAG_BLUE_BG, UiTheme.TAG_BLUE_FG);
        }
        return new StatusTag(Labels.itemStatus(status), UiTheme.TAG_RED_BG, UiTheme.TAG_RED_FG);
    }

    public static StatusTag trade(String status) {
        if (Trade.STATUS_PENDING.equals(status)) {
            return new StatusTag(Labels.tradeStatus(status), UiTheme.TAG_GOLD_BG, UiTheme.TAG_GOLD_FG);
        }
        if (Trade.STATUS_ACCEPTED.equals(status) || Trade.STATUS_COMPLETED.equals(status)) {
            return new StatusTag(Labels.tradeStatus(status), UiTheme.TAG_GREEN_BG, UiTheme.TAG_GREEN_FG);
        }
        return new StatusTag(Labels.tradeStatus(status), UiTheme.TAG_RED_BG, UiTheme.TAG_RED_FG);
    }
}
