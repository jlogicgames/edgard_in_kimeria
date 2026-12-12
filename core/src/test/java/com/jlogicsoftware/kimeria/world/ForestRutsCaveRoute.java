package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-ruts-cave}, the spore run (#960): walk to each bat's column and wait there until it has risen out of
 * the way, run under it, and jump over each puffball whatever its breath (the cloud is a square, the jump clears it by half the apex).
 */
final class ForestRutsCaveRoute {
    /** Where the hero stands to wait for each bat, body-centre room x, and the x he has passed it at. */
    static float[] STAND = {158, 378, 738, 938};
    static float[] PAST = {206, 426, 786, 986};
    /** The bat is waited for when its box top rises above this (a bat whose hitbox reaches his head is {@code y > 261}: he waits for it just before it turns back down). */
    static float[] RISEN = {259, 259, 259, 259};
    /** Take-offs for the two puffballs, body-centre room x. */
    static float[] JUMP = {260, 828};
    /** Timed actions: four waits for a bat, two take-offs. */
    static final int TIMED = 6;

    private ForestRutsCaveRoute() {}

    /** True on the frame the bat has just risen through {@code y} (box top, going up). */
    static BooleanSupplier batRisingThrough(Level level, int index, float y) {
        Bat bat = ForestVergeDenRoute.all(level, Bat.class).get(index);
        float[] last = {bat.position.y};
        return () -> {
            boolean up = bat.position.y < last[0] && bat.position.y <= y && last[0] > y - 2;
            last[0] = bat.position.y;
            return up;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(STAND[0]).waitFor(batRisingThrough(level, 0, RISEN[0])).walkTo(PAST[0])
            .jump(JUMP[0], JUMP[0] + 100)
            .walkTo(STAND[1]).waitFor(batRisingThrough(level, 1, RISEN[1])).walkTo(PAST[1])
            .walkTo(STAND[2]).waitFor(batRisingThrough(level, 2, RISEN[2])).walkTo(PAST[2])
            .jump(JUMP[1], JUMP[1] + 100)
            .walkTo(STAND[3]).waitFor(batRisingThrough(level, 3, RISEN[3])).walkTo(PAST[3])
            .walkTo(1262);
        return hero;
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
