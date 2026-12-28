package campus.gui.component;

import campus.gui.UiTheme;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

public final class Tables {

    public static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(44);
        table.setShowHorizontalLines(true);
        table.setShowVerticalLines(false);
        table.setGridColor(UiTheme.LINE);
        table.setSelectionBackground(UiTheme.NAV_ACTIVE);
        table.setSelectionForeground(UiTheme.INK);
        table.setFont(UiTheme.font(Font.PLAIN, UiTheme.BODY));
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(Color.WHITE);
        JTableHeader header = table.getTableHeader();
        header.setUI(new javax.swing.plaf.basic.BasicTableHeaderUI());
        header.setOpaque(true);
        header.setReorderingAllowed(false);
        header.setFont(UiTheme.font(Font.PLAIN, UiTheme.META));
        header.setForeground(UiTheme.MUTED);
        header.setBackground(UiTheme.HOVER);
        header.setBorder(javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.LINE));
        header.setPreferredSize(new Dimension(header.getWidth(), 40));
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                           boolean focused, int row, int column) {
                Component component = super.getTableCellRendererComponent(source, value, selected, focused, row, column);
                if (!selected) {
                    component.setBackground(row % 2 == 0 ? Color.WHITE : new Color(0xFAFAFA));
                }
                return component;
            }
        };
        table.setDefaultRenderer(Object.class, renderer);
        return table;
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(javax.swing.BorderFactory.createEmptyBorder());
        pane.getViewport().setBackground(Color.WHITE);
        return pane;
    }

    private Tables() {
    }
}
