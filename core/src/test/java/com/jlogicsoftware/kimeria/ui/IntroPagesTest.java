package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Catalog;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The leaves of the opening, the chapter and the ending (#336, #903), measured with the real story font's metrics in every language. */
class IntroPagesTest {
    @BeforeAll static void natives() { GdxNativesLoader.load(); }

    /** The shipped catalog text, read straight from the file so the process-wide localization cache cannot hide a bad load. */
    private static String story(String key, Language language) {
        String source = new HeadlessFiles().internal("localization/" + language.code() + ".json").readString("UTF-8");
        String text = Catalog.parse(language.code(), source).get(key);
        assertTrue(text.length() > 30, key + " " + language.code() + " must be the real story text");
        return text;
    }

    /**
     * The ending as #372 ships it (the healer tells it): the author-approved EN, pinned equal to the catalog, and a German
     * written long on purpose (337 chars, longer than the shipped 321) as a margin case. Its leaves must hold both.
     */
    private static final String HEALER_ENDING_EN = "Hear how my tale ends. From that forest Edgard walked a long road, and I guided him as I"
        + " had promised.\n\nHe defeated every enemy, and not one monster was left in Kimeria.\n\nThen the sun shone again, and the"
        + " sleeping kingdom woke to the light. So ends my tale of Kimeria.\n\nTHE END";
    private static final String HEALER_ENDING_DE_LONG = "Höre, wie meine Geschichte endet. Von jenem Wald aus ging Edgard einen langen Weg,"
        + " und ich führte ihn, wie ich es ihm versprochen hatte.\n\nEr besiegte alle Feinde, und in Kimeria blieb kein einziges Ungeheuer"
        + " übrig.\n\nDa schien die Sonne wieder, und das schlafende Königreich erwachte zum Licht. So endet meine Geschichte von"
        + " Kimeria.\n\nENDE";

    private static IntroPages endingPages(String text, Overlay overlay) {
        return IntroPages.ofLeaves(IntroScreen.endingLeaves(text), p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH), IntroPages.TEXT_TOP,
            IntroBook.PARAGRAPH_GAP);
    }

    /**
     * #903, #904: the ending is the same leaves in every language, today's text and the long margin case alike: the first paragraph,
     * the rest of the road, the arms' blank leaf, the light, and the closing line on the last page; every leaf fits at 24 px and no
     * word is lost.
     */
    @Test void theEndingLeavesCarryTheWholeTextInEveryLanguage() {
        Overlay overlay = storyOverlay();
        java.util.Map<String, String> endings = new java.util.LinkedHashMap<>();
        for (Language language : Language.values()) endings.put(language.code(), story("ENDING_STORY", language));
        endings.put("#372 en", HEALER_ENDING_EN);
        endings.put("#372 de (long)", HEALER_ENDING_DE_LONG);
        for (java.util.Map.Entry<String, String> ending : endings.entrySet()) {
            String[] leaves = IntroScreen.endingLeaves(ending.getValue());
            assertEquals(5, leaves.length, ending.getKey());
            assertTrue(IntroScreen.isClosingLine(leaves[4]), ending.getKey() + ": the last page holds the closing word");
            assertEquals("", leaves[2], ending.getKey() + ": the arms' leaf has no words");
            assertEquals(ending.getValue(), String.join("\n\n", leaves[0], leaves[1], leaves[3], leaves[4]), ending.getKey() + ": the text unchanged");
            IntroPages pages = endingPages(ending.getValue(), overlay);
            for (int leaf = 0; leaf < pages.pageCount(); leaf++) {
                System.out.printf("ENDING %s leaf %d: bottom %.1f of %.1f%n", ending.getKey(), leaf + 1, pages.bottom(leaf), IntroPages.PAGE_BOTTOM);
                assertTrue(pages.bottom(leaf) <= IntroPages.PAGE_BOTTOM, ending.getKey() + " leaf " + (leaf + 1) + " ends at " + pages.bottom(leaf));
            }
        }
    }

    /** The arms stand on the left leaf of the second spread, in its column. */
    @Test void theArmsStandOnTheirLeaf() {
        float half = KimeriaArms.WIDTH * IntroScreen.ARMS_SCALE / 2f;
        assertTrue(IntroScreen.ARMS_CENTER_X - half >= BookPage.LEFT && IntroScreen.ARMS_CENTER_X + half <= BookPage.LEFT + BookPage.WIDTH);
        assertTrue(IntroScreen.ARMS_TOP >= BookPage.TOP && IntroScreen.ARMS_TOP + KimeriaArms.HEIGHT * IntroScreen.ARMS_SCALE <= BookPage.BOTTOM);
    }

    /** One text as one leaf, for the paragraph rules that do not depend on a font. */
    private static IntroPages onePage(String text) {
        return IntroPages.ofLeaves(new String[]{text}, p -> 7f, IntroPages.TEXT_TOP, 0f);
    }

    /** Word stems that bring the light back, per language: light or sun (lower case; "światł" is light, "świat" is world). */
    private static final java.util.Map<String, String[]> LIGHT_WORDS = java.util.Map.of(
        "en", new String[]{"light", "sun"}, "uk", new String[]{"світл", "сонц"}, "pl", new String[]{"światł", "słońc"},
        "de", new String[]{"licht", "sonne"}, "be", new String[]{"святл", "сонц"});

    private static boolean speaksOfLight(String paragraph, String language) {
        String text = paragraph.toLowerCase(java.util.Locale.ROOT);
        for (String stem : LIGHT_WORDS.get(language)) if (text.contains(stem)) return true;
        return false;
    }

    /**
     * The ending's structure (#416, D95), which the sun's timing relies on: it closes with exactly one closing line in
     * capitals (THE END), the paragraph before it is the first to speak of light or the sun, and every language has the
     * same paragraphs as English. A translation or #372 that merges, adds or moves a paragraph fails here, not in the game.
     */
    private static void assertEndingStructure(String where, String text, String language, int paragraphs) {
        String[] parts = text.split("\n\n");
        assertEquals(paragraphs, parts.length, where + ": the same paragraphs as English");
        assertTrue(IntroScreen.isClosingLine(parts[parts.length - 1]), where + ": the last paragraph is the closing line");
        for (int i = 0; i < parts.length - 1; i++)
            assertFalse(IntroScreen.isClosingLine(parts[i]), where + ": only one closing line, at the end: " + parts[i]);
        IntroPages pages = onePage(text);
        int light = IntroScreen.lightParagraph(pages);
        assertEquals(parts.length - 2, light, where + ": the sun lights with the paragraph before the closing line");
        assertTrue(speaksOfLight(parts[light], language), where + ": the light paragraph brings the light back: " + parts[light]);
        for (int i = 0; i < light; i++)
            assertFalse(speaksOfLight(parts[i], language), where + ": the light must not come back before the sun lights: " + parts[i]);
    }

    @Test void theSunLightsWithTheParagraphThatBringsTheLightBackInEveryShippedLanguage() {
        int paragraphs = story("ENDING_STORY", Language.ENGLISH).split("\n\n").length;
        for (Language language : Language.values())
            assertEndingStructure("ENDING_STORY " + language.code(), story("ENDING_STORY", language), language.code(), paragraphs);
        assertEquals(4, paragraphs, "the healer's ending (#372): the road in two (#903), the light, the closing line");
        assertTrue(story("ENDING_STORY", Language.ENGLISH).split("\n\n")[paragraphs - 2].startsWith("Then the sun shone again"));
        assertEquals(HEALER_ENDING_EN, story("ENDING_STORY", Language.ENGLISH), "the #372 stand-in is the shipped English");
    }

    @Test void theHealersEndingOf372KeepsTheSameStructure() {
        assertEndingStructure("#372 en", HEALER_ENDING_EN, "en", 4);
        assertEndingStructure("#372 de (long)", HEALER_ENDING_DE_LONG, "de", 4);
        IntroPages healer = onePage(HEALER_ENDING_EN);
        assertTrue(healer.paragraph(IntroScreen.lightParagraph(healer)).startsWith("Then the sun shone again"));
    }

    @Test void theLightParagraphIsFoundFromTheTextNotByACount() {
        assertEquals(1, IntroScreen.lightParagraph(onePage("a\n\nsun\n\nTHE END")));
        assertEquals(1, IntroScreen.lightParagraph(onePage("a\n\nsun\n\nTHE END\n\nFIN")), "two closing lines");
        assertEquals(2, IntroScreen.lightParagraph(onePage("a\n\nb\n\nsun")), "no closing line");
        assertTrue(IntroScreen.isClosingLine("КІНЕЦЬ"));
        assertFalse(IntroScreen.isClosingLine("Світло повернулося у світ."));
        assertFalse(IntroScreen.isClosingLine("..."));
    }

    // ---- the opening on its book (#535, #536, D133): one page per leaf, measured in the story font ----

    /** The opening's leaves (#772, D186): four at the story's 24 px, two spreads; twelve before (#615, D185). */
    private static final int LEAVES = 4;
    private static final String[] LEAF_KEYS = new String[LEAVES];
    static { for (int i = 0; i < LEAVES; i++) LEAF_KEYS[i] = "INTRO_LEAF_" + (i + 1); }

    private static Overlay storyOverlay() {
        Assets assets = new Assets() { @Override public BitmapFont font(int size) { return new MetricsFont(size); } };
        return new Overlay(assets, 640, 360, null);
    }

    private static String[] leaves(Language language) {
        String[] leaves = new String[LEAF_KEYS.length];
        for (int i = 0; i < leaves.length; i++) leaves[i] = story(LEAF_KEYS[i], language);
        return leaves;
    }

    /**
     * Every leaf fits its page (264 px) at the 24 px story size in all five languages (D185 measured Liora Chip a third wider than
     * QuestSquare, which overflowed leaves of the old twelve until #772 cut the opening to four). {@code IntroScreen} throws on a leaf
     * that does not fit, so this test is what keeps a catalog edit from shipping one.
     */
    @Test void everyLeafFitsItsPageInEveryLanguageAndKeepsTheTaleLimits() {
        Overlay overlay = storyOverlay();
        for (Language language : Language.values()) {
            String[] leaves = leaves(language);
            IntroPages pages = IntroPages.ofLeaves(leaves, p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH), IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
            assertEquals(LEAVES, pages.pageCount(), language.code() + ": one page per leaf");
            for (int leaf = 0; leaf < leaves.length; leaf++) {
                String where = language.code() + " leaf " + (leaf + 1);
                int paragraphs = pages.end(leaf) - pages.first(leaf);
                assertTrue(paragraphs >= 1 && paragraphs <= 2, where + ": one or two paragraphs, not " + paragraphs);
                assertEquals(IntroPages.TEXT_TOP, pages.top(pages.first(leaf)), where);
                assertTrue(pages.bottom(leaf) <= IntroPages.PAGE_BOTTOM, where + " ends at " + pages.bottom(leaf));
            }
        }
        for (String leaf : leaves(Language.ENGLISH)) assertTrue(leaf.length() <= 200, "EN at most 200 characters a leaf (TEXT_STYLE section 3): " + leaf.length());
    }

    /** #776, D192, D292: each of the book's chapter spreads is one spread, two leaves, each fitting its page in every language. */
    @Test void theChapterSpreadIsTwoLeavesThatFitInEveryLanguageAndKeepTheTaleLimits() {
        Overlay overlay = storyOverlay();
        for (String chapter : new String[]{"FOREST", "WOLVES", "OWLS"}) for (Language language : Language.values()) {
            String[] keys = {"CHAPTER_" + chapter + "_LEAF_1", "CHAPTER_" + chapter + "_LEAF_2"};
            String[] leaves = {story(keys[0], language), story(keys[1], language)};
            IntroPages pages = IntroPages.ofLeaves(leaves, p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH), IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
            assertEquals(2, pages.pageCount(), language.code() + ": one spread, one page per leaf");
            for (int leaf = 0; leaf < 2; leaf++) {
                String where = language.code() + " " + keys[leaf];
                assertEquals(1, pages.end(leaf) - pages.first(leaf), where + ": one paragraph a leaf");
                assertTrue(pages.bottom(leaf) <= IntroPages.PAGE_BOTTOM, where + " ends at " + pages.bottom(leaf));
            }
            if (language == Language.ENGLISH)
                for (String key : keys) assertTrue(story(key, language).length() <= 200, "EN at most 200 characters a leaf (TEXT_STYLE section 3): " + key);
        }
    }

    /** #772, D186: the opening is two spreads (four leaves), then play starts; no catalog carries a leaf the book no longer shows. */
    @Test void theOpeningIsTwoSpreadsAndNoCatalogKeepsAnExtraLeaf() {
        assertEquals(4, LEAVES, "two spreads of two leaves");
        assertEquals(0, LEAVES % 2, "a spread is two leaves");
        for (Language language : Language.values()) {
            Set<String> keys = Catalog.parse(language.code(), new HeadlessFiles().internal("localization/" + language.code() + ".json").readString("UTF-8")).keySet();
            for (int leaf = 1; leaf <= 12; leaf++) assertEquals(leaf <= LEAVES, keys.contains("INTRO_LEAF_" + leaf), language.code() + " INTRO_LEAF_" + leaf);
        }
    }

    @Test void theColumnsSitInsideTheirLeaves() {
        assertTrue(IntroBook.COLUMN_LEFT > IntroBook.SPINE_X - IntroBook.LEAF_WIDTH + 8, "the left column is clear of the leaf's edge");
        assertTrue(IntroBook.COLUMN_LEFT + IntroBook.COLUMN_WIDTH < IntroBook.SPINE_X - 8, "and of the spine");
        assertTrue(IntroBook.COLUMN_RIGHT > IntroBook.SPINE_X + 8);
        assertTrue(IntroBook.COLUMN_RIGHT + IntroBook.COLUMN_WIDTH < IntroBook.SPINE_X + IntroBook.LEAF_WIDTH - 8);
        assertEquals(IntroBook.COLUMN_LEFT, IntroBook.columnLeft(0));
        assertEquals(IntroBook.COLUMN_RIGHT, IntroBook.columnLeft(1));
        assertEquals(IntroBook.COLUMN_LEFT, IntroBook.columnLeft(2));
    }

    @Test void aLeafTallerThanThePageIsAnErrorAndPagesOfParagraphsKnowTheirLeaf() {
        assertThrows(IllegalStateException.class, () -> IntroPages.ofLeaves(new String[]{"a\n\nb"}, p -> 130f, IntroPages.TEXT_TOP, 20f));
        IntroPages pages = IntroPages.ofLeaves(new String[]{"a\n\nb", "c", "d\n\ne"}, p -> 10f, IntroPages.TEXT_TOP, 20f);
        assertEquals(3, pages.pageCount());
        assertEquals(0, pages.pageOf(1));
        assertEquals(1, pages.pageOf(2));
        assertEquals(2, pages.pageOf(4));
        assertEquals(IntroPages.TEXT_TOP + 30f, pages.top(1), 0.001f);
        assertEquals(IntroPages.TEXT_TOP, pages.top(2), 0.001f);
    }
}
