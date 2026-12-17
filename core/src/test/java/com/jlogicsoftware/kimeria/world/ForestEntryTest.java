package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-entry}: Its knot (#947, D220), one spot where the floor and the air are both dangerous and only a short window lets the hero through: a
 * scripted hero who looks before he acts passes with no charge whenever he sets off, with and without the longer-warnings assist. He stands
 * at the entrance for 0 to {@link #WAIT_STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestEntryTest extends Forest2RouteHero {
    private static final float FLOOR = 304;

    ForestEntryTest() { super(WAIT_RUN_FRAMES); }

    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float ENTRY = RoomEdge.x("forest-2", "forest-entry");

    // -- forest-entry: the last pit (x 560-608) with a leg-hold on its far lip (x 624-656, its teeth x 628-652) --

    private static final float LIP = ENTRY + 560, TEETH_RIGHT = ENTRY + 652, STRIP_LEFT = ENTRY + 542, STRIP_RIGHT = ENTRY + 558;

    /** Jumps the cover, the stair's first step and the last pit (from the pit's lip), and stands short of the first leg-hold until it snaps empty. */
    private Hero entryHero(Level start) {
        Sword sword = new Sword(true);
        LegHold first = start.objects.stream().filter(LegHold.class::isInstance).map(LegHold.class::cast)
            .min(java.util.Comparator.comparingDouble(LegHold::getX)).orElseThrow();
        float[] takeOffs = {ENTRY + 97, ENTRY + 242, ENTRY + 552, ENTRY + 662};
        int[] next = {0};
        return (level, me) -> {
            float teeth = first.openBoxInto(new Rectangle()).x;
            boolean waits = feet(me) > FLOOR - 20 && right(me) < teeth && right(me) > teeth - 16 && first.phase() != LegHold.Phase.SHUT;
            if (!waits) walk(true);
            if (next[0] < takeOffs.length && me.x >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theEntryRoomIsPassedFromEveryStart() { everyStartWaiting("forest-entry", this::entryHero, 5.95f, 6.37f, 600, TEETH_RIGHT, 1f); }

    /** A running jump over the last pit from the body's left edge at {@code x}: true when he lives to reach the exit. */
    private boolean pitJumpLives(Level level, float x) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        // The first leg-hold stands just before the strip (its teeth x 500-524): it is snapped, so he may leave from its shut jaws too.
        for (var o : level.objects) if (o instanceof LegHold trap && trap.getX() < x) trap.snapFromAfar();
        for (int f = 0; f < 12; f++) level.update(STEP);
        place(level, x, FLOOR);
        boolean jumped = false, terraced = false;
        for (int f = 0; f < 120; f++) {
            h.held.clear(); h.pressed.clear();
            if (f > 5) walk(true);
            if (f > 5 && !jumped) { jump(); jumped = true; }
            else if (jumped && !terraced && level.player.isOnGround() && level.player.hitboxBounds().x >= ENTRY + 662) { jump(); terraced = true; } // the terrace at the exit (#974)
            level.update(STEP);
            if (dead(level)) return false;
            if (level.atRoomExit()) return true;
        }
        return false;
    }

    /** A short jump over the last pit lands in the second leg-hold's teeth; the strip by the lip from which the jump clears them is at least 16 px. */
    @Test void aShortJumpOverTheEntryRoomsLastPitLandsInTheTeeth() {
        Level level = h.room("forest-2", "forest-entry");
        float first = Float.NaN, last = Float.NaN;
        StringBuilder strip = new StringBuilder();
        for (float x = ENTRY + 500; x < LIP; x += 2) {
            boolean lives = pitJumpLives(level, x);
            strip.append(lives ? 'o' : 'x');
            if (lives) { if (Float.isNaN(first)) first = x; last = x; }
        }
        System.out.println("KNOT entry take-offs from x 500 in 2 px steps: " + strip);
        assertTrue(strip.toString().matches("x+o+x*"), "too early is the teeth, then every take-off to the lip clears them: " + strip);
        assertTrue(first <= STRIP_LEFT && last >= STRIP_RIGHT, "the strip: " + first + " to " + last);
    }
}
