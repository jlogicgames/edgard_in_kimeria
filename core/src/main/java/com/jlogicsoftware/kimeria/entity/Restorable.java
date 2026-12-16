package com.jlogicsoftware.kimeria.entity;

/**
 * An object a room finds as the hero left it when he comes back: {@code S} is all of it that play changes, an immutable record.
 * An object of a type without this is built as authored on every entry.
 */
public interface Restorable<S> extends WorldObject {
    S snapshot();

    /** Puts a freshly built object into the state {@code saved}. */
    void restore(S saved);
}
