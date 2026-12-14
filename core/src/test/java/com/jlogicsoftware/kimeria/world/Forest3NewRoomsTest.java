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
 * The rooms #954 added to forest-3 (D220 knots). A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die, from every fourth of those starts ({@link #SAMPLE}); running back from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3NewRoomsTest {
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

    // -- steps shared with the rolling-trunk rooms (their own tests are in Forest3TrunkARoomsTest and Forest3TrunkBRoomsTest) --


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

    // -- forest-nest --

    private static final float NEST = 0;
    /** The hero who jumps the pit from {@code takeOff} at a run, with no eye for the magpie. */
    private Hero nestLeap(float takeOff) { return script(hop(NEST + takeOff, NEST + 1000), walkTo(NEST + 486)); }

    /** The nest hero: {@code stops} he stands while a shadow lies ahead, {@code gob} he hops the gob, {@code root} he waits for the thorn root. */
    private Hero nestHero(Level start, boolean first, boolean second, boolean gob) { return nestHero(start, first, second, gob, 634, 735); }

    private Hero nestHero(Level start, boolean first, boolean second, boolean gob, float takeOff, float land) {
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        ThornTrap root = find(start, ThornTrap.class);
        Cones cones = new Cones(start);
        Predicate<Level> halt = l -> { boolean early = l.player.hitboxBounds().x < NEST + 640; return (early ? first : second) && cones.ahead(l); };
        Predicate<Level> ready = l -> !halt.test(l);
        Step toSnail = (l, me) -> {
            if (right(me) >= NEST + 922) return true;
            if (gob && ScriptedAnswers.gobClose(l, snail)) jump();
            if (!halt.test(l)) walk(true);
            return false;
        };
        Hero route = script(walkTo(NEST + 344, halt), hop(NEST + 344, NEST + 430, l -> !halt.test(l)), walkTo(NEST + 486, halt),
            waitFor(l -> !first || root.phase() == ThornTrap.Phase.ARMED && !cones.ahead(l)), hop(NEST + 486, NEST + 570), walkTo(NEST + takeOff - 4, halt), hop(NEST + takeOff, NEST + land), toSnail,
            hop(NEST + 922, NEST + 944, ready), hop(NEST + 952, NEST + 976, ready), hop(NEST + 984, NEST + 1008, ready), walkTo(NEST + 1120, halt));
        return (l, me) -> { cones.look(); route.act(l, me); sword.answer(l, me); };
    }

    @Test void theNestAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-nest", l -> nestHero(l, true, true, true));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    // -- forest-perch --

    private static final float PERCH = 21632, BAT_TOP = 240, BAT_LOW = 288;

    /** The second root, then the three shelves up to the exit: each jump lands within 32 px of the next take-off (D271). */
    private Step perchShelves() {
        Step[] steps = {hop(PERCH + 900, PERCH + 972), hop(PERCH + 1020, PERCH + 1064), hop(PERCH + 1076, PERCH + 1112), hop(PERCH + 1124, PERCH + 1162), walkTo(PERCH + 1190)};
        int[] at = {0};
        return (l, me) -> { while (at[0] < steps.length && steps[at[0]].act(l, me)) at[0]++; return at[0] >= steps.length; };
    }

    /** The perch hero: {@code spendA} he spends the cone at the edge, {@code spendB} on the islet, {@code bat} he waits for the bat. */
    private Hero perchHero(Level start, boolean spendA, boolean spendB, boolean bat) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> high = l -> !bat || watch.in(.15f, 50, BAT_TOP, BAT_LOW) < 250 && watch.in(.45f, 50, BAT_TOP, BAT_LOW) < 250;
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 340, PERCH + (spendA ? 414 : 500)),
            walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM && high.test(l)), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 580, PERCH + (spendB ? 644 : 740)), walkTo(PERCH + 764, l -> spendB && cones.ahead(l)), hop(PERCH + 764, PERCH + 836, l -> !spendB || !cones.ahead(l)), walkTo(PERCH + 890, l -> spendB && cones.ahead(l)), perchShelves());
        return (l, me) -> { cones.look(); watch.see(flyer.getY()); route.act(l, me); };
    }

    /** The hero who runs on to the log and stands there when the shadow shows. */
    private Hero perchStandsOnTheLog(Level start) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), walkTo(PERCH + 328), waitFor(l -> bird.reloadLeft() > 0 && !cones.ahead(l)), hop(PERCH + 340, PERCH + 414), walkTo(PERCH + 1000));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    /**
     * The perch with both logs gone, as they are on a collection return (D26): each pit is one full jump, taken in the bird's reload, the bat cut down first. {@code spend} false leaves the cone out.
     */
    private Hero perchWithoutLogs(Level start, float takeOff, boolean spendA, boolean spendB) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        int[] rest = {0};
        Step cut = (l, me) -> {
            if (!spendB || flyer == null || flyer.isDefeated()) return true;
            if (rest[0]-- <= 0 && watch.in(.2f, 50, BAT_TOP, BAT_LOW) > 262) { h.pressed.add(Input.Keys.K); rest[0] = 50; }
            return false;
        };
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 304 + takeOff, PERCH + 440),
            walkTo(PERCH + 514), cut, walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 544 + takeOff, PERCH + 680), walkTo(PERCH + 764, l -> spendB && cones.ahead(l)), hop(PERCH + 764, PERCH + 836, l -> !spendB || !cones.ahead(l)), walkTo(PERCH + 890, l -> spendB && cones.ahead(l)), perchShelves());
        return (l, me) -> { l.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); cones.look(); if (flyer != null) watch.see(flyer.getY()); route.act(l, me); };
    }

    /** Steps back until the magpie has committed to a spot behind him. */
    private Step spend(Magpie bird) {
        return (l, me) -> { if (bird.state() == Magpie.State.WINDUP) return true; walk(false); return false; };
    }

    // -- the hedgehog --

    /** Walks to {@code stand} (right edge), waits there until the hedgehog has just unrolled and {@code ready} says yes, goes up to it and strikes it; done when it lies. */
    private Step strike(Hedgehog h2, float stand, Predicate<Level> ready) {
        boolean[] go = {false, false};
        return (l, me) -> {
            if (h2.isDefeated()) return true;
            float gap = h2.hitboxBounds().x - right(me);
            if (right(me) < stand) { walk(true); return false; }
            if (!go[0]) { go[0] = (h2.state() == Hedgehog.State.UNROLL || h2.state() == Hedgehog.State.SNIFF) && ready.test(l); return false; }
            if (gap > 14) { walk(true); return false; }
            if (!go[1]) { h.pressed.add(Input.Keys.K); go[1] = true; }
            return false;
        };
    }

    private static <T> List<T> all(Level level, Class<T> type) {
        List<T> out = new ArrayList<>();
        for (var o : level.objects) if (type.isInstance(o)) out.add(type.cast(o));
        return out;
    }

    @Test void theThicketAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-thicket", l -> thicketHero(l, true, true, true, true));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    // -- forest-burr --

    private static final float BURR = 4480, CALM_LEFT = .7f;

    private Hero burrHero(Level start, boolean spores, boolean soft, boolean shardsStop, float leap) {
        Sword sword = new Sword();
        List<Hedgehog> pigs = all(start, Hedgehog.class);
        Puffball puff = find(start, Puffball.class);
        Predicate<Level> calm = l -> !spores || puff.cycleTime() < CALM_LEFT;
        Hero route = script(walkTo(BURR + 50), hop(BURR + 52, BURR + 112), hop(BURR + 118, BURR + 162), walkTo(BURR + 188), hop(BURR + 190, BURR + 226), walkTo(BURR + 232), hop(BURR + 234, BURR + 298), strike(pigs.get(0), BURR + 340, l -> true),
            soft ? strike(pigs.get(1), spores ? BURR + 526 : BURR + 542, calm) : walkTo(BURR + 600),
            walkTo(BURR + (leap > 0 ? leap : 751), l -> shardsStop && shards(l, BURR, BURR + 1040)), waitFor(l -> !shardsStop || find(l, FallingStone.class).isSpent()), shardsStop ? hop(BURR + 759, BURR + 1040) : leap > 0 ? hop(BURR + leap, BURR + 1040) : walkTo(BURR + 890), walkTo(BURR + 1240));
        return (l, me) -> { route.act(l, me); mob(sword, l, me); };
    }

    /** The sword for the mob only. */
    private void mob(Sword sword, Level l, Rectangle me) { if (right(me) > BURR + 830 && right(me) < BURR + 1192) sword.answer(l, me); }

    @Test void theBurrAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-burr", l -> burrHero(l, true, true, true, 0));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    // -- forest-quill --

    private static final float QUILL = 22912;

    private Hero quillHero(Level start, boolean wait1, boolean draw, boolean wait2, float off1, float off2) {
        List<Hedgehog> pigs = all(start, Hedgehog.class);
        Beetle beetle = find(start, Beetle.class);
        boolean[] back = {false};
        Step drawIt = (l, me) -> {
            if (!draw || beetle.isRemoved()) return true;
            if (beetle.isCommitted()) back[0] = true;
            if (back[0]) { if (right(me) > QUILL + 560) { walk(false); if (feet(me) > 273) jump(); } }
            else if (right(me) < QUILL + 592 || feet(me) < 303 && right(me) < QUILL + 607) walk(true);
            else if (feet(me) > 303) walk(true);
            return false;
        };
        Hero route = script(hop(QUILL + 180, QUILL + 252), wait1 ? strike(pigs.get(0), QUILL + 300, l -> true) : hop(QUILL + off1, QUILL + off1 + 130), walkTo(QUILL + 436), hop(QUILL + 438, QUILL + 480), drawIt,
            draw ? walkTo(QUILL + 600) : hop(QUILL + 600, QUILL + 675), wait2 ? strike(pigs.get(1), QUILL + 696, l -> true) : hop(QUILL + off2, QUILL + off2 + 130), walkTo(QUILL + 786), climb(QUILL + 800, QUILL + 1000), walkTo(QUILL + 1040));
        return route;
    }

    @Test void theQuillAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-quill", l -> quillHero(l, true, true, true, 0, 0));
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    // -- forest-cones --

    private static final float CONES = 24064;

    /** The hero who runs, and stands wherever he is when a shadow shows. */
    private Hero conesStops(Level start, boolean vine) {
        Cones cones = new Cones(start);
        Predicate<Level> ok = l -> !cones.ahead(l);
        Hero route = script(walkTo(CONES + 285, cones::ahead), vine ? hop(CONES + 285, CONES + 1000) : (l, me) -> true, walkTo(CONES + 781, cones::ahead), hop(CONES + 786, CONES + 860), walkTo(CONES + 876, cones::ahead), hop(CONES + 880, CONES + 952, ok), walkTo(CONES + 1000, l -> !ok.test(l)), hop(CONES + 1006, CONES + 1078, ok), hop(CONES + 1060, CONES + 1130, ok), hop(CONES + 1146, CONES + 1196, ok), walkTo(CONES + 1262, l -> !ok.test(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    /** The hero who spends the first cone and trips the vine, and from there runs and stands wherever he is when a shadow shows. */
    private Hero conesStopsInTheTrench(Level start) {
        List<Magpie> birds = all(start, Magpie.class);
        DeadfallTrap trap = find(start, DeadfallTrap.class);
        Cones cones = new Cones(start);
        Predicate<Level> ok = l -> !cones.ahead(l);
        Hero route = script(walkTo(CONES + 170), waitFor(l -> birds.get(0).state() == Magpie.State.AIM), spend(birds.get(0)), walkTo(CONES + 342, cones::ahead),
            waitFor(l -> trap.phase() == DeadfallTrap.Phase.CAUGHT || trap.phase() == DeadfallTrap.Phase.TIED), walkTo(CONES + 781, cones::ahead), hop(CONES + 786, CONES + 860), walkTo(CONES + 876, cones::ahead), hop(CONES + 880, CONES + 952, ok), walkTo(CONES + 1000, l -> !ok.test(l)), hop(CONES + 1006, CONES + 1078, ok), hop(CONES + 1060, CONES + 1130, ok), hop(CONES + 1146, CONES + 1196, ok), walkTo(CONES + 1262, l -> !ok.test(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    /** Steps into the column under the lip, back out of it while the spider drops, and strikes it as it hangs on its thread. */
    private Step meetTheThread(Spider spider, float column, Cones cones) {
        int[] t = {0};
        return (l, me) -> {
            if (spider.isDefeated()) return !l.player.isSwinging();
            if (spider.state() == Spider.State.HANG) {
                if (column - right(me) > 18) { walk(true); t[0] = 0; return false; }
                if (t[0]++ == 0) h.pressed.add(Input.Keys.K);
                else if (t[0] < 3) walk(true);
            } else if (spider.state() == Spider.State.SET) { if (right(me) > column - 26) walk(false); }
            else if (spider.state() != Spider.State.REEL && spider.state() != Spider.State.DROP && spider.state() != Spider.State.DANGLE && right(me) < column + 2 && !cones.ahead(l)) walk(true);
            return false;
        };
    }

    /** The cones hero: {@code spendA}, {@code spendB} he spends each magpie's cone, {@code log} he stops past the vine. */
    private Hero conesHero(Level start, boolean spendA, boolean log, boolean spendB) { return conesHero(start, spendA, log, spendB, false); }

    /** {@code sword}: he meets the spider on its thread with the sword, else he runs past it in the magpie's reload. */
    private Hero conesHero(Level start, boolean spendA, boolean log, boolean spendB, boolean sword) {
        List<Magpie> birds = all(start, Magpie.class);
        DeadfallTrap trap = find(start, DeadfallTrap.class);
        Cones cones = new Cones(start);
        Predicate<Level> ok = l -> !spendB || !cones.ahead(l);
        Step none = (l, me) -> true;
        Hero route = script(walkTo(CONES + 170), waitFor(l -> birds.get(0).state() == Magpie.State.AIM), spendA ? spend(birds.get(0)) : none, walkTo(CONES + 342, l -> spendA && cones.ahead(l)),
            waitFor(l -> !log || trap.phase() == DeadfallTrap.Phase.CAUGHT || trap.phase() == DeadfallTrap.Phase.TIED), walkTo(CONES + 640, l -> spendA && right(l.player.hitboxBounds()) < CONES + 540 && cones.ahead(l)),
            waitFor(l -> !spendB || birds.get(1).state() == Magpie.State.AIM), spendB ? spend(birds.get(1)) : none, sword ? meetTheThread(find(start, Spider.class), CONES + 678, cones) : none, walkTo(CONES + 780, l -> spendB && cones.ahead(l)), hop(CONES + 786, CONES + 860), walkTo(CONES + 876, l -> spendB && cones.ahead(l)), hop(CONES + 880, CONES + 952, ok), walkTo(CONES + 1000, l -> !ok.test(l)), hop(CONES + 1006, CONES + 1078, ok), hop(CONES + 1060, CONES + 1130, ok), hop(CONES + 1146, CONES + 1196, ok), walkTo(CONES + 1262, l -> !ok.test(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }

    @Test void theConesAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-cones", l -> conesHero(l, true, true, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    // -- forest-teeth --

    private static final float TEETH = 25408, LOW_LEFT = 264, LOW_RIGHT = 304, HIGH_TOP = 196, HIGH_LOW = 256;

    /** Waits where he stands for the bat that comes from the right, and cuts it down. */
    private Step cutBat(Bat bat) {
        int[] rest = {0};
        return (l, me) -> {
            if (bat.isDefeated()) return true;
            if (rest[0]-- <= 0 && bat.hitboxBounds().x - right(me) < 30) { h.pressed.add(Input.Keys.K); rest[0] = 36; }
            return false;
        };
    }

    /** The teeth hero: {@code cut} he cuts the low bat, {@code jaws} he waits for the first jaws to shut, {@code early} for the second across the pit, {@code stands} on them until the stone has landed, {@code look} at the second bat. */
    private Hero teethHero(Level start, boolean cut, boolean jaws, boolean early, boolean stands, boolean look) {
        Sword sword = new Sword();
        List<LegHold> teeth = all(start, LegHold.class);
        List<Bat> bats = all(start, Bat.class);
        FallingStone stone = find(start, FallingStone.class);
        Watch low = new Watch(), high = new Watch();
        Step none = (l, me) -> true;
        Predicate<Level> far = l -> !cut || low.in(.65f, 50, TEETH + LOW_LEFT, TEETH + LOW_RIGHT) > TEETH + 278 && low.in(.95f, 50, TEETH + LOW_LEFT, TEETH + LOW_RIGHT) > TEETH + 276;
        Predicate<Level> under = l -> !look || bats.get(1).isDefeated() || high.in(.24f, 50, HIGH_TOP, HIGH_LOW) > 245 && high.in(.43f, 50, HIGH_TOP, HIGH_LOW) > 236;
        Hero route = script(hop(TEETH + 206, TEETH + 264, far), cut ? cutBat(bats.get(0)) : none, walkTo(TEETH + 286), waitFor(l -> !jaws || teeth.get(0).phase() == LegHold.Phase.SHUT),
            hop(TEETH + 388, TEETH + 1000), hop(TEETH + 532, early ? TEETH + 592 : TEETH + 1000), waitFor(l -> !early || teeth.get(1).phase() == LegHold.Phase.SHUT), walkTo(TEETH + 752, l -> stands && !stone.isSpent() && right(l.player.hitboxBounds()) > TEETH + 640 ),
            hop(TEETH + 756, TEETH + 838), hop(TEETH + 852, TEETH + 1000, under), walkTo(TEETH + 1054), hop(TEETH + 1062, TEETH + 1128), hop(TEETH + 1142, TEETH + 1200), hop(TEETH + 1214, TEETH + 1272), walkTo(TEETH + 1342));
        return (l, me) -> { low.see(bats.get(0).getX()); high.see(bats.get(1).getY()); route.act(l, me); if (right(me) > TEETH + 918) sword.answer(l, me); };
    }

    @Test void theTeethAskForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-teeth", l -> teethHero(l, true, true, true, true, true));
        assertEquals(8, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    // -- forest-wolfrun --

    private static final float WOLFRUN = 18672;

    /** The wolf met standing, with the sword (as {@link ForestCopseRoute} does): true while it holds his keys. */
    private boolean fightsWolf(Wolf wolf, Level l, Rectangle me) {
        if (wolf.isDefeated()) return false;
        Rectangle body = wolf.hitboxBounds();
        float gap = body.x - right(me);
        Wolf.State s = wolf.state();
        boolean close = body.x >= me.x && gap < 16;
        boolean engaged = s == Wolf.State.WINDUP || s == Wolf.State.LUNGE || s == Wolf.State.BITE || s == Wolf.State.FLINCH || s == Wolf.State.HOP || s == Wolf.State.RECOVER || s == Wolf.State.HOLD;
        if (!engaged) { if (l.player.isOnGround() && close) h.pressed.add(Input.Keys.K); return s != Wolf.State.TROT && s != Wolf.State.SNIFF && s != Wolf.State.BAY; }
        if (!l.player.isOnGround()) return true;
        if (l.player.isSwinging()) return true;
        if (s == Wolf.State.WINDUP && wolf.warningRemaining() <= .35f || s == Wolf.State.RECOVER && gap <= 16) h.pressed.add(Input.Keys.K);
        else if (s == Wolf.State.RECOVER) walk(true);
        return true;
    }

    /** The wolfrun hero: {@code stands} he fights the wolf where he stands, else he runs; {@code shards} he stops short of the stone, {@code lip} for the cone over the pit. */
    private Hero wolfrunHero(Level start, boolean stands, boolean shards) {
        Wolf wolf = find(start, Wolf.class);
        FallingStone stone = find(start, FallingStone.class);
        Cones cones = new Cones(start);
        Predicate<Level> halt = l -> cones.ahead(l), free = l -> !cones.ahead(l);
        Hero route = script(walkTo(WOLFRUN + 656, l -> stands && halt.test(l) && right(l.player.hitboxBounds()) < WOLFRUN + (shards ? 2000 : 540) || shards && shards(l, WOLFRUN, WOLFRUN + 2000)), waitFor(l -> !shards || stone.isSpent()),
            hop(WOLFRUN + 692, WOLFRUN + 774, free), walkTo(WOLFRUN + 770, halt), hop(WOLFRUN + 772, WOLFRUN + 868, free), walkTo(WOLFRUN + 886, halt), hop(WOLFRUN + 888, WOLFRUN + 912, free), hop(WOLFRUN + 920, WOLFRUN + 944, free), hop(WOLFRUN + 952, WOLFRUN + 1000, free), walkTo(WOLFRUN + 1020, halt));
        return (l, me) -> { cones.look(); if (stands && fightsWolf(wolf, l, me)) return; route.act(l, me); };
    }

    /** The wolfrun hero on the healer's return: the two logs fell before and stay fallen (D26). */
    private Hero wolfrunWithoutLogs(Level start) {
        Hero route = wolfrunHero(start, true, true);
        return (l, me) -> { l.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); route.act(l, me); };
    }

    @Test void theWolfrunAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-wolfrun", l -> wolfrunHero(l, true, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(5, jumpsAndChain[1], "chain");
    }

    // -- forest-thicket --

    private static final float THICKET = 19712, LIFT_LOW = 244, LIFT_HIGH = 192, LIFT_OFF = 232;

    /** The moving platform of the thicket, as a hero who watches it knows it: where it will be. */
    private static final class Lift {
        private final Escalator plank;
        private final Watch watch = new Watch();
        Lift(Level level) { plank = level.escalators.get(0); }
        void look() { watch.see(plank.getY()); }
        float in(float seconds) { return watch.in(seconds, plank.moveSpeed(), LIFT_HIGH, LIFT_LOW); }
        boolean known() { return watch.way != 0; }
    }

    /** True when the arm lies at rest for the next {@code seconds}, {@code from} seconds from now. */
    private static boolean rests(Bramble arm, float from, float seconds) {
        float t = (arm.cycleTime() + from) % arm.period();
        return t + seconds < arm.period() - Bramble.RETRACT_SECONDS - arm.hold() - Bramble.GROW_SECONDS;
    }

    /** The thicket hero: {@code plans} he wakes the hedgehog at the moment that leaves the arm at rest while it is soft; {@code pig}, {@code arm} which of the two he waits for at the trench; {@code second} he leaves the lift in the second arm's rest. */
    private Hero thicketHero(Level start, boolean plans, boolean pig, boolean arm, boolean second) {
        Sword sword = new Sword();
        List<Bramble> arms = all(start, Bramble.class);
        Bramble a = arms.get(0), b = arms.get(1);
        Hedgehog ball = find(start, Hedgehog.class);
        Lift lift = new Lift(start);
        float warn = h.game().trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS);
        float wake = .1f + Hedgehog.NOTICE_TOTAL + warn + Hedgehog.ROLLED_SECONDS;   // from the step into its hearing to its unrolling
        Predicate<Level> due = l -> { float t = (a.cycleTime() + wake) % a.period(); return !plans || t < .3f || t > a.period() - .6f; };
        Predicate<Level> in = l -> (!pig || ball.state() == Hedgehog.State.UNROLL || ball.state() == Hedgehog.State.SNIFF) && (!arm || rests(a, .1f, .95f));
        Step strike = (l, me) -> {
            if (ball.isDefeated()) return !l.player.isSwinging();
            if (ball.hitboxBounds().x - right(me) > 14) walk(true); else if (!l.player.isSwinging()) h.pressed.add(Input.Keys.K);
            return false;
        };
        Predicate<Level> off = l -> second ? lift.in(0) <= LIFT_OFF && rests(b, 0, .35f) : lift.in(0) <= LIFT_HIGH + 2;
        Predicate<Level> board = l -> {
            if (!lift.known() || lift.in(.68f) < 234) return false;
            if (!second) return true;
            for (float t = .7f; t < 4; t += STEP) {
                if (lift.in(t) <= LIFT_OFF && rests(b, t, .35f)) return true;
                if (lift.in(t) < 222 && !rests(b, t, 0)) return false;
            }
            return false;
        };
        Hero route = script(walkTo(THICKET + 96), waitFor(pig ? due : l -> !arm || rests(a, .5f, .95f)), pig ? walkTo(THICKET + 154) : (l, me) -> true, pig ? waitFor(in) : (l, me) -> true, strike, walkTo(THICKET + 400), hop(THICKET + 406, THICKET + 470),
            hop(THICKET + 550, THICKET + 606, board), walkTo(THICKET + 606), out(THICKET + 690, off), hop(THICKET + 696, THICKET + 764), walkTo(THICKET + 808), hop(THICKET + 812, THICKET + 880), walkTo(THICKET + 876), hop(THICKET + 878, THICKET + 932), walkTo(THICKET + 1100));
        return (l, me) -> { lift.look(); route.act(l, me); if (right(me) > THICKET + 760) sword.answer(l, me); };
    }

    // -- the assertions --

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

    // -- forest-nest --

    @Sweep
    @Test void nestIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.62f, everyStart("forest-nest", l -> nestHero(l, true, true, true), false, 15.62f), PIN_MARGIN), () -> assertEquals(18.12f, everyStart("forest-nest", l -> nestHero(l, true, true, true), true, 18.12f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void nestPassesFromStartZero() {
        assertAll(() -> assertEquals(15.62f, startZero("forest-nest", l -> nestHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.12f, startZero("forest-nest", l -> nestHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theNestKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, false, true, true)), "no stop for the cone on the lip"),
            () -> { for (int at = 240; at <= 350; at += 10) { float off = at; assertEquals(0, goodOfSample("forest-nest", l -> nestLeap(off)), "the pit jumped at a run from " + off); } },
            () -> { for (int at = 606; at <= 636; at += 6) for (int land = 720; land <= 750; land += 15) { float a = at, b = land; assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, true, false, true, a, b)), "the gob hopped at a run after the jump from " + a + " to " + b + ": on into the cone"); } },
            () -> assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, true, true, false)), "the stop on the snail's line with no hop: the gob"));
    }

    // -- forest-perch --

    @Test void thePerchAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-perch", l -> perchHero(l, true, true, true));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void perchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.15f, everyStart("forest-perch", l -> perchHero(l, true, true, true), false, 13.98f), PIN_MARGIN), () -> assertEquals(13.40f, everyStart("forest-perch", l -> perchHero(l, true, true, true), true, 15.23f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void perchPassesFromStartZero() {
        assertAll(() -> assertEquals(12.90f, startZero("forest-perch", l -> perchHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(13.73f, startZero("forest-perch", l -> perchHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void thePerchKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-perch", l -> perchHero(l, false, true, true)), "the cone not spent at the edge"),
            () -> assertEquals(0, goodOfSample("forest-perch", this::perchStandsOnTheLog), "the stop on the log"),
            () -> assertEquals(0, goodOfSample("forest-perch", l -> perchHero(l, true, false, true)), "the cone not spent on the islet"),
            () -> assertTrue(goodOfSample("forest-perch", l -> perchHero(l, true, true, false)) < SAMPLE / 2, "no look at the bat"),
            () -> { for (float off : new float[]{4, 8, 12}) { assertEquals(0, goodOfSample("forest-perch", l -> perchWithoutLogs(l, off, false, true)), "the first pit cleared at one jump, the cone not spent"); assertEquals(0, goodOfSample("forest-perch", l -> perchWithoutLogs(l, off, true, false)), "the second pit cleared at one jump, the cone not spent"); } });
    }

    /** D26: a secured log stays fallen when the healer sends him back, and the room has to let him by all the same: each pit is a jump. */
    @Test void thePerchIsPassedWithItsLogsGone() {
        assertEquals(SAMPLE, goodOfSample("forest-perch", l -> perchWithoutLogs(l, 10, true, true)));
    }

    // -- forest-burr --

    @Sweep
    @Test void burrIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.62f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), false, 18.08f), PIN_MARGIN), () -> assertEquals(14.87f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), true, 19.90f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void burrPassesFromStartZero() {
        assertAll(() -> assertEquals(17.73f, startZero("forest-burr", l -> burrHero(l, true, true, true, 0), false), PIN_MARGIN),
            () -> assertEquals(15.63f, startZero("forest-burr", l -> burrHero(l, true, true, true, 0), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBurrKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, false, true, 0)), "run on into the tunnel"),
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, false, true, true, 0)), "the wait for the soft hedgehog in the spores"),
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, true, false, 0)), "no stop at the far mouth"),
            () -> { for (int at = 660; at <= 780; at += 20) { float off = at; assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, true, false, off)), "the far mouth jumped at a run from " + off); } });
    }

    // -- forest-quill --

    @Sweep
    @Test void quillIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.32f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), false, 13.33f), PIN_MARGIN), () -> assertEquals(14.15f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), true, 14.17f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void quillPassesFromStartZero() {
        assertAll(() -> assertEquals(13.33f, startZero("forest-quill", l -> quillHero(l, true, true, true, 0, 0), false), PIN_MARGIN),
            () -> assertEquals(14.17f, startZero("forest-quill", l -> quillHero(l, true, true, true, 0, 0), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theQuillKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int at = 240; at <= 330; at += 10) { float off = at; assertEquals(0, goodOfSample("forest-quill", l -> quillHero(l, false, true, true, off, 0)), "a jump over the first hedgehog from " + off); } },
            () -> { for (int at = 630; at <= 720; at += 10) { float off = at; assertTrue(goodOfSample("forest-quill", l -> quillHero(l, true, true, false, 0, off)) < SAMPLE / 20, "a jump over the second hedgehog from " + off); } },
            () -> assertEquals(0, goodOfSample("forest-quill", l -> quillHero(l, true, false, true, 0, 0)), "the beetle not drawn from the bank"));
    }

    // -- forest-cones --

    @Sweep
    @Test void conesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.50f, everyStart("forest-cones", l -> conesHero(l, true, true, true), false, 14.50f), PIN_MARGIN), () -> assertEquals(16.55f, everyStart("forest-cones", l -> conesHero(l, true, true, true), true, 16.55f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void conesPassesFromStartZero() {
        assertAll(() -> assertEquals(14.50f, startZero("forest-cones", l -> conesHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(16.55f, startZero("forest-cones", l -> conesHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theConesSpiderIsMetWithTheSwordFromEveryStart() {
        assertAll(() -> assertEquals(15.40f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), false, 15.40f), PIN_MARGIN), () -> assertEquals(17.88f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), true, 17.88f), PIN_MARGIN));
    }

    @Sweep
    @Test void theConesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesHero(l, false, true, true)), "the first cone not spent"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesHero(l, true, false, true)), "no stop past the vine"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesStops(l, false)), "stops for every shadow"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesStops(l, true)), "stops for every shadow, jumps the vine"),
            () -> assertEquals(0, goodOfSample("forest-cones", this::conesStopsInTheTrench), "the first two knots answered, then stops for every shadow"),
            () -> assertEquals(0, goodOfSample("forest-cones", l -> conesHero(l, true, true, false)), "the second cone not spent"));
    }

    // -- forest-teeth --

    @Sweep
    @Test void teethIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(15.02f, everyStart("forest-teeth", l -> teethHero(l, true, true, true, true, true), false, 18.30f), PIN_MARGIN),
            () -> assertEquals(16.27f, everyStart("forest-teeth", l -> teethHero(l, true, true, true, true, true), true, 19.63f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void teethPassesFromStartZero() {
        assertAll(() -> assertEquals(16.02f, startZero("forest-teeth", l -> teethHero(l, true, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(18.48f, startZero("forest-teeth", l -> teethHero(l, true, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theTeethKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, false, true, true, true, true)), "the bat not cut"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, false, true, true, true)), "run on into the first jaws"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, true, false, true, true)), "the second jaws jumped onto open"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, true, true, false, true)), "no stand on the shut jaws"),
            () -> assertTrue(goodOfSample("forest-teeth", l -> teethHero(l, true, true, true, true, false)) < SAMPLE / 2, "no look at the second bat"));
    }

    // -- forest-wolfrun --

    @Sweep
    @Test void wolfrunIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(13.22f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true), false, 16.17f), PIN_MARGIN),
            () -> assertEquals(13.50f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true), true, 19.70f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void wolfrunPassesFromStartZero() {
        assertAll(() -> assertEquals(15.65f, startZero("forest-wolfrun", l -> wolfrunHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.42f, startZero("forest-wolfrun", l -> wolfrunHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theWolfrunKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, false, true)), "runs on past the wolf"),
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, true, false)), "no stop for the stone"));
    }

    /** D26: the rotten logs stay fallen when the healer sends him back: the floor under them is the way. */
    @Test void theWolfrunIsPassedWithItsLogsGone() {
        assertEquals(SAMPLE, goodOfSample("forest-wolfrun", this::wolfrunWithoutLogs));
    }

    // -- forest-thicket --

    @Sweep
    @Test void thicketIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(11.73f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), false, 18.13f), PIN_MARGIN),
            () -> assertEquals(12.15f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), true, 18.55f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void thicketPassesFromStartZero() {
        assertAll(() -> assertEquals(15.12f, startZero("forest-thicket", l -> thicketHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(15.12f, startZero("forest-thicket", l -> thicketHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theThicketKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, false, true)), "runs on into the trench"),
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, true, true)), "no wait for the hedgehog"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, false, true, false, true)) < SAMPLE * 3 / 10, "no wait for the arm: the arm's clock lets him by when he happens to meet its rest"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, true, true, true, false)) < SAMPLE / 5, "rides the lift to its top with no look at the arm"));
    }

    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-nest", "forest-perch", "forest-burr", "forest-quill", "forest-cones", "forest-teeth", "forest-wolfrun", "forest-thicket"}) {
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
        System.out.printf(Locale.ROOT, "START0 Forest3NewRoomsTest %s %s %.2f%n", room, longer, frames * STEP);
        return frames * STEP;
    }
}
