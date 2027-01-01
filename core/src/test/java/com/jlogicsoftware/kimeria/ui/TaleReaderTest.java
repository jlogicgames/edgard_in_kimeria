package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The tale so far (#775, D191, D200): the registry of spreads, the reader built from a mask of the ones told, its navigation and fade,
 * and every spread fitting its book page in all five languages. Every leaf carries its page number (#920, D215), in the reader, in the
 * opening and in a chapter's spread.
 */
class TaleReaderTest {
    private Files previousFiles;

    @BeforeEach void files() {
        GdxNativesLoader.load();
        previousFiles = Gdx.files;
        Gdx.files = new HeadlessFiles();
    }

    @AfterEach void restore() { Gdx.files = previousFiles; }

    private static Overlay overlay() { return new Overlay(fontAssets(), 640, 360, null); }

    private static Assets fontAssets() {
        return new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
    }

    private static Assets stubAssets() {
        return new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
    }

    private static TaleReader reader(int mask, boolean instant) {
        return TaleReader.open(mask, TaleSpreads.ALL_PAGES, 0, 0, Language.ENGLISH, overlay(), stubAssets(), instant); // every page read: opens on the first spread
    }

    /** A reader that opens as the game's does: {@code pagesRead} pages already read, {@code last} the spread the player left the book on. */
    private static TaleReader reader(int mask, int pagesRead, int last) {
        return TaleReader.open(mask, pagesRead, last, 0, Language.ENGLISH, overlay(), stubAssets(), true);
    }

    /** The mask of a run that holds the pages in {@code pages} (bit n - 1 is page n) after the opening. */
    private static int held(int pages) { return TaleSpreads.OPENING_MASK | TaleSpreads.spreadsOfPages(pages); }

    /** A reader of the whole book with no art: only the model and the arrows. */
    private static TaleReader plain(boolean instant) {
        return new TaleReader(TaleSpreads.ALL_MASK, 0, null, null, instant, null, new TextureRegion());
    }

    // ---- the registry ----

    @Test void theBookHoldsTheOpeningThenTheTutorialsWordsAndTheWitchThenThePagesThenTheRestOfTheForest() {
        List<Msg> leaves = new ArrayList<>();
        for (int leaf = 0; leaf < TaleSpreads.bookLeafCount(); leaf++) leaves.add(TaleSpreads.bookLeaf(leaf));
        List<Msg> catalogued = new ArrayList<>();
        for (Msg message : Msg.values()) if (message.name().startsWith("INTRO_LEAF_")) catalogued.add(message);
        catalogued.addAll(List.of(Msg.HEALER_TALE_FAIRY, Msg.HEALER_TALE_FAIRY, Msg.HEALER_FIRST_DEATH, Msg.HEALER_FIRST_DEATH, // what the healer says in the tutorial follows the opening (#1251)
            Msg.HEALER_TALE_PRAISE, Msg.EDGARD_TALE_READY, Msg.HEALER_TALE_HEROES, Msg.HEALER_TALE_BLESSING, Msg.HEALER_TALE_BLESSING, Msg.HEALER_TALE_WITCH));
        for (int page : new int[]{1, 2, 3, 4, 7, 5, 8, 6}) catalogued.add(Msg.valueOf("LORE_PAGE_" + page)); // pages 7 and 8 lie after pages 4 and 5 (#995)
        catalogued.addAll(List.of(Msg.HEALER_TALE_FIREGIFT, Msg.HEALER_TALE_FIREGIFT, Msg.CHAPTER_FOREST_LEAF_1, Msg.CHAPTER_FOREST_LEAF_2, Msg.CHAPTER_WOLVES_LEAF_1, Msg.CHAPTER_WOLVES_LEAF_2,
            Msg.HEALER_TALE_DEN, Msg.HEALER_TALE_DEN, Msg.CHAPTER_OWLS_LEAF_1, Msg.CHAPTER_OWLS_LEAF_2, Msg.HEALER_TALE_TABLET, Msg.HEALER_TALE_TABLET, Msg.LORE_PAGE_9, Msg.LORE_PAGE_10)); // the Swamp's pages come last (#805)
        assertEquals(catalogued, leaves, "every leaf in the order of the tale (a new leaf key must be registered)");
        for (Msg message : Msg.values()) if (message.name().matches("(INTRO_LEAF|LORE_PAGE|CHAPTER)_.*")) assertTrue(leaves.contains(message), message + " is in the book");
        assertEquals(2, TaleSpreads.PAGE_FIRST, "the opening is two spreads (#772, D186)");
        assertEquals(TaleSpreads.PAGE_FIRST + TaleSpreads.PAGE_COUNT + 3 + 8, TaleSpreads.count(), "the opening, the ten pages (#777, D199, #995, #805): one entry each, the three chapters (D200, D293) and the healer's seven pieces, the thread's told in two ways (#1227)");
        assertEquals(13, TaleSpreads.FAIRY, "the healer's pieces take the bits after page 8");
        assertEquals(20, TaleSpreads.THREAD_BOSS, "to bit 20");
        assertEquals(TaleSpreads.PAGE_FIRST + TaleSpreads.EARLY_PAGES, TaleSpreads.FOREST_CHAPTER, "the chapter is the entry right after pages 1 to 6: the next bit of the saved mask");
        assertEquals(TaleSpreads.FOREST_CHAPTER + 3, TaleSpreads.LATE_PAGE_FIRST, "pages 7 and 8 take the two bits after the last chapter: no saved mask changes meaning (#995)");
        assertEquals(8, TaleSpreads.FOREST_CHAPTER, "the saved mask keeps its bits: opening 0 and 1, page n (1 to 6) is bit n + 1, the chapter bit 8, pages 7 and 8 bits 11 and 12");
    }

    @Test void theBookIsEighteenSpreadsOfTwoLeavesAndEveryLeafIsPlaced() {
        assertEquals(36, TaleSpreads.bookLeafCount());
        assertEquals(0, TaleSpreads.bookLeafCount() % TaleSpreads.LEAVES_PER_SPREAD, "a whole number of spreads: a one-leaf entry must come in pairs (D200)");
        assertEquals(18, TaleSpreads.bookSpreads());
        Set<String> seen = new HashSet<>();
        for (int spread = 0; spread < TaleSpreads.bookSpreads(); spread++)
            for (int side = 0; side < TaleSpreads.LEAVES_PER_SPREAD; side++) {
                int leaf = TaleSpreads.leafOf(spread, side);
                assertEquals(spread * 2 + side, leaf);
                assertTrue(seen.add(TaleSpreads.leafText(TaleSpreads.ALL_MASK, leaf, Language.ENGLISH)), "leaf " + leaf + " has words of its own");
                assertTrue(TaleSpreads.entryOfLeaf(leaf) < TaleSpreads.count());
            }
        assertEquals(TaleSpreads.bookLeafCount(), seen.size());
        TaleReader book = reader(0, true);
        assertEquals(18, book.spreadCount(), "the reader always has the whole book");
    }

    @Test void theLorePagesFollowTheWitchOnFixedLeavesInTheOrderOfTheTale() {
        for (int page = 1; page <= TaleSpreads.PAGE_COUNT; page++) {
            int leaf = TaleSpreads.leafOfPage(page);
            assertEquals(Msg.valueOf("LORE_PAGE_" + page), TaleSpreads.bookLeaf(leaf), "page " + page + " is its own key");
            assertEquals(TaleSpreads.entryOfPage(page), TaleSpreads.entryOfLeaf(leaf));
            assertEquals(page, TaleSpreads.pageOf(TaleSpreads.entryOfLeaf(leaf)));
        }
        int[] tale = {1, 2, 3, 4, 7, 5, 8, 6}; // the order of the tale (#995): 1|2, 3|4, 7|5, 8|6 on the eighth to eleventh spreads (#1251)
        for (int i = 0; i < tale.length; i++) {
            assertEquals(PAGES_SPREAD + i / 2, TaleSpreads.spreadOfPage(tale[i]), "page " + tale[i]);
            assertEquals(i % 2, TaleSpreads.leafOfPage(tale[i]) % 2, "page " + tale[i] + " on the left leaf for an even place, the right for an odd");
        }
        assertEquals(11, TaleSpreads.LATE_PAGE_FIRST, "pages 7 and 8 are bits 11 and 12");
        assertEquals(1 << 11, TaleSpreads.spreadsOfPages(1 << 6));
        assertEquals(1 << 12, TaleSpreads.spreadsOfPages(1 << 7));
        assertEquals(0b11000000, TaleSpreads.pagesOf(1 << 11 | 1 << 12));
        assertEquals(21, TaleSpreads.SWAMP_PAGE_FIRST, "pages 9 and 10 are bits 21 and 22, after the healer's: no saved mask changes meaning (#805)");
        assertEquals(1 << 21 | 1 << 22, TaleSpreads.spreadsOfPages(0b11 << 8));
        assertEquals(0b11 << 8, TaleSpreads.pagesOf(1 << 21 | 1 << 22));
        assertEquals(0, TaleSpreads.pagesOf(TaleSpreads.HEALER_MASK), "no piece of the healer's reads as a page");
        assertEquals(17, TaleSpreads.spreadOfPage(9), "the Swamp's pages share the last spread");
        assertEquals(17, TaleSpreads.spreadOfPage(10));
        assertEquals(0, TaleSpreads.pageOf(0), "the opening is no page");
        assertEquals(0, TaleSpreads.pageOf(TaleSpreads.count()), "no entry past the registry is a page");
        assertEquals(0, TaleSpreads.pageOf(TaleSpreads.FOREST_CHAPTER), "the chapter is no page: never found, never unread");
        assertEquals(0b100, TaleSpreads.pagesOf(TaleSpreads.spreadsOfPages(0b100)), "pages and entries convert both ways");
        assertEquals(TaleSpreads.PAGES_MASK, TaleSpreads.spreadsOfPages(TaleSpreads.ALL_PAGES));
        assertEquals(0, TaleSpreads.PAGES_MASK & TaleSpreads.OPENING_MASK, "pages and the opening never share a bit");
        assertEquals(0, TaleSpreads.CHAPTERS_MASK & (TaleSpreads.PAGES_MASK | TaleSpreads.OPENING_MASK), "nor does a chapter share one with them");
        assertEquals(TaleSpreads.ALL_MASK, TaleSpreads.OPENING_MASK | TaleSpreads.PAGES_MASK | TaleSpreads.CHAPTERS_MASK | TaleSpreads.HEALER_MASK, "every entry is the opening, a page, a chapter or a piece of the healer's");
        assertEquals(0, TaleSpreads.pagesOf(TaleSpreads.CHAPTERS_MASK), "a chapter bit is no page in a page mask");
    }

    @Test void theOpeningIsCutFromTheRegistry() {
        for (Language language : Language.values()) {
            String[] opening = TaleSpreads.openingLeaves(language);
            assertArrayEquals(new String[]{Msg.INTRO_LEAF_1.t(language), Msg.INTRO_LEAF_2.t(language), Msg.INTRO_LEAF_3.t(language), Msg.INTRO_LEAF_4.t(language)}, opening, language.code());
        }
        assertEquals(0b11, TaleSpreads.OPENING_MASK);
        assertEquals(TaleSpreads.ALL_MASK & TaleSpreads.OPENING_MASK, TaleSpreads.OPENING_MASK, "the opening's entries are among them all");
    }

    @Test void theOpeningUnlocksASpreadWhenItsFirstLeafHasStarted() {
        assertEquals(0, TaleSpreads.openingMask(0), "nothing started: nothing told");
        assertEquals(0b01, TaleSpreads.openingMask(1), "the first leaf of the first spread");
        assertEquals(0b01, TaleSpreads.openingMask(2), "its second leaf tells nothing more");
        assertEquals(0b11, TaleSpreads.openingMask(3), "the first leaf of the second spread");
        assertEquals(0b11, TaleSpreads.openingMask(4));
        assertEquals(0b11, TaleSpreads.openingMask(99));
    }

    // ---- the healer's pieces (#1227, D328) ----

    @Test void aPieceOfTheHealersIsHeldByItsOwnBitAndLiesOnItsLeavesPageByPage() {
        int[] entries = {TaleSpreads.FAIRY, TaleSpreads.THREAD, TaleSpreads.FAREWELL, TaleSpreads.WITCH, TaleSpreads.FIRE, TaleSpreads.DEN, TaleSpreads.TABLET};
        int[] firstPage = {5, 7, 9, 14, 23, 29, 33}, leaves = {2, 2, 5, 1, 2, 2, 2}; // the card, pages counted from 1
        for (int i = 0; i < entries.length; i++) {
            int mask = TaleSpreads.bit(entries[i]);
            for (int leaf = 0; leaf < TaleSpreads.bookLeafCount(); leaf++)
                assertEquals(leaf >= firstPage[i] - 1 && leaf < firstPage[i] - 1 + leaves[i], TaleSpreads.leafHeld(mask, leaf), "entry " + entries[i] + " page " + (leaf + 1));
            String[] words = TaleSpreads.entryLeaves(entries[i], Language.UKRAINIAN);
            assertEquals(leaves[i], words.length);
            for (int at = 0; at < words.length; at++) {
                assertEquals(words[at], TaleSpreads.leafText(mask, firstPage[i] - 1 + at, Language.UKRAINIAN));
                assertFalse(words[at].contains("\n\n"), "one page of the dialogue a leaf");
            }
            assertEquals(0, TaleSpreads.pagesOf(mask), "never a lore page");
            assertEquals(0, TaleSpreads.pageOf(entries[i]));
        }
    }

    @Test void theThreadsLeavesCarryTheWordsThePlayerHeard() {
        int leaf = TaleSpreads.leafOfLine(Msg.HEALER_FIRST_DEATH, 0);
        assertEquals(leaf, TaleSpreads.leafOfLine(Msg.HEALER_TALE_THREAD_BOSS, 0), "one place in the book for both ways");
        for (int part = 0; part < 2; part++) {
            assertEquals(Msg.HEALER_FIRST_DEATH.t(Language.ENGLISH).split("\n\n")[part], TaleSpreads.leafText(TaleSpreads.bit(TaleSpreads.THREAD), leaf + part, Language.ENGLISH));
            assertEquals(Msg.HEALER_TALE_THREAD_BOSS.t(Language.ENGLISH).split("\n\n")[part], TaleSpreads.leafText(TaleSpreads.bit(TaleSpreads.THREAD_BOSS), leaf + part, Language.ENGLISH));
            assertTrue(TaleSpreads.leafHeld(TaleSpreads.bit(TaleSpreads.THREAD_BOSS), leaf + part));
        }
        TaleReader book = TaleReader.open(TaleSpreads.bit(TaleSpreads.THREAD_BOSS), TaleSpreads.ALL_PAGES, leaf / 2, 0, Language.ENGLISH, overlay(), stubAssets(), true);
        assertTrue(book.pages(leaf / 2, 0).paragraph(0).startsWith("Before you go in"));
    }

    // ---- the whole book is there, held leaves carry text, the rest are torn ----

    @Test void aMaskWithNoPagesShowsTheOpeningAndSixTornSpreads() {
        TaleReader book = reader(TaleSpreads.OPENING_MASK, true);
        for (int spread = 0; spread < 2; spread++)
            for (int side = 0; side < 2; side++) assertTrue(book.leafHeld(spread, side), "opening spread " + spread + " leaf " + side);
        for (int spread = 2; spread < 8; spread++)
            for (int side = 0; side < 2; side++) {
                assertFalse(book.leafHeld(spread, side), "spread " + spread + " leaf " + side + " is torn out");
                assertNull(book.pages(spread, side), "a torn leaf has no layout and so no text");
            }
        TaleReader empty = reader(0, true);
        for (int spread = 0; spread < 8; spread++) for (int side = 0; side < 2; side++) assertFalse(empty.leafHeld(spread, side), "nothing told, nothing held");
    }

    @Test void eachPageLandsOnItsFixedLeafInAnyOrderOfFinding() {
        int[] order = {0, 1, 2, 3, 4, 5, 6, 7};
        permute(order, 0, found -> {
            int pages = 0;
            for (int page : found) {
                pages |= 1 << page;
                int mask = held(pages);
                for (int n = 0; n < TaleSpreads.PAGE_COUNT; n++) {
                    boolean has = (pages >> n & 1) != 0;
                    assertEquals(has, TaleSpreads.leafHeld(mask, TaleSpreads.leafOfPage(n + 1)), "page " + (n + 1) + " after finding " + Arrays.toString(found));
                }
                for (int leaf = 0; leaf < 4; leaf++) assertTrue(TaleSpreads.leafHeld(mask, leaf), "the opening stays");
            }
        });
        TaleReader book = reader(held(1 << 4 | 1 << 0 | 1 << 2), true); // pages 5, 1 and 3, found in that order
        assertTrue(book.leafHeld(PAGES_SPREAD, 0), "page 1: eighth spread, left");
        assertFalse(book.leafHeld(PAGES_SPREAD, 1), "page 2 is still torn");
        assertTrue(book.leafHeld(PAGES_SPREAD + 1, 0), "page 3: ninth spread, left");
        assertFalse(book.leafHeld(PAGES_SPREAD + 1, 1));
        assertTrue(book.leafHeld(PAGES_SPREAD + 2, 1), "page 5: tenth spread, right (page 7 lies before it, #995)");
        assertFalse(book.leafHeld(PAGES_SPREAD + 2, 0));
        assertNotNull(book.pages(PAGES_SPREAD, 0));
        assertNull(book.pages(PAGES_SPREAD, 1));
        assertEquals(0b11, TaleSpreads.pagesOnSpread(held(0b111111), PAGES_SPREAD), "pages 1 and 2 share a spread");
        assertEquals(0b10, TaleSpreads.pagesOnSpread(held(1 << 1), PAGES_SPREAD), "only the page held counts");
        assertEquals(0, TaleSpreads.pagesOnSpread(TaleSpreads.ALL_MASK, 0), "the opening carries no page");
    }

    private static final int PAGES_SPREAD = 7, CHAPTER_SPREAD = 12, CHAPTER_BIT = 1 << TaleSpreads.FOREST_CHAPTER;

    @Test void theForestChapterFollowsThePagesAndBothItsLeavesAreTornUntilTheRunHasToldIt() {
        assertEquals(CHAPTER_SPREAD * 2, TaleSpreads.leafOfLine(Msg.HEALER_TALE_FIREGIFT, 1) + 1, "the spread right after the healer's fire, as the forest tells them");
        assertEquals(Msg.CHAPTER_FOREST_LEAF_1, TaleSpreads.bookLeaf(TaleSpreads.leafOf(CHAPTER_SPREAD, 0)), "left leaf");
        assertEquals(Msg.CHAPTER_FOREST_LEAF_2, TaleSpreads.bookLeaf(TaleSpreads.leafOf(CHAPTER_SPREAD, 1)), "right leaf");
        assertEquals(TaleSpreads.FOREST_CHAPTER, TaleSpreads.entryOfLeaf(TaleSpreads.leafOf(CHAPTER_SPREAD, 0)));
        assertEquals(TaleSpreads.FOREST_CHAPTER, TaleSpreads.entryOfLeaf(TaleSpreads.leafOf(CHAPTER_SPREAD, 1)), "one entry, one bit, two leaves");
        TaleReader untold = reader(TaleSpreads.ALL_MASK & ~CHAPTER_BIT, true); // everything else held
        for (int spread = 0; spread < CHAPTER_SPREAD; spread++) for (int side = 0; side < 2; side++) assertTrue(untold.leafHeld(spread, side), "spread " + spread + " is held");
        for (int side = 0; side < 2; side++) {
            assertFalse(untold.leafHeld(CHAPTER_SPREAD, side), "the chapter is torn out until it is told, like an unfound page");
            assertNull(untold.pages(CHAPTER_SPREAD, side), "and carries no text");
        }
        TaleReader told = reader(TaleSpreads.ALL_MASK, true);
        for (int side = 0; side < 2; side++) assertTrue(told.leafHeld(CHAPTER_SPREAD, side), "held once told: both leaves at once");
        assertEquals(CHAPTER_BIT | CHAPTER_BIT << 1 | CHAPTER_BIT << 2, TaleSpreads.CHAPTERS_MASK, "the chapters' bits follow the pages' (bits 8 to 10)");
    }

    @Test void aToldChapterIsLaidOutAsTheStoryFlowLaysItAndDrawsNoTornLeaf() {
        for (Language language : Language.values()) {
            TaleReader book = TaleReader.open(TaleSpreads.OPENING_MASK | CHAPTER_BIT, TaleSpreads.ALL_PAGES, CHAPTER_SPREAD, 0, language, overlay(), stubAssets(), true);
            assertEquals(CHAPTER_SPREAD, book.spread(), "left on the chapter, opened on the chapter");
            String[] leaves = TaleSpreads.entryLeaves(TaleSpreads.FOREST_CHAPTER, language);
            assertEquals(2, leaves.length);
            for (int side = 0; side < 2; side++) {
                assertEquals(leaves[side], book.pages(CHAPTER_SPREAD, side).paragraph(0), language.code());
                assertEquals(IntroPages.TEXT_TOP, book.pages(CHAPTER_SPREAD, side).top(0));
            }
        }
        Overlay overlay = overlay();
        TaleReader book = TaleReader.open(TaleSpreads.OPENING_MASK | CHAPTER_BIT, TaleSpreads.ALL_PAGES, CHAPTER_SPREAD, 0, Language.ENGLISH, overlay, stubAssets(), true);
        NoopBatch batch = new NoopBatch();
        batch.record(16);
        overlay.beginFrame();
        book.render(batch, overlay);
        assertEquals(4, overlay.queuedBlocks(), "the told chapter queues its two texts and its two numbers");
        for (int i = 0; i < batch.drawnCount(); i++) assertNotEquals(IntroBook.LEAF_WIDTH, (int) batch.drawnWidth(i), "no torn leaf on a told chapter");
        TaleReader torn = TaleReader.open(TaleSpreads.OPENING_MASK, TaleSpreads.ALL_PAGES, CHAPTER_SPREAD, 0, Language.ENGLISH, overlay, stubAssets(), true);
        NoopBatch tornBatch = new NoopBatch();
        tornBatch.record(16);
        overlay.beginFrame();
        torn.render(tornBatch, overlay);
        assertOnlyTheNumbersAreQueued(overlay, torn, "an untold chapter has no text");
        int leaves = 0;
        for (int i = 0; i < tornBatch.drawnCount(); i++) if (tornBatch.drawnWidth(i) == IntroBook.LEAF_WIDTH) leaves++;
        assertEquals(2, leaves, "both its leaves are torn");
    }

    @Test void theChapterIsNeverAnUnreadItemAndOpeningItMarksNothing() {
        assertEquals(0, TaleSpreads.pagesOnSpread(TaleSpreads.ALL_MASK, CHAPTER_SPREAD), "the chapter carries no page");
        assertEquals(0, reader(TaleSpreads.OPENING_MASK | CHAPTER_BIT, TaleSpreads.ALL_PAGES, CHAPTER_SPREAD).pagesShown(), "so showing it reads nothing");
        assertEquals(0, TaleReader.startSpread(TaleSpreads.OPENING_MASK | CHAPTER_BIT, 0, 0), "a told chapter is no news: the reader opens on the first spread, not on it");
        assertEquals(3, TaleReader.startSpread(TaleSpreads.OPENING_MASK | CHAPTER_BIT, 0, 3), "or where the player left it");
        assertEquals(CHAPTER_SPREAD, TaleReader.startSpread(TaleSpreads.OPENING_MASK | CHAPTER_BIT, 0, CHAPTER_SPREAD), "the chapter is where they left it");
        assertEquals(PAGES_SPREAD, TaleReader.startSpread(held(1) | CHAPTER_BIT, 0, CHAPTER_SPREAD), "an unread page still wins over the last spread, chapter or not");
    }

    @Test void theLaterChaptersLieInTheOrderOfTheForestEachHeldByItsOwnBit() {
        Msg[][] keys = {{Msg.CHAPTER_WOLVES_LEAF_1, Msg.CHAPTER_WOLVES_LEAF_2}, {Msg.CHAPTER_OWLS_LEAF_1, Msg.CHAPTER_OWLS_LEAF_2}};
        int[] entries = {TaleSpreads.WOLVES_CHAPTER, TaleSpreads.OWLS_CHAPTER}, spreads = {CHAPTER_SPREAD + 1, CHAPTER_SPREAD + 3}; // the dens' piece lies between them
        for (int i = 0; i < keys.length; i++) {
            int spread = spreads[i];
            TaleReader only = reader(TaleSpreads.bit(entries[i]), true);
            for (int side = 0; side < 2; side++) {
                assertEquals(keys[i][side], TaleSpreads.bookLeaf(TaleSpreads.leafOf(spread, side)));
                assertTrue(only.leafHeld(spread, side));
                assertFalse(only.leafHeld(spreads[1 - i], side), "the other one stays torn");
                assertFalse(only.leafHeld(CHAPTER_SPREAD, side), "and so does the guardian's");
            }
        }
    }

    private static void permute(int[] a, int from, java.util.function.Consumer<int[]> each) {
        if (from == a.length) { each.accept(a.clone()); return; }
        for (int i = from; i < a.length; i++) {
            int t = a[from]; a[from] = a[i]; a[i] = t;
            permute(a, from + 1, each);
            t = a[from]; a[from] = a[i]; a[i] = t;
        }
    }

    @Test void theLeavesAreLaidOutAsTheOpeningDidOneColumnPerLeaf() {
        TaleReader reader = reader(TaleSpreads.ALL_MASK, false);
        for (int spread = 0; spread < 8; spread++) {
            for (int side = 0; side < 2; side++) {
                IntroPages pages = reader.pages(spread, side);
                assertEquals(1, pages.pageCount(), "one page per leaf");
                assertEquals(IntroPages.TEXT_TOP, pages.top(pages.first(0)), "every leaf starts at the same height");
                assertEquals(TaleSpreads.leafText(TaleSpreads.ALL_MASK, TaleSpreads.leafOf(spread, side), Language.ENGLISH), pages.paragraph(pages.first(0)));
            }
        }
    }

    @Test void everyLeafFitsItsBookPageInEveryLanguage() {
        Overlay overlay = overlay();
        for (Language language : Language.values()) {
            TaleReader reader = TaleReader.open(TaleSpreads.ALL_MASK, TaleSpreads.ALL_PAGES, 0, 0, language, overlay, stubAssets(), false);
            assertEquals(18, reader.spreadCount(), language.code());
            for (int spread = 0; spread < reader.spreadCount(); spread++)
                for (int side = 0; side < 2; side++) {
                    IntroPages pages = reader.pages(spread, side);
                    assertTrue(pages.bottom(0) <= IntroPages.PAGE_BOTTOM, language.code() + " spread " + spread + " leaf " + side + " ends at " + pages.bottom(0));
                }
        }
    }

    // ---- the draw: a torn leaf shows no text ----

    @Test void aTornLeafIsDrawnOverTheBookAndQueuesNoText() {
        Overlay overlay = overlay();
        NoopBatch batch = new NoopBatch();
        batch.record(16);
        TaleReader book = reader(TaleSpreads.OPENING_MASK, 0, 2); // spread 2: both leaves torn
        assertEquals(2, book.spread());
        overlay.beginFrame();
        book.render(batch, overlay);
        assertOnlyTheNumbersAreQueued(overlay, book, "no words on a torn leaf: nothing to translate");
        int torn = 0;
        for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnWidth(i) == IntroBook.LEAF_WIDTH) { torn++; assertEquals(IntroBook.LEAF_TOP, batch.drawnY(i)); }
        assertEquals(2, torn, "the left and the right torn leaf: two draws of a leaf's width over the book");
        boolean left = false, right = false;
        for (int i = 0; i < batch.drawnCount(); i++) {
            if (batch.drawnWidth(i) != IntroBook.LEAF_WIDTH) continue;
            if (batch.drawnX(i) == IntroBook.SPINE_X - IntroBook.LEAF_WIDTH) left = true;
            if (batch.drawnX(i) == IntroBook.SPINE_X) right = true;
        }
        assertTrue(left && right, "one torn leaf on each side of the spine");

        TaleReader first = reader(TaleSpreads.OPENING_MASK, 0, 0);
        NoopBatch plain = new NoopBatch();
        plain.record(16);
        overlay.beginFrame();
        first.render(plain, overlay);
        assertEquals(4, overlay.queuedBlocks(), "a held leaf queues its text beside its number");
        for (int i = 0; i < plain.drawnCount(); i++) assertNotEquals(IntroBook.LEAF_WIDTH, (int) plain.drawnWidth(i), "no torn leaf where both are held");
    }

    @Test void onlyTheMissingLeafOfASpreadIsTorn() {
        Overlay overlay = overlay();
        TaleReader book = reader(held(1 << 1), 0, 0); // page 2 found, and opened on: the right leaf of its spread is held, the left is torn
        NoopBatch batch = new NoopBatch();
        batch.record(16);
        overlay.beginFrame();
        book.render(batch, overlay);
        int tornDraws = 0;
        for (int i = 0; i < batch.drawnCount(); i++)
            if (batch.drawnWidth(i) == IntroBook.LEAF_WIDTH) { tornDraws++; assertEquals(IntroBook.SPINE_X - IntroBook.LEAF_WIDTH, batch.drawnX(i), "the left leaf"); }
        assertEquals(1, tornDraws, "one torn draw");
        assertEquals(3, overlay.queuedBlocks(), "page 2's text is on the right leaf; the other two blocks are the numbers");
    }

    /** The picture each leaf-wide draw of one frame came from, by its left edge: the two torn leaves of a still spread, or what lies under and on a turning leaf. */
    private static List<String> tornArt(TaleReader book, java.util.Map<TextureRegion, String> cut, float x) {
        NoopBatch batch = new NoopBatch();
        batch.record(64);
        Overlay overlay = overlay();
        overlay.beginFrame();
        book.render(batch, overlay);
        List<String> found = new ArrayList<>();
        for (int i = 0; i < batch.drawnCount(); i++)
            if (batch.drawnWidth(i) == IntroBook.LEAF_WIDTH && batch.drawnX(i) == x) found.add(cut.get(batch.drawnRegion(i)));
        return found;
    }

    /** #1288: no leaf lies under the last one, so torn out it shows the binding, still and while a leaf turns over it; every other torn leaf shows the next. */
    @Test void onlyTheTornLastLeafShowsTheBinding() {
        java.util.Map<TextureRegion, String> cut = new java.util.IdentityHashMap<>();
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                TextureRegion region = new TextureRegion();
                cut.put(region, path);
                return region;
            }
        };
        int last = TaleSpreads.bookSpreads() - 1;
        float left = IntroBook.SPINE_X - IntroBook.LEAF_WIDTH, right = IntroBook.SPINE_X;
        TaleReader book = TaleReader.open(TaleSpreads.OPENING_MASK, TaleSpreads.ALL_PAGES, last - 1, 0, Language.ENGLISH, overlay(), assets, false);
        assertEquals(List.of(IntroBook.TORN_ART), tornArt(book, cut, right), "page 34: the next leaf");
        for (boolean back : new boolean[]{false, true}) {
            assertTrue(back ? book.previous() : book.next());
            book.update(IntroScreen.FLIP_SECONDS / 4f);
            assertTrue(tornArt(book, cut, right).contains(IntroBook.TORN_LAST_ART), "the binding lies open beside the turning leaf, back: " + back);
            book.update(IntroScreen.FLIP_SECONDS);
            assertEquals(List.of(back ? IntroBook.TORN_ART : IntroBook.TORN_LAST_ART), tornArt(book, cut, right), "the book lies still, back: " + back);
            assertEquals(List.of(IntroBook.TORN_ART), tornArt(book, cut, left), "a left leaf always has the next one under it");
        }
        TaleReader whole = TaleReader.open(TaleSpreads.ALL_MASK, TaleSpreads.ALL_PAGES, last, 0, Language.ENGLISH, overlay(), assets, true);
        assertEquals(List.of(), tornArt(whole, cut, right), "held, the last page covers the binding");
    }

    /** #1288: the key's name by the exit sign takes its ink from the page under it, all through a turn in both directions. */
    @Test void theSpreadUnderTheKeyIsTheOneTheTurningLeafLeavesInSight() {
        TaleReader book = reader(TaleSpreads.ALL_MASK, false);
        assertEquals(0, book.spreadUnderKey());
        for (boolean back : new boolean[]{false, true}) {
            assertTrue(back ? book.previous() : book.next());
            assertEquals(back ? 1 : 0, book.spreadUnderKey(), "the turn begins, back: " + back);
            for (int i = 0; i < 2; i++) { // the leaf on its way over the right page, then over the left one
                book.update(IntroScreen.FLIP_SECONDS * 0.4f);
                assertEquals(1, book.spreadUnderKey(), "the later spread's right page is in sight, back: " + back);
            }
            book.update(IntroScreen.FLIP_SECONDS);
            assertEquals(book.spread(), book.spreadUnderKey());
        }
        assertEquals(0, book.spread());
    }

    // ---- the page numbers (#920, D215) ----

    /** The characters of a prebuilt block, in the order they were added. */
    private static String written(BitmapFontCache block) {
        StringBuilder text = new StringBuilder();
        for (GlyphLayout layout : block.getLayouts())
            for (GlyphLayout.GlyphRun run : layout.runs)
                for (BitmapFont.Glyph glyph : run.glyphs) text.append((char) glyph.id);
        return text.toString();
    }

    private static final int FLOATS_PER_VERTEX = 5, VERTICES_PER_GLYPH = 4, COLOUR = 2;

    /** Left, top, right and bottom of the glyph quads of a block on the 640x360 screen, Y down; the text pass itself is Y up. */
    static float[] bounds(BitmapFontCache block) {
        float[] vertices = block.getVertices();
        float left = Float.MAX_VALUE, top = Float.MAX_VALUE, right = -Float.MAX_VALUE, bottom = -Float.MAX_VALUE;
        for (int i = 0; i < written(block).length() * VERTICES_PER_GLYPH * FLOATS_PER_VERTEX; i += FLOATS_PER_VERTEX) {
            float x = vertices[i], y = 360f - vertices[i + 1];
            left = Math.min(left, x);
            right = Math.max(right, x);
            top = Math.min(top, y);
            bottom = Math.max(bottom, y);
        }
        return new float[]{left, top, right, bottom};
    }

    private static int rgb(BitmapFontCache block) {
        Color color = new Color();
        Color.abgr8888ToColor(color, block.getVertices()[COLOUR]);
        return Color.rgb888(color);
    }

    private static void assertOnlyTheNumbersAreQueued(Overlay overlay, TaleReader book, String message) {
        assertEquals(2, overlay.queuedBlocks(), message);
        for (int side = 0; side < 2; side++) assertSame(book.pageNumber(book.spread(), side), overlay.queuedBlock(side), message);
    }

    private static final int HELD_INK = 0x2a1a10, TORN_INK = 0x1a0e07, BOARD_INK = 0xa69168;
    private static final String[] NUMBERS = java.util.stream.IntStream.rangeClosed(1, 36).mapToObj(n -> n + "/36").toArray(String[]::new);

    @Test void everyLeafCarriesItsNumberHeldOrTorn() {
        assertEquals(NUMBERS.length, TaleSpreads.bookLeafCount());
        for (int mask : new int[]{0, TaleSpreads.OPENING_MASK, held(1 << 4 | 1 << 1), TaleSpreads.ALL_MASK}) {
            TaleReader book = reader(mask, true);
            for (int spread = 0; spread < book.spreadCount(); spread++)
                for (int side = 0; side < 2; side++) {
                    int leaf = TaleSpreads.leafOf(spread, side);
                    BitmapFontCache number = book.pageNumber(spread, side);
                    String where = "mask " + mask + " leaf " + leaf;
                    assertEquals(NUMBERS[leaf], written(number), where);
                    int torn = leaf == NUMBERS.length - 1 ? BOARD_INK : TORN_INK; // the last one stands on the binding's board (#1288)
                    assertEquals(book.leafHeld(spread, side) ? HELD_INK : torn, rgb(number), where + " ink");
                }
        }
        assertEquals("5/36", NUMBERS[TaleSpreads.firstLeafOfEntry(TaleSpreads.FAIRY)], "the fairy follows the opening's four pages (#1251)");
        assertEquals("15/36", NUMBERS[TaleSpreads.leafOfPage(1)], "lore page 1 is page 15 of the book");
        assertEquals("25/36", NUMBERS[TaleSpreads.firstLeafOfEntry(TaleSpreads.FOREST_CHAPTER)], "the first chapter is pages 25 and 26");
    }

    @Test void aNumberStandsInTheBottomOuterCornerOfItsLeaf() {
        TaleReader book = reader(0, true);
        for (int spread = 0; spread < book.spreadCount(); spread++)
            for (int side = 0; side < 2; side++) {
                float[] box = bounds(book.pageNumber(spread, side));
                String where = "spread " + spread + " leaf " + side + " at " + Arrays.toString(box);
                assertEquals(IntroBook.NUMBER_TOP, box[1], where);
                assertEquals(IntroBook.NUMBER_TOP + FontSizes.CAP_HEIGHT, box[3], where + ": digit rows 297 to 306");
                if (side == 0) assertEquals(IntroBook.NUMBER_LEFT, box[0], where);
                else assertEquals(IntroBook.NUMBER_RIGHT, box[2], where);
            }
        assertEquals(37f, bounds(book.pageNumber(5, 0))[2] - IntroBook.NUMBER_LEFT, "\"11 / 12\": 3 px each side of the slash");
        assertEquals(38f, IntroBook.NUMBER_RIGHT - bounds(book.pageNumber(5, 1))[0], "\"12 / 12\"");
    }

    @Test void bothNumbersAreWholeAtOnceWhileNewWordsStillFadeIn() {
        Overlay overlay = overlay();
        TaleReader book = reader(TaleSpreads.ALL_MASK, false);
        book.fresh(TaleSpreads.ALL_PAGES);
        while (book.spread() < TaleSpreads.spreadOfPage(1)) book.next();
        book.update(IntroScreen.FLIP_SECONDS); // the leaf has just landed on two pages not read yet
        assertEquals(-1f, book.flight());
        overlay.beginFrame();
        book.render(new NoopBatch(), overlay);
        assertEquals(0f, book.textAlpha(book.spread(), 0));
        assertOnlyTheNumbersAreQueued(overlay, book, "the spread has just appeared");
        assertEquals(1f, alpha(overlay.queuedBlock(0)), 0.01f);
    }

    private static float alpha(BitmapFontCache block) {
        Color color = new Color();
        Color.abgr8888ToColor(color, block.getVertices()[COLOUR]);
        return color.a;
    }

    /** The numbers queued by a story's frame, with their alpha, such as "1/12@1.0 2/12@1.0". */
    private static String shown(IntroScreen story, Overlay overlay) {
        overlay.beginFrame();
        story.render(new NoopBatch(), overlay);
        StringBuilder shown = new StringBuilder();
        for (int i = 0; i < overlay.queuedBlocks(); i++) {
            String text = written(overlay.queuedBlock(i));
            if (text.matches("\\d+/\\d+")) shown.append(text).append('@').append(Math.round(alpha(overlay.queuedBlock(i)) * 10) / 10f).append(' ');
        }
        return shown.toString().trim();
    }

    /** The numbers of a story's turning frame, part by part: the page on the left, the one on the right, the leaf in flight. */
    private String turned(IntroScreen story) {
        StringBuilder parts = new StringBuilder();
        Overlay spy = new Overlay(fontAssets(), 640, 360, null) {
            @Override public void flushText(com.badlogic.gdx.graphics.g2d.Batch batch, float across) {
                if (parts.length() > 0) parts.append(" | ");
                StringBuilder part = new StringBuilder();
                for (int i = 0; i < queuedBlocks(); i++) {
                    String text = written(queuedBlock(i));
                    if (text.matches("\\d+/\\d+")) part.append(text).append(' ');
                }
                parts.append(part.toString().trim());
                super.flushText(batch, across);
            }
        };
        spy.beginFrame();
        story.render(new NoopBatch(), spy);
        return parts.toString();
    }

    private static IntroScreen opening(Overlay overlay, boolean instant) {
        return IntroScreen.openBook(TaleSpreads.openingLeaves(Language.ENGLISH), TaleSpreads.firstLeafOfEntry(0), overlay, stubAssets(), instant);
    }

    /** Shows the open leaf whole and waits out the lock, then presses. */
    private static void readOn(IntroScreen story) {
        story.update(30f);
        story.update(IntroScreen.INPUT_LOCK_SECONDS);
        assertTrue(story.turn());
    }

    @Test void theOpeningShowsTheSameNumbersAndTheyTurnWithTheirLeaves() {
        Overlay overlay = overlay();
        IntroScreen story = opening(overlay, false);
        assertEquals("1/36@1.0 2/36@1.0", shown(story, overlay), "printed on the page: there while the book fades in from black");
        story.update(IntroScreen.FADE_IN_SECONDS);
        assertEquals("1/36@1.0 2/36@1.0", shown(story, overlay), "both, before a word of either leaf");
        readOn(story); // the spread turns
        for (float part : new float[]{0.25f, 0.5f}) {
            story.update(IntroScreen.FLIP_SECONDS * part);
            assertTrue(story.flight() > 0f);
            assertEquals("", shown(story, overlay), "nothing is left for the still page: every part of the turn draws its own numbers");
            assertEquals(part < 0.5f ? "1/36 2/36 | 3/36 4/36 | 1/36 2/36" : "1/36 2/36 | 3/36 4/36 | 3/36 4/36", turned(story), "the page, the page, the leaf");
        }
        story.update(IntroScreen.FLIP_SECONDS);
        assertEquals(-1f, story.flight());
        assertEquals("3/36@1.0 4/36@1.0", shown(story, overlay), "the next pair as the leaf lands");
        story.skip();
        story.update(IntroScreen.FADE_OUT_SECONDS / 2f);
        assertEquals("3/36@1.0 4/36@1.0", shown(story, overlay), "under the black fade, as the words are");
        story.update(IntroScreen.FADE_OUT_SECONDS);
        assertEquals("", shown(story, overlay));
    }

    @Test void theChapterSpreadAndTheReaderGiveALeafTheSameNumber() {
        Overlay overlay = overlay();
        int first = TaleSpreads.firstLeafOfEntry(TaleSpreads.FOREST_CHAPTER);
        IntroScreen chapter = IntroScreen.openBook(TaleSpreads.entryLeaves(TaleSpreads.FOREST_CHAPTER, Language.ENGLISH), first, overlay,
            stubAssets(), true);
        chapter.update(IntroScreen.FADE_IN_SECONDS);
        assertEquals("25/36@1.0 26/36@1.0", shown(chapter, overlay), "not 1 and 2");
        TaleReader book = reader(TaleSpreads.ALL_MASK, true);
        assertEquals(ChildMarks.Drawing.GUARDIAN, chapter.mark(0).drawing, "the child drew where the chapter is told too");
        assertEquals(ChildMarks.Drawing.SCRIBBLES, chapter.mark(1).drawing);
        for (int side = 0; side < 2; side++) {
            assertEquals(written(book.pageNumber(CHAPTER_SPREAD, side)), written(chapter.pageNumber(side)));
            assertArrayEquals(bounds(book.pageNumber(CHAPTER_SPREAD, side)), bounds(chapter.pageNumber(side)), "the same spot");
        }
        IntroScreen story = opening(overlay, true);
        for (int leaf = 0; leaf < 4; leaf++) assertEquals(written(book.pageNumber(leaf / 2, leaf % 2)), written(story.pageNumber(leaf)));
    }

    /** #1181: the told chapter draws each drawing with its own leaf, not only holds it. */
    @Test void theToldChapterDrawsEachDrawingWithTheWordsOfItsLeaf() {
        Overlay overlay = overlay();
        IntroScreen chapter = IntroScreen.openBook(TaleSpreads.entryLeaves(TaleSpreads.FOREST_CHAPTER, Language.ENGLISH),
            TaleSpreads.firstLeafOfEntry(TaleSpreads.FOREST_CHAPTER), overlay, stubAssets(), false);
        chapter.update(IntroScreen.FADE_IN_SECONDS);
        chapter.update(IntroScreen.WAVE_SECONDS / 2f);
        int guardian = (int) chapter.mark(0).width, scribbles = (int) chapter.mark(1).width;
        assertEquals(1, drawnOfWidth(chapter, overlay, guardian), "the guardian with the first leaf");
        assertEquals(0, drawnOfWidth(chapter, overlay, scribbles), "nothing on the leaf whose words have not begun");
        chapter.update(IntroScreen.WAVE_SECONDS);
        assertEquals(1, drawnOfWidth(chapter, overlay, guardian), "the first stays");
        assertEquals(1, drawnOfWidth(chapter, overlay, scribbles), "the scribbles with the second leaf");
    }

    private static int drawnOfWidth(IntroScreen story, Overlay overlay, int width) {
        NoopBatch batch = new NoopBatch();
        batch.record(32);
        overlay.beginFrame();
        story.render(batch, overlay);
        int found = 0;
        for (int i = 0; i < batch.drawnCount(); i++) if ((int) batch.drawnWidth(i) == width) found++;
        return found;
    }

    // ---- where the reader opens ----

    @Test void itOpensOnTheSpreadOfTheFirstUnreadPageElseWhereThePlayerLeftIt() {
        int allRead = TaleSpreads.ALL_PAGES;
        assertEquals(0, TaleReader.startSpread(TaleSpreads.OPENING_MASK, 0, 0), "nothing found, first visit: the first spread");
        assertEquals(3, TaleReader.startSpread(TaleSpreads.OPENING_MASK, 0, 3), "nothing unread: where the player left it");
        assertEquals(PAGES_SPREAD, TaleReader.startSpread(held(1 << 0), 0, 4), "a new page 1 wins over the last spread");
        assertEquals(PAGES_SPREAD + 1, TaleReader.startSpread(held(1 << 3), 0, 0), "page 4 is on the ninth spread");
        assertEquals(PAGES_SPREAD, TaleReader.startSpread(held(1 << 5 | 1 << 1), 0, 0), "the first unread in the order of the tale: page 2, not page 6");
        assertEquals(PAGES_SPREAD + 3, TaleReader.startSpread(held(1 << 5 | 1 << 1), 1 << 1, 0), "page 2 read: page 6 is next, on the eleventh spread");
        assertEquals(PAGES_SPREAD + 2, TaleReader.startSpread(held(1 << 6 | 1 << 4), 1 << 4, 0), "page 7 lies before page 5 in the book (#995): the tenth spread");
        assertEquals(PAGES_SPREAD + 2, TaleReader.startSpread(held(1 << 6 | 1 << 4), 0, 0), "found 5 then 7, the first unread in the order of the tale is page 5, on the same spread");
        assertEquals(1, TaleReader.startSpread(held(allRead), allRead, 1), "every page held is read: the last spread left");
        assertEquals(PAGES_SPREAD + 3, TaleReader.startSpread(held(allRead), 0b00011111, 0), "pages 6 to 8 unread: page 6 comes first in the tale, on the eleventh spread");
        assertEquals(0, TaleReader.startSpread(TaleSpreads.OPENING_MASK, 0, -3), "a spread outside the book is the first");
        assertEquals(17, TaleReader.startSpread(TaleSpreads.OPENING_MASK, 0, 99), "or the last");
        assertEquals(0, TaleReader.startSpread(TaleSpreads.OPENING_MASK, TaleSpreads.ALL_PAGES, 0), "a page read but no longer held (lost with its room) is no news");
        TaleReader opened = reader(held(1 << 2), 0, 0);
        assertEquals(PAGES_SPREAD + 1, opened.spread(), "the reader built from it starts there");
        assertEquals(0b100, opened.pagesShown(), "and shows page 3");
        assertEquals(0, reader(TaleSpreads.OPENING_MASK, 0, 0).pagesShown(), "the opening is no page");
    }

    // ---- navigation ----

    @Test void nextAndPreviousClampAtTheEndsAndNeverLeave() {
        TaleReader reader = reader(TaleSpreads.OPENING_MASK, true);
        assertEquals(0, reader.spread());
        assertTrue(reader.previous(), "the map lies before the first spread (D318)");
        assertEquals(TaleReader.MAP_SPREAD, reader.spread());
        assertFalse(reader.previous(), "nothing before the map");
        assertEquals(0, reader.pagesShown(), "the map carries no page");
        assertTrue(reader.next());
        assertEquals(0, reader.spread());
        for (int spread = 1; spread < 18; spread++) { assertTrue(reader.next()); assertEquals(spread, reader.spread(), "torn spreads are turned to like any other"); }
        assertFalse(reader.next(), "nothing after the last spread");
        assertEquals(17, reader.spread());
        assertTrue(reader.previous());
        assertEquals(16, reader.spread());
        TaleReader empty = reader(0, true);
        assertEquals(18, empty.spreadCount(), "even a run that told nothing has the whole book, torn out");
        assertDoesNotThrow(() -> empty.render(new NoopBatch(), overlay()), "a book of torn leaves draws");
        assertDoesNotThrow(() -> reader(TaleSpreads.ALL_MASK, true).render(new NoopBatch(), overlay()), "a full book draws");
    }

    @Test void whatHasBeenToldTurnsWithItsWordsAndNeverFades() {
        TaleReader reader = reader(TaleSpreads.ALL_MASK, false);
        assertEquals(1f, reader.textAlpha(0, 0), "whole the moment the book opens (the author, 2026-12-10)");
        assertEquals(-1f, reader.flight());
        assertTrue(reader.next());
        assertEquals(0f, reader.flight(), "the leaf lifts off the right page");
        reader.update(IntroScreen.FLIP_SECONDS / 4f);
        assertEquals(0.25f, reader.flight(), 0.001f);
        for (int spread = 0; spread < 2; spread++) for (int side = 0; side < 2; side++) assertEquals(1f, reader.textAlpha(spread, side));
        assertTrue(reader.previous());
        assertEquals(0.25f, reader.flight(), 0.001f, "a turn back takes the leaf from where it is");
        reader.update(IntroScreen.FLIP_SECONDS / 2f);
        assertEquals(-1f, reader.flight());
        assertTrue(reader.previous(), "to the map, on the same leaf");
        reader.update(IntroScreen.FLIP_SECONDS);
        assertFalse(reader.previous());
        assertEquals(-1f, reader.flight(), "a refused turn changes nothing");

        TaleReader instant = reader(TaleSpreads.ALL_MASK, true);
        assertTrue(instant.next());
        assertEquals(-1f, instant.flight(), "no leaf flies with instant text");
    }

    @Test void aPageNotReadYetFadesInOnceItsSpreadLiesOpenAndOnlyTheFirstTime() {
        TaleReader reader = reader(TaleSpreads.ALL_MASK, false);
        reader.fresh(1); // page 1; page 2 beside it has been read
        int spread = TaleSpreads.spreadOfPage(1);
        while (reader.spread() < spread) reader.next();
        assertEquals(0f, reader.textAlpha(spread, 0), "not on the leaf that brings it");
        assertEquals(1f, reader.textAlpha(spread, 1), "a page read before comes with the leaf");
        reader.update(IntroScreen.FLIP_SECONDS);
        assertEquals(0f, reader.textAlpha(spread, 0));
        reader.update(IntroScreen.PAGE_TURN_SECONDS / 2f);
        assertEquals(0.5f, reader.textAlpha(spread, 0), 0.001f);
        reader.update(IntroScreen.PAGE_TURN_SECONDS);
        assertEquals(1f, reader.textAlpha(spread, 0));
        reader.next();
        assertEquals(1f, reader.textAlpha(spread, 0), "it leaves with its leaf");
        reader.previous();
        assertEquals(1f, reader.textAlpha(spread, 0), "and is told now");

        TaleReader instant = reader(TaleSpreads.ALL_MASK, true);
        instant.fresh(1);
        assertEquals(1f, instant.textAlpha(spread, 0));
    }

    @Test void aNegativeStepAgesNothing() {
        TaleReader reader = reader(TaleSpreads.ALL_MASK, false);
        reader.next();
        reader.update(-5f);
        assertEquals(0f, reader.flight());
    }

    // ---- the arrows ----

    /** The arrows drawn by one render: the widths of the draws on the arrows' line, back's mirrored (negative). */
    private List<Float> arrows(TaleReader reader, NoopBatch batch) {
        batch.record(64);
        reader.render(batch, overlay());
        List<Float> widths = new ArrayList<>();
        for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnY(i) == BookNav.ARROW_TOP) widths.add(batch.drawnWidth(i));
        return widths;
    }

    @Test void anArrowShowsOnlyWhereASpreadWaits() {
        TaleReader reader = plain(true);
        NoopBatch batch = new NoopBatch();
        float back = -BookNav.ARROW_WIDTH, next = BookNav.ARROW_WIDTH;
        assertEquals(List.of(back, next), arrows(reader, batch), "the first spread: the map behind it and the next spread");
        reader.previous();
        assertEquals(List.of(next), arrows(reader, batch), "the map: only forward");
        while (reader.next()) { }
        assertEquals(List.of(back), arrows(reader, batch), "the last spread: only back");
    }
}
