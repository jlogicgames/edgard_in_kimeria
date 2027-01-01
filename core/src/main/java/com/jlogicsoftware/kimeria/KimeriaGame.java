package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.jlogicsoftware.kimeria.effects.FlightFx;
import com.jlogicsoftware.kimeria.effects.FogNoise;
import com.jlogicsoftware.kimeria.effects.RippleEffect;
import com.jlogicsoftware.kimeria.effects.RoomRippleFx;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.ShockwaveEffect;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.effects.VideoFilter;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.DevKey;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.input.IntroInput;
import com.jlogicsoftware.kimeria.input.SystemBack;
import com.jlogicsoftware.kimeria.tiled.TiledColour;
import com.jlogicsoftware.kimeria.ui.BookCover;
import com.jlogicsoftware.kimeria.ui.BookNav;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.DevKeyList;
import com.jlogicsoftware.kimeria.ui.FifthDeathPage;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.FpsLabel;
import com.jlogicsoftware.kimeria.ui.RoomLabel;
import com.jlogicsoftware.kimeria.ui.IntroBook;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Localization;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.ui.Hud;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TaleReader;
import com.jlogicsoftware.kimeria.ui.WorldMap;
import com.jlogicsoftware.kimeria.ui.WorldMapWalk;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.ui.KeyCoach;
import com.jlogicsoftware.kimeria.ui.TouchCoach;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.TouchGlyph;
import com.jlogicsoftware.kimeria.ui.TouchLayout;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.MenuBackdrop;
import com.jlogicsoftware.kimeria.ui.MenuItem;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PauseBook;
import com.jlogicsoftware.kimeria.ui.ValueLabel;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.LevelFacts;
import com.jlogicsoftware.kimeria.world.RoomFade;
import com.jlogicsoftware.kimeria.world.RoomLayout;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The whole game in one place, playing the role Dart split across
 * {@code EdgardInKimeria} (the {@code FlameGame}) plus its overlay widgets,
 * and the role Rust split across {@code ui.rs}/{@code audio.rs}/{@code dev.rs}.
 * The world renders through a Y-DOWN camera on purpose: every position in
 * the original Flame/Bevy sources, and every coordinate in the raw .tmx
 * level files, is authored with (0,0) at the top-left and Y growing
 * downward. Matching that convention here means the ported physics,
 * collision and spawn code can be translated near line-for-line instead of
 * flipping signs throughout.
 */
public class KimeriaGame extends ApplicationAdapter implements GameContext {
    private enum UiState {WEB_START, MAIN_MENU, CONFIRM_NEW_GAME, INTRO, ENDING, ABOUT, OPTIONS, VIDEO, AUDIO, CONTROLS, ASSIST, LOADING, PLAYING, HEALER, PAUSED, TALE, MAP}

    private static final float LOGICAL_W = 640f, LOGICAL_H = 360f;
    /** The main menu's arms: three times their size, centred under the title. */
    private static final float MENU_ARMS_X = BookPage.LEFT + BookPage.WIDTH / 2f, MENU_ARMS_TOP = 130f;
    private static final int MENU_ARMS_SCALE = 3;
    /**
     * Sprites the batch holds before it flushes: the most libGDX allows (4 vertices each, vertex indices are shorts, so at most 32767 / 4 = 8191).
     * The parallax layers draw about 4 200 tile regions a frame (#236), which a 1000-sprite batch flushed five times.
     */
    private static final int BATCH_SPRITES = 8191;
    private static final int RGB_BLUE = 2;
    private static final float[] BLACK_CLEAR = {0f, 0f, 0f};
    private static final float[] BACKDROP_CLEAR = {0.16f, 0.16f, 0.19f};
    /** Behind the world while no level is loaded (D92); a loaded level's own {@code background} replaces it. */
    private static final float[] WORLD_CLEAR = new float[3];
    static { TiledColour.parse(Level.DEFAULT_BACKGROUND, WORLD_CLEAR); }
    /** Black tint drawn over the menu backdrop of the Loading screen. */
    private static final float MENU_TINT_ALPHA = 0.2f;
    private static final List<String> LEVEL_NAMES = List.of("forest-0", "forest-1", "forest-2", "forest-3", "forest-4");
    /** Play order of the shipped levels; read by {@code RoomCardsTest} (D72). */
    public static List<String> levelNames() { return LEVEL_NAMES; }
    private static final float MUSIC_FADE_IN = 2f, MUSIC_FADE_OUT = 1f;

    private Assets assets;
    private SpriteBatch batch;
    private ShapeRenderer shapeRenderer;
    private OrthographicCamera camera;
    private Viewport viewport;
    private final Vector2 cameraTarget = new Vector2();
    private final Rectangle reusableVisibleRect = new Rectangle();
    private final Rectangle reusableShakeView = new Rectangle();

    private OrthographicCamera screenCamera;
    private Viewport uiViewport;

    private Player player;
    private Level level;
    private final boolean platformTouch;
    private final DisplayControl pageFullscreen;
    /**
     * Whether a build we hand out (web, Android, desktop installers) carries the debug keys and the FPS counter. Off for the
     * public release (D316, ends D222's testers' build); a developer run has the tools either way.
     */
    public static final boolean TESTER_TOOLS = false;
    private final boolean debugMode;
    private final boolean prefersReducedMotion;
    private boolean screenShake = Settings.DEFAULT_SCREEN_SHAKE;
    private boolean instantText = Settings.DEFAULT_INSTANT_TEXT;

    public KimeriaGame() { this(false); }

    public KimeriaGame(boolean platformTouch) { this(platformTouch, false); }

    public KimeriaGame(boolean platformTouch, boolean debugMode) { this(platformTouch, debugMode, null); }

    /** @param pageFullscreen the host's screen: the browser's page fullscreen (Android Chrome, not iPhone Safari) or the Android app's density and cutout; null on the desktop */
    public KimeriaGame(boolean platformTouch, boolean debugMode, DisplayControl pageFullscreen) {
        this(platformTouch, debugMode, pageFullscreen, false);
    }

    /** @param prefersReducedMotion the browser's {@code prefers-reduced-motion: reduce} on the web; false elsewhere. It only sets the Screen shake default while the player has not chosen. */
    public KimeriaGame(boolean platformTouch, boolean debugMode, DisplayControl pageFullscreen, boolean prefersReducedMotion) {
        this.prefersReducedMotion = prefersReducedMotion;
        this.pageFullscreen = pageFullscreen;
        this.platformTouch = platformTouch;
        this.debugMode = debugMode;
    }

    private Hud hud;
    /** Pickup flights to the HUD slots (D132, #557): screen space, cosmetic; cleared with every rollback, room change and level load. */
    private static final long FLIGHT_SEED = 0xF11641FL;
    private final FlightFx flights = new FlightFx(FLIGHT_SEED);
    private final EnumMap<ItemType, TextureRegion> flightSprites = new EnumMap<>(ItemType.class);
    private final Vector2 flightSlot = new Vector2();
    private static final float POP_SECONDS = .12f, POP_RISE = 6, POP_FROM = 16, ITEM_ART = 16, PICKUP_FLIGHT_SLOTS = 2,  POP_TO = 20, PICKUP_FLIGHT_SECONDS = .40f, PICKUP_ARC = 24,
        PICKUP_END_SIZE = 10, PICKUP_FADE = .65f, PICKUP_TRAIL_R = 1f, PICKUP_TRAIL_G = .957f, PICKUP_TRAIL_B = .667f;
    private TouchControls touchControls;
    private final TouchLayout touchLayout = new TouchLayout(LOGICAL_W, LOGICAL_H);
    private Overlay overlay;
    private MenuBackdrop menuBackdrop;
    private final GamepadInput gamepad = new GamepadInput();
    private final SystemBack systemBack = new SystemBack();
    /** The host's cutout insets the screen is laid out for, in backbuffer pixels (D178). */
    private int insetLeft, insetTop, insetRight, insetBottom;
    /** The control rectangles of this frame, those the host was last given, and how many that were (D178). */
    private final int[] touchAreas = new int[TouchControls.EDGE_AREAS * DisplayControl.RECT_VALUES],
        givenTouchAreas = new int[TouchControls.EDGE_AREAS * DisplayControl.RECT_VALUES];
    private int givenTouchAreaCount;

    /** Everything needed to begin a run; Continue fills this from saved progress. */
    private record StartData(int levelIndex, int coins, boolean newRun) {
        static StartData newGame() {
            return new StartData(0, 0, true);
        }
    }

    /** The tutorial level whose start and end carry the healer's tales (D41). */
    private static final String TUTORIAL_LEVEL = SavedProgress.TUTORIAL_LEVEL;
    /**
     * One-shot tutorial dialogues (D41). Run state only, never saved.
     * The fairy piece (#773) is pending for a New Game run and for a Continue in the tutorial's first room (D226), which tells it again; each is consumed the moment it opens, so
     * death, Restart Level and retries never repeat it.
     */
    private boolean tutorialIntroPending, tutorialOutroShown;
    /**
     * The healer's first-death line (#341, D81): once per New Game run. Unlike the tales it is saved the moment it
     * opens ({@link SavedProgress#setFirstDeathTold}), because a death can come after Continue; New Game clears it and
     * a save without the key counts as told. Never on a later death, Restart Level or a collection return.
     */
    private boolean firstDeathTold = true;
    /** The deaths in each location of the level, by {@link Level#currentRoomIndex} and capped at {@link FifthDeathPage#DEATH} once its page was shown (#904, D217, D276). Not saved: a Continue starts the room's count again. */
    private int[] roomDeaths = new int[0];
    /** The child's page over the fifth death (#904, D217). */
    private final FifthDeathPage deathPage = new FifthDeathPage();
    /**
     * The healer's witch and fire pieces (#773), told on entering a room of forest-1 whose {@code Room} object names them
     * ({@code tale}): once per New Game run. Saved the moment each opens like the first-death line
     * ({@link SavedProgress#setWitchTaleTold}), because Continue lands in forest-1; New Game clears them and a save without
     * the keys counts as told. Never on a death rebuild, a collection return, Restart Level or a re-entry once told.
     */
    private boolean witchTaleTold = true, fireTaleTold = true, denTaleTold = true, tabletTaleTold = true;
    /**
     * The book's chapter spreads of {@link ChapterSeam} (#776, D192, D293), by its ordinal: once per New Game run, saved the moment one
     * opens ({@link SavedProgress#setChapterTold}) so Continue never repeats it. They open on entering their room (D318);
     * {@link #chapterBook} is true while the book on screen is such a spread and the room waits behind it.
     */
    private final boolean[] chapterTold = new boolean[ChapterSeam.ALL.length];
    private boolean chapterBook;

    private SavedProgress savedProgress;
    private UiState uiState;
    private int currentLevelIndex = 0;
    private int coinsCollected = 0;
    /** Menu callbacks held in fields: a method reference or capturing lambda built in {@code renderOverlay} would allocate every frame. */
    private final Runnable hoverSound = this::playHoverSound, clickSound = () -> playSound("button_click");
    private static final Runnable NO_ACTION = () -> { };
    private final FpsLabel fpsLabel = new FpsLabel();
    private final RoomLabel roomLabel = new RoomLabel();
    /** In a pause the key list ends this far above the room label, which keeps its place at the foot of the screen (#902, #1252). */
    private static final float HINT_LABEL_GAP = 4;
    private final Vector2 mouse = new Vector2();
    /** The Loading title sits this far above the screen's middle. */
    private static final float LOADING_TITLE_LIFT = 15f;
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private final RangedStock rangedStock = new RangedStock();
    /** Coin count when the level began; Restart Level goes back to it. */
    private int levelStartCoins = 0;
    /** What the run remembers of the levels it has left (#959): their coins taken, the healer met; see {@link RoomSave#earlier()}. */
    private final Set<String> memory = new HashSet<>();
    /** The level whose healer has been met and the price he asked, for the silver thread's pull (#959); null before the first meeting. */
    private String metHealerLevel;
    private int metHealerPrice;
    /** The silver thread is to be looked at once the hero stands in a room; the pull in flight; and the healer to open on arrival. */
    private boolean threadPending, threadPull, healerOnArrival;
    private int roomStartCoins = 0;
    private final RoomFade roomFade = new RoomFade();
    /** The death fade under the silver thread's pull (#341, D81): the room is rebuilt at its black midpoint. */
    private final RoomFade deathFade = new RoomFade();
    private final Runnable rebuildUnderBlack = () -> rebuildRoom(true);
    private boolean gameStarted = false;
    private boolean pendingFullscreenToggle = false;
    /** The player has left (D164): between {@link #pause} and {@link #resume}, while a level never runs. */
    private boolean away;
    /** The first frame after the player came back (D164): whatever brought them back acts on nothing. */
    private boolean justReturned;

    private float timeScale = 1f;
    /** The longest step one frame of play advances: the hero's own limit ({@code Player.update}), for the whole world (D160). */
    private static final float MAX_PLAY_STEP = .05f;
    /** Set by a fall into a pit; the room is rebuilt at the start of the next frame (see {@link #rebuildRoom}). */
    private boolean roomResetPending = false;
    private final Vector2 panFrom = new Vector2(), panTo = new Vector2();
    private float panDuration = 0f, panElapsed = 0f;
    private boolean cameraPanning = false;
    /**
     * The Options, Audio levels (#494, #969) in percent, loaded in {@link #create} and applied at once; {@code playSounds} and
     * {@code playMusic} are true while the level is above 0 (0 is off), and {@code soundVolume} and {@code musicGain} are the levels as 0..1.
     */
    private int soundPercent = Settings.DEFAULT_VOLUME, musicPercent = Settings.DEFAULT_VOLUME;
    private boolean playSounds = true, playMusic = true;
    /** The Audio rows' values for 10 to 100 %, written once so the menu can ask for them every frame without building text. */
    private static final String[] PERCENT_TEXT = new String[Settings.DEFAULT_VOLUME / Settings.VOLUME_STEP + 1];
    static {
        for (int step = 1; step < PERCENT_TEXT.length; step++) PERCENT_TEXT[step] = step * Settings.VOLUME_STEP + "%";
    }
    /** Name of the near-silent loop that keeps the audio output awake (#316); see {@link #updateAudioKeepAlive}. */
    static final String KEEPALIVE_SOUND = "keepalive";
    private static final String KEEPALIVE_PATH = "audio/keepalive.wav";
    /** Volume of the keep-alive loop. The file itself is at -65 dBFS RMS; this is not scaled by the player's volume. */
    static final float KEEPALIVE_VOLUME = 1f;
    /** Desktop-only switch (set by the LWJGL3 launcher): a sleeping output device swallows the start of a sound. */
    private boolean audioKeepAlive = false;
    private final Set<String> firstPlayLogged = new HashSet<>();
    private float soundVolume = 1f, musicGain = 1f;
    private boolean debugDraw = false;
    private boolean invulnerable = false;
    /** The list of the debug keys, shown while {@code ~} has it on (#1291). */
    private final DevKeyList devKeyList = new DevKeyList(LOGICAL_W);
    private boolean devKeysShown;
    /** The shockwave of the F3 debug key. */
    private static final float DEV_WAVE_SECONDS = 0.6f, DEV_WAVE_RADIUS = 64f, DEV_WAVE_THICKNESS = 8f;
    private Settings settings;
    private Language language = Settings.DEFAULT_LANGUAGE;
    private final TrapWarnings trapWarnings = new TrapWarnings();
    private boolean leftHanded = Settings.DEFAULT_LEFT_HANDED;

    private float levelLoadDelay = -1f;

    private HealerDialogue healer;
    private HealerDialogueView healerView;
    private final IntroInput dialogueInput = new IntroInput();
    private boolean pausedHealer;
    private IntroScreen intro;
    /** The map of the book and its clock while {@link UiState#MAP} shows (D318); null otherwise. */
    private WorldMap worldMap;
    private WorldMapWalk mapWalk;
    /**
     * The tale so far (#775, D191): the spreads of {@link TaleSpreads} this run has been told, a bitmask. The opening adds its spreads
     * as their leaves appear ({@link #updateStory}) and a chapter when its room is entered, or at {@link #completeLevel} if never entered; the level save
     * writes it, Continue loads what the save knew plus the chapters its flags say were told ({@link #chapterBits}), New Game and the
     * ending clear it. {@link #tale} is the pause menu's reader while {@link UiState#TALE} shows.
     */
    private int taleMask;
    /**
     * The lore pages (#777, D199) whose spread the run has opened in the reader, a bitmask (bit {@code n - 1} is page {@code n}); the pages
     * held are {@link ArtifactInventory#pagesMask}, so a page held and not read here carries the "new" mark on the pause menu's row. Run
     * state, saved with the level ({@link SavedProgress#pagesRead}), cleared by New Game and the ending.
     */
    private int pagesRead;
    private TaleReader tale;
    /**
     * The spread of the reader the player last had open in this run (D200), where it opens again when no unread page waits; session memory
     * only, never saved: New Game and a released game (Exit to Menu, the ending) put it back on the first spread.
     */
    private int taleSpread;
    /** The Kimeria arms whose sun lights up on the ending page (#416, D95) and that mark the selected menu button (#415); cut once at load. */
    private KimeriaArms arms;
    private final IntroInput introInput = new IntroInput();
    /** The names of keys as they are printed on them, the same in every language. */
    private static final String ESCAPE_KEY = "Esc", PAD_START_KEY = "Start", PAD_BACK_KEY = "B";
    private static final float EXIT_KEY_WIDTH = 60f;
    /** Where {@link #taleKeys} keeps the pad's name, the darker ones for a torn leaf and the pale ones for the binding under the last one (#1288). */
    private static final int PAD_KEY = 1, TORN_KEYS = 2, BOARD_KEYS = 4;
    private BitmapFontCache[] taleKeys;
    private Music introMusic;
    private boolean introMusicPlaying;

