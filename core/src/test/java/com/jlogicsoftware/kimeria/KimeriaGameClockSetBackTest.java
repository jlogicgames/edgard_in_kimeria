package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.backends.headless.mock.graphics.MockGraphics;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.effects.FogNoise;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.StubGL20;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/**
 * The web build measures a frame with the system clock, so a clock that is set back gives one frame a negative time. Whole frames
 * of the real {@link KimeriaGame} in a room with a mosquito swarm: the frame is drawn, takes no time, and play goes on after it.
 */
class KimeriaGameClockSetBackTest {
    private static final List<Path> SOURCES = List.of(Path.of("src/main/java"), Path.of("../web/src/main/java"));
    /** forest-3 opens with forest-nest, which has a swarm. */
    private static final int LEVEL = 3;
    private static final String ROOM = "forest-nest";
    private static final float AN_HOUR_BACK = -3600f;
    private static final int SETTLE_FRAMES = 60, DYING_FRAMES = 5, RESPAWN_FRAMES = 60 * 10;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Audio previousAudio;
    private KimeriaGame game;
    private boolean hostEscape, heldEnd;
    private float delta = HeadlessLevelHarness.STEP;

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

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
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
            @Override public int getWidth() { return 1280; }
            @Override public int getHeight() { return 720; }
            @Override public int getBackBufferWidth() { return 1280; }
            @Override public int getBackBufferHeight() { return 720; }
            @Override public float getDeltaTime() { return delta; }
        };
        Gdx.gl = Gdx.gl20 = new StubGL20();
        Shaders.forget();
        SoftDot.forget();
        FogNoise.forget();
        game = new KimeriaGame(false, false, new DisplayControl() {
            @Override public boolean available() { return false; }
            @Override public boolean active() { return false; }
            @Override public void toggle() { }
            @Override public boolean takeEscape() { boolean taken = hostEscape; hostEscape = false; return taken; }
            @Override public boolean takeHeldEnd() { boolean taken = heldEnd; heldEnd = false; return taken; }
        });
        game.create();
        game.resize(1280, 720);
        play();
    }

    @AfterEach void restore() {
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
        frames(SETTLE_FRAMES);
        assertEquals("PLAYING", get("uiState").toString());
        assertEquals(ROOM, ((Level) get("level")).currentRoomName());
    }

    private void frames(int count) { for (int i = 0; i < count; i++) game.render(); }

    private void frameWithTheClockSetBack() {
        delta = AN_HOUR_BACK;
        game.render();
        delta = HeadlessLevelHarness.STEP;
    }

    private Player hero() throws Exception { return (Player) get("player"); }

    /** Here because this class runs the real {@code render()}: it must ask the host for the Esc it kept (#1250, D335). */
    @Test void theFrameTakesTheEscTheBrowserKept() throws Exception {
        hostEscape = true;
        game.render();
        assertFalse(hostEscape, "read by the frame");
        assertEquals("PAUSED", get("uiState").toString());
    }

    /** D335: the hold that leaves full screen from the pause has resumed the level with its first moment; its end pauses it again. */
    @Test void leavingFullScreenByAHoldPausesTheLevelAndKeepsAPause() throws Exception {
        frames(SETTLE_FRAMES); // play() loads by hand: the load it left waiting begins the level once more
        for (String before : new String[]{"PLAYING", "PAUSED"}) {
            assertEquals(before, get("uiState").toString());
            heldEnd = true;
            game.render();
            assertFalse(heldEnd, "read by the frame");
            assertEquals("PAUSED", get("uiState").toString(), "from " + before);
        }
        frames(SETTLE_FRAMES);
        assertEquals("PAUSED", get("uiState").toString(), "it stays");
    }

    @Test void theRoomIsDrawnAndStandsStillForThatFrame() throws Exception {
        Player hero = hero();
        hero.position.x += 200; // the camera has a way to go: its chase reads the frame time too
        game.render();
        Vector2 at = new Vector2(hero.position), camera = new Vector2((Vector2) get("cameraTarget"));

        frameWithTheClockSetBack();

        assertEquals(at, hero.position, "the hero stands");
        assertEquals(camera, get("cameraTarget"), "the camera stands");
        frames(SETTLE_FRAMES);
        assertEquals("PLAYING", get("uiState").toString());
    }

    /** The beat of a death is counted in real time: run back by an hour it would hold the hero dying for an hour. */
    @Test void aDeathStillEnds() throws Exception {
        Player dying = hero();
        Method die = Player.class.getDeclaredMethod("die", boolean.class);
        die.setAccessible(true);
        die.invoke(dying, true); // a blow; a fall resets the room at once, without this beat
        frames(DYING_FRAMES);
        Field phase = Player.class.getDeclaredField("respawnPhase");
        phase.setAccessible(true);
        assertEquals("DYING", phase.get(dying).toString(), "the beat is running");

        frameWithTheClockSetBack();

        frames(RESPAWN_FRAMES);
        assertNotSame(dying, hero(), "the room was rebuilt with a new hero");
    }

    /** A second reader would take the raw time, below zero included. */
    @Test void onlyFrameTimeReadsTheFrameTime() throws IOException {
        List<String> readers = new ArrayList<>();
        for (Path root : SOURCES) try (Stream<Path> files = Files.walk(root)) {
            files.filter(f -> f.toString().endsWith(".java")).filter(KimeriaGameClockSetBackTest::readsDelta).forEach(f -> readers.add(f.getFileName().toString()));
        }
        assertEquals(List.of("FrameTime.java"), readers, "take FrameTime.seconds()");
    }

    private static boolean readsDelta(Path file) {
        try {
            String source = Files.readString(file);
            return source.contains("DeltaTime");
        } catch (IOException e) { throw new java.io.UncheckedIOException(e); }
    }

    @Test void aFrameForwardIsPassedOnAsItIs() {
        delta = 0.7f;
        assertEquals(0.7f, FrameTime.seconds());
        delta = AN_HOUR_BACK;
        assertEquals(0f, FrameTime.seconds());
    }
}
