package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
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
    private static final float COPSE_X = RoomEdge.x("forest-3", "forest-copse");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float ROOM_X = RoomEdge.x("forest-3", "forest-copse-den");
    private static final int START_STEP = 6, LAST_START = 720;
    /** Measured, pinned (2026-12-12, #960): the escapes of the 121 start moments 0-12 s, 0.1 s apart (9.9 %), and the band the card promises: D277's ±3 points around the measured 9.9 % (6.9 to 12.9 %) inside the aim's 9 to 15 %, 11 to 15 of 121. */
    private static final int ESCAPES = 12, SWEEP_RUNS = 121, BAND_LOW = 11, BAND_HIGH = 15;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level longRoom() { return h.room("forest-3", "forest-copse"); }

    /** The hero in the long room's decoy and through it: the den, at its start. */
    private Level den() {
        Level level = longRoom();
        Rectangle decoy = level.roomLayout.decoyNamed("forest-copse-den").rect();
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

    @Test void theDenIsATwoScreenSideRoomWithTheCardsCrowd() {
        Level level = den();
        assertTrue(level.inSideRoom());
        assertEquals("forest-copse-den", level.sideRoomName());
        Rectangle room = level.ground.bounds();
        assertEquals(ROOM_X, room.x, 0.01f);
        assertEquals(1280, room.width, 0.01f, "two screens wide (#960): the portal is out of view from the start");
        assertEquals(4, all(level, Beetle.class).size());
        assertEquals(4, all(level, FlyingBeetle.class).size());
        assertEquals(4, all(level, Spider.class).size());
        assertEquals(10, all(level, Bat.class).size(), "ten bats on two screens (#1103)");
        assertEquals(10, all(level, com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm.class).size(), "and ten swarms (#1103)");
        assertEquals(0, all(level, FireballRefill.class).size(), "the fireball lies in the long room now (#960)");
        assertEquals(4, all(level, com.jlogicsoftware.kimeria.entity.items.Carryable.class).size(), "two stones a screen");
        assertEquals(6, all(level, com.jlogicsoftware.kimeria.entity.objects.ThornTrap.class).size(), "three thorn roots a screen");
        assertEquals(30, all(level, com.jlogicsoftware.kimeria.entity.objects.FallingStone.class).size(), "thirty falling stones on two screens (#1104)");
        assertTrue(level.roomLayout.rooms.get(level.roomLayout.decoyNamed("forest-copse-den").sideRoom()).exit().x - ROOM_X > 1200);
        List<com.jlogicsoftware.kimeria.entity.items.Collectable> coins = all(level, com.jlogicsoftware.kimeria.entity.items.Collectable.class).stream()
            .filter(c -> c.type() == com.jlogicsoftware.kimeria.entity.items.ItemType.COIN).toList();
        assertEquals(1, coins.size(), "one coin a cave (D305): the den's other two, ids 37 and 39, lie in new caves");
        assertEquals(1228, coins.get(0).position.x - ROOM_X, 0.01f, "the one coin (id 57) lies at the end of the second screen, on the floor");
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
        assertTrue(zero > 0 && zero < 12, "the learned run itself gets out, in " + zero + " s");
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

    /** Continue with a saved side-trip mark (D205) on the real map: the long room opens with the hero on the decoy's ledge at its {@code DecoyStart}, beside the decoy and not in it. */
    @Test void continueWithASavedSideTripOpensTheCopseAtItsDecoyStart() {
        Level level = h.roomOf("forest-3", 0);
        assertTrue(level.startAtDecoy("forest-copse-den", fresh()));
        assertEquals("forest-copse", level.currentRoomName());
        assertEquals(COPSE_X + 1512f, level.player.position.x, 0.01f, "the DecoyStart marker of forest-copse.tmx");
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
        assertEquals(COPSE_X + 24f, level.player.position.x, 0.01f, "the RoomStart of forest-copse");
        assertEquals(256f, level.player.position.y, 0.01f);
    }

    /** The fireball charge of #855 left the den (#960): it is a floor pickup on the required route of the long room, so a hero who comes back through the decoy still has it from there. */
    @Test void theFireballLiesInTheLongRoomOnTheRequiredRoute() {
        Level level = longRoom();
        List<FireballRefill> refills = all(level, FireballRefill.class);
        assertEquals(1, refills.size());
        assertEquals(304 - 16, refills.get(0).position.y, 0.01f, "it rests on the floor");
        Rectangle decoy = level.roomLayout.decoyNamed("forest-copse-den").rect();
        assertTrue(refills.get(0).position.x < decoy.x - 400, "it lies well before the decoy, on the way");
    }
}