    /** The exit fanfare (3 s, once per checkpoint): a one-shot cue played as a streamed track, read through the Sound switch (D189, #793). */
    private Music fanfareMusic;
    private Music menuMusic;
    private float musicVolume = 0f;
    private float musicVolumeTarget = 0f;
    // Our own record of whether play() has been issued. Music.isPlaying() can stay false on the web
    // backend until the AudioContext is unlocked, so polling it would queue a new copy every frame.
    private boolean menuMusicPlaying = false;

    private ControlsView controlsView;
    /** The open book of the menus and the closed one of the web start screen (#903, D217). */
    private BookPage bookPage;
    private BookCover bookCover;
    /** Whether this frame's book is already in the scene pass of a video mode (#905), so the UI pass writes on it without drawing it. */
    private boolean bookInScene;
    /** The page the turning leaf opened; a leaf stops flying as soon as another screen shows. */
    private UiState turnedTo;
    /** The page it carries away. */
    private UiState turnedFrom;
    /** Where the rows of one page stand ({@link #placeRows}). */
    private static final class PageRows {
        int firstRows;
        float firstX, firstTop, columnX, top, rowH;
    }
    private final PageRows pageRows = new PageRows();
    private static final UiState[] SCREENS = UiState.values();
    private final Overlay.SpreadArt menuPage = (batch, overlay, screen, shade) -> drawMenuPage(batch, screen);
    private Menu webStartMenu, mainMenu, aboutMenu, optionsMenu, videoMenu, audioMenu, controlsMenu, assistMenu, pauseMenu, confirmNewGameMenu;

    /** Offscreen copy of the world, filled only while the game is paused, a coin's ripple is live or a video mode is on. */
    private FrameBuffer sceneBuffer;
    /** The page of a pause under a video mode (D214): the drawing is made from {@link #sceneBuffer}, so the filter needs a second one. */
    private FrameBuffer pageBuffer;
    /** The pause as a page of the book (D326): the clock of its way in and back, and where the drawing lies. */
    private PauseBook pauseBook = new PauseBook();

    @Override
    public void create() {
        catchDevKeys();
        Localization.current();
        assets = new Assets();
        assets.preloadSounds();
        batch = new SpriteBatch(BATCH_SPRITES);
        shapeRenderer = new ShapeRenderer();
        camera = new OrthographicCamera();
        camera.setToOrtho(true, LOGICAL_W, LOGICAL_H);
        viewport = new PlayfieldViewport(LOGICAL_W, LOGICAL_H, camera);

        screenCamera = new OrthographicCamera();
        screenCamera.setToOrtho(true, LOGICAL_W, LOGICAL_H);
        screenCamera.update();
        uiViewport = new PlayfieldViewport(LOGICAL_W, LOGICAL_H, screenCamera);

        hud = new Hud(assets, this, LOGICAL_W, LOGICAL_H);
        touchControls = new TouchControls(assets, this, uiViewport, LOGICAL_W, LOGICAL_H, platformTouch);
        touchControls.setLayout(touchLayout);
        arms = new KimeriaArms(assets);
        overlay = new Overlay(assets, LOGICAL_W, LOGICAL_H, arms);
        overlay.setViewport(uiViewport);
        controlsView = new ControlsView(assets, overlay);
        bookPage = new BookPage(assets);
        deathPage.load(assets);
        if (isWeb()) bookCover = BookCover.orNull(assets);
        healerView = new HealerDialogueView(assets);
        menuBackdrop = new MenuBackdrop();

        menuMusic = Gdx.audio.newMusic(Gdx.files.internal("audio/main_menu.mp3"));
        menuMusic.setLooping(true);
        menuMusic.setVolume(0f);
        // Preload before New Game so the first intro frame never loads text, fonts or audio.
        introMusic = Gdx.audio.newMusic(Gdx.files.internal("audio/intro.wav"));
        introMusic.setLooping(true);
        introMusic.setVolume(0f);
        fanfareMusic = Gdx.audio.newMusic(Gdx.files.internal("audio/exit_fanfare.wav"));
        fanfareMusic.setLooping(false);
        fanfareMusic.setVolume(0f);
        forgetLostGraphics();
        Shaders.whiteQuad();

        settings = Settings.load(() -> Gdx.app.getPreferences(Settings.PREFS_NAME));
        language = settings.get(Settings.LANGUAGE);
        leftHanded = settings.get(Settings.LEFT_HANDED);
        trapWarnings.load(settings);
        screenShake = settings.get(Settings.SCREEN_SHAKE, !prefersReducedMotion);
        instantText = settings.get(Settings.INSTANT_TEXT);
        loadAudioSwitches();
        loadVideoModes();
        savedProgress = new SavedProgress(settings.preferences(), LEVEL_NAMES.size());
        buildMenus();
        // Browsers block audio until the page gets a user gesture, so the web build opens on a
        // one-button screen whose click/keypress unlocks it; other platforms go straight to the menu.
        uiState = isWeb() ? UiState.WEB_START : UiState.MAIN_MENU;
        // resize() may have run before the touch controls existed, so lay out once more now that they do.
        applyLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        // No player or level yet: they are built by startGame() once the player picks what to play.
    }

    /**
     * An Android activity can be built again in the same process: what an earlier one cached is lost with its graphics
     * context (D178). The desktop and the web create the game once, so their cached objects are live and stay.
     */
    static void forgetLostGraphics() {
        if (Gdx.app.getType() != Application.ApplicationType.Android) return;
        Shaders.forget();
        SoftDot.forget();
        FogNoise.forget();
    }

    private boolean isWeb() {
        return Gdx.app.getType() == Application.ApplicationType.WebGL;
    }

    private void buildMenus() {
        // No back action: there is nothing behind this screen to return to.
        webStartMenu = new Menu(null, null, List.of(
            new MenuItem(() -> Msg.PLAY.t(language), this::backToMainMenu)
        ), null);

        // Esc/B on the root menu has nowhere to go back to; park the selection on Exit
        // (a second Enter confirms) rather than quitting on a stray keypress. A browser tab
        // can't be closed by the page, so the web build has no Exit at all.
        List<MenuItem> mainItems = new ArrayList<>(List.of(
            new MenuItem(() -> Msg.CONTINUE.t(language), this::continueGame, savedProgress::exists),
            new MenuItem(() -> Msg.NEW_GAME.t(language), this::requestNewGame),
            new MenuItem(() -> Msg.ABOUT.t(language), () -> openPage(UiState.ABOUT)),
            new MenuItem(() -> Msg.OPTIONS.t(language), () -> openPage(UiState.OPTIONS))
        ));
        if (!isWeb()) {
            mainItems.add(new MenuItem(() -> Msg.EXIT.t(language), () -> Gdx.app.exit()));
        }
        mainMenu = new Menu(null, null, mainItems, () -> {
            if (!isWeb()) mainMenu.selected = mainMenu.items.size() - 1;
        });

        // Cancel stands first (D217): the second press of a double click or tap on "New Game" lands on it, never on Confirm.
        confirmNewGameMenu = new Menu(() -> Msg.NEW_GAME.t(language),
            () -> Msg.NEW_GAME_CONFIRMATION.t(language), List.of(
                new MenuItem(() -> Msg.CANCEL.t(language), this::turnBackToMainMenu),
                new MenuItem(() -> Msg.CONFIRM.t(language), this::newGame)
            ), this::turnBackToMainMenu);

        aboutMenu = new Menu(() -> Msg.ABOUT.t(language), null, List.of(
            new MenuItem(() -> Msg.BACK.t(language), this::turnBackToMainMenu)
        ), this::turnBackToMainMenu);

        List<MenuItem> optionItems = new ArrayList<>();
        optionItems.add(new MenuItem(new ValueLabel(() -> Msg.LANGUAGE_LABEL.t(language), () -> language.nativeName()), this::toggleLanguage));
        optionItems.add(new MenuItem(() -> Msg.VIDEO.t(language), () -> {
            loadVideoModes(); // the screen opens on the saved choice: what a debug key left behind is dropped
            videoMenu.selected = 0;
            openPage(UiState.VIDEO);
        }));
        optionItems.add(new MenuItem(() -> Msg.AUDIO.t(language), () -> {
            audioMenu.selected = 0;
            openPage(UiState.AUDIO);
        }));
        optionItems.add(new MenuItem(() -> Msg.CONTROLS.t(language), () -> {
            controlsMenu.selected = 0;
            openPage(UiState.CONTROLS);
        }));
        optionItems.add(new MenuItem(() -> Msg.ASSIST.t(language), () -> openPage(UiState.ASSIST)));
        optionItems.add(new MenuItem(() -> Msg.BACK.t(language), this::turnBackToMainMenu));
        optionsMenu = new Menu(() -> Msg.OPTIONS.t(language), null, optionItems, this::turnBackToMainMenu);

        // Display and the video modes (#905) have their own screen: Options holds no eighth row.
        List<MenuItem> videoItems = new ArrayList<>();
        // Only the desktop window can be switched; the web canvas and mobile screens
        // don't offer a windowed mode to opt into.
        if (Gdx.app.getType() == Application.ApplicationType.Desktop) {
            videoItems.add(new MenuItem(
                new ValueLabel(() -> Msg.DISPLAY_LABEL.t(language),
                    () -> (Gdx.graphics.isFullscreen() ? Msg.FULLSCREEN : Msg.WINDOWED).t(language)),
                this::toggleFullscreen));
        }
        if (pageFullscreen != null && pageFullscreen.available()) {
            // Runs inside the click that selects the item: browsers only allow fullscreen from a user gesture.
            videoItems.add(new MenuItem(
                new ValueLabel(() -> Msg.DISPLAY_LABEL.t(language),
                    () -> (pageFullscreen.active() ? Msg.FULLSCREEN : Msg.WINDOWED).t(language)),
                pageFullscreen::toggle));
        }
        videoItems.add(new MenuItem(
            new ValueLabel(() -> Msg.VIDEO_COLOURS.t(language), () -> VideoFilter.palette().label().t(language)),
            this::toggleVideoPalette));
        videoItems.add(new MenuItem(
            new ValueLabel(() -> Msg.VIDEO_CRT.t(language), () -> (VideoFilter.crt() ? Msg.ON : Msg.OFF).t(language)),
            this::toggleVideoCrt));
        videoItems.add(new MenuItem(
            new ValueLabel(() -> Msg.VIDEO_TEXT_FILTER.t(language), () -> VideoFilter.text().label().t(language)),
            this::toggleVideoText));
        videoItems.add(new MenuItem(() -> Msg.BACK.t(language), this::backToOptions));
        videoMenu = new Menu(() -> Msg.VIDEO.t(language), null, videoItems, this::backToOptions);

        // The Sound and Music levels (D141, D274) have their own screen too (D216); a press steps the level up by 10 %, 100 % to Off.
        audioMenu = new Menu(() -> Msg.AUDIO.t(language), null, List.of(
            new MenuItem(
                new ValueLabel(() -> Msg.SOUND_LABEL.t(language), () -> volumeText(soundPercent)),
                this::stepSound),
            new MenuItem(
                new ValueLabel(() -> Msg.MUSIC_LABEL.t(language), () -> volumeText(musicPercent)),
                this::stepMusic),
            new MenuItem(() -> Msg.BACK.t(language), this::backToOptions)
        ), this::backToOptions);

        // D135: Left-handed lives on the Controls screen, which shows both hands so the switch explains itself.
        controlsMenu = new Menu(() -> Msg.CONTROLS.t(language), null, List.of(
            new MenuItem(
                new ValueLabel(() -> Msg.LEFT_HANDED_LABEL.t(language), () -> (leftHanded ? Msg.ON : Msg.OFF).t(language)),
                this::toggleLeftHanded),
            new MenuItem(() -> Msg.BACK.t(language), this::backToOptions)
        ), this::backToOptions);

        assistMenu = new Menu(() -> Msg.ASSIST.t(language), null, List.of(
            new MenuItem(
                new ValueLabel(() -> Msg.LONGER_TRAP_WARNINGS.t(language), () -> (trapWarnings.longer() ? Msg.ON : Msg.OFF).t(language)),
                () -> trapWarnings.toggle(settings)),
            new MenuItem(
                new ValueLabel(() -> Msg.SCREEN_SHAKE.t(language), () -> (screenShake ? Msg.ON : Msg.OFF).t(language)),
                () -> { screenShake = !screenShake; settings.set(Settings.SCREEN_SHAKE, screenShake); }),
            new MenuItem(
                new ValueLabel(() -> Msg.INSTANT_TEXT.t(language), () -> (instantText ? Msg.ON : Msg.OFF).t(language)),
                () -> { instantText = !instantText; settings.set(Settings.INSTANT_TEXT, instantText); }),
            new MenuItem(() -> Msg.BACK.t(language), this::backToOptions)
        ), this::backToOptions);

        pauseMenu = new Menu(null, null, List.of(
            new MenuItem(() -> Msg.RESUME.t(language), this::resumeGame),
            new MenuItem(() -> Msg.RESTART_LEVEL.t(language), this::restartLevel),
            new MenuItem(() -> Msg.TALE_SO_FAR.t(language), this::openTale, () -> true, this::unreadPage), // always there: the whole book is in it (D200)
            new MenuItem(() -> Msg.EXIT_TO_MENU.t(language), this::exitToMainMenu)
        ), this::resumeGame);
    }

    /** Opens a page of the book from another one: a leaf turns over it, unless Instant text asks for no movement (#903). */
    private void openPage(UiState page) {
        turnTo(page, false);
    }

    private void backToOptions() {
        turnTo(UiState.OPTIONS, true);
    }

    /** Cancel, Back or Esc one step in: the main menu, with a leaf turned back. The other ways to the main menu turn nothing. */
    private void turnBackToMainMenu() {
        UiState from = uiState;
        backToMainMenu();
        turn(from, UiState.MAIN_MENU, true);
    }

    private void turnTo(UiState page, boolean back) {
        turn(uiState, page, back);
    }

    private void turn(UiState from, UiState page, boolean back) {
        turnedFrom = from;
        uiState = page;
        turnedTo = page;
        if (bookPage == null) return;
        if (instantText) bookPage.stopTurn();
        else if (back) bookPage.startTurnBack();
        else bookPage.startTurn();
    }

    /**
     * Asks for the window mode to be switched. The switch itself is deferred to the start of the
     * next {@link #render()}: the menu fires from inside a render pass, and on LWJGL3 changing the
     * window mode refreshes the window by re-entering {@code render()} while the batch is open.
     */
    private void toggleFullscreen() {
        pendingFullscreenToggle = true;
    }

    /** Switches between fullscreen and the windowed size, and remembers the choice for the next launch. */
    private void applyFullscreenToggle() {
        boolean fullscreen = !Gdx.graphics.isFullscreen();
        if (fullscreen) {
            Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        } else {
            Gdx.graphics.setWindowedMode(Settings.WINDOWED_WIDTH, Settings.WINDOWED_HEIGHT);
        }
        settings.set(Settings.FULLSCREEN, Gdx.graphics.isFullscreen());
    }

    private void toggleLanguage() {
        language = language.next();
        settings.set(Settings.LANGUAGE, language);
    }

    /** The saved Sound and Music levels (#494, #969), applied before anything plays. */
    private void loadAudioSwitches() {
        applySoundPercent(settings.get(Settings.SOUND_VOLUME));
        applyMusicPercent(settings.get(Settings.MUSIC_VOLUME));
    }

    /** A level as an Audio row shows it: "Off" at 0, else the percent (no new string: the number needs no translation). */
    private String volumeText(int percent) {
        return percent == 0 ? Msg.OFF.t(language) : PERCENT_TEXT[percent / Settings.VOLUME_STEP];
    }

    /** The level a press leads to: 10 % more, and past 100 % the channel goes off. */
    private static int nextPercent(int percent) {
        return percent >= Settings.DEFAULT_VOLUME ? 0 : percent + Settings.VOLUME_STEP;
    }

    /** Steps the sound effects' level and remembers it (#494, #969), then plays a click so the new level is heard. */
    private void stepSound() {
        applySoundPercent(nextPercent(soundPercent));
        settings.set(Settings.SOUND_VOLUME, soundPercent);
        playSound("button_click");
    }

    /**
     * Puts a sound level in force at once: every running loop (the keep-alive is not one the level scales) and a fanfare in the air
     * take it, and Off also ends every loop and the fanfare, as a loop of a silent channel never runs (D141).
     */
    private void applySoundPercent(int percent) {
        soundPercent = percent;
        soundVolume = percent / (float) Settings.MAX_VOLUME;
        playSounds = percent > 0;
        if (!playSounds) {
            while (!loops.isEmpty()) stopSound(loops.keySet().iterator().next());
            if (fanfareMusic != null) fanfareMusic.stop();
            return;
        }
        for (Map.Entry<String, Long> loop : loops.entrySet()) {
            if (!KEEPALIVE_SOUND.equals(loop.getKey())) assets.sound("audio/" + loop.getKey() + ".wav").setVolume(loop.getValue(), soundVolume);
        }
        if (fanfareMusic != null) fanfareMusic.setVolume(soundVolume);
    }

