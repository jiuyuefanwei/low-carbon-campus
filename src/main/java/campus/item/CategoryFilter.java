package campus.item;

/**
 * 按类别筛选。类别编号为空时不过滤。
 */
public class CategoryFilter implements ItemFilter {

    private final Long categoryId;

    public CategoryFilter(Long categoryId) {
        this.categoryId = categoryId;
    }

    @Override
    public boolean matches(Item item) {
        if (categoryId == null) {
            return true;
        }
        return item != null && categoryId.equals(item.getCategoryId());
    }
}
