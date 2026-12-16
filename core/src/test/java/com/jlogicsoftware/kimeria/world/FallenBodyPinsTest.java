package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FallenEnemy;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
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
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What {@code FallenEnemy} does with a body, kept exactly before it moves onto shared code (#977, package 5): the Bat, the RedMob and the
 * YellowMob, which nothing but {@code RemainsTest} and the traces looked at. Each scene is a line of
 * {@code src/test/resources/baseline/fallen-pins.txt}: the monster, the scene, the frame it was removed on, its last state, its last place, the
 * largest rock and twitch, the darkest colour it was drawn in, the hero's slowest vertical speed, the effects seen (chips, flames, glow, wisp, and
 * whether any poof or fade colour was drawn), the sounds, and a hash of every frame's state, place, rock, twitch and every draw it made on a
 * {@link DrawLog} (picture, place, origin, scale, rotation, colour as bits). The scenes: a live monster drawn, a body killed facing either way
 * and left lying or burnt early or late, the sword, a stomp falling, lying and 3 px late, a fireball, a thrown torch and a thrown stone on
 * the live monster and on the body, another monster and the hero passing, a kill over a pit, a revisit and a reset of the room.
 * To rewrite the file on purpose run the test with the environment variable {@code KIMERIA_FALLEN_UPDATE=1}.
 */
class FallenBodyPinsTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int SETTLE = 90, SCENE = 120, WARM_UP = 60, BESIDE = 110, TORCH_ID = 900, STONE_ID = 901;
    private static final Path RECORD = Path.of("src/test/resources/baseline/fallen-pins.txt");

    private record Mon(String name, String map, Class<? extends FallenEnemy<?>> type) {
        FallenEnemy<?> find(Level level) {
            for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
            throw new AssertionError(map + ": no " + name);
        }
    }

    private static final List<Mon> MONSTERS = List.of(new Mon("Bat", "bat-test", Bat.class), new Mon("RedMob", "redmob-test", RedMob.class),
        new Mon("YellowMob", "yellowmob-test", YellowMob.class));

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final DrawLog draws = new DrawLog();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static String state(Enemy<?> m) { return m.getState() == null ? "-" : m.getState().toString(); }

    private static long mix(long v) {
        v += 0x9E3779B97F4A7C15L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        return v ^ (v >>> 31);
    }

    private static float twitch(FallenEnemy<?> m) { return m instanceof Bat ? 0 : m.twitch(); }

    /** The count of one kind of particle and where, against the body (a coarse place: the effects' random streams are seeded from the clock). */
    private static String where(KimeriaParticleSystem ps, byte kind, FallenEnemy<?> m) {
        int n = 0;
        float sx = 0, sy = 0;
        for (int i = 0; i < ps.count(); i++) if (ps.kind(i) == kind) { n++; sx += ps.x(i); sy += ps.y(i); }
        if (n == 0) return "-";
        Rectangle box = m.remainsInto(new Rectangle());
        return String.format(Locale.ROOT, "%d@%d,%d", n, Math.round((sx / n - (box.x + box.width / 2)) / 24), Math.round((sy / n - (box.y + box.height) + 7) / 16));
    }

    /** What a scene saw, frame by frame, the monster drawn on {@link #draws} after each. */
    private final class Log {
        final FallenEnemy<?> monster;
        int burningFrames, frames, removedAt = -1, chips, flames, flameMax, soft;
        String chipAt = "-", flameAt = "-", wispAt = "-";
        boolean burned;
        float minDarkest = 1, rock, twitchMax, heroVy = Float.MAX_VALUE, floor = Float.NaN;
        long hash;

        Log(FallenEnemy<?> monster) { this.monster = monster; draws.reset(); }

        void frame(Level level, boolean first) {
            frames++;
            var hard = level.fx.remains.hard();
            if (!monster.isRemoved()) { draws.clear(); monster.render(draws); floor = monster.floorY(); minDarkest = Math.min(minDarkest, draws.darkest); }
            boolean burning = !monster.isRemoved() && draws.darkest < 1;
            if (chips == 0 && !burned && !burning) for (int i = 0; i < hard.count(); i++) chips += Float.floatToIntBits(hard.red(i)) + Float.floatToIntBits(hard.green(i)) * 7 + Float.floatToIntBits(hard.blue(i)) * 13;
            if (chipAt.equals("-") && chips != 0) chipAt = where(hard, KimeriaParticleSystem.KIND_GRIT, monster);
            burned |= burning;
            int lit = 0;
            for (int i = 0; i < hard.count(); i++) if (hard.kind(i) == KimeriaParticleSystem.KIND_FLAME) lit++;
            if (burning && ++burningFrames == 6) flameMax = lit;   // 70 flames a second: 7 by now, whatever their random lifetimes (a later count would depend on them)
            if (flames == 0 && burning) { String f = where(hard, KimeriaParticleSystem.KIND_FLAME, monster); if (!f.equals("-")) { flames = 1; flameAt = f + " glow " + where(level.fx.remains.soft(), KimeriaParticleSystem.KIND_GLOW, monster); } }
            if (burned && monster.isRemoved() && wispAt.equals("-")) wispAt = where(level.fx.remains.soft(), KimeriaParticleSystem.KIND_SMOKE, monster);
            soft = Math.max(soft, level.fx.remains.soft().count());
            if (monster.isRemoved() && removedAt < 0) removedAt = frames;
            float r = monster.rockAngle(), t = twitch(monster);
            rock = Math.max(rock, Math.abs(r));
            twitchMax = Math.max(twitchMax, Math.abs(t));
            if (!first) heroVy = Math.min(heroVy, level.player.velocity.y);
            hash = mix(hash + mix(state(monster).hashCode()) + mix(Float.floatToIntBits(monster.position.x) * 0x9E3779B1L + Float.floatToIntBits(monster.position.y))
                + mix(Float.floatToIntBits(r) * 31L + Float.floatToIntBits(t)) + (monster.isRemoved() ? 7 : 0) + (monster.isRemains() ? 11 : 0)
                + Float.floatToIntBits(level.player.velocity.y) * 31L + (monster.facingRight ? 3 : 5) + draws.hash());
        }

        String line(String name, String scene) {
            return String.format(Locale.ROOT, "%s %s: removed %s, %s, box %.3f %.3f, floor %.3f, rock %.4f, twitch %.1f, darkest %08x, hero vy %s, %016x, chips %08x at %s, flames %s (%d lit on the 6th frame of the burn), wisp %s, soft %d, sounds %s",
                name, scene, removedAt < 0 ? "never" : "at " + removedAt, state(monster), monster.position.x, monster.position.y, floor, rock, twitchMax,
                Float.floatToIntBits(minDarkest), heroVy == Float.MAX_VALUE ? "-" : String.format(Locale.ROOT, "%.1f", heroVy), hash, chips, chipAt, flameAt, flameMax, wispAt, soft, harness.sounds);
        }

    }

    private Level room(Mon mon) { harness.sounds.clear(); return harness.roomOf(mon.map(), 0); }

    private void step(Level level, Log log, boolean first) {
        level.update(STEP);
        harness.pressed.clear();
        if (log != null) log.frame(level, first);
    }

    private Level quietlyKilled(Mon mon) {
        Level level = room(mon);
        level.player.position.set(32, level.player.position.y);
        for (int f = 0; f < WARM_UP; f++) step(level, null, true);
        harness.sounds.clear();
        level.fx.remains.clear();
        mon.find(level).collidedWithActor(true);
        return level;
    }

    private static void stomper(Level level, FallenEnemy<?> m, float feetOffset) {
        Rectangle box = m.remainsInto(new Rectangle());   // the body's top, which the stomp is measured against
        level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y - 48 + feetOffset);
        level.player.velocity.set(0, 120);
    }

    private String stomp(Mon mon, int settle) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < settle; f++) step(level, log, true);
        for (int f = 0; f < SCENE && !m.isRemoved(); f++) {
            if (f == (settle > 0 ? 0 : 3)) stomper(level, m, -1);
            step(level, log, f == 0);
        }
        return log.line(mon.name(), settle == 0 ? "stomp while falling" : "stomp lying");
    }

    private String stompLate(Mon mon, float feet) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        stomper(level, m, feet);
        for (int f = 0; f < 30 && !m.isRemoved(); f++) step(level, log, f == 0);
        return log.line(mon.name(), "fall " + feet + " px late onto the lying body");
    }

    private String weapon(Mon mon, int after, String how) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < after; f++) step(level, log, true);
        switch (how) {
            case "sword" -> m.hitBySword();
            case "fire" -> m.burnUp();
            default -> m.crumble();
        }
        step(level, log, false);
        for (int f = 0; f < SCENE && !m.isRemoved(); f++) step(level, log, false);
        return log.line(mon.name(), how + " on the body after " + after);
    }

    /** A fireball, a thrown torch or a thrown stone from the left, on the live monster ({@code lying} false) or the body. */
    private String thrown(Mon mon, String what, boolean lying) {
        Level level = lying ? quietlyKilled(mon) : room(mon);
        if (!lying) { level.player.position.set(32, level.player.position.y); for (int f = 0; f < WARM_UP; f++) step(level, null, true); harness.sounds.clear(); level.fx.remains.clear(); }
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        if (lying) for (int f = 0; f < SETTLE; f++) step(level, log, true);
        Rectangle box = lying ? m.remainsInto(new Rectangle()) : m.hitboxBoundsInto(new Rectangle());
        float cx = box.x + box.width / 2, low = box.y + box.height - 1;   // the missile's bottom edge just above the floor line
        if (what.equals("fireball")) level.objects.add(harness.fireball(level, box.x - 40, low - Fireball.BODY_SIZE, true));
        else {
            Carryable c = harness.carryable(level, what.equals("torch") ? TORCH_ID : STONE_ID, what.equals("torch") ? Carryable.Kind.TORCH : Carryable.Kind.STONE, cx - 6, low - Carryable.BODY_SIZE);
            level.objects.add(c);
            c.release(cx - 6, low - Carryable.BODY_SIZE, true, true);
            c.stepIfJustThrown(STEP);
        }
        for (int f = 0; f < SCENE && !m.isRemoved(); f++) step(level, log, false);
        return log.line(mon.name(), what + (lying ? " over the body" : " on the live monster"));
    }

    /** The hero beside the body: walks up to it, stands by it and leaves; before it has landed or on one lying. */
    private String heroBeside(Mon mon, int settle) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < settle; f++) step(level, log, true);
        int arrive = settle == 0 ? 14 : 39;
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

    /** The hero standing still on the body's left and right side, then arriving: the push direction when he does not move. */
    private String heroStill(Mon mon, boolean left) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        for (int f = 0; f < 40; f++) {
            Rectangle box = m.remainsInto(new Rectangle());
            level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE + (left ? -1 : 1) * (f < 10 ? 60 : 3), box.y + box.height - 48);
            level.player.velocity.setZero();
            step(level, log, f == 0);
        }
        return log.line(mon.name(), "hero stands " + (left ? "left" : "right") + " of it, not moving");
    }

    /** Another monster (a bat) flying over the lying body: does it rock, and when; also while the body is still falling. */
    private String passed(Mon mon, int settle) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < settle; f++) step(level, log, true);
        Rectangle box = m.remainsInto(new Rectangle());
        Bat bat = new Bat(harness.assets(), harness.game(), box.x - 48, box.y, 16, 16, false, 0, 6);
        bat.setPlayer(level.player);
        bat.setRoom(level.ground, level.fx);
        level.objects.add(bat);
        for (int f = 0; f < SETTLE; f++) step(level, log, false);
        return log.line(mon.name(), "passed by a monster after " + settle);
    }

    /** Killed with the body facing {@code right}, left lying, or burnt {@code burnAt} frames after it lay; the hero walks past it from frame 70. */
    private String body(Mon mon, boolean right, int burnAt) {
        Level level = room(mon);
        level.player.position.set(32, level.player.position.y);
        for (int f = 0; f < WARM_UP; f++) step(level, null, true);
        harness.sounds.clear();
        level.fx.remains.clear();
        FallenEnemy<?> m = mon.find(level);
        m.facingRight = right;
        m.collidedWithActor(true);
        Log log = new Log(m);
        int landed = -1;
        for (int f = 1; f <= 200; f++) {
            Rectangle box = m.hitboxBoundsInto(new Rectangle());
            if (f >= 70 && f < 110) { level.player.position.set(box.x + box.width / 2 - 80 + 4 * (f - 70) - HeroBody.CENTRE, box.y + box.height - 48); level.player.velocity.set(120, 0); }
            else { level.player.position.set(32, level.player.position.y); level.player.velocity.setZero(); }
            step(level, log, f == 1);
            if (landed < 0 && m.isRemains()) landed = f;
            if (burnAt > 0 && landed >= 0 && f == landed + burnAt && !m.isRemoved()) m.burnUp();
        }
        return log.line(mon.name(), "body facing " + (right ? "right" : "left") + (burnAt == 0 ? " lying" : " burnt " + burnAt + " frames after it lay"));
    }

    /** A live monster drawn while the hero walks up, across and stands behind it. */
    private String live(Mon mon, boolean fromRight) {
        harness.invulnerable = true;
        Level level = room(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        Rectangle home = m.hitboxBoundsInto(new Rectangle());
        float cx = home.x + home.width / 2, floor = home.y + home.height, side = fromRight ? 1 : -1;
        for (int f = 0; f < 420; f++) {
            float dx = f < 260 ? 220 - 0.8f * f : f < 380 ? 12 - 0.4f * (f - 260) : -36;
            level.player.position.set(cx + side * dx - HeroBody.CENTRE, floor - 48);
            level.player.velocity.set(-side * 60, 0);
            step(level, log, f == 0);
        }
        harness.invulnerable = false;
        return log.line(mon.name(), "live, hero from the " + (fromRight ? "right" : "left"));
    }

    /** A bat killed above the pit of its map has nothing to lie on and is gone; so is a mob walked off its floor. */
    private String overAPit(Mon mon) {
        Level level = room(mon);
        level.player.position.set(32, level.player.position.y);
        for (int f = 0; f < WARM_UP; f++) step(level, null, true);
        FallenEnemy<?> m = mon.find(level);
        m.position.x = 870;
        harness.sounds.clear();
        Log log = new Log(m);
        m.collidedWithActor(true);
        for (int f = 0; f < 200 && !m.isRemoved(); f++) step(level, log, true);
        return log.line(mon.name(), "killed over a pit");
    }

    /** The body put back by a revisit after it has lain: where it stands, what it does next. */
    private String revisit(Mon mon, boolean dead) {
        Level level = dead ? quietlyKilled(mon) : room(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < (dead ? SETTLE : 4 * SETTLE / 2); f++) step(level, log, true);
        String before = state(m) + " " + m.position + " " + m.isRemains();
        m.revisit(new Player(harness.assets(), harness.game(), 0, 0));
        String back = state(m) + " " + m.position + " " + m.isRemains() + " " + m.isOnGround();
        Log after = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, after, true);
        return String.format(Locale.ROOT, "%s revisit %s: before %s; put back %s; then %s", mon.name(), dead ? "of a body" : "of a live one", before, back, after.line("", ""));
    }

    /** The room reset after a death with the monster killed and lying (and burning): new objects, as the game does. */
    private String reset(Mon mon, boolean burning) {
        Level level = quietlyKilled(mon);
        FallenEnemy<?> m = mon.find(level);
        Log log = new Log(m);
        for (int f = 0; f < SETTLE; f++) step(level, log, true);
        if (burning) { m.burnUp(); for (int f = 0; f < 5; f++) step(level, log, false); }
        level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
        level.fx.remains.clear();
        FallenEnemy<?> fresh = mon.find(level);
        Log after = new Log(fresh);
        for (int f = 0; f < 200; f++) step(level, after, true);
        return String.format(Locale.ROOT, "%s reset %s: old removed %s, fresh is the same object %s, %s", mon.name(), burning ? "while it burns" : "of a body", m.isRemoved(), fresh == m, after.line("", ""));
    }

    private List<String> scenes() {
        List<String> lines = new ArrayList<>();
        for (Mon mon : MONSTERS) {
            lines.add(live(mon, false));
            lines.add(live(mon, true));
            for (boolean right : new boolean[]{true, false}) { lines.add(body(mon, right, 0)); lines.add(body(mon, right, 8)); lines.add(body(mon, right, 40)); }
            lines.add(stomp(mon, 0));
            lines.add(stomp(mon, SETTLE));
            for (float feet : new float[]{1, 1.5f, 2.5f, 3}) lines.add(stompLate(mon, feet));
            for (int after : new int[]{2, SETTLE}) for (String how : new String[]{"sword", "fire", "crumble"}) lines.add(weapon(mon, after, how));
            for (String what : new String[]{"fireball", "torch", "stone"}) { lines.add(thrown(mon, what, false)); lines.add(thrown(mon, what, true)); }
            lines.add(heroBeside(mon, 0));
            lines.add(heroBeside(mon, SETTLE));
            lines.add(heroStill(mon, true));
            lines.add(heroStill(mon, false));
            lines.add(passed(mon, 0));
            lines.add(passed(mon, SETTLE));
            lines.add(overAPit(mon));
            lines.add(revisit(mon, true));
            lines.add(revisit(mon, false));
            lines.add(reset(mon, false));
            lines.add(reset(mon, true));
        }
        return lines;
    }

    @Test void theBodiesDoWhatTheyDidBefore() throws IOException {
        String now = String.join("\n", scenes()) + "\n";
        if (System.getenv("KIMERIA_FALLEN_UPDATE") != null) { Files.createDirectories(RECORD.getParent()); Files.writeString(RECORD, now); return; }
        assertTrue(Files.exists(RECORD), RECORD + " is missing: run once with KIMERIA_FALLEN_UPDATE=1");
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
