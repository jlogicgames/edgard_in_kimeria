package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-logs-den}, the hollows (#960): the alcove, the hollows (two hedgehogs, the far one safe, the coin in the middle one) and the trunk. {@link #out} leaves; {@link #withTheCoin} takes the coin on the way.
 */
final class Forest4LogsDenRoute {
    static final int TIMED = 60;
    /** The hollows' left edges (32 wide, the first is the safe one), the stub between them and the hill's treads and top (room x). */
    static final int[] HOLLOWS = {232, 280, 328};
    /** The beats of looking at the trunk before each jump back: each is late by the hero's own shift, never early. */
    static final int BEATS = 2;
    static final int STUB = 16, EXIT_X = 712;
    static final float[] TREADS = {464f};
    static final float TOP = 488;

    /** The middle of the stub right of hollow {@code i}. */
    static float stub(int i) { return HOLLOWS[i] + 32 + STUB / 2f; }

    /** A place on the floor past the last hollow. */
    static float after(int last) { return HOLLOWS[last] + 32 + 16; }

    /** The room x the rolling trunk has reached when the last leap over it back to the safe hollow is taken: with the longer warnings it comes later, and he waits for it. */
    private static final float LAST_LEAP = 356;

    private static BooleanSupplier near(Level level, int index, float x) {
        RollingTrunk t = trunk(level, index);
        float roomX = level.ground.bounds().x;
        return () -> t.phase() == RollingTrunk.Phase.BROKEN || t.centreX() - roomX <= x;
    }

    private Forest4LogsDenRoute() {}

    static RollingTrunk trunk(Level level, int index) { return ForestVergeDenRoute.all(level, RollingTrunk.class).get(index); }

    static BooleanSupplier spent(Level level, int index) {
        List<FallingStone> stones = ForestVergeDenRoute.all(level, FallingStone.class);
        return () -> stones.get(index).state() == FallingTrap.State.SPENT;
    }

    /** The trunk has been loosed (the hero crossed its line): its warning is running. */
    static BooleanSupplier loosed(Level level, int index) {
        RollingTrunk t = trunk(level, index);
        return () -> t.phase() != RollingTrunk.Phase.REST;
    }

    static BooleanSupplier broken(Level level, int index) {
        RollingTrunk t = trunk(level, index);
        return () -> t.phase() == RollingTrunk.Phase.BROKEN;
    }

    /** A jump to the left, after a look at the trunk: runs left until the centre is at {@code at} (moved by the shift), jumps with the left key held and steers left until {@code target}. */
    static CaveHero jumpLeft(CaveHero hero, float at, float target) { return jumpLeft(hero, at, target, () -> true); }

    /** As {@link #jumpLeft(CaveHero, float, float)}, and he does not leave the ground before {@code sight} holds. */
    static CaveHero jumpLeft(CaveHero hero, float at, float target, BooleanSupplier sight) {
        int e = hero.takeShift();
        int sum = 0;
        for (int b = 0; b < BEATS; b++) sum += Math.max(0, hero.takeShift());
        int late = sum;   // the reaction: he looks at the trunk first and is late by this many frames (never early); the learned route has none
        int[] state = {0, 0, 0};
        return hero.then((h, held, pressed) -> {
            if (state[0] == 0) {
                if (!sight.getAsBoolean()) return false;
                if (state[2] < late) { state[2]++; return false; }
                if (h.centre() <= at - e * CaveHero.WALK) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); held.add(Input.Keys.A); state[0] = 1; }
                else held.add(Input.Keys.A);
                return false;
            }
            state[1]++;
            if (state[1] > 3 && h.ground()) return true;
            if (h.centre() > target) held.add(Input.Keys.A);
            return false;
        });
    }

    /** Walks left into the hollow at {@code x}, after a beat to look at the trunk (late by the shift, never early; the learned route has none). */
    static CaveHero dropInto(CaveHero hero, float x) {
        int late = Math.max(0, hero.takeShift());
        int[] waited = {0};
        return hero.then((h, held, pressed) -> {
            if (waited[0] < late) { waited[0]++; return false; }
            if (h.centre() <= x) return true;
            held.add(Input.Keys.A);
            return false;
        });
    }

    /** A step that is over once he has left the ground and stands on it again (after walking off a ledge). */
    static CaveHero.Custom landed() {
        boolean[] air = {false};
        return (h, held, pressed) -> {
            if (!h.ground()) air[0] = true;
            return air[0] && h.ground();
        };
    }

    /** The steps of a bump: a jump up each tread (left edges {@code treads}, the tread 24 wide, the rise 16); each is taken from 40 px back, so a late hero is never stopped by the face. */
    static CaveHero climb(CaveHero hero, float[] treads, float top) {
        float feet = 304;
        for (float t : treads) { feet -= 16; hero.jump(t - 40, t + 14, feet); }
        feet -= 16;
        return hero.jump(top - 40, top + 14, feet);
    }

    static BooleanSupplier hedgehogUnrolling(Level level, int index) {
        Hedgehog hog = ForestVergeDenRoute.all(level, Hedgehog.class).get(index);
        return () -> hog.state() == Hedgehog.State.UNROLL;
    }

    static LegHold legHold(Level level, int index) { return ForestVergeDenRoute.all(level, LegHold.class).get(index); }

    static BooleanSupplier shut(Level level, int index) {
        LegHold hold = ForestVergeDenRoute.all(level, LegHold.class).get(index);
        return () -> hold.phase() == LegHold.Phase.SHUT;
    }

    static CaveHero out(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false); }

    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true); }

    static CaveHero build(Level level, int delay, int[] shifts, boolean coin) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        // the alcove: onto the ledge and the bank, wait for the stone, drop to the floor
        hero.walkTo(40).jump(44, 84, 240).jump(60, 132, 224).walkTo(150).waitFor(spent(level, 0)).walkTo(174).then(landed());
        // the hollows: hedgehogs in the near ones, the far one is safe; over them to the jaws, the line, and back into the far hollow
        int n = HOLLOWS.length;
        hero.walkTo(190).jump(196, stub(0));
        if (coin) hero.waitFor(hedgehogUnrolling(level, 0)).walkTo(HOLLOWS[1] + 10).stand(40).hop(stub(1)).jump(stub(1), after(n - 1));
        else for (int i = 0; i < n - 1; i++) hero.jump(stub(i), i == n - 2 ? after(n - 1) : stub(i + 1));
        hero.waitFor(shut(level, 0)).walkTo(454);
        jumpLeft(hero, 444, after(n - 1));
        for (int i = n - 2; i >= 0; i--) {
            jumpLeft(hero, i == n - 2 ? after(n - 1) : stub(i + 1), stub(i), i == 0 ? near(level, 0, LAST_LEAP) : () -> true);
        }
        dropInto(hero, HOLLOWS[0] + 16);
        hero.waitFor(broken(level, 0)).hop(stub(0));
        for (int i = 0; i < n - 1; i++) hero.jump(stub(i), i == n - 2 ? after(n - 1) : stub(i + 1));
        hero.walkTo(after(n - 1) + 8).waitFor(shut(level, 0)).walkTo(456);
        climb(hero, TREADS, TOP);
        hero.walkTo(EXIT_X);
        return hero;
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
