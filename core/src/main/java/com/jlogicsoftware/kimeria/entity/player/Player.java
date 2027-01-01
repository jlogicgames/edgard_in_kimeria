package com.jlogicsoftware.kimeria.entity.player;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.FrameTime;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;

import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Breakable;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.environment.Checkpoint;
import com.jlogicsoftware.kimeria.physics.CollisionUtils;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.input.KeyBindings;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.input.GameplayInput;
import com.jlogicsoftware.kimeria.ui.FifthDeathPage;
import com.jlogicsoftware.kimeria.ui.KeyCoach;
import com.jlogicsoftware.kimeria.ui.TouchCoach;
import com.jlogicsoftware.kimeria.ui.TouchGlyph;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.effects.SilverThread;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.physics.CollideBody;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.LevelFinds;
import com.jlogicsoftware.kimeria.world.RoomFade;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Port of Dart's {@code Player}. */
public class Player extends Actor<Player.State> implements CollideBody {
    public enum State {IDLE, RUNNING, JUMPING, FALLING, HIT, ATTACKING, DISAPPEARING, LADDER, HANGING}

    /**
     * Death and respawn, Katana Zero style, with the silver thread (#341, D81). DYING: the world slows to a crawl so
     * the player sees what killed them, while the thread draws out from the wrist to the room start, tightens and
     * pulls under the death fade; the game rebuilds the room at black and replaces this player. RESETTING (a fall
     * into a pit, nothing to see): the game rebuilds the room on its next frame. On the new player, LANDING (after
     * a thread pull): he lands at the start under the fade-in with the thread slack, and takes input on the first
     * frame after the fade; ARRIVING (after a pit): the camera pans back while he lands, as long as the old appear clip.
     * DROWNING (the Swamp's black water): it closes over him ({@link Drowning}) with no slow motion and no thread, then the same fade.
     */
    public enum RespawnPhase {NONE, DYING, DROWNING, RESETTING, ARRIVING, LANDING}

    /** The Entity box: position and size, the spawn and room geometry and every hitbox are measured in it (D79). */
    public static final int BOX_SIZE = 48;
    /**
     * The body (D166, #705): 14x28, centred in the box, its bottom on the box bottom, the floor line (world Y grows down).
     * The only copy in Java: the load checks read it from here, and the Python tools mirror it.
     */
    public static final float BODY_WIDTH = 14, BODY_HEIGHT = 28;
    public static final float BODY_OFFSET_X = (BOX_SIZE - BODY_WIDTH) / 2, BODY_OFFSET_Y = BOX_SIZE - BODY_HEIGHT;
    /**
     * D166: the hero grew in proportion. Every length, speed and acceleration of his own movement is its value before #705
     * times this, so each time (air time, coyote) stays and each distance (jump rise and length, reach) grows with him.
     */
    public static final float PROPORTION = 1.29f;
    /** The ordinary jump's launch speed, px/s up, and the bounce a stomp gives: a rise of about 77 px at 60 Hz. */
    public static final float JUMP_SPEED = 260f * PROPORTION;
    /** The hero's gravity per reference step, px/s: 758.5 px/s². Monsters keep {@code GravityBody}'s. */
    private static final float GRAVITY_PER_STEP = 9.8f * PROPORTION;
    /** The fastest the hero falls, px/s. */
    private static final float MAX_FALL_SPEED = 300f * PROPORTION;
    /** Below this vertical speed (px/s) the hero counts as resting on a one-way platform (CollisionUtils' catch-up margin). */
    private static final float HERO_RESTING_SPEED = 20f * PROPORTION;
    /**
     * The drawn frame (#706, D168): 80x64, feet on its bottom row, the body axis between pixel columns 39 and 40
     * ({@link #FRAME_PIVOT_X}). It is drawn at {@code (position.x + pivotX() - FRAME_PIVOT_X, position.y + BOX_SIZE -
     * FRAME_HEIGHT)} = (x - 16, y - 16): world Y grows down, so the frame's top is 16 px above the box and its bottom is the
     * hitbox bottom, the floor line. The left facing is the right one mirrored about that axis (x -> 79 - x).
     */
    public static final int FRAME_WIDTH = SpriteSheets.HERO_RIGHT.width(), FRAME_HEIGHT = SpriteSheets.HERO_RIGHT.height();
    public static final float FRAME_PIVOT_X = FRAME_WIDTH / 2f;
    private static final float PICKUP_REACH = 4, PLACEMENT_GAP = 2;
    /** From the body's top down to a fireball's: it flies where it flew before D166, 9 to 19 px above the floor. */
    private static final float FIREBALL_SPAWN_OFFSET_Y = BODY_HEIGHT - 19;
    private static final float HINT_PLAYER_OFFSET_Y = -6, HINT_TARGET_OFFSET_Y = 24, HINT_ZONE_HEIGHT_FRACTION = .45f;
    private static final float CAMERA_TARGET_TOLERANCE = .001f;
    private static final float MAX_PHYSICS_FRAME_SECONDS = .05f;
    /** One row of the facing sheets: the state it plays, its frames, its row and first column, its frame time, looping. */
    private record Clip(State state, int frames, int row, int column, float frameSeconds, boolean loop) { }
    /** Frame times (D168): the run's fitted to its stride (the planted foot moves 16 px a frame: 16 / 0.12 = 133 px/s). */
    private static final float STEP_TIME = 0.1f, RUN_FRAME_SECONDS = .12f;
    private static final int ATTACK_FRAMES = 6, ATTACK_WINDUP_FRAMES = 4, HIT_FRAMES = 2;
    /**
     * The swing (#729, D169): the sheet's four wind-up frames in {@link #ATTACK_WINDUP_SECONDS}, in which the blade harms and
     * touches nothing, then the strike with its trail and the follow-through, the blade live, to {@link #ATTACK_SECONDS}.
     */
    public static final float ATTACK_WINDUP_SECONDS = .2f, ATTACK_SECONDS = .5f;
    private static final float WINDUP_FRAME_SECONDS = ATTACK_WINDUP_SECONDS / ATTACK_WINDUP_FRAMES,
        STRIKE_FRAME_SECONDS = (ATTACK_SECONDS - ATTACK_WINDUP_SECONDS) / (ATTACK_FRAMES - ATTACK_WINDUP_FRAMES);
    /** The rounding slack of summed frame times, s: twelve steps of 1/60 s are the 0.2 s wind-up. */
    private static final float SWING_TIME_SLACK = 1e-4f;
    /** Halfway through an animation frame, away from both of its edges. */
    private static final float FRAME_MIDDLE = .5f;
    private static final float HIT_SECONDS = .2f;
    /** Row 14 of the facing sheets: the pose of a hero hanging in a snare's loop (D251), the pack's fall frames 0 and 2 (tools/hero_knight_clips.py); the swing is {@link Snare#swayX()}. */
    private static final int HANG_ROW = 14, HANG_FRAMES = 2;
    private static final float HANG_FRAME_SECONDS = .3f, SMOOTHSTEP_THREE = 3f;
    /** Rows of hero-right.png and hero-left.png (tools/sprite_layouts.py HERO_CLIPS). */
    private static final Clip[] CLIPS = {
        new Clip(State.IDLE, 11, 0, 0, STEP_TIME, true), new Clip(State.RUNNING, 8, 1, 0, RUN_FRAME_SECONDS, true),
        new Clip(State.JUMPING, 4, 2, 0, STEP_TIME, true), new Clip(State.FALLING, 4, 3, 0, STEP_TIME, true),
        // The attack's frames are not equally long: attackFrame() picks one by the swing's clock, not by this frame time.
        new Clip(State.ATTACKING, ATTACK_FRAMES, 4, 0, WINDUP_FRAME_SECONDS, false),
        new Clip(State.HIT, HIT_FRAMES, 5, 0, HIT_SECONDS / HIT_FRAMES, false),
        new Clip(State.DISAPPEARING, 4, 6, 0, STEP_TIME, true),
        new Clip(State.HANGING, HANG_FRAMES, HANG_ROW, 0, HANG_FRAME_SECONDS, true)
    };
    /** Rows of hero-ladder.png, a back view used by both facings: climbing up, climbing down, holding still. */
    private static final int LADDER_UP_ROW = 0, LADDER_DOWN_ROW = 1, LADDER_HOLD_ROW = 2, LADDER_CLIMB_FRAMES = 4;
    /**
     * Rows of both facing sheets drawn over the state's own clip without changing the state machine or any timing.
     * Carrying draws the carry clips (the object in the free hand, the sword in the other) in place of idle, run, jump and
     * fall; a throw plays its three frames, and a dusty landing (not carrying) its squat, without blocking input.
     */
    private static final int CARRY_IDLE_ROW = 7, CARRY_RUN_ROW = 8, CARRY_JUMP_ROW = 9, CARRY_FALL_ROW = 10, THROW_ROW = 11,
        LAND_ROW = 12, PULL_ROW = 13, DROWN_ROW = 15;
    private static final int CARRY_IDLE_FRAMES = 11, CARRY_RUN_FRAMES = 8, CARRY_AIR_FRAMES = 4, THROW_FRAMES = 3, LAND_FRAMES = 1, DROWN_FRAMES = 3;
    private static final float THROW_SECONDS = THROW_FRAMES * STEP_TIME, LAND_SECONDS = LAND_FRAMES * STEP_TIME, OVERLAY_OFF = -1f;
    /**
     * The thread pull for #341: tug, lift and land, drawn in place of everything else while {@link #showPull} holds one.
     * The thread is tied to the back hand's wrist: the hand the tug and the lift throw back, and the lowered hand of the
     * landing squat.
     */
    public static final int NO_PULL = -1, PULL_TUG = 0, PULL_LIFT = 1, PULL_LAND = 2, PULL_FRAMES = 3;
    /** The wrist per pull frame, facing right, in frame pixels (tools/hero_knight_clips.py, grips.json); left: mirrored. */
    private static final int[][] PULL_WRIST_RIGHT = {{22, 36}, {26, 37}, {35, 52}};
    private static final float PIXEL_CENTRE = .5f;

