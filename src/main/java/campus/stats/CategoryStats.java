package campus.stats;

/**
 * 按分类汇总的统计结果。
 */
public class CategoryStats {

    private final String categoryName;
    private final long tradeCount;
    private final double carbonTotal;

    public CategoryStats(String categoryName, long tradeCount, double carbonTotal) {
        this.categoryName = categoryName;
        this.tradeCount = tradeCount;
        this.carbonTotal = carbonTotal;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public long getTradeCount() {
        return tradeCount;
    }

    public double getCarbonTotal() {
        return carbonTotal;
    }
}
