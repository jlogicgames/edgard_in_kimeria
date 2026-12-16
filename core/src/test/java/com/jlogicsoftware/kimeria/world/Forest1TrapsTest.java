package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Application;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.jlogicsoftware.kimeria.testsupport.RouteJumps;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The trap course of forest-1 (x 640-1760, 1120 px): a spore puffball, three bumps with a second puffball in the hollow between the
 * second and the third, the second RedMob and a rotten log over a pit.
 * #260 (D58) placed them in one 1280 px room with a thorn tuft; #500 (D110) split that room at x 640, moved the escalators
 * and their lever into {@code forest-1-escalators}, removed the tuft and put the puffball first; #973 (D271, D272) widened it
 * from 640 to 1120 px in place with the rolling floor and the second puffball. Ordinary keyboard input drives the hero
 * through the real shipped map. Times are author
 * (mastered) measurements of a scripted hero, not novice playtests. Plan and numbers: docs/ROOMS.md.
 *
 * <p>Y grows downward: the floor top is y 320; a trap standing on it has y = 320 - height.
 */
class Forest1TrapsTest {
    private static final float STEP = 1f / 60f;
    /** Pinned measurements (D105, #500): scripted hero, 60 frames per second, within 0.1 s. */
    private static final float PIN_MARGIN = 0.1f, COURSE_S = 8.58f, RETRY_AT_LOG_S = 8.83f;
    // Authored geometry (docs/ROOMS.md, "forest-1 trap placement plan").
    static final float ROOM_X = RoomEdge.x("forest-1", "forest-1-traps"), ROOM_W = 1120, START_X = ROOM_X + 16, MOB_X = ROOM_X + 768, PUFF_X = ROOM_X + 144, PUFF2_X = ROOM_X + 488, LIP = ROOM_X + 864, PIT_END = ROOM_X + 1040, LOG_X = ROOM_X + 944, LOG_END = ROOM_X + 976;
    static final float CHECKPOINT_X = ROOM_X + 1088; // x of the room exit (16 px wide, 48 px clear of the pit)
    /** The three bumps (#973): x of the face, width and height over the floor (y 304); the hero takes off this far before each face (body right edge). */
    static final float[][] BUMPS = {{ROOM_X + 224, 48, 16}, {ROOM_X + 352, 64, 32}, {ROOM_X + 592, 64, 32}};
    static final float[] TAKE_OFF_BEFORE = {12, 20, 20};
    /** The escalator room is 1072 px wide since #973 (D271); its lever wall (id 14) is at room x 480. */
    private static final float ESC_X = RoomEdge.x("forest-1", "forest-1-escalators"), WALL_X = ESC_X + 480;

