package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-1-hive-cave}, the side room of {@code forest-1-hive} (#1008, #960, {@code docs/FOREST_CAVES_DRAFTS.md}): a hard cave of forest-1 with one coin on a ledge over a swarm's
 * lane, through the real shipped map and real Level updates, one frame at a time. The figures on its card come from here.
 */
class Forest1HiveCaveTest extends Forest3CaveRoom {

    private static final String HIVE = "forest-1-hive", CAVE = "forest-1-hive-cave";
    /** The learned route from the entrance to the exit, s, with its waits; a cave may run to 20 s. */
    private static final float ROUTE_S = 7.62f, COIN_ROUTE_S = 10.27f;

    @Override protected Level room(String room) { return h.room("forest-1", room); }

    private Level cave() { return cave(HIVE, CAVE); }

    private int frames(Level level, CaveHero hero) {
        for (int f = 1; f < 60 * 40; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), "hit at frame " + f + " at " + level.player.position);
            if (level.atRoomExit()) return f;
        }
        return fail("never left");
    }

    private boolean coinTaken(Level level) {
        return level.objects.stream().noneMatch(o -> o instanceof Collectable c && !c.isRemoved());
    }

    @Test void theLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay++) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestHiveCaveRoute.out(level, delay, null), 60 * 40), "delay " + delay);
            assertFalse(coinTaken(level), "the learned way leaves the coin, delay " + delay);
        }
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        float seconds = frames(level, ForestHiveCaveRoute.out(level, 0, null)) * STEP;
        System.out.printf(Locale.ROOT, "forest-1 hive cave, the learned route: %.2f s%n", seconds);
        assertEquals(ROUTE_S, seconds, 0.1f);
        assertTrue(seconds <= 20, "a long cave replayed again is the wrong kind of hard: " + seconds);
    }

    @Test void theErrandForTheCoinTakesItAndLeavesFromAnyStart() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 3) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestHiveCaveRoute.withTheCoin(level, delay, null), 60 * 40), "delay " + delay);
            assertTrue(coinTaken(level), "the coin is his, delay " + delay);
        }
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        float seconds = frames(level, ForestHiveCaveRoute.withTheCoin(level, 0, null)) * STEP;
        System.out.printf(Locale.ROOT, "forest-1 hive cave, the errand for the coin: %.2f s%n", seconds);
        assertEquals(COIN_ROUTE_S, seconds, 0.1f);
    }

    @Test void theCoinIsKeptOnceHeIsOutAndAFallBackInTheHiveKeepsIt() {
        Level level = cave();
        int before = level.keptPickups().size();
        assertEquals(End.OUT, play(level, ForestHiveCaveRoute.withTheCoin(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(HIVE, level.currentRoomName());
        assertEquals(before + 1, level.keptPickups().size(), "the coin is kept once he is out");
        level.resetCurrentRoom(fresh());
        assertEquals(before + 1, level.keptPickups().size(), "and a death in the hive keeps it");
    }

    @Test void theCaveHoldsOneCoinAndNothingElseToTake() {
        Level level = cave();
        assertEquals(1, level.objects.stream().filter(Collectable.class::isInstance).count(), "one coin");
    }

    @Test void aHeroWhoWalksOnIsCaughtBeforeTheTuft() {
        Level level = cave();
        End end = play(level, ForestHiveCaveRoute.walker(level, 0), 60 * 20);
        assertTrue(end == End.HIT || end == End.STILL_THERE, "the first swarm or bat catches him: " + end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x < 260, "no further than the tuft, at " + level.player.position);
    }

    @Sweep
    @Test void aboutFiveInTenImpreciseTriesLeaveTheHiveCave() {
        Level level = cave();
        assertShareNear(55, level, ForestHiveCaveRoute::out, ForestHiveCaveRoute.TIMED, "hive cave");
    }

    @Test void theWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave();
        assertEquals(End.OUT, play(level, ForestHiveCaveRoute.out(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, HIVE);
        Level again = room(HIVE);
        assertTrue(again.startAtDecoy(CAVE, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, HIVE);
    }

    private Level hiveRoom() {
        Level level = room(HIVE);
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheHivesStartFloorEntersItsPortal() {
        Level level = hiveRoom();
        for (float x = 56; x <= 180; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, 56, 304, x), "a jump from the start floor at " + x);
        }
    }

    @Test void theHivesPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = hiveRoom();
        Rectangle portal = level.roomLayout.decoyNamed(CAVE).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theHivesPortalCanBeClimbedToOnPurpose() {
        Level level = hiveRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, 49, 304), "three hops up the stacked ledges from the floor");
    }
}