    public static final float MOVE_SPEED = 100f * PROPORTION;
    /** In quicksand (the Swamp's mire) he runs at half his speed, and a jump lifts him 24 px: just out of a pool he has sunk {@link #QUICKSAND_FREE_DEPTH} into. */
    private static final float QUICKSAND_RUN_FACTOR = 0.5f, QUICKSAND_JUMP_FACTOR = 0.55f;
    /** Deeper than this (px, at his feet) no jump frees him any more; with his head under, he drowns. */
    public static final float QUICKSAND_FREE_DEPTH = 24, QUICKSAND_DROWN_DEPTH = BODY_HEIGHT;
    /**
     * Downward speed (px/s, the hero's gravity adds 758.5 px/s²) at which touching the floor counts as a landing that kicks up
     * dust: 180.6 is about 0.24 s of falling, a drop of about 21 px (D166; 140 and 16 px before it). Walking off a ledge keeps
     * the coyote flag until the speed passes 189.6, so a few pixels never puff. Nothing slows a fall (D121), so touching a wall
     * in the air changes nothing here.
     */
    public static final float LANDING_MIN_FALL_SPEED = 140f * PROPORTION;
    /**
     * Coyote time: after walking off a ledge the hero may still jump until he has fallen this long (the fall speed
     * passes 189.6 px/s). It is the 15 frames of the 60 Hz build at every frame rate; at 120 Hz it was half (D98).
     */
    static final float COYOTE_SECONDS = .25f;
    /** The landing scuff plays at this fraction of the sound volume. */
    private static final float LANDING_SOUND_VOLUME = .6f;
    /** How slow the world runs from the killing frame until the death fade reaches black. */
    private static final float DEATH_TIME_SCALE = 0.2f;
    /**
     * The silver thread (#341, D81), in real seconds from the killing frame: it draws out from the wrist toward the
     * room start, then tightens while a glint runs from the start to the wrist; when it is taut the pull starts and
     * the game's death fade (RoomFade, 0.25 s to black) covers it. Black falls at 0.70 s, the end of the old slow
     * motion; control returns after the 0.25 s fade-in, at 58 frames at 60 Hz (was 67: KimeriaGameDeathTimingTest).
     */
    public static final float THREAD_DRAW_START = .10f, THREAD_DRAW_END = .30f, THREAD_TAUT = .45f;
    /** The slack thread's sag while it draws out, px below the chord's middle (world Y down). */
    public static final float THREAD_SAG = 16f;
    /** How far the pull draws the hero toward the start (render offset only; the box stays) and lifts him, px. */
    private static final float PULL_DISTANCE = 10f, PULL_RISE = 2f;
    /** A death this close to the start (px, wrist to anchor) sends the thread straight up, to the healer's end. */
    private static final float THREAD_NEAR = 32f, THREAD_UP = 400f;
    /** After a pull: the landing pose under the fade-in, then idle; the slack thread dissolves with the landing pose. */
    private static final float LANDING_POSE_SECONDS = .20f;
    /** After a pit: the landing pose, then idle; the arrival takes as long as the appear clip it replaced (4 x 0.1 s). */
    private static final float PIT_LANDING_POSE_SECONDS = .25f, PIT_ARRIVAL_SECONDS = .40f;
    /** The pluck as the thread goes taut plays at this fraction of the sound volume. */
    private static final float THREAD_SOUND_VOLUME = .7f;
    /** Longest real frame the death timer will count, so a stalled window cannot skip the slow motion. */
    private static final float MAX_REAL_STEP = 0.05f;
    /** The camera's top lies this far over the focus (px); the focus itself lags a rise by up to {@link #RISE_SLACK} (D154). */
    public static final float UP_FOLLOW = 200f, RISE_SLACK = VerticalCameraFollow.RISE_SLACK;
    /** Ladder tuning: climb speed, how much of a jump a ladder leaves, and how long a release ignores the ladder. */
    private static final float LADDER_CLIMB_SPEED = 70f;
    private static final float LADDER_JUMP_SPEED_FACTOR = 0.7f;
    private static final float LADDER_REGRAB_SECONDS = 0.25f;
    /** Feet within this distance of a ladder's top surface count as standing on it (descent entry). */
    private static final float LADDER_TOP_REACH = 2f;
    /** The first grounded intermediate platform is slightly above half-height in the authored room. */
    private static final float LADDER_BIDIRECTIONAL_ENTRY_FRACTION = 1f / 3f;
    private record LadderEntry(Ladder ladder, boolean canClimbUp, boolean canClimbDown) { }
    /**
     * The one target Up would affect. One reused instance ({@link #interaction}), because {@code selectedInteraction()} runs
     * every frame a target is selected (the fairy guide, D87): callers read it at once, none keeps it past the next call.
     */
    private static final class InteractionTarget {
        private Carryable carryable;
        private Trigger mechanism;
        InteractionTarget set(Carryable carryable, Trigger mechanism) { this.carryable = carryable; this.mechanism = mechanism; return this; }
        Carryable carryable() { return carryable; }
        Trigger mechanism() { return mechanism; }
    }
    private final InteractionTarget interaction = new InteractionTarget();

    private final Assets assets;
    private final GameContext game;
    private Level level;

    public final Vector2 velocity = new Vector2();
    private boolean onGround = false;
    /** True from the frame a ceiling stops his head until he stands again (D167). */
    private boolean headBumped = false;
    /** The quicksand he is in, or null. */
    private CollisionBlock quickSand;
    /** The black water that has him, if any. */
    private final Drowning drowning = new Drowning();
    private Escalator currentEscalator;
    private Ladder ladder;
    /** The snare he hangs in (D251), or null; with {@link #hangFromX} and {@link #hangFromY}, the box's corner at the catch. */
    private Snare snare;
    private float hangFromX, hangFromY;
    private float ladderRegrabTimer = 0f;
    /** Up/Down that joined an Action press belongs to that action until released: it cannot grab or climb a ladder. */
    private boolean spentUp, spentDown;
    /** A side key, the D-pad or a clearly sideways stick this frame: what lets go of a ladder (D179). */
    private boolean sidewaysPush;

    public float horizontalMovement = 0f;
    private final JumpBuffer jumpBuffer = new JumpBuffer();
    /** The cached text of the keyboard tutorial's label and what it was built for (#979, D282). */
    private String keyPromptText = "";
    private KeyCoach.Step keyPromptStep;
    private GameplayInput.Device keyPromptDevice;
    private boolean keyPromptLeft;
    private Language keyPromptLanguage;
    private final GameplayInput gameplayInput = new GameplayInput();
    private Carryable carried;
    private final Vector2 carryHintCameraAnchor = new Vector2();
    private boolean carryHintVisible;
    private final Set<Boss> bossesHit = new HashSet<>();
    /** The monster this swing killed (D101, D102): its body is not crumbled by the same swing, so a sword kill leaves a body. */
    private final Array<Object> swordKills = new Array<>();
    /** Reused by the per-frame pickup-reach code (see {@link #pickupReachBounds}): never allocated per frame. */
    private final Rectangle reachScratch = new Rectangle();
    private boolean victoryWalk;
    /** World Y of the floor the victory exit takes place on; larger is lower (#605). */
    private float victoryFloor;
    private boolean isAttacking = false;
    private boolean attackHitboxAdded = false;
    private float attackElapsed = 0f;
    /** Counts the swings as they start, so a target the blade stays on reacts once to each ({@link #swingNumber}). */
    private int swingNumber;
    private final Rectangle attackHitbox = new Rectangle(), remainsScratch = new Rectangle(), swordProbe = new Rectangle();
    /**
     * The sword's reach, authored for the right-facing sprite (D166): 22 px past the body in front, 12 px behind it and
     * 18 px above it, down to the floor line. The strike frame's trail ends at this reach ahead (D168).
     */
    private static final float SWORD_AHEAD = 22, SWORD_BEHIND = 12, SWORD_ABOVE = 18;
    private static final Hitbox SWORD_HITBOX = Hitbox.rect(BODY_OFFSET_X - SWORD_BEHIND, BODY_OFFSET_Y - SWORD_ABOVE,
        SWORD_BEHIND + BODY_WIDTH + SWORD_AHEAD, SWORD_ABOVE + BODY_HEIGHT);

    private boolean isGotHit = false;
    private float previousFeetY;
    private float previousBodyX;
    private boolean isReachedCheckpoint = false;
    private RespawnPhase respawnPhase = RespawnPhase.NONE;
    private float checkpointTimer = 0f;
    /** The length of the level-end salute, the hero's raised sword and the fanfare (D189): the level changes when it is over. */
    public static final float SALUTE_SECONDS = 3f;
    /** The level's finds, counted once when the salute starts (D274); null until a salute has begun. */
    private LevelFinds saluteFinds;
    private float deathTimer = 0f;
    /** This death is the one the child's page shows (#904): no silver thread. */
    private boolean diedUnderBook;
    /**
     * The thread beat: the room-start anchor; the facing of the pull (away from the start: the pull frames are drawn
     * yanked backward by the back hand's wrist, D168); the pull's direction along X (+1 toward a start on the right, -1 left,
     * 0 straight up); whether the fade was asked; the landing clock; a reused wrist point.
     */
    private final Vector2 threadAnchor = new Vector2(), wristScratch = new Vector2();
    private boolean threadFacesRight, deathFadeRequested;
    private float pullDirection, arrivalTimer;
    private final SilverThread thread;
    public String collideWithTriggerId = "";

    private final Vector2 startingPosition = new Vector2();
    /** Facing-left clips: the left sheet, the right one mirrored (D168). */
    private final Map<State, Animation<TextureRegion>> leftAnimations = new EnumMap<>(State.class);
    private Animation<TextureRegion> ladderUp, ladderDown, ladderHold;
    /** One row of both facing sheets. */
    private record Facing(Animation<TextureRegion> right, Animation<TextureRegion> left, int row) {
        Animation<TextureRegion> of(boolean facingRight) { return facingRight ? right : left; }
    }
    private Facing carryIdle, carryRun, carryJump, carryFall, throwClip, landClip, pullClip, drownClip;
    private float throwTime = OVERLAY_OFF, landTime = OVERLAY_OFF;
    private int pullFrame = NO_PULL;
    /** What {@link #selectDrawn()} chose this frame: no allocation, read by render and the measuring tests. */
    private Animation<TextureRegion> drawn;
    private float drawnTime;
    private int drawnRow, drawnColumn;

    public Player(Assets assets, GameContext game, float x, float y) {
        super(x, y, BOX_SIZE, BOX_SIZE, State.class);
        this.assets = assets;
        this.game = game;
        startingPosition.set(x, y);
        viewHalfWidth = game.logicalResolution().x / 2f;
        viewHeight = game.logicalResolution().y;
        hitbox = Hitbox.rect(BODY_OFFSET_X, BODY_OFFSET_Y, BODY_WIDTH, BODY_HEIGHT);
        loadAnimations(assets);
        thread = new SilverThread(assets);
        setState(State.IDLE);
    }

    private void loadAnimations(Assets assets) {
        for (Clip clip : CLIPS) {
            // The facing-right clips are the actor's animations (durations, finished checks); the left ones only draw.
            putAnimation(clip.state(), clip(assets, SpriteSheets.HERO_RIGHT, clip), clip.loop());
            Animation<TextureRegion> left = clip(assets, SpriteSheets.HERO_LEFT, clip);
            left.setPlayMode(clip.loop() ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL);
            leftAnimations.put(clip.state(), left);
        }
        ladderUp = ladderClip(assets, LADDER_UP_ROW, LADDER_CLIMB_FRAMES);
        ladderDown = ladderClip(assets, LADDER_DOWN_ROW, LADDER_CLIMB_FRAMES);
        ladderHold = ladderClip(assets, LADDER_HOLD_ROW, 1);
        putAnimation(State.LADDER, ladderUp, true);
        carryIdle = facing(assets, CARRY_IDLE_ROW, CARRY_IDLE_FRAMES, STEP_TIME, true);
        carryRun = facing(assets, CARRY_RUN_ROW, CARRY_RUN_FRAMES, RUN_FRAME_SECONDS, true);
        carryJump = facing(assets, CARRY_JUMP_ROW, CARRY_AIR_FRAMES, STEP_TIME, true);
        carryFall = facing(assets, CARRY_FALL_ROW, CARRY_AIR_FRAMES, STEP_TIME, true);
        throwClip = facing(assets, THROW_ROW, THROW_FRAMES, STEP_TIME, false);
        landClip = facing(assets, LAND_ROW, LAND_FRAMES, STEP_TIME, false);
        pullClip = facing(assets, PULL_ROW, PULL_FRAMES, STEP_TIME, false);
        drownClip = facing(assets, DROWN_ROW, DROWN_FRAMES, STEP_TIME, false);
    }

    private static Facing facing(Assets assets, int row, int frames, float frameSeconds, boolean loop) {
        Clip clip = new Clip(State.IDLE, frames, row, 0, frameSeconds, loop);
        Animation<TextureRegion> right = clip(assets, SpriteSheets.HERO_RIGHT, clip), left = clip(assets, SpriteSheets.HERO_LEFT, clip);
        Animation.PlayMode mode = loop ? Animation.PlayMode.LOOP : Animation.PlayMode.NORMAL;
        right.setPlayMode(mode);
        left.setPlayMode(mode);
        return new Facing(right, left, row);
    }

    private static Animation<TextureRegion> clip(Assets assets, SpriteSheets.Sheet sheet, Clip clip) {
        return assets.animation(sheet.path(), clip.frames(), clip.frameSeconds(), FRAME_WIDTH, FRAME_HEIGHT,
            FRAME_WIDTH * clip.column(), FRAME_HEIGHT * clip.row(), clip.frames());
    }

    private static Animation<TextureRegion> ladderClip(Assets assets, int row, int frames) {
        Animation<TextureRegion> animation = assets.animation(SpriteSheets.HERO_LADDER.path(), frames, STEP_TIME,
            FRAME_WIDTH, FRAME_HEIGHT, 0, FRAME_HEIGHT * row, frames);
        animation.setPlayMode(Animation.PlayMode.LOOP);
        return animation;
    }

    public void setLevel(Level level) {
        this.level = level;
    }

    /** Called once by {@link Level} right after the player is placed at its spawn point. */
    public void spawned() {
        carried = null;
        ladder = null;
        snare = null;
        throwTime = landTime = OVERLAY_OFF;
        gestureLeft = 0f;
        pullFrame = NO_PULL;
        carryHintVisible = false;
        resetJumpInput();
        startingPosition.set(position);
        resetCamera();
    }

    /** A lethal overlap wins over a room exit on the same frame. */
    public boolean canLeaveRoom() {
        return respawnPhase == RespawnPhase.NONE && !isReachedCheckpoint;
    }

    /** Camera relocation happens under the room transition's fully black frame. */
    public Vector2 roomCameraTarget() { return cameraTarget(centerX(), position.y, new Vector2()); }

