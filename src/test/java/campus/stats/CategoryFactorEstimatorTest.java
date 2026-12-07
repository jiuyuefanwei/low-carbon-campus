package campus.stats;

import campus.common.AppException;
import campus.item.Category;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CategoryFactorEstimatorTest {

    private final CarbonEstimator estimator = new CategoryFactorEstimator();

    @Test
    void usesCategoryFactor() {
        Category books = new Category();
        books.setCarbonFactor(0.5);
        assertEquals(0.5, estimator.estimate(books));
    }

    @Test
    void missingCategoryCountsAsZero() {
        assertEquals(0, estimator.estimate(null));
        assertEquals(0, estimator.estimate(new Category()));
    }

    @Test
    void negativeFactorIsRejected() {
        Category category = new Category();
        category.setCarbonFactor(-1.0);
        assertThrows(AppException.class, () -> estimator.estimate(category));
    }
}
