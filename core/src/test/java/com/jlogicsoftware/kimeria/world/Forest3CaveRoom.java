package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the cave tests of forest-3 share (#960): the way in through the portal, one run of a {@link CaveHero}, the share of
 * "imprecise" heroes who get out (each starts 0 to 59 frames late and every timed action is shifted by -12 to +12 frames, -26 to +26 px of
 * running, from a seeded generator) and the stand beside the portal after the way back. The share must meet the cave's aim within D277's
 * band, the aim +-3 points on the mean of the four seeds (the noise of 1000 tries is about 1.5 points a seed). A missed hop is played on, as a player would: only OUT counts.
 */
abstract class Forest3CaveRoom extends Forest3RouteHero {

    protected static final int[] SEEDS = {77, 4242, 9001, 31337};

    /** D277: an aim is met within 2 points, 3 still accepted. */
    protected static final double AIM_TOLERANCE = 3;

    protected static final int TRIES = 1000;

    protected void assertShareNear(double aim, Level level, Factory route, int timed, String name) {
        double sum = 0;
        for (int seed : SEEDS) sum += share(level, route, timed, seed, TRIES);
        double mean = sum / SEEDS.length;
        assertTrue(Math.abs(mean - aim) <= AIM_TOLERANCE, name + ": mean " + mean + " % against the aim " + aim + " %");
    }

    protected Level cave(String room, String side) {
        Level level = room(room);
        enter(level, side);
        assertTrue(level.inSideRoom());
        assertEquals(side, level.sideRoomName());
        return level;
    }

    protected void enter(Level level, String side) {
        Rectangle r = level.roomLayout.decoyNamed(side).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    protected enum End { OUT, HIT, FELL, MISSED, STILL_THERE }

    protected End play(Level level, CaveHero hero, int maxFrames) { return play(level, hero, maxFrames, true); }

    protected End play(Level level, CaveHero hero, int maxFrames, boolean stopOnMiss) {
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

    protected interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    protected double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 40, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    /** From beside the portal (D205): standing there takes him nowhere. The way back lands him on the room's own ledge, so he is not walked on. */
    protected void standClear(Level level, String room) {
        assertEquals(room, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }
}
