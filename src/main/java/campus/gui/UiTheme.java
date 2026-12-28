package campus.gui;

import javax.swing.BorderFactory;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;

/**
 * Spring Fields 色卡。正文 14、标题 20、辅助 12。主按钮实色，不用渐变。
 */
public final class UiTheme {

    public static final Color PRIMARY = new Color(0x008E6B);
    public static final Color PRIMARY_HOVER = new Color(0x007A5C);
    public static final Color PRIMARY_DARK = new Color(0x006B52);
    public static final Color ACCENT = new Color(0x46B065);
    public static final Color MID = new Color(0x81C570);
    public static final Color TINT = new Color(0xDCECB5);
    public static final Color PRICE = PRIMARY;
    public static final Color HEADER = Color.WHITE;
    public static final Color CANVAS = new Color(0xFBFFF2);
    public static final Color PAPER = Color.WHITE;
    public static final Color SIDEBAR = new Color(0x0A3D32);
    public static final Color INK = new Color(0x0A3D32);
    public static final Color MUTED = new Color(0x5C7A6E);
    public static final Color LINE = new Color(0xDCECB5);
    public static final Color NAV_HOVER = new Color(0xF4F9EA);
    public static final Color NAV_ACTIVE = new Color(0xDCECB5);
    public static final Color TAG_GREEN_BG = new Color(0xDCECB5);
    public static final Color TAG_GREEN_FG = PRIMARY;
    public static final Color TAG_GOLD_BG = new Color(0xFFF7E6);
    public static final Color TAG_GOLD_FG = new Color(0xD48806);
    public static final Color TAG_BLUE_BG = new Color(0xE6F4FF);
    public static final Color TAG_BLUE_FG = new Color(0x1677FF);
    public static final Color TAG_RED_BG = new Color(0xFFF1F0);
    public static final Color TAG_RED_FG = new Color(0xCF1322);
    public static final Color DANGER = new Color(0xCF1322);
    public static final Color MASK = new Color(0, 0, 0, 115);
    public static final Color BRAND_TINT = TINT;
    public static final Color PIC_BG = new Color(0xFAFAFA);
    public static final Color SEARCH_FILL = ACCENT;
    public static final Color CARD_BORDER = new Color(0xE3EBDD);
    public static final Color HOVER = new Color(0xF3F8EA);

    public static final int HERO = 28;
    public static final int TITLE = 24;
    public static final int SECTION = 17;
    public static final int BODY = 15;
    public static final int META = 13;
    public static final int RADIUS = 12;
    public static final int RADIUS_CTRL = 8;
    public static final int WRAP = 1120;
    public static final int TOP = 64;
    public static final int NAV = 16;

    public static Font font(int style, int size) {
        String[] candidates = {"Microsoft YaHei UI", "Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC", "SansSerif"};
        GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        String[] available = environment.getAvailableFontFamilyNames();
        for (String candidate : candidates) {
            for (String family : available) {
                if (family.equalsIgnoreCase(candidate)) {
                    return new Font(family, style, size);
                }
            }
        }
        return new Font("SansSerif", style, size);
    }

    public static void install() {
        try {
            UIManager.setLookAndFeel("javax.swing.plaf.nimbus.NimbusLookAndFeel");
        } catch (Exception ignored) {
            // 使用系统默认外观也可以继续。
        }
        UIManager.put("control", CANVAS);
        UIManager.put("nimbusBase", PRIMARY_DARK);
        UIManager.put("nimbusFocus", PRIMARY);
        UIManager.put("nimbusSelectionBackground", NAV_ACTIVE);
        UIManager.put("text", INK);
        UIManager.put("Label.font", font(Font.PLAIN, BODY));
        UIManager.put("Button.font", font(Font.PLAIN, BODY));
        UIManager.put("TextField.font", font(Font.PLAIN, BODY));
        UIManager.put("PasswordField.font", font(Font.PLAIN, BODY));
        UIManager.put("ComboBox.font", font(Font.PLAIN, BODY));
        UIManager.put("Table.font", font(Font.PLAIN, BODY));
        UIManager.put("TableHeader.font", font(Font.PLAIN, BODY));
        UIManager.put("TextArea.font", font(Font.PLAIN, BODY));
        UIManager.put("OptionPane.messageFont", font(Font.PLAIN, BODY));
        UIManager.put("TabbedPane.font", font(Font.PLAIN, BODY));
        UIManager.put("RadioButton.font", font(Font.PLAIN, BODY));
        UIManager.put("CheckBox.font", font(Font.PLAIN, BODY));
        UIManager.put("List.font", font(Font.PLAIN, BODY));
        UIManager.put("ToolTip.font", font(Font.PLAIN, META));
        UIManager.put("Menu.font", font(Font.PLAIN, BODY));
        UIManager.put("MenuItem.font", font(Font.PLAIN, BODY));
        UIManager.put("PopupMenu.font", font(Font.PLAIN, BODY));
        UIManager.put("MenuBar.font", font(Font.PLAIN, BODY));
        UIManager.put("MenuBar.background", PAPER);
        UIManager.put("Menu.background", PAPER);
        UIManager.put("MenuItem.background", PAPER);
        UIManager.put("Menu.foreground", INK);
        UIManager.put("MenuItem.foreground", INK);
        UIManager.put("PopupMenu.border", BorderFactory.createLineBorder(LINE, 1));
        UIManager.put("PopupMenu.background", PAPER);
        UIManager.put("PopupMenu.foreground", INK);
        UIManager.put("MenuItem.selectionBackground", HOVER);
        UIManager.put("MenuItem.selectionForeground", PRIMARY);
        UIManager.put("MenuItem.acceleratorForeground", MUTED);
        UIManager.put("TableHeader.background", PAPER);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("Table.background", PAPER);
        UIManager.put("Table.gridColor", LINE);
        UIManager.put("ScrollBar.width", 10);
    }

    public static EmptyBorder pad(int top, int left, int bottom, int right) {
        return new EmptyBorder(top, left, bottom, right);
    }

    public static javax.swing.border.Border cardBorder() {
        return BorderFactory.createEmptyBorder(20, 20, 20, 20);
    }

    public static javax.swing.border.Border formBorder() {
        return BorderFactory.createEmptyBorder(24, 24, 24, 24);
    }

    public static javax.swing.border.Border fieldBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(LINE, 1),
                BorderFactory.createEmptyBorder(6, 10, 6, 10));
    }

    public static void styleField(JTextField field) {
        field.setPreferredSize(new Dimension(320, 40));
        field.setBorder(fieldBorder());
        field.setBackground(PAPER);
        field.setForeground(INK);
        field.setFont(font(Font.PLAIN, BODY));
    }

    private UiTheme() {
    }
}
