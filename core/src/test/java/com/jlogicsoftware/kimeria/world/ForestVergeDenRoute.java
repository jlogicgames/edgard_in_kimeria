package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-verge-den}, the jaws (#960): five jumps over the leg-holds (take-offs at body-centre x 92, 241,
 * 444, 623 and 845, windows of 27 to 54 px) between waits for the swarm ahead to rise and the bat over the jump to be high
 * (#1103), for the two lance roots to be calm and for the two "ahead" stones to be drawn (the hero steps into a stone's zone, back out, and
 * waits for it to be spent). Swarms and bats share one round of 346 frames, so one look settles both.
 */
final class ForestVergeDenRoute {
    static final float[] AT = {92, 241, 444, 623, 845};
    /** Timed actions of the route: the five jumps and the eight waits. */
    static final int TIMED = 13;

    /** Index by rising x of the right hold of the fourth jump's pair (x 684 to 716). */
    private static final int JUMPED_HOLD = 6;
    /** The top of a bat's box (map y) that a jumping hero passes under, and px it covers in a frame. */
    private static final float BAT_HIGH = 178, BAT_PACE = 50f / 60f;

    private ForestVergeDenRoute() {}

    static <T> List<T> all(Level level, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) out.add(type.cast(o));
        out.sort(Comparator.comparingDouble(o -> ((com.jlogicsoftware.kimeria.entity.Entity) o).position.x));
        return out;
    }

    /** True while the swarm's bottom is at least {@code clear} px over the line of a standing hero's head (y 276). */
    static boolean high(Flyer s, float clear) { return s.y() + MosquitoSwarm.HEIGHT <= 276 - clear; }

    /** True when a bat will stay over a hero who jumps now and crosses its column {@code frames} frames later, near the top of his jump. */
    static boolean over(Flyer bat, int frames) {
        if (bat.sinking()) return bat.y() + frames * BAT_PACE <= BAT_HIGH;
        return bat.rising() && bat.y() - (frames - 12) * BAT_PACE <= BAT_HIGH;
    }

    /** Seconds the root stays calm from now (its warning not counted), -1 while it warns or jets. */
    static float calmLeft(LanceRoot r) {
        if (r.currentPhase() != EmberFissure.Phase.CALM) return -1;
        return 2.8f - r.jetSeconds() - r.warningSeconds() - r.cycleTime();
    }

    /** Seconds from a calm root to its next thrust, the warning counted, so it is the same look with the longer warnings; -1 while it warns or jets. */
    static float untilJet(LanceRoot r) {
        float calm = calmLeft(r);
        return calm < 0 ? -1 : calm + r.warningSeconds();
    }

    /** Walks back to the stone's wait; with the longer warnings the jaws he has just jumped have not snapped yet, and he stops short of them until they have. */
    private static CaveHero.Custom backPast(LegHold jaws) {
        return (h, held, pressed) -> {
            if (h.centre() <= 716) return true;
            if (h.centre() > 732 || jaws.phase() != LegHold.Phase.WARNING) held.add(Input.Keys.A);
            return false;
        };
    }

    static CaveHero hero(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false); }

    /** The same, with a hop onto the far ledge for the coin while the second stone is drawn. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true); }

    private static CaveHero build(Level level, int delay, int[] shifts, boolean coin) {
        Flyer first = swarm(level, 214), second = swarm(level, 414), third = swarm(level, 585), fourth = swarm(level, 829);
        Flyer overFirst = bat(level, 160), overSecond = bat(level, 290), overThird = bat(level, 680), overLast = bat(level, 888);
        List<LanceRoot> roots = all(level, LanceRoot.class);
        List<FallingStone> stones = all(level, FallingStone.class);
        stones.removeIf(s -> !s.ahead());
        java.util.function.IntFunction<BooleanSupplier> spent = i -> () -> stones.get(i).state() == FallingTrap.State.SPENT;
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(72).waitFor(() -> over(overFirst, 45)).jump(AT[0], 232)
            .waitFor(() -> high(first, 26) && over(overSecond, 45)).jump(AT[1], 345)
            .waitFor(() -> high(second, 46)).walkTo(396).walkTo(440).walkBackTo(402).waitFor(spent.apply(0))
            .waitFor(() -> high(second, 26) && untilJet(roots.get(0)) > 1.3f).jump(AT[2], 560)
            .waitFor(() -> high(third, 26) && over(overThird, 70)).jump(AT[3], 738);
        if (coin) hero.hop(765);
        else hero.walkTo(758);
        hero.then(backPast(all(level, LegHold.class).get(JUMPED_HOLD)));
        hero.waitFor(spent.apply(1))
            .waitFor(() -> high(fourth, 26) && untilJet(roots.get(1)) > 1.3f && over(overLast, 90)).jump(AT[4], 935);
        return hero.walkTo(930);
    }

    private static Flyer swarm(Level level, float x) { return Flyer.of(level, MosquitoSwarm.class, x); }
    private static Flyer bat(Level level, float x) { return Flyer.of(level, Bat.class, x); }
}