    /** The number of the swing in progress, or of the last one. */
    public int swingNumber() { return swingNumber; }

    /** True while a swing is in progress, its wind-up included. */
    public boolean isSwinging() { return isAttacking; }

    /** How long an act of the hands (a throw, a cast, a lever, picking up or putting down) counts as a movement of his own (D250): the throw clip's length. */
    private static final float GESTURE_SECONDS = THROW_SECONDS;
    private float gestureLeft;

    /**
     * True while the hero moves of his own accord (D250, what the owl reads): he is in the air (a jump, or any fall, a crumbled log
     * included), walks (a direction held on the ground), climbs a ladder up or down, swings the sword, or has just thrown, cast,
     * pulled a lever or picked something up or put it down. Not moving: standing still (facing either way), hanging still on a
     * ladder, and standing still while a lift, an escalator or a moving platform carries him, which moves his body but not him.
     * A hero who cannot act (dying, arriving, at the checkpoint) is not moving.
     */
    public boolean isMovingOfOwn() {
        if (!canFight()) return false;
        if (isAttacking || gestureLeft > 0f) return true;
        if (snare != null) return snare.heldSeconds() < Snare.LIFT_SECONDS; // hanging still is not moving; the lift is (D251)
        if (ladder != null) return ladderDirection() != 0;
        return !onGround || horizontalMovement != 0f;
    }

    /** True from the end of the wind-up to the end of the swing: only then does the blade harm or touch anything (D169). */
    public boolean isBladeLive() { return isAttacking && attackFrame() >= ATTACK_WINDUP_FRAMES; }

    /**
     * True when the swing's reach, where the hero stands and faces now, covers {@code body}, in the wind-up as in the strike:
     * what the blade will cut if nothing moves. No swing, no reach.
     */
    public boolean swordReaches(Rectangle body) { return isAttacking && boundsInto(SWORD_HITBOX, swordProbe).overlaps(body); }

    /** The attack clip's frame at the swing's clock: the one drawn, and the one that says whether the blade is live. */
    private int attackFrame() {
        float t = attackElapsed + SWING_TIME_SLACK;
        if (t < ATTACK_WINDUP_SECONDS) return (int) (t / WINDUP_FRAME_SECONDS);
        return Math.min(ATTACK_FRAMES - 1, ATTACK_WINDUP_FRAMES + (int) ((t - ATTACK_WINDUP_SECONDS) / STRIKE_FRAME_SECONDS));
    }

    /** The time inside the evenly timed attack animation that shows {@link #attackFrame()}: the middle of that frame. */
    private float attackAnimationTime() { return (attackFrame() + FRAME_MIDDLE) * WINDUP_FRAME_SECONDS; }

    public boolean canFight() { return respawnPhase == RespawnPhase.NONE && !isReachedCheckpoint && !victoryWalk; }

    public void beginVictoryWalk() {
        releaseSnare(Snare.Release.ENDED);
        victoryWalk = true;
        isAttacking = attackHitboxAdded = false;
        horizontalMovement = 0;
        velocity.setZero();
        collideWithTriggerId = "";
        resetJumpInput();
        victoryFloor = feetY();
        setState(State.IDLE);
    }

    private float feetY() { return position.y + hitbox.offsetY + hitbox.height; }

    /** The floor the victory exit ends on: a hero above it (a kill landed in mid-air) comes down to it (#605). */
    public void setVictoryFloor(float y) { victoryFloor = y; }

    /** The exit's only fall (#605): gravity down to the victory floor, through anything between, as the walk ignores terrain. */
    public void settleVictory(float dt) {
        if (feetY() >= victoryFloor) return;
        applyGravity(dt);
        if (feetY() >= victoryFloor) {
            position.y = victoryFloor - hitbox.offsetY - hitbox.height;
            velocity.y = 0;
        }
        setState(velocity.y > 0 ? State.FALLING : State.IDLE);
    }

    /** Walk towards {@code portalX} (the portal's centre, or the piece of the tablet before it, #994) without overshooting it; true once the hero stands there with his feet on the victory floor. */
    public boolean advanceVictoryWalk(float dt, float portalX) {
        float target = portalX - pivotX();
        float x = position.x;
        if (x != target) {
            facingRight = x < target;
            float step = MOVE_SPEED * dt;
            position.x = facingRight ? Math.min(x + step, target) : Math.max(x - step, target);
        }
        boolean arrived = position.x == target && feetY() >= victoryFloor;
        setState(velocity.y > 0 ? State.FALLING : arrived ? State.IDLE : State.RUNNING);
        tickAnimation(dt);
        return arrived;
    }

    /** The hero stands still in the victory scene, as he does when he has taken the tablet's piece (#994). */
    public void standInVictory(float dt) {
        setState(velocity.y > 0 ? State.FALLING : State.IDLE);
        tickAnimation(dt);
    }

    /** Turns him to look at {@code x}, standing before the tablet's piece (#1167). */
    public void faceInVictory(float x) { facingRight = x > position.x + pivotX(); }

    public boolean victoryPausePressed() { return pausePressed(); }

    public boolean isGotHit() {
        return isGotHit;
    }

    /** Body X before this frame's movement, used to keep solid boss contact on the arrival side. */
    public float previousBodyX() { return previousBodyX; }

    /** World Y of the feet before this frame's physics step. */
    public float previousFeetY() {
        return previousFeetY;
    }

    @Override
    public void update(float dt) {
        if (!game.isGameStarted()) return;
        if (respawnPhase == RespawnPhase.LANDING) { // the fade is over: play
            respawnPhase = RespawnPhase.NONE;
            showPull(NO_PULL);
        }
        if (respawnPhase != RespawnPhase.NONE) {
            resetJumpInput();
            // Death owns its time scale and camera; normal movement stays suspended.
            // Dying and arriving take no other input, but pausing must stay possible.
            if (game.isGameStarted() && pausePressed()) game.togglePause();
            tickAnimation(dt);
            handleRespawnPhase(dt);
            return;
        }
        if (isReachedCheckpoint) {
            tickAnimation(dt);
            checkpointTimer -= dt;
            if (checkpointTimer <= 0) {
                isReachedCheckpoint = false;
                game.loadNextLevel();
            }
            return;
        }

        readInput();
        if (!game.isGameStarted()) return;
        boolean wasOnLadder = ladder != null;
        // A queued jump goes first: it lets go with a hop and the held direction then drives it away.
        if (ladder != null && !jumpBuffer.pending()) {
            if (sidewaysPush && horizontalMovement != 0) releaseLadder();
            else horizontalMovement = 0; // a lean that keeps the grip neither moves nor turns the hero (D179)
        }
        updateLadderCooldown(dt);
        tryGrabLadder();

        // A fixed 1/60 accumulator here (as in the original) fights the
        // renderer's own variable frame time: even at a rock-steady 60fps
        // average, real frame durations wobble a little around 1/60, so the
        // accumulator sometimes ticks physics twice in one rendered frame
        // and zero times in the next. That's invisible in the FPS counter
        // but very visible as jittery movement/camera. Stepping physics
        // once per rendered frame with its own dt (clamped against a stall,
        // e.g. a dragged window) avoids that aliasing entirely; this game
        // has no networked/replay determinism requirement that would need
        // fixed steps.
        float stepDt = Math.min(dt, 0.05f);
        previousFeetY = position.y + hitbox.offsetY + hitbox.height;
        previousBodyX = position.x + hitbox.offsetX;
        if (snare != null && snare.heldSeconds() >= Snare.HANG_SECONDS) releaseSnare(Snare.Release.FRAYED); // the cord frays through (D251)
        checkAttackCollisions(stepDt);
        if (snare != null && isBladeLive()) releaseSnare(Snare.Release.CUT); // the blade goes live: the cord parts, he falls (D251)
        if (victoryWalk) return;
        updatePlayerState();
        if (ladder != null) climbLadder(stepDt);
        if (snare != null) holdInSnare();
        if (ladder == null && snare == null) {
            updatePlayerMovement(stepDt);
            checkHorizontalCollisions(level.ground);
            applyGravity(stepDt);
            boolean airborne = !onGround;
            float fallSpeed = velocity.y;
            checkVerticalCollisions(level.ground, stepDt);
            if (airborne && onGround && fallSpeed >= LANDING_MIN_FALL_SPEED) landingPuff();
        }
        // Landing or grabbing a wall can make a buffered press usable in this very frame.
        tryJump(0f);
        if (wasOnLadder && ladder == null) updatePlayerState();
        checkGameplayOverlaps();

        updateCameraPosition(stepDt);
        // The climbing pose holds still while the hero does.
        if (ladder == null || ladderDirection() != 0) tickAnimation(dt);
        tickOverlays(dt);
    }

    /**
     * True when a snare may catch him now (D251): alive and in play, standing on the ground, not already caught, not on a ladder. A
     * swing in progress does not stop the catch; it is cut short.
     */
    public boolean canBeSnared() { return snare == null && canFight() && !isGotHit && onGround && ladder == null; }

    /** True while he hangs in a snare (D251), the lift and the swing included. */
    public boolean isSnared() { return snare != null; }

    /**
     * The tree whips up with him in its loop (D251): he is lifted to hang under the loop's x, feet {@value Snare#HANG_FEET} px over the floor, with
     * a smooth {@value Snare#LIFT_SECONDS} s rise driven by the snare's clock. A swing in progress is cut short; a carried object stays in his hand.
     */
    public void hangOn(Snare caught) {
        snare = caught;
        caught.caught();
        isAttacking = attackHitboxAdded = false;
        horizontalMovement = 0;
        velocity.setZero();
        onGround = false;
        quickSand = null;
        currentEscalator = null;
        hangFromX = position.x;
        hangFromY = position.y;
    }

    /** Smoothstep from the catch to the hanging place: no teleport, no bounce. Runs every frame he hangs, so the pose also holds. */
    private void holdInSnare() {
        float progress = Math.min(1f, snare.heldSeconds() / Snare.LIFT_SECONDS), eased = progress * progress * (SMOOTHSTEP_THREE - 2f * progress);
        float toX = snare.hangX() - BOX_SIZE / 2f, toY = snare.floorY() - Snare.HANG_FEET - BOX_SIZE;
        position.x = hangFromX + (toX - hangFromX) * eased;
        position.y = hangFromY + (toY - hangFromY) * eased;
        velocity.setZero();
        horizontalMovement = 0;
        onGround = false;
    }

    /** Lets him down: the snare's tree stays up. The fall that follows is plain physics, with normal control. */
    private void releaseSnare(Snare.Release why) {
        if (snare == null) return;
        Snare released = snare;
        snare = null;
        velocity.setZero();
        onGround = false;
        released.freed(why);
    }

    private void tickOverlays(float dt) {
        gestureLeft = Math.max(0f, gestureLeft - dt);
        if (throwTime != OVERLAY_OFF) throwTime = throwTime + dt >= THROW_SECONDS ? OVERLAY_OFF : throwTime + dt;
        // The squat counts from the first frame it shows (the landing frame may still be FALLING); leaving the ground ends it.
        if (landTime != OVERLAY_OFF && !onGround) landTime = OVERLAY_OFF;
        else if (landTime != OVERLAY_OFF && overlaid()) landTime = landTime + dt >= LAND_SECONDS ? OVERLAY_OFF : landTime + dt;
    }

    public boolean onLadder() { return ladder != null; }

    /** -1 up, +1 down, 0 when neither is held or the held key was spent on an interaction (D126). */
    private float ladderDirection() {
        float v = gameplayInput.verticalMovement();
        return v < 0 && spentUp || v > 0 && spentDown ? 0 : v;
    }

    private void updateLadderCooldown(float dt) {
        ladderRegrabTimer = Math.max(0f, ladderRegrabTimer - dt);
        // A press spent on an interaction does not climb: the key must be released and pressed again.
        if (!gameplayInput.up()) spentUp = false;
        if (!gameplayInput.down()) spentDown = false;
    }

