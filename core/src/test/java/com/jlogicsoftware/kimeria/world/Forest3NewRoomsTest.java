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
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The first four rooms #954 added to forest-3 (D220 knots): nest, perch, burr and quill. A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3NewRoomsTest {
    private static final float STEP = HeadlessLevelHarness.STEP, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f;
    private static final int STARTS = 1200, STRIDE = 4, RUN_FRAMES = 60 * 40;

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
            if (at > hi) at = 2 * hi - at;
            if (at < lo) at = 2 * lo - at;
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
        Step toSnail = (l, me) -> {
            if (right(me) >= NEST + 1190) return true;
            if (right(me) > NEST + 918 && right(me) < NEST + 930 && l.player.isOnGround() && !halt.test(l)) jump();
            if (gob && ScriptedAnswers.gobClose(l, snail)) jump();
            if (!halt.test(l)) walk(true);
            return false;
        };
        Hero route = script(walkTo(NEST + 344, halt), hop(NEST + 344, NEST + 430, l -> !halt.test(l)), walkTo(NEST + 486, halt),
            waitFor(l -> !first || root.phase() == ThornTrap.Phase.ARMED && !cones.ahead(l)), hop(NEST + 486, NEST + 570), walkTo(NEST + takeOff - 4, halt), hop(NEST + takeOff, NEST + land), toSnail);
        return (l, me) -> { cones.look(); route.act(l, me); sword.answer(l, me); };
    }

    // -- forest-perch --

    private static final float PERCH = 1200, BAT_TOP = 240, BAT_LOW = 288;

    /** The perch hero: {@code spendA} he spends the cone at the edge, {@code spendB} on the islet, {@code bat} he waits for the bat. */
    private Hero perchHero(Level start, boolean spendA, boolean spendB, boolean bat) {
        Cones cones = new Cones(start);
        Magpie bird = find(start, Magpie.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> high = l -> !bat || watch.in(.15f, 50, BAT_TOP, BAT_LOW) < 250 && watch.in(.45f, 50, BAT_TOP, BAT_LOW) < 250;
        Hero route = script(walkTo(PERCH + 300), waitFor(l -> bird.state() == Magpie.State.AIM), spendA ? spend(bird) : (l, me) -> true, hop(PERCH + 340, PERCH + (spendA ? 414 : 500)),
            walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM && high.test(l)), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 580, PERCH + (spendB ? 644 : 740)), walkTo(PERCH + 764, l -> spendB && cones.ahead(l)), hop(PERCH + 764, PERCH + 836, l -> !spendB || !cones.ahead(l)), walkTo(PERCH + 1000, l -> spendB && cones.ahead(l)));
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
            walkTo(PERCH + 514), cut, walkTo(PERCH + 520), waitFor(l -> bird.state() == Magpie.State.AIM), spendB ? spend(bird) : (l, me) -> true, hop(PERCH + 544 + takeOff, PERCH + 680), walkTo(PERCH + 764, l -> spendB && cones.ahead(l)), hop(PERCH + 764, PERCH + 836, l -> !spendB || !cones.ahead(l)), walkTo(PERCH + 1000, l -> spendB && cones.ahead(l)));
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

    // -- forest-burr --

    private static final float BURR = 4480, CALM_LEFT = .7f;

    private Hero burrHero(Level start, boolean spores, boolean soft, boolean shardsStop, float leap) {
        Sword sword = new Sword();
        List<Hedgehog> pigs = all(start, Hedgehog.class);
        Puffball puff = find(start, Puffball.class);
        Predicate<Level> calm = l -> !spores || puff.cycleTime() < CALM_LEFT;
        Hero route = script(walkTo(BURR + 150), hop(BURR + 150, BURR + 180), walkTo(BURR + 250), strike(pigs.get(0), BURR + 300, l -> true),
            soft ? strike(pigs.get(1), spores ? BURR + 486 : BURR + 502, calm) : walkTo(BURR + 560),
            walkTo(BURR + (leap > 0 ? leap : 711), l -> shardsStop && shards(l, BURR, BURR + 1000)), waitFor(l -> !shardsStop || find(l, FallingStone.class).isSpent()), shardsStop ? hop(BURR + 719, BURR + 1000) : leap > 0 ? hop(BURR + leap, BURR + 1000) : walkTo(BURR + 850), walkTo(BURR + 1200));
        return (l, me) -> { route.act(l, me); mob(sword, l, me); };
    }

    /** The sword for the mob only. */
    private void mob(Sword sword, Level l, Rectangle me) { if (right(me) > BURR + 790 && right(me) < BURR + 1152) sword.answer(l, me); }

    // -- forest-quill --

    private static final float QUILL = 12608;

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
        Hero route = script(wait1 ? strike(pigs.get(0), QUILL + 300, l -> true) : hop(QUILL + off1, QUILL + off1 + 130), walkTo(QUILL + 436), hop(QUILL + 438, QUILL + 480), drawIt,
            draw ? walkTo(QUILL + 600) : hop(QUILL + 600, QUILL + 675), wait2 ? strike(pigs.get(1), QUILL + 696, l -> true) : hop(QUILL + off2, QUILL + off2 + 130), walkTo(QUILL + 1200));
        return route;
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
        Hero route = script(hop(TUMBLE + 152, TUMBLE + 214), send(a), first ? hide(TUMBLE + 176, 0) : none, first ? rolledPast(a, TUMBLE + 176) : none, first ? out(TUMBLE + 232) : none,
            hop(TUMBLE + 368, TUMBLE + 462), hop(TUMBLE + 525, TUMBLE + 952), walkTo(TUMBLE + 648), waitFor(in), (l, me) -> { walk(true); return me.x > TUMBLE + 658; },
            waitFor(l -> feet(l.player.hitboxBounds()) > 340 && l.player.isOnGround()), out(TUMBLE + 712, up), walkTo(TUMBLE + 752), waitFor(send), send(b), second ? hide(TUMBLE + 672, 0) : none,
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
        return script(hop(RUTS + 138, RUTS + 200), hop(RUTS + 234, RUTS + 300), send(a), hide(RUTS + (far ? 160 : 256), far ? RUTS + 276 : 0), rolledPast(a, RUTS + 160), out(RUTS + 215),
            far ? hop(RUTS + 236, RUTS + 300) : none, hop(RUTS + 386, RUTS + 1000), walkTo(RUTS + 584), hop(RUTS + 586, RUTS + 660, cross), walkTo(RUTS + 680), waitFor(sinks), send(b),
            hideTwice ? hide(RUTS + 608, 0) : none, hideTwice ? rolledPast(b, RUTS + 608) : none, hideTwice ? out(RUTS + 674) : none, hop(RUTS + 786, RUTS + 1000), walkTo(RUTS + 1200));
    }

    // -- forest-copse --

    /** The copse hero: {@link ForestCopseRoute}; {@code shards} he stops short of the stone's shards. */
    private Hero copseHero(Level start, boolean shards) {
        ForestCopseRoute route = new ForestCopseRoute(start, true, shards);
        return (l, me) -> route.drive(l, h.held, h.pressed);
    }

    // -- forest-cones --

    private static final float CONES = 15552;

    /** The hero who runs, and stands wherever he is when a shadow shows. */
    private Hero conesStops(Level start, boolean vine) {
        Cones cones = new Cones(start);
        Hero route = script(walkTo(CONES + 285, cones::ahead), vine ? hop(CONES + 285, CONES + 1000) : (l, me) -> true, walkTo(CONES + 781, cones::ahead), hop(CONES + 786, CONES + 860), walkTo(CONES + 1190, cones::ahead));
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
        Step none = (l, me) -> true;
        Hero route = script(walkTo(CONES + 170), waitFor(l -> birds.get(0).state() == Magpie.State.AIM), spendA ? spend(birds.get(0)) : none, walkTo(CONES + 342, l -> spendA && cones.ahead(l)),
            waitFor(l -> !log || trap.phase() == DeadfallTrap.Phase.CAUGHT || trap.phase() == DeadfallTrap.Phase.TIED), walkTo(CONES + 640, l -> spendA && right(l.player.hitboxBounds()) < CONES + 540 && cones.ahead(l)),
            waitFor(l -> !spendB || birds.get(1).state() == Magpie.State.AIM), spendB ? spend(birds.get(1)) : none, sword ? meetTheThread(find(start, Spider.class), CONES + 678, cones) : none, walkTo(CONES + 780, l -> spendB && cones.ahead(l)), hop(CONES + 786, CONES + 860), walkTo(CONES + 1190, l -> spendB && cones.ahead(l)));
        return (l, me) -> { cones.look(); route.act(l, me); };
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

    /** The starts out of {@link #STARTS} that a hero who answers wrongly still passes. */
    private int goodStarts(String room, Function<Level, Hero> hero) {
        Level level = h.room("forest-3", room);
        int good = 0;
        for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) good++;
        System.out.println("NEW " + room + " wrong answer passes " + good * STRIDE + ", last " + ended);
        return good * STRIDE;
    }

    // -- forest-nest --

    @Test void nestIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.63f, everyStart("forest-nest", l -> nestHero(l, true, true, true), false, 12.63f), PIN_MARGIN), () -> assertEquals(14.72f, everyStart("forest-nest", l -> nestHero(l, true, true, true), true, 14.72f), PIN_MARGIN));
    }

    @Test void theNestKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodStarts("forest-nest", l -> nestHero(l, false, true, true)), "no stop for the cone on the lip"),
            () -> { for (int at = 240; at <= 350; at += 10) { float off = at; assertEquals(0, goodStarts("forest-nest", l -> nestLeap(off)), "the pit jumped at a run from " + off); } },
            () -> { for (int at = 606; at <= 636; at += 6) for (int land = 720; land <= 750; land += 15) { float a = at, b = land; assertEquals(0, goodStarts("forest-nest", l -> nestHero(l, true, false, true, a, b)), "the gob hopped at a run after the jump from " + a + " to " + b + ": on into the cone"); } },
            () -> assertEquals(0, goodStarts("forest-nest", l -> nestHero(l, true, true, false)), "the stop on the snail's line with no hop: the gob"));
    }

    // -- forest-perch --

    @Test void perchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(9.00f, everyStart("forest-perch", l -> perchHero(l, true, true, true), false, 10.83f), PIN_MARGIN), () -> assertEquals(10.25f, everyStart("forest-perch", l -> perchHero(l, true, true, true), true, 12.08f), PIN_MARGIN));
    }

    @Test void thePerchKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodStarts("forest-perch", l -> perchHero(l, false, true, true)), "the cone not spent at the edge"),
            () -> assertEquals(0, goodStarts("forest-perch", this::perchStandsOnTheLog), "the stop on the log"),
            () -> assertEquals(0, goodStarts("forest-perch", l -> perchHero(l, true, false, true)), "the cone not spent on the islet"),
            () -> assertTrue(goodStarts("forest-perch", l -> perchHero(l, true, true, false)) < STARTS / 2, "no look at the bat"),
            () -> { for (float off : new float[]{4, 8, 12}) { assertEquals(0, goodStarts("forest-perch", l -> perchWithoutLogs(l, off, false, true)), "the first pit cleared at one jump, the cone not spent"); assertEquals(0, goodStarts("forest-perch", l -> perchWithoutLogs(l, off, true, false)), "the second pit cleared at one jump, the cone not spent"); } });
    }

    /** D26: a secured log stays fallen when the healer sends him back, and the room has to let him by all the same: each pit is a jump. */
    @Test void thePerchIsPassedWithItsLogsGone() {
        assertEquals(STARTS, goodStarts("forest-perch", l -> perchWithoutLogs(l, 10, true, true)));
    }

    // -- forest-burr --

    @Test void burrIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.30f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), false, 17.28f), PIN_MARGIN), () -> assertEquals(13.55f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), true, 18.63f), PIN_MARGIN));
    }

    @Test void theBurrKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodStarts("forest-burr", l -> burrHero(l, true, false, true, 0)), "run on into the tunnel"),
            () -> assertEquals(0, goodStarts("forest-burr", l -> burrHero(l, false, true, true, 0)), "the wait for the soft hedgehog in the spores"),
            () -> assertEquals(0, goodStarts("forest-burr", l -> burrHero(l, true, true, false, 0)), "no stop at the far mouth"),
            () -> { for (int at = 620; at <= 740; at += 20) { float off = at; assertEquals(0, goodStarts("forest-burr", l -> burrHero(l, true, true, false, off)), "the far mouth jumped at a run from " + off); } });
    }

    // -- forest-quill --

    @Test void quillIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.08f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), false, 11.10f), PIN_MARGIN), () -> assertEquals(11.92f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), true, 11.93f), PIN_MARGIN));
    }

    @Test void theQuillKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int at = 240; at <= 330; at += 10) { float off = at; assertEquals(0, goodStarts("forest-quill", l -> quillHero(l, false, true, true, off, 0)), "a jump over the first hedgehog from " + off); } },
            () -> { for (int at = 630; at <= 720; at += 10) { float off = at; assertTrue(goodStarts("forest-quill", l -> quillHero(l, true, true, false, 0, off)) < STARTS / 20, "a jump over the second hedgehog from " + off); } },
            () -> assertEquals(0, goodStarts("forest-quill", l -> quillHero(l, true, false, true, 0, 0)), "the beetle not drawn from the bank"));
    }

    // -- forest-tumble --

    @Test void tumbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.62f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), false, 18.40f), PIN_MARGIN), () -> assertEquals(16.03f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), true, 18.82f), PIN_MARGIN));
    }

    @Test void theTumbleKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodStarts("forest-tumble", l -> tumbleHero(l, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodStarts("forest-tumble", l -> tumbleHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertTrue(goodStarts("forest-tumble", l -> tumbleHero(l, true, true, false)) < STARTS / 2, "no look at the bat"));
    }

    // -- forest-copse --

    @Test void copseIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.17f, everyStart("forest-copse", l -> copseHero(l, true), false, 19.42f), PIN_MARGIN), () -> assertEquals(16.08f, everyStart("forest-copse", l -> copseHero(l, true), true, 19.65f), PIN_MARGIN));
    }

    @Test void theCopseKillsAHeroWhoRunsIntoTheShards() { assertEquals(0, goodStarts("forest-copse", l -> copseHero(l, false))); }

    // -- forest-ruts --

    @Test void rutsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.73f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), false, 18.00f), PIN_MARGIN), () -> assertEquals(15.57f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), true, 18.82f), PIN_MARGIN));
    }

    @Test void theRutsKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodStarts("forest-ruts", l -> rutsHero(l, false, true, true)), "the near hollow"),
            () -> assertEquals(0, goodStarts("forest-ruts", l -> rutsHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodStarts("forest-ruts", l -> rutsHero(l, true, true, true, 1.2f, 1.8f)), "the trunk sent as the root rises"),
            () -> assertTrue(goodStarts("forest-ruts", l -> rutsHero(l, true, true, false)) < STARTS / 2, "no look at the root"));
    }

    // -- forest-cones --

    @Test void conesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.70f, everyStart("forest-cones", l -> conesHero(l, true, true, true), false, 11.70f), PIN_MARGIN), () -> assertEquals(13.57f, everyStart("forest-cones", l -> conesHero(l, true, true, true), true, 13.57f), PIN_MARGIN));
    }

    @Test void theConesSpiderIsMetWithTheSwordFromEveryStart() {
        assertAll(() -> assertEquals(12.33f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), false, 12.33f), PIN_MARGIN), () -> assertEquals(14.40f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), true, 14.40f), PIN_MARGIN));
    }

    @Test void theConesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodStarts("forest-cones", l -> conesHero(l, false, true, true)), "the first cone not spent"),
            () -> assertEquals(0, goodStarts("forest-cones", l -> conesHero(l, true, false, true)), "no stop past the vine"),
            () -> assertEquals(0, goodStarts("forest-cones", l -> conesStops(l, false)), "stops for every shadow"),
            () -> assertEquals(0, goodStarts("forest-cones", l -> conesStops(l, true)), "stops for every shadow, jumps the vine"),
            () -> assertEquals(0, goodStarts("forest-cones", l -> conesHero(l, true, true, false)), "the second cone not spent"));
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-nest", "forest-perch", "forest-burr", "forest-quill", "forest-tumble", "forest-ruts", "forest-cones"}) {
            Level level = h.room("forest-3", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }
}
