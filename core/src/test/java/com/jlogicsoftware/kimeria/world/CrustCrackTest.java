package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.EnvironmentFx;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** When the Swamp's crust is heard to crack and to break, and the crumbs it throws (#1267), in the trial room of the crust: pieces of 16 px over the water at x 160 to 288, their top at y 304. */
class CrustCrackTest {
    private static final String CRACK = "crust_crack", BREAK = "crust_break", WOOD = "platform_crack";
    private static final int CRUST = 4;
    private static final float FLOOR = 304, FIRST = 160, END = 288, MIDDLE = 232;
    /** How long {@code crust_crack.wav} is (s), pinned by tools/test_generate_sounds.py to at most this. */
    private static final float CRACK_LENGTH = .26f;
    /** The same of {@code crust_break.wav}. */
    private static final float BREAK_LENGTH = .23f;
    /** The straw and the peat of bog-crust.grid. */
    private static final float[][] CRUST_COLOURS = {{.788f, .706f, .514f}, {.627f, .541f, .361f}, {.431f, .353f, .227f}};

    private record Heard(String sound, float at) {}

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private Level level;
    private float now;
    @TempDir Path directory;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private void room() {
        level = new Level(h.assets(), h.game(), new Player(h.assets(), h.game(), 0, 0), "swamp-trial", Rectangle::new);
        for (int i = 0; i < CRUST; i++) level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        level.roomRipple().clear();
        run(HeadlessLevelHarness.STEP, .5f, false);
        now = 0;
    }

    /** What the crust sounds in {@code seconds}, or until he has run past {@link #END}. */
    private List<Heard> run(float step, float seconds, boolean right) {
        List<Heard> heard = new ArrayList<>();
        for (int i = 0; i < Math.round(seconds / step) && (!right || level.player.hitboxBounds().x < END); i++) {
            h.held.clear();
            if (right) h.held.add(Input.Keys.D);
            h.sounds.clear();
            level.update(step);
            now += step;
            for (String s : h.sounds) if (s.equals(CRACK) || s.equals(BREAK) || s.equals(WOOD)) heard.add(new Heard(s, now));
        }
        return heard;
    }

    private void standInTheMiddle() {
        Rectangle b = level.player.hitboxBounds();
        level.player.position.add(MIDDLE - b.width / 2 - b.x, FLOOR - 1 - b.y - b.height);
        level.player.velocity.setZero();
    }

    private static List<Float> times(List<Heard> heard, String sound) { return heard.stream().filter(x -> x.sound.equals(sound)).map(Heard::at).toList(); }

    @ParameterizedTest @ValueSource(floats = {1 / 30f, 1 / 60f, 1 / 144f})
    void whoStopsOnItHearsItCrackAsHeLandsAndBreakAfterwards(float step) {
        room();
        standInTheMiddle();
        List<Heard> heard = run(step, 1, false);
        assertEquals(List.of(CRACK, BREAK), heard.stream().map(Heard::sound).toList(), heard.toString());
        assertTrue(heard.get(0).at <= .1f, "as his feet touch it: " + heard);
        assertEquals(TrapWarnings.CRUST_SECONDS, heard.get(1).at - heard.get(0).at, 1.5f * step, "the whole warning before the break: " + heard);
        assertTrue(CRACK_LENGTH < TrapWarnings.CRUST_SECONDS, "it is over before the break");
    }

    /** He treads on a piece every 0.12 s or so; the cracks stay apart, so do the breaks, every break has had a crack before it, and none is wood. */
    @Test void aRunnersCracksAndBreaksNeverOverlapThemselvesAndEveryBreakIsToldBefore() {
        room();
        List<Heard> heard = run(HeadlessLevelHarness.STEP, 5, true);
        assertFalse(level.player.isGotHit());
        List<Float> cracks = times(heard, CRACK), breaks = times(heard, BREAK);
        long trodden = level.ground.fallingPlatforms.stream().filter(p -> p.getX() >= FIRST && p.getX() < END && p.isFalling()).count();
        System.out.printf("CRUST run: cracks %s, breaks %s, pieces trodden and still there %d%n", cracks, breaks, trodden);
        assertTrue(cracks.size() >= 2, heard.toString());
        for (int i = 1; i < cracks.size(); i++) assertTrue(cracks.get(i) - cracks.get(i - 1) >= TrapWarnings.CRUST_SECONDS, "a rattle: " + cracks);
        assertTrue(breaks.size() >= 2, heard.toString());
        for (int i = 1; i < breaks.size(); i++) assertTrue(breaks.get(i) - breaks.get(i - 1) > BREAK_LENGTH, "a rattle: " + breaks);
        assertEquals(0, times(heard, WOOD).size(), "wood: " + heard);
        for (float at : breaks) assertTrue(cracks.stream().anyMatch(c -> c < at && at - c <= 2 * TrapWarnings.CRUST_SECONDS + .05f), "no crack before the break at " + at + ": " + heard);
    }

