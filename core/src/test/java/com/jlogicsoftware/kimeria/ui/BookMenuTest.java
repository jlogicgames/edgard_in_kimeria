package com.jlogicsoftware.kimeria.ui;

import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #903, D217: the menus written on the book. One arms and an ink line mark the chosen row; keyboard, mouse and touch work as on
 * the buttons they replace, over a hit area no smaller than theirs; the closed book of the web start screen opens on a press;
 * a leaf turns for {@link BookPage#TURN_SECONDS}.
 */
class BookMenuTest {
    private static final float ROW_H = BookPage.ROW_H, TOP = 100f;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final TextureRegion[] armsFrames = new TextureRegion[KimeriaArms.FRAME_COUNT];
    private final TextureRegion line = new TextureRegion();
    private final List<String> runs = new ArrayList<>();
    private Assets assets;
    private Overlay overlay;
    private Menu menu;
    private int hovers, activations;

    @BeforeEach void setUp() {
        harness.setUp();
        for (int i = 0; i < armsFrames.length; i++) armsFrames[i] = new TextureRegion();
        assets = new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                if (path.equals(KimeriaArms.ART)) return armsFrames[(int) x / KimeriaArms.WIDTH];
                return path.equals(BookPage.INK_LINE) ? line : new TextureRegion();
            }
        };
        overlay = new Overlay(assets, 640, 360, new KimeriaArms(assets));
        menu = new Menu(null, null, List.of(new MenuItem("Continue", () -> runs.add("continue")),
            new MenuItem(() -> "Hidden", () -> runs.add("hidden"), () -> false),
            new MenuItem(new ValueLabel(() -> "Sound", () -> "On"), () -> runs.add("sound")),
            new MenuItem("Back", () -> runs.add("row back"))), () -> runs.add("back"));
    }

    @AfterEach void tearDown() { Shaders.dispose(); harness.restoreGlobals(); }

    private NoopBatch frame(Vector2 mouse, boolean click, boolean confirm, boolean back) {
        NoopBatch batch = new NoopBatch();
        batch.record(4);
        overlay.beginFrame();
        overlay.pageRows(batch, menu, BookPage.RIGHT, TOP, ROW_H, mouse, click, confirm, back, () -> hovers++, () -> activations++);
        overlay.flushText(batch);
        return batch;
    }

    @Test void anUnreadRowCarriesThePageAfterItsWords() {
        MenuItem tale = new MenuItem(() -> "Tale", () -> { }, () -> true, () -> true);
        menu = new Menu(null, null, List.of(tale, new MenuItem("Back", () -> { })), null);
        NoopBatch batch = frame(null, false, false, false);
        assertEquals(3, batch.drawnCount(), "the page, the arms and the line");
        assertEquals(BookPage.RIGHT + BookPage.ROW_INDENT + overlay.newMarkRight(tale) - Overlay.NEW_MARK_SIZE, batch.drawnX(0));
        assertEquals(Overlay.NEW_MARK_SIZE, batch.drawnHeight(0));
        assertTrue(batch.drawnY(0) >= TOP && batch.drawnY(0) + Overlay.NEW_MARK_SIZE <= TOP + ROW_H, "inside its row");
    }

    @Test void oneArmsLeftOfTheChosenRowAndAnInkLineUnderIt() {
        NoopBatch batch = frame(null, false, false, false);
        assertEquals(2, batch.drawnCount(), "the arms and the line, nothing else");
        assertSame(armsFrames[KimeriaArms.LIT], batch.drawnRegion(0));
        assertEquals(BookPage.RIGHT, batch.drawnX(0));
        assertTrue(batch.drawnY(0) >= TOP && batch.drawnY(0) + batch.drawnHeight(0) <= TOP + ROW_H, "inside its row");
        assertSame(line, batch.drawnRegion(1));
        assertEquals(BookPage.RIGHT + BookPage.ROW_INDENT, batch.drawnX(1));
        assertEquals(BookPage.underlineY(TOP, ROW_H, 1), batch.drawnY(1));
        assertEquals(BookPage.ROW_UNDERLINE, batch.drawnHeight(1));
        assertTrue(batch.drawnWidth(1) < BookPage.ROW_TEXT_W, "a plain row is underlined as far as its word");
        menu.moveSelection(1);
        batch = frame(null, false, false, false);
        assertTrue(batch.drawnY(0) >= TOP + ROW_H, "the hidden item takes no row: the next one is second");
        assertEquals(BookPage.ROW_TEXT_W, batch.drawnWidth(1), "a setting is underlined from its name to its value");
    }

    @Test void aMovedPointerSelectsARowAnywhereAcrossItsLeafAndAClickRunsIt() {
        frame(new Vector2(10, 10), false, false, false);
        float edge = IntroBook.SPINE_X + IntroBook.LEAF_WIDTH - 1;
        frame(new Vector2(edge, TOP + ROW_H + 1), false, false, false);
        assertEquals(2, menu.selected);
        assertEquals(1, hovers);
        float back = TOP + ROW_H + BookPage.rowHeight(ROW_H, 2) + BookPage.SETTING_GAP; // a setting: two lines and the blank under it
        frame(new Vector2(IntroBook.SPINE_X, back + 1), true, false, false);
        assertEquals(List.of("row back"), runs);
        assertEquals(1, activations);
        runs.clear();
        frame(new Vector2(IntroBook.SPINE_X - 1, TOP + 1), true, false, false);
        assertTrue(runs.isEmpty(), "the other leaf is not this row");
        frame(new Vector2(BookPage.RIGHT, TOP - 1), true, false, false);
        assertTrue(runs.isEmpty(), "above the rows is nothing");
    }

    /** Review of #903 (2026-12-10): large rows; a page that cannot hold them continues from the left leaf to the right one. */
    @Test void acrossTheSpreadTheFirstRowsAreOnTheLeftLeaf() {
        NoopBatch batch = new NoopBatch();
        batch.record(4);
        overlay.beginFrame();
        overlay.pageRows(batch, menu, 2, BookPage.LEFT, TOP, BookPage.RIGHT, TOP, ROW_H, null, false, false, false, () -> hovers++, () -> activations++);
        assertEquals(BookPage.LEFT, batch.drawnX(0), "the first row's arms are on the left leaf");
        overlay.beginFrame();
        overlay.pageRows(new NoopBatch(), menu, 2, BookPage.LEFT, TOP, BookPage.RIGHT, TOP, ROW_H, new Vector2(BookPage.RIGHT, TOP + 1), true, false, false,
            () -> hovers++, () -> activations++);
        assertEquals(List.of("row back"), runs, "the third row stands at the top of the right leaf");
        assertEquals(ROW_H + BookPage.rowHeight(ROW_H, 2) + BookPage.SETTING_GAP + ROW_H, overlay.pageRowsHeight(menu, 0, ROW_H), "the hidden item takes no height");
    }

    /** Names are written from the left, as on the sketches; seen in a frame once as centred words (2026-12-10). */
    @Test void aRowsNameStartsAtTheLeftOfItsColumn() {
        assertEquals(0f, overlay.rowName(menu.items.get(0), null).runs.first().x);
        assertEquals(0f, overlay.rowName(menu.items.get(2), (ValueLabel) menu.items.get(2).label).runs.first().x);
    }

    private static MenuItem setting(Msg name, Msg value, Language language) {
        return new MenuItem(new ValueLabel(() -> name.t(language), () -> value.t(language)), () -> {});
    }

    private static Menu page(Language language, MenuItem... settings) {
        List<MenuItem> items = new ArrayList<>(List.of(settings));
        items.add(new MenuItem(() -> Msg.BACK.t(language), () -> {}));
        return new Menu(null, null, items, () -> {});
    }

    /** The author, 2026-12-10: a value belongs to the name over it, so the next row stands clearly farther off than that. */
    @Test void aSettingStandsFarFartherFromTheNextRowThanItsValueFromItsName() {
        float cap = FontSizes.CAP_HEIGHT * FontSizes.LARGE / (float) FontSizes.TEXT, inner = FontSizes.LARGE_LINE - cap;
        for (Language language : Language.values()) {
            Menu options = new Menu(null, null, List.of(setting(Msg.LANGUAGE_LABEL, Msg.ON, language),
                new MenuItem(() -> Msg.VIDEO.t(language), () -> {}), new MenuItem(() -> Msg.AUDIO.t(language), () -> {}),
                new MenuItem(() -> Msg.CONTROLS.t(language), () -> {}), new MenuItem(() -> Msg.ASSIST.t(language), () -> {}),
                new MenuItem(() -> Msg.BACK.t(language), () -> {})), () -> {});
            Menu audio = page(language, setting(Msg.SOUND_LABEL, Msg.OFF, language), setting(Msg.MUSIC_LABEL, Msg.OFF, language));
            Menu video = page(language, setting(Msg.DISPLAY_LABEL, Msg.FULLSCREEN, language), setting(Msg.VIDEO_COLOURS, Msg.OFF, language),
                setting(Msg.VIDEO_CRT, Msg.OFF, language), setting(Msg.VIDEO_TEXT_FILTER, Msg.OFF, language));
            Menu assist = page(language, setting(Msg.LONGER_TRAP_WARNINGS, Msg.OFF, language), setting(Msg.SCREEN_SHAKE, Msg.OFF, language),
                setting(Msg.INSTANT_TEXT, Msg.OFF, language));
            for (Menu shown : new Menu[]{options, audio, video, assist}) {
                boolean spread = shown == video || shown == assist;
                float rowH = shown == options ? BookPage.ROW_TIGHT_H : ROW_H;
                float top = spread ? BookPage.SPREAD_ROWS_TOP : BookPage.centredTop(overlay.pageRowsHeight(shown, 0, rowH));
                int firstRows = spread ? BookPage.SPREAD_LEFT_ROWS : 0;
                overlay.layoutRows(shown, firstRows, BookPage.LEFT, top, BookPage.RIGHT, top, rowH);
                for (int i = 0; i < shown.items.size(); i++) {
                    float bottom = overlay.rowTop(i) + overlay.rowBox(i);
                    assertTrue(overlay.rowTop(i) >= BookPage.TOP && bottom <= BookPage.BOTTOM, language + " row " + i + " ends at " + bottom);
                    boolean nextBelow = i + 1 < shown.items.size() && i + 1 != firstRows;
                    if (!nextBelow || !(shown.items.get(i).label instanceof ValueLabel)) continue;
                    float valueEnd = BookPage.rowTextTop(overlay.rowTop(i), overlay.rowBox(i), overlay.rowLines(i))
                        + (overlay.rowLines(i) - 1) * FontSizes.LARGE_LINE + cap;
                    float outer = BookPage.rowTextTop(overlay.rowTop(i + 1), overlay.rowBox(i + 1), overlay.rowLines(i + 1)) - valueEnd;
                    assertTrue(outer >= 3 * inner, language + " row " + i + ": " + outer + " px to the next, " + inner + " inside");
                }
            }
        }
    }

    @Test void aRestingPointerNeverUndoesTheKeyboard() {
        Vector2 resting = new Vector2(BookPage.RIGHT, TOP + 1);
        frame(resting, false, false, false);
        menu.moveSelection(1);
        frame(resting, false, false, false);
        assertEquals(2, menu.selected);
    }

    @Test void confirmRunsTheChosenRowAndBackGoesBackAfterTheWholePageIsDrawn() {
        NoopBatch batch = frame(null, false, true, false);
        assertEquals(List.of("continue"), runs);
        assertEquals(2, batch.drawnCount());
        runs.clear();
        frame(null, false, false, true);
        assertEquals(List.of("back"), runs);
    }

    /** The rows replace 220 px buttons, 40 px high (36 in Options): none is smaller. */
    @Test void noRowIsASmallerTargetThanTheButtonItReplaces() {
        float buttonWidth = 220f, buttonHeight = 40f; // the last of them were the pause menu's (D326)
        assertTrue(IntroBook.LEAF_WIDTH >= buttonWidth);
        assertTrue(BookPage.ROW_H >= buttonHeight);
        assertTrue(BookPage.ROW_FOOT_H >= buttonHeight);
        assertEquals(36f, BookPage.ROW_TIGHT_H);
        assertTrue(BookPage.ROW_TIGHT_H >= Overlay.SELECTION_ARMS_H);
    }

    @Test void theClosedBookOpensOnAPressOnItOrUnderItAndOnEnter() {
        Menu start = new Menu(null, null, List.of(new MenuItem("Play", () -> runs.add("play"))), null);
        for (Vector2 outside : new Vector2[]{new Vector2(BookCover.X - 1, 100), new Vector2(BookCover.X + BookCover.WIDTH, 100),
            new Vector2(320, BookCover.Y - 1)}) overlay.startOnCover(start, outside, true, false, () -> activations++);
        overlay.startOnCover(start, new Vector2(320, 100), false, false, () -> activations++);
        assertTrue(runs.isEmpty());
        overlay.startOnCover(start, new Vector2(BookCover.X, BookCover.Y), true, false, () -> activations++);
        overlay.startOnCover(start, new Vector2(320, BookCover.PLAY_TOP + 5), true, false, () -> activations++);
        overlay.startOnCover(start, null, false, true, () -> activations++);
        assertEquals(List.of("play", "play", "play"), runs);
        assertEquals(3, activations);
    }

    /** #921: a cover that cannot be loaded costs the picture, never the start of the game. */
    @Test void aMissingCoverPictureIsNoCoverAndNoCrash() {
        assertNull(BookCover.orNull(new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                throw new com.badlogic.gdx.utils.GdxRuntimeException("File is null, it does not exist: " + path);
            }
        }));
        assertNotNull(BookCover.orNull(assets));
    }

    /** #904: the ending closes on the same picture, in every build; without it the book still closes. */
    @Test void theEndingOpensAndClosesWithoutTheCoverPicture() {
        Overlay noText = new Overlay(assets, 640, 360, null) {
            @Override public BitmapFontCache textBlock(String text, float x, float yFromTop, float width, int align, Color color) { return null; }
            @Override public BitmapFontCache headingBlock(String text, float x, float yFromTop, float width, Color color) { return null; }
            @Override public void queueBlock(BitmapFontCache block, float alpha) { }
        };
        Endpaper endpaper = new Endpaper("library", "title", noText, new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                if (BookCover.ART.equals(path)) throw new com.badlogic.gdx.utils.GdxRuntimeException("File not found: " + path);
                return assets.region(path, x, y, w, h);
            }
        });
        NoopBatch batch = new NoopBatch();
        batch.record(4);
        endpaper.drawClosed(batch, noText);
        assertEquals(0, batch.drawnCount(), "no cover is drawn, and nothing throws");
    }

    @Test void aLeafTurnsForItsTimeAndThenTheBookLiesStill() {
        BookPage page = new BookPage(assets);
        NoopBatch batch = new NoopBatch();
        batch.record(4);
        page.drawTurn(batch);
        assertEquals(0, batch.drawnCount(), "still");
        page.startTurn();
        page.update(BookPage.TURN_SECONDS / 4f);
        assertTrue(page.turning());
        page.drawTurn(batch);
        assertTrue(batch.drawnCount() > 0, "the leaf is in the air");
        page.update(BookPage.TURN_SECONDS);
        assertFalse(page.turning());
        page.startTurn();
        page.stopTurn();
        assertFalse(page.turning());
        assertEquals(0.4f, BookPage.TURN_SECONDS);
    }

    @Test void aPageReturnedToTurnsTheLeafFromTheLeftToTheRight() {
        BookPage page = new BookPage(assets);
        page.startTurnBack();
        page.update(BookPage.TURN_SECONDS / 4f);
        NoopBatch batch = new NoopBatch();
        batch.record(4);
        page.drawTurn(batch);
        assertEquals(IntroBook.SPINE_X, batch.drawnX(0) + batch.drawnWidth(0), 0.5f, "first the leaf lifts off the left page");
        page.update(BookPage.TURN_SECONDS / 2f);
        batch.record(4);
        page.drawTurn(batch);
        assertEquals(IntroBook.SPINE_X, batch.drawnX(0), 0.5f, "then it lands on the right one");
        page.update(BookPage.TURN_SECONDS);
        assertFalse(page.turningBack());
    }

    @Test void aTurnAgainstTheRunningOneTakesTheLeafFromWhereItIs() {
        for (boolean forwardFirst : new boolean[]{true, false}) {
            BookPage page = new BookPage(assets);
            if (forwardFirst) page.startTurn(); else page.startTurnBack();
            page.update(BookPage.TURN_SECONDS / 4f);
            NoopBatch before = new NoopBatch(), after = new NoopBatch();
            before.record(4);
            after.record(4);
            page.drawTurn(before);
            if (forwardFirst) page.startTurnBack(); else page.startTurn();
            page.drawTurn(after);
            assertEquals(before.drawnX(0), after.drawnX(0), 0.5f, "forwardFirst=" + forwardFirst);
            assertEquals(before.drawnWidth(0), after.drawnWidth(0), 0.5f, "forwardFirst=" + forwardFirst);
            page.update(BookPage.TURN_SECONDS / 4f + 0.001f);
            assertFalse(page.turning(), "it has only the way it had come to go back");
        }
    }
}
