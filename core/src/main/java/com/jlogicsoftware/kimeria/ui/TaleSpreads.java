package com.jlogicsoftware.kimeria.ui;

import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;

/**
 * The tale so far (#775, D191, D200): the one ordered list of every entry of the book the player can be told, the opening's two
 * spreads, the eight lore pages (#777, D199, #995) and the three chapters of the forest (#776, D192, D293). An entry is one or two leaves (each a catalog key of the tale
 * voice). The book of the pause menu's reader ({@link TaleReader}) is the leaves of the entries in order, two to a spread, so it always has
 * {@link #bookSpreads} spreads of two leaves: the opening's four, then pages 1 and 2, 3 and 4, 7 and 5, 8 and 6, each page at its fixed place whatever
 * order it was found in, then the chapters' two leaves each, in the order of the story.
 * The opening is cut from this list ({@link #openingLeaves}), so there is one source for what the book says.
 * <p>What a run has been told is an {@code int} bitmask over this list (bit {@code i} is entry {@code i}); it is run state,
 * kept with the level save ({@code SavedProgress}). A leaf whose entry is not in the mask is drawn torn out and carries no text.
 * <p><b>How a later chapter registers (#805):</b> a chapter is a two-leaf entry told once at its seam. Append its row to
 * {@link #SPREADS} after the last chapter (in the order of the story), name its entry next to {@link #OWLS_CHAPTER}, add the entry to
 * {@link #CHAPTERS_MASK}, give it a key in {@code Settings} and add its row to {@code ChapterSeam}, the one table the game reads to open
 * it, save it and restore it. {@link #ALL_MASK} grows with the list and the book by whole spreads (pinned by
 * {@code TaleReaderTest.theBookIsEightSpreadsOfTwoLeavesAndEveryLeafIsPlaced}: the leaf count stays even).
 * The healer's short pieces (#773) would be one-leaf entries and must come in pairs. An entry is never reordered or removed once a
 * build has shipped, because saved masks index this list.
 */
public final class TaleSpreads {
    /** The entries, in book order: the opening's two spreads (#772, D186), two leaves each, the pages, one leaf each, then the chapters, two leaves each. */
    private static final Msg[][] SPREADS = {
        {Msg.INTRO_LEAF_1, Msg.INTRO_LEAF_2},
        {Msg.INTRO_LEAF_3, Msg.INTRO_LEAF_4},
        {Msg.LORE_PAGE_1}, {Msg.LORE_PAGE_2}, {Msg.LORE_PAGE_3}, {Msg.LORE_PAGE_4}, {Msg.LORE_PAGE_5}, {Msg.LORE_PAGE_6},
        {Msg.CHAPTER_FOREST_LEAF_1, Msg.CHAPTER_FOREST_LEAF_2},
        {Msg.CHAPTER_WOLVES_LEAF_1, Msg.CHAPTER_WOLVES_LEAF_2},
        {Msg.CHAPTER_OWLS_LEAF_1, Msg.CHAPTER_OWLS_LEAF_2},
        {Msg.LORE_PAGE_7}, {Msg.LORE_PAGE_8},
    };
    /**
     * The entries in the order the leaves lie in the book (#995): the registry above keeps every entry at its saved bit, the book reads in
     * the order of the tale, so pages 7 and 8, which were found last, lie after pages 4 and 5: opening, opening, 1 and 2, 3 and 4, 7 and 5, 8 and 6, the chapters.
     */
    private static final int[] BOOK_ORDER = {0, 1, 2, 3, 4, 5, 11, 6, 12, 7, 8, 9, 10};
    /** How many spreads the opening has: they come first in {@link #SPREADS}. */
    private static final int OPENING_SPREADS = 2;
    /**
     * The lore pages (#777, D199, #995) are one entry of one leaf each: pages 1 to 6 follow the opening, page {@code n} is entry
     * {@code PAGE_FIRST + n - 1}; pages 7 and 8 were added last and take the last two bits, {@code LATE_PAGE_FIRST} and the next, so no
     * saved mask changes its meaning. The book reads them in the order of the tale ({@code BOOK_ORDER}) whatever order they were found in.
     */
    public static final int PAGE_FIRST = OPENING_SPREADS, EARLY_PAGES = 6, LATE_PAGE_FIRST = 11, PAGE_COUNT = 8;
    /**
     * The chapters (#776, D192, D200, D293) follow the pages, one two-leaf entry each, in the order of the story: the guardian, the wolves,
     * the owls. A chapter is held once the run has told it (its flag is the truth, {@code KimeriaGame.chapterBits}), never found, and
     * never an unread item: it opens by itself in the story flow.
     */
    public static final int FOREST_CHAPTER = PAGE_FIRST + EARLY_PAGES, WOLVES_CHAPTER = FOREST_CHAPTER + 1, OWLS_CHAPTER = WOLVES_CHAPTER + 1;
    /** Every chapter entry in the registry's mask: the bits {@code KimeriaGame} gives a restored run from the chapters' flags. */
    public static final int CHAPTERS_MASK = 1 << FOREST_CHAPTER | 1 << WOLVES_CHAPTER | 1 << OWLS_CHAPTER;
    /** The opening's entries, every page (bit n - 1 is page n) and the pages' entries in the registry's mask, and every entry there is. */
    public static final int OPENING_MASK = (1 << OPENING_SPREADS) - 1, ALL_PAGES = (1 << PAGE_COUNT) - 1, ALL_MASK = (1 << SPREADS.length) - 1,
        EARLY_PAGES_MASK = (1 << EARLY_PAGES) - 1, PAGES_MASK = EARLY_PAGES_MASK << PAGE_FIRST | (ALL_PAGES >> EARLY_PAGES) << LATE_PAGE_FIRST;