    private final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
    /** D271 (#973): watches the scripted route's jumps when a test sets it. */
    private RouteJumps watch;
    private TrapWarnings warnings = new TrapWarnings();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private TouchControls touch;
    private final GamepadInput pad = new GamepadInput();
    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        @Override public BitmapFont font(int size) { return null; }
    };
    private final GameContext game = (GameContext) Proxy.newProxyInstance(
        GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch;
            case "isGameStarted" -> true;
            case "artifacts" -> artifacts;
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });

    private Application previousApp;
    private Graphics previousGraphics;
    private Input previousInput;
    private Files previousFiles;

    @BeforeEach void setUp() {
        previousApp = Gdx.app; previousGraphics = Gdx.graphics; previousInput = Gdx.input; previousFiles = Gdx.files;
        GdxNativesLoader.load();
        Gdx.files = new HeadlessFiles();
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isKeyPressed" -> held.contains((int) args[0]);
            case "isKeyJustPressed" -> pressed.contains((int) args[0]);
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> method.getName().equals("getDeltaTime") ? STEP : null);
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> method.getName().equals("getType") ? Application.ApplicationType.HeadlessDesktop : null);
        touch = new TouchControls(assets, game, null, 640, 360);
    }

    @AfterEach void restoreGlobals() {
        Gdx.app = previousApp; Gdx.graphics = previousGraphics; Gdx.input = previousInput; Gdx.files = previousFiles;
    }

    private void setLonger(boolean longer) {
        try {
            var field = TrapWarnings.class.getDeclaredField("longer");
            field.setAccessible(true);
            field.setBoolean(warnings, longer);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private Player player() { return new Player(assets, game, 0, 0); }

    private RangedStock emptyStock() { RangedStock s = new RangedStock(); s.restore(0); return s; }

    private Level level() {
        Level l = new Level(assets, game, player(), "forest-1", Rectangle::new, emptyStock());
        l.enterNextRoom(player()); // the trap course is room 4: #375 put the first RedMob in a room of its own before it,
        l.enterNextRoom(player()); // #363 the deadfall room after that,
        l.enterNextRoom(player()); // and #500 (D110) the escalator room, split off the course, right before it
        rememberMob(l);
        theLog = l.ground.fallingPlatforms.stream().filter(f -> f.skin() == FallingPlatform.Skin.LOG).findFirst().orElseThrow();
        return l;
    }

    private void frame(Level level) { level.update(STEP); pressed.clear(); }

    /** The first puffball (x 784), met at the entrance. */
    private Puffball puff(Level l) { return puffs(l).get(0); }
    /** The second puffball (x 1128), in the 176 px hollow between the second and the third bump (#973). */
    private Puffball puff2(Level l) { return puffs(l).get(1); }
    private java.util.List<Puffball> puffs(Level l) {
        return l.objects.stream().filter(Puffball.class::isInstance).map(Puffball.class::cast).sorted((a, b) -> Float.compare(a.getX(), b.getX())).toList();
    }
    private FallingPlatform theLog;
    private FallingPlatform log(Level l) { return theLog; }
    /** The new RedMob (the one authored at x 1408), remembered at load because a slain mob leaves the list. */
    private RedMob mob;
    private RedMob newMob(Level l) { return mob; }
    private void rememberMob(Level l) {
        mob = l.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).filter(m -> m.spawnX() == MOB_X).findFirst().orElseThrow();
    }

    private float bodyRight(Level l) { Rectangle b = l.player.hitboxBounds(); return b.x + b.width; }
    private float bodyLeft(Level l) { return l.player.hitboxBounds().x; }
    private boolean dead(Level l) { return l.ground.touchesDeadline(l.player.hitboxBounds()) || l.player.isGotHit(); }
    /** Reached the end of the course: the room's exit, where the checkpoint stood before #187 appended the route room (D67). */
    private boolean won(Level l) { return l.atRoomExit(); }
    private void settle(Level l, int frames) { for (int i = 0; i < frames; i++) frame(l); }
    /** Body right edge at {@code right}, standing on the floor, hero facing right. */
    private void place(Level l, float right) { l.player.position.set(right - HeroBody.RIGHT, 256); settle(l, 3); }
    private void retry(Level l) { l.resetCurrentRoom(player()); settle(l, 2); }

    /** What the scripted hero does about the traps; the early lever, block and wall part is the same for all. */
    private static final class Plan {
        boolean killMob = true, waitForPuff = true, crossLog = true, jumpBumps = true;
        float logStand = 0;
        int dawdleOnLog = 0, waitedFrames = 0;
        float stopAtRight = Float.MAX_VALUE;
        /** The second puffball (#973): seconds the hero first and last stands in its cloud column, whether it was not calm then, and the hero's x when its cloud was first out. */
        float column2First = -1, column2Last = -1, cloud2SeenAtX = -1;
        boolean column2NotCalm;
    }

    /** Result of a run: frames used, and why it stopped. */
    private record Run(int frames, boolean won, boolean died, float x) {}

    private boolean mobAhead(Level l) {
        for (var o : l.objects) if (o instanceof Enemy<?> e) {
            Rectangle en = e.hitboxBounds(), me = l.player.hitboxBounds();
            if (l.player.isOnGround() && en.x >= me.x && en.x - (me.x + me.width) < 18
                && en.y < me.y + me.height && en.y + en.height > me.y) return true;
        }
        return false;
    }

    /** Safe to start across the cloud: calm now and enough calm left to clear the 24 px column with a wide margin. */
    private boolean puffClear(Level l, Puffball p) {
        return p.currentPhase() == Puffball.Phase.CALM && p.cycleTime() + 0.6f < p.period() - p.cloudSeconds() - p.swellSeconds();
    }

    private Run run(Level l, Plan plan, int maxFrames) {
        Player p = l.player;
        int lastJump = -2, onLog = 0;
        boolean actionWasDown = false, wasMechanism = false;
        for (int f = 0; f < maxFrames; f++) {
            held.clear(); pressed.clear();
            float r = bodyRight(l);
            boolean right = true, doJump = false;
            // Wait in front of a cloud column (x 780-804, 1124-1148; body right <= 778, 1122) until the calm is long enough.
            if (plan.waitForPuff && r > ROOM_X + 128 && r <= ROOM_X + 138 && !puffClear(l, puff(l))) { right = false; plan.waitedFrames++; }
            if (plan.waitForPuff && r > ROOM_X + 472 && r <= ROOM_X + 482 && !puffClear(l, puff2(l))) { right = false; plan.waitedFrames++; }
            if (plan.jumpBumps) for (int i = 0; i < BUMPS.length; i++) {
                float takeOff = BUMPS[i][0] - TAKE_OFF_BEFORE[i];
                if (r >= takeOff && r < takeOff + 6 && p.isOnGround() && f - lastJump > 1) doJump = true;
            }
            if (plan.crossLog) {
                if (r >= LIP - 2 && r < LIP + 8 && p.isOnGround() && f - lastJump > 1) doJump = true;
                if (r >= LOG_END - 2 && r < LOG_END + 18 && p.isOnGround() && f - lastJump > 1) {
                    if (onLog++ >= plan.dawdleOnLog) doJump = true; else right = false;
                }
            }
            if (r >= plan.stopAtRight) right = false;
            if (right) held.add(Input.Keys.D);
            if (doJump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); lastJump = f; }
            boolean mechanism = p.canInteract();
            boolean action = plan.killMob && mobAhead(l); // D126: Up alone operates a mechanism
            if (plan.killMob && mobAhead(l)) mechanism = false;
            if (mechanism) held.add(Input.Keys.W);
            if (action && (!actionWasDown || wasMechanism != mechanism)) pressed.add(Input.Keys.K);
            wasMechanism = mechanism; actionWasDown = action;
            frame(l);
            if (watch != null) watch.observe(p);
            Puffball q2 = puff2(l);
            if (plan.cloud2SeenAtX < 0 && q2.currentPhase() == Puffball.Phase.CLOUD) plan.cloud2SeenAtX = bodyRight(l);
            if (bodyRight(l) > PUFF2_X + 8 - 12 && bodyLeft(l) < PUFF2_X + 8 + 12) {
                if (plan.column2First < 0) plan.column2First = (f + 1) * STEP;
                plan.column2Last = (f + 1) * STEP;
                if (q2.currentPhase() != Puffball.Phase.CALM) plan.column2NotCalm = true;
            }
            if (dead(l)) return new Run(f + 1, false, true, p.position.x);
            if (won(l)) return new Run(f + 1, true, false, p.position.x);
        }
        return new Run(maxFrames, false, false, p.position.x);
    }

    // ---- geometry and census ----

    @Test void theCourseHoldsExactlyTheTwoPuffballsTheThreeBumpsTheSecondRedMobAndTheLogAtTheirAuthoredPlaces() {
        Level l = level();
        assertEquals("forest-1-traps", l.currentRoomName());
        assertEquals(new Rectangle(ROOM_X, 0, ROOM_W, 368), l.ground.bounds(), "1120 px since #973 (it was one 640 px screen)");
        assertEquals(0, l.objects.stream().filter(ThornTrap.class::isInstance).count(), "the thorn tuft left with the split (#500, D110)");
        assertEquals(2, l.objects.stream().filter(Puffball.class::isInstance).count(), "two puffballs (#973): the first met at the entrance, the second in the hollow");
        assertEquals(304, puff(l).getY() + puff(l).getHeight(), .01f);
        assertEquals(304, puff2(l).getY() + puff2(l).getHeight(), .01f, "the second sac stands on the floor of the hollow");
        assertEquals(PUFF_X, puff(l).getX(), .01f);
        assertEquals(PUFF2_X, puff2(l).getX(), .01f);
        // the three bumps: solid blocks standing on the floor (y 304), 16, 32 and 32 px high, and no other block rises over the floor between the walls
        for (float[] b : BUMPS) {
            boolean found = false;
            for (var block : l.ground.collisionBlocks)
                if (block.getX() == b[0] && block.getWidth() == b[1] && block.getHeight() == b[2] && block.getY() == 304 - b[2]) found = true;
            assertTrue(found, "a bump at x " + b[0] + ", " + b[1] + " x " + b[2]);
        }
        assertEquals(1, l.ground.fallingPlatforms.stream().filter(f -> f.skin() == FallingPlatform.Skin.LOG).count(), "one log");
        assertEquals(0, l.ground.escalators.size(), "the escalators and their lever are in the escalator room");
        assertEquals(LOG_X, log(l).getX(), .01f);
        assertEquals(304, log(l).getY(), .01f, "flush with the floor");
        assertEquals(1, l.objects.stream().filter(RedMob.class::isInstance).count(), "only the trap-course RedMob: the first one is in forest-1-mob (#375)");
        assertEquals(0, l.objects.stream().filter(o -> o.getClass().getSimpleName().matches("FallingBranch|FallingStone|ExplosiveTrap|ThornVine")).count());
        // The pit has no floor between the lips.
        Rectangle pit = new Rectangle(LIP + 1, 304, PIT_END - LIP - 2, 48);
        for (var b : l.ground.collisionBlocks) if (!b.isEscalator())
            assertFalse(pit.overlaps(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight())), "a floor in the pit");
    }

    /**
     * The escalator room after the split (#500, D110) and the rework (#973, D271): its four falling platforms, two escalators, the wall and the lever that opens it,
     * and past the wall the RedMob and the exploding stump on the middle ledge; no puffball, no thorn.
     */
    @Test void theEscalatorRoomHoldsItsFourPlatformsTwoEscalatorsWallAndLeverTheRedMobAndTheStump() {
        Level l = new Level(assets, game, player(), "forest-1", Rectangle::new, emptyStock());
        l.enterNextRoom(player());
        l.enterNextRoom(player());
        assertEquals("forest-1-escalators", l.currentRoomName());
        assertEquals(new Rectangle(ESC_X, 0, 1072, 368), l.ground.bounds());
        assertEquals(4, l.ground.fallingPlatforms.stream().filter(f -> f.skin() == FallingPlatform.Skin.LOG).count(), "the four falling platforms, rotten logs");
        assertEquals(4, l.ground.fallingPlatforms.size(), "and nothing else that falls");
        assertEquals(2, l.ground.escalators.size(), "two escalators: lever 33 and its overhead escalator 34 are gone");
        assertEquals(1, l.ground.escalators.stream().filter(e -> e.isVertical).count());
        assertEquals(1, l.ground.escalators.stream().filter(e -> !e.isVertical).count());
        assertEquals(1, l.triggers.size(), "one lever");
        assertEquals(1, l.objects.stream().filter(com.jlogicsoftware.kimeria.entity.items.Actionable.class::isInstance).count(), "and the wall it opens");
        assertEquals(0, l.objects.stream().filter(o -> o instanceof Puffball || o instanceof ThornTrap).count(), "no puffball and no thorn");
        assertEquals(1, l.objects.stream().filter(RedMob.class::isInstance).count(), "the RedMob between ledge 1 and ledge 2 (#973)");
        assertEquals(1, l.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::isInstance).count(), "the stump on the middle ledge (#973)");
        assertEquals(ESC_X, l.player.position.x, .01f);
        assertEquals(256, l.player.position.y, .01f);
    }

    /**
     * #715: the lever wall cannot be jumped. A root hangs from the ceiling into the wall's top, so from either running
     * escalator, at every phase of its run, no jump to the right takes the body past the wall's near face while it is down.
     */
    @Sweep
    @Test void noJumpFromARunningEscalatorPassesTheLoweredWall() {
        for (float step : new float[]{1f / 144f, STEP, 1f / 30f, 1f / 20f})
            for (boolean vertical : new boolean[]{true, false}) sweepJumps(vertical, step);
    }

    private void sweepJumps(boolean vertical, float step) {
        Level l = new Level(assets, game, player(), "forest-1", Rectangle::new, emptyStock());
        l.enterNextRoom(player());
        l.enterNextRoom(player()); // forest-1-escalators
        int tries = 0;
        float cycle = vertical ? 4.5f : 7.7f; // seconds there and back, rounded up
        for (float phase = 0; phase < cycle; phase += 5 * STEP)
            for (float spot = 0; spot <= 1; spot += .25f)
                for (float release : new float[]{.25f, .5f, 3f}) {
                    held.clear(); pressed.clear();
                    l.resetCurrentRoom(player());
                    var ride = l.ground.escalators.stream().filter(e -> e.isVertical == vertical).findFirst().orElseThrow();
                    l.player.position.set(ESC_X, 256);
                    for (float t = 0; t < phase; t += step) { l.update(step); pressed.clear(); }
                    // The body's left edge from half over the platform's left end to half over its right end.
                    l.player.position.set(ride.getX() - HeroBody.CENTRE + spot * ride.getWidth(), ride.getY() - HeroBody.FEET);
                    l.player.velocity.setZero();
                    for (int i = 0; i < 3; i++) { l.update(step); pressed.clear(); }
                    if (l.player.currentEscalator() != ride) continue; // an end of the platform may slip from under him
                    tries++;
                    pressed.add(Input.Keys.J);
                    for (float t = 0; t < 2f; t += step) {
                        held.clear(); held.add(Input.Keys.J);
                        if (t < release) held.add(Input.Keys.D);
                        l.update(step); pressed.clear();
                        assertTrue(bodyRight(l) <= WALL_X + .01f, "past the lowered wall from the " + (vertical ? "lift" : "escalator")
                            + " at phase " + phase + ", spot " + spot + ", release " + release + ", step " + step + ": " + l.player.position);
                    }
                }
        assertTrue(tries > 300, "the sweep jumps from the platform: " + tries);
    }

    /** The course's own walls (#500): the seam walls at x 624 and 640 and the floor from x 640 stand where the card and the drawn seam say. */
    @Test void theSeamWallsAndTheFloorStandWhereTheCardSaysAndTheEntranceIsSafe() {
        Level l = level();
        Rectangle left = null;
        for (var b : l.ground.collisionBlocks) if (b.getX() == ROOM_X && b.getWidth() == 16 && b.getY() == 0) left = new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight());
        assertNotNull(left, "the course's left wall (640, 0, 16 x 320)");
        assertEquals(304, left.height, .01f);
        assertEquals(START_X, l.player.position.x, .01f);
        assertEquals(256, l.player.position.y, .01f);
        assertFalse(l.player.canInteract());
        Puffball p = puff(l);
        float cloudLeft = p.getX() + p.getWidth() / 2f - 12;
        assertTrue(cloudLeft - (START_X + 48) >= 48, "the cloud is clear of the entrance's 48 px square: " + (cloudLeft - (START_X + 48)));
        assertTrue(cloudLeft - (START_X + 29) >= 60, "from the body's right edge the cloud is about 80 px away");
    }

    @Test void nothingSharesAnEnvelopeOrATelegraphWithAnythingElse() {
        Level l = level();
        Rectangle mobWorst = mobReach(l);
        Rectangle cloud = new Rectangle(puff(l).getX() + puff(l).getWidth() / 2f - 12, 272, 24, 32);
        Rectangle cloud2 = new Rectangle(puff2(l).getX() + puff2(l).getWidth() / 2f - 12, 272, 24, 32);
        Rectangle pit = new Rectangle(LIP, 284, PIT_END - LIP, 80);
        Rectangle checkpoint = new Rectangle(CHECKPOINT_X, 256, 16, 48); // the RoomExit
        Rectangle[] areas = {cloud, cloud2, mobWorst, pit};
        for (int i = 0; i < areas.length; i++) for (int j = i + 1; j < areas.length; j++)
            assertFalse(areas[i].overlaps(areas[j]), "areas " + i + " and " + j + " overlap: " + areas[i] + " " + areas[j]);
        assertTrue(mobWorst.x - (cloud2.x + cloud2.width) >= 24, "24 px between the second cloud and the mob's reach: " + (mobWorst.x - (cloud2.x + cloud2.width)));
        assertTrue(cloud2.x - (cloud.x + cloud.width) >= 96, "the two puffballs are two beats, more than 96 px apart (D105): " + (cloud2.x - (cloud.x + cloud.width)));
        assertTrue(pit.x - (mobWorst.x + mobWorst.width) >= 48, "a run-up between the mob's reach and the lip: " + (pit.x - (mobWorst.x + mobWorst.width)));
        assertTrue(checkpoint.x - (pit.x + pit.width) >= 48, "D44-D47: the room exit is 48 px clear of the pit");
        // The entrance is far away from everything (the loader also enforces this).
        assertTrue(cloud.x - (START_X + 48) >= 48);
        assertFalse(new Rectangle(CHECKPOINT_X - 48, 256, 112, 48).overlaps(cloud));
    }

    /** The mob's worst-case reach: where its body and the whip can be while it chases inside its patrol range. */
    private Rectangle mobReach(Level l) {
        // offNeg 2 / offPos 2 tiles around x 1408: the hero's centre must be in x 1376-1440; the body centre follows it,
        // the body is 20 px wide and the whip reaches 6 px past the body.
        float left = MOB_X - 32 - 10 - 6, right = MOB_X + 32 + 10 + 6;
        return new Rectangle(left, 272, right - left, 32);
    }

    // ---- the mastered route ----

    @Test void theMasteredRouteReachesTheRoomExitWithZeroAmmunitionInUnderTwentySeconds() {
        Level l = level();
        assertEquals(0, l.rangedStock.count());
        Plan plan = new Plan();
        Run r = run(l, plan, 60 * 30);
        assertTrue(r.won, "reached the room exit: " + r);
        float seconds = r.frames * STEP;
        System.out.printf(java.util.Locale.ROOT, "forest-1 mastered route (zero ammunition): %.2f s, of which %.2f s waiting for the puffball%n", seconds, plan.waitedFrames * STEP);
        assertTrue(seconds <= 20f, "the 20 s budget: " + seconds);
        assertEquals(COURSE_S, seconds, PIN_MARGIN, "the pinned mastered route (D105)");
        assertEquals(0, plan.waitedFrames, "the mastered walker never waits for the puffball: it is sunk before he arrives");
        assertTrue(l.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.items.Fireball.class::isInstance), "no projectile");
        assertEquals(0, l.rangedStock.count());
        assertTrue(newMob(l).isDefeated(), "the sword took the second RedMob");
    }

    /**
     * D271 (#973): the mastered route asks for five jumps, counted by {@link RouteJumps}: the three bumps (blocks of 16, 32 and 32 px standing on the floor under the
     * arc, none walked up: there is no step-up), the pit from its lip onto the log and the pit again from the log to the far floor. The puffballs are
     * clouds in the air above the floor and the route never jumps over either of them.
     */
    @Test void theMasteredRouteMakesFiveCountedRequiredJumps() {
        watch = new RouteJumps();
        Level l = level();
        Run r = run(l, new Plan(), 60 * 30);
        assertTrue(r.won, "the route reaches the exit: " + r);
        // the exit is touched in the air at the end of the last leap: let him land so that the jump is seen
        for (int i = 0; i < 60 && !l.player.isOnGround(); i++) { held.clear(); held.add(Input.Keys.D); frame(l); watch.observe(l.player); }
        java.util.List<Rectangle> solids = new java.util.ArrayList<>(), floorTraps = new java.util.ArrayList<>();
        for (var b : l.ground.collisionBlocks) if (!b.isWall()) solids.add(new Rectangle(b.getX(), b.getY(), b.getWidth(), b.getHeight()));
        for (Puffball p : puffs(l)) floorTraps.add(new Rectangle(p.getX() + p.getWidth() / 2f - 12, 280, 24, 24));
        assertEquals(5, watch.required(solids, floorTraps), "jumps");
        assertEquals(5, watch.required(solids, java.util.List.of()), "jumps, with no puffball counted as a floor trap: none of the five is over a cloud");
        watch = null;
    }

    /**
     * The rolling floor needs its jumps: a hero who only walks stands against the first bump's face and goes no further (there is no step-up),
     * alive, and one who has jumped the first still stands against the second.
     */
    @Test void aHeroWhoNeverJumpsStopsAtTheFirstBump() {
        Level l = level();
        Plan plan = new Plan(); plan.jumpBumps = false; plan.crossLog = false;
        Run r = run(l, plan, 60 * 12);
        assertFalse(r.won || r.died, "he is neither through nor dead: " + r);
        assertEquals(BUMPS[0][0], bodyRight(l), 1f, "stopped against the first bump's face");
    }

    /**
     * Each bump is jumped from a window of the floor, not a knife edge (swept one pixel at a time): the body's right edge may leave this far before the face
     * (nearer than the rise of the arc needs, he hits the face of a 32 px bump; much earlier he lands in front of it, where the sweep starts). The
     * measured windows are pinned from below: a hero who took off in them is past the bump (body left beyond its far edge) on the floor, alive, within 1.5 s.
     */
    @Test void eachBumpIsJumpedFromAWindowOfTheFloor() {
        int[] minimum = {20, 20, 20};
        float[] startRight = {ROOM_X + 186, ROOM_X + 288, ROOM_X + 480};
        for (int i = 0; i < BUMPS.length; i++) {
            float face = BUMPS[i][0], far = face + BUMPS[i][1];
            int ok = 0; float lo = Float.NaN, hi = Float.NaN;
            for (float take = startRight[i] + 4; take < face; take += 1) {
                Level l = level();
                place(l, startRight[i]);
                boolean jumped = false, past = false;
                for (int f = 0; f < 90 && !dead(l) && !past; f++) {
                    held.clear(); pressed.clear();
                    held.add(Input.Keys.D);
                    if (!jumped && l.player.isOnGround() && bodyRight(l) >= take) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                    frame(l);
                    past = !dead(l) && jumped && l.player.isOnGround() && bodyLeft(l) >= far; // stops there: the next object is not this test's
                }
                if (past) { ok++; if (Float.isNaN(lo)) lo = take; hi = take; }
            }
            System.out.printf(java.util.Locale.ROOT, "forest-1 bump %d (face %.0f): take-off window %d px, body right %.0f to %.0f%n", i + 1, face, ok, lo, hi);
            assertTrue(ok >= minimum[i], "bump " + (i + 1) + ": a take-off window of " + ok + " px, at least " + minimum[i]);
        }
    }

    /**
     * The hollow has to be walked: the second bump's top is 176 px short of the third's, and no jump from it (running right, taking off from 24 px before the
     * edge to 14 px past it, or walking off and jumping up to 15 frames later, the coyote and the buffer) lands on the third bump or beyond: the first landing is
     * on the floor of the hollow, where the puffball stands.
     */
    @Sweep
    @Test void noJumpFromTheSecondBumpCrossesTheHollowToTheThird() {
        float edge = BUMPS[1][0] + BUMPS[1][1], third = BUMPS[2][0];
        int tries = 0;
        for (float takeoff = edge - 24; takeoff <= edge + 14; takeoff += 2) for (int late = -1; late <= 15; late++) {
            Level l = level();
            l.player.position.set(edge - 30 - HeroBody.RIGHT, 304 - BUMPS[1][2] - HeroBody.FEET); settle(l, 3);
            assertEquals(304 - BUMPS[1][2], l.player.hitboxBounds().y + l.player.hitboxBounds().height, .5f, "he stands on the second bump");
            int off = -1; boolean jumped = false;
            for (int f = 0; f < 60 * 3 && !dead(l); f++) {
                held.clear(); pressed.clear();
                held.add(Input.Keys.D);
                if (off < 0 && bodyLeft(l) >= edge) off = f;
                boolean go = !jumped && (late < 0 ? bodyRight(l) >= takeoff : off >= 0 && f == off + late);
                if (go) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                frame(l);
                if (jumped && l.player.isOnGround() && f > 2) {
                    float feet = l.player.hitboxBounds().y + l.player.hitboxBounds().height;
                    assertEquals(304, feet, .5f, "the first landing is on the hollow's floor: take-off " + takeoff + " late " + late + " body left " + bodyLeft(l));
                    assertTrue(bodyLeft(l) < third, "short of the third bump: " + bodyLeft(l));
                    tries++;
                    break;
                }
            }
        }
        assertTrue(tries > 100, "the sweep landed: " + tries);
    }

    /**
     * The second puffball (#973, D71): its cloud is out while the mastered hero is still short of the second bump, so it is seen acting before it is reached (it
     * rings its cycle at phase 2.0: swell at 0.6 s, cloud from 1.0 to 2.0 s, calm again from 2.0 s); the hero crosses its column in the calm (3.1 to 3.4 s, no wait),
     * with the default warning and with the longer-warnings assist.
     */
    @Test void theSecondPuffballIsSeenInItsCloudBeforeItIsReachedAndCrossedInTheCalm() {
        for (boolean assist : new boolean[]{false, true}) {
            warnings = new TrapWarnings();
            if (assist) setLonger(true);
            Level l = level();
            Plan plan = new Plan();
            Run r = run(l, plan, 60 * 30);
            assertTrue(r.won, "assist " + assist + ": " + r);
            System.out.printf(java.util.Locale.ROOT, "forest-1 second puffball (assist %b): cloud first seen with the hero at x %.0f, in its column %.2f to %.2f s, waited %d frames%n",
                assist, plan.cloud2SeenAtX, plan.column2First, plan.column2Last, plan.waitedFrames);
            assertTrue(plan.cloud2SeenAtX > 0 && plan.cloud2SeenAtX < BUMPS[1][0] - 40, "its cloud is out while the hero is short of the second bump: " + plan.cloud2SeenAtX);
            assertTrue(plan.column2First > 0, "the hero crosses its column");
            assertFalse(plan.column2NotCalm, "and does it in the calm");
            assertEquals(0, plan.waitedFrames, "without waiting");
        }
    }

    @Test void aRetryRebuildsEveryTrapAndTheSameRoutePassesWithTheSameTime() {
        Level l = level();
        float first = 0;
        for (int attempt = 0; attempt < 3; attempt++) {
            if (attempt > 0) {
                retry(l); rememberMob(l); rememberLog(l);
                assertFalse(log(l).isFalling());
                assertFalse(newMob(l).isDefeated(), "the mob is back");
                assertEquals(puff(level()).cycleTime(), puff(l).cycleTime(), 2 * STEP, "the rhythm restarts at its authored phase");
                assertEquals(START_X, l.player.position.x, 8f, "back at the spawn");
            }
            Run r = run(l, new Plan(), 60 * 30);
            assertTrue(r.won, "attempt " + attempt + ": " + r);
            if (attempt == 0) first = r.frames * STEP;
            else assertEquals(first, r.frames * STEP, 3 * STEP, "a retry reproduces the route time");
        }
    }

    @Test void aRetryAfterADeathAtTheLogCostsTheWholeRouteAndIsMeasured() {
        Level l = level();
        Plan plan = new Plan(); plan.dawdleOnLog = 400; // stands on the log until it falls
        Run died = run(l, plan, 60 * 40);
        assertTrue(died.died, "standing on the log is fatal: " + died);
        float costToLog = died.frames * STEP;
        System.out.printf(java.util.Locale.ROOT, "forest-1 retry after dying at the log: %.2f s to get back there%n", costToLog);
        assertTrue(costToLog <= 20f, "a death at the log replays at most the whole 20 s budget: " + costToLog);
        assertEquals(RETRY_AT_LOG_S, costToLog, PIN_MARGIN, "the card's retry cost for a death at the log (was 12.73 s before the split, #500)");
        retry(l); rememberMob(l); rememberLog(l);
        assertTrue(run(l, new Plan(), 60 * 30).won);
    }

    // ---- each trap by itself ----

    @Test void theSecondRedMobCanBeSteppedOnOrSlainAndNeverNeedsAmmunition() {
        // Sword: the default plan. Stomp: jump on its head.
        Level l = level();
        place(l, MOB_X - 22);
        RedMob mob = newMob(l);
        assertFalse(mob.isDefeated());
        Plan sword = new Plan(); sword.crossLog = false;
        // Start next to the mob (past the cloud), sword it.
        for (int i = 0; i < 60 * 6 && !mob.isDefeated() && !dead(l); i++) {
            held.clear(); pressed.clear();
            if (mobAhead(l)) pressed.add(Input.Keys.K); else held.add(Input.Keys.D);
            frame(l);
        }
        assertTrue(mob.isDefeated() && !dead(l), "the sword takes the mob without a hit");
        assertEquals(0, l.rangedStock.count());
        // Stomp: some takeoff distance in front of the mob always works (swept), and none needs ammunition.
        int ok = 0;
        for (int gap = 8; gap <= 90; gap += 2) {
            Level s = level();
            place(s, MOB_X - 96); // short of the mob's reach
            RedMob m2 = newMob(s);
            for (int i = 0; i < 60 * 4 && !m2.isDefeated() && !dead(s); i++) {
                held.clear(); pressed.clear();
                held.add(Input.Keys.D);
                float g = m2.hitboxBounds().x - bodyRight(s);
                if (s.player.isOnGround() && g <= gap && g > gap - 4) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                frame(s);
            }
            if (m2.isDefeated() && !dead(s)) ok++;
        }
        System.out.println("forest-1 second RedMob: stomp works from " + ok + " of 42 takeoff gaps");
        assertTrue(ok >= 3, "a stomp takes the mob from several takeoff distances: " + ok);
    }

    @Test void theMobStaysInsideItsPatrolAndOutsideTheCloudColumnAndShortOfThePit() {
        Level l = level();
        place(l, MOB_X - 22); // hero inside the mob's range on its left edge, mob never killed, hero stands still
        float minX = Float.MAX_VALUE, maxX = -1;
        for (int i = 0; i < 60 * 10 && !dead(l); i++) {
            held.clear();
            if (i % 120 < 60) held.add(Input.Keys.A); else held.add(Input.Keys.D);
            frame(l);
            Rectangle b = newMob(l).hitboxBounds();
            minX = Math.min(minX, b.x); maxX = Math.max(maxX, b.x + b.width);
            Rectangle reach = mobReach(l);
            assertTrue(b.x >= reach.x && b.x + b.width <= reach.x + reach.width, "mob body " + b + " inside the reach " + reach);
        }
        assertTrue(minX > puff2(l).getX() + puff2(l).getWidth() / 2f + 12, "the mob never reaches the second cloud column: " + minX);
        assertTrue(maxX < LIP, "the mob never reaches the pit's lip: " + maxX);
    }

    @Test void thePuffballCloudKillsAHeroTimedIntoItAndALateWalkerFindsTheTellSwelling() {
        Level l = level();
        Puffball p = puff(l);
        // Wait for the cloud then step in.
        place(l, PUFF_X - 14);
        int guard = 0;
        while (p.currentPhase() != Puffball.Phase.CLOUD && guard++ < 60 * 10) frame(l);
        assertEquals(Puffball.Phase.CLOUD, p.currentPhase());
        held.add(Input.Keys.D);
        for (int i = 0; i < 40 && !dead(l); i++) frame(l);
        assertTrue(dead(l), "a hero in the cloud is killed");
        // The swell comes before the cloud, for the shared warning.
        Level m = level();
        Puffball q = puff(m);
        int swell = 0; boolean sawSwell = false;
        for (int i = 0; i < 60 * 10 && q.currentPhase() == Puffball.Phase.CLOUD; i++) frame(m); // the cloud is out at the entry (phase 3.4): let it sink
        for (int i = 0; i < 60 * 10; i++) {
            frame(m);
            if (q.currentPhase() == Puffball.Phase.SWELL) { swell++; sawSwell = true; }
            if (q.currentPhase() == Puffball.Phase.CLOUD) break;
        }
        assertTrue(sawSwell);
        assertEquals(TrapWarnings.DEFAULT_WARNING_SECONDS, swell * STEP, 3 * STEP, "swell before the cloud");
    }

    /**
     * The puffball's first sight (#500, D110; D84: no gotcha): its clock starts at the room's entry at phase 3.4, so the cloud is out at the
     * entry, sinks at 0.6 s, the mastered walker crosses its column in the calm (0.8 to 1.2 s), and a hero who dawdles meets the swell at 3.2 s
     * (the tell) before the next cloud at 3.6 s.
     */
    @Test void thePuffballIsOutAtTheEntrySinksBeforeTheWalkerArrivesAndSwellsBeforeItsNextCloud() {
        Level idle = level();
        Puffball p = puff(idle);
        assertEquals(Puffball.Phase.CLOUD, p.currentPhase(), "the cloud is out at the entry: the player sees the trap act");
        float sank = -1, swelled = -1, clouded = -1;
        for (int i = 1; i <= 60 * 5; i++) {
            frame(idle);
            float t = i * STEP;
            if (sank < 0 && p.currentPhase() != Puffball.Phase.CLOUD) sank = t;
            if (sank >= 0 && swelled < 0 && p.currentPhase() == Puffball.Phase.SWELL) swelled = t;
            if (swelled >= 0 && clouded < 0 && p.currentPhase() == Puffball.Phase.CLOUD) clouded = t;
        }
        assertEquals(0.6f, sank, 3 * STEP, "the cloud sinks at 0.6 s");
        assertEquals(3.2f, swelled, 3 * STEP, "the tell comes at 3.2 s");
        assertEquals(3.6f, clouded, 3 * STEP, "the next cloud at 3.6 s");
        Level walk = level();
        Puffball q = puff(walk);
        float cloudLeft = q.getX() + q.getWidth() / 2f - 12, cloudRight = cloudLeft + 24;
        float first = -1, last = -1;
        for (int i = 1; i <= 60 * 3 && !won(walk); i++) {
            held.clear(); held.add(Input.Keys.D);
            frame(walk);
            assertFalse(walk.player.isGotHit(), "the mastered walker is never hit by the cloud at all: frame " + i);
            assertFalse(dead(walk), "and never dies on the way across: frame " + i);
            if (bodyRight(walk) > cloudLeft && bodyLeft(walk) < cloudRight) {
                if (first < 0) first = i * STEP;
                last = i * STEP;
                assertEquals(Puffball.Phase.CALM, q.currentPhase(), "he crosses the column in the calm");
            }
            if (bodyLeft(walk) > cloudRight + 4) break;
        }
        assertTrue(first > sank, "he reaches the column after the cloud has sunk: " + first + " vs " + sank);
        assertTrue(last < swelled, "and is across before the swell: " + last + " vs " + swelled);
        System.out.printf(java.util.Locale.ROOT, "forest-1 puffball: sinks %.2f s, walker in the column %.2f to %.2f s, swell %.2f s, next cloud %.2f s%n", sank, first, last, swelled, clouded);
    }

    @Test void theLogHoldsForTheSharedWarningThenFallsAndALingererFallsIntoThePitWhichIsARetry() {
        for (boolean assist : new boolean[]{false, true}) {
            warnings = new TrapWarnings();
            if (assist) setLonger(true);
            Level l = level();
            place(l, LIP - 40);
            // Jump on the log from the lip.
            int f = 0;
            boolean onLog = false;
            while (!log(l).isFalling() && f < 600) {
                held.clear(); pressed.clear();
                if (bodyRight(l) < LIP - 2) held.add(Input.Keys.D);
                else if (!onLog && l.player.isOnGround() && bodyRight(l) >= LIP - 2) { held.add(Input.Keys.D); held.add(Input.Keys.J); pressed.add(Input.Keys.J); onLog = true; }
                else held.add(Input.Keys.D);
                frame(l); f++;
                if (dead(l)) break;
            }
            assertTrue(log(l).isFalling(), "landing lights the log (assist " + assist + ")");
            int fall = 0;
            held.clear();
            while (!dead(l) && fall < 60 * 6) { frame(l); fall++; }
            assertTrue(dead(l), "a hero who stands on the log is dropped into the pit, which is the retry");
            retry(l); rememberLog(l);
            assertFalse(log(l).isFalling());
            assertTrue(alive(l));
        }
    }

    /**
     * The shortcut sweep (D166, #705): with the log gone nothing carries the 14x28 hero over the pit. Running right he jumps from
     * the near lip, or walks off it and jumps 0 to 20 frames later (past the end of coyote time); every attempt ends in the pit.
     * The 144 px pit of #500 was crossed this way (a coyote jump), so the pit is 176 px now.
     */
    @Sweep
    @Test void withTheLogGoneNoJumpFromTheLipCrossesThePit() {
        float lipGone = LIP; // the body's left edge here has left the floor
        for (float takeoff = LIP - 12; takeoff <= LIP + 14; takeoff += 2) for (int late = -1; late <= 20; late++) {
            Level l = level();
            l.ground.fallingPlatforms.clear();
            place(l, LIP - 40);
            int off = -1;
            boolean jumped = false;
            for (int f = 0; f < 60 * 5 && !dead(l); f++) {
                held.clear(); pressed.clear();
                held.add(Input.Keys.D);
                if (off < 0 && bodyLeft(l) >= lipGone) off = f;
                boolean go = !jumped && (late < 0 ? bodyRight(l) >= takeoff : off >= 0 && f == off + late);
                if (go) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                frame(l);
                assertFalse(l.player.isOnGround() && bodyRight(l) > PIT_END, "landed beyond the pit: takeoff " + takeoff + " late " + late
                    + " at body left " + bodyLeft(l));
            }
            assertTrue(dead(l), "the pit takes him: takeoff " + takeoff + " late " + late);
        }
    }

    private void rememberLog(Level l) {
        theLog = l.ground.fallingPlatforms.stream().filter(f -> f.skin() == FallingPlatform.Skin.LOG).findFirst().orElseThrow();
    }

    private boolean alive(Level l) { return !dead(l); }

    @Test void aLogThatHasFallenLeavesTheRetryNotAStuckHero() {
        Level l = level();
        place(l, LIP - 20);
        log(l).collideWithActor(); // landed once and stepped back
        for (int i = 0; i < 60 * 4; i++) frame(l);
        assertTrue(log(l).isRemoved() || log(l).isFalling());
        // From the near lip the pit cannot be jumped (wider than any jump) so the hero falls: a retry restores the log.
        held.clear(); held.add(Input.Keys.D);
        for (int i = 0; i < 60 * 3 && !dead(l); i++) {
            if (bodyRight(l) >= LIP - 2 && l.player.isOnGround()) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
            frame(l);
        }
        assertTrue(dead(l), "the pit is the retry");
        retry(l); rememberLog(l);
        assertFalse(log(l).isRemoved());
        assertFalse(log(l).isFalling());
    }

    @Test void theWholeRouteStillPassesWithTheLongerWarningsAssist() {
        warnings = new TrapWarnings();
        setLonger(true);
        Level l = level();
        Run r = run(l, new Plan(), 60 * 30);
        assertTrue(r.won, "assist route: " + r);
        System.out.printf(java.util.Locale.ROOT, "forest-1 mastered route with the assist: %.2f s%n", r.frames * STEP);
        assertTrue(r.frames * STEP <= 20f);
    }
}
