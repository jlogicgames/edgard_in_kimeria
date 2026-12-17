package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.testsupport.JumpChains;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-copse} and {@code forest-fork} of forest-3 after #975 (D271 jumps, D272 shapes; the knots of #954, D220, stay). A scripted hero who looks before he acts
 * passes each with no charge whenever he sets off: he stands at the entrance for 0 to {@link #STARTS} frames first, and every one of
 * those starts must pass, in the room's own time, with both settings of the longer-warnings assist. The wrong answers to each knot
 * die, from every fourth of those starts ({@link #SAMPLE}); running back from a rolling trunk dies from every one. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class Forest3CopseForkRoomsTest extends Forest3RouteHero {

    // -- forest-glade and forest-ridge --

    // -- forest-copse --

    /** The copse hero: {@link ForestCopseRoute}; {@code shards} he stops short of the stone's shards. */
    private Hero copseHero(Level start, boolean shards) {
        ForestCopseRoute route = new ForestCopseRoute(start, true, shards);
        return (l, me) -> route.drive(l, h.held, h.pressed);
    }

    /** The pit, the second thorn root and the step under the decoy's ledge follow one another with no flat floor between them, beside the spider. */
    @Test void theCopseAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-copse", l -> copseHero(l, true));
        assertEquals(5, jumpsAndChain[0], "jumps");
        assertEquals(3, jumpsAndChain[1], "chain");
    }

    @Test void theCopseMasteredRouteTakesItsBeatTime() {
        assertAll(() -> assertEquals(17.25f, startZero("forest-copse", l -> copseHero(l, true), false), 0.02f), () -> assertEquals(17.25f, startZero("forest-copse", l -> copseHero(l, true), true), 0.02f));
    }

    @Sweep
    @Test void copseIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.17f, everyStart("forest-copse", l -> copseHero(l, true), false, 19.42f), PIN_MARGIN), () -> assertEquals(16.08f, everyStart("forest-copse", l -> copseHero(l, true), true, 19.65f), PIN_MARGIN));
    }

    @Sweep
    @Test void theCopseKillsAHeroWhoRunsIntoTheShards() { assertEquals(0, goodOfSample("forest-copse", l -> copseHero(l, false))); }

    // -- forest-fork --

    private Hero forkHero(Level start) { return forkHero(start, true, true, true); }

    private Hero forkHero(Level start, boolean bird, boolean calm, boolean teeth) {
        ForestForkRoute route = new ForestForkRoute(start);
        route.watchesBird = bird; route.waitsForCalm = calm; route.jumpsTheTeeth = teeth;
        return (l, me) -> route.drive(l, h.held, h.pressed);
    }

    /** The first root, the leg-hold, the second root and the shelf in front of the gate snail are four jumps in a row, beside the low bat; the two pits make six. */
    @Test void theForkAsksForJumps() {
        int[] jumpsAndChain = jumpsAndChain("forest-fork", this::forkHero);
        assertEquals(6, jumpsAndChain[0], "jumps");
        assertEquals(4, jumpsAndChain[1], "chain");
    }

    @Test void theForkMasteredRouteTakesItsBeatTime() {
        assertAll(() -> assertEquals(16.50f, startZero("forest-fork", this::forkHero, false), 0.02f), () -> assertEquals(17.08f, startZero("forest-fork", this::forkHero, true), 0.02f));
    }

    @Sweep
    @Test void forkIsPassedFromEveryStart() {
        assertAll(
            () -> assertEquals(16.10f, everyStart("forest-fork", this::forkHero, false, 18.98f), PIN_MARGIN),
            () -> assertEquals(16.67f, everyStart("forest-fork", this::forkHero, true, 19.18f), PIN_MARGIN));
    }

    @Sweep
    @Test void theForkKillsAHeroWhoLeavesOutAnyAnswer() {
        assertAll(
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, false, false, true)), "an eye for neither"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, false, true, true)) < SAMPLE / 4, "no eye for the magpie"),
            () -> assertTrue(goodOfSample("forest-fork", l -> forkHero(l, true, false, true)) < SAMPLE * 3 / 4, "no wait for the lance root: it burns a third of the time"),
            () -> assertEquals(0, goodOfSample("forest-fork", l -> forkHero(l, true, true, false)), "no jump over the leg-hold"));
    }

    /** The entrance of each room is safe: a hero who stands at the start for 25 s is never hurt. */
    @Test void theEntrancesAreSafe() { entrancesAreSafe("forest-copse", "forest-fork"); }
}
