package campus.item;

import campus.common.AppException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemFilterTest {

    @Test
    void filtersCombineByAnd() {
        Item textbook = item(1L, "高等数学", "教材", "考研", 20, 7L);
        Item laptop = item(2L, "笔记本", "九成新", "数码", 800, 8L);

        ItemFilter filter = ItemFilter.all(
                new KeywordFilter("数学"),
                new CategoryFilter(7L),
                new PriceRangeFilter(10.0, 30.0)
        );

        assertTrue(filter.matches(textbook));
        assertFalse(filter.matches(laptop));
    }

    @Test
    void keywordMatchesDescriptionOrTags() {
        Item item = item(1L, "闲置", "去年的教材", "英语", 5, 1L);
        assertTrue(new KeywordFilter("教材").matches(item));
        assertTrue(new KeywordFilter("英语").matches(item));
        assertFalse(new KeywordFilter("篮球").matches(item));
    }

    @Test
    void blankFilterKeepsEveryItem() {
        Item item = item(1L, "水杯", null, null, null, null);
        ItemFilter filter = ItemFilter.all(new KeywordFilter("  "), new CategoryFilter(null), new PriceRangeFilter(null, null));
        assertTrue(filter.matches(item));
    }

    @Test
    void negativePriceIsRejected() {
        assertThrows(AppException.class, () -> new PriceRangeFilter(-1.0, 10.0));
    }

    private static Item item(Long id, String name, String description, String tags, Integer price, Long categoryId) {
        Item item = new Item();
        item.setId(id);
        item.setName(name);
        item.setDescription(description);
        item.setTags(tags);
        item.setExpectedPrice(price == null ? null : price.doubleValue());
        item.setCategoryId(categoryId);
        return item;
    }
}
