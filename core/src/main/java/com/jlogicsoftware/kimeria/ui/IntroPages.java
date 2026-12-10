package com.jlogicsoftware.kimeria.ui;

/**
 * The opening, the chapters and the ending cut into static pages (#336), one page per leaf of the book (D133, D217): the
 * breaks are the author's, never the font's.
 */
public final class IntroPages {
    /** Measures one paragraph wrapped at the column width, in the story font (the game passes {@code Overlay.storyHeight}). */
    public interface Measure { float height(String paragraph); }

    /** Distance from the screen top to the first line, and the room a leaf may use (the page-turn cue sits below it). */
    public static final float TEXT_TOP = 40f, MAX_HEIGHT = 264f;
    /** The lowest a leaf's text may reach, from the screen top. */
    public static final float PAGE_BOTTOM = TEXT_TOP + MAX_HEIGHT;
    /** The lowest the text of a numbered leaf (the leaves of {@link TaleSpreads}) may reach: its number stands below (#920, D215). */
    public static final float NUMBERED_BOTTOM = 290f;

    private final String[] paragraphs;
    private final float[] tops, heights;
    private final int[] firsts; // firsts[page] .. firsts[page + 1] - 1; one extra entry closes the last page

    private IntroPages(String[] paragraphs, float[] tops, float[] heights, int[] firsts) {
        this.paragraphs = paragraphs; this.tops = tops; this.heights = heights; this.firsts = firsts;
    }

    /**
     * One page per leaf, each leaf a text of paragraphs ({@code \n\n}). Paragraphs are {@code gap} apart from the first line at
     * {@code top}; a leaf taller than {@link #PAGE_BOTTOM} allows is an error, never a silent overflow.
     */
    public static IntroPages ofLeaves(String[] leaves, Measure measure, float top, float gap) {
        float room = PAGE_BOTTOM - top;
        java.util.ArrayList<String> parts = new java.util.ArrayList<>();
        int[] firsts = new int[leaves.length + 1];
        for (int leaf = 0; leaf < leaves.length; leaf++) {
            firsts[leaf] = parts.size();
            parts.addAll(java.util.Arrays.asList(leaves[leaf].split("\n\n")));
        }
        firsts[leaves.length] = parts.size();
        String[] paragraphs = parts.toArray(new String[0]);
        float[] heights = new float[paragraphs.length], tops = new float[paragraphs.length];
        for (int leaf = 0; leaf < leaves.length; leaf++) {
            float used = 0f;
            for (int i = firsts[leaf]; i < firsts[leaf + 1]; i++) {
                heights[i] = measure.height(paragraphs[i]);
                tops[i] = top + used;
                used += heights[i] + gap;
            }
            float bottom = used - gap;
            if (bottom > room) throw new IllegalStateException("Leaf " + (leaf + 1) + " is " + bottom + " px high, a leaf holds " + room + ": " + leaves[leaf]);
        }
        return new IntroPages(paragraphs, tops, heights, firsts);
    }

    /** The page that holds {@code paragraph}. */
    public int pageOf(int paragraph) {
        int page = 0;
        while (end(page) <= paragraph) page++;
        return page;
    }

    public int pageCount() { return firsts.length - 1; }
    public int paragraphCount() { return paragraphs.length; }
    public int first(int page) { return firsts[page]; }
    /** One past the last paragraph of {@code page}. */
    public int end(int page) { return firsts[page + 1]; }
    public String paragraph(int index) { return paragraphs[index]; }
    /** Distance from the screen top to the paragraph's first line. */
    public float top(int index) { return tops[index]; }
    public float height(int index) { return heights[index]; }
    /** Bottom edge (from the screen top) of the last paragraph on {@code page}. */
    public float bottom(int page) { int last = end(page) - 1; return tops[last] + heights[last]; }
}
