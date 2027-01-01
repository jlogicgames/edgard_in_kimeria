package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;

import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * How hard a room is, as the caves count it (#1013): the share of imprecise tries that get through. Each room is played by the mastered route its own test
 * class pins, made imprecise by {@link ImpreciseLevel}: the hero sets off up to a second late and every timed action is moved by up to 12 frames.
 * Two models are measured. {@code cave}: the caves' own. {@code aimed}: the hero has learned the room, so he aims at the middle of what each place allows
 * instead of where the script's author happened to put the key press, a stop that answers something he sees comes late too, and he jumps again when he has missed a step.
 * {@link RoomDifficultyTest} runs it; the numbers are scripted measurements, not playtests.
 */
final class RoomDifficulty {
    static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** Types that cannot hurt, for the estimate of what killed a try. */
    static final Set<String> HARMLESS = Set.of("Decor", "Wall", "Lever", "Trigger", "Collectable", "FireballRefill", "FallingPlatform", "Escalator", "Ladder", "StaticPlatform",
        "Carryable", "HoneyFungus", "FalseHoneyFungus", "HangingVine", "OwlBough", "MagpieBough", "PerchBough", "FloorCover", "BossLift", "Torch", "Stone", "Actionable", "Fireball");

    /** One try's script: it plays the room on the level until the level throws {@link ImpreciseLevel.Over} or {@link ImpreciseLevel.Again}. */
    interface Script {
        void play(ImpreciseLevel level) throws Throwable;

        /** A script that waits at the entrance itself ({@link CaveHero}, whose cues remember what they saw from the first frame on), or else the plain wait before it. */
        default void play(ImpreciseLevel level, int delay) throws Throwable {
            for (int f = 0; f < delay; f++) level.update(HeadlessLevelHarness.STEP);
            play(level);
        }
    }

    private interface Delayed extends Script {
        @Override default void play(ImpreciseLevel level) throws Throwable { play(level, 0); }
        @Override void play(ImpreciseLevel level, int delay) throws Throwable;
    }

    /** A room ready to be measured. */
    record Measured(ImpreciseLevel level, HeadlessLevelHarness h, Runnable fresh, Script script) { }

    /** The caves whose learned route is a {@link CaveHero}: the same route is measured here with no shifts of its own, and natively by {@link #nativeShare}. */
    private interface Out { CaveHero make(Level level, int delay, int[] shifts); }
    private record Cave(String map, String room, int timed, Out out) { }

    private static final Map<String, Cave> CAVES = new LinkedHashMap<>();
    private static void cave(String map, String room, String name, int timed, Out out) { CAVES.put(name, new Cave(map, room, timed, out)); }
    static {
        cave("forest-2", "forest-weir", "forest-weir-den", ForestWeirDenRoute.TIMED, ForestWeirDenRoute::hero);
        cave("forest-1", "forest-1-hive", "forest-1-hive-cave", ForestHiveCaveRoute.TIMED, ForestHiveCaveRoute::out);
        cave("forest-1", "forest-1-tree", "forest-1-tree-cave", ForestTreeCaveRoute.TIMED, ForestTreeCaveRoute::out);
        cave("forest-2", "forest-burrow", "forest-burrow-cave", ForestBurrowCaveRoute.TIMED, ForestBurrowCaveRoute::out);
        cave("forest-2", "forest-verge", "forest-verge-den", ForestVergeDenRoute.TIMED, ForestVergeDenRoute::hero);
        cave("forest-3", "forest-tumble", "forest-tumble-cave", ForestTumbleCaveRoute.TIMED, ForestTumbleCaveRoute::out);
        cave("forest-3", "forest-ruts", "forest-ruts-cave", ForestRutsCaveRoute.TIMED, ForestRutsCaveRoute::out);
        cave("forest-3", "forest-thicket", "forest-thicket-cave", ForestThicketCaveRoute.TIMED, ForestThicketCaveRoute::out);
        cave("forest-4", "forest-noose", "forest-noose-den", Forest4NooseDenRoute.TIMED, Forest4NooseDenRoute::out);
        cave("forest-4", "forest-roots", "forest-roots-cave", Forest4RootsCaveRoute.TIMED, Forest4RootsCaveRoute::out);
        cave("forest-4", "forest-logs", "forest-logs-den", Forest4LogsDenRoute.TIMED, Forest4LogsDenRoute::out);
        cave("forest-4", "forest-combs", "forest-combs-cave", Forest4CombsCaveRoute.TIMED, Forest4CombsCaveRoute::out);
        cave("forest-4", "forest-scar", "forest-scar-den", Forest4ScarDenRoute.TIMED, Forest4ScarDenRoute::out);
        cave("forest-4", "forest-pale", "forest-pale-cave", Forest4PaleCaveRoute.TIMED, Forest4PaleCaveRoute::out);
    }

    private RoomDifficulty() { }

    static List<String> caves() {
        List<String> names = new ArrayList<>(CAVES.keySet());
        names.add(0, "forest-1-guard-cave");
        names.add(SwampFernLodgeTest.ROOM);
        return names;
    }

    // ---- the rooms' own routes ----

    /** The test class of a room: {@code forest-1-mob} is {@code Forest1MobTest}, {@code forest-watch} is {@code ForestWatchTest}; the fork's is named after the room alone. */
    private static Class<?> testOf(String room) throws ClassNotFoundException {
        if (room.equals("forest-fork")) return ForkRoomTest.class;
        StringBuilder name = new StringBuilder();
        for (String part : room.split("-")) name.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        return Class.forName(RoomDifficulty.class.getPackageName() + "." + name + "Test");
    }

    private static Object make(Class<?> type) throws ReflectiveOperationException {
        if (type.getEnclosingClass() != null && !java.lang.reflect.Modifier.isStatic(type.getModifiers())) {
            Constructor<?> inner = type.getDeclaredConstructor(type.getEnclosingClass());
            inner.setAccessible(true);
            return inner.newInstance(make(type.getEnclosingClass()));
        }
        Constructor<?> plain = type.getDeclaredConstructor();
        plain.setAccessible(true);
        return plain.newInstance();
    }

    private static Object call(Object target, String name, Object... args) throws Throwable {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass())
            for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                try { return m.invoke(target, args); } catch (InvocationTargetException e) { throw e.getCause(); }
            }
        throw new NoSuchMethodException(target.getClass() + "." + name);
    }

    private static java.lang.reflect.Field field(Object target, String name) throws NoSuchFieldException {
        for (Class<?> c = target.getClass(); c != null; c = c.getSuperclass())
            try { var f = c.getDeclaredField(name); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { /* the next class up */ }
        throw new NoSuchFieldException(target.getClass() + "." + name);
    }

    private static final class Taken extends Error { Taken() { super(null, null, false, false); } }

    /** The hero the room's test sends from every start, taken from its first run (the ordinary warnings come first), or null when the class has no such test. */
    private static Function<Level, RouteHero.Hero> taken(Object test) throws Throwable {
        for (Method m : test.getClass().getDeclaredMethods()) if (m.getName().endsWith("PassedFromEveryStart")) {
            List<Function<Level, RouteHero.Hero>> got = new ArrayList<>();
            RouteHero.tap = hero -> { got.add(hero); throw new Taken(); };
            m.setAccessible(true);
            try { m.invoke(test); } catch (InvocationTargetException e) { if (got.isEmpty()) throw e.getCause(); } finally { RouteHero.tap = null; }
            return got.get(0);
        }
        return null;
    }

    private static ImpreciseLevel walkTo(ImpreciseLevel level, String room, Function<Object, Player> fresh) {
        while (!room.equals(level.currentRoomName())) {
            if (!level.hasNextRoom()) throw new AssertionError("no room named " + room);
            level.enterNextRoom(fresh.apply(null));
        }
        level.roomRipple().clear();
        return level;
    }

    static Measured room(String map, String room) throws Throwable {
        Class<?> type = testOf(room);
        Object test = null;
        for (Class<?> c : type.getDeclaredClasses()) if (c.getSimpleName().equals("EveryStart")) test = make(c);
        if (test == null) test = make(type);
        call(test, "setUp");
        if (room.equals("forest-1-traps")) return traps(test, map, room);
        HeadlessLevelHarness h = (HeadlessLevelHarness) field(test, "h").get(test);
        Function<Level, RouteHero.Hero> hero = room.startsWith("forest-1-") && !(test instanceof RouteHero) ? null : taken(test);
        // the test's assertAll swallows Taken and goes on to the setting with longer warnings, which it then never takes back
        if (test instanceof RouteHero) call(test, "setLonger", false);
        assertOrdinaryWarnings(h.game());
        ImpreciseLevel level = walkTo(new ImpreciseLevel(h, map), room, o -> new Player(h.assets(), h.game(), 0, 0));
        level.rangedStock.restore(0);
        Object t = test;
        Script script = hero != null ? l -> {
            RouteHero.Hero acts = hero.apply(l);
            while (true) { h.held.clear(); h.pressed.clear(); acts.act(l, l.player.hitboxBounds()); l.update(HeadlessLevelHarness.STEP); }
        } : switch (room) {
            case "forest-1-lever" -> l -> { field(t, "hopping").set(t, false); call(t, "mandatory", l); };
            case "forest-1-bramble" -> l -> call(t, "solve", l);
            case "forest-1-climb" -> l -> { h.given = l; call(t, "run", Forest1ClimbTest.Plan.BAIT, 0); };
            case "forest-1-route" -> l -> { field(t, "theBat").set(t, RouteHeroBat.of(l)); call(t, "mandatory", l); };
            case "forest-1-guard" -> l -> { field(t, "theMob").set(t, call(t, "mob", l)); field(t, "committedFrames").set(t, 0); call(t, "floorRoute", l, true); };
            case "forest-1-hive" -> l -> call(t, "route", l, 0f);
            case "forest-1-tree" -> l -> call(t, "climb", l, call(t, "fastLine"), -1f);
            default -> throw new IllegalStateException(room + " has no usable route");
        };
        return new Measured(level, h, () -> level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0)), script);
    }

    private static void assertOrdinaryWarnings(GameContext game) {
        if (game.trapWarnings().duration(1f) != 1f) throw new AssertionError("the longer-warnings assist is on");
    }

    private static final class RouteHeroBat {
        static Object of(Level l) { return l.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Bat.class::isInstance).findFirst().orElse(null); }
    }

    /** The trap course's class has a harness of its own. */
    @SuppressWarnings("unchecked")
    private static Measured traps(Object t, String map, String room) throws Throwable {
        Assets assets = (Assets) field(t, "assets").get(t);
        GameContext game = (GameContext) field(t, "game").get(t);
        var held = (Set<Integer>) field(t, "held").get(t);
        var pressed = (Set<Integer>) field(t, "pressed").get(t);
        ImpreciseLevel level = walkTo(new ImpreciseLevel(assets, game, held, pressed, map), room, o -> new Player(assets, game, 0, 0));
        level.rangedStock.restore(0);
        return new Measured(level, null, () -> level.resetCurrentRoom(new Player(assets, game, 0, 0)), l -> {
            call(t, "rememberMob", l);
            field(t, "theLog").set(t, l.ground.fallingPlatforms.stream().filter(f -> f.skin() == FallingPlatform.Skin.LOG).findFirst().orElseThrow());
            Class<?> plan = Arrays.stream(Forest1TrapsTest.class.getDeclaredClasses()).filter(c -> c.getSimpleName().equals("Plan")).findFirst().orElseThrow();
            call(t, "run", l, make(plan), ImpreciseLevel.MAX_FRAMES + 10);
        });
    }

    private static ImpreciseLevel enter(HeadlessLevelHarness h, String map, String room, String name) {
        ImpreciseLevel level = walkTo(new ImpreciseLevel(h, map), room, o -> new Player(h.assets(), h.game(), 0, 0));
        Rectangle r = level.roomLayout.decoyNamed(name).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        level.roomRipple().clear();
        if (!name.equals(level.sideRoomName())) throw new AssertionError("not in " + name);
        return level;
    }

    /** The Swamp's first lodge, by the hero of its own test. */
    private static Measured lodge() throws Throwable {
        SwampFernLodgeTest test = new SwampFernLodgeTest();
        call(test, "setUp");
        HeadlessLevelHarness h = (HeadlessLevelHarness) field(test, "h").get(test);
        Function<Level, RouteHero.Hero> hero = taken(test);
        call(test, "setLonger", false);
        assertOrdinaryWarnings(h.game());
        ImpreciseLevel level = enter(h, "swamp-1", SwampFernLodgeTest.OUTSIDE, SwampFernLodgeTest.ROOM);
        return new Measured(level, h, () -> level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0)), l -> {
            RouteHero.Hero acts = hero.apply(l);
            while (true) { h.held.clear(); h.pressed.clear(); acts.act(l, l.player.hitboxBounds()); l.update(HeadlessLevelHarness.STEP); }
        });
    }

    static Measured cave(String name) throws Throwable {
        if (name.equals(SwampFernLodgeTest.ROOM)) return lodge();
        HeadlessLevelHarness h = new HeadlessLevelHarness();
        h.setUp();
        if (DENS.contains(name)) return den(h, name);
        boolean guard = name.equals("forest-1-guard-cave");
        Cave cave = CAVES.get(name);
        ImpreciseLevel level = guard ? enter(h, "forest-1", "forest-1-guard", name) : enter(h, cave.map, cave.room, name);
        Delayed script = guard ? (l, delay) -> {
            ForestGuardCaveRoute hero = new ForestGuardCaveRoute(l, delay, null, ForestGuardCaveRoute.FIRST_JUMP_AT, ForestGuardCaveRoute.SECOND_JUMP_AT);
            while (true) { h.held.clear(); h.pressed.clear(); hero.drive(l, h.held, h.pressed); l.update(HeadlessLevelHarness.STEP); }
        } : (l, delay) -> drive(l, h, cave.out.make(l, delay, null));
        return new Measured(level, h, () -> level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0)), script);
    }

    /** The two dens whose own tests use another model ({@link #caves} leaves them out): played here by the same routes, with this class's imprecision. */
    static final List<String> DENS = List.of("forest-copse-den", "forest-fork-den");

    /** The fork den's recorded keys keep their own clock, so its tries are shifted as {@link ForkDenEscapeTest} shifts them, from any start. A try that gets stuck counts as a death here, and lasts as long as the recording: an open-loop recording goes on after a missed hop. */
    private static Result forkDen(Measured m, int jitter, int tries) throws Throwable {
        Result r = new Result();
        int actions = ForkDenRoute.actions(ForkDenRoute.ESCAPE).size();
        for (int seed : SEEDS) {
            Random rnd = new Random(seed);
            for (int i = 0; i < tries; i++) {
                int[] shifts = new int[actions];
                for (int k = 0; k < actions; k++) shifts[k] = rnd.nextInt(2 * jitter + 1) - jitter;
                ForkDenRoute hero = new ForkDenRoute(ForkDenRoute.ESCAPE, rnd.nextInt(60), shifts);
                m.level.correcting = false;
                ImpreciseLevel.End end = play(m, new int[ImpreciseLevel.MAX_ACTIONS], 0, l -> {
                    for (int f = 0; f < hero.frames(); f++) { m.h.held.clear(); m.h.pressed.clear(); hero.drive(f, m.h.held, m.h.pressed); l.update(HeadlessLevelHarness.STEP); }
                });
                r.tries++;
                if (end == ImpreciseLevel.End.OUT) { r.out++; r.seconds += m.level.frames() / 60.0; } else { r.died++; r.lostSeconds += m.level.frames() / 60.0; }
            }
        }
        if (r.out > 0) r.seconds /= r.out;
        if (r.died > 0) r.lostSeconds /= r.died;
        return r;
    }

    private static Measured den(HeadlessLevelHarness h, String name) {
        ImpreciseLevel level = enter(h, "forest-3", name.substring(0, name.length() - 4), name);
        Script script = name.equals("forest-copse-den") ? l -> {
            ForestCopseDenRoute hero = new ForestCopseDenRoute(l, 100, 100);
            while (true) { h.held.clear(); h.pressed.clear(); hero.drive(l, h.held, h.pressed); l.update(HeadlessLevelHarness.STEP); }
        } : l -> {
            ForkDenRoute hero = new ForkDenRoute(ForkDenRoute.ESCAPE, 0, null);
            for (int f = 0; f < hero.frames(); f++) { h.held.clear(); h.pressed.clear(); hero.drive(f, h.held, h.pressed); l.update(HeadlessLevelHarness.STEP); }
        };
        return new Measured(level, h, () -> level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0)), script);
    }

    private static void drive(Level l, HeadlessLevelHarness h, CaveHero hero) {
        while (true) { h.held.clear(); h.pressed.clear(); hero.drive(h.held, h.pressed); l.update(HeadlessLevelHarness.STEP); }
    }

    /** The share a cave's own test counts: {@link CaveHero}'s shifts, the same seeds and draws, no shift of {@link ImpreciseLevel}. */
    static double nativeShare(String name, Measured m, int seed, int tries) throws Throwable {
        Cave cave = CAVES.get(name);
        if (cave == null) return Double.NaN;
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < tries; i++) {
            int[] shifts = new int[cave.timed];
            for (int k = 0; k < shifts.length; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            if (play(m, new int[ImpreciseLevel.MAX_ACTIONS], 0, l -> drive(l, m.h, cave.out.make(l, delay, shifts))) == ImpreciseLevel.End.OUT) out++;
        }
        return 100.0 * out / tries;
    }

    // ---- a try ----

    private static ImpreciseLevel.End play(Measured m, int[] noise, int delay, Script script) throws Throwable {
        ImpreciseLevel level = m.level;
        for (int round = 0; ; round++) {
            level.finish();
            m.fresh.run();
            level.roomRipple().clear();
            level.begin(noise, round > 0);
            try {
                script.play(level, delay);
                level.end = ImpreciseLevel.End.STUCK; // a script that gave up
                level.killer = "stuck";
            } catch (ImpreciseLevel.Again again) {
                continue;
            } catch (ImpreciseLevel.Over over) { /* the level knows how it ended */
            } catch (AssertionError gaveUp) {
                level.end = ImpreciseLevel.End.STUCK;
                level.killer = "stuck";
            }
            level.finish();
            return level.end;
        }
    }

    /** What the tries of one room and one model came to. */
    static final class Result {
        final double[] shares = new double[SEEDS.length];
        final Map<String, Integer> ends = new TreeMap<>(), places = new HashMap<>();
        double seconds, actions, lostSeconds;
        int out, tries, died;

        /** The share among the tries that ended, one way or the other: a script that lost its thread after a missed hop says nothing of the danger. */
        double decided() { int lost = ends.getOrDefault("stuck", 0); return 100.0 * out / Math.max(1, tries - lost); }

        double mean() { return Arrays.stream(shares).average().orElse(Double.NaN); }

        static String top(Map<String, Integer> counts, int n, int of) {
            StringBuilder s = new StringBuilder();
            counts.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder()).thenComparing(Map.Entry.comparingByKey())).limit(n)
                .forEach(e -> s.append(s.isEmpty() ? "" : "; ").append(e.getKey()).append(' ').append(Math.round(100.0 * e.getValue() / of)).append('%'));
            return s.toString();
        }
    }

    /** The waits at the entrance from which the undisturbed route passes: all sixty in every room but one, whose hero is said to wait for a good moment. */
    private static List<Integer> starts(Measured m) throws Throwable {
        List<Integer> good = new ArrayList<>();
        for (int d = 0; d < 60; d++) if (play(m, new int[ImpreciseLevel.MAX_ACTIONS], d, m.script) == ImpreciseLevel.End.OUT) good.add(d);
        if (good.size() > 55) { good.clear(); for (int d = 0; d < 60; d++) good.add(d); }
        return good;
    }

    private static int[] noise(Random rnd, int jitter) {
        int[] noise = new int[ImpreciseLevel.MAX_ACTIONS];
        for (int k = 0; k < noise.length; k++) noise[k] = rnd.nextInt(2 * jitter + 1) - jitter;
        return noise;
    }

    private static Result caveModel(Measured m, List<Integer> starts, int tries) throws Throwable {
        m.level.correcting = false;
        m.level.centre = Map.of();
        return tries(m, starts, SEEDS, ImpreciseLevel.JITTER, tries);
    }

    private static final int[] AIM_LESSONS = {20_261_217, 1105};
    private static final int CHOICE_SEED = 1103, CHOICE_TRIES = 200;

    /** The aims a hero may have in this room: the script's own and what he learned in each of two courses of lessons, which do not always come to the same. */
    static List<Map<Integer, Double>> aims(Measured m, List<Integer> starts) throws Throwable {
        List<Map<Integer, Double>> aims = new ArrayList<>(List.of(Map.of()));
        for (int seed : AIM_LESSONS) aims.add(learn(m, starts, seed));
        return aims;
    }

    /**
     * The aimed model at one imprecision. An aim learned at +-12 frames can kill a steadier hero every time (it did in {@code forest-midges} and {@code forest-noose-den}),
     * so the hero takes, for this imprecision, the aim that gets out most often. It is chosen on tries of its own, so that the choice does not flatter the measure.
     */
    static Result aimed(Measured m, List<Integer> starts, List<Map<Integer, Double>> aims, int jitter, int tries) throws Throwable {
        m.level.correcting = true;
        Map<Integer, Double> best = aims.get(0);
        int most = -1;
        for (Map<Integer, Double> aim : aims) {
            m.level.centre = aim;
            int out = tries(m, starts, new int[] {CHOICE_SEED}, jitter, CHOICE_TRIES).out;
            if (out > most) { most = out; best = aim; }
        }
        m.level.centre = best;
        return tries(m, starts, SEEDS, jitter, tries);
    }

    private static Result tries(Measured m, List<Integer> starts, int[] seeds, int jitter, int tries) throws Throwable {
        Result r = new Result();
        for (int s = 0; s < seeds.length; s++) {
            Random rnd = new Random(seeds[s]);
            int out = 0;
            for (int i = 0; i < tries; i++) {
                int[] noise = noise(rnd, jitter);
                ImpreciseLevel.End end = play(m, noise, starts.get(rnd.nextInt(starts.size())), m.script);
                r.tries++;
                if (end == ImpreciseLevel.End.OUT) { out++; r.out++; r.seconds += m.level.frames() / 60.0; r.actions += m.level.actions(); continue; }
                if (end != ImpreciseLevel.End.STUCK) { r.died++; r.lostSeconds += m.level.frames() / 60.0; }
                int at = Math.round(m.level.endX / 32) * 32;
                r.ends.merge(m.level.killer, 1, Integer::sum);
                r.places.merge(m.level.killer + "@" + at + (m.level.end == ImpreciseLevel.End.STUCK ? "/" + Math.round(m.level.endY) : ""), 1, Integer::sum);
            }
            r.shares[s] = 100.0 * out / tries;
        }
        if (r.died > 0) r.lostSeconds /= r.died;
        if (r.out > 0) { r.seconds /= r.out; r.actions /= r.out; }
        return r;
    }

    /** A stop made at one place in more than this share of the tries is a spot the route knows; a stop that answers an owl or a shadow falls wherever he is then. */
    private static final double KNOWN_SPOT = 0.12;
    private static final int LESSONS = 8, LESSON_TRIES = 250, OUTLIVES = 150;

    /**
     * The aim a hero comes to when he plays the room many times: for every action at a place, the middle of the shifts he outlived (he is out, or
     * has done two more things and lived on for a while). Of all the aims he has tried, the first one among them the script's own, he keeps the best. An action that waits for something is not aimed: he cannot act before he has seen it.
     */
    private static Map<Integer, Double> learn(Measured m, List<Integer> starts, int seed) throws Throwable {
        Map<Integer, Double> centre = new HashMap<>(), best = Map.of();
        int most = -1;
        m.level.centre = centre;
        Random rnd = new Random(1013);
        m.level.correcting = false;
        Map<Integer, Integer> seen = new HashMap<>();
        for (int i = 0; i < LESSON_TRIES; i++) {
            play(m, noise(rnd, ImpreciseLevel.JITTER), starts.get(rnd.nextInt(starts.size())), m.script);
            for (int spot : new java.util.HashSet<>(m.level.stops)) seen.merge(spot, 1, Integer::sum);
        }
        Set<Integer> spots = new java.util.HashSet<>();
        for (int spot : seen.keySet()) if (seen.get(spot) + Math.max(seen.getOrDefault(spot - 1, 0), seen.getOrDefault(spot + 1, 0)) > LESSON_TRIES * KNOWN_SPOT) spots.add(spot);
        m.level.spots = spots;
        m.level.correcting = true;
        for (int lesson = 0; lesson < LESSONS; lesson++) {
            rnd = new Random(seed); // every lesson plays the same tries, so that two aims can be compared; the measurement has seeds of its own
            int out = 0;
            Map<Integer, double[]> sums = new HashMap<>();
            for (int i = 0; i < LESSON_TRIES; i++) {
                ImpreciseLevel.End end = play(m, noise(rnd, ImpreciseLevel.JITTER), starts.get(rnd.nextInt(starts.size())), m.script);
                if (end == ImpreciseLevel.End.OUT) out++;
                for (int k = 0; k < m.level.actions(); k++) {
                    var a = m.level.action(k);
                    if (!a.place()) continue;
                    double[] sum = sums.computeIfAbsent(a.key(), x -> new double[3]);
                    sum[2]++;
                    boolean outlived = k + 2 < m.level.actions() && m.level.frames() > Math.max(m.level.frameOf(k) + OUTLIVES, m.level.frameOf(k + 2) + OUTLIVES / 2);
                    if (end == ImpreciseLevel.End.OUT || outlived && end != ImpreciseLevel.End.STUCK) { sum[0] += a.shift(); sum[1]++; }
                }
            }
            if (out > most) { most = out; best = new HashMap<>(centre); }
            for (var e : sums.entrySet()) {
                double[] sum = e.getValue();
                if (sum[1] < 10 || sum[1] > 0.97 * sum[2]) continue; // too rare to learn from, or nothing to learn
                double old = centre.getOrDefault(e.getKey(), 0.0);
                centre.put(e.getKey(), Math.max(-18, Math.min(18, old + 1.5 * (sum[0] / sum[1] - old))));
            }
        }
        return best;
    }

    // ---- the command line: one room or cave a line ----

    static List<String> rooms() throws IOException {
        List<String> out = new ArrayList<>();
        for (int level = 1; level <= 4; level++)
            for (String line : Files.readAllLines(assets().resolve("tiles/forest-" + level + ".level")))
                if (line.startsWith("room ") && !line.endsWith("forest-boss")) out.add("forest-" + level + "/" + line.substring(5).trim());
        return out;
    }

    private static Path assets() { return Files.exists(Path.of("assets")) ? Path.of("assets") : Path.of("../assets"); }

    static String measureOne(String spec, int tries) {
        try {
            boolean cave = !spec.contains("/");
            Measured m = cave ? cave(spec) : room(spec.substring(0, spec.indexOf('/')), spec.substring(spec.indexOf('/') + 1));
            StringBuilder s = new StringBuilder(spec);
            double own = Double.NaN;
            if (cave && CAVES.containsKey(spec)) { own = 0; for (int seed : SEEDS) own += nativeShare(spec, m, seed, tries) / SEEDS.length; }
            List<Integer> starts = starts(m);
            if (starts.isEmpty()) return spec + "\tFAILED\tno start passes";
            s.append(String.format(Locale.ROOT, "\t%d\t%.2f", starts.size(), own));
            Result caves = caveModel(m, starts, tries);
            List<Map<Integer, Double>> aims = aims(m, starts);
            for (int model = 0; model < 3; model++) {
                Result r = model == 0 ? caves : aimed(m, starts, aims, model == 2 ? ImpreciseLevel.JITTER / 2 : ImpreciseLevel.JITTER, tries);
                s.append(String.format(Locale.ROOT, "\t%.2f\t%.2f\t%s\t%.2f\t%.1f\t%s\t%s", r.mean(), r.decided(), Arrays.toString(r.shares), r.seconds, r.actions,
                    Result.top(r.ends, 3, Math.max(1, r.tries - r.out)), Result.top(r.places, 4, Math.max(1, r.tries - r.out))));
            }
            if (m.h != null) assertOrdinaryWarnings(m.h.game());
            return s.toString();
        } catch (Throwable e) {
            StackTraceElement at = e.getStackTrace().length > 0 ? e.getStackTrace()[0] : null;
            return spec + "\tFAILED\t" + e + " at " + at;
        }
    }

    /** The imprecisions (frames either way) a room is played with for the forecast of the author's time ({@link RoomForecast}). */
    static final int[] SWEEP = {0, 3, 6, 9, 12, 15, 18, 22, 27, 33};

    /** A line for {@link RoomForecast}: the name, the seconds from the entrance to the exit of the undisturbed route at its best moment to set off, the wait for that moment counted (a card's time leaves it out: it is the luckiest of many moments), then for each of {@link #SWEEP} {@code share,seconds out,seconds of a lost try}. */
    static String sweepOne(String spec, int tries) {
        try {
            Measured m = spec.contains("/") ? room(spec.substring(0, spec.indexOf('/')), spec.substring(spec.indexOf('/') + 1)) : cave(spec);
            m.level.correcting = true;
            List<Integer> starts = starts(m);
            if (starts.isEmpty()) return spec + "\tFAILED\tno start passes";
            double perfect = Double.MAX_VALUE;
            for (int d = 0; d < Math.min(1200, perfect * 60); d++)
                if (play(m, new int[ImpreciseLevel.MAX_ACTIONS], d, m.script) == ImpreciseLevel.End.OUT) perfect = Math.min(perfect, m.level.frames() / 60.0);
            StringBuilder s = new StringBuilder(spec).append(String.format(Locale.ROOT, "\t%.2f", perfect));
            List<Map<Integer, Double>> aims = spec.equals("forest-fork-den") ? List.of() : aims(m, starts);
            for (int jitter : SWEEP) {
                Result r = spec.equals("forest-fork-den") ? forkDen(m, jitter, tries) : aimed(m, starts, aims, jitter, tries);
                s.append(String.format(Locale.ROOT, "\t%.2f,%.2f,%.2f", r.decided(), r.seconds, r.lostSeconds));
            }
            if (m.h != null) assertOrdinaryWarnings(m.h.game());
            return s.toString();
        } catch (Throwable e) {
            return spec + "\tFAILED\t" + e + " at " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : null);
        }
    }

    /** The first line of {@code room-difficulty.tsv}; {@code share} is the number to read, {@link #main} explains the others. */
    static final String HEADER = "room\tstarts\tcave_test" + model("cave") + model("aimed").replace("aimed_decided", "share") + model("half").replace("half_decided", "half_share") + "\tmeasured_s";

    private static String model(String name) {
        StringBuilder s = new StringBuilder();
        for (String column : List.of("all", "decided", "seeds", "seconds", "actions", "ends", "places")) s.append('\t').append(name).append('_').append(column);
        return s.toString();
    }

    /** The first line of {@code room-sweep.tsv}. */
    static String sweepHeader() {
        StringBuilder s = new StringBuilder("room\tperfect_s");
        for (int jitter : SWEEP) s.append("\tj").append(jitter).append("_share,out_s,lost_s");
        return s.toString();
    }

    /** Every cave the maps of the Forest hold: a map with a {@code SideRoom}, named after it. */
    static Set<String> cavesOfTheMaps() throws IOException {
        Set<String> names = new java.util.TreeSet<>();
        for (String world : new String[]{"forest", "swamp"}) try (var files = Files.list(assets().resolve("tiles/" + world))) {
            for (Path f : files.filter(f -> f.toString().endsWith(".tmx")).toList())
                if (Files.readString(f).contains("type=\"SideRoom\"")) names.add(f.getFileName().toString().replace(".tmx", ""));
        }
        return names;
    }

    /**
     * {@code <tries a seed> <output file> <room or cave>...}: appends a tab-separated line each: the name; how many of the 60 starts the undisturbed route passes
     * from; the share a cave's own test counts; then for each of three models (the caves' own, the aimed one, the aimed one at half the imprecision) the mean
     * share that gets out, the same without the tries whose script got stuck, the share of every seed, the seconds and the timed actions of a try that got out,
     * what was nearest when the others ended and where (kind@room x); last the seconds the measurement took. With {@code sweep} before the tries a line of
     * {@link #sweepOne} instead.
     */
    public static void main(String[] args) throws IOException {
        boolean sweep = args[0].equals("sweep");
        if (sweep) args = Arrays.copyOfRange(args, 1, args.length);
        int tries = Integer.parseInt(args[0]);
        for (int i = 2; i < args.length; i++) {
            long t = System.nanoTime();
            String line = sweep ? sweepOne(args[i], tries) : measureOne(args[i], tries);
            Files.writeString(Path.of(args[1]), line + (sweep ? "" : "\t" + (System.nanoTime() - t) / 1_000_000_000L) + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            System.out.println(line);
        }
        System.exit(0);
    }
}