    /** Steps the music's level and remembers it (#494, #969); the next {@link #updateMenuMusic} stops or starts the track. */
    private void stepMusic() {
        applyMusicPercent(nextPercent(musicPercent));
        settings.set(Settings.MUSIC_VOLUME, musicPercent);
    }

    /** A music level below what plays now (Off, in a press) is heard at once, with no fade; a higher one glides up in {@link #updateMenuMusic}. */
    private void applyMusicPercent(int percent) {
        musicPercent = percent;
        musicGain = percent / (float) Settings.MAX_VOLUME;
        playMusic = percent > 0;
        musicVolume = Math.min(musicVolume, musicGain);
    }

    /**
     * The exit fanfare (the checkpoint's raised-sword salute): a one-shot cue of the event like the voice effect it replaced, so
     * it plays at the Sound level and Music does not govern it (D189, #793).
     */
    @Override
    public void playFanfare() {
        if (!playSounds) return;
        fanfareMusic.stop();
        fanfareMusic.setVolume(soundVolume);
        fanfareMusic.play();
    }

    /** The saved video modes (#905), put on the screen; every one is off until the player chooses it. */
    private void loadVideoModes() {
        VideoFilter.set(settings.get(Settings.VIDEO_PALETTE), settings.get(Settings.VIDEO_CRT), settings.get(Settings.VIDEO_TEXT));
    }

    /** The Video rows step the saved choice, save it and show it; the debug keys step what is on the screen and save nothing. */
    private void toggleVideoPalette() {
        settings.set(Settings.VIDEO_PALETTE, settings.get(Settings.VIDEO_PALETTE).next());
        loadVideoModes();
    }

    private void toggleVideoCrt() {
        settings.set(Settings.VIDEO_CRT, !settings.get(Settings.VIDEO_CRT));
        loadVideoModes();
    }

    private void toggleVideoText() {
        settings.set(Settings.VIDEO_TEXT, settings.get(Settings.VIDEO_TEXT).next());
        loadVideoModes();
    }

    private static void stepVideoPalette() { VideoFilter.set(VideoFilter.palette().next(), VideoFilter.crt(), VideoFilter.text()); }

    private static void stepVideoCrt() { VideoFilter.set(VideoFilter.palette(), !VideoFilter.crt(), VideoFilter.text()); }

    private static void stepVideoText() { VideoFilter.set(VideoFilter.palette(), VideoFilter.crt(), VideoFilter.text().next()); }

    /** Flips left-handed mode and remembers the choice; touch layout and key bindings read it live. */
    private void toggleLeftHanded() {
        leftHanded = !leftHanded;
        settings.set(Settings.LEFT_HANDED, leftHanded);
    }

    @Override
    public boolean leftHanded() {
        return leftHanded;
    }

    /** Instant text (#342): the paged intro (#336) reads this to show a whole page at once. */
    public boolean instantText() {
        return instantText;
    }

    @Override
    public boolean screenShakeDisabled() {
        return !screenShake;
    }

    @Override
    public TrapWarnings trapWarnings() {
        return trapWarnings;
    }

    /** Resume: the drawing becomes the room again and then the game goes on (D326), at once with Instant text. */
    private void resumeGame() {
        if (pauseMenu != null) pauseMenu.selected = 0; // the next pause opens on Resume, even after a visit to the reader
        if (instantText) giveControlBack();
        else pauseBook.close();
    }

    /** The room is whole: what is held now, the press that resumed too, counts as held and does nothing until it is pressed again. */
    private void giveControlBack() {
        if (player != null) player.resetJumpInput();
        if (pausedHealer) {
            pausedHealer = false;
            dialogueInput.reset(Gdx.input);
            uiState = UiState.HEALER;
            gameStarted = false;
        } else {
            gameStarted = true;
            uiState = UiState.PLAYING;
        }
    }

    /**
     * Starts the current level over from its beginning, as a fresh attempt (D3): a new player, a
     * rebuilt level and the coin count from when the level began, and saves that start (D226).
     */
    private void restartLevel() {
        flights.clear();
        artifacts.restartLevel();
        rangedStock.restartLevel();
        // A farewell cut off by Restart Level is replayed when the tutorial is finished again.
        if (TUTORIAL_LEVEL.equals(LEVEL_NAMES.get(currentLevelIndex))) tutorialOutroShown = false;
        coinsCollected = levelStartCoins;
        metHealerLevel = null; // the rebuilt level has not met its healer: loadLevel's rememberHealer finds only the meetings of levels left behind
        threadPending = threadPull = false;
        pauseMenu.selected = 0; // so the next pause does not open on Restart Level
        if (savedProgress != null) saveLevelStart(); // which also drops a side trip's mark (D205)
        continueSide = "";
        continueRoom = null;
        tripLongStartCoins = tripSideEntryCoins = 0;
        player = new Player(assets, this, 0, 0);
        startLoadingLevel();
    }

    private void exitToMainMenu() {
        releaseGame();
        backToMainMenu();
    }

    /** Drops the level and player so nothing stays alive behind the menus. */
    private void releaseGame() {
        flights.clear();
        healer = null;
        tutorialIntroPending = tutorialOutroShown = chapterBook = false;
        pausedHealer = false;
        tale = null;
        taleSpread = 0;
        worldMap = null;
        mapWalk = null;
        artifacts.clear();
        rangedStock.reset();
        roomFade.cancel();
        deathFade.cancel();
        gameStarted = false;
        levelLoadDelay = -1f;
        dropLevel();
        player = null;
        coinsCollected = 0;
        currentLevelIndex = 0;
    }

    private void backToMainMenu() {
        savedProgress.reload();
        mainMenu.selected = 0;
        mainMenu.ensureVisibleSelection();
        uiState = UiState.MAIN_MENU;
    }

    private void continueGame() {
        if (!savedProgress.exists()) return;
        int saved = savedProgress.taleMask(); // exactly what the save knew: spreads told after the last save are not carried over
        taleMask = (saved & ~TaleSpreads.PAGES_MASK) | chapterBits() | healerBits(saved); // a chapter told is read off its flag, which is written at once (D200)
        pagesRead = savedProgress.pagesRead();
        String side = savedProgress.sideTrip(); // D205: the save left off in a side room, so the level opens beside its decoy
        RoomSave room = savedProgress.room();
        if (room != null && !room.level().equals(LEVEL_NAMES.get(savedProgress.nextLevelIndex()))) room = null; // a stale one
        startGame(new StartData(savedProgress.nextLevelIndex(), room == null ? 0 : room.levelCoins(), false));
        continueSide = side;
        continueRoom = room;
        int pages = TaleSpreads.pagesOf(saved); // the pages of the levels already done, secured (startGame emptied the inventory)
        if (room != null) {
            memory.addAll(room.earlier());
            rememberHealer();
            rangedStock.restoreBonus(room.levelFireballs()); // before the stock, so that a level that began with the healer's fireballs may hold four (D304)
            rangedStock.restore(room.levelAmmo());
            artifacts.restoreSecured(room.earlierPickups());
            for (ArtifactInventory.Pickup p : room.levelPickups())
                if (p.type() == ItemType.PAGE) pages &= ~(1 << (p.page() - 1)); // this level's own: loadLevel brings them, Restart Level drops them
        } else rangedStock.restore(RangedStock.CAPACITY); // a save whose room text is missing or broken does not say what it held: a full stock, never the new game's one (D339)
        artifacts.restorePages(pages);
    }

    /**
     * The chapters of the book (#776, D192, D200) the saved run has been told, as bits of {@link TaleSpreads}: each from its own flag, which is
     * written the moment its spread opens, so a run saved before the book listed chapters, or between the spread and the next level save, still
     * shows it held ({@link TaleSpreads} says how a chapter registers, #805).
     */
    private int chapterBits() {
        int bits = 0;
        for (ChapterSeam seam : ChapterSeam.ALL) if (savedProgress.chapterTold(seam)) bits |= TaleSpreads.bit(seam.entry);
        return bits;
    }

    /**
     * The healer's pieces the saved run has heard, as bits of {@link TaleSpreads} (#1227, D328). A scene writes its bit the moment it opens ({@link #tell});
     * this reads a save from before the pieces were pages, by the flags it has: every run began with the fairy, one past the tutorial has
     * heard the farewell, and a thread told in an unknown way is the first death's, the way most runs hear it.
     */
    private int healerBits(int saved) {
        int bits = TaleSpreads.bit(TaleSpreads.FAIRY);
        if (savedProgress.farewellTold()) bits |= TaleSpreads.bit(TaleSpreads.FAREWELL);
        if (savedProgress.witchTaleTold()) bits |= TaleSpreads.bit(TaleSpreads.WITCH);
        if (savedProgress.fireTaleTold()) bits |= TaleSpreads.bit(TaleSpreads.FIRE);
        if (savedProgress.denTaleTold()) bits |= TaleSpreads.bit(TaleSpreads.DEN);
        if (savedProgress.tabletTaleTold()) bits |= TaleSpreads.bit(TaleSpreads.TABLET);
        if (savedProgress.firstDeathTold() && !TaleSpreads.told(saved, TaleSpreads.THREAD_BOSS)) bits |= TaleSpreads.bit(TaleSpreads.THREAD);
        return bits;
    }

    /** The book holds what this scene tells from here on, read or skipped (#1227), and the save knows it at once: a thread's words cannot be told from its flag. */
    private void tell(HealerDialogue scene) {
        int bits = scene.taleBits();
        taleMask |= bits;
        if (bits != 0 && savedProgress != null) savedProgress.addTold(bits);
    }

    private void requestNewGame() {
        if (savedProgress.exists()) {
            confirmNewGameMenu.selected = 0; // Cancel is the safe default.
            openPage(UiState.CONFIRM_NEW_GAME);
        } else {
            newGame();
        }
    }

    private void newGame() {
        savedProgress.clear();
        taleMask = 0; // the opening tells it again, spread by spread
        pagesRead = 0;
        taleSpread = 0;
        startStory(IntroScreen.openBook(introLeaves(), TaleSpreads.firstLeafOfEntry(0), overlay, assets, instantText()), UiState.INTRO);
    }

    private boolean storyScreenActive() { return uiState == UiState.INTRO || uiState == UiState.ENDING; }

    /** The ending on the book with the arms (#416, D95, D217); it shares the opening's fade, music and fresh-input rules. */
    private void openEnding() {
        startStory(IntroScreen.openEnding(language, overlay, assets, instantText(), arms), UiState.ENDING);
    }

    /** The leaves of the opening on its book, two spreads (#772, D186; twelve before it: #535, #536, #615, D133), in the player's language: the first spreads of {@link TaleSpreads}. */
    private String[] introLeaves() {
        return TaleSpreads.openingLeaves(language);
    }

    /** Where a fresh tap or click of this frame landed on a story or the reader, or null without one. */
    private Vector2 bookTap() { return introInput.touchPressed() ? mouseLogical() : null; }

    /** What leaves a story and the reader alike (#1212): the exit sign, under a finger or a click, Escape or the pad's Start. */
    private boolean leavesBook(Vector2 tap) {
        return touchControls.skipPressed() || tap != null && BookNav.onExit(tap) || introInput.keyPressed(Input.Keys.ESCAPE)
            || gamepad.pausePressed();
    }

    private void startStory(IntroScreen screen, UiState state) {
        intro = screen;
        intro.setSkipHints(exitKey(ESCAPE_KEY, BookPage.INK), exitKey(PAD_START_KEY, BookPage.INK),
            exitKey(ESCAPE_KEY, IntroBook.BOARD_INK), exitKey(PAD_START_KEY, IntroBook.BOARD_INK));
        introInput.reset(Gdx.input);
        uiState = state;
    }

    private void updateStory(float dt) {
        // Escape, the system Back key, the pad's Start or the exit sign leaves the story; "back" turns to the page before; any
        // other fresh press goes on (#1212).
        boolean pressed = introInput.skipPressed(Gdx.input);
        // Touch names no key (the sign is the hint); a connected pad names Start; otherwise the keyboard's Esc.
        boolean touch = touchControls.isAvailable();
        intro.skipHint(IntroScreen.skipHintFor(touch, !touch && gamepad.isConnected())); // a touch device never polls the pad here
        touchControls.updateSkip(); // a tap on the exit sign leaves; it never also turns a page
        if (!justReturned) { // the press that brought the player back neither leaves nor turns a page (D164)
            Vector2 tap = bookTap();
            if (leavesBook(tap) || systemBackPressed()) intro.skip(); // never the pad's own B, even when it comes as Back a frame later
            else if (introInput.keyPressed(Input.Keys.LEFT) || introInput.keyPressed(Input.Keys.BACKSPACE) || gamepad.back()
                    || gamepad.menuLeft() || tap != null && BookNav.inBackZone(tap.x, tap.y)) intro.turnBack();
            else if (pressed && !introInput.keyPressed(Input.Keys.BACK) || gamepad.anyButtonPressed() || gamepad.menuRight()) intro.turn();
        }
        // Let the menu track fade to silence before starting the story's envelope.
        if (musicVolume <= 0f || intro.state() == IntroScreen.State.FADE_OUT) intro.update(dt);
        // The opening tells its spreads as their first leaves appear (#775); a chapter's book in its room is not the opening and tells nothing by its page count (D200).
        if (uiState == UiState.INTRO && !chapterBook) taleMask |= TaleSpreads.openingMask(intro.reachedPages());
        updateIntroMusic();
        if (intro.done()) {
            intro = null;
            if (uiState == UiState.ENDING) {
                savedProgress.clear();
                taleMask = 0;
                pagesRead = 0;
                taleSpread = 0;
                backToMainMenu();
            } else if (chapterBook) { // the spread read or skipped: the room was waiting behind it (D318)
                closeChapter();
            } else startGame(StartData.newGame());
        }
    }

    /**
     * The pause menu's "Tale so far" (#775, D191, D200): the whole book, over black, torn-out leaves where the run holds nothing yet. It opens
     * on the first page found and not yet read, else where the player last left it. The level stays as it was and the game stays paused;
     * leaving comes back to the pause menu on the same row.
     */
    private void openTale() {
        tale = TaleReader.open(toldMask(), pagesRead, taleSpread, currentLevelIndex, language, overlay, assets, instantText());
        tale.bossFallen(level != null && level.boss() != null && level.boss().isDefeated());
        introInput.reset(Gdx.input); // the press that chose the row neither turns a spread nor leaves
        uiState = UiState.TALE;
        markShownPageRead();
    }

    /**
     * Every spread the run holds now, as a mask over {@link TaleSpreads}: the spreads told ({@link #taleMask}) and the lore pages held
     * (#777, D199), secured or provisional, so a page lost with its room leaves the book with it. Allocation free.
     */
    private int toldMask() {
        return taleMask | TaleSpreads.spreadsOfPages(artifacts.pagesMask());
    }

    /** True while a page is held that the reader has not shown (the "new page" mark on the pause menu's row, #777, D199). */
    private boolean unreadPage() {
        return (artifacts.pagesMask() & ~pagesRead) != 0;
    }

    /** The pages on the spread on show are read. Runs when the reader opens and every frame it shows, a few integer operations. */
    private void markShownPageRead() {
        if (tale != null) pagesRead |= tale.pagesShown();
    }

    /** One frame of the reader: fresh presses only, as the story screens read them (D77, D164). */
    private void updateTale(float dt) {
        introInput.skipPressed(Gdx.input);
        touchControls.updateSkip(); // a tap on the exit sign leaves; it never also turns a spread
        // Nothing answers while the player is away or on the frame that brought them back (D164): a pad is read in the background on desktop.
        if (!justReturned && !away) {
            Vector2 tap = bookTap();
            if (leavesBook(tap) || introInput.keyPressed(Input.Keys.BACK) || systemBackPressed() || gamepad.back()) {
                leaveTale();
                return;
            }
            boolean previous = introInput.keyPressed(Input.Keys.LEFT) || introInput.keyPressed(Input.Keys.BACKSPACE) || gamepad.menuLeft();
            boolean next = introInput.keyPressed(Input.Keys.RIGHT) || introInput.keyPressed(Input.Keys.ENTER) || introInput.keyPressed(Input.Keys.SPACE)
                || gamepad.menuRight() || gamepad.confirm();
            // The lower left turns back, the rest of the picture on; the strip under the picture does nothing.
            if (tap != null && tap.y >= 0f && tap.y <= LOGICAL_H) { if (BookNav.inBackZone(tap.x, tap.y)) previous = true; else next = true; }
            if (previous) tale.previous();
            else if (next) tale.next();
        }
        tale.update(dt);
        markShownPageRead();
    }

