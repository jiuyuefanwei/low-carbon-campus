package campus.gui;

import campus.item.Category;
import campus.item.Item;
import campus.item.ItemQuery;
import campus.item.ItemService;
import campus.user.SqliteUserDAO;
import campus.user.User;
import campus.user.UserService;

import java.sql.Connection;
import java.util.List;

/**
 * 首次启动写入带图的校园闲置样例。
 */
public final class DemoData {

    public static void seed(Connection connection) {
        try {
            ItemService items = new ItemService(connection);
            ItemQuery query = new ItemQuery();
            query.setStatus(Item.STATUS_AVAILABLE);
            for (Item item : items.searchItem(query)) {
                if (item.getImagePath() != null && !item.getImagePath().trim().isEmpty()) {
                    return;
                }
            }

            SqliteUserDAO userDAO = new SqliteUserDAO(connection);
            UserService users = new UserService(connection);
            User wang = ensureUser(users, userDAO, "xiaowang", "123456", "小王", User.ROLE_STUDENT);
            User lin = ensureUser(users, userDAO, "xiaolin", "123456", "小林", User.ROLE_STUDENT);
            ensureUser(users, userDAO, "admin", "admin123", "管理员", User.ROLE_ADMIN);

            List<Category> categories = items.listActiveCategories();
            long book = idOf(categories, "书籍教材");
            long digital = idOf(categories, "电子产品");
            long life = idOf(categories, "生活用品");
            long sport = idOf(categories, "体育用品");

            items.publishItem(wang.getId(), book, "高等数学（同济第七版）", "封面有使用痕迹，内页无笔记，可当面交易。", 12.0, Item.TRADE_SALE, "教材", "images/item-math-book.jpg");
            items.publishItem(wang.getId(), life, "宿舍护眼台灯", "用过一学期，灯珠正常，底座稳。", 25.0, Item.TRADE_SALE, "宿舍", "images/item-desk-lamp.jpg");
            items.publishItem(lin.getId(), sport, "二手自行车", "校园代步，刹车正常，车筐还在。", 180.0, Item.TRADE_SALE, "出行", "images/item-bike.jpg");
            items.publishItem(lin.getId(), sport, "羽毛球拍一副", "两支拍加三个球，线还没断。", 40.0, Item.TRADE_SALE, "运动", "images/item-badminton.jpg");
            items.publishItem(wang.getId(), digital, "无线蓝牙耳机", "充电盒能用，配对正常。", 35.0, Item.TRADE_SALE, "数码", "images/item-earbuds.jpg");
            items.publishItem(lin.getId(), life, "电热水壶", "毕业清宿舍，能烧水，免费拿走。", 0.0, Item.TRADE_FREE, "宿舍", "images/item-kettle.jpg");
            items.publishItem(wang.getId(), life, "收纳箱两个", "搬家剩下的，可叠放。", 15.0, Item.TRADE_SALE, "收纳", "images/item-boxes.jpg");
            items.publishItem(lin.getId(), book, "英语四级词汇书", "过级后闲置，有少量划线。", 8.0, Item.TRADE_SALE, "英语", "images/item-english-book.jpg");
        } catch (Exception ignored) {
            // 样例写入失败不影响正常登录。
        }
    }

    private static User ensureUser(UserService users, SqliteUserDAO userDAO, String username, String password,
                                   String nick, String role) throws Exception {
        User existing = userDAO.findByUsername(username);
        if (existing != null) {
            return existing;
        }
        User user = users.register(username, password, password);
        user.setDisplayName(nick);
        user.setRole(role);
        userDAO.update(user);
        return user;
    }

    private static long idOf(List<Category> categories, String name) {
        for (Category category : categories) {
            if (name.equals(category.getName())) {
                return category.getId();
            }
        }
        return categories.get(0).getId();
    }

    private DemoData() {
    }
}
