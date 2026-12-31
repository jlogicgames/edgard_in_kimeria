package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-weir}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271); and the portal of its den in the burrow under the bump (#1008, #1271). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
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
            walkTo(WEIR + 634, l -> stone && shards(l, WEIR, WEIR + 1384)), hop(WEIR + 634, WEIR + 660), hop(LIP, WALL + 6), overLow(last),
            hop(WEIR + 1084, WEIR + 1196), hop(WEIR + 1198, WEIR + 1232), walkTo(WEIR + 1240)); // the two steps before the exit (#974): step A is 112 px, no jump from the floor reaches B
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    /** The swarm whose line begins at {@code lo}. */
    @Sweep
    @Test void weirIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.88f, everyStart("forest-weir", l -> weirHero(l, true, true), false, 18.33f), PIN_MARGIN), () -> assertEquals(12.30f, everyStart("forest-weir", l -> weirHero(l, true, true), true, 18.33f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void weirPassesFromStartZero() {
        assertAll(() -> assertEquals(14.53f, startZero("forest-weir", l -> weirHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(14.95f, startZero("forest-weir", l -> weirHero(l, true, true), true), PIN_MARGIN));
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
            () -> lateDeath("forest-weir", WEIR + 840, l -> weirHero(l, true, true), 10.38f, 13.03f));
    }

    // ---- the portal of forest-weir-den (#1008, #1271): in a burrow under the bump after the stone ----

    private static final String WEIR_DEN = "forest-weir-den";
    /** The tops of the bump, of the floor and of the floor of the hollow; the bump's right end, past which the hollow is open, and the hollow's right wall. */
    private static final float CAP = 288, FLOOR = 304, HOLLOW = 352, LIP = WEIR + 752, WALL = WEIR + 800;

    /** He sees it before he reaches the bump: from where he waits for the stone, short of its shards, the whole portal is in the camera. */
    @Test void theWeirsPortalIsInViewFromShortOfTheStone() {
        Level level = room("forest-weir");
        level.resetCurrentRoom(fresh());
        place(level, SHARDS - SHARDS_STOP - HeroBody.W, FLOOR);
        Vector2 camera = level.player.roomCameraTarget();
        Rectangle portal = level.roomLayout.decoyNamed(WEIR_DEN).rect();
        assertTrue(new Rectangle(camera.x, camera.y, 640, 360).contains(portal), "the portal " + portal + " from the camera at " + camera);
    }

    /** Off the bump into the hollow, then back to the left under it: that is the way in. */
    @Test void droppingIntoTheHollowAndTurningLeftEntersTheWeirsPortal() {
        Level level = room("forest-weir");
        level.resetCurrentRoom(fresh());
        place(level, LIP - HeroBody.W, CAP);
        boolean down = false, in = false;
        for (int f = 0; f < 240 && !in; f++) {
            h.held.clear();
            h.pressed.clear();
            down |= level.player.isOnGround() && feet(level.player.hitboxBounds()) == HOLLOW;
            walk(!down);
            level.update(STEP);
            assertFalse(dead(level), "the hollow kills nobody, frame " + f);
            in = level.atDecoy();
        }
        assertTrue(down && in, "in the portal at " + level.player.hitboxBounds());
    }

    /** The mastered route jumps the hollow: in both settings of the longer-warnings assist he never goes under the floor line or meets the portal. */
    @Test void theMasteredRoutePassesOverThePortal() {
        int[] under = {0};
        for (boolean longer : new boolean[]{false, true}) {
            startZero("forest-weir", l -> {
                Hero route = weirHero(l, true, true);
                return (level, me) -> {
                    route.act(level, me);
                    if (level.atDecoy() || feet(me) > FLOOR + 1) under[0]++;
                };
            }, longer);
        }
        assertEquals(0, under[0], "frames in the hollow or in the portal");
    }

    /**
     * Walks or runs from {@code left} on {@code surface} with one direction held for the whole run and jumps in frame {@code press} (never when it is -1, at
     * every landing when it is -2), the jump key held or let go: the portal never takes him. True when he stood alive on the floor past the hollow.
     */
    private boolean neverEnters(Level level, float left, float surface, boolean right, int press, boolean held) {
        level.resetCurrentRoom(fresh());
        place(level, left, surface);
        level.player.facingRight = right;
        boolean jumped = false, past = false;
        for (int f = 0; f < 240 && !dead(level); f++) {
            h.held.clear();
            h.pressed.clear();
            walk(right);
            if (f == press || press == -2 && level.player.isOnGround()) { jump(); jumped = true; }
            else if (jumped && held) h.held.add(Input.Keys.J);
            level.update(STEP);
            assertFalse(level.atDecoy(), "from " + (left - WEIR) + (right ? " right" : " left") + ", jump in frame " + press + (held ? ", held" : "") + ", frame " + f);
            Rectangle me = level.player.hitboxBounds();
            past |= !dead(level) && level.player.isOnGround() && feet(me) == FLOOR && right(me) > WALL;
        }
        return past;
    }

    /** He drops in and goes on holding right, with no jump, one jump at any moment (from the bump, in the grace past it, in the hollow) or a jump at every landing. */
    @Test void aHeroWhoFallsInAndHoldsRightNeverEntersTheWeirsPortal() {
        Level level = room("forest-weir");
        int past = 0;
        for (int press = -2; press <= 90; press++) for (boolean held : new boolean[]{false, true}) if (neverEnters(level, LIP - HeroBody.W - 4, CAP, true, press, held)) past++;
        assertTrue(past > 0, "some of the jumps carry him past the hollow");
    }

    /** From where he comes back, running either way, and running right from the floor before the bump, the key held: none of these jumps ends in the portal. */
    @Test void noRunningJumpFromTheWayBackOrFromBeforeTheBumpEntersTheWeirsPortal() {
        Level level = room("forest-weir");
        float back = level.roomLayout.decoyNamed(WEIR_DEN).start().x + HeroBody.LEFT;
        int past = 0;
        for (int press = -1; press <= 60; press++) for (boolean held : new boolean[]{false, true}) {
            if (neverEnters(level, back, CAP, true, press, held)) past++;
            neverEnters(level, back, CAP, false, press, held);
            if (neverEnters(level, SHARDS - SHARDS_STOP - HeroBody.W, FLOOR, true, press, held)) past++;
        }
        assertTrue(past > 0, "some of the jumps carry him past the hollow");
    }

    /** From the floor past the hollow, walking left with the key held: he drops in and goes on under the bump into the portal. A direction he chooses, so it is meant. */
    @Test void walkingLeftFromTheFloorPastTheHollowEntersTheWeirsPortal() {
        Level level = room("forest-weir");
        for (float left = WALL; left <= WALL + 24; left += 4) {
            level.resetCurrentRoom(fresh());
            place(level, left, FLOOR);
            level.player.facingRight = false;
            boolean down = false, in = false;
            for (int f = 0; f < 240 && !in; f++) {
                h.held.clear();
                h.pressed.clear();
                walk(false);
                level.update(STEP);
                down |= level.player.isOnGround() && feet(level.player.hitboxBounds()) == HOLLOW;
                assertFalse(dead(level), "from " + (left - WEIR) + ", frame " + f);
                in = level.atDecoy();
            }
            assertTrue(down && in, "from " + (left - WEIR) + ": in the portal through the hollow, at " + level.player.hitboxBounds());
        }
    }

    /**
     * From anywhere in the open part of the hollow, at any moment of the second swarm's way: right on to the floor, short of the swarm, and left back on to the
     * bump, the left key pressed once he is above it. From {@link #CLEAR_OF_THE_LIP} px past the bump's end the key may be held from the jump; nearer, a key held
     * from the jump takes him under the bump.
     */
    @Test void theHollowIsLeftToBothSides() {
        Level level = room("forest-weir");
        for (float left = LIP; left <= WALL - HeroBody.W; left += 2) for (int wait = 0; wait < 90; wait += 9) {
            jumpsOut(level, left, wait, true, false);
            jumpsOut(level, left, wait, false, true);
            if (left >= LIP + CLEAR_OF_THE_LIP) jumpsOut(level, left, wait, false, false);
        }
    }

    private static final float CLEAR_OF_THE_LIP = 8;

    /** One jump out of the hollow from {@code left} after {@code wait} frames; with {@code late} the direction is pressed only once his feet are above the bump. */
    private void jumpsOut(Level level, float left, int wait, boolean right, boolean late) {
        String where = "from " + (left - WEIR) + (right ? " right" : " left") + (late ? " late" : "") + " after " + wait;
        level.resetCurrentRoom(fresh());
        place(level, left, HOLLOW);
        for (int f = 0; f <= wait; f++) level.update(STEP);   // one frame at least: he stands before he can jump
        for (int f = 0; f < 150; f++) {
            h.held.clear();
            h.pressed.clear();
            Rectangle me = level.player.hitboxBounds();
            if ((!late || feet(me) < CAP) && (right ? right(me) < WALL + 12 : right(me) > LIP - 4)) walk(right);
            if (f == 0) jump(); else h.held.add(Input.Keys.J);
            level.update(STEP);
            assertFalse(dead(level) || level.atDecoy(), where + ", frame " + f);
        }
        assertTrue(level.player.isOnGround(), "down " + where);
        assertEquals(right ? FLOOR : CAP, feet(level.player.hitboxBounds()), .01f, where);
    }

    /** The hollow and the niche are harmless for as long as he likes: the second swarm does not come to him. So is the top of the bump, where he comes back. */
    @Test void theHollowAndTheWayBackAreSafeToStandIn() {
        Level level = room("forest-weir");
        float past = level.roomLayout.decoyNamed(WEIR_DEN).rect().x + level.roomLayout.decoyNamed(WEIR_DEN).rect().width + 1;
        for (float left : new float[]{past, LIP - HeroBody.W, LIP, WALL - HeroBody.W}) {
            level.resetCurrentRoom(fresh());
            place(level, left, HOLLOW);
            standsUnhurt(level, HOLLOW, "in the hollow at " + (left - WEIR));
        }
        assertTrue(level.startAtDecoy(WEIR_DEN, fresh()));
        level.roomRipple().clear();
        standsUnhurt(level, CAP, "where he comes back");
    }

    private void standsUnhurt(Level level, float surface, String where) {
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60 * 25; f++) {
            level.update(STEP);
            assertFalse(dead(level) || level.atDecoy(), where + ", frame " + f);
        }
        assertEquals(surface, feet(level.player.hitboxBounds()), .01f, where);
    }
}
