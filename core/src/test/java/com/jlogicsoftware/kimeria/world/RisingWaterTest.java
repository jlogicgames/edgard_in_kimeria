package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.RisingWater;
import com.jlogicsoftware.kimeria.entity.objects.RisingWater.State;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The rising water of the beaver's lodge {@code swamp-fern-lodge} (D355, #1267) through the real {@link Level}: what sets it off, its speed and stops, what it takes from under
 * the hero and when, the swarms that ride on it, and a way through the lodge for a hero who looks, whatever the swarms are at when he sets off. World Y grows downward.
 */
class RisingWaterTest extends RouteHero {
    private static final String ROOM = "swamp-fern-lodge";
    private static final float START = 336, BANK_END = 144;
    private static final float[] MARKS = {256, 192, 128};
    private Level level;
    private RisingWater water;

    RisingWaterTest() { super("swamp-1"); }

    private void lodge(boolean longer) {
        setLonger(longer);
        level = inside();
        enter();
    }

    /** The lodge, entered through the heap in the room outside. */
    private Level inside() {
        Level l = h.room("swamp-1", "swamp-fern");
        RoomTraces.enterSide(l, h, l.roomLayout.decoyNamed(ROOM));
        assertEquals(ROOM, l.currentRoomName());
        return l;
    }

    private void enter() {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        water = find(level, RisingWater.class);
        assertNotNull(water);
    }

    private void idle() { h.held.clear(); h.pressed.clear(); level.update(STEP); }
    private float soles() { return feet(level.player.hitboxBounds()); }

    /** Puts him on the nest, where nothing reaches him, which is past the first bank: the plug bursts on the next frame. */
    private void burstFromTheNest() {
        place(level, 885, 112);
        idle();
        assertEquals(State.WARNING, water.state());
    }

    private float secondsUntil(BooleanSupplier done) {
        for (int f = 1; f < 60 * 60; f++) { idle(); if (done.getAsBoolean()) return f * STEP; }
        return fail("never");
    }

    @Test void itWaitsWhileHeStaysOnTheFirstBank() {
        lodge(false);
        place(level, BANK_END - Player.BODY_WIDTH / 2f - 1, 304);
        for (int f = 0; f < 60 * 60; f++) idle();
        assertEquals(State.STILL, water.state());
        assertEquals(START, water.level());
        assertFalse(dead(level));
        place(level, BANK_END - Player.BODY_WIDTH / 2f + 1, 304);
        idle();
        assertEquals(State.WARNING, water.state(), "the middle of his body is past the bank's end");
    }

    @Test void itClimbsATileASecondAndStopsAtEachMark() {
        for (boolean longer : new boolean[]{false, true}) {
            lodge(longer);
            burstFromTheNest();
            float factor = longer ? 2 : 1, from = START;
            assertEquals(.8f * factor, secondsUntil(() -> water.level() < START), .05f);
            for (float mark : MARKS) {
                assertEquals((from - mark) / 16, secondsUntil(() -> water.level() == mark), .06f, "the speed is the same with the assist");
                from = mark;
                if (mark == 128) break;
                assertEquals(1.2f * factor, secondsUntil(water::warns), .05f, "it lies still, then the bubbles come");
                assertEquals(.8f * factor, secondsUntil(() -> water.level() < mark), .05f);
            }
            for (int f = 0; f < 60 * 20; f++) idle();
            assertEquals(State.FULL, water.state());
            assertEquals(128, water.level());
            assertFalse(dead(level), "the nest stays dry");
        }
    }

    /** The card's table: each bank holds until the water is at its top, and then he sinks. */
    @Test void aBankHoldsUntilTheWaterIsAtItsTop() {
        float[][] tops = {{250, 304, 2.8f, 3.6f}, {280, 272, 4.8f, 5.6f}, {340, 240, 8.8f, 11.6f}, {618, 208, 10.8f, 13.6f}, {650, 176, 14.8f, 19.6f}, {855, 144, 16.8f, 21.6f}};
        for (boolean longer : new boolean[]{false, true}) for (float[] top : tops) {
            lodge(longer);
            burstFromTheNest();
            place(level, top[0], top[1]);
            String where = "at " + top[1] + ", longer=" + longer;
            float want = top[longer ? 3 : 2];
            for (int f = 1; f * STEP < want - .1f; f++) idle();
            assertEquals(top[1], soles(), .5f, "he stands " + where);
            assertFalse(dead(level), where);
            for (int f = 0; f < 15; f++) idle();
            assertTrue(soles() > top[1] + 1, "he sinks " + where);
            secondsUntil(() -> dead(level));
        }
    }

