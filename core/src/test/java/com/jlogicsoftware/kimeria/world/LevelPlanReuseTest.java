package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The harness parses the maps of a level once per JVM and builds every level of a test over a copy of that plan (#1119). That holds only while a copy is
 * its own: a test that adds an object to a room or changes a property, and a level played hard, reset and entered room by room, must leave the shared plan as it
 * was parsed, so that the next copy gives the runs of a fresh parse.
 */
class LevelPlanReuseTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int FRAMES = 60 * 8, RUNS = 6, JUMP_ONE_IN = 20, JUMP_HOLD = 12;
    private static final String[][] ROOMS = {{"forest-1", "forest-1-mob"}, {"forest-2", "forest-roost"}, {"forest-3", "forest-teeth"}};
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Level over(LevelPlan plan, String map, String room) { return h.roomOver(plan, map, room, () -> view); }

    /** Right held, jump pressed at random from a seed, a restart before each run: where the hero stands at the end of each run and whether he was hit. */
    private String play(Level level, int pass) {
        StringBuilder out = new StringBuilder();
        for (int r = 0; r < RUNS; r++) {
            Random random = new Random(31L * pass + r);
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            int jumpLeft = 0;
            for (int f = 0; f < FRAMES; f++) {
                h.held.clear();
                h.held.add(Input.Keys.D);
                if (jumpLeft == 0 && level.player.isOnGround() && random.nextInt(JUMP_ONE_IN) == 0) jumpLeft = JUMP_HOLD;
                if (jumpLeft > 0) { h.held.add(Input.Keys.J); jumpLeft--; }
                level.update(STEP);
                if (level.player.isGotHit()) break;
            }
            out.append(level.currentRoomName()).append('@').append(level.player.position.x).append(',').append(level.player.position.y).append(level.player.isGotHit() ? 'x' : '.').append(' ');
        }
        h.held.clear();
        return out.toString();
    }

    @Test void aCopyOfAPlanGivesTheRunsOfAFreshParseWhateverBecameOfEarlierCopies() {
        for (String[] where : ROOMS) {
            LevelPlan shared = LevelPlan.load(h.assets(), where[0]);
            over(shared.copy(), where[0], where[1]).map().layer("SpawnPoints").clear(); // a copy emptied of its monsters and traps
            for (int pass = 0; pass < 3; pass++) {
                String reused = play(over(shared.copy(), where[0], where[1]), pass);
                String fresh = play(over(LevelPlan.load(h.assets(), where[0]), where[0], where[1]), pass);
                assertEquals(fresh, reused, where[1] + " pass " + pass + ": a level built over a copy of a played plan differs from a fresh parse");
            }
        }
    }
}
