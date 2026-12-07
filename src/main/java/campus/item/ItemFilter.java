package campus.item;

/**
 * 物品筛选策略。多个条件同时使用时，物品必须全部满足。
 */
public interface ItemFilter {

    boolean matches(Item item);

    static ItemFilter all(ItemFilter... filters) {
        return new AllItemFilter(filters);
    }
}
