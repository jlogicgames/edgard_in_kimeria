package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.player.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import org.junit.jupiter.api.Test;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #852 (D206, amending D123): in {@code forest-gate} the exit portal is not there until a lever opens it. The portal is dormant at the room's
 * start, the pull grows it from the centre of its oval in {@link PortalFx#GROW_SECONDS}, the exit is live only when it has grown, and a death, a
 * restart or a collection return shuts it again. No state leaks to a room that has no gate.
 *
 * <p>Its knot (#947, D220), one spot where the floor and the air are both dangerous and only a short window lets the hero through: a
 * scripted hero who looks before he acts passes with no charge whenever he sets off, with and without the longer-warnings assist. He stands
 * at the entrance for 0 to {@link #WAIT_STARTS} frames first; a start on which the script is caught is a start on which he waits for the
 * next good one, and that wait counts. Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestGateTest extends Forest2RouteHero {
    ForestGateTest() { super(WAIT_RUN_FRAMES); }

    private static final float FLOOR = 304;

    /** The room's left edge (#977): every x below is it plus the distance inside the room. */
    private static final float GATE = RoomEdge.x("forest-2", "forest-gate");

    private static final String MAP = "forest-2", ROOM = "forest-gate";

    private static final int GROW_FRAMES = Math.round(PortalFx.GROW_SECONDS / STEP);

    private Level gate() { return h.room(MAP, ROOM); }

    private Player freshPlayer() { return new Player(h.assets(), h.game(), 0, 0); }

    private static void standOnExit(Level level) {
        level.player.position.set(level.portal().centreX() - level.player.size.x / 2, level.portal().centreY() - level.player.size.y / 2);
    }

    private static void run(Level level, int frames) { for (int i = 0; i < frames; i++) level.update(STEP); }

    /** The lever is pulled and its light has run to the portal (D332): 96 px in 0.12 s. */
    private static void pull(Level level) {
        boolean first = level.exitDormant();
        level.activateTrigger(level.triggers.get(0));
        if (!first) return;
        assertTrue(!level.exitDormant() && !level.portal().growing(), "the lever is down at once, the portal waits for the light");
        int frames = 0;
        while (!level.portal().growing()) { level.update(STEP); assertTrue(++frames <= 8, "the light is late"); }
        assertTrue(frames >= 7, "the light came after " + frames + " frames");
    }

    @BeforeEach @Override protected void setUp() { super.setUp(); h.visualEffects(true); }
    @AfterEach @Override protected void tearDown() { Shaders.dispose(); SoftDot.dispose(); super.tearDown(); }

    @Test void theExitIsNotThereAtTheStartOfTheRoom() {
        Level level = gate();
        assertTrue(level.exitGated() && level.exitDormant() && !level.exitLive());
        assertTrue(level.portal().placed() && level.portal().dormant(), "the portal has its place and shows nothing");
        run(level, 120);
        assertEquals(0, level.portal().motes().count() + level.portal().light().count(), "a dormant portal spawns no light and no sparks");
        standOnExit(level);
        assertFalse(level.atRoomExit(), "walking onto the bare wall does nothing");
        run(level, 30);
        assertFalse(level.atRoomExit());
        assertEquals(1, level.triggers.size(), "one lever");
    }

    @Test void thePullGrowsThePortalAndTheExitGoesLiveOnlyWhenItIsGrown() {
        Level level = gate();
        pull(level);
        assertFalse(level.exitDormant());
        assertTrue(level.portal().growing() && !level.exitLive(), "the portal starts from a point");
        assertEquals(PortalFx.GROW_FROM, level.portal().scale(), 1e-4f);
        float last = 0;
        for (int i = 0; i < GROW_FRAMES / 2; i++) {
            level.update(STEP);
            standOnExit(level);
            assertTrue(level.portal().scale() >= last, "the oval only grows");
            last = level.portal().scale();
        }
        assertFalse(level.exitLive(), "half way, the hero standing on the exit is not through yet");
        assertFalse(level.atRoomExit());
        run(level, GROW_FRAMES / 2 + 2);
        assertTrue(level.portal().grown() && level.exitLive(), "a second after the pull the portal is full size and the exit is live");
        assertEquals(1f, level.portal().scale(), 0f);
        standOnExit(level);
        assertTrue(level.atRoomExit());
        assertTrue(level.portal().motes().count() > 0 && level.portal().light().count() > 0, "it shows light once open");
    }

    @Test void theGrowStartsFromTheCentreOfTheOval() {
        Level level = gate();
        pull(level);
        run(level, 6);
        PortalFx p = level.portal();
        assertTrue(p.scale() < .5f);
        assertTrue(p.motes().count() > 0);
        for (int i = 0; i < p.motes().count(); i++) {
            float u = (p.motes().x(i) - p.centreX()) / (p.radiusX() * 2.2f * p.scale() + 1f), v = (p.motes().y(i) - p.centreY()) / (p.radiusY() * 2.2f * p.scale() + 1f);
            assertTrue(u * u + v * v <= 1.001f, "a mote spawned early in the grow lies round the small oval, not the full one");
        }
    }

    @Test void thePullPlaysItsSoundOnceAndASecondPullDoesNothing() {
        h.playSounds = true;
        Level level = gate();
        h.sounds.clear();
        pull(level);
        run(level, GROW_FRAMES / 2);
        pull(level);
        run(level, GROW_FRAMES);
        assertEquals(1, h.sounds.stream().filter("portal_open"::equals).count(), "the portal's sound plays once, for the first pull only: " + h.sounds);
        assertTrue(level.exitLive(), "a second pull does not restart the grow");
    }

    @Test void theLeverIsPulledByTheHeroBesideIt() {
        Level level = gate();
        Lever lever = level.objects.stream().filter(o -> o instanceof Lever).map(o -> (Lever) o).findFirst().orElseThrow();
        assertFalse(lever.isUp(), "the lever starts off");
        level.player.position.set(lever.trigger.centerX() - level.player.size.x / 2, lever.trigger.getY() + lever.trigger.getHeight() - level.player.size.y);
        level.update(STEP); // land and settle beside the lever
        h.held.add(Input.Keys.W); h.pressed.add(Input.Keys.W); // Up is read on a fresh press (D126)
        for (int i = 0; i < 30 && level.exitDormant(); i++) { level.update(STEP); h.pressed.clear(); }
        h.held.clear();
        assertFalse(level.exitDormant(), "Up beside the lever opens the portal");
        assertTrue(lever.isUp(), "the lever stays down once pulled");
        run(level, 8 + GROW_FRAMES + 2); // the light first (D332)
        assertTrue(level.exitLive());
    }

    @Test void aDeathOrARestartShutsThePortalAgain() {
        Level level = gate();
        pull(level);
        run(level, GROW_FRAMES + 2);
        assertTrue(level.exitLive());
        level.resetCurrentRoom(freshPlayer());
        assertTrue(level.exitDormant() && !level.exitLive() && level.portal().dormant(), "after the reset the portal is dormant again");
        assertEquals(0, level.portal().motes().count() + level.portal().light().count(), "and drops what it had");
        standOnExit(level);
        assertFalse(level.atRoomExit());
        pull(level);
        run(level, GROW_FRAMES + 2);
        assertTrue(level.exitLive(), "the lever opens it again on the next try");
    }

    /** The light of the pull is still on its way (D332): the retried room has not been pulled, so its portal never opens by itself. */
    @Test void aDeathBeforeTheLightArrivesLeavesThePortalShut() {
        Level level = gate();
        level.activateTrigger(level.triggers.get(0));
        run(level, 2);
        assertFalse(level.portal().growing());
        level.resetCurrentRoom(freshPlayer());
        run(level, GROW_FRAMES * 2);
        assertTrue(level.exitDormant() && level.portal().dormant() && !level.exitLive(), "no light comes from a pull the retry has undone");
    }

    @Test void aDeathDuringTheGrowDoesNotLeaveItHalfOpen() {
        Level level = gate();
        pull(level);
        run(level, GROW_FRAMES / 3);
        level.resetCurrentRoom(freshPlayer());
        assertTrue(level.exitDormant() && !level.portal().growing());
        run(level, GROW_FRAMES * 2);
        assertFalse(level.exitLive(), "the clock of the grow does not run on after the reset");
        assertEquals(PortalFx.GROW_FROM, level.portal().scale(), 1e-4f);
    }

    @Test void nothingLeaksToTheRoomsAround() {
        Level level = gate();
        pull(level);
        run(level, GROW_FRAMES + 2);
        level.enterNextRoom(freshPlayer()); // forest-swing
        assertFalse(level.exitGated() || level.exitDormant(), "the next room has a plain exit or none");
        assertFalse(level.portal().dormant() || level.portal().growing());
        for (String name : new String[]{"forest-canopy", "forest-hollow"}) {
            Level other = h.room(MAP, name);
            assertFalse(other.exitGated(), name);
            assertTrue(other.exitLive(), name + ": a plain exit is live from the start");
            assertFalse(other.portal().dormant() || other.portal().growing(), name);
        }
    }

    @Test void theLeverStandsBeforeTheExitOnTheRoomsWalk() {
        Level level = gate();
        Lever lever = level.objects.stream().filter(o -> o instanceof Lever).map(o -> (Lever) o).findFirst().orElseThrow();
        assertEquals(96f, level.portal().centreX() - lever.trigger.centerX(), 16f, "the lever stands about 96 px (128 before #947) before the exit (card, D105)");
        assertTrue(lever.trigger.centerX() < level.portal().centreX() - level.portal().radiusX(), "the lever lies before the exit on the walk");
    }

    // -- the two blocks before the RedMob (#999): one running jump from the floor never takes both --

    private static final float BLOCK_ONE_LEFT = 80, BLOCK_ONE_TOP = 272, BLOCK_TWO_TOP = 256;

    /** The left edge of the second block as the room's map has it (room x): the first solid with its top at y 256 right of the first block. */
    private float blockTwoLeft() {
        float left = Float.MAX_VALUE;
        for (var block : gate().ground.collisionBlocks) {
            float x = block.position.x - GATE;
            if (block.position.y == BLOCK_TWO_TOP && x >= BLOCK_ONE_LEFT + 32 && x < left) left = x;
        }
        return left;
    }

    /** Where the first landing is, in room coordinates: the body's right edge and feet (the feet at y 304 on the floor, 272 on the first block, 256 on the second). */
    private float[] landing(float takeOffRight, int holdFrames) {
        Level level = gate();
        level.resetCurrentRoom(freshPlayer());
        h.held.clear(); h.pressed.clear();
        boolean jumped = false, airborne = false;
        for (int f = 0; f < 60 * 6; f++) {
            Rectangle me = level.player.hitboxBounds();
            h.held.clear(); h.pressed.clear();
            walk(true);
            if (!jumped && level.player.isOnGround() && right(me) - GATE >= takeOffRight) { jump(); jumped = true; airborne = false; holdFrames--; }
            else if (jumped && !airborne && holdFrames-- > 0) h.held.add(Input.Keys.J);
            level.update(STEP);
            if (dead(level)) fail("died before landing, take-off " + takeOffRight);
            if (jumped && !level.player.isOnGround()) airborne = true;
            if (jumped && airborne && level.player.isOnGround()) {
                Rectangle landed = level.player.hitboxBounds();
                return new float[]{right(landed) - GATE, feet(landed)};
            }
        }
        return fail("never landed, take-off " + takeOffRight);
    }

    /** A hero who holds right and jumps at the foot of the first block (every take-off from the start step to the block's face, the jump key tapped or held) lands on the floor
     *  between the blocks, never on the second and never flush against its face (on the old map, with the second block at x 160, every one stopped flush at x 160 with no run-up): the floor between the blocks is 96 px and the farthest a running jump lands is a right edge at x 183.2, so the two blocks are two jumps (#999). */
    @Test void aRunningJumpOverTheFirstBlockDoesNotLandOnTheSecond() {
        float farthest = 0, blockTwo = blockTwoLeft();
        for (int hold : new int[]{0, 8, 40}) {
            for (float takeOff = 0; takeOff <= BLOCK_ONE_LEFT; takeOff += 1) {
                float[] at = landing(takeOff, hold);
                assertNotEquals(BLOCK_TWO_TOP, at[1], 0.5f, "hold " + hold + ", take-off with the right edge at x " + takeOff + ": landed at x " + at[0] + " on the second block");
                assertTrue(at[0] < blockTwo + 8 || at[1] > BLOCK_TWO_TOP, "hold " + hold + ", take-off " + takeOff + ": landed at x " + at[0] + ", feet " + at[1]);
                farthest = Math.max(farthest, at[0]);
            }
        }
        assertTrue(farthest < blockTwo - 8, "the farthest a running jump from the floor lands is a body's right edge at x " + farthest + ", over 8 px short of the second block, with a run-up before it at x " + blockTwo + " (measured 183.2)");
    }

    // -- forest-gate: the leg-hold (teeth x 9876-9900), then the stone that strikes ahead (x 10004) --

    private static final float GATE_STONE_RIGHT = GATE + 1316;

    /** The x (map) where the low swarms of #1105 (D303) begin, the first of the two thorn roots after the RedMob and the first of the two tufts after them. */
    static final float SWARM_A = 312, SWARM_B = 728, ROOTS = 912, TUFTS = 1040;

    /** Hops the two blocks, jumps the first low swarm, strikes the RedMob, jumps the second low swarm, leaps the roots and the tufts, lets the leg-hold snap empty, stands short of the shards,
     *  holds Up by the lever and walks to the portal. {@code skip}: the map x of a new danger he does nothing about (NaN: none). */
    private Hero gateHero(boolean looks) { return gateHero(looks, Float.NaN); }

    private Hero gateHero(boolean looks, float skip) {
        Sword sword = new Sword(true);
        // the two blocks before the RedMob, the roots and the tufts (#1105, left edge 26 px short of the first of each pair), the block after the jaws, the terrace at the portal (#974)
        float[] all = {GATE + 61, GATE + 184, GATE + ROOTS - 26 - HeroBody.W, GATE + TUFTS - 26 - HeroBody.W, GATE + 1208, GATE + 1447};
        com.badlogic.gdx.utils.FloatArray kept = new com.badlogic.gdx.utils.FloatArray();
        for (int i = 0; i < all.length; i++) if (!(i == 2 && skip == ROOTS || i == 3 && skip == TUFTS)) kept.add(all[i]);
        float[] takeOffs = kept.toArray();
        int[] next = {0};
        LowSwarmAnswer[] swarms = {null, null};
        return (level, me) -> {
            if (swarms[0] == null) { swarms[0] = new LowSwarmAnswer(LowSwarmAnswer.at(level, GATE + SWARM_A)); swarms[1] = new LowSwarmAnswer(LowSwarmAnswer.at(level, GATE + SWARM_B)); }
            boolean stands = false;
            for (int i = 0; i < 2; i++) {
                LowSwarmAnswer.Act act = swarms[i].act(level);
                if ((i == 0 ? SWARM_A : SWARM_B) == skip) continue;
                if (act == LowSwarmAnswer.Act.WAIT) stands = true;
                if (act == LowSwarmAnswer.Act.JUMP) jump();
            }
            LegHold trap = level.objects.stream().filter(LegHold.class::isInstance).map(LegHold.class::cast).findFirst().orElseThrow();
            float teeth = trap.openBoxInto(new Rectangle()).x;
            boolean waits = right(me) < teeth && right(me) > teeth - 16 && trap.phase() != LegHold.Phase.SHUT;
            if (!waits && !stands && !(looks && ScriptedAnswers.shardsAhead(level))) walk(true);
            if (next[0] < takeOffs.length && me.x >= takeOffs[next[0]] && level.player.isOnGround()) { jump(); next[0]++; }
            if (level.player.canInteract()) h.held.add(Input.Keys.W);
            sword.answer(level, me);
        };
    }

    @Sweep
    @Test void theGateRoomIsPassedFromEveryStart() { everyStartWaiting("forest-gate", level -> gateHero(true), 16.27f, 17.10f, WAIT_STARTS, GATE_STONE_RIGHT, 3f); }

    @Test void anEvenRunOverTheGatesShutJawsIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-gate");
        for (int delay = 0; delay < WAIT_STARTS; delay += 15) {
            assertEquals(-1, run(level, delay, l -> gateHero(false)), "start " + delay);
            Rectangle me = level.player.hitboxBounds();
            assertTrue(right(me) > GATE + 1300 - 16 && me.x < GATE_STONE_RIGHT + 16 || me.x < GATE + 1196, "under the column (or caught before it), start " + delay + ": " + me);
        }
    }

    /** He may stop between the snapped jaws and the shards (room for one hero), also on the shut jaws, which never open under a foot; the open jaws kill him. */
    @Test void theGatesSecondStopIsPastTheJaws() {
        Level level = h.room("forest-2", "forest-gate");
        for (float at : new float[]{GATE + 1174, GATE + 1182, GATE + 1226, GATE + 1246}) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            for (var o : level.objects) if (o instanceof LegHold trap) trap.snapFromAfar();
            for (int f = 0; f < 12; f++) level.update(STEP);
            place(level, at, FLOOR);
            boolean stoneFell = false;
            for (int f = 0; f < 60 * 5; f++) { level.update(STEP); assertFalse(dead(level), "stopping with the left edge at x " + at + ", frame " + f); stoneFell |= find(level, FallingStone.class).isSpent(); }
            assertTrue(stoneFell, "the stone he waited for has come down, from x " + at);
        }
        for (float at : new float[]{GATE + 1174, GATE + 1182}) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, at, FLOOR);
            level.update(STEP);
            assertTrue(dead(level), "on the open jaws, x " + at);
        }
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        FallingStone stone = find(level, FallingStone.class);
        assertTrue(stone.shardBounds().x - (GATE + 1196) >= 2 * HeroBody.W, "room for one between the jaws and the shards");
    }

    /** Each new answer of #1105 (D303) left out, the rest of the route as it is: the jump over either low swarm, the leap over the roots or the tufts;
     *  in both settings of the longer-warnings assist, the swarms flying as shipped. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        for (float skip : new float[]{SWARM_A, ROOTS, TUFTS, SWARM_B}) {
            int[] good = new int[2];
            for (int i = 0; i < 2; i++) { setLonger(i == 1); good[i] = goodOfSample("forest-gate", l -> gateHero(true, skip)); }
            setLonger(false);
            System.out.println("LEFT forest-gate, nothing done about the danger at " + skip + ": " + good[0] + ", " + good[1]);
            assertArrayEquals(new int[]{0, 0}, good, "nothing done about the danger at " + skip + "; {without, with longer warnings}");
        }
    }

    /** What a death at the new dangers costs (D105): the route that leaves out one of them dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-gate", l -> gateHero(true, SWARM_A), 2.83f, 4.87f),
            () -> lateDeath("forest-gate", l -> gateHero(true, ROOTS), 7.67f, 10.67f),
            () -> lateDeath("forest-gate", l -> gateHero(true, TUFTS), 8.63f, 11.63f),
            () -> lateDeath("forest-gate", l -> gateHero(true, SWARM_B), 6.58f, 9.52f));
    }
}
