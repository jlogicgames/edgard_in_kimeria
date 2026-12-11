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

    // -- forest-nest --

    private static final float NEST = 0;
    /** Of {@link #SAMPLE} starts, how many let a hero run past the glade's live wolf. */
    private static final int GLADE_PAST_THE_WOLF = 77;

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
        Hero route = script(walkTo(TUMBLE + 146), hop(TUMBLE + 152, TUMBLE + 214), send(a), cover(0, a, first, hide(TUMBLE + 176, 0)), first ? rolledPast(a, TUMBLE + 176) : none, first ? out(TUMBLE + 232) : none,
            climb(TUMBLE + 320, TUMBLE + 384), hop(TUMBLE + 525, TUMBLE + 952), walkTo(TUMBLE + 648), waitFor(in), (l, me) -> { walk(true); return me.x > TUMBLE + 658; },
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
        return script(walkTo(RUTS + 132), hop(RUTS + 138, RUTS + 200), hop(RUTS + 234, RUTS + 300), send(a), cover(0, a, true, hide(RUTS + (far ? 160 : 256), far ? RUTS + 276 : 0)), rolledPast(a, RUTS + 160), out(RUTS + 215),
            far ? hop(RUTS + 236, RUTS + 300) : none, climb(RUTS + 352, RUTS + 416), walkTo(RUTS + 584), hop(RUTS + 586, RUTS + 660, cross), walkTo(RUTS + 680), waitFor(sinks), send(b),
            cover(1, b, hideTwice, hide(RUTS + 608, 0)), hideTwice ? rolledPast(b, RUTS + 608) : none, hideTwice ? out(RUTS + 674) : none, hop(RUTS + 786, RUTS + 1000), walkTo(RUTS + 1200));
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

    /** The hero who spends the first cone and trips the vine, and from there runs and stands wherever he is when a shadow shows. */
    private Hero conesStopsInTheTrench(Level start) {
        List<Magpie> birds = all(start, Magpie.class);
        DeadfallTrap trap = find(start, DeadfallTrap.class);
        Cones cones = new Cones(start);
        Hero route = script(walkTo(CONES + 170), waitFor(l -> birds.get(0).state() == Magpie.State.AIM), spend(birds.get(0)), walkTo(CONES + 342, cones::ahead),
            waitFor(l -> trap.phase() == DeadfallTrap.Phase.CAUGHT || trap.phase() == DeadfallTrap.Phase.TIED), walkTo(CONES + 781, cones::ahead), hop(CONES + 786, CONES + 860), walkTo(CONES + 1190, cones::ahead));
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

    // -- forest-teeth --

    private static final float TEETH = 16640, LOW_LEFT = 264, LOW_RIGHT = 304, HIGH_TOP = 196, HIGH_LOW = 256;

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
            hop(TEETH + 756, TEETH + 838), hop(TEETH + 852, TEETH + 1000, under), walkTo(TEETH + 1200));
        return (l, me) -> { low.see(bats.get(0).getX()); high.see(bats.get(1).getY()); route.act(l, me); if (right(me) > TEETH + 918) sword.answer(l, me); };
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
        Predicate<Level> sends = l -> fled == 1 ? watch.in(.5f, 25, SWARM_TOP, SWARM_LOW) > 254 && watch.in(1f, 25, SWARM_TOP, SWARM_LOW) > 254 : rises ? watch.in(.6f, 25, SWARM_TOP, SWARM_LOW) < 260 && watch.in(.9f, 25, SWARM_TOP, SWARM_LOW) < 260 : watch.way > 0 && watch.now > 254 && watch.now < 266;
        Predicate<Level> up = l -> !rises || watch.now < 252 && watch.in(.3f, 25, SWARM_TOP, SWARM_LOW) < 252;
        Hero route = script(walkTo(CHIMES + 100), hop(CHIMES + 106, CHIMES + 200, dry), walkTo(CHIMES + 200), waitFor(l -> hive.cycleTime() > from && hive.cycleTime() < to), send(a), cover(0, a, hide1, hide(CHIMES + 128, 0)), hide1 ? rolledPast(a, CHIMES + 128) : none, hide1 ? out(CHIMES + 188) : none,
            climb(CHIMES + 272, CHIMES + 336, CHIMES + 415, l -> false), drop(CHIMES + 400), hop(CHIMES + 432, CHIMES + 536, low), walkTo(CHIMES + 536), waitFor(sends), send(b), cover(1, b, hide2, hide(CHIMES + 464, 0)),
            hide2 ? rolledPast(b, CHIMES + 464) : none, hide2 ? out(CHIMES + 532, up) : none, hop(CHIMES + 642, CHIMES + 1000), walkTo(CHIMES + 1200));
        return (l, me) -> { watch.see(cloud.getY()); route.act(l, me); if (right(me) > CHIMES + 736) sword.answer(l, me); };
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
    private Hero wolfrunHero(Level start, boolean stands, boolean shards, boolean lip) {
        Wolf wolf = find(start, Wolf.class);
        List<Magpie> birds = all(start, Magpie.class);
        FallingStone stone = find(start, FallingStone.class);
        Cones cones = new Cones(start);
        Step none = (l, me) -> true;
        Predicate<Level> halt = l -> cones.ahead(l);
        Predicate<Level> lipHalt = l -> lip && cones.ahead(l);
        Predicate<Level> clear = l -> !lip || birds.get(1).reloadLeft() > .4f && !cones.ahead(l);
        Step spendLip = (l, me) -> { if (clear.test(l) || birds.get(1).state() == Magpie.State.WINDUP) return true; if (birds.get(1).state() == Magpie.State.AIM) walk(false); return false; };
        Hero route = script(walkTo(WOLFRUN + 656, l -> stands && halt.test(l) && right(l.player.hitboxBounds()) < WOLFRUN + (shards ? 2000 : 540) || shards && shards(l, WOLFRUN, WOLFRUN + 2000)), waitFor(l -> !shards || stone.isSpent()), walkTo(WOLFRUN + 672, l -> shards && lipHalt.test(l)),
            spendLip, hop(WOLFRUN + 692, WOLFRUN + 774, l -> !lip || !cones.ahead(l)), walkTo(WOLFRUN + 800, lipHalt), spendLip, hop(WOLFRUN + 822, WOLFRUN + 920, l -> !lip || !cones.ahead(l)), walkTo(WOLFRUN + 1300, lipHalt));
        return (l, me) -> { cones.look(); if (stands && fightsWolf(wolf, l, me)) return; route.act(l, me); };
    }

    /** The wolfrun hero on the healer's return: the two logs fell before and stay fallen (D26). */
    private Hero wolfrunWithoutLogs(Level start) {
        Hero route = wolfrunHero(start, true, true, true);
        return (l, me) -> { l.fallingPlatforms.clear(); l.objects.removeIf(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.FallingPlatform); route.act(l, me); };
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
            hop(THICKET + 550, THICKET + 606, board), walkTo(THICKET + 606), out(THICKET + 690, off), walkTo(THICKET + 1100));
        return (l, me) -> { lift.look(); route.act(l, me); if (right(me) > THICKET + 760) sword.answer(l, me); };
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
            walkTo(BROW + 284, halt), waitFor(l -> !cones.ahead(l)), climb(BROW + 304, BROW + 384, BROW + 543, l -> !longer && cones.ahead(l)), walkTo(BROW + 500, l -> !longer && halt.test(l)), stomp ? none : drop(BROW + 528), stomp ? none : walkTo(BROW + 580, halt), waitFor(l -> stomp || ball.state() == Hedgehog.State.UNROLL && !cones.shadow()), stompIt, stomp ? none : hop(BROW + 584, BROW + 642), walkTo(BROW + 652, halt), (l, me) -> { if (b.phase() != RollingTrunk.Phase.REST) return true; if (!halt.test(l)) walk(true); return false; }, over2 > 0 ? walkTo(b.triggerX() + 7 + over2) : none,
            cover(1, b, second, hide(BROW + 608, 0)), second ? rolledPast(b, BROW + 608) : none, second ? out(BROW + 690) : none, walkTo(BROW + 800, halt), hop(BROW + 802, BROW + 1000), walkTo(BROW + 1100, halt));
        return (l, me) -> { cones.look(); route.act(l, me); };
    }
    // -- forest-fork --

    private Hero forkHero(Level start) { return forkHero(start, true, true); }

    private Hero forkHero(Level start, boolean bird, boolean calm) {
        ForestForkRoute route = new ForestForkRoute(start);
        route.watchesBird = bird; route.waitsForCalm = calm;
        return (l, me) -> route.drive(l, h.held, h.pressed); }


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

    @Test void theTrunksLeaveNoPlaceBehindTheirHollows() {
        assertAll(
            () -> theRunBackFails("forest-tumble", 0, l -> tumbleHero(l, true, true, true), 81, 110, 144, 200),
            () -> theRunBackFails("forest-tumble", 1, l -> tumbleHero(l, true, true, true), 449, 480, 600, 640),
            () -> theRunBackFails("forest-ruts", 0, l -> rutsHero(l, true, true, true), 65, 100, 128, 200),
            () -> theRunBackFails("forest-ruts", 1, l -> rutsHero(l, true, true, true), 481, 530, 576, 640),
            () -> theRunBackFails("forest-chimes", 0, l -> chimesHero(l, .1f, 1.25f, true, true, true), 49, 70, 96, 160),
            () -> theRunBackFails("forest-chimes", 1, l -> chimesHero(l, .1f, 1.25f, true, true, true), 401, 416, 432, 500),
            () -> theRunBackFails("forest-brow", 0, l -> browHero(l, true, true, true, true, 0, 0), 49, 75, 97, 165),
            () -> theRunBackFails("forest-brow", 1, l -> browHero(l, true, true, true, true, 0, 0), 481, 500, 528, 600));
    }

    @Test void theBanksBehindTheHollowsAreNotClimbedBack() {
        assertAll(() -> neverClimbed("forest-tumble", 80), () -> neverClimbed("forest-tumble", 448), () -> neverClimbed("forest-ruts", 64), () -> neverClimbed("forest-ruts", 480),
            () -> neverClimbed("forest-chimes", 48), () -> neverClimbed("forest-chimes", 400), () -> neverClimbed("forest-brow", 48), () -> neverClimbed("forest-brow", 480));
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

    /** How many of {@link #SAMPLE} starts, every fourth of {@link #STARTS}, a hero who answers wrongly still passes. */
    private int goodOfSample(String room, Function<Level, Hero> hero) {
        Level level = h.room("forest-3", room);
        int good = 0;
        for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) good++;
        System.out.println("NEW " + room + " wrong answer passes " + good + " of " + SAMPLE + ", last " + ended);
        return good;
    }

    // -- forest-glade and forest-ridge --

    private Hero walker(WolfPerchRoute route) { return (l, me) -> route.drive(l, h.held, h.pressed); }

    @Test void gladeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.82f, everyStart("forest-glade", l -> walker(new ForestGladeRoute(l)), false, 14.62f), PIN_MARGIN), () -> assertEquals(8.75f, everyStart("forest-glade", l -> walker(new ForestGladeRoute(l)), true, 14.55f), PIN_MARGIN));
    }

    @Test void theGladeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (float at = 4198; at <= 4226; at += 4) { float off = at; assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.hasty(l, off))), "the stake jumped at a run from " + off + ": on under the stone"); } },
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(new ForestGladeRoute(l, false))), "no jump over the stake"),
            () -> assertEquals(GLADE_PAST_THE_WOLF, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.careless(l, 0))), 3, "the wolf run past alive: about a quarter of the starts find it trotting away"));
    }

    @Test void ridgeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.32f, everyStart("forest-ridge", l -> walker(new ForestRidgeRoute(l)), false, 13.63f), PIN_MARGIN), () -> assertEquals(9.25f, everyStart("forest-ridge", l -> walker(new ForestRidgeRoute(l)), true, 14.58f), PIN_MARGIN));
    }

    @Test void theRidgeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.hasty(l))), "no stop for the cones"),
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.hastyAtTheThorns(l))), "a stop at the mounds, none at the thorns"),
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.careless(l, 0))), "the wolf run past alive: he stops for the cone in its reach"));
    }

    // -- forest-nest --

    @Test void nestIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.63f, everyStart("forest-nest", l -> nestHero(l, true, true, true), false, 12.63f), PIN_MARGIN), () -> assertEquals(14.72f, everyStart("forest-nest", l -> nestHero(l, true, true, true), true, 14.72f), PIN_MARGIN));
    }

    @Test void theNestKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, false, true, true)), "no stop for the cone on the lip"),
            () -> { for (int at = 240; at <= 350; at += 10) { float off = at; assertEquals(0, goodOfSample("forest-nest", l -> nestLeap(off)), "the pit jumped at a run from " + off); } },
            () -> { for (int at = 606; at <= 636; at += 6) for (int land = 720; land <= 750; land += 15) { float a = at, b = land; assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, true, false, true, a, b)), "the gob hopped at a run after the jump from " + a + " to " + b + ": on into the cone"); } },
            () -> assertEquals(0, goodOfSample("forest-nest", l -> nestHero(l, true, true, false)), "the stop on the snail's line with no hop: the gob"));
    }

    // -- forest-perch --

    @Test void perchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(9.00f, everyStart("forest-perch", l -> perchHero(l, true, true, true), false, 10.83f), PIN_MARGIN), () -> assertEquals(10.25f, everyStart("forest-perch", l -> perchHero(l, true, true, true), true, 12.08f), PIN_MARGIN));
    }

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

    @Test void burrIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.30f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), false, 17.28f), PIN_MARGIN), () -> assertEquals(13.55f, everyStart("forest-burr", l -> burrHero(l, true, true, true, 0), true, 18.63f), PIN_MARGIN));
    }

    @Test void theBurrKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, false, true, 0)), "run on into the tunnel"),
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, false, true, true, 0)), "the wait for the soft hedgehog in the spores"),
            () -> assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, true, false, 0)), "no stop at the far mouth"),
            () -> { for (int at = 620; at <= 740; at += 20) { float off = at; assertEquals(0, goodOfSample("forest-burr", l -> burrHero(l, true, true, false, off)), "the far mouth jumped at a run from " + off); } });
    }

    // -- forest-quill --

    @Test void quillIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.08f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), false, 11.10f), PIN_MARGIN), () -> assertEquals(11.92f, everyStart("forest-quill", l -> quillHero(l, true, true, true, 0, 0), true, 11.93f), PIN_MARGIN));
    }

    @Test void theQuillKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int at = 240; at <= 330; at += 10) { float off = at; assertEquals(0, goodOfSample("forest-quill", l -> quillHero(l, false, true, true, off, 0)), "a jump over the first hedgehog from " + off); } },
            () -> { for (int at = 630; at <= 720; at += 10) { float off = at; assertTrue(goodOfSample("forest-quill", l -> quillHero(l, true, true, false, 0, off)) < SAMPLE / 20, "a jump over the second hedgehog from " + off); } },
            () -> assertEquals(0, goodOfSample("forest-quill", l -> quillHero(l, true, false, true, 0, 0)), "the beetle not drawn from the bank"));
    }

    // -- forest-tumble --

    @Test void tumbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.57f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), false, 18.35f), PIN_MARGIN), () -> assertEquals(15.98f, everyStart("forest-tumble", l -> tumbleHero(l, true, true, true), true, 18.77f), PIN_MARGIN));
    }

    @Test void theTumbleKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodOfSample("forest-tumble", l -> tumbleHero(l, true, true, false)), "no look at the bat"));
    }

    // -- forest-copse --

    @Test void copseIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.17f, everyStart("forest-copse", l -> copseHero(l, true), false, 19.42f), PIN_MARGIN), () -> assertEquals(16.08f, everyStart("forest-copse", l -> copseHero(l, true), true, 19.65f), PIN_MARGIN));
    }

    @Test void theCopseKillsAHeroWhoRunsIntoTheShards() { assertEquals(0, goodOfSample("forest-copse", l -> copseHero(l, false))); }

    // -- forest-ruts --

    @Test void rutsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.80f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), false, 18.07f), PIN_MARGIN), () -> assertEquals(15.63f, everyStart("forest-ruts", l -> rutsHero(l, true, true, true), true, 18.88f), PIN_MARGIN));
    }

    @Test void theRutsKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, false, true, true)), "the near hollow"),
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, true, false, true)), "no hiding from the second trunk"),
            () -> assertEquals(0, goodOfSample("forest-ruts", l -> rutsHero(l, true, true, true, 1.2f, 1.8f)), "the trunk sent as the root rises"),
            () -> assertTrue(goodOfSample("forest-ruts", l -> rutsHero(l, true, true, false)) < SAMPLE / 2, "no look at the root"));
    }

    // -- forest-cones --

    @Test void conesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.47f, everyStart("forest-cones", l -> conesHero(l, true, true, true), false, 11.47f), PIN_MARGIN), () -> assertEquals(13.25f, everyStart("forest-cones", l -> conesHero(l, true, true, true), true, 13.25f), PIN_MARGIN));
    }

    @Test void theConesSpiderIsMetWithTheSwordFromEveryStart() {
        assertAll(() -> assertEquals(12.10f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), false, 12.10f), PIN_MARGIN), () -> assertEquals(14.17f, everyStart("forest-cones", l -> conesHero(l, true, true, true, true), true, 14.17f), PIN_MARGIN));
    }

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

    @Test void teethIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(12.32f, everyStart("forest-teeth", l -> teethHero(l, true, true, true, true, true), false, 15.60f), PIN_MARGIN),
            () -> assertEquals(13.57f, everyStart("forest-teeth", l -> teethHero(l, true, true, true, true, true), true, 16.93f), PIN_MARGIN));
    }

    @Test void theTeethKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, false, true, true, true, true)), "the bat not cut"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, false, true, true, true)), "run on into the first jaws"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, true, false, true, true)), "the second jaws jumped onto open"),
            () -> assertEquals(0, goodOfSample("forest-teeth", l -> teethHero(l, true, true, true, false, true)), "no stand on the shut jaws"),
            () -> assertTrue(goodOfSample("forest-teeth", l -> teethHero(l, true, true, true, true, false)) < SAMPLE / 2, "no look at the second bat"));
    }

    // -- forest-chimes --

    @Test void chimesIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(13.45f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), false, 18.43f), PIN_MARGIN),
            () -> assertEquals(14.28f, everyStart("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, true), true, 19.35f), PIN_MARGIN));
    }

    @Test void theChimesKillAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, 1.8f, 2.6f, true, true, true)), "the first trunk sent just before the rain"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, false, true, true)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, false, true)), "the second trunk sent as the swarm sinks, no look on the way out"),
            () -> assertEquals(0, goodOfSample("forest-chimes", l -> chimesHero(l, .1f, 1.25f, true, true, false)), "no hiding from the second trunk"));
    }

    // -- forest-wolfrun --

    @Test void wolfrunIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(11.62f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true, true), false, 16.58f), PIN_MARGIN),
            () -> assertEquals(13.45f, everyStart("forest-wolfrun", l -> wolfrunHero(l, true, true, true), true, 19.10f), PIN_MARGIN));
    }

    @Test void theWolfrunKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, false, true, true)), "runs on past the wolf"),
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, true, false, true)), "no stop for the stone"),
            () -> assertEquals(0, goodOfSample("forest-wolfrun", l -> wolfrunHero(l, true, true, false)), "no stop for the cone at the pit"));
    }

    /** D26: the rotten logs stay fallen when the healer sends him back: the floor under them is the way. */
    @Test void theWolfrunIsPassedWithItsLogsGone() {
        assertEquals(SAMPLE, goodOfSample("forest-wolfrun", this::wolfrunWithoutLogs));
    }

    // -- forest-thicket --

    @Test void thicketIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(10.60f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), false, 17.50f), PIN_MARGIN),
            () -> assertEquals(11.02f, everyStart("forest-thicket", l -> thicketHero(l, true, true, true, true), true, 17.92f), PIN_MARGIN));
    }

    @Test void theThicketKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, false, true)), "runs on into the trench"),
            () -> assertEquals(0, goodOfSample("forest-thicket", l -> thicketHero(l, false, false, true, true)), "no wait for the hedgehog"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, false, true, false, true)) < SAMPLE * 3 / 10, "no wait for the arm: the arm's clock lets him by when he happens to meet its rest"),
            () -> assertTrue(goodOfSample("forest-thicket", l -> thicketHero(l, true, true, true, false)) < SAMPLE / 5, "rides the lift to its top with no look at the arm"));
    }

    // -- forest-brow --

    @Test void browIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(15.77f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), false, 15.77f), PIN_MARGIN),
            () -> assertEquals(16.13f, everyStart("forest-brow", l -> browHero(l, true, true, true, true, 0, 0), true, 16.13f), PIN_MARGIN));
    }

    @Test void theBrowKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int px = 0; px <= 40; px += 8) { float over = px; assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, false, true, true, true, over, 0)), "the cone not spent, the turn " + over + " px past the line"); } },
            () -> { for (int px = 0; px <= 40; px += 8) { float over = px; assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, false, true, true, 0, over)), "the hedgehog not stomped, the turn " + over + " px past the line"); } },
            () -> assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, true, false, true, 0, 0)), "no hiding from the first trunk"),
            () -> assertEquals(0, goodOfSample("forest-brow", l -> browHero(l, true, true, true, false, 0, 0)), "no hiding from the second trunk"));
    }

    // -- forest-fork --

    @Test void forkIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(16.13f, everyStart("forest-fork", this::forkHero, false, 19.35f), PIN_MARGIN),
            () -> assertEquals(17.22f, everyStart("forest-fork", this::forkHero, true, 19.73f), PIN_MARGIN));
    }

    @Test void theForkKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, false, false)), "an eye for neither"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, false, true)) < SAMPLE / 4, "no eye for the magpie"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, true, false)) < SAMPLE * 3 / 4, "no wait for the lance root: it burns a third of the time"));
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-nest", "forest-glade", "forest-ridge", "forest-perch", "forest-burr", "forest-quill", "forest-tumble", "forest-ruts", "forest-cones", "forest-teeth", "forest-fork", "forest-chimes", "forest-wolfrun", "forest-thicket", "forest-brow"}) {
            Level level = h.room("forest-3", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }
}
