package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;

/**
 * What rocks the lily pads and the duckweed of a room (#781, D344): a hummock in their water that takes a weight or loses it, and the hero or a monster
 * falling through its surface. The wave fades to nothing at {@link #REACH}. A picture only: nothing in play reads it. World Y grows downward.
 */
final class WaterStir {
    /** How far a wave runs (px), and the slowest fall (px/s) that strikes the water: a hero going down with a hummock and a crawling leech do not. */
    static final float REACH = 160, STRIKE_SPEED = 60;
    private final RoomGround ground;
    private final List<BogSurface> bogs;
    private final List<Decor> decor;
    private final List<?> objects;
    private final Rectangle body = new Rectangle();

    /** The lists are the room's own: they change with it. */
    WaterStir(RoomGround ground, List<BogSurface> bogs, List<Decor> decor, List<?> objects) { this.ground = ground; this.bogs = bogs; this.decor = decor; this.objects = objects; }

    void update(Player player, float dt) {
        if (!floating()) return;
        for (int i = 0; i < bogs.size(); i++) {
            BogSurface water = bogs.get(i);
            for (int p = 0; p < ground.fallingPlatforms.size(); p++)
                if (ground.fallingPlatforms.get(p) instanceof Hummock post && post.stirred() && over(water, post.centerX())) wave(water, post.centerX());
            if (!player.isRemoved()) strike(water, player.hitboxBoundsInto(body), player.velocity.y, dt);
            for (int o = 0; o < objects.size(); o++)
                if (objects.get(o) instanceof Enemy<?> monster && !monster.isRemoved()) strike(water, monster.hitboxBoundsInto(body), monster.velocity.y, dt);
        }
    }

    private boolean floating() {
        for (int i = 0; i < decor.size(); i++) if (decor.get(i).floats()) return true;
        return false;
    }

    private static boolean over(BogSurface water, float x) { return x > water.position.x && x < water.position.x + water.size.x; }

    /** The lowest edge of a body that falls at {@code speed} went through the surface in the last step. */
    private void strike(BogSurface water, Rectangle fallen, float speed, float dt) {
        float feet = fallen.y + fallen.height, x = fallen.x + fallen.width / 2;
        if (speed >= STRIKE_SPEED && feet >= water.position.y && feet - speed * dt < water.position.y && over(water, x)) wave(water, x);
    }

    /** The leaves of {@code water} rock away from {@code x}. */
    void wave(BogSurface water, float x) {
        for (int i = 0; i < decor.size(); i++) {
            Decor leaf = decor.get(i);
            float distance = Math.abs(leaf.centerX() - x);
            if (leaf.floats() && over(water, leaf.centerX()) && distance < REACH) leaf.rock(x, 1 - distance / REACH);
        }
    }
}