    /** Leaves in a spread of the open book. */
    public static final int LEAVES_PER_SPREAD = 2;
    /** Per leaf of the book, in book order: the registry entry it belongs to (its bit in the mask) and its place in that entry. */
    private static final int[] LEAF_ENTRY, LEAF_IN_ENTRY;

    static {
        int leaves = 0;
        for (Msg[] entry : SPREADS) leaves += entry.length;
        if (BOOK_ORDER.length != SPREADS.length) throw new IllegalStateException("The book places every entry once");
        LEAF_ENTRY = new int[leaves];
        LEAF_IN_ENTRY = new int[leaves];
        int at = 0;
        for (int entry : BOOK_ORDER)
            for (int leaf = 0; leaf < SPREADS[entry].length; leaf++) { LEAF_ENTRY[at] = entry; LEAF_IN_ENTRY[at++] = leaf; }
    }

    private TaleSpreads() { }

    /** How many leaves the book has (every leaf of every entry), whether told or not. */
    public static int bookLeafCount() { return LEAF_ENTRY.length; }

    /** How many spreads of two leaves the book has: nine (the leaf count is even, pinned by a test). */
    public static int bookSpreads() { return LEAF_ENTRY.length / LEAVES_PER_SPREAD; }

    /** The book's leaf (0 is the left leaf of the first spread) that is leaf {@code side} (0 left, 1 right) of {@code spread}. */
    public static int leafOf(int spread, int side) { return spread * LEAVES_PER_SPREAD + side; }

    /** The registry entry, and so the mask bit, that leaf {@code leaf} of the book belongs to. */
    public static int entryOfLeaf(int leaf) { return LEAF_ENTRY[leaf]; }

    /** The catalog key of leaf {@code leaf} of the book. */
    public static Msg bookLeaf(int leaf) { return SPREADS[LEAF_ENTRY[leaf]][LEAF_IN_ENTRY[leaf]]; }

    /** True when leaf {@code leaf} of the book is held in {@code mask}: told (the opening) or found (a page); otherwise it is torn out. */
    public static boolean leafHeld(int mask, int leaf) { return told(mask, LEAF_ENTRY[leaf]); }

    /** The first leaf of the book that registry entry {@code entry} is written on. */
    public static int firstLeafOfEntry(int entry) {
        for (int leaf = 0; leaf < LEAF_ENTRY.length; leaf++) if (LEAF_ENTRY[leaf] == entry) return leaf;
        throw new IllegalArgumentException("No entry " + entry);
    }

    /** The book's leaf that carries page {@code page} (1 to {@link #PAGE_COUNT}), at its fixed place. */
    public static int leafOfPage(int page) { return firstLeafOfEntry(entryOfPage(page)); }

