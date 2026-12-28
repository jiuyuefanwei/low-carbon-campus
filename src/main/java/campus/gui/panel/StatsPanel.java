package campus.gui.panel;

import campus.common.Session;
import campus.gui.DataChangeBus;
import campus.gui.DataChangeListener;
import campus.gui.Labels;
import campus.gui.Services;
import campus.gui.Ui;
import campus.gui.UiTheme;
import campus.gui.component.GhostButton;
import campus.gui.component.MetricCard;
import campus.gui.component.RoundedPanel;
import campus.gui.component.Shell;
import campus.gui.component.Tables;
import campus.stats.CategoryStats;
import campus.stats.UserStats;

import javax.swing.JFileChooser;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.io.File;
import java.nio.file.Path;

/**
 * 设计稿统计：两张指标卡 +「按分类」表 + 导出 CSV。
 */
public class StatsPanel extends JPanel implements DataChangeListener {

    private final boolean platform;
    private final MetricCard countCard = new MetricCard("已完成流转", "0", UiTheme.PRIMARY);
    private final MetricCard carbonCard = new MetricCard("减排估算", "0.0 kg", UiTheme.PRIMARY);
    private final DefaultTableModel model = Tables.model("分类", "成交数量", "减排估算");
    private final JTable table = Tables.table(model);

    public StatsPanel(boolean platform) {
        this.platform = platform;
        setLayout(new BorderLayout(0, 16));
        setOpaque(false);
        add(metrics(), BorderLayout.NORTH);
        add(tableCard(), BorderLayout.CENTER);
        DataChangeBus.get().add(this);
        reload();
    }

    private JPanel metrics() {
        JPanel row = new JPanel(new GridLayout(1, 2, 16, 0));
        row.setOpaque(false);
        row.add(countCard);
        row.add(carbonCard);
        return row;
    }

    private RoundedPanel tableCard() {
        RoundedPanel panel = Shell.paper(20);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Shell.h2(platform ? "全平台统计" : "按分类"), BorderLayout.WEST);
        GhostButton export = new GhostButton("导出 CSV");
        export.setPreferredSize(new Dimension(110, 36));
        export.addActionListener(e -> exportCsv());
        head.add(export, BorderLayout.EAST);
        panel.add(head, BorderLayout.NORTH);
        panel.add(Tables.scroll(table), BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void onDataChanged(String event) {
        if (DataChangeBus.STATS.equals(event) || DataChangeBus.TRADES.equals(event)
                || DataChangeBus.ALL.equals(event)) {
            reload();
        }
    }

    private Long scopeUserId() {
        if (platform) {
            return null;
        }
        return Session.getInstance().currentUser().getId();
    }

    private void reload() {
        Long userId = scopeUserId();
        long count;
        double carbon;
        if (userId == null) {
            count = Services.get().stats().getTotalTransferCount();
            carbon = Services.get().stats().calcCarbonSave(null);
        } else {
            UserStats stats = Services.get().stats().getUserStats(userId);
            count = stats.getCompletedCount();
            carbon = stats.getCarbonTotal();
        }
        countCard.setValue(String.valueOf(count));
        carbonCard.setValue(Labels.carbon(carbon));
        model.setRowCount(0);
        for (CategoryStats row : Services.get().stats().statsByCategory(userId)) {
            model.addRow(new Object[]{
                    row.getCategoryName(),
                    row.getTradeCount(),
                    Labels.carbon(row.getCarbonTotal())
            });
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("导出流转记录");
        chooser.setSelectedFile(new File("流转统计.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV 文件", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path target = chooser.getSelectedFile().toPath();
        try {
            Services.get().stats().exportTransferToCSV(target, scopeUserId());
            Ui.showInfo(this, "已导出到 " + target);
        } catch (RuntimeException ex) {
            Ui.handle(this, ex);
        }
    }
}
