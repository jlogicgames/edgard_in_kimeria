package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The highest row the picture can show (#981, D309): a room of one screen (the forests, 8 px over the view, and every cave of 368 px) shows its floor camera's
 * top and hides the band above it; a tall cave is followed up and down, so its top row is seen. World Y grows downward.
 */
class FallingTrapLayoutSeenTopTest {
    private static final float VIEW = 360;

    @Test void aRoomOfOneScreenHidesTheBandOverTheFloorCamera() {
        Rectangle room = new Rectangle(0, 0, 960, 368);
        assertEquals(8, FallingTrapLayout.floorCameraTop(room, VIEW), 0f);
        assertEquals(8, FallingTrapLayout.seenTop(room, true, VIEW), 0f);
    }

    @Test void aRoomAsHighAsTheViewIsCentred() {
        Rectangle room = new Rectangle(0, 0, 960, 360);
        assertEquals(0, FallingTrapLayout.seenTop(room, true, VIEW), 0f);
    }

    @Test void theSlackOfOneScreenEndsAtSixteenPixels() {
        assertEquals(16, FallingTrapLayout.seenTop(new Rectangle(0, 0, 960, 376), true, VIEW), 0f, "376 px is still one screen: its floor camera");
        assertEquals(0, FallingTrapLayout.seenTop(new Rectangle(0, 0, 960, 377), true, VIEW), 0f, "377 px is tall: its top is seen");
    }

    @Test void aTallCaveShowsItsTopRow() {
        Rectangle room = new Rectangle(0, 0, 960, 544);
        assertEquals(184, FallingTrapLayout.floorCameraTop(room, VIEW), 0f, "the camera at the floor");
        assertEquals(0, FallingTrapLayout.seenTop(room, true, VIEW), 0f, "the camera on the top ledge");
    }

    @Test void aRoomThatIsNotACaveIsNeverTall() {
        Rectangle room = new Rectangle(0, 0, 640, 416);
        assertEquals(56, FallingTrapLayout.seenTop(room, false, VIEW), 0f, "#792: a stone at the top of such a room falls from out of view");
        assertEquals(0, FallingTrapLayout.seenTop(room, true, VIEW), 0f);
    }

    @Test void aTallRoomNotAtTheOriginIsSeenFromItsOwnTop() {
        assertEquals(32, FallingTrapLayout.seenTop(new Rectangle(64, 32, 960, 544), true, VIEW), 0f);
    }

    // ---- the stone's lip in a tall cave (the gate that seenTop alone would leave vacuous) ----

    private static final Rectangle CAVE = new Rectangle(0, 0, 960, 544);

    @Test void theCameraOfAHeroOnALedgeIsItsTargetPlusTheRiseSlack() {
        // feet 352 (ledge B of the burrow cave): the hero's top is 304, the focus may lag 24 x 1.29 below it, the camera lies 200 over the focus
        assertEquals(304 + 24 * 1.29f - 200, FallingTrapLayout.tallCameraTop(CAVE, VIEW, 352), .01f);
        assertEquals(0, FallingTrapLayout.tallCameraTop(CAVE, VIEW, 144), 0f, "on the top ledge: the room's top");
        assertEquals(184, FallingTrapLayout.tallCameraTop(CAVE, VIEW, 480), 0f, "on the floor: the room's bottom");
    }

    @Test void aLipWithinEightPixelsOfThePicturesTopIsSeen() {
        Rectangle zoneOverB = new Rectangle(496, 320, 48, 32);
        assertTrue(FallingTrapLayout.lipInView(CAVE, true, VIEW, 128, zoneOverB), "the step lowered to y 128: 7 px over the picture at worst");
        assertTrue(FallingTrapLayout.lipInView(CAVE, true, VIEW, 144, zoneOverB));
    }

    @Test void aLipFurtherOverThePicturesTopIsRefused() {
        Rectangle zoneOverB = new Rectangle(496, 320, 48, 32);
        assertFalse(FallingTrapLayout.lipInView(CAVE, true, VIEW, 96, zoneOverB), "a stone hung from y 96 over a hero on B warns 39 px over the picture's top");
        assertFalse(FallingTrapLayout.lipInView(CAVE, true, VIEW, 48, new Rectangle(616, 448, 48, 32)), "or from the ceiling over the floor");
    }

    @Test void aRoomThatIsNotATallCaveHasNothingToCheckHere() {
        assertTrue(FallingTrapLayout.lipInView(new Rectangle(0, 0, 640, 368), true, VIEW, 8, new Rectangle(0, 272, 64, 32)));
        assertTrue(FallingTrapLayout.lipInView(CAVE, false, VIEW, 0, new Rectangle(0, 448, 64, 32)));
    }
}
