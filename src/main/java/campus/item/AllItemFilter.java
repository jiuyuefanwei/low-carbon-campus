package campus.item;

/**
 * 把多个筛选策略组合起来，全部通过才算匹配。
 */
public class AllItemFilter implements ItemFilter {

    private final ItemFilter[] filters;

    public AllItemFilter(ItemFilter... filters) {
        this.filters = filters == null ? new ItemFilter[0] : filters;
    }

    @Override
    public boolean matches(Item item) {
        for (ItemFilter filter : filters) {
            if (filter != null && !filter.matches(item)) {
                return false;
            }
        }
        return true;
    }
}
