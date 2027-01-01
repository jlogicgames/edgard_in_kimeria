package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.effects.FogNoise;
import com.jlogicsoftware.kimeria.effects.RippleEffect;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.effects.VideoFilter;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.StubGL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.ui.DevKeyList;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.Hud;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PauseBook;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.ui.WorldMapWalk;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.RoomFade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Whole frames of the real {@link KimeriaGame}, from {@code create()} through {@code render()}, on a GL that draws nothing but counts
 * which shader each draw call used and keeps the uniforms it was given: the video modes (#905, D214) and their settings reach the
 * picture and the text (#926), the default frame takes neither shader, and a driver that rejects the scene shader costs the effect,
 * not the game. What the shaders draw is not tested here.
 */
class VideoRenderTest {
    /** Names only one shader declares, so each marks its own program. */
    private static final String SCENE = "uRippleCenter", TEXT = "uTextLevel", INK = "uShade";
    private static final String[] PASSES = {SCENE, TEXT};
    private int width = 1280, height = 720;
    /** forest-1: no tutorial tale opens on a run there. */
    private static final int LEVEL = 1;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final StubGL20 gl = new StubGL20();
    private Audio previousAudio;
    private KimeriaGame game;

    private static <T> T silent(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) -> switch (method.getName()) {
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "newMusic" -> silent(Music.class);
            case "newSound" -> silent(Sound.class);
            default -> {
                Class<?> result = method.getReturnType();
                yield result == boolean.class ? (Object) false : result == int.class ? (Object) 0 : result == long.class ? (Object) 0L
                    : result == float.class ? (Object) 0f : null;
            }
        }));
    }

    @BeforeEach void setUp() {
        harness.setUp(); harness.visualEffects(true);
        previousAudio = Gdx.audio;
        Gdx.audio = silent(Audio.class);
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.HeadlessDesktop;
                case "getPreferences" -> new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile()));
                case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed objects by the application
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.graphics = new MockGraphics() {
            @Override public int getWidth() { return width; }
            @Override public int getHeight() { return height; }
            @Override public int getBackBufferWidth() { return width; }
            @Override public int getBackBufferHeight() { return height; }
            @Override public float getDeltaTime() { return HeadlessLevelHarness.STEP; }
        };
        Gdx.gl = Gdx.gl20 = gl;
        Shaders.forget();
        SoftDot.forget();
        FogNoise.forget();
        game = new KimeriaGame();
        game.create();
        game.resize(width, height);
    }

    @AfterEach void restore() {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        Shaders.forget();
        SoftDot.forget();
        FogNoise.forget();
        Gdx.audio = previousAudio;
        harness.restoreGlobals();
    }

    private Object get(String name) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(game);
    }

    private void set(String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }

    private void call(String name) throws Exception {
        Method method = KimeriaGame.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(game);
    }

    private void play() throws Exception {
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class);
        make.setAccessible(true);
        Method start = KimeriaGame.class.getDeclaredMethod("startGame", data);
        start.setAccessible(true);
        start.invoke(game, make.newInstance(LEVEL, 0, false));
        call("loadLevel");
        call("beginLevelPlay");
        game.render();
        assertEquals("PLAYING", get("uiState").toString());
    }

    /** Draws one frame; true for each pass that used its shader: {scene, text}. */
    private boolean[] frame() {
        int scene = gl.draws(SCENE), text = gl.draws(TEXT);
        game.render();
        return new boolean[]{gl.draws(SCENE) > scene, gl.draws(TEXT) > text};
    }

    private void assertPasses(String where) {
        VideoFilter.set(VideoPalette.OFF, false, VideoText.FULL);
        assertArrayEquals(new boolean[]{false, false}, frame(), where + ": the default picture takes no pass");
        VideoFilter.set(VideoPalette.CGA_1, false, VideoText.OFF);
        assertArrayEquals(new boolean[]{true, false}, frame(), where + ": a palette filters the scene only");
        VideoFilter.set(VideoPalette.OFF, true, VideoText.OFF);
        assertArrayEquals(new boolean[]{true, false}, frame(), where + ": the CRT look filters the scene only");
        VideoFilter.set(VideoPalette.COLOURS_16, true, VideoText.LIGHT);
        assertArrayEquals(new boolean[]{true, true}, frame(), where + ": the text filter takes the text too");
        VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF);
        assertArrayEquals(new boolean[]{false, false}, frame(), where + ": switched off, nothing stays bound");
    }

    @Test void theModesReachTheMenuAndTheLevel() throws Exception {
        assertEquals("MAIN_MENU", get("uiState").toString());
        assertPasses("menu");
        play();
        assertPasses("level");
    }

    /** The map between two levels is part of the book's picture, its names text (D318). */
    @Test void theModesReachTheMap() throws Exception {
        play();
        Method open = KimeriaGame.class.getDeclaredMethod("openMap", int.class);
        open.setAccessible(true);
        open.invoke(game, LEVEL);
        assertEquals("MAP", get("uiState").toString());
        assertPasses("map");
        assertEquals("MAP", get("uiState").toString(), "still open for all the frames above");
    }

    /** How many full-screen and partial black panels each frame of the map lays over the picture. */
    @Test void theMapComesUpFromBlackAndClosesOnTheStop() throws Exception {
        play();
        set("levelLoadDelay", -1f); // play() loaded the level by hand: the frames below must not load it again over the map
        int[] whole = new int[1], part = new int[1];
        Assets assets = (Assets) get("assets");
        set("overlay", new Overlay(assets, 640, 360, new KimeriaArms(assets)) {
            @Override public void panel(Batch batch, float x, float y, float w, float h, float alpha) {
                if (w == 640 && h == 360) whole[0]++; else part[0]++;
                super.panel(batch, x, y, w, h, alpha);
            }
        });
        Method open = KimeriaGame.class.getDeclaredMethod("openMap", int.class);
        open.setAccessible(true);
        open.invoke(game, LEVEL);
        game.render();
        assertEquals(1, whole[0], "it comes up from black");
        for (int i = 0; i < 60; i++) game.render();
        whole[0] = part[0] = 0;
        game.render();
        assertEquals(0, whole[0] + part[0], "the open map has nothing over it");
        WorldMapWalk walk = (WorldMapWalk) get("mapWalk");
        for (int i = 0; i < 600 && !walk.waiting(); i++) game.render();
        walk.press();
        game.render();
        assertEquals("MAP", get("uiState").toString(), "still open");
        whole[0] = part[0] = 0;
        game.render();
        assertEquals(4, part[0], "four sides of the square that closes on the stop");
    }

    /** #1291: a whole frame of the game draws the list of the debug keys while it is open, in a menu and in play. */
    @Test void anOpenListOfTheDebugKeysIsPartOfEveryFrame() throws Exception {
        int[] plates = new int[1];
        set("overlay", new Overlay((Assets) get("assets"), 640, 360, new KimeriaArms((Assets) get("assets"))) {
            @Override public void panel(Batch batch, float x, float y, float w, float h, float alpha) {
                if (h == DevKeyList.HEIGHT) plates[0]++;
                super.panel(batch, x, y, w, h, alpha);
            }
        });
        game.render();
        assertEquals(0, plates[0], "closed");
        set("devKeysShown", true);
        game.render();
        assertEquals(1, plates[0], "in a menu");
        play();
        plates[0] = 0;
        game.render();
        assertEquals(1, plates[0], "in play");
    }

    /** Sprites one frame puts into the scene buffer. */
    private int sceneSprites() {
        int before = gl.bufferSprites();
        game.render();
        return gl.bufferSprites() - before;
    }

    /** The leaf in flight is part of the book's picture: drawn over the scene pass it would show without the video mode. */
    @Test void aTurningLeafTakesTheModesWithTheBookUnderIt() throws Exception {
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.OFF);
        assertEquals(1, sceneSprites(), "the open book");
        Class<?> state = KimeriaGame.class.getDeclaredField("uiState").getType();
        Method open = KimeriaGame.class.getDeclaredMethod("openPage", state);
        open.setAccessible(true);
        for (Object page : state.getEnumConstants()) if (page.toString().equals("OPTIONS")) open.invoke(game, page);
        assertEquals(2, sceneSprites(), "the open book and the leaf in flight");
        for (int i = 0; i < 60; i++) game.render();
        assertEquals(1, sceneSprites(), "the book lies still again");
    }

    /** The mode settings the program of {@code pass} holds after a frame. */
    private void assertModes(String pass, boolean cga, boolean crt) {
        assertEquals(cga ? 1f : 0f, gl.uniform(pass, "uCga"), pass + " uCga");
        assertEquals(crt ? 1f : 0f, gl.uniform(pass, "uCrt"), pass + " uCrt");
    }

    /** {@code rgb}: the palette's second colour, which tells the palettes apart. */
    private void assertPalette(String pass, int colours, float... rgb) {
        assertEquals(colours, gl.uniform(pass, "uPalN"), pass + " uPalN");
        float[] palette = gl.uniformArray(pass, "uPal");
        assertNotNull(palette, pass + " uPal");
        assertArrayEquals(rgb, Arrays.copyOfRange(palette, 3, 6), 0.001f, pass + " uPal");
    }

    private void assertSettings(String where) {
        VideoFilter.set(VideoPalette.CGA_1, false, VideoText.LIGHT);
        frame();
        for (String pass : PASSES) {
            assertModes(pass, true, false);
            assertPalette(pass, 4, 1 / 3f, 1f, 1f);
        }
        assertEquals(VideoText.LIGHT.ordinal(), gl.uniform(TEXT, "uTextLevel"), where);
        VideoFilter.set(VideoPalette.COLOURS_16, true, VideoText.FULL);
        frame();
        for (String pass : PASSES) {
            assertModes(pass, true, true);
            assertPalette(pass, 16, 0f, 0f, 2 / 3f);
        }
        assertEquals(VideoText.FULL.ordinal(), gl.uniform(TEXT, "uTextLevel"), where);
        VideoFilter.set(VideoPalette.ZX_SPECTRUM, false, VideoText.LIGHT);
        frame();
        for (String pass : PASSES) {
            assertModes(pass, true, false);
            assertPalette(pass, 15, 0f, 0f, 215 / 255f);
            assertEquals(0.6f, gl.uniform(pass, "uLift"), pass + " uLift");
        }
        assertEquals(0.3f, gl.uniform(SCENE, "uDither"), "more dither dots the book's pages, less drops the forest to black (D321)");
        VideoFilter.set(VideoPalette.OFF, true, VideoText.MEDIUM);
        frame();
        for (String pass : PASSES) assertModes(pass, false, true);
        assertEquals(VideoText.MEDIUM.ordinal(), gl.uniform(TEXT, "uTextLevel"), where);
    }

    /** #926: a pass that runs its shader without its settings draws the plain picture. */
    @Test void theSettingsReachBothShaders() throws Exception {
        assertSettings("menu");
        play();
        assertSettings("level");
    }

    private void assertScanlines(int windowWidth, int windowHeight, float rows, float shift) {
        width = windowWidth;
        height = windowHeight;
        game.resize(width, height);
        frame();
        for (String pass : PASSES) {
            assertEquals(rows, gl.uniform(pass, "uScanRows"), pass + " uScanRows at " + width + "x" + height);
            assertEquals(shift, gl.uniform(pass, "uScanShift"), pass + " uScanShift at " + width + "x" + height);
        }
    }

    @Test void bothPassesTakeTheScanlinesOfTheWindow() {
        VideoFilter.set(VideoPalette.OFF, true, VideoText.MEDIUM);
        assertScanlines(1280, 720, 2f, 0f);      // scale 2
        assertScanlines(1920, 1080, 3f, 0.5f);   // scale 3
        assertScanlines(1171, 659, 2f, 0f);      // scale 1.83
        assertScanlines(2400, 1350, 4f, 0.5f);   // scale 3.75
        assertScanlines(1920, 1300, 3f, 0.5f);   // scale 3, bars above and below
    }

    /** On a window that is not 16:9 the bars are black and the scene colour is cleared only behind the picture (D357). */
    @Test void aroundThePictureTheWindowIsBlack() throws Exception {
        play();
        width = 1000;
        height = 800;
        game.resize(width, height);
        gl.forgetScreenClears();
        game.render();
        assertEquals(2, gl.screenClearCount());
        assertArrayEquals(new float[]{0f, 0f, 0f, 0f}, Arrays.copyOf(gl.screenClear(0), 4), "the whole window, black");
        float[] picture = gl.screenClear(1);
        assertEquals(1f, picture[3], "clipped");
        assertTrue(picture[0] + picture[1] + picture[2] > 0f, "the level's colour");
        assertArrayEquals(new float[]{0f, 119f, 1000f, 563f}, Arrays.copyOfRange(picture, 4, 8), 1f, "to the picture");
    }

    private void still() { for (int i = 0; i < 40; i++) game.render(); }

    /** The pause is a page of the book (D326): the drawing is made by its own shader and the page takes the modes like a menu's. */
    @Test void theModesReachThePause() throws Exception {
        play();
        game.togglePause();
        still();
        assertPasses("pause");
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.FULL);
        frame();
        assertModes(SCENE, true, true);
        assertModes(TEXT, true, true);
        assertEquals("PAUSED", get("uiState").toString());
    }

    private void pausedTalk() throws Exception {
        play();
        Method open = KimeriaGame.class.getDeclaredMethod("openScriptedHealer", HealerDialogue.class);
        open.setAccessible(true);
        open.invoke(game, HealerDialogue.firstDeath());
        set("pausedHealer", true);
        Field state = KimeriaGame.class.getDeclaredField("uiState");
        for (Object value : state.getType().getEnumConstants()) if (value.toString().equals("PAUSED")) set("uiState", value);
    }

    /** The drawing of a conversation is part of the page: the page is filtered once, the conversation inside it not before. */
    @Test void aPausedConversationIsFilteredOnceWithItsPage() throws Exception {
        pausedTalk();
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.FULL);
        int text = gl.bufferDraws(TEXT), ink = gl.bufferDraws(INK);
        assertArrayEquals(new boolean[]{true, true}, frame());
        assertEquals("PAUSED", get("uiState").toString());
        assertEquals(text, gl.bufferDraws(TEXT), "the words of the drawing are drawn as they are");
        assertTrue(gl.bufferDraws(INK) > ink, "the drawing goes into the page that is filtered");
        assertModes(TEXT, true, true);
        assertModes(SCENE, true, true);
    }

    /** The hero is marked in the frame's alpha, which gives him his colours in the drawing, and colours are written again after it (D326). */
    @Test void onlyTheHeroIsMarkedAndColoursAreWrittenAgain() throws Exception {
        play();
        game.togglePause();
        int before = gl.alphaSprites();
        game.render();
        assertTrue(gl.alphaSprites() > before, "the room's hero");
        assertTrue(gl.alphaSprites() - before < 10, "and not the room: " + (gl.alphaSprites() - before));
        assertFalse(gl.coloursOff(), "the next draw writes colours");
        pausedTalk();
        ((HealerDialogue) get("healer")).update(1f); // the portraits' frames are open
        before = gl.alphaSprites();
        game.render();
        assertTrue(gl.alphaSprites() > before, "his portrait in a conversation");
        assertFalse(gl.coloursOff());
    }

    /** The rows are clipped to the uncovered part while the picture moves, and a black that lay over the room is still there at the start. */
    @Test void thePageIsUncoveredAndAFadeLiftsWithTheDrawing() throws Exception {
        play();
        set("levelLoadDelay", -1f);
        RoomFade fade = darkening("deathFade");
        game.togglePause();
        int clips = gl.scissors();
        game.render();
        int moving = gl.scissors() - clips;
        assertEquals(1f - fade.alpha(), gl.uniform(INK, "uShade"), 1e-4f);
        for (int i = 0; i < 40; i++) game.render();
        clips = gl.scissors();
        game.render();
        assertTrue(moving > gl.scissors() - clips, "the rows are clipped only while the picture moves");
    }

    /** Starts the fade held in {@code field} and stops it part of the way to black. */
    private RoomFade darkening(String field) throws Exception {
        RoomFade fade = (RoomFade) get(field);
        fade.start();
        for (int i = 0; i < 200 && fade.alpha() < 0.2f; i++) fade.update(HeadlessLevelHarness.STEP, () -> { });
        assertTrue(fade.alpha() >= 0.2f);
        return fade;
    }

    /** A pause in the black between two rooms: the drawing starts as dark as the frame was, and the room label keeps its place under the book. */
    @Test void aPauseDuringARoomChangeKeepsTheDarkAndTheCode() throws Exception {
        play();
        set("levelLoadDelay", -1f);
        String[] written = new String[1];
        Assets assets = (Assets) get("assets");
        set("overlay", new Overlay(assets, 640, 360, new KimeriaArms(assets)) {
            @Override public void topCenter(String text, float centerX, float yFromTop) {
                if (yFromTop == Hud.ROOM_LABEL_TOP) written[0] = text;
                super.topCenter(text, centerX, yFromTop);
            }
        });
        RoomFade fade = darkening("roomFade");
        game.togglePause();
        game.render();
        assertEquals(1f - fade.alpha(), gl.uniform(INK, "uShade"), 1e-4f);
        for (int i = 0; i < 40; i++) game.render();
        assertTrue(fade.active(), "the change of rooms waits");
        assertEquals("f-1-1", written[0], "the room's code");
    }

    /** On a phone the thumb goes to the stick while the room still comes back: the hero runs from the first frame of play (D326). */
    @Test void aThumbPutOnTheStickOnTheWayBackSteersAtOnce() throws Exception {
        play();
        set("levelLoadDelay", -1f);
        boolean[] down = new boolean[1];
        Input scripted = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isTouched" -> down[0] && (args == null || (int) args[0] == 0);
            case "getX" -> 110; // right of the stick's middle at 80, 280
            case "getY" -> 280;
            default -> method.invoke(scripted, args);
        });
        PlayfieldViewport identity = new PlayfieldViewport(640, 360, new OrthographicCamera()) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        TouchControls controls = new TouchControls((Assets) get("assets"), game, identity, 640, 360, true);
        set("touchControls", controls);
        game.togglePause();
        for (int i = 0; i < 40; i++) game.render();
        call("resumeGame");
        game.render();
        down[0] = true;
        for (int i = 0; i < 60 && get("uiState").toString().equals("PAUSED"); i++) game.render();
        assertEquals("PLAYING", get("uiState").toString());
        game.render();
        assertEquals(1f, controls.horizontal());
    }

    /** The frame moves back in 0.4 s and comes back in 0.4 s; the inks follow it, and nothing of the pause is left in play. */
    @Test void theFrameTurnsToInkAndBack() throws Exception {
        play();
        set("levelLoadDelay", -1f); // play() loaded the level by hand: the frames below must not load it again
        game.togglePause();
        game.render();
        assertTrue(gl.uniform(INK, "uInk") < 0.1f, "it starts as the frame it was");
        float last = 0f;
        for (int i = 0; i < 40; i++) {
            game.render();
            assertTrue(gl.uniform(INK, "uInk") >= last, "it only goes on");
            last = gl.uniform(INK, "uInk");
        }
        assertEquals(1f, last, 1e-4f);
        call("resumeGame");
        int frames = 0;
        for (; frames < 60 && get("uiState").toString().equals("PAUSED"); frames++) game.render();
        assertEquals("PLAYING", get("uiState").toString());
        assertEquals(PauseBook.SECONDS, frames * HeadlessLevelHarness.STEP, 2 * HeadlessLevelHarness.STEP);
        int ink = gl.draws(INK);
        game.render();
        assertEquals(ink, gl.draws(INK), "no drawing in play");
    }

    @Test void aRejectedInkShaderCostsTheDrawingAndNotTheGame() throws Exception {
        gl.reject = INK;
        play();
        game.togglePause();
        still();
        assertEquals("PAUSED", get("uiState").toString());
        assertEquals(0, gl.draws(INK));
        call("resumeGame");
        still();
        assertEquals("PLAYING", get("uiState").toString());
    }

    /** #1167: the game hands the tablet piece's wave, guarded, to the scene pass with the modes off and on. */
    @Test void theWaveOfTheTabletPieceReachesTheSceneShader() throws Exception {
        play();
        ((Level) get("level")).queueSpawn(new RippleEffect(320, 180, Level.PIECE_RIPPLE_SECONDS, Level.PIECE_RIPPLE_RADIUS,
            Level.PIECE_RIPPLE_STRENGTH, Level.PIECE_RIPPLE_FREQUENCY, Level.PIECE_RIPPLE_DECAY).guarded());
        game.render();
        for (boolean modes : new boolean[]{false, true}) {
            if (modes) VideoFilter.set(VideoPalette.CGA_1, true, VideoText.OFF);
            int scene = gl.draws(SCENE);
            game.render();
            assertTrue(gl.draws(SCENE) > scene, "the wave's frame is drawn by the scene pass");
            assertTrue(gl.uniform(SCENE, "uRippleStrength") > 0f);
            assertEquals(Level.PIECE_RIPPLE_RADIUS / 640f, gl.uniform(SCENE, "uRippleMaxRadius"), 1e-5f);
            assertTrue(gl.uniform(SCENE, "uRippleGuard") > 0f);
        }
    }

    @Test void aRejectedSceneShaderCostsTheEffectAndNotTheGame() throws Exception {
        gl.reject = SCENE;
        play();
        game.togglePause();
        game.render(); // the pause, every mode off
        assertEquals("PAUSED", get("uiState").toString());
        game.togglePause();
        ((Level) get("level")).queueSpawn(new RippleEffect(0, 0, 10f, 120f, 12f, 60f, 30f)); // a coin's
        game.render();
        game.render();
        assertNotNull(((Level) get("level")).activeRipple(), "the ripple frame was drawn");
        VideoFilter.set(VideoPalette.CGA_1, true, VideoText.OFF);
        game.render();
        assertEquals(0, gl.draws(SCENE));
    }
}
