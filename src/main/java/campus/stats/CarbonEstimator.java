package campus.stats;

import campus.item.Category;

/**
 * 减排估算策略。成交时把结果写入流转记录的 carbon_reduction。
 */
public interface CarbonEstimator {

    double estimate(Category category);
}
