package com.eventpulse.repository;

import java.util.List;

/** Basic persistence contract shared by every entity repository. */
public interface Repository<T> {

    List<T> findAll();

    void save(T item);

    /** Next free identifier for this entity type, e.g. EVT-004. */
    String nextId();
}
