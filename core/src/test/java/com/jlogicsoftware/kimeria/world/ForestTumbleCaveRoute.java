package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import java.util.function.BooleanSupplier;

import static com.jlogicsoftware.kimeria.world.Flyer.batHigh;
import static com.jlogicsoftware.kimeria.world.Flyer.batLow;
import static com.jlogicsoftware.kimeria.world.Flyer.both;
import static com.jlogicsoftware.kimeria.world.Flyer.swarmHigh;

/**
 * The learned way through {@code forest-tumble-cave}, the gap (#960): run the rotten logs without stopping on one (each gives way half a
 * second after it is landed on), stop on the near end of each islet while its stone falls, wait there for what flies over the floor (#1103), and go on. Page 4 lies on the high log of the second gap.
 */
final class ForestTumbleCaveRoute {
    /** Timed actions of the escape: twelve take-offs and nine waits. */
    static final int TIMED = 21;

    private ForestTumbleCaveRoute() {}

    /** The stone at room x {@code x} has fallen. */
    static BooleanSupplier spent(Level level, float x) {
        FallingStone stone = ForestVergeDenRoute.all(level, FallingStone.class).stream().filter(s -> Math.abs(s.bodyBounds().x - level.ground.bounds().x - x) < 1).findFirst().orElseThrow();
        return () -> stone.state() == FallingTrap.State.SPENT;
    }

    /** True on the frame the bat at room x {@code x} is going down through {@code y} (its box top), the moment the hero starts a crossing that meets it low. */
    static BooleanSupplier batGoingDown(Level level, float x, float y) {
        Bat bat = ForestVergeDenRoute.all(level, Bat.class).stream().filter(b -> Math.abs(b.position.x - level.ground.bounds().x - x) < 1).findFirst().orElseThrow();
        float[] last = {bat.position.y};
        return () -> {
            boolean down = bat.position.y > last[0] && bat.position.y >= y && bat.position.y < y + 6;
            last[0] = bat.position.y;
            return down;
        };
    }

    /** Over the first two gaps, under the bat and the swarms between them, and up to the third gap, the last bat over it on its way down. */
    private static CaveHero toTheThirdGap(Level level, int delay, int[] shifts) {
        return new CaveHero(level, delay, shifts)
            .walkTo(112).waitFor(batGoingDown(level, 216, 216))
            .jump(112, 178.5f).jump(190, 242.5f).jump(256, 298).waitFor(spent(level, 312))
            .waitFor(batLow(level, 440, 248, 160, 90))
            .jump(340, 400.5f).jump(404, 464.5f).jump(468, 532).walkTo(556).waitFor(both(swarmHigh(level, 570, 238, 260, 62), batHigh(level, 600, 222, 262.5f, 58)))
            .walkTo(639).waitFor(swarmHigh(level, 656, 238, 260, 50))
            .jump(692, 744.5f).jump(770, 816.5f).jump(846, 888).waitFor(spent(level, 912))
            .walkTo(923).waitFor(batGoingDown(level, 1048, 230));
    }

    /** From the far floor, where the swarm and the bat before the portal are waited for. */
    private static CaveHero leave(Level level, CaveHero hero) {
        return hero
            .walkTo(1171).waitFor(swarmHigh(level, 1182, 238, 260, 50))
            .walkTo(1211).waitFor(batHigh(level, 1216, 190, 262.5f, 40))
            .walkTo(1262);
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        return leave(level, toTheThirdGap(level, delay, shifts).jump(956, 1000.5f).jump(1004.5f, 1072.5f).jump(1084, 1156));
    }

    /** The same, but over the high log of the last gap for the page. */
    static CaveHero withThePage(Level level, int delay, int[] shifts) {
        return leave(level, toTheThirdGap(level, delay, shifts).jump(950, 1026).jump(1030, 1068.5f).jump(1080, 1156));
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
