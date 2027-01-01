package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Application;
import com.jlogicsoftware.kimeria.testsupport.FixtureFiles;
import com.jlogicsoftware.kimeria.testsupport.LevelMaps;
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
import com.jlogicsoftware.kimeria.effects.EnvironmentFx;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.testsupport.ExpectedWarnings;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.objects.FallingBranch;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.GroundShadow;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Position-triggered falling traps (D45, #232) in the fixture {@code falling-traps-test}: one room 640 px wide,
 * floor top y 320, the hero 14 px wide x 28 tall running at 129 px/s (D166). The branch hangs at x 160-192, y 224-240
 * (zone x 144-192), the stone starts flush with the room top at x 400-416 (zone x 352-416).
 * Recipe: docs/ROOMS.md "Falling traps".
 */
class FallingTrapsTest {
    private static final float STEP = 1f / 60f;
    private static final float BRANCH_LEFT = 160, BRANCH_RIGHT = 192, STONE_LEFT = 400, STONE_RIGHT = 416;
    private static final float ZONE_BRANCH_LEFT = 144, ZONE_STONE_LEFT = 352;
    /** Body left of a hero inside the branch's zone, its right edge 1 px short of the column. */
    private static final float BESIDE_BRANCH = BRANCH_LEFT - HeroBody.W - 1;

    private final java.util.List<String> sounds = new java.util.ArrayList<>();
    /** What each region the traps asked for was cut from. */
    private final java.util.Map<TextureRegion, String> crops = new java.util.IdentityHashMap<>();
    private boolean shakeDisabled;
    private final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
    private TouchControls touch;
    private final GamepadInput pad = new GamepadInput();
    private final TrapWarnings warnings = new TrapWarnings();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) {
            TextureRegion region = new TextureRegion();
            crops.put(region, path + " " + x + " " + y + " " + w + " " + h);
            return region;
        }
        @Override public BitmapFont font(int size) { return null; }
    };
    private final GameContext game = (GameContext) Proxy.newProxyInstance(
        GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch;
            case "language" -> Language.ENGLISH;
            case "isGameStarted" -> true;
            case "playSounds" -> true;
            case "playSound" -> sounds.add((String) args[0]);
            case "screenShakeDisabled" -> shakeDisabled;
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
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isKeyPressed" -> held.contains((int) args[0]);
            case "isKeyJustPressed" -> pressed.contains((int) args[0]);
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getDeltaTime")) return STEP;
                Class<?> r = method.getReturnType();
                return r == boolean.class ? false : r == int.class ? 0 : r == float.class ? 0f : r == long.class ? 0L : null;
            });
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.HeadlessDesktop;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> null;
            });
        touch = new TouchControls(assets, game, null, 640, 360);
    }

    @AfterEach void restoreGlobals() {
        Gdx.app = previousApp; Gdx.graphics = previousGraphics; Gdx.input = previousInput; Gdx.files = previousFiles;
        held.clear(); pressed.clear();
    }

    private Level load(String map) { return new Level(assets, game, new Player(assets, game, 0, 0), map, Rectangle::new); }
    private Level level() { return load("falling-traps-test"); }
    private FallingBranch branch(Level l) { return l.objects.stream().filter(FallingBranch.class::isInstance).map(FallingBranch.class::cast).findFirst().orElseThrow(); }
    private FallingStone stone(Level l) { return l.objects.stream().filter(FallingStone.class::isInstance).map(FallingStone.class::cast).findFirst().orElseThrow(); }

    private void frame(Level l) { l.update(STEP); pressed.clear(); }
    private void settle(Level l, int frames) { held.clear(); for (int i = 0; i < frames; i++) frame(l); }
    /** Puts the hero's body with its left edge at {@code bodyLeft}, standing on the floor. */
    private void place(Level l, float bodyLeft) { l.player.position.set(bodyLeft - HeroBody.LEFT, 272); settle(l, 2); }
    private float bodyLeft(Level l) { return l.player.hitboxBounds().x; }
    private boolean dead(Level l) { return l.player.isGotHit(); }
    private void run(Level l, boolean right, boolean jump) {
        held.clear();
        held.add(right ? Input.Keys.D : Input.Keys.A);
        if (jump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
        frame(l);
    }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(warnings, longer);
    }

    private int framesUntil(Level l, FallingTrap t, FallingTrap.State target, int limit) {
        int n = 0;
        while (t.state() != target && n < limit) { frame(l); n++; }
        return n;
    }

    @Test void bothTrapsLoadArmedWithTheirLandingAndZone() {
        Level l = level();
        FallingBranch b = branch(l);
        FallingStone s = stone(l);
        assertEquals(FallingTrap.State.ARMED, b.state());
        assertEquals(FallingTrap.State.ARMED, s.state());
        assertEquals(320f, b.landingBottom(), 0.001f);
        assertEquals(320f, s.landingBottom(), 0.001f);
        assertEquals(new Rectangle(144, 224, 48, 96), b.zone());
        assertNull(b.lethalBounds(), "a resting branch is scenery");
        assertNull(s.lethalBounds());
        assertTrue(l.objects.stream().noneMatch(Carryable.class::isInstance), "the trap stone is not the hero's throwable stone");
    }

    @Test void theZoneTriggersOnEntryAndNotBefore() {
        Level l = level();
        place(l, 40);
        settle(l, 120);
        assertEquals(FallingTrap.State.ARMED, branch(l).state());
        assertEquals(FallingTrap.State.ARMED, stone(l).state());
        place(l, ZONE_BRANCH_LEFT - HeroBody.W - 1); // body right edge 1 px short of the zone
        settle(l, 2);
        assertEquals(FallingTrap.State.ARMED, branch(l).state());
        place(l, ZONE_BRANCH_LEFT - HeroBody.W + 1); // overlaps by 1 px
        assertEquals(FallingTrap.State.WARNING, branch(l).state());
        assertEquals(FallingTrap.State.ARMED, stone(l).state(), "a trap reacts only to its own zone");
    }

    /** Frames the trap spends in WARNING after the frame that arms it: the update count is deterministic. */
    private int warningFrames(Level l, FallingTrap t) {
        int n = 0;
        while (t.state() == FallingTrap.State.WARNING && n < 500) { frame(l); n++; }
        return n;
    }

    private static int framesToReach(float elapsed, float total) {
        int n = 0;
        while (elapsed < total) { elapsed += STEP; n++; }
        return n;
    }

    @Test void warningLastsTheSharedD7ValueAndLongerWithTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            assertEquals(ExpectedWarnings.standard(longer), warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS), 1e-6f);
            for (boolean stone : new boolean[]{false, true}) {
                Level l = level();
                FallingTrap t = stone ? stone(l) : branch(l);
                l.player.position.set((stone ? ZONE_STONE_LEFT : ZONE_BRANCH_LEFT - 5) - HeroBody.LEFT, 272);
                while (t.state() == FallingTrap.State.ARMED) frame(l); // the frame that arms it counts as 0 elapsed
                assertEquals(ExpectedWarnings.standard(longer), t.warningTotalSeconds(), 1e-6f);
                // Exact: the trap adds one 1/60 s step per update (float), so the count is that sum crossing the total.
                // The count is not seconds/step rounded: float steps can sum to just under the total, so one more update is needed.
                int expected = framesToReach(0f, t.warningTotalSeconds());
                assertEquals(expected, warningFrames(l, t), (stone ? "stone" : "branch") + " warning frames, longer=" + longer);
            }
        }
    }

    @Test void pausingFreezesTheWarningAndTheFallAndResumingContinuesRatherThanRestarts() {
        Level l = level();
        FallingBranch b = branch(l);
        place(l, BESIDE_BRANCH);
        for (int i = 0; i < 20; i++) frame(l);
        float elapsed = b.warningElapsedSeconds();
        assertTrue(elapsed > 0.3f);
        // KimeriaGame stops calling Level.update while paused: nothing else advances the trap, however long.
        try { Thread.sleep(50); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        assertEquals(elapsed, b.warningElapsedSeconds(), 0f);
        assertEquals(FallingTrap.State.WARNING, b.state());
        assertEquals(framesToReach(elapsed, TrapWarnings.DEFAULT_WARNING_SECONDS), warningFrames(l, b), "the remaining warning is what was left, not a fresh full warning");
        float y = b.bodyBounds().y;
        for (int i = 0; i < 5; i++) frame(l);
        float fallen = b.bodyBounds().y;
        assertTrue(fallen > y);
        assertEquals(fallen, b.bodyBounds().y, 0f, "paused mid-fall: the position holds");
        assertEquals(FallingTrap.State.SPENT, b.state() == FallingTrap.State.FALLING ? runOut(l, b) : b.state());
    }

    private FallingTrap.State runOut(Level l, FallingTrap t) { framesUntil(l, t, FallingTrap.State.SPENT, 300); return t.state(); }

    @Test void branchTellsRustlesThenSagsAndFallsWithARealFlightTime() {
        Level l = level();
        FallingBranch b = branch(l);
        assertEquals(0, b.frame());
        // Stand outside the column but inside the zone: left of the branch, body right 159.
        place(l, BESIDE_BRANCH);
        Set<Integer> early = new HashSet<>(), late = new HashSet<>();
        while (b.state() == FallingTrap.State.WARNING) {
            (b.warningProgress() < 0.5f ? early : late).add(b.frame());
            frame(l);
        }
        assertEquals(Set.of(0, 1), early, "rustle: leaves shake against the resting frame");
        assertEquals(Set.of(2), late, "sag");
        assertEquals(FallingTrap.State.FALLING, b.state());
        assertEquals(3, b.frame());
        int flight = framesUntil(l, b, FallingTrap.State.SPENT, 300);
        float expected = FallingTrap.flightSeconds(320 - 240);
        assertEquals(0.42f, expected, 0.01f);
        assertEquals(expected / STEP, flight, 3, "80 px drop under 900 px/s^2");
        assertEquals(320f, b.bodyBounds().y + b.bodyBounds().height, 0.001f);
        assertFalse(dead(l), "hero left of the column is not hit");
    }

    @Test void theTrunkSideOfTheSplitStaysWhereTheBranchHungWhileTheRestFalls() {
        Level l = level();
        FallingBranch b = branch(l);
        NoopBatch batch = new NoopBatch();
        float hungY = b.bodyBounds().y;
        place(l, BESIDE_BRANCH);
        while (b.state() == FallingTrap.State.WARNING) {
            batch.record(2);
            b.render(batch);
            assertEquals(1, batch.drawnCount(), "while it hangs the branch is one frame");
            frame(l);
        }
        for (FallingTrap.State state : new FallingTrap.State[]{FallingTrap.State.FALLING, FallingTrap.State.SPENT}) {
            framesUntil(l, b, state, 300);
            frame(l);
            batch.record(3);
            b.render(batch);
            assertEquals(2, batch.drawnCount(), state + ": the stub and the fallen piece");
            assertEquals("images/objects/trap-branch.png 0.0 0.0 11.0 16.0", crops.get(batch.drawnRegion(0)),
                "the trunk side of the resting frame");
            assertEquals(BRANCH_LEFT, batch.drawnX(0), 0.001f);
            assertEquals(hungY, batch.drawnY(0), 0.001f);
            assertEquals(FallingBranch.STUB_WIDTH, batch.drawnWidth(0), 0.001f);
            assertEquals(b.bodyBounds().y, batch.drawnY(1), 0.001f);
            assertTrue(batch.drawnY(1) > hungY, "the piece is lower on screen than the stub");
        }
    }

    @Test void aHeroWhoRunsAwayInTimeSurvivesAndOneWhoStandsStillDies() {
        Level run = level();
        place(run, 150); // under the foliage: body 150-161 overlaps the column from 160
        for (int i = 0; i < 85; i++) { run(run, true, false); assertFalse(dead(run), "frame " + i); }
        assertTrue(branch(run).isSpent());
        assertTrue(bodyLeft(run) > BRANCH_RIGHT);

        Level back = level();
        place(back, 150);
        for (int i = 0; i < 85; i++) { run(back, false, false); assertFalse(dead(back), "frame " + i); }
        assertTrue(branch(back).isSpent());

        Level still = level();
        place(still, 150);
        settle(still, 240);
        assertTrue(dead(still), "standing under the branch is lethal");
    }

    @Test void impactKillsOnOverlapOnly() {
        for (float left : new float[]{BESIDE_BRANCH, BRANCH_LEFT - HeroBody.W}) { // body right 159 and 160 (touching the column)
            Level l = level();
            place(l, left);
            settle(l, 240);
            assertTrue(branch(l).isSpent(), "left=" + left);
            assertFalse(dead(l), "no overlap at left=" + left);
        }
        for (float left : new float[]{150, 175, 191}) {
            Level l = level();
            place(l, left);
            settle(l, 240);
            assertTrue(dead(l), "overlap at left=" + left);
        }
    }

    @Test void aSpentBranchIsHarmlessSingleShotSceneryAndRetryRearmsIt() {
        Level l = level();
        place(l, BESIDE_BRANCH);
        settle(l, 200);
        FallingBranch b = branch(l);
        assertTrue(b.isSpent());
        assertNull(b.lethalBounds());
        place(l, 170); // stands exactly where it landed, and re-enters its zone
        settle(l, 240);
        assertFalse(dead(l), "a landed branch does not hurt");
        assertTrue(b.isSpent(), "single shot until the room is rebuilt");
        assertEquals(3, b.frame());
        l.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertEquals(FallingTrap.State.ARMED, branch(l).state());
        assertEquals(224f, branch(l).bodyBounds().y, 0.001f);
        assertNotSame(b, branch(l));
        assertEquals(FallingTrap.State.ARMED, load("falling-traps-test").objects.stream().filter(FallingBranch.class::isInstance)
            .map(FallingBranch.class::cast).findFirst().orElseThrow().state(), "Restart Level builds a new level");
    }

    @Test void aRunningHeroPassesFromTheZoneEdgeWhetherHeWalksOrJumpsAtAnyFrame() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (int jumpAt = -1; jumpAt < 40; jumpAt++) {
                Level l = level();
                place(l, ZONE_BRANCH_LEFT - HeroBody.W + 1); // the first pixel inside the zone
                for (int i = 0; i < 120; i++) {
                    run(l, true, i == jumpAt && l.player.isOnGround());
                    assertFalse(dead(l), "longer=" + longer + " jumpAt=" + jumpAt + " frame " + i);
                }
                assertTrue(branch(l).isSpent());
            }
        }
    }

    /**
     * A natural walk from the zone edge is never hit. Before D170 (accepted by the author on 2026-11-30) it was clear of the column
     * 0.32 s before the branch started to fall; with the default 0.4 s warning it leaves it 0.08 s after the fall has started and
     * is saved by the flight time. With the assist it is clear 0.32 s ahead, as before.
     */
    @Test void aNaturalWalkIsNeverHitAndClearsTheColumnJustAsTheBranchFallsByDefault() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level l = level();
            place(l, ZONE_BRANCH_LEFT - HeroBody.W + 1);
            int clearAt = 0;
            while (bodyLeft(l) < BRANCH_RIGHT) { run(l, true, false); clearAt++; }
            float margin = ExpectedWarnings.standard(longer) - clearAt * STEP;
            assertEquals(longer ? ASSIST_BRANCH_MARGIN : BRANCH_MARGIN, margin, STEP, "from clear of the column to the fall, assist " + longer);
            for (int i = 0; i < 180; i++) { run(l, true, false); assertFalse(dead(l), "hit, assist " + longer); }
        }
        setLonger(false);
    }
    private static final float BRANCH_MARGIN = -0.083f, ASSIST_BRANCH_MARGIN = 0.317f;

    /** #347: every stone landing kicks up dust, chips and fading debris, all on or above the floor line (Y grows downward), and a small shake. */
    @Test void aLandingStoneThrowsDustChipsAndDebrisOnTheFloorLine() {
        Level l = level();
        FallingStone s = stone(l);
        place(l, ZONE_STONE_LEFT - HeroBody.W + 1 + 40);
        assertEquals(0, l.fx.environment.dust().count() + l.fx.environment.grit().count());
        framesUntil(l, s, FallingTrap.State.SPENT, 600);
        var dust = l.fx.environment.dust();
        var grit = l.fx.environment.grit();
        assertTrue(dust.count() >= com.jlogicsoftware.kimeria.effects.EnvironmentFx.STONE_DUST, "dust: " + dust.count());
        assertTrue(grit.count() >= com.jlogicsoftware.kimeria.effects.EnvironmentFx.STONE_CHIPS
            + com.jlogicsoftware.kimeria.effects.EnvironmentFx.STONE_DEBRIS, "chips and debris: " + grit.count());
        float floor = s.bodyBounds().y + s.bodyBounds().height;
        assertEquals(320f, floor, 1e-3f);
        for (int i = 0; i < dust.count(); i++) {
            // The particle square's bottom edge (y + size/2) is the floor line at the start: nothing is drawn under the floor.
            assertTrue(dust.y(i) + dust.drawSize(i) / 2f <= floor + 1e-3f, "dust " + i + " sits on the floor line");
            assertTrue(dust.x(i) >= s.bodyBounds().x - 1 && dust.x(i) <= s.bodyBounds().x + s.bodyBounds().width + 1);
        }
        float lowest = 0;
        for (int i = 0; i < grit.count(); i++) {
            lowest = Math.max(lowest, grit.y(i) + grit.drawSize(i) / 2f);
            assertTrue(grit.y(i) + grit.drawSize(i) / 2f <= floor + 1e-3f, "grit " + i + " is not below the floor");
        }
        assertEquals(floor, lowest, 1e-3f, "the debris rests exactly on the floor line");
        assertTrue(l.fx.environment.shake().running(), "a small shake starts on impact");
        assertEquals(com.jlogicsoftware.kimeria.effects.ScreenShake.STONE_AMPLITUDE_PX, l.fx.environment.shake().currentAmplitude(), 0.1f);
        // The debris fades: it lies there 2 to 3 s (still there at 1.5 s), the dust is gone long before.
        for (int i = 0; i < 90; i++) frame(l);
        assertEquals(0, dust.count());
        assertTrue(grit.count() > 0, "the debris still lies there after 1.5 s");
        for (int i = 0; i < 120; i++) frame(l);
        assertEquals(0, grit.count(), "the debris has faded");
    }

    @Test void theImpactPlaysStoneImpactOnceAndOnlyAtLanding() {
        Level l = level();
        FallingStone s = stone(l);
        place(l, ZONE_STONE_LEFT - HeroBody.W + 1 + 40);
        sounds.clear();
        framesUntil(l, s, FallingTrap.State.FALLING, 600);
        assertFalse(sounds.contains("stone_impact"), "silent before the landing");
        framesUntil(l, s, FallingTrap.State.SPENT, 600);
        for (int i = 0; i < 30; i++) frame(l);
        assertEquals(1, sounds.stream().filter("stone_impact"::equals).count(), sounds.toString());
        assertTrue(java.util.Arrays.asList(Assets.SOUND_EFFECTS).contains("stone_impact"), "the sound is preloaded");
    }

    @Test void withScreenShakeOffTheLandingDoesNotMoveTheCameraButDustAndDebrisStillShow() {
        shakeDisabled = true;
        Level l = level();
        place(l, ZONE_STONE_LEFT - HeroBody.W + 1 + 40);
        framesUntil(l, stone(l), FallingTrap.State.SPENT, 600);
        assertFalse(l.fx.environment.shake().enabled());
        Rectangle view = new Rectangle(0, 0, 320, 180);
        assertEquals(0f, l.cameraShakeOffset(view).len(), 0f);
        assertTrue(l.fx.environment.dust().count() > 0 && l.fx.environment.grit().count() > 0);
    }

    /** #443 (D155): a branch's landing throws dust, bark chips, leaves and debris, all on or above the floor line, and no shake. */
    @Test void aLandingBranchThrowsDustChipsLeavesAndDebrisOnTheFloorLineWithoutAShake() {
        Level l = level();
        FallingBranch b = branch(l);
        place(l, BESIDE_BRANCH); // in the zone, left of the column: a miss
        assertEquals(0, l.fx.environment.dust().count() + l.fx.environment.grit().count());
        framesUntil(l, b, FallingTrap.State.SPENT, 600);
        assertFalse(dead(l));
        var dust = l.fx.environment.dust();
        var grit = l.fx.environment.grit();
        float floor = b.bodyBounds().y + b.bodyBounds().height;
        assertEquals(320f, floor, 1e-3f);
        assertEquals(EnvironmentFx.BRANCH_DUST, dust.count());
        assertEquals(EnvironmentFx.BRANCH_CHIPS + EnvironmentFx.BRANCH_LEAVES + EnvironmentFx.BRANCH_DEBRIS, grit.count());
        int leaves = 0;
        float lowest = 0;
        for (int i = 0; i < grit.count(); i++) {
            if (grit.kind(i) == KimeriaParticleSystem.KIND_LEAF) leaves++;
            else lowest = Math.max(lowest, grit.y(i) + grit.drawSize(i) / 2f);
        }
        assertEquals(EnvironmentFx.BRANCH_LEAVES, leaves);
        assertEquals(floor, lowest, 1e-3f, "the debris rests exactly on the floor line");
        for (int i = 0; i < dust.count(); i++) {
            assertTrue(dust.y(i) + dust.drawSize(i) / 2f <= floor + 1e-3f, "dust " + i + " starts on the floor line");
            assertTrue(dust.x(i) >= BRANCH_LEFT && dust.x(i) <= BRANCH_RIGHT, "dust " + i + " along the branch's width");
        }
        assertFalse(l.fx.environment.shake().running(), "a branch is light: no shake");
        // Through their whole life nothing reaches under the floor, growing dust and a tilted leaf included (larger Y is lower).
        boolean debrisAtOneSecond = false;
        for (int f = 1; f <= 170; f++) {
            frame(l);
            for (int i = 0; i < dust.count(); i++)
                assertTrue(dust.y(i) + dust.drawSize(i) / 2f <= floor + 1e-3f, "dust " + i + " is below the floor at frame " + f);
            for (int i = 0; i < grit.count(); i++) {
                double tilt = Math.toRadians(grit.tilt(i));
                double halfHeight = (Math.abs(Math.sin(tilt)) * grit.drawWidth(i) + Math.abs(Math.cos(tilt)) * grit.drawHeight(i)) / 2;
                assertTrue(grit.y(i) + halfHeight <= floor + 1e-3f, "grit " + i + " is below the floor at frame " + f);
            }
            if (f == 60) debrisAtOneSecond = grit.count() == EnvironmentFx.BRANCH_DEBRIS;
        }
        assertTrue(debrisAtOneSecond, "after 1 s only the debris is left, still lying there");
        assertEquals(0, dust.count() + grit.count(), "all faded after the longest life, 2.5 s");
    }

    @Test void theBranchPlaysBranchImpactOnceAndOnlyAtLandingHitOrMiss() {
        for (float left : new float[]{BESIDE_BRANCH, 175}) { // beside the column (a miss), under it (a hit)
            Level l = level();
            FallingBranch b = branch(l);
            sounds.clear();
            place(l, left);
            framesUntil(l, b, FallingTrap.State.FALLING, 600);
            assertFalse(sounds.contains("branch_impact"), "silent before the landing, left=" + left);
            framesUntil(l, b, FallingTrap.State.SPENT, 600);
            assertTrue(b.isSpent(), "left=" + left);
            for (int i = 0; i < 30; i++) frame(l);
            assertEquals(left == 175, sounds.contains("hit"), "the death beat only on the hit: " + sounds);
            assertEquals(1, sounds.stream().filter("branch_impact"::equals).count(), "left=" + left + " " + sounds);
            assertFalse(sounds.contains("stone_impact"), "its own sound, left=" + left);
        }
        assertTrue(java.util.Arrays.asList(Assets.SOUND_EFFECTS).contains("branch_impact"), "the sound is preloaded");
    }

    @Test void stoneShadowGrowsThroughTheWarningThenTheStoneFallsAndKillsOnlyOnOverlap() {
        Level l = level();
        FallingStone s = stone(l);
        assertFalse(s.shadowVisible());
        assertFalse(s.stoneVisible());
        place(l, ZONE_STONE_LEFT - HeroBody.W + 1 + 40); // inside the zone, short of the column
        int lastFrame = 0;
        Set<Integer> frames = new HashSet<>();
        while (s.state() == FallingTrap.State.WARNING) {
            assertTrue(s.shadowVisible());
            assertFalse(s.stoneVisible(), "only the shadow warns");
            assertTrue(s.shadowFrame() >= lastFrame, "never shrinks");
            lastFrame = s.shadowFrame();
            frames.add(s.shadowFrame());
            frame(l);
        }
        assertEquals(Set.of(0, 1, 2), frames);
        assertEquals(2, lastFrame, "full at the end of the warning");
        assertTrue(s.stoneVisible());
        assertEquals(2, s.shadowFrame(), "and while it falls");
        assertNotNull(s.lethalBounds());
        int flight = framesUntil(l, s, FallingTrap.State.SPENT, 300);
        assertEquals(FallingTrap.flightSeconds(320 - 16) / STEP, flight, 3);
        assertEquals(1, s.stoneFrame(), "cracked on impact");
        assertNull(s.lethalBounds());
        assertFalse(dead(l));
    }

    /**
     * The shadow lies on the floor (D323): its top edge is the floor line (world Y grows downward), so it covers the pale lip of the ground
     * and never the dark forest over it, centred on the column that will be hit; drawn translucent, and the batch keeps its own colour.
     */
    @Test void theStonesShadowLiesOnTheFloorUnderTheColumnItWillHit() {
        Level l = level();
        FallingStone s = stone(l);
        place(l, ZONE_STONE_LEFT - HeroBody.W + 1 + 40);
        var batch = new com.jlogicsoftware.kimeria.testsupport.NoopBatch();
        assertEquals(FallingTrap.State.WARNING, s.state());
        while (s.state() == FallingTrap.State.WARNING) {
            batch.record(16);
            batch.setColor(1, 1, 1, 1);
            s.render(batch);
            int shadow = -1;
            for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnHeight(i) == GroundShadow.HEIGHT && batch.drawnY(i) >= s.landingBottom() - GroundShadow.HEIGHT) shadow = i;
            assertTrue(shadow >= 0, "drawn through the whole warning");
            assertEquals(s.landingBottom(), batch.drawnY(shadow), .01f, "its top edge on the floor line, the rest on the ground below");
            assertEquals(s.centerX(), batch.drawnX(shadow) + batch.drawnWidth(shadow) / 2, .01f);
            assertEquals(GroundShadow.WIDTH, batch.drawnWidth(shadow), .01f, "never scaled: its frames grow");
            assertEquals(GroundShadow.ALPHA, batch.drawnAlpha(shadow), .01f);
            assertEquals(1, batch.getColor().a, .01f, "and what is drawn next is not translucent");
            frame(l);
        }
    }

    @Test void aHeroWhoStandsUnderTheShadowDiesAndOneBesideItDoesNot() {
        for (float left : new float[]{STONE_LEFT - HeroBody.W + 1, 405, STONE_RIGHT - 1}) {
            Level l = level();
            place(l, left);
            settle(l, 300);
            assertTrue(dead(l), "under the stone at left=" + left);
        }
        for (float left : new float[]{STONE_LEFT - HeroBody.W}) {
            Level l = level();
            place(l, left);
            settle(l, 300);
            assertTrue(stone(l).isSpent());
            assertFalse(dead(l), "beside the stone at left=" + left);
        }
    }

    @Test void aRunningHeroPassesTheStoneColumnWithTheTelegraphInView() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (int jumpAt = -1; jumpAt < 40; jumpAt += 3) {
                Level l = level();
                place(l, ZONE_STONE_LEFT - HeroBody.W + 1);
                boolean shadowSeen = false;
                for (int i = 0; i < 150; i++) { // at 129 px/s: past the column, still on the floor
                    run(l, true, i == jumpAt && l.player.isOnGround());
                    shadowSeen |= stone(l).shadowVisible();
                    assertFalse(dead(l), "longer=" + longer + " jumpAt=" + jumpAt + " frame " + i);
                }
                assertTrue(shadowSeen);
                assertTrue(stone(l).isSpent());
                assertTrue(bodyLeft(l) > STONE_RIGHT);
            }
        }
    }

    @Test void theStoneIsSingleShotUntilRetryAndSpentStoneIsHarmlessScenery() {
        Level l = level();
        place(l, ZONE_STONE_LEFT);
        settle(l, 300);
        FallingStone s = stone(l);
        assertTrue(s.isSpent());
        place(l, 402); // right on it
        settle(l, 300);
        assertFalse(dead(l));
        assertTrue(s.isSpent());
        assertEquals(1, s.stoneFrame());
        l.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertEquals(FallingTrap.State.ARMED, stone(l).state());
        assertFalse(stone(l).stoneVisible());
        assertTrue(l.objects.stream().noneMatch(Carryable.class::isInstance));
    }

    @Test void stoneSkinsResolveByNameAndUnknownOnesFail() {
        assertSame(com.jlogicsoftware.kimeria.SpriteSheets.TRAP_STONE, FallingStone.skin("forest").stone());
        assertSame(com.jlogicsoftware.kimeria.SpriteSheets.TRAP_SHADOW, FallingStone.skin("Forest").shadow());
        assertEquals("forest", FallingStone.DEFAULT_SKIN);
        assertThrows(IllegalArgumentException.class, () -> FallingStone.skin("castle"));
    }

    @Test void authoringMistakesFailTheLevelLoadWithTheObjectNamed() {
        var ceiling = assertThrows(IllegalArgumentException.class, () -> load("falling-bad-ceiling-test"));
        assertTrue(ceiling.getMessage().contains("outside its room"), "a stone above the room top is in the D38 slab: " + ceiling.getMessage());
        var shortDrop = assertThrows(IllegalArgumentException.class, () -> load("falling-bad-short-test"));
        assertTrue(shortDrop.getMessage().contains("too short"), shortDrop.getMessage());
        var skin = assertThrows(IllegalArgumentException.class, () -> load("falling-bad-skin-test"));
        assertTrue(skin.getMessage().contains("castle"), skin.getMessage());
        var zone = assertThrows(IllegalArgumentException.class, () -> load("falling-bad-zone-test"));
        assertTrue(zone.getMessage().contains("zoneY"), zone.getMessage());
    }

    @Test void theMinimumFlightTimeAndGravityArePinned() {
        assertEquals(900f, FallingTrap.GRAVITY, 0f);
        assertEquals(0.3f, FallingTrap.MIN_FLIGHT_SECONDS, 0f);
        assertEquals(0.3f, FallingTrap.flightSeconds(40.5f), 0.001f);
    }

    @Test void theInvisibleCeilingStillClosesTheRoomAboveTheStoneStart() {
        Level l = level();
        Rectangle room = l.ground.bounds();
        assertTrue(l.ground.collisionBlocks.stream().anyMatch(b -> b.getY() + b.getHeight() == room.y),
            "the D38 slab sits above the room");
        assertTrue(stone(l).bodyBounds().y >= room.y, "the stone starts inside the room, flush with its top");
    }

    @Test void theFallingTrapsAreTheTutorialsTheForestTwoApproachsAndForestOnesFiveReworkedRoomsTraps() {
        // #500 (D105): forest-1 has two branches, one in forest-1-mob and one in forest-1-bramble, and three stones, one each in
        // forest-1-deadfall, forest-1-spider and forest-1-climb (before the rework, none); since #960 a fourth in the side room forest-1-guard-cave.
        String one = LevelMaps.text("forest-1");
        assertEquals(2, one.split("type=\"FallingBranch\"", -1).length - 1, "forest-1: two branches (#500)");
        assertEquals(9, one.split("type=\"FallingStone\"", -1).length - 1, "forest-1: three stones (#500), the guard cave's two (#960, #1104), the hive cave's two and the tree cave's two (#1008)");
        // #261 (D59): forest-2 has no branch; its stones are in forest-canopy, forest-roost (#330) and forest-gate (#947);
        // forest-3 (D243) has one in forest-fork (#856), one in forest-copse, one each in forest-glade, forest-burr, forest-teeth and forest-wolfrun (#954); the rest are in its six cave side rooms (#1104).
        String two = LevelMaps.text("forest-2");
        assertFalse(two.contains("FallingBranch"), "forest-2 has no branch");
        assertEquals(26, two.split("type=\"FallingStone\"", -1).length - 1, "forest-2: eight stones on the route (three, two in scree, one in weir and two in verge, #952) and eighteen in its three side rooms (seven in the burrow cave, six in the verge den, five in the weir den, #960, #1008, #1104, #981)");
        String three = LevelMaps.text("forest-3");
        assertFalse(three.contains("FallingBranch"), "forest-3 has no branch");
        assertEquals(82, three.split("type=\"FallingStone\"", -1).length - 1, "forest-3: six stones on the route (four from #954) and seventy-six in its six side rooms: thirty in the copse den, twenty in the fork den (ten since #1000, D305), eight each in the tumble and thicket caves, four in the ruts cave (#1104), six in the teeth den (#995)");
        String text = LevelMaps.text("forest-0");
        assertEquals(1, text.split("type=\"FallingBranch\"", -1).length - 1, "D48: one branch");
        assertEquals(1, text.split("type=\"FallingStone\"", -1).length - 1, "D48: one stone");
    }

    /** #792: a falling stone leaves from where its trap is drawn. Every stone of every shipped forest map: its lip's top is its start y. */
    @Test void everyShippedStoneStartsAtItsLipTop() {
        int stones = 0;
        for (String map : new String[]{"forest-0", "forest-1", "forest-2", "forest-3"}) {
            Level l = load(map);
            while (true) {
                stones += checkStonesStartAtTheirLips(map, l);
                if (!l.hasNextRoom()) break;
                l.enterNextRoom(new Player(assets, game, 0, 0));
            }
            for (RoomLayout.Decoy decoy : load(map).roomLayout.decoys) stones += checkStonesStartAtTheirLips(map, sideRoom(map, decoy));
        }
        assertEquals(118, stones, "forest-0 one, forest-1 three on the route and six in its three side rooms (#960, #1008, #1104), forest-2 eight (#952) and eighteen in its three side rooms (#960, #1008, #1104, #981), forest-3 six on the route (#954) and seventy-six in its six side rooms (#1104, #1000, the teeth den #995)");
    }

    private static int checkStonesStartAtTheirLips(String map, Level l) {
        int stones = 0;
        for (var o : l.objects) {
            if (!(o instanceof FallingStone s)) continue;
            stones++;
            float camera = FallingTrapLayout.seenTop(l.ground.bounds(), l.roomLayout.rooms.stream().anyMatch(r -> r.cave() && r.id().equals(l.currentRoomName())), 360), object = s.bodyBounds().y;
            String where = map + " " + l.currentRoomName() + " stone at y " + object;
            assertEquals(Math.max(object, camera), s.lipBounds().y, 0f, where + ": the lip's top is the start y, lowered into view");
            if (object >= camera) assertEquals(object, s.lipBounds().y, 0f, where + ": the stone starts exactly at its lip's top");
            else assertTrue(s.lipBounds().y - object < 8 + 1e-3f, where + ": only the off-screen band (rooms are 8 px taller than the view) is hidden");
            // D323: the shadow lies on the floor the stone lands on, never past its edge or up a wall.
            // Its centre past the edge, it is drawn whole and full-grown from the start; its lip still catches 6 px or more of it.
            int floored = 0;
            for (float x = s.shadowFrom() + .5f; x < s.shadowTo(); x++) if (!Float.isNaN(l.ground.surfaceUnder(x, s.landingBottom() - .5f, s.landingBottom() + .5f))) floored++;
            assertTrue(floored >= 6, where + ": some of its shadow has a floor: " + floored + " px");
            if (s.offFloor()) {
                assertEquals(GroundShadow.WIDTH, s.shadowTo() - s.shadowFrom(), .01f, where + ": whole");
                assertEquals(GroundShadow.FRAMES - 1, s.shadowFrame(), where + ": full-grown at once");
                continue;
            }
            assertTrue(s.shadowFrom() < s.centerX() && s.centerX() < s.shadowTo(), where);
            for (float x = s.shadowFrom() + .5f; x < s.shadowTo(); x++) {
                assertEquals(s.landingBottom(), l.ground.surfaceUnder(x, s.landingBottom() - .5f, s.landingBottom() + .5f), .01f, where + ": floor under its shadow at x " + x);
                assertFalse(l.ground.blocksObject(new Rectangle(x, s.landingBottom() - 4, .25f, 3), false), where + ": no wall over its shadow at x " + x);
            }
        }
        return stones;
    }

    /** Through the decoy of its long room, into the side room (D205). */
    private Level sideRoom(String map, RoomLayout.Decoy decoy) {
        Level l = load(map);
        for (int i = 0; i < decoy.longRoom(); i++) l.enterNextRoom(new Player(assets, game, 0, 0));
        if (decoy.den()) { // a wolf den (#995) is entered by falling through its pit, as the game takes the hero
            RoomTraces.enterSide(l, decoy, () -> new Player(assets, game, 0, 0));
            assertTrue(l.inSideRoom(), map);
            return l;
        }
        l.player.position.set(decoy.rect().x + decoy.rect().width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
            decoy.rect().y + decoy.rect().height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        l.beginLeaving();
        l.enterNextRoom(new Player(assets, game, 0, 0));
        assertTrue(l.inSideRoom(), map);
        return l;
    }

    // ---- Jump rule for the branch (D45): lethal at impact for anyone overlapping the landed box; in the fall only
    // a hero standing on the ground is hurt, so a hero airborne above the landed branch at impact survives. ----

    /** Frames from the first update in FALLING to the first in SPENT, i.e. the impact update's index after arming. */
    private int impactFrame() {
        Level l = level();
        place(l, 170);
        int n = 0;
        while (!branch(l).isSpent() && n < 400) { frame(l); n++; }
        return n;
    }

    /** Hero stands in the column; presses Jump {@code before} frames before the impact update. */
    private boolean survivesJumpPressedBefore(int before) {
        Level l = level();
        place(l, 170);
        int impact = impactFrame() - 2; // place() already ran two updates
        for (int i = 0; i < impact + 10; i++) {
            held.clear();
            if (i == impact - before) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
            frame(l);
            if (dead(l)) return false;
        }
        return branch(l).isSpent();
    }

    private int[] jumpWindow() {
        int lo = -1, hi = -1;
        for (int before = 0; before <= 80; before++) {
            if (survivesJumpPressedBefore(before)) { if (lo < 0) lo = before; hi = before; }
        }
        for (int before = lo; before <= hi; before++) assertTrue(survivesJumpPressedBefore(before), "contiguous: " + before);
        return new int[]{lo, hi};
    }

    @Test void aJumpTimedToBeAirborneAboveTheLandedBranchAtImpactSurvivesWithARealWindow() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            int[] w = jumpWindow();
            assertEquals(EXPECTED_JUMP_WINDOW_LO, w[0], "longer=" + longer);
            assertEquals(longer ? EXPECTED_JUMP_WINDOW_HI_ASSISTED : EXPECTED_JUMP_WINDOW_HI, w[1], "longer=" + longer);
            assertFalse(survivesJumpPressedBefore(w[0] - 1), "too late: still below the landed branch's top at impact");
            assertFalse(survivesJumpPressedBefore(w[1] + 1), "too early: back on the ground under the falling branch");
        }
    }

    @Test void standingStillDiesEvenIfTheHeroJumpsAfterImpact() {
        assertFalse(survivesJumpPressedBefore(-1));
        assertFalse(survivesJumpPressedBefore(1000));
    }

    private static final int EXPECTED_JUMP_WINDOW_LO = 5, EXPECTED_JUMP_WINDOW_HI = 46,
        EXPECTED_JUMP_WINDOW_HI_ASSISTED = 49; // D166 (3 to 48 before); D170: the shorter default warning closes the window 3 frames sooner

    // ---- Load-time validation of every room (D45) ----

    private String loadError(String map) { return assertThrows(IllegalArgumentException.class, () -> load(map)).getMessage(); }

    @Test void aBadTrapInALaterRoomFailsTheLevelLoadNotTheWalkIntoThatRoom() {
        String message = loadError("falling-bad-late-test");
        assertTrue(message.contains("no solid floor"), message);
        assertTrue(message.contains("[11]"), message);
    }

    @Test void authoringGapsThatWouldLoadButBreakAreRejectedAtLoad() {
        assertTrue(loadError("falling-bad-zonelow-test").contains("never trigger"), "zone too high for a walking hero");
        assertTrue(loadError("falling-bad-zoneapart-test").contains("lethal column"), "zone not under the trap");
        assertTrue(loadError("falling-bad-entrance-test").contains("entrance"), "armed at the room start with the hero in the column");
        assertTrue(loadError("falling-bad-midair-test").contains("mid-air"), "stone below the room top");
        assertTrue(loadError("falling-bad-lip-test").contains("lipTop was removed (#792)"), "#792: a map still carrying lipTop is refused");
        assertTrue(loadError("falling-bad-lipfloat-test").contains("mid-air"), "#792: a stone starting in open air, under nothing, floats");
        assertTrue(loadError("falling-bad-tallroom-test").contains("above its lip"), "#792: a stone at the top of a room taller than the view would fall from out of view, away from its lip");
        assertTrue(loadError("falling-bad-liptypo-test").contains("unknown property 'liptop'"), "#360: a misspelled key is refused, not ignored");
        assertTrue(loadError("falling-bad-wall-test").contains("Actionable"), "lever-raised wall in the fall");
    }

    @Test void badNumbersAreRejectedNotSilentlyZero() {
        assertTrue(loadError("falling-bad-nan-test").contains("zoneX"));
        assertTrue(loadError("falling-bad-inf-test").contains("finite"));
        assertTrue(loadError("falling-bad-text-test").contains("not a number"));
        assertTrue(loadError("falling-bad-negative-test").contains("positive"));
    }

    @Test void theHeroBodyConstantsMatchThePlayerHitbox() {
        Level l = level();
        place(l, 100);
        Rectangle b = l.player.hitboxBounds();
        assertEquals(l.player.position.x + FallingTrap.HERO_BODY_OFFSET_X, b.x, 0.001f);
        assertEquals(l.player.position.y + FallingTrap.HERO_BODY_OFFSET_Y, b.y, 0.001f);
        assertEquals(FallingTrap.HERO_BODY_WIDTH, b.width, 0.001f);
        assertEquals(FallingTrap.HERO_BODY_HEIGHT, b.height, 0.001f);
    }

    @Test void theSkinListIsTheForestAndTheBoughAndThePythonCheckerReadsItFromThisClass() {
        assertEquals(Set.of("forest", "bough", "roof-bough"), FallingStone.skinNames());
    }

    private static final float BOUGH_X = 100, BOUGH_Y = 150, BOUGH_FLOOR = 304;

    private FallingStone bough(boolean ahead, boolean right, Rectangle hero, Runnable kill) {
        return new FallingStone(assets, FallingStone.skin("bough"), ahead, new Rectangle(BOUGH_X, BOUGH_Y, 32, 16), new Rectangle(0, 280, 140, 24), BOUGH_FLOOR, BOUGH_Y,
            game.trapWarnings(), () -> hero, () -> false, kill).fromTrunk(right);
    }

    /** D348: the rotten bough is whole in view at rest and sheds bark, then cracks, sags without its moss, falls and leaves its stub; it kills a hero in the air too. */
    @Test void theRottenBoughCracksSagsAndFallsOffItsTree() {
        Rectangle hero = new Rectangle(500, 230, 14, 28);
        int[] cracks = {0}, kills = {0};
        FallingStone bough = bough(false, true, hero, () -> kills[0]++).onCrack(() -> cracks[0]++);
        assertEquals(1, bough.trunkSide());
        for (int i = 0; i < 20; i++) bough.update(1 / 60f);
        assertEquals(FallingStone.LIP_LOOSE, bough.lipFrame());
        assertEquals(new Rectangle(BOUGH_X, BOUGH_Y, 32, 16), bough.lipBounds(), "at rest it is drawn on its own box");
        assertTrue(bough.grit().count() > 0, "crumbs of bark fall from the split");
        assertNull(bough.shardBounds());
        hero.set(110, 285, 14, 28);
        bough.update(1 / 60f);
        assertEquals(1, cracks[0]);
        assertTrue(bough.grit().count() >= FallingStone.MOSS_SPECKS, "it sheds its moss");
        assertEquals(FallingStone.BOUGH_CRACK, bough.lipFrame());
        hero.set(110, 230, 14, 28); // in the air under it
        for (int i = 0; i < 15; i++) bough.update(1 / 60f);
        assertEquals(FallingStone.BOUGH_SAG, bough.lipFrame());
        for (int i = 0; i < 90; i++) bough.update(1 / 60f);
        assertTrue(bough.isSpent());
        assertEquals(1, cracks[0], "one crack");
        assertTrue(kills[0] > 0, "it does not spare a hero in the air");
        assertEquals(FallingStone.LIP_BROKEN, bough.lipFrame());
        assertEquals(BOUGH_FLOOR - 16, bough.stoneDrawTop(), "its pieces lie on the floor");
    }

    @Test void aLeadingBoughShowsItsChipsAndHangsWhereItIs() {
        FallingStone bough = bough(true, false, new Rectangle(500, 230, 14, 28), () -> { });
        assertEquals(new Rectangle(BOUGH_X, BOUGH_FLOOR - 8, 32, 8), bough.shardBounds());
        assertEquals(new Rectangle(BOUGH_X, BOUGH_Y, 32, 16), bough.lipBounds());
        assertEquals(BOUGH_Y, bough.stoneDrawTop());
    }

    @Test void theStoneHurtsAJumpingHeroToo() {
        for (int before = 0; before <= 60; before += 3) {
            Level probe = level();
            place(probe, 405);
            int n = 0;
            while (!stone(probe).isSpent() && n < 400) { frame(probe); n++; }
            Level l = level();
            place(l, 405);
            int impact = n - 2;
            for (int i = 0; i < impact + 10; i++) {
                held.clear();
                if (i == impact - before) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                frame(l);
            }
            assertTrue(dead(l), "a stone does not spare a jumper, jump " + before + " frames before impact");
        }
    }

    // ---- #360: the loose overhang (the at-rest cue) -------------------------------------------------------------------

    private static final float STONE_CENTRE = (STONE_LEFT + STONE_RIGHT) / 2f, FAR_LEFT = 40;

    /** Every speck the stone's trickle spawns over {@code frames} frames, as (x, y) of its first sampled position. */
    private java.util.List<float[]> specks(Level l, int frames) {
        java.util.List<float[]> seen = new java.util.ArrayList<>();
        var grit = stone(l).grit();
        for (int i = 0; i < frames; i++) {
            frame(l);
            // A speck spawned during this frame's update has aged one step at most (specks are TRICKLE_SPACING = 6 steps apart).
            for (int k = 0; k < grit.count(); k++)
                if (grit.maxLife(k) - grit.life(k) < STEP * 1.5f) seen.add(new float[]{grit.x(k), grit.y(k), grit.red(k)});
        }
        return seen;
    }

    @Test void atRestTheLipIsLooseAndGritTricklesFromItsTwoCracksEveryPeriod() {
        Level l = level();
        place(l, FAR_LEFT);
        FallingStone s = stone(l);
        assertEquals(FallingStone.LIP_LOOSE, s.lipFrame());
        int periods = 4;
        var seen = specks(l, Math.round(periods * FallingStone.TRICKLE_PERIOD / STEP));
        assertEquals(FallingTrap.State.ARMED, s.state(), "the hero stayed far");
        assertEquals(periods * FallingStone.TRICKLE_SPECKS, seen.size(), "four specks per 1.5 s");
        int left = 0, right = 0, dark = 0;
        for (float[] p : seen) {
            float dx = p[0] - STONE_CENTRE;
            assertTrue(Math.abs(Math.abs(dx) - FallingStone.CRACK_OFFSET_PX) <= FallingStone.CRACK_JITTER_PX + 0.01f, "from a crack: " + dx);
            if (dx < 0) left++; else right++;
            if (p[2] < 0.5f) dark++;
            // World Y grows downward: a speck starts just below the lip's top and only falls.
            float start = s.lipBounds().y + FallingStone.GRIT_START_PX;
            assertTrue(p[1] >= start && p[1] < start + 2, "starts in the lip: " + p[1]);
        }
        assertEquals(left, right, "the cracks alternate");
        assertEquals(seen.size() / 2, dark, "dark and light specks alternate");
        assertTrue(s.grit().count() <= FallingStone.GRIT_CAPACITY);
    }

    @Test void theTrickleNeverOverflowsItsPoolAndEverySpeckFallsAboutFortyEightPixels() {
        Level l = level();
        place(l, FAR_LEFT);
        var grit = stone(l).grit();
        float start = stone(l).lipBounds().y + FallingStone.GRIT_START_PX;
        int peak = 0;
        float lowest = 0;
        for (int i = 0; i < Math.round(20 * FallingStone.TRICKLE_PERIOD / STEP); i++) {
            frame(l);
            peak = Math.max(peak, grit.count());
            for (int k = 0; k < grit.count(); k++) lowest = Math.max(lowest, grit.y(k));
        }
        assertEquals(FallingStone.TRICKLE_SPECKS, peak, "a trickle lives 0.8 s of a 1.5 s period: one trickle at a time");
        assertTrue(peak < FallingStone.GRIT_CAPACITY, "headroom: the oldest speck is never dropped");
        assertTrue(lowest <= start + FallingStone.TRICKLE_FALL_PX + FallingStone.FALL_JITTER_PX, "fall " + lowest);
        assertTrue(lowest >= start + FallingStone.TRICKLE_FALL_PX - FallingStone.FALL_JITTER_PX - 2, "fall " + lowest);
    }

    @Test void theTrickleIsDeterministic() {
        Level a = level(), b = level();
        place(a, FAR_LEFT);
        place(b, FAR_LEFT);
        var sa = specks(a, 300);
        var sb = specks(b, 300);
        assertEquals(sa.size(), sb.size());
        for (int i = 0; i < sa.size(); i++) assertArrayEquals(sa.get(i), sb.get(i), 0f, "speck " + i);
    }

    @Test void theTriggerStopsTheTrickleAndTheLipBreaksWhenTheStoneFalls() {
        Level l = level();
        place(l, FAR_LEFT);
        FallingStone s = stone(l);
        settle(l, Math.round(0.2f / STEP));
        assertTrue(s.grit().count() > 0, "a trickle is falling");
        place(l, ZONE_STONE_LEFT);
        assertEquals(FallingTrap.State.WARNING, s.state());
        assertEquals(FallingStone.LIP_LOOSE, s.lipFrame(), "the warning is unchanged: the shadow grows under the loose lip");
        int maxAfter = s.grit().count();
        for (int i = 0; i < Math.round(FallingStone.TRICKLE_LIFE / STEP) + 1; i++) {
            frame(l);
            assertTrue(s.grit().count() <= maxAfter, "no new speck after the trigger");
            maxAfter = s.grit().count();
        }
        assertEquals(0, s.grit().count(), "the last specks have died");
        framesUntil(l, s, FallingTrap.State.FALLING, 600);
        assertEquals(FallingStone.LIP_BROKEN, s.lipFrame(), "the socket is empty once the stone falls");
        framesUntil(l, s, FallingTrap.State.SPENT, 600);
        assertEquals(FallingStone.LIP_BROKEN, s.lipFrame());
        settle(l, Math.round(3 * FallingStone.TRICKLE_PERIOD / STEP));
        assertEquals(0, s.grit().count(), "a spent stone trickles no more");
    }
}
