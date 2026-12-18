package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.RangedStock;
import org.junit.jupiter.api.Test;
import java.util.Set;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-canopy}: the thorn vine, the exploding root and the falling stone placed by #261 (D59), and the knot of #947 behind the
 * root. Ordinary keyboard input drives the hero through the real shipped map. Times are author (mastered) measurements of a scripted hero,
 * not novice playtests. Plan and numbers: docs/ROOMS.md.
 *
 * <p>Y grows downward: the floor top is y 304; a trap standing on it has y = 304 - height.
 */
class ForestCanopyTest extends Forest2RouteHero {
    private static final float FLOOR = 304;

    ForestCanopyTest() { super(WAIT_RUN_FRAMES); }

    // Authored geometry (docs/ROOMS.md, "forest-2 trap placement plan").
    /** The false honey fungus (D63) stands at x 1688: the mastered hero takes off here (body right edge 22 px short of its cloud) and clears it. */
    static final float CANOPY = RoomEdge.x("forest-2", "forest-canopy"), FUNGUS_JUMP_X = CANOPY + 339;

    static final float VINE_X = CANOPY + 570, ROOT_X = CANOPY + 1232, STONE_X = CANOPY + 1392, EXIT_X = CANOPY + 1488, ENTRANCE_X = CANOPY + 16;

    static final float VINE_PERIOD = 3.7f;

    private final Set<Integer> held = h.held, pressed = h.pressed;

    /** The shipped forest-2 with the hero in forest-canopy at its entrance (after the eight rooms before it in play order) and no ammunition. */
    /** The shipped forest-2 with the hero in forest-canopy at its entrance (after the rooms before it in play order) and no ammunition, from the start:
     *  the stock a death gives back is the one the room was entered with. */
    private Level level() {
        RangedStock empty = new RangedStock();
        empty.restore(0);
        Level l = new Level(h.assets(), h.game(), new Player(h.assets(), h.game(), 0, 0), "forest-2", Rectangle::new, empty);
        while (!"forest-canopy".equals(l.currentRoomName())) l.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        settle(l, 2);
        return l;
    }

    private void frame(Level level) { level.update(STEP); pressed.clear(); }

    private ThornVine vine(Level l) { return l.objects.stream().filter(ThornVine.class::isInstance).map(ThornVine.class::cast).findFirst().orElseThrow(); }

    private ExplosiveTrap root(Level l) { return l.objects.stream().filter(ExplosiveTrap.class::isInstance).map(ExplosiveTrap.class::cast).findFirst().orElseThrow(); }

    private FallingStone stone(Level l) { return l.objects.stream().filter(FallingStone.class::isInstance).map(FallingStone.class::cast).findFirst().orElseThrow(); }

    private float bodyRight(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width; }

    private void settle(Level l, int frames) { for (int i = 0; i < frames; i++) frame(l); }

    /** Body right edge at {@code right}, standing on the floor, hero facing right. */
    private void place(Level l, float right) { l.player.position.set(right - HeroBody.RIGHT, 256); settle(l, 3); }

