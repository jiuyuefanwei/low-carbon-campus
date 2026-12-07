package campus.stats;

import campus.common.BusinessException;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 统计业务。学生只看自己参与的流转，管理员（userId 传 null）看全平台。
 * 减排估算直接使用成交时按类别系数记入流转记录的值。
 */
public class StatsService {

    private static final String CSV_HEADER =
            "流转ID,物品名称,发起人,物品所有者,交易方式,成交价格,状态,减排估算,发起时间,完成时间";

    private final StatsDAO statsDAO;

    public StatsService(Connection connection) {
        this.statsDAO = new SqliteStatsDAO(connection);
    }

    /**
     * 平台总成交数量。
     */
    public long getTotalTransferCount() {
        try {
            return statsDAO.countCompleted(null);
        } catch (SQLException e) {
            throw new BusinessException("统计失败，请稍后重试", e);
        }
    }

    /**
     * 个人流转统计：已完成的流转数量和累计减排估算。
     */
    public UserStats getUserStats(long userId) {
        try {
            return new UserStats(
                    statsDAO.countCompleted(userId),
                    statsDAO.sumCarbonReduction(userId));
        } catch (SQLException e) {
            throw new BusinessException("统计失败，请稍后重试", e);
        }
    }

    /**
     * 按物品分类汇总成交数量和减排估算。userId 为空表示全平台。
     */
    public List<CategoryStats> statsByCategory(Long userId) {
        try {
            return statsDAO.countCompletedByCategory(userId);
        } catch (SQLException e) {
            throw new BusinessException("统计失败，请稍后重试", e);
        }
    }

    /**
     * 根据成交记录估算碳减排量。userId 为空表示全平台。
     */
    public double calcCarbonSave(Long userId) {
        try {
            return statsDAO.sumCarbonReduction(userId);
        } catch (SQLException e) {
            throw new BusinessException("统计失败，请稍后重试", e);
        }
    }

    /**
     * 把已完成的流转记录导出为 CSV 文件（UTF-8 带 BOM，Excel 可直接打开）。
     * 路径不可写时抛出业务异常，由界面提示。
     */
    public void exportTransferToCSV(Path target, Long userId) {
        if (target == null) {
            throw new BusinessException("请选择导出路径");
        }
        List<TradeExportRow> rows;
        try {
            rows = statsDAO.listCompletedForExport(userId);
        } catch (SQLException e) {
            throw new BusinessException("读取流转记录失败", e);
        }
        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write('﻿');
            writer.write(CSV_HEADER);
            writer.newLine();
            for (TradeExportRow row : rows) {
                writer.write(String.join(",",
                        csv(row.getTradeId()),
                        csv(row.getItemName()),
                        csv(row.getInitiatorName()),
                        csv(row.getOwnerName()),
                        csv(row.getTradeType()),
                        csv(row.getAgreedPrice()),
                        csv(row.getStatus()),
                        csv(row.getCarbonReduction()),
                        csv(row.getCreatedAt()),
                        csv(row.getCompletedAt())));
                writer.newLine();
            }
        } catch (IOException e) {
            throw new BusinessException("导出 CSV 失败：" + e.getMessage(), e);
        }
    }

    private String csv(Object value) {
        String text = value == null ? "" : value.toString();
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text.replace("\"", "\"\"") + "\"";
        }
        return text;
    }
}
