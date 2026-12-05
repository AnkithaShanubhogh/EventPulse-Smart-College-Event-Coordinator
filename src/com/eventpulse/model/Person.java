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

    /** Each concrete person type describes its own role (dynamic method dispatch). */
    public abstract String getRole();

    public String getDisplayName() {
        return name;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
