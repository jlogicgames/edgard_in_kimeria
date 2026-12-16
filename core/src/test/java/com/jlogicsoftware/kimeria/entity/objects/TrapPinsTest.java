package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Collidable;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pins what the trap tests do not see of the clocked traps, the platforms and the boughs (#977, package 3), one line each in
 * {@code src/test/resources/baseline/trap-pins.txt}:
 * <ul>
 * <li><b>clock</b>: the bramble, the puffball, the fissure, the lance root and the hanging hive, each with phase offsets 0, 1.3, -0.7 and
 * 2.3 (the last starts a fissure inside a warning that began before the room), with and without the longer-warnings assist: over two full
 * periods and a bit more, the frames the phase changes on and the frames each callback fires on, a hash of every frame's phase and the bits of
 * its cycle time; the exact floats where {@code phaseAt} changes (found by bisecting the float), so the edges between two phases are pinned to the bit.</li>
 * <li><b>room</b>: a trap built again (a room reset) clocks from zero as the first one did.</li>
 * <li><b>solids</b>: {@code movingSolidProblem} of the fissure and the hive at the edges of a column's box, the type of each moving solid.</li>
 * <li><b>answers</b>: what the escalator, the falling platform and a collision block say to the collision sweep, idle and moving.</li>
 * <li><b>boughs</b>: the draws of the owl's bough and the magpie's (bark and rock), trunk on either side, on a {@link DrawLog}.</li>
 * </ul>
 * To rewrite the file on purpose run the test with the environment variable {@code KIMERIA_PINS_UPDATE=1}.
 */
class TrapPinsTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final Path RECORD = Path.of("src/test/resources/baseline/trap-pins.txt");
    private static final float[] PHASES = {0f, 1.3f, -0.7f, 2.3f};

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** One trap seen only through its clock. */
    private record Probe(String name, float period, Runnable update, Function<Float, String> at, java.util.function.Supplier<String> now,
                         java.util.function.Supplier<Float> cycle, List<String> events) { }

    private TrapWarnings warnings(boolean assist) {
        Preferences prefs = new HeadlessPreferences(new FileHandle(directory.resolve("settings" + assist + ".xml").toFile()));
        prefs.putBoolean(Settings.KEY_LONGER_TRAP_WARNINGS, assist);
        TrapWarnings w = new TrapWarnings();
        w.load(new Settings(prefs));
        return w;
    }

    private static final int KINDS = 5;

    /** The {@code kind}th trap, with the frame counter {@code frame[0]} stamped on every event it fires. */
    private Probe probe(int kind, float phase, TrapWarnings w, int[] frame) {
        List<String> events = new ArrayList<>();
        var assets = harness.assets();
        switch (kind) {
            case 0 -> {
                Bramble t = new Bramble(assets, 64, 64, 64, 24, w, false, 6f, phase, 1f);
                t.onCues(() -> events.add("warn@" + frame[0]), () -> events.add("grow@" + frame[0]));
                return new Probe("bramble", t.period(), () -> t.update(STEP), x -> t.phaseAt(x).name(), () -> t.currentPhase().name(), t::cycleTime, events);
            }
            case 1 -> {
                Puffball t = new Puffball(assets, 64, 64, 16, 16, w, 4f, phase, 1f);
                t.onRelease(() -> events.add("release@" + frame[0]));
                return new Probe("puffball", t.period(), () -> t.update(STEP), x -> t.phaseAt(x).name(), () -> t.currentPhase().name(), t::cycleTime, events);
            }
            case 2, 3 -> {
                EmberFissure t = kind == 2 ? new EmberFissure(assets, 64, 64, w, 3.5f, phase, 1f, 96f) : new LanceRoot(assets, 64, 64, w, 3.5f, phase, 1f, 96f);
                t.onWarning(() -> events.add("warn@" + frame[0]));
                t.onJet(() -> events.add("jet@" + frame[0]));
                return new Probe(kind == 2 ? "fissure" : "lance", t.period(), () -> t.update(STEP), x -> t.phaseAt(x).name(), () -> t.currentPhase().name(), t::cycleTime, events);
            }
            default -> {
                HangingHive t = new HangingHive(assets, 64, 64, w, 4f, phase, 1f, 200f);
                t.onWarning(() -> events.add("warn@" + frame[0]));
                t.onRelease(() -> events.add("release@" + frame[0]));
                return new Probe("hive", t.period(), () -> t.update(STEP), x -> t.phaseAt(x).name(), () -> t.currentPhase().name(), t::cycleTime, events);
            }
        }
    }

    private static long mix(long hash, String phase, float cycle) {
        return (hash * 1000003L + phase.hashCode()) * 1000003L + Float.floatToRawIntBits(cycle);
    }

    /** The run of one trap: the phase changes by frame, the events, the hash. */
    private static String run(Probe p, int[] frame) {
        StringBuilder changes = new StringBuilder();
        String last = null;
        long hash = 0;
        int frames = (int) Math.ceil(2.2f * p.period() / STEP);
        for (frame[0] = 0; frame[0] < frames; frame[0]++) {
            String now = p.now().get();
            if (!now.equals(last)) changes.append(' ').append(frame[0]).append(':').append(now);
            last = now;
            hash = mix(hash, now, p.cycle().get());
            p.update().run();
        }
        return "changes" + changes + " events " + p.events() + String.format(" %016x", hash);
    }

    /** The floats at which {@code phaseAt} changes over one period: a scan, then a bisection down to the neighbouring floats. */
    private static String edges(Probe p) {
        StringBuilder out = new StringBuilder();
        float step = 1f / 64f, lo = 0f;
        String before = p.at().apply(0f);
        for (float t = step; t < p.period(); t += step) {
            String now = p.at().apply(t);
            if (now.equals(before)) { lo = t; continue; }
            float a = lo, b = t;
            while (Math.nextUp(a) < b) {
                float mid = a + (b - a) / 2f;
                if (mid <= a || mid >= b) break;
                if (p.at().apply(mid).equals(before)) a = mid; else b = mid;
            }
            out.append(' ').append(before).append("->").append(now).append('@').append(Integer.toHexString(Float.floatToRawIntBits(b)));
            before = now;
            lo = t;
        }
        return "edges" + out;
    }

    private List<String> clockLines() {
        List<String> lines = new ArrayList<>();
        for (int kind = 0; kind < KINDS; kind++)
            for (boolean assist : new boolean[]{false, true}) {
                TrapWarnings w = warnings(assist);
                int[] frame = {0};
                Probe edge = probe(kind, 0f, w, frame);
                lines.add("clock " + edge.name() + " assist " + assist + ": " + edges(edge));
                for (float phase : PHASES) {
                    Probe p = probe(kind, phase, w, frame);
                    String first = run(p, frame);
                    lines.add("clock " + p.name() + " assist " + assist + " phase " + phase + ": " + first);
                    Probe again = probe(kind, phase, w, frame); // a room reset builds the trap again
                    assertEquals(first, run(again, frame), p.name() + " clocks the same after a reset");
                }
            }
        return lines;
    }

    private static TiledObject solid(String type, float x, float y, float w, float h) {
        TiledObject o = new TiledObject();
        o.type = type;
        o.id = 7;
        o.x = x; o.y = y; o.width = w; o.height = h;
        return o;
    }

    private static String shown(String s) { return s == null ? "null" : s; }

    private List<String> solidLines() {
        List<String> lines = new ArrayList<>();
        TiledObject fissure = solid("EmberFissure", 96, 100, 16, 12), hive = solid("HangingHive", 96, 100, 24, 32);
        List<float[]> boxes = new ArrayList<>();
        for (float x : new float[]{88, 92, 92.1f, 96, 96.1f, 103.9f, 104, 107.9f, 108, 111.9f, 112}) for (float y : new float[]{100, 150}) boxes.add(new float[]{x, y});
        for (float y : new float[]{0, 0.1f, 103.9f, 104, 118, 118.1f, 199.9f, 200}) boxes.add(new float[]{104, y});
        for (String type : new String[]{"Actionable", "Escalator", "FallingPlatform", "StaticPlatform", "Decor"})
            for (float[] b : boxes) {
                List<TiledObject> spawn = List.of(solid(type, b[0], b[1], 8, 8));
                lines.add("solids " + type + " at " + b[0] + "," + b[1] + ": fissure " + shown(EmberFissure.movingSolidProblem(fissure, spawn, 96f))
                    + " | hive " + shown(HangingHive.movingSolidProblem(hive, spawn, 200f)));
            }
        return lines;
    }

    private static String answers(Collidable c) {
        return c.getX() + "," + c.getY() + "," + c.getWidth() + "," + c.getHeight() + " quick " + c.isQuickSand() + " platform " + c.isPlatform()
            + " wall " + c.isWall() + " active " + c.isActive() + " escalator " + c.isEscalator();
    }

    private List<String> answerLines() {
        List<String> lines = new ArrayList<>();
        for (boolean vertical : new boolean[]{false, true}) {
            Escalator e = new Escalator(harness.assets(), 320, 224, 32, 16, vertical, 1, 1, "t", false);
            lines.add("answers escalator vertical " + vertical + " idle: " + answers(e));
            e.performAction();
            for (int f = 0; f < 90; f++) e.update(STEP);
            lines.add("answers escalator vertical " + vertical + " running: " + answers(e));
        }
        FallingPlatform p = new FallingPlatform(harness.assets(), 64, 32, 32, 16, o -> { }, warnings(false));
        lines.add("answers falling idle: " + answers(p));
        FallingPlatform.Snapshot fresh = p.snapshot();
        p.collideWithActor(); // a rider steps on: it shakes, gives way, falls and is gone
        for (int f = 0; f < 150; f++) {
            if (f % 10 == 0 || f >= 28 && f <= 34) lines.add("answers falling frame " + f + " " + p.getState() + " falling " + p.isFalling() + " dropped " + p.hasDropped() + " y " + p.getY() + ": " + answers(p));
            p.update(STEP);
        }
        p.restore(fresh); // and a room reset brings it back
        lines.add("answers falling restored " + p.getState() + ": " + answers(p));
        lines.add("answers block: " + answers(new CollisionBlock(8, 16, 32, 48)));
        return lines;
    }

    private List<String> boughLines() {
        List<String> lines = new ArrayList<>();
        DrawLog log = new DrawLog();
        for (boolean left : new boolean[]{true, false}) {
            List<com.jlogicsoftware.kimeria.entity.Entity> boughs = List.of(new OwlBough(harness.assets(), 100, 200, 24, left),
                new MagpieBough(harness.assets(), 100, 200, 24, left), new MagpieBough(harness.assets(), 100, 200, 24, left, true));
            for (var b : boughs) {
                log.reset();
                b.update(STEP);
                b.render(log);
                lines.add("bough " + b.getClass().getSimpleName() + " trunkLeft " + left + " at " + b.getX() + "," + b.getY() + " size " + b.getWidth() + "x"
                    + b.getHeight() + " right " + b.facingRight + ": " + log.frame() + String.format(" %016x", log.hash()));
            }
        }
        return lines;
    }

    @Test void theClockedTrapsThePlatformsAndTheBoughsBehaveAsTheyDid() throws IOException {
        List<String> all = new ArrayList<>(clockLines());
        all.addAll(solidLines());
        all.addAll(answerLines());
        all.addAll(boughLines());
        String now = String.join("\n", all) + "\n";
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
        assertEquals(clockLines(), clockLines());
        assertEquals(boughLines(), boughLines());
    }
}