    /** The registry entry (the bit in the mask) of page {@code page} (1 to {@link #PAGE_COUNT}). */
    public static int entryOfPage(int page) { return page <= EARLY_PAGES ? PAGE_FIRST + page - 1 : LATE_PAGE_FIRST + page - EARLY_PAGES - 1; }

    /** The spread of the book that page {@code page} (1 to {@link #PAGE_COUNT}) is on. */
    public static int spreadOfPage(int page) { return leafOfPage(page) / LEAVES_PER_SPREAD; }

    /** The pages (bit {@code n - 1} is page {@code n}) held in {@code mask} that are on spread {@code spread}. */
    public static int pagesOnSpread(int mask, int spread) {
        int pages = 0;
        for (int side = 0; side < LEAVES_PER_SPREAD; side++) {
            int entry = LEAF_ENTRY[leafOf(spread, side)];
            if (told(mask, entry) && pageOf(entry) > 0) pages |= 1 << (pageOf(entry) - 1);
        }
        return pages;
    }

    public static int count() { return SPREADS.length; }

    /** The leaves of registry entry {@code entry} in {@code language}, in order: what a chapter's seam tells (such as {@link #FOREST_CHAPTER}). */
    public static String[] entryLeaves(int entry, Language language) {
        Msg[] keys = SPREADS[entry];
        String[] texts = new String[keys.length];
        for (int i = 0; i < keys.length; i++) texts[i] = keys[i].t(language);
        return texts;
    }

    /** The entries of the lore pages held, from a mask of pages (bit {@code n - 1} is page {@code n}): the same bits in the registry's mask. */
    public static int spreadsOfPages(int pages) { return (pages & EARLY_PAGES_MASK) << PAGE_FIRST | (pages & ALL_PAGES) >> EARLY_PAGES << LATE_PAGE_FIRST; }

    /** The pages (bit {@code n - 1} is page {@code n}) in a registry mask: the inverse of {@link #spreadsOfPages}. */
    public static int pagesOf(int mask) { return (mask >> PAGE_FIRST & EARLY_PAGES_MASK) | (mask >> LATE_PAGE_FIRST & ALL_PAGES >> EARLY_PAGES) << EARLY_PAGES; }

    /** The page (1 to {@link #PAGE_COUNT}) a registry spread carries, or 0 when the spread is not a lore page. */
    public static int pageOf(int spread) {
        if (spread >= PAGE_FIRST && spread < PAGE_FIRST + EARLY_PAGES) return spread - PAGE_FIRST + 1;
        return spread >= LATE_PAGE_FIRST && spread < SPREADS.length ? spread - LATE_PAGE_FIRST + EARLY_PAGES + 1 : 0;
    }

    /** The bit of {@code spread} in a mask. */
    public static int bit(int spread) { return 1 << spread; }

    /** True when {@code spread} is in {@code mask}; a bit outside the registry is never a spread. */
    public static boolean told(int mask, int spread) { return spread >= 0 && spread < SPREADS.length && (mask & bit(spread)) != 0; }

    /**
     * The opening's leaves in {@code language}: every leaf of its spreads, in order (the book of the New Game, one text per leaf).
     */
    public static String[] openingLeaves(Language language) {
        int leaves = 0;
        for (int spread = 0; spread < OPENING_SPREADS; spread++) leaves += SPREADS[spread].length;
        String[] texts = new String[leaves];
        int at = 0;
        for (int spread = 0; spread < OPENING_SPREADS; spread++)
            for (Msg key : SPREADS[spread]) texts[at++] = key.t(language);
        return texts;
    }

    /**
     * The opening's spreads whose left leaf has started when {@code leavesStarted} leaves of the opening have (the highest started
     * leaf plus one): the opening unlocks a spread the moment its first leaf appears. Allocation free: it runs every frame.
     */
    public static int openingMask(int leavesStarted) {
        int mask = 0, first = 0;
        for (int spread = 0; spread < OPENING_SPREADS; spread++) {
            if (leavesStarted > first) mask |= bit(spread);
            first += SPREADS[spread].length;
        }
        return mask;
    }
}
