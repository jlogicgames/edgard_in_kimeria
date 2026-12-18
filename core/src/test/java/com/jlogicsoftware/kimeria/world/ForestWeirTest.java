package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-weir}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271); and the portal of its den (#1008). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWeirTest extends Forest2CaveRouteHero {
    @Test void weirAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-weir", l -> weirHero(l, true, true));
        assertEquals(5, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    // -- forest-weir --

    private static final float WEIR = RoomEdge.x("forest-2", "forest-weir"), SWARM_LO = WEIR + 460, SWARM_HI = WEIR + 524, SHARDS = WEIR + 552;

    /** The weir hero: {@code swarm} he jumps off the step only when the swarm leaves him a place to land, {@code stone} he stops short of the shards. */
    private Hero weirHero(Level start, boolean swarm, boolean stone) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = swarm(start, WEIR + 460), first = swarm(start, WEIR + 104), last = swarm(start, WEIR + 840);
        Watch watch = new Watch();
        Predicate<Level> clear = l -> !swarm || watch.in(.75f, MosquitoSwarm.SPEED, SWARM_LO, SWARM_HI) < WEIR + 508 && watch.in(1.7f, MosquitoSwarm.SPEED, SWARM_LO, SWARM_HI) < WEIR + 508;
        Hero route = script(
            overLow(first), hop(WEIR + 284, WEIR + 308), walkTo(WEIR + 382), hop(swarm ? WEIR + 446 : WEIR + 382, stone ? SHARDS - 5 : WEIR + 1384, clear),
            walkTo(WEIR + 666, l -> stone && shards(l, WEIR, WEIR + 1384)), hop(WEIR + 666, WEIR + 692), overLow(last),
            hop(WEIR + 1084, WEIR + 1196), hop(WEIR + 1198, WEIR + 1232), walkTo(WEIR + 1240)); // the two steps before the exit (#974): step A is 112 px, no jump from the floor reaches B
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    /** The swarm whose line begins at {@code lo}. */
    @Sweep
    @Test void weirIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.38f, everyStart("forest-weir", l -> weirHero(l, true, true), false, 18.33f), PIN_MARGIN), () -> assertEquals(11.80f, everyStart("forest-weir", l -> weirHero(l, true, true), true, 18.33f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void weirPassesFromStartZero() {
        assertAll(() -> assertEquals(14.45f, startZero("forest-weir", l -> weirHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(14.45f, startZero("forest-weir", l -> weirHero(l, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theWeirKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-weir", l -> weirHero(l, true, false)), "no stop for the stone"),
            () -> assertTrue(goodOfSample("forest-weir", l -> weirHero(l, false, true)) < SAMPLE / 4, "a stop for the stone, with no look at the swarm"),
            () -> assertEquals(0, goodOfSample("forest-weir", level0 -> script(overLow(swarm(level0, WEIR + 104)), hop(WEIR + 284, WEIR + 308), walkTo(WEIR + 1264, level -> shards(level, WEIR, WEIR + 1384)))), "the stone waited out on foot: the swarm crawls on to the one who stands"));
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-weir"); }

    /** Each danger of #1105 not answered, the rest of the route as it is, in both settings of the longer-warnings assist (D303): the two low swarms
     * walked into, the two roots under the jump over the old swarm walked through. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-weir", WEIR + 104, l -> weirHero(l, true, true), 0, 0),
            () -> unanswered("forest-weir", WEIR + 840, l -> weirHero(l, true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route that leaves one of them out dies there this long after setting off, at once and at the latest start. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-weir", WEIR + 104, l -> weirHero(l, true, true), 0.67f, 0.92f),
            () -> lateDeath("forest-weir", WEIR + 840, l -> weirHero(l, true, true), 9.97f, 12.42f));
    }

    // ---- the portal of forest-weir-den (#1008): three one-way ledges over the entrance, none on the route ----

    private Level weirWithoutMonsters() {
        Level level = room("forest-weir");
        level.objects.removeIf(Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheWeirsEntranceFloorEntersItsPortal() {
        Level level = weirWithoutMonsters();
        for (float x = WEIR + 24; x <= WEIR + 148; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(Enemy.class::isInstance);
            assertFalse(entersThePortal(level, WEIR + 24, 304, x, true), "a jump from the start floor at " + x);
        }
    }

    @Test void theWeirsPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = weirWithoutMonsters();
        Rectangle portal = level.roomLayout.decoyNamed("forest-weir-den").rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);   // the control: on the top ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theWeirsPortalCanBeClimbedToOnPurpose() {
        Level level = weirWithoutMonsters();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, WEIR + 33, 304), "three hops up the stacked ledges from the floor");
    }

    /** The mastered route never stands on one of the three ledges: from start 0 his feet are on none of their tops, in both settings of the longer-warnings assist. */
    @Test void theMasteredRouteNeverTouchesTheStack() {
        int[] onTheStack = {0};
        for (boolean longer : new boolean[]{false, true}) {
            startZero("forest-weir", l -> {
                Hero route = weirHero(l, true, true);
                return (level, me) -> {
                    route.act(level, me);
                    float feet = me.y + me.height;
                    if (me.x < WEIR + 144 && me.x + me.width > WEIR + 16 && level.player.isOnGround() && (Math.abs(feet - 232) < 1 || Math.abs(feet - 160) < 1 || Math.abs(feet - 88) < 1)) onTheStack[0]++;
                };
            }, longer);
        }
        assertEquals(0, onTheStack[0], "frames on a ledge of the stack");
    }
}