    /** The reader's key name beside its cross, in the ink of the page under it ({@link IntroBook#tornInk}), also while a leaf turns. Touch names none. */
    private void queueTaleExitKey() {
        int spread = tale.spreadUnderKey();
        if (touchControls.isAvailable() || spread == TaleReader.MAP_SPREAD) return; // no ink reads on the painted night sky
        if (taleKeys == null) taleKeys = new BitmapFontCache[]{exitKey(ESCAPE_KEY, BookPage.INK), exitKey(PAD_BACK_KEY, BookPage.INK),
            exitKey(ESCAPE_KEY, IntroBook.TORN_NUMBER_INK), exitKey(PAD_BACK_KEY, IntroBook.TORN_NUMBER_INK),
            exitKey(ESCAPE_KEY, IntroBook.BOARD_INK), exitKey(PAD_BACK_KEY, IntroBook.BOARD_INK)};
        int ink = tale.leafHeld(spread, 1) ? 0 : IntroBook.isLast(TaleSpreads.leafOf(spread, 1)) ? BOARD_KEYS : TORN_KEYS;
        BitmapFontCache key = taleKeys[ink + (gamepad.isConnected() ? PAD_KEY : 0)];
        if (key != null) overlay.queueBlock(key, 1f);
    }

    /** The name of the key that does what the exit sign does, ending left of it (#1212). */
    private BitmapFontCache exitKey(String name, Color ink) {
        return overlay.textBlock(name, BookNav.KEY_RIGHT - EXIT_KEY_WIDTH, BookNav.KEY_TOP, EXIT_KEY_WIDTH, Align.right, ink);
    }

    private void leaveTale() {
        taleSpread = tale.spread();
        tale = null;
        overlay.restPointer(mouseLogical()); // a click used in the reader must not move the pause menu's row on return
        uiState = UiState.PAUSED; // the pause menu is as it was: the row stays on "Tale so far", the level untouched
    }

    /** Builds the player and level from {@code data}, behind the loading screen. */
    private void startGame(StartData data) {
        continueRoom = null;
        continueSide = ""; // only a Continue (below) opens a level in a side trip's long room (D205)
        tripLongStartCoins = tripSideEntryCoins = 0;
        artifacts.clear();
        rangedStock.reset();
        memory.clear();
        metHealerLevel = null;
        threadPending = threadPull = healerOnArrival = false;
        currentLevelIndex = Math.floorMod(data.levelIndex(), LEVEL_NAMES.size());
        tutorialIntroPending = data.newRun() && TUTORIAL_LEVEL.equals(LEVEL_NAMES.get(currentLevelIndex));
        tutorialOutroShown = false;
        if (data.newRun() && savedProgress != null) {
            savedProgress.setFirstDeathTold(false);
            savedProgress.setWitchTaleTold(false);
            savedProgress.setFireTaleTold(false);
            savedProgress.setDenTaleTold(false);
            savedProgress.setTabletTaleTold(false);
            for (ChapterSeam seam : ChapterSeam.ALL) savedProgress.setChapterTold(seam, false);
        }
        firstDeathTold = savedProgress != null ? savedProgress.firstDeathTold() : !data.newRun();
        witchTaleTold = savedProgress != null ? savedProgress.witchTaleTold() : !data.newRun();
        fireTaleTold = savedProgress != null ? savedProgress.fireTaleTold() : !data.newRun();
        denTaleTold = savedProgress != null ? savedProgress.denTaleTold() : !data.newRun();
        if (savedProgress != null && savedProgress.exists()) savedProgress.setDenTaleTold(denTaleTold); // an older save is read once and kept (#959)
        tabletTaleTold = savedProgress != null ? savedProgress.tabletTaleTold() : !data.newRun();
        if (savedProgress != null && savedProgress.exists()) savedProgress.setTabletTaleTold(tabletTaleTold); // as the dens' piece (#994)
        for (ChapterSeam seam : ChapterSeam.ALL) {
            boolean told = savedProgress != null ? savedProgress.chapterTold(seam) : !data.newRun();
            chapterTold[seam.ordinal()] = told;
            // An older save has no key: what it means is read off where the run is now, and kept, since a way back moves the run (#959).
            if (savedProgress != null && savedProgress.exists()) savedProgress.setChapterTold(seam, told);
        }
        coinsCollected = data.coins();
        player = new Player(assets, this, 0, 0);
        startLoadingLevel();
    }

    /** Releases the level, ending the loop it may have started (the rumble of the boss's lifts) with it, whoever drops it. */
    private void dropLevel() {
        if (level != null) level.clearCameraEffects();
        level = null;
    }

    private void startLoadingLevel() {
        releaseLevelState();
        levelLoadDelay = 1f; // mirrors the original's Future.delayed(1s) before (re)loading a level
        uiState = UiState.LOADING;
    }

    /** Lets go of the level that ends and everything that belongs to it, before the loading screen or a story shows. */
    private void releaseLevelState() {
        flights.clear();
        healer = null;
        pausedHealer = false;
        dropLevel(); // the previous level is released while the loading screen shows
        gameStarted = false;
        // Death's slow motion must not leak into the next level, and a
        // reset still waiting for its frame (a death just before Restart or Exit) is moot now.
        timeScale = 1f;
        roomResetPending = false;
        roomFade.cancel();
        deathFade.cancel();
        deathPage.cancel();
        cameraPanning = false;
    }

    private void loadLevel() {
        artifacts.beginLevel();
        rangedStock.beginLevel();
        levelStartCoins = coinsCollected;
        roomStartCoins = coinsCollected;
        Rectangle visible = new Rectangle();
        level = new Level(assets, this, player, LEVEL_NAMES.get(currentLevelIndex), () -> visibleWorldRect(visible), rangedStock);
        RoomSave known = remembered();
        level.seedEarlier(known.coinsOf(level.name), known.healerPrice(level.name) > 0); // a level visited again: its coins are taken already (#959)
        roomDeaths = new int[level.roomCount()]; // a level load may allocate; a death never does
        if (continueRoom != null) restoreRoom(continueRoom);
        rememberHealer();
        threadPending = true; // the thread looks once the hero stands in the room
        if (markOfSavedRoom()) level.startAtDecoy(continueSide, player); // false when the map lost that side room: the hero stays where the room save put him
        continueRoom = null;
        continueSide = "";
        saveRoom(); // the hero is in a room of the main route now; it also drops a side trip's mark, which would send a later Continue there again
        // Spawning starts the respawn pan; a new level must instead open on its hero immediately.
        cameraTarget.set(player.roomCameraTarget());
        cameraPanning = false;
    }

    /**
     * Whether a Continue's side-trip mark may move the hero: its portal stands in the room the save names, the room he went into the cave
     * from. The web build left marks behind (#977); one of another room would send him back there, over the newer save. Every save of
     * today's form names its room, so a mark beside none is such a leftover too.
     */
    private boolean markOfSavedRoom() {
        if (continueSide.isEmpty() || continueRoom == null) return false;
        RoomLayout.Decoy decoy = level.roomLayout.decoyNamed(continueSide);
        return decoy != null && level.roomLayout.rooms.get(decoy.longRoom()).id().equals(continueRoom.room());
    }

    /** Continue in the room the save names (D226): the secured inventory first, then the level, whose room opens as a death in it would. */
    private void restoreRoom(RoomSave save) {
        if (!level.hasRoom(save.room())) return; // the level's start, or a room the map lost: the level starts over with what its start had
        artifacts.restoreSecured(save.levelPickups());
        // Paid again from the same pickups, so Restart Level still finds those of earlier levels; a changed recipe keeps the elixir all the same.
        if (save.elixir() && !artifacts.consumeIngredients(level.name)) artifacts.drinkBossElixir(level.name);
        coinsCollected = roomStartCoins = save.coins();
        rangedStock.restoreBonus(save.fireballs()); // the healer's fireballs stay bought (D304): the capacity first, so that the stock may reach four
        rangedStock.restore(save.ammo());
        level.restore(save, player);
        tutorialIntroPending |= TUTORIAL_LEVEL.equals(level.name) && level.currentRoomNumber() == 1;
    }

    /** The save of the room the hero has just entered (D226): what a death in it goes back to. A side room is only a mark (D205), so it saves none. */
    private void saveRoom() {
        if (savedProgress == null || level.inSideRoom()) return;
        savedProgress.save(currentLevelIndex, savedTale(), pagesRead, new RoomSave(level.name, level.currentRoomName(), levelStartCoins, roomStartCoins,
            rangedStock.levelEntry(), level.roomStartAmmo(), level.healerMet(), artifacts.bossElixirActive(level.name), level.keptPickups(),
            level.defeatedMonsters(), artifacts.secured(), Set.copyOf(memory), rangedStock.bonus(), rangedStock.levelBonus()));
    }

    /** The save of the current level's start, before the level is built: at the end of the one before it and at Restart Level (D226). */
    private void saveLevelStart() {
        savedProgress.save(currentLevelIndex, savedTale(), pagesRead,
            RoomSave.levelStart(LEVEL_NAMES.get(currentLevelIndex), coinsCollected, rangedStock.count(), artifacts.secured(), Set.copyOf(memory), rangedStock.bonus()));
    }

    /** The spreads a save writes: those told, and the pages that survive a death. */
    private int savedTale() { return taleMask | TaleSpreads.spreadsOfPages(artifacts.securedPagesMask()); }

    /** Hands the freshly built level to the player, after the one-time fairy piece when it is due (#773). */
    private void beginLevelPlay() {
        gameStarted = true;
        uiState = UiState.PLAYING;
        if (healerOnArrival) { // the silver thread brought the hero to the healer (#959)
            healerOnArrival = false;
            level.prepareHealer();
            roomStartCoins = coinsCollected;
            player.arriveUnderThread();
            openHealer(false, level.beginPreBossHealerMeeting());
            return;
        }
        if (tutorialIntroPending && TUTORIAL_LEVEL.equals(level.name)) {
            tutorialIntroPending = false;
            openScriptedHealer(HealerDialogue.taleFairy(firstDeathTold));
        }
    }

    private void openScriptedHealer(HealerDialogue dialogue) {
        deathPage.cancel(); // the healer's book takes over (the boss retry offer opens at the black)
        healer = dialogue;
        tell(healer);
        healer.setInstantText(instantText); // before the first render, not one frame later
        dialogueInput.reset(Gdx.input);
        gameStarted = false;
        uiState = UiState.HEALER;
    }

    /**
     * Rebuilds only the active room without reloading the map: at a frame boundary after a pit, or at the black of
     * the death fade after the thread's pull, where the camera snaps to the start instead of panning (#341, D81).
     * The first death of a run then opens the healer's line; so does the death that brings the offer to go back after
     * repeated deaths in the boss fight (#763), when the first-death line is not due.
     */
    private void rebuildRoom(boolean underBlack) {
        if (threadPull) { pullToHealer(); return; }
        flights.clear();
        roomResetPending = false;
        coinsCollected = roomStartCoins;
        timeScale = 1f;
        boolean underBook = player.diedUnderBook();
        player = new Player(assets, this, 0, 0);
        level.resetCurrentRoom(player);
        if (underBlack) {
            if (underBook) player.arriveUnderBook(); else player.arriveUnderThread();
            cameraTarget.set(player.roomCameraTarget());
            cameraPanning = false;
        } else {
            player.arriveAfterReset();
        }
        if (!firstDeathTold) {
            firstDeathTold = true; // consumed on opening, like the tales
            if (savedProgress != null) savedProgress.setFirstDeathTold(true);
            openScriptedHealer(HealerDialogue.firstDeath());
        } else if (level.takeBossRetryOffer()) {
            openScriptedHealer(HealerDialogue.bossRetry(firstDeathTold)); // #763, D183: the same black; the thread only once the first death was told (D188)
        }
    }

    /** The room save of a Continue, until the level that opens takes it (D226). */
    private RoomSave continueRoom;
    /** The side room of a Continue that landed in one, until the level that opens takes it (D205). */
    private String continueSide = "";
    /** The long room's coin start and the coins at the side room's door while the hero is in a side room (D205): a retry there restores the side room's own, the return keeps what it won. */
    private int tripLongStartCoins, tripSideEntryCoins;

    @Override public void sideTripChanged(String side) {
        if (savedProgress == null) return;
        if (side.isEmpty()) savedProgress.clearSideTrip(); else savedProgress.setSideTrip(currentLevelIndex, side);
    }

    /** The hero fell into a den's pit (#995): the side trip begins at once, as a fall and not a room change, with no fade; his retries restore the coins held at the pit. */
    private void dropIntoDen() {
        flights.clear();
        tripLongStartCoins = roomStartCoins;
        tripSideEntryCoins = roomStartCoins = coinsCollected;
        timeScale = 1f;
        player = new Player(assets, this, 0, 0);
        level.dropIntoDen(player);
        cameraTarget.set(player.roomCameraTarget());
        cameraPanning = false;
        saveRoom();
    }

    private void enterNextRoom() {
        flights.clear();
        boolean backFromSide = level.inSideRoom();
        if (level.healerAhead()) {
            roomFade.cancel();
            level.cancelLeaving();
            level.prepareHealer();
            roomStartCoins = coinsCollected;
            openHealer(false, level.beginPreBossHealerMeeting());
            return;
        }
        if (level.decoyLeaving()) { // into a side room: its retries restore the coins held at its door
            tripLongStartCoins = roomStartCoins;
            tripSideEntryCoins = coinsCollected;
            roomStartCoins = coinsCollected;
        } else if (level.inSideRoom()) { // back out: what the side room won is kept, and the long room's own retry start moves with it
            roomStartCoins = tripLongStartCoins + (coinsCollected - tripSideEntryCoins);
        } else roomStartCoins = coinsCollected;
        timeScale = 1f;
        player = new Player(assets, this, 0, 0);
        level.enterNextRoom(player);
        roomFade.holdAfter(RoomRippleFx.ARRIVE_HOLD_SECONDS); // the world waits while the hero appears out of the ripple (#606)
        cameraTarget.set(player.roomCameraTarget());
        cameraPanning = false;
        gamepad.suppressJumpUntilRelease();
        saveRoom();
        openRoomTale();
        threadPending = !backFromSide && !level.inSideRoom(); // the thread pulls on entering a main-route room, never mid-room beside a cave's portal
    }

    /**
     * Opens the short tale (#773) the room just entered names, if it was not told yet: only here, under the black of a room
     * change after the room is built, never inside a room. The room fade stays as it is and resumes when the piece closes.
     */
    private void openRoomTale() {
        String tale = level.currentRoomTale(); // a stored string: nothing is built
        if (tale.isEmpty()) return;
        if (RoomLayout.TALE_WITCH.equals(tale) && !witchTaleTold) {
            witchTaleTold = true; // consumed on opening
            if (savedProgress != null) savedProgress.setWitchTaleTold(true);
            openScriptedHealer(HealerDialogue.taleWitch(firstDeathTold));
        } else if (RoomLayout.TALE_FIRE.equals(tale) && !fireTaleTold) {
            fireTaleTold = true;
            if (savedProgress != null) savedProgress.setFireTaleTold(true);
            openScriptedHealer(HealerDialogue.taleFire(firstDeathTold));
        } else if (RoomLayout.TALE_DEN.equals(tale) && !denTaleTold) {
            denTaleTold = true;
            if (savedProgress != null) savedProgress.setDenTaleTold(true);
            openScriptedHealer(HealerDialogue.taleDen(firstDeathTold));
        } else if (RoomLayout.TALE_TABLET.equals(tale) && !tabletTaleTold) {
            tabletTaleTold = true;
            if (savedProgress != null) savedProgress.setTabletTaleTold(true);
            openScriptedHealer(HealerDialogue.taleTablet(firstDeathTold));
        } else if (RoomLayout.TALE_CHAPTER.equals(tale)) {
            openChapter();
        }
    }

    /** Opens the book on the chapter of the level in play, if the run has not told it (D318); the level stays behind it as it is. */
    private void openChapter() {
        ChapterSeam due = ChapterSeam.of(LEVEL_NAMES.get(currentLevelIndex));
        if (due == null || chapterTold[due.ordinal()]) return;
        tellChapter(due);
        level.clearCameraEffects();
        deathPage.cancel();
        gameStarted = false;
        chapterBook = true;
        startStory(IntroScreen.openBook(TaleSpreads.entryLeaves(due.entry, language), TaleSpreads.firstLeafOfEntry(due.entry), overlay, assets,
            instantText()), UiState.INTRO);
    }

    /** The book holds a chapter from here on, read or skipped (D200), and a Continue never repeats it. */
    private void tellChapter(ChapterSeam chapter) {
        chapterTold[chapter.ordinal()] = true;
        if (savedProgress != null) savedProgress.setChapterTold(chapter, true);
        taleMask |= TaleSpreads.bit(chapter.entry);
    }

    private void closeChapter() {
        chapterBook = false;
        gameStarted = true;
        uiState = UiState.PLAYING;
        player.resetJumpInput();
        gamepad.suppressJumpUntilRelease();
    }

    /** The map after a finished level (D318): Edgard is moved on from stop {@code from}, the level's index. */
    private void openMap(int from) {
        worldMap = WorldMap.open(language, overlay, assets);
        mapWalk = new WorldMapWalk(from, from == LEVEL_NAMES.size() - 1 ? WorldMap.AFTER_FOREST : from + 1, instantText);
        introInput.reset(Gdx.input); // a button held from the level leaves nothing
        uiState = UiState.MAP;
    }

