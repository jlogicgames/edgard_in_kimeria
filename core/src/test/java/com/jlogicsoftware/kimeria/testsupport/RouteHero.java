package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The scripted hero of the route tests (#977): one base class for the classes that run a hero who looks before he acts through the
 * rooms of a level, from every start delay ({@link #everyStart}) or from a sample of them ({@link #goodOfSample}). A subclass names
 * its level, builds its heroes out of {@link Step}s ({@link #script}, {@link #walkTo}, {@link #hop}, {@link #waitFor}) and a
 * {@link Sword}, and pins its numbers; the hero's machinery is here and nowhere else. World Y grows downward: {@link #feet} is the
 * lower edge.
 *
 * <p>Covered: the seven copies of the route tests of forest-3 (five classes), forest-2 (the new rooms) and forest-4 ({@code
 * Forest4RoomsTest}), whose differences are the named hooks: {@link #watching} and {@link #settlesAfterExit} (the jump counter of
 * D271; {@code watching} must be cleared for each run, {@link #jumpsAndChain} does), {@link #deathNote} (what a failure message adds) and {@link #firstStart} (a check on the first start). Not covered, because the rule differs and is not a copy: the {@code everyStart} of
 * {@code Forest1PitRoomsTest} and {@code Forest2KnotRoomsTest} (720 starts, 30 s runs, the slowest start counted by the wait for the
 * next good one, the knot of the room).
 */
public abstract class RouteHero {
    public static final float STEP = HeadlessLevelHarness.STEP, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    public static final int STARTS = 1200, STRIDE = 4, SAMPLE = STARTS / STRIDE, RUN_FRAMES = 60 * 40;

    protected final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final String levelName;

    /** @param levelName the map the rooms are taken from, such as {@code "forest-3"}. */
    protected RouteHero(String levelName) { this.levelName = levelName; }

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

    /** Called by {@link #everyStart} after the run of start 0, for a check on that start ({@code frames} is -1 for a failure). */
    protected void firstStart(String room, Level level, int frames) { }

    protected final void setLonger(boolean longer) {
        try {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(h.game().trapWarnings(), longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    protected static boolean dead(Level level) { return level.player.isGotHit() || level.touchesDeadline(level.player.hitboxBounds()); }
    protected static float right(Rectangle body) { return body.x + body.width; }
    protected static float feet(Rectangle body) { return body.y + body.height; }
    protected final void walk(boolean right) { h.held.add(right ? Input.Keys.D : Input.Keys.A); }
    protected final void jump() { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }

    /** Frames from setting off to the exit after {@code delay} frames at the entrance, or -1 for a death or a stuck hero. */
    protected final int run(Level level, int delay, Function<Level, Hero> hero) {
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
            if (dead(level)) { ended += deathNote(level); return -1; }
            if (level.atRoomExit() || level.player.getState() == Player.State.DISAPPEARING) { // the last room ends the level on its Checkpoint
                if (settlesAfterExit) for (int settle = 0; settle < 120 && !level.player.isOnGround(); settle++) { h.held.clear(); h.pressed.clear(); level.update(STEP); if (watching != null) watching.observe(level.player); }
                return f;
            }
        }
        return -1;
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

    protected static <T> T find(Level level, Class<T> type) {
        for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
        return null;
    }

    /** One fresh press of the sword at a live monster just ahead of the grounded hero; it leaves the beetle (stomped) and the mosquito swarm (never dies) alone. */
    protected final class Sword {
        private boolean swinging;

        public Sword() { }

        public void answer(Level level, Rectangle me) {
            boolean ahead = false;
            for (var o : level.objects) if (o instanceof Enemy<?> e && !(o instanceof Beetle || o instanceof MosquitoSwarm) && !e.isDefeated()) {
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

    private static final Set<String> FLOOR_TRAPS = Set.of("ThornRoot", "ThornTuft", "LegHold", "LanceRoot", "Puffball", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus");
    private static final Set<String> THREATS = Set.of("Magpie", "Snail", "Wolf", "Spider", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Hedgehog", "RedMob", "YellowMob", "FallingStone", "HangingHive", "Bramble", "RollingTrunk");

    /** The required jumps and the longest chain of the mastered route of {@code room}, from the first frame (D271): {jumps, chain}. Reads the level's own map. */
    protected final int[] jumpsAndChain(String room, Function<Level, Hero> hero) {
        Level level = h.room(levelName, room);
        TiledMapData map = level.map();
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
    protected final int goodOfSample(String room, Function<Level, Hero> hero) {
        Level level = h.room(levelName, room);
        int good = 0;
        for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) good++;
        System.out.println("NEW " + room + " wrong answer passes " + good + " of " + SAMPLE + ", last " + ended);
        return good;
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
