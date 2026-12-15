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
 * The two rolling-trunk rooms of forest-3 that #975 reworked for the jump rule (D271) and the shape rule (D272): {@code forest-chimes}
 * (shape ledges) and {@code forest-brow} (descent). A scripted hero who looks before he acts passes each with no charge whenever he sets
 * off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of those starts must pass, in the room's own time,
 * with both settings of the longer-warnings assist. The wrong answers die, from every fourth of those starts ({@link #SAMPLE}); running back
 * from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3TrunkBRoomsTest {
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


    private Step spend(Magpie bird) {
        return (l, me) -> { if (bird.state() == Magpie.State.WINDUP) return true; walk(false); return false; };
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


    // -- forest-chimes --

    private static final float CHIMES = 17808, SWARM_TOP = 236, SWARM_LOW = 268;

    /** The chimes hero: he sends the first trunk while the hive's clock is between {@code from} and {@code to}, the second as the swarm rises ({@code rises}) or sinks; {@code hide1}, {@code hide2} he hides from each. */
    private Hero chimesHero(Level start, float from, float to, boolean hide1, boolean rises, boolean hide2) {
        Sword sword = new Sword();
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        HangingHive hive = find(start, HangingHive.class);
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch watch = new Watch();
        Step none = (l, me) -> true;
        Predicate<Level> dry = l -> hive.cycleTime() > .3f && hive.cycleTime() < hive.period() - hive.curtainSeconds() - .2f;
        float past = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS) + 1.65f; // from the line to the trunk's passing over the hollow
        Predicate<Level> low = l -> watch.now > 244 && watch.in(.35f, 25, SWARM_TOP, SWARM_LOW) > 248;
        Predicate<Level> sends = l -> fled == 1 ? watch.in(.5f, 25, SWARM_TOP, SWARM_LOW) > 254 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) > 254 : rises ? watch.in(.7f, 25, SWARM_TOP, SWARM_LOW) < 260 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) < 260 : watch.way > 0 && watch.now > 254 && watch.now < 266;
        Predicate<Level> up = l -> !rises || watch.now < 252 && watch.in(.3f, 25, SWARM_TOP, SWARM_LOW) < 252;
        Hero route = script(walkTo(CHIMES + 100), hop(CHIMES + 106, CHIMES + 200, dry), walkTo(CHIMES + 200), waitFor(l -> hive.cycleTime() > from && hive.cycleTime() < to), send(a), cover(0, a, hide1, hide(CHIMES + 128, 0)), hide1 ? rolledPast(a, CHIMES + 128) : none, hide1 ? out(CHIMES + 188) : none,
            climb(CHIMES + 272, CHIMES + 336, CHIMES + 415, l -> false), drop(CHIMES + 400), hop(CHIMES + 432, CHIMES + 536, low), walkTo(CHIMES + 536), waitFor(sends), send(b), cover(1, b, hide2, hide(CHIMES + 464, 0)),
            hide2 ? rolledPast(b, CHIMES + 464) : none, hide2 ? out(CHIMES + 548, up) : none, hop(CHIMES + 564, CHIMES + 1000), hop(CHIMES + 654, CHIMES + 1000), hop(CHIMES + 744, CHIMES + 1000), walkTo(CHIMES + 1200));
        return (l, me) -> { watch.see(cloud.getY()); route.act(l, me); if (right(me) > CHIMES + 736) sword.answer(l, me); };
    }


    // -- forest-brow --

    private static final float BROW = 20656;

    /** The brow hero: {@code spend} he spends the cone before he sends the first trunk, {@code stomp} he stomps the hedgehog before he sends the second; {@code first}, {@code second} he hides from each trunk; {@code over1}, {@code over2} px he runs on past each line before he turns. */
    private Hero browHero(Level start, boolean spend, boolean stomp, boolean first, boolean second, float over1, float over2) {
        List<RollingTrunk> trunks = all(start, RollingTrunk.class);
        RollingTrunk a = trunks.get(0), b = trunks.get(1);
        Magpie bird = find(start, Magpie.class);
        Hedgehog ball = find(start, Hedgehog.class);
        Cones cones = new Cones(start);
        Step none = (l, me) -> true;
        boolean longer = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS) > TrapWarnings.DEFAULT_WARNING_SECONDS; // the cone then lands behind a hero who keeps climbing (D220)
        Predicate<Level> halt = l -> (cones.ahead(l) || bird.burstActive()) && bird.spotX() - right(l.player.hitboxBounds()) < 36;
        Step landed = (l, me) -> { if (me.x > BROW + 220) { walk(false); return false; } return !cones.shadow() && !bird.burstActive(); };   // at the hollow's lip he lets the cone come down
        Step stompIt = stomp ? (l, me) -> { if (ball.isDefeated()) return true; if (me.x < BROW + 594) walk(true); return false; } : none;
        Hero route = script(walkTo(BROW + 144), hop(BROW + 152, BROW + 1000), spend ? climb(BROW + 304, BROW + 331, BROW + 332, l -> false) : none, waitFor(l -> !spend || bird.state() == Magpie.State.AIM), spend ? spend(bird) : none,
            (l, me) -> { if (a.phase() != RollingTrunk.Phase.REST) return true; if (right(me) > BROW + 284 && l.player.isOnGround()) jump(); walk(true); return false; }, over1 > 0 ? climb(BROW + 304, a.triggerX() + 7 + over1, a.triggerX() + 8 + over1, l -> false) : none, first && spend ? landed : none, cover(0, a, first, hide(BROW + 176, 0)), first ? rolledPast(a, BROW + 176) : none, first ? out(BROW + 250) : none,
            walkTo(BROW + 284, halt), waitFor(l -> !cones.ahead(l)), climb(BROW + 296, BROW + 384, BROW + 543, l -> !longer && cones.ahead(l)), walkTo(BROW + 500, l -> !longer && halt.test(l)), stomp ? none : drop(BROW + 528), stomp ? none : walkTo(BROW + 580, halt), waitFor(l -> stomp || ball.state() == Hedgehog.State.UNROLL && !cones.shadow()), stompIt, stomp ? none : hop(BROW + 584, BROW + 642), walkTo(BROW + 652, halt), (l, me) -> { if (b.phase() != RollingTrunk.Phase.REST) return true; if (!halt.test(l)) walk(true); return false; }, over2 > 0 ? walkTo(b.triggerX() + 7 + over2) : none,
            cover(1, b, second, hide(BROW + 608, 0)), second ? rolledPast(b, BROW + 608) : none, second ? out(BROW + 690) : none, hop(BROW + 702, BROW + 1000, l -> !halt.test(l)), hop(BROW + 812, BROW + 860, l -> !halt.test(l)), walkTo(BROW + 1100, halt));
        return (l, me) -> { cones.look(); route.act(l, me); };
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


    // -- tests: forest-chimes --

    @Test void theChimesAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void chimesIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(13.40f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false, 18.52f), PIN_MARGIN),
            () -> assertEquals(14.18f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true, 18.52f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void chimesPassesFromStartZero() {
        assertAll(() -> assertEquals(17.97f, startZero("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(17.97f, startZero("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theChimesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, 1.8f, 2.6f, true, true, true)), "the first trunk sent just before the rain"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, false, true)), "the second trunk sent as the swarm sinks, no look on the way out"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, false)), "no hiding from the second trunk"));
    }

    // -- tests: both rooms --

    @Sweep
    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-chimes", 0, l -> chimesHero(l, .1f, 1.25f, true, true, true), 49, 70, 96, 160),
            () -> theRunBackFails("forest-chimes", 1, l -> chimesHero(l, .1f, 1.25f, true, true, true), 401, 416, 432, 500, 530),
            () -> theRunBackFails("forest-brow", 0, l -> browHero(l, true, true, true, true, 0, 0), 49, 75, 97, 165),
            () -> theRunBackFails("forest-brow", 1, l -> browHero(l, true, true, true, true, 0, 0), 481, 500, 528, 600));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-chimes", 48), () -> neverClimbed("forest-chimes", 400), () -> neverClimbed("forest-brow", 48), () -> neverClimbed("forest-brow", 480));
    }

    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-chimes", "forest-brow"}) {
            Level level = h.room("forest-3", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }

    // -- tests: forest-brow --

    @Test void theBrowAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-brow", l -> browHero(l, true, true, true, true, 0, 0));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void browIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(17.22f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false, 17.22f), PIN_MARGIN),
            () -> assertEquals(15.73f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true, 15.73f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void browPassesFromStartZero() {
        assertAll(() -> assertEquals(17.22f, startZero("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false), PIN_MARGIN),
            () -> assertEquals(15.73f, startZero("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBrowKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int px = 0; px <= 40; px += 8) { float over = px; assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, false, true, true, true, over, 0)), "the cone not spent, the turn " + over + " px past the line"); } },
            () -> { for (int px = 0; px <= 40; px += 8) { float over = px; assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, false, true, true, 0, over)), "the hedgehog not stomped, the turn " + over + " px past the line"); } },
            () -> assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, true, false, true, 0, 0)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, true, true, false, 0, 0)), "no hiding from the second trunk"));
    }

    /** The seconds of the mastered route from start 0 (no wait at the entrance) in {@code longer}'s setting; it must pass. */
    private float startZero(String room, Function<Level, Hero> hero, boolean longer) {
        setLonger(longer);
        Level level = h.room("forest-3", room);
        level.rangedStock.restore(0);
        int frames = run(level, 0, hero);
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes from start 0, longer=" + longer + ": " + ended);
        System.out.printf(Locale.ROOT, "START0 Forest3TrunkBRoomsTest %s %s %.2f%n", room, longer, frames * STEP);
        return frames * STEP;
    }
}