    /** One frame of the map: it waits for a fresh press (#1220), never the one that brought the player back (D164). */
    private void updateMap(float dt) {
        boolean pressed = introInput.skipPressed(Gdx.input) || gamepad.anyButtonPressed() || systemBackPressed();
        if (away || justReturned) return; // the map waits for the player
        if (pressed) mapWalk.press();
        mapWalk.update(Math.min(dt, MAX_PLAY_STEP));
        if (mapWalk.done()) closeMap();
    }

    private void closeMap() {
        boolean last = mapWalk.from() == LEVEL_NAMES.size() - 1;
        worldMap = null;
        mapWalk = null;
        gamepad.suppressJumpUntilRelease(); // the press that left does not jump in the next level
        if (player != null) player.resetJumpInput();
        if (last) openEnding();
        else startLoadingLevel();
    }

    // ---- The healer's way back across levels and the silver thread (#959) ----

    private RoomSave remembered() { return RoomSave.levelStart("", 0, 0, List.of(), memory); }

    /** Sets {@link #metHealerLevel} from the level in play and the levels left behind. */
    private void rememberHealer() {
        RoomSave known = remembered();
        for (String name : LEVEL_NAMES) if (known.healerPrice(name) > 0) { metHealerLevel = name; metHealerPrice = known.healerPrice(name); }
        if (level != null && level.healerMet() && level.coinPrice() > 0) { metHealerLevel = level.name; metHealerPrice = level.coinPrice(); }
    }

    /** Writes what the level about to be left has to say into the run's memory: its coins taken, and that its healer was met. Its pickups are secured. */
    private void remember() {
        String prefix = level.name + ":";
        memory.removeIf(token -> token.startsWith(prefix));
        memory.add(prefix + RoomSave.RECORDED);
        for (RoomObject coin : level.keptCoins()) memory.add(prefix + coin);
        if (level.healerMet() && level.coinPrice() > 0) memory.add(prefix + RoomSave.HEALER + level.coinPrice());
    }

    /**
     * The healer's way back when no room of this level will do (D6, the author 2026-12-11): the coins that still lie in it do not make up the
     * price, so the hero goes to the last room of the nearest earlier level from which they do, with the coins and ingredients he holds and
     * every coin he took there before still taken. Returns false when this level's own way back serves (or no earlier level can help).
     */
    private boolean goBackAcrossLevels() {
        if (level.wayBackWithinLevel() >= 0) return false;
        int wanted = Math.max(0, level.coinPrice() - coinsCollected) - level.untakenCoins();
        if (wanted <= 0) return false;
        RoomSave known = remembered();
        for (int index = currentLevelIndex - 1; index >= 0; index--) {
            String name = LEVEL_NAMES.get(index);
            if (!known.recorded(name)) continue; // which coins were taken there is not known
            Map<String, Integer> rooms = LevelFacts.load(assets, name).untakenCoinRooms(known.coinsOf(name));
            List<String> names = new ArrayList<>(rooms.keySet());
            for (int at = names.size() - 1; at >= 0; at--) {
                wanted -= rooms.get(names.get(at));
                if (wanted <= 0) { level.keepPickups(); remember(); travelTo(index, names.get(at), false); return true; } // the run remembers this level only once it is left
            }
        }
        return false;
    }

    /** Leaves the level for room {@code room} of the level {@code index}, behind the loading screen, holding what the hero holds. */
    private void travelTo(int index, String room, boolean toHealer) {
        currentLevelIndex = index;
        healerOnArrival = toHealer;
        player = new Player(assets, this, 0, 0);
        RoomSave at = remembered();
        continueRoom = new RoomSave(LEVEL_NAMES.get(index), room, coinsCollected, coinsCollected, rangedStock.count(), rangedStock.count(), false, false,
            Set.of(), Set.of(), artifacts.secured(), at.earlier(), rangedStock.bonus(), rangedStock.bonus()); // the level entered begins with the purchase, if any (D304)
        continueSide = "";
        tripLongStartCoins = tripSideEntryCoins = 0;
        healer = null;
        gamepad.suppressJumpUntilRelease();
        startLoadingLevel();
    }

    /** Runs once per room entry under {@code threadPending}, not per frame, so its stream and sets may allocate. True when the hero has met the healer, holds the price and every ingredient, and is not at the healer, in the boss's room, in a cave or under the elixir. */
    private boolean threadDue() {
        if (metHealerLevel == null || level.inSideRoom() || level.healerAhead() || level.inBossRoom()) return false;
        if (coinsCollected < metHealerPrice || artifacts.bossElixirActive(metHealerLevel)) return false;
        Set<ItemType> required = artifacts.requiredForLevel(metHealerLevel);
        if (required.isEmpty()) return false;
        for (ItemType type : required) if (!artifacts.hasIngredient(type)) return false;
        return true;
    }

    /** At the black of the pull: to the healer's room, and the healer opens (D6, the author 2026-12-11). */
    private void pullToHealer() {
        threadPull = false;
        flights.clear();
        roomResetPending = false;
        timeScale = 1f;
        if (level.name.equals(metHealerLevel)) {
            player = new Player(assets, this, 0, 0);
            level.pullToHealer(player);
            level.prepareHealer();
            roomStartCoins = coinsCollected;
            player.arriveUnderThread();
            cameraTarget.set(player.roomCameraTarget());
            cameraPanning = false;
            saveRoom();
            openHealer(false, level.beginPreBossHealerMeeting());
            return;
        }
        level.keepPickups();
        remember();
        travelTo(LEVEL_NAMES.indexOf(metHealerLevel), LevelFacts.load(assets, metHealerLevel).healerRoomName(), true);
    }

    private void openHealer(boolean paid, boolean returning) { openHealer(paid, returning, false); }

    /** {@code resumed}: the meeting goes on after the fireballs were bought in it, with no greeting again (D304). */
    private void openHealer(boolean paid, boolean returning, boolean resumed) {
        metHealerLevel = level.name;
        metHealerPrice = level.coinPrice();
        healer = new HealerDialogue(artifacts.hasIngredient(ItemType.BAT),
            artifacts.hasIngredient(ItemType.MUSHROOM),
            level.priceMet(),
            level.canBrew(), paid, returning, firstDeathTold, level.canBuyFireballs(), resumed);
        tell(healer);
        if (healer.tiesThread()) { // the first meeting of a player who has not died ties the thread: the first death is told (D188, #773)
            firstDeathTold = true; // consumed on opening, so a death in the boss fight opens no first-death line
            if (savedProgress != null) savedProgress.setFirstDeathTold(true);
        }
        healer.setInstantText(instantText); // before the first render, not one frame later
        dialogueInput.reset(Gdx.input);
        gameStarted = false;
        uiState = UiState.HEALER;
    }

    private void chooseHealer(HealerDialogue.Choice choice) {
        switch (choice) {
            case RETURN -> {
                if (goBackAcrossLevels()) return;
                player = new Player(assets, this, 0, 0);
                level.returnForCollection(player);
                roomStartCoins = coinsCollected;
                saveRoom();
                timeScale = 1;
                cameraTarget.set(player.roomCameraTarget());
                cameraPanning = false;
                healer = null;
                gamepad.suppressJumpUntilRelease();
                gameStarted = true;
                uiState = UiState.PLAYING;
            }
            case GATHER -> {
                if (healer == null || healer.kind() != HealerDialogue.Kind.BOSS_RETRY) return;
                if (goBackAcrossLevels()) return;
                // #763, D183: the fight lock is lifted and the level is rebuilt as authored, loot and kills kept. The room was
                // rebuilt under the black of the death fade (or after a pit, with none); the hero lands in the first room alike.
                player = new Player(assets, this, 0, 0);
                level.returnAfterBossRetryOffer(player);
                roomStartCoins = coinsCollected;
                saveRoom();
                timeScale = 1;
                if (deathFade.dark()) player.arriveUnderThread(); else player.arriveAfterReset();
                cameraTarget.set(player.roomCameraTarget());
                cameraPanning = false;
                healer = null;
                gamepad.suppressJumpUntilRelease();
                gameStarted = true;
                uiState = UiState.PLAYING;
            }
            case FIGHT_ON -> {
                if (healer == null || healer.kind() != HealerDialogue.Kind.BOSS_RETRY) return;
                level.refuseBossRetryOffer();
                healer = null;
                player.resetJumpInput();
                gamepad.suppressJumpUntilRelease();
                gameStarted = true;
                uiState = UiState.PLAYING;
            }
            case BREW -> { if (level.brewElixir()) { roomStartCoins = coinsCollected; openHealer(true, false); } }
            case FIREBALLS -> {
                if (healer == null || !level.buyFireballs()) return;
                roomStartCoins = coinsCollected;
                // A paid scene stays as it is (the hand-over is not played again) and only loses the offer; otherwise the meeting goes on from what the
                // coins left can still do, with no greeting again, since they may no longer pay for the elixir (D304).
                if (healer.paid()) healer.boughtFireballs(); else openHealer(false, true, true);
            }
            case CONTINUE -> {
                if (healer == null) return;
                switch (healer.kind()) {
                    case VICTORY, TUTORIAL_END -> completeLevel();
                    case TALE_FAIRY, TALE_WITCH, TALE_FIRE, TALE_DEN, TALE_TABLET, FIRST_DEATH -> {
                        // The healer's gift arrives at his shoulder with a twinkle once, as the fairy piece closes (D82);
                        // closing any other piece leaves her as she is.
                        if (healer.kind() == HealerDialogue.Kind.TALE_FAIRY) level.fairy().arrive();
                        healer = null;
                        player.resetJumpInput();
                        gamepad.suppressJumpUntilRelease();
                        gameStarted = true;
                        uiState = UiState.PLAYING;
                    }
                    case PRE_BOSS -> { }
                    case BOSS_RETRY -> { } // its choices are GATHER and FIGHT_ON, never CONTINUE
                }
            }
            case FIGHT -> {
                level.commitBossEncounter();
                healer = null;
                gamepad.suppressJumpUntilRelease();
                gameStarted = true;
                uiState = UiState.PLAYING;
                roomFade.start();
            }
        }
    }

    private Rectangle visibleWorldRect(Rectangle out) {
        out.set(cameraTarget.x, cameraTarget.y, LOGICAL_W, LOGICAL_H);
        return out;
    }

    @Override
    public void resize(int width, int height) {
        applyLayout(width, height);
    }

    private void applyLayout(int width, int height) {
        // Portrait phones: picture pinned to the top, the strip below it belongs to the touch controls (#226).
        touchLayout.setPixelRatio(pageFullscreen != null ? pageFullscreen.pixelRatio() : 1f);
        readSafeInsets();
        touchLayout.setSafeInsets(insetLeft, insetTop, insetRight, insetBottom);
        touchLayout.update(width, height, touchControls != null && touchControls.isAvailable());
        for (Viewport v : new Viewport[]{viewport, uiViewport}) {
            ((PlayfieldViewport) v).follow(touchLayout, width, height, insetLeft, insetTop, insetRight, insetBottom);
        }
    }

    /** Takes the host's cutout insets (D178); true when one differs from what the screen is laid out for. */
    private boolean readSafeInsets() {
        if (pageFullscreen == null) return false;
        int left = pageFullscreen.safeInsetLeft(), top = pageFullscreen.safeInsetTop();
        int right = pageFullscreen.safeInsetRight(), bottom = pageFullscreen.safeInsetBottom();
        if (left == insetLeft && top == insetTop && right == insetRight && bottom == insetBottom) return false;
        insetLeft = left;
        insetTop = top;
        insetRight = right;
        insetBottom = bottom;
        return true;
    }

    /**
     * The system's Back and how a browser's full screen ended (#1250, D335), once per frame: on an Esc it kept for itself, which counts as
     * that press, or on the long hold the pause menu names, whose start has resumed the level.
     */
    private void updateSystemBack(float dt) {
        systemBack.update(dt, gamepad.backHeld());
        if (pageFullscreen == null) return;
        if (pageFullscreen.takeEscape()) systemBack.press();
        if (pageFullscreen.takeHeldEnd()) holdPlay();
    }

    @Override
    public void render() {
        updateAudioKeepAlive();
        // Turning a phone to the other landscape moves the cutout without resizing the window.
        if (readSafeInsets()) applyLayout(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        // Cleared before applying: the mode switch may re-enter render() on desktop.
        if (pendingFullscreenToggle) {
            pendingFullscreenToggle = false;
            applyFullscreenToggle();
        }
        float dt = FrameTime.seconds();
        gamepad.update(leftHanded);
        updateSystemBack(dt);
        UiState stateAtFrameStart = uiState;
        touchControls.update(stateAtFrameStart == UiState.PLAYING, stateAtFrameStart == UiState.PLAYING || stateAtFrameStart == UiState.HEALER,
            stateAtFrameStart == UiState.PAUSED && pauseBook.closing());
        if (stateAtFrameStart != UiState.PLAYING && gamepad.confirm()) {
            gamepad.suppressJumpUntilRelease();
        }

        if (levelLoadDelay > 0) {
            levelLoadDelay -= dt;
            if (levelLoadDelay <= 0) {
                loadLevel();
                beginLevelPlay();
            }
        }

        if (storyScreenActive() && uiState == stateAtFrameStart) updateStory(dt);
        if (uiState == UiState.TALE && stateAtFrameStart == UiState.TALE) updateTale(dt);
        if (uiState == UiState.MAP && stateAtFrameStart == UiState.MAP) updateMap(dt);

        if (uiState == UiState.HEALER && stateAtFrameStart == UiState.HEALER) updateHealer(dt);

        // The level (with the player, enemies, etc.) only runs/shows while
        // actually playing -- the menus and the pause lie on the book (#903, D326) and Loading
        // shows the fog and fireflies, never a live view of the level behind them.
        boolean levelVisible = uiState == UiState.PLAYING;
        boolean menuBackdropActive = menuBackdropActive(levelVisible);
        // Stay silent until the start screen has been dismissed: the click that dismisses it is
        // what lets the browser start the music. Loading is the start of a run, so fade it out.
        boolean musicWanted = menuBackdropActive && uiState != UiState.WEB_START && uiState != UiState.LOADING;

        updatePlay(dt, stateAtFrameStart, levelVisible);

        // A victory exit can open dialogue inside Level.update on this frame.
        levelVisible = uiState == UiState.PLAYING;
        menuBackdropActive = menuBackdropActive(levelVisible);
        menuBackdrop.update(dt);
        if (uiState != turnedTo) bookPage.stopTurn();
        bookPage.update(dt);
        updateMenuMusic(dt, musicWanted);
        handleDevHotkeys();

        // Development hotkeys can replace the player and clear the level here.
        // Re-evaluate presentation ownership before rendering this same frame.
        levelVisible = uiState == UiState.PLAYING;
        menuBackdropActive = menuBackdropActive(levelVisible);

        float shakeX = 0, shakeY = 0;
        if (level != null) {
            Vector2 shake = level.cameraShakeOffset(visibleWorldRect(reusableShakeView)); // read at once, never kept
            shakeX = shake.x;
            shakeY = shake.y;
        }
        camera.position.set(cameraTarget.x + LOGICAL_W / 2f + shakeX, cameraTarget.y + LOGICAL_H / 2f + shakeY, 0);
        camera.update();

        // The book lies on black. The Loading screen's backdrop is a dark scene so the fog and fireflies stand out; gameplay shows
        // the level's background (D92).
        float[] clear;
        if (storyScreenActive() || uiState == UiState.TALE || uiState == UiState.HEALER || uiState == UiState.PAUSED || onBook()) {
            clear = BLACK_CLEAR;
        } else if (menuBackdropActive) {
            clear = BACKDROP_CLEAR;
        } else {
            clear = worldClear();
        }
        // Black around the picture on every host and screen, the touch strip and side bars included (D357); the scene colour only behind it.
        clearScreen(BLACK_CLEAR);
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
        HdpiUtils.glScissor(uiViewport.getScreenX(), uiViewport.getScreenY(), uiViewport.getScreenWidth(), uiViewport.getScreenHeight());
        clearScreen(clear);
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);

        RippleEffect ripple = levelVisible && level != null ? level.activeRipple() : null;
        boolean videoScene = videoScene(); // #905: with every mode off this is false and the frame is drawn as it always was
        boolean backdropInScene = videoScene && (menuBackdropActive || uiState == UiState.MAP); // the picture behind a menu, and the map, are part of what the video mode filters
        bookInScene = backdropInScene && onBook();
        if (uiState == UiState.PAUSED) {
            renderPausePage();
        } else if (ripple != null || backdropInScene || videoScene && levelVisible && level != null) {
            renderPostProcessedScene(ripple, backdropInScene);
        } else if (levelVisible && level != null) {
            renderWorld();
        }

        // The hint anchor is placed through camera.project: give it the unshaken camera so the label does not wobble.
        if (shakeX != 0 || shakeY != 0) {
            camera.position.set(cameraTarget.x + LOGICAL_W / 2f, cameraTarget.y + LOGICAL_H / 2f, 0);
            camera.update();
        }
        // HUD + overlays draw in fixed logical screen space (not affected by world camera).
        batch.setProjectionMatrix(screenCamera.combined);
        batch.begin();
        float pixels = backBufferPixels();
        ShaderProgram uiFilter = beginVideoUi(uiViewport.getScreenX() * pixels, uiViewport.getScreenY() * pixels);
        String fpsText = debugMode && labelsShown() ? fpsLabel.text(Gdx.graphics.getFramesPerSecond()) : "";
        if (levelVisible) {
            hud.render(batch, level != null ? level.boss() : null,
                level != null && artifacts.bossWeaponDamageMultiplier(level.name) > 1f, player, fpsText);
            flights.render(batch); // over the HUD, under the hint and the touch controls
            if (uiState == UiState.PLAYING && player != null) hud.renderLevelEnd(batch, player); // the salute's count of finds (D274): not in a pause, a menu or a death
            if (uiState == UiState.PLAYING && !roomFade.active() && !deathFade.active() && player != null) hud.renderInteractionHint(batch, player, camera, dt);
            if (uiState == UiState.PLAYING) touchControls.render(batch);
        }
        if (menuBackdropActive && !backdropInScene && !onBook()) {
            menuBackdrop.render(batch);
        }
        // Portrait phones: the strip under the picture always carries the large rotate prompt (D140; in play TouchControls.render draws it with the controls).
        if (touchLayout.portrait() && !(levelVisible && uiState == UiState.PLAYING)) touchControls.renderStrip(batch, false);
        if (levelVisible && roomFade.active()) overlay.panel(batch, 0, 0, LOGICAL_W, LOGICAL_H, roomFade.alpha());
        if (levelVisible && deathFade.active()) overlay.panel(batch, 0, 0, LOGICAL_W, LOGICAL_H, deathFade.alpha());
        boolean deathPageShown = uiState == UiState.PLAYING && deathPage.showing(); // before renderOverlay can change the screen
        if (deathPageShown) deathPage.render(batch); // over the death and its black: it is gone before the hero has control
        overlay.beginFrame();
        renderOverlay(batch, uiState == stateAtFrameStart);
        if (deathPageShown && uiState == UiState.PLAYING && deathPage.wordsShown())
            overlay.pageHeading(Msg.FIFTH_DEATH.t(language), IntroBook.COLUMN_LEFT, FifthDeathPage.WORDS_TOP, IntroBook.COLUMN_WIDTH, BookPage.CHILD_INK);
        if (!fpsText.isEmpty()) overlay.topRight(fpsText, LOGICAL_W - Hud.FPS_RIGHT_MARGIN, Hud.FPS_TOP_MARGIN);
        overlay.flushText(batch);
        if (uiState == UiState.MAP) worldMap.drawCurtain(batch, overlay, mapWalk); // over the names, which are drawn in the pass above
        // The healer panel is opaque, so its pause button is drawn on top of it (the world HUD draws its own).
        if (uiState == UiState.HEALER) touchControls.renderPauseButton(batch);
        if (storyScreenActive() || uiState == UiState.TALE) touchControls.renderExitButton(batch, uiState == UiState.TALE);
        // Overlay text is queued in a Y-up pass; the fade must cover it after that pass.
        if (storyScreenActive()) overlay.panel(batch, 0, 0, LOGICAL_W, LOGICAL_H, intro.alpha());
        renderDevKeys(batch);
        if (uiFilter != null) batch.setShader(null);
        batch.end();
        updateTouchAreas(); // after every change of screen this frame
    }

