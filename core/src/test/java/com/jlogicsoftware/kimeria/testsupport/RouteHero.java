package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The scripted hero of the route tests (#977): one base class for the classes that run a hero who looks before he acts through the
 * rooms of a level, from every start delay ({@link #everyStart}) or from a sample of them ({@link #goodOfSample}). A subclass names
 * its level, builds its heroes out of {@link Step}s ({@link #script}, {@link #walkTo}, {@link #hop}, {@link #waitFor}) and a
 * {@link Sword}, and pins its numbers; the hero's machinery is here and nowhere else. World Y grows downward: {@link #feet} is the
 * lower edge.
 *
 * <p>The levels' differences are named: {@link JumpRules} (how D271's jumps are counted), {@link #settlesAfterExit},
 * {@link #deathNote} (what a failure message adds) and {@link #firstStart} (a check on the first start). What only one level's
 * rooms use stands in that level's base class ({@code Forest3RouteHero}, {@code Forest4RouteHero}).
 *
 * <p>Some rooms of forest-1 and forest-2 ({@code Forest1MobTest}, {@code ForestEntryTest}) have a second rule, {@link #everyStartWaiting}: {@link #WAIT_STARTS} starts,
 * runs of {@link #WAIT_RUN_FRAMES}, the slowest start counted with the wait for the next good one, and the knot of the room.
 *
 * <p>The steps and helpers that more than one class had stand here, so a class that is split into one class per room takes them from
 * here and copies none.
 */
public abstract class RouteHero {
    public static final float STEP = HeadlessLevelHarness.STEP, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    public static final int STARTS = 1200, STRIDE = 4, SAMPLE = STARTS / STRIDE, RUN_FRAMES = 60 * 40;
    /** The starts and the length of a run of {@link #everyStartWaiting}: longer than one cycle of every escalator, bat, root and patrol of its rooms. */
    public static final int WAIT_STARTS = 720, WAIT_RUN_FRAMES = 60 * 30;
    /** A hero who looks stops this many px short of a falling stone's shards. */
    public static final float SHARDS_STOP = 4;

    protected final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final String levelName;
    /** How this level's route tests read D271. */
    private int wantJumps = -1, wantChain = -1;
    /** The required jumps and the longest chain of the first start of the last {@link #everyStart} that asked for them. */
    protected int[] lastFacts = {0, 0};

    private final int runFrames;
    /** The body's left edge past which a room's knot lies behind the hero, and the frame the last {@link #run} passed it (0: never). */
    private float knotX = Float.NaN;
    private int knotFrame;

    /** @param levelName the map the rooms are taken from, such as {@code "forest-3"}. */
    protected RouteHero(String levelName) { this(levelName, RUN_FRAMES); }

    /** @param runFrames the frames after which {@link #run} gives a hero up. */
    protected RouteHero(String levelName, int runFrames) { this.levelName = levelName; this.runFrames = runFrames; }

    @BeforeEach protected void setUp() { h.setUp(); }
    @AfterEach protected void tearDown() { h.restoreGlobals(); }

    /** What the hero presses in a frame: the keys go into {@code h.held} and {@code h.pressed}. */
    public interface Hero { void act(Level level, Rectangle body); }

    /** One step of a script: run in order, true when it has finished and issues no key. */
    public interface Step { boolean act(Level level, Rectangle me); }

    /** Where the last run of {@link #run} ended, for a failure's message: the hero's right edge in the room and his feet in the map, the frame. */
    protected String ended = "";
    /** The jump counter of D271 while a route is run for it, else null; {@link #run} feeds it every frame. */
    protected RouteJumps watching;
    /** True: after the exit {@link #run} lets the hero fall to the floor (at most 120 frames) and feeds {@link #watching} those frames too. */
    protected boolean settlesAfterExit;

    /** What a failure message adds when the hero dies in {@link #run}: the state of the monsters, for a route that is being tuned. */
    protected String deathNote(Level level) { return ""; }

    /** Called by {@link #everyStart} after the run of start 0 ({@code frames} is -1 for a failure): it checks the jumps asked for. */
    protected void firstStart(String room, Level level, int frames) {
        if (wantJumps >= 0) {
            lastFacts = JumpRules.of(levelName).count(level, watching);
            assertJumps(room, lastFacts, wantJumps, wantChain);
            watching = null;
            wantJumps = wantChain = -1;
        }
    }

    protected final void setLonger(boolean longer) {
        try {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    protected static boolean dead(Level level) { return level.player.isGotHit() || level.ground.touchesDeadline(level.player.hitboxBounds()); }
    protected static float right(Rectangle body) { return body.x + body.width; }
    protected static float feet(Rectangle body) { return body.y + body.height; }
    protected final void walk(boolean right) { h.held.add(right ? Input.Keys.D : Input.Keys.A); }
    protected final void jump() { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }

    /** Set by the difficulty measure (#1013, {@code RoomDifficulty}): it takes the hero of the first {@link #run} and throws, so a room is measured with the very route its test pins; else null. */
    public static java.util.function.Consumer<Function<Level, Hero>> tap;

    /** Frames from setting off to the exit after {@code delay} frames at the entrance, or -1 for a death or a stuck hero. */
    protected final int run(Level level, int delay, Function<Level, Hero> hero) {
        if (tap != null) tap.accept(hero);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        knotFrame = 0;
        for (int f = 0; f < delay; f++) { level.update(STEP); if (dead(level)) { ended = "at the entrance"; return -1; } }
        Hero script = hero.apply(level);
        for (int f = 1; f <= runFrames; f++) {
            frame(level, script);
            if (watching != null) watching.observe(level.player);
            Rectangle me = level.player.hitboxBounds();
            ended = String.format(Locale.ROOT, "%s right %.0f feet %.0f frame %d", dead(level) ? "dead" : "alive", right(me) - level.ground.bounds().x, feet(me), f);
            if (dead(level)) { ended += deathNote(level); return -1; }
            if (knotFrame == 0 && me.x >= knotX) knotFrame = f;
            if (level.atRoomExit() || level.player.getState() == Player.State.DISAPPEARING) { // the last room ends the level on its Checkpoint
                if (settlesAfterExit) for (int settle = 0; settle < 120 && !level.player.isOnGround(); settle++) { h.held.clear(); h.pressed.clear(); level.update(STEP); if (watching != null) watching.observe(level.player); }
                return f;
            }
        }
        return -1;
    }

    /** One frame of {@code script}: its keys, then the level's update. */
    protected final void frame(Level level, Hero script) {
        h.held.clear(); h.pressed.clear();
        script.act(level, level.player.hitboxBounds());
        level.update(STEP);
    }

    /** Puts the hero at rest, facing right, his body's left edge at {@code left} and his feet on {@code surface}. */
    protected final void place(Level level, float left, float surface) {
        level.player.position.set(left - HeroBody.LEFT, surface - HeroBody.FEET);
        level.player.velocity().setZero();
        level.player.facingRight = true;
        h.held.clear(); h.pressed.clear();
    }

    // -- a tiny script language: steps are run in order, a step returns true when it has finished and issues no key --

    protected final Hero script(Step... steps) {
        int[] at = {0};
        return (level, me) -> { while (at[0] < steps.length && steps[at[0]].act(level, me)) at[0]++; };
    }

    protected final Step walkTo(float rightEdge) { return walkTo(rightEdge, l -> false); }

    /** Walks right until {@code rightEdge}, standing still while {@code halt} says so. */
    protected final Step walkTo(float rightEdge, Predicate<Level> halt) {
        return (l, me) -> { if (right(me) >= rightEdge) return true; if (!halt.test(l)) walk(true); return false; };
    }

    protected static Step waitFor(Predicate<Level> ready) { return (l, me) -> ready.test(l); }

    protected final Step hop(float takeOff, float landRight) { return hop(takeOff, landRight, l -> true); }

    /** Walks to {@code takeOff} (right edge), waits there while {@code ready} says no, jumps, holds right in the air until the right edge reaches {@code landRight}, then lets go; done on landing. */
    protected final Step hop(float takeOff, float landRight, Predicate<Level> ready) {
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

    protected final Step out(float landRight) { return out(landRight, l -> true); }

    /** Jumps where he stands, once {@code ready} says so, and holds right until the right edge reaches {@code landRight}; done on landing. */
    protected final Step out(float landRight, Predicate<Level> ready) {
        int[] t = {0};
        return (l, me) -> {
            if (t[0] == 0) { if (!l.player.isOnGround() || !ready.test(l)) return false; jump(); walk(true); t[0] = 1; return false; }
            if (++t[0] > 4 && l.player.isOnGround()) return true;
            if (right(me) < landRight) walk(true);
            return false;
        };
    }

    protected final Step climb(float foot, float top) { return climb(foot, top, Float.MAX_VALUE, l -> false); }

    /** Walks right and jumps from {@code foot} - 20 on until he stands past {@code top}; on the ground he stands while {@code halt} says so, in the air he lets go at {@code letGo}. */
    protected final Step climb(float foot, float top, float letGo, Predicate<Level> halt) {
        return (l, me) -> {
            if (right(me) >= top && l.player.isOnGround()) return true;
            if (l.player.isOnGround() ? halt.test(l) : right(me) >= letGo) return false;
            if (right(me) >= foot - 20 && l.player.isOnGround()) jump();
            walk(true);
            return false;
        };
    }

    /** Walks right off a ledge; done when he stands again with his left edge past {@code edge}. */
    protected final Step drop(float edge) { return (l, me) -> { if (me.x >= edge) return l.player.isOnGround(); walk(true); return false; }; }

    /** Goes left into the hollow whose middle is {@code mid}, jumping at {@code hopAt} (the body's left edge) unless it is 0; done when he stands in it. */
    protected final Step hide(float mid, float hopAt) {
        boolean[] hopped = {false};
        return (l, me) -> {
            if (feet(me) > 340 && l.player.isOnGround() && Math.abs(me.x + me.width / 2 - mid) < 12) return true;
            if (hopAt > 0 && !hopped[0] && me.x <= hopAt && l.player.isOnGround()) { jump(); hopped[0] = true; }
            if (me.x + me.width / 2 > mid + 2) walk(false);
            return false;
        };
    }

    /** Walks right until the resting trunk is set going. */
    protected final Step send(RollingTrunk trunk) { return (l, me) -> { if (trunk.phase() != RollingTrunk.Phase.REST) return true; walk(true); return false; }; }

    /** Waits until the trunk has rolled past a hero whose middle is at {@code x}. */
    protected static Step rolledPast(RollingTrunk trunk, float x) { return waitFor(l -> trunk.phase() == RollingTrunk.Phase.BROKEN || trunk.centreX() < x - RollingTrunk.RADIUS - 2); }

    /** Backs off to the left until the magpie starts its wind-up. */
    protected final Step spend(Magpie bird) {
        return (l, me) -> { if (bird.state() == Magpie.State.WINDUP) return true; walk(false); return false; };
    }

    /** A falling stone that has not struck, its shards beginning in [{@code from}, {@code to}), lies {@link #SHARDS_STOP} px or less ahead of the hero. */
    protected static boolean shards(Level level, float from, float to) {
        Rectangle me = level.player.hitboxBounds();
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof FallingStone s && s.ahead() && !s.isSpent()) {
            float left = s.shardBounds().x, gap = left - right(me);
            if (left >= from && left < to && gap >= 0 && gap <= SHARDS_STOP) return true;
        }
        return false;
    }

    protected static <T> List<T> all(Level level, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) out.add(type.cast(o));
        return out;
    }

    protected static <T> T find(Level level, Class<T> type) {
        for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
        return null;
    }

    /** One fresh press of the sword at a live monster just ahead of the grounded hero; it leaves the beetle (stomped) and the mosquito swarm (never dies) alone, unless it answers every monster. */
    protected final class Sword {
        private final boolean everyMonster;
        private boolean swinging;

        public Sword() { this(false); }

        public Sword(boolean everyMonster) { this.everyMonster = everyMonster; }

        public void answer(Level level, Rectangle me) {
            boolean ahead = false;
            for (var o : level.objects) if (o instanceof Enemy<?> e && (everyMonster || !(o instanceof Beetle || o instanceof MosquitoSwarm)) && !e.isDefeated()) {
                Rectangle b = e.hitboxBounds();
                if (level.player.isOnGround() && b.x >= me.x && b.x - right(me) < 18 && b.y < feet(me) && b.y + b.height > me.y) ahead = true;
            }
            if (ahead && !swinging) h.pressed.add(Input.Keys.K);
            swinging = ahead;
        }
    }

    // -- the assertions --

    /**
     * Every start of {@code room} passes in {@code longer}'s setting, the slowest in {@code slowest} s, waits inside the room included;
     * returns the quickest one's seconds.
     */
    protected final float everyStart(String room, Function<Level, Hero> hero, boolean longer, float slowest) {
        setLonger(longer);
        Level level = h.room(levelName, room);
        level.rangedStock.restore(0);
        int best = Integer.MAX_VALUE, worst = 0, worstStart = 0, failed = 0;
        String first = "";
        for (int d = 0; d < STARTS; d++) {
            int frames = run(level, d, hero);
            if (d == 0) firstStart(room, level, frames);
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

    /** The required jumps and the longest chain of the mastered route of {@code room}, from the first frame (D271): {jumps, chain}. */
    protected final int[] jumpsAndChain(String room, Function<Level, Hero> hero) {
        Level level = h.room(levelName, room);
        level.rangedStock.restore(0);
        RouteJumps counted = watching = new RouteJumps();
        int frames = run(level, 0, hero);
        watching = null;
        assertTrue(frames > 0, room + ": the mastered route passes: " + ended);
        return JumpRules.of(levelName).count(level, counted);
    }

    /** As {@link #everyStart}, and the first start's jumps (D271): {@code jumps} required ones, the longest chain {@code chain}; -1 leaves them unchecked. */
    protected final float everyStart(String room, Function<Level, Hero> hero, boolean longer, float slowest, int jumps, int chain) {
        watching = new RouteJumps(); wantJumps = jumps; wantChain = chain;
        return everyStart(room, hero, longer, slowest);
    }

    /** The seconds of the mastered route from start 0 in {@code longer}'s setting, with its jumps and chain (D271); -1 leaves them unchecked. */
    protected final float startZero(String room, Function<Level, Hero> hero, boolean longer, int jumps, int chain) {
        setLonger(longer);
        Level level = h.room(levelName, room);
        level.rangedStock.restore(0);
        RouteJumps counted = watching = new RouteJumps();
        int frames = run(level, 0, hero);
        watching = null;
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes from start 0, longer=" + longer + ": " + ended);
        if (jumps >= 0) assertJumps(room, JumpRules.of(levelName).count(level, counted), jumps, chain);
        System.out.printf(Locale.ROOT, "START0 %s %s %s %.2f%n", getClass().getSimpleName(), room, longer, frames * STEP);
        return frames * STEP;
    }

    private static void assertJumps(String room, int[] counted, int jumps, int chain) {
        assertEquals(jumps, counted[0], room + ": jumps");
        assertEquals(chain, counted[1], room + ": chain");
    }

    /** The entrance of each of {@code rooms} is safe: a hero who stands at its start for 25 s is never hurt. */
    protected final void entrancesAreSafe(String... rooms) {
        for (String room : rooms) {
            Level level = h.room(levelName, room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }

    /** How many of {@link #SAMPLE} starts, every fourth of {@link #STARTS}, a hero who answers wrongly still passes. */
    protected final int goodOfSample(String room, Function<Level, Hero> hero) {
        Level level = h.room(levelName, room);
        int good = 0;
        for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) good++;
        System.out.println("NEW " + room + " wrong answer passes " + good + " of " + SAMPLE + ", last " + ended);
        return good;
    }

    protected final void everyStartWaiting(String room, Function<Level, Hero> hero, float slowest, float slowestLonger, int minimumGoodStarts) {
        everyStartWaiting(room, hero, slowest, slowestLonger, minimumGoodStarts, Float.NaN, 0);
    }

    /**
     * Runs {@link #WAIT_STARTS} starts of {@code room}, normally and with the assist. At least {@code minimumGoodStarts} pass at once; a
     * start on which the script is caught waits for the next good one, and the slowest time, that wait counted, is pinned. With a
     * {@code knot} (the body's left edge past it), the way from the knot to the exit takes at most {@code finish} seconds.
     */
    protected final void everyStartWaiting(String room, Function<Level, Hero> hero, float slowest, float slowestLonger, int minimumGoodStarts, float knot, float finish) {
        knotX = knot;
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = h.room(levelName, room);
            level.rangedStock.restore(0);
            int[] frames = new int[WAIT_STARTS];
            int good = 0, next = -1, worst = 0, worstStart = 0, after = 0;
            for (int d = 0; d < WAIT_STARTS; d++) {
                frames[d] = run(level, d, hero);
                if (frames[d] > 0) { good++; after = Math.max(after, frames[d] - knotFrame); }
            }
            for (int d = WAIT_STARTS - 1; d >= 0; d--) {
                if (frames[d] > 0) next = d;
                if (next >= 0 && next - d + frames[next] > worst) { worst = next - d + frames[next]; worstStart = d; }
            }
            System.out.printf(Locale.ROOT, "WAIT %s: first %.2f s, slowest %.2f s (start %d), %d of %d starts at once, knot to exit %s (longer=%s)%n",
                room, frames[0] * STEP, worst * STEP, worstStart, good, WAIT_STARTS, Float.isNaN(knot) ? "-" : String.format(Locale.ROOT, "%.2f s", after * STEP), longer);
            assertTrue(good >= minimumGoodStarts, room + ": " + good + " of " + WAIT_STARTS + " starts pass at once, longer=" + longer);
            assertEquals(longer ? slowestLonger : slowest, worst * STEP, PIN_MARGIN, room + ": the slowest start, longer=" + longer);
            assertTrue(worst * STEP <= LIMIT_SECONDS, room + ": the slowest start keeps to 20 s");
            if (!Float.isNaN(knot)) assertTrue(after * STEP <= finish, room + ": the knot is " + after * STEP + " s before the exit, longer=" + longer);
        }
        knotX = Float.NaN;
        setLonger(false);
    }

    /** The seconds of the mastered route from start 0 (no wait at the entrance) in {@code longer}'s setting; it must pass. */
    protected final float startZero(String room, Function<Level, Hero> hero, boolean longer) {
        setLonger(longer);
        Level level = h.room(levelName, room);
        level.rangedStock.restore(0);
        int frames = run(level, 0, hero);
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes from start 0, longer=" + longer + ": " + ended);
        System.out.printf(Locale.ROOT, "START0 %s %s %s %.2f%n", getClass().getSimpleName(), room, longer, frames * STEP);
        return frames * STEP;
    }
}
