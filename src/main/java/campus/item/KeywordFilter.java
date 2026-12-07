package campus.item;

/**
 * 按名称、描述、标签做不区分大小写的包含匹配。关键词为空时不过滤。
 */
public class KeywordFilter implements ItemFilter {

    private final String keyword;

    public KeywordFilter(String keyword) {
        this.keyword = keyword == null ? "" : keyword.trim().toLowerCase();
    }

    @Override
    public boolean matches(Item item) {
        if (keyword.isEmpty()) {
            return true;
        }
        if (item == null) {
            return false;
        }
        return contains(item.getName()) || contains(item.getDescription()) || contains(item.getTags());
    }

    private boolean contains(String value) {
        return value != null && value.toLowerCase().contains(keyword);
    }
}
