package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The scripted scenes of #977's monster step: what the eight monsters that move onto one base class (Beetle, Hedgehog, Snail, Owl, Magpie,
 * FlyingBeetle, Spider, Wolf) do with a body and with a revisit, kept exactly, differences between the monsters included. The blind and armed
 * runs of {@link RoomTraces} reach these moments only by chance (a stomp on a body still falling, a body passed by another monster, a wolf killed
 * in its lunge, a monster put back after the hero left); here each is staged through the real {@code Level}, frame by frame.
 * <p>
 * Each scene is a line of {@code src/test/resources/baseline/monster-bodies.txt}: the monster, the scene, the frame the monster was removed on
 * (or {@code never}), its last state, the box's last place, the largest rock (a twitch for the wolf), the hero's slowest vertical speed after the
 * scene's first frame (a bounce is negative) and a hash of every frame (state, place, rock, removed, hero speed). A difference names the lines
 * that moved. To rewrite the file on purpose, run the test with the environment variable {@code KIMERIA_BODIES_UPDATE=1}.
 */
class MonsterBodyScenesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int SETTLE = 90, SCENE = 120, STOMP_FROM = 3, WARM_UP = 60;
    private static final Path RECORD = Path.of("src/test/resources/baseline/monster-bodies.txt");

    /** A monster of the step: its test map and how to find it. */
    private record Mon(String name, String map, Class<? extends Enemy<?>> type) {
        Enemy<?> find(Level level) {
            for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
            throw new AssertionError(map + ": no " + name);
        }
    }

    private static final List<Mon> MONSTERS = List.of(
        new Mon("Beetle", "beetle-test", Beetle.class), new Mon("Hedgehog", "hedgehog-test", Hedgehog.class), new Mon("Snail", "snail-test", Snail.class),
        new Mon("Owl", "owl-test", Owl.class), new Mon("Magpie", "magpie-test", Magpie.class), new Mon("FlyingBeetle", "flying-beetle-test", FlyingBeetle.class),
        new Mon("Spider", "spider-test", Spider.class), new Mon("Wolf", "wolf-test", Wolf.class));

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** What a scene saw, frame by frame. */
    private static final class Log {
        final Enemy<?> monster;
        int frames, removedAt = -1;
        float rock, heroVy = Float.MAX_VALUE;
        long hash;

        Log(Enemy<?> monster) { this.monster = monster; }

        void frame(Level level, boolean first) {
            frames++;
            if (monster.isRemoved() && removedAt < 0) removedAt = frames;
            float r = reaction(monster);
            rock = Math.max(rock, Math.abs(r));
            if (!first) heroVy = Math.min(heroVy, level.player.velocity.y);
            hash = mix(hash + mix(state(monster).hashCode()) + mix(Float.floatToIntBits(monster.position.x) * 0x9E3779B1L + Float.floatToIntBits(monster.position.y))
                + mix(Float.floatToIntBits(r)) + (monster.isRemoved() ? 7 : 0) + (monster instanceof Remains b && b.isRemains() ? 11 : 0)
                + Float.floatToIntBits(level.player.velocity.y) * 31L + (monster.facingRight ? 3 : 5));
        }

        String line(String name, String scene) {
            return String.format("%s %s: removed %s, %s, box %.3f %.3f, rock %.4f, hero vy %s, %016x", name, scene, removedAt < 0 ? "never" : "at " + removedAt,
                state(monster), monster.position.x, monster.position.y, rock, heroVy == Float.MAX_VALUE ? "-" : String.format("%.1f", heroVy), hash);
        }
    }

    private static String state(Enemy<?> m) { return m.getState() == null ? "-" : m.getState().toString(); }

    private static float reaction(Enemy<?> m) {
        if (m instanceof Beetle b) return b.rockAngle();
        if (m instanceof Hedgehog b) return b.rockAngle();
        if (m instanceof Snail b) return b.rockAngle();
        if (m instanceof Owl b) return b.rockAngle();
        if (m instanceof Magpie b) return b.rockAngle();
        if (m instanceof FlyingBeetle b) return b.rockAngle();
        if (m instanceof Spider b) return b.rockAngle();
        return ((Wolf) m).twitch();
    }

    private static long mix(long v) {
        v += 0x9E3779B97F4A7C15L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }

    private void step(Level level, Log log, boolean first) { level.update(STEP); harness.pressed.clear(); if (log != null) log.frame(level, first); }

    /** The hero's feet just above the monster's box, falling onto it (the stomp of RemainsTest). */
    private static void stomper(Level level, Enemy<?> m) {
        Rectangle box = m.hitboxBoundsInto(new Rectangle());
        level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y - 48 - 1);
        level.player.velocity.set(0, 120);
    }

    /** The room as the game opens it: the hero far away at the left, finished appearing, the monster calm. Then it is killed as a fireball or a stone kills. */
    private Level quietlyKilled(Mon mon) {
        Level level = harness.roomOf(mon.map(), 0);
        level.player.position.set(32, level.player.position.y);
        for (int f = 0; f < WARM_UP; f++) step(level, null, true);
        mon.find(level).collidedWithActor(true);
        return level;
    }

    /** The hero let fall onto the body on the {@link #STOMP_FROM}th frame after a quiet kill, and the scene run until the body is gone: on one still falling (settle 0) or lying (settle {@link #SETTLE}). */
    private String stomp(Mon mon, int settle) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < settle; f++) step(level, log, true);
        for (int f = 0; f < SCENE && !m.isRemoved(); f++) {
            if (f == (settle > 0 ? 0 : STOMP_FROM)) stomper(level, m);   // once: he falls on from there, as in RemainsTest
            step(level, log, f == 0);
        }
        return log.line(mon.name(), settle == 0 ? "stomp while falling" : "stomp lying");
    }

    private String sword(Mon mon) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        m.hitBySword(level);
        for (int f = 0; f < 10; f++) step(level, log, false);
        return log.line(mon.name(), "sword on the body");
    }

    private String weapon(Mon mon, boolean fire) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        if (fire) ((Remains) m).burnUp(); else ((Remains) m).crumble();
        step(level, log, false);
        for (int f = 0; f < SCENE && !m.isRemoved(); f++) step(level, log, false);
        return log.line(mon.name(), fire ? "fire on the body" : "crumble on the body");
    }

    /** Another monster (a bat) flying over the lying body (D119): does it rock, and when. */
    private String passed(Mon mon) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        Rectangle box = ((Remains) m).remainsInto(new Rectangle());
        Bat bat = new Bat(harness.assets(), harness.game(), box.x - 48, box.y, 16, 16, false, 0, 6);
        bat.setPlayer(level.player);
        bat.setLevel(level);
        level.objects.add(bat);
        for (int f = 0; f < SETTLE; f++) step(level, log, false);
        return log.line(mon.name(), "passed by a monster");
    }

    /** Left alive and put back by a revisit after it has been acting for a while: where and in what state it stands, and what it does next. */
    private String revisit(Mon mon) {
        Level level = harness.roomOf(mon.map(), 0);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < 4 * SETTLE; f++) step(level, log, true);
        String before = where(m);
        m.revisit(new Player(harness.assets(), harness.game(), 0, 0));
        String back = where(m);
        Log after = new Log(m);
        for (int f = 0; f < SETTLE; f++) { level.update(STEP); after.frame(level, true); }
        return String.format("%s revisit: before %s; put back %s; %d frames on %s, hash %016x", mon.name(), before, back, SETTLE, where(m), after.hash);
    }

    private static String where(Enemy<?> m) { return String.format("%s at %.3f %.3f facing %s", state(m), m.position.x, m.position.y, m.facingRight ? "right" : "left"); }

    /**
     * The wolf killed in its lunge slides on to the line's end, over the floor (D101). The hero stands {@code gap} px from its muzzle, on its left
     * ({@code fromRight} false) or its right. A line is traced at the commit; a floor that has gone since (a support that crumbled) leaves the slide
     * over air, which {@code lengthen} stages by drawing the line that many px longer.
     */
    private String lungeKilled(String map, String scene, boolean fromRight, float gap, int framesIntoLunge, float lengthen) {
        Level level = harness.roomOf(map, 0);
        Wolf w = (Wolf) new Mon("Wolf", map, Wolf.class).find(level);
        Log log = new Log(w);
        for (int f = 0; f < WARM_UP; f++) step(level, null, true);
        float right = fromRight ? w.position.x + Wolf.FRAME_WIDTH + gap + HeroBody.RIGHT : w.jawFrontX() - gap;
        level.player.position.set(right - HeroBody.RIGHT, 320 - 48);
        for (int f = 0; f < 60 * 4 && w.state() != Wolf.State.LUNGE; f++) {
            level.player.velocity.setZero();
            step(level, log, true);
        }
        assertEquals(Wolf.State.LUNGE, w.state(), map + ": the wolf lunges at the hero standing " + gap + " px from its muzzle");
        for (int f = 0; f < framesIntoLunge; f++) { level.player.velocity.setZero(); step(level, log, true); }
        if (lengthen != 0) setField(w, "lungeToX", w.lungeTargetX() + (w.facingRight ? lengthen : -lengthen));
        w.collidedWithActor(true);
        for (int f = 0; f < SETTLE; f++) { level.player.velocity.setZero(); step(level, log, false); }
        return log.line("Wolf", scene);
    }

    private static void setField(Wolf w, String name, float value) {
        try {
            var field = Wolf.class.getDeclaredField(name);
            field.setAccessible(true);
            field.setFloat(w, value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private List<String> scenes() {
        List<String> lines = new ArrayList<>();
        for (Mon mon : MONSTERS) {
            lines.add(stomp(mon, 0));
            lines.add(stomp(mon, SETTLE));
            lines.add(sword(mon));
            lines.add(weapon(mon, true));
            lines.add(weapon(mon, false));
            lines.add(passed(mon));
            lines.add(revisit(mon));
        }
        lines.add(lungeKilled("wolf-test", "killed in its lunge on the flat", false, 40, 3, 0));
        lines.add(lungeKilled("wolf-test", "killed late in its lunge on the flat", false, 40, 12, 0));
        lines.add(lungeKilled("wolf-steps", "killed in its lunge at the steps", false, 40, 3, 0));
        lines.add(lungeKilled("wolf-route", "killed in its lunge on the legs", false, 40, 3, 0));
        lines.add(lungeKilled("wolf-edge", "killed in its lunge, the floor gone at the line's end", true, 20, 3, 100));
        lines.add(lungeKilled("wolf-edge", "killed as it starts its lunge, the floor gone at the line's end", true, 20, 0, 40));
        return lines;
    }

    @Test void theBodiesAndTheRevisitsDoWhatTheyDidBefore() throws IOException {
        String now = String.join("\n", scenes()) + "\n";
        if (System.getenv("KIMERIA_BODIES_UPDATE") != null) { Files.createDirectories(RECORD.getParent()); Files.writeString(RECORD, now); return; }
        assertTrue(Files.exists(RECORD), RECORD + " is missing: run once with KIMERIA_BODIES_UPDATE=1");
        List<String> want = Files.readAllLines(RECORD), got = List.of(now.split("\n"));
        List<String> moved = new ArrayList<>();
        for (int i = 0; i < Math.max(want.size(), got.size()); i++) {
            String w = i < want.size() ? want.get(i) : "(none)", g = i < got.size() ? got.get(i) : "(none)";
            if (!w.equals(g)) moved.add("record: " + w + "\n   now: " + g);
        }
        assertTrue(moved.isEmpty(), moved.size() + " scenes differ from " + RECORD + ":\n" + String.join("\n", moved));
    }

    @Test void theScenesAreTheSameTwice() {
        assertEquals(scenes(), scenes(), "a scene must not depend on the one before it");
    }
}
