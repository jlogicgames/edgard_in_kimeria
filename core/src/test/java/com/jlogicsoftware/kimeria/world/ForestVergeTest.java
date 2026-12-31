package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-verge}: a scripted hero who looks before he acts passes it with no charge from every start, with and without the longer-warnings assist, and the wrong answers to its knot die (#952, D220, D271). Its decoy portal hangs over the last pit: it takes him to the verge den only by the way back over two ledges (#960, #1257). Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestVergeTest extends Forest2CaveRouteHero {
    @Test void vergeAsksForItsJumps() {
        int[] j = jumpsAndChain("forest-verge", l -> vergeHero(l, true, true, true, true));
        assertEquals(6, j[0], "jumps of the mastered route (D271)");
        assertEquals(3, j[1], "the chain of required jumps beside a threat (D271): the false fungus, the two steps");
    }

    // -- forest-verge --

    private static final float VERGE = RoomEdge.x("forest-2", "forest-verge"), CLOUD_LO = VERGE + 460, CLOUD_HI = VERGE + 530, HOLD = Float.MAX_VALUE;

    /** The verge hero: {@code draws} he draws the first stone from outside the swarm's line, {@code hops} he jumps the swarm, {@code calm} he waits for the lance root, {@code second} he draws the second stone from the lip. He holds right through every jump of the mound (#999). */
    private Hero vergeHero(Level start, boolean draws, boolean hops, boolean calm, boolean second) {
        return vergeHero(start, draws, hops, calm, second, walkTo(VERGE + 1312));
    }

    /** As above, with the steps he takes once he has crossed the last pit. */
    private Hero vergeHero(Level start, boolean draws, boolean hops, boolean calm, boolean second, Step... afterThePit) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = swarm(start, CLOUD_LO);
        LanceRoot root = find(start, LanceRoot.class);
        Watch watch = new Watch();
        FallingStone[] stones = new FallingStone[2];
        for (var o : start.objects) if (o instanceof FallingStone s) stones[s.shardBounds().x < VERGE + 692 ? 0 : 1] = s;
        Predicate<Level> away = l -> watch.in(.1f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI) > VERGE + 472;
        Step draw = (l, me) -> {
            if (!draws || stones[0].isSpent()) return true;
            if (!stones[0].shadowVisible()) walk(right(me) < VERGE + 444 || away.test(l));
            else if (right(me) > VERGE + 444) walk(false);
            return false;
        };
        Predicate<Level> opens = l -> { float at = watch.in(.3f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI), land = watch.in(.88f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI); return at < VERGE + 506 && land < VERGE + 506; };
        Step clear = waitFor(l -> !calm || root.currentPhase() == LanceRoot.Phase.CALM);
        List<Step> steps = new ArrayList<>(List.of(
            over(VERGE + 128, VERGE + 90, VERGE + 204, l -> true), // the false fungus (#1105, D303)
            hop(VERGE + 212, HOLD), hop(VERGE + 320, HOLD), // the two steps of the entrance (#974, #999): each its own jump, the key held in the air
            draw, walkTo(VERGE + 452), hops ? hop(VERGE + 452, draws ? VERGE + 560 : VERGE + 1384, opens) : walkTo(VERGE + 560),
            calm ? walkTo(VERGE + 576) : walkTo(VERGE + 560), clear,
            hop(VERGE + 632, VERGE + 728), leap(VERGE + 960, VERGE + 960), // the tuft of #1105 (D303)
            hop(VERGE + 1060, VERGE + 1164, l -> !second || stones[1].isSpent())));
        steps.addAll(List.of(afterThePit));
        Hero route = script(steps.toArray(Step[]::new));
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    @Sweep
    @Test void vergeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.80f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), false, 16.42f), PIN_MARGIN), () -> assertEquals(13.63f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), true, 17.23f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void vergePassesFromStartZero() {
        assertAll(() -> assertEquals(13.07f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(13.65f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theVergeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, false, true, false, true)), "no stop for the first stone"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, false, true, true)), "the swarm not jumped"),
            () -> assertTrue(goodOfSample("forest-verge", l -> vergeHero(l, true, true, false, true)) < SAMPLE / 3, "no look at the root"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, true, true, false)), "no stop for the second stone"));
    }

    /** Each new answer of #1105 (D303) left out, the rest of the route as it is: the jump over the false fungus, over the tuft;
     *  in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> unanswered("forest-verge", VERGE + 128, l -> vergeHero(l, true, true, true, true), 0, 0),
            () -> unanswered("forest-verge", VERGE + 960, l -> vergeHero(l, true, true, true, true), 0, 0));
    }

    /** What a death at the new dangers costs (D105): the route that leaves the tuft out dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-verge", VERGE + 960, l -> vergeHero(l, true, true, true, true), 9.20f, 12.50f));
    }

    /** #999 (D271): the first step of the entrance mound (x 256-368, 16 px) is wider than a running jump carries, so a hero who holds right and jumps at its foot lands on it and not on
     *  the second step or beyond, whatever the take-off in the 96 px before the foot, from rest and from a run, the jump key held through the flight or let go at once. */
    @Test void aRunningJumpAtTheMoundsFootLandsOnTheFirstStep() {
        Level level = room("forest-verge");
        float foot = VERGE + 256, second = VERGE + 368, farthest = 0;
        int landings = 0;
        for (float takeOff = foot - 96; takeOff <= foot; takeOff += 1) for (boolean run : new boolean[]{false, true}) for (boolean held : new boolean[]{false, true}) {
            level.resetCurrentRoom(fresh());
            level.player.position.set((run ? takeOff - 40 : takeOff) - HeroBody.RIGHT, 304 - HeroBody.FEET);
            level.player.velocity().setZero();
            boolean jumped = false;
            for (int f = 0; f < 200; f++) {
                h.held.clear(); h.pressed.clear();
                h.held.add(Input.Keys.D);
                if (!jumped && level.player.hitboxBounds().x + level.player.hitboxBounds().width >= takeOff) { jumped = true; h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
                else if (jumped && held && f < 190) h.held.add(Input.Keys.J);
                level.update(STEP);
                var body = level.player.hitboxBounds();
                if (jumped && !level.player.isOnGround()) continue;
                if (jumped && f > 5) {
                    float front = body.x + body.width, feet = body.y + body.height;
                    farthest = Math.max(farthest, front);
                    landings++;
                    assertTrue(feet == 288 || feet == 304, "landed on the first step or short of it, feet " + feet + " from a take-off at " + takeOff + (run ? " running" : " from rest"));
                    assertTrue(front < second, "front " + front + " short of the second step at " + second + " from a take-off at " + takeOff);
                    break;
                }
            }
        }
        assertEquals(97 * 4, landings, "every take-off landed");
        System.out.println("PROBE the farthest front of a jump at the mound's foot: " + (farthest - VERGE) + ", the second step at " + (second - VERGE));
    }

    // -- the way back to the portal over the last pit (#1257) --

    /** The first ledge of the way back and the last pit, room x; the tops of the floor and of the two ledges. */
    private static final float LEDGE_LEFT = VERGE + 1200, LEDGE_RIGHT = VERGE + 1264, PIT_LEFT = VERGE + 1072, PIT_RIGHT = VERGE + 1136;
    private static final float FLOOR = 304, LEDGE = 240, PORTAL_LEDGE = 176;
    /** Where the scripted hero takes off from the first ledge: his body's left edge. */
    private static final float JUMP_BACK = VERGE + 1212;

    /** The hero of the mastered route who turns round after the last pit: up from the floor on to the first ledge, then back to the left. */
    @Test void theWayBackEntersTheVergesPortal() {
        Level level = room("forest-verge");
        level.rangedStock.restore(0);
        level.resetCurrentRoom(fresh());
        boolean[] up = {false}, jumped = {false};
        Hero hero = vergeHero(level, true, true, true, true,
            walkTo(VERGE + 1240),
            (l, me) -> {
                if (l.player.isOnGround() && feet(me) == LEDGE) return true;
                if (l.player.isOnGround() && !up[0]) { jump(); up[0] = true; }
                return false;
            },
            (l, me) -> {
                if (!jumped[0] && me.x > JUMP_BACK) { walk(false); return false; }
                if (!jumped[0]) { jump(); jumped[0] = true; }
                walk(false);
                return false;
            });
        boolean entered = false;
        for (int f = 0; f < 60 * 25 && !entered; f++) {
            frame(level, hero);
            assertFalse(dead(level), "the way back costs nothing when it is taken well, frame " + f);
            entered = level.atDecoy();
        }
        assertTrue(entered, "in the portal at " + level.player.hitboxBounds());
        assertTrue(jumped[0], "by the jump from the first ledge");
    }

    /** The mastered route leaps the last pit under the second ledge: it never stands on it or meets the portal. */
    @Test void theMasteredRoutePassesUnderThePortal() {
        Level level = room("forest-verge");
        level.rangedStock.restore(0);
        level.resetCurrentRoom(fresh());
        Hero hero = vergeHero(level, true, true, true, true);
        boolean out = false;
        for (int f = 0; f < 60 * 20 && !out; f++) {
            frame(level, hero);
            out = level.atRoomExit() || level.player.getState() == Player.State.DISAPPEARING;
            assertFalse(level.atDecoy(), "frame " + f);
            assertFalse(level.player.isOnGround() && feet(level.player.hitboxBounds()) <= LEDGE, "on a ledge in frame " + f);
        }
        assertTrue(out, "at " + level.player.position);
    }

    /** The room with the second stone already down, as it is for a hero who has crossed the last pit: he drew it from the lip and waited. */
    private void stoneDrawn(Level level) {
        level.resetCurrentRoom(fresh());
        FallingStone second = null;
        for (var o : level.objects) if (o instanceof FallingStone s && s.shardBounds().x >= VERGE + 692) second = s;
        place(level, VERGE + 1060 - HeroBody.W, FLOOR);
        for (int f = 0; f < 600 && !second.isSpent(); f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); }
        assertTrue(second.isSpent() && !dead(level), "the second stone drawn from the lip");
    }

    /** Every take-off of the near side of the last pit, from the lip and in the grace past it, from rest and from a run, the jump key held or let go. */
    @Test void noTakeOffFromTheNearSideReachesThePortalOrItsLedge() {
        Level level = room("forest-verge");
        int crossed = 0, jumps = 0;
        for (float takeOff = VERGE + 1030; takeOff <= PIT_LEFT + 46; takeOff += 1) for (boolean run : new boolean[]{false, true}) for (boolean held : new boolean[]{false, true}) {
            if (!run && takeOff - HeroBody.W >= PIT_LEFT) continue; // nothing to stand on: only a run carries him past the lip
            stoneDrawn(level);
            place(level, (run ? takeOff - 40 : takeOff) - HeroBody.W, FLOOR);
            boolean jumped = false;
            for (int f = 0; f < 200; f++) {
                h.held.clear(); h.pressed.clear();
                walk(true);
                Rectangle body = level.player.hitboxBounds();
                if (!jumped && right(body) >= takeOff && level.player.isOnGround()) { jump(); jumped = true; jumps++; }
                else if (jumped && held) h.held.add(Input.Keys.J);
                level.update(STEP);
                body = level.player.hitboxBounds();
                String at = "take-off " + (takeOff - VERGE) + (run ? " running" : " from rest") + (held ? ", held" : "");
                assertFalse(level.atDecoy(), at);
                if (level.player.isOnGround()) assertTrue(feet(body) >= FLOOR - .01f, at + ": stands on a ledge, feet " + feet(body));
                if (dead(level) || jumped && f > 5 && level.player.isOnGround()) break;
            }
            if (!dead(level) && level.player.hitboxBounds().x >= PIT_RIGHT - HeroBody.W) crossed++;
        }
        assertTrue(crossed > 100, "the take-offs are real ones, over the pit: " + crossed + " of " + jumps);
    }

    private enum Jumped { PORTAL, PORTAL_LEDGE, LEDGE_AGAIN, FLOOR, PIT }

    /** From rest on the first ledge, the body's left edge at {@code from}: a jump to the left, the direction let go after {@code heldFrames}. */
    private Jumped jumpBack(Level level, float from, int heldFrames) {
        place(level, from, LEDGE);
        level.player.facingRight = false;
        for (int f = 0; f < 200; f++) {
            h.held.clear(); h.pressed.clear();
            if (f == 0) jump();
            if (f < heldFrames) walk(false);
            level.update(STEP);
            if (level.atDecoy()) return Jumped.PORTAL;
            if (dead(level) || level.player.hitboxBounds().y > level.ground.bounds().height) return Jumped.PIT;
            if (f > 5 && level.player.isOnGround()) {
                float feet = feet(level.player.hitboxBounds());
                if (feet == LEDGE) return Jumped.LEDGE_AGAIN;
                if (feet == PORTAL_LEDGE) { if (f < heldFrames) continue; return Jumped.PORTAL_LEDGE; } // with the key held he walks on into it
                assertEquals(FLOOR, feet, .01f, "from " + (from - VERGE));
                return Jumped.FLOOR;
            }
        }
        return fail("from " + (from - VERGE) + ": neither down nor in the portal, at " + level.player.hitboxBounds());
    }

    /** The take-offs that carry him into the portal with the key held are one stretch of the first ledge; past it, to the right, the same key carries him into the pit, and farther still down on the floor. */
    @Test void theJumpBackHasOneWindow() {
        Level level = room("forest-verge");
        int first = 0, last = 0, landed = 0, pit = 0, pitFirst = 0, pitLast = 0, floor = 0;
        for (int x = (int) (LEDGE_LEFT - HeroBody.W) + 1; x < LEDGE_RIGHT; x++) {
            stoneDrawn(level);
            Jumped end = jumpBack(level, x, 200);
            if (end == Jumped.PORTAL) { if (landed++ == 0) first = x - (int) VERGE; last = x - (int) VERGE; }
            else if (end == Jumped.PIT) { if (pit++ == 0) pitFirst = x - (int) VERGE; pitLast = x - (int) VERGE; }
            else floor++;
        }
        System.out.printf(Locale.ROOT, "WINDOW forest-verge: into the portal from %d to %d (%d), the pit from %d to %d (%d), the floor %d%n", first, last, landed, pitFirst, pitLast, pit, floor);
        assertEquals(last - first + 1, landed, "one stretch");
        assertEquals(pitLast - pitFirst + 1, pit, "one stretch of pit");
        assertTrue(pit > 0 && pitFirst > last, "a take-off too far to the right drops into the pit");
        assertEquals(56, landed, "px of the ledge that reach the portal (the card)");
        assertEquals(17, pit, "px of the ledge that end in the pit (the card)");
    }

    /** A jump let go early comes down unharmed: on the floor past the pit, or back on the ledge he left. */
    @Test void aShortJumpBackLandsUnharmed() {
        Level level = room("forest-verge");
        int floor = 0;
        for (float x = LEDGE_LEFT - HeroBody.W + 1; x < LEDGE_RIGHT; x += 1) for (int held = 0; held <= 12; held += 4) {
            stoneDrawn(level);
            Jumped end = jumpBack(level, x, held);
            assertTrue(end == Jumped.FLOOR || end == Jumped.LEDGE_AGAIN, "from " + (x - VERGE) + " held " + held + " frames: " + end);
            if (end == Jumped.FLOOR) {
                floor++;
                assertTrue(level.player.hitboxBounds().x >= PIT_RIGHT, "on the floor past the pit, at " + level.player.hitboxBounds());
            }
        }
        assertTrue(floor > 0, "some come down on the floor");
    }

    /** The hero sees the portal from the lip, where he waits for the second stone. */
    @Test void thePortalIsInViewFromTheNearLip() {
        Level level = room("forest-verge");
        level.resetCurrentRoom(fresh());
        place(level, VERGE + 1060 - HeroBody.W, FLOOR);
        Vector2 camera = level.player.roomCameraTarget();
        Rectangle portal = level.roomLayout.decoyNamed(DEN).rect();
        assertTrue(portal.x >= PIT_LEFT && portal.x + portal.width <= PIT_RIGHT, "over the last pit: " + portal);
        assertTrue(new Rectangle(camera.x, camera.y, 640, 360).contains(portal), "the portal " + portal + " from the camera at " + camera);
    }

    /** After Continue from the den the second stone hangs again: the way back is still open and the hero passes its column before it falls. */
    @Test void theWayBackIsOpenAfterContinue() {
        Level level = room("forest-verge");
        assertTrue(level.startAtDecoy(DEN, fresh()));
        level.roomRipple().clear();
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        jump();
        for (int f = 0; f < 90; f++) { level.update(STEP); h.held.clear(); h.pressed.clear(); }
        assertEquals(LEDGE, feet(level.player.hitboxBounds()), .01f, "up on to the first ledge from where he came back");
        for (int f = 0; f < 120 && level.player.hitboxBounds().x > JUMP_BACK; f++) { h.held.clear(); walk(false); level.update(STEP); assertFalse(level.atDecoy(), "not from the first ledge"); }
        jump();
        boolean entered = false;
        for (int f = 0; f < 90 && !entered; f++) { walk(false); level.update(STEP); h.pressed.clear(); assertFalse(dead(level), "frame " + f); entered = level.atDecoy(); }
        assertTrue(entered, "at " + level.player.hitboxBounds());
    }

    /** After Continue the second stone hangs again: a jump back let go early comes down in its zone, and it kills a hero who stays there. */
    @Test void afterContinueAShortJumpBackMeetsTheStone() {
        Level level = room("forest-verge");
        assertTrue(level.startAtDecoy(DEN, fresh()));
        level.roomRipple().clear();
        place(level, LEDGE_LEFT, LEDGE);
        level.player.facingRight = false;
        boolean landed = false;
        for (int f = 0; f < 180 && !dead(level); f++) {
            h.held.clear(); h.pressed.clear();
            if (f == 0) jump();
            if (f < 12) walk(false);
            level.update(STEP);
            landed |= f > 5 && level.player.isOnGround() && feet(level.player.hitboxBounds()) == FLOOR;
        }
        assertTrue(landed, "he comes down on the floor first");
        assertTrue(dead(level), "the stone falls on a hero who stays, at " + level.player.hitboxBounds());
    }

    /** The entrance is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntranceIsSafe() { entrancesAreSafe("forest-verge"); }

    /** Every take-off from the entrance to the steps (x 28 to 452), with a running start from the respawn; since #1105 (D303) the false fungus at x 128 stands
     *  in that stretch and a take-off in its zone is the fungus's death, not a way to the portal, so the take-offs past it run from beyond its zone (x 220). */
    @Test void noRunningJumpFromTheVergesRespawnEntersItsPortal() {
        Level level = room("forest-verge");
        for (float x = VERGE + 28; x <= VERGE + 452; x += 2) {
            if (x > VERGE + 110 && x < VERGE + 226) continue;
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, x <= VERGE + 110 ? VERGE + 32 : VERGE + 220, 304, x, true), "a jump at " + x);
        }
    }

    @Test void aJumpRightFromTheDensDecoyStartDoesNotGoBackIn() {
        Level level = room("forest-verge");
        assertTrue(level.startAtDecoy(DEN, fresh()));
        level.roomRipple().clear();
        float start = level.player.position.x + HeroBody.CENTRE;
        for (float x = start; x <= start + 20; x += 2) {
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, start, 304, x, true), "a jump at " + x);
        }
    }
}
