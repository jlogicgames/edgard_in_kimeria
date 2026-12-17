package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.player.Player;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bats, mosquito swarms and falling stones the author asked for in the caves of the Forest (#1103, #1104, D300): how many each filled cave holds, and that
 * half of its flyers threaten the hero while half only fill the air (of an odd number the odd one threatens).
 *
 * <p>A flyer threatens when what kills on it can touch the learned way: the hero's body in any frame of the learned run, or the room a standing hero and his
 * highest jump take up over any place he stands on in that run or over the cave's floor. A harmless one never comes there, whenever it is met. World Y grows downward.
 */
class CaveFlyersTest extends Forest2CaveRouteHero {
    /** Px the hero's feet rise in his highest jump, and frames that hold a whole round of every flyer. */
    private static final float BODY = Player.BODY_HEIGHT, JUMP = 77, STEP_ASIDE = 2;
    private static final int ROUND = 480, LONGEST_ROUTE = 60 * 40;

    private interface Driver { void drive(Set<Integer> held, Set<Integer> pressed); }
    private interface Learned { Driver way(Level level); }

    /** One filled cave: its level, the room its portal stands in, the author's numbers and the learned way through it. */
    private record Cave(String map, String room, String name, int bats, int swarms, int stones, Learned learned) {}

    private static final List<Cave> CAVES = List.of(
        new Cave("forest-1", "forest-1-guard", "forest-1-guard-cave", 5, 5, 2, level -> {
            ForestGuardCaveRoute way = new ForestGuardCaveRoute(level, 0, null, ForestGuardCaveRoute.FIRST_JUMP_AT, ForestGuardCaveRoute.SECOND_JUMP_AT);
            return (held, pressed) -> way.drive(level, held, pressed);
        }),
        new Cave("forest-2", "forest-burrow", CAVE, 7, 7, 6, level -> ForestBurrowCaveRoute.out(level, 0, null)::drive),
        new Cave("forest-2", "forest-verge", DEN, 8, 8, 6, level -> ForestVergeDenRoute.hero(level, 0, null)::drive));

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

    /** What the hero takes up on the learned way, and what he can reach with a jump from where he stands on it or on the floor. */
    private List<Rectangle> wayOf(Level level, Cave cave) {
        List<Rectangle> way = new ArrayList<>();
        for (Rectangle floor : floors(level)) way.add(new Rectangle(floor.x, floor.y - BODY - JUMP, floor.width, BODY + JUMP));
        Driver hero = cave.learned().way(level);
        for (int f = 0; f < LONGEST_ROUTE && !level.atRoomExit(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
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

    @Test void halfOfTheBatsAndHalfOfTheSwarmsThreatenAndTheRestNeverReachTheLearnedWay() {
        for (Cave cave : CAVES) {
            Level level = enter(cave);
            List<Enemy<?>> flyers = flyers(level);
            List<Rectangle> reaches = reaches(level);
            List<Rectangle> way = wayOf(enter(cave), cave);
            int bats = 0, swarms = 0;
            StringBuilder threats = new StringBuilder();
            for (int k = 0; k < flyers.size(); k++) {
                Rectangle reach = reaches.get(k);
                if (way.stream().noneMatch(reach::overlaps)) continue;
                boolean bat = flyers.get(k) instanceof Bat;
                if (bat) bats++; else swarms++;
                threats.append(bat ? " bat " : " swarm ").append(Math.round(reach.x));
            }
            assertEquals(List.of((cave.bats() + 1) / 2, (cave.swarms() + 1) / 2), List.of(bats, swarms), cave.name() + ": threatening bats, swarms:" + threats);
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
