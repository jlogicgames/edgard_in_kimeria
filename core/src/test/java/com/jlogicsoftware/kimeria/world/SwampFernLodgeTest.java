package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.RisingWater;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code swamp-fern-lodge}, the beaver's lodge beside {@code swamp-fern} (#1267, D355): the route of a hero who looks, the page on the nest, the boughs out of the roof. The water
 * itself, and that no phase of the swarms shuts the way, is {@link RisingWaterTest}'s. Scripted measurements, not playtests.
 */
class SwampFernLodgeTest extends SwampRouteHero {
    static final String OUTSIDE = "swamp-fern", ROOM = "swamp-fern-lodge";
    /** He sets off for the plank in the middle chamber while the swarm past it flies down and is still this high. */
    private static final float HIGH = 156, LOW = 204;
    /** And he leaves the first bank, where the water waits for him, while that swarm flies up between these heights: then it is over the plank as he comes. */
    private static final float GO_HIGH = 246, GO_LOW = 256;

    /** The upper swarm is in his way only if it comes up between these heights as he sets off. */
    private static final float RISING_HIGH = 150, RISING_LOW = 170;

    private Level inside() {
        Level level = h.room("swamp-1", OUTSIDE);
        RoomTraces.enterSide(level, h, level.roomLayout.decoyNamed(ROOM));
        assertEquals(ROOM, level.currentRoomName());
        return level;
    }

    private Hero hero(Level level) {
        MosquitoSwarm swarm = all(level, MosquitoSwarm.class).get(0), upper = all(level, MosquitoSwarm.class).get(1);
        return script(waitFor(when(swarm, (at, down) -> !down && at > GO_HIGH && at < GO_LOW)), hop(143, 240), hop(262, 290), hop(300, 340), walkTo(390), waitFor(when(swarm, (at, down) -> down && at > HIGH && at < LOW)), hop(397, 466), hop(468, 553), fallen(500),
            hop(600, 626), hop(636, 660), walkTo(668), waitFor(when(upper, (at, down) -> down || at < RISING_HIGH || at > RISING_LOW)), hop(718, 780), hop(782, 866), hop(876, 900), walkTo(940));
    }

    /** Fastest and slowest, s, over the starts of ten seconds: more than a cycle of either swarm. */
    private float[] fromEveryStart(boolean longer) {
        setLonger(longer);
        Level level = inside();
        int best = Integer.MAX_VALUE, worst = 0;
        StringBuilder failed = new StringBuilder();
        for (int d = 0; d < 600; d++) {
            int frames = run(level, d, this::hero);
            if (frames < 0) { failed.append(" ").append(d).append(" (").append(ended).append(")"); continue; }
            best = Math.min(best, frames);
            worst = Math.max(worst, frames);
        }
        setLonger(false);
        assertEquals("", failed.toString(), "longer=" + longer);
        System.out.printf(Locale.ROOT, "LODGE ROUTE longer=%s: %.2f to %.2f s%n", longer, best * STEP, worst * STEP);
        return new float[]{best * STEP, worst * STEP};
    }

    @Sweep
    @Test void theRoomIsPassedFromEveryStart() {
        assertAll(() -> assertArrayEquals(new float[]{10.17f, 16.17f}, fromEveryStart(false), PIN_MARGIN), () -> assertArrayEquals(new float[]{10.30f, 16.30f}, fromEveryStart(true), PIN_MARGIN));
    }

    @Test void thePageIsOnTheWayOut() {
        Level level = inside();
        assertTrue(run(level, 0, this::hero) > 0, ended);
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof Collectable c && !c.isRemoved()), "he walks over it to the portal");
        assertEquals(1 << 9 - 1, h.game().artifacts().pagesMask(), "page 9");
    }

    /** The author, 2027-01-01: a branch must not hang in the air. Each bough begins at the underside of the roof and points down. */
    @Test void everyBoughGrowsOutOfTheRoof() {
        Level level = inside();
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        int boughs = 0;
        for (FallingStone bough : all(level, FallingStone.class)) {
            assertEquals(48, bough.getY(), .01f);
            assertTrue(bough.wood());
            boughs++;
        }
        assertEquals(3, boughs);
    }

    /** Who stands and waits in the middle chamber loses it: the water is there 8.8 s after he leaves the first bank. */
    @Test void whoDawdlesInTheMiddleChamberDrowns() {
        Level level = inside();
        int frames = run(level, 0, l -> script(hop(143, 240), hop(262, 290), hop(300, 340), walkTo(390), waitFor(x -> false)));
        assertTrue(frames < 0 && ended.startsWith("dead"), ended);
        assertTrue(find(level, RisingWater.class).level() < 240, "the water is over his bank");
    }
}
