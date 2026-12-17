package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bats, mosquito swarms and falling stones the author asked for in the caves of the Forest (#1103, #1104, D300): how many each filled cave holds, and that
 * half of its flyers threaten the hero while half only fill the air (of an odd number the odd one threatens).
 *
 * <p>A flyer threatens when what kills on it can touch the learned way: the hero's body in any frame of the learned run, or the room a standing hero and his
 * highest jump take up over any place he stands on in that run or over the cave's floor. A harmless one never comes where his head can be at all, from any floor,
 * ledge or platform of the cave, running jumps off their ends included ({@link CaveReach}), nor on the ways that fetch the page or the coin, whenever it is met;
 * a bounce off a monster, which throws him higher, is not counted.
 * Which flyer is which is pinned by its object id in the map. World Y grows downward.
 */
class CaveFlyersTest extends Forest2CaveRouteHero {
    /** Px the hero's feet rise in his highest jump, and frames that hold a whole round of every flyer. */
    private static final float BODY = Player.BODY_HEIGHT, JUMP = 77, STEP_ASIDE = 2;
    private static final int ROUND = 480, LONGEST_ROUTE = 60 * 40;

    private interface Driver { void drive(Set<Integer> held, Set<Integer> pressed); }
    private interface Learned { Driver way(Level level); }

    /** One filled cave: its level, the room its portal stands in, the author's numbers, the object ids of the flyers that threaten, the learned way through it and the ways that fetch something. */
    private record Cave(String map, String room, String name, int bats, int swarms, int stones, Set<Integer> threats, Learned learned, List<Learned> errands) {}

    private static final List<Cave> CAVES = List.of(
        new Cave("forest-1", "forest-1-guard", "forest-1-guard-cave", 5, 5, 2, Set.of(2922, 2923, 6235, 6238, 6239, 6240), level -> {
            ForestGuardCaveRoute way = new ForestGuardCaveRoute(level, 0, null, ForestGuardCaveRoute.FIRST_JUMP_AT, ForestGuardCaveRoute.SECOND_JUMP_AT);
            return (held, pressed) -> way.drive(level, held, pressed);
        }, List.of()),
        new Cave("forest-2", "forest-burrow", CAVE, 7, 7, 6, Set.of(9694, 9695, 9696, 9697, 9698, 9699, 9700, 9701), level -> ForestBurrowCaveRoute.out(level, 0, null)::drive,
            List.of(level -> ForestBurrowCaveRoute.withThePage(level, 0, null)::drive)),
        new Cave("forest-2", "forest-verge", DEN, 8, 8, 6, Set.of(6799, 6800, 6801, 9694, 9695, 9696, 9697, 9698), level -> ForestVergeDenRoute.hero(level, 0, null)::drive,
            List.of(level -> ForestVergeDenRoute.withTheCoin(level, 0, null)::drive)),
        new Cave("forest-3", "forest-ruts", "forest-ruts-cave", 11, 11, 4, Set.of(9737, 9738, 9739, 9740, 10437, 10438, 10439, 10440, 10441, 10442, 10443, 10444),
            level -> ForestRutsCaveRoute.out(level, 0, null)::drive, List.of()),
        new Cave("forest-3", "forest-tumble", "forest-tumble-cave", 9, 9, 8, Set.of(9719, 9720, 9721, 10437, 10438, 10439, 10440, 10441, 10442, 10443),
            level -> ForestTumbleCaveRoute.out(level, 0, null)::drive, List.of(level -> ForestTumbleCaveRoute.withThePage(level, 0, null)::drive)),
        new Cave("forest-3", "forest-thicket", "forest-thicket-cave", 13, 13, 8, Set.of(9762, 9765, 10437, 10438, 10439, 10440, 10441, 10442, 10443, 10444, 10445, 10446, 10447, 10448),
            level -> ForestThicketCaveRoute.out(level, 0, null)::drive, List.of()),
        new Cave("forest-3", "forest-copse", "forest-copse-den", 10, 10, 30, Set.of(3034, 3035, 9717, 9789, 10437, 10438, 10439, 10440, 10441, 10469), level -> {
            ForestCopseDenRoute way = new ForestCopseDenRoute(level, 100, 100);
            return (held, pressed) -> way.drive(level, held, pressed);
        }, List.of()),
        new Cave("forest-3", "forest-fork", "forest-fork-den", 12, 12, 10, Set.of(3945, 3946, 10437, 10438, 10439, 10440, 10441, 10442, 10443, 10444, 10445, 10446),
            level -> replay(ForkDenRoute.PATIENT), List.of(level -> replay(ForkDenRoute.DETOUR_PATIENT))));

    /**
     * The fork den's ways are lists of keys, replayed frame by frame. {@code PATIENT} and {@code DETOUR_PATIENT} were searched against the sweep, they are not ways a
     * player would learn: the learned one, {@code ESCAPE}, gets out in 9.75 % of imprecise tries ({@code ForkDenEscapeTest}).
     */
    private static Driver replay(int[][] route) {
        ForkDenRoute way = new ForkDenRoute(route, 0, null);
        int[] frame = {0};
        return (held, pressed) -> way.drive(frame[0]++, held, pressed);
    }

    private Level enter(Cave cave) {
        Level level = h.room(cave.map(), cave.room());
        enter(level, cave.name());
        assertEquals(cave.name(), level.sideRoomName());
        return level;
    }

    private static List<Enemy<?>> flyers(Level level) {
        List<Enemy<?>> out = new ArrayList<>();
        for (var o : level.objects) if (o instanceof Bat || o instanceof MosquitoSwarm) out.add((Enemy<?>) o);
        return out;
    }

    /** Everywhere each flyer can kill in a whole round, the hero standing at the entrance. */
    private List<Rectangle> reaches(Level level) {
        List<Enemy<?>> flyers = flyers(level);
        List<Rectangle> out = new ArrayList<>();
        for (Enemy<?> f : flyers) out.add(new Rectangle(f.hurtBounds()));
        h.held.clear();
        h.pressed.clear();
        for (int i = 0; i < ROUND; i++) {
            level.update(STEP);
            for (int k = 0; k < flyers.size(); k++) out.get(k).merge(flyers.get(k).hurtBounds());
        }
        return out;
    }

    /** The object ids of the flyers, in the order of {@link #flyers}: each starts where its object stands in the map. */
    private List<Integer> ids(Level level, Cave cave) {
        var objects = TiledMapData.load("tiles/forest/" + cave.name() + ".tmx", h.assets()).layer("SpawnPoints");
        Rectangle room = level.ground.bounds();
        List<Integer> out = new ArrayList<>();
        for (Enemy<?> f : flyers(level)) out.add(objects.stream().filter(o -> o.type.equals(f.getClass().getSimpleName())
            && Math.abs(o.x - f.position.x + room.x) < 1 && Math.abs(o.y - f.position.y + room.y) < 1).findFirst().orElseThrow().id);
        return out;
    }

    /** What the hero takes up on {@code errand}, and what he can reach with a jump from where he stands on it or on the floor. */
    private List<Rectangle> wayOf(Level level, Cave cave, Learned errand) {
        List<Rectangle> way = new ArrayList<>();
        for (Rectangle floor : floors(level)) way.add(new Rectangle(floor.x, floor.y - BODY - JUMP, floor.width, BODY + JUMP));
        Driver hero = errand.way(level);
        for (int f = 0; f < LONGEST_ROUTE && !level.atRoomExit(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), cave.name() + ": nothing hits him on a learned way");
            Rectangle body = new Rectangle(level.player.hitboxBounds());
            way.add(body);
            if (level.player.isOnGround()) way.add(new Rectangle(body.x - STEP_ASIDE, body.y - JUMP, body.width + 2 * STEP_ASIDE, body.height + JUMP));
        }
        assertTrue(level.atRoomExit(), cave.name() + ": the learned way leaves");
        return way;
    }

    private static List<Rectangle> floors(Level level) {
        Rectangle room = level.ground.bounds();
        List<Rectangle> out = new ArrayList<>();
        for (var b : level.ground.collisionBlocks) if (!b.isPlatform() && b.getY() == room.y + 304) out.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        return out;
    }

    @Test void everyFilledCaveHoldsTheAuthorsNumbers() {
        for (Cave cave : CAVES) {
            Level level = enter(cave);
            int bats = 0, swarms = 0, stones = 0;
            for (var o : level.objects) {
                if (o instanceof Bat) bats++;
                if (o instanceof MosquitoSwarm) swarms++;
                if (o instanceof FallingStone) stones++;
            }
            assertEquals(List.of(cave.bats(), cave.swarms(), cave.stones()), List.of(bats, swarms, stones), cave.name() + ": bats, swarms, stones");
        }
    }

    @Test void halfOfTheBatsAndHalfOfTheSwarmsThreatenOnTheLearnedWay() {
        for (Cave cave : CAVES) {
            Level level = enter(cave);
            List<Enemy<?>> flyers = flyers(level);
            List<Integer> ids = ids(level, cave);
            List<Rectangle> reaches = reaches(level), way = wayOf(enter(cave), cave, cave.learned());
            int bats = 0, swarms = 0;
            Set<Integer> threats = new TreeSet<>();
            for (int k = 0; k < flyers.size(); k++) {
                if (way.stream().noneMatch(reaches.get(k)::overlaps)) continue;
                threats.add(ids.get(k));
                if (flyers.get(k) instanceof Bat) bats++; else swarms++;
            }
            assertEquals(new TreeSet<>(cave.threats()), threats, cave.name() + ": the flyers that threaten on the learned way, by object id");
            assertEquals(List.of((cave.bats() + 1) / 2, (cave.swarms() + 1) / 2), List.of(bats, swarms), cave.name() + ": threatening bats, swarms");
        }
    }

    /** Wherever he stands in the cave, with any jump: a ledge off the learned way counts as much as one on it (the page lies on one). */
    @Test void theOtherHalfNeverComesWhereTheHeroCanBe() {
        CaveReach.Arc arc = CaveReach.measure(cave("forest-burrow", CAVE), h);
        float high = 0;
        for (float over : arc.over()) high = Math.max(high, over);
        assertEquals(JUMP, high, 1, "the measured jump is a full one");
        List<String> problems = new ArrayList<>();
        for (Cave cave : CAVES) {
            Level level = enter(cave);
            List<Integer> ids = ids(level, cave);
            List<Rectangle> reaches = reaches(level), errands = new ArrayList<>();
            float roomX = level.ground.bounds().x, roomY = level.ground.bounds().y;
            for (Learned errand : cave.errands()) errands.addAll(wayOf(enter(cave), cave, errand));
            CaveReach hero = CaveReach.of(enter(cave), h, arc);
            for (int k = 0; k < ids.size(); k++) if (!cave.threats().contains(ids.get(k))) {
                Rectangle kills = reaches.get(k), here = new Rectangle(kills.x - roomX, kills.y - roomY, kills.width, kills.height);
                if (hero.touches(here)) problems.add(cave.name() + ": flyer " + ids.get(k) + " kills down to y " + (here.y + here.height) + " over x " + here.x + " to " + (here.x + here.width)
                    + ", his head comes up to " + hero.head(here.x, here.x + here.width));
                if (errands.stream().anyMatch(kills::overlaps)) problems.add(cave.name() + ": flyer " + ids.get(k) + " is in the way of the page or the coin");
            }
        }
        assertEquals(List.of(), problems);
    }

    /** The longer warnings (an assist) move every stone and root of a cave: the learned way must still be one. Of the verge den none is known (#1108). */
    @Test void theLearnedWaysLeaveWithTheLongerWarningsToo() throws Exception {
        var longer = TrapWarnings.class.getDeclaredField("longer");
        longer.setAccessible(true);
        for (Cave cave : CAVES) {
            if (cave.name().equals(DEN)) continue;
            Level level = enter(cave);
            longer.setBoolean(h.game().trapWarnings(), true);
            wayOf(level, cave, cave.learned());
            for (Learned errand : cave.errands()) {
                Level again = enter(cave);
                longer.setBoolean(h.game().trapWarnings(), true);
                wayOf(again, cave, errand);
            }
            longer.setBoolean(h.game().trapWarnings(), false);
        }
    }

    /** They fill the air like animals, not like a grid: no two fly the same line. */
    @Test void noTwoFlyersOfACaveFlyAlike() {
        for (Cave cave : CAVES) {
            List<Rectangle> reaches = reaches(enter(cave));
            for (int a = 0; a < reaches.size(); a++) for (int b = a + 1; b < reaches.size(); b++)
                assertNotEquals(reaches.get(a), reaches.get(b), cave.name());
        }
    }
}
