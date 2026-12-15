package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.badlogic.gdx.math.Rectangle;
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
import com.jlogicsoftware.kimeria.testsupport.JumpChains;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The two wolf rooms of forest-3 reworked for #975 (D271 jumps, D272 shapes): {@code forest-glade} and {@code forest-ridge}. A
 * scripted hero who looks before he acts passes each with no charge whenever he sets off: he stands at the entrance for 0 to
 * {@link #STARTS} frames first, and every one of those starts must pass, in the room's own time, with both settings of the
 * longer-warnings assist. The wrong answers die, from every fourth of those starts ({@link #SAMPLE}). Scripted measurements, not
 * playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3WolfRoomsTest extends RouteHero {
    private static final float GLADE_X = RoomEdge.x("forest-3", "forest-glade");
    Forest3WolfRoomsTest() { super("forest-3"); }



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

    // -- the two wolf rooms --

    /** Of {@link #SAMPLE} starts, how many let a hero run past the glade's live wolf (the ridge's: {@link #RIDGE_PAST_THE_WOLF}). */
    private static final int GLADE_PAST_THE_WOLF = 81, RIDGE_PAST_THE_WOLF = 103;

    private Hero walker(WolfPerchRoute route) { return (l, me) -> route.drive(l, h.held, h.pressed); }

    @Sweep
    @Test void gladeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.62f, everyStart("forest-glade", l -> walker(new ForestGladeRoute(l)), false, 16.42f), PIN_MARGIN), () -> assertEquals(10.55f, everyStart("forest-glade", l -> walker(new ForestGladeRoute(l)), true, 16.35f), PIN_MARGIN));
    }

    @Test void theGladeIsPassedInItsBeatTime() {
        assertAll(() -> assertEquals(10.82f, startZero("forest-glade", l -> walker(new ForestGladeRoute(l)), false), PIN_MARGIN), () -> assertEquals(10.75f, startZero("forest-glade", l -> walker(new ForestGladeRoute(l)), true), PIN_MARGIN));
    }

    @Test void theRidgeIsPassedInItsBeatTime() {
        assertAll(() -> assertEquals(10.02f, startZero("forest-ridge", l -> walker(new ForestRidgeRoute(l)), false), PIN_MARGIN), () -> assertEquals(9.52f, startZero("forest-ridge", l -> walker(new ForestRidgeRoute(l)), true), PIN_MARGIN));
    }

    @Test void theGladeAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-glade", l -> walker(new ForestGladeRoute(l)));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void theGladeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.unhurdled(l, true, false))), "no jump over the leg-hold"),
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.unhurdled(l, false, true))), "no jump over the log: he stands against it"),
            () -> { for (float at = GLADE_X + 774; at <= GLADE_X + 802; at += 4) { float off = at; assertEquals(0, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.hasty(l, off))), "the stake jumped at a run from " + off + ": on under the stone"); } },
            () -> assertEquals(0, goodOfSample("forest-glade", l -> walker(new ForestGladeRoute(l, false))), "no jump over the stake"),
            () -> assertEquals(GLADE_PAST_THE_WOLF, goodOfSample("forest-glade", l -> walker(ForestGladeRoute.careless(l, 0))), 3, "the wolf run past alive: about a quarter of the starts find it trotting away"));
    }

    @Sweep
    @Test void ridgeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(10.02f, everyStart("forest-ridge", l -> walker(new ForestRidgeRoute(l)), false, 15.33f), PIN_MARGIN), () -> assertEquals(9.52f, everyStart("forest-ridge", l -> walker(new ForestRidgeRoute(l)), true, 14.85f), PIN_MARGIN));
    }

    @Test void theRidgeAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-ridge", l -> walker(new ForestRidgeRoute(l)));
        assertEquals(7, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Sweep
    @Test void theRidgeKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.unhurdled(l, 0))), "no jump over the first log: he stands against it"),
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.unhurdled(l, 1))), "no jump over the leg-hold"),
            () -> assertEquals(0, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.unhurdled(l, 2))), "no jump over the second log: he stands against it"),
            () -> assertEquals(RIDGE_PAST_THE_WOLF, goodOfSample("forest-ridge", l -> walker(ForestRidgeRoute.careless(l, 0))), 3, "the wolf run past alive"));
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() {
        for (String room : new String[]{"forest-glade", "forest-ridge"}) {
            Level level = h.room("forest-3", room);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (int f = 0; f < 60 * 25; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); assertFalse(dead(level), room + ": the hero standing at the entrance is hurt at frame " + f); }
        }
    }
}
