package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The wolf's first room, {@code forest-glade} (#331, D115, D158, D165), through the real map and real Level updates with ordinary controls.
 * World Y grows downward: the floor top is y 304, the trunk (x 3856-3888) and the one-way branch (x 3888-4016) tops y 240 (272 before D167), the
 * exit (x 4448-4464) stands on the floor against the right wall. The wolf spawns at x 4144 (the right end of its range x 3984-4144) facing left; its
 * muzzle is at x 4143 and the hero stands to its left unless a test says otherwise. Hero positions are the frame's x (the 14 px
 * body starts 17 px right of it, D166).
 */
class ForestGladeTest extends Forest3RouteHero {
    private static final float GLADE_X = RoomEdge.x("forest-3", "forest-glade");
    private static final float FLOOR = 304, BRANCH_TOP = 240, TRUNK_LEFT = GLADE_X + 432, TRUNK_RIGHT = GLADE_X + 464;
    private static final int SECOND = 60;
    /** Measured, pinned within 0.1 s: the death at the second thorn root on the mastered pace (the card's retry cost). */
    private static final float SECOND_ROOT_DEATH_S = 8.60f;
    /** Measured, pinned: the bite on a hop down in front of the wolf (D158). */
    private static final float HOP_DEATH_S = 5.85f;
    /** Measured, pinned (D165): the mastered route without and with the assist, and the slowest of its start moments. */
    private static final float MASTERED_S = 13.57f, ASSIST_MASTERED_S = 13.50f, SLOWEST_START_S = 19.17f;
    /** Commit gaps (px, muzzle to the hero's near edge): at the muzzle and at the edge of its box. */
    private static final float AT_MUZZLE = 1, AT_BOX_EDGE = 71;



    private Level level() { return h.room("forest-3", "forest-glade"); }

