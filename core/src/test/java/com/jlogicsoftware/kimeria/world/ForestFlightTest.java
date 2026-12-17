package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-flight} of forest-4: the bramble chase, the leading stone and the branches, and the way on to the boss (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestFlightTest extends Forest4RouteHero {

    /** The flight hero: {@code wait} he stops for the leading stone, {@code climb} he takes the branches (else he runs on along the floor), {@code stop} frames he stands still at x 470 once the wall is moving. */
    private Hero flightHero(Level start, boolean wait, boolean climb, int stop) {
        float B = start.ground.bounds().x;
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        int[] stood = {0};
        Step standing = (l, me) -> { if (stood[0]++ < stop) return false; return true; };
        Hero route = script(hop(B + 312, B + 390), hop(B + 466, B + 540), hop(B + 588, B + 700), standing, hop(B + 726, B + 840), hop(B + 856, B + 970), hop(B + 991, B + 1105), walkTo(B + 1170), waitFor(l -> !wait || leading.isSpent()),
            climb ? hop(B + 1296, B + 1358) : walkTo(B + 1400), hop(B + 1360, B + 1404), hop(B + 1402, B + 1450), walkTo(B + 1570));
        BrambleChase wall = find(start, BrambleChase.class);
        return (l, me) -> { route.act(l, me); float gap = me.x - wall.lethalEdge(); if (wall.phase() == BrambleChase.Phase.CHASE) flightGap = Math.min(flightGap, gap); };
    }

    private float flightGap = 1e9f;

    @Sweep
    @Test void flightIsPassedFromEveryStart() {
        flightGap = 1e9f;
        assertAll(() -> assertEquals(13.15f, everyStart("forest-flight", l -> flightHero(l, true, true, 0), false, 13.17f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "flight: required jumps"),
            () -> assertEquals(3, lastFacts[1], "flight: jump chain"),
            () -> assertTrue(flightGap > 200f && flightGap < 220f, "the hero keeps 2 s ahead of the wall at the closest: " + flightGap),
            () -> assertEquals(13.57f, everyStart("forest-flight", l -> flightHero(l, true, true, 0), true, 13.58f, -1, -1), PIN_MARGIN));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void flightPassesFromStartZero() {
        assertAll(() -> assertEquals(13.17f, startZero("forest-flight", l -> flightHero(l, true, true, 0), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(13.58f, startZero("forest-flight", l -> flightHero(l, true, true, 0), true, 7, 3), PIN_MARGIN));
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
        assertTrue(level.ground.bounds().contains(level.player.centerX(), level.player.centerY()), "he arrives inside the boss's room");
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
        assertTrue(level.ground.bounds().contains(level.player.centerX(), level.player.centerY()));
    }
}