    /** Which vertical directions can take hold at the player's current ladder entry point. */
    private LadderEntry ladderEntry() {
        if (level == null || ladder != null) return null;
        Rectangle body = hitboxBoundsInto(bodyScratch);
        float feet = body.y + body.height, bodyCenter = body.x + body.width / 2f;
        for (int i = 0, n = level.ground.ladders.size(); i < n; i++) {
            Ladder candidate = level.ground.ladders.get(i);
            if (bodyCenter < candidate.getX() || bodyCenter > candidate.getX() + candidate.getWidth()) continue;
            float top = candidate.topY(), bottom = candidate.bottomY();
            if (onGround && Math.abs(feet - top) <= LADDER_TOP_REACH)
                return new LadderEntry(candidate, false, true);
            if (onGround && Math.abs(feet - bottom) <= LADDER_TOP_REACH)
                return new LadderEntry(candidate, true, false);
            if (onGround && feet > top + LADDER_TOP_REACH && feet < bottom - LADDER_TOP_REACH)
                return new LadderEntry(candidate, true,
                    feet - top >= candidate.getHeight() * LADDER_BIDIRECTIONAL_ENTRY_FRACTION);
            if (feet > top + LADDER_TOP_REACH && body.y < bottom)
                return new LadderEntry(candidate, true, false);
        }
        return null;
    }

    /** Held Up/Down takes hold, unless the press was spent on an interaction (D126). */
    private void tryGrabLadder() {
        if (ladderRegrabTimer > 0 || isAttacking || !canFight() || snare != null) return;
        float vertical = ladderDirection();
        LadderEntry entry = ladderEntry();
        if (entry == null || vertical == 0 || (vertical < 0 && !entry.canClimbUp())
            || (vertical > 0 && !entry.canClimbDown())) return;
        Rectangle body = hitboxBounds();
        position.x += entry.ladder().centerX() - (body.x + body.width / 2f);
        ladder = entry.ladder();
        onGround = false;
        horizontalMovement = 0;
        velocity.setZero();
    }

    /** Moves along the ladder and steps off at either end onto whatever supports the hero there. */
    private void climbLadder(float dt) {
        tryJump(dt);
        if (ladder == null) return;
        velocity.setZero();
        float direction = ladderDirection();
        position.y += direction * LADDER_CLIMB_SPEED * dt;
        float feet = position.y + hitbox.offsetY + hitbox.height;
        if (direction < 0 && feet <= ladder.topY()) stepOffLadder(ladder.topY());
        else if (direction > 0 && feet >= ladder.bottomY()) stepOffLadder(ladder.bottomY());
    }

    private void stepOffLadder(float surfaceY) {
        position.y = surfaceY - hitbox.height - hitbox.offsetY;
        setOnGround(true);
        releaseLadder();
    }

    private void releaseLadder() {
        ladder = null;
        ladderRegrabTimer = LADDER_REGRAB_SECONDS;
    }

    // The camera used to pick one of two look-ahead targets from facingRight,
    // ~220px apart, so every left/right tap re-aimed it and the screen
    // jittered. Horizontally it now follows a focus point inside a dead zone
    // around the player: the focus stays put while the player moves within
    // the zone and is only pushed along once the player reaches a border.
    // Turning around changes nothing until the opposite border is reached.
    // Vertically the slack is upward only and the camera eases to its target
    // (VerticalCameraFollow, D154).
    private static final float CAMERA_CHASE_SPEED = 1400f;
    /** Respawn pan: fixed length whatever the distance, never a hard cut (D3). */
    private static final float CAMERA_PAN_SECONDS = 0.35f;
    /** Dead zone width as a multiple of the hitbox width; tune by feel. */
    private static final float DEAD_ZONE_WIDTH_FACTOR = 3f;

    /** World X the camera is centred on; only moves when the player leaves the dead zone. */
    private float cameraFocusX;
    private float viewHalfWidth, viewHeight;
    private final VerticalCameraFollow verticalFollow = new VerticalCameraFollow();
    /** Reused by the per-frame follow; the game copies what it is given. */
    private final Vector2 cameraAim = new Vector2();

    private void updateCameraPosition(float dt) {
        // centerX() ignores facing, unlike the hitbox, so turning in place can't nudge the zone.
        cameraFocusX = clampToZone(cameraFocusX, centerX(), hitbox.width * DEAD_ZONE_WIDTH_FACTOR);
        Vector2 target = cameraTarget(cameraFocusX, verticalFollow.focus(position.y), cameraAim);
        // Compare the room-clamped camera target, not distance walked or screen shake.
        // Crossing a dead-zone edge at a room boundary does not scroll the view.
        if (carried != null && carryHintVisible && !game.isCameraPanning()
            && !target.epsilonEquals(carryHintCameraAnchor, CAMERA_TARGET_TOLERANCE)) carryHintVisible = false;
        // A pan owns the camera: the ease waits for it.
        target.y = verticalFollow.ease(target.y, game.isCameraPanning() ? 0 : dt);
        game.moveCameraTo(target, CAMERA_CHASE_SPEED);
    }

    /** Re-centres both focuses on the player and pans the camera there (level start, respawn, dev map reload). */
    public void resetCamera() {
        cameraFocusX = centerX();
        Vector2 target = cameraTarget(cameraFocusX, position.y, cameraAim);
        verticalFollow.settle(position.y, target.y);
        game.panCameraTo(target, CAMERA_PAN_SECONDS);
    }

    /** Writes into {@code out} the camera's top-left corner for the two focus coordinates, clamped to the room. */
    private Vector2 cameraTarget(float focusX, float focusY, Vector2 out) {
        Rectangle room = level.ground.bounds();
        float viewWidth = viewHalfWidth * 2;
        float x = room.width <= viewWidth ? room.x + (room.width - viewWidth) / 2
            : Math.max(room.x, Math.min(room.x + room.width - viewWidth, focusX - viewHalfWidth));
        float y = room.height <= viewHeight ? room.y + (room.height - viewHeight) / 2
            : Math.max(room.y, Math.min(room.y + room.height - viewHeight, focusY - UP_FOLLOW));
        return out.set(x, y);
    }

    /** Returns {@code focus} moved the least distance needed to lie within {@code zoneWidth} centred on {@code playerX}. */
    static float clampToZone(float focus, float playerX, float zoneWidth) {
        float half = zoneWidth / 2f;
        return Math.max(playerX - half, Math.min(playerX + half, focus));
    }

    private boolean pausePressed() {
        return Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || game.systemBackPressed() || game.gamepad().pausePressed()
            || (game.touch() != null && game.touch().pausePressed());
    }

    private void readInput() {
        if (!game.isGameStarted()) return;
        var gamepad = game.gamepad();
        var touch = game.touch();

        if (pausePressed()) {
            game.togglePause();
            return;
        }

        var keys = KeyBindings.of(game.leftHanded());

        boolean left = keys.moveLeftHeld();
        boolean right = keys.moveRightHeld();
        float padX = gamepad.horizontal() + touch.horizontal();

        if (!isAttacking) {
            horizontalMovement = 0;
            if (left || padX < 0) horizontalMovement -= 1;
            if (right || padX > 0) horizontalMovement += 1;
        }
        sidewaysPush = left || right || gamepad.sideways() + touch.sideways() != 0;

        jumpBuffer.update(FrameTime.seconds(), keys.jumpHeld(), gamepad.jumpHeld(), touch.jumpHeld());

        gameplayInput.update(game.leftHanded(), gamepad, touch);
        tickKeyCoach();
        // D126: Up and Down interact on a fresh press, so a press that did something is spent until the key is released.
        if (gameplayInput.upPressed() && !gameplayInput.down() && ladder == null && snare == null) {
            InteractionTarget target = selectedInteraction();
            if (target != null) {
                if (target.carryable() != null) pickUp(target.carryable());
                else level.activateTrigger(target.mechanism());
                gestureLeft = GESTURE_SECONDS;
                spentUp = true;
            }
        }
        // At a ladder top the ladder wins: Down then climbs down (with the object) instead of putting it down.
        if (gameplayInput.downPressed() && !gameplayInput.up() && carried != null && !ladderTopEntryDown() && snare == null) {
            if (putDownCarried()) spentDown = true;
        }
        // D251: the one swing off the ground is the hanging hero's, the way out of a snare.
        if (gameplayInput.actionPressed() && !isAttacking && (onGround || snare != null) && ladder == null && !jumpBuffer.pending()) { isAttacking = true; endKeyStep(KeyCoach.Step.SWORD); }
        if (gameplayInput.rangedPressed() && snare == null) shoot();
    }

    public boolean canInteract() { return selectedMechanism() != null; }
    public Carryable carriedObject() { return carried; }

    /** Releases the room-owned tool before a secured room snapshot is captured. */
    public void releaseCarriedForRoomSecure() {
        if (carried == null) return;
        Rectangle destination = level.ground.findSafeCarryablePlacement(Carryable.BODY_SIZE, size);
        if (destination == null) {
            throw new IllegalStateException("No supported carryable placement in room " + level.currentRoomName());
        }
        carried.release(destination.x, destination.y, false, facingRight);
        carried = null;
    }

    /**
     * Where a carried object is held, facing right, in frame pixels (tools/hero_knight_clips.py, grips.json; facing left
     * the mirror, x -> 79 - x): the free hand's fist (D168). Carrying, idle, run, jump and fall draw the carry clips, whose
     * fist is held forward; an attack while carrying plays the plain attack, the object in the free hand (frames 0..3) or
     * held to the chest while the lunge hides that hand (4..5); hit, it is in the fist he throws back; in the level-end salute,
     * in the free fist; on a ladder it rides on his back.
     */
    private static final int[][] CARRY_IDLE_GRIP = {{54, 40}, {54, 40}, {54, 41}, {54, 41}, {54, 42}, {54, 42}, {54, 42},
        {54, 41}, {54, 41}, {54, 40}, {54, 40}};
    private static final int[][] CARRY_RUN_GRIP = {{50, 41}, {50, 40}, {50, 40}, {50, 41}, {50, 42}, {50, 41}, {50, 41}, {50, 42}};
    private static final int[] CARRY_JUMP_GRIP = {53, 43}, CARRY_FALL_GRIP = {54, 42}, LADDER_GRIP = {40, 40};
    /** The hit's back fist, thrown back in the flash and the recoil (frames 0 and 1); the salute's free fist is the attack's first. */
    private static final int[] HIT_GRIP = {24, 37};
    /** In black water it goes under in the hand that slaps the water, or that he flings up. */
    private static final int[][] DROWN_GRIP = {{26, 21}, {59, 42}, {59, 42}};
    private static final int[][] ATTACK_GRIP = {{51, 47}, {52, 46}, {53, 44}, {52, 44}, {45, 44}, {45, 44}};

    /** Attachment follows the authored pose of the facing being drawn: the fist's pixel, in world coordinates. */
    public void heldObjectGrip(Vector2 out) {
        var animation = animations.get(current);
        int frame = animation == null ? 0 : animation.getKeyFrameIndex(current == State.ATTACKING ? attackAnimationTime() : stateTime);
        int[] grip = switch (current) {
            case RUNNING -> CARRY_RUN_GRIP[carryRun.right().getKeyFrameIndex(stateTime)];
            case ATTACKING -> ATTACK_GRIP[frame];
            case JUMPING -> CARRY_JUMP_GRIP;
            case FALLING -> CARRY_FALL_GRIP;
            case HIT -> drowning.water() == null ? HIT_GRIP : DROWN_GRIP[drowning.pose()];
            case DISAPPEARING -> ATTACK_GRIP[0];
            case LADDER -> LADDER_GRIP;
            default -> CARRY_IDLE_GRIP[carryIdle.right().getKeyFrameIndex(stateTime)];
        };
        out.set(frameX() + (facingRight ? grip[0] : FRAME_WIDTH - 1 - grip[0]), frameY() + grip[1]);
    }

    /**
     * Where a throw starts: the hand of the D79 figure, in Entity-box coordinates, which every thrown-stone route and room was
     * tuned for (D166). D168 draws the object in the new figure's free fist ({@link #heldObjectGrip}) but keeps this
     * gameplay point, so no throw changes; the object leaves the drawn fist by up to 9 px across and 8 px up or down (the
     * fall facing right is the farthest) as the throw clip starts. During an attack the throw starts at the drawn fist
     * (author, 2026-11-29): D79's raised sword hand was up to 17 px above it.
     */
    private static final int[] THROW_IDLE_RIGHT = {32, 32}, THROW_IDLE_LEFT = {15, 32}, THROW_RUN_RIGHT = {32, 31},
        THROW_RUN_LEFT = {15, 31}, THROW_JUMP_RIGHT = {31, 22}, THROW_JUMP_LEFT = {16, 22}, THROW_FALL_RIGHT = {29, 22},
        THROW_FALL_LEFT = {17, 22}, THROW_LADDER = {28, 20};
    private final Vector2 throwScratch = new Vector2();

