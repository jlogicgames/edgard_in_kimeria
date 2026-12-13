package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.ui.KeyCoach;
import com.jlogicsoftware.kimeria.ui.TouchCoach;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.TouchGlyph;

/**
 * Everything an entity needs from the running game, mirroring what Dart
 * entities reached via {@code HasGameReference<EdgardInKimeria>}.
 */
public interface GameContext {
    Assets assets();

    GamepadInput gamepad();

    TouchControls touch();

    Language language();

    /** Left-handed mode: mirrored touch layout and the left-hand keyboard bindings. */
    boolean leftHanded();

    /** Shared warning timing for every timed trap. */
    TrapWarnings trapWarnings();

    /** True when the Screen shake option is off: every camera shake is then zero. Inverted so a default of false keeps the shake. */
    boolean screenShakeDisabled();

    /** True while a mechanism can be selected by Up (D126). */
    boolean interactAvailable();

    /**
     * The hero went into a side room through a decoy portal (D205) or came back out of it: {@code side} is the side room's name, or the empty string once he is back.
     * The game keeps it in the level save so that Continue can land beside the decoy. The default keeps nothing.
     */
    default void sideTripChanged(String side) { }

    /** The pictogram on the touch Action button (#492, D138): always the sword. */
    default TouchGlyph actionGlyph() { return TouchGlyph.SWORD; }
    /** The pictogram on the touch Ranged button (#492, D138): throw, fireball or empty. */
    default TouchGlyph rangedGlyph() { return TouchGlyph.FIREBALL; }
    default String rangedPrompt() { return ""; }
    /** Fills the touch tutorial's signals from the hero and the room (D139); the default (no level) leaves them cleared. */
    default void coachSignals(TouchCoach.Signals out) { }
    /** The keyboard and gamepad tutorial, one per game so a step that ended stays ended (#979, D282); the default has none. */
    default KeyCoach keyCoach() { return null; }

    /** Debug aid (F2): ignores lethal damage so a level can be walked end to end. */
    boolean invulnerable();

    void setInvulnerable(boolean value);

    /** Debug aid (F1): draw hitbox/collision-block gizmos. */
    boolean debugDraw();

    void setDebugDraw(boolean value);

    /** The Options "Sound" level above 0 (#494, #969): false when sound effects are off. Music has its own level and is not read here. */
    boolean playSounds();

    /** The Options "Sound" level as 0..1 (1 by default). */
    float soundVolume();

    /** name is one of: jump, bounce, collect, hit, disappear, boss_hit, boss_restore, explosion */
    void playSound(String name);

    /** Plays {@code name} at {@code volumeScale} (0..1) of the player's sound volume; the default ignores the scale. */
    default void playSound(String name, float volumeScale) { playSound(name); }

    /** Starts {@code name} looping until {@link #stopSound}; a loop of the same name already running is restarted. */
    void loopSound(String name);

    /** Stops the loop started by {@link #loopSound} for {@code name}; does nothing when none runs. */
    void stopSound(String name);

    /**
     * Plays the exit fanfare (the hero's raised-sword salute at a level's end, 3 s): a streamed track that follows the Options
     * "Sound" level (D189) and not "Music". The default plays nothing.
     */
    default void playFanfare() { }

    boolean isGameStarted();

    void setGameStarted(boolean started);

    /**
     * A pickup of {@code type} at world point ({@code worldX}, {@code worldY}) flies to its HUD slot (D132, #557). Cosmetic: the
     * pickup's state has already changed when this is called, and nothing waits for the flight. The default draws nothing.
     */
    default void startPickupFlight(ItemType type, float worldX, float worldY) { }

    void addCoin();

    int coinsCollected();

    /** Spend only the verified current-level payment supplied by the healer. */
    void spendCoins(int amount);

    ArtifactInventory artifacts();

    void loadNextLevel();

    /**
     * Asks for the current room to be rebuilt from scratch with a fresh player (death, D3). Takes
     * effect at the start of the next frame, never mid-update, and skips the loading screen.
     * Passed rooms retain their state; maps without room markers use the whole level.
     */
    void resetRoom();

    /**
     * Starts the death fade under the silver thread's pull (#341, D81): the world keeps its slow motion until black,
     * the room is rebuilt at black and the hero lands under the fade-in. A context without that fade resets at once.
     */
    default void beginDeathFade() { resetRoom(); }

    /**
     * The hero has just been killed (#904, D217): true on the fifth death in a room, once per room (D276), that the child's page takes, and then the caller
     * shows no silver thread and keeps the time of a death by a blow, whatever killed it. A context without the page never
     * claims one.
     */
    default boolean claimDeathBook() { return false; }

    void togglePause();

    /** True on the frame Android's system Back goes down (D178); it acts as Esc. A context without that button never reports it. */
    default boolean systemBackPressed() { return false; }

    void setNormalTime();

    /** Sets the world's time scale (1 = normal); the death slow-motion uses it. */
    void setTimeScale(float scale);

    /** Smoothly moves the world camera toward {@code target} at {@code speed} px/s. */
    void moveCameraTo(Vector2 target, float speed);

    /**
     * Pans the camera to {@code target} in exactly {@code seconds} of real time, easing in and out,
     * whatever the distance. Chase moves are ignored until it lands.
     */
    void panCameraTo(Vector2 target, float seconds);

    boolean isCameraPanning();

    Vector2 logicalResolution();
}
