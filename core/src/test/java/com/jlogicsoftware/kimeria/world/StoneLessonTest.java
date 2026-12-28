package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Application;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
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
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.ui.HintGeometry;
import com.jlogicsoftware.kimeria.ui.HintLayout;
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
 * The forest-0 stone lesson room (#199): ordinary keyboard controls drive the hero through the real map.
 * A chasm cuts the room in two; the lever that starts the moving platform over it stands on the far side, out of
 * walking reach, and a thrown stone operates it. Times are author (mastered) measurements, not novice playtests.
 * Recipe: docs/ROOMS.md, rule: D39.
 */
class StoneLessonTest {
    private static final String ROOM = "forest-0-stone";
    private static final float STEP = 1f / 60f;

    private final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
    private TouchControls touch;
    private final GamepadInput pad = new GamepadInput();
    private final TrapWarnings warnings = new TrapWarnings();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        @Override public BitmapFont font(int size) { return null; }
    };
    private final com.jlogicsoftware.kimeria.ui.KeyCoach keyCoach = new com.jlogicsoftware.kimeria.ui.KeyCoach();
    private final GameContext game = (GameContext) Proxy.newProxyInstance(
        GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch;
            case "language" -> Language.ENGLISH;
            case "keyCoach" -> keyCoach;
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

    private void frame(Level level) {
        level.update(STEP);
        pressed.clear();
    }

    private static final float ROOM_X = RoomEdge.x("forest-0", "forest-0-stone"), LIP = ROOM_X + 576, FAR = ROOM_X + 752, PLATFORM_END = ROOM_X + 688, ROOM_RIGHT = ROOM_X + 848;
    /** The platform hangs over the chasm with its left end at the near lip (D331); this is its other end while it is parked. */
    private static final float PARKED_RIGHT = LIP + 64;
    /** The exploding stump (D48) on the near floor, room x 496-512; its blast square is x 472-536. */
    private static final float STUMP_X = ROOM_X + 496, THROW_ZONE_END = ROOM_X + 290, STUMP_ZONE_END = ROOM_X + 536;
    private static final float STONE_X = ROOM_X + 296, STONE_Y = 292;
    /** The route throws with the body's right edge here, standing at the end of the parked platform. */
    private static final float THROW_FROM = PARKED_RIGHT;

    /** A level whose hero stands in the stone room (index 4) at its safe entrance. */
    private Level freshRoom() {
        Level level = freshRoomWithStump();
        withoutTheStump(level);
        return level;
    }

    /** The room as shipped, the exploding stump (D48) included. */
    private Level freshRoomWithStump() {
        Level level = new Level(assets, game, new Player(assets, game, 0, 0), "forest-0", Rectangle::new);
        for (int i = 0; i < 4; i++) level.enterNextRoom(new Player(assets, game, 0, 0));
        return level;
    }

    /** The stone/lever lesson tests below walk, teleport and throw all over the near floor; the stump has its own tests. */
    private void withoutTheStump(Level level) { level.objects.removeIf(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::isInstance); }

    private Escalator platform(Level level) { return level.ground.escalators.get(0); }

    private Lever lever(Level level) {
        return level.objects.stream().filter(Lever.class::isInstance).map(Lever.class::cast).findFirst().orElseThrow();
    }

    private Carryable stone(Level level) {
        return level.objects.stream().filter(Carryable.class::isInstance).map(Carryable.class::cast).findFirst().orElseThrow();
    }

    private void settle(Level level, int frames) { for (int i = 0; i < frames; i++) frame(level); }
    private float bodyLeft(Level level) { return level.player.hitboxBounds().x; }
    private float bodyRight(Level level) { Rectangle b = level.player.hitboxBounds(); return b.x + b.width; }
    private boolean alive(Level level) { return !level.ground.touchesDeadline(level.player.hitboxBounds()) && !level.player.isGotHit(); }
    /** Stands the hero with the body's right edge at x. */
    private void place(Level level, float bodyRight) { level.player.position.set(bodyRight - HeroBody.RIGHT, 256); settle(level, 2); }

    private void parkPlatformAt(Level level, float x, boolean running) {
        platform(level).restore(new Escalator.Snapshot(x, 304, 1, true, running ? Escalator.State.RUN : Escalator.State.IDLE, true, 0, false));
    }

    /**
     * Since D170 (accepted by the author on 2026-11-30) walking through the stump is a death without the assist, so a scripted walk
     * jumps a whole stump from this far before it, on either side: it stays unlit.
     */
    private static final float STUMP_JUMP_FROM = 22, STUMP_JUMP_TO = 14;

    private void jumpTheStump(Level level, boolean right) {
        if (!level.player.isOnGround() || level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap t
            && t.isIntact())) return;
        float gap = right ? STUMP_X - bodyRight(level) : bodyLeft(level) - (STUMP_X + 16);
        if (gap <= STUMP_JUMP_FROM && gap > STUMP_JUMP_TO) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
    }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(warnings, longer);
    }

    private int walkRightTo(Level level, java.util.function.BooleanSupplier arrived) {
        int frames = 0;
        while (!arrived.getAsBoolean()) {
            held.clear(); held.add(Input.Keys.D);
            jumpTheStump(level, true);
            frame(level);
            assertTrue(alive(level), "died at " + level.player.position);
            assertTrue(++frames < 60 * 30, "never arrived, hero at " + level.player.position);
        }
        held.clear();
        return frames;
    }

    private int walkLeftTo(Level level, java.util.function.BooleanSupplier arrived) {
        int frames = 0;
        while (!arrived.getAsBoolean()) {
            held.clear(); held.add(Input.Keys.A);
            jumpTheStump(level, false);
            frame(level);
            assertTrue(alive(level), "died at " + level.player.position);
            assertTrue(++frames < 60 * 30, "never arrived, hero at " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** A fresh Up, as the hint teaches (D126). */
    private int upAction(Level level) {
        held.clear(); frame(level); held.add(Input.Keys.W); frame(level); // Up alone interacts (D126)
        held.clear(); frame(level);
        return 3;
    }

    private int throwNow(Level level) {
        held.clear(); held.add(Input.Keys.L); pressed.add(Input.Keys.L); frame(level);
        held.clear(); frame(level);
        return 2;
    }

    private boolean canPickUp(Level level) { return level.player.selectedCarryable() != null; }
    /** Walks to the resting stone from either side and picks it up. */
    private void fetchStone(Level level) {
        int f = 0;
        while (level.player.carriedObject() == null) {
            if (canPickUp(level)) { held.clear(); upAction(level); break; }
            held.clear(); held.add(stone(level).getX() + 6 > level.player.centerX() ? Input.Keys.D : Input.Keys.A); frame(level);
            assertTrue(alive(level) && ++f < 60 * 20, "stone unreachable from " + level.player.position + " stone " + stone(level).getX());
        }
        held.clear();
    }

    private int walkToStone(Level level) { return walkRightTo(level, () -> canPickUp(level)); }

    /** Waits for the platform to show the hit. */
    private int waitForPlatform(Level level, boolean running) {
        int frames = 0;
        while (platform(level).isSwitchedOn() != running) {
            frame(level);
            assertTrue(++frames < 90, "the platform never reached running=" + running);
        }
        return frames;
    }

    /** Walks onto the parked platform and stops with the body's right edge at THROW_FROM, then throws. */
    private int goAndThrow(Level level) {
        int frames = walkRightTo(level, () -> bodyRight(level) >= THROW_FROM);
        return frames + throwNow(level);
    }

    private int walkToExit(Level level) {
        int frames = 0;
        while (!level.atRoomExit()) {
            held.clear(); held.add(Input.Keys.D);
            jumpTheStump(level, true);
            frame(level);
            assertTrue(alive(level), "died at " + level.player.position);
            assertTrue(++frames < 60 * 30, "exit unreachable from " + level.player.position);
        }
        held.clear();
        return frames;
    }

    /** Stands on the running platform until it touches the far lip, then walks off. */
    private int rideAcross(Level level) {
        int frames = 0;
        while (level.player.currentEscalator() != platform(level)) {
            held.clear(); held.add(Input.Keys.D); frame(level);
            assertTrue(alive(level), "died while boarding at " + level.player.position);
            assertTrue(++frames < 60 * 10, "could not board the platform");
        }
        while (platform(level).getX() < PLATFORM_END - 1) {
            held.clear(); frame(level);
            assertTrue(alive(level), "died while riding at " + level.player.position);
            assertTrue(++frames < 60 * 10, "platform never arrived");
        }
        return frames + walkRightTo(level, () -> bodyLeft(level) >= FAR + 4);
    }

    /** The whole taught route from a standing start; returns elapsed frames. */
    private int solve(Level level) {
        int frames = walkToStone(level);
        frames += upAction(level);
        assertSame(stone(level), level.player.carriedObject());
        frames += goAndThrow(level);
        frames += waitForPlatform(level, true);
        assertTrue(lever(level).isUp(), "The thrown stone flipped the lever");
        frames += rideAcross(level);
        frames += walkToExit(level);
        return frames;
    }

    private void rest(Level level) { settle(level, 60 * 4); }

    private boolean atHome(Level level) {
        return Math.abs(stone(level).getX() - STONE_X) < .01f && Math.abs(stone(level).getY() - STONE_Y) < .01f;
    }

    /** Wherever a throw ends the stone is back home or lying on the entrance side where the hero can pick it up. */
    private void assertRetrievable(Level level, String where) {
        Carryable stone = stone(level);
        assertTrue(stone.available(), where);
        assertTrue(level.ground.bounds().contains(stone.bounds()), where);
        assertTrue(atHome(level) || (stone.getX() + 12 <= FAR && stone.getY() + 12 == 304),
            where + ": neither home nor on the entrance side floor or platform: " + stone.getX() + "," + stone.getY());
    }

    private void giveStoneAt(Level level, float bodyRight) {
        place(level, bodyRight);
        Carryable stone = stone(level);
        stone.restore(new Carryable.Snapshot(bodyRight - 11, STONE_Y, 0, 0, false, false));
        settle(level, 1);
        held.clear(); held.add(Input.Keys.D); frame(level); held.clear(); // face the chasm
        upAction(level);
        assertSame(stone, level.player.carriedObject(), "picked up at " + bodyRight);
    }

    @Test void theRoomOffersOneStoneOneLeverAndOneStoppedPlatformOverAChasmAndNothingElse() {
        Level level = freshRoom();
        assertEquals("forest-0-stone", level.currentRoomName());
        assertEquals(1, level.objects.stream().filter(Carryable.class::isInstance).count(), "exactly one stone");
        assertEquals(Carryable.Kind.STONE, stone(level).kind);
        assertEquals(1, level.objects.stream().filter(Lever.class::isInstance).count());
        assertEquals(1, level.triggers.size());
        assertTrue(level.triggers.get(0).throwActivated, "The lever answers to a thrown object");
        assertEquals(1, level.ground.escalators.size());
        assertFalse(platform(level).isVertical, "The platform crosses the chasm sideways");
        assertFalse(platform(level).isRunning(), "and starts stopped");
        assertEquals(LIP, platform(level).getX(), .01f);
        assertEquals(304, platform(level).getY(), .01f);
        assertTrue(level.ground.ladders.isEmpty()); assertTrue(level.ground.fallingPlatforms.isEmpty());
        assertTrue(level.objects.stream().noneMatch(o -> o instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?>));
        assertFalse(lever(level).isUp());
        assertEquals(STONE_X, stone(level).getX(), .01f); assertEquals(STONE_Y, stone(level).getY(), .01f);
        assertTrue(stone(level).getX() - level.player.getX() >= 160, "The stone lies well ahead of the entrance so its hint can be read first");
        assertEquals(FAR, PLATFORM_END + platform(level).getWidth(), 0, "its way ends flush with the far lip");
        // The chasm has no floor at all between the two lips.
        Rectangle chasm = new Rectangle(LIP + 1, 304, FAR - LIP - 2, 48);
        for (var block : level.ground.collisionBlocks) if (!block.isEscalator())
            assertFalse(chasm.overlaps(new Rectangle(block.getX(), block.getY(), block.getWidth(), block.getHeight())), "a floor in the chasm");
    }

    /** With the platform parked, as it is until the lever is hit (a stopped platform farther out is a crossing already begun). */
    @Test void theLeverIsOutOfWalkingReachAndNoJumpFromTheFloorOrTheParkedPlatformCrossesTheChasm() {
        for (float x = LIP - 52; x <= PARKED_RIGHT - 4; x += 6) {
            Level level = freshRoom();
            level.player.position.set(x - HeroBody.LEFT, 256);
            settle(level, 3);
            assertTrue(alive(level), "supported at " + x);
            for (int i = 0; i < 60 * 4 && alive(level); i++) {
                held.clear(); held.add(Input.Keys.D); held.add(Input.Keys.W);
                if (i % 20 == 0) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
                held.add(Input.Keys.J);
                frame(level);
                assertFalse(level.player.canInteract(), "The lever must not be in reach at " + level.player.position);
                assertFalse(bodyRight(level) > FAR + 2 && alive(level), "crossed the chasm from x=" + x + ": " + level.player.position);
            }
        }
    }

    /**
     * D166: the longest jump runs off the near lip and jumps late, inside the coyote time. With the platform out of the way, no jump
     * frame from any run-up carries the hero over the chasm, at any frame rate the game steps at.
     */
    @Sweep
    @Test void noRunningOrCoyoteJumpFromTheNearFloorCrossesTheChasm() {
        for (float step : new float[]{STEP, 1f / 30f, 1f / 144f, .05f}) for (float x = LIP - 80; x <= LIP; x += 4) {
            for (float jumpAt = 0; jumpAt <= 1f; jumpAt += step) {
                held.clear(); pressed.clear();
                Level level = freshRoom();
                level.ground.escalators.clear();
                place(level, x);
                boolean jumped = false;
                for (float t = 0; t < 2.5f && alive(level); t += step) {
                    held.clear(); held.add(Input.Keys.D);
                    if (!jumped && t >= jumpAt) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                    level.update(step); pressed.clear();
                    assertFalse(level.player.isOnGround() && bodyRight(level) > FAR + 2,
                        "crossed from x=" + x + " jumping at " + jumpAt + " s, step " + step);
                }
            }
        }
    }

    /** Every take-off from the floor before the platform to the end of the coyote time past it (#714). */
    @Sweep
    @Test void noCoyoteJumpFromTheParkedPlatformReachesTheFarBank() {
        for (float step : new float[]{.05f, 1f / 30f, STEP, 1f / 144f})
            for (float start = LIP - 32; start <= PARKED_RIGHT; start += 8)
                for (float jumpAt = 0; jumpAt <= (PARKED_RIGHT + 48 - start) / Player.MOVE_SPEED; jumpAt += step) {
                    held.clear(); pressed.clear();
                    Level level = freshRoom(); place(level, start);
                    assertFalse(platform(level).isSwitchedOn());
                    assertTrue(level.player.isOnGround(), "start must be supported");
                    if (start > LIP + HeroBody.W) assertSame(platform(level), level.player.currentEscalator(), "nothing but the platform is under him");
                    boolean jumped = false;
                    for (float t = 0; t < 2.5f && alive(level); t += step) {
                        held.clear(); held.add(Input.Keys.D);
                        if (!jumped && t >= jumpAt) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); jumped = true; }
                        level.update(step); pressed.clear();
                        assertFalse(level.player.isOnGround() && bodyRight(level) > FAR + 2, "crossed from " + start + " at " + jumpAt + " step " + step);
                    }
                }
    }

    /** The take-off window of a stranded hero (D166): from this much of his body still over the platform... */
    private static final float EDGE_OVERLAP = 8;
    /** ...to this many frames after the body has left it (inside the 0.25 s coyote time). */
    private static final int LATEST_LEAP_FRAMES = 12;

    /** Up to this stop (px from the near lip) the near lip is in reach, and from {@link #FAR_IN_REACH} on the far one: at least one from every stop. */
    private static final float NEAR_IN_REACH = 96, FAR_IN_REACH = 72;

    /**
     * Wherever a second throw stops the platform, the stranded hero walks off its end and leaps to a lip: from {@value #EDGE_OVERLAP}
     * px of his body still over it to 0.2 s past it, every take-off lands. To the near lip the sky is open; to the far one he leaps under
     * the overhang, so that way is shorter (D331).
     */
    @Test void aHeroStrandedOnAStoppedPlatformAlwaysReachesALipByJumping() {
        assertTrue(FAR_IN_REACH <= NEAR_IN_REACH, "no stop is out of reach of both lips");
        for (boolean right : new boolean[]{false, true})
            for (float stop = right ? LIP + FAR_IN_REACH : LIP; stop <= (right ? PLATFORM_END : LIP + NEAR_IN_REACH); stop += 8)
                for (float onPlatform : new float[]{stop + 2, stop + 64 - HeroBody.W})
                    for (int leap = -(int) (EDGE_OVERLAP / (Player.MOVE_SPEED * STEP)); leap <= LATEST_LEAP_FRAMES; leap++) {
                        held.clear(); pressed.clear();
                        Level level = freshRoom();
                        parkPlatformAt(level, stop, false);
                        level.player.position.set(onPlatform - HeroBody.LEFT, 256);
                        settle(level, 20);
                        assertTrue(alive(level), "unsupported start at " + onPlatform + " platform " + stop);
                        assertSame(platform(level), level.player.currentEscalator(), "not on the stopped platform at " + onPlatform);
                        leapOff(level, right, leap);
                        String where = "stop " + stop + " standing " + onPlatform + " leap " + leap + (right ? " right" : " left");
                        assertTrue(alive(level), where + ": fell at " + level.player.position);
                        assertTrue(right ? bodyLeft(level) >= FAR - 2 : bodyRight(level) <= LIP + 2, where + ": " + level.player.position);
                    }
    }

    /** Walks off the stopped platform's end, jumps {@code leap} frames after the body has left it (before it, when negative), and stands on the lip. */
    private void leapOff(Level level, boolean right, int leap) {
        float stop = platform(level).getX();
        int left = -1;
        boolean jumped = false;
        for (int i = 0; i < 60 * 3 && alive(level); i++) {
            float overlap = right ? stop + 64 - bodyLeft(level) : bodyRight(level) - stop;
            if (left < 0 && overlap <= 0) left = i;
            boolean now = !jumped && (leap < 0 ? overlap <= -leap * Player.MOVE_SPEED * STEP : left >= 0 && i >= left + leap);
            held.clear(); held.add(right ? Input.Keys.D : Input.Keys.A);
            if (now) { pressed.add(Input.Keys.J); jumped = true; }
            if (jumped) held.add(Input.Keys.J);
            frame(level);
            if (jumped && level.player.isOnGround() && (right ? bodyLeft(level) >= FAR - 2 : bodyRight(level) <= LIP + 2)) break;
        }
        held.clear(); settle(level, 30);
    }

    /** From the near floor's edge to a platform stopped over the chasm: one jump, let go of the way over it. */
    private void leapOnto(Level level, float takeOff) {
        float aim = platform(level).getX() + 32;
        walkRightTo(level, () -> bodyRight(level) >= takeOff);
        boolean jumped = false;
        for (int i = 0; i < 60 * 2 && (!jumped || !level.player.isOnGround()); i++) {
            held.clear();
            if (level.player.centerX() < aim) held.add(Input.Keys.D);
            held.add(Input.Keys.J);
            if (!jumped) pressed.add(Input.Keys.J);
            jumped = true;
            frame(level);
            assertTrue(alive(level), "fell at " + level.player.position + " from " + takeOff + ", platform at " + platform(level).getX());
        }
        held.clear(); settle(level, 3);
        assertSame(platform(level), level.player.currentEscalator(), "on the platform at " + platform(level).getX() + " from " + takeOff);
    }

    /**
     * D331: the floor is out of the throw's range, so a hero who has left a stopped platform needs a way back onto it with the stone in hand.
     * One jump boards it wherever it stopped, and from there a throw starts it again: no state locks him on the near side.
     */
    @Test void aHeroOnTheNearFloorBoardsAPlatformStoppedAnywhereWithTheStoneAndStartsItAgain() {
        for (float stop = LIP; stop <= PLATFORM_END; stop += 8) for (float before = 0; before <= 8; before += 2) {
            Level level = freshRoom();
            parkPlatformAt(level, stop, false);
            giveStoneAt(level, LIP - 60);
            leapOnto(level, LIP - before);
            float throwFrom = stop + 60;
            walkRightTo(level, () -> bodyRight(level) >= throwFrom);
            throwNow(level);
            waitForPlatform(level, true);
            assertTrue(lever(level).isUp(), "stop " + stop);
        }
    }

    @Test void aStoneThrownFromTheWindowFlipsTheLeverAndFromElsewhereDoesNot() {
        float first = Float.NaN, last = Float.NaN;
        StringBuilder log = new StringBuilder();
        for (float nominal = LIP - 100; nominal <= FAR + 2; nominal += 2) {
            Level level = freshRoom();
            giveStoneAt(level, nominal);
            float at = bodyRight(level);
            throwNow(level); rest(level);
            boolean hit = lever(level).isUp();
            log.append(hit ? 'H' : '.');
            assertEquals(hit, platform(level).isSwitchedOn(), "the platform follows the lever, x=" + at);
            if (hit) { if (Float.isNaN(first)) first = at; last = at; assertTrue(atHome(level), "a stone that hit comes home"); }
            assertRetrievable(level, "throw from " + at);
        }
        System.out.println("forest-0-stone throw window (body right edge, near lip at " + LIP + "): " + first + " .. " + last
            + " (" + (first - LIP) + " .. " + (last - LIP) + " px from the lip); sweep " + log);
        assertTrue(last - first >= 40, "A forgiving window, at least 40 px wide: " + first + " .. " + last);
        assertTrue(first <= THROW_FROM && THROW_FROM <= last, "The route throws from inside the window");
        assertTrue(first > LIP, "D331: the floor is out of range, the hero steps onto the platform to throw: window starts at " + first);
        assertTrue(first <= PARKED_RIGHT - 14, "and there his whole body still has room behind the platform's end: window starts at " + first);
        assertTrue(last >= FAR - 2, "and the window runs on to the lever itself, the end of what the hero can stand on: " + last);
        String hits = log.toString().replaceAll("^\\.*", "").replaceAll("\\.*$", "");
        assertFalse(hits.contains("."), "contiguous window: " + log);
    }

    /** The lever's throw reach keeps the throw from the parked platform's end working at every frame rate the game steps at (#714, D331). */
    @Test void aThrowFromTheParkedPlatformsEndReachesTheLeverAtEveryFrameRate() {
        for (float step : new float[]{.05f, 1f / 30f, STEP, 1f / 120f, 1f / 144f}) {
            Level level = freshRoom();
            giveStoneAt(level, PARKED_RIGHT);
            held.clear(); held.add(Input.Keys.L); pressed.add(Input.Keys.L); level.update(step); pressed.clear(); held.clear();
            for (float t = 0; t < 2f && !lever(level).isUp(); t += step) level.update(step);
            assertTrue(lever(level).isUp(), "step " + step);
        }
    }

    @Test void platformEndThrowVisiblyReachesTheLeverBeforeItReturnsHome() {
        Level level = freshRoom();
        giveStoneAt(level, PARKED_RIGHT);
        float step = 1f / 144f;
        held.clear(); held.add(Input.Keys.L); pressed.add(Input.Keys.L);
        level.update(step); pressed.clear(); held.clear();
        float lastRight = stone(level).getX() + stone(level).getWidth();
        for (float time = 0; time < 2 && !lever(level).isUp(); time += step) {
            lastRight = stone(level).getX() + stone(level).getWidth();
            level.update(step);
        }
        assertTrue(lever(level).isUp(), "the throw reaches the lever");
        assertTrue(lastRight >= FAR - 12, "stone was still " + (FAR - lastRight) + " px from the lever");
    }

    /** The reach is the thrown object's only: the hero's hand still needs the lever itself. */
    @Test void theThrowReachDoesNotWidenTheHandsZone() {
        Level level = freshRoom();
        assertEquals(8, level.triggers.get(0).throwReach, 0f);
        assertEquals(FAR, level.triggers.get(0).getX(), 0f);
        assertEquals(16, level.triggers.get(0).getWidth(), 0f);
    }

    /** Pressed flush against either side wall, a throw starts inside the wall: the stone must still come home (or lie where it can be taken). */
    @Test void aThrowWhilePressedAgainstASideWallNeverLosesTheStone() {
        for (boolean left : new boolean[]{true, false}) for (float gap = 2; gap <= 14; gap += 1) {
            Level level = freshRoom();
            if (left) giveStoneAt(level, ROOM_X + 16 + 11 + gap); else giveStoneAt(level, ROOM_RIGHT - 16 - gap);
            held.clear(); held.add(left ? Input.Keys.A : Input.Keys.D); frame(level); held.clear();
            throwNow(level); rest(level);
            Carryable stone = stone(level);
            String where = (left ? "left" : "right") + " wall, gap " + gap + ": " + stone.getX() + "," + stone.getY();
            assertTrue(stone.available(), where);
            assertTrue(level.ground.bounds().contains(stone.bounds()), where);
            assertTrue(atHome(level) || Math.abs(stone.getY() + 12 - 304) < .01f, where);
        }
    }

    @Test void aThrowFromTheFarFloorBesideTheLeverLeavesTheStoneWithTheHero() {
        for (float at = FAR + 2; at <= ROOM_RIGHT - 20; at += 4) {
            Level level = freshRoom();
            giveStoneAt(level, at);
            throwNow(level); rest(level);
            assertTrue(stone(level).available());
            assertTrue(atHome(level) || (stone(level).getX() >= FAR && Math.abs(stone(level).getY() + 12 - 304) < .01f), "far-side throw from " + at + ": " + stone(level).getX());
        }
    }

    @Test void theTaughtRouteThrowsTheStoneRidesTheStartedPlatformAcrossAndWalksToTheExit() {
        Level level = freshRoom();
        solve(level);
        assertTrue(level.atRoomExit());
        assertTrue(platform(level).isSwitchedOn());
        assertTrue(lever(level).isUp(), "The lever shows the hit");
        assertTrue(atHome(level), "The stone that hit is back where it lay");
    }

    @Test void fallingIntoTheChasmIsTheDeadlineAndRetryRestoresTheAuthoredRoom() {
        Level level = freshRoom();
        walkToStone(level); upAction(level);
        // Walk off the end of the parked platform.
        int frames = 0;
        while (alive(level)) {
            held.clear(); held.add(Input.Keys.D); frame(level);
            assertTrue(++frames < 60 * 20, "never fell");
        }
        held.clear();
        assertTrue(level.player.position.y > 256 + 20 || level.ground.touchesDeadline(level.player.hitboxBounds()), "fell into the chasm");
        level.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertFalse(platform(level).isRunning()); assertEquals(LIP, platform(level).getX(), .01f);
        assertFalse(lever(level).isUp());
        assertTrue(atHome(level)); assertTrue(stone(level).available());
        assertNull(level.player.carriedObject());
        assertTrue(level.player.position.x < STONE_X - 150);
        solve(level);
    }

    @Test void aMissLosesNothingBecauseTheStoneComesHomeOrLiesOnTheEntranceSide() {
        // Too short (it drops into the chasm), too long, away from the lever, in the air: always a stone to pick up again.
        for (float from : new float[]{ROOM_X + 188, ROOM_X + 288, ROOM_X + 358, LIP - 40, LIP - 25, THROW_FROM + 40, PLATFORM_END + 25}) {
            Level level = freshRoom();
            giveStoneAt(level, from);
            throwNow(level); rest(level);
            assertRetrievable(level, "throw right from " + from);
            if (!lever(level).isUp()) {
                int f = 0;
                while (!canPickUp(level)) {
                    held.clear(); held.add(stone(level).getX() + 6 > level.player.centerX() ? Input.Keys.D : Input.Keys.A); frame(level);
                    assertTrue(alive(level) && ++f < 60 * 20, "stone unreachable from " + level.player.position + " stone " + stone(level).getX());
                }
                held.clear(); upAction(level);
                assertSame(stone(level), level.player.carriedObject());
                walkRightTo(level, () -> bodyRight(level) >= THROW_FROM);
                if (bodyRight(level) > THROW_FROM + 1) walkLeftTo(level, () -> bodyRight(level) <= THROW_FROM);
                held.clear(); held.add(Input.Keys.D); frame(level); held.clear();
                throwNow(level); rest(level);
                assertTrue(lever(level).isUp(), "Second try after a miss from " + from);
            }
        }
        for (float from : new float[]{ROOM_X + 188, ROOM_X + 328, LIP - 30, THROW_FROM}) {   // away from the lever (to the left)
            Level level = freshRoom();
            giveStoneAt(level, from);
            held.clear(); held.add(Input.Keys.A); frame(level); held.clear();
            throwNow(level); rest(level);
            assertFalse(lever(level).isUp());
            assertRetrievable(level, "throw left from " + from);
        }
        // Jump throws, both ways, at every phase of the jump.
        for (boolean left : new boolean[]{true, false}) for (int phase = 0; phase <= 40; phase += 4) for (float from : new float[]{ROOM_X + 288, LIP - 20, THROW_FROM}) {
            Level level = freshRoom();
            giveStoneAt(level, from);
            held.clear(); held.add(left ? Input.Keys.A : Input.Keys.D); frame(level);
            held.add(Input.Keys.J); pressed.add(Input.Keys.J); frame(level); held.remove(Input.Keys.A); held.remove(Input.Keys.D);
            settle(level, phase);
            throwNow(level); rest(level);
            String where = (left ? "left" : "right") + " jump throw phase " + phase + " from " + from;
            assertEquals(lever(level).isUp(), platform(level).isSwitchedOn(), where);
            assertTrue(stone(level).available(), where);
            if (!lever(level).isUp() && alive(level)) assertRetrievable(level, where);
        }
    }

    @Test void aStoneNeverEndsUpOnTheFarSideOrAnywhereTheHeroCannotTakeItFrom() {
        int throwsDone = 0;
        for (boolean left : new boolean[]{true, false}) for (boolean running : new boolean[]{false, true})
            for (float from = LIP - 52; from <= PLATFORM_END + 28; from += 3) {
                Level level = freshRoom();
                giveStoneAt(level, from);
                if (running) { parkPlatformAt(level, LIP, true); }
                held.clear(); held.add(left ? Input.Keys.A : Input.Keys.D); frame(level); held.clear();
                throwNow(level);
                // The hero stays on a running platform; he may ride off the end or not: only the stone is checked.
                settle(level, 60 * 4); throwsDone++;
                String where = "left=" + left + " running=" + running + " from " + from;
                Carryable stone = stone(level);
                assertTrue(stone.available(), where);
                assertTrue(atHome(level) || (stone.getX() + 12 <= FAR && stone.getY() + 12 == 304), where + ": " + stone.getX() + "," + stone.getY());
            }
        assertTrue(throwsDone > 150, "swept " + throwsDone + " throws");
    }

    /** A second throw, from the running platform, stops it over the chasm; the hero leaps off, brings the stone back, starts it again and gets across. */
    @Test void aSecondThrowStopsThePlatformWhereItIsAndAThirdOneRestartsItSoTheHeroStillGetsAcross() {
        Level level = freshRoom();
        walkToStone(level); upAction(level); goAndThrow(level); waitForPlatform(level, true);
        assertSame(platform(level), level.player.currentEscalator(), "it sets off with the thrower on it");
        assertTrue(atHome(level), "the stone is home again");
        walkLeftTo(level, () -> bodyRight(level) <= platform(level).getX() + 40); // clear of the far lip, which would hold him there
        waitUntil(level, () -> platform(level).getX() > LIP + 40, 60 * 5, "the platform out over the chasm");
        waitUntil(level, () -> platform(level).getX() <= LIP + 1, 60 * 10, "and back at the near lip");
        walkLeftTo(level, () -> bodyRight(level) <= LIP - 4);
        fetchStone(level);
        walkRightTo(level, () -> bodyRight(level) >= LIP - 2);
        waitUntil(level, () -> platform(level).getX() <= LIP + 1, 60 * 10, "the platform back for him");
        walkRightTo(level, () -> bodyRight(level) >= platform(level).getX() + 60);
        throwNow(level); waitForPlatform(level, false);
        assertFalse(lever(level).isUp());
        float stop = platform(level).getX();
        assertTrue(stop > LIP + 8 && stop < LIP + NEAR_IN_REACH, "stopped over the chasm: " + stop);
        rest(level);
        assertTrue(alive(level) && atHome(level), "the hero stands on it and the stone is home");
        leapOff(level, false, 0);
        assertTrue(alive(level) && bodyRight(level) <= LIP + 2, "back on the near floor");
        fetchStone(level);
        leapOnto(level, LIP - 4);
        walkRightTo(level, () -> bodyRight(level) >= stop + 60);
        throwNow(level); waitForPlatform(level, true);
        rideAcross(level); walkToExit(level);
        assertTrue(level.atRoomExit());
    }

    /** A stone put down on any platform (parked, running or stopped mid-chasm) falls through it and comes home. */
    @Test void aStonePutDownOnAPlatformNeverStaysOnItAndIsFetchedFromHome() {
        for (float stop : new float[]{LIP, LIP + 16, LIP + 32, LIP + 48, PLATFORM_END}) for (boolean running : new boolean[]{false, true}) {
            Level level = freshRoom();
            parkPlatformAt(level, stop, running);
            float stand = Math.min(stop + 8, FAR - 1);
            giveStoneAt(level, stand + 11);
            if (stop > LIP) { level.player.position.set(stop + 8 - HeroBody.LEFT, 256); settle(level, 2); }
            held.clear(); frame(level); held.add(Input.Keys.S); frame(level); held.clear(); // Down alone puts down (D126)
            rest(level);
            String where = "stop " + stop + " running " + running;
            assertTrue(stone(level).available(), where);
            // At the far lip the stone lies beside the hero, who has already crossed; elsewhere it is home.
            assertTrue(atHome(level) || (stop == PLATFORM_END && stone(level).getX() >= PLATFORM_END), where + ": " + stone(level).getX() + "," + stone(level).getY());
            // And the hero, wherever he stands, can walk to it again (when not stranded over the chasm).
            if (alive(level) && bodyRight(level) <= LIP + 2) { walkToStone(level); upAction(level); assertSame(stone(level), level.player.carriedObject(), where); }
        }
    }

    @Test void theLeverWorksByHandFromTheFarSideAndTogglesTheStartedPlatform() {
        Level level = freshRoom();
        solve(level);
        // The route ended at the exit; walk back to the lever on the far floor and use it.
        walkLeftTo(level, () -> level.player.canInteract());
        boolean running = platform(level).isSwitchedOn();
        upAction(level);
        assertEquals(!running, platform(level).isSwitchedOn(), "Up toggles the platform from the lever's side");
        upAction(level);
        assertEquals(running, platform(level).isSwitchedOn());
    }

    @Test void deathRetryAndRestartPutEverythingBackAndNeverLeakTheStone() {
        Level level = freshRoom();
        solve(level);
        level.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertFalse(platform(level).isRunning()); assertFalse(lever(level).isUp());
        assertEquals(LIP, platform(level).getX(), .01f);
        assertTrue(atHome(level)); assertNull(level.player.carriedObject());
        solve(level);

        // Death while carrying, and mid-throw.
        Level carrying = freshRoom();
        walkToStone(carrying); upAction(carrying);
        carrying.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertNull(carrying.player.carriedObject());
        assertTrue(atHome(carrying));
        walkToStone(carrying); upAction(carrying); goAndThrow(carrying); settle(carrying, 8);
        carrying.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertFalse(platform(carrying).isRunning()); assertTrue(atHome(carrying));
        assertEquals(1, carrying.objects.stream().filter(Carryable.class::isInstance).count());
        solve(carrying);

        Level restarted = freshRoom();
        assertFalse(platform(restarted).isRunning());
        solve(restarted);
    }

    @Test void theStoneNeverLeavesTheRoomItBelongsTo() {
        // Carry it across the chasm to the exit (platform started by the set-up), then cross: the next room has no stone and an empty hand.
        Level level = freshRoom();
        walkToStone(level); upAction(level);
        walkRightTo(level, () -> bodyRight(level) >= LIP + 40);
        platform(level).performAction();
        rideAcross(level); walkToExit(level);
        assertSame(stone(level), level.player.carriedObject(), "still in hand at the exit");
        level.enterNextRoom(level.player);
        assertEquals("forest-0-traps", level.currentRoomName());
        assertNull(level.player.carriedObject(), "the hand is empty in the next room");
        assertTrue(level.objects.stream().noneMatch(Carryable.class::isInstance), "no stone in the next room");
        Level other = freshRoom();
        walkToStone(other); upAction(other);
        walkRightTo(other, () -> bodyRight(other) >= LIP + 40); platform(other).performAction(); rideAcross(other); walkToExit(other);
        other.enterNextRoom(new Player(assets, game, 0, 0));
        assertNull(other.player.carriedObject());
        assertTrue(other.objects.stream().noneMatch(Carryable.class::isInstance));
    }

    @Test void aPlacedStoneAndAThrowAtAnOrdinaryLeverDoNotOperateIt() {
        Level level = freshRoom();
        giveStoneAt(level, THROW_FROM);
        held.clear(); frame(level); held.add(Input.Keys.S); frame(level); held.clear();   // Down alone puts it down (D126)
        rest(level);
        assertFalse(lever(level).isUp(), "Putting a stone down is not a throw");
        Level plain = freshRoom();
        plain.triggers.get(0).throwActivated = false;
        giveStoneAt(plain, THROW_FROM);
        throwNow(plain); rest(plain);
        assertFalse(lever(plain).isUp()); assertFalse(platform(plain).isSwitchedOn());
    }

    @Test void lessonHintsCoverEveryStandingPositionInEveryStateAndSurviveRetry() {
        Level level = freshRoom();
        Set<String> messages = new HashSet<>();
        String throwText = Msg.HINT_STONE_THROW.t(Language.ENGLISH), exitText = Msg.HINT_STONE_EXIT.t(Language.ENGLISH),
            acrossText = Msg.HINT_STONE_ACROSS.t(Language.ENGLISH), stumpText = Msg.HINT_STONE_STUMP.t(Language.ENGLISH);
        for (int pass = 0; pass < 2; pass++) {
            for (boolean carrying : new boolean[]{false, true}) {
                for (float x = ROOM_X + 40; x < ROOM_X + 840; x += 8) {
                    if (x > LIP + 36 && x < FAR - 4) continue;     // over the chasm
                    parkPlatformAt(level, LIP, false);
                    place(level, x);
                    if (carrying && level.player.carriedObject() == null) {
                        stone(level).restore(new Carryable.Snapshot(x - 6, STONE_Y, 0, 0, false, false));
                        settle(level, 1);
                        upAction(level);
                    } else if (!carrying && level.player.carriedObject() != null) {
                        held.clear(); frame(level); held.add(Input.Keys.S); frame(level); held.clear(); // Down alone puts down (D126)
                        stone(level).restore(new Carryable.Snapshot(STONE_X, STONE_Y, 0, 0, false, false));
                    }
                    place(level, x);
                    settle(level, 3);
                    String zone = level.player.zoneHint(), hint = level.player.contextHint();
                    String where = "x=" + x + " carrying=" + carrying + ": " + hint.replace('\n', '|') + " / " + zone;
                    Rectangle body = level.player.hitboxBounds();
                    float centre = body.x + body.width / 2;
                    assertEquals(centre <= THROW_ZONE_END ? throwText : centre <= STUMP_ZONE_END ? stumpText : centre <= FAR ? exitText : acrossText, zone, where);
                    assertEquals(level.hints().message(level.player).message().t(Language.ENGLISH), zone, where);
                    messages.add(zone);
                    assertFalse(zone.contains("Up") || zone.contains("Action") || zone.contains("Ranged"), "no key names in the text");
                }
            }
            level.resetCurrentRoom(new Player(assets, game, 0, 0));
            withoutTheStump(level); // the retry restores the stump; this sweep covers hints, not its fuse (tested apart)
        }
        assertEquals(Set.of(throwText, stumpText, exitText, acrossText), messages);
    }

    @Test void everyThrowSpotIsInsideTheZoneThatStillTellsToThrow() {
        Level level = freshRoom();
        String exitText = Msg.HINT_STONE_EXIT.t(Language.ENGLISH);
        assertTrue(exitText.contains("stone") && exitText.contains("lever"), exitText);
        for (float x = LIP - 12; x <= PLATFORM_END + 20; x += 4) {
            parkPlatformAt(level, LIP, false); place(level, x); settle(level, 2);
            assertEquals(exitText, level.player.zoneHint(), "x=" + x);
        }
    }

    @Test void theLiveLabelsTeachPickUpAndThrowBesideTheZoneMessage() {
        Level level = freshRoom();
        walkToStone(level);
        String pick = level.player.contextHint();
        assertTrue(pick.contains(Msg.PICK_UP.t(Language.ENGLISH)) && pick.contains(Msg.STONE.t(Language.ENGLISH)), pick);
        assertFalse(level.player.zoneHint().isEmpty(), "The pickup label never hides the zone message (#211)");
        upAction(level);
        String carrying = level.player.contextHint();
        assertTrue(carrying.contains(Msg.PUT_DOWN.t(Language.ENGLISH)) && carrying.contains(Msg.THROW.t(Language.ENGLISH)), carrying);
        assertEquals(Msg.HINT_STONE_THROW.t(Language.ENGLISH), level.player.zoneHint());
        assertEquals(Msg.THROW, level.player.rangedLabel());
    }

    /** #211: wherever both channels show, they are at least the gap apart (camera 0 and 8 px down). */
    @Test void messageAndLiveLabelsNeverOverlapOnTheFloorOrInTheAir() {
        Level level = freshRoom();
        HintGeometry geometry = new HintGeometry();
        Vector2 zoneAnchor = new Vector2(), contextAnchor = new Vector2();
        int both = 0;
        for (float standY : new float[]{256, 256 - 20}) for (boolean carrying : new boolean[]{false, true})
            for (float x = ROOM_X + 40; x <= ROOM_X + 840; x += 4) {
                if (x > LIP + 36 && x < FAR - 4) continue;
                parkPlatformAt(level, LIP, false);
                if (carrying && level.player.carriedObject() == null) {
                    place(level, x);
                    stone(level).restore(new Carryable.Snapshot(x - 6, STONE_Y, 0, 0, false, false));
                    settle(level, 1); upAction(level);
                }
                if (!carrying && level.player.carriedObject() != null) level.resetCurrentRoom(new Player(assets, game, 0, 0));
                level.player.position.set(x - HeroBody.RIGHT, standY);
                settle(level, 2);
                String zone = level.player.zoneHint(), context = level.player.contextHint();
                if (zone.isEmpty() || context.isEmpty()) continue;
                both++;
                level.player.zoneHintPosition(zoneAnchor); level.player.contextHintPosition(contextAnchor);
                for (float cameraY : new float[]{0, 8})
                    assertTrue(geometry.gap(contextAnchor, context, zoneAnchor, zone, cameraY) >= HintLayout.GAP - .001,
                        "x=" + x + " y=" + standY + " carrying=" + carrying + " cameraY=" + cameraY + " " + context.replace('\n', '|') + " / " + zone);
            }
        assertTrue(both > 5, "label and message do share positions in this room: " + both);
    }

    /** What the label over a carried stone says in {@code l} on a keyboard, a gamepad and a touch screen: both lines until the camera scrolls, then the throw alone. */
    private static String[] carryLabels(Language l, boolean both) {
        String place = Msg.PUT_DOWN.t(l), toss = Msg.THROW.t(l);
        String[] put = {"S: " + place, Msg.LEFT_STICK.t(l) + " " + Msg.DOWN.t(l) + ": " + place, place}, fling = {"L: " + toss, "Y: " + toss, toss};
        String[] out = new String[3];
        for (int i = 0; i < 3; i++) out[i] = both ? put[i] + "\n" + fling[i] : fling[i];
        return out;
    }

    /** D333: from the pick-up to the throw the label stands over the hero, clear of the zone message, of him, of the lever and of the platform, in five languages and on three devices. */
    @org.junit.jupiter.params.ParameterizedTest @org.junit.jupiter.params.provider.ValueSource(booleans = {false, true})
    void theThrowLabelGoesWithTheHeroAndCoversNothing(boolean hopping) {
        Level level = hopping ? freshRoom() : freshRoomWithStump(); // hopping blindly he would land on the stump
        HintGeometry geometry = new HintGeometry();
        Vector2 zoneAnchor = new Vector2(), anchor = new Vector2();
        walkToStone(level); upAction(level);
        float pickedAt = level.player.centerX(), worst = Float.NEGATIVE_INFINITY;
        int both = 0, alone = 0;
        while (bodyRight(level) < THROW_FROM) {
            held.clear(); held.add(Input.Keys.D);
            if (hopping) { held.add(Input.Keys.J); if (level.player.isOnGround()) pressed.add(Input.Keys.J); } // the highest jump, again from every landing
            else jumpTheStump(level, true);
            frame(level);
            String label = level.player.contextHint();
            assertTrue(label.contains("L: Throw"), "x=" + level.player.centerX() + ": " + label);
            boolean twoLines = label.contains("Put down");
            if (twoLines) both++; else alone++;
            level.player.contextHintPosition(anchor);
            assertEquals(level.player.centerX(), anchor.x, .001f, "over the hero");
            assertEquals(level.player.getY() - 6, anchor.y, .001f, "over his head");
            String zone = level.player.zoneHint();
            if (zone.isEmpty()) continue;
            level.player.zoneHintPosition(zoneAnchor);
            Msg message = Msg.HINT_STONE_THROW;
            for (Msg m : new Msg[]{Msg.HINT_STONE_THROW, Msg.HINT_STONE_STUMP, Msg.HINT_STONE_EXIT}) if (m.t(Language.ENGLISH).equals(zone)) message = m;
            Rectangle hero = level.player.hitboxBounds(), lift = new Rectangle(platform(level).getX(), platform(level).getY(), 64, 16);
            var lever = lever(level);
            for (Language l : Language.values()) for (String text : carryLabels(l, twoLines)) for (float cameraY : new float[]{0, 8}) {
                String where = "x=" + anchor.x + " y=" + level.player.getY() + " cameraY=" + cameraY + " " + l + " " + text.replace('\n', '|');
                String said = message.t(l);
                assertTrue(geometry.gap(anchor, text, zoneAnchor, said, cameraY) >= HintLayout.GAP - .001, where);
                float overHero = geometry.heroOverlap(anchor, text, zoneAnchor, said, cameraY, hero.x, hero.x + hero.width, hero.y, hero.y + hero.height);
                worst = Math.max(worst, overHero);
                assertTrue(geometry.heroOverlap(anchor, text, zoneAnchor, said, cameraY, lever.getX(), lever.getX() + lever.getWidth(), lever.getY(), lever.getY() + lever.getHeight()) <= 0, where + " covers the lever");
                assertTrue(geometry.heroOverlap(anchor, text, zoneAnchor, said, cameraY, lift.x, lift.x + lift.width, lift.y, lift.y + lift.height) <= 0, where + " covers the platform");
            }
        }
        held.clear();
        System.out.printf(java.util.Locale.ROOT, "throw label: %d frames with both lines, %d with the throw alone, %.0f px carried, hopping %b, over the hero at most %.1f px%n",
            both, alone, level.player.centerX() - pickedAt, hopping, worst);
        assertTrue(worst <= 0, "it never lies over him, in a jump either: " + worst);
        assertTrue(both > 0 && alone > 0, "the route shows the carry label, then the key prompt: " + both + ", " + alone);
        assertTrue(level.player.centerX() - pickedAt > 200, "the throw is made far from the pick-up");
        throwNow(level);
        assertNull(level.player.carriedObject());
        for (int i = 0; i < 60; i++) { assertFalse(level.player.contextHint().contains("Throw"), "nothing in hand, nothing to throw"); frame(level); }
    }

    /** D333: a stone put down after the camera has scrolled takes the throw prompt with it, even inside the prompt's 3 s. */
    @Test void theThrowLabelEndsWhenTheStoneIsPutDownOrTheRoomIsRetried() {
        for (boolean retry : new boolean[]{false, true}) {
            Level level = freshRoom();
            walkToStone(level); upAction(level);
            walkRightTo(level, () -> level.player.contextHint().equals("L: Throw"));
            if (retry) level.resetCurrentRoom(new Player(assets, game, 0, 0));
            else { held.clear(); frame(level); held.add(Input.Keys.S); pressed.add(Input.Keys.S); frame(level); held.clear(); frame(level); }
            assertNull(level.player.carriedObject());
            // He steps away from it: beside the stone "Pick up" holds the channel and would hide a prompt still held.
            for (int i = 0; i < 40; i++) {
                assertFalse(level.player.contextHint().contains("Throw"), "retry=" + retry + " frame " + i + ": " + level.player.contextHint());
                held.clear(); if (!retry) held.add(Input.Keys.A); frame(level);
            }
            held.clear();
            if (!retry) assertFalse(canPickUp(level), "he did step away from the stone");
        }
    }

    @Test void masteredRouteTimeIsMeasured() {
        Level level = freshRoom();
        int frames = solve(level);
        float seconds = frames * STEP;
        System.out.printf(java.util.Locale.ROOT, "forest-0-stone mastered route (walk, pick up the stone, step on the platform, throw, ride across, exit): %.2f s%n", seconds);
        assertTrue(seconds < 30, "Author check, not a novice playtest (#129-#131): " + seconds);
    }

    // ---- D48: the exploding stump on the near floor, between the stone and the chasm ----

    private com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap stump(Level level) {
        return level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::cast).findFirst().orElseThrow();
    }

    private static final com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.Phase IDLE = com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.Phase.IDLE;

    private boolean lit(Level level) { return stump(level).phase() != IDLE; }

    private void waitUntil(Level level, java.util.function.BooleanSupplier done, int maxFrames, String what) {
        int n = 0;
        while (!done.getAsBoolean()) { held.clear(); frame(level); assertTrue(++n < maxFrames, "never: " + what); }
    }

    private void step(Level level, boolean right, boolean jump) {
        held.clear();
        if (right) held.add(Input.Keys.D);
        if (jump) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }
        frame(level);
    }

    /** Pick the stone up where it lies and walk with it to the given body-right edge (on the near floor). */
    private void carryStoneTo(Level level, float bodyRight) {
        walkToStone(level); upAction(level);
        assertSame(stone(level), level.player.carriedObject());
        walkRightTo(level, () -> bodyRight(level) >= bodyRight);
    }

    @Test void theStumpStandsOnTheNearFloorBetweenTheStoneAndTheChasmWithItsBlastClearOfEverythingThatMatters() {
        Level level = freshRoomWithStump();
        var stump = stump(level);
        assertEquals(1, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::isInstance).count());
        assertEquals(STUMP_X, stump.getX(), .01f);
        assertEquals(304, stump.getY() + stump.getHeight(), .01f, "on the floor");
        assertTrue(STONE_X + 12 < stump.getX() - 100, "the stone lies well before the stump, so the stone can be thrown at it");
        assertTrue(LIP - (stump.getX() + 16) >= 64, "and a full landing of floor lies between it and the chasm (D47, D331)");
        var blast = stump.blastBox();
        assertFalse(blast.overlaps(level.player.hitboxBounds()), "the blast never reaches the entrance");
        assertFalse(blast.overlaps(stone(level).bounds()), "nor the stone's home");
        assertFalse(blast.overlaps(new Rectangle(LIP - 4, 256, 40, 48)), "nor the lip or the throwing spot");
        assertFalse(blast.overlaps(level.roomLayout.rooms.get(4).exit()), "nor the exit");
        assertEquals(IDLE, stump.phase());
        // A bypass exists by construction (open floor 64 px either side, 96 px of headroom): the loader refuses otherwise.
        assertEquals(1, level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::isInstance).count());
    }

    @Test void aThrownStoneSetsTheStumpOffFromAfarFromAForgivingWindowWhoseSafeEndIsOutsideTheBlast() {
        float first = Float.NaN, last = Float.NaN;
        for (float nominal = STONE_X + 20; nominal <= STUMP_X - 4; nominal += 2) {
            Level level = freshRoomWithStump();
            giveStoneAt(level, nominal);
            float at = bodyRight(level);
            throwNow(level);
            for (int i = 0; i < 60 && !lit(level); i++) frame(level);
            if (lit(level)) {
                if (Float.isNaN(first)) first = at;
                last = at;
                assertTrue(stone(level).available(), "the stone is not consumed: it lies there to be picked up again");
            }
        }
        System.out.println("forest-0-stone stump throw window (body right edge, stump at " + STUMP_X + "): " + first + " .. " + last
            + " (" + (STUMP_X - last) + " .. " + (STUMP_X - first) + " px before the stump)");
        assertFalse(Float.isNaN(first), "some throw lights the stump");
        assertTrue(last - first >= 20, "a forgiving window of at least 20 px: " + first + " .. " + last);
        assertTrue(first < STUMP_X - 36, "a hit from outside the blast square (36+ px away) exists: " + first);
    }

    @Test void afterAHitFromAfarTheHeroWaitsForTheBlastFetchesTheStoneAndFinishesTheLesson() {
        Level level = freshRoomWithStump();
        // Throw from the middle of the safe part of the window.
        float from = STUMP_X - 70;
        giveStoneAt(level, from);
        throwNow(level);
        waitUntil(level, () -> lit(level), 120, "stump lit");
        assertTrue(stone(level).available());
        assertTrue(level.player.hitboxBounds().x + 11 < stump(level).blastBox().x, "the thrower stands outside the blast");
        int start = 0;
        waitUntil(level, () -> stump(level).isSpent(), 60 * 3, "stump spent");
        assertFalse(level.player.isGotHit(), "the thrower was safe");
        // The stone lies near the stump on the near floor: retrievable and not leaking to the far side.
        Carryable stone = stone(level);
        assertTrue(stone.getX() + 12 < LIP && stone.getY() + 12 == 304, "lies on the near floor: " + stone.getX() + "," + stone.getY());
        fetchStone(level);
        assertSame(stone, level.player.carriedObject());
        int frames = goAndThrow(level);
        frames += waitForPlatform(level, true);
        assertTrue(lever(level).isUp(), "the same stone still works the lever");
        rideAcross(level); walkToExit(level);
        assertTrue(level.atRoomExit());
        assertFalse(level.player.isGotHit());
    }

    @Test void jumpingTheStumpFinishesTheLesson() {
        Level level = freshRoomWithStump();
        walkToStone(level); upAction(level);
        int frames = 0;
        while (bodyLeft(level) < STUMP_X + 16 + 40) {
            boolean j = level.player.isOnGround() && bodyRight(level) >= STUMP_X - 36 && bodyRight(level) < STUMP_X - 20;
            step(level, true, j);
            assertTrue(alive(level), "died at " + level.player.position);
            assertTrue(++frames < 60 * 20);
        }
        assertEquals(IDLE, stump(level).phase(), "a jump leaves it untouched");
        goAndThrow(level);
        waitForPlatform(level, true);
        rideAcross(level);
        walkToExit(level);
        assertTrue(level.atRoomExit() && alive(level));
    }

    /** D170: the walk through the lit stump, an answer before it, is a death with the default fuse; the assist keeps it. */
    @Test void walkingThroughTheLitStumpIsADeathWithoutTheAssistAndPassesWithIt() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = freshRoomWithStump();
            walkToStone(level); upAction(level);
            int frames = 0;
            while (alive(level) && bodyLeft(level) < STUMP_X + 16 + 40) { step(level, true, false); assertTrue(++frames < 60 * 20); }
            for (int i = 0; i < 60 && alive(level); i++) step(level, false, false);
            assertEquals(longer, alive(level), "assist " + longer);
            if (!longer) continue;
            assertNotEquals(IDLE, stump(level).phase(), "the walk lit it");
            goAndThrow(level);
            waitForPlatform(level, true);
            rideAcross(level);
            walkToExit(level);
            assertTrue(level.atRoomExit() && alive(level));
        }
        setLonger(false);
    }

    /**
     * D170: turning back from the stump he has just touched lives for the first 3 frames after the touch and no later; with the assist
     * it still lives 10 frames after it (measured 2026-11-30).
     */
    @Test void turningBackFromTheLitStumpWorksOnlyJustAfterTheTouchWithoutTheAssist() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            for (int delay : longer ? new int[]{0, TURN_BACK_FRAMES + 1, 10} : new int[]{0, 1, 2, TURN_BACK_FRAMES, TURN_BACK_FRAMES + 1, 10, 30}) {
                Level level = freshRoomWithStump();
                place(level, STUMP_X - 60);
                int frames = 0;
                while (stump(level).isIntact()) { step(level, true, false); assertTrue(++frames < 60 * 5); }
                for (int i = 0; i < delay; i++) step(level, true, false);
                for (int i = 0; i < 90 && alive(level); i++) { held.clear(); held.add(Input.Keys.A); frame(level); }
                assertEquals(longer || delay <= TURN_BACK_FRAMES, alive(level), "turned back " + delay + " frames after the touch, assist " + longer);
            }
        }
        setLonger(false);
    }
    private static final int TURN_BACK_FRAMES = 3;

    @Test void withNoAmmunitionAtAllTheHeroJumpsTheStumpFromAnyPointOfTheTakeOffWindowAndNeverLightsIt() {
        int ok = 0, tried = 0;
        for (float takeOff = STUMP_X - 70; takeOff <= STUMP_X - 4; takeOff += 2) {
            Level level = freshRoomWithStump();
            place(level, takeOff);
            step(level, true, true);
            tried++;
            boolean landed = false;
            for (int i = 0; i < 60 * 3 && !landed; i++) {
                step(level, true, false);
                if (!alive(level)) break;
                landed = bodyLeft(level) > STUMP_X + 16 + 4 && level.player.isOnGround();
            }
            if (landed && stump(level).phase() == IDLE) ok++;
        }
        System.out.println("forest-0-stone zero-ammo stump jump: " + ok + " of " + tried + " take-offs 4 .. 70 px before the stump clear it without lighting it");
        assertTrue(ok >= 20, "a wide jump window with no ammunition: " + ok + " of " + tried);
    }

    /**
     * D331: 64 px of floor lie behind the stump, so with the platform away a late jump over it that never lets go of the way runs into the pit.
     * Letting go once past the stump lands every take-off on the floor; held on, the pit takes only take-offs from the last 26 px.
     */
    @Test void withThePlatformAwayEveryJumpOverTheStumpLandsWhenTheHeroLetsGoPastIt() {
        for (boolean letGo : new boolean[]{true, false}) for (float before = 4; before <= 70; before += 2) {
            Level level = freshRoomWithStump();
            parkPlatformAt(level, PLATFORM_END, false);
            place(level, STUMP_X - before);
            step(level, true, true);
            boolean landed = false;
            for (int i = 0; i < 60 * 3 && !landed && alive(level); i++) {
                step(level, !letGo || bodyLeft(level) <= STUMP_X + 16 + 4, false);
                landed = bodyLeft(level) > STUMP_X + 16 && level.player.isOnGround();
            }
            String where = "take-off " + before + " px before the stump, let go " + letGo;
            if (letGo || before > 26) assertTrue(landed && alive(level) && bodyLeft(level) < LIP, where + ": " + level.player.position);
            assertEquals(IDLE, stump(level).phase(), where);
        }
    }

    @Test void aHeroWhoStandsOnTheStumpIsHitAndTheRetryRestoresTheStumpTheStoneAndThePlatform() {
        Level level = freshRoomWithStump();
        place(level, STUMP_X + 10);
        int frames = 0;
        while (!level.player.isGotHit() && frames++ < 60 * 3) frame(level);
        assertTrue(level.player.isGotHit(), "staying on a lit stump costs one retry");
        level.resetCurrentRoom(new Player(assets, game, 0, 0));
        assertEquals(IDLE, stump(level).phase(), "retry makes the stump whole");
        assertTrue(atHome(level), "and the stone lies at home");
        assertFalse(platform(level).isSwitchedOn());
        float seconds = solve(level) * STEP;
        assertTrue(level.atRoomExit());
        System.out.printf(java.util.Locale.ROOT, "forest-0-stone retry after the stump: %.2f s from the entrance to the exit%n", seconds);
    }

    @Test void theWholeLessonStillWorksWithTheStumpInEveryOrderOfStoneAndStumpAndAfterRetryAndRestart() {
        for (int variant = 0; variant < 3; variant++) {
            Level level = freshRoomWithStump();
            if (variant == 1) { // light it first from afar with the stone, then do the lesson
                giveStoneAt(level, STUMP_X - 70); throwNow(level);
                waitUntil(level, () -> stump(level).isSpent(), 60 * 3, "spent");
                fetchStone(level);
            } else if (variant == 2) { // mid-lesson retry
                walkToStone(level); upAction(level); walkRightTo(level, () -> bodyRight(level) >= STUMP_X - 10);
                level.resetCurrentRoom(new Player(assets, game, 0, 0));
                assertEquals(IDLE, stump(level).phase());
            }
            if (level.player.carriedObject() == null) { walkToStone(level); upAction(level); }
            walkRightTo(level, () -> bodyRight(level) >= THROW_FROM);
            throwNow(level);
            waitForPlatform(level, true);
            rideAcross(level); walkToExit(level);
            assertTrue(level.atRoomExit() && alive(level), "variant " + variant);
        }
    }

    @Test void theStumpHintComesAfterTheThrowHintAndNeverContradictsTheLeverLesson() {
        Level level = freshRoomWithStump();
        walkToStone(level);
        assertEquals(Msg.HINT_STONE_THROW.t(Language.ENGLISH), level.player.zoneHint(), "the lever lesson is told first, at the stone");
        upAction(level);
        assertEquals(Msg.HINT_STONE_THROW.t(Language.ENGLISH), level.player.zoneHint(), "and still while the stone is picked up");
        walkRightTo(level, () -> bodyRight(level) >= STUMP_X - 100);
        String text = level.player.zoneHint();
        assertEquals(Msg.HINT_STONE_STUMP.t(Language.ENGLISH), text);
        assertFalse(text.toLowerCase().contains("lever"), "the stump text does not talk about the lever: " + text);
        assertTrue(text.toLowerCase().contains("stone") && text.toLowerCase().contains("jump"), "it names both answers: " + text);
    }

    @Test void noOtherRoomOfTheTutorialBeforeTheTrapsRoomHoldsAnExplosiveTrap() {
        for (int room : new int[]{0, 1, 2, 3}) {
            Level level = new Level(assets, game, new Player(assets, game, 0, 0), "forest-0", Rectangle::new);
            for (int i = 0; i < room; i++) level.enterNextRoom(new Player(assets, game, 0, 0));
            assertTrue(level.objects.stream().noneMatch(com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap.class::isInstance), "room " + room);
        }
    }

    @Test void masteredRoutesWithTheStumpAreMeasured() {
        // Walk through the lit stump (alive only with the assist since D170), jump over it, and set it off from afar with the stone
        // then wait for the blast.
        float[] seconds = new float[3];
        for (int variant = 0; variant < 3; variant++) {
            try { setLonger(variant == 0); } catch (Exception e) { throw new AssertionError(e); }
            Level level = freshRoomWithStump();
            int frames = walkToStone(level) + upAction(level);
            if (variant == 2) {
                frames += walkRightTo(level, () -> bodyRight(level) >= STUMP_X - 70);
                frames += throwNow(level);
                int waited = 0;
                while (!stump(level).isSpent()) { held.clear(); frame(level); assertTrue(++waited < 180, "stump was not spent after the throw"); }
                frames += waited;
                frames += walkToStone(level) + upAction(level);
            } else {
                while (bodyLeft(level) < STUMP_X + 16 + 40) {
                    boolean j = variant == 1 && level.player.isOnGround() && bodyRight(level) >= STUMP_X - 36 && bodyRight(level) < STUMP_X - 20;
                    step(level, true, j); frames++;
                    assertTrue(frames < 60 * 30, "variant " + variant + " never passes the stump, hero at " + level.player.position);
                }
            }
            frames += goAndThrow(level) + waitForPlatform(level, true) + rideAcross(level) + walkToExit(level);
            assertTrue(level.atRoomExit() && alive(level));
            seconds[variant] = frames * STEP;
        }
        try { setLonger(false); } catch (Exception e) { throw new AssertionError(e); }
        System.out.printf(java.util.Locale.ROOT, "forest-0-stone mastered routes with the stump: walk through (assist) %.2f s, jump over %.2f s, set off from afar and wait %.2f s%n", seconds[0], seconds[1], seconds[2]);
        for (float t : seconds) assertTrue(t < 30, "Author check, not a novice playtest: " + t);
    }

    @Test void theMapIsAShortRoomOfTwoFloorsAroundAChasm() {
        TutorialRoom room = new TutorialRoom(assets, ROOM);
        assertEquals(848, room.width(), "A short lesson room");
        assertEquals(5, room.collisions().size(), "is two floors around a chasm plus the overhang");
        assertEquals(304, room.exit().y + room.exit().height, "Exit stands on the floor line");
    }

    @Test void theMapHoldsOnlyItsStoneLeverPlatformAndStump() {
        TutorialRoom room = new TutorialRoom(assets, ROOM);
        assertEquals(4, room.objects().size(), "the stone room holds only its stone, lever, platform and exploding stump");
        assertEquals(1, room.ofType("ExplosiveStump").size(), "exactly one exploding stump");
        assertEquals(1, room.ofType("Stone").size(), "exactly one stone");
        assertTrue(room.ofType("Stone").get(0).propBool("respawn", false), "a lost stone comes home");
        var stoneLevers = room.ofType("Trigger");
        assertEquals(1, stoneLevers.size(), "exactly one lever");
        assertTrue(stoneLevers.get(0).propBool("throwActivated", false), "operated by a thrown stone");
        var stonePlatforms = room.ofType("Escalator");
        assertEquals(1, stonePlatforms.size(), "exactly one linked moving platform, the one already taught");
        assertFalse(stonePlatforms.get(0).propBool("isVertical", true), "it crosses the chasm sideways");
        assertFalse(stonePlatforms.get(0).propBool("running", true), "and starts stopped");
        assertEquals(304, stonePlatforms.get(0).y, "flush with both lips");
        var nearFloor = room.collisions().stream().filter(o -> o.id == 28).findFirst().orElseThrow();
        float lipNear = nearFloor.x + nearFloor.width, lipFar = stonePlatforms.get(0).x + stonePlatforms.get(0).propFloat("offPos", 0) * 32 + stonePlatforms.get(0).width;
        assertEquals(lipFar, stoneLevers.get(0).x, "the lever stands at the far lip, where the platform ends");
        assertEquals(8, stoneLevers.get(0).propFloat("throwReach", 0), "a thrown stone is caught 8 px in front of it, so a throw from the parked platform's end works at every frame rate (D166, D331)");
        assertEquals(lipNear, stonePlatforms.get(0).x, "it hangs over the chasm, its end at the near lip (D331)");
        assertEquals(176, stoneLevers.get(0).x - lipNear, "a 176 px chasm (D331)");
        assertEquals(112, stoneLevers.get(0).x - stonePlatforms.get(0).x - stonePlatforms.get(0).width, "112 px of it beyond the parked platform: wider than the hero's longest jump under the overhang (D166, #714)");
    }

    /** Hints must be readable BEFORE the hero reaches the object they explain (#209). */
    @Test void theMapsHintsLeadTheStoneTheStumpAndTheLever() {
        TutorialRoom room = new TutorialRoom(assets, ROOM);
        assertTrue(room.objectX("Stone") - room.hintStart("forest-0-stone-throw") >= 200, "stone message leads the stone");
        room.assertButts("forest-0-stone-throw", "forest-0-stone-stump");
        room.assertButts("forest-0-stone-stump", "forest-0-stone-exit");
        assertTrue(room.hintEnd("forest-0-stone-stump") >= room.objectX("Stone Room Stump") + 16, "stump message lasts past the stump");
        assertTrue(room.objectX("Stone Room Stump") - room.hintStart("forest-0-stone-stump") >= 160, "stump message leads the stone-room stump");
        room.assertButts("forest-0-stone-exit", "forest-0-stone-across"); // the last one starts at the far lip, where the platform text stops being true
        assertEquals(room.objectX("Lever [65"), room.hintStart("forest-0-stone-across"), "at the lever");
    }
}
