package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The seven rooms #952 added to forest-2 (D220 knots): scree, ditch, weir, sieve, burrow, swing and verge. A scripted hero who looks before he acts passes each
 * with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of those starts must
 * pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot die. Scripted
 * measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest2NewRoomsTest {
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
        var meter = new com.jlogicsoftware.kimeria.testsupport.RouteJumps();
        lastMeter = meter;
        for (int f = 1; f <= RUN_FRAMES; f++) {
            h.held.clear(); h.pressed.clear();
            script.act(level, level.player.hitboxBounds());
            level.update(STEP);
            Rectangle me = level.player.hitboxBounds();
            ended = String.format(Locale.ROOT, "%s right %.0f feet %.0f frame %d", dead(level) ? "dead" : "alive", right(me) - level.currentRoomBounds().x, feet(me), f);
            meter.observe(level.player);
            if (dead(level)) return -1;
            if (level.atRoomExit() || level.player.getState() == Player.State.DISAPPEARING) {
                for (int settle = 0; settle < 120 && !level.player.isOnGround(); settle++) { h.held.clear(); h.pressed.clear(); level.update(STEP); meter.observe(level.player); }
                return f; // the last room ends the level on its Checkpoint
            }
        }
        return -1;
    }

    /** The jump meter of the last {@link #run}. */
    private com.jlogicsoftware.kimeria.testsupport.RouteJumps lastMeter;

    /**
     * D271: {required jumps, longest chain} of the last run, by the definitions of {@code RouteJumps}: floor traps are the hero's
     * ground hazards, threats every monster and falling hazard of the room's map (a chain needs one within 96 px).
     */
    private int[] jumpCounts(Level level) {
        java.util.List<Rectangle> solids = new java.util.ArrayList<>(), traps = new java.util.ArrayList<>(), threats = new java.util.ArrayList<>();
        java.util.Set<String> trapTypes = java.util.Set.of("LegHold", "ThornRoot", "ThornTuft", "LanceRoot", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus", "Puffball", "Snare");
        java.util.Set<String> threatTypes = java.util.Set.of("Bat", "RedMob", "YellowMob", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Snail", "Spider", "Wolf", "Hedgehog", "Owl", "FallingStone", "ThornVine", "HangingHive", "Magpie");
        for (var o : level.map.layer("Collisions")) if (!"Wall".equals(o.type)) solids.add(new Rectangle(o.x, o.y, o.width, o.height));
        for (var o : level.map.layer("SpawnPoints")) {
            if (trapTypes.contains(o.type)) traps.add(new Rectangle(o.x, o.y, o.width, o.height));
            if (threatTypes.contains(o.type)) threats.add(new Rectangle(o.x, o.y, o.width, o.height));
        }
        return new int[]{lastMeter.required(solids, traps), lastMeter.longestChain(solids, traps, threats)};
    }

    /** One mastered run from the entrance of {@code room}, then its D271 counts. */
    private int[] jumpsOf(String room, Function<Level, Hero> hero) {
        Level level = h.room("forest-2", room);
        assertTrue(run(level, 0, hero) > 0, room + ": the mastered run reaches the exit");
        return jumpCounts(level);
    }

    // -- D271: the jumps each room asks of the mastered route (#974) --

    @Test void screeAsksForItsJumps() {
        int[] j = jumpsOf("forest-scree", l -> screeHero(true, true));
        assertEquals(5, j[0], "jumps of the mastered route (D271)");
        assertEquals(3, j[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void weirAsksForItsJumps() {
        int[] j = jumpsOf("forest-weir", l -> weirHero(l, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void burrowAsksForItsJumps() {
        int[] j = jumpsOf("forest-burrow", l -> burrowHero(l, 0, true));
        assertEquals(5, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void vergeAsksForItsJumps() {
        int[] j = jumpsOf("forest-verge", l -> vergeHero(l, true, true, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void ditchAsksForItsJumps() {
        int[] j = jumpsOf("forest-ditch", l -> ditchHero(l, true, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void sieveAsksForItsJumps() {
        int[] j = jumpsOf("forest-sieve", l -> sieveHero(l, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
    }

    @Test void swingAsksForItsJumps() {
        int[] j = jumpsOf("forest-swing", l -> swingHero(l, true, true));
        assertEquals(4, j[0], "jumps of the mastered route (D271)");
        assertEquals(2, j[1], "the chain of required jumps beside a threat (D271)");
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

    // -- forest-scree --

    private static final float SCREE = 5952;

    /** The scree hero who stands still for the first stone when {@code first}, for the second, on the pit's lip, when {@code second}. */
    private Hero screeHero(boolean first, boolean second) {
        Sword sword = new Sword();
        Predicate<Level> halt = l -> first && shards(l, SCREE, SCREE + 350) || second && shards(l, SCREE + 350, SCREE + 1000);
        Hero route = script(
            walkTo(SCREE + 394, halt), hop(SCREE + 394, second ? SCREE + 408 : SCREE + 446), walkTo(SCREE + 446, halt),
            hop(SCREE + 446, SCREE + 528), hop(SCREE + 534, SCREE + 608), hop(SCREE + 614, SCREE + 690),
            hop(SCREE + 730, SCREE + 830), walkTo(SCREE + 960));
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    // -- forest-ditch --

    private static final float DITCH = 6912, TEETH = DITCH + 368, BAT_TOP = 152, BAT_LOW = 216;

    /** The ditch hero: {@code gob} he hops the gob, {@code jaws} he stands still for the jaws, {@code bat} he waits at the last pit for the bat to be high. */
    private Hero ditchHero(Level start, boolean gob, boolean jaws, boolean bat) {
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        LegHold trap = find(start, LegHold.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Step toLip = (l, me) -> {
            if (right(me) >= DITCH + 396) return true;
            if (gob && ScriptedAnswers.gobClose(l, snail)) { jump(); return false; }
            if (jaws && right(me) < TEETH && right(me) > TEETH - 4 && trap.phase() != LegHold.Phase.SHUT) return false;
            walk(true);
            return false;
        };
        Predicate<Level> high = l -> !bat || watch.in(.25f, 50, BAT_TOP, BAT_LOW) <= 170 && watch.in(.5f, 50, BAT_TOP, BAT_LOW) <= 170;
        Hero route = script(
            hop(DITCH + 204, DITCH + 264), toLip, hop(DITCH + 398, DITCH + 520),
            walkTo(DITCH + 636), hop(DITCH + 638, DITCH + 760, high), walkTo(DITCH + 880));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); sword.answer(l, me); };
    }

    // -- forest-weir --

    private static final float WEIR = 7792, SWARM_LO = WEIR + 268, SWARM_HI = WEIR + 332, SHARDS = WEIR + 360;

    /** The weir hero: {@code swarm} he jumps off the step only when the swarm leaves him a place to land, {@code stone} he stops short of the shards. */
    private Hero weirHero(Level start, boolean swarm, boolean stone) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch watch = new Watch();
        Predicate<Level> clear = l -> !swarm || watch.in(.75f, MosquitoSwarm.SPEED, SWARM_LO, SWARM_HI) < WEIR + 316 && watch.in(1.7f, MosquitoSwarm.SPEED, SWARM_LO, SWARM_HI) < WEIR + 316;
        Hero route = script(
            hop(WEIR + 92, WEIR + 116), walkTo(WEIR + 190), hop(swarm ? WEIR + 254 : WEIR + 190, stone ? SHARDS - 5 : WEIR + 1000, clear),
            walkTo(WEIR + 474, l -> stone && shards(l, WEIR, WEIR + 1000)), hop(WEIR + 474, WEIR + 500),
            hop(WEIR + 700, WEIR + 812), hop(WEIR + 814, WEIR + 848), walkTo(WEIR + 856)); // the two steps before the exit (#974): step A is 112 px, no jump from the floor reaches B
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    // -- forest-sieve --

    private static final float SIEVE = 10176, CLOUD_TOP = 176, CLOUD_LOW = 240;

    /** The sieve hero: {@code swarm} he takes off only when the swarm will be high, {@code stops} he lands short of the root and stands until it is up. */
    private Hero sieveHero(Level start, boolean swarm, boolean stops) {
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Beetle beetle = find(start, Beetle.class);
        ThornTrap root = find(start, ThornTrap.class);
        Watch watch = new Watch();
        Predicate<Level> high = l -> !swarm || watch.in(.45f, MosquitoSwarm.SPEED, CLOUD_TOP, CLOUD_LOW) <= 186 && watch.in(.8f, MosquitoSwarm.SPEED, CLOUD_TOP, CLOUD_LOW) <= 186;
        Step overBeetle = (l, me) -> {
            if (right(me) >= SIEVE + 530 && l.player.isOnGround()) return true;
            float gap = beetle.hitboxBounds().x - right(me);
            if (l.player.isOnGround() && !beetle.isRemoved() && gap > 0 && gap < 40 && right(me) < SIEVE + 440) jump();
            walk(true);
            return false;
        };
        Hero route = script(
            hop(SIEVE + 246, SIEVE + 356, high),
            waitFor(l -> !stops || root.phase() == ThornTrap.Phase.ARMED), stops ? hop(SIEVE + 352, SIEVE + 500) : walkTo(SIEVE + 500), overBeetle,
            hop(SIEVE + 534, SIEVE + 610), hop(SIEVE + 630, SIEVE + 760), walkTo(SIEVE + 928));
        return (l, me) -> { watch.see(cloud.position.y); route.act(l, me); };
    }

    // -- forest-burrow --

    private static final float BURROW = 15808, VINE = BURROW + 188, BANK = BURROW + 416;

    /** The burrow hero: {@code takeOff} 0 he trips the vine on foot, else he jumps it with his right edge there, {@code back} he steps back from the log and from a beetle that has committed. */
    private Hero burrowHero(Level start, float takeOff, boolean back) {
        boolean trip = takeOff == 0;
        Sword sword = new Sword();
        Snail snail = find(start, Snail.class);
        Beetle beetle = find(start, Beetle.class);
        DeadfallTrap log = find(start, DeadfallTrap.class);
        Step past = (l, me) -> {
            boolean lit = beetle.isCommitted() && !beetle.isRemoved() && Math.abs(beetle.centreX() - me.x - me.width / 2) < 70, swings = log.phase() == DeadfallTrap.Phase.WARNING || log.phase() == DeadfallTrap.Phase.SWING;
            if (right(me) >= BANK - 14) return true;
            if (trip && back && lit) walk(beetle.centreX() < me.x);
            else if (trip && back && swings) { if (right(me) > VINE + 8) walk(false); }
            else walk(true);
            return false;
        };
        Step jumpVine = trip ? (l, me) -> true : hop(VINE - takeOff, BURROW + 1000);
        Step onBank = (l, me) -> {
            if (right(me) >= BURROW + 570) return true;
            if (ScriptedAnswers.gobClose(l, snail)) jump();
            walk(true);
            return false;
        };
        Hero route = script(jumpVine, past, hop(BANK - 14, BANK + 100), hop(BURROW + 526, BURROW + 560), onBank, hop(BURROW + 602, BURROW + 720), walkTo(BURROW + 764),
            hop(BURROW + 764, BURROW + 860), hop(BURROW + 876, BURROW + 916), walkTo(BURROW + 1152)); // the 112 px lead-in, the bank; the 112 px step with the YellowMob on it, the second step (#974)
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    // -- forest-swing --

    private static final float SWING = 3648;

    /** The swing hero: {@code against} he walks against the platform to its near end until the vine has passed, {@code calm} he lands on the islet's edge and waits for the rain to end. */
    private Hero swingHero(Level start, boolean against, boolean calm) {
        Escalator raft = start.escalators.get(0);
        ThornVine vine = find(start, ThornVine.class);
        HangingHive hive = find(start, HangingHive.class);
        float[] last = {raft.getX(), 0};
        Predicate<Level> comes = l -> raft.getX() < SWING + 256 && (last[1] < 0 && raft.getX() < SWING + 250 || last[1] > 0);
        Step board = new Step() {
            private int state, air;
            @Override public boolean act(Level l, Rectangle me) {
                if (state == 0) {
                    if (right(me) < SWING + 216) { walk(true); return false; }
                    if (!comes.test(l)) return false;
                    state = 1; jump(); walk(true); return false;
                }
                if (++air > 4 && l.player.isOnGround()) return true;
                if (right(me) < raft.getX() + (against ? 14 : 34)) walk(true);
                return false;
            }
        };
        float[] swung = {vine.angle(), 0};
        Step hold = (l, me) -> {
            if (!against) return right(me) >= SWING + 440;
            if (swung[1] < 0 && vine.angle() < Math.toRadians(-30) && raft.getX() > SWING + 330) return true;
            if (right(me) > raft.getX() + 10) walk(false);
            return false;
        };
        Predicate<Level> dry = l -> { float c = hive.cycleTime(); return c > .62f && c < 2.3f; };
        Hero route = script(board, hold, hop(SWING + 440, calm ? SWING + 526 : SWING + 1000), waitFor(l -> !calm || dry.test(l)),
            hop(SWING + 548, SWING + 660), hop(SWING + 690, SWING + 790), walkTo(SWING + 832)); // the leap off the islet follows the landing at once, held to the far floor (D271, #974)
        return (l, me) -> {
            float d = raft.getX() - last[0]; if (d != 0) last[1] = d; last[0] = raft.getX();
            float a = vine.angle() - swung[0]; if (a != 0) swung[1] = a; swung[0] = vine.angle();
            route.act(l, me);
        };
    }

    // -- forest-verge --

    private static final float VERGE = 12032, CLOUD_LO = VERGE + 172, CLOUD_HI = VERGE + 242;

    /** The verge hero: {@code draws} he draws the first stone from outside the swarm's line, {@code hops} he jumps the swarm, {@code calm} he waits for the lance root, {@code second} he draws the second stone from the lip. */
    private Hero vergeHero(Level start, boolean draws, boolean hops, boolean calm, boolean second) {
        Sword sword = new Sword();
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        LanceRoot root = find(start, LanceRoot.class);
        Watch watch = new Watch();
        FallingStone[] stones = new FallingStone[2];
        for (var o : start.objects) if (o instanceof FallingStone s) stones[s.shardBounds().x < VERGE + 500 ? 0 : 1] = s;
        Predicate<Level> away = l -> watch.in(.1f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI) > VERGE + 184;
        Step draw = (l, me) -> {
            if (!draws || stones[0].isSpent()) return true;
            if (!stones[0].shadowVisible()) walk(right(me) < VERGE + 156 || away.test(l));
            else if (right(me) > VERGE + 156) walk(false);
            return false;
        };
        Predicate<Level> opens = l -> { float at = watch.in(.3f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI), land = watch.in(.88f, MosquitoSwarm.SPEED, CLOUD_LO, CLOUD_HI); return at < VERGE + 218 && land < VERGE + 218; };
        Step clear = waitFor(l -> !calm || root.currentPhase() == LanceRoot.Phase.CALM);
        Hero route = script(
            hop(VERGE + 58, VERGE + 90), hop(VERGE + 96, VERGE + 138), // the two steps of the entrance (#974)
            draw, walkTo(VERGE + 164), hops ? hop(VERGE + 164, draws ? VERGE + 272 : VERGE + 1000, opens) : walkTo(VERGE + 272),
            calm ? walkTo(VERGE + 288) : walkTo(VERGE + 272), clear,
            hop(VERGE + 344, VERGE + 440), walkTo(VERGE + 510), hop(VERGE + 676, VERGE + 780, l -> !second || stones[1].isSpent()), walkTo(VERGE + 928));
        return (l, me) -> { watch.see(cloud.position.x); route.act(l, me); sword.answer(l, me); };
    }

    // -- the assertions --

    /** Every start of {@code room} passes in {@code longer}'s setting, the slowest in {@code slowest} s, waits inside the room included; returns the quickest one's seconds. */
    private float everyStart(String room, Function<Level, Hero> hero, boolean longer, float slowest) {
        setLonger(longer);
        Level level = h.room("forest-2", room);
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
        Level level = h.room("forest-2", room);
        int good = 0;
        for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) good++;
        System.out.println("NEW " + room + " wrong answer passes " + good + " of " + SAMPLE + ", last " + ended);
        return good;
    }

    @Sweep
    @Test void screeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(9.47f, everyStart("forest-scree", l -> screeHero(true, true), false, 9.97f), PIN_MARGIN), () -> assertEquals(9.88f, everyStart("forest-scree", l -> screeHero(true, true), true, 10.38f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void screePassesFromStartZero() {
        assertAll(() -> assertEquals(9.47f, startZero("forest-scree", l -> screeHero(true, true), false), PIN_MARGIN),
            () -> assertEquals(9.88f, startZero("forest-scree", l -> screeHero(true, true), true), PIN_MARGIN));
    }

    /** Neither stone may be run under: a hero who stops for the first only, for the second only, or for neither dies at every start. */
    @Test void screesStonesStrikeAheadOfARunner() {
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(false, false)), "no stop at all");
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(true, false)), "a stop for the first stone only");
        assertEquals(0, goodOfSample("forest-scree", l -> screeHero(false, true)), "a stop for the second stone only");
    }

    @Sweep
    @Test void ditchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.40f, everyStart("forest-ditch", l -> ditchHero(l, true, true, true), false, 10.50f), PIN_MARGIN), () -> assertEquals(8.82f, everyStart("forest-ditch", l -> ditchHero(l, true, true, true), true, 10.92f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void ditchPassesFromStartZero() {
        assertAll(() -> assertEquals(8.73f, startZero("forest-ditch", l -> ditchHero(l, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(8.83f, startZero("forest-ditch", l -> ditchHero(l, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theDitchKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ditch", l -> ditchHero(l, false, true, true)), "the gob not hopped"),
            () -> assertEquals(0, goodOfSample("forest-ditch", l -> ditchHero(l, true, false, true)), "the jaws not waited for"),
            () -> { for (int back = 2; back <= 48; back += 2) { float off = TEETH - back; assertEquals(0, goodOfSample("forest-ditch", l -> script(hop(DITCH + 204, DITCH + 264), hop(off, DITCH + 760), walkTo(DITCH + 880))), "the jaws jumped from right edge " + off + ": the pit behind them"); } },
            () -> assertTrue(goodOfSample("forest-ditch", l -> ditchHero(l, true, true, false)) < SAMPLE / 3, "the bat not watched"));
    }

    @Sweep
    @Test void weirIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.40f, everyStart("forest-weir", l -> weirHero(l, true, true), false, 11.43f), PIN_MARGIN), () -> assertEquals(8.82f, everyStart("forest-weir", l -> weirHero(l, true, true), true, 11.85f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void weirPassesFromStartZero() {
        assertAll(() -> assertEquals(8.42f, startZero("forest-weir", l -> weirHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(8.83f, startZero("forest-weir", l -> weirHero(l, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theWeirKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-weir", l -> weirHero(l, true, false)), "no stop for the stone"),
            () -> assertTrue(goodOfSample("forest-weir", l -> weirHero(l, false, true)) < SAMPLE / 4, "a stop for the stone, with no look at the swarm"),
            () -> assertEquals(0, goodOfSample("forest-weir", l -> script(hop(WEIR + 92, WEIR + 116), walkTo(WEIR + 880, level -> shards(level, WEIR, WEIR + 1000)))), "the stone waited out on foot: the swarm crawls on to the one who stands"));
    }

    @Sweep
    @Test void sieveIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(7.33f, everyStart("forest-sieve", l -> sieveHero(l, true, true), false, 12.02f), PIN_MARGIN), () -> assertEquals(7.73f, everyStart("forest-sieve", l -> sieveHero(l, true, true), true, 12.42f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void sievePassesFromStartZero() {
        assertAll(() -> assertEquals(10.00f, startZero("forest-sieve", l -> sieveHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(10.40f, startZero("forest-sieve", l -> sieveHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theSieveKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertTrue(goodOfSample("forest-sieve", l -> sieveHero(l, false, true)) < SAMPLE / 3, "no look at the swarm"),
            () -> assertEquals(0, goodOfSample("forest-sieve", l -> sieveHero(l, true, false)), "no stop at the root"));
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-scree", "forest-ditch", "forest-weir", "forest-sieve", "forest-burrow", "forest-swing", "forest-verge"}) {
            Level level = h.room("forest-2", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }

    @Sweep
    @Test void burrowIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.08f, everyStart("forest-burrow", l -> burrowHero(l, 0, true), false, 13.08f), PIN_MARGIN), () -> assertEquals(13.92f, everyStart("forest-burrow", l -> burrowHero(l, 0, true), true, 13.92f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void burrowPassesFromStartZero() {
        assertAll(() -> assertEquals(13.08f, startZero("forest-burrow", l -> burrowHero(l, 0, true), false), PIN_MARGIN),
            () -> assertEquals(13.92f, startZero("forest-burrow", l -> burrowHero(l, 0, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theBurrowKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> { for (int before = 4; before <= 36; before += 4) { float off = before; assertEquals(0, goodOfSample("forest-burrow", l -> burrowHero(l, off, true)), "the vine jumped from " + off + " px short of it: down on the beetle"); } },
            () -> assertEquals(0, goodOfSample("forest-burrow", l -> burrowHero(l, 0, false)), "the vine tripped and run on"));
    }

    @Sweep
    @Test void swingIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(8.00f, everyStart("forest-swing", l -> swingHero(l, true, true), false, 15.70f), PIN_MARGIN), () -> assertEquals(8.00f, everyStart("forest-swing", l -> swingHero(l, true, true), true, 15.70f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void swingPassesFromStartZero() {
        assertAll(() -> assertEquals(14.65f, startZero("forest-swing", l -> swingHero(l, true, true), false), PIN_MARGIN),
            () -> assertEquals(14.65f, startZero("forest-swing", l -> swingHero(l, true, true), true), PIN_MARGIN));
    }

    @Test void theSwingKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-swing", l -> swingHero(l, false, true)), "the platform ridden standing"),
            () -> assertEquals(0, goodOfSample("forest-swing", l -> swingHero(l, true, false)), "a jump through the rain"));
    }

    @Sweep
    @Test void vergeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.67f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), false, 14.25f), PIN_MARGIN), () -> assertEquals(11.50f, everyStart("forest-verge", l -> vergeHero(l, true, true, true, true), true, 15.08f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void vergePassesFromStartZero() {
        assertAll(() -> assertEquals(12.02f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), false), PIN_MARGIN),
            () -> assertEquals(12.43f, startZero("forest-verge", l -> vergeHero(l, true, true, true, true), true), PIN_MARGIN));
    }

    @Sweep
    @Test void theVergeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, false, true, false, true)), "no stop for the first stone"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, false, true, true)), "the swarm not jumped"),
            () -> assertTrue(goodOfSample("forest-verge", l -> vergeHero(l, true, true, false, true)) < SAMPLE / 3, "no look at the root"),
            () -> assertEquals(0, goodOfSample("forest-verge", l -> vergeHero(l, true, true, true, false)), "no stop for the second stone"));
    }

    /** The seconds of the mastered route from start 0 (no wait at the entrance) in {@code longer}'s setting; it must pass. */
    private float startZero(String room, Function<Level, Hero> hero, boolean longer) {
        setLonger(longer);
        Level level = h.room("forest-2", room);
        level.rangedStock.restore(0);
        int frames = run(level, 0, hero);
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes from start 0, longer=" + longer + ": " + ended);
        System.out.printf(Locale.ROOT, "START0 Forest2NewRoomsTest %s %s %.2f%n", room, longer, frames * STEP);
        return frames * STEP;
    }
}
