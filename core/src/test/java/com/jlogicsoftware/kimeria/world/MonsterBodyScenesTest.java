package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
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
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The scripted scenes of #977's monster step: what the eight monsters that move onto one base class (Beetle, Hedgehog, Snail, Owl, Magpie,
 * FlyingBeetle, Spider, Wolf) do with a body and with a revisit, kept exactly, differences between the monsters included. The blind and armed
 * runs of {@link RoomTraces} reach these moments only by chance (a stomp on a body still falling, a body passed by another monster, a wolf killed
 * in its lunge, a monster put back after the hero left); here each is staged through the real {@code Level}, frame by frame.
 * <p>
 * Each scene is a line of {@code src/test/resources/baseline/monster-bodies.txt}: the monster, the scene, the frame the monster was removed on
 * (or {@code never}), its last state, the box's last place, the largest rock (0 for a soft body, which nobody moves, D291), the hero's slowest vertical speed after the
 * scene's first frame (a bounce is negative) and a hash of every frame (state, place, rock, removed, hero speed). A difference names the lines
 * that moved. To rewrite the file on purpose, run the test with the environment variable {@code KIMERIA_BODIES_UPDATE=1}.
 */
class MonsterBodyScenesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int SETTLE = 90, SCENE = 120, STOMP_FROM = 3, WARM_UP = 60, BESIDE = 110;
    private static final Path DIR = Path.of("src/test/resources/baseline"), RECORD = DIR.resolve("monster-bodies.txt");
    /** The side trips of one level, in the level's own folder: they change when its rooms move. */
    private static final String SIDE_TRIPS = "side-trips.txt";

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
    private final class Log {
        final int firstSound = 0;
        int chips, poof, flames;
        String chipAt = "-", flameAt = "-", wispAt = "-";
        boolean burned;
        final Enemy<?> monster;
        int frames, removedAt = -1;
        float rock, heroVy = Float.MAX_VALUE;
        long hash;

        Log(Enemy<?> monster) { this.monster = monster; }

        void frame(Level level, boolean first) {
            frames++;
            var hard = level.fx.remains.hard();
            if (chips == 0 && !state(monster).equals("BURN")) for (int i = 0; i < hard.count(); i++) chips = chips * 31 + Float.floatToIntBits(hard.red(i)) + Float.floatToIntBits(hard.green(i)) * 7 + Float.floatToIntBits(hard.blue(i)) * 13;
            if (poof == 0) poof = poofs(level);
            if (chipAt.equals("-") && chips != 0) chipAt = where(hard, KimeriaParticleSystem.KIND_GRIT, monster);
            if (state(monster).equals("BURN")) burned = true;
            if (burned && monster.isRemoved() && wispAt.equals("-")) wispAt = where(level.fx.remains.soft(), KimeriaParticleSystem.KIND_SMOKE, monster);
            if (flames == 0 && state(monster).equals("BURN")) { String f = where(hard, KimeriaParticleSystem.KIND_FLAME, monster); if (!f.equals("-")) { flames = 1; flameAt = f + " glow " + where(level.fx.remains.soft(), KimeriaParticleSystem.KIND_GLOW, monster); } }
            if (monster.isRemoved() && removedAt < 0) removedAt = frames;
            float r = reaction(monster);
            rock = Math.max(rock, Math.abs(r));
            if (!first) heroVy = Math.min(heroVy, level.player.velocity.y);
            hash = mix(hash + mix(state(monster).hashCode()) + mix(Float.floatToIntBits(monster.position.x) * 0x9E3779B1L + Float.floatToIntBits(monster.position.y))
                + mix(Float.floatToIntBits(r)) + (monster.isRemoved() ? 7 : 0) + (monster instanceof Remains b && b.isRemains() ? 11 : 0)
                + Float.floatToIntBits(level.player.velocity.y) * 31L + (monster.facingRight ? 3 : 5));
        }

        String line(String name, String scene) {
            return String.format(Locale.ROOT, "%s %s: removed %s, %s, box %.3f %.3f, rock %.4f, hero vy %s, %016x, chips %08x at %s, flames %s, wisp %s, poof %08x, sounds %s", name, scene, removedAt < 0 ? "never" : "at " + removedAt,
                state(monster), monster.position.x, monster.position.y, rock, heroVy == Float.MAX_VALUE ? "-" : String.format(Locale.ROOT, "%.1f", heroVy), hash, chips, chipAt, flameAt, wispAt, poof, harness.sounds.subList(firstSound, harness.sounds.size()));
        }
    }

    /**
     * How many particles of one kind there are and where, against the body: the mean's offset from the body's middle and its floor line, in
     * whole 16 px (the effects' random streams are seeded from the clock, so only what no draw can move is recorded: a count, a coarse place), or {@code -}.
     */
    private static String where(KimeriaParticleSystem ps, byte kind, Enemy<?> m) {
        int n = 0;
        float sx = 0, sy = 0;
        for (int i = 0; i < ps.count(); i++) if (ps.kind(i) == kind) { n++; sx += ps.x(i); sy += ps.y(i); }
        if (n == 0) return "-";
        Rectangle box = ((Remains) m).remainsInto(new Rectangle());
        return String.format(Locale.ROOT, "%d@%d,%d", n, Math.round((sx / n - (box.x + box.width / 2)) / 24), Math.round((sy / n - (box.y + box.height) + 7) / 16));
    }

    /** Which effects draw the death's poof, how many puffs and in what colours; 0 before it is due. */
    private static int poofs(Level l) {
        var fx = new KimeriaParticleSystem[]{l.fx.beetle.soft(), l.fx.hedgehog.soft(), l.fx.snail.soft(), l.fx.owl.soft(), l.fx.magpie.soft(), l.fx.spider.soft(), l.fx.wolf.soft()};
        int h = 0;
        for (int k = 0; k < fx.length; k++) for (int i = 0; i < fx[k].count(); i++) h += (k + 1) * 31 + Float.floatToIntBits(fx[k].red(i)) + Float.floatToIntBits(fx[k].green(i)) * 7 + Float.floatToIntBits(fx[k].blue(i)) * 13;
        return h;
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
        return ((Wolf) m).rockAngle();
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
        harness.sounds.clear();
        level.fx.beetle.clear(); level.fx.hedgehog.clear(); level.fx.snail.clear(); level.fx.owl.clear(); level.fx.magpie.clear(); level.fx.spider.clear(); level.fx.wolf.clear();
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

    /** A fall onto a lying body whose feet were 3 px below its top on the frame before (2 to 4 px is the beetle's tolerance): does it count as a stomp. */
    private String stompLate(Mon mon) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        Rectangle box = m.hitboxBoundsInto(new Rectangle());
        level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y - 48 + 3);
        level.player.velocity.set(0, 120);
        for (int f = 0; f < 30 && !m.isRemoved(); f++) step(level, log, f == 0);
        return log.line(mon.name(), "fall 3 px late onto the lying body");
    }

    private String sword(Mon mon) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        m.hitBySword();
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

    /** The sword or fire on a body two frames after the kill: still falling, when it was killed in the air. */
    private String weaponEarly(Mon mon, boolean fire) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < 2; f++) step(level, log, true);
        if (fire) ((Remains) m).burnUp(); else m.hitBySword();
        for (int f = 0; f < SETTLE; f++) step(level, log, false);
        return log.line(mon.name(), fire ? "fire on the fresh body" : "sword on the fresh body");
    }

    /**
     * The hero beside the body, from outside: he walks up to it (a push on arrival), stands by it, and walks away (a push on leaving). Before
     * it has settled ({@code settle} 0) all of it happens while it still falls, which rocks it too (D291); or on one lying.
     */
    private String heroBeside(Mon mon, int settle) {
        Level level = quietlyKilled(mon);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < settle; f++) step(level, log, true);
        int arrive = settle == 0 ? 14 : 39;   // arriving at once while it falls: it falls for only a few frames
        for (int f = 0; f < BESIDE; f++) {
            float offset = f <= arrive ? -2 - 2 * (arrive - f) : f < arrive + 30 ? -2 : -2 + 2 * (f - arrive - 30);
            float vx = f <= arrive || f >= arrive + 30 ? 120 : 0;
            Rectangle box = m.hitboxBoundsInto(new Rectangle());
            level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE + offset, box.y + box.height - 48);
            level.player.velocity.set(vx, 0);
            step(level, log, f == 0);
        }
        return log.line(mon.name(), settle == 0 ? "hero beside it while falling" : "hero walks to it, stands and leaves");
    }

    /** A spider killed high on its thread: the hero, beside the column, steps under the falling body (D103, D119). */
    private String spiderOffItsThread(int act) {
        harness.invulnerable = true;
        Level level = harness.roomOf("spider-drop", 0);
        Spider s = (Spider) new Mon("Spider", "spider-drop", Spider.class).find(level);
        for (int f = 0; f < 600 && !(s.state() == Spider.State.REEL && s.position.y < 262); f++) {
            float x = s.state() == Spider.State.SET || s.state() == Spider.State.DROP || s.state() == Spider.State.REEL ? 503 : 463;
            level.player.position.set(x - HeroBody.CENTRE, 320 - 48);
            level.player.velocity.setZero();
            step(level, null, true);
        }
        assertEquals(Spider.State.REEL, s.state());
        harness.sounds.clear();
        s.collidedWithActor(true);
        Log log = new Log(s);
        for (int f = 0; f < SETTLE && !s.isRemoved(); f++) {
            if (act == 0) { level.player.position.set(463 + Math.max(0, 40 - 2 * f) - HeroBody.CENTRE, 320 - 48); level.player.velocity.set(f < 20 ? -120 : 0, 0); }
            else if (f == 2) s.hitBySword();
            step(level, log, false);
        }
        harness.invulnerable = false;
        return log.line("Spider", act == 0 ? "off its thread, the hero steps under it" : "off its thread, sword in the air");
    }

    /** A snail killed over a pit: its body has no floor, falls out of the room and is gone (nothing is left lying in the air). */
    private String snailOverPit() {
        Level level = harness.roomOf("snail-pit", 0);
        Snail s = new Snail(harness.assets(), harness.game(), 100, 320 - 16, 24, 16, 0, 0);
        s.setPlayer(level.player);
        s.setRoom(level.ground, level.fx);
        level.objects.add(s);
        Log log = new Log(s);
        harness.sounds.clear();
        s.collidedWithActor(true);
        for (int f = 0; f < SCENE && !s.isRemoved(); f++) step(level, log, true);
        return log.line("Snail", "body over a pit");
    }

    /** An owl or a magpie that has seen the hero (it turned to him, or took aim), then put back by a revisit: calm on its bough, facing as it spawned. */
    private String revisitActed(Mon mon) {
        harness.invulnerable = true;
        Level level = harness.roomOf(mon.map(), 0);
        Enemy<?> m = mon.find(level);
        Log log = new Log(m);
        java.util.Set<String> seen = new java.util.TreeSet<>();
        Rectangle home = m.hitboxBoundsInto(new Rectangle());
        for (int f = 0; f < 4 * SETTLE; f++) {
            Rectangle box = m.hitboxBoundsInto(new Rectangle());
            level.player.position.set(home.x + home.width / 2 - HeroBody.CENTRE - 90, box.y + box.height - 48);   // on its left, so it turns from the way it spawned
            level.player.velocity.setZero();
            step(level, log, true);
            seen.add(state(m));
        }
        harness.invulnerable = false;
        String before = where(m);
        m.revisit(new Player(harness.assets(), harness.game(), 0, 0));
        String back = where(m);
        Log after = new Log(m);
        for (int f = 0; f < SETTLE; f++) { level.update(STEP); after.frame(level, true); }
        return String.format(Locale.ROOT, "%s revisit after acting (states %s): before %s; put back %s; %d frames on %s, hash %016x", mon.name(), seen, before, back, SETTLE, where(m), after.hash);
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
        bat.setRoom(level.ground, level.fx);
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
        return String.format(Locale.ROOT, "%s revisit: before %s; put back %s; %d frames on %s, hash %016x", mon.name(), before, back, SETTLE, where(m), after.hash);
    }

    private static String where(Enemy<?> m) { return String.format(Locale.ROOT, "%s at %.3f %.3f facing %s", state(m), m.position.x, m.position.y, m.facingRight ? "right" : "left"); }

    /**
     * The wolf killed in its lunge slides on to the line's end, over the floor (D101). The hero stands {@code gap} px from its muzzle, on its left
     * ({@code fromRight} false) or its right. A line is traced at the commit; a floor that has gone since (a support that crumbled) leaves the slide
     * over air, which {@code lengthen} stages by drawing the line that many px longer.
     */
    private String lungeKilled(String map, String scene, boolean fromRight, float gap, int framesIntoLunge, float lengthen) {
        harness.sounds.clear();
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

    /** The lines of every record file: the scenes of the test maps, and each level's side trips. */
    private Map<Path, List<String>> scenes() {
        List<String> lines = new ArrayList<>();
        Map<Path, List<String>> files = new LinkedHashMap<>(Map.of(RECORD, lines));
        for (Mon mon : MONSTERS) {
            lines.add(stomp(mon, 0));
            lines.add(stomp(mon, SETTLE));
            lines.add(stompLate(mon));
            lines.add(sword(mon));
            lines.add(weapon(mon, true));
            lines.add(weapon(mon, false));
            lines.add(passed(mon));
            lines.add(heroBeside(mon, 0));
            lines.add(weaponEarly(mon, false));
            lines.add(weaponEarly(mon, true));
            lines.add(heroBeside(mon, SETTLE));
            lines.add(revisit(mon));
            if (mon.type() == Owl.class || mon.type() == Magpie.class) lines.add(revisitActed(mon));
        }
        lines.add(spiderOffItsThread(0));
        lines.add(spiderOffItsThread(1));
        lines.add(snailOverPit());
        lines.add(lungeKilled("wolf-test", "killed in its lunge on the flat", false, 40, 3, 0));
        lines.add(lungeKilled("wolf-test", "killed late in its lunge on the flat", false, 40, 12, 0));
        lines.add(lungeKilled("wolf-steps", "killed in its lunge at the steps", false, 40, 3, 0));
        lines.add(lungeKilled("wolf-route", "killed in its lunge on the legs", false, 40, 3, 0));
        lines.add(lungeKilled("wolf-edge", "killed in its lunge, the floor gone at the line's end", true, 20, 3, 100));
        lines.add(lungeKilled("wolf-edge", "killed as it starts its lunge, the floor gone at the line's end", true, 20, 0, 40));
        sideTrips(files);
        return files;
    }

    /** Every long room with a cave: its monsters act for 4 s, the hero goes into the cave and comes back, and they act on for 1.5 s. */
    private void sideTrips(Map<Path, List<String>> files) {
        harness.invulnerable = true;
        RoomTraces traces = new RoomTraces(harness);
        for (RoomTraces.Room room : traces.rooms()) {
            if (!room.cave()) continue;
            Level level = harness.room(room.map(), room.longRoom());
            for (int f = 0; f < 240; f++) level.update(STEP);
            RoomLayout.Decoy decoy = level.roomLayout.decoyNamed(room.side());
            if (decoy.den()) RoomTraces.enterSide(level, harness, decoy); // a wolf den (#995) is entered by its fall, not through a portal
            else {
                Rectangle portal = decoy.rect();
                level.player.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
                level.beginLeaving();
                level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
            }
            assertTrue(level.inSideRoom(), room.name());
            level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
            long hash = 0; int n = 0;
            for (int f = 0; f < SETTLE; f++) {
                long sum = 0;
                for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Enemy<?> e) {
                    if (f == 0) n++;
                    sum += mix(mix(state(e).hashCode()) + Float.floatToIntBits(e.position.x) * 31L + Float.floatToIntBits(e.position.y));
                }
                hash = mix(hash + sum);
                level.update(STEP);
            }
            files.computeIfAbsent(DIR.resolve(room.map()).resolve(SIDE_TRIPS), p -> new ArrayList<>()).add(room.longRoom() + " after its cave: " + n + " monsters, " + String.format(Locale.ROOT, "%016x", hash));
        }
        harness.invulnerable = false;
    }

    @Test void theBodiesAndTheRevisitsDoWhatTheyDidBefore() throws IOException {
        Map<Path, List<String>> now = scenes();
        if (System.getenv("KIMERIA_BODIES_UPDATE") != null) {
            for (var file : now.entrySet()) { Files.createDirectories(file.getKey().getParent()); Files.writeString(file.getKey(), String.join("\n", file.getValue()) + "\n"); }
            return;
        }
        List<String> moved = new ArrayList<>();
        for (var file : now.entrySet()) {
            assertTrue(Files.exists(file.getKey()), file.getKey() + " is missing: run once with KIMERIA_BODIES_UPDATE=1");
            List<String> want = Files.readAllLines(file.getKey()), got = file.getValue();
            for (int i = 0; i < Math.max(want.size(), got.size()); i++) {
                String w = i < want.size() ? want.get(i) : "(none)", g = i < got.size() ? got.get(i) : "(none)";
                if (!w.equals(g)) moved.add(file.getKey() + "\n record: " + w + "\n   now: " + g);
            }
        }
        try (var recorded = Files.walk(DIR)) {
            recorded.filter(p -> p.endsWith(SIDE_TRIPS) && !now.containsKey(p)).forEach(p -> moved.add(p + ": its level has no cave now"));
        }
        assertTrue(moved.isEmpty(), moved.size() + " scenes differ from the record:\n" + String.join("\n", moved));
    }

    @Test void theScenesAreTheSameTwice() {
        assertEquals(scenes(), scenes(), "a scene must not depend on the one before it");
    }
}
