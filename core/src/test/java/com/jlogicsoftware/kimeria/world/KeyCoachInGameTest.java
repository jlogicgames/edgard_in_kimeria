package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.ui.KeyCoach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The keyboard and gamepad tutorial through the real hero and the real maps (#979, D282): each key is named in the label above the hero at its
 * first use, for the device in use, and is gone for good once the action is done. {@code KeyCoachTest} pins the state machine alone; this
 * pins the wiring: how long a prompt stays, that a retried room shows it again, the zones authored in the rooms of {@code forest-0} and {@code forest-1}, the label text and the actions that end each step.
 */
class KeyCoachInGameTest {
    private static final float LADDER_ROOM_X = RoomEdge.x("forest-0", "forest-0-ladder");
    private static final float STONE_ROOM_X = RoomEdge.x("forest-0", "forest-0-stone");
    private static final float MOB_ROOM_X = RoomEdge.x("forest-1", "forest-1-mob");
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private void frame(Level level, int n) { for (int i = 0; i < n; i++) { level.update(HeadlessLevelHarness.STEP); h.pressed.clear(); } }

    /** The hero stands at {@code x} on the floor with the keyboard (A and D together hold no direction but make the keyboard the device). */
    private String labelOnKeyboard(Level level, float x) {
        level.player.position.set(x, 272);
        h.held.clear(); h.held.add(Input.Keys.A); h.held.add(Input.Keys.D);
        frame(level, 3);
        h.held.clear();
        return level.player.contextHint();
    }

    /** The gamepad is the device in use: its Down is held for a frame (it moves nothing sideways) and let go. */
    private String labelOnPad(Level level, float x) {
        level.player.position.set(x, 272);
        h.padDown = true;
        frame(level, 2);
        h.padDown = false;
        return level.player.contextHint();
    }

    private void seconds(Level level, float s) { for (int i = 0; i < Math.round(s * 60); i++) { frame(level, 1); level.player.contextHint(); } } // the HUD asks every frame

    @Test void walkIsNamedAtTheStartStaysReadableAfterTheFirstStepsAndGoesAfterTheHold() {
        Level level = h.room("forest-0", "forest-0-lever");
        assertEquals("A / D: Move", labelOnKeyboard(level, 64));
        h.held.add(Input.Keys.D);
        seconds(level, 1f);
        h.held.clear();
        assertTrue(h.keyCoach.over(KeyCoach.Step.MOVE), "walked");
        assertEquals("A / D: Move", level.player.contextHint(), "walking off at once still leaves it to be read");
        seconds(level, KeyCoach.MIN_SHOW_SECONDS);
        assertEquals("", level.player.contextHint());
        assertEquals("", labelOnKeyboard(level, 64), "back at the start, in the same visit, it does not return");
    }

    @Test void aRetriedRoomNamesItsKeyAgain() {
        Level level = h.room("forest-0", "forest-0-lever");
        labelOnKeyboard(level, 64);
        h.held.add(Input.Keys.D); seconds(level, 1f); h.held.clear();
        seconds(level, KeyCoach.MIN_SHOW_SECONDS);
        assertEquals("", level.player.contextHint());
        level.resetCurrentRoom(level.player); // the death retry, a restart or entering the room again
        assertEquals("A / D: Move", labelOnKeyboard(level, 64));
    }

    @Test void beforeAnyKeyIsUsedAConnectedGamepadIsTheGuess() {
        h.padConnected = true;
        Level level = h.room("forest-0", "forest-0-lever");
        level.player.position.set(64, 272);
        frame(level, 3);
        assertEquals("Left stick / D-pad: Move", level.player.contextHint(), "the player skipped the book with the pad: no keyboard text");
        labelOnKeyboard(level, 64);
        assertEquals("A / D: Move", level.player.contextHint(), "a key in use wins");
    }

    @Test void walkIsNamedInTheLeftHandedSet() {
        h.leftHanded = true;
        Level level = h.room("forest-0", "forest-0-lever");
        assertEquals("Left / Right: Move", labelOnKeyboard(level, 64));
    }

    @Test void walkIsNamedForTheGamepad() {
        Level level = h.room("forest-0", "forest-0-lever");
        assertEquals("Left stick / D-pad: Move", labelOnPad(level, 64));
    }

    @Test void jumpIsNamedAtTheThornRootsAndEndsOnTheFirstJump() {
        Level level = h.room("forest-0", "forest-0-ladder");
        assertEquals("", labelOnKeyboard(level, LADDER_ROOM_X - 16), "not before the obstacle");
        assertEquals("J: Jump", labelOnKeyboard(level, LADDER_ROOM_X + 104));
        h.pressed.add(Input.Keys.J); h.held.add(Input.Keys.J);
        frame(level, 2);
        h.held.clear();
        assertTrue(h.keyCoach.over(KeyCoach.Step.JUMP));
        assertEquals("J: Jump", level.player.contextHint(), "jumped at once: still readable");
        seconds(level, KeyCoach.MIN_SHOW_SECONDS);
        assertEquals("", labelOnKeyboard(level, LADDER_ROOM_X + 104), "done and read: it does not return in the same visit");
    }

    @Test void jumpOnTheGamepadNamesItsButton() {
        Level level = h.room("forest-0", "forest-0-ladder");
        assertEquals("A: Jump", labelOnPad(level, LADDER_ROOM_X + 104));
    }

    @Test void throwIsNamedOnlyWhileTheStoneIsCarriedAndEndsOnTheThrow() {
        Level level = h.room("forest-0", "forest-0-stone");
        assertEquals("", labelOnKeyboard(level, STONE_ROOM_X + 116), "no stone in hand, no prompt");
        Carryable stone = level.objects.stream().filter(Carryable.class::isInstance).map(Carryable.class::cast).findFirst().orElseThrow();
        float bodyRight = STONE_ROOM_X + 316; // as StoneLessonTest.giveStoneAt: the hero stands at the stone, faces it and picks it up (Up alone interacts, D126)
        level.player.position.set(bodyRight - HeroBody.RIGHT, 256);
        frame(level, 2);
        stone.restore(new Carryable.Snapshot(bodyRight - 11, 292, 0, 0, false, false));
        frame(level, 1);
        h.held.add(Input.Keys.D); frame(level, 1); h.held.clear(); frame(level, 1);
        h.held.add(Input.Keys.W); frame(level, 1); h.held.clear(); frame(level, 1);
        assertNotNull(level.player.carriedObject(), "the stone is in hand");
        h.held.add(Input.Keys.A); h.held.add(Input.Keys.D); frame(level, 2); h.held.clear();
        // In the stone room the carry label (D126, "S: Put down" over "L: Throw") already names the key and wins the channel; the tutorial's own prompt
        // would show where no control label stands. Either way the key is named while the stone is in hand.
        assertTrue(level.player.contextHint().contains("L: Throw"), level.player.contextHint());
        h.pressed.add(Input.Keys.L); h.held.add(Input.Keys.L);
        frame(level, 2);
        h.held.clear();
        assertNull(level.player.carriedObject(), "thrown");
        assertTrue(h.keyCoach.over(KeyCoach.Step.THROW));
        seconds(level, KeyCoach.MIN_SHOW_SECONDS);
        assertFalse(level.player.contextHint().contains("Throw"), "nothing named once the stone is thrown and the hold is over");
    }

    @Test void swordIsNamedInTheFirstMonstersRoomAndEndsOnTheFirstSwing() {
        Level level = h.room("forest-1", "forest-1-mob");
        assertEquals("K: Sword", labelOnKeyboard(level, MOB_ROOM_X + 140));
        assertEquals("X/B: Sword", labelOnPad(level, MOB_ROOM_X + 140));
        h.pressed.add(Input.Keys.K); h.held.add(Input.Keys.K);
        frame(level, 2);
        h.held.clear();
        assertTrue(h.keyCoach.over(KeyCoach.Step.SWORD));
        seconds(level, KeyCoach.MIN_SHOW_SECONDS);
        assertEquals("", labelOnKeyboard(level, MOB_ROOM_X + 140), "done and read: it does not return in the same visit");
    }

    @Test void aTouchPlayerGetsNoKeyLabel() {
        h.touchDevice();
        Level level = h.room("forest-0", "forest-0-lever");
        level.player.position.set(64, 272);
        frame(level, 3);
        assertEquals("", level.player.contextHint(), "the touch coach shows instead (D139)");
    }
}
