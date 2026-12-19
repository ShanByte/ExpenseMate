package model;

/**
 * Abstract base class representing a database entity with a numeric primary key.
 * Demonstrates inheritance, encapsulation, and abstraction in a simple way.
 */
public abstract class BaseEntity {

    private int id;

    /**
     * Default constructor for a new entity before database insertion.
     */
    protected BaseEntity() {
        this.id = 0;
    }

    /**
     * Parameterized constructor initializing the entity ID.
     *
     * @param id primary key value from the database
     */
    protected BaseEntity(int id) {
        this.id = id;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    /**
     * Returns a concise, human-readable label for this entity.
     */
    public abstract String getDisplayLabel();
}
