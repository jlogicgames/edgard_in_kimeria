package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code swamp-fern}, room 4 of swamp-1: the old footbridge, the fern flower and the log it wakes, swarms, rotten boughs and two drowned men (#1267, D350). Scripted measurements, not playtests. */
class SwampFernTest extends SwampRouteHero {
    private Hero hero(Level start) { return hero(start, true); }

    /** Who looks jumps over the swarm when it is low on the log's way and waits for the drowned men; who does not only stands on the log. */
    private Hero hero(Level start, boolean looks) {
        SunkenLog log = log(start);
        RedMob first = all(start, RedMob.class).get(0), second = all(start, RedMob.class).get(1);
        MosquitoSwarm swarm = all(start, MosquitoSwarm.class).stream().filter(s -> s.isVertical).findFirst().orElseThrow();
        return armed(hop(205, 262), walkTo(424), reach(), walkTo(460), board(log), ride(log, looks ? swarm : null), hop(0, 742),
            walkTo(752), fallen(800), hop(842, 862), hop(874, 985), hop(1011, 1090), hop(1094, 1160), walkTo(1300));
    }

    private static SunkenLog log(Level level) { return (SunkenLog) level.ground.escalators.get(0); }

    /** One press at what stands before him. */
    private Step reach() {
        boolean[] done = {false};
        return (l, me) -> { if (done[0]) return true; h.held.add(Input.Keys.W); h.pressed.add(Input.Keys.W); done[0] = true; return false; };
    }

    /** Jumps on to the log once it is up and close to the near bank, and lets go over its back half. */
    private Step board(SunkenLog log) {
        int[] air = {0};
        return (l, me) -> {
            if (air[0] == 0) { if (!log.afloat() || log.getX() > 490) return false; jump(); walk(true); air[0] = 1; return false; }
            if (++air[0] > 4 && l.player.isOnGround()) return true;
            if (right(me) < log.getX() + 26) walk(true);
            return false;
        };
    }

    /**
     * Rides the log past {@code swarm}: he keeps short of its line, runs under it when it is high and jumps over it when it is low, and is done when he can jump for the far bank.
     * Without a swarm he only stands on the log until the bank is near.
     */
    private Step ride(SunkenLog log, MosquitoSwarm swarm) {
        float[] seen = {Float.NaN};
        int[] air = {0};
        return (l, me) -> {
            if (swarm == null) return log.getX() >= 632;
            float y = swarm.position.y, was = seen[0];
            seen[0] = y;
            if (air[0] > 0) {
                if (++air[0] > 4 && l.player.isOnGround()) air[0] = 0;
                else { if (right(me) < log.getX() + 56) walk(true); return false; }
            }
            if (me.x > swarm.position.x + swarm.getWidth()) { if (right(me) >= FAR_JUMP) return true; if (right(me) < log.getX() + 56) walk(true); return false; }
            boolean up = y < was, under = y + swarm.getHeight() + (up ? 0 : 4) <= me.y, over = y >= (up ? 260 : 249);
            if (log.getX() >= 578 && right(me) >= HOLD - 6 && right(me) <= HOLD + 9 && over) { jump(); walk(true); air[0] = 1; }
            else if (log.getX() >= 594 && (under || right(me) > HOLD + 9)) { if (right(me) < log.getX() + 62) walk(true); }
            else if (right(me) < HOLD - 4 && right(me) < log.getX() + 40) walk(true);
            else if (right(me) > HOLD && me.x > log.getX() + 1) walk(false);
            return false;
        };
    }

    /** Where he waits for the swarm, and from where a jump takes the far bank: his right edge. */
    private static final float HOLD = 596, FAR_JUMP = 660;

    @Test void theMasteredRoute() {
        int[] counted = jumpsAndChain("swamp-fern", this::hero);
        assertEquals(8, counted[0], "jumps");
        assertEquals(4, counted[1], "chain");
        assertEquals(15.33f, startZero("swamp-fern", this::hero, false), PIN_MARGIN);
    }

    /** The longer-warnings assist: he waits longer before a leading bough. */
    @Sweep
    @Test void theRoomIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.85f, everyStart("swamp-fern", this::hero, false, 15.82f), PIN_MARGIN), () -> assertEquals(14.27f, everyStart("swamp-fern", this::hero, true, 16.10f), PIN_MARGIN));
    }

    @Sweep
    @Test void whoOnlyStandsOnTheLogMeetsTheSwarmOnOneStartOfThree() { assertEquals(200, goodOfSample("swamp-fern", l -> hero(l, false)), "of " + SAMPLE); }

    /**
     * The swarms that hang high over the last part of the room ask for nothing: no bounce off a drowned man and no jump from any ground there reaches the air they fly in,
     * whichever way the hero steers and however deep he meets the man. Their air is the whole cloud over its whole way, with {@link #CLEAR} px round it.
     */
    @Sweep
    @Test void noBounceAndNoJumpReachesTheHighSwarms() {
        List<Rectangle> air = highAir();
        assertEquals(3, air.size(), "the high swarms past the log");
        int[] bounces = {0, 0, 0}; // off each man, and the jumps
        for (int mob = 0; mob < 2; mob++) for (int wait = 0; wait < 480; wait += 20) for (int drop = 30; drop <= 36; drop += 2) for (int off = -16; off <= 16; off += 16) for (int steer = -1; steer <= 1; steer++) {
            Level level = far();
            for (int f = 0; f < wait; f++) level.update(STEP);
            Rectangle body = all(level, RedMob.class).get(mob).hitboxBounds();
            place(level, body.x + body.width / 2 + off - HeroBody.W / 2, body.y - drop);
            level.player.velocity().y = 100;
            flies(level, steer, false, air, bounces, mob);
        }
        assertTrue(Math.min(bounces[0], bounces[1]) > 400, "bounces off each man: " + bounces[0] + ", " + bounces[1]);
        for (int x = 720; x < 1290; x += 10) for (int steer = -1; steer <= 1; steer++) {
            Level level = far();
            float ground = x < 836 ? 272 : x < 880 ? 256 : x >= 944 && x < 1024 ? 240 : x >= 1120 ? 208 : 0;
            if (ground == 0) continue;
            place(level, x, ground);
            flies(level, steer, true, air, bounces, 2);
        }
        assertTrue(bounces[2] > 100, "jumps: " + bounces[2]);
    }

    private static final float CLEAR = 6;
    private static final int SETTLED = 4;
    private Level last;

    /** The room rebuilt, the hero out of harm. */
    private Level far() {
        if (last == null) last = h.room("swamp-1", "swamp-fern");
        last.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        return last;
    }

    /** The air of each level swarm past the log's water. */
    private List<Rectangle> highAir() {
        Level level = far();
        List<MosquitoSwarm> swarms = all(level, MosquitoSwarm.class).stream().filter(s -> !s.isVertical && s.position.x > 720).toList();
        List<Rectangle> air = new ArrayList<>();
        for (MosquitoSwarm s : swarms) air.add(new Rectangle(s.position.x, s.position.y, s.getWidth(), s.getHeight()));
        for (int f = 0; f < 1200; f++) {
            level.update(STEP);
            for (int i = 0; i < swarms.size(); i++) air.get(i).merge(new Rectangle(swarms.get(i).position.x, swarms.get(i).position.y, swarms.get(i).getWidth(), swarms.get(i).getHeight()));
        }
        for (Rectangle a : air) a.set(a.x - CLEAR, a.y - CLEAR, a.width + 2 * CLEAR, a.height + 2 * CLEAR);
        return air;
    }

    /** Two seconds of flight, steering {@code steer} all the way; a jump is pressed once he stands. */
    private void flies(Level level, int steer, boolean jumps, List<Rectangle> air, int[] bounces, int kind) {
        h.invulnerable = true;
        boolean up = false;
        for (int f = 0; f < 120; f++) {
            h.held.clear(); h.pressed.clear();
            if (jumps && f == SETTLED) jump();
            if (steer != 0 && (up || jumps && f >= SETTLED)) walk(steer > 0);
            level.update(STEP);
            if (!up && level.player.velocity().y < 0) { up = true; bounces[kind]++; }
            Rectangle me = level.player.hitboxBounds();
            if (up) for (Rectangle a : air) assertFalse(a.overlaps(me), (jumps ? "a jump" : "a bounce") + " reaches a swarm's air " + a + " at " + me);
            if (up && level.player.isOnGround()) break;
        }
        h.invulnerable = false;
    }

    /** D26: with every plank of both footbridges gone, a plain jump from the edge crosses the water they lay over. */
    @Test void bothGapsAreCrossedWithoutThePlanks() {
        for (float[] gap : new float[][]{{140, 304, 186, 300, 272}, {960, 240, 1034, 1145, 1120}}) {
            Level level = h.room("swamp-1", "swamp-fern");
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            level.ground.fallingPlatforms.clear();
            place(level, gap[0], gap[1]);
            Hero route = script(hop(gap[2], gap[3]));
            h.invulnerable = true;
            for (int f = 0; f < 150; f++) frame(level, route);
            h.invulnerable = false;
            assertTrue(level.player.isOnGround() && right(level.player.hitboxBounds()) > gap[4], "he stands past x " + gap[4] + ": " + level.player.hitboxBounds());
        }
    }

    /** The author, 2026-12-31: a log missed as it leaves the bank is back soon. The longest wait on the bank, from the last moment to board it to the next. */
    @Test void aMissedLogIsBackWithinThreeSeconds() {
        Level level = h.room("swamp-1", "swamp-fern");
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        SunkenLog log = log(level);
        log.command(); log.begin();
        int away = 0, longest = 0;
        float fastest = 0;
        for (int f = 0; f < 1200; f++) {
            level.update(STEP);
            fastest = Math.max(fastest, Math.abs(log.riderVelocityX()));
            away = log.getX() > 500 ? away + 1 : 0;
            longest = Math.max(longest, away);
        }
        assertEquals(2.7f, longest * STEP, PIN_MARGIN);
        assertTrue(fastest > 2 * SunkenLog.CALM && fastest <= SunkenLog.HURRY, "it hurries: " + fastest);
    }

    /** The way in to the lodge is a choice (D205): no start of the learned route and no jump on to the log touches its portal, and a jump from the bank under it goes in. */
    @Test void thePortalOfTheLodgeIsOffTheRouteAndOneJumpAway() {
        for (int d = 0; d < 300; d += 20) {
            boolean[] in = {false};
            int frames = run(h.room("swamp-1", "swamp-fern"), d, l -> { Hero hero = hero(l); return (at, me) -> { in[0] |= at.atDecoy(); hero.act(at, me); }; });
            assertTrue(frames > 0 && !in[0], "start " + d + ": " + ended + ", in the portal: " + in[0]);
        }
        for (int x = 400; x <= 460; x += 4) assertFalse(reachesThePortal(x, true), "a held jump to the right from x " + x);
        for (int x = 190; x <= 206; x += 4) assertFalse(reachesThePortal(x, true), "a held jump off the first plank from x " + x);
        assertTrue(reachesThePortal(330, true), "a jump from the bank takes him in");
        assertFalse(reachesThePortal(330, false), "who walks passes under it");
    }

    private boolean reachesThePortal(float right, boolean jumps) {
        Level level = far();
        place(level, right - HeroBody.W, 304);
        h.invulnerable = true;
        boolean in = false;
        for (int f = 0; f < 90; f++) {
            h.held.clear(); h.pressed.clear();
            walk(true);
            if (jumps && f >= SETTLED && f < 30) { h.held.add(Input.Keys.J); if (f == SETTLED) h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            in |= level.atDecoy();
        }
        h.invulnerable = false;
        return in;
    }

    @Test void theEntranceIsSafe() { entrancesAreSafe("swamp-fern"); }
}