    @Test void theSwarmsKeepTheirHeightOverTheWaterAndStopUnderTheRoof() {
        lodge(false);
        burstFromTheNest();
        float lowest = 0, highest = 999;
        for (int f = 0; f < 60 * 30; f++) {
            idle();
            for (MosquitoSwarm swarm : all(level, MosquitoSwarm.class)) {
                float top = swarm.position.y, bottom = top + MosquitoSwarm.HEIGHT;
                assertTrue(bottom <= water.level() - 47.9f, "its foot stays 48 px over the water: " + bottom + " over " + water.level());
                assertTrue(top >= 59.99f, "its top stays 12 px under the roof: " + top);
                if (water.state() == State.FULL) { lowest = Math.max(lowest, top); highest = Math.min(highest, top); }
            }
        }
        assertEquals(62, lowest, .5f);
        assertEquals(60, highest, .5f);
    }

    /** A plank holds while its top is out of the water, and nobody once it is under, though it has not fallen. */
    @Test void aPlankUnderWaterCarriesNobody() {
        lodge(false);
        burstFromTheNest();
        List<FallingPlatform> planks = level.ground.fallingPlatforms;
        assertEquals(2, planks.size());
        for (FallingPlatform plank : planks) {
            secondsUntil(() -> { assertEquals(water.level() > plank.getY(), plank.carries(), "at " + water.level()); return water.level() <= plank.getY(); });
            assertFalse(plank.isFalling() || plank.carries());
        }
    }

