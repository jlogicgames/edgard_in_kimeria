package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.VisualFx;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.LevelPlan;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.TouchGlyph;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The headless libGDX environment the room-level tests share: a stubbed GL (real PNG decoding, no GPU upload),
 * empty assets, a proxy {@link GameContext} and a scripted keyboard. Call {@link #setUp()} before and
 * {@link #restoreGlobals()} after each test; {@link #roomOf} then builds a real {@link Level}.
 */
public final class HeadlessLevelHarness {
    public static final float STEP = 1f / 60f;
    /** What the proxy {@code GameContext} answers to {@code screenShakeDisabled()}: set it before building a Level. */
    public boolean screenShakeDisabled;
    public final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
    private TouchControls touch;
    /** The Action button of the gamepad and of the touch controls, held by a test (the input-intent layer, GameplayInput, reads both devices' held state). */
    public boolean padAction, touchAction;
    /** The gamepad's Down held by a test: it makes the gamepad the device in use without moving the hero sideways (#979, D282). */
    public boolean padDown;
    /** What {@code GamepadInput.isConnected} answers: a gamepad is the first guess for the key prompts until a key is used (#979). */
    public boolean padConnected;
    /** What {@code GameContext.leftHanded} answers: the right-handed set unless a test turns it on. */
    public boolean leftHanded;
    /** The keyboard tutorial's state, one per harness as one per game (#979, D282). */
    public final com.jlogicsoftware.kimeria.ui.KeyCoach keyCoach = new com.jlogicsoftware.kimeria.ui.KeyCoach();
    private final GamepadInput pad = new GamepadInput() {
        @Override public boolean actionHeld() { return padAction || super.actionHeld(); }
        @Override public boolean isConnected() { return padConnected; }
        @Override public boolean downHeld() { return padDown || super.downHeld(); }
    };
    private final TrapWarnings warnings = new TrapWarnings();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    /** The empty region the stub assets give, which remembers the sheet and the cell it was cut from. */
    public static final class CellRegion extends TextureRegion {
        public final String path;
        public final float sheetX, sheetY, width, height;

        private CellRegion(String path, float sheetX, float sheetY, float width, float height) {
            this.path = path;
            this.sheetX = sheetX;
            this.sheetY = sheetY;
            this.width = width;
            this.height = height;
        }
    }

    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new CellRegion(path, x, y, w, h); }
        @Override public TextureRegion region(String path, com.badlogic.gdx.graphics.Texture.TextureFilter filter) { return new TextureRegion(); }
        @Override public BitmapFont font(int size) { return font; }
    };
    /** Returned by {@code GameContext.rangedGlyph}, the pictogram on the touch Ranged button (#492): the flame unless a test sets another. */
    public TouchGlyph rangedGlyph = TouchGlyph.FIREBALL;
    /** Fills {@code GameContext.coachSignals}, what the touch tutorial reads from the hero (D139); null leaves the signals cleared. */
    public java.util.function.Consumer<com.jlogicsoftware.kimeria.ui.TouchCoach.Signals> coachSignals;
    /** Returned by {@code Assets.font}; null unless a test sets it before building the object that asks for a font. */
    public BitmapFont font;
    /** Returned by {@code GameContext.invulnerable}, the developer cheat (F2): off unless a test turns it on. */
    public boolean invulnerable;
    /** Returned by {@code GameContext.playSounds}; off unless a test turns it on to read {@link #sounds}. */
    public boolean playSounds;
    /** {@code GameContext.isGameStarted} answers true; a test sets this to ask what waits for the start. */
    public boolean notStarted;
    /** Every name passed to {@code GameContext.playSound}, in order. */
    public final java.util.List<String> sounds = new java.util.ArrayList<>();
    /** The same calls with the share of the volume each asked for, 1 when it asked for none: {@code "fireball_fizzle 0.6"}. */
    public final java.util.List<String> loudness = new java.util.ArrayList<>();
    /** How many times {@code GameContext.playFanfare} was called: the exit fanfare, a music track, not a sound name. */
    public int fanfares;
    /** The names looping now: added by {@code GameContext.loopSound}, taken out by {@code stopSound}. */
    public final Set<String> loops = new HashSet<>();
    /** Every call of {@code GameContext.sideTripChanged} (D205), in order: the side room's name going in, the empty string coming out. */
    public final java.util.List<String> sideTrips = new java.util.ArrayList<>();
    /** The last camera position the game was given, by {@code moveCameraTo} or {@code panCameraTo}. */
    public final Vector2 camera = new Vector2();
    /** Returned by {@code GameContext.isCameraPanning}: off unless a test turns it on. */
    public boolean cameraPanning;
    private final GameContext game = (GameContext) Proxy.newProxyInstance(
        GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "moveCameraTo", "panCameraTo" -> { camera.set((Vector2) args[0]); yield null; }
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch;
            case "language" -> Language.ENGLISH;
            case "isGameStarted" -> !notStarted;
            case "isCameraPanning" -> cameraPanning;
            case "keyCoach" -> keyCoach;
            case "leftHanded" -> leftHanded;
            case "actionGlyph" -> TouchGlyph.SWORD;
            case "rangedGlyph" -> rangedGlyph;
            case "coachSignals" -> { if (coachSignals != null) coachSignals.accept((com.jlogicsoftware.kimeria.ui.TouchCoach.Signals) args[0]); yield null; }
            case "screenShakeDisabled" -> screenShakeDisabled;
            case "artifacts" -> artifacts;
            case "playSounds" -> playSounds;
            case "invulnerable" -> invulnerable;
            case "playSound" -> { sounds.add((String) args[0]); loudness.add(args[0] + " " + (args.length > 1 ? args[1] : 1f)); yield null; }
            case "playFanfare" -> { fanfares++; yield null; }
            case "sideTripChanged" -> { sideTrips.add((String) args[0]); yield null; }
            case "loopSound" -> { loops.add((String) args[0]); yield null; }
            case "stopSound" -> { loops.remove((String) args[0]); yield null; }
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });

    private Application previousApp;
    private Graphics previousGraphics;
    private Input previousInput;
    private Files previousFiles;
    private GL20 previousGl, previousGl20;
    private boolean globalsReplaced;

    /** Puts the stubs in place. A second call gives fresh stubs; {@link #restoreGlobals} still puts back what stood before the first. */
    public void setUp() {
        VisualFx.enabled = false; // gameplay tests do not simulate the ambient effects; a test that reads one calls visualEffects(true)
        if (!globalsReplaced) { // else the "previous" globals would be this harness's own stubs, left behind for every later class of the JVM
            previousApp = Gdx.app; previousGraphics = Gdx.graphics; previousInput = Gdx.input; previousFiles = Gdx.files;
            previousGl = Gdx.gl; previousGl20 = Gdx.gl20;
            globalsReplaced = true;
        }
        GdxNativesLoader.load();
        // Rendering builds the shared SoftDot and Shaders.whiteQuad textures: real pixels, stub only the GPU upload.
        Gdx.gl = Gdx.gl20 = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[]{GL20.class},
            (proxy, method, args) -> {
                Class<?> r = method.getReturnType();
                if (r == int.class) return 1;
                if (r == boolean.class) return false;
                if (r == float.class) return 0f;
                if (r == long.class) return 0L;
                return null;
            });
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isKeyPressed" -> held.contains((int) args[0]);
            case "isKeyJustPressed" -> pressed.contains((int) args[0]);
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getDeltaTime")) return STEP;
                Class<?> r = method.getReturnType();
                if (r == boolean.class) return false;
                if (r == int.class) return 0;
                if (r == float.class) return 0f;
                return null;
            });
        Gdx.app = StubApplication.of(Application.ApplicationType.HeadlessDesktop);
        touch = actionTouch(false);
    }

    /** Turns the ambient effects (portal particles, leaves, fireflies, wind glints) on or off for this test; {@link #setUp} turns them off, {@link #restoreGlobals} on. Call it before the level is built: leaves and wind start on room start and reset. */
    public void visualEffects(boolean on) { VisualFx.enabled = on; }

    public void restoreGlobals() {
        VisualFx.enabled = true;
        if (!globalsReplaced) return;
        globalsReplaced = false;
        Gdx.app = previousApp; Gdx.graphics = previousGraphics; Gdx.input = previousInput; Gdx.files = previousFiles;
        Gdx.gl = previousGl; Gdx.gl20 = previousGl20;
    }

    /**
     * Turns the harness's touch controls into a touch device's (D139): available, so the touch tutorial and the touch variants of zone
     * messages treat the player as guided by touch. Call after {@link #setUp()}, before building a level.
     */
    public TouchControls touchDevice() {
        touch = actionTouch(true);
        return touch;
    }

    private TouchControls actionTouch(boolean device) {
        return new TouchControls(assets, game, null, 640, 360, device) {
            @Override public boolean actionHeld() { return touchAction || super.actionHeld(); }
        };
    }

    public Assets assets() { return assets; }
    public GameContext game() { return game; }

    /** A ball as the hero of {@code level} casts it. */
    public com.jlogicsoftware.kimeria.entity.items.Fireball fireball(Level level, float x, float y, boolean right) {
        return new com.jlogicsoftware.kimeria.entity.items.Fireball(assets, game, level.player, level.ground, level.fx, x, y, right);
    }

    /** A stone or a torch as the room makes it. */
    public Carryable carryable(Level level, int id, Carryable.Kind kind, float x, float y) {
        return new Carryable(assets, level.ground, level.player, level::throwHitsLever, id, kind, x, y);
    }

    /**
     * The parsed plans of the levels, one per JVM (#1119): a room test builds its level again and again. A level gets a copy of the maps, which a test may
     * change (`LevelPlanReuseTest`). The plan keeps the stub regions of the harness that parsed it; every harness cuts them the same way.
     */
    private static final Map<String, LevelPlan> PLANS = new ConcurrentHashMap<>();
    private static final AtomicInteger PARSES = new AtomicInteger();

    /** How many levels the harnesses of this JVM have parsed, shared or not; `LevelPlanReuseTest` reads it. */
    public static int parses() { return PARSES.get(); }

    private Level newLevel(String name, java.util.function.Supplier<Rectangle> view, LevelPlan own) {
        return new Level(assets, game, new Player(assets, game, 0, 0), name, view, RangedStock.full(), own != null ? own : plan(name));
    }

    /** Shared only over the files {@link #setUp} installs: a test that lays its own over them parses them every time. */
    private LevelPlan plan(String name) {
        if (Gdx.files.getClass() != FixtureFiles.class) return parse(name);
        return PLANS.computeIfAbsent(name, this::parse).copy();
    }

    private LevelPlan parse(String name) {
        PARSES.incrementAndGet();
        return LevelPlan.load(assets, name);
    }

    public Level roomOf(String name, int index) { return roomOf(name, index, () -> emptyView); }
    /** The view the plain {@code roomOf} gives the level: empty, one shared instance (a supplier that made a rect per call would itself allocate per frame under the fairy guide, D87). */
    private final Rectangle emptyView = new Rectangle();

    /**
     * The level {@code map} entered at the room named {@code room} (its `Room` marker's name), walking the `Rooms` list in play
     * order, so a room inserted before it does not move it (#484). Fails when the map has no such room.
     */
    public Level room(String map, String room) { return given != null ? given : room(map, room, () -> emptyView); }

    /** Set by the difficulty measure (#1013): the level {@link #room(String, String)} answers with instead of a new one, for a script that asks for its own room; else null. */
    public Level given;

    /** As {@link #room(String, String)} with the camera's visible world rect the level reads. */
    public Level room(String map, String room, java.util.function.Supplier<Rectangle> view) { return roomOver(null, map, room, view); }

    /** As {@link #room(String, String, java.util.function.Supplier)} over {@code plan} (null: the harness's own parse of the level, shared by the JVM). */
    public Level roomOver(LevelPlan plan, String map, String room, java.util.function.Supplier<Rectangle> view) {
        artifacts.beginLevel(); // as KimeriaGame.loadLevel: a pickup an earlier level left pending is not carried into this one
        Level level = newLevel(map, view, plan);
        while (!room.equals(level.currentRoomName())) {
            if (!level.hasNextRoom()) throw new AssertionError(map + " has no room named " + room);
            level.enterNextRoom(new Player(assets, game, 0, 0));
        }
        level.roomRipple().clear(); // the harness walks past the game's room change: the entrance ripple (#553) is not part of the room under test
        return level;
    }

    /** As {@link #roomOf(String, int)} with the camera's visible world rect the level (and the fairy guide, D87) reads. */
    public Level roomOf(String name, int index, java.util.function.Supplier<Rectangle> view) {
        artifacts.beginLevel(); // as KimeriaGame.loadLevel: a pickup an earlier level left pending is not carried into this one
        Level level = newLevel(name, view, null);
        for (int i = 0; i < index; i++) level.enterNextRoom(new Player(assets, game, 0, 0));
        level.roomRipple().clear(); // as in room(): the entrance ripple (#553) is not part of the room under test
        return level;
    }
}
