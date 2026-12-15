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
import com.jlogicsoftware.kimeria.testsupport.Sweep;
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
 * The two rolling-trunk rooms of #975 that this class reworks, forest-tumble and forest-ruts (D271 jumps, D272 shapes). Same machinery as Forest3NewRoomsTest:  A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die, from every fourth of those starts ({@link #SAMPLE}); running back from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3TrunkARoomsTest {
    private static final float STEP = HeadlessLevelHarness.STEP, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    private static final int STARTS = 1200, STRIDE = 4, SAMPLE = STARTS / STRIDE, RUN_FRAMES = 60 * 40;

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


    private static <T> List<T> all(Level level, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) out.add(type.cast(o));
        return out;
    }

    // -- the rolling trunk --

    /** Jumps where he stands and holds right until the right edge reaches {@code landRight}; done on landing. */
    private Step out(float landRight) { return out(landRight, l -> true); }

    private Step out(float landRight, Predicate<Level> ready) {
        int[] t = {0};
        return (l, me) -> {
            if (t[0] == 0) { if (!l.player.isOnGround() || !ready.test(l)) return false; jump(); walk(true); t[0] = 1; return false; }
            if (++t[0] > 4 && l.player.isOnGround()) return true;
            if (right(me) < landRight) walk(true);
            return false;
        };
    }

    /** Goes left into the hollow whose middle is {@code mid}, jumping at {@code hopAt} (the body's left edge) unless it is 0; done when he stands in it. */
    private Step hide(float mid, float hopAt) {
        boolean[] hopped = {false};
        return (l, me) -> {
            if (feet(me) > 340 && l.player.isOnGround() && Math.abs(me.x + me.width / 2 - mid) < 12) return true;
            if (hopAt > 0 && !hopped[0] && me.x <= hopAt && l.player.isOnGround()) { jump(); hopped[0] = true; }
            if (me.x + me.width / 2 > mid + 2) walk(false);
            return false;
        };
    }

    /** Waits until the trunk has rolled past a hero whose middle is at {@code x}. */
    private Step rolledPast(RollingTrunk trunk, float x) { return waitFor(l -> trunk.phase() == RollingTrunk.Phase.BROKEN || trunk.centreX() < x - RollingTrunk.RADIUS - 2); }

    /** Walks right until the trunk stirs. */
    private Step send(RollingTrunk trunk) { return (l, me) -> { if (trunk.phase() != RollingTrunk.Phase.REST) return true; walk(true); return false; }; }

    /** Runs at the steps that begin at {@code foot} and jumps from one to the next until he stands on the top, past {@code top}. */
    private Step climb(float foot, float top) { return climb(foot, top, Float.MAX_VALUE, l -> false); }

    /** As {@link #climb(float, float)}; he lets go in the air past {@code letGo}, and waits on a step while {@code halt} says so. */
    private Step climb(float foot, float top, float letGo, Predicate<Level> halt) {
        return (l, me) -> {
            if (right(me) >= top && l.player.isOnGround()) return true;
            if (l.player.isOnGround() ? halt.test(l) : right(me) >= letGo) return false;
            if (right(me) >= foot - 20 && l.player.isOnGround()) jump();
            walk(true);
            return false;
        };
    }

    /** Walks off the cliff at {@code edge} and lets go, so that he lands at its foot. */
    private Step drop(float edge) { return (l, me) -> { if (me.x >= edge) return l.player.isOnGround(); walk(true); return false; }; }

    /** The trunk a hero does not hide from, 0 or 1 (-1: none): he runs back past its hollow instead, and stands with his left edge at {@link #perch}. */
    private int fled = -1;
    private float perch;

    /** His cover from the room's trunk {@code number}: {@code hide}, or the run back past the hollow when {@link #fled} says so. */
    private Step cover(int number, RollingTrunk trunk, boolean hides, Step hide) { return number == fled ? runBack(trunk) : hides ? hide : (l, me) -> true; }

    /** Runs left to {@link #perch}, jumping every hollow and every thorn root on the way, and stands there. */
    private Step runBack(RollingTrunk trunk) {
        return (l, me) -> {
            if (me.x <= perch) return false;
            for (float[] hollow : trunk.course().hollows) if (me.x <= hollow[1] + 28 && me.x > hollow[0] - 4 && l.player.isOnGround()) jump();
            for (ThornTrap root : all(l, ThornTrap.class)) if (me.x > root.getX() && me.x < root.getX() + 60 && l.player.isOnGround()) jump();
            walk(false);
            return false;
        };
    }

    // -- forest-tumble --

    private static final float TUMBLE = 13568, FLIT_TOP = 220, FLIT_LOW = 290;

    /** The tumble hero: {@code first}, {@code second} he hides from each trunk; {@code bat} he looks at the bat before he goes under it. */
    private Hero tumbleHero(Level start, boolean first, boolean second, boolean bat) {
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> in = l -> !bat || flyer.isDefeated() || watch.in(.05f, 50, FLIT_TOP, FLIT_LOW) < 256 && watch.in(.3f, 50, FLIT_TOP, FLIT_LOW) < 258;
        Predicate<Level> up = l -> !bat || flyer.isDefeated() || watch.in(0, 50, FLIT_TOP, FLIT_LOW) < 262 && watch.in(.2f, 50, FLIT_TOP, FLIT_LOW) < 258;
        Predicate<Level> send = l -> !bat || flyer.isDefeated() || watch.in(.8f, 50, FLIT_TOP, FLIT_LOW) < 250 && watch.in(1.2f, 50, FLIT_TOP, FLIT_LOW) < 250;
        Step none = (l, me) -> true;
        Hero route = script(walkTo(TUMBLE + 146), hop(TUMBLE + 152, TUMBLE + 214), send(a), cover(0, a, first, hide(TUMBLE + 176, 0)), first ? rolledPast(a, TUMBLE + 176) : none, first ? out(TUMBLE + 268) : none,
            hop(TUMBLE + 270, TUMBLE + 336), hop(TUMBLE + 336, TUMBLE + 440), hop(TUMBLE + 525, TUMBLE + 952), walkTo(TUMBLE + 648), waitFor(in), (l, me) -> { walk(true); return me.x > TUMBLE + 658; },
            waitFor(l -> feet(l.player.hitboxBounds()) > 340 && l.player.isOnGround()), out(TUMBLE + 712, up), walkTo(TUMBLE + 752), waitFor(send), send(b), cover(1, b, second, hide(TUMBLE + 672, 0)),
            second ? rolledPast(b, TUMBLE + 672) : none, second ? out(TUMBLE + 752, up) : none, hop(TUMBLE + 850, TUMBLE + 1152), walkTo(TUMBLE + 1152));
        // the steps: hop up whatever the walk meets
        float[] last = {Float.NaN};
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    // -- forest-ruts --

    private static final float RUTS = 14592;

    /** The ruts hero: {@code far} he runs on past the near hollow, {@code watch} he sends the second trunk as the root sinks. */
    private Hero rutsHero(Level start, boolean far, boolean hideTwice, boolean watch) { return rutsHero(start, far, hideTwice, watch, 2.9f, 3.15f); }

    private Hero rutsHero(Level start, boolean far, boolean hideTwice, boolean watch, float sendFrom, float sendTo) {
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        LanceRoot root = find(start, LanceRoot.class);
        Predicate<Level> cross = l -> root.cycleTime() < 2.4f;
        Predicate<Level> sinks = l -> !watch || root.cycleTime() > sendFrom && root.cycleTime() < sendTo;
        Step none = (l, me) -> true;
        return script(walkTo(RUTS + 132), hop(RUTS + 138, RUTS + 200), hop(RUTS + 234, RUTS + 300), send(a), cover(0, a, true, hide(RUTS + (far ? 160 : 256), far ? RUTS + 276 : 0)), rolledPast(a, RUTS + 160), out(RUTS + 236),
            far ? hop(RUTS + 258, RUTS + 380) : none, far ? hop(RUTS + 372, RUTS + 470) : climb(RUTS + 352, RUTS + 440), walkTo(RUTS + 584), hop(RUTS + 586, RUTS + 660, cross), walkTo(RUTS + 680), waitFor(sinks), send(b),
            cover(1, b, hideTwice, hide(RUTS + 608, 0)), hideTwice ? rolledPast(b, RUTS + 608) : none, hideTwice ? out(RUTS + 674) : none, hop(RUTS + 786, RUTS + 1000), walkTo(RUTS + 1200));
    }


    // -- the assertions --

    /** A hero who runs back past the hollow and stands on any place he can reach behind it is alive when the trunk breaks, from none of the starts. */
    private void theRunBackFails(String room, int number, Function<Level, Hero> hero, float... perches) {
        Level level = h.room("forest-3", room);
        float roomX = level.currentRoomBounds().x;
        fled = number;
        for (float at : perches) {
            perch = roomX + at;
            int alive = 0;
            byTrunk = 0;
            String first = "";
            for (int d = 0; d < STARTS; d++) if (!rolledOver(level, d, hero, number)) { if (alive++ < 3) first += "\n  start " + d + ": " + ended; }
            System.out.println("NEW " + room + " trunk " + number + " run back to " + at + ": alive " + alive + ", by the trunk " + byTrunk + ", last " + ended + first);
            assertEquals(0, alive, room + ": the run back from trunk " + number + " to x " + at + first);
        }
        fled = -1;
    }

    /** How many of the last runs of {@link #theRunBackFails} the trunk itself ended. */
    private int byTrunk;

    /** True when the trunk of this number kills the hero; false when he outlives it, or dies before it rolls. */
    private boolean rolledOver(Level level, int delay, Function<Level, Hero> hero, int number) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) level.update(STEP);
        Hero script = hero.apply(level);
        RollingTrunk trunk = all(level, RollingTrunk.class).get(number);
        for (int f = 1; f <= RUN_FRAMES; f++) {
            h.held.clear(); h.pressed.clear();
            script.act(level, level.player.hitboxBounds());
            level.update(STEP);
            Rectangle me = level.player.hitboxBounds();
            boolean hit = trunk.phase() == RollingTrunk.Phase.ROLLING && trunk.lethalTo(me);
            if (hit && dead(level)) byTrunk++;
            ended = String.format(Locale.ROOT, "%s right %.0f feet %.0f frame %d trunk %s", dead(level) ? "dead" : "alive", right(me) - level.currentRoomBounds().x, feet(me), f, trunk.phase());
            if (dead(level)) return trunk.phase() == RollingTrunk.Phase.ROLLING;
            if (trunk.phase() == RollingTrunk.Phase.BROKEN) return false;
        }
        return false;
    }

    /** The bank or bump behind a hollow is a wall from below: a hero who jumps at it from its foot for 10 s never stands on it. */
    private void neverClimbed(String room, float wall) {
        Level level = h.room("forest-3", room);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        Rectangle me = level.player.hitboxBounds();
        float edge = level.currentRoomBounds().x + wall;
        level.player.position.x += edge + 1 - me.x;
        level.player.position.y += 304 - feet(me);
        for (int f = 0; f < 600; f++) {
            h.held.clear(); h.pressed.clear();
            walk(false);
            if (f % 2 == 0) jump();
            level.update(STEP);
            me = level.player.hitboxBounds();
            assertFalse(dead(level), room + ": at the foot of " + wall);
            assertTrue(me.x >= edge - 1, room + ": he gets on to the bank at " + wall + " in frame " + f);
        }
    }

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-tumble", 0, l -> tumbleHero(l, true, true, true), 81, 110, 144, 200),
            () -> theRunBackFails("forest-tumble", 1, l -> tumbleHero(l, true, true, true), 465, 480, 600, 640),
            () -> theRunBackFails("forest-ruts", 0, l -> rutsHero(l, true, true, true), 65, 100, 128, 200),
            () -> theRunBackFails("forest-ruts", 1, l -> rutsHero(l, true, true, true), 505, 530, 576, 640));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-tumble", 80), () -> neverClimbed("forest-tumble", 464), () -> neverClimbed("forest-ruts", 64), () -> neverClimbed("forest-ruts", 504));
    }

    /** Every start of {@code room} passes in {@code longer}'s setting, the slowest in {@code slowest} s, waits inside the room included; returns the quickest one's seconds. */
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

    // @@TESTS@@

    // -- forest-tumble --

    @Sweep
    @Test void tumbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.82f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), false, 18.60f), PIN_MARGIN),
            () -> assertEquals(16.23f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), true, 19.02f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void tumblePassesFromStartZero() {
        assertAll(() -> assertEquals(18.55f, startZero("forest-tumble", l -> tumbleHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.55f, startZero("forest-tumble", l -> tumbleHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theTumbleKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, true, true, false)), "no look at the bat"));
    }

    @Test void theTumbleAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-tumble", l -> tumbleHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    // -- forest-ruts --

    @Sweep
    @Test void rutsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.33f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), false, 17.60f), PIN_MARGIN),
            () -> assertEquals(15.17f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), true, 18.43f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void rutsPassesFromStartZero() {
        assertAll(() -> assertEquals(14.78f, startZero("forest-ruts", l -> rutsHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.20f, startZero("forest-ruts", l -> rutsHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theRutsKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, false, true, true)), "the near hollow"),
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, true, true, true, 1.2f, 1.8f)), "the trunk sent as the root rises"),
            () -> assertTrue(goodOfSample("forest-ruts", l -> rutsHero(l, true, true, false)) < SAMPLE / 2, "no look at the root"));
    }

    @Test void theRutsAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-ruts", l -> rutsHero(l, true, true, true));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-tumble", "forest-ruts"}) {
            Level level = h.room("forest-3", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }

    /** The seconds of the mastered route from start 0 (no wait at the entrance) in {@code longer}'s setting; it must pass. */
    private float startZero(String room, Function<Level, Hero> hero, boolean longer) {
        setLonger(longer);
        Level level = h.room("forest-3", room);
        level.rangedStock.restore(0);
        int frames = run(level, 0, hero);
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes from start 0, longer=" + longer + ": " + ended);
        System.out.printf(Locale.ROOT, "START0 Forest3TrunkARoomsTest %s %s %.2f%n", room, longer, frames * STEP);
        return frames * STEP;
    }
}
