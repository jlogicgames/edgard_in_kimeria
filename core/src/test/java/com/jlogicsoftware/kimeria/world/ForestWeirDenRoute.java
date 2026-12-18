package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * The learned way through {@code forest-weir-den}, the narrows (#960, #1008): four jumps (take-offs at body-centre x 92, 241, 446 and 845) between waits for
 * the swarm ahead to rise and the bat over the jump to be high, for the low swarm to turn from the hop's landing and for the root pair's shared calm,
 * and for the two "ahead" stones to be drawn (the hero steps into a stone's zone, back out, and waits for it to be spent). The jumps over the leg-holds
 * of the first two rows and of the last pair are those of the jaws ({@link ForestVergeDenRoute}), whose watches of a bat and a swarm it uses.
 */
final class ForestWeirDenRoute {
    /** Take-offs: the first hold, the pair of holds, the hop over the low swarm (it ends short of the stone's shards) and the last pair. */
    static final float[] AT = {92, 241, 446, 845};
    /** Timed actions of the route: four take-offs and eight waits that end on something he sees. */
    static final int TIMED = 12;
    /** The low swarm's line: the room x of its box's left edge at either end (it begins at the right end). */
    static final float LOW_LO = 460, LOW_HI = 524;
    /** Where the low swarm's box stays below this room x for the whole of the hero's wait for the stone (the stone's shards begin at 552). */
    private static final float SWARM_AWAY = 508;
    /** The two roots stand 16 px apart, so he cannot stop between them: the pair is one hazard, and he sets off across it as the first root's calm begins (its cycle under this many s). */
    static final float ROOT_START_CYCLE = .1f;

    /** What a hero who gets one answer wrong does: he is a test of the den, not a way through it. */
    enum Wrong { NONE, RUNS_ON_UNDER_THE_STONE, STANDS_IN_THE_LINE, SKIPS_THE_ROOT_WAIT }

    private ForestWeirDenRoute() {}

    static CaveHero hero(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false, Wrong.NONE); }

    /** The same, with a hop onto the far ledge for the coin while the second stone is drawn. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true, Wrong.NONE); }

    static CaveHero wrong(Level level, int delay, Wrong answer) { return build(level, delay, null, false, answer); }

    private static MosquitoSwarm low(Level level) {
        for (MosquitoSwarm s : ForestVergeDenRoute.all(level, MosquitoSwarm.class))
            if (Math.abs(s.position.x - level.ground.bounds().x - LOW_HI) < 1 && s.position.y > 250) return s;
        throw new IllegalStateException("no low swarm");
    }

    private static CaveHero build(Level level, int delay, int[] shifts, boolean coin, Wrong wrong) {
        float roomX = level.ground.bounds().x;
        Flyer first = Flyer.of(level, MosquitoSwarm.class, 214), second = Flyer.of(level, MosquitoSwarm.class, 392), last = Flyer.of(level, MosquitoSwarm.class, 829);
        Flyer overFirst = Flyer.of(level, Bat.class, 160), overSecond = Flyer.of(level, Bat.class, 290), overLast = Flyer.of(level, Bat.class, 888);
        MosquitoSwarm cloud = low(level);
        Watch watch = new Watch();
        BooleanSupplier turned = () -> {
            watch.see(cloud.position.x);
            return watch.way() != 0 && watch.in(.75f, MosquitoSwarm.SPEED, roomX + LOW_LO, roomX + LOW_HI) < roomX + SWARM_AWAY
                && watch.in(1.7f, MosquitoSwarm.SPEED, roomX + LOW_LO, roomX + LOW_HI) < roomX + SWARM_AWAY;
        };
        List<LanceRoot> roots = ForestVergeDenRoute.all(level, LanceRoot.class);
        BooleanSupplier calm = () -> roots.get(0).currentPhase() == EmberFissure.Phase.CALM && roots.get(0).cycleTime() < ROOT_START_CYCLE;
        List<FallingStone> stones = ForestVergeDenRoute.all(level, FallingStone.class);
        stones.removeIf(s -> !s.ahead());
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(72).waitFor(() -> ForestVergeDenRoute.over(overFirst, 45)).jump(AT[0], 232)
            .waitFor(() -> ForestVergeDenRoute.high(first, 26) && ForestVergeDenRoute.over(overSecond, 45)).jump(AT[1], 345)
            .waitFor(() -> ForestVergeDenRoute.high(second, 46)).walkTo(440);
        if (wrong == Wrong.STANDS_IN_THE_LINE) return hero.walkTo(500).stand(60 * 20);
        hero.waitFor(turned).jump(AT[2], 547);
        if (wrong == Wrong.RUNS_ON_UNDER_THE_STONE) return hero.walkTo(930);
        hero.waitFor(() -> stones.get(0).isSpent()).walkTo(636);
        if (wrong == Wrong.SKIPS_THE_ROOT_WAIT) hero.walkTo(716); else hero.waitFor(calm).walkTo(716);
        if (coin) hero.hop(765).walkBackTo(716);
        else hero.walkTo(758).walkBackTo(716);
        hero.waitFor(() -> stones.get(1).isSpent())
            .waitFor(() -> ForestVergeDenRoute.high(last, 26) && ForestVergeDenRoute.over(overLast, 90)).jump(AT[3], 935);
        return hero.walkTo(930);
    }
}
