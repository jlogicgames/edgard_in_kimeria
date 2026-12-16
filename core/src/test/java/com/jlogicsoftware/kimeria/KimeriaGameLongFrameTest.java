package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * One long frame (a dragged window, a hidden browser tab, sleep) advances the world by no more than the hero (D160): a
 * moving lift keeps its rider and stays on its track. A real Level and Player, stepped through
 * {@code KimeriaGame.updatePlay}, the gameplay half of every rendered frame.
 */
class KimeriaGameLongFrameTest {
    private static final float FRAME = HeadlessLevelHarness.STEP, LONGEST_WORLD_STEP = .05f;
    /** The hero's box: its body centre and its feet, from the top left corner. */
    private static final float BODY_CENTRE_X = HeroBody.CENTRE, FEET = 48f;
    private static final float SETTLE_SECONDS = 1.5f, RIDE_SECONDS = 1f, TOLERANCE = 3f;
    private static final int BOARD_FRAMES = 60 * 3;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private KimeriaGame game;
    private Level level;
    private Method updatePlay;
    private Object playing;

    @BeforeEach void setUp() {
        harness.setUp();
        harness.invulnerable = true; // the ride is under test, not the room's dangers
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    @ParameterizedTest @CsvSource({
        "forest-0-platform, 0.5", "forest-0-platform, 1", "forest-0-platform, 30",
        "forest-0-stone, 0.5", "forest-0-stone, 1", "forest-0-stone, 30"})
    void aLongFrameLeavesTheRiderOnTheLift(String room, float seconds) throws Exception {
        enter(room);
        Escalator lift = liftInRoom();
        standOn(lift);
        run(SETTLE_SECONDS);
        Rectangle track = track(lift);
        lift.performAction();
        board(lift);
        run(RIDE_SECONDS);
        assertSame(lift, level.player.currentEscalator(), "he rides the lift");
        float across = level.player.position.x - lift.getX(), x = lift.getX(), y = lift.getY();

        frame(seconds);

        float moved = Math.abs(lift.getX() - x) + Math.abs(lift.getY() - y);
        assertTrue(moved <= lift.moveSpeed() * LONGEST_WORLD_STEP + .001f, "the lift jumped " + moved + " px");
        run(RIDE_SECONDS);
        assertEquals(across, level.player.position.x - lift.getX(), TOLERANCE, "he slid along the lift");
        assertEquals(lift.getY(), level.player.position.y + FEET, TOLERANCE, "he is still on the lift");
        // A turn may overshoot an end of the track by one step.
        float slack = lift.moveSpeed() * LONGEST_WORLD_STEP;
        assertTrue(lift.getX() >= track.x - slack && lift.getX() + lift.getWidth() <= track.x + track.width + slack
            && lift.getY() >= track.y - slack && lift.getY() + lift.getHeight() <= track.y + track.height + slack,
            "the lift left its track " + track + ": " + lift.getX() + ", " + lift.getY());
    }

    /** The lift's whole authored travel, from its own range (the rooms differ: the stone room's platform goes 3.5 tiles). */
    private static Rectangle track(Escalator lift) throws Exception {
        float neg = range(lift, "rangeNeg"), pos = range(lift, "rangePos");
        return lift.isVertical ? new Rectangle(lift.getX(), neg, lift.getWidth(), pos - neg + lift.getHeight())
            : new Rectangle(neg, lift.getY(), pos - neg + lift.getWidth(), lift.getHeight());
    }

    private static float range(Escalator lift, String name) throws Exception {
        Field field = Escalator.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getFloat(lift);
    }

    private void standOn(Escalator lift) {
        level.player.position.set(lift.getX() + lift.getWidth() / 2f - BODY_CENTRE_X, lift.getY() - FEET);
        level.player.velocity.setZero();
    }

    /**
     * Stands the hero on the started lift until it carries him. The stone room's platform parks flush in the near floor (#741), and
     * there the floor, not the lift, holds him ({@code StoneLessonTest}): he boards it once it is out over the chasm, as a player does.
     */
    private void board(Escalator lift) throws Exception {
        for (int i = 0; level.player.currentEscalator() != lift; i++) {
            assertTrue(i < BOARD_FRAMES, "the started lift never carried him: lift at " + lift.getX() + ", " + lift.getY());
            standOn(lift);
            frame(FRAME);
        }
    }

    private void enter(String room) throws Exception {
        level = harness.room("forest-0", room);
        game = new KimeriaGame();
        Class<?> state = Class.forName(KimeriaGame.class.getName() + "$UiState");
        playing = state.getEnumConstants()[0];
        for (Object value : state.getEnumConstants()) if ("PLAYING".equals(value.toString())) playing = value;
        set("level", level);
        set("player", level.player);
        set("gameStarted", true);
        set("uiState", playing);
        updatePlay = KimeriaGame.class.getDeclaredMethod("updatePlay", float.class, state, boolean.class);
        updatePlay.setAccessible(true);
    }

    private void set(String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }

    private Escalator liftInRoom() {
        Rectangle room = level.ground.bounds();
        for (Escalator lift : level.ground.escalators) if (room.contains(lift.getX(), lift.getY())) return lift;
        throw new AssertionError("no lift in " + level.currentRoomName());
    }

    private void frame(float seconds) throws Exception { updatePlay.invoke(game, seconds, playing, true); }

    private void run(float seconds) throws Exception { for (int i = Math.round(seconds / FRAME); i > 0; i--) frame(FRAME); }
}