    /** He runs on to the crust and stops at any point of it: the piece that drops him is heard, however soon after another. */
    @Test void whoStopsAfterARunHearsThePieceUnderHimBreak() {
        for (int x = (int) FIRST + 20; x < END - 30; x += 3) {
            room();
            while (level.player.hitboxBounds().x < x) run(HeadlessLevelHarness.STEP, HeadlessLevelHarness.STEP, true);
            boolean dropped = false;
            float broke = -1;
            for (int i = 0; i < 60 && !dropped; i++) {
                float top = level.player.hitboxBounds().y;
                for (Heard e : run(HeadlessLevelHarness.STEP, HeadlessLevelHarness.STEP, false)) if (e.sound.equals(BREAK)) broke = e.at;
                dropped = level.player.hitboxBounds().y > top + .5f;
            }
            assertEquals(now, broke, 2.5f * HeadlessLevelHarness.STEP, "stopped at " + x + ": the break is heard as he drops");
            assertTrue(dropped, "stopped at " + x + ": the crust lets him down");
        }
    }

    /** Two pieces break one frame apart with the hero over them both: the second is heard only if he stands on it. */
    @Test void aSecondBreakIsHeardUnderHisFeetAndNotUnderHisJump() {
        for (boolean stands : new boolean[] {true, false}) {
            room();
            standInTheMiddle();
            if (!stands) level.player.position.y -= 30;
            TrapCues cues = new TrapCues(h.game(), level.fx, level.vines);
            Rectangle b = level.player.hitboxBounds();
            List<FallingPlatform> under = level.ground.fallingPlatforms.stream().filter(p -> p.getX() < b.x + b.width && p.getX() + 16 > b.x).toList();
            if (stands) level.player.position.y += FLOOR - b.y - b.height;
            FallingPlatform far = level.ground.fallingPlatforms.get(0);
            far.restore(new FallingPlatform.Snapshot(far.getX(), far.getY(), true, 0, .1f, true, 0, false));
            cues.crustGaveWay(far, level.player);
            level.fx.sounds.nextFrame();
            h.sounds.clear();
            cues.crustGaveWay(under.get(0), level.player);
            assertEquals(stands ? 1 : 0, h.sounds.stream().filter(BREAK::equals).count(), "stands " + stands);
            cues.roomBegins();
            level.fx.sounds.nextFrame();
            h.sounds.clear();
            cues.crustGaveWay(far, level.player);
            assertEquals(List.of(BREAK), h.sounds, "the first break of a room is heard");
        }
    }

    @Test void aBreakThrowsCrumbsOfStrawAndPeat() {
        room();
        standInTheMiddle();
        for (int i = 0; i < 60 && level.fx.environment.grit().count() == 0; i++) run(HeadlessLevelHarness.STEP, HeadlessLevelHarness.STEP, false);
        KimeriaParticleSystem grit = level.fx.environment.grit();
        long broken = level.ground.fallingPlatforms.stream().filter(FallingPlatform::hasDropped).count();
        assertTrue(broken > 0);
        assertEquals(EnvironmentFx.CRUMBS * broken, grit.count(), "every piece that breaks throws its own");
        for (int i = 0; i < grit.count(); i++) {
            int n = i;
            assertTrue(Stream.of(CRUST_COLOURS).anyMatch(c -> Math.abs(c[0] - grit.red(n)) < .001f && Math.abs(c[1] - grit.green(n)) < .001f && Math.abs(c[2] - grit.blue(n)) < .001f));
        }
    }

    /** He dies or leaves while a piece is cracking: the room begun again is not silent for it. */
    @Test void aRoomBegunAgainWhileAPieceCracksIsHeardFromItsFirstPiece() {
        room();
        standInTheMiddle();
        assertEquals(1, times(run(HeadlessLevelHarness.STEP, .15f, false), CRACK).size());
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        level.roomRipple().clear();
        run(HeadlessLevelHarness.STEP, .5f, false);
        standInTheMiddle();
        assertEquals(1, times(run(HeadlessLevelHarness.STEP, .15f, false), CRACK).size());
    }

    @Test void theLongerWarningsAssistPutsTheBreakOffAndNotTheCrack() {
        h.game().trapWarnings().toggle(new Settings(new HeadlessPreferences(new FileHandle(directory.resolve("prefs.xml").toFile()))));
        room();
        standInTheMiddle();
        List<Heard> heard = run(HeadlessLevelHarness.STEP, 1.2f, false);
        assertEquals(List.of(CRACK, BREAK), heard.stream().map(Heard::sound).toList());
        assertEquals(h.game().trapWarnings().duration(TrapWarnings.CRUST_SECONDS), heard.get(1).at - heard.get(0).at, .03f);
    }

    /** The crack belongs to the crust: a log's warning stays silent, and a saved warning that goes on is no new one. */
    @Test void onlyCrustCracksAndARestoredWarningDoesNot() {
        room();
        FallingPlatform piece = level.ground.fallingPlatforms.get(0);
        h.sounds.clear();
        piece.restore(new FallingPlatform.Snapshot(piece.getX(), piece.getY(), true, .2f, 0, true, 0, false));
        assertFalse(h.sounds.contains(CRACK), "at the restore itself");
        assertEquals(0, times(run(HeadlessLevelHarness.STEP, .1f, false), CRACK).size());
        level = h.room("forest-0", "forest-0-traps");
        h.sounds.clear();
        level.ground.fallingPlatforms.get(0).collideWithActor();
        assertFalse(h.sounds.contains(CRACK));
    }
}
