package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroArt;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The hero's 80x64 frames (#706, D168): drawn at (x - 16, y - 16) from the unchanged 48x48 box, so the drawn feet stand
 * exactly on the floor line (world Y grows down: the frame's bottom is the box bottom), each facing draws its own sheet
 * (the left one the right one mirrored), and a ladder plays a separate up, down and hold clip. Every check here reads the
 * shipped PNGs.
 */
class HeroFrameTest {
    private static final float LADDER_ROOM_X = RoomEdge.x("forest-0", "forest-0-ladder");
    /**
     * Rows of hero-right/left.png: idle, run, jump, fall, attack, hit, disappear, then drawn over them: carry idle, carry
     * run, carry jump, carry fall, throw, land, pull.
     */
    private static final int[] FACING_FRAMES = {11, 8, 4, 4, 6, 2, 4, 11, 8, 4, 4, 3, 1, 3};
    private static final int RUN_ROW = 1, JUMP_ROW = 2, FALL_ROW = 3;
    private static final int CARRY_IDLE_ROW = 7, CARRY_RUN_ROW = 8, CARRY_JUMP_ROW = 9, CARRY_FALL_ROW = 10, THROW_ROW = 11,
        LAND_ROW = 12, PULL_ROW = 13;
    private static final int[] LABEL_POSE_ROWS = {0, RUN_ROW, CARRY_IDLE_ROW, CARRY_RUN_ROW}; // the label can show over these
    /** D168: the run's flight frames, both feet off the floor (by 8, 2, 4 and 1 px), as Hero Knight 2 draws its run. */
    private static final Set<Integer> RUN_FLIGHT = Set.of(1, 2, 5, 6);
    private static final int[] LADDER_FRAMES = {4, 4, 1};        // up, down, hold
    private static final int LADDER_UP_ROW = 0, LADDER_DOWN_ROW = 1, LADDER_HOLD_ROW = 2;
    private static final int LAST_ROW = 63;
    /** D168: standing and running poses are at most 40 px tall (frame row 24 and lower), 22 px under the label's bottom. */
    private static final int STANDING_TOP_ROW = 24;
    /** D168: a ladder's high fist reaches frame row 18, 16 px under the label's bottom (22 before). */
    private static final int LADDER_TOP_ROW = 18;
    private static final int STONE_ID = 9001, SKIN = 0xc27a45, BRACER = 0x7a4a26;
    private static final float STONE_DROP = 12, DROP = 80;
    private static final float FLOOR = 304, LADDER_X = LADDER_ROOM_X + 768, LADDER_CENTRE = LADDER_X + 8, STEP_X = 2;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final Set<Integer> held = harness.held, pressed = harness.pressed;
    private final HeroArt art = new HeroArt();
    private final GridPoint2 cell = new GridPoint2();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    private void frame(Level level) { level.update(HeadlessLevelHarness.STEP); pressed.clear(); }

    @Test void everyGroundedAndLadderFrameStandsOnItsLastRowAndLabelPosesStayLow() {
        for (SpriteSheets.Sheet sheet : new SpriteSheets.Sheet[]{SpriteSheets.HERO_RIGHT, SpriteSheets.HERO_LEFT})
            for (int row = 0; row < FACING_FRAMES.length; row++)
                for (int column = 0; column < FACING_FRAMES[row]; column++) {
                    String where = sheet.path() + " row " + row + " column " + column;
                    assertTrue(HeroArt.top(sheet, column, row) >= 0, where + " is empty");
                    boolean airborne = row == JUMP_ROW || row == FALL_ROW || row == CARRY_JUMP_ROW || row == CARRY_FALL_ROW
                        || ((row == RUN_ROW || row == CARRY_RUN_ROW) && RUN_FLIGHT.contains(column));
                    if (!airborne)
                        assertEquals(LAST_ROW, HeroArt.bottom(sheet, column, row), where + ": the feet must be on the frame's last row");
                }
        for (SpriteSheets.Sheet sheet : new SpriteSheets.Sheet[]{SpriteSheets.HERO_RIGHT, SpriteSheets.HERO_LEFT})
            for (int row : LABEL_POSE_ROWS)
                for (int column = 0; column < FACING_FRAMES[row]; column++)
                    assertTrue(HeroArt.top(sheet, column, row) >= STANDING_TOP_ROW,
                        sheet.path() + " row " + row + " column " + column + " is taller than 40 px: top row " + HeroArt.top(sheet, column, row));
        for (int row = 0; row < LADDER_FRAMES.length; row++)
            for (int column = 0; column < LADDER_FRAMES[row]; column++) {
                assertEquals(LAST_ROW, HeroArt.bottom(SpriteSheets.HERO_LADDER, column, row), "ladder row " + row + " column " + column);
                assertTrue(HeroArt.top(SpriteSheets.HERO_LADDER, column, row) >= LADDER_TOP_ROW, "ladder row " + row + " column " + column);
            }
    }

    /** D168: the left sheet is the right one mirrored about the body axis, cell by cell. */
    @Test void theLeftSheetIsTheRightOneMirrored() {
        var right = HeroArt.sheet(SpriteSheets.HERO_RIGHT);
        var left = HeroArt.sheet(SpriteSheets.HERO_LEFT);
        int width = SpriteSheets.HERO_RIGHT.width();
        assertEquals(right.getWidth(), left.getWidth());
        assertEquals(right.getHeight(), left.getHeight());
        for (int y = 0; y < right.getHeight(); y++)
            for (int x = 0; x < right.getWidth(); x++) {
                int cell = x / width * width, mirror = cell + width - 1 - (x - cell);
                assertEquals(right.getRGB(x, y), left.getRGB(mirror, y), "pixel " + x + "," + y);
            }
    }

    @Test void theFrameIsDrawnAtMinusSixteenMinusSixteenFromTheBoxAndItsBottomIsTheFloorLine() {
        Level level = harness.roomOf("forest-0", 1);
        Player hero = level.player;
        for (int i = 0; i < 30; i++) frame(level);
        Rectangle body = hero.hitboxBounds();
        assertEquals(hero.position.x - 16, hero.frameX(), 1e-4, "frame x");
        assertEquals(hero.position.y - 16, hero.frameY(), 1e-4, "frame y: 16 px above the box top (Y grows down)");
        assertEquals(body.y + body.height, hero.frameY() + Player.FRAME_HEIGHT, 1e-4, "frame bottom = hitbox bottom");
        assertEquals(body.x + body.width / 2, hero.frameX() + Player.FRAME_PIVOT_X, 1e-4, "frame axis = body centre");
    }

    /** Standing, running both ways, turning and attacking on the floor: every frame's lowest drawn pixel touches the floor line. */
    @Test void theDrawnFeetMeetTheFloorWhileStandingRunningTurningAndAttacking() {
        Level level = harness.roomOf("forest-0", 1);
        level.objects.removeIf(ThornTrap.class::isInstance);
        Player hero = level.player;
        int checked = 0;
        boolean sawRight = false, sawLeft = false;
        int[][] script = {{0, 20}, {Input.Keys.D, 60}, {Input.Keys.A, 60}, {Input.Keys.D, 8}, {0, 10}};
        for (int[] step : script)
            for (int i = 0; i < step[1]; i++) {
                held.clear();
                if (step[0] != 0) held.add(step[0]);
                frame(level);
                checked += checkFeet(hero);
                sawRight |= hero.currentSheet() == SpriteSheets.HERO_RIGHT;
                sawLeft |= hero.currentSheet() == SpriteSheets.HERO_LEFT;
            }
        for (boolean right : new boolean[]{true, false}) {
            held.clear(); held.add(right ? Input.Keys.D : Input.Keys.A); frame(level);
            held.clear(); held.add(Input.Keys.K); pressed.add(Input.Keys.K); frame(level);
            held.clear();
            for (int i = 0; i < 50; i++) { frame(level); checked += checkFeet(hero); }
            assertSame(right ? SpriteSheets.HERO_RIGHT : SpriteSheets.HERO_LEFT, hero.currentSheet(), "the facing picks the sheet");
        }
        assertTrue(sawRight && sawLeft, "both facings drawn");
        // the run's flight frames (half its frames, D168) have both feet off the floor and are not counted
        assertTrue(checked > 180, "grounded frames measured: " + checked);
    }

    private int checkFeet(Player hero) {
        if (!hero.isOnGround()) return 0;
        hero.currentCell(cell);
        if ((cell.y == RUN_ROW || cell.y == CARRY_RUN_ROW) && RUN_FLIGHT.contains(cell.x)) return 0; // both feet off the floor
        Rectangle body = hero.hitboxBounds();
        float feet = body.y + body.height;
        assertEquals(FLOOR, feet, 1e-3, "standing on the room floor");
        hero.currentCell(cell);
        assertEquals(feet, art.drawnBottom(hero), 1e-3, hero.getState() + " cell " + cell + " in " + hero.currentSheet().path()
            + ": the drawn feet must touch the floor line");
        return 1;
    }

    private Carryable stoneAtTheHerosFeet(Level level) {
        Player hero = level.player;
        Carryable stone = harness.carryable(level, STONE_ID, Carryable.Kind.STONE, hero.hitboxBounds().x, FLOOR - STONE_DROP);
        level.objects.add(stone);
        for (int i = 0; i < 5; i++) frame(level);
        held.clear(); frame(level); held.add(Input.Keys.W); frame(level); // Up alone interacts (D126)
        held.clear(); frame(level);
        assertSame(stone, hero.carriedObject(), "picked up");
        return stone;
    }

    /** Carrying draws the carry clips (the object in the free hand) standing and running, feet on the floor; a throw plays its clip, then idle again. */
    @Test void carryingDrawsTheCarryClipsAndAThrowPlaysItsClip() {
        Level level = harness.roomOf("forest-0", 1);
        level.objects.removeIf(ThornTrap.class::isInstance);
        Player hero = level.player;
        for (int i = 0; i < 30; i++) frame(level);
        stoneAtTheHerosFeet(level);
        int carryIdle = 0, carryRun = 0;
        for (int i = 0; i < 20; i++) { frame(level); checkFeet(hero); carryIdle += row(hero) == CARRY_IDLE_ROW ? 1 : 0; }
        for (int key : new int[]{Input.Keys.D, Input.Keys.A})
            for (int i = 0; i < 30; i++) { held.clear(); held.add(key); frame(level); checkFeet(hero); carryRun += row(hero) == CARRY_RUN_ROW ? 1 : 0; }
        held.clear();
        assertEquals(20, carryIdle, "carry idle while standing");
        assertTrue(carryRun > 50, "carry run while running: " + carryRun);
        for (int i = 0; i < 10; i++) frame(level);
        held.add(Input.Keys.L); pressed.add(Input.Keys.L); frame(level); held.clear();
        assertNull(hero.carriedObject(), "thrown");
        int throwing = 0;
        for (int i = 0; i < 30; i++) { if (row(hero) == THROW_ROW) throwing++; frame(level); checkFeet(hero); }
        assertTrue(throwing >= 17 && throwing <= 18, "the throw lasts 0.3 s: " + throwing + " frames");
        assertEquals(0, row(hero), "back to idle with the sword in hand");
    }

    /**
     * D168: carrying, the jump and the fall draw their carry clips, and in both facings, standing, running, airborne and
     * swinging the sword, the grip is a drawn pixel of the free fist (leather), or of the chest while the lunge hides it.
     */
    @Test void theCarriedObjectIsHeldInTheFreeHandAlsoAirborneAndDuringAnAttack() {
        Level level = harness.roomOf("forest-0", 1);
        level.objects.removeIf(ThornTrap.class::isInstance);
        Player hero = level.player;
        for (int i = 0; i < 30; i++) frame(level);
        stoneAtTheHerosFeet(level);
        Vector2 grip = new Vector2();
        int carryAir = 0, gripped = 0, attacking = 0;
        int[][] script = {{0, 15}, {Input.Keys.D, 20}, {Input.Keys.J, 1}, {Input.Keys.D, 50}, {Input.Keys.A, 20}, {0, 30}};
        for (int[] step : script)
            for (int i = 0; i < step[1]; i++) {
                held.clear();
                if (step[0] != 0) held.add(step[0]);
                if (step[0] == Input.Keys.J) pressed.add(Input.Keys.J);
                frame(level);
                if (row(hero) == CARRY_JUMP_ROW || row(hero) == CARRY_FALL_ROW) carryAir++;
                gripped += checkGrip(hero, grip);
            }
        for (boolean right : new boolean[]{true, false}) {
            held.clear(); held.add(right ? Input.Keys.D : Input.Keys.A); frame(level);
            held.clear(); held.add(Input.Keys.K); pressed.add(Input.Keys.K); frame(level);
            held.clear();
            for (int i = 0; i < 45; i++) { frame(level); attacking += hero.getState() == Player.State.ATTACKING ? 1 : 0; gripped += checkGrip(hero, grip); }
        }
        assertSame(level.objects.stream().filter(Carryable.class::isInstance).findFirst().orElseThrow(), hero.carriedObject(), "still carried");
        assertTrue(carryAir > 20, "carry jump and fall drawn: " + carryAir);
        // Each swing is drawn on every frame of its 0.5 s (D169); the loop starts after the press frame.
        assertEquals(2 * (Math.round(Player.ATTACK_SECONDS * 60) - 1), attacking, "swung while carrying");
        assertTrue(gripped > 200, "grips checked: " + gripped);
    }

    private static final Set<Integer> FIST = Set.of(BRACER, 0x4e2c16), CHEST = Set.of(SKIN, 0xe6a86c, 0x8c4f2b);

    private int checkGrip(Player hero, Vector2 grip) {
        if (hero.carriedObject() == null || hero.onLadder()) return 0;
        hero.heldObjectGrip(grip);
        hero.currentCell(cell);
        int px = (int) (grip.x - hero.frameX()), py = (int) (grip.y - hero.frameY());
        int rgb = HeroArt.sheet(hero.currentSheet()).getRGB(cell.x * Player.FRAME_WIDTH + px, cell.y * Player.FRAME_HEIGHT + py);
        boolean lunge = hero.getState() == Player.State.ATTACKING && cell.x >= 4;
        assertTrue((lunge ? CHEST : FIST).contains(rgb & 0xffffff), hero.getState() + " cell " + cell + (hero.facingRight ? " right" : " left")
            + ": the grip " + px + "," + py + " is " + Integer.toHexString(rgb));
        return 1;
    }

    /** A dusty landing plays the squat for 0.1 s, the drawn feet on the floor line. */
    @Test void aDustyLandingPlaysTheSquat() {
        Level level = harness.roomOf("forest-0", 1);
        level.objects.removeIf(ThornTrap.class::isInstance);
        Player hero = level.player;
        for (int i = 0; i < 30; i++) frame(level);
        hero.position.y -= DROP;
        int squat = 0;
        for (int i = 0; i < 90; i++) {
            frame(level);
            if (row(hero) == LAND_ROW) { squat++; checkFeet(hero); }
        }
        assertTrue(squat >= 5 && squat <= 6, "the squat lasts 0.1 s: " + squat + " frames");
    }

    /** #341: every pull frame in both facings draws from the pull row, tug and land stand on the floor line, and the wrist is a drawn arm pixel. */
    @Test void pullFramesAndTheirWristPixels() {
        Level level = harness.roomOf("forest-0", 1);
        Player hero = level.player;
        for (int i = 0; i < 30; i++) frame(level);
        Vector2 wrist = new Vector2();
        for (boolean right : new boolean[]{true, false})
            for (int pull = 0; pull < Player.PULL_FRAMES; pull++) {
                hero.facingRight = right;
                hero.showPull(pull);
                hero.currentCell(cell);
                assertEquals(PULL_ROW, cell.y);
                assertEquals(pull, cell.x);
                if (pull != Player.PULL_LIFT) assertEquals(FLOOR, art.drawnBottom(hero), 1e-3, "pull " + pull + " stands on the floor line");
                hero.pullWrist(pull, wrist);
                int px = (int) (wrist.x - hero.frameX()), py = (int) (wrist.y - hero.frameY());
                int argb = HeroArt.sheet(hero.currentSheet()).getRGB(cell.x * Player.FRAME_WIDTH + px, cell.y * Player.FRAME_HEIGHT + py);
                assertEquals(0xff, argb >>> 24, "pull " + pull + (right ? " right" : " left") + ": the wrist " + px + "," + py + " is not drawn");
                assertTrue((argb & 0xffffff) == SKIN || (argb & 0xffffff) == BRACER, "the wrist is the arm's skin or its bracer");
            }
        hero.showPull(Player.NO_PULL);
        hero.currentCell(cell);
        assertNotEquals(PULL_ROW, cell.y);
    }

    private int row(Player hero) { hero.currentCell(cell); return cell.y; }

    /** Up, holding still and down use three clips of the back view; the drawn feet stay on the hitbox bottom on the rungs. */
    @Test void aLadderPlaysUpHoldAndDownAsSeparateClips() {
        Level level = harness.roomOf("forest-0", 1);
        level.objects.removeIf(ThornTrap.class::isInstance);
        if (!level.ground.ladders.get(0).isLowered()) level.ground.ladders.get(0).performAction();
        for (int i = 0; i < 120; i++) frame(level);
        Player hero = level.player;
        hero.position.set(LADDER_CENTRE - HeroBody.CENTRE, FLOOR - 48);
        for (int i = 0; i < 5; i++) frame(level);
        int up = 0, hold = 0, down = 0;
        for (int i = 0; i < 40; i++) { held.clear(); held.add(Input.Keys.W); frame(level); up += ladderRow(hero, LADDER_UP_ROW); }
        for (int i = 0; i < 20; i++) { held.clear(); frame(level); hold += ladderRow(hero, LADDER_HOLD_ROW); }
        for (int i = 0; i < 20; i++) { held.clear(); held.add(Input.Keys.S); frame(level); down += ladderRow(hero, LADDER_DOWN_ROW); }
        assertTrue(up > 20 && hold == 20 && down == 20, "up " + up + " hold " + hold + " down " + down);
        assertTrue(Math.abs(hero.position.x + HeroBody.CENTRE - LADDER_CENTRE) < STEP_X, "on the ladder's axis");
    }

    private int ladderRow(Player hero, int expectedRow) {
        if (!hero.onLadder()) return 0;
        assertSame(SpriteSheets.HERO_LADDER, hero.currentSheet());
        hero.currentCell(cell);
        assertEquals(expectedRow, cell.y, "ladder clip");
        Rectangle body = hero.hitboxBounds();
        assertEquals(body.y + body.height, art.drawnBottom(hero), 1e-3, "feet on the rung line");
        return 1;
    }
}
