package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #995, {@code docs/WOLF_DENS.md}: a den's pit drops the hero into the den's cave from its top edge with the speed he had, onto a ledge under a shaft he cannot climb; a death there
 * sets him on the ledge at once; both ways out put him on the floor behind the pit; the den's way back opens after its own count of deaths. The fixture {@code den-test}: a host room
 * with a 48 px pit at x 480 and the cave {@code den} (shaft x 200 to 300 over a ledge whose top is y 240, {@code returnAfterDeaths} 3).
 */
class DenDropTest {
    private static final String MAP = "den-test";
    private static final float STEP = HeadlessLevelHarness.STEP;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }
    private static RoomLayout.Decoy den(Level level) { return level.roomLayout.decoyIn(0); }
    private static Rectangle body(Level level) { return level.player.hitboxBoundsInto(new Rectangle()); }

    private static void run(Level level, float seconds) { for (float t = 0; t < seconds; t += STEP) level.update(STEP); }

    private static void stand(Level level, Rectangle r) {
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    /** The hero over the pit's middle, a little above the floor line, moving as given. */
    private static void overPit(Level level, float vx, float vy) {
        level.player.position.set(den(level).rect().x + 24 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, 320);
        level.player.velocity.set(vx, vy);
    }

    /** Falls until the game would take him in (the frame his feet pass the lower edge). */
    private static void fallToTheEdge(Level level) {
        for (int i = 0; i < 600 && !level.denDropDue(); i++) level.update(STEP);
        assertTrue(level.denDropDue(), "the hero fell out of the room through the pit");
    }

    private Level dropped(float vx) {
        Level level = h.roomOf(MAP, 0);
        overPit(level, vx, 0);
        fallToTheEdge(level);
        level.dropIntoDen(fresh());
        return level;
    }

    @Test void theLayoutReadsTheDenAndItsShaft() {
        Level level = h.roomOf(MAP, 0);
        RoomLayout.Decoy den = den(level);
        assertTrue(den.den());
        assertEquals(3, den.deaths());
        assertEquals(200, den.shaft().x, 0.01f);
        assertEquals(100, den.shaft().width, 0.01f);
        assertEquals(240, den.shaft().height, 0.01f, "from the room's top edge down to the ledge");
        assertFalse(level.atDecoy() || level.atDoor(), "the pit is no door");
        stand(level, den.rect());
        assertFalse(level.atDecoy(), "standing in the pit's rectangle takes nobody into a portal");
        assertFalse(level.decoyPortal().placed(), "no red portal on a den");
        assertTrue(level.denPitPlaced(), "the pit's picture is placed from the first frame");
    }

    @Test void feetPastTheLowerEdgeInsideThePitDropIntoTheDenAndAnyOtherDie() {
        Level level = h.roomOf(MAP, 0);
        overPit(level, 0, 0);
        fallToTheEdge(level);
        assertFalse(level.player.isGotHit(), "the pit does not kill");
        Level other = h.roomOf(MAP, 0);
        other.player.position.set(600, 360);
        run(other, .1f);
        assertFalse(other.denDropDue(), "the floor beyond the pit is not a den");
        assertTrue(other.player.isGotHit(), "a fall elsewhere is a death as before (D3)");
    }

    @Test void theFallCarriesTheSpeedAndEntersFromTheTopEdgeOverTheShaft() {
        Level level = h.roomOf(MAP, 0);
        overPit(level, 0, 0);
        level.player.position.x += 6; // off the pit's middle by 6 px: the den keeps the offset
        fallToTheEdge(level);
        float vx = level.player.velocity.x, vy = level.player.velocity.y;
        assertTrue(vy > 0, "falling");
        level.dropIntoDen(fresh());
        assertTrue(level.inSideRoom());
        assertEquals("den", level.currentRoomName());
        assertEquals(vx, level.player.velocity.x, 0.001f, "the same sideways motion");
        assertEquals(vy, level.player.velocity.y, 0.001f, "the same speed down: a fall, never a stop and a start");
        Rectangle b = body(level);
        assertEquals(0, b.y, 0.01f, "his body enters at the den's top edge");
        assertEquals(250 + 6, b.x + b.width / 2, 0.01f, "over the shaft's middle, moved by what he was off the pit's");
        assertFalse(level.roomRipple().heroUnseen(), "no portal oval, no ripple: he is seen at once");
        assertTrue(den(level).shaft().contains(b.x + b.width / 2, 10));
    }

    @Test void heLandsOnTheLedgeAndTheShaftHoldsHimIn() {
        Level level = dropped(0);
        run(level, 3);
        Rectangle b = body(level);
        assertEquals(240, b.y + b.height, 0.01f, "on the ledge under the shaft");
        assertTrue(level.player.isOnGround() || level.player.velocity.y == 0, "standing");
        float top = b.y;
        level.player.velocity.y = -Player.JUMP_SPEED; // a jump from the ledge
        float highest = b.y;
        for (int i = 0; i < 120; i++) { level.update(STEP); highest = Math.min(highest, body(level).y); }
        assertTrue(highest > 48, "the best jump is " + (top - highest) + " px: it does not reach the ceiling's line, so the shaft is no way out (highest body top y " + highest + ")");
        assertFalse(level.player.isGotHit());
    }

    @Test void aDeathInTheDenSetsHimOnTheLedgeAtOnceWithNoSecondFall() {
        Level level = dropped(30);
        run(level, 2);
        level.playerDied();
        level.resetCurrentRoom(fresh());
        assertEquals("den", level.currentRoomName());
        assertFalse(level.denDropDue());
        Rectangle b = body(level);
        assertEquals(240, b.y + b.height, 0.01f, "on the landing ledge");
        assertEquals(248, b.x + b.width / 2, 0.01f, "at the den's start");
        assertEquals(0, level.player.velocity.y, 0.001f);
        run(level, 1);
        assertEquals(240, body(level).y + body(level).height, 0.01f, "he stays there: no fall");
        assertTrue(level.inSideRoom());
    }

    @Test void thePortalAtTheFarEndPutsHimOnTheFloorBehindThePit() {
        Level level = dropped(0);
        stand(level, level.roomLayout.rooms.get(level.roomLayout.linearCount).exit());
        assertTrue(level.atRoomExit());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertFalse(level.inSideRoom());
        assertBehindThePit(level);
    }

    @Test void theReturnPortalOpensAfterTheDensOwnCountAndLeadsTheSameWay() {
        Level level = dropped(0);
        assertEquals(3, den(level).deaths());
        for (int i = 0; i < 2; i++) { level.playerDied(); level.resetCurrentRoom(fresh()); }
        assertFalse(level.sideRoomReturn().due(), "two deaths: not yet");
        level.playerDied(); level.resetCurrentRoom(fresh());
        assertTrue(level.sideRoomReturn().due(), "the third death of the den's count of 3");
        run(level, PortalFxSeconds());
        assertTrue(level.returnPortalLive());
        stand(level, den(level).back());
        assertTrue(level.atReturnPortal());
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertFalse(level.inSideRoom());
        assertBehindThePit(level);
    }

    private static float PortalFxSeconds() { return com.jlogicsoftware.kimeria.effects.PortalFx.GROW_SECONDS + .5f; }

    @Test void aCaveWithoutTheCountKeepsFifteen() {
        assertEquals(SideRoomReturn.DEATHS, new RoomLayout.Decoy("x", new Rectangle(), new com.badlogic.gdx.math.Vector2(), 0, 1, new Rectangle()).deaths());
        assertFalse(new RoomLayout.Decoy("x", new Rectangle(), new com.badlogic.gdx.math.Vector2(), 0, 1, new Rectangle()).den());
    }

    private void assertBehindThePit(Level level) {
        Rectangle b = body(level);
        assertTrue(b.x >= den(level).rect().x + den(level).rect().width, "his body is on the far side of the pit, never back before it: x " + b.x);
        assertEquals(304, b.y + b.height, 0.01f, "on the floor");
        run(level, 1);
        assertFalse(level.denDropDue(), "he does not fall in again");
        assertFalse(level.player.isGotHit());
    }

    // ---- the review's fixes: the picture's clip, a lethal overlap at the edge, a long frame, the real dens' shafts ----

    private static final String[][] REAL = {{"forest-3", "forest-teeth", "forest-teeth-den"}, {"forest-4", "forest-midges", "forest-midges-den"}};

    @Test void thePictureStartsAtTheFloorTopOnEachSideOfTheFixtureAndOfBothRealPits() {
        Level fixture = h.roomOf(MAP, 0);
        assertEquals(304, fixture.denPitLeftTop(), 0.01f, "the fixture's floors are level with the rectangle");
        assertEquals(304, fixture.denPitRightTop(), 0.01f);
        float[][] floors = {{304, 304}, {320, 336}};   // the floor tops beside each pit, read off the maps: forest-teeth level, forest-midges 320 left and 336 right
        for (int i = 0; i < REAL.length; i++) {
            Level level = h.room(REAL[i][0], REAL[i][1]);
            RoomLayout.Decoy pit = level.roomLayout.decoyNamed(REAL[i][2]);
            assertEquals(304, pit.rect().y, 0.01f, REAL[i][1] + ": the rectangle's top");
            assertTrue(level.denPitPlaced(), REAL[i][1]);
            assertEquals(floors[i][0], level.denPitLeftTop(), 0.01f, REAL[i][1] + ": the left half starts at its floor, not in the air above the lip");
            assertEquals(floors[i][1], level.denPitRightTop(), 0.01f, REAL[i][1] + ": the right half starts at its floor");
            assertTrue(level.denPitLeftTop() >= pit.rect().y && level.denPitRightTop() >= pit.rect().y);
            assertTrue(level.denPitLeftTop() < pit.rect().y + pit.rect().height && level.denPitRightTop() < pit.rect().y + pit.rect().height, "something of the picture is left to draw");
        }
    }

    @Test void aLethalOverlapAtThePitEdgeStandsAndNoDropFollows() {
        Level level = h.roomOf(MAP, 0);
        Rectangle room = level.ground.bounds();
        level.objects.add(new LethalAtTheEdge(room.y + room.height));
        overPit(level, 0, 0);
        for (int i = 0; i < 600 && !level.player.isGotHit(); i++) level.update(STEP);
        assertTrue(level.player.isGotHit(), "the lethal touch at the pit's edge kills");
        assertFalse(level.denDropDue(), "a lethal overlap beats the pit, as it beats a door: no drop in the same frame");
        run(level, 1);
        assertFalse(level.denDropDue(), "and none after");
    }

    /** Lethal exactly where the pit takes the hero in: his feet past the room's lower edge. */
    private record LethalAtTheEdge(float edge) implements WorldObject, LethalHazard {
        @Override public void update(float dt) { }
        @Override public boolean lethalTo(Rectangle body) { return body.y + body.height > edge; }
        @Override public boolean everLethalIn(Rectangle area) { return false; }
        @Override public void lethalZones(Zones out) { }
    }

    @Test void aLongFrameStillTakesHimInThroughThePit() {
        Level level = h.roomOf(MAP, 0);
        overPit(level, 0, 0);
        for (int i = 0; i < 60 && !level.denDropDue() && !level.player.isGotHit(); i++) level.update(.05f);
        assertTrue(level.denDropDue(), "a 0.05 s frame carries him past the lower edge in one step, and the pit still takes him in");
        assertFalse(level.player.isGotHit(), "the deadline guard of the hero lets him pass");
        level.dropIntoDen(fresh());
        assertEquals("den", level.currentRoomName());
    }

    @Test void inBothRealDensAFullJumpFromTheLandingLedgeStaysFarBelowTheCeiling() {
        for (String[] real : REAL) {
            Level level = h.room(real[0], real[1]);
            RoomTraces.enterSide(level, h, level.roomLayout.decoyNamed(real[2]));
            assertEquals(real[2], level.currentRoomName());
            Rectangle b = body(level);
            float ledge = b.y + b.height, highest = b.y;
            level.player.velocity.y = -Player.JUMP_SPEED;
            for (int i = 0; i < 120; i++) { level.update(STEP); highest = Math.min(highest, body(level).y); }
            assertFalse(level.player.isGotHit(), real[2]);
            float ceiling = 48;   // the cave-ceiling block's underside
            assertTrue(highest >= ceiling + 32, real[2] + ": his head reaches y " + highest + " from a ledge at y " + ledge + " (a jump of " + (ledge - b.height - highest) + " px): too near the ceiling's line at y " + ceiling + " to be sure the shaft is no way out");
        }
    }

    @Test void aBrokenDenFailsToLoad() {
        for (String bad : new String[]{"den-narrow-pit-test", "den-return-before-test", "den-narrow-shaft-test", "den-short-ledge-test"})
            assertThrows(RuntimeException.class, () -> h.roomOf(bad, 0), bad);
    }
}
