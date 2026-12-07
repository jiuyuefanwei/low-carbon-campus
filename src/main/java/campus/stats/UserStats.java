package campus.stats;

/**
 * 个人流转统计：已完成的流转数量和累计减排估算。
 */
public class UserStats {

    private final long completedCount;
    private final double carbonTotal;

    public UserStats(long completedCount, double carbonTotal) {
        this.completedCount = completedCount;
        this.carbonTotal = carbonTotal;
    }

    public long getCompletedCount() {
        return completedCount;
    }

    public double getCarbonTotal() {
        return carbonTotal;
    }
}
