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
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The hell den of {@code forest-scar}, {@code forest-scar-den} (#960): through the real shipped map and real Level updates, one frame at a time.
 * The share of "imprecise" heroes is a measurement of the map, not a chance (the method of {@link Forest3CaveRoom}): each hero starts 0 to 59
 * frames late and every timed action is shifted by -12 to +12 frames (-26 to +26 px of running), drawn from a seeded generator; four seeds
 * of 1000 tries; the mean of the four must meet the aim within D277's band (+-3 points). A missed hop is played on, as a player would: only OUT counts.
 */
class Forest4ScarDenTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String MAP = "forest-4", ROOM = "forest-scar", DEN = "forest-scar-den";
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** The aim (a hell den, the hardest of the Forest) and its band. D277's band was 5 +- 3; since #1108 it is 8.5 +- 1.5, the author's decision (D300): measured 8.4 %, see DECISIONS.md. */
    private static final double AIM = 8.5, AIM_TOLERANCE = 1.5;
    private static final int TRIES = 1000;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room() { return h.room(MAP, ROOM); }

    private Level scarRoom() {
        Level level = room();
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    private Level cave() {
        Level level = room();
        Rectangle r = level.roomLayout.decoyNamed(DEN).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
        assertTrue(level.inSideRoom());
        assertEquals(DEN, level.sideRoomName());
        return level;
    }

    private enum End { OUT, HIT, FELL, STILL_THERE }

    private End play(Level level, CaveHero hero, int maxFrames) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.ground.bounds().height) return End.FELL;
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
            if (play(level, factory.make(level, delay, shifts), 60 * 60) == End.OUT) out++;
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
            if (level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) return false;
        }
        return false;
    }

    @Test void noRunningJumpFromTheScarsRespawnBankEntersItsPortal() {
        Level level = scarRoom();
        float x0 = level.ground.bounds().x;
        for (float x = x0 + 24; x <= x0 + 50; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, x0 + 24, 224, x), "a jump from the respawn bank at " + (x - x0));
        }
    }

    @Test void noJumpFromTheScarsFloorEntersItsPortal() {
        Level level = scarRoom();
        float x0 = level.ground.bounds().x;
        for (float x = x0 + 56; x <= x0 + 80; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, x0 + 56, 304, x), "a jump from the floor at " + (x - x0));
        }
    }

    @Test void theScarsPortalIsOnTheHighLedgeAndTakesHimInOnlyThere() {
        Level level = scarRoom();
        Rectangle portal = level.roomLayout.decoyNamed(DEN).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 80 - HeroBody.FEET);   // the control: on the upper ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the upper ledge at " + portal);
    }

    @Test void theScarsPortalCanBeClimbedToOnPurpose() {
        Level level = scarRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, level.ground.bounds().x + 38, 224), "two hops up the stacked ledges from the entrance bank");
    }

    // ---- the den ----

    @Test void theLearnedRouteLeavesFromAnyStart() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4ScarDenRoute.out(level, delay, null), 60 * 60), "delay " + delay);
        }
    }

    @Test void aHeroWhoWalksOnIsCaughtBeforeTheFirstPost() {
        Level level = cave();
        End end = play(level, Forest4ScarDenRoute.walker(level), 60 * 20);
        assertEquals(End.HIT, end, "the first cloud or the first owl");
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x < 420, "caught at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaughtInTheDen() {
        Level level = cave();
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        assertEquals(End.HIT, play(level, hero, 60 * 40), "a post, a cloud or an owl catches him");
    }

    @Test void aHeroWhoStandsStillNeverMeetsTheOwlsButNeverLeaves() {
        Level level = cave();
        assertEquals(End.STILL_THERE, play(level, new CaveHero(level, 0, null), 60 * 40), "standing at the start, in no one's sight, nothing touches him");
    }

    @Sweep
    @Test void aboutOneInTwentyImpreciseTriesLeaveTheDen() {
        Level level = cave();
        double sum = 0;
        for (int seed : SEEDS) {
            double s = share(level, Forest4ScarDenRoute::out, Forest4ScarDenRoute.TIMED, seed, TRIES);
            System.out.println("SCAR-DEN share seed " + seed + ": " + s + " %");
            sum += s;
        }
        double mean = sum / SEEDS.length;
        System.out.println("SCAR-DEN mean of four seeds: " + mean + " %");
        assertTrue(Math.abs(mean - AIM) <= AIM_TOLERANCE, "scar den: mean " + mean + " % against the aim " + AIM + " %");
    }

    @Test void theCoinOnTheLedgeUnderTheSecondOwlIsTakenAndKeptWhenCarriedOut() {
        Level level = cave();
        int before = level.keptPickups().size();
        Collectable coin = theCoin(level);
        assertFalse(coin.isRemoved(), "a coin in the den, and only one");
        assertEquals(End.OUT, play(level, Forest4ScarDenRoute.withTheCoin(level, 0, null), 60 * 60));
        assertTrue(coin.isRemoved(), "taken");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(ROOM, level.currentRoomName());
        assertEquals(before + 1, level.keptPickups().size(), "the coin is kept once he is out");
        level.resetCurrentRoom(fresh());
        assertEquals(before + 1, level.keptPickups().size(), "and a death in the room keeps it");
    }

    @Test void theCoinRouteLeavesFromAnyStartToo() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 10) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4ScarDenRoute.withTheCoin(level, delay, null), 60 * 60), "delay " + delay);
        }
    }

    @Test void aDeathInTheDenGivesTheCoinBack() {
        Level level = cave();
        Collectable coin = theCoin(level);
        CaveHero hero = Forest4ScarDenRoute.withTheCoin(level, 0, null);
        for (int f = 0; f < 60 * 60 && !coin.isRemoved(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertTrue(coin.isRemoved(), "taken");
        int before = level.keptPickups().size();
        level.resetCurrentRoom(fresh());
        assertEquals(before, level.keptPickups().size(), "D26: not kept by a death in the den");
        assertFalse(theCoin(level).isRemoved(), "lies there again");
    }

    /** D162/D209: no tree grows in a cave, so each owl stands on a ledge of rock (perch=rock, no bough drawn) and the den holds no Decor trunk or snag. */
    @Test void theOwlsStandOnLedgesOfRockAndNoTreeGrowsInTheDen() {
        Level level = cave();
        int owls = 0;
        for (var e : level.objects) {
            if (e instanceof com.jlogicsoftware.kimeria.entity.objects.Decor d && level.ground.bounds().contains(d.getX(), d.getY())) assertTrue(false, "a Decor in a cave: " + d);
            if (e instanceof com.jlogicsoftware.kimeria.entity.objects.OwlBough b && level.ground.bounds().contains(b.getX(), b.getY())) assertTrue(false, "a bough in a cave");
            if (e instanceof com.jlogicsoftware.kimeria.entity.enemy.Owl) owls++;
        }
        assertEquals(2, owls);
    }

    @Test void theDenHoldsOneCoinAndNothingElseToTake() {
        Level level = cave();
        int n = 0;
        for (var e : level.objects) if (e instanceof Collectable c) { n++; assertEquals(ItemType.COIN, c.type(), "no page, no fireball"); }
        assertEquals(1, n);
    }

    private Collectable theCoin(Level level) {
        Collectable found = null;
        for (var o : level.objects)
            if (o instanceof Collectable c && c.type() == ItemType.COIN && level.ground.bounds().contains(c.getX(), c.getY())) found = c;
        assertTrue(found != null, "a coin in the den");
        return found;
    }

    @Test void theWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave();
        assertEquals(End.OUT, play(level, Forest4ScarDenRoute.out(level, 0, null), 60 * 60));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level);
        Level again = room();
        assertTrue(again.startAtDecoy(DEN, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again);
    }

    /** From beside the portal (D205): standing there takes him nowhere. The way back lands him on the room's own ledge, so he is not walked on. */
    private void standClear(Level level) {
        assertEquals(ROOM, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }
}
