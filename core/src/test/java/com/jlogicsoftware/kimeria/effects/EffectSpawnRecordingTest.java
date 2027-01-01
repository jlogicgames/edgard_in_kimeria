package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Records what every effect class spawns, call by call (#977, copied-code package 1). The tests of the {@code *Fx} classes check peaks
 * of particle counts, so a wrong colour, speed, size, life or number of particles passes them; this one writes down each particle
 * (kind, start, end, life, size, colour, arc, sway) of each public call, with a fixed seed, plus the state of the seeded streams
 * afterwards (which pins the number and the ORDER of random draws), and compares it with
 * {@code src/test/resources/baseline/effect-spawns.txt}.
 *
 * <p>Every scene builds its own effects object, so the text of a scene does not depend on the scenes before it; a second test runs
 * them in a shuffled order and gets the same text. Positions are rounded to 4 decimals and are the floats of the JVM (strict since
 * Java 17), so Linux and macOS agree. The effect classes play no sound; the sound of a hazard is {@code Level}'s call, not theirs.
 * Rewrite the file on purpose only: {@code KIMERIA_EFFECTS_UPDATE=1 ./gradlew :core:test --tests '*EffectSpawnRecordingTest'}.
 */
class EffectSpawnRecordingTest {
    private static final Path RECORD = Path.of("src/test/resources/baseline/effect-spawns.txt");
    private static final long SEED = 7264;
    private static final float DT = 1f / 60f;
    private static final String[] FLOATS = {"x", "y", "fromX", "fromY", "toX", "toY", "life", "maxLife", "size", "r", "g", "b", "swayAmp",
        "swayPhase", "rhoFrom", "rhoTo", "lift"};
    private static final Map<String, Field> FIELDS = new HashMap<>();

    static {
        try {
            for (String name : FLOATS) { Field f = KimeriaParticleSystem.class.getDeclaredField(name); f.setAccessible(true); FIELDS.put(name, f); }
            for (String name : new String[] {"kind", "count"}) { Field f = KimeriaParticleSystem.class.getDeclaredField(name); f.setAccessible(true); FIELDS.put(name, f); }
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    /** One effects class: how to build it, which pools it owns, how it advances, and what else (rings) it keeps. */
    private record Rig<T>(String name, Supplier<T> make, Function<T, KimeriaParticleSystem[]> pools, String[] poolNames, BiConsumer<T, Float> step,
                          Function<T, String> extra) {}

    private record Scene(String name, Supplier<String> text) {}

    private final List<Scene> scenes = new ArrayList<>();

    private <T> void scene(Rig<T> rig, String label, Consumer<T> act, int frames) {
        scenes.add(new Scene(rig.name + "." + label, () -> {
            T fx = rig.make.get();
            act.accept(fx);
            StringBuilder out = new StringBuilder();
            dump(out, rig, fx, "after the call");
            if (frames > 0) {
                for (int i = 0; i < frames; i++) rig.step.accept(fx, DT);
                dump(out, rig, fx, "after " + frames + " frames");
            }
            return out.toString();
        }));
    }

    /** All the calls of a rig on one object in a row: the shared streams and the pools that fill and drop their oldest. */
    private <T> void inARow(Rig<T> rig, List<Consumer<T>> acts, int frames) {
        scene(rig, "all in a row", fx -> { for (Consumer<T> a : acts) a.accept(fx); }, frames);
    }

    private static <T> void dump(StringBuilder out, Rig<T> rig, T fx, String when) {
        out.append("  ").append(when).append('\n');
        KimeriaParticleSystem[] pools = rig.pools.apply(fx);
        for (int p = 0; p < pools.length; p++) {
            KimeriaParticleSystem s = pools[p];
            try {
                int count = (int) FIELDS.get("count").get(s);
                RandomXS128 random = s.random();
                out.append("   ").append(rig.poolNames[p]).append(" n=").append(count).append(" random=").append(Long.toHexString(random.getState(0)))
                    .append('/').append(Long.toHexString(random.getState(1))).append('\n');
                byte[] kind = (byte[]) FIELDS.get("kind").get(s);
                float[][] v = new float[FLOATS.length][];
                for (int k = 0; k < FLOATS.length; k++) v[k] = (float[]) FIELDS.get(FLOATS[k]).get(s);
                for (int i = 0; i < count; i++) {
                    out.append("    k").append(kind[i]).append(" (").append(n(v[2][i])).append(',').append(n(v[3][i])).append(")>(").append(n(v[4][i])).append(',')
                        .append(n(v[5][i])).append(") at(").append(n(v[0][i])).append(',').append(n(v[1][i])).append(") life ").append(n(v[6][i])).append('/')
                        .append(n(v[7][i])).append(" size ").append(n(v[8][i])).append(" rgb ").append(n(v[9][i])).append(' ').append(n(v[10][i])).append(' ')
                        .append(n(v[11][i]));
                    for (int k = 12; k < FLOATS.length; k++) if (v[k][i] != 0) out.append(' ').append(FLOATS[k]).append(' ').append(n(v[k][i]));
                    out.append('\n');
                }
            } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
        }
        if (rig.extra != null) { String e = rig.extra.apply(fx); if (!e.isEmpty()) out.append("   ").append(e).append('\n'); }
    }

    private static String n(float v) {
        float r = Math.round(v * 10000f) / 10000f;
        String s = Float.toString(r);
        if (s.endsWith(".0")) s = s.substring(0, s.length() - 2);
        return s.equals("-0") ? "0" : s;
    }

    private static <T> Rig<T> pools(String name, Supplier<T> make, Function<T, KimeriaParticleSystem[]> pools, String[] names, BiConsumer<T, Float> step,
                                    Function<T, String> extra) {
        return new Rig<>(name, make, pools, names, step, extra);
    }

    private void build() {
        float[][][] tables = {BeetleFx.SHELL_CHIPS, HedgehogFx.HEDGEHOG_CHIPS, MagpieFx.MAGPIE_CHIPS, OwlFx.OWL_CHIPS, SnailFx.SNAIL_CHIPS,
            SpiderFx.SPIDER_CHIPS, WolfFx.WOLF_CHIPS};
        String[] tableNames = {"beetle", "hedgehog", "magpie", "owl", "snail", "spider", "wolf"};
        beetle(); boss(); hedgehog(); magpie(); owl(); snail(); spider(); wolf(); remains(tables, tableNames); fireball();
        environment(); puffball(); pickup(); spore(); softGlow(); leaf(); drip(); melt();
    }

    private void beetle() {
        Rig<BeetleFx> r = pools("BeetleFx", () -> new BeetleFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<BeetleFx>> all = new ArrayList<>();
        add(all, r, "speck(100,200)", f -> f.speck(100, 200));
        add(all, r, "gather(100,150)", f -> f.gather(100, 150));
        add(all, r, "burst(100,200)", f -> f.burst(100, 200));
        add(all, r, "arrive(100,150)", f -> f.arrive(100, 150));
        add(all, r, "lineSpeck(100,150,160,190)", f -> f.lineSpeck(100, 150, 160, 190));
        add(all, r, "burstAt(100,150,200) in the air", f -> f.burstAt(100, 150, 200));
        add(all, r, "burstAt(100,190,200) on a surface", f -> f.burstAt(100, 190, 200));
        add(all, r, "poof(100,190,200)", f -> f.poof(100, 190, 200));
        inARow(r, all, 20);
    }

    private void boss() {
        Rig<BossFx> r = pools("BossFx", () -> new BossFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<BossFx>> all = new ArrayList<>();
        add(all, r, "speck(100,150,200)", f -> f.speck(100, 150, 200), 10);
        add(all, r, "burst(100,200)", f -> f.burst(100, 200), 40);
        add(all, r, "stompSpeck(100,150,200,40,160)", f -> f.stompSpeck(100, 150, 200, 40, 160));
        add(all, r, "stompBlast(100,150,200,40,160)", f -> f.stompBlast(100, 150, 200, 40, 160), 40);
        add(all, r, "stompBlast(100,190,200,90,110) narrow", f -> f.stompBlast(100, 190, 200, 90, 110), 40);
        add(all, r, "soil(100,120)", f -> f.soil(100, 120));
        add(all, r, "bark(100,200,40,30,6)", f -> f.bark(100, 200, 40, 30, 6));
        inARow(r, all, 40);
    }

    private void hedgehog() {
        Rig<HedgehogFx> r = pools("HedgehogFx", () -> new HedgehogFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<HedgehogFx>> all = new ArrayList<>();
        add(all, r, "speck(100,150,12)", f -> f.speck(100, 150, 12));
        add(all, r, "clink(100,150,+1)", f -> f.clink(100, 150, 1));
        add(all, r, "clink(100,150,-1)", f -> f.clink(100, 150, -1));
        add(all, r, "poof(100,150,160)", f -> f.poof(100, 150, 160));
        inARow(r, all, 0);
    }

    private void magpie() {
        Rig<MagpieFx> r = pools("MagpieFx", () -> new MagpieFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<MagpieFx>> all = new ArrayList<>();
        add(all, r, "spark(100,150,tip)", f -> f.spark(100, 150, true));
        add(all, r, "spark(100,150,mid)", f -> f.spark(100, 150, false));
        add(all, r, "burst(100,200)", f -> f.burst(100, 200));
        add(all, r, "cut(100,150)", f -> f.cut(100, 150));
        add(all, r, "steam(100,150)", f -> f.steam(100, 150));
        add(all, r, "poof(100,150)", f -> f.poof(100, 150));
        inARow(r, all, 0);
    }

    private void drip() {
        Rig<DripFx> r = pools("DripFx", () -> new DripFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<DripFx>> all = new ArrayList<>();
        add(all, r, "splash(100,200)", f -> f.splash(100, 200));
        add(all, r, "cut(100,150)", f -> f.cut(100, 150));
        add(all, r, "steam(100,150)", f -> f.steam(100, 150));
        inARow(r, all, 0);
    }

    private void owl() {
        Rig<OwlFx> r = pools("OwlFx", () -> new OwlFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<OwlFx>> all = new ArrayList<>();
        add(all, r, "shed(100,150,pale)", f -> f.shed(100, 150, true));
        add(all, r, "shed(100,150,dark)", f -> f.shed(100, 150, false));
        add(all, r, "launch(100,150)", f -> f.launch(100, 150));
        add(all, r, "poof(100,150)", f -> f.poof(100, 150));
        inARow(r, all, 0);
    }

    private void snail() {
        Rig<SnailFx> r = pools("SnailFx", () -> new SnailFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<SnailFx>> all = new ArrayList<>();
        add(all, r, "speck(100,160,150)", f -> f.speck(100, 160, 150));
        add(all, r, "swell(100,150,0.5)", f -> f.swell(100, 150, .5f));
        add(all, r, "swell(100,150,-1)", f -> f.swell(100, 150, -1));
        add(all, r, "swell(100,150,2)", f -> f.swell(100, 150, 2));
        add(all, r, "drip(100,150,200)", f -> f.drip(100, 150, 200));
        add(all, r, "splat(100,150,+1,floor)", f -> f.splat(100, 150, 1, false));
        add(all, r, "splat(100,150,-1,wall)", f -> f.splat(100, 150, -1, true));
        add(all, r, "steam(100,150,+1)", f -> f.steam(100, 150, 1));
        add(all, r, "steam(100,150,-1)", f -> f.steam(100, 150, -1));
        add(all, r, "poof(100,150,160)", f -> f.poof(100, 150, 160));
        inARow(r, all, 0);
    }

    private void spider() {
        Rig<SpiderFx> r = pools("SpiderFx", () -> new SpiderFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<SpiderFx>> all = new ArrayList<>();
        add(all, r, "silk(100,160,200)", f -> f.silk(100, 160, 200));
        add(all, r, "silkDown(100,120,180)", f -> f.silkDown(100, 120, 180));
        add(all, r, "shed(100,150)", f -> f.shed(100, 150));
        add(all, r, "snap(100,100,180)", f -> f.snap(100, 100, 180));
        add(all, r, "line(100,150)", f -> f.line(100, 150));
        add(all, r, "bite(100,200)", f -> f.bite(100, 200));
        add(all, r, "poof(100,150,160)", f -> f.poof(100, 150, 160));
        inARow(r, all, 0);
    }

    private void wolf() {
        Rig<WolfFx> r = pools("WolfFx", () -> new WolfFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<WolfFx>> all = new ArrayList<>();
        add(all, r, "breath(100,160,200)", f -> f.breath(100, 160, 200));
        add(all, r, "mark(100,200)", f -> f.mark(100, 200));
        Consumer<WolfFx> arcPoint = f -> f.hard().spawn(KimeriaParticleSystem.KIND_GRIT, f.arcPoint(), 0, 0, 0, 1, 1, 0, 0, 0);
        add(all, r, "arcPoint() drawn as a particle", arcPoint);
        add(all, r, "arc(100,150)", f -> f.arc(100, 150));
        add(all, r, "snap(100,200)", f -> f.snap(100, 200));
        add(all, r, "skid(100,200,+1)", f -> f.skid(100, 200, 1));
        add(all, r, "skid(100,200,-1)", f -> f.skid(100, 200, -1));
        add(all, r, "bite(100,200)", f -> f.bite(100, 200));
        add(all, r, "poof(100,150,160)", f -> f.poof(100, 150, 160));
        inARow(r, all, 0);
    }

    private void remains(float[][][] tables, String[] names) {
        Rig<RemainsFx> r = pools("RemainsFx", () -> new RemainsFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), null);
        List<Consumer<RemainsFx>> all = new ArrayList<>();
        for (int i = 0; i < tables.length; i++) { float[][] t = tables[i]; add(all, r, "crumble(100,200," + names[i] + ")", f -> f.crumble(100, 200, t)); }
        add(all, r, "burnGlow(100,200,1.2)", f -> f.burnGlow(100, 200, 1.2f));
        add(all, r, "burnFlame(100,200)", f -> f.burnFlame(100, 200));
        add(all, r, "burnOut(100,200)", f -> f.burnOut(100, 200));
        inARow(r, all, 0);
    }

    private void fireball() {
        Rig<FireballFx> r = pools("FireballFx", () -> new FireballFx(SEED), f -> new KimeriaParticleSystem[] {f.soft(), f.hard()}, new String[] {"soft", "hard"},
            (f, dt) -> f.update(dt), f -> rings(f.ringCount(), f::ringRadius));
        List<Consumer<FireballFx>> all = new ArrayList<>();
        add(all, r, "trail(100,100,+1)", f -> f.trail(100, 100, 1));
        add(all, r, "trail(100,100,-1)", f -> f.trail(100, 100, -1));
        add(all, r, "hit(100,100,+1)", f -> f.hit(100, 100, 1));
        add(all, r, "hit(100,100,-1)", f -> f.hit(100, 100, -1));
        add(all, r, "heavyHit(100,100,+1)", f -> f.heavyHit(100, 100, 1));
        add(all, r, "fizzle(100,100)", f -> f.fizzle(100, 100));
        inARow(r, all, 10);
    }

    private static String rings(int count, java.util.function.IntToDoubleFunction radius) {
        StringBuilder s = new StringBuilder("rings ").append(count);
        for (int i = 0; i < count; i++) s.append(' ').append(n((float) radius.applyAsDouble(i)));
        return s.toString();
    }

    private void environment() {
        Rig<EnvironmentFx> r = pools("EnvironmentFx", () -> new EnvironmentFx(() -> false, SEED), f -> new KimeriaParticleSystem[] {f.dust(), f.grit()},
            new String[] {"dust", "grit"}, (f, dt) -> f.update(dt), null);
        List<Consumer<EnvironmentFx>> all = new ArrayList<>();
        add(all, r, "dustPuff(100,200)", f -> f.dustPuff(100, 200));
        add(all, r, "landingPuff(100,200)", f -> f.landingPuff(100, 200));
        add(all, r, "stoneImpact(100,200,24)", f -> f.stoneImpact(100, 200, 24));
        add(all, r, "branchImpact(100,200,48)", f -> f.branchImpact(100, 200, 48));
        add(all, r, "barkChips(100,150)", f -> f.barkChips(100, 150));
        add(all, r, "thornSpecks(100,200)", f -> f.thornSpecks(100, 200));
        add(all, r, "splinters(100,150,200,live wood)", f -> f.splinters(100, 150, 200, false));
        add(all, r, "splinters(100,150,200,dead wood)", f -> f.splinters(100, 150, 200, true));
        add(all, r, "ceilingGrit(100,48,0)", f -> f.ceilingGrit(100, 48, 0), 40);
        add(all, r, "ceilingGrit(100,48,0,7)", f -> f.ceilingGrit(100, 48, 0, 7), 40);
        inARow(r, all, 40);
        scene(r, "mireDrops(100,200,7)", f -> f.mireDrops(100, 200, 7), 0);
        scene(r, "mireBubbles(100,200,5)", f -> f.mireBubbles(100, 200, 5), 0);
        scene(r, "waterDrops(100,200,7)", f -> f.waterDrops(100, 200, 7), 0);
        scene(r, "waterBubble(100,200)", f -> f.waterBubble(100, 200), 0);
        scene(r, "crumbs(100,150,166)", f -> f.crumbs(100, 150, 166), 0);
    }

    private void puffball() {
        Rig<PuffballFx> r = pools("PuffballFx", () -> new PuffballFx(80, 100, 48, 64, 104, 100, SEED), f -> new KimeriaParticleSystem[] {f.spores(), f.haze()},
            new String[] {"spores", "haze"}, (f, dt) -> f.update(dt, true, false), null);
        scene(r, "release()", PuffballFx::release, 0);
        Rig<PuffballFx> leaking = pools("PuffballFx", () -> new PuffballFx(80, 100, 48, 64, 104, 100, SEED), f -> new KimeriaParticleSystem[] {f.spores(), f.haze()},
            new String[] {"spores", "haze"}, (f, dt) -> f.update(dt, true, false), null);
        scene(leaking, "update(leaking) 60 frames", f -> { }, 60);
        Rig<PuffballFx> lethal = pools("PuffballFx", () -> new PuffballFx(80, 100, 48, 64, 104, 100, SEED), f -> new KimeriaParticleSystem[] {f.spores(), f.haze()},
            new String[] {"spores", "haze"}, (f, dt) -> f.update(dt, false, true), null);
        scene(lethal, "update(lethal) 60 frames", f -> { }, 60);
        scene(lethal, "update(lethal) 60 frames after release()", PuffballFx::release, 60);
    }

    private void pickup() {
        Rig<PickupSparksFx> r = pools("PickupSparksFx", () -> new PickupSparksFx(SEED), f -> new KimeriaParticleSystem[] {f.sparks()}, new String[] {"sparks"},
            (f, dt) -> f.update(dt), f -> rings(f.ringCount(), f::ringRadius));
        scene(r, "burst(100,100)", f -> f.burst(100, 100), 5);
    }

    private void spore() {
        Rig<SporeCloud> r = pools("SporeCloud", () -> new SporeCloud(80, 100, 48, 1.5f, SEED), f -> new KimeriaParticleSystem[] {f.particles()},
            new String[] {"particles"}, (f, dt) -> f.update(dt), f -> rings(f.ringCount(), i -> f.ringRadius()));
        scene(r, "burst()", SporeCloud::burst, 5);
    }

    private void melt() {
        Rig<MeltFx> r = pools("MeltFx", () -> new MeltFx(SEED), f -> new KimeriaParticleSystem[] {f.particles()}, new String[] {"sparks"},
            (f, dt) -> f.update(dt), null);
        scene(r, "melt(100,100,128,100)", f -> f.melt(100, 100, 128, 100), 5);
        inARow(r, List.of(f -> f.melt(100, 100, 128, 100), f -> f.melt(128, 100, 128, 100), f -> f.melt(156, 100, 128, 100),
            f -> f.melt(100, 100, 128, 100)), 5);
    }

    private void softGlow() {
        Rig<SoftGlowFx> r = pools("SoftGlowFx", () -> new SoftGlowFx(SoftGlowFx.PICKUP, SEED), f -> new KimeriaParticleSystem[] {f.light(), f.specks()},
            new String[] {"light", "specks"}, (f, dt) -> f.update(dt), null);
        scene(r, "PICKUP place(100,100,20,20) 90 frames", f -> f.place(100, 100, 20, 20), 90);
        Rig<SoftGlowFx> fairy = pools("SoftGlowFx", () -> new SoftGlowFx(SoftGlowFx.FAIRY_TARGET, SEED), f -> new KimeriaParticleSystem[] {f.light(), f.specks()},
            new String[] {"light", "specks"}, (f, dt) -> f.update(dt), null);
        scene(fairy, "FAIRY_TARGET place(100,100,16,24) 90 frames", f -> f.place(100, 100, 16, 24), 90);
        Rig<SoftGlowFx> self = pools("SoftGlowFx", () -> new SoftGlowFx(SoftGlowFx.FAIRY_SELF, SEED), f -> new KimeriaParticleSystem[] {f.light(), f.specks()},
            new String[] {"light", "specks"}, (f, dt) -> f.update(dt), null);
        scene(self, "FAIRY_SELF place(100,100,16,24) 90 frames", f -> f.place(100, 100, 16, 24), 90);
    }

    private void leaf() {
        Rig<LeafFx> r = pools("LeafFx", () -> new LeafFx(SEED), f -> new KimeriaParticleSystem[] {f.particles()}, new String[] {"leaves"},
            (f, dt) -> f.update(dt), null);
        scene(r, "start(320x180, 12)", f -> f.start(new Rectangle(0, 0, 320, 180), 12), 30);
        scene(r, "start(320x180, 12, avoid)", f -> f.start(new Rectangle(0, 0, 320, 180), 12, new float[] {100, 140}), 0);
    }

    private <T> void add(List<Consumer<T>> all, Rig<T> rig, String label, Consumer<T> act) { add(all, rig, label, act, 0); }

    private <T> void add(List<Consumer<T>> all, Rig<T> rig, String label, Consumer<T> act, int frames) {
        scene(rig, label, act, frames);
        all.add(act);
        // A call that spawns one particle and picks its colour or its kind by a roll is run 40 times, so every branch of the roll is seen.
        if (label.matches("(speck|gather|lineSpeck|spark|shed|silk|silkDown|breath|mark|trail|drip|line|arc)\\(.*"))
            scene(rig, label + " x40", f -> { for (int i = 0; i < 40; i++) act.accept(f); }, 0);
    }

    private String record(List<Scene> order) {
        Map<String, String> text = new HashMap<>();
        for (Scene s : order) text.put(s.name, s.text.get());
        StringBuilder out = new StringBuilder();
        for (Scene s : scenes) out.append("== ").append(s.name).append('\n').append(text.get(s.name));
        return out.toString();
    }

    @Test
    void everyCallSpawnsWhatTheRecordSays() throws Exception {
        build();
        String now = record(scenes);
        if (System.getenv("KIMERIA_EFFECTS_UPDATE") != null) { Files.createDirectories(RECORD.getParent()); Files.writeString(RECORD, now); return; }
        assertTrue(Files.exists(RECORD), RECORD + " is missing: run once with KIMERIA_EFFECTS_UPDATE=1");
        List<String> want = Files.readAllLines(RECORD), got = List.of(now.split("\n"));
        for (int i = 0; i < Math.min(want.size(), got.size()); i++) assertEquals(want.get(i), got.get(i), "line " + (i + 1) + " of " + RECORD);
        assertEquals(want.size(), got.size(), "number of lines of " + RECORD);
    }

    @Test
    void theRecordDoesNotDependOnTheOrderOfTheScenes() {
        build();
        String inOrder = record(scenes);
        List<Scene> shuffled = new ArrayList<>(scenes);
        Collections.shuffle(shuffled, new Random(11));
        assertEquals(inOrder, record(shuffled), "shuffled order");
        List<Scene> reversed = new ArrayList<>(scenes);
        Collections.reverse(reversed);
        assertEquals(inOrder, record(reversed), "reversed order");
        assertTrue(scenes.size() > 100, "scenes: " + scenes.size());
    }
}
