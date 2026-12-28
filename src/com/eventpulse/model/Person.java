package com.eventpulse.model;

/**
 * Common base for everyone known to the system.
 * Demonstrates abstraction and inheritance in the model layer.
 */
public abstract class Person {

    private final String id;
    private String name;

    protected Person(String id, String name) {
        this.id = id;
        this.name = name;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    /**
     * Each concrete person type supplies its own role. Callers such as
     * {@link com.eventpulse.security.Session#forPerson} rely on this abstract
     * method, so the correct override runs through dynamic method dispatch.
     */
    public abstract Role role();

    /** Human-readable role label derived from the polymorphic {@link #role()}. */
    public final String getRole() {
        return role().label();
    }

    public String getDisplayName() {
        return name;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
