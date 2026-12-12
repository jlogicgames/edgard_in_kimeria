package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.JumpChains;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-copse} and {@code forest-fork} of forest-3 after #975 (D271 jumps, D272 shapes; the knots of #954, D220, stay). A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die, from every fourth of those starts ({@link #SAMPLE}); running back from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3CopseForkRoomsTest {
    private static final float STEP = HeadlessLevelHarness.STEP, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    private static final int STARTS = System.getenv("STARTS") == null ? 1200 : Integer.parseInt(System.getenv("STARTS")), STRIDE = 4, SAMPLE = STARTS / STRIDE, RUN_FRAMES = 60 * 40;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** What the hero presses in a frame: the keys go into {@code h.held} and {@code h.pressed}. */
    private interface Hero { void act(Level level, Rectangle body); }

    private void setLonger(boolean longer) {
        try {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private static boolean dead(Level level) { return level.player.isGotHit() || level.touchesDeadline(level.player.hitboxBounds()); }
    private static float right(Rectangle body) { return body.x + body.width; }
    private static float feet(Rectangle body) { return body.y + body.height; }
    private void walk(boolean right) { h.held.add(right ? Input.Keys.D : Input.Keys.A); }
    private void jump() { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }

    /** Where the last run of {@link #run} ended, for a failure's message: the hero's right edge and his feet in the map, the frame. */
    private String ended = "";
    /** The jump counter of D271 while a route is run for it, else null. */
    private RouteJumps watching;

    /** Frames from setting off to the exit after {@code delay} frames at the entrance, or -1 for a death or a stuck hero. */
    private int run(Level level, int delay, Function<Level, Hero> hero) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) { level.update(STEP); if (dead(level)) { ended = "at the entrance"; return -1; } }
        Hero script = hero.apply(level);
        for (int f = 1; f <= RUN_FRAMES; f++) {
            h.held.clear(); h.pressed.clear();
            script.act(level, level.player.hitboxBounds());
            level.update(STEP);
            if (watching != null) watching.observe(level.player);
            Rectangle me = level.player.hitboxBounds();
            ended = String.format(Locale.ROOT, "%s right %.0f feet %.0f frame %d", dead(level) ? "dead" : "alive", right(me) - level.currentRoomBounds().x, feet(me), f);
            if (dead(level)) return -1;
            if (level.atRoomExit() || level.player.getState() == Player.State.DISAPPEARING) return f; // the last room ends the level on its Checkpoint
        }
        return -1;
    }

    // -- a tiny script language: steps are run in order, a step returns true when it has finished and issues no key --

    private interface Step { boolean act(Level level, Rectangle me); }

    private Hero script(Step... steps) {
        int[] at = {0};
        return (level, me) -> { while (at[0] < steps.length && steps[at[0]].act(level, me)) at[0]++; };
    }

    private Step walkTo(float rightEdge) { return walkTo(rightEdge, l -> false); }

    /** Walks right until {@code rightEdge}, standing still while {@code halt} says so. */
    private Step walkTo(float rightEdge, Predicate<Level> halt) {
        return (l, me) -> { if (right(me) >= rightEdge) return true; if (!halt.test(l)) walk(true); return false; };
    }

    private Step waitFor(Predicate<Level> ready) { return (l, me) -> ready.test(l); }

    private Step hop(float takeOff, float landRight) { return hop(takeOff, landRight, l -> true); }

    /** Walks to {@code takeOff} (right edge), waits there while {@code ready} says no, jumps, holds right in the air until the right edge reaches {@code landRight}, then lets go; done on landing. */
    private Step hop(float takeOff, float landRight, Predicate<Level> ready) {
        int[] state = {0, 0};
        return (l, me) -> {
            if (state[0] == 0) {
                if (!l.player.isOnGround()) return false;
                if (right(me) < takeOff) { walk(true); return false; }
                if (!ready.test(l)) return false;
                state[0] = 1;
            }
            if (state[0] == 1) { jump(); walk(true); state[0] = 2; state[1] = 0; return false; }
            state[1]++;
            if (state[1] > 3 && l.player.isOnGround()) return true;
            if (right(me) < landRight) walk(true);
            return false;
        };
    }

    private <T> T find(Level level, Class<T> type) {
        for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
        return null;
    }

    /** One fresh press of the sword at a live monster just ahead of the grounded hero. */
    private final class Sword {
        private boolean swinging;
        void answer(Level level, Rectangle me) {
            boolean ahead = false;
            for (var o : level.objects) if (o instanceof Enemy<?> e && !(o instanceof Beetle) && !(o instanceof MosquitoSwarm) && !e.isDefeated()) {
                Rectangle b = e.hitboxBounds();
                if (level.player.isOnGround() && b.x >= me.x && b.x - right(me) < 18 && b.y < feet(me) && b.y + b.height > me.y) ahead = true;
            }
            if (ahead && !swinging) h.pressed.add(Input.Keys.K);
            swinging = ahead;
        }
    }

    /** True while a stone that strikes ahead still hangs or falls and the hero stands at the edge of its shards, which lie from {@code from} to {@code to}. */
    private static boolean shards(Level l, float from, float to) {
        Rectangle me = l.player.hitboxBounds();
        for (int i = 0; i < l.objects.size(); i++) if (l.objects.get(i) instanceof FallingStone s && s.ahead() && !s.isSpent()) {
            float left = s.shardBounds().x, gap = left - right(me);
            if (left >= from && left < to && gap >= 0 && gap <= ScriptedAnswers.SHARDS_STOP) return true;
        }
        return false;
    }

    /** What a hero who watches a flyer sees: where it is and which way it goes, hence where it will be. */
    private static final class Watch {
        private float last = Float.NaN, now, way;
        void see(float at) { if (!Float.isNaN(last) && at != last) way = Math.signum(at - last); last = now = at; }
        /** Where it is {@code seconds} from now, on its line {@code lo} to {@code hi} at {@code speed}. */
        float in(float seconds, float speed, float lo, float hi) {
            float at = now + way * speed * seconds;
            while (at > hi || at < lo) at = at > hi ? 2 * hi - at : 2 * lo - at;
            return at;
        }
    }

    /** What a hero who watches a magpie sees: how long each shadow has lain on the floor, and whether it lies in his way. */
    private static final class Cones {
        private static final int REACT = 10;
        private final List<Magpie> magpies = new ArrayList<>();
        private int shown;
        Cones(Level level) { for (var o : level.objects) if (o instanceof Magpie m) magpies.add(m); }
        /** Called once a frame. */
        void look() { boolean on = false; for (Magpie m : magpies) on |= m.shadowOn(); shown = on ? shown + 1 : 0; }
        /** A shadow he has had time to see lies ahead of him, or on him: he stands. */
        boolean ahead(Level l) {
            if (shown < REACT) return false;
            Rectangle me = l.player.hitboxBounds();
            for (Magpie m : magpies) if (m.shadowOn() && m.spotX() > me.x - 12 && m.spotX() < right(me) + 160) return true;
            return false;
        }
        boolean shadow() { return shown > 0; }
        /** Seconds until any of them can throw again. */
        float calm() { float c = 9; for (Magpie m : magpies) c = Math.min(c, m.reloadLeft()); return c; }
    }
    private float everyStart(String room, Function<Level, Hero> hero, boolean longer, float slowest) {
        setLonger(longer);
        Level level = h.room("forest-3", room);
        level.rangedStock.restore(0);
        int best = Integer.MAX_VALUE, worst = 0, worstStart = 0, failed = 0;
        String first = "";
        for (int d = 0; d < STARTS; d++) {
            int frames = run(level, d, hero);
            if (frames < 0) { if (failed++ < 8) first += "\n  start " + d + ": " + ended; continue; }
            best = Math.min(best, frames);
            if (frames > worst) { worst = frames; worstStart = d; }
        }
        setLonger(false);
        System.out.printf(Locale.ROOT, "NEW %s: fastest %.2f s, slowest %.2f s (start %d), %d of %d starts fail (longer=%s)%s%n", room, best * STEP, worst * STEP, worstStart, failed, STARTS, longer, first);
        if (slowest < 0) return best * STEP;
        assertEquals(0, failed, room + ": a start the scripted hero does not pass, longer=" + longer + first);
        assertEquals(slowest, worst * STEP, PIN_MARGIN, room + ": the slowest start, longer=" + longer);
        assertTrue(worst * STEP <= LIMIT_SECONDS, room + ": the slowest start keeps to 20 s, longer=" + longer);
        return best * STEP;
    }


    // -- the jumps a route asks for (D271) --

    private static final Set<String> FLOOR_TRAPS = Set.of("ThornRoot", "ThornTuft", "LegHold", "LanceRoot", "Puffball", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus");
    private static final Set<String> ALL_THREATS = new java.util.HashSet<>();
    static { ALL_THREATS.addAll(FLOOR_TRAPS); ALL_THREATS.addAll(Set.of("Magpie", "Snail", "Wolf", "Spider", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Hedgehog", "RedMob", "YellowMob", "FallingStone", "HangingHive", "Bramble", "RollingTrunk")); }
    private static final Set<String> THREATS = Set.of("Magpie", "Snail", "Wolf", "Spider", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Hedgehog", "RedMob", "YellowMob", "FallingStone", "HangingHive", "Bramble", "RollingTrunk");

    /** The required jumps and the longest chain of the mastered route of {@code room}, from the first frame (D271): {jumps, chain}. */
    private int[] jumpsAndChain(String room, Function<Level, Hero> hero) {
        TiledMapData map = TiledMapData.load("tiles/forest-3.tmx", h.assets());
        Level level = h.room("forest-3", room);
        level.rangedStock.restore(0);
        Rectangle bounds = level.currentRoomBounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions")) if (!"Wall".equals(c.type) && c.x + c.width > bounds.x && c.x < bounds.x + bounds.width) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        List<Rectangle> traps = RouteJumps.boxes(map.layer("SpawnPoints"), FLOOR_TRAPS, bounds.x, bounds.x + bounds.width);
        List<Rectangle> threats = RouteJumps.boxes(map.layer("SpawnPoints"), THREATS, bounds.x, bounds.x + bounds.width);
        watching = new RouteJumps();
        int frames = run(level, 0, hero);
        RouteJumps counted = watching;
        watching = null;
        for (RouteJumps.Jump j : counted.jumps()) System.out.printf(Locale.ROOT, "JUMP %s from %.0f,%.0f to %.0f,%.0f rel %.0f required %s%n", room, j.fromX(), j.fromY(), j.toX(), j.toY(), j.fromX() - bounds.x, RouteJumps.isRequired(j, solids, traps));
        assertTrue(frames > 0, room + ": the mastered route passes: " + ended);
        return new int[]{counted.required(solids, traps), JumpChains.longest(counted.jumps(), solids, traps, threats)};
    }

    /** How many of {@link #SAMPLE} starts, every fourth of {@link #STARTS}, a hero who answers wrongly still passes. */
    private int goodOfSample(String room, Function<Level, Hero> hero) {
        Level level = h.room("forest-3", room);
        int good = 0;
        for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) good++;
        System.out.println("NEW " + room + " wrong answer passes " + good + " of " + SAMPLE + ", last " + ended);
        return good;
    }

    // -- forest-glade and forest-ridge --

    /** Seconds from setting off at once to the exit. */
    private float mastered(String room, Function<Level, Hero> hero, boolean longer) {
        setLonger(longer);
        Level level = h.room("forest-3", room);
        level.rangedStock.restore(0);
        int frames = run(level, 0, hero);
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes: " + ended);
        return frames * STEP;
    }

    // -- forest-copse --

    /** The copse hero: {@link ForestCopseRoute}; {@code shards} he stops short of the stone's shards. */
    private Hero copseHero(Level start, boolean shards) {
        ForestCopseRoute route = new ForestCopseRoute(start, true, shards);
        return (l, me) -> route.drive(l, h.held, h.pressed);
    }

    /** The pit, the second thorn root and the step under the decoy's ledge follow one another with no flat floor between them, beside the spider. */
    @Test void theCopseAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-copse", l -> copseHero(l, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Test void theCopseMasteredRouteTakesItsBeatTime() {
        assertAll(() -> assertEquals(17.25f, mastered("forest-copse", l -> copseHero(l, true), false), 0.02f), () -> assertEquals(17.25f, mastered("forest-copse", l -> copseHero(l, true), true), 0.02f));
    }

    @Test void copseIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.17f, everyStart("forest-copse", l -> copseHero(l, true), false, 19.42f), PIN_MARGIN), () -> assertEquals(16.08f, everyStart("forest-copse", l -> copseHero(l, true), true, 19.65f), PIN_MARGIN));
    }

    @Test void theCopseKillsAHeroWhoRunsIntoTheShards() { assertEquals(0, goodOfSample("forest-copse", l -> copseHero(l, false))); }

    // -- forest-fork --

    private Hero forkHero(Level start) { return forkHero(start, true, true, true); }

    private Hero forkHero(Level start, boolean bird, boolean calm, boolean teeth) {
        ForestForkRoute route = new ForestForkRoute(start);
        route.watchesBird = bird; route.waitsForCalm = calm; route.jumpsTheTeeth = teeth;
        return (l, me) -> route.drive(l, h.held, h.pressed);
    }

    /** The first root, the leg-hold, the second root and the shelf in front of the gate snail are four jumps in a row, beside the low bat; the two pits make six. */
    @Test void theForkAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-fork", this::forkHero);
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Test void theForkMasteredRouteTakesItsBeatTime() {
        assertAll(() -> assertEquals(16.50f, mastered("forest-fork", this::forkHero, false), 0.02f), () -> assertEquals(17.08f, mastered("forest-fork", this::forkHero, true), 0.02f));
    }

    @Test void forkIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(16.10f, everyStart("forest-fork", this::forkHero, false, 18.98f), PIN_MARGIN),
            () -> assertEquals(16.67f, everyStart("forest-fork", this::forkHero, true, 19.18f), PIN_MARGIN));
    }

    @Test void theForkKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, false, false, true)), "an eye for neither"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, false, true, true)) < SAMPLE / 4, "no eye for the magpie"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, true, false, true)) < SAMPLE * 3 / 4, "no wait for the lance root: it burns a third of the time"),
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, true, true, false)), "no jump over the leg-hold"));
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-copse", "forest-fork"}) {
            Level level = h.room("forest-3", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }
}
