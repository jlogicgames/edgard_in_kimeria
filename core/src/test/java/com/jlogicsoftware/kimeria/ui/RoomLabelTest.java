package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Align;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.RoomLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The level and room label (#869, D208): its text for a normal, a side and the boss room, taken from the real level, and its box clear of
 * every HUD element. The picture is laid out in logical units (640 x 360) at every picture scale, so the clearance holds from 0.6 to 1.0.
 */
class RoomLabelTest {
    private static final float W = 640, H = 360;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.font = new MetricsFont(FontSizes.LABEL); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    @Test void theTextNamesTheLevelThePlaceAndTheRoom() {
        RoomLabel label = new RoomLabel();
        assertEquals("forest-2 | room 5/13 | forest-roost", label.text("forest-2", 5, 13, false, "forest-roost"));
        assertEquals("forest-2 | side | forest-fork-den", label.text("forest-2", 12, 13, true, "forest-fork-den"), "a side room says side, not a place");
        assertEquals("forest-2 | room 13/13 | forest-boss", label.text("forest-2", 13, 13, false, "forest-boss"));
    }

    @Test void theTextIsRebuiltOnlyWhenTheRoomChanges() {
        RoomLabel label = new RoomLabel();
        String first = label.text("forest-2", 5, 13, false, "forest-roost");
        assertSame(first, label.text("forest-2", 5, 13, false, "forest-roost"), "asking again builds nothing");
        assertNotSame(first, label.text("forest-2", 6, 13, false, "forest-hollow"));
    }

    @Test void theLabelOfTheRealLevelsMatchesTheirRooms() {
        Level level = new Level(harness.assets(), harness.game(), new Player(harness.assets(), harness.game(), 0, 0), "forest-2", () -> new Rectangle());
        RoomLabel label = new RoomLabel();
        assertEquals("forest-2", level.name);
        assertEquals(level.roomLayout.linearCount, level.linearRoomCount());
        assertEquals(1, level.currentRoomNumber());
        assertEquals("forest-2 | room 1/" + level.linearRoomCount() + " | forest-entry",
            label.text(level.name, level.currentRoomNumber(), level.linearRoomCount(), level.inSideRoom(), level.currentRoomName()));
        RoomLayout rooms = level.roomLayout;
        assertEquals("forest-verge", rooms.rooms.get(rooms.linearCount - 1).id(), "the last room of forest-2 is the verge (#952)");
    }

    /**
     * The label is centred at the bottom of the picture (D208). Its box, for the longest label of every room of every level (the maps are read from
     * the level list) in the real font, must lie below the HUD's top rows, the boss bar, the pause button's hit circle and both hint channels'
     * lowest line, and clear of every circle of the touch controls drawn over the picture, in both hands; every character must have a glyph, as the
     * font skips a missing one without a sound. The picture is laid out in logical units, so this holds at every picture scale from 0.6 to 1.0.
     */
    @Test void theBoxOverlapsNoHudElementNorTouchControl() {
        BitmapFont font = new MetricsFont(FontSizes.LABEL);
        GlyphLayout layout = new GlyphLayout();
        float height = font.getLineHeight(), top = Hud.ROOM_LABEL_TOP, bottom = top + height;
        assertTrue(top > Hud.TOP_ROW_BOTTOM && top > BossHud.BOTTOM, "below the HUD's rows and the boss bar: " + top);
        assertTrue(top > TouchControls.PAUSE_Y + TouchControls.PAUSE_HIT_RADIUS, "below the pause button's hit circle");
        assertTrue(top >= H - (HintLayout.BOTTOM_MARGIN - height), "below the lowest line either hint channel can reach (" + (H - (HintLayout.BOTTOM_MARGIN - height)) + ")");
        assertTrue(bottom <= H, "inside the picture: " + bottom);
        float widest = 0;
        String widestText = "";
        for (String map : KimeriaGame.levelNames()) {
            Level level = new Level(harness.assets(), harness.game(), new Player(harness.assets(), harness.game(), 0, 0), map, () -> new Rectangle());
            RoomLayout rooms = level.roomLayout;
            for (int i = 0; i < rooms.rooms.size(); i++) {
                String text = new RoomLabel().text(map, i + 1, rooms.linearCount, rooms.isSide(i), rooms.rooms.get(i).id());
                for (int c = 0; c < text.length(); c++) assertTrue(font.getData().hasGlyph(text.charAt(c)), "'" + text.charAt(c) + "' of " + text + " has no glyph in the baked font");
                layout.setText(font, text, Color.WHITE, 0f, Align.left, false);
                if (layout.width > widest) { widest = layout.width; widestText = text; }
            }
        }
        float left = W / 2f - widest / 2f, right = W / 2f + widest / 2f;
        float[] circles = new float[12];
        for (boolean leftHanded : new boolean[]{false, true}) {
            TouchControls.landscapeCircles(leftHanded, W, circles);
            for (int i = 0; i < circles.length; i += 3) {
                float nearestX = Math.max(left, Math.min(right, circles[i])), nearestY = Math.max(top, Math.min(bottom, circles[i + 1]));
                float dx = circles[i] - nearestX, dy = circles[i + 1] - nearestY;
                assertTrue(dx * dx + dy * dy > circles[i + 2] * circles[i + 2], (leftHanded ? "left-handed" : "right-handed") + ": '" + widestText + "' ["
                    + left + ", " + right + "] x [" + top + ", " + bottom + "] meets the touch circle at (" + circles[i] + ", " + circles[i + 1] + ") radius " + circles[i + 2]);
            }
        }
    }

    /** Every name a scene in a room can have: each healer scene, the paid one and a chapter (#1222). */
    private static List<String> sceneNames() {
        List<HealerDialogue> scenes = List.of(new HealerDialogue(true, true, true, true, false, false, true), HealerDialogue.afterVictory(true),
            HealerDialogue.taleFairy(true), HealerDialogue.taleWitch(true), HealerDialogue.taleFire(true), HealerDialogue.taleDen(true),
            HealerDialogue.taleTablet(true), HealerDialogue.tutorialEnd(true), HealerDialogue.firstDeath(), HealerDialogue.bossRetry(true));
        List<String> names = new ArrayList<>(List.of(RoomLabel.CHAPTER, new HealerDialogue(true, true, true, true, true, false, true).sceneCode()));
        EnumSet<HealerDialogue.Kind> kinds = EnumSet.allOf(HealerDialogue.Kind.class);
        for (HealerDialogue scene : scenes) { names.add(scene.sceneCode()); kinds.remove(scene.kind()); }
        assertTrue(kinds.isEmpty(), "a new kind of scene needs its line here: " + kinds);
        return names;
    }

    @Test void everySceneHasACodeOfItsOwn() {
        List<String> names = sceneNames();
        assertEquals(names.size(), new HashSet<>(names).size(), "no two share one: " + names);
        for (String name : names) assertFalse(name.isBlank());
        assertNotEquals(RoomLabel.OPENING, RoomLabel.ENDING);
        RoomLabel label = new RoomLabel();
        String room = label.text("forest-1", 3, 12, false, "forest-tree"), chapter = label.scene(room, RoomLabel.CHAPTER);
        assertEquals("forest-1 | room 3/12 | forest-tree | chapter", chapter);
        assertSame(chapter, label.scene(room, RoomLabel.CHAPTER), "asking again builds nothing");
        assertEquals(room + " | healer", label.scene(room, "healer"));
    }

    /** The code stands under the book on the black, between the two arrows, for the longest scene name in every room of every level. */
    @Test void theSceneCodeStaysUnderTheBookBetweenItsArrows() {
        BitmapFont font = new MetricsFont(FontSizes.LABEL);
        GlyphLayout layout = new GlyphLayout();
        List<String> codes = new ArrayList<>(List.of(RoomLabel.OPENING, RoomLabel.ENDING));
        for (String map : KimeriaGame.levelNames()) {
            RoomLayout rooms = new Level(harness.assets(), harness.game(), new Player(harness.assets(), harness.game(), 0, 0), map, () -> new Rectangle()).roomLayout;
            for (int i = 0; i < rooms.rooms.size(); i++)
                for (String name : sceneNames())
                    codes.add(new RoomLabel().scene(new RoomLabel().text(map, i + 1, rooms.linearCount, rooms.isSide(i), rooms.rooms.get(i).id()), name));
        }
        assertEquals(codes.size(), new HashSet<>(codes).size(), "no two scenes share a code");
        for (String code : codes) {
            for (int c = 0; c < code.length(); c++) assertTrue(font.getData().hasGlyph(code.charAt(c)), code);
            layout.setText(font, code, Color.WHITE, 0f, Align.left, false);
            assertTrue(W / 2f - layout.width / 2f > BookNav.BACK_X + BookNav.ARROW_WIDTH && W / 2f + layout.width / 2f < BookNav.NEXT_X, code + ": " + layout.width);
        }
        assertTrue(Hud.ROOM_LABEL_TOP >= IntroBook.LEAF_TOP + IntroBook.LEAF_HEIGHT, "under the leaves");
        assertTrue(Hud.ROOM_LABEL_TOP >= BookCover.Y + BookCover.HEIGHT, "under the closed book");
    }

    @Test void theLabelIsTheFaceAtItsOwnSize() {
        assertEquals(FontSizes.TEXT, FontSizes.LABEL, "D185: the 12 px face, never a size the glyph floor does not cover");
    }
}
