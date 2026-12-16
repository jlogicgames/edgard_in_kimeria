package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The two side-room caves of {@code forest-2} (#960, {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level
 * updates, one frame at a time: {@code forest-burrow-cave}, the snails' stair (page 3 on the far ledge, about half of the imprecise
 * tries get out (measured 48.4 to 50.6 % of 2000 over the four seeds, 1000 run here, band 45 to 55 %)), and {@code forest-verge-den}, the jaws (one coin on the far ledge, about one in eight gets out, 12.2 to 13.8 % of 2000, 1000 run here, band 11 to 17 %).
 *
 * <p>The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every
 * timed action (a take-off, a wait that ends on something he sees) is shifted by -12 to +12 frames (-26 to +26 px of running), drawn
 * from a seeded generator; four seeds, the band is the tolerance of the measurement.
 */
class Forest2CavesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** The left edges of the two rooms the caves hang off (#977): the x of a jump below is one of them plus the distance inside the room. */
    private static final float BURROW_ROOM = RoomEdge.x("forest-2", "forest-burrow"), VERGE_ROOM = RoomEdge.x("forest-2", "forest-verge");
    private static final String BURROW = "forest-burrow-cave";
    private static final String DEN = "forest-verge-den";
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room(String room) { return h.room("forest-2", room); }

    /** The cave entered through the decoy of {@code room}, as in the game. */
    private Level cave(String room, String side) {
        Level level = room(room);
        enter(level, side);
        assertTrue(level.inSideRoom());
        assertEquals(side, level.sideRoomName());
        return level;
    }

    private void enter(Level level, String side) {
        Rectangle r = level.roomLayout.decoyNamed(side).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    private enum End { OUT, HIT, FELL, MISSED, STILL_THERE }

    private End play(Level level, CaveHero hero, int maxFrames) { return play(level, hero, maxFrames, true); }

    /** {@code stopOnMiss}: a hop that lands off its ledge ends the run as MISSED; without it he is played on, as a player would be (the share counts only OUT). */
    private End play(Level level, CaveHero hero, int maxFrames, boolean stopOnMiss) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (stopOnMiss && hero.missed()) return End.MISSED;
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.currentRoomBounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    private interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    /** Share of imprecise heroes (percent) who reach the exit. */
    private double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 25, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    /** Number of 3 px steps of take-off x (45 either side of the nominal) that still get him past hop {@code k}, the others nominal. */
    private int windowSteps(Level level, Factory factory, float[] at, int k, int stepsAfter) {
        float save = at[k];
        int n = 0;
        try {
            for (float x = save - 45; x <= save + 45; x += 3) {
                at[k] = x;
                level.resetCurrentRoom(fresh());
                level.roomRipple().clear();
                CaveHero hero = factory.make(level, 0, null);
                boolean past = false;
                for (int f = 0; f < 60 * 30 && !past; f++) {
                    h.held.clear();
                    h.pressed.clear();
                    hero.drive(h.held, h.pressed);
                    level.update(STEP);
                    if (hero.missed() || level.player.isGotHit() || level.player.hitboxBounds().y > level.currentRoomBounds().height) break;
                    past = hero.stepIndex() > stepsAfter || level.atRoomExit();
                }
                if (past) n++;
            }
        } finally {
            at[k] = save;
        }
        return n;
    }

    // ---- the portals are a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    /** Runs right from body centre {@code from} on a floor at {@code floorY}, jumps at {@code takeOff} with the key held, and says whether he met the portal or died on the way. */
    private boolean entersThePortal(Level level, float from, float floorY, float takeOff, boolean runningStart) {
        level.player.position.set(from - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        boolean jumped = false;
        for (int f = 0; f < 150; f++) {
            h.held.clear();
            h.pressed.clear();
            float c = level.player.position.x + HeroBody.CENTRE;
            h.held.add(Input.Keys.D);
            if (!jumped && c >= takeOff) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true; }
            else if (jumped && f < 140) h.held.add(Input.Keys.J);
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) {
                assertTrue(jumped, "he died before the take-off at " + takeOff);
                return false;
            }
        }
        return false;
    }

    @Test void noJumpAcrossTheBurrowsPitEntersItsPortal() {
        Level level = room("forest-burrow");
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        for (float x = BURROW_ROOM + 456; x <= BURROW_ROOM + 656; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, BURROW_ROOM + 436, 272, x, true), "a jump from the bank at " + x);
        }
        level.resetCurrentRoom(fresh());
        level.player.position.set(BURROW_ROOM + 1016 - HeroBody.CENTRE, 240 - HeroBody.FEET);   // the control: standing on the ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, level.currentRoomName() + " " + level.player.position + " " + level.player.canLeaveRoom() + " " + level.roomLayout.decoyNamed(BURROW).rect());
    }

    @Test void noRunningJumpFromTheVergesRespawnEntersItsPortal() {
        Level level = room("forest-verge");
        for (float x = VERGE_ROOM + 28; x <= VERGE_ROOM + 148; x += 2) {
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, VERGE_ROOM + 32, 304, x, true), "a jump at " + x);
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

    @Test void comingBackOutOfTheDenStandsClearOfTheLevelsEnd() {
        Level level = cave("forest-verge", DEN);
        int before = level.keptPickups().size();
        assertEquals(End.OUT, play(level, ForestVergeDenRoute.withTheCoin(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-verge", level.currentRoomName());
        assertEquals(before + 1, level.keptPickups().size(), "the coin is kept once he is out");
        level.resetCurrentRoom(fresh());
        assertEquals(before + 1, level.keptPickups().size(), "and a death in the verge keeps it");
        level.startAtDecoy(DEN, fresh());   // Continue: stands where he came out
        level.roomRipple().clear();
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.player.isGotHit());
        assertTrue(level.player.canFight(), "the Checkpoint (the level's end) has not caught him: he stands beside it and plays on");
        assertFalse(level.atRoomExit(), "he does not come back into the level's end (the amber portal at the Checkpoint)");
    }

    /** #1010: he came back inside the room's right wall, was pushed up over the view and fell to his death with the first step. */
    private void standsOnTheVergesFloor(Level level, String how) {
        Rectangle room = level.currentRoomBounds();
        assertEquals("forest-verge", level.currentRoomName(), how);
        for (int f = 0; f <= 60; f++) {
            Rectangle body = level.player.hitboxBounds();
            assertTrue(room.contains(body), how + ": in the room in frame " + f + ", body " + body);
            assertTrue(level.collisionBlocks.stream().noneMatch(b -> !b.isPlatform() && b.isActive() && body.overlaps(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()))), how + ": in no solid in frame " + f + ", body " + body);
            assertEquals(304, body.y + body.height, .01f, how + ": feet on the floor in frame " + f);
            assertFalse(level.atDoor() || level.player.isGotHit(), how + ": in no door, unhurt in frame " + f);
            level.update(STEP);
        }
        assertTrue(level.player.canFight(), how + ": the level's end has not caught him");
    }

    /** The cave left by its own exit and by the portal that grows after 15 deaths (#872), each time with a step left or right; then the same from a save made in it. */
    @Test void theWayBackFromTheDenStandsOnTheVergesFloorByTheCheckpoint() {
        for (boolean byReturnPortal : new boolean[]{false, true}) for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
            String how = (byReturnPortal ? "return portal" : "exit") + ", then " + Input.Keys.toString(key);
            Level level = cave("forest-verge", DEN);
            if (byReturnPortal) {
                for (int i = 0; i < SideRoomReturn.DEATHS; i++) { level.playerDied(); level.resetCurrentRoom(fresh()); }
                for (int f = 0; f < 120; f++) level.update(STEP);
                assertTrue(level.returnPortalLive(), how);
            }
            RoomLayout.Decoy den = level.roomLayout.decoyNamed(DEN);
            Rectangle out = byReturnPortal ? den.back() : level.roomLayout.rooms.get(den.sideRoom()).exit();
            level.player.position.set(out.x + 1 - HeroBody.LEFT, 304 - HeroBody.FEET);   // in the door, beside its wall
            assertTrue(level.atRoomExit(), how);
            level.beginLeaving();
            level.enterNextRoom(fresh());
            level.roomRipple().clear();
            standsOnTheVergesFloor(level, how);
            stepFromTheWayBack(level, key, how);
        }
        for (int key : new int[]{Input.Keys.A, Input.Keys.D}) {
            Level level = h.roomOf("forest-2", 0);
            assertTrue(level.startAtDecoy(DEN, fresh()));
            level.roomRipple().clear();
            standsOnTheVergesFloor(level, "Continue");
            stepFromTheWayBack(level, key, "Continue, then " + Input.Keys.toString(key));
        }
    }

    /** A third of a second of walking: left along the floor, right into the level's end. */
    private void stepFromTheWayBack(Level level, int key, String how) {
        float from = level.player.position.x;
        h.held.add(key);
        for (int f = 0; f < 20; f++) {
            level.update(STEP);
            Rectangle body = level.player.hitboxBounds();
            assertFalse(level.player.isGotHit(), how + ": unhurt");
            assertEquals(304, body.y + body.height, .01f, how + ": still on the floor");
        }
        h.held.clear();
        assertEquals(key == Input.Keys.A, level.player.position.x < from - 8, how + ": x " + level.player.position.x);
        assertEquals(key == Input.Keys.D, level.player.position.x > from + 4, how + ": x " + level.player.position.x);
    }

    // ---- the burrow cave ----

    @Test void theBurrowsLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-burrow", BURROW);
        for (int delay = 0; delay < 60; delay += 3) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            CaveHero hero = ForestBurrowCaveRoute.out(level, delay, null);
            assertEquals(End.OUT, play(level, hero, 60 * 15), "delay " + delay);
        }
    }

    @Test void aHeroWhoOnlyWalksOnIsShotByTheFloorSnail() {
        Level level = cave("forest-burrow", BURROW);
        assertEquals(End.HIT, play(level, ForestBurrowCaveRoute.walker(level), 60 * 15));
    }

    @Test void theBurrowsMiddleHopsHaveAWindowOfAboutFiftyFivePixels() {
        Level level = cave("forest-burrow", BURROW);
        for (int k = 1; k <= 2; k++) {
            int steps = windowSteps(level, ForestBurrowCaveRoute::out, ForestBurrowCaveRoute.AT, k, 2 * k + 1);
            assertTrue(steps >= 16 && steps <= 22, "hop " + k + ": " + steps * 3 + " px (measured 57 and 54)");
        }
    }

    @Sweep
    @Test void aboutHalfOfTheImpreciseTriesLeaveTheBurrow() {
        Level level = cave("forest-burrow", BURROW);
        for (int seed : SEEDS) {
            double pct = share(level, ForestBurrowCaveRoute::out, ForestBurrowCaveRoute.TIMED, seed, 1000);
            assertTrue(pct >= 45 && pct <= 55, "seed " + seed + ": " + pct + " %");
        }
    }

    @Test void thePageIsTakenOverTheFarLedgesAndKeptWhenCarriedOut() {
        Level level = cave("forest-burrow", BURROW);
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, ForestBurrowCaveRoute.withThePage(level, 0, null), 60 * 25));
        assertEquals(1 << 2, h.game().artifacts().pagesMask(), "page 3");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-burrow", level.currentRoomName());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 2, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    @Test void aDeathInTheBurrowLosesThePageAgain() {
        Level level = cave("forest-burrow", BURROW);
        CaveHero hero = ForestBurrowCaveRoute.withThePage(level, 0, null);
        for (int f = 0; f < 60 * 25 && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 2, h.game().artifacts().pagesMask(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
    }

    @Test void theBurrowsWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-burrow", BURROW);
        assertEquals(End.OUT, play(level, ForestBurrowCaveRoute.out(level, 0, null), 60 * 15));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        walkOnToTheExit(level, "forest-burrow", true);
        Level again = room("forest-burrow");
        assertTrue(again.startAtDecoy(BURROW, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        walkOnToTheExit(again, "forest-burrow", true);
    }

    // ---- the verge den ----

    @Test void theDensLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave("forest-verge", DEN);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestVergeDenRoute.hero(level, delay, null), 60 * 30), "delay " + delay);
        }
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunNeverLeavesTheDen() {
        Level level = cave("forest-verge", DEN);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 90; x < 930; x += 70) hero.jump(x, x + 60);
        hero.walkTo(930);
        assertEquals(End.HIT, play(level, hero, 60 * 30), "a leg-hold, a swarm or a stone catches him");
    }

    @Test void theDensHopsHaveNarrowWindows() {
        Level level = cave("forest-verge", DEN);
        int[] stepsAfter = {0, 2, 9, 10, 16};
        int[] low = {30, 30, 48, 48, 21};
        int[] high = {42, 42, 60, 60, 33};
        for (int k = 0; k < 5; k++) {
            int px = 3 * windowSteps(level, ForestVergeDenRoute::hero, ForestVergeDenRoute.AT, k, stepsAfter[k]);
            assertTrue(px >= low[k] && px <= high[k], "hop " + k + ": " + px + " px (measured 36, 36, 54, 54, 27)");
        }
    }

    @Sweep
    @Test void aboutOneInEightImpreciseTriesLeaveTheDen() {
        Level level = cave("forest-verge", DEN);
        for (int seed : SEEDS) {
            double pct = share(level, ForestVergeDenRoute::hero, ForestVergeDenRoute.TIMED, seed, 1000);
            assertTrue(pct >= 11 && pct <= 17, "seed " + seed + ": " + pct + " %");
        }
    }

    @Test void theCoinOnTheFarLedgeIsTakenAndKeptWhenCarriedOut() {
        Level level = cave("forest-verge", DEN);
        Collectable coin = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN && level.currentRoomBounds().contains(c.getX(), c.getY())) coin = c;
        assertTrue(coin != null && !coin.isRemoved(), "a coin in the den");
        Collectable theCoin = coin;
        CaveHero hero = ForestVergeDenRoute.withTheCoin(level, 0, null);
        End end = play(level, hero, 60 * 40);
        assertTrue(theCoin.isRemoved(), "taken (" + end + ")");
        assertEquals(End.OUT, end);
    }

    @Test void theDensWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-verge", DEN);
        assertEquals(End.OUT, play(level, ForestVergeDenRoute.hero(level, 0, null), 60 * 30));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        walkOnToTheExit(level, "forest-verge", false);
        Level again = room("forest-verge");
        assertTrue(again.startAtDecoy(DEN, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        walkOnToTheExit(again, "forest-verge", false);
    }

    /** From beside the portal (D205): standing there takes him nowhere, and holding right (where the room is safe to walk) ends at the room's exit, not in the portal again. */
    private void walkOnToTheExit(Level level, String room, boolean holdRight) {
        assertEquals(room, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
        if (!holdRight) return;   // the verge room has hazards on the floor: a walker who holds right is no test of the way back
        for (int f = 0; f < 60 * 20 && !level.atRoomExit(); f++) {
            h.held.clear();
            h.held.add(Input.Keys.D);
            level.update(STEP);
            assertFalse(level.atDecoy());
            assertFalse(level.player.isGotHit(), "at " + level.player.position);
        }
        assertTrue(level.atRoomExit(), "at " + level.player.position);
    }
}
