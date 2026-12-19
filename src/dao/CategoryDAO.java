package dao;

import database.DBConnection;
import model.Category;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Data Access Object (DAO) for the 'categories' table.
 * Handles all JDBC operations related to expense categories.
 */
public class CategoryDAO {

    private static final String[] DEFAULT_CATEGORIES = {
            "Food", "Transport", "Education", "Entertainment",
            "Shopping", "Healthcare", "Bills", "Other"
    };

    /**
     * Retrieves all categories ordered alphabetically or by default order.
     */
    public List<Category> getAllCategories() throws SQLException {
        List<Category> categories = new ArrayList<>();
        String sql = "SELECT category_id, category_name FROM categories ORDER BY category_id ASC";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                categories.add(new Category(
                        rs.getInt("category_id"),
                        rs.getString("category_name")
                ));
            }
        }
        return categories;
    }

    /**
     * Looks up a single category by its primary key ID.
     */
    public Category getCategoryById(int categoryId) throws SQLException {
        String sql = "SELECT category_id, category_name FROM categories WHERE category_id = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, categoryId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Category(
                            rs.getInt("category_id"),
                            rs.getString("category_name")
                    );
                }
            }
        }
        return null;
    }

    /**
     * Looks up a single category by exact name.
     */
    public Category getCategoryByName(String categoryName) throws SQLException {
        String sql = "SELECT category_id, category_name FROM categories WHERE category_name = ?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, categoryName);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Category(
                            rs.getInt("category_id"),
                            rs.getString("category_name")
                    );
                }
            }
        }
        return null;
    }

    /**
     * Ensures the 8 default categories exist in the database.
     * Useful if a user created empty tables manually without running inserts.
     */
    public void ensureDefaultCategories() throws SQLException {
        String sql = "INSERT IGNORE INTO categories (category_name) VALUES (?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (String name : DEFAULT_CATEGORIES) {
                ps.setString(1, name);
                ps.executeUpdate();
            }
        }
    }
}