    /**
     * Gives the host the rectangles of the controls of a running level, and none on any other screen, when they change: with
     * the layout, the hand, the cutout or the screen shown (D178).
     */
    void updateTouchAreas() {
        if (pageFullscreen == null) return;
        int count = uiState == UiState.PLAYING ? touchControls.edgeAreas(touchAreas) : 0;
        boolean changed = count != givenTouchAreaCount;
        for (int i = 0; i < count * DisplayControl.RECT_VALUES; i++) {
            changed |= touchAreas[i] != givenTouchAreas[i];
            givenTouchAreas[i] = touchAreas[i];
        }
        if (!changed) return;
        givenTouchAreaCount = count;
        pageFullscreen.setTouchAreas(givenTouchAreas, count);
    }

    /**
     * One frame of gameplay, as render() runs it before drawing: effects age, a pending pit reset rebuilds the room,
     * then the death fade, the room fade or the level advances. Separate so the death-to-control test drives this very
     * code (KimeriaGameDeathTimingTest, #341).
     */
    private void updatePlay(float frameSeconds, UiState stateAtFrameStart, boolean levelVisible) {
        // A stall (a dragged window, a hidden tab, sleep) arrives as one long frame: nothing in play may outrun the hero (D160).
        float dt = Math.min(frameSeconds, MAX_PLAY_STEP);
        if (away) holdPlay(); // a level that became ready while the player was away starts paused (D164)
        // Age existing effects before combat/reset creates new ones: a slow frame must not
        // consume a newly landed hit's entire flash before it has been rendered once.
        if (levelVisible && level != null && gameStarted && !roomFade.active() && !deathFade.dark()
            && stateAtFrameStart != UiState.HEALER) level.updatePresentation(dt);
        if (roomResetPending && uiState == UiState.PLAYING) {
            rebuildRoom(false);
        }
        if (threadPending && uiState == UiState.PLAYING && level != null && gameStarted && !roomFade.active() && !deathFade.active()) {
            threadPending = false;
            if (threadDue()) { threadPull = true; flights.clear(); deathFade.start(); } // the pull: the black of a death, no blow
        }
        if (levelVisible && level != null && gameStarted && stateAtFrameStart != UiState.HEALER) {
            if (deathFade.dark()) {
                // After black the rebuilt room waits, as in a room transition, while the hero lands.
                if (escapePressed() || gamepad.pausePressed() || touchControls.pausePressed()) togglePause();
                else {
                    player.advanceLanding(dt);
                    deathFade.update(dt, rebuildUnderBlack);
                }
            } else if (deathFade.active()) {
                // Before black the world keeps its slow motion, so the cause of death and the thread stay live.
                if (!threadPull) level.update(dt * timeScale); // the thread's pull is no blow: the world waits while the black comes
                if (gameStarted) deathFade.update(dt, rebuildUnderBlack);
            } else if (roomFade.active()) {
                if (escapePressed() || gamepad.pausePressed() || touchControls.pausePressed()) togglePause();
                else {
                    level.updateRoomChange(dt); // the portal and the ripple play while the rest of the world is held (#553)
                    roomFade.update(dt, this::enterNextRoom);
                }
            } else {
                level.update(dt * timeScale);
                flights.update(dt); // real time, not the assist's time scale; a paused game never reaches this line
                if (gameStarted) advanceCameraPan(dt);
                if (gameStarted && !roomResetPending && level.denDropDue()) dropIntoDen();
                else if (gameStarted && !roomResetPending && level.atDoor()) {
                    player.resetJumpInput();
                    level.clearCameraEffects();
                    level.beginLeaving();
                    flights.clear();
                    roomFade.start(RoomRippleFx.LEAVE_HOLD_SECONDS); // a clear pause so the ripple can play; input is ignored, held keys are kept
                }
            }
        }
        if (uiState == UiState.PAUSED && pauseBook.update(dt)) giveControlBack(); // drawn whole in this frame, played from the next
        if (uiState == UiState.PLAYING && gameStarted && deathPage.active()) {
            // The child's page keeps real time with the death it covers (a paused game holds it), and never outlasts it.
            if (deathPage.update(dt) && playSounds()) playSound("page");
            if (player != null && player.respawnPhase() == Player.RespawnPhase.NONE) deathPage.cancel();
        }
    }

    /** Whether the screen is a menu in the book: the closed one on the web start screen, else a page of the open one (#903). */
    private boolean onBook() {
        return switch (uiState) {
            case WEB_START, MAIN_MENU, CONFIRM_NEW_GAME, ABOUT, OPTIONS, VIDEO, AUDIO, CONTROLS, ASSIST, MAP -> true;
            case INTRO, ENDING, LOADING, PLAYING, HEALER, PAUSED, TALE -> false;
        };
    }

    /**
     * A menu or Loading: no level, story, conversation or reader of the tale. The menus lie on the book ({@link #onBook}, #903), so
     * the fog and fireflies are drawn while a level loads.
     */
    private boolean menuBackdropActive(boolean levelVisible) {
        return !levelVisible && !storyScreenActive() && uiState != UiState.HEALER && uiState != UiState.TALE && uiState != UiState.MAP
            && uiState != UiState.PAUSED;
    }

    /**
     * Whether this frame draws the scene through the buffer for a video mode (#905). A driver that rejects the shader draws without the
     * mode instead of failing on every start with the saved choice.
     */
    boolean videoScene() {
        return VideoFilter.active() && Shaders.tryLoad("screen_effects.frag") != null;
    }

    /**
     * Gives the open batch the text and HUD part of the video mode (#905), or returns null and leaves it alone while nothing applies to
     * text. {@code originX} and {@code originY} are where the picture's lower-left corner lies in the pixels of the target being drawn to.
     */
    ShaderProgram beginVideoUi(float originX, float originY) {
        ShaderProgram filter = VideoFilter.filtersText() ? Shaders.tryLoad("ui_filter.frag") : null;
        if (filter == null) return null;
        batch.setShader(filter);
        VideoFilter.applyUi(filter, originX, originY, uiViewport.getScreenWidth() * backBufferPixels() / LOGICAL_W);
        return filter;
    }

    /** Backbuffer pixels per window pixel (2 on a high-density screen). */
    private static float backBufferPixels() {
        return Gdx.graphics.getBackBufferWidth() / (float) Math.max(1, Gdx.graphics.getWidth());
    }

    /**
     * The picture behind a menu on its own, for the scene buffer of a video mode (#905): the book on a menu page (#903) with the leaf
     * in flight, else the fog and fireflies. The rows and words on it are drawn in the UI pass and follow the text treatment.
     */
    private void renderMenuBackdrop() {
        batch.setProjectionMatrix(screenCamera.combined);
        batch.begin();
        if (!onBook()) menuBackdrop.render(batch);
        else if (uiState == UiState.MAP) worldMap.draw(batch, mapWalk);
        else if (uiState != UiState.WEB_START) {
            bookPage.draw(batch);
            if (pageTurning()) bookPage.drawTurn(batch);
        }
        else if (bookCover != null) bookCover.draw(batch);
        batch.end();
    }

    /** Whether the FPS counter and the level and room label may show: not over a fade (a pause shows no fade), a story, the tale or a conversation. */
    private boolean labelsShown() {
        return (uiState == UiState.PAUSED || !roomFade.active()) && !storyScreenActive() && uiState != UiState.TALE && uiState != UiState.MAP && uiState != UiState.HEALER && !pausedHealer
            && !(uiState == UiState.PLAYING && deathPage.showing());
    }

    /**
     * The level and room label of this frame, or empty. It is not debug-only (#869): drawn in every build wherever the FPS counter would be, and
     * over a paused conversation too, with the scene's name (#1252).
     */
    private String roomLabelText() {
        if (uiState == UiState.PAUSED && pausedHealer) return sceneCodeText();
        if (level == null || uiState != UiState.PLAYING && uiState != UiState.PAUSED || !labelsShown()) return "";
        return currentRoomLabel();
    }

    private String currentRoomLabel() {
        return roomLabel.text(level.name, level.currentRoomNumber(), level.inSideRoom());
    }

    /**
     * The location code of the scene on the book (#1222, extends D208), so that a player can say which one they mean: a healer scene and a chapter
     * carry their room's label and the scene's name, the opening and the ending a fixed code. It stays the same from the first page to the last.
     */
    private String sceneCodeText() {
        if (uiState == UiState.ENDING) return RoomLabel.ENDING;
        if (uiState == UiState.INTRO && !chapterBook) return RoomLabel.OPENING;
        return roomLabel.scene(currentRoomLabel(), chapterBook ? RoomLabel.CHAPTER : healer.sceneCode());
    }

    /** The scene's code under the book, between its arrows, where the room label stands in play. */
    private void queueSceneCode() {
        overlay.topCenter(sceneCodeText(), LOGICAL_W / 2f, Hud.ROOM_LABEL_TOP);
    }

    /** Render only: the paused background must not poll input or advance its text. */
    private void renderHealerScene() {
        batch.setProjectionMatrix(screenCamera.combined);
        batch.begin();
        overlay.beginFrame();
        healerView.render(batch, overlay, healer, language, level, artifacts);
        overlay.flushText(batch);
        batch.end();
    }

    private void updateHealer(float dt) {
        boolean fresh = dialogueInput.skipPressed(Gdx.input);
        if (justReturned) return; // the press that brought the player back answers nothing; its keys count as held (D164)
        if (dialogueInput.keyPressed(Input.Keys.ESCAPE) || systemBackPressed() || gamepad.pausePressed() || touchControls.pausePressed()) { // the pad's Start too (D198)
            pausedHealer = true;
            uiState = UiState.PAUSED;
            pauseBook.open(instantText);
            return;
        }
        healer.setInstantText(instantText);
        healer.update(dt);
        healerView.update(dt, healer); // the flights of this screen (D132): cosmetic, real time, frozen with the pause
        String flightSound = healerView.takeSound();
        if (flightSound != null && playSounds) playSound(flightSound);
        boolean up = dialogueInput.keyPressed(Input.Keys.UP) || dialogueInput.keyPressed(Input.Keys.W)
            || dialogueInput.keyPressed(Input.Keys.A) || dialogueInput.keyPressed(Input.Keys.LEFT)
            || gamepad.menuUp() || gamepad.menuLeft();
        boolean down = dialogueInput.keyPressed(Input.Keys.DOWN) || dialogueInput.keyPressed(Input.Keys.S)
            || dialogueInput.keyPressed(Input.Keys.D) || dialogueInput.keyPressed(Input.Keys.RIGHT)
            || gamepad.menuDown() || gamepad.menuRight();
        boolean confirm = dialogueInput.keyPressed(Input.Keys.ENTER) || dialogueInput.keyPressed(Input.Keys.SPACE)
            || dialogueInput.keyPressed(leftHanded ? Input.Keys.Z : Input.Keys.J)
            || dialogueInput.keyPressed(leftHanded ? Input.Keys.X : Input.Keys.K)
            || dialogueInput.keyPressed(leftHanded ? Input.Keys.C : Input.Keys.L)
            || gamepad.confirm() || gamepad.actionPressed() || gamepad.shootPressed();
        Vector2 mouse = mouseLogical();
        // Back (#797, D196): Backspace, the pad's B, a tap on the lower left; one path with the advance, which it never also triggers.
        boolean back = dialogueInput.keyPressed(Input.Keys.BACKSPACE) || gamepad.back()
            || !healer.choosing() && (dialogueInput.keyPressed(Input.Keys.LEFT) || gamepad.menuLeft()) // at the choices Left moves the choice
            || dialogueInput.touchPressed() && healerView.backAt(mouse);
        HealerDialogue.Choice choice = healer.interact(language,
            fresh || gamepad.anyButtonPressed() || up || down,
            up ? -1 : down ? 1 : 0, confirm,
            dialogueInput.touchPressed() ? healerView.choiceAt(mouse, healer.choices().size()) : -1, back);
        if (choice != null) chooseHealer(choice);
    }

    /** The flat colour behind the world (D92): the loaded level's map {@code background}, or the default before one loads. */
    private float[] worldClear() { return level != null ? level.backgroundRgb() : WORLD_CLEAR; }

    private static void clearScreen(float[] rgb) {
        Gdx.gl.glClearColor(rgb[0], rgb[1], rgb[RGB_BLUE], 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
    }

    private void renderWorld() {
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        level.render(batch, visibleWorldRect(reusableVisibleRect));
        batch.end();

        if (debugDraw) {
            shapeRenderer.setProjectionMatrix(camera.combined);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            level.renderDebug(shapeRenderer);
            shapeRenderer.end();
        }
    }

    /**
     * The pause (D326): the open book, with the paused frame on its way to the left leaf or lying there as an ink drawing
     * ({@link PauseBook}). The frame is drawn into the scene buffer without the HUD, and the buffer's alpha, which nothing else reads,
     * marks the hero, who keeps his colours. A video mode (#905) filters the whole page as it does a menu's; the rows are written in
     * the UI pass.
     */
    void renderPausePage() {
        sceneBuffer = fitted(sceneBuffer);
        beginBuffer(sceneBuffer, pausedHealer ? BLACK_CLEAR : worldClear());
        if (pausedHealer) renderHealerScene();
        else if (level != null) renderWorld();
        markHero();
        endBuffer(sceneBuffer);

        boolean filtered = videoScene();
        if (filtered) {
            pageBuffer = fitted(pageBuffer);
            beginBuffer(pageBuffer, BLACK_CLEAR);
        }
        Texture frame = sceneBuffer.getColorBufferTexture();
        frame.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); // one sample between four art pixels is their mean
        float heroX = player == null ? LOGICAL_W / 2f : player.centerX() - cameraTarget.x;
        float heroY = player == null ? LOGICAL_H / 2f : player.centerY() - cameraTarget.y;
        batch.setProjectionMatrix(screenCamera.combined);
        batch.begin();
        bookPage.draw(batch);
        pauseBook.draw(batch, Shaders.tryLoad("pause_ink.frag"), frame, heroX, heroY, pausedHealer,
            pausedHealer ? 0f : Math.max(roomFade.alpha(), deathFade.alpha()));
        batch.end();
        frame.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        if (filtered) {
            endBuffer(pageBuffer);
            drawBuffer(pageBuffer, null);
        }
    }