    /** The throw's start, in world coordinates (D166's hand, see {@link #THROW_IDLE_RIGHT}). Allocates nothing. */
    public void throwOrigin(Vector2 out) {
        if (current == State.ATTACKING) {
            heldObjectGrip(out);
            return;
        }
        int[] grip = switch (current) {
            case IDLE -> facingRight ? THROW_IDLE_RIGHT : THROW_IDLE_LEFT;
            case RUNNING -> facingRight ? THROW_RUN_RIGHT : THROW_RUN_LEFT;
            case JUMPING -> facingRight ? THROW_JUMP_RIGHT : THROW_JUMP_LEFT;
            case LADDER -> THROW_LADDER;
            case FALLING, HIT, HANGING -> facingRight ? THROW_FALL_RIGHT : THROW_FALL_LEFT;
            default -> facingRight ? THROW_IDLE_RIGHT : THROW_IDLE_LEFT;
        };
        out.set(position.x + grip[0], position.y + grip[1]);
    }

    /** World X of the drawn frame's left edge: the frame's body axis on the hitbox centre. */
    public float frameX() { return position.x + pivotX() - FRAME_PIVOT_X; }

    /** World Y of the drawn frame's top edge (Y grows down): the frame's bottom row lands on the box bottom, the floor line. */
    public float frameY() { return position.y + size.y - FRAME_HEIGHT; }

    /** True in the states the second set draws over: standing, looking and running. */
    private boolean overlaid() {
        return current == State.IDLE || current == State.RUNNING;
    }

    /** True in the airborne states the carry clips draw over while an object is held. */
    private boolean airborne() {
        return current == State.JUMPING || current == State.FALLING || current == State.HANGING;
    }

    /**
     * Chooses what is drawn this frame, in priority order: a thread-pull frame (#341), the ladder's up, down or hold
     * clip, then over standing, looking and running the throw, the carry clips and the landing squat, over jumping and
     * falling the carry clips while an object is held, else the state's clip in the facing sheet.
     */
    private void selectDrawn() {
        drawnTime = stateTime;
        drawnColumn = 0;
        if (drowning.water() != null) {
            drawn = drownClip.of(facingRight); drawnRow = DROWN_ROW; drawnTime = (drowning.pose() + FRAME_MIDDLE) * STEP_TIME;
        } else if (pullFrame != NO_PULL) {
            drawn = pullClip.of(facingRight); drawnRow = PULL_ROW; drawnTime = pullFrame * STEP_TIME;
        } else if (current == State.LADDER) {
            float direction = ladderDirection();
            drawn = direction < 0 ? ladderUp : direction > 0 ? ladderDown : ladderHold;
            drawnRow = direction < 0 ? LADDER_UP_ROW : direction > 0 ? LADDER_DOWN_ROW : LADDER_HOLD_ROW;
        } else if (overlaid() && throwTime != OVERLAY_OFF) {
            drawn = throwClip.of(facingRight); drawnRow = THROW_ROW; drawnTime = throwTime;
        } else if (overlaid() && carried != null) {
            Facing clip = current == State.RUNNING ? carryRun : carryIdle;
            drawn = clip.of(facingRight); drawnRow = clip.row();
        } else if (overlaid() && landTime != OVERLAY_OFF) {
            drawn = landClip.of(facingRight); drawnRow = LAND_ROW; drawnTime = landTime;
        } else if (airborne() && carried != null) {
            Facing clip = current == State.JUMPING ? carryJump : carryFall; // a hanging hero holds it as in a fall
            drawn = clip.of(facingRight); drawnRow = clip.row();
        } else {
            drawn = facingRight ? animations.get(current) : leftAnimations.get(current);
            Clip clip = clipOf(current);
            drawnRow = clip.row(); drawnColumn = clip.column();
            if (current == State.ATTACKING) drawnTime = attackAnimationTime();
        }
    }

    /** The region drawn this frame. */
    public TextureRegion currentFrame() {
        selectDrawn();
        return drawn == null ? null : drawn.getKeyFrame(drawnTime);
    }

    /** The sheet {@link #currentFrame()} comes from, for tests that measure its pixels. */
    public SpriteSheets.Sheet currentSheet() {
        if (current == State.LADDER && pullFrame == NO_PULL) return SpriteSheets.HERO_LADDER;
        return facingRight ? SpriteSheets.HERO_RIGHT : SpriteSheets.HERO_LEFT;
    }

    /** The cell (column, row) of {@link #currentFrame()} in {@link #currentSheet()}. */
    public void currentCell(GridPoint2 out) {
        selectDrawn();
        out.set(drawnColumn + (drawn == null ? 0 : drawn.getKeyFrameIndex(drawnTime)), drawnRow);
    }

    /** #341: draws pull frame {@link #PULL_TUG}, {@link #PULL_LIFT} or {@link #PULL_LAND} in place of everything else; {@link #NO_PULL} stops. */
    public void showPull(int frame) {
        if (frame < NO_PULL || frame >= PULL_FRAMES) throw new IllegalArgumentException("pull frame " + frame);
        pullFrame = frame;
    }

    public int pullFrame() { return pullFrame; }

    /**
     * #341: where the thread is tied in pull frame {@code frame} in the current facing: the centre of the back wrist's
     * pixel, in world coordinates (Y grows down), written into {@code out} (returned). Allocates nothing.
     */
    public Vector2 pullWrist(int frame, Vector2 out) {
        int[] wrist = PULL_WRIST_RIGHT[frame];
        float x = facingRight ? wrist[0] : FRAME_WIDTH - 1 - wrist[0];
        return out.set(frameX() + x + PIXEL_CENTRE, frameY() + wrist[1] + PIXEL_CENTRE);
    }

    private static Clip clipOf(State state) {
        for (Clip clip : CLIPS) if (clip.state() == state) return clip;
        throw new IllegalStateException("no clip for " + state);
    }

    @Override public void render(Batch batch) {
        if (respawnPhase == RespawnPhase.DYING && pullFrame != NO_PULL) {
            renderPull(batch);
            return;
        }
        if (snare != null) renderHanging(batch);
        else renderBody(batch);
        if (drawsLandingPose()) {
            // The slack thread hangs from the landing frame's back wrist, on that wrist's side of the body (behind him,
            // facing right), and dissolves while the landing frame is drawn; it never outlives the hand that holds it.
            float poseSeconds = respawnPhase == RespawnPhase.LANDING ? LANDING_POSE_SECONDS : PIT_LANDING_POSE_SECONDS;
            pullWrist(PULL_LAND, wristScratch);
            float side = wristScratch.x < centerX() ? -1f : 1f;
            thread.drawSlack(batch, wristScratch.x, wristScratch.y, position.y + size.y, side, 1f - arrivalTimer / poseSeconds);
        }
    }

    /** His frame, and the thing in his hand over it. */
    private void renderBody(Batch batch) {
        TextureRegion frame = currentFrame();
        if (frame != null) batch.draw(frame, frameX(), frameY(), FRAME_WIDTH, FRAME_HEIGHT);
        if (carried != null) carried.renderHeld(batch);
    }

    /**
     * Hanging in a snare (D251): the cord runs up behind his head and the ring lies over his chest, and all of him swings from the
     * tree's tip ({@link Snare#swayX()}). The picture alone swings: the positions are put back, so his box and the thing he holds stay.
     */
    private void renderHanging(Batch batch) {
        float sway = snare.swayX(), ringTop = position.y + hitbox.offsetY + Snare.RING_DROP, x = position.x;
        snare.renderCord(batch, centerX(), ringTop);
        float heldX = carried == null ? 0f : carried.position.x;
        position.x = x + sway;
        if (carried != null) carried.position.x = heldX + sway;
        renderBody(batch);
        snare.renderRing(batch, centerX(), ringTop);
        position.x = x;
        if (carried != null) carried.position.x = heldX;
    }

    /** Where the hero is in the death and respawn sequence (D81). */
    public RespawnPhase respawnPhase() { return respawnPhase; }

    /** True while the landing pull frame is drawn: after a pull (under the fade-in) or after a pit, for its first seconds. */
    public boolean drawsLandingPose() { return pullFrame == PULL_LAND; }

    /** The thread beat on the dying hero: the tug or lift frame (facing away from the start), the pull offset, the thread. */
    private void renderPull(Batch batch) {
        float pull = Math.max(0f, Math.min(1f, (deathTimer - THREAD_TAUT) / RoomFade.HALF_SECONDS));
        float dx = PULL_DISTANCE * pullDirection * pull, dy = -PULL_RISE * pull; // toward the start; up is -Y
        TextureRegion frame = currentFrame(); // the pull frame showPull holds
        if (frame != null) batch.draw(frame, frameX() + dx, frameY() + dy, FRAME_WIDTH, FRAME_HEIGHT);
        pullWrist(pullFrame, wristScratch);
        float drawn = Math.min(1f, (deathTimer - THREAD_DRAW_START) / (THREAD_DRAW_END - THREAD_DRAW_START));
        float length = 1f - (1f - drawn) * (1f - drawn); // ease out: the tip slows as it reaches the start
        float tighten = Math.max(0f, Math.min(1f, (deathTimer - THREAD_DRAW_END) / (THREAD_TAUT - THREAD_DRAW_END)));
        float sag = THREAD_SAG * (1f - tighten * tighten); // ease in: it snaps taut at the end
        float glint = tighten > 0 && tighten < 1 ? 1f - tighten : -1f; // from the start (1) to the wrist (0)
        // The sag stops at the higher of the two floor lines (the hero's and the start's; Y down, so the smaller Y).
        float floorY = Math.min(position.y + size.y, startingPosition.y + size.y);
        thread.draw(batch, wristScratch.x + dx, wristScratch.y + dy, threadAnchor.x, threadAnchor.y, sag, length, glint, floorY);
    }
    public int ammunition() { return level.rangedStock.count(); }
    /** How many fireballs the stock holds at most now: three, or four from the healer's purchase until the boss falls (D304). */
    public int ammunitionCapacity() { return level.rangedStock.capacity(); }
    public float verticalMovement() { return gameplayInput.verticalMovement(); }

    private float targetDistance(com.jlogicsoftware.kimeria.entity.Entity target) {
        Rectangle b = hitboxBoundsInto(bodyScratch);
        float dx = target.centerX() - (b.x + b.width / 2), dy = target.centerY() - (b.y + b.height / 2);
        return dx * dx + dy * dy;
    }

    public Trigger selectedMechanism() {
        if (level == null || !canFight()) return null;
        Trigger best = null;
        for (int i = 0, n = level.triggers.size(); i < n; i++) {
            Trigger target = level.triggers.get(i);
            if (!mechanismEligible(target)) continue;
            if (best == null || targetDistance(target) < targetDistance(best)
                || (targetDistance(target) == targetDistance(best) && target.id < best.id)) best = target;
        }
        return best;
    }

    private boolean mechanismEligible(Trigger target) {
        return level != null && canFight() && !target.isRemoved() && !target.spent() && overlapsEntity(target);
    }

    private boolean carryablesEligible() {
        return level != null && carried == null && canFight() && !isAttacking && ladder == null;
    }

    private Rectangle pickupReachBounds() {
        Rectangle reach = hitboxBoundsInto(reachScratch);
        // A small hand/contact tolerance, not a remote interaction radius.
        reach.x -= PICKUP_REACH; reach.y -= PICKUP_REACH;
        reach.width += PICKUP_REACH * 2; reach.height += PICKUP_REACH * 2;
        return reach;
    }

    public Carryable selectedCarryable() {
        if (!carryablesEligible()) return null;
        Rectangle reach = pickupReachBounds();
        Carryable best = null;
        for (int i = 0, n = level.objects.size(); i < n; i++) if (level.objects.get(i) instanceof Carryable target && target.available() && reach.overlaps(target.bounds())) {
            if (best == null || targetDistance(target) < targetDistance(best)
                || (targetDistance(target) == targetDistance(best) && target.id < best.id)) best = target;
        }
        return best;
    }

    /** Picks the one target Up will affect, using distance then Tiled ID across both types. */
    private InteractionTarget selectedInteraction() {
        if (level == null || !canFight()) return null;
        Trigger mechanism = selectedMechanism();
        Carryable carryable = selectedCarryable();
        if (mechanism == null) return carryable == null ? null : interaction.set(carryable, null);
        if (carryable == null) return interaction.set(null, mechanism);
        float mechanismDistance = targetDistance(mechanism);
        float carryableDistance = targetDistance(carryable);
        if (carryableDistance < mechanismDistance
            || (carryableDistance == mechanismDistance && carryable.id < mechanism.id))
            return interaction.set(carryable, null);
        return interaction.set(null, mechanism);
    }

