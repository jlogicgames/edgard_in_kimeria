package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;

/**
 * What the ladder, the lift and the wall are heard doing when they move (#1218, D332). What the hero's own lever moves always sounds: he pulled it. A lift that runs by
 * itself is heard only as it turns at an end of its way, softer, on the screen, and never twice within {@link #TURN_GAP_SECONDS} in one room, so it
 * is no constant noise however short its way is or however many lifts the room has.
 */
final class MechanismCues {
    static final String LADDER_SOUND = "ladder_move", LIFT_SOUND = "lift_move", WALL_SOUND = "wall_creak", WALL_STOP_SOUND = "wall_knock",
        FLOWER_SOUND = "flower_open", LOG_SOUND = "log_rise";
    /** A turn's share of the lever's volume. */
    static final float TURN_VOLUME = .5f;
    /** Longer than the shortest way of a shipped lift (0.96 s, {@code forest-combs}), so that one is heard at one end only; shorter than the tutorial's (1.92 s). */
    static final float TURN_GAP_SECONDS = 1.5f;

    private final GameContext game;
    private final RoomFx fx;
    private final Rectangle box = new Rectangle();
    /** Seconds until a lift's turn may sound again. */
    private float quiet;

    MechanismCues(GameContext game, RoomFx fx) {
        this.game = game;
        this.fx = fx;
    }

    /** A room is entered or begun again: every try sounds the same. */
    void clear() { quiet = 0; }

    void update(float dt) { quiet = Math.max(0, quiet - dt); }

    /** A lever has let the ladder down or drawn it up. */
    void ladderMoved() { fx.sounds.play(game, LADDER_SOUND); }

    /** The light lifts the wall, or lets it down; and the wall stands. */
    void wallMoved() { fx.sounds.play(game, WALL_SOUND); }
    void wallStopped() { fx.sounds.play(game, WALL_STOP_SOUND); }

    /** The fairy goes into a fern bud; and the log the light has woken comes up. */
    void flowerLit() { fx.sounds.play(game, FLOWER_SOUND); }
    void logWoken() { fx.sounds.play(game, LOG_SOUND); }

    /** A lever has started or stopped a lift. */
    void liftSwitched() {
        fx.sounds.play(game, LIFT_SOUND);
        quiet = TURN_GAP_SECONDS;
    }

    /** A running lift turns at an end of its way. */
    void liftTurned(Escalator lift) {
        if (quiet > 0 || !game.playSounds() || !fx.inCameraView(box.set(lift.getX(), lift.getY(), lift.getWidth(), lift.getHeight()))) return;
        game.playSound(LIFT_SOUND, TURN_VOLUME);
        quiet = TURN_GAP_SECONDS;
    }
}
