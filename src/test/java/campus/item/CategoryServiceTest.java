package campus.item;

import campus.ServiceTestBase;
import campus.common.BusinessException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryServiceTest extends ServiceTestBase {

    @Test
    void 学生不能维护类别() {
        long studentId = registerUser("student-cat");
        BusinessException e = assertThrows(BusinessException.class,
                () -> categoryService.createCategory(studentId, "实验器材", "说明", 1.0));
        assertEquals("只有管理员可以执行该操作", e.getMessage());
    }

    @Test
    void 管理员可以新增修改停用类别() throws Exception {
        long adminId = registerAdmin("admin-cat");
        Category created = categoryService.createCategory(adminId, "实验器材", "实验室闲置", 1.2);
        assertEquals("实验器材", created.getName());
        assertEquals(1.2, created.getCarbonFactor());
        assertTrue(created.getIsActive());

        categoryService.updateCategory(adminId, created.getId(), "实验仪器", "更新说明", 1.5);
        Category updated = categoryService.listAll(adminId).stream()
                .filter(item -> item.getId().equals(created.getId()))
                .findFirst()
                .get();
        assertEquals("实验仪器", updated.getName());
        assertEquals(1.5, updated.getCarbonFactor());

        categoryService.deactivateCategory(adminId, created.getId());
        List<Category> active = categoryService.listActive();
        assertTrue(active.stream().noneMatch(item -> item.getId().equals(created.getId())));
        Category stored = categoryService.listAll(adminId).stream()
                .filter(item -> item.getId().equals(created.getId()))
                .findFirst()
                .get();
        assertFalse(stored.getIsActive());
    }

    @Test
    void 空名称和负系数被拦截() throws Exception {
        long adminId = registerAdmin("admin-cat2");
        assertThrows(BusinessException.class,
                () -> categoryService.createCategory(adminId, "  ", "说明", 1.0));
        assertThrows(BusinessException.class,
                () -> categoryService.createCategory(adminId, "合法名", "说明", -0.1));
    }

    @Test
    void 重复类别名称失败() throws Exception {
        long adminId = registerAdmin("admin-cat3");
        BusinessException e = assertThrows(BusinessException.class,
                () -> categoryService.createCategory(adminId, "书籍教材", "重复", 0.5));
        assertEquals("类别名称已存在", e.getMessage());
    }

    @Test
    void 停用后可以重新启用() throws Exception {
        long adminId = registerAdmin("admin-cat5");
        long sellerId = registerUser("seller-cat5");
        Category created = categoryService.createCategory(adminId, "二手乐器", "说明", 0.6);
        categoryService.deactivateCategory(adminId, created.getId());
        assertTrue(categoryService.listActive().stream()
                .noneMatch(item -> item.getId().equals(created.getId())));

        categoryService.activateCategory(adminId, created.getId());
        assertTrue(categoryService.listActive().stream()
                .anyMatch(item -> item.getId().equals(created.getId())));
        Item published = itemService.publishItem(sellerId, created.getId(), "吉他", null,
                100.0, Item.TRADE_SALE, null, null);
        assertEquals(created.getId(), published.getCategoryId());
    }

    @Test
    void 停用后不能再用于发布() throws Exception {
        long adminId = registerAdmin("admin-cat4");
        long sellerId = registerUser("seller-cat");
        Category created = categoryService.createCategory(adminId, "临时类", "说明", 0.2);
        categoryService.deactivateCategory(adminId, created.getId());
        BusinessException e = assertThrows(BusinessException.class,
                () -> itemService.publishItem(sellerId, created.getId(), "物品", null,
                        1.0, Item.TRADE_SALE, null, null));
        assertEquals("请选择有效的物品分类", e.getMessage());
    }
}
