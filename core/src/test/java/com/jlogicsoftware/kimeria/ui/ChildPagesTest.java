package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.badlogic.gdx.graphics.Color;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Catalog;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The little reader's pages (#904, D217), measured with the shipped fonts in every language: the margin drawings keep clear of the
 * words above them, the child's words and the closing word stand on one line, the library card's name stays over its ruled lines,
 * and the fifth death's page runs its clock as written.
 */
class ChildPagesTest {
    private static final float STEP = 1f / 60f;
    private static final int NAME_LINES = 3;
    /** The least blank between a page's words and a drawing under them, and between a drawing and the leaf's lower edge. */
    private static final float WORDS_GAP = 8f, LEAF_FOOT_GAP = 6f;
    private static final float NUMBER_CLEARANCE = 4f;

    private static BitmapFont story, body;

    @BeforeAll static void fonts() {
        GdxNativesLoader.load();
        story = new MetricsFont(FontSizes.STORY);
        body = new MetricsFont(FontSizes.BODY);
    }

    private static String text(String key, Language language) {
        String source = new HeadlessFiles().internal("localization/" + language.code() + ".json").readString("UTF-8");
        return Catalog.parse(language.code(), source).get(key);
    }

    private static GlyphLayout wrapped(BitmapFont font, String text, float width) {
        return new GlyphLayout(font, text, Color.WHITE, width, Align.left, true);
    }

    private static void assertFitsWordByWord(BitmapFont font, String text, float width, String where) {
        for (String word : text.split(" ")) assertTrue(new GlyphLayout(font, word).width <= width, where + ": '" + word + "' is cut");
    }

    @Test void threeLorePagesCarryADrawingUnderTheirWordsInEveryLanguage() {
        int drawn = 0;
        for (int page = 1; page <= TaleSpreads.PAGE_COUNT; page++) {
            ChildMarks.Mark mark = ChildMarks.margin(page);
            if (mark == null) continue;
            drawn++;
            float column = IntroBook.columnLeft(TaleSpreads.leafOfPage(page));
            assertTrue(mark.x >= column && mark.x + mark.width <= column + IntroBook.COLUMN_WIDTH, "page " + page + " in its column");
            float drop = page == ChildMarks.WITCH_PAGE ? ChildMarks.WITCH_DROP : 0f;
            assertEquals(IntroPages.PAGE_BOTTOM + drop, mark.top + mark.height, "page " + page + " at the foot of the page");
            assertTrue(mark.top + mark.height <= IntroBook.LEAF_TOP + IntroBook.LEAF_HEIGHT - LEAF_FOOT_GAP, "page " + page + " on the paper");
            for (Language language : Language.values()) {
                float textBottom = IntroPages.TEXT_TOP + wrapped(story, text("LORE_PAGE_" + page, language), IntroBook.COLUMN_WIDTH).height
                    - story.getDescent();
                assertTrue(textBottom + WORDS_GAP <= mark.top, "page " + page + " " + language.code() + ": words to " + textBottom + ", drawing from " + mark.top);
            }
        }
        assertEquals(3, drawn);
        assertEquals(ChildMarks.Drawing.WITCH, ChildMarks.margin(ChildMarks.WITCH_PAGE).drawing);
        assertEquals(ChildMarks.Drawing.SUN, ChildMarks.margin(ChildMarks.SUN_PAGE).drawing);
        assertEquals(ChildMarks.Drawing.KNIGHT_SMALL, ChildMarks.margin(ChildMarks.KNIGHT_PAGE).drawing);
    }

