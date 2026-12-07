package campus.item;

/**
 * 按期望价格筛选，上下界都包含。某一侧为空表示不限制。
 */
public class PriceRangeFilter implements ItemFilter {

    private final Double minPrice;
    private final Double maxPrice;

    public PriceRangeFilter(Double minPrice, Double maxPrice) {
        if (minPrice != null && minPrice < 0 || maxPrice != null && maxPrice < 0) {
            throw new campus.common.AppException("价格不能为负数");
        }
        if (minPrice != null && maxPrice != null && minPrice > maxPrice) {
            throw new campus.common.AppException("最低价不能高于最高价");
        }
        this.minPrice = minPrice;
        this.maxPrice = maxPrice;
    }

    @Override
    public boolean matches(Item item) {
        if (item == null) {
            return false;
        }
        double price = item.getExpectedPrice() == null ? 0 : item.getExpectedPrice();
        if (minPrice != null && price < minPrice) {
            return false;
        }
        return maxPrice == null || price <= maxPrice;
    }
}
