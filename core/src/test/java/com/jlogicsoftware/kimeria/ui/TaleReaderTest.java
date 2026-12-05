package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The tale so far (#775, D191): the registry of spreads, the reader built from a mask of the ones told, its navigation and fade,
 * and every spread fitting its book page in all five languages.
 */
class TaleReaderTest {
    private Files previousFiles;

    @BeforeEach void files() {
        GdxNativesLoader.load();
        previousFiles = Gdx.files;
        Gdx.files = new HeadlessFiles();
    }

    @AfterEach void restore() { Gdx.files = previousFiles; }

    private static Overlay overlay() {
        Assets assets = new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        return new Overlay(assets, 640, 360, null);
    }

    private static Assets stubAssets() {
        return new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
    }

    private static TaleReader reader(int mask, boolean instant) {
        return TaleReader.open(mask, Language.ENGLISH, overlay(), stubAssets(), instant);
    }

    /** A reader of {@code spreads} one-leaf pages with no art: only the model and the arrows. */
    private static TaleReader plain(int spreads, boolean instant) {
        int[] registry = new int[spreads];
        IntroPages[] pages = new IntroPages[spreads];
        for (int i = 0; i < spreads; i++) {
            registry[i] = i;
            pages[i] = IntroPages.ofLeaves(new String[]{"leaf " + i}, p -> 20f, IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
        }
        return new TaleReader(registry, pages, null, instant, null, new TextureRegion());
    }

    // ---- the registry ----

    @Test void theRegistryHoldsEveryOpeningLeafOnceInOrderInSpreadsOfOneOrTwoLeaves() {
        List<Msg> leaves = new ArrayList<>();
        for (int spread = 0; spread < TaleSpreads.PAGE_FIRST; spread++) { // the opening's spreads; the lore pages that follow are in theLorePagesFollowTheOpeningOneSpreadEach
            assertTrue(TaleSpreads.leafCount(spread) >= 1 && TaleSpreads.leafCount(spread) <= 2, "spread " + spread);
            for (int leaf = 0; leaf < TaleSpreads.leafCount(spread); leaf++) leaves.add(TaleSpreads.leaf(spread, leaf));
        }
        List<Msg> catalogued = new ArrayList<>();
        for (Msg message : Msg.values()) if (message.name().startsWith("INTRO_LEAF_")) catalogued.add(message);
        assertEquals(catalogued, leaves, "every INTRO_LEAF key is in the registry, once, in leaf order (a new leaf key must be registered)");
        assertEquals(2, TaleSpreads.PAGE_FIRST, "the opening is two spreads (#772, D186)");
    }

    @Test void theLorePagesFollowTheOpeningOneSpreadEach() {
        assertEquals(TaleSpreads.PAGE_FIRST + TaleSpreads.PAGE_COUNT, TaleSpreads.count(), "the opening, then the six pages (#777, D199)");
        for (int page = 1; page <= TaleSpreads.PAGE_COUNT; page++) {
            int spread = TaleSpreads.PAGE_FIRST + page - 1;
            assertEquals(1, TaleSpreads.leafCount(spread), "a page is one leaf");
            assertEquals(Msg.valueOf("LORE_PAGE_" + page), TaleSpreads.leaf(spread, 0), "page " + page + " is its own key, in the order of the tale");
            assertEquals(page, TaleSpreads.pageOf(spread));
        }
        assertEquals(0, TaleSpreads.pageOf(0), "the opening is no page");
        assertEquals(0, TaleSpreads.pageOf(TaleSpreads.count()), "no spread past the registry is a page");
        assertEquals(0b100, TaleSpreads.pagesOf(TaleSpreads.spreadsOfPages(0b100)), "pages and spreads convert both ways");
        assertEquals(TaleSpreads.PAGES_MASK, TaleSpreads.spreadsOfPages(TaleSpreads.ALL_PAGES));
        assertEquals(0, TaleSpreads.PAGES_MASK & TaleSpreads.OPENING_MASK, "pages and the opening never share a bit");
    }

    @Test void pagesAreToldInTheOrderOfTheTaleWhateverOrderTheyWereFound() {
        int foundOrder = TaleSpreads.spreadsOfPages(1 << 4 | 1 << 0 | 1 << 2); // pages 5, 1 and 3 found in that order
        assertArrayEquals(new int[]{2, 4, 6}, TaleSpreads.toldSpreads(foundOrder), "pages 1, 3 and 5 in the book, in tale order");
        assertArrayEquals(new int[]{0, 1, 2, 4, 6}, TaleSpreads.toldSpreads(foundOrder | TaleSpreads.OPENING_MASK), "after the opening");
    }

    @Test void theOpeningIsCutFromTheRegistry() {
        for (Language language : Language.values()) {
            String[] opening = TaleSpreads.openingLeaves(language);
            assertArrayEquals(new String[]{Msg.INTRO_LEAF_1.t(language), Msg.INTRO_LEAF_2.t(language), Msg.INTRO_LEAF_3.t(language), Msg.INTRO_LEAF_4.t(language)}, opening, language.code());
        }
        assertEquals(0b11, TaleSpreads.OPENING_MASK);
        assertEquals(TaleSpreads.ALL_MASK & TaleSpreads.OPENING_MASK, TaleSpreads.OPENING_MASK, "the opening's spreads are among them all");
    }

    @Test void theOpeningUnlocksASpreadWhenItsFirstLeafHasStarted() {
        assertEquals(0, TaleSpreads.openingMask(0), "nothing started: nothing told");
        assertEquals(0b01, TaleSpreads.openingMask(1), "the first leaf of the first spread");
        assertEquals(0b01, TaleSpreads.openingMask(2), "its second leaf tells nothing more");
        assertEquals(0b11, TaleSpreads.openingMask(3), "the first leaf of the second spread");
        assertEquals(0b11, TaleSpreads.openingMask(4));
        assertEquals(0b11, TaleSpreads.openingMask(99));
    }

    // ---- the page list is the mask, and nothing else ----

    @Test void theSpreadsShownAreTheOnesInTheMaskInRegistryOrder() {
        assertEquals(0, TaleSpreads.toldSpreads(0).length, "an empty mask is an empty book");
        assertArrayEquals(new int[]{0, 1}, TaleSpreads.toldSpreads(TaleSpreads.OPENING_MASK));
        assertArrayEquals(new int[]{1}, TaleSpreads.toldSpreads(0b10), "the second spread alone is not preceded by the first");
        assertArrayEquals(new int[]{0}, TaleSpreads.toldSpreads(0b01));
        assertArrayEquals(new int[]{0, 1, 2, 3, 4, 5, 6, 7}, TaleSpreads.toldSpreads(-1), "bits that are no spread are dropped");
        assertArrayEquals(new int[]{0}, TaleSpreads.toldSpreads(0b01 | (1 << 30)));
        assertFalse(TaleSpreads.told(0b10, 0));
        assertTrue(TaleSpreads.told(0b10, 1));
        assertFalse(TaleSpreads.told(-1, 40), "a spread that does not exist is never told");
    }

    @Test void aReaderNeverHoldsAnUnseenSpread() {
        for (int mask = 0; mask <= TaleSpreads.ALL_MASK; mask++) {
            TaleReader reader = reader(mask, true);
            assertEquals(TaleSpreads.toldCount(mask), reader.spreadCount(), "mask " + mask);
            int last = -1;
            for (int position = 0; position < reader.spreadCount(); position++) {
                int spread = reader.registryIndex(position);
                assertTrue(TaleSpreads.told(mask, spread), "mask " + mask + " shows spread " + spread);
                assertTrue(spread > last, "registry order");
                last = spread;
                IntroPages pages = reader.pages(position);
                assertEquals(TaleSpreads.leafCount(spread), pages.pageCount(), "one page per leaf of the spread");
                for (int leaf = 0; leaf < pages.pageCount(); leaf++)
                    assertEquals(TaleSpreads.leaf(spread, leaf).t(Language.ENGLISH), pages.paragraph(pages.first(leaf)));
            }
        }
        assertEquals(0, reader(0, false).spreadCount());
    }

    @Test void aSpreadIsLaidOutAsTheOpeningDidItOneColumnPerLeaf() {
        TaleReader reader = reader(TaleSpreads.ALL_MASK, false);
        IntroPages pages = reader.pages(0);
        assertEquals(2, pages.pageCount());
        assertEquals(IntroPages.TEXT_TOP, pages.top(pages.first(0)));
        assertEquals(IntroPages.TEXT_TOP, pages.top(pages.first(1)), "both leaves start at the same height");
        assertEquals(0, pages.pageOf(pages.first(0)));
        assertEquals(1, pages.pageOf(pages.first(1)));
    }

    @Test void everySpreadFitsItsBookPageInEveryLanguage() {
        Overlay overlay = overlay();
        for (Language language : Language.values()) {
            TaleReader reader = TaleReader.open(TaleSpreads.ALL_MASK, language, overlay, stubAssets(), false);
            assertEquals(TaleSpreads.count(), reader.spreadCount(), language.code());
            for (int position = 0; position < reader.spreadCount(); position++) {
                IntroPages pages = reader.pages(position);
                for (int leaf = 0; leaf < pages.pageCount(); leaf++)
                    assertTrue(pages.bottom(leaf) <= IntroPages.PAGE_BOTTOM, language.code() + " spread " + position + " leaf " + leaf + " ends at " + pages.bottom(leaf));
            }
        }
    }

    // ---- navigation ----

    @Test void nextAndPreviousClampAtTheEndsAndNeverLeave() {
        TaleReader reader = reader(TaleSpreads.OPENING_MASK, true);
        assertEquals(0, reader.spread());
        assertFalse(reader.previous(), "nothing before the first spread");
        assertEquals(0, reader.spread());
        assertTrue(reader.next());
        assertEquals(1, reader.spread());
        assertFalse(reader.next(), "nothing after the last spread");
        assertEquals(1, reader.spread());
        assertTrue(reader.previous());
        assertEquals(0, reader.spread());
        TaleReader empty = reader(0, true);
        assertFalse(empty.next());
        assertFalse(empty.previous());
        assertEquals(0, empty.spreadCount());
        assertDoesNotThrow(() -> empty.render(new NoopBatch(), overlay()), "an empty book draws");
    }

    @Test void theTextFadesInOverAPageTurnWhenASpreadAppearsAndIsWholeAtOnceWithInstantText() {
        TaleReader reader = reader(TaleSpreads.OPENING_MASK, false);
        assertEquals(0f, reader.textAlpha());
        reader.update(IntroScreen.PAGE_TURN_SECONDS / 2f);
        assertEquals(0.5f, reader.textAlpha(), 0.001f);
        reader.update(IntroScreen.PAGE_TURN_SECONDS);
        assertEquals(1f, reader.textAlpha());
        assertTrue(reader.next());
        assertEquals(0f, reader.textAlpha(), "a spread that appears fades in again");
        reader.update(IntroScreen.PAGE_TURN_SECONDS);
        assertEquals(1f, reader.textAlpha());
        assertFalse(reader.next());
        assertEquals(1f, reader.textAlpha(), "a refused turn changes nothing");

        TaleReader instant = reader(TaleSpreads.OPENING_MASK, true);
        assertEquals(1f, instant.textAlpha(), "whole before any time has passed");
        assertTrue(instant.next());
        assertEquals(1f, instant.textAlpha());
    }

    @Test void aNegativeStepAgesNothing() {
        TaleReader reader = reader(TaleSpreads.OPENING_MASK, false);
        reader.update(-5f);
        assertEquals(0f, reader.textAlpha());
    }

    // ---- the arrows ----

    @Test void anArrowShowsOnlyWhereASpreadWaitsAndPointsThatWay() {
        TaleReader reader = plain(3, true);
        NoopBatch batch = new NoopBatch();
        reader.render(batch, overlay());
        assertEquals(1, batch.rotatedCount(), "the first spread: only forward");
        assertEquals(TaleReader.TURN_RIGHT_DEGREES, batch.rotationOf(0));
        reader.next();
        batch.resetCounts();
        reader.render(batch, overlay());
        assertEquals(2, batch.rotatedCount(), "in the middle: both");
        assertEquals(TaleReader.TURN_LEFT_DEGREES, batch.rotationOf(0), "back first, then forward");
        assertEquals(TaleReader.TURN_RIGHT_DEGREES, batch.rotationOf(1));
        reader.next();
        batch.resetCounts();
        reader.render(batch, overlay());
        assertEquals(1, batch.rotatedCount(), "the last spread: only back");
        assertEquals(TaleReader.TURN_LEFT_DEGREES, batch.rotationOf(0));
        batch.resetCounts();
        plain(1, true).render(batch, overlay());
        assertEquals(0, batch.rotatedCount(), "a single spread has nowhere to turn");
    }

    @Test void theArrowsSitUnderTheBookOnEitherSideOfTheSpine() {
        assertTrue(TaleReader.ARROW_TOP >= IntroBook.COVER_BOTTOM, "on the black under the cover, as the opening's cue");
        assertTrue(TaleReader.ARROW_TOP + IntroScreen.CUE_SIZE <= 360);
        assertTrue(IntroBook.SPINE_X - TaleReader.ARROW_GAP - IntroScreen.CUE_SIZE / 2f > 0);
        assertTrue(IntroBook.SPINE_X + TaleReader.ARROW_GAP + IntroScreen.CUE_SIZE / 2f < 640);
    }
}
