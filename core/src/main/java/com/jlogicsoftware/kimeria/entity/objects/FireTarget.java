package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.math.Rectangle;

/** A thing a fireball breaks and is spent on: the hanging hive (D90) and the watching crystal (D311). */
public interface FireTarget {
    /** True when {@code ball} reaches it while it is whole: it breaks, and the ball is spent. {@code scratch} is overwritten. */
    boolean hitByFireball(Rectangle ball, Rectangle scratch);
}
