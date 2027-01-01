package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** When the mire of {@code swamp-mire} is heard and splashes (#782): the pools lie at y 304, the first at x 192 to 256 and the second at 480 to 688. */
class MireCuesTest {
    private static final float STEP = HeadlessLevelHarness.STEP, SURFACE = 304, BANK_EDGE = 192, POOL_MIDDLE = 224;
    /** Measured 0.0 B/frame (2027-01-01); the ceiling is the 8 B of the other isolated paths. */
    private static final double CEILING = 8;

    private record Heard(String sound, float at, float depth) {}

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private Level level;

    @BeforeEach void setUp() {
        h.setUp();
        h.playSounds = true;
        level = h.room("swamp-1", "swamp-mire");
        level.objects.removeIf(o -> o instanceof Enemy<?>);
    }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** Stands him with the middle of his body at {@code x}, his feet {@code above} px over the floor line. */
    private void stand(float x, float above) {
        Player hero = level.player;
        Rectangle box = hero.hitboxBounds();
        hero.position.x += x - (box.x + box.width / 2);
        hero.position.y += SURFACE - above - (box.y + box.height);
        hero.velocity.setZero();
        h.sounds.clear();
    }

    /** What sounds of the mire, of dust and of his death in {@code seconds}, each with its moment and how deep his feet were. */
    private List<Heard> run(float seconds, float step) {
        List<Heard> heard = new ArrayList<>();
        for (int i = 1; i <= Math.round(seconds / step); i++) {
            h.sounds.clear();
            level.update(step);
            h.pressed.clear();
            Rectangle box = level.player.hitboxBounds();
            for (String s : h.sounds) if (s.startsWith("mire_") || s.equals("dust_puff") || s.equals("hit")) heard.add(new Heard(s, i * step, box.y + box.height - SURFACE));
        }
        return heard;
    }

    private static List<String> names(List<Heard> heard) { return heard.stream().map(Heard::sound).toList(); }

    private List<String> jump(float seconds) {
        h.held.add(Input.Keys.J);
        h.pressed.add(Input.Keys.J);
        List<String> heard = names(run(seconds, STEP));
        h.held.clear();
        return heard;
    }

    /** All the way down: one sound at each depth, half a second apart, and the last one only when no jump helps any more. */
    @ParameterizedTest @ValueSource(floats = {1 / 30f, 1 / 60f, 1 / 144f})
    void whoStandsInItHearsEachDepthOnceAndThenDrowns(float step) {
        stand(POOL_MIDDLE, 1);
        List<Heard> heard = run(2.2f, step);
        assertEquals(List.of("mire_step", "mire_pull", "mire_deep", "mire_drown", "hit"), names(heard));
        float in = heard.get(0).at;
        float[] after = {0, .5f, 1, 1.5f, 1.75f};
        for (int i = 0; i < after.length; i++) assertEquals(after[i], heard.get(i).at - in, .05f, heard.get(i).toString());
        assertTrue(heard.get(2).depth < Player.QUICKSAND_FREE_DEPTH - 7, "the warning leaves him time to jump: " + heard.get(2));
        assertTrue(heard.get(3).depth > Player.QUICKSAND_FREE_DEPTH, "told only when it is too late: " + heard.get(3));
    }

    @Test void aJumpTearsHimFreeWithoutDustAndTheCountBeginsAgain() {
        stand(POOL_MIDDLE, 1);
        assertEquals(List.of("mire_step", "mire_pull"), names(run(.7f, STEP)));
        int before = level.fx.environment.dust().count();
        assertEquals("mire_free", jump(STEP).get(0));
        assertEquals(before, level.fx.environment.dust().count(), "no dust out of mire");
        assertEquals(List.of("mire_step", "mire_pull"), names(run(1.2f, STEP)), "he lands in it again: no dust, and the depths count anew");
    }

    /** Hopping as the learned way does, a jump about as soon as he lands, he hears in and out and never the pull. */
    @Test void whoHopsOnHearsNoPull() {
        stand(584, 1);
        List<String> heard = new ArrayList<>(names(run(.1f, STEP)));
        for (int hop = 0; hop < 4; hop++) {
            heard.addAll(jump(STEP));
            for (int i = 0; i < 90 && !level.player.isOnGround(); i++) heard.addAll(names(run(STEP, STEP)));
            heard.addAll(names(run(.1f, STEP)));
        }
        assertEquals(4, heard.stream().filter("mire_free"::equals).count(), heard.toString());
        assertEquals(5, heard.stream().filter("mire_step"::equals).count(), heard.toString());
        assertFalse(heard.contains("mire_pull") || heard.contains("mire_deep") || heard.contains("dust_puff"), heard.toString());
    }

    /** Pressed just before he lands, the jump goes off as he touches the mire: one sound, and neither a splash before it nor dust. */
    @Test void aJumpPressedBeforeTheLandingIsHeardOnlyTearingFree() {
        stand(POOL_MIDDLE, 20);
        level.player.setOnGround(false);
        List<String> heard = new ArrayList<>();
        for (int i = 0; i < 60 && level.player.hitboxBounds().y + level.player.hitboxBounds().height < SURFACE - 6; i++) heard.addAll(names(run(STEP, STEP)));
        heard.addAll(jump(.2f));
        assertEquals(List.of("mire_free"), heard);
    }

    /** At each depth that sounds a few bubbles come up, never under the surface, which is drawn over them. */
    @Test void bubblesComeUpWithEverySoundOnTheWayDown() {
        stand(POOL_MIDDLE, 1);
        int before = 0, told = 0;
        for (int i = 0; i < 1.7f / STEP; i++) {
            List<String> heard = names(run(STEP, STEP));
            var grit = level.fx.environment.grit();
            if (heard.contains("mire_pull") || heard.contains("mire_deep") || heard.contains("mire_drown")) { told++; assertTrue(grit.count() > before, heard + " without bubbles"); }
            for (int n = 0; n < grit.count(); n++) assertTrue(grit.y(n) <= SURFACE, "a speck at y " + grit.y(n));
            before = grit.count();
        }
        assertEquals(3, told);
    }

    /** He squats as on any ground, though no dust rises. */
    @Test void aFallIntoItShowsTheLandingSquat() {
        stand(POOL_MIDDLE, 60);
        level.player.setOnGround(false);
        int landRow = 12;
        com.badlogic.gdx.math.GridPoint2 cell = new com.badlogic.gdx.math.GridPoint2();
        List<String> heard = new ArrayList<>();
        for (int i = 0; i < 90 && !heard.contains("mire_step"); i++) heard.addAll(names(run(STEP, STEP)));
        assertEquals(List.of("mire_step"), heard);
        run(STEP, STEP); // the landing frame itself still shows the fall
        level.player.currentCell(cell);
        assertEquals(landRow, cell.y, "the land clip's row");
    }

    /** Something else kills him in the frame that brings him to the gulp: the mire says nothing over his death. */
    @Test void whoIsKilledInItHearsNoMoreOfIt() {
        stand(POOL_MIDDLE, 1);
        assertEquals(List.of("mire_step"), names(run(.45f, STEP)));
        level.player.position.y += 2;
        level.player.collidedWithActor(true);
        assertTrue(level.player.isGotHit());
        h.sounds.clear();
        level.mire.update(level.player);
        assertEquals(List.of(), h.sounds);
        assertTrue(names(run(1.5f, STEP)).stream().noneMatch(s -> s.startsWith("mire_")), "the mire over his death");
    }

    @Test void besideItNothingSounds() {
        float half = level.player.hitboxBounds().width / 2;
        for (float x : new float[] {BANK_EDGE - half - 1, BANK_EDGE - half, BANK_EDGE, BANK_EDGE + half - 1}) { // up to one pixel of his feet on the bank
            stand(x, 0);
            assertEquals(List.of(), names(run(3, STEP)), "standing at x " + x);
        }
        assertTrue(jump(1).stream().noneMatch(s -> s.startsWith("mire_")), "a jump from the bank back on to it is a dry one");
    }

    @Test void nothingSoundsWithTheSoundOffButItStillSplashes() {
        h.playSounds = false;
        stand(POOL_MIDDLE, 1);
        assertEquals(0, level.fx.environment.grit().count());
        assertEquals(List.of(), names(run(3 * STEP, STEP)));
        assertTrue(level.fx.environment.grit().count() > 0);
    }

    @Test void theMireCuesAllocateNothingPerFrame() {
        stand(POOL_MIDDLE, 0);
        Player hero = level.player;
        float top = hero.position.y;
        int[] most = {0};
        com.jlogicsoftware.kimeria.GameContext quiet = (com.jlogicsoftware.kimeria.GameContext) java.lang.reflect.Proxy.newProxyInstance(getClass().getClassLoader(),
            new Class<?>[] {com.jlogicsoftware.kimeria.GameContext.class}, (proxy, method, args) -> method.getReturnType() == boolean.class ? false : null);
        MireCues cues = new MireCues(quiet, level.fx, level.ground);
        hero.setOnGround(true);
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            int frame = i % 120;
            hero.position.y = top + frame * 16 * STEP;
            if (frame == 119) cues.tornFree(hero);
            hero.setOnGround(frame != 119); // torn free: the next dip begins anew
            cues.update(hero);
            level.fx.environment.update(STEP);
            most[0] = Math.max(most[0], level.fx.environment.grit().count());
        });
        assertTrue(most[0] >= 7, "the scene must splash: " + most[0]);
        System.out.printf("ALLOCATION mire cues: %.1f B/frame (ceiling %.1f)%n", bytes, CEILING);
        assertTrue(bytes <= CEILING, "the mire's cues allocate " + bytes + " B/frame");
    }
}
