package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.input.SystemBack;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.KimeriaArms;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Healer conversations on the real KimeriaGame: Back steps one line back from Backspace, the pad's B and a tap on the left of the
 * box, through the one path that advances (#797, D196); and Esc, the system Back and the pause stay the pause (#798, D196): nothing
 * skips a conversation. A frame runs the updates in the order {@code render()} runs them.
 */
class KimeriaGameHealerInputTest {
    private static final int LEVEL = 1; // forest-1: no tale opens by itself
    private static final int SETTLE_FRAMES = 40;
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float LEFT_X = 60f, RIGHT_X = 400f, BOX_Y = 260f;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final Vector2 cursor = new Vector2();
    private boolean touching, justTouched, padBack, padStart, startHeld;
    private StubPad pad;
    private KimeriaGame game;
    private Overlay overlay;
    private Batch batch;

    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private Object call(String name, Class<?>[] types, Object... args) throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod(name, types); m.setAccessible(true); return m.invoke(game, args);
    }
    private void call(String name) throws Exception { call(name, new Class<?>[0]); }
    private String state() throws Exception { return String.valueOf(get("uiState")); }
    private HealerDialogue healer() throws Exception { return (HealerDialogue) get("healer"); }
    private Menu pauseMenu() throws Exception { return (Menu) get("pauseMenu"); }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        Input scripted = Gdx.input;
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (p, m, args) -> switch (m.getName()) {
            case "getX" -> (int) cursor.x;
            case "getY" -> (int) cursor.y;
            case "justTouched" -> justTouched;
            case "isTouched" -> touching && (args == null || (int) args[0] == 0);
            default -> m.invoke(scripted, args);
        });
        harness.font = new MetricsFont(FontSizes.BODY);
        game = new KimeriaGame();
        Assets assets = harness.assets();
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, 640, 360);
        PlayfieldViewport viewport = new PlayfieldViewport(640, 360, camera) {
            @Override public Vector2 unproject(Vector2 v) { return v; }
        };
        overlay = new Overlay(assets, 640, 360, new KimeriaArms(assets));
        set("assets", assets);
        set("uiViewport", viewport);
        set("touchControls", new TouchControls(assets, game, viewport, 640, 360, true));
        set("overlay", overlay);
        set("healerView", new HealerDialogueView(assets));
        set("arms", new KimeriaArms(assets));
        set("introMusic", Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class}, (p, m, args) -> null));
        // The real GamepadInput on a stub controller: a press of B or Start raises every signal a real one does (its own edge, "any button",
        // and, in right-handed play, B as the Action button that confirms a choice), and the edges come from its own update().
        ControllerMapping mapping = new ControllerMapping(0, 1, 2, 3, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15) { };
        pad = new StubPad(mapping);
        set("gamepad", new GamepadInput() {
            @Override protected Controller controller() { return pad; }
        });
        set("playSounds", false);
        set("instantText", true); // the lines show whole: a press advances at once
        set("savedProgress", new SavedProgress(new HeadlessPreferences(new FileHandle(directory.resolve("save.xml").toFile())), KimeriaGame.levelNames().size()));
        call("buildMenus");
        batch = (Batch) Proxy.newProxyInstance(Batch.class.getClassLoader(), new Class<?>[]{Batch.class},
            (p, m, args) -> {
                if (m.getReturnType() == boolean.class) return false;
                if (m.getReturnType() == int.class) return 0;
                if (m.getReturnType() == float.class) return 0f;
                return null;
            });
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    private void startPlaying() throws Exception {
        Class<?> data = Class.forName(KimeriaGame.class.getName() + "$StartData");
        Constructor<?> make = data.getDeclaredConstructor(int.class, int.class, boolean.class); make.setAccessible(true);
        call("startGame", new Class<?>[]{data}, make.newInstance(LEVEL, 0, false));
        call("loadLevel");
        call("beginLevelPlay");
        frames(SETTLE_FRAMES);
        assertEquals("PLAYING", state());
    }

    /** The updates of {@code render()}, in its order. */
    private void frame() throws Exception {
        GamepadInput gamepad = (GamepadInput) get("gamepad");
        gamepad.update(false);
        ((SystemBack) get("systemBack")).update(STEP, gamepad.backHeld());
        Object atStart = get("uiState");
        String start = atStart.toString();
        if (start.equals("HEALER")) call("updateHealer", new Class<?>[]{float.class}, STEP);
        call("updatePlay", new Class<?>[]{float.class, atStart.getClass(), boolean.class}, STEP, atStart, start.equals("PLAYING") || start.equals("PAUSED"));
        String now = state();
        if (!now.equals("PLAYING") && !now.equals("HEALER")) {
            overlay.beginFrame();
            game.renderOverlay(batch, atStart.equals(get("uiState")));
        } else set("justReturned", false);
        harness.pressed.clear();
        justTouched = padBack = padStart = false;
    }

    private void frames(int count) throws Exception { for (int i = 0; i < count; i++) frame(); }
    private void press(int key) throws Exception { harness.held.add(key); harness.pressed.add(key); frame(); }
    private void release(int key) throws Exception { harness.held.remove(key); frame(); }
    private void tap(int key) throws Exception { press(key); release(key); }

    private boolean padDpadLeft;

    /** A press of the pad's B: down for a frame, then up, so the next press is an edge of its own. */
    private void padB() throws Exception { padBack = true; frame(); frame(); }

    private void touchAt(float x, float y) throws Exception {
        cursor.set(x, y);
        touching = justTouched = true;
        frame();
        touching = false;
        frame();
    }

    /** A conversation open over the level, its screen opened and nothing held; {@code told} lines advanced. */
    private void open(HealerDialogue dialogue, int told) throws Exception {
        startPlaying();
        harness.held.clear();
        call("openScriptedHealer", new Class<?>[]{HealerDialogue.class}, dialogue);
        frames(SETTLE_FRAMES);
        assertEquals("HEALER", state());
        for (int i = 0; i < told; i++) tap(Input.Keys.SPACE);
    }

    private HealerDialogue farewell() { return HealerDialogue.tutorialEnd(true); }
    private void assertLine(Msg line, String why) throws Exception { assertEquals(line, healer().currentLine(), why); }

    // ---- #797: Back ----

    @Test void thePadsLeftStepsBackOneLine() throws Exception {
        open(farewell(), 2);
        padDpadLeft = true;
        frame();
        assertLine(Msg.EDGARD_TALE_READY, "D-pad or stick left is back (#1212)");
    }

    @Test void backspaceAndLeftStepBackOneLineAndAnyOtherKeyStillAdvances() throws Exception {
        open(farewell(), 2);
        assertLine(Msg.HEALER_TALE_HEROES, "two presses in");
        tap(Input.Keys.BACKSPACE);
        assertLine(Msg.EDGARD_TALE_READY, "Backspace goes back");
        tap(Input.Keys.LEFT);
        assertLine(Msg.HEALER_TALE_PRAISE, "Left goes back too (#1212)");
        tap(Input.Keys.SPACE);
        tap(Input.Keys.SPACE);
        assertLine(Msg.HEALER_TALE_HEROES, "forward again");
        tap(Input.Keys.A);
        assertLine(Msg.HEALER_TALE_BLESSING, "A advances, as before");
        tap(Input.Keys.BACKSPACE);
        assertLine(Msg.HEALER_TALE_HEROES, "and back again");
        assertTrue(healer().fullyRevealed(com.jlogicsoftware.kimeria.localization.Language.ENGLISH));
        assertEquals("HEALER", state());
    }

    @Test void thePadsBStepsBackThroughTheSamePathAndDoesNotAlsoAdvance() throws Exception {
        open(farewell(), 2);
        padB();
        assertLine(Msg.EDGARD_TALE_READY, "B goes back one line, not back and forward");
        padB();
        assertLine(Msg.HEALER_TALE_PRAISE, "once more");
        padB();
        assertLine(Msg.HEALER_TALE_PRAISE, "nothing before the first line");
        assertEquals("HEALER", state(), "B is not a pause");
    }

    @Test void aTapOnTheLeftOfTheBoxStepsBackAndAnyOtherTapAdvances() throws Exception {
        open(farewell(), 2);
        touchAt(LEFT_X, BOX_Y);
        assertLine(Msg.EDGARD_TALE_READY, "the left part goes back");
        touchAt(RIGHT_X, BOX_Y);
        assertLine(Msg.HEALER_TALE_HEROES, "the rest advances");
        touchAt(LEFT_X, BOX_Y);
        touchAt(LEFT_X, BOX_Y);
        assertLine(Msg.HEALER_TALE_PRAISE, "and stops on the first line");
        touchAt(LEFT_X, BOX_Y);
        assertLine(Msg.HEALER_TALE_PRAISE, "a tap there on the first line is spent");
    }

    @Test void aBackThatIsHeldFromTheOpeningOrTheReturnAnswersNothing() throws Exception {
        startPlaying();
        harness.held.add(Input.Keys.BACKSPACE); // held as the screen opens: a hold is not a press (D164)
        call("openScriptedHealer", new Class<?>[]{HealerDialogue.class}, farewell());
        frames(SETTLE_FRAMES);
        tap(Input.Keys.SPACE);
        assertLine(Msg.EDGARD_TALE_READY, "the held key did nothing, the new press advanced");
        harness.held.add(Input.Keys.BACKSPACE);
        frames(SETTLE_FRAMES);
        assertLine(Msg.EDGARD_TALE_READY, "held, it never repeats");
        harness.held.clear();
        frame();
        set("justReturned", true); // back from another window: the press that brought the player back answers nothing
        press(Input.Keys.BACKSPACE);
        assertLine(Msg.EDGARD_TALE_READY, "that frame answers nothing");
        harness.held.clear();
        frame(); // released
        tap(Input.Keys.BACKSPACE);
        assertLine(Msg.HEALER_TALE_PRAISE, "the next fresh press does");
    }

    @Test void backIsSpentAtTheChoicesAndNeverChoosesOrLeaves() throws Exception {
        HealerDialogue meeting = new HealerDialogue(false, false, false, false, false, false, true);
        open(meeting, 0);
        for (int i = 0; i < 8 && !healer().choosing(); i++) tap(Input.Keys.SPACE);
        assertTrue(healer().choosing());
        int selected = healer().selected();
        tap(Input.Keys.BACKSPACE);
        padB();
        touchAt(LEFT_X, BOX_Y);
        assertTrue(healer().choosing(), "the choice is still open");
        assertEquals(selected, healer().selected());
        assertEquals("HEALER", state());
    }

    // ---- #798: Esc stays the pause ----

    private void assertPausesAndResumesOnTheSameSpot(int key) throws Exception {
        Msg line = healer().currentLine();
        boolean choosing = healer().choosing();
        int selected = healer().selected();
        harness.held.clear();
        frame();
        tap(key);
        assertEquals("PAUSED", state(), "key " + Input.Keys.toString(key) + " opens the dialogue pause menu");
        assertTrue((boolean) get("pausedHealer"));
        assertEquals(line, healer().currentLine(), "nothing skipped");
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals("PAUSED", state(), "one press, one pause");
        pauseMenu().selected = 0; // Resume
        tap(Input.Keys.ENTER);
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals("HEALER", state(), "Resume returns to the conversation");
        assertEquals(line, healer().currentLine());
        assertEquals(choosing, healer().choosing());
        assertEquals(selected, healer().selected());
    }

    @Test void escAndTheSystemBackOpenThePauseMenuInATale() throws Exception {
        open(HealerDialogue.taleFairy(true), 0);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.ESCAPE);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.BACK);
        open(farewell(), 1);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.ESCAPE);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.BACK);
    }

    @Test void escAndTheSystemBackOpenThePauseMenuAtAChoiceAndNeverChoose() throws Exception {
        open(new HealerDialogue(false, false, false, false, false, false, true), 0);
        for (int i = 0; i < 8 && !healer().choosing(); i++) tap(Input.Keys.SPACE);
        assertTrue(healer().choosing());
        assertPausesAndResumesOnTheSameSpot(Input.Keys.ESCAPE);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.BACK);
        assertTrue(healer().choosing());
    }

    @Test void escPausesAgainAfterAResume() throws Exception {
        open(farewell(), 1);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.ESCAPE);
        assertPausesAndResumesOnTheSameSpot(Input.Keys.ESCAPE);
        tap(Input.Keys.SPACE);
        assertLine(Msg.HEALER_TALE_HEROES, "the conversation goes on after the pauses");
        assertPausesAndResumesOnTheSameSpot(Input.Keys.ESCAPE);
    }

    @Test void theEnterThatResumedAndIsStillHeldAnswersNothing() throws Exception {
        open(farewell(), 1);
        Msg line = healer().currentLine();
        tap(Input.Keys.ESCAPE);
        frames(SETTLE_FRAMES);
        press(Input.Keys.ENTER); // Resume, held through the way back and on
        frames(2 * SETTLE_FRAMES);
        assertEquals("HEALER", state());
        assertEquals(line, healer().currentLine());
        release(Input.Keys.ENTER);
        assertEquals(line, healer().currentLine());
    }

    // ---- the controller's Start pauses a conversation too (D198) ----

    private void startPauses() throws Exception {
        Msg line = healer().currentLine();
        boolean choosing = healer().choosing();
        padStart = true;
        frame();
        assertEquals("PAUSED", state(), "Start opens the dialogue pause menu");
        assertTrue((boolean) get("pausedHealer"));
        assertEquals(line, healer().currentLine(), "the press paused and did not advance");
        frames(SETTLE_FRAMES);
        assertEquals("PAUSED", state(), "one press, one pause");
        padStart = true;
        frame(); // Start closes the pause menu as it does in play
        harness.held.clear();
        frames(SETTLE_FRAMES);
        assertEquals("HEALER", state(), "Start again returns to the conversation");
        assertEquals(line, healer().currentLine());
        assertEquals(choosing, healer().choosing());
    }

    @Test void theControllersStartPausesATaleAnAChoiceAndAfterAResume() throws Exception {
        open(farewell(), 1);
        startPauses();
        startPauses();
        tap(Input.Keys.SPACE);
        assertLine(Msg.HEALER_TALE_HEROES, "the conversation goes on after the pauses");
        open(new HealerDialogue(false, false, false, false, false, false, true), 0);
        for (int i = 0; i < 8 && !healer().choosing(); i++) tap(Input.Keys.SPACE);
        assertTrue(healer().choosing());
        startPauses();
    }

    @Test void aHeldStartPausesOnceAndNeverAdvancesOrResumesByItself() throws Exception {
        open(farewell(), 1);
        Msg line = healer().currentLine();
        startHeld = true; // the press is an edge once; the hold goes on for many frames, through the pause menu
        frames(SETTLE_FRAMES);
        assertEquals("PAUSED", state(), "paused by the edge");
        assertEquals(line, healer().currentLine(), "the Start that paused did not also advance, and the hold did not either");
        startHeld = false;
        frames(2);
        assertEquals("PAUSED", state(), "releasing it does not resume");
        startHeld = true;
        frames(SETTLE_FRAMES); // a fresh press closes the menu, and the hold goes on through the way back (D326)
        assertEquals("HEALER", state());
        assertEquals(line, healer().currentLine());
        frames(SETTLE_FRAMES);
        assertEquals("HEALER", state(), "still held: no second pause from the hold");
        assertEquals(line, healer().currentLine());
        startHeld = false;
    }

    /** A pad as a plain class: {@code padBack} and {@code padStart} are down for the frame they are set in, {@code startHeld} stays down. */
    private final class StubPad implements Controller {
        private final ControllerMapping mapping;
        StubPad(ControllerMapping mapping) { this.mapping = mapping; }
        @Override public boolean getButton(int buttonCode) {
            return buttonCode == mapping.buttonDpadLeft ? padDpadLeft : buttonCode == mapping.buttonB ? padBack : buttonCode == mapping.buttonStart && (padStart || startHeld);
        }
        @Override public float getAxis(int axisCode) { return 0; }
        @Override public String getName() { return "stub"; }
        @Override public String getUniqueId() { return "stub"; }
        @Override public int getMinButtonIndex() { return 0; }
        @Override public int getMaxButtonIndex() { return 15; }
        @Override public int getAxisCount() { return 4; }
        @Override public boolean isConnected() { return true; }
        @Override public boolean canVibrate() { return false; }
        @Override public boolean isVibrating() { return false; }
        @Override public void startVibration(int duration, float strength) { }
        @Override public void cancelVibration() { }
        @Override public boolean supportsPlayerIndex() { return false; }
        @Override public int getPlayerIndex() { return 0; }
        @Override public void setPlayerIndex(int index) { }
        @Override public ControllerMapping getMapping() { return mapping; }
        @Override public com.badlogic.gdx.controllers.ControllerPowerLevel getPowerLevel() { return null; }
        @Override public void addListener(com.badlogic.gdx.controllers.ControllerListener listener) { }
        @Override public void removeListener(com.badlogic.gdx.controllers.ControllerListener listener) { }
    }
}
