package campus.item;

import campus.common.BusinessException;
import campus.common.OperationLogger;
import campus.user.Admins;
import campus.user.SqliteUserDAO;
import campus.user.UserDAO;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 类别维护。仅管理员可新增、修改名称说明和减排系数、停用类别。
 * 停用后不能再被选为新物品分类，已有物品仍保留原分类。
 */
public class CategoryService {

    private final CategoryDAO categoryDAO;
    private final UserDAO userDAO;

    public CategoryService(Connection connection) {
        this.categoryDAO = new SqliteCategoryDAO(connection);
        this.userDAO = new SqliteUserDAO(connection);
    }

    public List<Category> listActive() {
        try {
            return categoryDAO.findActive();
        } catch (SQLException e) {
            throw new BusinessException("查询分类失败", e);
        }
    }

    public List<Category> listAll(long adminId) {
        try {
            Admins.require(userDAO, adminId);
            return categoryDAO.findAll();
        } catch (SQLException e) {
            throw new BusinessException("查询分类失败", e);
        }
    }

    public Category createCategory(long adminId, String name, String description, Double carbonFactor) {
        try {
            Admins.require(userDAO, adminId);
            Category category = new Category();
            category.setName(name);
            category.setDescription(description);
            category.setCarbonFactor(carbonFactor);
            category.setIsActive(Boolean.TRUE);
            validate(category);
            categoryDAO.insert(category);
            OperationLogger.getInstance().admin("新增类别", category.getName());
            return category;
        } catch (SQLException e) {
            throw duplicateOr(e, "保存类别失败");
        }
    }

    public void updateCategory(long adminId, long categoryId, String name, String description, Double carbonFactor) {
        try {
            Admins.require(userDAO, adminId);
            Category stored = categoryDAO.findById(categoryId);
            if (stored == null) {
                throw new BusinessException("类别不存在");
            }
            stored.setName(name);
            stored.setDescription(description);
            stored.setCarbonFactor(carbonFactor);
            validate(stored);
            categoryDAO.update(stored);
            OperationLogger.getInstance().admin("修改类别", stored.getName());
        } catch (SQLException e) {
            throw duplicateOr(e, "保存类别失败");
        }
    }

    /**
     * 停用类别。已有物品仍保留该分类，发布新物品时不能再选。
     */
    public void deactivateCategory(long adminId, long categoryId) {
        try {
            Admins.require(userDAO, adminId);
            Category stored = categoryDAO.findById(categoryId);
            if (stored == null) {
                throw new BusinessException("类别不存在");
            }
            if (Boolean.FALSE.equals(stored.getIsActive())) {
                throw new BusinessException("类别已经停用");
            }
            stored.setIsActive(Boolean.FALSE);
            categoryDAO.update(stored);
            OperationLogger.getInstance().admin("停用类别", stored.getName());
        } catch (SQLException e) {
            throw new BusinessException("停用类别失败", e);
        }
    }

    /**
     * 重新启用类别，使其可以继续被新物品选用。
     */
    public void activateCategory(long adminId, long categoryId) {
        try {
            Admins.require(userDAO, adminId);
            Category stored = categoryDAO.findById(categoryId);
            if (stored == null) {
                throw new BusinessException("类别不存在");
            }
            if (Boolean.TRUE.equals(stored.getIsActive())) {
                throw new BusinessException("类别已经启用");
            }
            stored.setIsActive(Boolean.TRUE);
            categoryDAO.update(stored);
            OperationLogger.getInstance().admin("启用类别", stored.getName());
        } catch (SQLException e) {
            throw new BusinessException("启用类别失败", e);
        }
    }

    private void validate(Category category) {
        if (category.getName() == null || category.getName().trim().isEmpty()) {
            throw new BusinessException("类别名称不能为空");
        }
        category.setName(category.getName().trim());
        if (category.getCarbonFactor() == null) {
            category.setCarbonFactor(0.0);
        }
        if (category.getCarbonFactor() < 0) {
            throw new BusinessException("减排系数不能为负数");
        }
    }

    private BusinessException duplicateOr(SQLException e, String fallback) {
        String message = e.getMessage() == null ? "" : e.getMessage().toLowerCase();
        if (message.contains("unique")) {
            return new BusinessException("类别名称已存在");
        }
        return new BusinessException(fallback, e);
    }
}