    private void retry(Level l) { l.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0)); settle(l, 2); }

    private boolean mobAhead(Level l) {
        for (var o : l.objects) if (o instanceof Enemy<?> e) {
            Rectangle en = e.hitboxBounds(), me = l.player.hitboxBounds();
            if (l.player.isOnGround() && en.x >= me.x && en.x - (me.x + me.width) < 18
                && en.y < me.y + me.height && en.y + en.height > me.y) return true;
        }
        return false;
    }

    /** What the scripted hero does; the canopy's old part (RedMob at 1488) is the same for all. */
    private static final class Plan {
        /** Frames the vine first lay wholly in the camera view, and the hero first came within its reach (-1 until then); filled by the run. */
        int seenFrame = -1, fullFrame = -1, reachFrame = -1;
        float minAngle = 0, maxAngle = 0;
        boolean jumpRoot = true;
        float rootJumpRight = ROOT_X - 30, startWaitSeconds = 0;
        int waitAtVine = 0, delayFrames = 0;
    }

    private record Run(int frames, boolean exited, boolean died, float x) {}

    /** Walks from where the hero stands to the room exit with real keys; {@code stopRight} halts the hero at a body edge. */
    private Run run(Level l, Plan plan, int maxFrames, float stopRight) {
        Player p = l.player;
        int lastJump = -2;
        boolean jumpedHurdle = p.position.x > CANOPY + 64, jumpedStep = p.position.x > CANOPY + 220, jumpedFungus = p.position.x > FUNGUS_JUMP_X, actionWasDown = false, wasMechanism = false;
        // #1105 (D303): the low swarm and the two roots of the new stretches, answered as ForestCanopyRoute answers them.
        boolean jumpedSwarm = p.position.x > CANOPY + ForestCanopyRoute.SWARM + 70, jumpedRoots = p.position.x > CANOPY + ForestCanopyRoute.ROOTS + 32;
        float swarmBefore = Float.NaN;
        for (int f = 0; f < maxFrames; f++) {
            held.clear(); pressed.clear();
            float r = bodyRight(l);
            boolean doJump = false, right = r < stopRight && f >= plan.delayFrames && !ScriptedAnswers.shardsAhead(l); // #947: he stops short of the stone that strikes ahead
            if (!jumpedHurdle && f >= plan.delayFrames && p.position.x >= CANOPY + 4 && p.isOnGround()) { doJump = true; jumpedHurdle = true; } // the block at x 80-112 (D271); a walker held at the entrance is held in this too (#1101)
            if (!jumpedStep && p.position.x >= CANOPY + 120 && p.isOnGround()) { doJump = true; jumpedStep = true; }
            if (!jumpedFungus && p.position.x >= FUNGUS_JUMP_X && p.isOnGround()) { doJump = true; jumpedFungus = true; }
            MosquitoSwarm cloud = l.objects.stream().filter(MosquitoSwarm.class::isInstance).map(MosquitoSwarm.class::cast).findFirst().orElse(null);
            boolean coming = cloud != null && cloud.getX() < swarmBefore;
            if (cloud != null) swarmBefore = cloud.getX();
            if (cloud != null && !jumpedSwarm && p.isOnGround() && r >= CANOPY + ForestCanopyRoute.SWARM - 22) {
                float gap = cloud.getX() - r;
                if (coming && gap >= 34 && gap <= 64) { doJump = true; jumpedSwarm = true; } else right = false;
            }
            if (!jumpedRoots && p.isOnGround() && r >= CANOPY + ForestCanopyRoute.ROOTS - 26) { doJump = true; jumpedRoots = true; }
            if (plan.jumpRoot && r >= plan.rootJumpRight && r < plan.rootJumpRight + 6 && p.isOnGround() && f - lastJump > 1) doJump = true;
            if (right) held.add(Input.Keys.D);
            if (doJump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); lastJump = f; }
            boolean mechanism = p.canInteract(), action = false; // D126: Up alone operates
            if (mobAhead(l)) { action = true; mechanism = false; }
            if (mechanism) held.add(Input.Keys.W);
            if (action && (!actionWasDown || wasMechanism != mechanism)) pressed.add(Input.Keys.K);
            wasMechanism = mechanism; actionWasDown = action;
            frame(l);
            if (plan.reachFrame < 0) {
                ThornVine v = vine(l);
                float reachX = v.anchorX() - (v.length() + 4);
                var camera = p.roomCameraTarget();
                var size = h.game().logicalResolution();
                // The swept area of what is drawn and kills: the tip's reach at full amplitude, not a box as wide as the vine is long (#717).
                float tip = v.length() * (float) Math.sin(Math.toRadians(ThornVine.DEFAULT_AMPLITUDE_DEGREES)) + ThornVine.LETHAL_HALF_WIDTH;
                Rectangle view = new Rectangle(camera.x, camera.y, size.x, size.y), sweep = new Rectangle(v.anchorX() - tip, v.anchorY(), 2 * tip, v.length());
                if (plan.seenFrame < 0 && view.overlaps(sweep)) plan.seenFrame = f;
                if (plan.fullFrame < 0 && view.contains(sweep)) plan.fullFrame = f;
                if (plan.seenFrame >= 0) { plan.minAngle = Math.min(plan.minAngle, v.angle()); plan.maxAngle = Math.max(plan.maxAngle, v.angle()); }
                if (bodyRight(l) >= reachX) plan.reachFrame = f;
            }
            if (dead(l)) return new Run(f + 1, false, true, p.position.x);
            if (l.atRoomExit() || p.getState() == Player.State.DISAPPEARING) return new Run(f + 1, true, false, p.position.x);
        }
        return new Run(maxFrames, false, false, p.position.x);
    }

    // ---- the optional ascent ----

    /**
     * D167: the platform before the falling one rose to y 240, and the one after it to y 176, so that no jump from the first
     * (x 1504-1536) lands on the last (x 1664-1696) past the falling platform, at any moment and every frame rate (with the last at
     * y 192, 79 of 1,584 such jumps did).
     */
    @Sweep
    @Test void noJumpSkipsTheFallingPlatformOfTheAscent() {
        int jumps = 0;
        for (float dt : new float[]{STEP, 1f / 30f, 1f / 144f, .05f})
            for (float cx = CANOPY + 202; cx <= CANOPY + 246; cx += dt == STEP ? 2 : 4)
                for (float release : new float[]{3f, .3f, .15f})
                    for (float jumpAt = -.2f; jumpAt <= .14f; jumpAt += .033f) { // below zero: that long after he has left it (coyote)
                        Level l = level();
                        l.objects.removeIf(o -> o instanceof Enemy<?>);
                        l.player.position.set(cx - HeroBody.CENTRE, 240 - HeroBody.FEET);
                        l.player.velocity.setZero();
                        l.player.setOnGround(true);
                        l.player.resetJumpInput();
                        float left = -1;
                        boolean jumped = false, onLog = false;
                        for (float t = 0; t < 2.5f; t += dt) {
                            held.clear(); pressed.clear();
                            if (t < release) held.add(Input.Keys.D);
                            Rectangle was = l.player.hitboxBounds();
                            if (left < 0 && (was.x >= CANOPY + 240 || was.y + was.height > 240.5f)) left = t;
                            boolean go = jumpAt >= 0 ? t >= jumpAt : left >= 0 && t >= left - jumpAt;
                            if (!jumped && go) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; jumps++; }
                            l.update(dt);
                            if (dead(l)) break;
                            Rectangle me = l.player.hitboxBounds();
                            float feet = me.y + me.height;
                            onLog |= l.player.isOnGround() && Math.abs(feet - 224) < 1 && me.x < CANOPY + 320 && me.x + me.width > CANOPY + 288;
                            assertFalse(!onLog && l.player.isOnGround() && Math.abs(feet - 176) < 1 && me.x + me.width > CANOPY + 368,
                                "from " + cx + " (release " + release + ", jump " + jumpAt + ", step " + dt + ") to " + me);
                        }
                    }
        held.clear();
        assertTrue(jumps > 1000, "jumps tried: " + jumps);
    }

    // ---- geometry and census ----

    @Test void theStretchHoldsExactlyTheThreeNewTrapsAtTheirAuthoredPlaces() {
        Level l = level();
        assertEquals(1, l.objects.stream().filter(ThornVine.class::isInstance).count());
        assertEquals(VINE_X, vine(l).getX(), .01f);
        assertEquals(236, vine(l).anchorY(), .01f, "the top edge is the anchor (y grows downward)");
        assertEquals(304, vine(l).anchorY() + 68, .01f, "the floor is 68 px below the anchor, the D46 recipe for the 28 px body (#705)");
        assertEquals(VINE_PERIOD, vine(l).period(), .001f, "faster than the default, so one swing fits the view time from the entrance (#717)");
        assertEquals(1, l.objects.stream().filter(ExplosiveTrap.class::isInstance).count());
        assertEquals(ExplosiveTrap.Kind.ROOT, root(l).kind());
        assertEquals(ROOT_X, root(l).getX(), .01f);
        assertEquals(304, root(l).getY() + root(l).getHeight(), .01f, "stands on the floor top");
        assertEquals(1, l.objects.stream().filter(FallingStone.class::isInstance).count());
        assertEquals(STONE_X, stone(l).getX(), .01f);
        assertEquals(40, stone(l).bodyBounds().y, .01f, "starts at its lip's top, under the dirt block (#792; 8 px higher since it hangs by roots, #947)");
        assertEquals(stone(l).lipBounds().y, stone(l).bodyBounds().y, .01f, "where its lip is drawn");
        assertEquals(304, stone(l).landingBottom(), .01f);
        assertTrue(l.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.items.Bomb.class::isInstance), "no Bomb shares the canopy");
        assertEquals(0, l.map().objectGroups.values().stream().flatMap(java.util.List::stream).filter(o -> "Bomb".equals(o.type)).count(), "the Bomb left the forest for the Fortress (D128); its code and art stay");
        assertTrue(l.roomMaps().stream().filter(m -> "forest-entry".equals(m.room.id())).flatMap(m -> m.layer("SpawnPoints").stream()).anyMatch(o -> o.id == 54 && "Leg-hold".equals(o.name) && "LegHold".equals(o.type) && o.x == 496 && o.y == 304 - 16 && o.width == 32 && o.height == 16), "the leg-hold on the entry room's floor"); // the layer is drawn 16 px up (offsety -16); the file says y 304
        assertEquals(0, l.objects.stream().filter(FallingTrap.class::isInstance).filter(o -> !(o instanceof FallingStone)).count());
        Rectangle room = l.ground.bounds();
        assertEquals(CANOPY, room.x); assertEquals(1568, room.width, "the canopy grew by 448 px, then 64 px (#705), then 384 px (#1105, D303); it moved 16 px right with the longer walls room (#794)");
    }

    @Test void nothingSharesAnEnvelopeOrATelegraphAndEveryGapIsAtLeast48Px() {
        Level l = level();
        float anchor = vine(l).anchorX(), reach = vine(l).length() + 4;
        float vineLeft = anchor - reach, vineRight = anchor + reach;
        Rectangle blast = root(l).blastBox();
        float envLeft = ROOT_X - 64;
        Rectangle zone = stone(l).zone();
        assertTrue(envLeft - vineRight >= 48, "vine swept area to the root's jump envelope");
        assertTrue(stone(l).shardBounds().x - (blast.x + blast.width) >= 3 * HeroBody.W, "room to stand between the root's blast and the shards of the stone, which strikes ahead of a runner from a zone that starts by the root (#947)");
        assertTrue(EXIT_X - (zone.x + zone.width) >= 48, "stone zone to the RoomExit");
        assertTrue(EXIT_X - (blast.x + blast.width) >= 48, "root blast square to the RoomExit");
        assertTrue(blast.x - ENTRANCE_X >= 48);
        // #500 (D105): Bat 65 left the room, so no enemy stands or patrols on the route between the RedMob's span and the exit; the bat of the climb (#947) flies over it.
        // The low swarm of #1105 (D303) flies on a stretch of its own, 192 px from the vine and from the root.
        for (var o : l.objects) if (o instanceof Enemy<?> e && !(e instanceof MosquitoSwarm) && e.getX() > CANOPY + 260 && e.hitboxBounds().y + e.hitboxBounds().height > 304 - HeroBody.H - 48)
            fail("no enemy stands past the RedMob's span: " + e.getClass().getSimpleName() + " at x " + e.getX());
    }

    // ---- the mastered route (zero ammunition, D26) ----

    private float routeSeconds(boolean longer, boolean jumpRoot) {
        setLonger(longer);
        Level l = level();
        float first = 0;
        for (int attempt = 0; attempt < 3; attempt++) {
            held.clear(); pressed.clear();
            if (attempt > 0) retry(l);
            assertEquals(0, l.rangedStock.count(), "no ammunition on the route");
            Plan plan = new Plan(); plan.jumpRoot = jumpRoot;
            Run r = run(l, plan, 60 * 30, Float.MAX_VALUE);
            assertTrue(r.exited(), "reaches the exit, died=" + r.died() + " x=" + r.x());
            assertTrue(l.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.items.Fireball.class::isInstance), "no projectile");
            float seconds = r.frames() * STEP;
            if (attempt == 0) first = seconds; else assertEquals(first, seconds, STEP, "a retry replays the same route");
        }
        return first;
    }

    @Test void theMasteredZeroAmmunitionRouteJumpsTheRootAndFitsTheBudget() {
        float s = routeSeconds(false, true);
        System.out.printf(java.util.Locale.ROOT, "forest-canopy jumping the root: %.2f s%n", s);
        assertTrue(s <= 20f, "D3 budget");
    }

    /** D170 (accepted by the author on 2026-11-30): the walk through the lit root is a death without the assist, and passes with it. */
    @Test void walkingThroughTheLitRootIsADeathWithoutTheAssistAndPassesWithIt() {
        float s = routeSeconds(true, false);
        System.out.printf(java.util.Locale.ROOT, "forest-canopy walking through the root (assist): %.2f s%n", s);
        assertTrue(s <= 20f);
        setLonger(false);
        Level l = level();
        Plan plan = new Plan(); plan.jumpRoot = false;
        Run r = run(l, plan, 60 * 30, Float.MAX_VALUE);
        assertTrue(r.died(), "caught at x=" + r.x());
        Rectangle body = l.player.hitboxBounds();
        assertTrue(root(l).blastBox().overlaps(body), "in the root's blast square: " + body);
    }

    @Test void theWholeRouteStillPassesWithTheLongerWarningsAssist() {
        float s = routeSeconds(true, true);
        System.out.printf(java.util.Locale.ROOT, "forest-canopy with the assist: %.2f s%n", s);
        assertTrue(s <= 20f);
    }

    @Test void theMasteredRouteArrivesAtTheVineWithSlackAndABlindWalkerThatIsHalfASecondLateIsKilled() {
        // Measured with the walker held at the entrance first (1 frame steps, vine period 3.7 s, phase 0.2 s since #717): 0 to 36 frames (0.6 s) late passes, 37 frames start to die.
        for (int delay : new int[]{0, 18, 35}) {
            Level l = level(); Plan p = new Plan(); p.delayFrames = delay;
            assertTrue(run(l, p, 60 * 40, Float.MAX_VALUE).exited(), "delay " + delay);
        }
        Level l = level(); Plan p = new Plan(); p.delayFrames = 40;
        assertTrue(run(l, p, 60 * 40, Float.MAX_VALUE).died(), "a blind walker 0.7 s late meets the lethal vine");
    }

    /**
     * #500 (D105): the cheapest death at the vine. A walker held back 0 to 120 frames at the entrance walks the mastered route;
     * the earliest of those hit by the vine dies at the pinned time, hit and not fallen. The mastered pace itself passes.
     */
    @Test void theCheapestDeathAtTheVineOnTheMasteredPaceIsPinned() {
        int earliest = Integer.MAX_VALUE, firstDelay = -1;
        for (int delay = 0; delay <= 120; delay++) {
            Level l = level(); Plan p = new Plan(); p.delayFrames = delay;
            Run r = run(l, p, 60 * 40, Float.MAX_VALUE);
            if (!r.died()) continue;
            assertTrue(l.player.isGotHit(), "hit by the vine, not fallen (delay " + delay + ")");
            if (r.frames() < earliest) { earliest = r.frames(); firstDelay = delay; }
        }
        float seconds = earliest * STEP;
        System.out.printf(java.util.Locale.ROOT, "forest-canopy cheapest death at the vine: %.2f s (walker held %d frames)%n", seconds, firstDelay);
        assertEquals(VINE_DEATH_S, seconds, 0.1f, "the measured retry of the vine's first meeting");
        assertTrue(seconds <= 6f, "a first meeting met as beat 3 has a retry of at most 6 s (D105)");
    }

    /**
     * #500 (D105, D84): the vine is seen acting before the mastered hero can reach it: from the frame any part of its sweep lies in the camera
     * view to the frame the hero's body reaches its swept area, it is in view for at least one full period, as a whole sweep from the
     * entrance (#717), and swings both ways to
     * (nearly) its full amplitude, so a first-timer sees it swing before he can be hit.
     */
    @Test void theVineIsSeenSwingingForAFullPeriodBeforeTheMasteredHeroCanReachIt() {
        Level l = level(); Plan p = new Plan();
        run(l, p, 60 * 40, Float.MAX_VALUE);
        assertTrue(p.seenFrame >= 0 && p.reachFrame > p.seenFrame, "the vine is in view before the hero reaches it: " + p.seenFrame + " / " + p.reachFrame);
        float seconds = (p.reachFrame - p.seenFrame) * STEP, amplitude = (float) Math.toRadians(50);
        System.out.printf(java.util.Locale.ROOT, "forest-canopy vine in view %.2f s before the mastered hero reaches it%n", seconds);
        assertTrue(seconds >= vine(l).period(), "in view for at least one period (" + vine(l).period() + " s): " + seconds);
        float whole = (p.reachFrame - p.fullFrame) * STEP;
        System.out.printf(java.util.Locale.ROOT, "forest-canopy vine's whole sweep in view %.2f s before reach%n", whole);
        assertEquals(0, p.fullFrame, "the whole sweep is in view from the room entrance");
        assertTrue(whole >= vine(l).period(), "the whole sweep in view for at least one period: " + whole);
        assertEquals(WHOLE_SWEEP_SEEN_S, whole, 0.1f, "the measured view time of the whole sweep");
        assertTrue(p.minAngle < -0.9f * amplitude && p.maxAngle > 0.9f * amplitude, "seen swinging both ways: " + p.minAngle + " / " + p.maxAngle);
    }

    /** How long the vine's whole sweep is in the camera view before the mastered hero reaches it: from the entrance, a full period (#717). */
    static final float WHOLE_SWEEP_SEEN_S = 3.85f;

    /**
     * The card's retry figures (docs/rooms/forest-canopy.md: the thorn vine's first meeting and the retry cost) are the pinned death time,
     * so a stale card number fails.
     */
    @Test void theCardsVineRetryFiguresAreThePinnedValue() throws Exception {
        java.nio.file.Path root = java.nio.file.Paths.get("").toAbsolutePath();
        while (root != null && !java.nio.file.Files.isRegularFile(root.resolve("docs/ROOM_CARDS.md"))) root = root.getParent();
        assertNotNull(root);
        String card = java.nio.file.Files.readString(root.resolve("docs/rooms/forest-canopy.md"));
        var m1 = java.util.regex.Pattern.compile("thorn-vine: beat 3, retry (\\d+\\.\\d+) s").matcher(card);
        var m2 = java.util.regex.Pattern.compile("death at the vine (\\d+\\.\\d+) s at the soonest").matcher(card);
        assertTrue(m1.find() && m2.find(), "the card states the vine's retry twice");
        assertEquals(VINE_DEATH_S, Float.parseFloat(m1.group(1)), 0.1f, "First meeting");
        assertEquals(VINE_DEATH_S, Float.parseFloat(m2.group(1)), 0.1f, "Retry cost");
    }

    /** The measured time of the cheapest death at the vine, in seconds (period 3.7 s, phase 0.2 s, #717): at most D105's 6 s for a first meeting met as beat 3. */
    static final float VINE_DEATH_S = 5.00f;

    // ---- T1: the vine ----

    @Test void aHeroStandingUnderTheVineIsKilledWithinOnePeriodAndOneWalkingInAtTheWrongTimeToo() {
        Level l = level();
        place(l, VINE_X + 12 + 5);
        int frames = 0;
        while (!dead(l) && frames < 60 * 10) { held.clear(); frame(l); frames++; }
        assertTrue(dead(l), "standing in the swept column dies when the vine hangs low");
        assertTrue(frames < 60 * (vine(l).period() + 0.1f));
    }

    @Sweep
    @Test void aWalkerAtEveryStartOffsetEitherPassesTheVineOrDiesAndBothHappen() {
        int passed = 0, killed = 0, run = 0, longest = 0;
        for (int offset = 0; offset < 60 * 9; offset += 3) {
            Level l = level();
            place(l, VINE_X - 66);
            // Pass time at the start with the hero standing clear, then walk straight through (no jump, no wait).
            for (int i = 0; i < offset; i++) { held.clear(); frame(l); }
            Plan plan = new Plan(); plan.jumpRoot = false;
            Run r = run(l, plan, 60 * 6, VINE_X + 100);
            run = r.died() ? 0 : run + 1;
            longest = Math.max(longest, run);
            if (offset < 60 * vine(l).period()) { if (r.died()) killed++; else passed++; }
        }
        System.out.printf(java.util.Locale.ROOT, "forest-canopy vine: longest blind-walk safe window %.2f s%n", longest * 3 * STEP);
        assertTrue(longest * 3 * STEP >= 1.0f, "a safe start window of at least 1 s per swing on the shipped vine (D46): " + longest * 3 * STEP);
        assertTrue(passed > 0 && killed > 0, "passed " + passed + ", killed " + killed);
        assertTrue(passed >= killed / 2, "a safe window of about 1.2 s per swing: passed " + passed + ", killed " + killed);
    }

    // ---- T2: the exploding root ----

    @Test void aJumperWithNoAmmunitionPassesTheRootWithoutLightingIt() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (float takeoff = ROOT_X - 56; takeoff <= ROOT_X - 8; takeoff += 2) {
                Level l = level();
                place(l, ROOT_X - 89);
                Plan plan = new Plan(); plan.rootJumpRight = takeoff;
                Run r = run(l, plan, 60 * 8, ROOT_X + 90);
                assertFalse(r.died(), "takeoff " + takeoff + " longer=" + longer);
                assertTrue(root(l).isIntact(), "the jump never touched the trigger box, takeoff " + takeoff);
            }
        }
    }

    // Measured (every pixel, both warnings): a running jump whose takeoff has the body edge 5 to 57 px before the root leaves it
    // unlit; earlier lands on it, later touches it. Since D170 a hero who walks on after lighting it is caught without the assist.
    // The test uses 8 to 56 px.

    @Test void aWalkerThroughTheLitRootIsCaughtByTheDefaultFuseAndClearWithTheAssist() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = level();
            place(l, ROOT_X - 100);
            Plan plan = new Plan(); plan.jumpRoot = false;
            Run r = run(l, plan, 60 * 8, ROOT_X + 140);
            assertEquals(!longer, r.died(), "longer=" + longer);
            for (int i = 0; i < 90; i++) frame(l);
            assertTrue(root(l).isSpent(), "it lit and went off");
            assertEquals(!longer, dead(l));
        }
    }

    @Test void aHitFromAfarGivesTheFullWarningThenBlastsAndLeavesHarmlessRemains() {
        Level l = level();
        place(l, ROOT_X - 100);
        assertTrue(root(l).igniteFromAfar());
        int frames = 0;
        while (root(l).phase() == ExplosiveTrap.Phase.WINDUP && frames < 200) { frame(l); frames++; }
        assertEquals(TrapWarnings.DEFAULT_WARNING_SECONDS, frames * STEP, 2 * STEP, "the shared warning");
        assertFalse(dead(l), "the hero stood 100 px away, outside the 64 px blast square");
        for (int i = 0; i < 60; i++) frame(l);
        assertTrue(root(l).isSpent());
        Run r = run(l, new Plan(), 60 * 12, Float.MAX_VALUE);
        assertTrue(r.exited(), "the spent root never blocks the way: died=" + r.died());
    }

    // ---- T3: the stone ----

    @Test void aWalkerAlwaysOutrunsTheStoneAndAHeroWhoStandsInItsColumnDies() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = level();
            place(l, STONE_X - 60);
            Plan plan = new Plan(); plan.jumpRoot = false;
            Run r = run(l, plan, 60 * 8, STONE_X + 80);
            assertFalse(r.died(), "longer=" + longer);
            Level k = level();
            place(k, STONE_X + 12);
            int frames = 0;
            while (!dead(k) && frames < 60 * 4) { held.clear(); frame(k); frames++; }
            assertTrue(dead(k), "standing under the shadow dies, longer=" + longer);
            assertEquals(ExpectedWarnings.standard(longer) + FallingTrap.flightSeconds(304 - 48), frames * STEP, 0.15f); // #792: the stone starts 48 px lower, at its lip
        }
    }

    @Test void theStoneWarnsForTheSharedWarningLength() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = level();
            place(l, STONE_X + 40);
            int frames = 0;
            while (stone(l).state() == FallingTrap.State.ARMED && frames < 60) { held.clear(); held.add(Input.Keys.A); frame(l); frames++; }
            held.clear();
            int warn = 0;
            while (stone(l).state() == FallingTrap.State.WARNING && warn < 200) { frame(l); warn++; }
            assertEquals(ExpectedWarnings.standard(longer) / STEP, warn, 2, "updates of warning");
        }
    }

    // -- forest-canopy: the exploding root (x 2144-2160), then the stone that strikes ahead (x 2304) --

    private static final float CANOPY_STONE_LEFT = CANOPY + 1392, CANOPY_STONE_RIGHT = CANOPY + 1408;

    private Hero canopyHero(boolean coin) {
        ForestCanopyRoute route = new ForestCanopyRoute(coin);
        return (level, me) -> route.drive(level, h.held, h.pressed);
    }

    @Sweep
    @Test void theCanopyRoomIsPassedFromEveryStart() { everyStartWaiting("forest-canopy", level -> canopyHero(false), 14.98f, 15.40f, 360, CANOPY_STONE_RIGHT, 1f); }

    /** The optional climb to the coin (#947): from every start, and back down and out alive. */
    @Sweep
    @Test void theCanopysCoinIsReachedFromEveryStart() { everyStartWaiting("forest-canopy", level -> canopyHero(true), 17.80f, 18.22f, WAIT_STARTS, CANOPY_STONE_RIGHT, 1.5f); }

    /** The same hero without looking: the stone comes down on him, on the floor or in a jump. */
    @Test void anEvenRunThroughTheCanopysEndIsHitByTheStone() {
        Level level = h.room("forest-2", "forest-canopy");
        for (boolean hops : new boolean[]{false, true}) for (float from = hops ? CANOPY + 1258 : CANOPY + 1328; from <= CANOPY + 1328; from += 10) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, CANOPY + 1254, FLOOR);
            boolean died = false, hopped = false;
            for (int f = 0; f < 120 && !died && !level.atRoomExit(); f++) {
                h.held.clear(); h.pressed.clear();
                walk(true);
                if (hops && !hopped && level.player.hitboxBounds().x >= from) { jump(); hopped = true; }
                level.update(STEP);
                died = dead(level);
            }
            assertTrue(died, (hops ? "a hop at x " + from : "a run from behind the root"));
        }
    }

    /** Between the root's blast (to x 2184) and the shards there is room to stand: the stone never reaches him there, and the wait is short. */
    @Test void theCanopysStoneLeavesAPlaceToWait() {
        Level level = h.room("forest-2", "forest-canopy");
        FallingStone stone = find(level, FallingStone.class);
        float shards = stone.shardBounds().x;
        assertTrue(shards - (CANOPY + 1272) >= 3 * HeroBody.W, "standing room between the blast and the shards: " + (shards - (CANOPY + 1272)));
        for (float left = CANOPY + 1274; left + HeroBody.W <= shards - 2; left += 10) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            place(level, left, FLOOR);
            for (int f = 0; f < 180; f++) { level.update(STEP); assertFalse(dead(level), "standing at x " + left + ", frame " + f); }
        }
    }

    /** The low swarm walked into, or the two roots behind it walked through (#1105, D303), the rest of the mastered route as it is, in both settings of
     * the longer-warnings assist. */
    @Sweep
    @Test void aDangerLeftOutIsNotWalkedThrough() {
        for (float skip : new float[]{ForestCanopyRoute.SWARM, ForestCanopyRoute.ROOTS}) {
            int[] good = new int[2];
            for (int i = 0; i < 2; i++) { setLonger(i == 1); good[i] = goodOfSample("forest-canopy", start -> { ForestCanopyRoute route = new ForestCanopyRoute(false, skip); return (level, me) -> route.drive(level, h.held, h.pressed); }); }
            setLonger(false);
            System.out.println("LEFT forest-canopy, nothing done about the danger at " + skip + ": " + good[0] + ", " + good[1]);
            assertArrayEquals(new int[]{0, 0}, good, "nothing done about the danger at " + skip + "; {without, with longer warnings}");
        }
    }

    /** What a death at the new dangers costs (#1105, D303): the route that leaves the swarm or the roots out dies there this long after setting off. */
    @Sweep
    @Test void aDeathAtTheNewDangersIsPinned() {
        assertAll(
            () -> lateDeath("forest-canopy", l -> { ForestCanopyRoute route = new ForestCanopyRoute(false, ForestCanopyRoute.SWARM); return (level, me) -> route.drive(level, h.held, h.pressed); }, 7.03f, 9.12f),
            () -> lateDeath("forest-canopy", l -> { ForestCanopyRoute route = new ForestCanopyRoute(false, ForestCanopyRoute.ROOTS); return (level, me) -> route.drive(level, h.held, h.pressed); }, 7.97f, 10.58f));
    }
}
