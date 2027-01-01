package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.LethalZones;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.BossAttacks;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.objects.AimedThrow;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.BuiltLevels;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The F1 view tells the truth about every type a room may hold (#1290). Each one of {@link Spawner#TYPES} is made alone in a room of its own and a hero is stood
 * by it, run past it and dropped on it until it kills him: he dies inside a place it showed, and in a place shown as live he does not stay alive. A new type is
 * tried by itself; one that never kills has its line in {@link #HARMLESS}, and one that kills without a place fails. Where a type strikes only after a while, the
 * place of at least one of its kills was shown as coming before it, or it has its line in {@link #UNANNOUNCED}. The run meets each type's commonest kill: a second attack of one type
 * needs a test of its own, as the boss, the thrown thing's burst (below) and the wolf's jump bite (WolfDevelopTest) have.
 */
class LethalZonesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int FRAMES = 600, OBJECTS = 4, MEMORY = 3, ALIVE_IN_LIVE = 4, COMING_BEFORE = 6;
    /** The hero's places round the object, from its middle. */
    private static final float[] BESIDE = {0, -24, 24, -60, 60, -170, 170};
    private static final float DROP = 70;
    /** Of the boss's test: the step of its hero in px, how high over the floor he is tried, the boss's middle over it, and how often a blast that stands still is looked at. */
    private static final float GRID = 7, ARENA_HEIGHT = 180, BOSS_MIDDLE = 30;
    private static final int BLAST_EVERY = 20;
    /** Of the burst's test: where magpie-test's bird sees him, and how far from the spot he is tried. */
    private static final float MAGPIE_SEES = 330, BURST_TRIED = 31;
    /** He drowns as his feet touch the place: touching is not overlapping. */
    private static final float TOUCH = .01f;
    private enum Move { STAND, RIGHT, LEFT, DROP }

    /** Types no level has yet, on their own test maps. */
    private static final List<String> TEST_MAPS = List.of("bomb-rooms-test", "fissure-test", "frog-test", "leech-test");

    /** What never kills by itself: pieces of the room, pickups, mechanisms and what only holds or carries the hero. */
    private static final Set<String> HARMLESS = new TreeSet<>(Set.of("Player", "Collectable", "FireballRefill", "Checkpoint", "Stone", "CarryableTorch", "Torch", "Decor",
        "HangingVine", "Trigger", "Actionable", "Ladder", "Escalator", "BossLift", "FallingPlatform", "Hummock", "HoneyFungus", "Snare"));
    /** Gone in the frame of their blast, which is tested once: shown as coming, never as live. */
    private static final Set<String> BLAST_AND_GONE = Set.of("Bomb", "Beetle", "FlyingBeetle");

    /**
     * The kill itself ends their strike, in the frame it landed: the boss gives the fight up, the bramble wall stands still. What they had shown the frame before counts,
     * the coming too, and for the wall the 7 px its cane flies in a frame.
     */
    private static final Map<String, Float> ENDS_WITH_THE_KILL = Map.of("Boss", 0f, "BrambleChase", 7f);

    /** What kills with no place shown as coming: always live where it is, aimed at the hero to the last, the wall that comes over the whole room, or the black water. */
    private static final Set<String> UNANNOUNCED = new TreeSet<>(Set.of("Bat", "MosquitoSwarm", "YellowMob", "Leech", "ThornVine", "BrambleChase", "Crystal", "Owl", "BlackWater", "RisingWater"));

    /** One place shown in one frame. */
    private interface Place { boolean touches(Rectangle body); }
    private record Shown(boolean live, Place place) { }

    static final class Frame implements LethalZones.Zones {
        final List<Shown> shown = new ArrayList<>();

        @Override public void box(boolean live, float x, float y, float width, float height) {
            Rectangle box = new Rectangle(x, y, width, height);
            shown.add(new Shown(live, box::overlaps));
        }

        @Override public void oval(boolean live, float centreX, float centreY, float halfWidth, float halfHeight, float left, float right, float bottom) {
            shown.add(new Shown(live, body -> {
                float x0 = Math.max(body.x, left), x1 = Math.min(body.x + body.width, right), y1 = Math.min(body.y + body.height, bottom);
                if (x0 >= x1 || body.y >= y1) return false;
                float dx = (Math.max(x0, Math.min(centreX, x1)) - centreX) / halfWidth, dy = (Math.max(body.y, Math.min(centreY, y1)) - centreY) / halfHeight;
                return dx * dx + dy * dy < 1;
            }));
        }

        @Override public void bar(boolean live, float x0, float y0, float x1, float y1, float half) {
            shown.add(new Shown(live, body -> {
                int steps = (int) Math.ceil(Math.hypot(x1 - x0, y1 - y0)) + 1;
                Rectangle box = new Rectangle(0, 0, 2 * half, 2 * half);
                for (int i = 0; i <= steps; i++)
                    if (box.setPosition(x0 + (x1 - x0) * i / steps - half, y0 + (y1 - y0) * i / steps - half).overlaps(body)) return true;
                return false;
            }));
        }

        boolean live() { return shown.stream().anyMatch(Shown::live); }
        boolean comes(Rectangle body) { return shown.stream().anyMatch(s -> !s.live && s.place.touches(body)); }
        boolean touches(Rectangle body, boolean liveOnly) { return shown.stream().anyMatch(s -> (s.live || !liveOnly) && s.place.touches(body)); }
    }

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<String> met = new TreeSet<>(), killed = new TreeSet<>(), lived = new TreeSet<>(), announced = new TreeSet<>();
    private final Map<String, String> problems = new TreeMap<>();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    @Test void whatKillsTheHeroIsShownWhereItKillsHim() {
        List<String> levels = new ArrayList<>(BuiltLevels.names());
        levels.addAll(TEST_MAPS);
        Map<String, Integer> tried = new TreeMap<>();
        for (String name : levels) {
            Level level = h.roomOf(name, 0);
            for (int room = 0; room < level.roomCount(); room++) {
                for (TiledObject o : level.roomMaps().get(room).layer("SpawnPoints")) {
                    if (!Spawner.TYPES.containsKey(o.type) || killed.contains(o.type) && tried.get(o.type) >= OBJECTS) continue;
                    if (HARMLESS.contains(o.type) && tried.getOrDefault(o.type, 0) >= OBJECTS) continue;
                    met.add(o.type);
                    tried.merge(o.type, 1, Integer::sum);
                    for (Move move : Move.values()) for (float beside : BESIDE) attempt(level, room, o, move, beside);
                }
            }
        }
        assertEquals(Map.of(), problems, "a place that kills and is not shown, or is shown as live and does not kill");
        Set<String> untested = new TreeSet<>(Spawner.TYPES.keySet());
        untested.removeAll(met);
        untested.removeAll(HARMLESS);
        assertEquals(Set.of(), untested, "types no map of this test has: give each a test map");
        Set<String> silent = new TreeSet<>(met);
        silent.removeAll(killed);
        silent.removeAll(HARMLESS);
        assertEquals(Set.of(), silent, "never killed the hero here: harmless (HARMLESS), or this test does not reach it");
        for (String type : ENDS_WITH_THE_KILL.keySet()) assertTrue(lived.contains(type), type + " is never shown as live");
        Set<String> sudden = new TreeSet<>(killed);
        sudden.removeAll(announced);
        assertEquals(UNANNOUNCED, sudden, "killed where nothing was shown as coming before");
        for (String type : HARMLESS) assertFalse(killed.contains(type), type + " kills, and is listed as harmless");
    }

    /** The boss's four other attacks, frame by frame and hero by hero over the whole arena, against his own hit tests; the run past him above meets one or two of them by chance. */
    @Test void everyAttackOfTheBossIsShownWhereItStrikes() {
        Level level = h.room("forest-4", "forest-boss");
        BossAttacks attacks = level.boss.attacks();
        BossArena arena = attacks.arena();
        float middle = (arena.left() + arena.right()) / 2, bossY = arena.floor() - BOSS_MIDDLE, hero = level.player.hitboxBounds().width, tall = level.player.hitboxBounds().height;
        Rectangle body = new Rectangle(0, 0, hero, tall);
        for (BossAttacks.Kind kind : BossAttacks.Kind.values()) {
            if (kind == BossAttacks.Kind.NONE) continue;
            attacks.clear();
            assertTrue(attacks.start(kind, middle, middle), kind + " starts");
            int struck = 0;
            for (int frame = 0; frame < FRAMES && attacks.kind() != BossAttacks.Kind.NONE && !attacks.blowDue(); frame++) {
                attacks.update(STEP, middle, middle, bossY);
                Frame seen = new Frame();
                attacks.lethalZones(seen, middle, bossY);
                boolean blast = kind == BossAttacks.Kind.BLOW || kind == BossAttacks.Kind.STOMP_BLAST;
                if (blast && frame % BLAST_EVERY != 0) continue; // it stands still until it goes off
                for (body.x = arena.left(); body.x < arena.right() - hero; body.x += GRID)
                    for (body.y = arena.floor() - ARENA_HEIGHT; body.y <= arena.floor() - tall; body.y += GRID) {
                        boolean strikes = kind == BossAttacks.Kind.BLOW ? BossAttacks.blowReaches(body, middle, arena.floor())
                            : kind == BossAttacks.Kind.STOMP_BLAST ? BossAttacks.stompBlastReaches(body, middle, bossY, arena.floor(), arena.left(), arena.right()) : attacks.strikes(body);
                        assertEquals(strikes, seen.touches(body, !blast), kind + " frame " + frame + " at " + body);
                        if (strikes) struck++;
                    }
            }
            assertTrue(struck > 0, kind + " struck nobody");
        }
    }

    /** The burst of a thrown thing on its spot, which the run above never meets (the thing itself gets him first): whoever stands in the place shown dies, whoever stands beside it lives. */
    @Test void theBurstOfAThrownThingIsShownWhereItKills() {
        int died = 0, lived = 0;
        for (float beside = -BURST_TRIED; beside <= BURST_TRIED; beside += 2) {
            Level level = h.roomOf("magpie-test", 0);
            AimedThrow cone = null;
            for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof AimedThrow.Thrower t) cone = t.thrown();
            Player hero = level.player;
            float floor = level.ground.floorBelow(MAGPIE_SEES, 1, 0);
            stand(hero, MAGPIE_SEES, floor);
            h.held.clear();
            h.held.add(Input.Keys.D); // it throws only at a hero who moves
            for (int f = 0; f < FRAMES && !cone.active(); f++) level.update(STEP);
            h.held.clear();
            stand(hero, MAGPIE_SEES - 200, floor); // away from where it lands
            Frame coming = new Frame();
            level.showLethalZones(coming);
            for (int f = 0; f < FRAMES && !cone.burstActive(); f++) level.update(STEP);
            assertTrue(cone.burstActive() && !hero.isGotHit(), "it lands far from him");
            stand(hero, cone.spotX() + beside, floor);
            Frame seen = new Frame();
            level.showLethalZones(seen);
            boolean shown = seen.touches(hero.hitboxBounds(), true);
            assertEquals(shown, coming.comes(hero.hitboxBounds()), "shown as coming, " + beside);
            for (int f = 0; f < MEMORY; f++) level.update(STEP);
            assertEquals(shown, hero.isGotHit(), "px from the spot: " + beside);
            if (shown) died++; else lived++;
        }
        assertTrue(died > 0 && lived > 0);
    }

    /** The mire is ground, not an object: he lives while he sinks to the place shown, and drowns as his feet reach it. Also in practice's pool, 16 px deep with no floor under it. */
    @Test void theMireDrownsHimWhereItIsShown() {
        drownsInEveryPool(h.room("swamp-1", "swamp-mire"));
        drownsInEveryPool(h.roomOf("practice-test", 0));
    }

    private void drownsInEveryPool(Level level) {
        int drowned = 0;
        for (int b = 0; b < level.ground.collisionBlocks.size(); b++) {
            CollisionBlock pool = level.ground.collisionBlocks.get(b);
            if (!pool.isQuickSand()) continue;
            float inside = level.player.hitboxBounds().width / 2 + 1;
            for (float centre : new float[]{pool.getX() + inside, pool.getX() + pool.getWidth() / 2, pool.getX() + pool.getWidth() - inside}) drowns(level, pool, centre);
            drowned++;
        }
        assertTrue(drowned > 0);
    }

    private void drowns(Level level, CollisionBlock pool, float centre) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        level.objects.clear();
        Player hero = level.player;
        stand(hero, centre, pool.getY());
        for (int f = 0; f < FRAMES && !hero.isGotHit(); f++) {
            level.update(STEP);
            Frame seen = new Frame();
            level.showLethalZones(seen);
            Rectangle body = new Rectangle(hero.hitboxBounds());
            if (hero.isGotHit()) body.height += TOUCH;
            assertEquals(hero.isGotHit(), seen.touches(body, true), "pool at " + pool.getX() + " frame " + f + " hero " + body);
        }
        assertTrue(hero.isGotHit(), "pool at " + pool.getX());
    }

    private static void stand(Player hero, float centre, float floor) {
        Rectangle body = hero.hitboxBounds();
        hero.position.add(centre - body.x - body.width / 2, floor - body.height - body.y);
        hero.velocity.setZero();
    }

    private void attempt(Level level, int room, TiledObject o, Move move, float beside) {
        level.memory.room = room;
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        level.objects.clear();
        level.bogs.clear(); // the room's own black water: it is tried as a type of its own, and so is a lodge's
        level.boss = null;
        Spawner.TYPES.get(o.type).maker().accept(level.spawner, o);
        Player hero = level.player;
        if (!place(level, o, move, beside)) return;
        h.held.clear();
        if (move == Move.RIGHT) h.held.add(Input.Keys.D);
        if (move == Move.LEFT) h.held.add(Input.Keys.A);
        List<Frame> last = new ArrayList<>(), all = new ArrayList<>();
        // A thrown thing asks about him before he moves and its hit lands a frame later: struck is where he stood when it asked.
        Rectangle now = hero.hitboxBounds(), before = new Rectangle(now), struck = new Rectangle(now);
        String where = o.type + " " + level.currentRoomName() + " " + o.id + " " + move + " " + beside;
        int alive = 0;
        for (int frame = 0; frame < FRAMES; frame++) {
            struck.set(before);
            before.set(now);
            level.update(STEP);
            now = hero.hitboxBounds();
            Frame seen = new Frame();
            level.showLethalZones(seen);
            last.add(seen);
            all.add(seen);
            if (seen.live()) lived.add(o.type);
            if (last.size() > MEMORY) last.remove(0);
            if (level.ground.touchesDeadline(now) || hero.sunk() > 0 || level.atRoomExit() || level.denDropDue()) return;
            if (hero.isGotHit()) {
                killed.add(o.type);
                Rectangle died = now;
                if (all.stream().limit(Math.max(0, all.size() - COMING_BEFORE)).anyMatch(f -> f.comes(died))) announced.add(o.type);
                boolean liveOnly = !BLAST_AND_GONE.contains(o.type) && !ENDS_WITH_THE_KILL.containsKey(o.type);
                float more = ENDS_WITH_THE_KILL.getOrDefault(o.type, 0f);
                Rectangle from = new Rectangle(before.x - more, before.y, before.width + 2 * more, before.height), to = now;
                if (last.stream().noneMatch(f -> f.touches(from, liveOnly) || f.touches(to, liveOnly) || f.touches(struck, liveOnly)))
                    problems.putIfAbsent(o.type + " kills outside", where + " frame " + frame + " hero " + now);
                return;
            }
            Rectangle inside = new Rectangle(now.x + 1, now.y + 1, now.width - 2, now.height - 2);
            alive = seen.touches(inside, true) ? alive + 1 : 0;
            if (alive >= ALIVE_IN_LIVE) problems.putIfAbsent(o.type + " does not kill", where + " frame " + frame + " hero " + now);
        }
    }

    /** Stands him on the floor by the object, or over it for a drop; false where there is no room for him. */
    private static boolean place(Level level, TiledObject o, Move move, float beside) {
        Player hero = level.player;
        Rectangle body = hero.hitboxBounds(), room = level.ground.bounds();
        float middle = o.polyline != null ? o.polyline[0] : o.x + o.width / 2, top = o.polyline != null ? o.polyline[1] - 1 : o.y + o.height / 2;
        float x = middle + beside - body.width / 2;
        if (x < room.x + 1 || x + body.width > room.x + room.width - 1) return false;
        float floor = level.ground.floorBelow(x, body.width, top);
        if (!(floor > room.y && floor <= room.y + room.height)) return false;
        float feet = move == Move.DROP ? top - DROP : floor;
        Rectangle at = new Rectangle(x, feet - body.height, body.width, body.height - 1);
        if (at.y < room.y || level.ground.blocksObject(at, false)) return false;
        hero.position.add(x - body.x, feet - body.height - body.y);
        hero.velocity.setZero();
        return true;
    }
}
