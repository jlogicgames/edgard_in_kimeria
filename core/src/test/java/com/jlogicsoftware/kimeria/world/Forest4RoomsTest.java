package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The rooms #958 built in forest-4 (D220 knots). A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die, from every fourth of those starts ({@link #SAMPLE}); running back from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest4RoomsTest {
    private static final float STEP = HeadlessLevelHarness.STEP, LIMIT_SECONDS = 20f, PIN_MARGIN = 0.1f, COLLECTION_LIMIT = 30f; // COLLECTION_LIMIT: the limit of RoomReplayTest for a trip that fetches an item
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
    private static final boolean TMPDBG2 = false, TMPDBG = false, DBG = false, GDBG = false, DBGPASS = false;

    /** D271: the jumps of the last {@link #run}, counted frame by frame. */
    private RouteJumps tracker = new RouteJumps();
    private static final Set<String> FLOOR_TRAPS = Set.of("ThornRoot", "LanceRoot", "LegHold", "Snare");
    private static final Set<String> THREATS = Set.of("Snail", "Hedgehog", "Beetle", "YellowMob", "RedMob", "MosquitoSwarm", "Bat", "Owl", "FallingStone", "HangingHive",
        "Wolf", "Spider", "ThornVine", "Bramble", "Puffball", "RollingTrunk", "Magpie", "FlyingBeetle");

    /** The required jumps and the longest chain beside a threat that {@code jumps} made in {@code room}, read off the map (D271). */
    private int[] jumpFacts(Level level, RouteJumps jumps) {
        TiledMapData map = TiledMapData.load("tiles/forest-4.tmx", h.assets());
        Rectangle bounds = level.currentRoomBounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject o : map.layer("Collisions")) if (!"QuickSand".equals(o.type) && bounds.overlaps(new Rectangle(o.x, o.y, o.width, o.height))) solids.add(new Rectangle(o.x, o.y, o.width, o.height));
        List<Rectangle> traps = RouteJumps.boxes(map.layer("SpawnPoints"), FLOOR_TRAPS, bounds.x, bounds.x + bounds.width), threats = RouteJumps.boxes(map.layer("SpawnPoints"), THREATS, bounds.x, bounds.x + bounds.width);
        return new int[]{jumps.required(solids, traps), jumps.longestChain(solids, traps, threats)};
    }

    /** Frames from setting off to the exit after {@code delay} frames at the entrance, or -1 for a death or a stuck hero. */
    /** The required jumps and the longest chain of the last {@link #everyStart}'s first start, for the cards' literal assertions (D271). */
    private int[] lastFacts = {0, 0};
    private int curDelay;
    private int run(Level level, int delay, Function<Level, Hero> hero) {
        curDelay = delay;
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) { level.update(STEP); if (dead(level)) { ended = "at the entrance"; return -1; } }
        Hero script = hero.apply(level);
        tracker = new RouteJumps();
        for (int f = 1; f <= RUN_FRAMES; f++) {
            h.held.clear(); h.pressed.clear();
            script.act(level, level.player.hitboxBounds());
            level.update(STEP);
            tracker.observe(level.player);
            if (TMPDBG && delay == 0 && f >= 600 && f < 1500 && f % 20 == 0) { Bat bt = find(level, Bat.class); Owl ow = find(level, Owl.class); System.out.println("NEW  f" + f + " bat " + (int) (bt.getX() - level.currentRoomBounds().x) + " y " + (int) bt.getY() + " me " + (int) (right(level.player.hitboxBounds()) - level.currentRoomBounds().x) + " owl " + ow.state()); }
            if (DBG && delay == 0 && f >= 440 && f < 560 && f % 4 == 0) { Owl ow = find(level, Owl.class); Bat bt = find(level, Bat.class); System.out.print("bat " + (int) bt.getY() + " " + (int) bt.getX() + " "); System.out.println("DBG f" + f + " right " + (int) (right(level.player.hitboxBounds()) - level.currentRoomBounds().x) + " feet " + (int) feet(level.player.hitboxBounds()) + " owl " + ow.state() + " " + ow.stateClock()); }
            Rectangle me = level.player.hitboxBounds();
            ended = String.format(Locale.ROOT, "%s right %.0f feet %.0f frame %d", dead(level) ? "dead" : "alive", right(me) - level.currentRoomBounds().x, feet(me), f);
            if (dead(level)) { for (var o : level.objects) { if (o instanceof Owl ow) ended += " owl " + ow.state() + " " + ow.stateClock(); if (o instanceof Snail sn) ended += " snail " + (int) (sn.getX() - level.currentRoomBounds().x) + (sn.isDefeated() ? " dead" : ""); if (o instanceof MosquitoSwarm m) ended += " swarm " + (int) (m.getX() - level.currentRoomBounds().x) + "," + (int) m.position.y; } return -1; }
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

    // -- the owl: the hero moves in the dark and stands still while the eyes are open (D250) --

    private static Method owlSees, owlInRange;
    static {
        try {
            owlSees = Owl.class.getDeclaredMethod("sees"); owlSees.setAccessible(true);
            owlInRange = Owl.class.getDeclaredMethod("inRange"); owlInRange.setAccessible(true);
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    private static boolean flag(Method m, Owl o) { try { return (Boolean) m.invoke(o); } catch (ReflectiveOperationException e) { throw new AssertionError(e); } }

    /** Seconds the owl still leaves free to move: the rest of its shut eyes and of the lifting lids; 0 while it is open or diving. */
    private static float freeTime(Owl o) {
        return switch (o.state()) {
            case SHUT -> Owl.SHUT_SECONDS - o.stateClock() + o.warningTotal();
            case LIDS -> o.warningTotal() - o.stateClock();
            default -> 0f;
        };
    }

    /** Free seconds of the owls in range of the hero ({@code seen} only those that see him now); 99 with none. */
    private static float window(Level l, boolean seen) {
        float w = 99;
        for (var o : l.objects) if (o instanceof Owl owl && !owl.isDefeated() && flag(owlInRange, owl) && (!seen || flag(owlSees, owl))) w = Math.min(w, freeTime(owl));
        return w;
    }

    /** The hero stands still: an owl that sees him will have its eyes open before {@code need} seconds are out. */
    private static Predicate<Level> still(boolean look, float need) { return l -> look && window(l, true) < need; }

    /** A hop may begin: no owl in range has its eyes open within {@code need} seconds, seen or not. */
    private static Predicate<Level> dark(boolean look, float need) { return l -> !look || window(l, false) >= need; }

    private static final float HOP = 1.5f, STEP_MARGIN = .12f;

    /** Walks to {@code rightEdge}, jumping a close gob and swinging at a snail in reach, standing while {@code halt} says so. */
    private Step pastSnail(Snail snail, float rightEdge, Predicate<Level> halt) {
        boolean[] swinging = {false};
        return (l, me) -> {
            if (right(me) >= rightEdge && (snail == null || snail.isDefeated())) return true;
            if (halt.test(l)) { swinging[0] = false; return false; }
            swinging[0] = ScriptedAnswers.walkRight(l, snail, null, swinging[0], h.held, h.pressed);
            return false;
        };
    }

    /** Stands until a stone that strikes ahead has landed, then done. */
    private Step afterStone(float from, float to) { return (l, me) -> { for (var o : l.objects) if (o instanceof FallingStone s && s.ahead() && !s.isSpent()) return false; return true; }; }

    // -- forest-hush --

    private Hero hushHero(Level start, boolean look, boolean stone) {
        float B = start.currentRoomBounds().x;
        Snail snail = find(start, Snail.class);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1200);
        Owl owl = find(start, Owl.class);
        // outside its sight he waits while the eyes are not shut: stepping into the range with them open is a dive
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 130 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        Hero route = script(walkTo(B + 254, gate), hop(B + 254, B + 290, dark(look, HOP)), walkTo(B + 462, halt), hop(B + 462, B + 550, dark(look, HOP)),
            pastSnail(snail, B + 718, halt), hop(B + 720, B + 745), hop(B + 772, B + 794), hop(B + 820, B + 842),
            walkTo(B + 920, l -> halt.test(l) || stone && shardHalt.test(l)), waitFor(l -> !stone || find(l, FallingStone.class).isSpent()), hop(B + 1032, B + 1080), walkTo(B + 1180));
        return (l, me) -> { route.act(l, me); if (right(me) > B + 950) sword.answer(l, me); };
    }

    @Sweep
    @Test void hushIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.98f, everyStart("forest-hush", l -> hushHero(l, true, true), false, 18.23f, 6, 3), PIN_MARGIN),
            () -> assertEquals(15.40f, everyStart("forest-hush", l -> hushHero(l, true, true), true, 19.05f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "hush: required jumps"),
            () -> assertEquals(3, lastFacts[1], "hush: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void hushPassesFromStartZero() {
        assertAll(() -> assertEquals(17.87f, startZero("forest-hush", l -> hushHero(l, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(15.40f, startZero("forest-hush", l -> hushHero(l, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Test void hushKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-hush", l -> hushHero(l, false, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-hush", l -> hushHero(l, true, false)), "walked on under the leading stone"));
    }

    // -- forest-eaves --

    private Hero eavesHero(Level start, boolean look, boolean batWatch) {
        float B = start.currentRoomBounds().x;
        Sword sword = new Sword();
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch(), sink = new Watch();
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1200), swarmLow = l -> sink.in(.6f, MosquitoSwarm.SPEED, 200, 284) > 236 || sink.in(.2f, MosquitoSwarm.SPEED, 200, 284) > 236;
        Predicate<Level> clearBat = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 880, B + 928); if (x > B + 920) return false; } return true; };
        Owl owl = find(start, Owl.class);
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;   // whether in its range or not
        Predicate<Level> before = l -> look && right(l.player.hitboxBounds()) > B + 60 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 2 && freeTime(owl) < .25f;
        Hero route = script(walkTo(B + 336, l -> halt.test(l) || before.test(l)), hop(B + 336, B + 436, free.apply(1.9f)), hop(B + 440, B + 540),
            walkTo(B + 644, l -> halt.test(l) || right(l.player.hitboxBounds()) >= B + 532 && right(l.player.hitboxBounds()) < B + 575 && swarmLow.test(l)),
            hop(B + 644, B + 700), hop(B + 706, B + 770),
            hop(B + 780, B + 850), walkTo(B + 868), batWatch ? hop(B + 870, B + 950, clearBat) : walkTo(B + 950), hop(B + 966, B + 1030),
            walkTo(B + 1096, l -> halt.test(l) || shardHalt.test(l)), waitFor(l -> find(l, FallingStone.class).isSpent()), walkTo(B + 1170));
        return (l, me) -> { watch.see(flyer.getX()); sink.see(cloud.position.y); route.act(l, me); if (right(me) > B + 1000) sword.answer(l, me); };
    }

    @Sweep
    @Test void eavesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.70f, everyStart("forest-eaves", l -> eavesHero(l, true, true), false, 19.60f, 6, 3), PIN_MARGIN),
            () -> assertEquals(12.92f, everyStart("forest-eaves", l -> eavesHero(l, true, true), true, 19.80f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "eaves: required jumps"),
            () -> assertEquals(3, lastFacts[1], "eaves: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void eavesPassesFromStartZero() {
        assertAll(() -> assertEquals(13.42f, startZero("forest-eaves", l -> eavesHero(l, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.83f, startZero("forest-eaves", l -> eavesHero(l, true, true), true, 6, 3), PIN_MARGIN));
    }

    // -- forest-noose --

    /** The noose hero: {@code hive} waits for the hive's calm before the pit, {@code jaws} stands for the jaws to shut, {@code batWatch} lands clear of the bat. */
    private Hero nooseHero(Level start, boolean hive, boolean jaws, boolean batWatch) {
        float B = start.currentRoomBounds().x;
        HangingHive nest = find(start, HangingHive.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        List<LegHold> holds = new ArrayList<>();
        for (var o : start.objects) if (o instanceof LegHold t) holds.add(t);
        Predicate<Level> calm = l -> { float c = nest.cycleTime(); return nest.currentPhase() == HangingHive.Phase.CALM && c < nest.period() - nest.curtainSeconds() - nest.warningSeconds() - 1.5f; };
        Predicate<Level> clear = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 1000, B + 1064); if (x > B + 1022 && x < B + 1062) return false; } return true; };
        Hero route = script(hop(B + 194, B + 256), walkTo(B + 394), hop(B + 396, B + 470, calm), hive ? hop(B + 478, B + 534) : walkTo(B + 534), hop(B + 536, B + 600), hop(B + 612, B + 642),
            walkTo(B + 672), waitFor(l -> !jaws || holds.get(0).phase() == LegHold.Phase.SHUT), walkTo(B + 722),
            hop(B + 746, B + 800), walkTo(B + 822), waitFor(l -> !jaws || holds.get(1).phase() == LegHold.Phase.SHUT), walkTo(B + 872),
            walkTo(B + 992), batWatch ? hop(B + 994, B + 1060, clear) : walkTo(B + 1060), hop(B + 1068, B + 1146), walkTo(B + 1220));
        return (l, me) -> { watch.see(flyer.getX()); route.act(l, me); };
    }

    @Sweep
    @Test void nooseIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.35f, everyStart("forest-noose", l -> nooseHero(l, true, true, true), false, 18.20f, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.18f, everyStart("forest-noose", l -> nooseHero(l, true, true, true), true, 19.10f, 7, 4), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "noose: required jumps"),
            () -> assertEquals(4, lastFacts[1], "noose: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void noosePassesFromStartZero() {
        assertAll(() -> assertEquals(14.25f, startZero("forest-noose", l -> nooseHero(l, true, true, true), false, 7, 4), PIN_MARGIN),
            () -> assertEquals(14.58f, startZero("forest-noose", l -> nooseHero(l, true, true, true), true, 7, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void nooseKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-noose", l -> nooseHero(l, false, true, true)), "walked into the snare under the hive"),
            () -> assertEquals(0, goodOfSample("forest-noose", l -> nooseHero(l, true, false, true)), "no wait for the jaws"),
            () -> assertEquals(0, goodOfSample("forest-noose", l -> nooseHero(l, true, true, false)), "no look at the bat"));
    }

    @Test void eavesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-eaves", l -> eavesHero(l, false, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-eaves", l -> eavesHero(l, true, false)), "walked into the low bat"));
    }

    // -- forest-pebble --

    /** The pebble hero: {@code look} he moves only in the owl's dark, {@code wait} he waits for the leading stone to land, {@code edge} he stands under the plain stone beside its shards. */
    private Hero pebbleHero(Level start, boolean look, boolean wait, boolean edge) {
        float B = start.currentRoomBounds().x;
        Owl owl = find(start, Owl.class);
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;
        // stairs outside the sight; the pit, two stones and a root in two spells; the step and the leading stone beyond it
        return script(walkTo(B + 186), hop(B + 186, B + 216), hop(B + 220, B + 250), waitFor(free.apply(2.75f)), hop(B + 252, B + 338), walkTo(B + 530),
            waitFor(free.apply(2.65f)), walkTo(B + 622), hop(B + 622, B + 736), hop(B + 754, wait ? B + 790 : B + 1000), edge ? standAt(B + 862, 70) : walkTo(B + 828),
            waitFor(l -> !wait || leading.isSpent()), walkTo(B + 962), hop(B + 962, B + 1050), walkTo(B + 1090));
    }

    @Sweep
    @Test void pebbleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.80f, everyStart("forest-pebble", l -> pebbleHero(l, true, true, false), false, 15.78f, 6, 3), PIN_MARGIN),
            () -> assertEquals(12.20f, everyStart("forest-pebble", l -> pebbleHero(l, true, true, false), true, 16.58f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "pebble: required jumps"),
            () -> assertEquals(3, lastFacts[1], "pebble: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void pebblePassesFromStartZero() {
        assertAll(() -> assertEquals(12.98f, startZero("forest-pebble", l -> pebbleHero(l, true, true, false), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.18f, startZero("forest-pebble", l -> pebbleHero(l, true, true, false), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void pebbleKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-pebble", l -> pebbleHero(l, false, true, false)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-pebble", l -> pebbleHero(l, true, false, false)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-pebble", l -> pebbleHero(l, true, true, true)), "stood under the plain stone beside the shards"));
    }

    /** Walks to {@code rightEdge}, then stands there for {@code frames}. */
    private Step standAt(float rightEdge, int frames) {
        int[] n = {0};
        return (l, me) -> { if (right(me) < rightEdge) { walk(true); return false; } return ++n[0] > frames; };
    }

    // -- forest-roots --

    /** True while a lance root is calm and stays so for {@code spare} more seconds. */
    private static boolean calm(LanceRoot root, float spare) { return root.currentPhase() == EmberFissure.Phase.CALM && root.cycleTime() < root.period() - root.jetSeconds() - root.warningSeconds() - spare; }

    /** The roots hero: {@code look} the owl, {@code lance} he waits for the lance roots, {@code draw} he draws the beetle, {@code batWatch} he looks at the bat. */
    private Hero rootsHero(Level start, boolean look, boolean lance, boolean draw, boolean batWatch) { return rootsHero(start, look, lance, draw, batWatch, 0); }

    /** As above; without the look at the bat he jumps the pit {@code lag} frames after he stands at its edge. */
    private Hero rootsHero(Level start, boolean look, boolean lance, boolean draw, boolean batWatch, int lag) { return rootsHero(start, look, lance, draw, batWatch, lag, false); }

    private Hero rootsHero(Level start, boolean look, boolean lance, boolean draw, boolean batWatch, int lag, boolean mushroom) {
        float B = start.currentRoomBounds().x;
        Owl owl = find(start, Owl.class);
        List<LanceRoot> roots = new ArrayList<>();
        for (var o : start.objects) if (o instanceof LanceRoot r) roots.add(r);
        Beetle bug = find(start, Beetle.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Function<Float, Predicate<Level>> free = need -> l -> !look || freeTime(owl) >= need;
                Predicate<Level> second = l -> lance && !calm(roots.get(0), .6f) && right(l.player.hitboxBounds()) > B + 700 && right(l.player.hitboxBounds()) < B + 746;
        int[] lagged = {0};
        Predicate<Level> clear = l -> { if (!batWatch) return ++lagged[0] > lag; for (float t = .25f; t <= .55f; t += .05f) if (watch.in(t, 50, 190, 290) < 262) return false; return true; };
        Step drawIt = (l, me) -> {
            if (!draw || bug.isRemoved() || bug.isDefeated()) return true;
            if (bug.isCommitted()) { if (right(me) > B + 776) walk(false); }
            else if (right(me) < B + 816) walk(true);
            return false;
        };
        List<Step> steps = new ArrayList<>(List.of(walkTo(B + 148), waitFor(free.apply(2.5f)), hop(B + 196, B + 262), walkTo(B + 412), waitFor(free.apply(2.5f)),
            hop(B + 412, B + 500), hop(B + 504, B + 592), hop(B + 594, B + 690)));
        if (mushroom) {
            // up the tower: back left onto the log, then right onto the two shelves; the Mushroom lies on the upper one
            steps.add(climbLeft(B + 696));
            steps.add(hop(B + 696, B + 752));
            steps.add(hop(B + 772, B + 840));
            steps.add(waitFor(l -> false));
        } else steps.addAll(List.of(walkTo(B + 748, second), drawIt, walkTo(B + 780, second), walkTo(B + 876), hop(B + 876, B + 960, clear), walkTo(B + 1012), hop(B + 1012, B + 1090), walkTo(B + 1150)));
        Hero route = script(steps.toArray(new Step[0]));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    /** On the floor: jumps up and left until the right edge is at {@code rightEdge}, then lands; done on landing. */
    private Step climbLeft(float rightEdge) {
        int[] state = {0, 0};
        return (l, me) -> {
            if (state[0] == 0) { if (!l.player.isOnGround()) return false; if (right(me) <= rightEdge) return true; jump(); walk(false); state[0] = 1; return false; }
            if (++state[1] > 3 && l.player.isOnGround()) return true;
            if (right(me) > rightEdge) walk(false);
            return false;
        };
    }

    /** D26: the Mushroom on the upper shelf is reached from the floor by the log and the two shelves, from every start tried. */
    @Test void rootsMushroomIsReachable() {
        Level level = h.room("forest-4", "forest-roots");
        Collectable mush = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.MUSHROOM) mush = c;
        assertNotNull(mush, "the Mushroom is in the room");
        for (int d = 0; d < 1200; d += 75) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            Collectable item = null;
            for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.MUSHROOM) item = c;
            h.held.clear(); h.pressed.clear();
            for (int f = 0; f < d; f++) level.update(STEP);
            Hero script = rootsHero(level, true, true, true, true, 0, true);
            boolean got = false;
            int taken = 0;
            for (int f = 0; f < RUN_FRAMES && !got && !dead(level); f++) {
                h.held.clear(); h.pressed.clear();
                script.act(level, level.player.hitboxBounds());
                level.update(STEP);
                got = item.isCollected();
                if (got) taken = f;
            }
            assertTrue(taken * STEP <= COLLECTION_LIMIT, "the Mushroom is taken within the collection limit (L4, as RoomReplayTest's limit): " + taken * STEP + " s from start " + d);
            Rectangle at = level.player.hitboxBounds();
            assertTrue(got && !dead(level), "the Mushroom is reached from start " + d + ": dead " + dead(level) + " right " + (int) (right(at) - level.currentRoomBounds().x) + " feet " + (int) feet(at));
        }
    }

    @Sweep
    @Test void rootsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.25f, everyStart("forest-roots", l -> rootsHero(l, true, true, true, true), false, 16.27f, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.25f, everyStart("forest-roots", l -> rootsHero(l, true, true, true, true), true, 19.70f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "roots: required jumps"),
            () -> assertEquals(3, lastFacts[1], "roots: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void rootsPassesFromStartZero() {
        assertAll(() -> assertEquals(15.70f, startZero("forest-roots", l -> rootsHero(l, true, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(19.70f, startZero("forest-roots", l -> rootsHero(l, true, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void rootsKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-roots", l -> rootsHero(l, false, true, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-roots", l -> rootsHero(l, true, true, false, true)), "past the beetle undrawn"),
            () -> { int passes = 0; for (int lag = 0; lag < 240; lag += 20) { int at = lag; passes += goodOfSample("forest-roots", l -> rootsHero(l, true, true, true, false, at)); } System.out.println("NEW forest-roots bat unseen passes " + passes + " of " + 12 * SAMPLE); assertTrue(passes < 12 * SAMPLE * 3 / 4, "no look at the bat: it kills about half of the jumps, it passes " + passes); });
    }


    // -- forest-gorge --

    /**
     * The gorge hero: {@code vineWatch} he walks on the running platform so that the swinging vine never touches him, {@code batWatch} he leaves the log when the bat is low, {@code tower} he climbs on to the shelf for the Bat instead of going on.
     */
    private Hero gorgeHero(Level start, boolean vineWatch, boolean batWatch, boolean tower) {
        float B = start.currentRoomBounds().x;
        Escalator raft = start.escalators.get(0);
        ThornVine vine = find(start, ThornVine.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        float[] last = {raft.getX(), 0};
        int[] st = {0, 0};
        Predicate<Level> halt = l -> false;
        Predicate<Level> go = l -> true;
        Predicate<Level> early = l -> { if (!batWatch) return true; for (float t = .65f; t <= .95f; t += .05f) if (watch.in(t, 50, 142, 242) < 214) return false; return true; };
        // the platform: board at the bank's edge as it comes back, ride it, walk so that the vine's tip never meets the head, leave at the far end
        Step ride = (l, me) -> {
            float rx = raft.getX() - B;
            switch (st[0]) {
                case 0 -> {
                    if (right(me) < B + 264) { walk(true); return false; }
                    if (last[1] < 0 && rx < 300) { st[0] = 1; st[1] = 0; jump(); walk(true); }
                    return false;
                }
                case 1 -> {
                    if (++st[1] > 3 && l.player.isOnGround()) st[0] = 2;
                    else if (right(me) < raft.getX() + 24) walk(true);
                    return false;
                }
                case 2 -> {
                    if (rx >= 364 && right(me) >= raft.getX() + 52) { st[0] = 3; st[1] = 0; jump(); walk(true); return false; }
                    int key = vineWatch ? vineKey(raft, vine, me) : 0;
                    if (key > 0 && right(me) >= raft.getX() + 52) key = 0;
                    if (key > 0) walk(true); else if (key < 0) walk(false);
                    return false;
                }
                default -> {
                    if (++st[1] > 3 && l.player.isOnGround()) return true;
                    if (right(me) < B + 488) walk(true);
                    return false;
                }
            }
        };
        Step toBank = (l, me) -> { boolean done = ride.act(l, me); if (done) st[0] = 4; return done; };
        List<Step> steps = new ArrayList<>(List.of(toBank, hop(B + 504, B + 534, go), hop(B + 552, B + 582, go), hop(B + 600, B + 630, go)));
        if (tower) {
            steps.addAll(List.of(walkTo(B + 680, halt), hop(B + 680, B + 714, go), hop(B + 724, B + 768, go), waitFor(l -> false)));
        } else {
            steps.addAll(List.of(walkTo(B + 778, halt), hop(B + 778, B + 818, early), hop(B + 826, B + 928), walkTo(B + 1010), hop(B + 1010, B + 1090), walkTo(B + 1150)));
        }
        Hero route = script(steps.toArray(new Step[0]));
        int[] fr = {0};
        return (l, me) -> { float d = raft.getX() - last[0]; if (d != 0) last[1] = d; last[0] = raft.getX(); watch.see(flyer.getY()); route.act(l, me);
            if (GDBG && curDelay == 123 && ++fr[0] > 135 && fr[0] < 156) System.out.println("GD f" + fr[0] + " st " + st[0] + " raft " + (int) (raft.getX() - B) + " hero " + (int) (me.x - B) + " " + (int) feet(me) + " ang " + vine.angle() * 57.3f + " rv " + raft.riderVelocityX() + " w " + me.width); };
    }

    /** Which way the hero walks on the platform: 1 right, 0 stand, -1 left; the first of these that keeps the vine's tip off him for the next 0.4 s. */
    private int vineKey(Escalator raft, ThornVine vine, Rectangle me) {
        float v = raft.riderVelocityX();
        for (int key : new int[]{1, 0, -1}) {
            boolean safe = true;
            for (int k = 0; k <= 40 && safe; k++) {
                float t = k / 60f, x = me.x + (v + key * Player.MOVE_SPEED) * t, rel = x - (raft.getX() + v * t);
                if (rel < 0) x -= rel; else if (rel > 50) x -= rel - 50;   // he stops at the plank's ends
                if (vine.lethalAt(vine.angleAt(vine.elapsed() + t), new Rectangle(x, me.y, me.width, me.height))) safe = false;
            }
            if (safe) return key;
        }
        return 0;
    }

    @Sweep
    @Test void gorgeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.40f, everyStart("forest-gorge", l -> gorgeHero(l, true, true, false), false, 19.05f, 8, 4), PIN_MARGIN),
            () -> assertEquals(14.40f, everyStart("forest-gorge", l -> gorgeHero(l, true, true, false), true, 19.05f, 8, 4), PIN_MARGIN),
            () -> assertEquals(8, lastFacts[0], "gorge: required jumps"),
            () -> assertEquals(4, lastFacts[1], "gorge: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void gorgePassesFromStartZero() {
        assertAll(() -> assertEquals(16.65f, startZero("forest-gorge", l -> gorgeHero(l, true, true, false), false, 8, 4), PIN_MARGIN),
            () -> assertEquals(16.65f, startZero("forest-gorge", l -> gorgeHero(l, true, true, false), true, 8, 4), PIN_MARGIN));
    }

    @Test void gorgeKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-gorge", l -> gorgeHero(l, false, true, false)), "rode the platform standing under the vine"),
            () -> { int good = goodOfSample("forest-gorge", l -> gorgeHero(l, true, false, false)); assertTrue(good < SAMPLE * 2 / 5, "no look at the bat: a rhythm obstacle that kills about two starts in three, it passes " + good + " of " + SAMPLE); });
    }

    /** D26: the Bat on the shelf is reached from the floor by the rotten log and the shelf, from every start tried. */
    @Test void gorgeBatIsReachable() {
        Level level = h.room("forest-4", "forest-gorge");
        for (int d = 0; d < 1200; d += 75) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            Collectable item = null;
            for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.BAT) item = c;
            assertNotNull(item, "the Bat is in the room");
            h.held.clear(); h.pressed.clear();
            for (int f = 0; f < d; f++) level.update(STEP);
            Hero script = gorgeHero(level, true, true, true);
            boolean got = false;
            int taken = 0;
            for (int f = 0; f < RUN_FRAMES && !got && !dead(level); f++) {
                h.held.clear(); h.pressed.clear();
                script.act(level, level.player.hitboxBounds());
                level.update(STEP);
                got = item.isCollected();
                if (got) taken = f;
            }
            assertTrue(taken * STEP <= COLLECTION_LIMIT, "the Bat is taken within the collection limit (L4): " + taken * STEP + " s from start " + d);
            Rectangle at = level.player.hitboxBounds();
            assertTrue(got && !dead(level), "the Bat is reached from start " + d + ": dead " + dead(level) + " right " + (int) (right(at) - level.currentRoomBounds().x) + " feet " + (int) feet(at));
        }
    }


    /** Kills a snail that sits ahead and fires at him: hops a gob only while the snail is 96 px or more away (a closer hop would carry him over it), steps in during the reload, one swing in reach; then walks to {@code rightEdge}. */
    private Step killSnail(Snail snail, float rightEdge) {
        boolean[] swinging = {false};
        return (l, me) -> {
            if (snail.isDefeated()) { if (right(me) >= rightEdge) return true; walk(true); return false; }
            float gap = snail.hitboxBounds().x - right(me);
            boolean reach = ScriptedAnswers.snailInReach(l, snail);
            if (reach) { if (!swinging[0]) h.pressed.add(Input.Keys.K); swinging[0] = true; return false; }
            swinging[0] = false;
            if (ScriptedAnswers.gobClose(l, snail) && gap >= 96) { jump(); walk(true); return false; }
            boolean far = gap > 140, reloading = snail.state() == Snail.State.RELOAD && snail.reloadLeft() > (gap - 16) / 98f + .25f;
            if (!l.player.isOnGround()) { if (gap > 30) walk(true); return false; }
            if (far || reloading) walk(true);
            return false;
        };
    }

    // -- forest-midges --

    /** The midges hero: {@code sinkWatch} he jumps the first loop only while the sinking swarm is low, {@code sweepWatch} he lands clear of the low swarm, {@code loops} he jumps the loops (else he walks into them). */
    private Hero midgesHero(Level start, boolean sinkWatch, boolean sweepWatch, boolean loops) { return midgesHero(start, sinkWatch, sweepWatch, loops, true); }

    /** As above; without {@code sweepJump} he walks into the low swarm. */
    private Hero midgesHero(Level start, boolean sinkWatch, boolean sweepWatch, boolean loops, boolean sweepJump) { return midgesHero(start, sinkWatch, sweepWatch, loops, sweepJump, true); }

    /** As above; without {@code jaws} he does not wait for the jaws to shut. */
    private Hero midgesHero(Level start, boolean sinkWatch, boolean sweepWatch, boolean loops, boolean sweepJump, boolean jaws) {
        float B = start.currentRoomBounds().x;
        List<MosquitoSwarm> swarms = new ArrayList<>();
        for (var o : start.objects) if (o instanceof MosquitoSwarm m) swarms.add(m);
        MosquitoSwarm sinking = swarms.get(0), sweeping = swarms.get(1);
        Snail snail = find(start, Snail.class);
        Watch sink = new Watch(), sweep = new Watch();
        Predicate<Level> low = l -> { if (!sinkWatch) return true; for (float t = .25f; t <= .75f; t += .05f) if (sink.in(t, MosquitoSwarm.SPEED, 184, 256) < 232) return false; return true; };
        Predicate<Level> clear = l -> { if (!sweepWatch) return true; for (float t = .6f; t <= 1.0f; t += .05f) if (sweep.in(t, MosquitoSwarm.SPEED, B + 820, B + 836) > B + 838) return false; return true; };
        LegHold jawsAt = find(start, LegHold.class);
        Hero route = script(walkTo(B + 92), hop(B + 92, B + 182), walkTo(B + 262), loops ? hop(B + 262, B + 352, low) : walkTo(B + 330), hop(B + 356, B + 446), loops ? hop(B + 448, B + 538) : walkTo(B + 538),
            killSnail(snail, B + 770), sweepJump ? hop(B + 806, B + 896, clear) : walkTo(B + 896), walkTo(B + 940), loops ? hop(B + 940, B + 1030) : walkTo(B + 1030), walkTo(B + 1084), hop(B + 1084, B + 1170),
            walkTo(B + 1204), waitFor(l -> !jaws || jawsAt.phase() == LegHold.Phase.SHUT), walkTo(B + 1285));
        return (l, me) -> { sink.see(sinking.position.y); sweep.see(sweeping.position.x); route.act(l, me); };
    }

    @Sweep
    @Test void midgesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-midges", l -> midgesHero(l, true, true, false)), "walked into the loops (the first under the sinking swarm)"),
            () -> assertEquals(0, goodOfSample("forest-midges", l -> midgesHero(l, true, true, true, false)), "walked into the low swarm"),
            () -> assertEquals(0, goodOfSample("forest-midges", l -> midgesHero(l, true, true, true, true, false)), "no wait for the jaws"),
            () -> { int good = goodOfSample("forest-midges", l -> midgesHero(l, false, true, true)); assertTrue(good < SAMPLE * 3 / 4, "no look at the sinking swarm: it passes " + good + " of " + SAMPLE); });
    }

    @Sweep
    @Test void midgesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.77f, everyStart("forest-midges", l -> midgesHero(l, true, true, true), false, 17.07f, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.60f, everyStart("forest-midges", l -> midgesHero(l, true, true, true), true, 17.90f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "midges: required jumps"),
            () -> assertEquals(3, lastFacts[1], "midges: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void midgesPassesFromStartZero() {
        assertAll(() -> assertEquals(12.77f, startZero("forest-midges", l -> midgesHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.60f, startZero("forest-midges", l -> midgesHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    // -- forest-warren --

    /** Walks to {@code stand} (right edge), waits until the hedgehog has just unrolled, goes up to it and strikes it once; done when it lies. */
    private Step strikeSoft(Hedgehog pig, float stand) {
        boolean[] go = {false, false};
        return (l, me) -> {
            if (pig.isDefeated()) return true;
            float gap = pig.hitboxBounds().x - right(me);
            if (right(me) < stand) { walk(true); return false; }
            if (!go[0]) { go[0] = pig.state() == Hedgehog.State.UNROLL || pig.state() == Hedgehog.State.SNIFF; return false; }
            if (gap > 14) { walk(true); return false; }
            if (!go[1]) { h.pressed.add(Input.Keys.K); go[1] = true; }
            return false;
        };
    }

    /** The warren hero: {@code jaws} waits for the leg-hold to shut, {@code strike} strikes the hedgehogs soft (else walks on), {@code shardWait} waits for the leading stone. */
    private Hero warrenHero(Level start, boolean jaws, boolean strike, boolean shardWait) { return warrenHero(start, jaws, strike, shardWait, false); }

    /** As above; {@code stand} he stands under the flying beetle after the pit instead of walking on. */
    private Hero warrenHero(Level start, boolean jaws, boolean strike, boolean shardWait, boolean stand) {
        float B = start.currentRoomBounds().x;
        LegHold hold = find(start, LegHold.class);
        List<Hedgehog> pigs = new ArrayList<>();
        for (var o : start.objects) if (o instanceof Hedgehog g) pigs.add(g);
        Predicate<Level> shardHalt = l -> shardWait && shards(l, B, B + 1250);
        Hero route = script(hop(B + 66, B + 156), hop(B + 166, B + 250), walkTo(B + 272), waitFor(l -> !jaws || hold.phase() == LegHold.Phase.SHUT), walkTo(B + 345),
            strike ? strikeSoft(pigs.get(0), B + 412) : walkTo(B + 520), walkTo(B + 540), hop(B + 544, B + 634), stand ? standAt(B + 632, 420) : (l, me) -> true, hop(B + 636, B + 730), hop(B + 734, B + 806),
            strike ? strikeSoft(pigs.get(1), B + 862) : walkTo(B + 990), walkTo(B + 1146, shardHalt), waitFor(l -> !shardWait || find(l, FallingStone.class).isSpent()),
            hop(B + 1148, B + 1238), walkTo(B + 1280));
        return route;
    }

    @Sweep
    @Test void warrenKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, false, true, true)), "no wait for the jaws"),
            () -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, true, false, true)), "walked on into the hedgehogs"),
            () -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, true, true, false)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, true, true, true, true)), "stood under the flying beetle"));
    }

    @Sweep
    @Test void warrenIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.50f, everyStart("forest-warren", l -> warrenHero(l, true, true, true), false, 16.18f, 6, 3), PIN_MARGIN),
            () -> assertEquals(17.17f, everyStart("forest-warren", l -> warrenHero(l, true, true, true), true, 17.18f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "warren: required jumps"),
            () -> assertEquals(3, lastFacts[1], "warren: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void warrenPassesFromStartZero() {
        assertAll(() -> assertEquals(15.52f, startZero("forest-warren", l -> warrenHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(17.18f, startZero("forest-warren", l -> warrenHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }


    // -- forest-pack --

    /** Stands at {@code stand} (right edge) until the wolf commits, jumps its lunge on the spot (it runs under him into the stump behind) and lands on its back while it recovers (D165); done when it lies. */
    private Step stompWolf(Wolf wolf, float stand, boolean dodge) {
        return (l, me) -> {
            if (wolf.isDefeated()) return true;
            if (l.player.isOnGround() && right(me) < stand) { walk(true); return false; }
            if (dodge && l.player.isOnGround() && wolf.state() == Wolf.State.WINDUP) jump();
            return false;
        };
    }

    /** The pack hero: {@code dodge} he jumps the wolf's lunge by the stump, {@code wait} he stops for the leading stone, {@code loop} he jumps the loops. */
    private Hero packHero(Level start, boolean dodge, boolean wait, boolean loop) { return packHero(start, dodge, wait, loop, false); }

    /** As above; {@code run} he never stops for the wolf and runs on past it. */
    private Hero packHero(Level start, boolean dodge, boolean wait, boolean loop, boolean run) {
        float B = start.currentRoomBounds().x;
        Wolf wolf = find(start, Wolf.class);
        Sword sword = new Sword();
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Hero route = script(loop ? hop(B + 122, B + 200) : walkTo(B + 210), hop(B + 212, B + 296), run ? walkTo(B + 330) : stompWolf(wolf, B + 296, dodge),
            walkTo(B + 460), waitFor(l -> !wait || leading.isSpent()), walkTo(B + 600),
            walkTo(B + 742), hop(B + 744, B + 770), hop(B + 790, B + 818), hop(B + 838, B + 864), hop(B + 886, B + 912), walkTo(B + 930), walkTo(B + 970));
        return (l, me) -> { route.act(l, me); if (right(me) > B + 790) sword.answer(l, me); };
    }

    @Sweep
    @Test void packIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.35f, everyStart("forest-pack", l -> packHero(l, true, true, true), false, 17.85f, 6, 4), PIN_MARGIN),
            () -> assertEquals(12.77f, everyStart("forest-pack", l -> packHero(l, true, true, true), true, 18.27f, 6, 4), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "pack: required jumps"),
            () -> assertEquals(4, lastFacts[1], "pack: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void packPassesFromStartZero() {
        assertAll(() -> assertEquals(12.50f, startZero("forest-pack", l -> packHero(l, true, true, true), false, 6, 4), PIN_MARGIN),
            () -> assertEquals(12.92f, startZero("forest-pack", l -> packHero(l, true, true, true), true, 6, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void packKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, false, true, true)), "stood and did not jump the lunge"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, true, true, true)), "ran on past the wolf"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, false, true)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, true, false)), "walked on under the leading stone"));
    }

    // -- forest-logs --

    /** Jumps where he stands and holds right until the right edge reaches {@code landRight}; done on landing. */
    private Step out(float landRight) {
        int[] t = {0};
        return (l, me) -> {
            if (t[0] == 0) { if (!l.player.isOnGround()) return false; jump(); walk(true); t[0] = 1; return false; }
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
    private Step climb(float foot, float top) {
        return (l, me) -> {
            if (right(me) >= top && l.player.isOnGround()) return true;
            if (right(me) >= foot - 20 && l.player.isOnGround()) jump();
            walk(true);
            return false;
        };
    }

    private static List<RollingTrunk> trunksOf(Level l) { List<RollingTrunk> r = new ArrayList<>(); for (var o : l.objects) if (o instanceof RollingTrunk t) r.add(t); return r; }

    /** Stands where he is until trunk {@code number} has stirred (it does not move him): done when it rolls. */
    private Step standUntilRolling(RollingTrunk trunk) { return (l, me) -> trunk.phase() != RollingTrunk.Phase.REST; }

    /** The logs hero: {@code hide} he goes back into the hollow from the trunk (else he stands where he crossed the line); {@code jaws} waits for the leg-hold to shut; {@code wait} for the leading stone; {@code root} jumps the thorn root. */
    private Hero logsHero(Level start, boolean hide, boolean jaws, boolean wait, boolean root) {
        float B = start.currentRoomBounds().x;
        RollingTrunk a = trunksOf(start).get(0);
        LegHold hold = find(start, LegHold.class);
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Predicate<Level> shut = l -> !jaws || hold.phase() == LegHold.Phase.SHUT;
        Step none = (l, me) -> true;
        int[] fr = {0}; String[] last = {""};
        Hero route = script(walkTo(B + 60), hop(B + 76, B + 130), hop(B + 138, B + 192), send(a), hide ? hide(B + 96, B + 186) : standUntilRolling(a),
            rolledPast(a, B + 96), hide ? out(B + 186) : none, hop(B + 270, B + 296), hop(B + 298, B + 320), hop(B + 322, B + 344), walkTo(B + 497), waitFor(shut), walkTo(B + 600),
            root ? hop(B + 608, B + 700) : walkTo(B + 700), walkTo(B + 790, l -> wait && shards(l, B, B + 960)), waitFor(l -> !wait || leading.isSpent()), walkTo(B + 930));
        return (l, me) -> { fr[0]++; if (TMPDBG2) { String s = a.phase() + " " + hold.phase(); if (!s.equals(last[0])) { System.out.println("NEW f" + fr[0] + " " + s + " right " + (int) (right(me) - B)); last[0] = s; } } route.act(l, me); };
    }

    @Sweep
    @Test void logsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(17.70f, everyStart("forest-logs", l -> logsHero(l, true, true, true, true), false, 17.70f, 7, 3), PIN_MARGIN),
            () -> assertEquals(18.95f, everyStart("forest-logs", l -> logsHero(l, true, true, true, true), true, 18.95f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "logs: required jumps"),
            () -> assertEquals(3, lastFacts[1], "logs: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void logsPassesFromStartZero() {
        assertAll(() -> assertEquals(17.70f, startZero("forest-logs", l -> logsHero(l, true, true, true, true), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(18.95f, startZero("forest-logs", l -> logsHero(l, true, true, true, true), true, 7, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void logsKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, false, true, true, true)), "stood where he crossed the trunk's line"),
            () -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, true, false, true, true)), "no wait for the jaws"),
            () -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, true, true, false, true)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, true, true, true, false)), "walked on under the leading stone"));
    }

    /** A hero who runs back from the trunk past its hollow and stands with his left edge at {@code perch} (no hiding in the hollow): the trunk rolls over him. */
    @Sweep
    @Test void logsLeavesNoPlaceBehindTheHollow() {
        for (float perch : new float[]{52, 64, 76}) {
            Level level = h.room("forest-4", "forest-logs");
            float B = level.currentRoomBounds().x;
            int alive = 0;
            for (int d = 0; d < STARTS; d += STRIDE) {
                level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
                h.held.clear(); h.pressed.clear();
                for (int f = 0; f < d; f++) level.update(STEP);
                RollingTrunk trunk = trunksOf(level).get(0);
                Step out = (l, me) -> { if (me.x <= B + perch) return false; if (me.x < B + 220 && me.x > B + 76 && (me.x < B + 150 || me.x > B + 100) && l.player.isOnGround() && (me.x < B + 180 && me.x > B + 112 || me.x < B + 112 && me.x > B + 76)) jump(); walk(false); return false; };
                Hero hero = script(walkTo(B + 60), hop(B + 76, B + 130), hop(B + 138, B + 192), send(trunk), out);
                boolean survived = true;
                for (int f = 1; f <= RUN_FRAMES; f++) {
                    h.held.clear(); h.pressed.clear();
                    hero.act(level, level.player.hitboxBounds());
                    level.update(STEP);
                    if (dead(level)) { survived = false; break; }
                    if (trunk.phase() == RollingTrunk.Phase.BROKEN) break;
                }
                if (survived) alive++;
            }
            System.out.println("NEW forest-logs run back to " + perch + ": alive " + alive);
            assertEquals(0, alive, "logs: the run back to x " + perch);
        }
    }

    // -- forest-hook --

    /** The hook hero: {@code look} he moves only in the owl's dark, {@code stone} he waits for the leading stone, {@code hops} he jumps the snare and the puffball. */
    private Hero hookHero(Level start, boolean look, boolean stone, boolean hops) {
        float B = start.currentRoomBounds().x;
        Owl owl = find(start, Owl.class);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN), shardHalt = l -> shards(l, B, B + 1110);
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 130 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        Hero route = script(walkTo(B + 280, gate), (hops ? hop(B + 288, B + 384, dark(look, HOP)) : walkTo(B + 384)), walkTo(B + 508, halt), hop(B + 508, B + 560, dark(look, HOP)), walkTo(B + 650, halt),
            walkTo(B + 742, l -> stone && shardHalt.test(l)), waitFor(l -> !stone || find(l, FallingStone.class).isSpent()), hop(B + 792, B + 850), hop(B + 872, B + 906), hop(B + 908, B + 938), hop(B + 940, B + 962), walkTo(B + 1100));
        return (l, me) -> { route.act(l, me); if (right(me) > B + 900) sword.answer(l, me); };
    }

    @Sweep
    @Test void hookIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.07f, everyStart("forest-hook", l -> hookHero(l, true, true, true), false, 16.57f, 6, 4), PIN_MARGIN),
            () -> assertEquals(13.48f, everyStart("forest-hook", l -> hookHero(l, true, true, true), true, 17.38f, 6, 4), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "hook: required jumps"),
            () -> assertEquals(4, lastFacts[1], "hook: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void hookPassesFromStartZero() {
        assertAll(() -> assertEquals(15.95f, startZero("forest-hook", l -> hookHero(l, true, true, true), false, 6, 4), PIN_MARGIN),
            () -> assertEquals(17.17f, startZero("forest-hook", l -> hookHero(l, true, true, true), true, 6, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void hookKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-hook", l -> hookHero(l, false, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-hook", l -> hookHero(l, true, false, true)), "walked on under the leading stone"),
            () -> { int good = goodOfSample("forest-hook", l -> hookHero(l, true, true, false)); assertTrue(good < SAMPLE * 3 / 4, "walked into the snare and the puffball: it passes " + good + " of " + SAMPLE); });
    }

    // -- forest-combs --

    /** Stands until the lift {@code plank} is at its lowest ({@code bottom}), hops onto it from {@code takeOff} and rides it up to {@code top}; done there. */
    private Step ride(Escalator plank, float takeOff, float land, float bottom, float top) {
        Step board = hop(takeOff, land, l -> plank.getY() >= bottom - 3);
        boolean[] on = {false};
        return (l, me) -> {
            if (!on[0]) { on[0] = board.act(l, me); return false; }
            return plank.getY() <= top + 1.5f;
        };
    }

    /** True while the band of {@code hive} (which falls {@code depth} px to its floor) is clear at its floor and stays so for {@code spare} more seconds: the stream reaches the floor {@code depth / FALL_SPEED} s after it leaves. */
    private static boolean calmFor(HangingHive hive, float depth, float spare) {
        float fall = depth / HangingHive.FALL_SPEED, c = hive.cycleTime();
        return c > fall + .08f && c + spare < hive.period() - hive.curtainSeconds() + fall;
    }

    /** Walks in until the floor spider commits, steps back out of its bite and strikes it in its recovery (Forest1SpiderTest); done when it lies. */
    private Step baitSpider(Spider s) {
        int[] back = {-1}; boolean[] st = {false, false};
        return (l, me) -> {
            if (s.isDefeated()) return !l.player.isSwinging();
            if (s.state() == Spider.State.WINDUP && !st[0]) { st[0] = true; back[0] = 12; }
            if (back[0] > 0) { walk(false); back[0]--; }
            else if (s.state() == Spider.State.WINDUP || s.state() == Spider.State.LEAP || s.state() == Spider.State.BITE) { }
            else {
                walk(true);
                Rectangle e = s.hitboxBounds();
                if (st[0] && s.state() == Spider.State.RECOVER && e.x >= me.x && e.x - right(me) < 8 && !st[1]) { h.pressed.add(Input.Keys.K); st[1] = true; }
            }
            return false;
        };
    }

    /** The combs hero: {@code wait} he crosses each hive's band only in its calm, {@code jaws} he waits for the leg-hold to shut, {@code bait} he baits and strikes the spider (else walks on), {@code mob} he strikes the red mob, {@code root} (the leading stone) he waits for it to fall. */
    private Hero combsHero(Level start, boolean wait, boolean jaws, boolean bait, boolean mob) { return combsHero(start, wait, jaws, bait, mob, true); }

    private Hero combsHero(Level start, boolean wait, boolean jaws, boolean bait, boolean mob, boolean root) {
        float B = start.currentRoomBounds().x;
        List<HangingHive> hives = new ArrayList<>();
        for (var o : start.objects) if (o instanceof HangingHive v) hives.add(v);
        LegHold hold = find(start, LegHold.class);
        Spider spider = find(start, Spider.class);
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone st && st.ahead()) lead = st;
        FallingStone leading = lead;
        Sword sword = new Sword();
        Escalator lift1 = start.escalators.get(0), lift2 = start.escalators.get(1);
        Predicate<Level> clear = l -> !wait || calmFor(hives.get(0), 20, .8f);
        Hero route = script(hop(B + 62, B + 108), ride(lift1, B + 148, B + 215, 296, 248),
            hop(B + 216, B + 280, l -> lift1.getY() <= 248 + 22 && clear.test(l)), hop(B + 286, B + 344), ride(lift2, B + 344, B + 405, 240, 192),
            hop(B + 412, B + 470, l -> lift2.getY() <= 192 + 22), walkTo(B + 506), walkTo(B + 530),
            bait ? baitSpider(spider) : walkTo(B + 600), walkTo(B + 640), waitFor(l -> !jaws || hold.phase() == LegHold.Phase.SHUT), walkTo(B + 705), walkTo(B + 750, l -> root && shards(l, B, B + 950)), waitFor(l -> !root || leading.isSpent()), walkTo(B + 826), walkTo(B + 940));
        return (l, me) -> { route.act(l, me); if (mob && right(me) > B + 826) sword.answer(l, me); };
    }

    @Sweep
    @Test void combsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.92f, everyStart("forest-combs", l -> combsHero(l, true, true, true, true), false,  17.28f, 6, 5), PIN_MARGIN),
            () -> assertEquals(13.58f, everyStart("forest-combs", l -> combsHero(l, true, true, true, true), true,  18.87f, 6, 5), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "combs: required jumps"),
            () -> assertEquals(5, lastFacts[1], "combs: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void combsPassesFromStartZero() {
        assertAll(() -> assertEquals(15.52f, startZero("forest-combs", l -> combsHero(l, true, true, true, true), false, 6, 5), PIN_MARGIN),
            () -> assertEquals(16.68f, startZero("forest-combs", l -> combsHero(l, true, true, true, true), true, 6, 5), PIN_MARGIN));
    }

    @Sweep
    @Test void combsKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> { int good = goodOfSample("forest-combs", l -> combsHero(l, false, true, true, true)); assertTrue(good < SAMPLE * 3 / 4, "hopped off the lifts under the hives with no look: it passes " + good + " of " + SAMPLE); },
            () -> { int good = goodOfSample("forest-combs", l -> combsHero(l, true, false, true, true)); assertTrue(good < SAMPLE * 3 / 4, "no wait for the jaws: a rhythm obstacle, it passes " + good + " of " + SAMPLE); },
            () -> assertEquals(0, goodOfSample("forest-combs", l -> combsHero(l, true, true, false, true)), "walked on into the spider"),
            () -> assertEquals(0, goodOfSample("forest-combs", l -> combsHero(l, true, true, true, false)), "no swing at the red mob"),
            () -> assertEquals(0, goodOfSample("forest-combs", l -> combsHero(l, true, true, true, true, false)), "walked on under the leading stone"));
    }

    // -- forest-scar --

    /** The scar hero: {@code look} he moves only in the owl's dark; {@code hide} he goes back into the hollow when the trunk stirs (else he stands where he crossed the line); {@code root} he jumps the thorn root; {@code mob} he strikes the yellow mob. */
    private Hero scarHero(Level start, boolean look, boolean hide, boolean root, boolean mob) {
        float B = start.currentRoomBounds().x;
        Owl owl = find(start, Owl.class);
        RollingTrunk trunk = trunksOf(start).get(0);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN);
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 380 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        Step none = (l, me) -> true;
        Hero route = script(walkTo(B + 60), hop(B + 76, B + 130), walkTo(B + 140), send(trunk),
            hide ? hide(B + 96, 0) : standUntilRolling(trunk), rolledPast(trunk, B + 96), hide ? out(B + 186) : none,
            hop(B + 270, B + 296), hop(B + 298, B + 320), hop(B + 322, B + 344), walkTo(B + 462, gate), hop(B + 466, B + 530, dark(look, HOP)), walkTo(B + 626, halt),
            root ? hop(B + 626, B + 704, dark(look, HOP)) : walkTo(B + 704), walkTo(B + 790, halt), hop(B + 790, B + 820), walkTo(B + 835));
        return (l, me) -> { route.act(l, me); if (mob && right(me) > B + 660 && right(me) < B + 780 && (!look || freeTime(owl) >= .5f)) sword.answer(l, me); };
    }

    private static final float SCAR_CROSS = 1.9f, SCAR_OUT = 1.2f;

    @Sweep
    @Test void scarIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.23f, everyStart("forest-scar", l -> scarHero(l, true, true, true, true), false, 17.93f, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.65f, everyStart("forest-scar", l -> scarHero(l, true, true, true, true), true, 18.00f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "scar: required jumps"),
            () -> assertEquals(3, lastFacts[1], "scar: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void scarPassesFromStartZero() {
        assertAll(() -> assertEquals(14.25f, startZero("forest-scar", l -> scarHero(l, true, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(15.45f, startZero("forest-scar", l -> scarHero(l, true, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void scarKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, false, true, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, true, false, true, true)), "stood where he crossed the trunk's line"),
            () -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, true, true, false, true)), "walked into the thorn root"),
            () -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, true, true, true, false)), "no swing at the yellow mob"));
    }

    // -- forest-spines --

    /** The spines hero: {@code strike} strikes the hedgehogs soft (else walks on); {@code hopA} hops the first hedgehog under the swarm instead of striking it; {@code mob} strikes the yellow mob. */
    private Hero spinesHero(Level start, boolean strike, boolean hopA, boolean mob) {
        float B = start.currentRoomBounds().x;
        List<Hedgehog> pigs = new ArrayList<>();
        for (var o : start.objects) if (o instanceof Hedgehog g) pigs.add(g);
        Sword sword = new Sword();
        Step first = hopA ? hop(B + 286, B + 400) : strike ? strikeSoft(pigs.get(0), B + 292) : walkTo(B + 406);
        Hero route = script(hop(B + 66, B + 156), hop(B + 166, B + 250), first, walkTo(B + 406), hop(B + 410, B + 496),
            strike ? strikeSoft(pigs.get(1), B + 538) : walkTo(B + 676), walkTo(B + 678), hop(B + 682, B + 770), hop(B + 772, B + 866), hop(B + 870, B + 942), walkTo(B + 1061));
        return (l, me) -> { route.act(l, me); if (mob && right(me) > B + 906) sword.answer(l, me); };
    }

    @Sweep
    @Test void spinesIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.45f, everyStart("forest-spines", l -> spinesHero(l, true, false, true), false, 14.45f, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.28f, everyStart("forest-spines", l -> spinesHero(l, true, false, true), true, 15.28f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "spines: required jumps"),
            () -> assertEquals(3, lastFacts[1], "spines: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void spinesPassesFromStartZero() {
        assertAll(() -> assertEquals(13.97f, startZero("forest-spines", l -> spinesHero(l, true, false, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.30f, startZero("forest-spines", l -> spinesHero(l, true, false, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void spinesKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, false, false, true)), "walked on into the hedgehogs"),
            () -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, true, true, true)), "hopped the first hedgehog under the swarm"),
            () -> assertEquals(0, goodOfSample("forest-spines", l -> spinesHero(l, true, false, false)), "no swing at the yellow mob"));
    }

    // -- forest-pale --

    /** True when the arm lies at rest (harmless, before its grow) for the next {@code seconds}, {@code from} seconds from now. */
    private static boolean armRests(Bramble arm, float from, float seconds) {
        float t = (arm.cycleTime() + from) % arm.period();
        return t + seconds < arm.period() - Bramble.RETRACT_SECONDS - arm.hold() - Bramble.GROW_SECONDS;
    }

    /** The pale hero: {@code arms} he reads both arms before he crosses them; {@code lance} he waits for the lance root; {@code batWatch} he looks at the bat. */
    private Hero paleHero(Level start, boolean arms, boolean lance, boolean batWatch) {
        float B = start.currentRoomBounds().x;
        List<Bramble> canes = new ArrayList<>();
        for (var o : start.objects) if (o instanceof Bramble r) canes.add(r);
        Bramble a = canes.get(0), b = canes.get(1);
        LanceRoot root = find(start, LanceRoot.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> first = l -> !arms || armRests(a, 0, .8f);
        Predicate<Level> second = l -> !arms || armRests(b, 1.7f, 1.0f);
        Predicate<Level> cross = l -> !arms || armRests(b, 0, 1.0f);
        Predicate<Level> calmRoot = l -> !lance || calm(root, .7f);
        Predicate<Level> clear = l -> { if (!batWatch) return true; for (float t = .25f; t <= .55f; t += .05f) if (watch.in(t, 50, 190, 290) < 262) return false; return true; };
        Hero route = script(walkTo(B + 228), waitFor(first), hop(B + 258, B + 330), walkTo(B + 400), hop(B + 404, B + 470, second), hop(B + 472, B + 540), waitFor(cross), hop(B + 566, B + 662),
            walkTo(B + 842), waitFor(calmRoot), walkTo(B + 912), hop(B + 916, B + 954), hop(B + 954, B + 1034, clear), walkTo(B + 1070));
        return (l, me) -> { watch.see(flyer.getY()); route.act(l, me); };
    }

    @Sweep
    @Test void paleIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(11.47f, everyStart("forest-pale", l -> paleHero(l, true, true, true), false, 17.87f, 6, 3), PIN_MARGIN),
            () -> assertEquals(11.47f, everyStart("forest-pale", l -> paleHero(l, true, true, true), true, 17.87f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "pale: required jumps"),
            () -> assertEquals(3, lastFacts[1], "pale: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void palePassesFromStartZero() {
        assertAll(() -> assertEquals(14.30f, startZero("forest-pale", l -> paleHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(14.30f, startZero("forest-pale", l -> paleHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void paleKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertTrue(goodOfSample("forest-pale", l -> paleHero(l, false, true, true)) < SAMPLE / 3, "no look at the arms (a rhythm obstacle)"),
            () -> assertEquals(0, goodOfSample("forest-pale", l -> paleHero(l, true, false, true)), "no wait for the lance root"),
            () -> assertTrue(goodOfSample("forest-pale", l -> paleHero(l, true, true, false)) < SAMPLE / 2, "no look at the bat (a rhythm obstacle)"));
    }

    // -- forest-watch --

    /** The watch hero: {@code look} he moves in the dark of the owl that sees him and rests under the slab that hides him from both. */
    private Hero watchHero(Level start, boolean look, boolean rest) {
        float B = start.currentRoomBounds().x;
        Owl first = null, second = null;
        for (var o : start.objects) if (o instanceof Owl w) { if (first == null) first = w; else second = w; }
        Owl a = first, b = second;
        Predicate<Level> halt = still(look, STEP_MARGIN);
        Hero route = script(hop(B + 44, B + 116), waitFor(l -> !look || freeTime(a) >= 2.2f), hop(B + 114, B + 222), hop(B + 216, B + 275), walkTo(B + 628, halt),
            waitFor(l -> !look || !rest || freeTime(b) >= 2.4f), hop(B + 671, B + 730), hop(B + 734, B + 842), hop(B + 854, B + 926, l -> !look || freeTime(b) >= 1.2f), walkTo(B + 1070, halt));
        return route::act;
    }

    @Sweep
    @Test void watchIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.43f, everyStart("forest-watch", l -> watchHero(l, true, true), false, 16.42f, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.17f, everyStart("forest-watch", l -> watchHero(l, true, true), true, 17.55f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "watch: required jumps"),
            () -> assertEquals(3, lastFacts[1], "watch: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void watchPassesFromStartZero() {
        assertAll(() -> assertEquals(16.02f, startZero("forest-watch", l -> watchHero(l, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.22f, startZero("forest-watch", l -> watchHero(l, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Test void watchKillsAHeroWhoDoesNotLook() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-watch", l -> watchHero(l, false, true)), "no look at the owls"),
            () -> assertTrue(goodOfSample("forest-watch", l -> watchHero(l, true, false)) < SAMPLE / 2, "leaves the slab without a look at the second owl (a rhythm obstacle)"));
    }

    // -- forest-wake --

    /** Walks to {@code stand}, waits for the hedgehog to unroll while {@code dark} says the owl's eyes are shut, goes up to it and strikes it once. */
    private Step strikeWake(Hedgehog pig, float stand, Predicate<Level> halt, Predicate<Level> dark) {
        boolean[] go = {false, false};
        return (l, me) -> {
            if (pig.isDefeated()) return true;
            float gap = pig.hitboxBounds().x - right(me);
            if (right(me) < stand) { if (!halt.test(l)) walk(true); return false; }
            if (!go[0]) { go[0] = (pig.state() == Hedgehog.State.UNROLL || pig.state() == Hedgehog.State.SNIFF) && dark.test(l); return false; }
            if (gap > 14) { if (!halt.test(l)) walk(true); return false; }
            if (!go[1]) { h.pressed.add(Input.Keys.K); go[1] = true; }
            return false;
        };
    }

    /** The wake hero: {@code look} he moves in the owl's dark, {@code strike} he strikes the hedgehog soft (else walks on), {@code batWatch} he looks at the bat. */
    private Hero wakeHero(Level start, boolean look, boolean strike, boolean batWatch) {
        float B = start.currentRoomBounds().x;
        Owl owl = find(start, Owl.class);
        Hedgehog pig = find(start, Hedgehog.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        Predicate<Level> halt = still(look, STEP_MARGIN);
        Predicate<Level> clearBat = l -> { if (!batWatch) return true; for (float t = .5f; t <= 1.0f; t += .05f) { float x = watch.in(t, 50, B + 860, B + 908); if (x > B + 900) return false; } return true; };
        Hero route = script(hop(B + 44, B + 116), waitFor(l -> !look || freeTime(owl) >= 2.2f), hop(B + 114, B + 222), hop(B + 226, B + 285),
            strike ? strikeWake(pig, B + 544, halt, l -> true) : walkTo(B + 640, halt), walkTo(B + 640, halt), hop(B + 654, B + 742), hop(B + 776, B + 848),
            (batWatch ? hop(B + 850, B + 930, clearBat) : walkTo(B + 930)), hop(B + 934, B + 1042), walkTo(B + 1070));
        return (l, me) -> { watch.see(flyer.getX()); route.act(l, me); };
    }

    @Sweep
    @Test void wakeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(12.95f, everyStart("forest-wake", l -> wakeHero(l, true, true, true), false, 16.35f, 6, 3), PIN_MARGIN),
            () -> assertEquals(12.03f, everyStart("forest-wake", l -> wakeHero(l, true, true, true), true, 16.05f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "wake: required jumps"),
            () -> assertEquals(3, lastFacts[1], "wake: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void wakePassesFromStartZero() {
        assertAll(() -> assertEquals(16.12f, startZero("forest-wake", l -> wakeHero(l, true, true, true), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(13.38f, startZero("forest-wake", l -> wakeHero(l, true, true, true), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void wakeKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertTrue(goodOfSample("forest-wake", l -> wakeHero(l, false, true, true)) < SAMPLE / 20, "no look at the owl (5 of 300 get through the first hops by luck)"),
            () -> assertEquals(0, goodOfSample("forest-wake", l -> wakeHero(l, true, false, true)), "walks on into the hedgehog under the ceiling"),
            () -> assertEquals(0, goodOfSample("forest-wake", l -> wakeHero(l, true, true, false)), "walks into the low bat"));
    }

    // -- forest-flight --

    /** The flight hero: {@code wait} he stops for the leading stone, {@code climb} he takes the branches (else he runs on along the floor), {@code stop} frames he stands still at x 470 once the wall is moving. */
    private Hero flightHero(Level start, boolean wait, boolean climb, int stop) {
        float B = start.currentRoomBounds().x;
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        int[] stood = {0};
        Step standing = (l, me) -> { if (stood[0]++ < stop) return false; return true; };
        Hero route = script(hop(B + 312, B + 390), hop(B + 466, B + 540), hop(B + 588, B + 660), standing, walkTo(B + 770), waitFor(l -> !wait || leading.isSpent()),
            climb ? hop(B + 896, B + 958) : walkTo(B + 1000), hop(B + 960, B + 1004), hop(B + 1002, B + 1050), walkTo(B + 1170));
        BrambleChase wall = find(start, BrambleChase.class);
        return (l, me) -> { route.act(l, me); float gap = me.x - wall.lethalEdge(); if (wall.phase() == BrambleChase.Phase.CHASE) flightGap = Math.min(flightGap, gap); };
    }
    private float flightGap = 1e9f;

    @Sweep
    @Test void flightIsPassedFromEveryStart() {
        flightGap = 1e9f;
        assertAll(() -> assertEquals(10.30f, everyStart("forest-flight", l -> flightHero(l, true, true, 0), false, 10.32f, 6, 3), PIN_MARGIN),
            () -> assertEquals(6, lastFacts[0], "flight: required jumps"),
            () -> assertEquals(3, lastFacts[1], "flight: jump chain"),
            () -> assertTrue(flightGap > 200f && flightGap < 220f, "the hero keeps 2 s ahead of the wall at the closest: " + flightGap),
            () -> assertEquals(10.72f, everyStart("forest-flight", l -> flightHero(l, true, true, 0), true, 10.73f), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void flightPassesFromStartZero() {
        assertAll(() -> assertEquals(10.32f, startZero("forest-flight", l -> flightHero(l, true, true, 0), false, 6, 3), PIN_MARGIN),
            () -> assertEquals(10.73f, startZero("forest-flight", l -> flightHero(l, true, true, 0), true, 6, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void flightKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(300, goodOfSample("forest-flight", l -> flightHero(l, true, true, 120)), "a stop of 2.0 s is within the budget"),
            () -> assertEquals(0, goodOfSample("forest-flight", l -> flightHero(l, true, true, 150)), "a stop of 2.5 s: the wall takes him"),
            () -> assertEquals(0, goodOfSample("forest-flight", l -> flightHero(l, false, true, 0)), "walks on under the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-flight", l -> flightHero(l, true, false, 0)), "runs on along the floor to the foot of the cliff"));
    }

    /** The level's way on: the eighteen rooms in play order, flight last before the boss, and the hero stands in the boss's room on its floor when flight's exit is passed. */
    @Test void flightLeadsOnToTheBossRoom() {
        Level level = h.room("forest-4", "forest-hush");
        List<String> order = new ArrayList<>(List.of(level.currentRoomName()));
        while (level.hasNextRoom()) { level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0)); order.add(level.currentRoomName()); level.update(STEP); assertFalse(dead(level), order.get(order.size() - 1) + ": entered alive"); }
        assertEquals(List.of("forest-hush", "forest-eaves", "forest-noose", "forest-pebble", "forest-roots", "forest-gorge", "forest-midges", "forest-warren", "forest-pack", "forest-logs", "forest-hook",
            "forest-combs", "forest-scar", "forest-spines", "forest-wake", "forest-pale", "forest-watch", "forest-flight", "forest-boss"), order);
        assertTrue(level.hasBossEncounter(), "the boss's room is the end of the level");
        assertTrue(level.currentRoomBounds().contains(level.player.centerX(), level.player.centerY()), "he arrives inside the boss's room");
    }

    @Test void flightsExitLeadsToTheBossRoomFromTheEnd() {
        Level level = h.room("forest-4", "forest-flight");
        int frames = run(level, 0, l -> flightHero(l, true, true, 0));
        assertTrue(frames > 0, ended);
        assertTrue(level.atRoomExit(), "the run ends on the exit, on the ledge");
        level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals("forest-boss", level.currentRoomName());
        for (int f = 0; f < 60; f++) level.update(STEP); // the fight itself is the boss tests' own: he arrives, alive and on the floor
        assertFalse(dead(level), "the hero stands in the boss's room unhurt");
        assertTrue(level.player.isOnGround(), "on the floor");
        assertTrue(level.currentRoomBounds().contains(level.player.centerX(), level.player.centerY()));
    }

    // -- everyStart / goodOfSample, as in Forest3NewRoomsTest, on forest-4 --

    private float everyStart(String room, Function<Level, Hero> hero, boolean longer, float slowest) { return everyStart(room, hero, longer, slowest, -1, -1); }

    /** As above, and the first start's jumps (D271): {@code jumps} required ones, the longest chain {@code chain}; -1 leaves them unchecked. */
    private float everyStart(String room, Function<Level, Hero> hero, boolean longer, float slowest, int jumps, int chain) {
        setLonger(longer);
        Level level = h.room("forest-4", room);
        level.rangedStock.restore(0);
        int best = Integer.MAX_VALUE, worst = 0, worstStart = 0, failed = 0;
        String first = "";
        for (int d = 0; d < STARTS; d++) {
            int frames = run(level, d, hero);
            if (d == 0) { StringBuilder js = new StringBuilder(); for (var j : tracker.jumps()) js.append(" ").append((int) (j.fromX() - level.currentRoomBounds().x)).append(">").append((int) (j.toX() - level.currentRoomBounds().x)).append("@").append((int) j.toY()); System.out.println("NEW " + room + " start 0: frames " + frames + ", " + ended + ", jumps made " + tracker.jumps().size() + js); }
            if (d == 0 && jumps >= 0) { lastFacts = jumpFacts(level, tracker); assertEquals(jumps, lastFacts[0], room + ": jumps"); assertEquals(chain, lastFacts[1], room + ": chain"); }
            if (frames < 0) { if (failed++ < 40 && failed % 5 == 1) first += "\n  start " + d + ": " + ended; continue; }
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
        Level level = h.room("forest-4", room);
        int good = 0;
        String firstPass = ""; for (int d = 0; d < STARTS; d += STRIDE) if (run(level, d, hero) > 0) { good++; if (firstPass.isEmpty()) firstPass = d + " " + ended; }
        if (DBGPASS) System.out.println("NEW " + room + " first pass at " + firstPass);
        System.out.println("NEW " + room + " wrong answer passes " + good + " of " + SAMPLE + ", last " + ended);
        return good;
    }

    /** The seconds of the mastered route from start 0 (no wait at the entrance) in {@code longer}'s setting; it must pass, with its jumps and chain (D271). */
    private float startZero(String room, Function<Level, Hero> hero, boolean longer, int jumps, int chain) {
        setLonger(longer);
        Level level = h.room("forest-4", room);
        level.rangedStock.restore(0);
        int frames = run(level, 0, hero);
        setLonger(false);
        assertTrue(frames > 0, room + ": the mastered route passes from start 0, longer=" + longer + ": " + ended);
        if (jumps >= 0) { int[] facts = jumpFacts(level, tracker); assertEquals(jumps, facts[0], room + ": jumps"); assertEquals(chain, facts[1], room + ": chain"); }
        System.out.printf(Locale.ROOT, "START0 Forest4RoomsTest %s %s %.2f%n", room, longer, frames * STEP);
        return frames * STEP;
    }
}