    private static Wolf wolf(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Wolf w) return w;
        return null;
    }

    private void frame(Level level) { level.update(STEP); h.pressed.clear(); }
    private static boolean alive(Level level) { return !level.player.isGotHit(); }


    private int until(Level level, java.util.function.BooleanSupplier condition, int limit) {
        for (int f = 0; f < limit; f++) {
            if (condition.getAsBoolean()) return f;
            frame(level);
        }
        fail("condition never held in " + limit + " frames");
        return -1;
    }

    /** Stands the hero (body right edge at {@code right}) on the floor, still, facing right. */
    private void place(Level level, float right) {
        level.player.position.set(right - HeroBody.RIGHT, FLOOR - 48);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        h.held.clear();
    }

    /** Stands the hero {@code gap} px from the muzzle of the wolf (which faces left), on its left, and runs until it winds up. */
    private Wolf committed(Level level, float gap) {
        Wolf w = wolf(level);
        place(level, w.jawFrontX() - gap);
        until(level, () -> w.state() == Wolf.State.WINDUP, SECOND * 3);
        return w;
    }

    // ---- the route -------------------------------------------------------------------------------------------------------

    /** The seconds from the start to the exit, or the negative seconds to the hit. */
    private static float signed(WolfRoomRuns.Run run) { return run.out() ? run.seconds() : -run.seconds(); }

    private WolfRoomRuns.Run run(ForestGladeRoute route, Level level, int delay, int afterBay) {
        return WolfRoomRuns.run(h, level, route, delay, afterBay);
    }

    private static final int START_STEP = 6, LAST_START = 720;

    @Test void theMasteredRouteDodgesTheBayedWolfsBiteAndReachesTheExitWithinTwentySeconds() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = level();
            WolfRoomRuns.Run run = run(new ForestGladeRoute(level), level, 0, -1);
            assertTrue(run.out() && run.seconds() <= 20, "reached the exit alive in D19's 20 s (assist " + longer + "): " + run);
            assertEquals(longer ? ASSIST_MASTERED_S : MASTERED_S, run.seconds(), .1f, "the card's mastered time (assist " + longer + ")");
            assertEquals(!longer, run.pounced(), "without the assist it leaps at him as he comes down; with it, never");
            assertEquals(longer ? Wolf.State.LUNGE : Wolf.State.RECOVER, run.killedIn(),
                "the sword: in the recovery from the missed bite, or, with the assist, as the lunge comes");
        }
    }

    @Sweep
    @Test void theMasteredRoutePassesFromEveryStartMomentThroughTwoPatrolsWithAndWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (int delay = 0; delay <= LAST_START; delay += START_STEP) {
                Level level = level();
                WolfRoomRuns.Run run = run(new ForestGladeRoute(level), level, delay, -1);
                assertTrue(run.out() && run.seconds() <= SLOWEST_START_S, "safe whenever he starts: " + delay / 60f + " s, assist " + longer + ": " + run);
                assertNotNull(run.killedIn(), "he finishes it");
            }
        }
    }

    @Test void everyOpenTopOfItsSolidsIsDrawnWithAGroundTopTile() {
        WolfRoomRuns.assertOpenGroundHasTopTiles(h, "forest-glade", 40);
    }

    @Test void theRoutesSwordLeavesItsBody() {
        Level level = level();
        Wolf w = wolf(level);
        run(new ForestGladeRoute(level), level, 0, -1);
        assertEquals(Wolf.State.DEAD, w.state());
        assertTrue(w.isRemains());
    }

    /**
     * A hero who only walks forward and stops on the branch for 0 to 8 s (D165: before it, 17 of the 41 pauses up to 4 s stomped
     * the wolf for free). Without the assist 37 of those 41 and 30 of the 40 longer ones are bitten; with it 5 and 17 (28, 27, 13
     * and 4 before D167 raised the branch to 64 px and moved the trunk).
     */
    @Sweep
    @Test void aHeroWhoWalksForwardAndPausesOnTheBranchStompsItOnlyInItsRecoveryAndIsBittenAsMeasured() throws Exception {
        int[][] pins = {{35, 6, 34, 6}, {20, 21, 17, 23}};   // {bitten, out} up to 4 s, then {bitten, out} past it: without the assist, with it
        for (int assist = 0; assist < 2; assist++) {
            setLonger(assist == 1);
            assertArrayEquals(pins[assist], WolfRoomRuns.sweepWaits(h, "forest-glade", ForestGladeRoute::careless, -1), "assist " + (assist == 1));
        }
    }

    /** The scene D165 answers: he watches until it bays, then walks on within a second. Without the assist he is always bitten. */
    @Sweep
    @Test void aHeroWhoWalksOnAsSoonAsItBaysIsBittenWithoutTheAssistAndPassesWithIt() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (int delay = 0; delay <= LAST_START; delay += 48)
                for (int after = 0; after < 60; after += 6) {
                    Level level = level();
                    WolfRoomRuns.Run run = run(ForestGladeRoute.careless(level, 0), level, delay, after);
                    assertEquals(longer, run.out(), "start " + delay + ", walks on " + after + " frames after the bay: " + run);
                    assertNull(run.killedIn(), "walking forward never kills it");
                }
        }
    }

    @Sweep
    @Test void aHeroWhoJumpsOnTheBranchAndLandsBackOnItIsNeverBitten() {
        WolfRoomRuns.assertAJumpingPerchedHeroIsNeverBitten(h, "forest-glade", TRUNK_RIGHT, GLADE_X + 592, BRANCH_TOP);
    }

    /**
     * A wolf death on a careless pace: a hero who hops down off the branch's end has his jump answered (D158),
     * lands on the floor in front of the wolf and is bitten at 4.2 to 4.5 s, by where he hopped.
     */
    @Test void aHeroWhoHopsDownInFrontOfTheWolfIsBittenWithinSixSeconds() {
        for (float hopAt : new float[]{GLADE_X + 506, GLADE_X + 524, GLADE_X + 536}) {
            Level level = level();
            ForestGladeRoute route = ForestGladeRoute.careless(level, 0);
            boolean hopped = false;
            float seconds = 0;
            for (int f = 0; f < SECOND * 30 && seconds == 0; f++) {
                h.held.clear(); h.pressed.clear();
                route.drive(level, h.held, h.pressed);
                float x = level.player.position.x;
                if (!hopped && x >= hopAt && level.player.isOnGround() && level.player.position.y + 48 <= BRANCH_TOP + 1) {
                    h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); hopped = true;
                }
                level.update(STEP);
                if (!alive(level)) seconds = (f + 1) * STEP;
                assertFalse(level.atRoomExit(), "he is bitten (hop at x " + hopAt + ")");
            }
            assertEquals(HOP_DEATH_S, seconds, .15f, "the retry costs the walk to the trunk and the bite (hop at x " + hopAt + ")");
            assertTrue(seconds <= 6f, "D105: a first meeting's retry is at most 6 s");
        }
    }

    @Test void aHeroWhoWalksStraightIntoTheFirstThornRootIsHitAtTheSoonestWithinSixSeconds() {
        Level level = level();
        for (int f = 0; f < SECOND * 8; f++) {
            h.held.clear();
            h.held.add(Input.Keys.D);
            level.update(STEP);
            if (!alive(level)) {
                assertEquals(.48f, (f + 1) * STEP, .1f, "the leg-hold at the entrance (#975) is the cheapest death of the room");
                assertTrue((f + 1) * STEP <= 6f);
                return;
            }
        }
        fail("a hero who walks straight on passes the root alive");
    }

    /** The most expensive death of the room: the mastered route past the wolf, then straight into the second thorn root. */
    @Test void aHeroWhoWalksStraightIntoTheSecondThornRootAfterTheWolfIsHit() {
        Level level = level();
        float seconds = signed(run(new ForestGladeRoute(level, false), level, 0, -1));
        assertTrue(seconds < 0, "he is hit by the root");
        assertEquals(SECOND_ROOT_DEATH_S, -seconds, .1f, "the retry costs the whole mastered route up to the second root");
        // D105 asks at most 6 s of a first meeting that is not among the first two beats; the wolf is beat 2, so its pocket needs no retry
        // limit, and the root is a known element (a repeat, not a first meeting): its death replays the whole room, under D105's 15 s split rule.
        assertTrue(-seconds < 15f, "a retry that long would be a reason to split the room (D105)");
    }

    // ---- the wolf's answers on its floor ---------------------------------------------------------------------------------

    /** True when the first lunge and bite were over without touching him; he jumps ({@code J}) {@code takeoff} frames after the commit, or never (-1). */
    private boolean jumpClears(boolean longer, float gap, int takeoff) throws Exception {
        setLonger(longer);
        Level level = level();
        Wolf w = committed(level, gap);
        for (int f = 0; f < SECOND * 3; f++) {
            if (f == takeoff) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            frame(level);
            h.held.remove(Input.Keys.J);
            if (!alive(level)) return false;
            if (w.state() == Wolf.State.RECOVER) return true;
        }
        return alive(level);
    }

    /**
     * Since D170 (accepted by the author on 2026-11-30) the jump that clears every commit gap comes 0.2 s after the commit; a quarter
     * second, an answer before it, is too late at the muzzle without the assist.
     */
    @Test void aJumpAFifthOfASecondAfterTheCommitClearsTheLungeFromEveryCommitGapWithAndWithoutTheAssist() throws Exception {
        int takeoff = SECOND / 5;
        for (boolean longer : new boolean[]{false, true})
            for (float gap = AT_MUZZLE; gap <= AT_BOX_EDGE + 1; gap += 1)
                assertTrue(jumpClears(longer, gap, takeoff), "the jump clears the lunge from a gap of " + gap + " px (assist " + longer + ")");
        assertFalse(jumpClears(false, AT_MUZZLE, SECOND / 4), "a quarter second after the commit is late at the muzzle");
        assertTrue(jumpClears(true, AT_MUZZLE, SECOND / 4), "not with the assist");
    }

    @Test void standingStillOrJumpingNeverIsBittenWhateverTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true})
            for (float gap : new float[]{AT_MUZZLE, 40, AT_BOX_EDGE})
                assertFalse(jumpClears(longer, gap, -1), "a hero who stays put is bitten (gap " + gap + ", assist " + longer + ")");
    }

    /**
     * He runs from the commit, left, for the trunk (its foot 12 to 19 px past the wolf's recoil) to jump on to its top. Without the
     * assist the jaws outreach him by 13 px (D115, D166); since D170 they catch him with the assist too, which until then let him
     * reach the trunk.
     */
    private boolean runnerBitten(boolean longer, float gap) throws Exception {
        setLonger(longer);
        Level level = level();
        Wolf w = committed(level, gap);
        boolean up = false;
        for (int f = 0; f < SECOND * 8; f++) {
            Rectangle b = level.player.hitboxBounds();
            h.held.clear();
            if (!up) {
                h.held.add(Input.Keys.A);
                if (level.player.isOnGround() && b.x <= TRUNK_RIGHT + 9) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
                up = !level.player.isOnGround() && b.y + b.height < FLOOR - 4 && b.x <= TRUNK_RIGHT + 9 && f > SECOND / 2;
            } else h.held.add(Input.Keys.A);
            frame(level);
            if (!alive(level)) return true;
        }
        return false;
    }

    /** The trunk's top stays a refuge: a hero standing on it, at the branch's height, is never bitten, with or without the assist. */
    @Test void aHeroStandingOnTheTrunkTopIsNeverBitten() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = level();
            float top = BRANCH_TOP;
            level.player.position.set((TRUNK_LEFT + TRUNK_RIGHT) / 2 - HeroBody.CENTRE, top - 48);
            level.player.velocity().setZero();
            h.held.clear();
            for (int f = 0; f < SECOND * 30; f++) {
                frame(level);
                assertTrue(alive(level), "bitten on the trunk at frame " + f + ", assist " + longer);
            }
            Rectangle b = level.player.hitboxBounds();
            assertEquals(top, b.y + b.height, 1f, "he stayed on its top");
        }
    }

    @Test void aRunnerIsBittenBeforeTheTrunkWithAndWithoutTheAssist() throws Exception {
        assertTrue(runnerBitten(false, AT_BOX_EDGE), "outrunning is not an answer without the assist");
        assertTrue(runnerBitten(true, AT_BOX_EDGE), "nor, since D170, with it");
    }

    private void swing(Level level) { h.held.add(Input.Keys.K); h.pressed.add(Input.Keys.K); frame(level); h.held.remove(Input.Keys.K); }

    /**
     * With the assist there is no jump back (D158): a swing begun in the wind-up is still live when the jaws arrive. Since D170
     * (accepted by the author on 2026-11-30) it is pressed a quarter second after the commit; half a second, the press of before it,
     * is a bite.
     */
    @Test void withTheAssistASwingAsItComesKillsItAndNothingBitesHim() throws Exception {
        setLonger(true);
        for (int press : new int[]{SECOND / 4, SECOND / 2}) {
            Level level = level();
            Wolf w = committed(level, AT_BOX_EDGE - 1);
            for (int f = 0; f < press; f++) frame(level);
            swing(level);
            for (int f = 0; f < SECOND * 2; f++) frame(level);
            assertEquals(press == SECOND / 4, alive(level) && w.isDefeated(), "pressed " + press + " frames after the commit");
        }
    }

    /** Without it, a swing at the wind-up makes it hop back; he steps in while it recovers and the next swing kills it. */
    @Test void aSwingAtItsWindUpMakesItHopBackAndTheNextOneInItsRecoveryKillsIt() {
        Level level = level();
        Wolf w = committed(level, AT_BOX_EDGE - 1);
        swing(level);
        until(level, () -> w.state() == Wolf.State.RECOVER, SECOND);
        until(level, () -> !level.player.isSwinging(), SECOND);
        float front = w.jawFrontX();
        h.held.add(Input.Keys.D);
        until(level, () -> level.player.hitboxBounds().x + level.player.hitboxBounds().width >= front - 8, SECOND * 2);
        h.held.clear();
        swing(level);
        for (int f = 0; f < Math.round(com.jlogicsoftware.kimeria.entity.player.Player.ATTACK_WINDUP_SECONDS / STEP) + 3; f++) frame(level);
        assertTrue(w.isDefeated(), "it died to the second swing");
        assertTrue(alive(level));
    }

    // ---- refuges and the wolf's reach ------------------------------------------------------------------------------------

    private boolean everCommitted(Level level, int frames) {
        Wolf w = wolf(level);
        for (int f = 0; f < frames; f++) {
            level.player.velocity().setZero();
            frame(level);
            if (w.isCommitted() || !alive(level)) return true;
        }
        return false;
    }

    /** The knot: the second root stands past the box the wolf at its range end commits to, inside its lunge: one who runs on past a live wolf meets both. */
    @Test void theSecondThornRootStandsInsideItsLungeFromTheRangeEnd() {
        Level level = level();
        Wolf w = wolf(level);
        w.position.x = w.rangePos();
        w.facingRight = true;
        float end = w.jawFrontX() + Wolf.LUNGE_REACH;
        ThornTrap second = level.objects.stream().filter(ThornTrap.class::isInstance).map(ThornTrap.class::cast)
            .filter(t -> t.getX() == GLADE_X + 864).findFirst().orElseThrow();
        assertTrue(second.getX() + second.size.x < end, "its footprint (x " + second.getX() + ") lies before x " + end);
    }

    @Test void theBranchAndTheTrunkTopAreRefugesTheWolfNeverCommitsTo() {
        float[][] spots = {{GLADE_X + 472, BRANCH_TOP}, {GLADE_X + 536, BRANCH_TOP}, {GLADE_X + 568, BRANCH_TOP}, {GLADE_X + 588, BRANCH_TOP}, {(TRUNK_LEFT + TRUNK_RIGHT) / 2, BRANCH_TOP}};
        for (float[] spot : spots) {
            Level level = level();
            level.player.position.set(spot[0] - HeroBody.CENTRE, spot[1] - 48);
            level.player.velocity().setZero();
            assertFalse(everCommitted(level, SECOND * 12), "a hero standing on top at x " + spot[0] + ", y " + spot[1] + " is out of its reach for a whole patrol");
        }
    }

    /** The trunk's face cuts its sight at eye height: a hero on the trunk's top, or on the floor before it, is neither seen nor heard from its patrol. */
    @Test void theTrunkHidesAHeroOnItsTopAndOnTheFloorBeforeItFromTheWolfForAWholePatrol() {
        float[] bodyRights = {(TRUNK_LEFT + TRUNK_RIGHT) / 2 + HeroBody.HALF, TRUNK_LEFT - 6};   // on the trunk's top; on the floor at its left face
        for (int spot = 0; spot < bodyRights.length; spot++) {
            Level level = level();
            Wolf w = wolf(level);
            if (spot == 0) level.player.position.set(bodyRights[0] - HeroBody.RIGHT, BRANCH_TOP - 48);
            else place(level, bodyRights[1]);
            level.player.velocity().setZero();
            for (int f = 0; f < SECOND * 12; f++) {
                level.player.velocity().setZero();
                frame(level);
                assertTrue(w.state() == Wolf.State.TROT || w.state() == Wolf.State.SNIFF, "it never noticed him behind the trunk (spot " + spot + "): " + w.state());
            }
        }
    }

    @Test void theFloorBeyondItsReachIsSafeAndTheFloorInItIsNot() {
        Level safe = level();
        place(safe, GLADE_X + 840 + HeroBody.W + 2);   // the body's left edge at 4266, past the commit box of the wolf at its range end (x 4263)
        assertFalse(everCommitted(safe, SECOND * 12), "x 4264 and on is out of its reach");
        Level inside = level();
        place(inside, GLADE_X + 736 + 11);
        assertTrue(everCommitted(inside, SECOND * 12), "the floor from x 4160, past the branch, is in its reach");
    }

    // ---- the exit is always reachable --------------------------------------------------------------------------------------

    @Test void aHeroWhoWaitsOnTheBranchForTheWolfToGiveUpIsNeverStuckAndItTrotsOnItsPatrol() {
        Level level = level();
        level.player.position.set(GLADE_X + 552 - HeroBody.CENTRE, BRANCH_TOP - 48);
        level.player.velocity().setZero();
        Wolf w = wolf(level);
        boolean bayed = false, gaveUp = false;
        for (int f = 0; f < SECOND * 12; f++) {
            level.player.velocity().setZero();
            frame(level);
            bayed |= w.state() == Wolf.State.BAY;
            gaveUp |= bayed && w.state() == Wolf.State.TROT;
            assertTrue(alive(level));
        }
        assertTrue(bayed && gaveUp, "it stands back and bays, gives up and trots off; he may drop to the floor whenever he likes");
    }

    // -- the scripted hero who looks before he acts, from every start (D271, D272) --

    /** Of {@link #SAMPLE} starts, how many let a hero run past the glade's live wolf. */
    private static final int GLADE_PAST_THE_WOLF = 81;

    @Sweep
    @Test void gladeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.37f, everyStart("forest-glade", l -> walker(new ForestGladeRoute(l)), false, 19.17f), PIN_MARGIN), () -> assertEquals(13.30f, everyStart("forest-glade", l -> walker(new ForestGladeRoute(l)), true, 19.10f), PIN_MARGIN));
    }

    @Test void theGladeIsPassedInItsBeatTime() {
        assertAll(() -> assertEquals(13.57f, startZero("forest-glade", l -> walker(new ForestGladeRoute(l)), false), PIN_MARGIN), () -> assertEquals(13.50f, startZero("forest-glade", l -> walker(new ForestGladeRoute(l)), true), PIN_MARGIN));
    }

    @Test void theGladeAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-glade", l -> walker(new ForestGladeRoute(l)));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void theGladeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.unhurdled(l, true, false))), "no jump over the leg-hold"),
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.unhurdled(l, false, true))), "no jump over the log: he stands against it"),
            () -> { for (float at = GLADE_X + 774; at <= GLADE_X + 802; at += 4) { float off = at; assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.hasty(l, off))), "the stake jumped at a run from " + off + ": on under the stone"); } },
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(new ForestGladeRoute(l, false))), "no jump over the stake"),
            () -> assertEquals(GLADE_PAST_THE_WOLF, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.careless(l, 0))), 3, "the wolf run past alive: about a quarter of the starts find it trotting away"));
    }

    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-glade"); }

    /** Each danger of #1105 not answered, the rest of the route as it is: he walks on through it, in both settings of the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        assertAll(
            () -> passesFrom("forest-glade", "no leap over the fungus", l -> walker(new ForestGladeRoute(l).leavesOut(0)), 0, 0),
            () -> passesFrom("forest-glade", "no leap over the new roots behind it", l -> walker(new ForestGladeRoute(l).leavesOut(1)), 0, 0),
            () -> passesFrom("forest-glade", "no look at the swarm", l -> walker(new ForestGladeRoute(l).blindToSwarms()), 282, 282));
    }

    /** What a death costs him late in the room (D105): the fungus, the last roots. */
    @Sweep
    @Test void theLateDeathsComeAtTheCardsTimes() {
        assertAll(
            () -> lateDeath("forest-glade", l -> walker(new ForestGladeRoute(l).leavesOut(0)), 10.72f, 16.32f),
            () -> lateDeath("forest-glade", l -> walker(new ForestGladeRoute(l).leavesOut(1)), 12.85f, 18.45f));
    }
}