    /** #920: no pixel of a margin drawing comes within 4 px of its page's number. */
    @Test void aMarginDrawingKeepsClearOfThePageNumber() throws IOException {
        Overlay overlay = new Overlay(new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
        }, 640, 360, null);
        int forest = TaleSpreads.firstLeafOfEntry(TaleSpreads.FOREST_CHAPTER);
        for (int leaf : new int[]{TaleSpreads.leafOfPage(ChildMarks.WITCH_PAGE), TaleSpreads.leafOfPage(ChildMarks.SUN_PAGE),
            TaleSpreads.leafOfPage(ChildMarks.KNIGHT_PAGE), forest, forest + 1}) {
            ChildMarks.Mark mark = ChildMarks.leaf(leaf);
            float[] number = TaleReaderTest.bounds(overlay.pageNumberBlock(leaf, false));
            BufferedImage drawing;
            try (InputStream in = ChildPagesTest.class.getResourceAsStream("/" + mark.drawing.art)) {
                drawing = ImageIO.read(in);
            }
            int scale = (int) (mark.width / drawing.getWidth());
            float nearest = Float.MAX_VALUE;
            for (int y = 0; y < drawing.getHeight(); y++)
                for (int x = 0; x < drawing.getWidth(); x++) {
                    if (drawing.getRGB(x, y) >>> 24 == 0) continue;
                    float left = mark.x + x * scale, top = mark.top + y * scale;
                    float across = Math.max(number[0] - (left + scale), left - number[2]);
                    float down = Math.max(number[1] - (top + scale), top - number[3]);
                    nearest = Math.min(nearest, Math.max(across, down));
                }
            System.out.printf("PAGE NUMBER and the drawing of leaf %d: %.0f px clear%n", leaf, nearest);
            assertTrue(nearest >= NUMBER_CLEARANCE, "leaf " + leaf + ": " + nearest + " px");
        }
    }

    @Test void aDrawingAppearsOnlyWithItsFoundPage() {
        int mask = TaleSpreads.OPENING_MASK | TaleSpreads.spreadsOfPages(1 << (ChildMarks.SUN_PAGE - 1));
        TaleReader reader = new TaleReader(mask, 0, null, null, false, null, null);
        int found = 0;
        for (int spread = 0; spread < reader.spreadCount(); spread++)
            for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++) {
                ChildMarks.Mark mark = reader.margin(spread, side);
                if (mark == null) continue;
                found++;
                assertSame(ChildMarks.margin(ChildMarks.SUN_PAGE), mark);
                assertEquals(TaleSpreads.spreadOfPage(ChildMarks.SUN_PAGE), spread);
            }
        assertEquals(1, found, "no drawing on a torn leaf");
    }

    /** #1181: the guardian under the Forest chapter's first leaf, scribbles under the second, clear of the words in every language. */
    @Test void theForestChapterCarriesADrawingUnderTheWordsOfBothLeaves() {
        int first = TaleSpreads.firstLeafOfEntry(TaleSpreads.FOREST_CHAPTER);
        ChildMarks.Drawing[] drawings = {ChildMarks.Drawing.GUARDIAN, ChildMarks.Drawing.SCRIBBLES};
        for (int side = 0; side < drawings.length; side++) {
            ChildMarks.Mark mark = ChildMarks.leaf(first + side);
            assertEquals(drawings[side], mark.drawing);
            float column = IntroBook.columnLeft(first + side);
            assertTrue(mark.x >= column && mark.x + mark.width <= column + IntroBook.COLUMN_WIDTH, "leaf " + side + " in its column");
            float drop = side == 0 ? ChildMarks.GUARDIAN_DROP : 0f;
            assertEquals(IntroPages.PAGE_BOTTOM + drop, mark.top + mark.height, "at the foot of the page");
            assertTrue(mark.top + mark.height <= IntroBook.LEAF_TOP + IntroBook.LEAF_HEIGHT - LEAF_FOOT_GAP, "on the paper");
            for (Language language : Language.values()) {
                String words = TaleSpreads.entryLeaves(TaleSpreads.FOREST_CHAPTER, language)[side];
                float textBottom = IntroPages.TEXT_TOP + wrapped(story, words, IntroBook.COLUMN_WIDTH).height - story.getDescent();
                assertTrue(textBottom + WORDS_GAP <= mark.top, language.code() + ": words to " + textBottom + ", drawing from " + mark.top);
            }
        }
    }

    @Test void theForestDrawingsAreNotOnTornLeaves() {
        for (boolean told : new boolean[]{false, true}) {
            int mask = TaleSpreads.OPENING_MASK | (told ? TaleSpreads.bit(TaleSpreads.FOREST_CHAPTER) : 0);
            TaleReader reader = new TaleReader(mask, 0, null, null, false, null, null);
            int found = 0;
            for (int spread = 0; spread < reader.spreadCount(); spread++)
                for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++)
                    if (reader.margin(spread, side) != null) found++;
            assertEquals(told ? 2 : 0, found);
        }
    }

    @Test void theChildsWordsStandOnOneLineOfTheLeftLeaf() {
        for (Language language : Language.values()) {
            String words = text("FIFTH_DEATH", language);
            assertEquals(1, wrapped(story, words, IntroBook.COLUMN_WIDTH).runs.size, language.code() + ": " + words);
        }
    }

    @Test void theClosingWordStandsOnOneLineOverTheDrawings() {
        for (Language language : Language.values()) {
            String[] leaves = IntroScreen.endingLeaves(text("ENDING_STORY", language));
            GlyphLayout closing = wrapped(story, leaves[leaves.length - 1], BookPage.WIDTH);
            assertEquals(1, closing.runs.size, language.code());
            assertTrue(Endpaper.CLOSING_TOP + closing.height < Math.min(ChildMarks.ENDING_SUN.top, ChildMarks.ENDING_KNIGHT.top), language.code());
        }
        assertTrue(ChildMarks.ENDING_SUN.x >= BookPage.LEFT && ChildMarks.ENDING_SUN.x + ChildMarks.ENDING_SUN.width <= ChildMarks.ENDING_KNIGHT.x);
        assertTrue(ChildMarks.ENDING_KNIGHT.x + ChildMarks.ENDING_KNIGHT.width <= BookPage.LEFT + BookPage.WIDTH);
        assertTrue(ChildMarks.ENDING_KNIGHT.top + ChildMarks.ENDING_KNIGHT.height <= BookPage.BOTTOM);
    }

    @Test void theLibraryCardsWordsFitTheCardAndThePocketInEveryLanguage() {
        for (Language language : Language.values()) {
            String name = text("LIBRARY_CARD", language), title = text("TITLE", language);
            GlyphLayout card = wrapped(body, name, Endpaper.NAME_WIDTH);
            assertFitsWordByWord(body, name, Endpaper.NAME_WIDTH, language.code());
            assertTrue(card.runs.size <= NAME_LINES, language.code() + ": " + card.runs.size + " lines");
            assertTrue(Endpaper.NAME_TOP + card.height < Endpaper.FIRST_YEAR_TOP, language.code() + ": the name ends above the first year");
            assertEquals(1, wrapped(body, title, Endpaper.POCKET_WIDTH).runs.size, language.code() + ": " + title);
        }
    }

    @Test void theDeadKnightLiesOnTheRightLeaf() {
        ChildMarks.Mark dead = ChildMarks.DEAD;
        assertTrue(dead.x >= BookPage.RIGHT && dead.x + dead.width <= BookPage.RIGHT + BookPage.WIDTH);
        assertTrue(dead.top >= BookPage.TOP && dead.top + dead.height <= BookPage.BOTTOM);
    }

    @Test void thePageShowsTheWordsThenTurnsBackOnceAndIsGone() {
        FifthDeathPage page = new FifthDeathPage();
        assertFalse(page.active());
        assertFalse(page.update(1f), "nothing runs before a death");
        page.start();
        assertTrue(page.active());
        assertFalse(page.showing(), "the blow is seen first");
        int turns = 0, wordFrames = 0;
        float lastFlight = 1f;
        while (page.active()) {
            if (page.update(STEP)) turns++;
            if (page.wordsShown()) {
                wordFrames++;
                assertEquals(1f, page.alpha());
                assertEquals(0f, page.flight());
                assertTrue(page.drawingShown());
            }
            if (page.flight() > 0f) {
                assertFalse(page.wordsShown(), "the words go as the page lifts");
                assertTrue(page.flight() <= lastFlight, "the leaf goes back, from the left to the right");
                lastFlight = page.flight();
            }
        }
        assertEquals(1, turns);
        assertTrue(lastFlight < 0.5f, "the leaf passed the spine");
        assertEquals((FifthDeathPage.TURN_AT - FifthDeathPage.SHOW_AT) / STEP, wordFrames, 1.5f);
        assertEquals(0f, page.alpha());
        assertFalse(page.drawingShown());
    }
}
