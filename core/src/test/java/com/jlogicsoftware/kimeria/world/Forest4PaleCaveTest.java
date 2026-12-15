package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The soft side-room cave {@code forest-pale-cave} of {@code forest-4}, the three storeys (#960, {@code docs/FOREST_CAVES_DRAFTS.md}), through the real shipped map and real Level
 * updates, one frame at a time. The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59
 * frames late and every timed action is shifted by -12 to +12 frames (-26 to +26 px of running), drawn from a seeded generator; four
 * seeds; the share must meet the cave's aim (25 %) within D277's band, the aim +-3 points on the mean of the four seeds (the noise of 1000 tries is about 1.5 points a seed). A missed hop is played on, as a player would: only OUT counts.
 */
class Forest4PaleCaveTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String PALE = "forest-pale-cave";
    /** Where {@code forest-pale} begins in the map (x of its Room). */
    private static final float R0 = RoomEdge.x("forest-4", "forest-pale");
    /** The learned route's frames, escape and escape with the page (measured, +-60 frames, D173); the author asked for a replayable cave, 2026-12-13: the way out is under 17 s. */
    private static final int EXPECT_ESCAPE = 966, EXPECT_WITH_PAGE = 1080;
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** D277: an aim is met within 2 points, 3 still accepted. */
    private static final double AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;

    private void assertShareNear(double aim, Level level, Factory route, int timed, String name) {
        double sum = 0;
        for (int seed : SEEDS) {
            double one = share(level, route, timed, seed, TRIES);
            System.out.println("SHARE " + name + " seed " + seed + ": " + one + " % of " + TRIES + " imprecise tries get out");
            sum += one;
        }
        double mean = sum / SEEDS.length;
        System.out.println("SHARE " + name + " mean of four seeds: " + mean + " % (aim " + aim + " %)");
        assertTrue(Math.abs(mean - aim) <= AIM_TOLERANCE, name + ": mean " + mean + " % against the aim " + aim + " %");
    }
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room(String room) { return h.room("forest-4", room); }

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

    private double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 90, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    // ---- the portal is a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    /** Runs right from body centre {@code from} on a floor at {@code floorY}, jumps at {@code takeOff} with the key held, and says whether he met the portal. */
    private boolean entersThePortal(Level level, float from, float floorY, float takeOff) {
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

    /** Hops straight up in place, again each time he lands, until the portal takes him or the frames run out: the way in is a climb he chooses. */
    private boolean climbsIntoThePortal(Level level, float centreX, float floorY) {
        level.player.position.set(centreX - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        for (int f = 0; f < 600; f++) {
            h.held.clear();
            h.pressed.clear();
            if (level.player.isOnGround() && level.player.position.y + HeroBody.FEET > 100) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            else if (level.player.position.y + HeroBody.FEET <= 100) h.held.add(Input.Keys.A);   // on the upper ledge: walk left to the portal
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) return false;
        }
        return false;
    }

    /** The room's own hazards are taken out, so that a hero who tries the ledges is judged by the geometry and not by the arms and the bat. */
    private static void clearHazards(Level level) {
        level.objects.removeIf(e -> e instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy
            || e instanceof com.jlogicsoftware.kimeria.entity.objects.Bramble || e instanceof com.jlogicsoftware.kimeria.entity.objects.LanceRoot);
    }

    private Level paleRoom() {
        Level level = room("forest-pale");
        clearHazards(level);
        return level;
    }

    @Test void noRunningJumpFromTheLowFloorBeforeTheLedgeEntersItsPortal() {
        Level level = paleRoom();
        for (float x = R0 + 520; x <= R0 + 640; x += 2) {
            level.resetCurrentRoom(fresh());
            clearHazards(level);
            assertFalse(entersThePortal(level, R0 + 520, 272, x), "a jump from the floor at " + x);
        }
    }

    @Test void noRunningJumpFromTheHighBlockEntersItsPortal() {
        Level level = paleRoom();
        for (float x = R0 + 650; x <= R0 + 740; x += 2) {
            level.resetCurrentRoom(fresh());
            clearHazards(level);
            assertFalse(entersThePortal(level, R0 + 650, 224, x), "a jump from the block at " + x);
        }
    }

    @Test void thePortalCanBeClimbedToOnPurpose() {
        Level level = paleRoom();
        level.resetCurrentRoom(fresh());
        clearHazards(level);
        assertTrue(climbsIntoThePortal(level, R0 + 690, 224), "two hops up the stacked ledges from the block");
    }

    @Test void thePortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = paleRoom();
        Rectangle portal = level.roomLayout.decoyNamed(PALE).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    // ---- the cave ----

    @Test void theLearnedRouteLeavesFromAnyStart() {
        Level level = cave("forest-pale", PALE);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4PaleCaveRoute.out(level, delay, null), 60 * 90), "delay " + delay);
        }
    }

    /** Frames the escape takes, the hero starting at once and every action on time. */
    private int framesOf(Level level, CaveHero hero) {
        for (int f = 1; f <= 60 * 120; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), "hit at frame " + f);
            if (level.atRoomExit()) return f;
        }
        return -1;
    }

    @Test void theLearnedRouteTakesUnderSeventeenSecondsAndThePageDetourAboutTwoMore() {
        Level level = cave("forest-pale", PALE);
        int escape = framesOf(level, Forest4PaleCaveRoute.out(level, 0, null));
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        int withPage = framesOf(level, Forest4PaleCaveRoute.withThePage(level, 0, null));
        System.out.println("TIME escape " + escape + " frames (" + escape / 60f + " s), with the page " + withPage + " frames (" + withPage / 60f + " s)");
        assertEquals(EXPECT_ESCAPE, escape, 60, "the escape's frames");
        assertEquals(EXPECT_WITH_PAGE, withPage, 60, "the escape with the page's frames");
        assertTrue(escape < 17 * 60, "the way out of a cave tried again and again takes under 17 s: " + escape / 60f);
        assertTrue(withPage < 20 * 60, "with the page it is still an ordinary room's length: " + withPage / 60f);
    }

    @Test void theEscapeNeverTouchesThePage() {
        Level level = cave("forest-pale", PALE);
        assertEquals(End.OUT, play(level, Forest4PaleCaveRoute.out(level, 0, null), 60 * 90));
        assertEquals(0, h.game().artifacts().pagesMask(), "the page lies in a dead end off the way out");
    }

    @Test void aHeroWhoWalksOnIsCaughtByTheFirstHedgehog() {
        Level level = cave("forest-pale", PALE);
        End end = play(level, Forest4PaleCaveRoute.walker(level), 60 * 30);
        assertEquals(End.HIT, end, "the first hedgehog, rolled up in a passage he cannot jump");
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 300, "caught at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaught() {
        Level level = cave("forest-pale", PALE);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 60);
        assertEquals(End.HIT, end, "a hedgehog or the snail's gob catches him in the low passage: " + end);
    }

    @Sweep
    @Test void aboutAQuarterOfImpreciseTriesLeaveThePaleCave() {
        Level level = cave("forest-pale", PALE);
        assertShareNear(25, level, Forest4PaleCaveRoute::out, Forest4PaleCaveRoute.TIMED, "pale");
    }

    @Test void thePageInTheDeadEndIsTakenAndKeptWhenCarriedOut() {
        Level level = cave("forest-pale", PALE);
        assertEquals(0, h.game().artifacts().pagesMask());
        assertEquals(End.OUT, play(level, Forest4PaleCaveRoute.withThePage(level, 0, null), 60 * 90));
        assertEquals(1 << 5, h.game().artifacts().pagesMask(), "page 6");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-pale", level.currentRoomName());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 5, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    @Test void aDeathInThePaleCaveLosesThePageAgain() {
        Level level = cave("forest-pale", PALE);
        CaveHero hero = Forest4PaleCaveRoute.withThePage(level, 0, null);
        for (int f = 0; f < 60 * 90 && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 5, h.game().artifacts().pagesMask(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
    }

    @Test void theCaveHoldsOnePageAndNothingElseToTake() {
        Level level = cave("forest-pale", PALE);
        int taken = 0;
        for (var e : level.objects) {
            if (!(e instanceof com.jlogicsoftware.kimeria.entity.items.Collectable c)) continue;
            taken++;
            assertEquals(com.jlogicsoftware.kimeria.entity.items.ItemType.PAGE, c.type(), "one page, no coin and no fireball: " + e);
        }
        assertEquals(1, taken);
    }

    @Test void thePageLiesInADeadEndOffTheWayUp() {
        Level level = cave("forest-pale", PALE);
        for (var e : level.objects)
            if (e instanceof com.jlogicsoftware.kimeria.entity.items.Collectable c) {
                float x = c.position.x + c.size.x / 2 - level.currentRoomBounds().x;
                assertTrue(x > Forest4PaleCaveRoute.SHAFT1 + 40 && x < Forest4PaleCaveRoute.SHAFT1 + 40 + 160, "in the dead end under the middle storey, right of the first shaft: x " + x);
            }
    }

    @Test void theWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave("forest-pale", PALE);
        assertEquals(End.OUT, play(level, Forest4PaleCaveRoute.out(level, 0, null), 60 * 90));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, "forest-pale");
        Level again = room("forest-pale");
        assertTrue(again.startAtDecoy(PALE, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, "forest-pale");
    }

    /** From beside the portal (D205): standing there takes him nowhere. The way back lands him on the room's own ledge, so he is not walked on. */
    private void standClear(Level level, String room) {
        assertEquals(room, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }

}