    private Entity interactionFeedbackTarget(InteractionTarget target) {
        if (target == null) return null;
        return target.carryable() != null ? target.carryable() : level.mechanismFeedbackTarget(target.mechanism());
    }

    private Rectangle placementBounds() {
        Rectangle body = hitboxBounds();
        return new Rectangle(facingRight ? body.x + body.width + PLACEMENT_GAP : body.x - (Carryable.BODY_SIZE + PLACEMENT_GAP),
            body.y + body.height - Carryable.BODY_SIZE, Carryable.BODY_SIZE, Carryable.BODY_SIZE);
    }

    private boolean putDownCarried() {
        if (!canFight() || carried == null || isAttacking || ladder != null) return false;
        Rectangle place = placementBounds();
        if (level.ground.blocksObject(place, true)) return false;
        carried.release(place.x, place.y, false, facingRight);
        carried = null;
        gestureLeft = GESTURE_SECONDS;
        return true;
    }

    /** True when the hero stands at a ladder's top and Down would climb down it. */
    private boolean ladderTopEntryDown() {
        LadderEntry entry = ladderEntry();
        return entry != null && entry.canClimbDown(); // also inside the regrab pause after a step-off: the ladder still wins
    }

    private void pickUp(Carryable target) {
        if (!canFight() || target == null || isAttacking || ladder != null) return;
        carried = target;
        gestureLeft = GESTURE_SECONDS;
        cameraTarget(cameraFocusX, verticalFollow.focus(position.y), carryHintCameraAnchor);
        carryHintVisible = true;
        carried.pickUp(this);
    }

    /** Selection happens once: dropping the reference after a throw cannot fall through to a fireball. */
    private void shoot() {
        if (!canFight()) return;
        if (carried != null) {
            throwOrigin(throwScratch);
            carried.throwFrom(throwScratch.x, throwScratch.y, facingRight);
            carried = null;
            endKeyStep(KeyCoach.Step.THROW);
            throwTime = 0;
            gestureLeft = GESTURE_SECONDS;
        } else if (level.rangedStock.spend()) {
            Rectangle body = hitboxBounds();
            level.queueSpawn(new Fireball(assets, game, this, level.ground, level.fx, body.x + (body.width - Fireball.BODY_SIZE) / 2, body.y + FIREBALL_SPAWN_OFFSET_Y, facingRight));
            gestureLeft = GESTURE_SECONDS;
        }
    }

    private Msg mechanismAction(Trigger trigger) {
        if (trigger.flower) return Msg.LIGHT_UP;
        return level != null && level.mechanismFeedbackTarget(trigger) instanceof Lever lever ? lever.isUp() ? Msg.TURN_OFF : Msg.TURN_ON : Msg.INTERACT;
    }

    private Msg mechanismLabel(Trigger trigger) {
        if (trigger.flower) return Msg.FERN_FLOWER;
        Entity target = level.mechanismFeedbackTarget(trigger);
        return target instanceof Lever ? Msg.LEVER : target instanceof Torch ? Msg.TORCH : Msg.MECHANISM;
    }
    /** The Ranged button's name: what the keyboard and gamepad prompts say (the touch button draws {@link #rangedGlyph()}). */
    public Msg rangedLabel() { return carried != null ? Msg.THROW : ammunition() > 0 ? Msg.FIREBALL : Msg.NO_AMMO; }

    /** The pictogram on the touch Ranged button (#492, D138), one per {@link #rangedLabel()} state. */
    public TouchGlyph rangedGlyph() { return carried != null ? TouchGlyph.THROW : ammunition() > 0 ? TouchGlyph.FIREBALL : TouchGlyph.EMPTY; }

    public String rangedPrompt() {
        return prompt(actionBinding(true), rangedLabel().t(game.language()));
    }

    /**
     * A label above the hero: "{@code binding}: {@code text}". On touch the binding is dropped (D138, #492): the stick and the
     * buttons carry no key to name, and the buttons show pictograms, so the label says only what happens. The device is the one
     * the player used last ({@link GameplayInput#device()}), so a touch laptop's keyboard player still sees the key names.
     */
    private String prompt(String binding, String text) {
        return gameplayInput.device() == GameplayInput.Device.TOUCH ? text : binding + ": " + text;
    }
    /**
     * The contextual (interaction) label: the fireball-stock status message, or inside a map {@code controls}
     * zone the pickup/lever/ladder instructions (also while carrying). Immediate, and independent of the
     * zone message ({@link #zoneHint()}): the two are drawn together (#211).
     */
    public String contextHint() {
        if (fullFireballRefill() != null) return Msg.FIREBALL_STOCK_FULL.t(game.language());
        if (level == null || !canFight() || isAttacking || snare != null) return "";
        String control = controlHint();
        return control.isEmpty() ? keyCoachHint() : control;
    }

    /**
     * The map-authored tutorial message of the hint zone the hero stands in (D33), or "". The HUD holds it
     * back briefly, animates it in and lets it linger; it is never hidden or replaced by {@link #contextHint()}.
     * It depends only on the hero's position and whether they can act, so an attack or a conflicting
     * direction input does not retire it.
     */
    public String zoneHint() {
        if (level == null || !canFight()) return "";
        var zone = level.hints().message(this);
        if (zone == null) return "";
        // A zone with a touch variant (D139) says it while the touch tutorial guides the player; a keyboard or a pad that moved the hero ends that.
        boolean touchText = zone.touchMessage() != null && game.touch() != null && game.touch().touchGuided();
        return (touchText ? zone.touchMessage() : zone.message()).t(game.language());
    }

    /**
     * Fills what the touch tutorial needs from the hero and the room (D139, {@link TouchCoach}): the coach zones holding the hero, his x, whether a
     * keyboard or a pad moved him, a hand-operated object in reach, something carried, and a throw or an interaction this frame.
     */
    public void coachSignals(TouchCoach.Signals out) {
        if (level == null) return;
        level.hints().coach(this, out);
        out.heroX = centerX();
        out.nonTouchMoved = gameplayInput.nonTouchMoved();
        out.leverInReach = selectedMechanism() != null;
        out.carrying = carried != null;
        out.respawning = respawnPhase != RespawnPhase.NONE;
        out.threw = gameplayInput.rangedPressed();
        out.interacted = gameplayInput.upPressed();
    }

    /**
     * The key of the control being taught (#979, D282): "A / D: Move", "J: Jump", "L: Throw" or "K: Sword" in the label above the hero while
     * a tutorial zone of the map holds him and the action is not yet done. Only on a keyboard or a gamepad: a touch player has the touch coach.
     * The text is rebuilt only when the step, the device, the handedness or the language changes, so a frame allocates nothing.
     */
    /** Once a frame: the keyboard tutorial's hold runs down, and a keyboard in use is remembered (the gamepad is the first guess until it is). */
    private void tickKeyCoach() {
        KeyCoach coach = game.keyCoach();
        if (coach == null) return;
        coach.tick(FrameTime.seconds());
        if (gameplayInput.device() == GameplayInput.Device.KEYBOARD && gameplayInput.nonTouchMoved()) coach.keyboardSeen();
    }

    /** The device the prompt speaks for: before any key is used, a connected gamepad is the better guess than the keyboard's default (the player skipped the book with it). */
    private GameplayInput.Device promptDevice(KeyCoach coach) {
        GameplayInput.Device device = gameplayInput.device();
        return device == GameplayInput.Device.KEYBOARD && !coach.wasKeyboardSeen() && game.gamepad().isConnected() ? GameplayInput.Device.GAMEPAD : device;
    }

    private String keyCoachHint() {
        KeyCoach coach = game.keyCoach();
        if (coach == null || level == null) return "";
        if (gameplayInput.device() == GameplayInput.Device.TOUCH || (game.touch() != null && game.touch().touchGuided())) return "";
        KeyCoach.Step step = coach.update(level.hints().keyCoach(this), centerX(), carried != null);
        if (step == null) return "";
        GameplayInput.Device device = promptDevice(coach);
        if (step != keyPromptStep || device != keyPromptDevice || game.leftHanded() != keyPromptLeft || game.language() != keyPromptLanguage) {
            keyPromptStep = step; keyPromptDevice = device; keyPromptLeft = game.leftHanded(); keyPromptLanguage = game.language();
            Language l = keyPromptLanguage;
            KeyBindings keys = KeyBindings.of(keyPromptLeft);
            boolean pad = device == GameplayInput.Device.GAMEPAD;
            String binding = switch (step) {
                case MOVE -> pad ? (keyPromptLeft ? Msg.RIGHT_STICK : Msg.LEFT_STICK).t(l) + (keyPromptLeft ? "" : " / " + Msg.PAD_DPAD.t(l)) : keys.moveName();
                case JUMP -> pad ? (keyPromptLeft ? Msg.PAD_DPAD.t(l) + " " + Msg.DOWN.t(l) : "A") : keys.jumpName();
                case THROW -> actionBinding(true, device);
                case SWORD -> actionBinding(false, device);
            };
            Msg label = switch (step) { case MOVE -> Msg.MOVE; case JUMP -> Msg.JUMP; case THROW -> Msg.THROW; case SWORD -> Msg.ATTACK; };
            keyPromptText = binding + ": " + label.t(l);
        }
        return keyPromptText;
    }

    private String controlHint() {
        if (level == null || !level.hints().controls(this)) return "";
        String interaction = interactionHint();
        return interaction.isEmpty() ? ladderHint() : interaction;
    }

    /** Teaches how to take hold of a ladder in reach; a pickup or mechanism hint takes precedence. */
    private String ladderHint() {
        LadderEntry entry = ladderEntry();
        if (entry == null) return "";
        if (entry.canClimbUp() && entry.canClimbDown())
            return prompt(directionBinding(true, false), Msg.CLIMB.t(game.language())) + "\n"
                + prompt(directionBinding(false, true), Msg.CLIMB_DOWN.t(game.language()));
        String directions = directionBinding(entry.canClimbUp(), entry.canClimbDown());
        Msg action = entry.canClimbDown() && !entry.canClimbUp() ? Msg.CLIMB_DOWN : Msg.CLIMB;
        return prompt(directions, action.t(game.language()));
    }

    private String interactionHint() {
        if (carried != null) {
            Trigger mechanism = selectedMechanism();
            if (!carryHintVisible) return mechanism == null ? "" : mechanismHint(mechanism);
            String place = prompt(directionBinding(false, true), Msg.PUT_DOWN.t(game.language()));
            if (level.ground.blocksObject(placementBounds(), true)) place += " - " + Msg.PLACE_BLOCKED.t(game.language());
            String carrying = place + "\n" + rangedPrompt();
            return mechanism == null ? carrying : mechanismHint(mechanism) + "\n" + carrying;
        }
        InteractionTarget target = selectedInteraction();
        if (target == null) return "";
        if (target.carryable() != null)
            return prompt(directionBinding(true, false), Msg.PICK_UP.t(game.language()) + " - " + target.carryable().label().t(game.language()));
        return mechanismHint(target.mechanism());
    }

    private String mechanismHint(Trigger mechanism) {
        return prompt(directionBinding(true, false), mechanismAction(mechanism).t(game.language()) + " - " + mechanismLabel(mechanism).t(game.language()));
    }

    /** Mechanisms keep their local anchor even when the hero already carries another object; the carry label and the key prompts go with him (D333). */
    public void contextHintPosition(Vector2 out) {
        FireballRefill refill = fullFireballRefill();
        if (refill != null) {
            out.set(refill.centerX(), refill.getY() - HINT_TARGET_OFFSET_Y);
            return;
        }
        LadderEntry entry = interactionHint().isEmpty() ? ladderEntry() : null;
        if (entry != null) { out.set(entry.ladder().centerX(), getY() + HINT_PLAYER_OFFSET_Y); return; }
        if (carried != null && selectedMechanism() == null) { out.set(centerX(), getY() + HINT_PLAYER_OFFSET_Y); return; }
        InteractionTarget selection = selectedInteraction();
        Entity target = interactionFeedbackTarget(selection);
        out.set(target == null ? centerX() : target.centerX(),
            target == null ? getY() + HINT_PLAYER_OFFSET_Y : Math.min(target.getY() - HINT_TARGET_OFFSET_Y, getY() + HINT_PLAYER_OFFSET_Y));
    }

