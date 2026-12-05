package com.jlogicsoftware.kimeria.ui;

import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;

/**
 * The tale so far (#775, D191): the one ordered list of every spread of the book the player can be told, the opening's two
 * spreads and the six lore pages (#777, D194). A spread is one or two leaves (each a catalog key of the tale voice), shown on the open book of the pause menu's
 * reader ({@link TaleReader}). The opening is cut from this list ({@link #openingLeaves}), so there is one source for what the
 * book says.
 * <p>What a run has been told is an {@code int} bitmask over this list (bit {@code i} is spread {@code i}); it is run state,
 * kept with the level save ({@code SavedProgress}). Nothing outside the mask is ever shown.
 * <p>The healer's short pieces told in play (#773) and the spreads between the book's seams will register here as short entries:
 * a spread of one leaf, appended after the opening in the order they are told, with the bit set at the moment the piece is told
 * and {@link #ALL_MASK} growing with the list. A one-leaf entry is laid out on the left leaf of the book ({@code TaleReader}).
 * An entry is never reordered or removed once a build has shipped, because saved masks index this list.
 */
public final class TaleSpreads {
    /** The spreads, in book order: the opening's two (#772, D186), two leaves each. */
    private static final Msg[][] SPREADS = {
        {Msg.INTRO_LEAF_1, Msg.INTRO_LEAF_2},
        {Msg.INTRO_LEAF_3, Msg.INTRO_LEAF_4},
        {Msg.LORE_PAGE_1}, {Msg.LORE_PAGE_2}, {Msg.LORE_PAGE_3}, {Msg.LORE_PAGE_4}, {Msg.LORE_PAGE_5}, {Msg.LORE_PAGE_6},
    };
    /** How many spreads the opening has: they come first in {@link #SPREADS}. */
    private static final int OPENING_SPREADS = 2;
    /**
     * The six lore pages (#777, D194) follow the opening, one spread of one leaf each: page {@code n} is spread {@code PAGE_FIRST + n - 1},
     * so the book reads them in the order of the tale whatever order they were found in.
     */
    public static final int PAGE_FIRST = OPENING_SPREADS, PAGE_COUNT = 6;
    /** The opening's spreads, every page (bit n - 1 is page n) and the pages' spreads in the registry's mask, and every spread there is. */
    public static final int OPENING_MASK = (1 << OPENING_SPREADS) - 1, ALL_PAGES = (1 << PAGE_COUNT) - 1, PAGES_MASK = ALL_PAGES << PAGE_FIRST, ALL_MASK = (1 << SPREADS.length) - 1;

    private TaleSpreads() { }

    public static int count() { return SPREADS.length; }

    /** How many leaves (one or two) spread {@code spread} has. */
    public static int leafCount(int spread) { return SPREADS[spread].length; }

    /** The catalog key of leaf {@code leaf} of spread {@code spread}. */
    public static Msg leaf(int spread, int leaf) { return SPREADS[spread][leaf]; }

    /** The spreads of the lore pages held, from a mask of pages (bit {@code n - 1} is page {@code n}): the same bits in the registry's mask. */
    public static int spreadsOfPages(int pages) { return (pages << PAGE_FIRST) & PAGES_MASK; }

    /** The pages (bit {@code n - 1} is page {@code n}) in a registry mask: the inverse of {@link #spreadsOfPages}. */
    public static int pagesOf(int mask) { return (mask & PAGES_MASK) >> PAGE_FIRST; }

    /** The page (1 to 6) a registry spread carries, or 0 when the spread is not a lore page. */
    public static int pageOf(int spread) { return spread >= PAGE_FIRST && spread < PAGE_FIRST + PAGE_COUNT ? spread - PAGE_FIRST + 1 : 0; }

    /** The bit of {@code spread} in a mask. */
    public static int bit(int spread) { return 1 << spread; }

    /** True when {@code spread} is in {@code mask}; a bit outside the registry is never a spread. */
    public static boolean told(int mask, int spread) { return spread >= 0 && spread < SPREADS.length && (mask & bit(spread)) != 0; }

    /** How many spreads {@code mask} holds, unknown bits ignored. */
    public static int toldCount(int mask) { return Integer.bitCount(mask & ALL_MASK); }

    /** The texts of the leaves of {@code spread} in {@code language}. */
    public static String[] leaves(int spread, Language language) {
        String[] texts = new String[SPREADS[spread].length];
        for (int i = 0; i < texts.length; i++) texts[i] = SPREADS[spread][i].t(language);
        return texts;
    }

    /** The registry indices {@code mask} holds, in book order, unknown bits dropped: what the reader shows and nothing else. */
    public static int[] toldSpreads(int mask) {
        int[] told = new int[toldCount(mask)];
        int at = 0;
        for (int spread = 0; spread < SPREADS.length; spread++) if (told(mask, spread)) told[at++] = spread;
        return told;
    }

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
