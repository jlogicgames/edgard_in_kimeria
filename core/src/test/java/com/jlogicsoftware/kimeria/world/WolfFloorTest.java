package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The wolf never comes to rest off its floor (#525, D165), through the real maps of both wolf rooms: a jump bite whose arc ends
 * above a one-way perch passes down through it, drawn leaping until it lands. Its body, killed in the air: {@link WolfBodyFloorTest}.
 */
class WolfFloorTest extends WolfFloorRuns {
    /**
     * His jump back toward the perch, in frames into its recovery: early returns (18 to 30, the sweep before D166) and the late
     * ones that since D166 (a faster lunge and hero) set off most of the jump bites (54 to 72).
     */
    private static final int[] BACKS = {18, 24, 30, 54, 60, 66, 72};

    /**
     * The case seen in the running game: on the ridge floor at body x 6220 he jumps the first lunge, 1.2 s after its recovery
     * starts jumps back left on to the ledge, lets go as it coils and stands there. Its bite passes under him: it lands on the floor, never winds
     * up at him from the ledge, and gives him up.
     */
    @Test void aJumpBiteOverTheLedgeComesDownToTheFloorAndItDoesNotAttackFromTheLedge() {
        // Before D166 the case came from x 6220 at 22 frames (0.37 s) into the recovery, with D166 at 72; since D167 (the ledge 64 px
        // up) it comes from x 6250 at 18. The sweep below keeps the early returns (BACKS 18 to 30) under the floor rule. Since
        // D170 his first jump is 6 frames after the commit, not 18: the halved wind-up is over after 15.
        Script s = new Script("forest-ridge", RIDGE_X + 658, 6, 18);
        boolean pounced = false, gaveUp = false;
        int onLedge = 0, falling = 0, landed = 0;
        while (s.frame < SECOND * 20 && !gaveUp) {
            s.step();
            assertFalse(s.level.player.isGotHit(), "never bitten: frame " + s.frame);
            pounced |= s.wolf.state() == Wolf.State.POUNCE;
            if (s.heroOnThePerch()) onLedge++;
            if (s.wolf.state() == Wolf.State.RECOVER) {
                boolean inTheAir = s.wolf.floorY() < FLOOR - 2;
                assertEquals(inTheAir ? LEAP_FRAME : SHAKE_FRAME, s.wolf.frameIndex(),
                    "recovering, feet at " + s.wolf.floorY() + ", frame " + s.frame);
                if (inTheAir) falling++;
                else landed++;
            }
            gaveUp = pounced && s.wolf.state() == Wolf.State.TROT;
        }
        assertTrue(pounced && onLedge > SECOND && gaveUp, "it leapt, he stood on the ledge and it gave him up: " + pounced + " " + onLedge + " " + gaveUp);
        assertTrue(falling > 0 && landed > 0, "it recovered both while falling and on the floor: " + falling + " " + landed);
    }

    @Sweep
    @Test void inBothRoomsItNeverRestsAnywhereButItsFloorAfterJumpBitesOffAndOntoThePerch() {
        for (String room : new String[]{"forest-glade", "forest-ridge"}) {
            float from = room.equals("forest-glade") ? GLADE_FROM : RIDGE_FROM;
            int pounces = 0;
            for (float x = from; x <= from + SPAN; x += X_STEP)
                for (int jumpAt : FIRST_JUMPS)
                    for (int back : BACKS)
                        if (runsToAJumpBite(new Script(room, x, jumpAt, back))) pounces++;
            if (room.equals("forest-ridge"))
                for (float x = RIDGE_PERCH_FROM; x <= RIDGE_PERCH_FROM + PERCH_SPAN; x += PERCH_STEP)
                    for (int wait : HOP_WAITS)
                        for (int key : new int[]{Input.Keys.A, Input.Keys.D})
                            for (boolean jumps : new boolean[]{false, true})
                                if (runsToAJumpBite(new Script(room, x, wait, key, jumps))) pounces++;
            assertTrue(pounces > 20, room + ": the sweep does set off jump bites: " + pounces);
        }
    }

    /** Runs the script for 12 s, or until he is hit or leaves; true when the wolf made a jump bite. */
    private boolean runsToAJumpBite(Script s) {
        boolean pounced = false;
        while (s.frame < SECOND * 12 && !s.level.player.isGotHit() && !s.level.atRoomExit()) {
            s.step();
            pounced |= s.wolf.state() == Wolf.State.POUNCE;
        }
        return pounced;
    }
}