    /** Where the zone message sits: centred on its zone, mid-screen above the standing hero's head. */
    public void zoneHintPosition(Vector2 out) {
        var zone = level == null ? null : level.hints().message(this);
        if (zone == null) return;
        out.set(zone.bounds().x + zone.bounds().width / 2, zone.anchorY(HINT_ZONE_HEIGHT_FRACTION));
    }

    /** The vertical input the current device uses for Up and/or Down. */
    private String directionBinding(boolean up, boolean down) {
        var keys = KeyBindings.of(game.leftHanded());
        var lang = game.language();
        return switch (gameplayInput.device()) {
            case KEYBOARD -> up && down ? keys.upName() + "/" + keys.downName() : up ? keys.upName() : keys.downName();
            case GAMEPAD -> (game.leftHanded() ? Msg.RIGHT_STICK : Msg.LEFT_STICK).t(lang) + " " + (up ? Msg.UP : Msg.DOWN).t(lang);
            case TOUCH -> ""; // never shown: prompt() drops the binding on touch (D138)
        };
    }

    private String actionBinding(boolean ranged) { return actionBinding(ranged, gameplayInput.device()); }

    private String actionBinding(boolean ranged, GameplayInput.Device device) {
        var keys = KeyBindings.of(game.leftHanded());
        var lang = game.language();
        return switch (device) {
            case KEYBOARD -> ranged ? keys.rangedName() : keys.actionName();
            case GAMEPAD -> game.leftHanded() ? (ranged ? Msg.DPAD_UP : Msg.DPAD_ACTION).t(lang) : ranged ? "Y" : "X/B";
            case TOUCH -> ""; // never shown: prompt() drops the binding on touch (D138)
        };
    }

    public Entity interactionFeedbackTarget() {
        if (!canFight() || !gameplayInput.up()) return null;
        return interactionFeedbackTarget(selectedInteraction());
    }

