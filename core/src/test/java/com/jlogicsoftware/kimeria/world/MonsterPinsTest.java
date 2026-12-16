package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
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
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the eight monsters of #977's package 4 draw and when they notice the hero, kept exactly before the code they share moves. Two kinds of
 * line in {@code src/test/resources/baseline/monster-pins.txt}:
 * <ul>
 * <li><b>draw</b>: a live monster, the hero walking up to it and across from the left or from the right (invulnerable), and a body, killed
 * facing right or left and left lying, burnt early (in its fade) or late, with the hero walking past it. Every frame the monster's
 * {@code render} is called on a {@link DrawLog}; the line holds the states seen, the draws and a hash of every draw (the picture's sheet
 * and cell, place, size, origin, scale, rotation and colour), so the frame, its place, its mirroring and its colour are pinned per state.</li>
 * <li><b>notice</b>: a fresh room per placement, the hero put {@code dx} px from the monster's middle and {@code dy} above or below its floor
 * line, the monster at home or at either end of its range, or behind the wall of the wall maps; the line lists, run by run of {@code dx}, the
 * frame the monster left its calm state on ({@code -} when it never did in 45 frames) and the state it was in then.</li>
 * </ul>
 * To rewrite the file on purpose run the test with the environment variable {@code KIMERIA_PINS_UPDATE=1}.
 */
class MonsterPinsTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int WARM_UP = 60, LIVE = 520, BODY = 150, NOTICE_FRAMES = 45, DX_FROM = -168, DX_TO = 168, DX_STEP = 8;
    private static final Path RECORD = Path.of("src/test/resources/baseline/monster-pins.txt");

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
    private static final List<Mon> BEHIND_A_WALL = List.of(
        new Mon("Hedgehog wall", "hedgehog-wall", Hedgehog.class), new Mon("Snail wall", "snail-wall", Snail.class), new Mon("Wolf wall", "wolf-wall", Wolf.class));

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final DrawLog log = new DrawLog();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static String state(Enemy<?> m) { return m.getState() == null ? "-" : m.getState().toString(); }

    private static float field(Object o, String name) {
        try {
            for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) {
                try {
                    Field f = c.getDeclaredField(name);
                    f.setAccessible(true);
                    return f.getFloat(o);
                } catch (NoSuchFieldException e) { /* the next class up */ }
            }
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
        throw new AssertionError(name);
    }

    /** One frame, then the monster drawn on the log; the states it drew in are added to {@code seen}. */
    private void frame(Level level, Enemy<?> m, Set<String> seen) {
        level.update(STEP);
        if (m.isRemoved()) return;
        seen.add(state(m));
        m.render(log);
    }

    private static String line(String what, Enemy<?> m, Set<String> seen, int frames, DrawLog log) {
        return String.format(Locale.ROOT, "%s: states %s, removed %s, %d frames, %016x", what, seen, m.isRemoved(), frames, log.hash());
    }

    /** The hero walks up to the monster from one side, past it to the other and stands there: it notices, chases, winds up, strikes. */
    private String live(Mon mon, boolean fromRight) {
        log.reset();
        harness.invulnerable = true;
        Level level = harness.roomOf(mon.map(), 0);
        Enemy<?> m = mon.find(level);
        Rectangle home = m.hitboxBoundsInto(new Rectangle());
        float cx = home.x + home.width / 2, floor = home.y + home.height, side = fromRight ? 1 : -1;
        Set<String> seen = new TreeSet<>();
        for (int f = 0; f < LIVE; f++) {
            float dx = f < 260 ? 220 - 0.8f * f : f < 380 ? 12 - 0.4f * (f - 260) * 1 : -36;
            level.player.position.set(cx + side * dx - HeroBody.CENTRE, floor - 48);
            level.player.velocity.set(-side * 60, 0);
            frame(level, m, seen);
        }
        harness.invulnerable = false;
        return line(mon.name() + " live, hero from the " + (fromRight ? "right" : "left"), m, seen, LIVE, log);
    }

    /** Killed quietly facing {@code right}, then lying, or burnt at frame {@code burnAt}; the hero walks past it from frame 70. */
    private String body(Mon mon, boolean right, int burnAt) {
        log.reset();
        Level level = harness.roomOf(mon.map(), 0);
        level.player.position.set(32, level.player.position.y);
        for (int f = 0; f < WARM_UP; f++) level.update(STEP);
        Enemy<?> m = mon.find(level);
        m.facingRight = right;
        m.collidedWithActor(true);
        Set<String> seen = new TreeSet<>();
        boolean bird = m instanceof Owl || m instanceof Magpie;   // they die in the air and lie once they are down
        int landed = -1;
        for (int f = 1; f <= BODY; f++) {
            Rectangle box = m.hitboxBoundsInto(new Rectangle());
            if (f >= 70 && f < 110) { level.player.position.set(box.x + box.width / 2 - 80 + 4 * (f - 70) - HeroBody.CENTRE, box.y + box.height - 48); level.player.velocity.set(120, 0); }
            else { level.player.position.set(32, level.player.position.y); level.player.velocity.setZero(); }
            frame(level, m, seen);
            if (landed < 0 && ((Remains) m).isRemains() && (m.isOnGround() || !bird)) landed = f;
            if (burnAt > 0 && landed >= 0 && f == landed + burnAt && !m.isRemoved()) ((Remains) m).burnUp();
        }
        return line(mon.name() + " body facing " + (right ? "right" : "left") + (burnAt == 0 ? " lying" : " burnt " + burnAt + " frames after it lay"), m, seen, BODY, log);
    }

    /** The first frame after which the monster is not in its calm state, and what that state is; a fresh room, the hero put by {@code dx}, {@code dy}. */
    private String noticed(Mon mon, String start, int dx, int dy) {
        harness.invulnerable = true;
        Level level = harness.roomOf(mon.map(), 0);
        Enemy<?> m = mon.find(level);
        if (start.equals("rangeNeg")) m.position.x = field(m, "rangeNeg");
        else if (start.equals("rangePos")) m.position.x = field(m, "rangePos");
        for (int f = 0; f < 4; f++) { level.player.position.set(32, level.player.position.y); level.update(STEP); }
        Rectangle box = m.hitboxBoundsInto(new Rectangle());
        float cx = box.x + box.width / 2, floor = box.y + box.height;
        String calm = state(m);
        String found = "-";
        for (int f = 1; f <= NOTICE_FRAMES; f++) {
            level.player.position.set(cx + dx - HeroBody.CENTRE, floor - 48 + dy);
            level.player.velocity.set(mon.type() == Owl.class ? 60 : 0, 0);
            level.update(STEP);
            if (found.equals("-") && !state(m).equals(calm)) found = f + state(m).substring(0, Math.min(3, state(m).length()));
        }
        harness.invulnerable = false;
        return found;
    }

    /** The values of a sweep as runs: {@code from..to:value}, a run of one without the dots. */
    private static String runs(int from, int to, int step, java.util.function.IntFunction<String> value) {
        StringBuilder s = new StringBuilder();
        String last = null;
        int start = from;
        for (int i = from; i <= to + step; i += step) {
            String now = i > to ? null : value.apply(i);
            if (last != null && !last.equals(now)) s.append(start == i - step ? "" + start : start + ".." + (i - step)).append(':').append(last).append(' ');
            if (!java.util.Objects.equals(last, now)) start = i;
            last = now;
        }
        return s.toString().trim();
    }

    private void noticeLines(List<String> lines, Mon mon, String start) {
        for (int dy : new int[]{0, -56, 56}) {
            lines.add(String.format(Locale.ROOT, "%s notice from %s, hero %s the floor line, by dx: %s", mon.name(), start, dy == 0 ? "on" : dy < 0 ? "56 above" : "56 below",
                runs(DX_FROM, DX_TO, DX_STEP, dx -> noticed(mon, start, dx, dy))));
        }
        for (int dx : new int[]{0, 64}) {
            lines.add(String.format(Locale.ROOT, "%s notice from %s, hero %d px from its middle, by dy (up is minus): %s", mon.name(), start, dx,
                runs(-136, 72, 4, dy -> noticed(mon, start, dx, dy))));
        }
    }

    private List<String> pins() {
        List<String> lines = new ArrayList<>();
        for (Mon mon : MONSTERS) {
            lines.add(live(mon, false));
            lines.add(live(mon, true));
            for (boolean right : new boolean[]{true, false}) { lines.add(body(mon, right, 0)); lines.add(body(mon, right, 8)); lines.add(body(mon, right, 40)); }
        }
        for (Mon mon : MONSTERS) for (String start : new String[]{"home", "rangeNeg", "rangePos"}) {
            if (mon.type() == Owl.class || mon.type() == Magpie.class) { if (!start.equals("home")) continue; }
            noticeLines(lines, mon, start);
        }
        for (Mon mon : BEHIND_A_WALL) noticeLines(lines, mon, "home");
        return lines;
    }

    @Test void theMonstersDrawAndNoticeAsTheyDid() throws IOException {
        String now = String.join("\n", pins()) + "\n";
        if (System.getenv("KIMERIA_PINS_UPDATE") != null) { Files.createDirectories(RECORD.getParent()); Files.writeString(RECORD, now); return; }
        assertTrue(Files.exists(RECORD), RECORD + " is missing: run once with KIMERIA_PINS_UPDATE=1");
        List<String> want = Files.readAllLines(RECORD), got = List.of(now.split("\n"));
        List<String> moved = new ArrayList<>();
        for (int i = 0; i < Math.max(want.size(), got.size()); i++) {
            String w = i < want.size() ? want.get(i) : "(none)", g = i < got.size() ? got.get(i) : "(none)";
            if (!w.equals(g)) moved.add("record: " + w + "\n   now: " + g);
        }
        assertTrue(moved.isEmpty(), moved.size() + " pins differ from " + RECORD + ":\n" + String.join("\n", moved));
    }

    @Test void thePinsAreTheSameTwice() {
        assertEquals(pins(), pins(), "a pin must not depend on the one before it");
    }
}