    /** The hole and its rim stay on the wall until the water is over their upper edge. */
    @Test void thePlugIsSeenUntilItIsUnder() {
        lodge(false);
        burstFromTheNest();
        float top = 150 - SpriteSheets.LODGE_PLUG.height() / 2f;
        for (float level : new float[]{150, top + 1, top}) {
            secondsUntil(() -> water.level() <= level);
            int[] drawn = {0};
            water.render((Batch) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Batch.class}, (self, call, args) -> {
                if (call.getName().equals("draw") && args.length == 5 && args[2].equals(top)) drawn[0]++;
                return null;
            }));
            assertEquals(water.level() > top ? 1 : 0, drawn[0], "with the water at " + water.level());
        }
    }

    @Test void aSwarmMetAgainHasForgottenTheWater() {
        lodge(false);
        MosquitoSwarm swarm = find(level, MosquitoSwarm.class);
        float placed = swarm.position.y;
        swarm.ride(100, 60);
        swarm.revisit(level.player);
        swarm.ride(16, 60);
        assertEquals(placed - 16, swarm.position.y, .01f);
    }

    @Test void aDeathBuildsTheRoomAnew() {
        lodge(false);
        burstFromTheNest();
        secondsUntil(() -> water.level() < 200);
        enter();
        assertEquals(State.STILL, water.state());
        assertEquals(START, water.level());
        place(level, 250, 304);
        idle();
        assertEquals(304, soles(), .5f, "the banks hold again");
        assertEquals(262, find(level, MosquitoSwarm.class).position.y, 1f);
    }

    /** It is heard when the plug goes and again before each later rise; a rotten bough over ground the water has taken goes under with a splash. */
    @Test void itIsHeardWhenItSetsOff() {
        h.playSounds = true;
        lodge(false);
        h.sounds.clear();
        burstFromTheNest();
        assertTrue(h.sounds.containsAll(List.of("flood_burst")), h.sounds.toString());
        h.sounds.clear();
        secondsUntil(() -> water.level() == MARKS[0]);
        assertFalse(h.sounds.contains("flood_gurgle"), "it climbs without a sound of its own");
        secondsUntil(water::warns);
        assertEquals(1, h.sounds.stream().filter("flood_gurgle"::equals).count());
        secondsUntil(() -> water.state() == State.FULL);
        assertEquals(2, h.sounds.stream().filter("flood_gurgle"::equals).count(), "before the third rise too, and never after the last");
    }

    @Test void aBoughOverDrownedGroundSplashes() {
        h.playSounds = true;
        lodge(false);
        burstFromTheNest();
        secondsUntil(() -> water.level() < 200);
        place(level, 225, 290); // he falls past the bank that is under, through the bough's zone
        h.sounds.clear();
        secondsUntil(() -> all(level, FallingStone.class).get(0).isSpent());
        assertTrue(h.sounds.contains("mire_step"), h.sounds.toString());
    }

    /** The load check of a swarm over a gap 240 px high: a line he can duck or clear long enough is open, one that stays in his way is not. */
    @Test void aSwarmThatStaysInTheWayOfAGapIsRefused() {
        assertNull(MosquitoSwarm.wayProblem(240, 190, 270));
        assertNull(MosquitoSwarm.wayProblem(240, 110, 190));
        assertNotNull(MosquitoSwarm.wayProblem(240, 195, 205));
    }

    @ParameterizedTest @CsvSource(delimiter = '|', value = {
        "256,192,128 | 256,272,128 | its marks rise one over the other",
        "256,192,128 | 250,192,128 | on the 16 px grid",
        "256,192,128 | high | needs marks",
        "256,192,128 | 256,192,112 | its last mark is less than 16 px under the room",
        "value=\"144.0\" | value=\"150.0\" | no dry bank ends at its bankEnd 150",
        "value=\"150.0\" | value=\"340.0\" | its plug (plugX, plugY) hangs on the back wall",
        "y=\"336\" width=\"928\" height=\"32\" | y=\"336\" width=\"928\" height=\"16\" | reaches down to the room's lower edge",
        "y=\"336\" width=\"928\" height=\"32\" | y=\"288\" width=\"928\" height=\"80\" | no dry bank ends at its bankEnd 144",
        "x=\"505\" y=\"262\" | x=\"505\" y=\"326\" | needs a floor under x 493 (with the water at 336)",
        "value=\"72.0\" | value=\"100.0\" | a bough in a roof this low (96.0 px over the floor",
        "name=\"isVertical\" type=\"bool\" value=\"true\" | name=\"isVertical\" type=\"bool\" value=\"false\" | a swarm over rising water flies up and down",
    })
    void aLodgeThatBreaksTheCardFailsToLoad(String from, String to, String reason, @TempDir Path directory) throws IOException {
        String map = lodgeAlone();
        RoomChecksTest.load(h, directory, Map.of("tested", map));
        assertTrue(map.contains(from));
        assertRefused(map.replace(from, to), reason, directory);
    }

    /** At the height of the banks' way, neither ducked nor jumped: the check of the whole room asks {@link MosquitoSwarm#wayProblem} too. */
    @Test void aLodgeWhoseSwarmStaysInTheWayFailsToLoad(@TempDir Path directory) throws IOException {
        String narrow = lodgeAlone().replace("y=\"262\"", "y=\"200\"").replace("value=\"4.5\"", "value=\"0.25\"");
        assertRefused(narrow, "leaves no way past", directory);
    }

    private void assertRefused(String map, String reason, Path directory) {
        String said = String.valueOf(assertThrows(RuntimeException.class, () -> RoomChecksTest.load(h, directory, Map.of("tested", map))).getMessage());
        assertTrue(said.contains(reason), said);
    }

    /** The shipped lodge as a room of its own. */
    private static String lodgeAlone() throws IOException {
        return Files.readString(Path.of("../assets/tiles/swamp/" + ROOM + ".tmx")).replace(ROOM, "tested").replace("type=\"SideRoom\"", "type=\"Room\"")
            .replaceAll("<property name=\"(cave|lodge)\" type=\"bool\" value=\"true\"/>", "").replaceAll("<object [^>]*type=\"ReturnPortal\"[^>]*/>", "");
    }

    /** Where he jumps off a plank: at once, high over a swarm that is low, or from its far end, under one that is high; the last is where he leaves the upper bank. */
    private static final float[][] OFF = {
        {468, 782, 718}, {468, 782, 706}, {468, 796, 718}, {468, 796, 706}, {468, 811, 718}, {468, 811, 706},
        {484, 782, 718}, {484, 782, 706}, {484, 796, 718}, {484, 796, 706}, {484, 811, 718}, {484, 811, 706},
        {499, 782, 718}, {499, 782, 706}, {499, 796, 718}, {499, 796, 706}, {499, 811, 718}, {499, 811, 706}};
    private static final int WAIT_STEP = 6, LONGEST_WAIT = 300;

    /** The hero of a fixed plan, who waits {@code first} frames before the gap in the middle chamber and {@code second} before the one in the upper, and jumps off the planks at {@code off}. */
    private Hero plan(int first, int second, float[] off) {
        return script(hop(143, 240), hop(262, 290), hop(300, 340), walkTo(390), pause(first), hop(397, 466), hop(off[0], 553), fallen(),
            hop(600, 626), hop(636, 660), walkTo(668), pause(second), hop(off[2], 780), hop(off[1], 866), hop(876, 900), walkTo(940));
    }

    /** Short of the leading bough, until it is down. */
    private static Step fallen() {
        return waitFor(l -> {
            for (FallingStone bough : all(l, FallingStone.class)) if (bough.ahead()) return bough.isSpent();
            return true;
        });
    }

    private static Step pause(int frames) {
        int[] left = {frames};
        return (l, me) -> left[0]-- <= 0;
    }

    /** Whatever both swarms are at when he leaves the bank, some wait at the gaps leads through, without the assist and with it. */
    @Test void fromTheFirstBankThereIsAWayThroughAtEveryPhaseOfBothSwarms() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = inside();
            int worst = 0, best = Integer.MAX_VALUE, atOnce = 0, n = 0, stuck = 0;
            StringBuilder where = new StringBuilder();
            for (int a = 0; a < 16; a++) for (int b = 0; b < 14; b++, n++) {
                if (b == 0) Arrays.fill(lost, false);
                int found = quickest(l, a / 16f, b / 14f);
                if (found < 0) { stuck++; where.append(' ').append(a).append('/').append(b); continue; }
                if (waited == 0) atOnce++;
                worst = Math.max(worst, found);
                best = Math.min(best, found);
            }
            System.out.printf(Locale.ROOT, "LODGE longer=%s: %d phases, %d without a way%s; no wait passes %d; fastest %.2f s, slowest %.2f s%n", longer, n, stuck, where, atOnce, best * STEP, worst * STEP);
            assertEquals(0, stuck, where.toString());
            assertEquals(longer ? 10.27f : 10.13f, best * STEP, PIN_MARGIN, "the mastered route, longer=" + longer);
            assertTrue(worst * STEP < 15.3f, "the longest he has to look: " + worst * STEP);
        }
        setLonger(false);
    }

    /** The frames {@link #quickest} had him stand. */
    private int waited;

    /** By the first wait and the first jump's place: the lower swarm has had him, whatever he would have done in the upper chamber. */
    private final boolean[] lost = new boolean[(LONGEST_WAIT / WAIT_STEP + 1) * OFF.length];

    /** The frames of the plan with the least waiting that passes, or -1. */
    private int quickest(Level l, float one, float two) {
        for (waited = 0; waited <= LONGEST_WAIT; waited += WAIT_STEP)
            for (int second = 0; second <= waited; second += WAIT_STEP)
                for (int i = 0; i < OFF.length; i++) {
                    int key = (waited - second) / WAIT_STEP * OFF.length + i / 6;
                    if (lost[key]) continue;
                    int f = passes(l, one, two, plan(waited - second, second, OFF[i]));
                    if (f > 0) return f;
                    lost[key] = right(l.player.hitboxBounds()) < 640;
                }
        return -1;
    }

    /** Runs {@code hero} with the swarms these shares of their cycles along. */
    private int passes(Level l, float one, float two, Hero hero) {
        return run(l, 0, x -> {
            List<MosquitoSwarm> swarms = all(x, MosquitoSwarm.class);
            for (int i = 0; i < swarms.size(); i++) { // the two over the first gap are as many seconds along
                float line = i % 2 == 0 ? 80 : 70, seconds = (i % 2 == 0 ? one : two) * 2 * line / MosquitoSwarm.SPEED;
                for (int f = 0; f < Math.round(seconds / STEP); f++) swarms.get(i).updateEnemy(STEP);
            }
            return hero;
        });
    }
}
