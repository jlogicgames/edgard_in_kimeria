package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.RainFx;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;

/** What the Swamp's drizzle falls on in a room (#781): its blocks, its water and mire, the hummocks, the monsters and the hero. Asked for every drop in every step, so it allocates nothing. */
final class RainGround implements RainFx.Ground {
    private final RoomGround ground;
    private final List<BogSurface> bogs;
    private final List<?> objects;
    private final Rectangle box = new Rectangle();
    private Player hero;
    private float best;

    RainGround(RoomGround ground, List<BogSurface> bogs, List<?> objects) { this.ground = ground; this.bogs = bogs; this.objects = objects; }

    /** The hero changes with every retry. */
    RainGround under(Player player) { hero = player; return this; }

    @Override public float landing(float x, float from, float to) {
        best = Float.NaN;
        for (int i = 0; i < ground.collisionBlocks.size(); i++) {
            CollisionBlock b = ground.collisionBlocks.get(i);
            if (b.isActive()) meet(x, from, to, b.getX(), b.getY(), b.getWidth());
        }
        for (int i = 0; i < bogs.size(); i++) { BogSurface b = bogs.get(i); meet(x, from, to, b.getX(), b.getY(), b.getWidth()); }
        for (int i = 0; i < ground.fallingPlatforms.size(); i++) { FallingPlatform p = ground.fallingPlatforms.get(i); meet(x, from, to, p.getX(), p.getY(), p.getWidth()); }
        for (int i = 0; i < objects.size(); i++)
            if (objects.get(i) instanceof Enemy<?> e && e.stopsSword() && !e.isDefeated()) { e.hitboxBoundsInto(box); meet(x, from, to, box.x, box.y, box.width); }
        if (!hero.isRemoved()) { hero.hitboxBoundsInto(box); meet(x, from, to, box.x, box.y, box.width); }
        return best;
    }

    private void meet(float x, float from, float to, float left, float top, float width) {
        if (x >= left && x < left + width && top >= from && top <= to && !(best <= top)) best = top;
    }

    @Override public boolean wet(float x, float y) {
        for (int i = 0; i < bogs.size(); i++) { BogSurface b = bogs.get(i); if (b.getY() == y && x >= b.getX() && x < b.getX() + b.getWidth()) return true; }
        return false;
    }
}