    /** Writes 1 into the scene buffer's alpha where the hero is drawn and 0 everywhere else; its colours stay. */
    private void markHero() {
        Gdx.gl.glColorMask(false, false, false, true);
        Gdx.gl.glClearColor(0f, 0f, 0f, 0f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(pausedHealer ? screenCamera.combined : camera.combined);
        batch.begin();
        if (pausedHealer) healerView.renderHero(batch, healer);
        else if (level != null) level.renderHero(batch);
        batch.end();
        Gdx.gl.glColorMask(true, true, true, true);
    }

    /**
     * Draws the current background (the world, or the picture behind a menu) into an offscreen buffer
     * and blits it to the screen through
     * {@code screen_effects.frag}, which applies the coin ripple's
     * scene distortion. The HUD and the menus' words
     * draw afterwards in the regular UI pass, so the ripple leaves them crisp. A video mode (#905) takes this pass
     * too, with the picture behind the menu as the scene on menu screens. Only frames with a live effect or video mode pay for the extra pass;
     * otherwise the world renders straight to the screen.
     *
     * @param ripple the ripple to distort the scene with, or null for none
     */
    void renderPostProcessedScene(RippleEffect ripple, boolean backdrop) {
        sceneBuffer = fitted(sceneBuffer);
        beginBuffer(sceneBuffer, !backdrop ? worldClear() : onBook() ? BLACK_CLEAR : BACKDROP_CLEAR);
        if (backdrop) renderMenuBackdrop();
        else renderWorld();
        endBuffer(sceneBuffer);
        drawBuffer(sceneBuffer, ripple);
    }

    private static void beginBuffer(FrameBuffer buffer, float[] clear) {
        buffer.begin();
        clearScreen(clear);
    }

    private void endBuffer(FrameBuffer buffer) {
        buffer.end(); // resets the GL viewport to the whole window
        uiViewport.apply();
    }

    /** Draws a filled buffer over the screen through {@code screen_effects.frag}. */
    private void drawBuffer(FrameBuffer buffer, RippleEffect ripple) {
        // A driver that rejects the shader gets the plain picture: taking a coin must not end the game.
        ShaderProgram shader = Shaders.tryLoad("screen_effects.frag");
        batch.setProjectionMatrix(screenCamera.combined);
        batch.disableBlending(); // straight copy: the buffer's alpha is not meaningful
        batch.begin();
        if (shader != null) {
            batch.setShader(shader);
            // The shader is shared by the ripple and the video modes, so every uniform is set on every frame.
            if (ripple != null) {
                ripple.apply(shader, cameraTarget.x, cameraTarget.y, LOGICAL_W, LOGICAL_H);
            } else {
                RippleEffect.disable(shader);
            }
            VideoFilter.applyScene(shader, buffer.getWidth(), buffer.getHeight());
        }
        // The buffer is filled by the same Y-down camera as the screen, so its
        // (bottom-up) texture already lands the right way up here -- no flip.
        batch.draw(buffer.getColorBufferTexture(), 0, 0, LOGICAL_W, LOGICAL_H);
        batch.setShader(null);
        batch.end();
        batch.enableBlending();
    }

    /** {@code buffer} if it matches the on-screen game area in backbuffer pixels, else a new one in its place. */
    private FrameBuffer fitted(FrameBuffer buffer) {
        float hdpi = backBufferPixels();
        int w = Math.max(1, Math.round(uiViewport.getScreenWidth() * hdpi));
        int h = Math.max(1, Math.round(uiViewport.getScreenHeight() * hdpi));
        if (buffer != null && buffer.getWidth() == w && buffer.getHeight() == h) return buffer;
        if (buffer != null) buffer.dispose();
        return new PixmapBackedFrameBuffer(w, h);
    }

    /**
     * A {@link FrameBuffer} whose color texture is allocated from a blank {@link Pixmap}.
     * The stock buffer allocates it with {@code glTexImage2D(..., null)}, which the
     * gdx-teavm web backend's dev (non-obfuscated) build crashes on
     * ({@code ArrayBufferView is not defined}); uploading a pixmap takes the same path
     * as every other texture and works on all backends.
     */
    private static final class PixmapBackedFrameBuffer extends FrameBuffer {
        PixmapBackedFrameBuffer(int width, int height) {
            super(Pixmap.Format.RGBA8888, width, height, false);
        }

        @Override
        protected Texture createTexture(FrameBufferTextureAttachmentSpec attachmentSpec) {
            // Runs from the super constructor, so read the size from the builder, not from fields.
            Pixmap blank = new Pixmap(bufferBuilder.width, bufferBuilder.height, Pixmap.Format.RGBA8888);
            Texture texture = new Texture(new PixmapTextureData(blank, null, false, true));
            texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            texture.setWrap(Texture.TextureWrap.ClampToEdge, Texture.TextureWrap.ClampToEdge);
            return texture;
        }
    }

    private void updateIntroMusic() {
        float volume = playMusic ? musicGain * intro.volume() : 0f;
        introMusic.setVolume(volume);
        if (volume > 0f && !introMusicPlaying) {
            introMusic.play();
            introMusicPlaying = true;
        } else if (volume <= 0f && introMusicPlaying) {
            introMusic.stop();
            introMusicPlaying = false;
        }
    }

    private void updateMenuMusic(float dt, boolean want) {
        musicVolumeTarget = (want && playMusic) ? musicGain : 0f;
        if (!playMusic) musicVolume = 0f; // a switched-off channel is silent at once, with no fade (#494)
        if (musicVolume < musicVolumeTarget) {
            musicVolume = Math.min(musicVolumeTarget, musicVolume + (1f / MUSIC_FADE_IN) * dt);
        } else if (musicVolume > musicVolumeTarget) {
            musicVolume = Math.max(musicVolumeTarget, musicVolume - (1f / MUSIC_FADE_OUT) * dt);
        }
        if (musicVolume > 0f && !menuMusicPlaying) {
            menuMusic.play();
            menuMusicPlaying = true;
        }
        if (musicVolume <= 0f && menuMusicPlaying) {
            menuMusic.stop();
            menuMusicPlaying = false;
        }
        menuMusic.setVolume(musicVolume);
    }

    /** A browser must not also act on the debug keys (F5 reloads the page). */
    void catchDevKeys() {
        if (!debugMode) return;
        for (DevKey key : DevKey.ALL) Gdx.input.setCatchKey(key.code, true);
    }

    /** The debug keys of {@link DevKey}, in debug mode only. */
    private void handleDevHotkeys() {
        if (!debugMode) return;
        for (DevKey key : DevKey.ALL) if (Gdx.input.isKeyJustPressed(key.code)) onDevKey(key);
    }

    /**
     * The video modes (#905) step on any screen but Video, whose rows show the saved choice, and are never saved; effects, level,
     * checkpoint and room are for play alone.
     */
    private void onDevKey(DevKey key) {
        boolean steps = uiState != UiState.VIDEO, play = uiState == UiState.PLAYING && level != null;
        switch (key) {
            case LIST -> devKeysShown = !devKeysShown;
            case COLLIDERS -> debugDraw = !debugDraw;
            case INVULNERABLE -> invulnerable = !invulnerable;
            case VIDEO_PALETTE -> { if (steps) stepVideoPalette(); }
            case VIDEO_CRT -> { if (steps) stepVideoCrt(); }
            case VIDEO_TEXT -> { if (steps) stepVideoText(); }
            case EFFECTS -> { if (play) showDevEffects(); }
            case NEXT_LEVEL -> { if (play) loadNextLevel(); }
            case CHECKPOINT -> { if (play && player != null) player.debugTriggerCheckpoint(); }
            case NEXT_ROOM -> { if (play) startNextRoom(); }
            default -> throw new IllegalStateException("No action for the debug key " + key);
        }
    }

    private void showDevEffects() {
        float cx = player.centerX(), cy = player.centerY();
        level.queueSpawn(new ShockwaveEffect(cx, cy, DEV_WAVE_SECONDS, DEV_WAVE_RADIUS, DEV_WAVE_THICKNESS));
        level.queueSpawn(new RippleEffect(cx, cy, RippleEffect.COIN_SECONDS, RippleEffect.COIN_RADIUS, RippleEffect.COIN_STRENGTH, RippleEffect.COIN_FREQUENCY, RippleEffect.COIN_DECAY));
    }

    private void startNextRoom() {
        if (!level.hasNextRoom() || roomFade.active() || !player.canFight()) return;
        player.resetJumpInput();
        level.clearCameraEffects();
        roomFade.start();
    }

    /** The list of the debug keys over whatever screen is shown (#1291); only debug mode can switch it on. */
    void renderDevKeys(Batch batch) {
        if (!devKeysShown) return;
        float top = DevKeyList.TOP;
        if (uiState == UiState.PLAYING && level != null)
            top = hud.clearOfHints(level.boss() != null ? DevKeyList.BOSS_TOP : DevKeyList.TOP, DevKeyList.HEIGHT);
        devKeyList.render(batch, overlay, top, debugDraw, invulnerable);
    }

    /** The mouse in logical screen space, in a reused vector: read it at once, never keep it. */
    private Vector2 mouseLogical() {
        mouse.set(Gdx.input.getX(), Gdx.input.getY());
        uiViewport.unproject(mouse);
        return mouse;
    }

    /**
     * One frame of the screens drawn over the world, as {@link #render} runs it between {@code Overlay.beginFrame} and
     * {@code flushText}; separate so the budget test measures this very code (#464). A menu frame allocates nothing.
     *
     * @param acceptActions false on the frame the UI state changed under us (e.g. Esc paused
     *                      the game in {@code Player}), so that same keypress can't also
     *                      activate the pause menu's Back/Resume
     */
    void renderOverlay(Batch batch, boolean acceptActions) {
        // The last reader of the return frame ends it. The pause menu takes no input while the player is away or on that frame (D164).
        // Nor while the drawing becomes the room again (D326).
        boolean held = uiState == UiState.PAUSED && (away || justReturned || pauseBook.closing());
        justReturned = false;
        if (uiState == UiState.HEALER) {
            healerView.render(batch, overlay, healer, language, level, artifacts);
            queueSceneCode();
            return;
        }
        if (storyScreenActive()) {
            intro.render(batch, overlay);
            queueSceneCode();
            return;
        }
        if (uiState == UiState.TALE) {
            tale.render(batch, overlay);
            queueTaleExitKey();
            return;
        }
        if (uiState == UiState.MAP) {
            if (!bookInScene) worldMap.draw(batch, mapWalk); // in a video mode it is already part of the scene
            worldMap.queueNames(overlay);
            return;
        }
        // The level and room label, at the foot of the screen in play and in the pause (#1252): players type their notes while paused.
        String roomText = roomLabelText();
        if (!roomText.isEmpty()) overlay.topCenter(roomText, LOGICAL_W / 2f, Hud.ROOM_LABEL_TOP);
        Vector2 mouse = mouseLogical();
        boolean clicked = Gdx.input.justTouched();
        // Up/down (and Tab/Shift+Tab) move along the rows; left/right cross to the other leaf
        // on the pages written on both, and never change a value (D217).
        boolean webStart = uiState == UiState.WEB_START;
        boolean navUp = Gdx.input.isKeyJustPressed(Input.Keys.UP)
            || (Gdx.input.isKeyJustPressed(Input.Keys.TAB) && Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT))
            || gamepad.menuUp();
        boolean navDown = Gdx.input.isKeyJustPressed(Input.Keys.DOWN)
            || (Gdx.input.isKeyJustPressed(Input.Keys.TAB) && !Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT))
            || gamepad.menuDown();
        boolean navLeft = Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || gamepad.menuLeft();
        boolean navRight = Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || gamepad.menuRight();
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
            || gamepad.confirm();
        boolean back = escapePressed() || gamepad.back()
            || (uiState == UiState.PAUSED && gamepad.pausePressed());
        if (webStart) {
            // Only mouse/touch/keyboard count as a user gesture for browser autoplay rules; a
            // gamepad button press does not, so it must not dismiss the start screen.
            confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
            back = false;
            navUp = false;
            navDown = false;
        }
        if (!acceptActions) {
            confirm = false;
            back = false;
        }
        if (held) {
            confirm = back = clicked = navUp = navDown = navLeft = navRight = false;
            overlay.restPointer(mouse); // a cursor moved meanwhile counts as resting: it takes the selection only when it moves again
        }

        Menu menu = switch (uiState) {
            case WEB_START -> webStartMenu;
            default -> bookMenu(uiState);
        };
        if (uiState == UiState.LOADING) {
            overlay.panel(batch, 0, 0, LOGICAL_W, LOGICAL_H, MENU_TINT_ALPHA);
            overlay.title(Msg.LOADING.t(language), LOGICAL_W / 2f, LOGICAL_H / 2f - LOADING_TITLE_LIFT);
            return;
        }
        if (menu == null) return;

        if (navUp || navDown) {
            if (navUp) menu.moveSelection(-1);
            if (navDown) menu.moveSelection(1);
            playHoverSound();
        }
        Runnable onHover = hoverSound, onActivate = clickSound;

        float cx = LOGICAL_W / 2f;
        if (webStart) {
            if (bookCover != null && !bookInScene) bookCover.draw(batch);
            overlay.pageHeading(Msg.TITLE.t(language), cx - BookCover.TITLE_WIDTH / 2f, BookCover.TITLE_TOP, BookCover.TITLE_WIDTH, BookCover.GILT);
            overlay.title(Msg.PLAY.t(language), cx, BookCover.PLAY_TOP);
            overlay.startOnCover(menu, mouse, clicked, confirm, onActivate);
            return; // no menu hint: it mentions gamepad/Esc controls that do nothing here
        }
        // Read before a row's action can change the screen. While the drawing moves, the page is uncovered from its right edge on, and a
        // finger still on its way to a button of the game presses no row; keys and the pad do (D326).
        boolean uncovering = uiState == UiState.PAUSED && !pauseBook.still();
        if (uncovering) {
            clicked = false;
            overlay.flushText(batch); // the room label stands still while the page is uncovered
            overlay.clip(batch, pauseBook.right(pausedHealer), LOGICAL_W);
        }
        drawBookMenu(batch, menu, mouse, clicked, confirm, back, navLeft, navRight, onHover, onActivate);

