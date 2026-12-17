package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** A wolf killed in the air, in its jump bite or a route leap, comes down through a one-way perch to the floor of its route (#525, D165), in both wolf rooms. */
class WolfBodyFloorTest extends WolfFloorRuns {
    /** The jumps back of the sweep that kills it; since D167 the glade's jump bites follow the 18-frame one. */
    private static final int[] KILL_BACKS = {18, 24, 60};

    /** Runs the script and kills the wolf {@code after} frames into its first jump bite; true when it died, its body then checked. */
    private boolean killedInAJumpBite(Script s, int after) {
        int pounce = -1;
        while (s.frame < SECOND * 12 && !s.level.player.isGotHit() && !s.wolf.isDefeated()) {
            s.step();
            if (pounce < 0 && s.wolf.state() == Wolf.State.POUNCE) pounce = s.frame;
            if (pounce >= 0 && s.frame == pounce + after) s.wolf.collidedWithActor(true);
        }
        if (!s.wolf.isDefeated()) return false;
        settle(s);
        return true;
    }

    /** Killed at any quarter of its jump bite or after it, or anywhere along a route leap, the body comes down to a floor of its route. */
    @Sweep
    @Test void aBodyKilledInTheAirComesDownToItsFloorInBothRooms() {
        for (String room : new String[]{"forest-glade", "forest-ridge"}) {
            int killed = 0;
            float from = room.equals("forest-glade") ? GLADE_FROM : RIDGE_FROM;
            for (float x = from; x <= from + SPAN; x += X_STEP / 2)
                for (int after = 0; after <= 30; after += 6) for (int back : KILL_BACKS)
                    if (killedInAJumpBite(new Script(room, x, FIRST_JUMPS[1], back), after)) killed++;
            if (room.equals("forest-ridge"))
                for (float x = RIDGE_PERCH_FROM; x <= RIDGE_PERCH_FROM + PERCH_SPAN; x += PERCH_STEP / 2)
                    for (int after = 0; after <= 30; after += 6) for (int key : new int[]{Input.Keys.A, Input.Keys.D})
                        if (killedInAJumpBite(new Script(room, x, 12, key, false), after)) killed++;
            assertTrue(killed > 20, room + ": bodies were looked at: " + killed);
        }
        for (int leap = 0; leap < 2; leap++)
            for (int after = 0; after < 18; after++) {
                Script s = new Script("forest-ridge", RIDGE_X + 616, -1, SECOND * 60);
                s.level.player.position.y = PERCH - HERO_FRAME; // watching from the ledge while it comes down its two links
                int seen = 0, into = -1;
                while (s.frame < SECOND * 12 && !s.wolf.isDefeated()) {
                    boolean leaping = s.wolf.state() == Wolf.State.LEAP;
                    s.step();
                    if (!leaping && s.wolf.state() == Wolf.State.LEAP && seen++ == leap) into = 0;
                    else if (into >= 0) into++;
                    if (into == after) s.wolf.collidedWithActor(true);
                }
                assertTrue(s.wolf.isDefeated(), "killed in leap " + leap + ", " + after + " frames in");
                settle(s);
            }
    }

    /** Two seconds on, the body lies still on its leg's floor line. */
    private void settle(Script s) {
        for (int f = 0; f < SECOND * 2; f++) s.step();
        assertEquals(Wolf.State.DEAD, s.wolf.state());
        assertEquals(line(s.room, s.wolf), s.wolf.floorY(), SLACK, s.room + ": the body lies at x " + s.wolf.position.x);
    }
}
