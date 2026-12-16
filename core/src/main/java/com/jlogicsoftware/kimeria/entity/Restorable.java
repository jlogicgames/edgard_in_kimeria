package com.jlogicsoftware.kimeria.entity;

/**
 * An object a room finds as the hero left it when he comes back: {@code S} is all of it that play changes, an immutable record.
 * A monster needs none of it: the room keeps the living one itself ({@code Enemy.revisit}) and the id of a dead one. Any other object is built as authored on every entry.
 */
public interface Restorable<S> extends WorldObject {
    S snapshot();

    /** Puts a freshly built object into the state {@code saved}. */
    void restore(S saved);
}
