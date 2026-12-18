package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the tests of the two side-room caves of {@code forest-2} and of the rooms their portals stand in share (#960): the way into a
 * cave through its decoy, a run of a {@link CaveHero}, the share of imprecise heroes who get out and the width of a hop's window.
 */
abstract class Forest2CaveRouteHero extends Forest2RouteHero {
    @AfterEach @Override protected void tearDown() { Shaders.dispose(); SoftDot.dispose(); super.tearDown(); }

    static final int[] SEEDS = {77, 4242, 9001, 31337};

    Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    Level room(String room) { return h.room("forest-2", room); }

    /** The cave entered through the decoy of {@code room}, as in the game. */
    Level cave(String room, String side) {
        Level level = room(room);
        enter(level, side);
        assertTrue(level.inSideRoom());
        assertEquals(side, level.sideRoomName());
        return level;
    }

    void enter(Level level, String side) {
        Rectangle r = level.roomLayout.decoyNamed(side).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    enum End { OUT, HIT, FELL, MISSED, STILL_THERE }

    End play(Level level, CaveHero hero, int maxFrames) { return play(level, hero, maxFrames, true); }

    /** {@code stopOnMiss}: a hop that lands off its ledge ends the run as MISSED; without it he is played on, as a player would be (the share counts only OUT). */
    End play(Level level, CaveHero hero, int maxFrames, boolean stopOnMiss) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (stopOnMiss && hero.missed()) return End.MISSED;
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.ground.bounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    /** Share of imprecise heroes (percent) who reach the exit. */
    double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 25, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    /** Number of 3 px steps of take-off x (45 either side of the nominal) that still get him past hop {@code k}, the others nominal. */
    int windowSteps(Level level, Factory factory, float[] at, int k, int stepsAfter) {
        float save = at[k];
        int n = 0;
        try {
            for (float x = save - 45; x <= save + 45; x += 3) {
                at[k] = x;
                level.resetCurrentRoom(fresh());
                level.roomRipple().clear();
                CaveHero hero = factory.make(level, 0, null);
                boolean past = false;
                for (int f = 0; f < 60 * 30 && !past; f++) {
                    h.held.clear();
                    h.pressed.clear();
                    hero.drive(h.held, h.pressed);
                    level.update(STEP);
                    if (hero.missed() || level.player.isGotHit() || level.player.hitboxBounds().y > level.ground.bounds().height) break;
                    past = hero.stepIndex() > stepsAfter || level.atRoomExit();
                }
                if (past) n++;
            }
        } finally {
            at[k] = save;
        }
        return n;
    }

    // ---- the portals are a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    /** Runs right from body centre {@code from} on a floor at {@code floorY}, jumps at {@code takeOff} with the key held, and says whether he met the portal or died on the way. */
    boolean entersThePortal(Level level, float from, float floorY, float takeOff, boolean runningStart) {
        level.player.position.set(from - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        boolean jumped = false;
        for (int f = 0; f < 150; f++) {
            h.held.clear();
            h.pressed.clear();
            float c = level.player.position.x + HeroBody.CENTRE;
            h.held.add(Input.Keys.D);
            if (!jumped && c >= takeOff) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true; }
            else if (jumped && f < 140) h.held.add(Input.Keys.J);
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) {
                assertTrue(jumped, "he died before the take-off at " + takeOff);
                return false;
            }
        }
        return false;
    }

    /** Hops straight up in place, again each time he lands, until the portal takes him or the frames run out: the way in is a climb he chooses. */
    boolean climbsIntoThePortal(Level level, float centreX, float floorY) {
        level.player.position.set(centreX - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        for (int f = 0; f < 600; f++) {
            h.held.clear();
            h.pressed.clear();
            if (level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) return false;
        }
        return false;
    }

    /** From beside the portal (D205): standing there takes him nowhere, and holding right (where the room is safe to walk) ends at the room's exit, not in the portal again. */
    void walkOnToTheExit(Level level, String room, boolean holdRight) {
        assertEquals(room, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
        if (!holdRight) return;   // the verge room has hazards on the floor: a walker who holds right is no test of the way back
        for (int f = 0; f < 60 * 20 && !level.atRoomExit(); f++) {
            h.held.clear();
            h.held.add(Input.Keys.D);
            level.update(STEP);
            assertFalse(level.atDecoy());
            assertFalse(level.player.isGotHit(), "at " + level.player.position);
        }
        assertTrue(level.atRoomExit(), "at " + level.player.position);
    }

    static final String CAVE = "forest-burrow-cave";

    static final String DEN = "forest-verge-den";
}
