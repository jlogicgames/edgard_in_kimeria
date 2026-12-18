package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-pale-cave}, the three storeys (#960), rebuilt short (the author, 2026-12-13): the way runs only to the right,
 * along the low passage (wait out the hedgehog, hop the snail's gob in a passage 48 px high), up the first shaft onto the middle storey, along it
 * (two hedgehogs), up the second shaft onto the top storey, along it (two bats, each crossed while it is high or low as it rises, and a leading stone)
 * to the exit. Page 6 lies in the dead end under the middle storey's first stretch, 130 px from the first shaft.
 */
final class Forest4PaleCaveRoute {
    /** Floors of the three storeys, y. */
    static final float LOW = 304, MIDDLE = 240, TOP = 176;
    /** Where the hero stands to wait for a hedgehog and where he has passed it, body-centre room x. */
    static final float CLEAR = 30;
    /** Where he stands for the snail's gob, and how far the gob is from him (its centre to his centre, px) when he hops. */
    static float SNAIL_STAND = 350, GOB_AT = 24;
    /** The centres of the two shafts, where he jumps up from. */
    static float SHAFT1 = 600, SHAFT2 = 960;
    /** Where he stands in the dead end for the page (the page lies at x 700). */
    static float PAGE_AT = 700;
    /** The bat is waited for when its box top rises through this, and he goes under it. */
    static float BAT_RISEN = 130.5f;
    /** Where he stands to wait for each bat (body-centre room x) and where he has passed it. */
    static float[] BAT_STAND = {1020, 1110}, BAT_PAST = {1090, 1180};
    /** The room x of the two bats of the top storey: they are found by place, as the cave holds more bats (#1103). */
    static final float[] BAT_AT = {1042, 1132};
    /** Timed actions, in order: the hedgehog, the gob (wait and hop), the climb, two hedgehogs, the climb, the bat twice, the stone. */
    static final int TIMED = 9;

    private Forest4PaleCaveRoute() {}

    static List<Hedgehog> hogs(Level level, float floor) {
        List<Hedgehog> out = new java.util.ArrayList<>();
        for (Hedgehog h : ForestVergeDenRoute.all(level, Hedgehog.class)) if (Math.abs(h.floorY() - floor) < 1) out.add(h);
        return out;
    }

    static float heroCentre(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2f; }

    /** True on the frame the hedgehog has just unrolled: it is soft for the next 1.7 s. */
    static BooleanSupplier softBegins(Hedgehog h) {
        boolean[] was = {h.state() == Hedgehog.State.UNROLL};
        return () -> {
            boolean now = h.state() == Hedgehog.State.UNROLL;
            boolean edge = now && !was[0];
            was[0] = now;
            return edge;
        };
    }

    /** True while the snail's gob is in flight and its centre is within {@code d} px of the hero's centre. */
    static BooleanSupplier gobWithin(Level level, Snail s, float d) {
        return () -> s.gobActive() && Math.abs(s.gobX() - heroCentre(level)) <= d;
    }

    /** Waits at {@code stand} for the hedgehog to unroll and walks on to {@code past}, rightwards. */
    private static void passRight(CaveHero hero, Level level, Hedgehog h) {
        float c = h.centreX() - level.ground.bounds().x;
        hero.walkTo(c - CLEAR).waitFor(softBegins(h)).walkTo(c + CLEAR);
    }

    private static void passLeft(CaveHero hero, Level level, Hedgehog h) {
        float c = h.centreX() - level.ground.bounds().x;
        hero.walkBackTo(c + CLEAR).waitFor(softBegins(h)).walkBackTo(c - CLEAR);
    }

    /** From a shaft's foot: straight up until the feet clear the storey above ({@code floor}), then right onto it. Over when he stands on it. */
    static CaveHero.Custom climbRight(int late, float floor) {
        int[] st = {0};
        return (h, held, pressed) -> {
            if (st[0] == 0) {
                if (h.stepFrames() < Math.max(0, late)) return false;
                held.add(Input.Keys.J);
                pressed.add(Input.Keys.J);
                st[0] = 1;
                return false;
            }
            st[0]++;
            held.add(Input.Keys.J);
            if (st[0] > 4 && h.ground()) return true;
            if (h.feet() <= floor - 2) held.add(Input.Keys.D);
            return false;
        };
    }

    private static CaveHero route(Level level, int delay, int[] shifts, boolean page) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        List<Hedgehog> low = hogs(level, LOW), mid = hogs(level, MIDDLE);
        Snail snail = ForestVergeDenRoute.all(level, Snail.class).get(0);
        passRight(hero, level, low.get(0));
        hero.walkTo(SNAIL_STAND).waitFor(gobWithin(level, snail, GOB_AT)).hop(SNAIL_STAND - 5);
        if (page) hero.walkTo(SHAFT1).walkTo(PAGE_AT).waitFor(gobWithin(level, snail, GOB_AT)).hop(PAGE_AT).walkBackTo(SHAFT1);
        else hero.walkTo(SHAFT1);
        hero.stand(2).then(climbRight(hero.takeShift(), MIDDLE));
        passRight(hero, level, mid.get(0));
        passRight(hero, level, mid.get(1));
        hero.walkTo(SHAFT2).stand(2).then(climbRight(hero.takeShift(), TOP));
        for (int b = 0; b < 2; b++) hero.walkTo(BAT_STAND[b]).waitFor(batRisingThrough(level, b, BAT_RISEN)).walkTo(BAT_PAST[b]);
        hero.walkTo(STONE_STAND[0]).waitFor(ForestTumbleCaveRoute.spent(level, 1227));
        hero.walkTo(1262);
        return hero;
    }

    /** Where he stops before each leading stone (just inside its zone: the stone is 100 px or more ahead). */
    static float[] STONE_STAND = {1111};

    private static BooleanSupplier batRisingThrough(Level level, int index, float y) {
        Bat bat = null;
        for (Bat b : ForestVergeDenRoute.all(level, Bat.class)) if (Math.abs(b.position.x - level.ground.bounds().x - BAT_AT[index]) < 1) bat = b;
        if (bat == null) throw new IllegalStateException("no bat at room x " + BAT_AT[index]);
        Bat watched = bat;
        float[] last = {watched.position.y};
        return () -> {
            boolean up = watched.position.y < last[0] && watched.position.y <= y && last[0] > y - 2;
            last[0] = watched.position.y;
            return up;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) { return route(level, delay, shifts, false); }

    static CaveHero withThePage(Level level, int delay, int[] shifts) { return route(level, delay, shifts, true); }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
