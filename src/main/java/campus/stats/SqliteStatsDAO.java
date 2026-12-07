package campus.stats;

import campus.jdbc.Jdbc;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SqliteStatsDAO implements StatsDAO {

    private final Connection connection;

    public SqliteStatsDAO(Connection connection) {
        this.connection = connection;
    }

    @Override
    public long countCompleted(Long userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM trade WHERE status = 'COMPLETED'" + userFilter(userId);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindUser(statement, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getLong(1) : 0;
            }
        }
    }

    @Override
    public double sumCarbonReduction(Long userId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(carbon_reduction), 0) FROM trade WHERE status = 'COMPLETED'"
                + userFilter(userId);
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindUser(statement, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next() ? resultSet.getDouble(1) : 0.0;
            }
        }
    }

    @Override
    public List<CategoryStats> countCompletedByCategory(Long userId) throws SQLException {
        String sql = "SELECT c.name, COUNT(*) AS cnt, COALESCE(SUM(t.carbon_reduction), 0) AS carbon "
                + "FROM trade t "
                + "JOIN item i ON t.item_id = i.id "
                + "JOIN category c ON i.category_id = c.id "
                + "WHERE t.status = 'COMPLETED'" + userFilter(userId, "t")
                + " GROUP BY c.id ORDER BY c.id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindUser(statement, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<CategoryStats> stats = new ArrayList<>();
                while (resultSet.next()) {
                    stats.add(new CategoryStats(
                            resultSet.getString("name"),
                            resultSet.getLong("cnt"),
                            resultSet.getDouble("carbon")));
                }
                return stats;
            }
        }
    }

    @Override
    public List<TradeExportRow> listCompletedForExport(Long userId) throws SQLException {
        String sql = "SELECT t.id, i.name AS item_name, iu.username AS initiator_name, "
                + "ou.username AS owner_name, t.trade_type, t.agreed_price, t.status, "
                + "t.carbon_reduction, t.created_at, t.completed_at "
                + "FROM trade t "
                + "JOIN item i ON t.item_id = i.id "
                + "JOIN user iu ON t.initiator_id = iu.id "
                + "JOIN user ou ON t.owner_id = ou.id "
                + "WHERE t.status = 'COMPLETED'" + userFilter(userId, "t")
                + " ORDER BY t.id";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            bindUser(statement, userId);
            try (ResultSet resultSet = statement.executeQuery()) {
                List<TradeExportRow> rows = new ArrayList<>();
                while (resultSet.next()) {
                    TradeExportRow row = new TradeExportRow();
                    row.setTradeId(resultSet.getLong("id"));
                    row.setItemName(resultSet.getString("item_name"));
                    row.setInitiatorName(resultSet.getString("initiator_name"));
                    row.setOwnerName(resultSet.getString("owner_name"));
                    row.setTradeType(resultSet.getString("trade_type"));
                    row.setAgreedPrice(resultSet.getDouble("agreed_price"));
                    row.setStatus(resultSet.getString("status"));
                    row.setCarbonReduction(resultSet.getDouble("carbon_reduction"));
                    row.setCreatedAt(resultSet.getString("created_at"));
                    row.setCompletedAt(resultSet.getString("completed_at"));
                    rows.add(row);
                }
                return rows;
            }
        }
    }

    private String userFilter(Long userId) {
        return userFilter(userId, null);
    }

    private String userFilter(Long userId, String alias) {
        if (userId == null) {
            return "";
        }
        String prefix = alias == null ? "" : alias + ".";
        return " AND (" + prefix + "initiator_id = ? OR " + prefix + "owner_id = ?)";
    }

    private void bindUser(PreparedStatement statement, Long userId) throws SQLException {
        if (userId != null) {
            Jdbc.bind(statement, userId, userId);
        }
    }
}
