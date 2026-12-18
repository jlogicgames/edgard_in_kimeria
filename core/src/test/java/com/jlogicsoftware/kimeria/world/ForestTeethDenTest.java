package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-teeth-den} (#995, D306, {@code docs/WOLF_DENS.md}): the den under the last pit of {@code forest-teeth}, five wolves in a row on a floor with no way up and out, a climb of two
 * platforms to a portal at the far wall, and lore page 7 on the first platform. The hero is dropped in through the pit as in the game (the room is built from the host room, the hero falls
 * until the game takes him in, a death then sets him on the landing ledge). The learned escape is {@link ForestTeethDenRoute}, a hero who reads the wolves; the sweep replays the keys of one such
 * run from 121 start moments, 0 to 12 s in 0.1 s steps, as {@code ForestCopseDenTest} does. World Y grows downward.
 */
class ForestTeethDenTest {
    static final String HOST = "forest-teeth", DEN = "forest-teeth-den";
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int[] KEYS = {Input.Keys.D, Input.Keys.J, Input.Keys.W, Input.Keys.L, Input.Keys.A, Input.Keys.K};
    private static final int LAST_START = 60 * 12, START_STEP = 6, LONGEST = 60 * 120;
    /** Measured, pinned (2026-12-18, #995): the escapes of the 121 start moments 0-12 s, 0.1 s apart (10.7 %), and the band the card promises: D277's ±3 points around it, 11 to 15 of 121 inside the aim's 9 to 15 %. */
    private static final int ESCAPES = 13, SWEEP_RUNS = 121, BAND_LOW = 11, BAND_HIGH = 15;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    /** The den, the hero on the landing ledge at the first frame of the room's clocks: dropped in through the pit, then the room set again, as a death does. */
    Level den() {
        Level level = h.room("forest-3", HOST);
        RoomTraces.enterSide(level, h, level.roomLayout.decoyNamed(DEN));
        level.playerDied();
        level.resetCurrentRoom(fresh());
        assertEquals(DEN, level.currentRoomName());
        return level;
    }

    static <T> List<T> all(Level level, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) found.add(type.cast(o));
        return found;
    }

    private enum End { OUT, HIT, TIMEOUT }

    private End end;

    /** One run of the hero who reads the wolves, after {@code wait} frames of standing on the ledge: the keys of every frame (held and pressed bits of {@link #KEYS}), or null. */
    private List<int[]> read(Level level, int wait) {
        ForestTeethDenRoute route = new ForestTeethDenRoute(level);
        List<int[]> keys = new ArrayList<>();
        for (int f = 0; f < wait + LONGEST; f++) {
            h.held.clear();
            h.pressed.clear();
            if (f >= wait) route.drive(level, h.held, h.pressed);
            keys.add(bits());
            level.update(STEP);
            if (level.player.isGotHit()) { end = End.HIT; return null; }
            if (level.atRoomExit()) { end = End.OUT; return keys; }
        }
        end = End.TIMEOUT;
        return null;
    }

    private int[] bits() {
        int held = 0, pressed = 0;
        for (int k = 0; k < KEYS.length; k++) {
            if (h.held.contains(KEYS[k])) held |= 1 << k;
            if (h.pressed.contains(KEYS[k])) pressed |= 1 << k;
        }
        return new int[]{held, pressed};
    }

    /** The recorded keys played from {@code delay} frames after the room opened (then D held): the seconds to the portal, or a negative number when he is hit or never gets there. */
    private float replay(List<int[]> keys, int delay) {
        Level level = den();
        for (int f = 0; f < delay + keys.size() + 600; f++) {
            h.held.clear();
            h.pressed.clear();
            if (f >= delay && f - delay < keys.size()) {
                int[] k = keys.get(f - delay);
                for (int j = 0; j < KEYS.length; j++) {
                    if ((k[0] >> j & 1) != 0) h.held.add(KEYS[j]);
                    if ((k[1] >> j & 1) != 0) h.pressed.add(KEYS[j]);
                }
            } else if (f >= delay) h.held.add(Input.Keys.D);
            level.update(STEP);
            if (level.player.isGotHit()) return -(f + 1) * STEP;
            if (level.atRoomExit()) return (f + 1) * STEP;
        }
        return -1;
    }

    /**
     * The den is a gamble the player usually loses: a hero who has learned one escape (stand to be seen at each wolf's lookout, meet it at its station, the sword at its wind-up and as it
     * recovers, the two jumps of the climb) and replays exactly those keys from each of the 121 start moments gets out in {@link #ESCAPES} (about 1 in 10); the rest die at a wolf.
     */
    @Test void aHeroWhoReplaysTheLearnedEscapeFromAnyStartMomentGetsOutAboutOnceInTen() {
        List<int[]> keys = read(den(), 0);
        assertNotNull(keys, "the learned run gets out: " + end);
        float zero = replay(keys, 0);
        assertTrue(zero > 0, "the recorded keys replay to the same end");
        int out = 0, runs = 0;
        for (int delay = 0; delay <= LAST_START; delay += START_STEP) { runs++; if (replay(keys, delay) > 0) out++; }
        assertEquals(SWEEP_RUNS, runs);
        assertTrue(out >= BAND_LOW && out <= BAND_HIGH, "about 1 in 10 get out: " + out + " of " + runs);
        assertEquals(ESCAPES, out, "pinned: " + out + " of " + runs);
    }

    /** A hero who looks at the wolves and acts gets out from every start moment: the den is a gamble only for one who plays blind keys. */
    @Test void aHeroWhoReadsTheWolvesGetsOutFromEveryStartMoment() {
        for (int wait = 0; wait <= LAST_START; wait += 120) assertNotNull(read(den(), wait), "start moment " + wait / 60f + " s: " + end);
    }

    @Test void aHeroWhoOnlyWalksForwardNeverGetsOut() {
        for (int delay = 0; delay <= LAST_START; delay += START_STEP) {
            Level level = den();
            boolean out = false;
            for (int f = 0; f < delay + 60 * 40 && !out && !level.player.isGotHit(); f++) {
                h.held.clear();
                h.pressed.clear();
                if (f >= delay) h.held.add(Input.Keys.D);
                level.update(STEP);
                out = level.atRoomExit();
            }
            assertFalse(out, "walking in a line gets nobody out: start " + delay / 60f + " s");
        }
    }

    /** A hero who swings all the way and never waits for a wolf does no better (the blind runner of the Forest, D228). */
    @Test void aHeroWhoWalksSwingingTheSwordTheWholeWayNeverGetsOut() {
        for (int delay = 0; delay <= LAST_START; delay += START_STEP * 4) {
            Level level = den();
            boolean out = false;
            for (int f = 0; f < delay + 60 * 40 && !out && !level.player.isGotHit(); f++) {
                h.held.clear();
                h.pressed.clear();
                if (f >= delay) {
                    h.held.add(Input.Keys.D);
                    if (!level.player.isSwinging()) { h.held.add(Input.Keys.K); h.pressed.add(Input.Keys.K); }
                }
                level.update(STEP);
                out = level.atRoomExit();
            }
            assertFalse(out, "start " + delay / 60f + " s");
        }
    }

    @Test void theDenHangsUnderTheLastPitOfTheTeethAndOpensItsWayBackAfterTenDeaths() {
        Level level = h.room("forest-3", HOST);
        RoomLayout.Decoy pit = level.roomLayout.decoyNamed(DEN);
        assertTrue(pit.den());
        assertEquals(10, pit.deaths(), "the way back opens at the tenth death in a row, not the fifteenth of a cave");
        assertEquals(1200, pit.rect().x, 0.01f);
        assertEquals(48, pit.rect().width, 0.01f, "a 48 px pit: the hero cannot walk through it, and a jump clears it");
        assertTrue(pit.start().x >= pit.rect().x + pit.rect().width, "he comes out on the floor behind the pit, never before it");
        assertEquals(208, pit.shaft().height, 0.01f, "the shaft from the room's top to the landing ledge's top at y 208");
    }

    @Test void fiveWolvesStandInARowAndNoCoinLies() {
        Level level = den();
        List<Wolf> wolves = all(level, Wolf.class);
        assertEquals(5, wolves.size());
        wolves.sort((a, b) -> Float.compare(a.position.x, b.position.x));
        for (int i = 0; i < 5; i++) {
            Rectangle body = wolves.get(i).hitboxBounds();
            assertTrue(body.x - level.ground.bounds().x >= ForestTeethDenRoute.LOWS[i], "wolf " + i + " stands in its range");
        }
        assertEquals(0, level.objects.stream().filter(o -> o instanceof Collectable c && c.type() == ItemType.COIN).count(), "no coin: the page is the treasure (D305, D306)");
    }

    /** Page 7 lies on the first platform of the climb, which the escape passes, and is his when he is carried out (D205). */
    @Test void thePageOnTheFirstPlatformIsTakenOnTheEscapeAndKeptWhenCarriedOut() {
        Level level = den();
        assertEquals(0, h.game().artifacts().pagesMask());
        assertNotNull(read(level, 0), "out: " + end);
        assertEquals(1 << 6, h.game().artifacts().pagesMask(), "page 7");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertFalse(level.inSideRoom());
        level.resetCurrentRoom(fresh());
        assertEquals(1 << 6, h.game().artifacts().pagesMask(), "carried out, it is his");
    }

    /** A death in the den takes the page back with the room (D26). */
    @Test void aDeathInTheDenLosesThePageAgain() {
        Level level = den();
        ForestTeethDenRoute route = new ForestTeethDenRoute(level);
        for (int f = 0; f < LONGEST && h.game().artifacts().pagesMask() == 0; f++) {
            h.held.clear();
            h.pressed.clear();
            route.drive(level, h.held, h.pressed);
            level.update(STEP);
        }
        assertEquals(1 << 6, h.game().artifacts().pagesMask(), "taken");
        level.resetCurrentRoom(fresh());
        assertEquals(0, h.game().artifacts().pagesMask(), "D26: lost with the room");
    }
}
