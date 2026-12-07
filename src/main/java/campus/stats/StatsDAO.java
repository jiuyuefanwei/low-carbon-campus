package campus.stats;

import java.sql.SQLException;
import java.util.List;

/**
 * 统计查询。userId 为空表示统计全平台，否则只统计该用户参与的流转。
 */
public interface StatsDAO {

    long countCompleted(Long userId) throws SQLException;

    double sumCarbonReduction(Long userId) throws SQLException;

    List<CategoryStats> countCompletedByCategory(Long userId) throws SQLException;

    List<TradeExportRow> listCompletedForExport(Long userId) throws SQLException;
}
