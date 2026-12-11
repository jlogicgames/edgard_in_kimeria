package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The side room of the first decoy, {@code forest-copse-den} (#855, D205), through the real map and real Level updates: the one-screen
 * crowd the decoy leads to, its prize (a fireball charge rolled back by a death and kept on the return), and the rate at which a hero
 * who has learned one escape and replays it from any start moment gets out (about 1 in 10, the author's figure). Room x 8736-9376;
 * the floor top is y 304. World Y grows downward.
 */
class ForestCopseDenTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float ROOM_X = ForestCopseDenRoute.ROOM_X;
    private static final int START_STEP = 6, LAST_START = 720;
    /** Measured, pinned (2026-12-06, #855): the escapes of the 121 start moments 0-12 s, 0.1 s apart, and the band the card promises. */
    private static final int ESCAPES = 12, SWEEP_RUNS = 121, BAND_LOW = 8, BAND_HIGH = 16;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level longRoom() { return h.room("forest-3", "forest-copse"); }

    /** The hero in the long room's decoy and through it: the den, at its start. */
    private Level den() {
        Level level = longRoom();
        Rectangle decoy = level.roomLayout.decoys.get(0).rect();
        level.player.position.set(decoy.x + decoy.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, decoy.y + decoy.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        assertTrue(level.atDecoy(), "the hero stands in the decoy");
        level.rangedStock.restore(1);   // one charge goes in with him, so a charge won there shows
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-copse-den", level.currentRoomName());
        return level;
    }

    private static <T> List<T> all(Level level, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) found.add(type.cast(o));
        return found;
    }

    private static FireballRefill prize(Level level) { return all(level, FireballRefill.class).get(0); }

    @Test void theDenIsAOneScreenSideRoomWithTheCardsCrowd() {
        Level level = den();
        assertTrue(level.inSideRoom());
        assertEquals("forest-copse-den", level.sideRoomName());
        Rectangle room = level.currentRoomBounds();
        assertEquals(ROOM_X, room.x, 0.01f);
        assertEquals(640, room.width, 0.01f, "one screen wide: the return portal is in view from the start");
        assertEquals(2, all(level, Beetle.class).size());
        assertEquals(2, all(level, FlyingBeetle.class).size());
        assertEquals(2, all(level, Spider.class).size());
        assertEquals(2, all(level, Bat.class).size());
        assertEquals(1, all(level, FireballRefill.class).size());
        assertEquals(2, all(level, com.jlogicsoftware.kimeria.entity.items.Carryable.class).size(), "two stones");
        assertEquals(3, all(level, com.jlogicsoftware.kimeria.entity.objects.ThornTrap.class).size(), "three thorn roots");
        assertEquals(5, all(level, com.jlogicsoftware.kimeria.entity.objects.FallingStone.class).size(), "five falling stones (#873)");
        assertTrue(level.roomLayout.rooms.get(level.roomLayout.linearCount).exit().x - ROOM_X < 640);
    }

    /** One run of the learned route keys from {@code delay} frames after the start; the seconds to the portal, or the negative seconds to the hit. */
    private float replay(List<int[]> keys, int[] all, int delay) {
        Level level = den();
        for (int f = 0; f < delay + keys.size() + 120; f++) {
            h.held.clear(); h.pressed.clear();
            if (f >= delay && f - delay < keys.size()) {
                int[] k = keys.get(f - delay);
                for (int j = 0; j < all.length; j++) { if ((k[0] >> j & 1) != 0) h.held.add(all[j]); if ((k[1] >> j & 1) != 0) h.pressed.add(all[j]); }
            } else if (f >= delay) h.held.add(Input.Keys.D);
            level.update(STEP);
            if (level.player.isGotHit()) return -(f + 1) * STEP;
            if (level.atRoomExit()) return (f + 1) * STEP;
        }
        return -1000;
    }

    /** The mastered escape (stones thrown from 100 px) played live from the start, as the keys it pressed. */
    private List<int[]> learned(int[] all) {
        List<int[]> keys = new ArrayList<>();
        Level level = den();
        ForestCopseDenRoute route = new ForestCopseDenRoute(level, 100, 100);
        for (int f = 0; f < 60 * 40; f++) {
            h.held.clear(); h.pressed.clear();
            route.drive(level, h.held, h.pressed);
            int held = 0, pressed = 0;
            for (int k = 0; k < all.length; k++) { if (h.held.contains(all[k])) held |= 1 << k; if (h.pressed.contains(all[k])) pressed |= 1 << k; }
            keys.add(new int[]{held, pressed});
            level.update(STEP);
            assertFalse(level.player.isGotHit(), "the mastered route is never hit: frame " + f);
            if (level.atRoomExit()) return keys;
        }
        fail("the learned route never reached the portal");
        return keys;
    }

    private static final int[] KEYS = {Input.Keys.D, Input.Keys.J, Input.Keys.W, Input.Keys.L, Input.Keys.A};

    /**
     * The den is a gamble the player usually loses (#855): a hero who has learned one escape (stones thrown at the beetles from 100 px,
     * two jumps over roots) and replays exactly those keys from each of the 121 start moments 0-12 s, 0.1 s apart, gets out in
     * {@link #ESCAPES} (about 1 in 10); the rest die at the first beetle, the bat or the second pair.
     */
    @Test void aHeroWhoReplaysTheLearnedEscapeFromAnyStartMomentGetsOutAboutOnceInTen() {
        List<int[]> keys = learned(KEYS);
        float zero = replay(keys, KEYS, 0);
        assertTrue(zero > 0 && zero < 8, "the learned run itself gets out, in " + zero + " s");
        int out = 0, runs = 0;
        for (int delay = 0; delay <= LAST_START; delay += START_STEP) { runs++; if (replay(keys, KEYS, delay) > 0) out++; }
        assertEquals(SWEEP_RUNS, runs);
        assertTrue(out >= BAND_LOW && out <= BAND_HIGH, "about 1 in 10 get out: " + out + " of " + runs);
        assertEquals(ESCAPES, out, "pinned: " + out + " of " + runs);
    }

    @Test void aHeroWhoOnlyWalksForwardNeverGetsOut() {
        for (int delay = 0; delay <= LAST_START; delay += START_STEP) {
            Level level = den();
            boolean out = false;
            for (int f = 0; f < delay + 60 * 12 && !out && !level.player.isGotHit(); f++) {
                h.held.clear(); h.pressed.clear();
                if (f >= delay) h.held.add(Input.Keys.D);
                level.update(STEP);
                out = level.atRoomExit();
            }
            assertFalse(out, "walking in a line gets nobody out: start " + delay / 60f + " s");
        }
    }

    @Test void theLearnedEscapeNeverTakesThePrize() {
        Level level = den();
        ForestCopseDenRoute route = new ForestCopseDenRoute(level, 100, 100);
        int before = level.rangedStock.count();
        for (int f = 0; f < 60 * 40 && !level.atRoomExit(); f++) { h.held.clear(); h.pressed.clear(); route.drive(level, h.held, h.pressed); level.update(STEP); }
        assertTrue(level.atRoomExit());
        assertFalse(prize(level).isRemoved(), "the way out never touches the prize");
        assertEquals(before, level.rangedStock.count(), "the way out never needs the charge");
    }

    /** Continue with a saved side-trip mark (D205) on the real map: the long room opens with the hero on the decoy's ledge at its {@code DecoyStart}, beside the decoy and not in it. */
    @Test void continueWithASavedSideTripOpensTheCopseAtItsDecoyStart() {
        Level level = h.roomOf("forest-3", 0);
        assertTrue(level.startAtDecoy("forest-copse-den", fresh()));
        assertEquals("forest-copse", level.currentRoomName());
        assertEquals(8328f, level.player.position.x, 0.01f, "the DecoyStart marker of forest-2.tmx");
        assertEquals(160f, level.player.position.y, 0.01f);
        assertFalse(level.atDecoy(), "he stands beside the decoy, not in it");
        assertFalse(level.inSideRoom(), "Continue never opens the den itself");
    }

    /** The first death after that Continue is D3's: back to the long room's own start at the left end, never to the ledge. */
    @Test void theFirstDeathAfterThatContinueRespawnsAtTheLongRoomsStart() {
        Level level = h.roomOf("forest-3", 0);
        level.startAtDecoy("forest-copse-den", fresh());
        level.resetCurrentRoom(fresh());
        assertEquals("forest-copse", level.currentRoomName());
        assertEquals(6840f, level.player.position.x, 0.01f, "the RoomStart of forest-copse");
        assertEquals(256f, level.player.position.y, 0.01f);
    }

    @Test void theFireballChargeWonInTheDenIsRolledBackByADeathThereAndKeptOnTheReturn() {
        Level level = den();
        int before = level.rangedStock.count();
        prize(level).collideWithPlayer();
        assertEquals(before + 1, level.rangedStock.count());
        level.resetCurrentRoom(fresh());
        assertEquals("forest-copse-den", level.currentRoomName(), "a death in the den stays in the den");
        assertEquals(before, level.rangedStock.count(), "the charge is rolled back with the room");
        assertFalse(prize(level).isRemoved(), "and is there to be fetched again");
        prize(level).collideWithPlayer();
        var exit = level.roomLayout.rooms.get(level.roomLayout.linearCount).exit();
        level.player.position.set(exit.x + exit.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, exit.y + exit.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        assertTrue(level.atRoomExit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals("forest-copse", level.currentRoomName());
        assertEquals(before + 1, level.rangedStock.count(), "the charge is his on the return");
        Rectangle decoy = level.roomLayout.decoys.get(0).rect();
        assertTrue(level.player.centerX() < decoy.x, "he stands beside the decoy, at the marker, not in it");
        assertFalse(level.atDecoy());
    }
}
