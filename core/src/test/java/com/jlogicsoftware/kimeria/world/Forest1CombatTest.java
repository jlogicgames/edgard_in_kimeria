package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.GuardStretch;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.environment.Checkpoint;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest-1 guard room (#104, D68): a RedMob stands in a low tunnel on the floor and a spore puffball's cloud covers exactly the places from which the
 * sword reaches it, so melee is a timed risk. The tunnel's roof is the optional route: a lever lowers a ladder to it, and over its far end a one-way ledge
 * holds the portal of the side room {@code forest-1-guard-cave} (#960, D260): a walker passes under it, a jump takes him in. The
 * floor (timed melee) is the required route and needs no charge. Ordinary keyboard input drives a scripted hero through the real shipped map; the times
 * are author (mastered) measurements, not novice playtests. Recipe and finding: docs/ROOMS.md and D68.
 *
 * <p>Y grows downward: the floor top is y 304, the tunnel's ceiling y 256 (48 px up, D167), the roof top y 192 (112 px up). Everything below is a map
 * coordinate (room 3 starts at x 2112).
 */
class Forest1CombatTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-guard"), ROOM_END = ROOM_X + 1248, START_X = ROOM_X + 96, FLOOR = 304, DECK = 192, TUNNEL_CEILING = 256;
    private static final float LEVER_X = ROOM_X + 128, LADDER_X = ROOM_X + 176, LADDER_CENTRE = ROOM_X + 184, CHECKPOINT_X = ROOM_X + 1168, SLAB_END = ROOM_X + 592;
    /** The one-way ledge 64 px over the roof and the portal standing on it (32 x 48). */
    private static final float LEDGE_X = ROOM_X + 484, LEDGE_Y = 128, LEDGE_WIDTH = 64, PORTAL_X = ROOM_X + 500, PORTAL_Y = 80;
    private static final float ROOF_LEFT = ROOM_X + 192, ROOF_RIGHT = ROOM_X + 448;
    /**
     * The stretch past the beetle's blast (#973, D271): a 48 px pit (x 2816-2864), 80 px of floor, then a 256 px pit (x 2944-3200) crossed by two stacked
     * one-way shelves (tops y 240 and 176, 64 px apart; x 2984-3016 and 3056-3088) and the far floor with the exit. The scripted hero jumps the first pit
     * from its lip, the floor to the first shelf from {@value #SHELF_A_TAKE_OFF}, the first shelf to the second from {@value #SHELF_B_TAKE_OFF} and
     * leaves the second from {@value #LEAVE_TAKE_OFF} (body centre x): every route that reaches the exit makes these four jumps after the beetle.
     */
    private static final float PIT1_LEFT = GuardStretch.PIT1_LEFT, PIT1_TAKE_OFF = GuardStretch.PIT1_TAKE_OFF, PIT2_LEFT = GuardStretch.PIT2_LEFT, PIT2_RIGHT = GuardStretch.PIT2_RIGHT;
    private static final float SHELF_A_TOP = GuardStretch.SHELF_A_TOP, SHELF_B_TOP = GuardStretch.SHELF_B_TOP;
    private static final float SHELF_A_TAKE_OFF = GuardStretch.SHELF_A_TAKE_OFF, SHELF_B_TAKE_OFF = GuardStretch.SHELF_B_TAKE_OFF, LEAVE_TAKE_OFF = GuardStretch.LEAVE_TAKE_OFF;
    /** Where the hero leaves the first shelf (a sweep changes it) and the jump counter of the route test; NaN and null are the ordinary route. */
    private float leaveFirst = Float.NaN;
    /** A hero who does not jump the second pit (the retry-cost test): he walks into it. */
    private boolean skipShelves;
    /** A hero who leaves the second shelf when the sinking bat is just past the window's edge (the retry-cost test). */
    private boolean unluckyLeap;
    /** A sinking bat at about this y: the hero comes down into it (swept: from y 165 to 189 it hits him, from 190 to 254 he lands on it). */
    private static final float UNLUCKY_Y = 168;
    private RouteJumps watch;
    /** The pit bat's direction and place, seen once per frame by {@link #answerStretch}. */
    private final GuardStretch.BatWatch batWatch = new GuardStretch.BatWatch();
    /** The guard's art x (its body is x + 6 .. x + 26); it never moves (range 0). The puffball (16 x 16 at x 2375) casts a cloud x 2373-2393. */
    private static final float GUARD_X = ROOM_X + 282, PUFF_X = ROOM_X + 263, CLOUD_LEFT = ROOM_X + 261, CLOUD_RIGHT = ROOM_X + 281;
    /** The hero waits (patient policies) with his centre at or left of this x, outside the cloud (its left edge is 2373; his body is 11 px wide). */
    private static final float WAIT_CENTRE = ROOM_X + 248;
    /** The puffball's authored phase and cycle (period 4 s: calm 2.2, swell 0.8, cloud 1.0). */
    private static final float PHASE = 2.82f, CALM_END = 2.2f;
    /** How much calm a patient hero wants left when he steps in: to walk in and swing (melee) or only to cross the cloud's width (a shot guard). */
    private static final float NEED_MELEE = 1.0f, NEED_CROSS = 0.5f;
    private static final float BUDGET = 20f;
    /** Pinned measurements (D68): scripted hero, 60 frames per second. A route may differ from these by at most this much (6 frames). */
    private static final float PIN_MARGIN = 0.1f;
    private static final float MELEE_S = 8.77f, SHOT_S = 8.27f, ROOF_S = 9.77f;
    private static final int IMPATIENT_OK = 33;
    private static final int RUNS = 108;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Set<Integer> held = h.held, pressed = h.pressed;
    private RangedStock stock;
    private RedMob theMob;
    private boolean actionWasDown;

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private void setLonger(boolean longer) throws Exception {
        var field = com.jlogicsoftware.kimeria.TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    private Player player() { return new Player(h.assets(), h.game(), 0, 0); }

    /** The whole level from a restart, standing at the guard room's entrance with {@code charges} fireballs. */
    private Level room(int charges) {
        stock = new RangedStock();
        stock.restore(charges);
        Level level = new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new, stock);
        level.enterNextRoom(player()); // forest-1-mob (#375) -> forest-1-deadfall (#363)
        level.enterNextRoom(player()); // -> forest-1-escalators
        level.enterNextRoom(player()); // -> forest-1-traps
        level.enterNextRoom(player()); // -> forest-1-lever (#418)
        level.enterNextRoom(player()); // -> forest-1-spider (#484)
        level.enterNextRoom(player()); // -> forest-1-bramble (#364)
        level.enterNextRoom(player()); // -> forest-1-climb (#484)
        level.enterNextRoom(player()); // -> forest-1-route
        level.enterNextRoom(player()); // -> forest-1-guard
        theMob = mob(level);
        return level;
    }

    private void frame(Level level) { level.update(STEP); pressed.clear(); }
    private void settle(Level level, int frames) { for (int i = 0; i < frames; i++) frame(level); }
    private Ladder ladder(Level level) { return level.ground.ladders.get(0); }
    private Lever lever(Level level) { return level.objects.stream().filter(Lever.class::isInstance).map(Lever.class::cast).findFirst().orElseThrow(); }
    private Puffball puff(Level level) { return level.objects.stream().filter(Puffball.class::isInstance).map(Puffball.class::cast).findFirst().orElseThrow(); }
    /** The room's guard; after a retry the level builds a new one, so this looks it up (a slain guard leaves the list, then the old one is returned). */
    private RedMob mob(Level level) { return level.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).findFirst().orElse(theMob); }
    private float feet(Level level) { Rectangle b = level.player.hitboxBounds(); return b.y + b.height; }
    private float centerX(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width / 2; }
    /** Since #349 the guard room ends at a RoomExit (the checkpoint moved to the tree room's top), at the x the checkpoint stood at. */
    private boolean won(Level level) { return level.atRoomExit(); }
    private boolean dead(Level level) { return level.player.isGotHit(); }
    private void alive(Level level) { assertFalse(dead(level), "died at " + level.player.position + " guard " + theMob.getState() + " cloud " + puff(level).currentPhase()); }
    private boolean onFloor(Level level) { return feet(level) > FLOOR - 2 && !level.player.onLadder(); }
    /** Puts the hero's body centre at {@code cx}. */
    private void putHero(Level level, float cx, float y) { level.player.position.set(cx - HeroBody.CENTRE, y); level.player.velocity.setZero(); }
    private boolean guardUntouched() { return theMob.getState() == RedMob.State.IDLE && theMob.getX() == GUARD_X; }

    /** A live enemy on the hero's row, ahead of him and closer than {@code within} px (body to body). */
    private boolean enemyAhead(Level level, float within) {
        Rectangle me = level.player.hitboxBounds();
        Rectangle en = theMob.hitboxBounds();
        return !theMob.isDefeated() && level.player.isOnGround() && en.x >= me.x && en.x - (me.x + me.width) < within
            && en.y < me.y + me.height && en.y + en.height > me.y;
    }

    /** A fresh Up, as the hint teaches (D126). */
    private int operate(Level level) {
        held.clear(); frame(level); held.add(Input.Keys.W); frame(level); // Up alone interacts (D126)
        held.clear(); frame(level);
        return 3;
    }

    private int walkToLever(Level level) {
        int frames = 0;
        while (!level.player.canInteract()) {
            held.clear(); held.add(centerX(level) > LEVER_X + 8 ? Input.Keys.A : Input.Keys.D);
            frame(level); alive(level);
            assertTrue(++frames < 60 * 30, "lever never came into reach at " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** Is the cloud far enough away for a hero who needs {@code need} seconds of calm? (Calm is cycle time 0 to 2.2 s; swell and cloud follow.) */
    private boolean calmFor(Level level, float need) { return puff(level).cycleTime() <= CALM_END - need; }

    /**
     * Since D170 (accepted by the author on 2026-11-30) running on past the beetle dies in its burst without the assist: the scripted
     * hero jumps this many frames after it commits (0 to 19 frames live, measured). {@code beetleJumpFrame} negative: he runs on.
     */
    private static final int BEETLE_JUMP_FRAME = 8, LAST_LIVING_BEETLE_JUMP = 19;
    private int beetleJumpFrame = BEETLE_JUMP_FRAME, committedFrames;

    /** Presses a fresh jump when the grounded hero stands at one of the stretch's take-off points (see {@link #PIT1_LEFT}). */
    private void answerStretch(Level level) {
        batWatch.observe(level);
        boolean clear = unluckyLeap ? batWatch.sinking() && batWatch.y() >= UNLUCKY_Y && batWatch.y() <= UNLUCKY_Y + 15 : batWatch.clear();
        if (GuardStretch.holds(level.player.hitboxBounds(), level.player.isOnGround(), clear)) held.remove(Input.Keys.D); // waits on the second shelf for the bat
        if (GuardStretch.jump(level.player.hitboxBounds(), level.player.isOnGround(), leaveFirst, skipShelves, clear)) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
    }

    private void answerBeetle(Level level) {
        Beetle b = beetle(level);
        if (b == null || !b.isCommitted()) { committedFrames = 0; return; }
        if (committedFrames++ == beetleJumpFrame) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
    }

    /**
     * The floor route with ordinary keys. A patient hero stops short of the cloud (his centre at or left of {@value #WAIT_CENTRE}) until the calm is
     * long enough ({@code need}), then walks in; with the guard alive he swings once from within 16 px of it; he never stops inside the cloud's width
     * except to swing. An impatient hero does not wait. Ends at the room exit or at his death (the caller checks).
     */
    private int floorRoute(Level level, boolean patient) {
        int frames = 0;
        actionWasDown = false;
        while (!won(level) && !dead(level)) {
            held.clear(); held.add(Input.Keys.D);
            boolean guardUp = !theMob.isDefeated();
            float need = guardUp ? NEED_MELEE : NEED_CROSS;
            boolean atWait = centerX(level) >= WAIT_CENTRE && centerX(level) <= WAIT_CENTRE + 4;
            if (patient && atWait && !calmFor(level, need)) held.clear();   // wait outside the cloud
            boolean melee = enemyAhead(level, 16);
            if (melee && !actionWasDown) pressed.add(Input.Keys.K);
            actionWasDown = melee;
            answerBeetle(level);
            answerStretch(level);
            frame(level);
            if (watch != null) watch.observe(level.player);
            assertTrue(++frames < 60 * 40, "the room exit was not reached from " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** The timed melee, patient: the required route. */
    private int meleeRoute(Level level) { int f = floorRoute(level, true); alive(level); return f; }

    /** The shot: fired from {@code fromX} (his centre) by a hero walking on, then the patient walk. */
    private int shotRoute(Level level, float fromX) {
        int frames = 0;
        boolean shot = false;
        actionWasDown = false;
        while (!won(level) && !dead(level)) {
            held.clear(); held.add(Input.Keys.D);
            if (!shot && centerX(level) >= fromX) { pressed.add(Input.Keys.L); shot = true; }
            boolean up = !theMob.isDefeated();
            boolean atWait = centerX(level) >= WAIT_CENTRE && centerX(level) <= WAIT_CENTRE + 4;
            if (atWait && (up || !calmFor(level, NEED_CROSS))) held.clear();
            answerBeetle(level);
            answerStretch(level);
            frame(level); frames++;
            assertTrue(frames < 60 * 40, "shot route stuck at " + level.player.position);
        }
        held.clear();
        alive(level);
        assertTrue(shot);
        return frames;
    }

    private int walkToLadder(Level level) {
        int frames = 0;
        while (centerX(level) < LADDER_CENTRE + 2) {
            held.clear(); held.add(Input.Keys.D);
            frame(level); alive(level);
            assertTrue(++frames < 60 * 20, "ladder unreachable from " + level.player.position);
        }
        held.clear();
        return frames;
    }

    private int climbTo(Level level, float feetTarget) {
        int frames = 0;
        while (feet(level) > feetTarget) {
            held.clear(); held.add(Input.Keys.W);
            frame(level); alive(level);
            assertTrue(++frames < 60 * 20, "climb stuck at " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** The roof route: lever, ladder, roof, under the portal's ledge, drop, room exit; never touches the floor under the roof or the portal. */
    private int roofRoute(Level level) {
        int frames = walkToLever(level);
        frames += operate(level);
        assertTrue(ladder(level).isLowered());
        frames += walkToLadder(level);
        frames += climbTo(level, DECK);
        held.clear(); frame(level); frames++;
        while (!won(level)) {
            held.clear(); held.add(Input.Keys.D);
            answerStretch(level);
            frame(level); alive(level);
            assertFalse(level.atDecoy(), "walking the roof never takes him in: " + level.player.position);
            assertTrue(++frames < 60 * 40, "roof walk stuck at " + level.player.position);
        }
        held.clear();
        return frames;
    }

    // ---- census and geometry ----

    @Test void theRoomHoldsOneLeverOneRaisedLadderOneTunnelWithAGuardAndAPuffballTheDecoyPortalAndTheRoomExitAndNothingElse() {
        Level level = room(0);
        assertEquals("forest-1-guard", level.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_END - ROOM_X, 368), level.ground.bounds());
        assertTrue(level.hasNextRoom(), "the tree room follows (#349): the guard room's checkpoint became its RoomExit");
        assertEquals(1, level.triggers.size());
        assertEquals(1, level.objects.stream().filter(Lever.class::isInstance).count());
        assertEquals(1, level.ground.ladders.size());
        assertEquals(0, level.ground.escalators.size());
        assertEquals(0, level.ground.fallingPlatforms.size(), "no one-shot support: the lever is a reversible toggle");
        assertEquals(3, level.objects.stream().filter(o -> o instanceof Enemy<?>).count(), "three monsters: the RedMob, past the tunnel the beetle (#327) and over the second pit the bat (#973)");
        assertEquals(1, level.objects.stream().filter(Bat.class::isInstance).count());
        assertEquals(1, level.objects.stream().filter(Beetle.class::isInstance).count());
        assertEquals(1, level.objects.stream().filter(Puffball.class::isInstance).count(), "one trap, the spore puffball: no thorns");
        assertEquals(1, level.objects.stream().filter(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.LethalHazard).count());
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.Wall));
        assertEquals(0, level.objects.stream().filter(Checkpoint.class::isInstance).count(), "the checkpoint is at the tree room's top (#349)");
        assertEquals(0, level.objects.stream().filter(FireballRefill.class::isInstance).count(), "the refill moved into the cave (#960), and there is no coin (coins feed the healer recipe)");
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.items.Collectable));
        assertFalse(ladder(level).isLowered());
        assertFalse(lever(level).isUp());
        assertEquals(LADDER_X, ladder(level).getX(), 0.01f);
        assertEquals(DECK, ladder(level).bottomY(), 0.01f, "raised: its foot hangs 112 px above the floor");
        assertEquals(GUARD_X, theMob.getX(), 0.01f);
        assertEquals(FLOOR, theMob.getY() + theMob.getHeight(), 0.01f, "the guard stands on the floor");
        assertTrue(theMob.hitboxBounds().x > ROOF_LEFT + 64 && theMob.hitboxBounds().x + theMob.hitboxBounds().width < ROOF_RIGHT, "inside the tunnel");
        Puffball puff = puff(level);
        assertEquals(PUFF_X, puff.getX(), 0.01f);
        assertEquals(PHASE, puff.cycleTime(), 0.05f, "the authored phase");
        assertEquals(4f, puff.period(), 0.01f);
        assertEquals(1f, puff.cloudSeconds(), 0.01f);
        Rectangle cloud = puff.cloudBounds();
        assertEquals(CLOUD_LEFT, cloud.x, 0.01f);
        assertEquals(CLOUD_RIGHT, cloud.x + cloud.width, 0.01f);
        var roof = level.ground.collisionBlocks.stream().filter(b -> b.getX() == ROOF_LEFT && b.getY() == 208).findFirst().orElseThrow();
        assertEquals(TUNNEL_CEILING, roof.getY() + roof.getHeight(), 0.01f);
        assertEquals(ROOF_RIGHT, roof.getX() + roof.getWidth(), 0.01f);
        assertEquals(new Rectangle(PORTAL_X, PORTAL_Y, 32, 48), level.roomLayout.decoyNamed("forest-1-guard-cave").rect(), "the portal over the far end of the roof (#960)");
        assertEquals(LEDGE_Y, PORTAL_Y + 48, 0f, "standing on its ledge");
        assertTrue(level.ground.collisionBlocks.stream().anyMatch(b -> b.isPlatform() && b.getX() == LEDGE_X && b.getY() == LEDGE_Y && b.getWidth() == LEDGE_WIDTH), "a one-way ledge");
        assertEquals(48, DECK - (LEDGE_Y + 16), 0f, "the roof walker's passage under it (D167)");
        Rectangle exit = LevelPlan.load(h.assets(), "forest-1").layout.rooms.get(9).exit(); // room 10 since #500 (D110), #375, #418, #363, #364 and #484
        assertEquals(CHECKPOINT_X, exit.x, 0.01f, "the exit stands 480 px right of where the checkpoint stood: the pit-and-shelves stretch of #973 lies before it");
        assertEquals(FLOOR, exit.y + exit.height, 0.01f, "it stands on the floor");
        assertEquals(START_X, level.player.position.x, 0.01f);
        assertEquals("", level.player.zoneHint(), "no hints");
    }

    @Test void theEntranceIsSafeAndFarFromTheTrapsAndTheExitIsClearOfTheRightWallAndTheDrop() {
        Level level = room(0);
        assertEquals(256, level.player.position.y, 0.01f);
        assertFalse(level.player.canInteract());
        settle(level, 60 * 9);   // two and a bit puffball cycles
        alive(level);
        assertEquals(START_X, level.player.position.x, 0.5f, "standing still at the entrance: nothing moves the hero");
        assertTrue(guardUntouched());
        assertTrue(CLOUD_LEFT - (START_X + 48) >= 117, "the cloud is far from the entrance's 48 px square");
        assertTrue(ROOM_END - 16 - (CHECKPOINT_X + 16) >= 48, "the exit is clear of the right wall");
        assertTrue(CHECKPOINT_X - SLAB_END >= 48, "and clear of where a hero drops off the slab's end");
    }

    @Test void theGuardNeverMovesAndOnlyStrikesAHeroWhoComesWithin6PxOfIt() {
        Level level = room(0);
        putHero(level, ROOM_X + 240, 256);                       // outside the cloud, 40 px short of the guard's body: stands for 10 s (2.5 cycles)
        for (int i = 0; i < 600; i++) { frame(level); alive(level); assertTrue(guardUntouched()); }
        // A hero at 7-17 px (the sword's reach beyond the whip's) is never touched by the whip: only by the cloud, which is what the room is about.
        float guardLeft = theMob.hitboxBounds().x;
        for (int gap = 7; gap <= 17; gap++) {
            Level l = room(0);
            putHero(l, guardLeft - gap - HeroBody.HALF, 256);
            for (int i = 0; i < 40; i++) { frame(l); assertTrue(!l.player.isGotHit() || puff(l).currentPhase() == Puffball.Phase.CLOUD, "gap " + gap); }
            assertTrue(guardUntouched(), "gap " + gap);
        }
    }

    @Test void theTunnelIsTooLowToJumpOverTheGuardOrToStompIt() {
        Level level = room(0);
        float maxX = 0;
        for (int i = 0; i < 60 * 20 && !dead(level); i++) {
            held.clear(); held.add(Input.Keys.D);
            if (i % 10 == 0) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
            if (centerX(level) >= WAIT_CENTRE && !calmFor(level, 0.6f) && centerX(level) < CLOUD_LEFT) held.remove(Input.Keys.D);
            if (centerX(level) > ROOM_X + 283) break;
            frame(level);
            maxX = Math.max(maxX, centerX(level));
            Rectangle body = level.player.hitboxBounds();
            if (body.x + body.width > ROOF_LEFT && body.x < ROOF_RIGHT)
                assertTrue(body.y >= TUNNEL_CEILING - 0.01f, "the hero cannot rise above the guard's top inside the tunnel: " + body);
        }
        assertFalse(theMob.isDefeated(), "no stomp is possible under a 48 px ceiling");
        assertTrue(maxX < GUARD_X + 6, "a jumping hero never gets past the guard: " + maxX);
    }

    /**
     * D167: the 48 px passage opens no way over the guard or the cloud. Standing or running jumps from under the roof, at several
     * moments and at every frame rate the game steps at, never carry a living hero past the guard, never stomp it, and never cross
     * the cloud while it is out.
     */
    @Sweep
    @Test void noJumpInTheTunnelPassesTheGuardStompsItOrClearsTheCloud() {
        int jumps = 0;
        for (float dt : new float[]{STEP, 1f / 30f, 1f / 144f, .05f}) {
            for (float cx = ROOF_LEFT + 8; cx <= GUARD_X; cx += 4)
                for (float jumpAt = 0; jumpAt <= .4f; jumpAt += .05f) {
                    Level level = room(0);
                    level.objects.remove(puff(level)); // the guard alone
                    putHero(level, cx, 256);
                    settle(level, 1);
                    boolean jumped = false;
                    for (float t = 0; t < 1.5f && !dead(level); t += dt) {
                        held.clear(); held.add(Input.Keys.D);
                        if (!jumped && t >= jumpAt) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; jumps++; }
                        level.update(dt); pressed.clear();
                        assertFalse(theMob.isDefeated(), "stomped from " + cx + " (jump " + jumpAt + ", step " + dt + ")");
                        if (!dead(level)) assertTrue(level.player.hitboxBounds().x < theMob.hitboxBounds().x + theMob.hitboxBounds().width,
                            "past the guard from " + cx + " (jump " + jumpAt + ", step " + dt + "): " + level.player.hitboxBounds());
                    }
                }
            for (float cx = CLOUD_LEFT - 40; cx <= CLOUD_LEFT - 8; cx += 4)
                for (float jumpAt = 0; jumpAt <= .2f; jumpAt += .025f) {
                    Level level = room(0);
                    level.objects.remove(theMob); // the cloud alone
                    while (puff(level).currentPhase() != Puffball.Phase.CLOUD) frame(level);
                    putHero(level, cx, 256);
                    boolean jumped = false;
                    for (float t = 0; t < .7f && !dead(level); t += dt) {
                        held.clear(); held.add(Input.Keys.D);
                        if (!jumped && t >= jumpAt) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; jumps++; }
                        level.update(dt); pressed.clear();
                    }
                    assertTrue(dead(level), "crossed the cloud from " + cx + " (jump " + jumpAt + ", step " + dt + "): " + level.player.hitboxBounds());
                }
        }
        held.clear();
        assertTrue(jumps > 600, "jumps tried: " + jumps);
    }

    @Test void theCloudCoversEveryPlaceFromWhichTheSwordReachesTheGuardAndTheTellIsTheShared0Point4SecondSwell() {
        Level level = room(0);
        Puffball puff = puff(level);
        Rectangle guard = theMob.hitboxBounds();
        // Sword reach: 17 px past the hero's body; whip: 6 px past the guard's. A hero stands at a gap of 7 to 17 px (and fractions between).
        int covered = 0, tried = 0;
        for (float gap = 7; gap <= 17; gap += 0.5f) {
            Rectangle body = new Rectangle(guard.x - gap - HeroBody.W, FLOOR - HeroBody.H, HeroBody.W, HeroBody.H);
            tried++;
            if (puff.cloudBounds().overlaps(body)) covered++;
        }
        assertEquals(tried, covered, "every standing place within the sword's reach and outside the whip's is inside the cloud's width");
        int calm = 0, swell = 0, cloud = 0;
        for (int i = 0; i < 4 * 60; i++) {
            switch (puff.currentPhase()) { case CALM -> calm++; case SWELL -> swell++; case CLOUD -> cloud++; }
            frame(level);
        }
        assertEquals(2.6f, calm * STEP, 0.05f);
        assertEquals(0.4f, swell * STEP, 0.05f);
        assertEquals(1.0f, cloud * STEP, 0.05f);
        for (boolean inCloud : new boolean[]{true, false}) {
            Level l = room(0);
            while ((puff(l).currentPhase() == Puffball.Phase.CLOUD) != inCloud) frame(l);
            putHero(l, guard.x - 12 - HeroBody.HALF, 256);
            frame(l); frame(l);
            assertEquals(inCloud, dead(l), "standing in the band, cloud out: " + inCloud);
        }
    }

    // ---- the choices and the numbers behind them ----

    private record Attempt(boolean alive, boolean guardDead, int frames) {}

    /** Waits {@code idle} frames at the entrance (so that the cloud is at a known phase), then puts the hero 30 px before the cloud and runs the floor route. */
    private Attempt meleeAfter(int idle, boolean patient) {
        Level level = room(0);
        settle(level, idle);
        putHero(level, ROOM_X + 218, 256);
        settle(level, 1);
        int frames = floorRoute(level, patient);
        return new Attempt(!dead(level), theMob.isDefeated(), frames);
    }

    @Test void aPatientMeleeAlwaysSucceedsAnImpatientOneDiesInAboutHalfTheCyclesAndTheWaitIsTheCost() {
        int cycleFrames = 240, step = 4, tried = 0, impatientOk = 0, patientOk = 0;
        long impatientFrames = 0, patientFrames = 0;
        StringBuilder window = new StringBuilder();
        for (int idle = 0; idle < cycleFrames; idle += step) {
            Attempt rash = meleeAfter(idle, false);
            Attempt careful = meleeAfter(idle, true);
            tried++;
            if (rash.alive && rash.guardDead) { impatientOk++; impatientFrames += rash.frames; }
            if (careful.alive && careful.guardDead) { patientOk++; patientFrames += careful.frames; }
            window.append(rash.alive && rash.guardDead ? 'K' : 'x');
        }
        System.out.printf(Locale.ROOT, "forest-1 guard room, melee from 30 px before the cloud, started 0, 4, .. 236 frames after the room began (K kill, x dead): %s%n"
            + "  impatient: %d of %d succeed, %.2f s on average when they do; patient (waits for 1.0 s of calm): %d of %d, %.2f s on average%n",
            window, impatientOk, tried, impatientFrames / (double) Math.max(1, impatientOk) * STEP, patientOk, tried, patientFrames / (double) Math.max(1, patientOk) * STEP);
        assertEquals(IMPATIENT_OK, impatientOk, "the impatient melees that succeed (33 of 60 phases since D169's shorter swing, 31 before): " + window);
        assertEquals(tried, patientOk, "a hero who waits for the calm always succeeds");
    }

    /** A real player's first walk: from the room's entry (no teleport, so the cloud is at its authored phase), idle {@code delay} frames, then hold Right and swing from 16 px. */
    private Attempt straightRun(int delay) {
        Level level = room(0);
        settle(level, delay);
        int frames = floorRoute(level, false);
        return new Attempt(!dead(level), theMob.isDefeated(), frames + delay);
    }

    @Test void aStraightRunFromTheRoomsEntryAlwaysMeetsTheSamePhaseSoItIsADeterministicFirstDeathAndWaitingASecondOrSoSucceeds() {
        StringBuilder row = new StringBuilder();
        int firstOk = -1, lastDead = -1;
        for (int delay = 0; delay <= 90; delay += 3) {
            Attempt a = straightRun(delay);
            boolean ok = a.alive && a.guardDead;
            row.append(ok ? 'K' : 'x');
            if (ok && firstOk < 0) firstOk = delay;
            if (!ok) lastDead = delay;
        }
        Attempt none = straightRun(0), same = straightRun(0);
        System.out.println("forest-1 guard room, a straight run from the room's entry after a delay of 0, 3, .. 90 frames (K kill, x dead): " + row
            + "; the delay-0 run dies at frame " + none.frames + " and takes the same course twice");
        assertFalse(none.alive, "holding Right from the entry and swinging from 16 px walks into the cloud: the first death");
        assertEquals(FIRST_DEATH_S, none.frames * STEP, PIN_MARGIN, "the card's first walk-in death (D68, D166): frame 63");
        assertEquals(none.alive, same.alive, "the retry replays the identical phase");
        assertEquals(FIRST_WORKING_DELAY, firstOk, "the first delay that works: " + row);
        assertEquals(6, lastDead, "every delay up to 6 frames (0.1 s) dies, every one from 9 frames (0.15 s) on works: " + row);
    }
    private static final int FIRST_WORKING_DELAY = 9;
    /** The first walk-in death of the card, pinned within {@link #PIN_MARGIN} (frame 63 since D166, the puffball's phase moved with the faster walk; 82 since #500, 101 before). */
    private static final float FIRST_DEATH_S = 1.05f;

    @Test void theMasteredMeleeNeedsNoChargeAndKillsTheGuardWithoutAHit() {
        Level level = room(0);
        int frames = meleeRoute(level);
        float seconds = frames * STEP;
        System.out.printf(Locale.ROOT, "forest-1 guard room, mastered melee (zero charges): %.2f s%n", seconds);
        assertTrue(won(level));
        assertTrue(theMob.isDefeated());
        assertEquals(0, stock.count());
        assertTrue(level.objects.stream().noneMatch(Fireball.class::isInstance));
        assertFalse(ladder(level).isLowered());
        assertEquals(MELEE_S, seconds, PIN_MARGIN);
    }

    @Test void aMistimedMeleeDiesInTheCloudAndRetryRestoresTheAuthoredRoomAndPhase() {
        Level level = room(0);
        settle(level, 10);                               // the swell is about to start (cycle time 2.2 s when he reaches the wait spot; the clock starts at phase 2.82, D68 and D166)
        putHero(level, ROOM_X + 218, 256);
        floorRoute(level, false);
        assertTrue(dead(level), "an impatient hero who steps into the band while the swell runs out is killed by the cloud");
        level.resetCurrentRoom(player());
        theMob = mob(level);
        assertEquals(PHASE, puff(level).cycleTime(), 0.05f, "the cycle restarts at its authored phase");
        assertFalse(theMob.isDefeated());
        assertEquals(GUARD_X, theMob.getX(), 0.01f);
        assertFalse(ladder(level).isLowered());
        assertEquals(START_X, level.player.position.x, 0.01f);
        settle(level, 90);
        float first = meleeRoute(level) * STEP;
        level.resetCurrentRoom(player());
        theMob = mob(level);
        settle(level, 90);
        assertEquals(first, meleeRoute(level) * STEP, STEP, "a retry reproduces the route time");
    }

    @Test void aShotFromAfarKillsTheGuardOutsideTheCloudAndTheHeroStillCrossesInTheCalm() {
        Level level = room(1);
        int frames = shotRoute(level, ROOM_X + 178);
        float seconds = frames * STEP;
        System.out.printf(Locale.ROOT, "forest-1 guard room, fireball from the ladder's foot, then the patient crossing: %.2f s%n", seconds);
        assertTrue(won(level));
        assertEquals(0, stock.count(), "one charge spent");
        assertTrue(theMob.isDefeated());
        assertEquals(SHOT_S, seconds, PIN_MARGIN);
        int ok = 0, tried = 0;
        for (int idle = 0; idle < 240; idle += 8) {
            Level l = room(1);
            settle(l, idle);
            putHero(l, ROOM_X + 168, 256);
            settle(l, 1);
            shotRoute(l, ROOM_X + 178);
            tried++;
            if (won(l) && !dead(l)) ok++;
        }
        System.out.println("forest-1 guard room, a shot then a patient crossing, " + tried + " start phases: " + ok + " succeed");
        assertEquals(tried, ok);
    }

    @Test void theRoofRouteSkipsTheTunnelTakesTheRefillAndNeedsNoChargeAtAnyPhase() {
        Level level = room(0);
        int frames = roofRoute(level);
        float seconds = frames * STEP;
        System.out.printf(Locale.ROOT, "forest-1 guard room, roof route: %.2f s%n", seconds);
        assertTrue(won(level));
        assertEquals(0, stock.count());
        assertTrue(guardUntouched());
        assertFalse(theMob.isDefeated());
        assertEquals(ROOF_S, seconds, PIN_MARGIN);
        assertTrue(ladder(level).isLowered());
        for (int idle = 0; idle < 240; idle += 24) {
            Level l = room(0);
            settle(l, idle);
            roofRoute(l);
            assertTrue(won(l));
        }
    }

    /** #960 (the author): the portal must not block the roof. A walker passes under its ledge both ways; a jump there lands in it. */
    @Test void theRoofWalkerPassesUnderThePortalBothWaysAndAJumpOnToTheLedgeTakesHimIn() {
        Level level = room(0);
        walkToLever(level); operate(level); walkToLadder(level); climbTo(level, DECK);
        for (int i = 0; i < 60 * 8 && centerX(level) < SLAB_END - 12; i++) {
            held.clear(); held.add(Input.Keys.D); frame(level); alive(level);
            assertFalse(level.atDecoy(), "walking under the ledge: " + level.player.position);
        }
        assertTrue(onSlab(level), "still on the roof, " + level.player.position);
        for (int i = 0; i < 60 * 8 && centerX(level) > ROOF_RIGHT - 40; i++) {
            held.clear(); held.add(Input.Keys.A); frame(level); alive(level);
            assertFalse(level.atDecoy(), "and walking back under it: " + level.player.position);
        }
        assertTrue(onSlab(level), "still on the roof, " + level.player.position);
        float first = -1, last = -1;
        int taken = 0;
        for (float at = ROOM_X + 368; at <= ROOM_X + 556; at += 4) {
            Level l = room(0);
            walkToLever(l); operate(l); walkToLadder(l); climbTo(l, DECK);
            boolean jumped = false, in = false;
            for (int i = 0; i < 60 * 8 && !in && centerX(l) < SLAB_END - 8; i++) {
                held.clear(); held.add(Input.Keys.D);
                Rectangle body = l.player.hitboxBounds();
                if (!jumped && l.player.isOnGround() && body.x + body.width >= at) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                frame(l);
                in = l.atDecoy();
            }
            if (in) { if (first < 0) first = at; last = at; taken++; }
        }
        held.clear();
        System.out.printf(Locale.ROOT, "forest-1 guard room: a jump pressed with the body's front at x %.0f to %.0f lands in the portal (%d of the 4 px steps)%n", first, last, taken);
        assertTrue(first >= 0 && last - first >= 64, "an easy jump: " + first + " to " + last);
    }

    private boolean onSlab(Level level) { return level.player.isOnGround() && Math.abs(feet(level) - DECK) < 1; }

    @Test void eachChoiceLeavesADifferentWorldAndEveryMasteredRouteFitsTheBudget() {
        Level melee = room(1);
        float meleeS = meleeRoute(melee) * STEP;
        int meleeCharges = stock.count(); boolean meleeDead = theMob.isDefeated(), meleeLadder = ladder(melee).isLowered();
        Level shot = room(1);
        float shotS = shotRoute(shot, ROOM_X + 178) * STEP;
        int shotCharges = stock.count(); boolean shotDead = theMob.isDefeated();
        Level roof = room(1);
        float roofS = roofRoute(roof) * STEP;
        int roofCharges = stock.count(); boolean roofDead = theMob.isDefeated(), roofLadder = ladder(roof).isLowered();
        System.out.printf(Locale.ROOT, "forest-1 guard room outcome (stock 1): melee %.2f s charges %d guard dead %s; shot %.2f s charges %d guard dead %s; roof %.2f s charges %d guard dead %s%n",
            meleeS, meleeCharges, meleeDead, shotS, shotCharges, shotDead, roofS, roofCharges, roofDead);
        for (float s : new float[]{meleeS, shotS, roofS}) assertTrue(s <= 12f && s <= BUDGET, "well inside the 20 s budget: " + s);
        assertEquals(1, meleeCharges); assertEquals(0, shotCharges); assertEquals(1, roofCharges);
        assertTrue(meleeDead && shotDead && !roofDead);
        assertTrue(!meleeLadder && roofLadder);
    }

    // ---- clearances for a standing, a jumping and a climbing hero ----

    private static float gap(Rectangle a, Rectangle b) {
        float dx = Math.max(0, Math.max(a.x - (b.x + b.width), b.x - (a.x + a.width)));
        float dy = Math.max(0, Math.max(a.y - (b.y + b.height), b.y - (a.y + a.height)));
        return (float) Math.hypot(dx, dy);
    }

    @Test void theTrapsAndTheGuardStayFortyEightPxClearOfTheLeversReachAndOfTheLadderForAStandingAJumpingAndAClimbingHero() {
        Level probe = room(0);
        Rectangle reach = null;
        for (float x = ROOM_X + 24; x < ROOM_END - 24; x += 2) {
            for (float y = 256 - 60; y <= 256; y += 4) {                 // standing, and every height of a jump over the lever
                putHero(probe, x, y);
                settle(probe, 2);
                if (probe.player.canInteract()) {
                    Rectangle b = new Rectangle(probe.player.hitboxBounds());
                    reach = reach == null ? b : reach.merge(b);
                }
            }
        }
        assertNotNull(reach);
        Rectangle climb = null;                                           // the climbing hero: every position from the foot to the top
        Level c = room(0);
        walkToLever(c); operate(c); walkToLadder(c);
        for (int i = 0; i < 60 * 8 && (c.player.onLadder() || feet(c) > DECK + 1 || climb == null); i++) {
            held.clear(); held.add(Input.Keys.W);
            frame(c);
            Rectangle b = new Rectangle(c.player.hitboxBounds());
            climb = climb == null ? b : climb.merge(b);
        }
        Rectangle guard = theMob.hitboxBounds();
        Rectangle danger = new Rectangle(guard.x - 6, guard.y, guard.width + 6, guard.height).merge(puff(c).cloudBounds());
        float toReach = gap(reach, danger), toClimb = gap(climb, danger);
        System.out.printf(Locale.ROOT, "forest-1 guard room: lever reach (standing and jumping) x %.1f-%.1f y %.1f-%.1f; the climber x %.1f-%.1f y %.1f-%.1f; the danger (guard, whip, cloud) x %.1f-%.1f y %.1f-%.1f; gaps %.1f px and %.1f px%n",
            reach.x, reach.x + reach.width, reach.y, reach.y + reach.height, climb.x, climb.x + climb.width, climb.y, climb.y + climb.height,
            danger.x, danger.x + danger.width, danger.y, danger.y + danger.height, toReach, toClimb);
        assertTrue(toReach >= 48, "the traps are " + toReach + " px from the lever's reach");
        assertTrue(toClimb >= 48, "and " + toClimb + " px from a climber");
        Rectangle cloud = puff(c).cloudBounds();
        assertTrue(cloud.x >= ROOF_LEFT && cloud.x + cloud.width <= ROOF_RIGHT, "the cloud lies wholly under the roof");
    }

    @Test void theRoofIsUnreachableWithoutTheLeverWhateverIsJumpedAgainstTheTunnelBlockOrTheLadder() {
        long seed = 12345;
        float highest = Float.MAX_VALUE;
        for (int run = 0; run < 40; run++) {
            Level level = room(0);
            putHero(level, ROOM_X + 24 + (run * 17) % 200, 256);          // x 2136-2336 on the floor, left of the tunnel and under the raised ladder
            int key = 0;
            for (int i = 0; i < 60 * 6 && !dead(level); i++) {
                if (i % 8 == 0) {
                    seed = seed * 6364136223846793005L + 1442695040888963407L;
                    key = (int) ((seed >>> 33) % 8);
                }
                held.clear();
                if ((key & 1) != 0) held.add(Input.Keys.D); else if ((key & 2) != 0) held.add(Input.Keys.A);
                if ((key & 4) != 0 || i % 8 == 0) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                // Up against the ladder or a wall (a wall is no grip, D121); not beside the lever, where a fresh Up pulls it (D126).
                if ((key == 3 || key == 7) && !level.player.canInteract()) held.add(Input.Keys.W);
                frame(level);
                highest = Math.min(highest, feet(level));
                assertFalse(level.player.onLadder(), "a raised ladder cannot be taken: " + level.player.position);
                assertFalse(feet(level) <= DECK + 2 && centerX(level) > ROOF_LEFT && centerX(level) < SLAB_END,
                    "the hero reached the roof without the lever: " + level.player.position + " run " + run + " frame " + i);
            }
        }
        System.out.println("forest-1 guard room, 40 fuzzed 6 s runs of jumps with the ladder raised: the highest the feet ever got was y " + highest);
        assertTrue(highest > DECK + 2, "the roof level (y 208) is never reached: " + highest);
        Level base = room(0);
        putHero(base, ROOF_LEFT - 8, 256);                                  // pressed against the tunnel block's left face, jumping on the spot
        for (int i = 0; i < 120; i++) {
            held.clear(); held.add(Input.Keys.D); held.add(Input.Keys.J); pressed.add(Input.Keys.J); held.add(Input.Keys.W);
            frame(base);
            assertTrue(feet(base) > TUNNEL_CEILING - 0.5f + 10 || !base.player.onLadder(), "no climbing the block's face");
        }
        assertTrue(feet(base) > DECK + 50, "pressed against the block's face the hero is still low: " + feet(base));
    }

    // ---- the zero-fireball guarantee and D26 ----

    @Test void everyRouteThatNeedsNoChargeWorksWithAnEmptyStock() {
        Level a = room(0); meleeRoute(a); assertTrue(won(a));
        Level b = room(0); roofRoute(b); assertTrue(won(b));
        assertEquals(0, stock.count(), "nothing changed the stock");
    }

    /** From wherever the hero stands (the ladder, the roof, the floor) to the room exit, patient, no lever, no charge. */
    private int recover(Level level) {
        int frames = 0;
        if (level.player.onLadder() || feet(level) < FLOOR - 2) {
            boolean right = centerX(level) > ROOF_LEFT + 20;
            while (!onFloor(level)) {
                held.clear();
                held.add(level.player.onLadder() ? Input.Keys.S : right ? Input.Keys.D : Input.Keys.A);
                frame(level);
                if (dead(level)) fail("died leaving the roof at " + level.player.position);
                assertFalse(level.atDecoy(), "taken into the portal at " + level.player.position);
                assertTrue(++frames < 60 * 20, "cannot leave the roof from " + level.player.position);
            }
            held.clear();
        }
        frames += floorRoute(level, true);
        alive(level);
        return frames;
    }

    @Test void everyLeverGuardCloudPhaseAndHeroStateStillReachesTheCheckpointWithZeroChargesAndWithoutRestartLevel() {
        String[] places = {"entrance", "ladder foot", "mouth of the tunnel", "ladder top", "roof above the tunnel", "slab under the portal's ledge", "right of the guard"};
        int runs = 0;
        for (int lever = 0; lever <= 2; lever++) {                    // pulls: 0 = raised, 1 = lowered, 2 = raised again
            for (boolean guardDead : new boolean[]{false, true}) {
                for (int where = 0; where < places.length; where++) {
                    if (where >= 3 && where <= 5 && lever != 1) continue;   // the roof is reached, so stood on, only with the ladder down
                    if (where == 6 && !guardDead) continue;                 // right of the guard needs the guard dead
                    for (int phase : new int[]{0, 70, 140, 210}) {          // where the cloud is in its cycle when the hero starts (0, 1.2, 2.3, 3.5 s)
                        String ctx = "lever pulls " + lever + ", guard " + (guardDead ? "dead" : "alive") + ", hero at the " + places[where] + ", cloud " + phase / 60f + " s on";
                        Level level = room(0);
                        if (lever > 0) { walkToLever(level); for (int p = 0; p < lever; p++) { operate(level); settle(level, 60); } }
                        if (guardDead) theMob.collidedWithActor(true);     // any kill goes through here: sword, fireball or stone
                        int initial = stock.count();
                        settle(level, phase);
                        float[][] at = {{START_X + HeroBody.CENTRE, 256}, {LADDER_CENTRE, 256}, {ROOM_X + 218, 256}, {LADDER_CENTRE, DECK - 48 - 1}, {ROOM_X + 338, DECK - 48 - 1}, {ROOM_X + 488, DECK - 48 - 1}, {ROOM_X + 368, 256}};
                        putHero(level, at[where][0], at[where][1]);
                        settle(level, 2);
                        assertFalse(level.atDecoy(), ctx + ": the place itself is not in the portal");
                        try { recover(level); } catch (AssertionError e) { throw new AssertionError(ctx + ": " + e.getMessage(), e); }
                        assertTrue(won(level), ctx);
                        assertTrue(stock.count() >= initial, ctx);
                        assertTrue(level.objects.stream().noneMatch(Fireball.class::isInstance), ctx + ": no charge needed");
                        runs++;
                    }
                }
            }
        }
        System.out.println("forest-1 guard room D26 sweep: " + runs + " runs, 0 failures, no Restart Level");
        assertEquals(RUNS, runs);
    }

    @Test void aSecuredKillAndASecuredLoweredLadderStayAsTheyWereAndTheExitStillWorks() {
        // Securing is the game's job, not the room's: a forward exit or a healer return calls keepPickups() and secureVisit(); then resetCurrentRoom
        // applies the snapshot as a revisit does.
        Level level = room(0);
        walkToLever(level); operate(level);
        level.keepPickups();
        level.memory.secure(level.player);
        level.resetCurrentRoom(player());
        assertTrue(ladder(level).isLowered(), "the ladder stays as left (D26)");
        assertTrue(lever(level).isUp());
        theMob = mob(level);
        assertFalse(theMob.isDefeated());
        settle(level, 90);
        meleeRoute(level);                                  // the floor still finishes, timed melee and all
        assertTrue(won(level));
        Level killed = room(0);
        meleeRoute(killed);                                 // guard killed, then the room exit secured the room
        killed.memory.secure(killed.player);
        killed.resetCurrentRoom(player());
        assertTrue(killed.objects.stream().noneMatch(o -> o instanceof RedMob m && !m.isDefeated()), "a secured kill stays a kill");
        Level taken = room(0);
        roofRoute(taken);
        taken.keepPickups();
        taken.memory.secure(taken.player);
        taken.resetCurrentRoom(player());
        assertTrue(ladder(taken).isLowered());
    }

    @Test void deathMidRoofRouteAfterTheLeverRaisesTheLadderAndResetsTheLever() {
        Level level = room(1);
        walkToLever(level); operate(level); walkToLadder(level); climbTo(level, DECK);
        for (int i = 0; i < 60; i++) { held.clear(); held.add(Input.Keys.D); frame(level); alive(level); }
        held.clear();
        assertTrue(ladder(level).isLowered());
        level.resetCurrentRoom(player());
        theMob = mob(level);
        assertFalse(ladder(level).isLowered());
        assertFalse(lever(level).isUp());
        assertEquals(1, stock.count());
        assertEquals(START_X, level.player.position.x, 0.01f);
    }

    @Test void restartLevelRebuildsTheGuardTheCloudAndTheLadderFromTheMap() {
        Level level = room(0);
        roofRoute(level);
        Level again = room(0);
        assertFalse(ladder(again).isLowered());
        assertFalse(theMob.isDefeated());
        assertEquals(PHASE, puff(again).cycleTime(), 0.05f);
        assertEquals(0, stock.count());
        settle(again, 1);
        meleeRoute(again);
        assertTrue(won(again));
    }

    @Test void theRoomIsEnteredFromTheRouteRoomExitAndRetriesStayInTheGuardRoom() {
        stock = new RangedStock();
        stock.restore(0);
        Level level = new Level(h.assets(), h.game(), player(), "forest-1", Rectangle::new, stock);
        level.enterNextRoom(player()); // forest-1-mob (#375) -> forest-1-deadfall (#363)
        level.enterNextRoom(player()); // -> forest-1-escalators
        level.enterNextRoom(player()); // -> forest-1-traps
        level.enterNextRoom(player());
        assertEquals("forest-1-lever", level.currentRoomName());
        level.enterNextRoom(player());
        assertEquals("forest-1-spider", level.currentRoomName());
        level.enterNextRoom(player());
        assertEquals("forest-1-bramble", level.currentRoomName());
        level.enterNextRoom(player());
        assertEquals("forest-1-climb", level.currentRoomName());
        level.enterNextRoom(player());
        assertEquals("forest-1-route", level.currentRoomName());
        assertTrue(level.hasNextRoom());
        level.enterNextRoom(player());
        assertEquals("forest-1-guard", level.currentRoomName());
        assertTrue(level.hasNextRoom(), "the tree room follows (#349)");
        level.resetCurrentRoom(player());
        assertEquals("forest-1-guard", level.currentRoomName());
        assertEquals(START_X, level.player.position.x, 0.01f);
        assertEquals(256, level.player.position.y, 0.01f);
    }

    @Test void theLeverIsOnlyEverInReachOnTheFloorAndNeverFromTheLadderOrTheRoof() {
        for (boolean lowered : new boolean[]{false, true}) {
            Level level = room(0);
            if (lowered) { walkToLever(level); operate(level); settle(level, 60); }
            for (float x = ROOM_X + 24; x < ROOM_END - 24; x += 4) {
                for (float y : new float[]{DECK - 48, 96 - 48}) {
                    putHero(level, x, y);
                    settle(level, 2);
                    if (level.player.canInteract()) fail("the lever is in reach from the ladder or the roof: x=" + x + " y=" + y);
                }
            }
        }
    }

    // ---- the beetle past the tunnel (#327, D100, D101) ----

    /** The beetle (24 x 16 at x 2632, offNeg 2, offPos 2 tiles): its centre crawls x 2612-2676, so its blast (80 px wide) covers at most x 2572-2716. */
    private static final float BEETLE_X = ROOM_X + 520, BEETLE_CENTRE_MIN = ROOM_X + 500, BEETLE_CENTRE_MAX = ROOM_X + 564, BLAST_LEFT_MIN = ROOM_X + 460, BLAST_RIGHT_MAX = ROOM_X + 604;
    /** Where a hero stands in the tunnel's mouth: his centre, 2.5 px of hitbox short of the tunnel's end (x 2560). */
    private static final float MOUTH_CENTRE = ROOM_X + 438;
    /** Pinned measurements (#327), scripted hero at 60 frames per second, held to {@link #PIN_MARGIN} like the D68 routes. */
    private static final float BEETLE_FIREBALL_S = 7.62f, BEETLE_LURE_S = 7.62f, BEETLE_DEATH_S = 4.28f, PIT_DEATH_S = 6.72f, BAT_DEATH_S = 10.45f;

    private Beetle beetle(Level level) { return level.objects.stream().filter(Beetle.class::isInstance).map(Beetle.class::cast).findFirst().orElse(null); }
    private float heroRight(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width; }

    /** Puts the hero in the tunnel's mouth facing right, standing. */
    private void toMouth(Level level) {
        putHero(level, MOUTH_CENTRE - 2, 256);
        held.clear(); held.add(Input.Keys.D); frame(level); held.clear();
        putHero(level, MOUTH_CENTRE, 256);
        settle(level, 2);
    }

    /** Stands still until the beetle has heard him and waits at its range's left end, facing him. */
    private int waitForTheBeetle(Level level) {
        int frames = 0;
        Beetle b = beetle(level);
        while (!(b.state() == Beetle.State.CHASE && b.centreX() <= BEETLE_CENTRE_MIN + 0.5f)) {
            held.clear(); frame(level); alive(level);
            assertTrue(++frames < 60 * 10, "the beetle never came to wait at its range end: " + b.state() + " " + b.centreX());
        }
        return frames;
    }

    private int walkToTheExit(Level level) {
        int frames = 0;
        while (!won(level)) {
            held.clear(); held.add(Input.Keys.D); answerStretch(level); frame(level); alive(level);
            assertTrue(++frames < 60 * 20, "exit not reached from " + level.player.position);
        }
        held.clear();
        return frames;
    }

    @Test void theBeetleCrawlsPastTheTunnelAndItsBurstNeverReachesTheTunnelTheRoofDropOrTheExit() {
        Level level = room(0);
        Beetle b = beetle(level);
        assertEquals(BEETLE_X, b.getX(), 0.01f);
        assertEquals(FLOOR, b.floorY(), 0.01f, "it crawls on the floor");
        assertEquals(BEETLE_CENTRE_MIN, b.rangeNeg() + Beetle.FRAME_WIDTH / 2, 0.01f);
        assertEquals(BEETLE_CENTRE_MAX, b.rangePos() + Beetle.FRAME_WIDTH / 2, 0.01f);
        assertEquals(BLAST_LEFT_MIN, BEETLE_CENTRE_MIN - 40, 0.01f);
        assertEquals(BLAST_RIGHT_MAX, BEETLE_CENTRE_MAX + 40, 0.01f);
        assertTrue(BLAST_LEFT_MIN > ROOF_RIGHT, "the tunnel is a shelter: no blast reaches inside it");
        assertTrue(BEETLE_CENTRE_MAX + 12 + Beetle.TRIGGER_REACH < SLAB_END, "a hero dropping off the roof's end lands clear of its trigger");
        assertTrue(BLAST_RIGHT_MAX + 48 < CHECKPOINT_X, "the exit is far from any blast");
        assertTrue(START_X + 48 + Beetle.HEAR_RADIUS < BEETLE_CENTRE_MIN, "it cannot hear the entrance");
        assertEquals(Beetle.State.CRAWL, b.state());
        for (int i = 0; i < 60 * 6; i++) {
            frame(level); alive(level);
            assertTrue(b.centreX() >= BEETLE_CENTRE_MIN - 0.01f && b.centreX() <= BEETLE_CENTRE_MAX + 0.01f, "inside its range: " + b.centreX());
        }
        assertEquals(Beetle.State.CRAWL, b.state(), "a hero at the entrance is never heard");
    }

    @Test void aHeroInTheTunnelMouthIsHeardButNeverHurt() {
        Level level = room(0);
        toMouth(level);
        Beetle b = beetle(level);
        boolean noticed = false;
        for (int i = 0; i < 60 * 10; i++) {
            frame(level); alive(level);
            noticed |= b.state() == Beetle.State.NOTICE;
            assertNotEquals(Beetle.State.WINDUP, b.state(), "it never reaches a hero in the tunnel");
        }
        assertTrue(noticed, "it hears him from the tunnel and shows it in its body first");
        assertEquals(Beetle.State.CHASE, b.state());
        assertEquals(BEETLE_CENTRE_MIN, b.centreX(), 0.5f, "it waits at its range end, facing him");
    }

    @Test void aFireballFromTheTunnelMouthKillsItQuietlyAndTheHeroWalksPastItsBody() {
        Level level = room(1);
        toMouth(level);
        int frames = waitForTheBeetle(level);
        pressed.add(Input.Keys.L); frame(level); frames++;
        Beetle b = beetle(level);
        while (b.state() != Beetle.State.DEAD) {
            frame(level); alive(level);
            assertTrue(++frames < 60 * 3, "the fireball did not kill it: " + b.state());
        }
        assertEquals(0, stock.count());
        assertTrue(b.isRemains(), "a quiet kill leaves its body (D101)");
        frames += walkToTheExit(level);
        assertFalse(b.isRemoved(), "the body is harmless and stays until he leaves the room");
        System.out.printf(Locale.ROOT, "forest-1 guard room, beetle by fireball from the tunnel mouth to the exit: %.2f s%n", frames * STEP);
        assertEquals(BEETLE_FIREBALL_S, frames * STEP, PIN_MARGIN);
    }

    @Test void theLureFromTheTunnelMouthBurstsItHarmlesslyAndCostsNoCharge() {
        Level level = room(0);
        toMouth(level);
        int frames = waitForTheBeetle(level);
        Beetle b = beetle(level);
        while (!b.isCommitted()) {
            held.clear(); held.add(Input.Keys.D); frame(level); alive(level);
            assertTrue(++frames < 60 * 5, "it never committed: " + b.state());
        }
        float committedAt = b.centreX();
        while (heroRight(level) >= committedAt - 40) {
            held.clear(); held.add(Input.Keys.A); frame(level); alive(level);
            assertTrue(++frames < 60 * 5, "no way back out of the blast");
        }
        held.clear();
        while (!b.isRemoved()) {
            frame(level); alive(level);
            assertTrue(++frames < 60 * 3, "it never burst");
        }
        assertTrue(heroRight(level) <= ROOF_RIGHT + 12, "he stepped back to the tunnel's mouth");
        frames += walkToTheExit(level);
        System.out.printf(Locale.ROOT, "forest-1 guard room, beetle lured from the tunnel mouth to the exit: %.2f s%n", frames * STEP);
        assertEquals(BEETLE_LURE_S, frames * STEP, PIN_MARGIN);
    }

    @Test void theMasteredFloorRoutesJumpTheBeetleAndItBurstsBehindTheHero() {
        for (boolean shot : new boolean[]{false, true}) {
            Level level = room(shot ? 1 : 0);
            Beetle b = beetle(level);
            if (shot) shotRoute(level, ROOM_X + 178); else meleeRoute(level);
            assertTrue(won(level));
            alive(level);
            assertTrue(b.isRemoved() || b.isCommitted(), "jumping on, he triggered it and left it to burst behind him (shot " + shot + "): " + b.state());
            System.out.printf(Locale.ROOT, "forest-1 guard room, floor route (shot %s): the beetle %s by the exit%n", shot, b.isRemoved() ? "has burst behind him" : "is winding up");
        }
    }

    /** D170: past it on foot is a death without the assist; a jump from 0 to 19 frames after it commits gets him by, a later one does not. */
    @Test void runningPastTheBeetleIsADeathWithoutTheAssistAndAJumpInTimeAnswersIt() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            beetleJumpFrame = -1;
            Level level = room(0);
            floorRoute(level, true);
            assertEquals(!longer, dead(level), "running on, assist " + longer);
            assertEquals(longer, won(level), "running on, assist " + longer);
        }
        setLonger(false);
        for (int jump = 0; jump <= LAST_LIVING_BEETLE_JUMP + 4; jump++) {
            beetleJumpFrame = jump;
            Level level = room(0);
            floorRoute(level, true);
            assertEquals(jump <= LAST_LIVING_BEETLE_JUMP, won(level), "a jump " + jump + " frames after the commit");
        }
        beetleJumpFrame = BEETLE_JUMP_FRAME;
    }

    /**
     * The card's retry cost for the beetle: from the room's start (x 2208), the mastered melee (the patient floor route), then a hero who stops
     * beside the beetle the moment it commits and dies in its burst. The time is from the entrance to the death.
     */
    @Test void aDeathInTheBeetlesBurstAfterTheMasteredMeleeIsACheapRetry() {
        Level level = room(0);
        Beetle b = beetle(level);
        int frames = 0;
        actionWasDown = false;
        while (!dead(level)) {
            held.clear();
            if (!b.isCommitted() && !b.isRemoved()) {
                held.add(Input.Keys.D);
                boolean atWait = centerX(level) >= WAIT_CENTRE && centerX(level) <= WAIT_CENTRE + 4;
                if (atWait && !calmFor(level, theMob.isDefeated() ? NEED_CROSS : NEED_MELEE)) held.clear();
                boolean melee = enemyAhead(level, 16);
                if (melee && !actionWasDown) pressed.add(Input.Keys.K);
                actionWasDown = melee;
            }
            frame(level);
            assertTrue(++frames < 60 * 20, "never died: " + b.state() + " at " + level.player.position);
        }
        assertTrue(theMob.isDefeated(), "the guard fell first: this is the beetle's death, not the cloud's");
        assertTrue(b.isRemoved(), "the burst killed him");
        System.out.printf(Locale.ROOT, "forest-1 guard room, death in the beetle's burst after the mastered melee: %.2f s from the entrance%n", frames * STEP);
        assertEquals(BEETLE_DEATH_S, frames * STEP, PIN_MARGIN);
        assertTrue(level.player.isGotHit(), "the hero was actually hit by the burst");
        assertTrue(frames * STEP <= 6.0f, "D105: a beat-3 first meeting states a retry of at most 6.0 s: " + frames * STEP);
    }

    @Test void theRoofRouteDropsPastTheBeetleWithoutTriggeringItAndReachesTheExitAlive() {
        Level level = room(0);
        Beetle b = beetle(level);
        int frames = walkToLever(level);
        frames += operate(level);
        frames += walkToLadder(level);
        frames += climbTo(level, DECK);
        held.clear(); frame(level); frames++;
        boolean committed = false, heard = false;
        while (!won(level)) {
            held.clear(); held.add(Input.Keys.D);
            answerStretch(level);
            frame(level); alive(level);
            assertFalse(level.atDecoy(), "walking the roof never takes him in: " + level.player.position);
            committed |= b.isCommitted();
            heard |= b.state() != Beetle.State.CRAWL;
            assertTrue(++frames < 60 * 40, "roof walk stuck at " + level.player.position);
        }
        assertFalse(committed, "a hero dropping off the roof's end lands clear of its trigger");
        assertFalse(b.isRemoved());
        assertEquals(0, stock.count());
        System.out.printf(Locale.ROOT, "forest-1 guard room, roof route past the beetle (heard %s): %.2f s%n", heard, frames * STEP);
        assertEquals(ROOF_S, frames * STEP, PIN_MARGIN);
    }

    // ---- the pit-and-shelves stretch after the beetle (#973, D271) ----

    /**
     * D271 (#973): the mastered melee asks for four counted jumps, seen by {@link RouteJumps}: the 48 px pit (x 2816-2864), the first shelf (top y 240), the
     * second (y 176, 64 px higher) and the leap from it over the rest of the 256 px pit (x 2944-3200). The hop over the beetle is on flat floor and not counted.
     */
    @Test void theMasteredRouteMakesFourCountedRequiredJumps() {
        watch = new RouteJumps();
        Level level = room(0);
        int frames = meleeRoute(level);
        assertEquals(MELEE_S, frames * STEP, PIN_MARGIN, "the same route as the beat time");
        List<Rectangle> solids = new ArrayList<>();
        for (var b : level.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        assertEquals(4, watch.required(solids, List.of()), "jumps: " + watch.jumps());
        watch = null;
    }

    /**
     * The pit bat (id 5611, #973; x 3232, bobbing between y 140 and 270, one trip every 5.2 s) hangs over the landing of the leap from the second shelf: the hero comes
     * down through its column 1.2 s after he leaves, and a bat in the way hits him or is stomped. The scripted hero waits on the shelf for
     * {@link GuardStretch.BatWatch#clear} (the bat rising, or sinking while still high: a window of 3.0 s) and crosses at every phase of the bat: swept over a whole trip, he lands on
     * the far floor every time, never stomps the bat and never waits more than 2.3 s.
     */
    @Sweep
    @Test void aHeroWhoWaitsOnTheSecondShelfForTheBatCrossesAtEveryPhaseOfItsTrip() {
        int longest = 0, stomps = 0;
        for (int phase = 0; phase < 320; phase++) {
            Level level = room(0);
            Bat bat = level.objects.stream().filter(Bat.class::isInstance).map(Bat.class::cast).findFirst().orElseThrow();
            putHero(level, ROOM_X + 788, 256);
            for (int f = 0; f < phase; f++) { held.clear(); frame(level); }
            int frames = 0;
            boolean landed = false;
            while (frames < 60 * 14 && !dead(level) && !landed) {
                held.clear(); held.add(Input.Keys.D);
                answerStretch(level);
                frame(level);
                frames++;
                landed = level.player.isOnGround() && centerX(level) > PIT2_RIGHT;
            }
            assertTrue(landed && !dead(level), "crossed at bat phase " + phase + " frames, at " + level.player.position);
            if (bat.isDefeated()) stomps++;
            longest = Math.max(longest, frames);
        }
        assertEquals(0, stomps, "no phase stomps the bat");
        assertTrue((longest - 161) * STEP <= 2.3f, "the longest wait on the shelf: " + (longest - 161) * STEP + " s");
    }

    /** A hero who does not wait (holds right and jumps at the leaving point whatever the bat does) is hit or lands on the bat in a good part of the phases (the blind runner's price). */
    @Test void aHeroWhoLeavesTheSecondShelfWithoutWatchingTheBatIsHitOrStompsTheBatInAboutAThirdToHalfOfItsPhases() {
        int hit = 0, tried = 0;
        for (int phase = 0; phase < 320; phase += 4) {
            Level level = room(0);
            Bat bat = level.objects.stream().filter(Bat.class::isInstance).map(Bat.class::cast).findFirst().orElseThrow();
            putHero(level, ROOM_X + 788, 256);
            for (int f = 0; f < phase; f++) { held.clear(); frame(level); }
            tried++;
            for (int f = 0; f < 60 * 8 && !dead(level); f++) {
                held.clear(); held.add(Input.Keys.D);
                Rectangle b = level.player.hitboxBounds();
                if (GuardStretch.jump(b, level.player.isOnGround(), leaveFirst, skipShelves, true)) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                frame(level);
                if (level.player.isOnGround() && centerX(level) > PIT2_RIGHT) break;
            }
            if (dead(level) || bat.isDefeated()) hit++;
        }
        assertTrue(hit * 3 >= tried && hit * 2 <= tried, "hit or stomped in " + hit + " of " + tried + " phases");
    }

    /** Hero put on the 80 px of floor between the pits, with the beetle long behind him: runs on with the stretch's jumps; true when he crosses the second pit. */
    private boolean crossesFrom(float centreX, boolean[] onSecond) {
        Level level = room(0);
        putHero(level, centreX, 256);
        settle(level, 4);
        for (int f = 0; f < 60 * 10 && !dead(level); f++) {
            held.clear(); held.add(Input.Keys.D);
            answerStretch(level);
            frame(level);
            Rectangle b = level.player.hitboxBounds();
            if (level.player.isOnGround() && Math.abs(b.y + b.height - SHELF_B_TOP) < 1) onSecond[0] = true;
            if (level.player.isOnGround() && centerX(level) > PIT2_RIGHT) return true;
        }
        return false;
    }

    /**
     * Both shelves are needed: the pit is 256 px, and no jump from the first shelf (64 px up) crosses it, so every hero who gets over it has stood on the
     * second shelf. Swept over every take-off along the first shelf.
     */
    @Test void noJumpFromTheFirstShelfCrossesThePitWithoutTheSecond() {
        for (float leave = ROOM_X + 876; leave <= ROOM_X + 900; leave += 2) {
            leaveFirst = leave;
            boolean[] onSecond = {false};
            boolean crossed = crossesFrom(ROOM_X + 788, onSecond);
            assertTrue(!crossed || onSecond[0], "crossed the pit without the second shelf, leaving the first at " + leave);
        }
        leaveFirst = Float.NaN;
    }

    /** The first shelf is not a knife edge: a jump from the floor at any body-centre x of a window gets him over, and the pit's lip is a window too. */
    @Test void theFirstPitAndTheFirstShelfAreJumpedFromWindows() {
        float lo = Float.NaN, hi = Float.NaN;
        for (float x = ROOM_X + 748; x <= ROOM_X + 832; x += 1) {
            Level level = room(0);
            putHero(level, ROOM_X + 768, 256);
            settle(level, 4);
            boolean ok = false;
            for (int f = 0; f < 60 * 10 && !dead(level) && !ok; f++) {
                held.clear(); held.add(Input.Keys.D);
                Rectangle b = level.player.hitboxBounds();
                boolean floor = level.player.isOnGround() && b.y + b.height > FLOOR - 1;
                if (floor && b.x + b.width / 2f >= x && b.x + b.width / 2f < PIT2_RIGHT) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                else answerStretch(level);
                frame(level);
                ok = level.player.isOnGround() && centerX(level) > PIT2_RIGHT;
            }
            if (ok) { if (Float.isNaN(lo)) lo = x; hi = x; }
        }
        System.out.printf(Locale.ROOT, "forest-1 guard room: the first shelf is reached from body centre x %.0f to %.0f%n", lo, hi);
        assertTrue(hi - lo >= 20, "a take-off window of at least 20 px for the first shelf: " + lo + " to " + hi);
        float pitLo = Float.NaN, pitHi = Float.NaN;
        for (float t = 0; t <= 60; t += 1) {
            Level level = room(0);
            putHero(level, ROOM_X + 628, 256);
            settle(level, 4);
            boolean ok = false;
            for (int f = 0; f < 60 * 10 && !dead(level) && !ok; f++) {
                held.clear(); held.add(Input.Keys.D);
                Rectangle b = level.player.hitboxBounds();
                if (level.player.isOnGround() && b.y + b.height > FLOOR - 1 && b.x + b.width >= PIT1_LEFT - t && b.x < PIT1_LEFT) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                else if (b.x + b.width / 2f > PIT1_LEFT + 48) answerStretch(level);
                frame(level);
                ok = level.player.isOnGround() && centerX(level) > PIT2_RIGHT;
            }
            if (ok) { if (Float.isNaN(pitLo)) pitLo = t; pitHi = t; }
        }
        System.out.printf(Locale.ROOT, "forest-1 guard room: the first pit is jumped from %.0f to %.0f px before its lip%n", pitLo, pitHi);
        assertTrue(pitHi - pitLo >= 20, "a take-off window of at least 20 px for the first pit: " + pitLo + " to " + pitHi);
    }

    /**
     * The card's retry cost for the stretch: the mastered melee, the beetle jumped and the first pit cleared, then a hero who does not jump the second pit
     * and falls in. The time is from the entrance to the death.
     */
    @Test void aFallIntoTheSecondPitAfterTheMasteredMeleeCostsTheRouteUpToIt() {
        skipShelves = true;
        Level level = room(0);
        int frames = 0;
        actionWasDown = false;
        while (!dead(level)) {
            held.clear(); held.add(Input.Keys.D);
            boolean atWait = centerX(level) >= WAIT_CENTRE && centerX(level) <= WAIT_CENTRE + 4;
            if (atWait && !calmFor(level, theMob.isDefeated() ? NEED_CROSS : NEED_MELEE)) held.clear();
            boolean melee = enemyAhead(level, 16);
            if (melee && !actionWasDown) pressed.add(Input.Keys.K);
            actionWasDown = melee;
            answerBeetle(level);
            answerStretch(level);
            frame(level);
            assertTrue(++frames < 60 * 30, "never died at " + level.player.position);
        }
        skipShelves = false;
        assertTrue(centerX(level) > PIT2_LEFT && centerX(level) < PIT2_RIGHT, "he fell into the second pit: " + level.player.position);
        System.out.printf(Locale.ROOT, "forest-1 guard room, fall into the second pit after the mastered melee: %.2f s from the entrance%n", frames * STEP);
        assertEquals(PIT_DEATH_S, frames * STEP, PIN_MARGIN);
    }

    /**
     * The card's retry cost for the bat: the mastered melee, the beetle jumped, both pits and both shelves cleared, then a leap from the second shelf into the sinking bat. The time is from the entrance to the death.
     */
    @Test void aHitByThePitBatAfterTheMasteredMeleeCostsTheWholeRoomAgain() {
        unluckyLeap = true;
        Level level = room(0);
        int frames = 0;
        actionWasDown = false;
        while (!dead(level)) {
            held.clear(); held.add(Input.Keys.D);
            boolean atWait = centerX(level) >= WAIT_CENTRE && centerX(level) <= WAIT_CENTRE + 4;
            if (atWait && !calmFor(level, theMob.isDefeated() ? NEED_CROSS : NEED_MELEE)) held.clear();
            boolean melee = enemyAhead(level, 16);
            if (melee && !actionWasDown) pressed.add(Input.Keys.K);
            actionWasDown = melee;
            answerBeetle(level);
            answerStretch(level);
            frame(level);
            assertTrue(++frames < 60 * 30, "never died at " + level.player.position);
        }
        unluckyLeap = false;
        assertTrue(centerX(level) > ROOM_X + 968 && centerX(level) < ROOM_X + 1148, "he was hit coming down over the far floor's edge: " + level.player.position);
        assertEquals(BAT_DEATH_S, frames * STEP, PIN_MARGIN, "from the entrance to the bat's hit");
    }
}
