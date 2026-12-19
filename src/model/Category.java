package model;

import java.util.Objects;

/**
 * Model class representing a row in the 'categories' table.
 */
public class Category extends BaseEntity {

    private String categoryName;

    public Category() {
        super();
        this.categoryName = "";
    }

    public Category(String categoryName) {
        super();
        this.categoryName = categoryName;
    }

    public Category(int categoryId, String categoryName) {
        super(categoryId);
        this.categoryName = categoryName;
    }

    public int getCategoryId() {
        return getId();
    }

    public void setCategoryId(int categoryId) {
        setId(categoryId);
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    @Override
    public String getDisplayLabel() {
        return categoryName;
    }

    /**
     * Used by Swing JComboBox to display the category name cleanly.
     */
    @Override
    public String toString() {
        return categoryName;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Category other)) {
            return false;
        }
        if (this.getCategoryId() > 0 && other.getCategoryId() > 0) {
            return this.getCategoryId() == other.getCategoryId();
        }
        return Objects.equals(this.categoryName, other.categoryName);
    }

    @Override
    public int hashCode() {
        if (getCategoryId() > 0) {
            return Objects.hash(getCategoryId());
        }
        return Objects.hash(categoryName);
    }
}