        boolean escapeHeld = pageFullscreen != null && pageFullscreen.holdsEscape();
        Msg hint = menuHint(touchControls.isAvailable(), gamepad.isConnected(), escapeHeld);
        if (hint != null) {
            String keys = hint.t(language);
            float middle = escapeHeld ? BookPage.LONG_KEYS_X : cx;
            float bottom = roomText.isEmpty() ? LOGICAL_H - Overlay.HINT_BOTTOM_MARGIN : Hud.ROOM_LABEL_TOP - HINT_LABEL_GAP;
            overlay.hint(keys, middle, bottom - overlay.hintHeight(keys, middle), Overlay.HINT_GREY);
        }
        if (uncovering) overlay.endClip(batch);
    }

    /** The main menu, its sub-pages and the pause menu (D326) in the open book (#903, D217). While a leaf turns, the page under it answers already. */
    private void drawBookMenu(Batch batch, Menu menu, Vector2 mouse, boolean clicked, boolean confirm, boolean back,
                              boolean navLeft, boolean navRight, Runnable onHover, Runnable onActivate) {
        boolean turning = pageTurning();
        if (!bookInScene && uiState != UiState.PAUSED) bookPage.draw(batch); // a pause's book is drawn with the drawing on it
        PageRows rows = placeRows(uiState, menu);
        if (navLeft || navRight) {
            int across = overlay.acrossLeaf(menu, rows.firstRows, rows.firstX, rows.firstTop, rows.columnX, rows.top, rows.rowH, navRight);
            if (across != menu.selected) {
                menu.selected = across;
                playHoverSound();
            }
        }
        if (turning) {
            drawTurningPages(batch);
            rows = placeRows(uiState, menu);
            overlay.pageRowsInput(menu, rows.firstRows, rows.firstX, rows.firstTop, rows.columnX, rows.top, rows.rowH,
                mouse, clicked, confirm, back, onHover, onActivate);
            return;
        }
        drawPageWords(batch, uiState, menu);
        overlay.pageRows(batch, menu, rows.firstRows, rows.firstX, rows.firstTop, rows.columnX, rows.top, rows.rowH,
            mouse, clicked, confirm, back, onHover, onActivate);
    }

    /** Whether a leaf is in the air between two menu pages. */
    private boolean pageTurning() {
        return uiState == turnedTo && bookMenu(turnedFrom) != null && bookPage.turning();
    }

    /** The leaf between two pages of the menus, with the words of both ({@link Overlay#turnPages}). */
    private void drawTurningPages(Batch batch) {
        boolean back = bookPage.turningBack();
        UiState earlier = back ? uiState : turnedFrom, later = back ? turnedFrom : uiState;
        // In the scene buffer the leaf is already drawn with the book under it (renderMenuBackdrop): only its words are left.
        overlay.turnPages(batch, bookInScene ? null : bookPage.book(), bookPage.flight(), earlier.ordinal(), later.ordinal(), menuPage);
    }

    /** Everything written on the menu page of the {@link UiState} with ordinal {@code screen}, its rows as they stand. */
    private void drawMenuPage(Batch batch, int screen) {
        UiState page = SCREENS[screen];
        Menu menu = bookMenu(page);
        drawPageWords(batch, page, menu);
        PageRows rows = placeRows(page, menu);
        overlay.drawRows(batch, menu, rows.firstRows, rows.firstX, rows.firstTop, rows.columnX, rows.top, rows.rowH);
    }

    /** The menu written on a page of the open book; null for every other screen. */
    private Menu bookMenu(UiState page) {
        if (page == null) return null;
        return switch (page) {
            case MAIN_MENU -> mainMenu;
            case CONFIRM_NEW_GAME -> confirmNewGameMenu;
            case ABOUT -> aboutMenu;
            case OPTIONS -> optionsMenu;
            case VIDEO -> videoMenu;
            case AUDIO -> audioMenu;
            case CONTROLS -> controlsMenu;
            case ASSIST -> assistMenu;
            case PAUSED -> pauseMenu;
            case WEB_START, INTRO, ENDING, LOADING, PLAYING, HEALER, TALE, MAP -> null;
        };
    }

    /**
     * Where the rows of {@code page} stand: on the right leaf, the first ones apart from the others on the pages written on both.
     * The one instance is filled again by every call.
     */
    private PageRows placeRows(UiState page, Menu menu) {
        PageRows rows = pageRows;
        rows.rowH = BookPage.ROW_H;
        rows.firstRows = 0;
        rows.firstX = BookPage.LEFT;
        rows.firstTop = 0f;
        rows.columnX = BookPage.RIGHT;
        switch (page) {
            case ABOUT -> {
                rows.rowH = BookPage.ROW_FOOT_H;
                rows.top = BookPage.ABOUT_BACK_TOP;
            }
            case CONTROLS -> {
                rows.firstRows = 1; // the setting at the foot of the left leaf, Back at the foot of the right one (#1215)
                rows.firstTop = ControlsView.ROWS_TOP;
                rows.rowH = BookPage.ROW_FOOT_H;
                rows.top = ControlsView.BACK_TOP;
            }
            case OPTIONS -> {
                rows.rowH = BookPage.ROW_TIGHT_H;
                rows.top = centredRowsTop(menu, rows.rowH);
            }
            case VIDEO, ASSIST -> {
                rows.firstRows = BookPage.SPREAD_LEFT_ROWS;
                rows.firstTop = rows.top = BookPage.SPREAD_ROWS_TOP;
            }
            default -> rows.top = centredRowsTop(menu, rows.rowH);
        }
        return rows;
    }

    /** Everything on a page but its rows: the heading and the words; About and Controls use both leaves for them. */
    private void drawPageWords(Batch batch, UiState page, Menu menu) {
        switch (page) {
            case MAIN_MENU -> {
                overlay.pageHeading(Msg.TITLE.t(language), BookPage.LEFT, BookPage.TITLE_TOP, BookPage.WIDTH, BookPage.INK);
                arms.draw(batch, KimeriaArms.LIT, MENU_ARMS_X, MENU_ARMS_TOP, MENU_ARMS_SCALE);
            }
            case ABOUT -> {
                drawHeading(menu);
                float y = pageParagraph(Msg.ABOUT_GAME_STORY, BookPage.LEFT, BookPage.ABOUT_TEXT_TOP);
                pageParagraph(Msg.ABOUT_GAME_PLAY, BookPage.LEFT, y);
                y = pageParagraph(Msg.ABOUT_GAME_MORE, BookPage.RIGHT, BookPage.ABOUT_RIGHT_TOP);
                pageParagraph(Msg.ABOUT_RULES, BookPage.RIGHT, y);
            }
            case CONTROLS -> controlsView.draw(batch, ControlsView.modeFor(touchControls.isAvailable(), gamepad.isConnected()), language, leftHanded);
            case PAUSED -> { } // the drawing is all it holds
            case CONFIRM_NEW_GAME -> {
                drawHeading(menu);
                overlay.pageText(menu.bodyText(), BookPage.LEFT, BookPage.CONFIRM_TEXT_TOP, BookPage.WIDTH, Align.center);
            }
            default -> drawHeading(menu);
        }
    }

    private float centredRowsTop(Menu menu, float rowH) {
        return BookPage.centredTop(overlay.pageRowsHeight(menu, 0, rowH));
    }

    private void drawHeading(Menu menu) {
        overlay.pageHeading(menu.titleText(), BookPage.LEFT, BookPage.HEADING_TOP, BookPage.WIDTH, BookPage.INK);
    }

    /** One paragraph of a page; returns where the next one starts. */
    private float pageParagraph(Msg message, float column, float top) {
        int lines = overlay.pageText(message.t(language), column, top, BookPage.WIDTH, Align.left);
        return top + lines * FontSizes.TEXT_LINE + BookPage.ABOUT_GAP;
    }

    /**
     * The menus' key list for this device, or null for none. While a pad is connected it names the pad's controls (#929, #1216), as the
     * Controls page does; without one it names the keys, and never a pad's button. A touch device has no keyboard: without a pad nothing
     * is drawn (#767) and the band stays empty, so no button moves. A browser that gave the game its Esc in full screen has a keyboard, and
     * leaves full screen only on a long press of that key: the line ends with it ({@code escapeHeld}, D335), on a pad too.
     */
    static Msg menuHint(boolean touch, boolean padConnected, boolean escapeHeld) {
        if (padConnected) return escapeHeld ? Msg.MENU_HINT_GAMEPAD_FULLSCREEN : Msg.MENU_HINT_GAMEPAD;
        if (escapeHeld) return Msg.MENU_HINT_FULLSCREEN;
        return touch ? null : Msg.MENU_HINT;
    }

    @Override
    public void dispose() {
        stopSound(KEEPALIVE_SOUND);
        assets.dispose();
        batch.dispose();
        shapeRenderer.dispose();
        menuMusic.dispose();
        introMusic.dispose();
        fanfareMusic.dispose();
        if (sceneBuffer != null) sceneBuffer.dispose();
        if (pageBuffer != null) pageBuffer.dispose();
        Shaders.dispose();
        SoftDot.dispose();
        FogNoise.dispose();
    }

    // ---- GameContext ----

    @Override
    public Assets assets() {
        return assets;
    }

    @Override
    public GamepadInput gamepad() {
        return gamepad;
    }

    @Override
    public TouchControls touch() {
        return touchControls;
    }

    @Override
    public Language language() {
        return language;
    }

    @Override
    public TouchGlyph rangedGlyph() { return player == null || level == null ? TouchGlyph.FIREBALL : player.rangedGlyph(); }

    @Override
    public String rangedPrompt() { return player == null || level == null ? "" : player.rangedPrompt(); }

    private final KeyCoach keyCoach = new KeyCoach();

    @Override
    public KeyCoach keyCoach() { return keyCoach; }

    @Override
    public void coachSignals(TouchCoach.Signals out) { if (player != null && level != null) player.coachSignals(out); }

    @Override
    public boolean interactAvailable() {
        return player != null && player.canInteract();
    }

    @Override
    public boolean invulnerable() {
        return invulnerable;
    }

    @Override
    public void setInvulnerable(boolean value) {
        invulnerable = value;
    }

    @Override
    public boolean debugDraw() {
        return debugDraw;
    }

    @Override
    public void setDebugDraw(boolean value) {
        debugDraw = value;
    }

    @Override
    public boolean playSounds() {
        return playSounds;
    }

    @Override
    public float soundVolume() {
        return soundVolume;
    }

    @Override
    public void playSound(String name) { playSound(name, 1f); }

    @Override
    public void playSound(String name, float volumeScale) {
        if (!playSounds) return;
        // The scripted portal leave plays this preloaded cue from its update.
        Sound sound = assets.sound("disappear".equals(name) ? "audio/disappear.wav" : "audio/" + name + ".wav");
        if (debugMode && firstPlayLogged.add(name)) {
            long start = System.nanoTime();
            long id = sound.play(soundVolume * volumeScale);
            Gdx.app.log("Audio", "first play of " + name + ": play() returned id " + id + " after "
                + (System.nanoTime() - start) / NANOS_PER_MILLI + " ms, keep-alive "
                + (audioKeepAlive ? (loops.containsKey(KEEPALIVE_SOUND) ? "running" : "stopped") : "disabled"));
            return;
        }
        sound.play(soundVolume * volumeScale);
    }

    private static final float NANOS_PER_MILLI = 1_000_000f;

    /**
     * Desktop only: keeps a near-silent, non-silent loop running while sounds are on, so an output device that idles after a
     * second of silence (Bluetooth, some macOS outputs) is already awake when a real sound starts (#316). Called every frame:
     * a map lookup, no allocation. It starts when sounds are on, stops when they are off, and starts again when the handle is
     * gone; pause and room changes do not touch it.
     */
    private void updateAudioKeepAlive() {
        if (!audioKeepAlive) return;
        boolean running = loops.containsKey(KEEPALIVE_SOUND);
        if (playSounds && !running) {
            loops.put(KEEPALIVE_SOUND, assets.sound(KEEPALIVE_PATH).loop(KEEPALIVE_VOLUME));
        } else if (!playSounds && running) {
            stopSound(KEEPALIVE_SOUND);
        }
    }

    /** Enables the audio keep-alive (desktop launcher only, before the game starts). */
    public void setAudioKeepAlive(boolean enabled) { audioKeepAlive = enabled; }

    /** Looping handles by sound name; a sound is looped with {@code Sound.loop} and stopped by its id (desktop and web Howler). */
    private final Map<String, Long> loops = new HashMap<>();

    @Override
    public void loopSound(String name) {
        stopSound(name);
        if (!playSounds) return;
        loops.put(name, assets.sound("audio/" + name + ".wav").loop(soundVolume));
    }

    @Override
    public void stopSound(String name) {
        Long id = loops.remove(name);
        if (id != null) assets.sound("audio/" + name + ".wav").stop(id);
    }

    /** Quiet hover/focus blip, distinct from {@code button_click}'s louder press sound -- see Rust's ui.rs. */
    private void playHoverSound() {
        if (!playSounds) return;
        assets.sound("audio/button_click.wav").play(soundVolume * 0.35f);
    }

    @Override
    public boolean isGameStarted() {
        return gameStarted;
    }

    @Override
    public void setGameStarted(boolean started) {
        gameStarted = started;
    }

    @Override
    public void addCoin() {
        coinsCollected++;
    }

    @Override
    public void spendCoins(int amount) {
        if (amount < 0 || amount > coinsCollected)
            throw new IllegalArgumentException("Invalid payment");
        coinsCollected -= amount;
    }

    @Override
    public int coinsCollected() {
        return coinsCollected;
    }

    @Override
    public ArtifactInventory artifacts() { return artifacts; }

    @Override
    public void loadNextLevel() {
        if (uiState == UiState.ENDING || uiState == UiState.MAP) return;
        if (healer != null && healer.scripted()) return;
        if (level != null && level.hasBossEncounter() && level.victoryExitComplete()) {
            openScriptedHealer(HealerDialogue.afterVictory(firstDeathTold));
            return;
        }
        if (level != null && TUTORIAL_LEVEL.equals(level.name) && !tutorialOutroShown) {
            tutorialOutroShown = true;
            openScriptedHealer(HealerDialogue.tutorialEnd(firstDeathTold));
            return;
        }
        completeLevel();
    }

    private void completeLevel() {
        if (level != null) { level.keepPickups(); remember(); }
        int finished = currentLevelIndex;
        if (finished == LEVEL_NAMES.size() - 1) {
            releaseGame();
            openMap(finished); // out of the Forest to the Swamp, then the ending
            return;
        }
        currentLevelIndex++;
        // A run that stood in or past a chapter's room when the chapter moved there would never enter it: its leaves are not lost.
        ChapterSeam passed = ChapterSeam.of(LEVEL_NAMES.get(finished));
        if (passed != null && !chapterTold[passed.ordinal()]) tellChapter(passed);
        saveLevelStart();
        // The outgoing hero may still be in the protected boss exit or checkpoint animation.
        player = new Player(assets, this, 0, 0);
        releaseLevelState();
        openMap(finished);
    }

    @Override
    public void startPickupFlight(ItemType type, float worldX, float worldY) {
        if (hud == null || flights.freeSlots() < PICKUP_FLIGHT_SLOTS || !hud.slotCenter(type, flightSlot)) return; // the pop and the flight both fit, or neither starts
        TextureRegion sprite = flightSprites.get(type);
        if (sprite == null) {
            sprite = assets.region(type.sheet, type.spriteX, type.spriteY, ITEM_ART, ITEM_ART);
            flightSprites.put(type, sprite);
        }
        // World and screen share one 640x360 frame; the world camera's centre is its position (Y down), so its top left is half a frame back.
        float x = worldX - (camera.position.x - LOGICAL_W / 2f), y = worldY - (camera.position.y - LOGICAL_H / 2f);
        flights.start(sprite, x, y, x, y - POP_RISE, 0, POP_FROM, POP_TO, 0, POP_SECONDS, FlightFx.EASE_OUT, 1f,
            PICKUP_TRAIL_R, PICKUP_TRAIL_G, PICKUP_TRAIL_B, false, false);
        flights.start(sprite, x, y - POP_RISE, flightSlot.x, flightSlot.y, PICKUP_ARC, POP_TO, PICKUP_END_SIZE, POP_SECONDS,
            PICKUP_FLIGHT_SECONDS, FlightFx.EASE_IN, PICKUP_FADE, PICKUP_TRAIL_R, PICKUP_TRAIL_G, PICKUP_TRAIL_B, true, true);
    }

    @Override
    public void resetRoom() {
        roomResetPending = true;
    }

    @Override
    public boolean claimDeathBook() {
        int room = level.currentRoomIndex();
        if (room < 0 || room >= roomDeaths.length || roomDeaths[room] >= FifthDeathPage.DEATH) return false;
        if (++roomDeaths[room] < FifthDeathPage.DEATH) return false;
        flights.clear(); // nothing flies over the page
        deathPage.start();
        return true;
    }

    @Override
    public void beginDeathFade() {
        flights.clear(); // a flight in the air is dropped cleanly: the room rolls the pickup back (#557)
        deathFade.start();
    }

    /**
     * The player has left (D164): the window is minimized or lost focus, or the browser tab is hidden. A running level
     * opens the pause menu on Resume; every other screen already waits for a press. The backends may call this several
     * times for one departure, and call it on exit and before {@link #create}, so it never toggles.
     */
    @Override
    public void pause() {
        away = true;
        if (uiState == UiState.PAUSED && pauseBook.closing()) pauseBook.open(instantText); // they left while the room was coming back
        holdPlay();
    }

    /** The player is back (D164). Play stays paused until they choose Resume. Ignored unless {@link #pause} came first. */
    @Override
    public void resume() {
        if (!away) return;
        away = false;
        justReturned = true;
    }

    /** Opens the pause menu over a running level, with Resume selected; does nothing on any other screen. */
    private void holdPlay() {
        if (uiState != UiState.PLAYING) return;
        togglePause();
        pauseMenu.selected = 0;
    }

    // The in-game pause key. Never called from pause(): ApplicationListener.pause() arrives on any screen, and
    // toggling from there left the main menu replaced by an empty level (#38).
    @Override
    public void togglePause() {
        if (level != null) level.clearCameraEffects();
        if (player != null) player.resetJumpInput();
        gameStarted = !gameStarted;
        uiState = gameStarted ? UiState.PLAYING : UiState.PAUSED;
        if (!gameStarted) pauseBook.open(instantText);
    }

    @Override
    public boolean systemBackPressed() { return systemBack.pressed(Gdx.input); }

    /** A fresh Esc, or Android's system Back, which acts as Esc (D178). */
    private boolean escapePressed() { return Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || systemBackPressed(); }

    @Override
    public void setNormalTime() {
        timeScale = 1f;
    }

    @Override
    public void setTimeScale(float scale) {
        timeScale = scale;
    }

    @Override
    public void panCameraTo(Vector2 target, float seconds) {
        panFrom.set(cameraTarget);
        panTo.set(target);
        panDuration = seconds;
        panElapsed = 0f;
        cameraPanning = true;
    }

    @Override
    public boolean isCameraPanning() {
        return cameraPanning;
    }

    /** Real time, so the slow motion of a death does not stretch the pan that follows it. */
    private void advanceCameraPan(float dt) {
        if (!cameraPanning) return;
        panElapsed += dt;
        float t = Math.min(1f, panElapsed / panDuration);
        float eased = t * t * (3f - 2f * t); // smoothstep: eases in and out
        cameraTarget.set(panFrom).lerp(panTo, eased);
        if (t >= 1f) cameraPanning = false;
    }

    @Override
    public void moveCameraTo(Vector2 target, float speed) {
        if (cameraPanning) return;
        float dt = FrameTime.seconds();
        float maxStep = speed * dt;
        float dx = target.x - cameraTarget.x;
        float dy = target.y - cameraTarget.y;
        cameraTarget.x += clampAbs(dx, maxStep);
        cameraTarget.y += clampAbs(dy, maxStep);
    }

    private static float clampAbs(float value, float max) {
        if (value > max) return max;
        if (value < -max) return -max;
        return value;
    }

    @Override
    public Vector2 logicalResolution() {
        return new Vector2(LOGICAL_W, LOGICAL_H);
    }
}
