package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The coins of the two side rooms of forest-3 (#947, #960): three on the second screen of {@code forest-copse-den}, two in {@code forest-fork-den}, each off the way the
 * learned escape takes. Every coin has a scripted hero here (ordinary controls, no charge, keys replayed frame by frame as in
 * {@link ForkDenRoute}) who takes it and leaves by the portal alive; how often he does from each of the 121 start moments 0-12 s, 0.1 s
 * apart, is pinned, and so is how much his hand may shake ({@link #everyCoinsWayForgivesAnImpreciseHand}): a coin is a hard detour, not a
 * frame-exact one, for four of the five are needed for the elixir (D227; except the copse den's, which are earned by mastering the den, D278). What a death, a Continue and a second visit do with a coin is in {@code KimeriaGameRoomSaveTest}. Scripted measurements,
 * not playtests. World Y grows downward.
 */
class DenCoinsTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int START_STEP = 6, LAST_START = 720, TAIL = 120;
    private static final int R = ForkDenRoute.RIGHT, L = ForkDenRoute.LEFT, J = ForkDenRoute.JUMP, PICK = ForkDenRoute.PICK, THROW = ForkDenRoute.THROW;
    private static final String COPSE = "forest-copse", FORK = "forest-fork", DEN = "-den";

    /** The runs of one shaken sweep, the shifts of its keys in frames, and the tightest window a key may have (3 frames, 50 ms). */
    private static final int SAMPLE = 600, SHAKE = 2, WINDOW_FRAMES = 3;
    private static final long[] SEEDS = {77, 4242};
    /** What every coin's way must forgive: the share of the runs shaken by {@link #SHAKE} frames from the best start, and of those shaken as the escape's are ({@code ForkDenEscapeTest}) from any start. */
    private static final double FLOOR_SHAKEN = 0.50, FLOOR_ANY = 0.05;

    /**
     * D278 (the author, 2026-12-12): the coins of {@code forest-copse-den}'s second screen ride the den's learned escape (12 of 121 starts, a gamble by design), so a
     * coin there is earned by mastering the den. They answer only to their own floors for the 2-frame shake, set just under the measured shares (8.3 to 12.8 %); **the
     * sweep from any start is not gated for them at all** (with the jumps moved by up to 12 frames 0.5 to 1.0 %, with every press moved at most 0.4 %, so no useful floor fits: such a coin is not taken by a
     * careless hand; {@link ForkDenRoute} itself moves no pick-up and no throw and drops a late shift of a one-frame press, so it cannot measure these ways); every other coin keeps the floors above.
     */
    private static boolean earnedByTheDen(Way way) { return way.room.equals(COPSE); }

    /**
     * The coin's object id, its long room, how many of the 121 start moments carry it out alive, the best of them in frames, and the least shares of
     * the two sweeps in hundredths (set under the measured ones by more than the draw of a seed), then the keys.
     */
    private record Way(int coin, String room, int wins, int start, int shaken, int any, int[][] keys) { }

    private static final float COPSE_DEN_X = RoomEdge.x("forest-3", "forest-copse-den"), FORK_DEN_X = RoomEdge.x("forest-3", "forest-fork-den");

    /** Where each coin lies in the map, by its object id. */
    private static final java.util.Map<Integer, Vector2> PLACES = java.util.Map.of(37, new Vector2(COPSE_DEN_X + 776, 288), 39, new Vector2(COPSE_DEN_X + 1104, 288),
        57, new Vector2(COPSE_DEN_X + 1228, 288), 63, new Vector2(FORK_DEN_X + 344, 288), 95, new Vector2(FORK_DEN_X + 408, 96));

    /** The routes were found by a search against the real level, which is not part of the game. */
    private static final List<Way> WAYS = List.of(
        new Way(37, COPSE, 12, 0, 10, 0, new int[][]{{3, R}, {1, PICK}, {10, R}, {1, THROW}, {7, R}, {1, R | J}, {151, R}, {1, R | J}, {57, R}, {1, R | J}, {69, R}, {1, PICK}, {8, R}, {1, THROW}, {32, R}, {1, R | J}, {129, R}, {1, R | J}, {61, R}, {1, R | J}, {42, R}}),
        new Way(39, COPSE, 13, 0, 9, 0, new int[][]{{6, R}, {1, PICK}, {10, R}, {1, THROW}, {7, R}, {1, R | J}, {151, R}, {1, R | J}, {57, R}, {1, R | J}, {69, R}, {1, PICK}, {8, R}, {1, THROW}, {9, R}, {1, R | J}, {167, R}, {1, R | J}, {53, R}, {1, R | J}, {42, R}}),
        new Way(57, COPSE, 12, 0, 7, 0, new int[][]{{3, R}, {1, PICK}, {10, R}, {1, THROW}, {7, R}, {1, R | J}, {151, R}, {1, R | J}, {57, R}, {1, R | J}, {69, R}, {1, PICK}, {8, R}, {1, THROW}, {9, R}, {1, R | J}, {152, R}, {1, R | J}, {81, R}}),
        new Way(63, FORK, 15, 5, 80, 60, new int[][]{{15, R | J}, {46, R}, {31, R | J}, {44, R}, {55, 0}, {9, J}, {58, R}}),
        new Way(95, FORK, 57, 43, 80, 60, ForkDenRoute.DETOUR));

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    private Level den(String room) {
        Level level = h.room("forest-3", room);
        enter(level, room);
        return level;
    }

    private void enter(Level level, String room) {
        stand(level, level.roomLayout.decoyNamed(room + DEN).rect());
        assertTrue(level.atDecoy(), "the hero stands in the decoy");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(room + DEN, level.currentRoomName());
        level.rangedStock.restore(0);
    }

    private static List<Collectable> coins(Level level) {
        List<Collectable> found = new ArrayList<>();
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN) found.add(c);
        return found;
    }

    private static int id(Collectable coin) {
        return PLACES.entrySet().stream().filter(e -> e.getValue().equals(coin.position)).findFirst().orElseThrow().getKey();
    }

    private static Collectable coin(Level level, int id) { return coins(level).stream().filter(c -> id(c) == id).findFirst().orElse(null); }

    /** The seconds to the portal of a hero who plays these keys after {@code delay} frames and runs on, or -1 when he is hit or never gets there. */
    private float play(Level level, int[][] keys, int delay) { return play(level, keys, delay, null); }

    /** As above, with the presses moved by {@code shifts} as {@link ForkDenRoute} moves them. The way back that opens after 15 deaths (#872) is no way out here. */
    private float play(Level level, int[][] keys, int delay, int[] shifts) {
        ForkDenRoute hero = new ForkDenRoute(keys, delay, shifts);
        for (int f = 0; f < hero.frames() + TAIL; f++) {
            h.held.clear(); h.pressed.clear();
            if (f < hero.frames()) hero.drive(f, h.held, h.pressed); else h.held.add(Input.Keys.D);
            level.update(STEP);
            if (level.player.isGotHit()) return -1;
            if (level.atReturnPortal()) return -1;
            if (level.atRoomExit()) { h.held.clear(); h.pressed.clear(); return (f + 1 - delay) * STEP; }
        }
        return -1;
    }

    @Test void theSideRoomsHoldFiveCoinsEachInItsOwnPlace() {
        assertEquals(List.of(37, 39, 57), coins(den(COPSE)).stream().map(DenCoinsTest::id).sorted().toList());
        assertEquals(List.of(63, 95), coins(den(FORK)).stream().map(DenCoinsTest::id).sorted().toList());
        for (String room : new String[]{COPSE, FORK}) {
            List<Collectable> all = coins(den(room));
            for (Collectable a : all) for (Collectable b : all)
                if (a != b) assertTrue(a.position.dst(b.position) >= 96, "each coin is a detour of its own: " + a.position + " " + b.position);
        }
    }

    @Sweep
    @Test void everyCoinIsCarriedOutAliveByItsOwnWayWithNoCharge() {
        for (Way way : WAYS) {
            int wins = 0;
            float first = -1;
            for (int delay = 0; delay <= LAST_START; delay += START_STEP) {
                Level level = den(way.room);
                Collectable coin = coin(level, way.coin);
                float seconds = play(level, way.keys, delay);
                if (seconds > 0 && coin.isCollected()) { wins++; if (first < 0) first = seconds; }
            }
            System.out.printf(java.util.Locale.ROOT, "DENCOIN %d in %s: %d of 121 starts, %.2f s%n", way.coin, way.room, wins, first);
            assertEquals(way.wins, wins, "coin " + way.coin);
        }
    }

    /** The keys with the start of segment {@code k} moved by {@code shifts[k]} frames (segment 0 starts with the hero: see his delay), in their order; a segment never goes below one frame. */
    private static int[][] moved(int[][] keys, int[] shifts) {
        int[][] out = new int[keys.length][];
        for (int k = 0, at = 0, previous = 0; k < keys.length; k++) {
            at += keys[k][0];
            int end = Math.max(previous + 1, k + 1 < keys.length ? at + shifts[k + 1] : at);
            out[k] = new int[]{end - previous, keys[k][1]};
            previous = end;
        }
        return out;
    }

    /** Plays from the den's entrance again: the coin is carried out alive. */
    private boolean carries(Level level, Way way, int[][] keys, int delay, int[] shifts) {
        level.resetCurrentRoom(fresh());
        level.rangedStock.restore(0);
        Collectable coin = coin(level, way.coin);
        return play(level, keys, delay, shifts) > 0 && coin.isCollected();
    }

    private static int shift(Random rnd, int by) { return rnd.nextInt(2 * by + 1) - by; }

    /**
     * How much an imprecise hand may shake: his start and every change of his keys (each press, each release, each turn) moved by up to 2 frames from the
     * best start; and, as in {@code ForkDenEscapeTest}, his presses by up to 12 frames from any start of the first second. No single change of keys is
     * tighter than 50 ms. A measurement of scripted runs, not of a player.
     */
    @Sweep
    @Test void everyCoinsWayForgivesAnImpreciseHand() {
        for (Way way : WAYS) {
            Level level = den(way.room);
            int[] none = new int[way.keys.length];
            assertTrue(carries(level, way, way.keys, way.start, null), "the best start of coin " + way.coin);
            int tightest = 99;
            for (int k = 0; k < none.length; k++) {
                int window = 1;
                for (int side : new int[]{-1, 1})
                    for (int by = 1; by <= 12; by++) {
                        int[] shifts = none.clone();
                        if (k > 0) shifts[k] = side * by;
                        int delay = k > 0 ? way.start : Math.max(0, way.start + side * by);
                        if (!carries(level, way, moved(way.keys, shifts), delay, null)) break;
                        window++;
                    }
                tightest = Math.min(tightest, window);
            }
            System.out.printf(java.util.Locale.ROOT, "DENCOIN %d: the tightest key has %d frames%n", way.coin, tightest);
            assertTrue(tightest >= WINDOW_FRAMES, "coin " + way.coin + ": a key of " + tightest + " frames");
            for (long seed : SEEDS) {
                Random rnd = new Random(seed);
                int shaken = 0, any = 0;
                for (int i = 0; i < SAMPLE; i++) {
                    int[] shifts = new int[none.length];
                    for (int k = 0; k < shifts.length; k++) shifts[k] = shift(rnd, SHAKE);
                    if (carries(level, way, moved(way.keys, shifts), Math.max(0, way.start + shifts[0]), null)) shaken++;
                }
                double near = shaken / (double) SAMPLE;
                System.out.printf(java.util.Locale.ROOT, "DENCOIN %d, seed %d: shaken by 2 frames %.1f %%%n", way.coin, seed, 100 * near);
                assertTrue(near >= (earnedByTheDen(way) ? way.shaken / 100.0 : Math.max(FLOOR_SHAKEN, way.shaken / 100.0)), "coin " + way.coin + " shaken by 2 frames: " + near);
                if (earnedByTheDen(way)) continue;   // D278: the sweep from any start is not gated for these coins
                for (int i = 0; i < SAMPLE; i++) {
                    int[] shifts = new int[ForkDenRoute.actions(way.keys).size()];
                    for (int k = 0; k < shifts.length; k++) shifts[k] = shift(rnd, ForkDenEscapeTest.JITTER);
                    if (carries(level, way, way.keys, rnd.nextInt(ForkDenEscapeTest.DELAYS), shifts)) any++;
                }
                double far = any / (double) SAMPLE;
                System.out.printf(java.util.Locale.ROOT, "DENCOIN %d, seed %d: shaken by 12 from any start %.1f %%%n", way.coin, seed, 100 * far);
                assertTrue(far >= Math.max(FLOOR_ANY, way.any / 100.0), "coin " + way.coin + " shaken by 12 frames from any start: " + far);
            }
        }
    }

    /** The learned ways out take no coin: one has to leave them. */
    @Sweep
    @Test void theLearnedEscapesTakeNoCoin() {
        for (int[][] keys : new int[][][]{ForkDenRoute.ESCAPE, ForkDenRoute.PATIENT}) {
            int out = 0;
            for (int delay = 0; delay < 60; delay++) {
                Level level = den(FORK);
                List<Collectable> all = coins(level);
                if (play(level, keys, delay) < 0) continue;
                out++;
                assertTrue(all.stream().noneMatch(Collectable::isCollected), "start " + delay + ": " + all.stream().filter(Collectable::isCollected).map(c -> c.position).toList());
            }
            assertTrue(out >= 40, "the escape works from most starts: " + out + " of 60");
        }
        Level level = den(COPSE);
        level.rangedStock.restore(1); // as in ForestCopseDenTest
        List<Collectable> all = coins(level);
        ForestCopseDenRoute route = new ForestCopseDenRoute(level, 100, 100);
        for (int f = 0; f < 60 * 40 && !level.atRoomExit(); f++) {
            h.held.clear(); h.pressed.clear();
            route.drive(level, h.held, h.pressed);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), "the mastered route is never hit");
        }
        assertTrue(level.atRoomExit());
        assertTrue(all.stream().noneMatch(Collectable::isCollected), "taken: " + all.stream().filter(Collectable::isCollected).map(c -> c.position).toList());
    }

    /** One coin a visit: what was carried out is gone, and the next visit's way to another coin is as before. */
    @Test void aSecondVisitFindsTheOtherCoinsAndTheirWaysWork() {
        for (String room : new String[]{COPSE, FORK}) {
            Level level = h.room("forest-3", room);
            List<Way> ways = WAYS.stream().filter(w -> w.room.equals(room)).toList();
            List<Integer> carriedOut = new ArrayList<>();
            for (Way way : ways) {
                enter(level, room);
                for (int id : carriedOut) assertNull(coin(level, id), "coin " + id + " was carried out");
                if (carriedOut.contains(way.coin) || coin(level, way.coin) == null) { leave(level); continue; }
                List<Collectable> all = coins(level);
                Collectable coin = coin(level, way.coin);
                int delay = -START_STEP;
                boolean out = false;
                while (!out && (delay += START_STEP) <= LAST_START) {
                    level.resetCurrentRoom(fresh());
                    level.rangedStock.restore(0);
                    all = coins(level);
                    coin = coin(level, way.coin);
                    assertFalse(coin.isCollected(), "a death gives the coin back to its place");
                    out = play(level, way.keys, delay) > 0 && coin.isCollected();
                }
                assertTrue(out, "coin " + way.coin + " after " + carriedOut);
                for (Collectable c : all) if (c.isCollected()) carriedOut.add(id(c));
                level.beginLeaving();
                level.enterNextRoom(fresh());
                assertFalse(level.inSideRoom());
            }
        }
    }

    private void leave(Level level) {
        stand(level, level.roomLayout.rooms.get(level.roomLayout.decoyNamed(level.sideRoomName()).sideRoom()).exit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
    }

    /** The coins lie on the second screen of the grown copse den (#960): out of view from the door, so the player finds them on his way, and past the first screen's crowd. */
    @Test void theCopseDensCoinsLieOnItsSecondScreen() {
        Vector2 view = h.game().logicalResolution();
        Level level = den(COPSE);
        Vector2 camera = level.player.roomCameraTarget();
        float room = level.ground.bounds().x;
        for (Collectable c : coins(level)) {
            assertTrue(c.position.x >= room + 640, "coin " + id(c) + " lies on the second screen: " + c.position);
            assertTrue(c.position.x + 16 > camera.x + view.x, "coin " + id(c) + " is out of view from the door");
        }
    }

    /** The fork den has not grown yet (#1000): its two coins are in view from the door. */
    @Test void theForkDensCoinsAreInViewFromTheDoor() {
        Vector2 view = h.game().logicalResolution();
        Level level = den(FORK);
        Vector2 camera = level.player.roomCameraTarget();
        for (Collectable c : coins(level)) assertTrue(c.position.x >= camera.x && c.position.x + 16 <= camera.x + view.x, "coin " + id(c) + " at " + c.position);
    }
}
