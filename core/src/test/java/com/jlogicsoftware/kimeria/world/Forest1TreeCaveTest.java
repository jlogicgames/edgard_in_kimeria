package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code forest-1-tree-cave}, the side room of {@code forest-1-tree} (#1008, #960, {@code docs/FOREST_CAVES_DRAFTS.md}): the thorn run, a hard cave with one coin, through the real shipped
 * map and real Level updates, one frame at a time. The coin lies on a ledge under a bramble, off the way out; what is measured as "out" is the portal at the right wall.
 * Its portal in the tree room stands on three stacked one-way ledges at the right, clear of both trees (D205, D167). World Y grows downward; x are room x.
 */
class Forest1TreeCaveTest extends ThornRouteHero {
    Forest1TreeCaveTest() { super("forest-1"); }

    private static final String ROOM = "forest-1-tree", CAVE = "forest-1-tree-cave";
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** D277: an aim is met within 2 points, 3 still accepted, on the mean of the four seeds. */
    private static final double AIM = 50, AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;
    /** The learned route from the entrance to the portal back, s, and the longest a try of the coin way takes (D230: a cave may run over 20 s; this one need not). */
    private static final float ROUTE_S = 9.0f, COIN_ROUTE_S = 12.5f;
    /** Room x of the ledge with the coin and its bramble, and of the portal's ledges in the tree room. */
    private static final float LEDGE_LEFT = 560, LEDGE_TOP = 240;

    @AfterEach void disposeShaders() { Shaders.dispose(); SoftDot.dispose(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level tree() { return h.room("forest-1", ROOM); }

    /** The cave, entered through the decoy of the tree room as in the game. */
    private Level cave() {
        Level level = tree();
        enter(level);
        assertTrue(level.inSideRoom());
        assertEquals(CAVE, level.sideRoomName());
        return level;
    }

    private void enter(Level level) {
        Rectangle r = level.roomLayout.decoyNamed(CAVE).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    private enum End { OUT, HIT, FELL, STILL_THERE }

    private interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    private int frames;

    private End play(Level level, CaveHero hero, int maxFrames) {
        for (int f = 0; f < maxFrames; f++) {
            frames = f + 1;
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

    /** Share of imprecise heroes (percent) who reach the portal back: started 0 to 59 frames late, each timed action moved by -12 to +12 frames. */
    private double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 25) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    // ---- the route ----

    @Test void theLearnedRouteLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestTreeCaveRoute.out(level, delay, null), 60 * 25), "delay " + delay);
            assertTrue(frames * STEP <= LIMIT_SECONDS, "a late start that waits for the swarm's next rise still keeps to 20 s: " + frames * STEP + " s at delay " + delay);
        }
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        assertEquals(End.OUT, play(level, ForestTreeCaveRoute.out(level, 0, null), 60 * 25));
        System.out.printf(Locale.ROOT, "forest-1 tree cave, the learned route: %.2f s from the entrance to the portal back%n", frames * STEP);
        assertEquals(ROUTE_S, frames * STEP, 0.1f);
        assertTrue(frames * STEP <= LIMIT_SECONDS, "a mastered route keeps to 20 s");
    }

    @Test void theLearnedRouteLeavesWithTheLongerWarningsToo() {
        setLonger(true);
        try {
            Level level = cave();
            for (int delay = 0; delay < 60; delay += 6) {
                level.resetCurrentRoom(fresh());
                level.roomRipple().clear();
                assertEquals(End.OUT, play(level, ForestTreeCaveRoute.out(level, delay, null), 60 * 25), "delay " + delay);
            }
        } finally { setLonger(false); }
    }

    @Test void aHeroWhoWalksOnIsCaughtByTheFirstThorns() {
        Level level = cave();
        End end = play(level, ForestTreeCaveRoute.walker(level), 60 * 20);
        assertEquals(End.HIT, end, "the thorns or the mob catch him: " + end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x < 240, "no further than the first mob, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaught() {
        Level level = cave();
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 600; x += 60) hero.jump(x, x + 50);
        hero.walkTo(606);
        assertEquals(End.HIT, play(level, hero, 60 * 25), "a thorn, the mob, the bat, the spider or a stone catches him");
    }

    @Test void theSpiderIsAnsweredWithTheSwordOnly() {
        Level level = cave();
        CaveHero hero = ForestTreeCaveRoute.out(level, 0, null);
        assertEquals(End.OUT, play(level, hero, 60 * 25));
        var spider = ForestVergeDenRoute.all(level, com.jlogicsoftware.kimeria.entity.enemy.Spider.class).get(0);
        assertTrue(spider.isDefeated(), "the learned way strikes the spider in its recovery");
    }

    /** Stands clear of the spider (it is taken out) at body centre room x 370, left of the swarm's lane, and waits for {@code go}; then walks right and says how it ended. */
    private End throughTheSwarmWhen(java.util.function.Function<Level, java.util.function.BooleanSupplier> when) {
        Level level = cave();
        ForestVergeDenRoute.all(level, Spider.class).get(0).removeFromParent();
        MosquitoSwarm swarm = ForestVergeDenRoute.all(level, MosquitoSwarm.class).get(0);
        java.util.function.BooleanSupplier go = when.apply(level);
        level.player.position.set(370 + level.ground.bounds().x - HeroBody.CENTRE, 304 - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        boolean walking = false;
        for (int f = 0; f < 60 * 20; f++) {
            h.held.clear();
            h.pressed.clear();
            walking |= go.getAsBoolean();
            if (walking) h.held.add(Input.Keys.D);
            level.update(STEP);
            if (level.player.isGotHit()) {
                assertTrue(swarm.hitboxOverlaps(level.player.hitboxBounds()), "the swarm is what hit him");
                return End.HIT;
            }
            if (level.player.position.x + HeroBody.CENTRE - level.ground.bounds().x >= 444) return End.OUT;
        }
        return End.STILL_THERE;
    }

    @Test void theSwarmOverTheWayBetweenTheStonesCatchesAHeroWhoWalksUnderItWhileItIsLow() {
        assertEquals(End.HIT, throughTheSwarmWhen(level -> {
            MosquitoSwarm swarm = ForestVergeDenRoute.all(level, MosquitoSwarm.class).get(0);
            return () -> swarm.position.y >= 280;
        }), "walking on while the cloud is down on the floor");
    }

    @Test void theSwarmLetsHimUnderWhenItHasRisen() {
        assertEquals(End.OUT, throughTheSwarmWhen(level -> Flyer.swarmHigh(level, 412, 246, 256, 24)), "walking on when the cloud is high and stays high for the crossing");
    }

    @Sweep
    @Test void aboutHalfOfTheImpreciseTriesLeaveTheCave() {
        Level level = cave();
        double sum = 0;
        for (int seed : SEEDS) {
            double pct = share(level, ForestTreeCaveRoute::out, ForestTreeCaveRoute.TIMED, seed, TRIES);
            System.out.printf(Locale.ROOT, "forest-1 tree cave sweep, seed %d: %.1f %% of %d%n", seed, pct, TRIES);
            sum += pct;
        }
        double mean = sum / SEEDS.length;
        assertTrue(Math.abs(mean - AIM) <= AIM_TOLERANCE, "tree cave: mean " + mean + " % against the aim " + AIM + " %");
    }

    // ---- the coin ----

    private Collectable coin(Level level) {
        Collectable found = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN && level.ground.bounds().contains(c.getX(), c.getY())) {
            assertTrue(found == null, "one coin and no more");
            found = c;
        }
        assertTrue(found != null && !found.isRemoved(), "a coin in the cave");
        return found;
    }

    @Test void theCaveHoldsOneCoinOnTheLedgeUnderTheBramble() {
        Level level = cave();
        Collectable coin = coin(level);
        float x = coin.getX() - level.ground.bounds().x;
        assertTrue(x >= LEDGE_LEFT && x + 16 <= 624, "over the ledge: " + x);
        assertEquals(LEDGE_TOP, coin.getY() + 16, 0.5f, "standing on the ledge");
        int others = 0;
        for (var o : level.objects) if (o instanceof Collectable c && c != coin && level.ground.bounds().contains(c.getX(), c.getY())) others++;
        assertEquals(0, others, "no page, no fireball");
    }

    @Test void theCoinOnTheLedgeIsTakenAndKeptWhenCarriedOut() {
        Level level = cave();
        Collectable coin = coin(level);
        End end = play(level, ForestTreeCaveRoute.withTheCoin(level, 0, null), 60 * 25);
        assertTrue(coin.isRemoved(), "taken (" + end + ")");
        assertEquals(End.OUT, end);
        System.out.printf(Locale.ROOT, "forest-1 tree cave, the way with the coin: %.2f s%n", frames * STEP);
        assertTrue(frames * STEP <= COIN_ROUTE_S && frames * STEP <= LIMIT_SECONDS, "with the coin: " + frames * STEP);
    }

    @Test void aDeathAfterTheCoinGivesItBack() {
        Level level = cave();
        Collectable coin = coin(level);
        CaveHero hero = ForestTreeCaveRoute.withTheCoin(level, 0, null);
        for (int f = 0; f < 60 * 25 && !coin.isRemoved(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertTrue(coin.isRemoved(), "taken on the ledge");
        level.resetCurrentRoom(fresh());
        level.roomRipple().clear();
        assertTrue(coin(level) != coin || !coin.isRemoved(), "a death in the cave gives it back");
    }

    @Test void theWayWithTheCoinLeavesFromAnyStartInTheFirstSecond() {
        Level level = cave();
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, ForestTreeCaveRoute.withTheCoin(level, delay, null), 60 * 25), "delay " + delay);
        }
    }

    @Test void theCoinIsNotOnTheWayOut() {
        Level level = cave();
        Collectable coin = coin(level);
        assertEquals(End.OUT, play(level, ForestTreeCaveRoute.out(level, 0, null), 60 * 25));
        assertFalse(coin.isRemoved(), "the way out passes under the ledge; the coin is a choice (D26)");
    }

    // ---- the way in and the way back ----

    @Test void theTreeRoomHoldsNothingThatKills() {
        Level level = tree();
        assertTrue(level.objects.stream().noneMatch(LethalHazard.class::isInstance), "no lethal trap beside the portal");
        assertEquals(0, level.objects.stream().filter(o -> o instanceof Enemy<?>).count(), "no monster: the room is forest-1's one reward room (D105, #500)");
    }

    @Test void noRunningJumpFromTheTreeRoomsFloorEntersTheCavePortal() {
        Level level = tree();
        float roomX = level.ground.bounds().x;
        for (float x = roomX + 440; x <= roomX + 620; x += 4) {
            level.resetCurrentRoom(fresh());
            assertFalse(entersThePortal(level, roomX + 440, 304, x), "a jump from the floor at " + x);
        }
    }

    @Test void thePortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = tree();
        Rectangle portal = level.roomLayout.decoyNamed(CAVE).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 112 - HeroBody.FEET);
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void thePortalCanBeClimbedToOnPurposeByHopsUpTheLedges() {
        Level level = tree();
        level.resetCurrentRoom(fresh());
        float roomX = level.ground.bounds().x;
        assertTrue(climbsIntoThePortal(level, roomX + 592, 304), "three hops up the stacked ledges from the floor");
    }

    @Test void theCavesWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave();
        assertEquals(End.OUT, play(level, ForestTreeCaveRoute.out(level, 0, null), 60 * 25));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level);
        Level again = tree();
        assertTrue(again.startAtDecoy(CAVE, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again);
    }

    /** From beside the portal (D205): standing there takes him nowhere. */
    private void standClear(Level level) {
        assertEquals(ROOM, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }

    /** Runs right from body centre {@code from} on the floor, jumps at {@code takeOff} with the key held, and says whether he met the portal. */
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
}
