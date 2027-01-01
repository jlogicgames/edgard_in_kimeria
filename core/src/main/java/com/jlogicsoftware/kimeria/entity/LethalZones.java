package com.jlogicsoftware.kimeria.entity;

import com.badlogic.gdx.math.Rectangle;

/**
 * Something that can kill the hero and shows where, for the F1 view (#1290): traps, monsters and what they throw. The places are the
 * ones its own hit test asks about, never the drawn picture. {@code LethalZonesTest} kills the hero with every type a room may hold
 * and fails one that killed him outside what it had shown.
 */
public interface LethalZones {
    /** Draws every place through {@code out}; nothing when it is spent or dead. World Y grows downward. It allocates nothing. */
    void lethalZones(Zones out);

    /** Where the places go. {@code live}: it kills there now; else it will strike there, or strikes there in its own time. */
    interface Zones {
        void box(boolean live, float x, float y, float width, float height);

        /** An ellipse, cut off at {@code bottom} and at the sides {@code left} and {@code right}. */
        void oval(boolean live, float centreX, float centreY, float halfWidth, float halfHeight, float left, float right, float bottom);

        /** Every box of {@code 2 * half} px round a point of the segment. */
        void bar(boolean live, float x0, float y0, float x1, float y1, float half);

        default void box(boolean live, Rectangle box) { box(live, box.x, box.y, box.width, box.height); }
    }
}