    /**
     * The passive targets of D82 (were the grey corner brackets): every target that is in reach and eligible but not
     * {@code selected}, and, while a lever is selected, the mechanisms it drives. {@code out} is cleared first; each
     * entity appears once and never the selected one. The fairy guide draws them; eligibility is unchanged.
     */
    public void collectPassiveTargets(Array<Entity> out, Entity selected) {
        out.clear();
        if (level == null || !canFight()) return;
        if (carryablesEligible()) {
            Rectangle reach = pickupReachBounds();
            for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Carryable target
                && target.available() && reach.overlaps(target.bounds())) addPassive(out, target, selected);
        }
        for (int i = 0; i < level.triggers.size(); i++) {
            Trigger trigger = level.triggers.get(i);
            if (mechanismEligible(trigger)) addPassive(out, level.mechanismFeedbackTarget(trigger), selected);
        }
        if (selected instanceof Lever lever) level.linkedMechanismsInto(lever.trigger, out);
        out.removeValue(selected, true);
    }

    /** Fills {@code out} (cleared first) with the mechanisms of {@code selected} when it is a lever, else leaves it empty (D87: the fairy's off-screen cue). */
    public void collectLinkedTargets(Array<Entity> out, Entity selected) {
        out.clear();
        if (level != null && canFight() && selected instanceof Lever lever) level.linkedMechanismsInto(lever.trigger, out);
    }

    /** Adds {@code target} once (identity), never the selected one. */
    private static void addPassive(Array<Entity> out, Entity target, Entity selected) {
        if (target != null && target != selected && !out.contains(target, true)) out.add(target);
    }

    private void updatePlayerState() {
        State next = State.IDLE;

        if (horizontalMovement < 0 && facingRight) {
            facingRight = false;
        } else if (horizontalMovement > 0 && !facingRight) {
            facingRight = true;
        }

        if (horizontalMovement != 0) next = State.RUNNING;
        if (velocity.y > 0) next = State.FALLING;
        if (velocity.y < 0) next = State.JUMPING;
        if (ladder != null) next = State.LADDER;
        if (snare != null) next = State.HANGING;
        if (isAttacking) next = State.ATTACKING;

        setState(next);
    }

    private void updatePlayerMovement(float dt) {
        tryJump(dt);

        if (velocity.y > gravityPerSecond() * COYOTE_SECONDS) onGround = false; // coyote time

        velocity.x = horizontalMovement * MOVE_SPEED;
        if (quickSand != null) velocity.x *= QUICKSAND_RUN_FACTOR;
        if (currentEscalator != null) {
            velocity.x += currentEscalator.riderVelocityX();
        }
        position.x += velocity.x * dt;
    }

    /** A puff at the feet (the floor line, larger Y is lower) and a quieter scuff than the jump's; in mire the squat alone, its splash is {@code MireCues}'. */
    private void landingPuff() {
        if (carried == null) landTime = 0;
        if (level != null && level.mire.holds(this)) return;
        if (level != null) level.fx.environment.landingPuff(position.x + hitbox.offsetX + hitbox.width / 2f, position.y + hitbox.offsetY + hitbox.height);
        if (game.playSounds()) game.playSound("dust_puff", LANDING_SOUND_VOLUME);
    }

    private void playerJump(float dt) {
        headBumped = false;
        if (game.playSounds()) game.playSound("jump");
        if (ladder != null) {
            // Letting go with a hop: sideways drift comes from the held direction like any airborne jump.
            velocity.y = -jumpForce() * LADDER_JUMP_SPEED_FACTOR;
            releaseLadder();
        } else {
            // Ordinary ground jump only: a puff at the feet (feetY is the floor line, larger Y is lower) and its scuff; out of mire drops of it and its suck.
            if (level != null && level.mire.holds(this)) level.mire.tornFree(this);
            else {
                if (level != null) level.fx.environment.dustPuff(position.x + hitbox.offsetX + hitbox.width / 2f, position.y + hitbox.offsetY + hitbox.height);
                if (game.playSounds()) game.playSound("dust_puff");
            }
            velocity.y = -jumpForce();
            if (quickSand != null) velocity.y *= QUICKSAND_JUMP_FACTOR;
        }
        // The launch frame's own lift, as designed at 60 Hz: one reference step at launch speed, whatever the frame time (D98).
        if (dt > 0) {
            float headBefore = position.y + hitbox.offsetY;
            position.y += velocity.y * REFERENCE_STEP;
            if (level != null) stopAtCeiling(headBefore);
        }
        onGround = false;
    }

    /**
     * The head stops at a ceiling the launch lift ran into (D166: a 32 px passage leaves the 28 px body 4 px, less than the
     * 5.6 px lift). Left inside the block, the sideways pass that follows would throw the hero out at one of its ends. World Y
     * grows downward, so the ceiling's underside is its larger Y. Only a block the lift itself entered from below counts: its
     * underside lies between the head before the lift ({@code headBefore}) and after it. A solid the body already overlapped
     * (a lever wall coming down beside or onto him) is left to the ordinary collision pass, so a jump never moves him down
     * through it or sideways.
     */
    /** A head flush under a ceiling may sit a rounding error inside it: that ceiling still counts as one the lift ran into. */
    private static final float CEILING_SLACK = .01f;

    private void stopAtCeiling(float headBefore) {
        float head = position.y + hitbox.offsetY, stop = head;
        for (int i = 0; i < level.ground.collisionBlocks.size(); i++) {
            CollisionBlock block = level.ground.collisionBlocks.get(i);
            if (!block.isActive() || block.isPlatform() || block.isQuickSand() || !CollisionUtils.checkCollision(this, block)) continue;
            float underside = block.getY() + block.getHeight();
            if (underside > head && underside <= headBefore + CEILING_SLACK && underside > stop) stop = underside;
        }
        if (stop > head) {
            position.y = stop - hitbox.offsetY;
            velocity.y = 0;
            bumpedHead();
        }
    }

    private void tryJump(float dt) {
        if (jumpBuffer.consume(!isAttacking && respawnPhase == RespawnPhase.NONE && (onGround || ladder != null) && sunk() <= QUICKSAND_FREE_DEPTH)) {
            playerJump(dt);
            endKeyStep(KeyCoach.Step.JUMP);
        }
    }

    private void endKeyStep(KeyCoach.Step step) {
        KeyCoach coach = game.keyCoach();
        if (coach != null) coach.done(step);
    }

    /** Used at gameplay boundaries so held or queued menu/death input cannot jump. */
    public void resetJumpInput() {
        jumpBuffer.reset();
        gameplayInput.reset();
    }

    /** Called once by the game when it builds the room again: whether this death was the one the child's page took (#904). */
    public boolean diedUnderBook() { return diedUnderBook; }

    /**
     * @param showCause whether to slow time so the player can see what killed them. A fall into a
     *                  pit has nothing to look at (the player is off screen), so it resets at once.
     */
    private void die(boolean showCause) {
        if (!loseLife()) return;
        if (game.playSounds()) game.playSound("hit");
        velocity.setZero();
        diedUnderBook = game.claimDeathBook();
        // The child's page takes the time of a death by a blow even from a pit, and holds it longer, so it can be read (#904).
        if (showCause || diedUnderBook) {
            respawnPhase = RespawnPhase.DYING;
            deathTimer = 0f;
            deathFadeRequested = false;
            if (!diedUnderBook) aimThread();
            game.setTimeScale(DEATH_TIME_SCALE);
        } else {
            requestRoomReset();
        }
    }

    /** What every death begins with; false where he cannot die. */
    private boolean loseLife() {
        if (isGotHit || victoryWalk || isReachedCheckpoint || game.invulnerable()) return false; // at the exit the hero is safe: the salute always ends in the next level (D275)
        releaseSnare(Snare.Release.ENDED);
        level.playerDied();
        isGotHit = true;
        resetJumpInput();
        horizontalMovement = 0;
        setState(State.HIT);
        return true;
    }

    /** Black water has him (docs/SWAMP_1.md, "Drowning card"): his fall ends here and no key frees him. Its sound is {@code world.BlackWater}'s. */
    private boolean drown(BogSurface water) {
        if (!loseLife()) return false;
        respawnPhase = RespawnPhase.DROWNING;
        isAttacking = attackHitboxAdded = false;
        deathFadeRequested = false;
        drowning.begin(water, feetY() - water.getY());
        velocity.y = 0;
        return true;
    }

    /** What takes him under. */
    public Drowning drowning() { return drowning; }

    /** The water brakes his leap and he hangs at its own depth under the surface, wherever that is by now. */
    private void sinkInWater(float dt) {
        float step = Math.min(dt, MAX_PHYSICS_FRAME_SECONDS);
        drowning.advance(step);
        BogSurface water = drowning.water();
        velocity.x = Drowning.braked(velocity.x, step);
        position.x += velocity.x * step;
        checkHorizontalCollisions(level.ground);
        float left = position.x + hitbox.offsetX, inside = Math.max(water.getX(), Math.min(left, water.getX() + water.getWidth() - hitbox.width));
        position.x += inside - left;
        position.y = water.getY() + drowning.depth() - hitbox.offsetY - hitbox.height;
        if (respawnPhase == RespawnPhase.DYING) { // the child's page lies over it: the world slows once he is gone
            if (drowning.under()) game.setTimeScale(DEATH_TIME_SCALE);
        } else if (drowning.clock() >= Drowning.FADE_AT && !deathFadeRequested) {
            diedUnderBook = game.claimDeathBook();
            deathFadeRequested = !diedUnderBook;
            deathTimer = 0f;
            if (diedUnderBook) respawnPhase = RespawnPhase.DYING;
            else game.beginDeathFade();
        }
    }

    private void requestRoomReset() {
        respawnPhase = RespawnPhase.RESETTING;
        game.resetRoom();
    }

    /**
     * The thread's far end: the back wrist of the landing frame at the room start (facing right, as every respawn
     * faces), where he will land; or straight up out of the view when he dies at the start. The pull frames are drawn
     * yanked backward by the back wrist, so the pull faces away from the start: a start on the left (smaller X) means
     * facing right. World Y grows down: "up" is a smaller Y.
     */
    private void aimThread() {
        int[] land = PULL_WRIST_RIGHT[PULL_LAND];
        float toFrameX = pivotX() - FRAME_PIVOT_X, toFrameY = size.y - FRAME_HEIGHT; // box -> frame, as frameX/frameY
        threadAnchor.set(startingPosition.x + toFrameX + land[0] + PIXEL_CENTRE, startingPosition.y + toFrameY + land[1] + PIXEL_CENTRE);
        boolean startOnRight = threadAnchor.x >= centerX();
        threadFacesRight = !startOnRight;
        pullDirection = startOnRight ? 1f : -1f;
        int[] tug = PULL_WRIST_RIGHT[PULL_TUG];
        float tugX = threadFacesRight ? tug[0] : FRAME_WIDTH - 1 - tug[0];
        float wristX = position.x + toFrameX + tugX + PIXEL_CENTRE, wristY = position.y + toFrameY + tug[1] + PIXEL_CENTRE;
        if (Math.abs(threadAnchor.x - wristX) + Math.abs(threadAnchor.y - wristY) < THREAD_NEAR) {
            threadFacesRight = facingRight;
            pullDirection = 0f;
            // straight up from the wrist of the lift, the frame drawn once the thread is taut (its wrist is 4 px off the tug's)
            int[] lift = PULL_WRIST_RIGHT[PULL_LIFT];
            float liftX = threadFacesRight ? lift[0] : FRAME_WIDTH - 1 - lift[0];
            threadAnchor.set(position.x + toFrameX + liftX + PIXEL_CENTRE, position.y + toFrameY + lift[1] + PIXEL_CENTRE - THREAD_UP);
        }
    }

    private void handleRespawnPhase(float dt) {
        if (drowning.water() != null) sinkInWater(dt);
        if (respawnPhase == RespawnPhase.DYING) {
            // Real time: the world is slowed, but the thread beat is a fixed length of it.
            if (game.isGameStarted()) deathTimer += Math.min(FrameTime.seconds(), MAX_REAL_STEP);
            if (!diedUnderBook && deathTimer >= THREAD_DRAW_START && pullFrame == NO_PULL) {
                // The thread appears: the hero turns away from the start, held by the back wrist.
                facingRight = threadFacesRight;
                showPull(PULL_TUG);
            }
            if (deathTimer >= THREAD_TAUT && pullFrame == PULL_TUG) showPull(PULL_LIFT);
            float fadeAt = diedUnderBook ? THREAD_TAUT + FifthDeathPage.HOLD_SECONDS : THREAD_TAUT; // the page is read first
            if (deathTimer >= fadeAt && !deathFadeRequested) {
                // Taut: the pull starts and the death fade covers it; the game rebuilds the room at black.
                deathFadeRequested = true;
                if (!diedUnderBook && game.playSounds()) game.playSound("thread", THREAD_SOUND_VOLUME);
                game.beginDeathFade();
            }
        } else if (respawnPhase == RespawnPhase.ARRIVING) {
            arrivalTimer += dt;
            if (arrivalTimer >= PIT_LANDING_POSE_SECONDS) showPull(NO_PULL);
            if (arrivalTimer >= PIT_ARRIVAL_SECONDS) respawnPhase = RespawnPhase.NONE;
        }
    }

    /**
     * Called on the player built for a fresh room attempt after a fall into a pit, right after the level placed it:
     * he lands with the thread slack while the camera pans back (started by {@link #spawned()}), and takes input
     * again on the first frame after it. Movement can stay held; jumping needs a new press.
     */
    public void arriveAfterReset() {
        resetJumpInput();
        facingRight = true;
        arrivalTimer = 0f;
        respawnPhase = RespawnPhase.ARRIVING;
        setState(State.IDLE);
        showPull(PULL_LAND);
    }

    /**
     * Called on the player built at the black of the death fade (#341, D81): he lands at the start with the thread
     * slack while the fade-in runs, frozen like the rest of the room; {@link #advanceLanding} is the fade's clock.
     * The first update after the fade takes input.
     */
    public void arriveUnderThread() {
        resetJumpInput();
        facingRight = true;
        arrivalTimer = 0f;
        respawnPhase = RespawnPhase.LANDING;
        setState(State.IDLE);
        showPull(PULL_LAND);
    }

    /** The same landing after the child's page (#904): no thread, no pull pose; {@link #advanceLanding} is the clock alike. */
    public void arriveUnderBook() {
        arriveUnderThread();
        showPull(NO_PULL);
    }

    /** The fade-in's real time, for the landing pose and the slack thread while the room waits. */
    public void advanceLanding(float dt) {
        if (respawnPhase != RespawnPhase.LANDING) return;
        arrivalTimer += dt;
        if (arrivalTimer >= LANDING_POSE_SECONDS) showPull(NO_PULL);
    }

    /** Seconds since the level-end salute began (0 on its first frame), or -1 when the hero is not saluting, or is dying mid-salute (D274). */
    public float saluteElapsed() { return isReachedCheckpoint && respawnPhase == RespawnPhase.NONE ? SALUTE_SECONDS - checkpointTimer : -1f; }

    /** What the level held and what the run found of it, counted when the salute began; read only while {@link #saluteElapsed} is not negative. */
    public LevelFinds saluteFinds() { return saluteFinds; }

    /** F5 dev hotkey: reach a checkpoint without walking to one. */
    public void debugTriggerCheckpoint() {
        if (!isReachedCheckpoint && respawnPhase == RespawnPhase.NONE) {
            reachedCheckpoint();
        }
    }

    private void reachedCheckpoint() {
        if (level.hasBossEncounter()) return;
        level.keepPickups();
        saluteFinds = level.finds(); // after keepPickups: the pickups of this walk are secured, so they count (D274)
        isReachedCheckpoint = true;
        game.playFanfare(); // the salute has its own music, no longer the "disappear" voice
        setState(State.DISAPPEARING);
        checkpointTimer = SALUTE_SECONDS;
    }

    /**
     * Advances the swing's clock (0 on the frame it starts), ends the swing, and once the wind-up is over lets the live blade
     * act on what it covers. Nothing in the wind-up is harmed, cut, crumbled or counted as met by the blade (D169).
     */
    private void checkAttackCollisions(float dt) {
        if (!isAttacking) return;

        horizontalMovement = 0;
        velocity.x = 0;

        if (!attackHitboxAdded) {
            attackHitboxAdded = true;
            attackElapsed = 0f;
            swingNumber++;
            bossesHit.clear();
            swordKills.clear();
        } else {
            attackElapsed += dt;
        }
        if (attackElapsed + SWING_TIME_SLACK >= ATTACK_SECONDS) {
            isAttacking = false;
            attackHitboxAdded = false;
            resumeMovementAfterAttack();
            return;
        }
        if (!isBladeLive()) return;
        boundsInto(SWORD_HITBOX, attackHitbox);

        // D106: the live blade cuts every gob it touches first, in a pass of its own, so a hit on an enemy (which ends the loop
        // below) never leaves a gob uncut that frame: the blade wins a tie with a gob every frame.
        for (int i = 0, n = level.objects.size(); i < n; i++)
            if (level.objects.get(i) instanceof Breakable gob && gob.isBreakable() && gob.breakableInto(remainsScratch).overlaps(attackHitbox))
                gob.breakApart(false);
        // D151: what the blade passes through (the mosquito swarm) reacts in a pass of its own, so a target that stops the blade,
        // listed first, never hides it; it is never the swing's kill, whose body the swing must leave (D101).
        for (int i = 0, n = level.objects.size(); i < n; i++)
            if (level.objects.get(i) instanceof Enemy<?> enemy && !enemy.stopsSword() && enemy.hitboxOverlaps(attackHitbox))
                enemy.hitBySword();
        float shield = Float.MAX_VALUE;   // a hit that kills nothing (the hedgehog's clink) stops the blade only for targets farther from the hero
        for (int i = 0, n = level.objects.size(); i < n; i++) {
            var obj = level.objects.get(i);
            // D101: the swing crumbles a monster's body and goes on, so a body never shields a live monster behind it.
            if (obj instanceof Remains body && body.isRemains()) {
                if (!swordKills.contains(obj, true) && body.remainsInto(remainsScratch).overlaps(attackHitbox)) body.crumble();
                continue;
            }
            if (obj instanceof Enemy<?> enemy && enemy.stopsSword()) {
                if (enemy.hitboxOverlaps(attackHitbox) && !(shield < Float.MAX_VALUE && targetDistance(enemy) >= shield)) {
                    if (enemy instanceof Boss boss) { if (bossesHit.add(boss)) boss.collidedWithActor(true); }
                    else {
                        enemy.hitBySword();
                        if (enemy.isDefeated()) swordKills.add(enemy);
                        else { shield = targetDistance(enemy); continue; }
                    }
                    break;
                }
            }
        }
    }

    private void resumeMovementAfterAttack() {
        var keys = KeyBindings.of(game.leftHanded());
        boolean left = keys.moveLeftHeld();
        boolean right = keys.moveRightHeld();
        horizontalMovement = 0;
        if (left) horizontalMovement -= 1;
        if (right) horizontalMovement += 1;
    }

    /** Overlap checks against collectables/enemies/checkpoint/bomb/triggers -- Dart's onCollisionStart/End. */
    private void checkGameplayOverlaps() {
        if (isReachedCheckpoint) return;

        if (level.ground.touchesDeadline(hitboxBoundsInto(bodyScratch))) {
            if (!level.fallsIntoDen(bodyScratch)) die(false); // a den's pit is no death (#995): the game takes him in
            return;
        }

        if (sunk() >= QUICKSAND_DROWN_DEPTH) {
            die(false);
            return;
        }

        BogSurface water = level.blackWater.taking(hitboxBoundsInto(bodyScratch));
        if (water != null && drown(water)) return;

        for (int i = 0, n = level.objects.size(); i < n; i++) {
            var obj = level.objects.get(i);
            if (obj instanceof FireballRefill refill && overlapsEntity(refill)) {
                refill.collideWithPlayer();
            } else if (obj instanceof Collectable c && overlapsEntity(c)) {
                c.collideWithPlayer();
            } else if (obj instanceof Enemy<?> enemy && (!isAttacking || enemy.touchesDuringSwing()) && enemy.hitboxOverlaps(hitboxBoundsInto(bodyScratch))) {
                enemy.collidedWithActor(false);
            } else if (obj instanceof Checkpoint cp && overlapsEntity(cp)) {
                reachedCheckpoint();
            } else if (obj instanceof Bomb bomb && hitboxBoundsInto(bodyScratch).overlaps(bomb.hitboxBounds())) {
                bomb.collideWithPlayer();
            }
        }
        Trigger selected = selectedMechanism();
        collideWithTriggerId = selected == null ? "" : selected.targetId;
    }

    private FireballRefill fullFireballRefill() {
        if (level == null || !canFight()) return null;
        FireballRefill best = null;
        for (int i = 0, n = level.objects.size(); i < n; i++) {
            if (level.objects.get(i) instanceof FireballRefill refill && !refill.isRemoved() && refill.inventoryFull() && overlapsEntity(refill)
                && (best == null || targetDistance(refill) < targetDistance(best))) best = refill;
        }
        return best;
    }

    private boolean overlapsEntity(com.jlogicsoftware.kimeria.entity.Entity other) {
        return CollisionUtils.overlaps(this, other);
    }

    @Override
    public void collidedWithActor(boolean gotHit) {
        die(true);
    }

    // -- The hero's own physics (D166) --

    @Override
    public float gravityAcceleration() {
        return GRAVITY_PER_STEP;
    }

    @Override
    public float jumpForce() {
        return JUMP_SPEED;
    }

    @Override
    public float terminalVelocity() {
        return MAX_FALL_SPEED;
    }

    @Override
    public float restingSpeed() {
        return HERO_RESTING_SPEED;
    }

    // -- CollideBody / GravityBody plumbing --

    @Override
    public Vector2 position() {
        return position;
    }

    @Override
    public Vector2 velocity() {
        return velocity;
    }

    @Override
    public boolean isOnGround() {
        return onGround;
    }

    @Override
    public void setOnGround(boolean value) {
        onGround = value;
        if (value) headBumped = false;
    }

    @Override
    public void bumpedHead() {
        headBumped = true;
    }

    @Override
    public boolean catchesUpToPlatforms() {
        return onGround && !headBumped;
    }

    @Override
    public Hitbox hitbox() {
        return hitbox;
    }

    @Override public void inQuickSand(CollisionBlock pool) { quickSand = pool; }

    /** How deep his feet are in the quicksand (px); 0 out of it. */
    public float sunk() { return quickSand == null ? 0 : Math.max(0, position.y + hitbox.offsetY + hitbox.height - quickSand.getY()); }

    @Override
    public Escalator currentEscalator() {
        return currentEscalator;
    }

    @Override
    public void setCurrentEscalator(Escalator escalator) {
        currentEscalator = escalator;
    }
}
