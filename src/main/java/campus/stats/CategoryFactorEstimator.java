package campus.stats;

import campus.common.AppException;
import campus.item.Category;

/**
 * 按物品类别的减排系数估算。系数为负数时拒绝计算。
 */
public class CategoryFactorEstimator implements CarbonEstimator {

    @Override
    public double estimate(Category category) {
        if (category == null || category.getCarbonFactor() == null) {
            return 0;
        }
        if (category.getCarbonFactor() < 0) {
            throw new AppException("减排系数不能为负数");
        }
        return category.getCarbonFactor();
    }
}
