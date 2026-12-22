package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The little reader (#904, D217): a nameless child reads the book and is seen only through red-pencil drawings, typed by hand as
 * grids ({@code art/ui/book/child}) and shipped one picture each ({@code tools/child_drawings.py}). This class knows where each
 * lies on the 640x360 book and draws it at a whole-number scale: in the margins of "The tale so far", under the words of three
 * lore pages; on the two leaves of the Forest chapter, where the book tells it and in the reader; on the last page after the ending; and over the right leaf of the fifth death. The regions are cut once, so a frame
 * allocates nothing.
 */
public final class ChildMarks {
    /** The drawings' sizes in grid pixels (the {@code CHILD_DRAWINGS} of {@code tools/sprite_layouts.py}). */
    private static final int SUN_WIDTH = 25, SUN_HEIGHT = 25, KNIGHT_WIDTH = 29, KNIGHT_HEIGHT = 36, SMALL_KNIGHT_WIDTH = 25,
        SMALL_KNIGHT_HEIGHT = 26, WITCH_WIDTH = 25, WITCH_HEIGHT = 30, DEAD_WIDTH = 56, DEAD_HEIGHT = 27,
        GUARDIAN_WIDTH = 37, GUARDIAN_HEIGHT = 40, SCRIBBLES_WIDTH = 48, SCRIBBLES_HEIGHT = 34;

    /** A drawing: its file and its size in grid pixels. */
    public enum Drawing {
        SUN("sun", SUN_WIDTH, SUN_HEIGHT), KNIGHT("knight", KNIGHT_WIDTH, KNIGHT_HEIGHT),
        KNIGHT_SMALL("knight-small", SMALL_KNIGHT_WIDTH, SMALL_KNIGHT_HEIGHT), WITCH("witch", WITCH_WIDTH, WITCH_HEIGHT),
        DEAD("dead", DEAD_WIDTH, DEAD_HEIGHT), GUARDIAN("guardian", GUARDIAN_WIDTH, GUARDIAN_HEIGHT),
        SCRIBBLES("scribbles", SCRIBBLES_WIDTH, SCRIBBLES_HEIGHT);

        public final String art;
        public final int width, height;

        Drawing(String name, int width, int height) {
            this.art = "images/ui/child-" + name + ".png";
            this.width = width;
            this.height = height;
        }
    }

    /** A drawing at its place: left and top edge on the screen (Y down) and the whole-number scale. */
    public static final class Mark {
        public final Drawing drawing;
        public final float x, top, width, height;

        private Mark(Drawing drawing, float x, float top, int scale) {
            this.drawing = drawing;
            this.x = x;
            this.top = top;
            this.width = drawing.width * scale;
            this.height = drawing.height * scale;
        }

        /** The drawing in the middle of the column of book leaf {@code leaf}, {@code drop} px under the text block's foot. */
        private static Mark foot(Drawing drawing, int leaf, int scale, float drop) {
            float x = IntroBook.columnLeft(leaf) + (int) (IntroBook.COLUMN_WIDTH - drawing.width * scale) / 2;
            return new Mark(drawing, x, IntroPages.PAGE_BOTTOM + drop - drawing.height * scale, scale);
        }

        /**
         * The drawing in the lower outer corner of the text column of lore page {@code page}, {@code drop} px under the text's foot and
         * {@code inset} px in from the column's right edge.
         */
        private static Mark margin(Drawing drawing, int page, int scale, float drop, float inset) {
            float columnRight = IntroBook.columnLeft(TaleSpreads.leafOfPage(page)) + IntroBook.COLUMN_WIDTH - inset;
            return new Mark(drawing, columnRight - drawing.width * scale, IntroPages.PAGE_BOTTOM + drop - drawing.height * scale, scale);
        }
    }

    /** The lore pages the child drew on: the witch under the page about the witch, a sun by the curse, Edgard by his sword. */
    public static final int WITCH_PAGE = 2, SUN_PAGE = 4, KNIGHT_PAGE = 5;
    private static final int WITCH_SCALE = 3, MARGIN_SCALE = 2, ENDING_SCALE = 3, DEAD_SCALE = 4, CHAPTER_SCALE = 3;
    /** The witch stands this much lower, into the foot of the page: at the foot her hat touched the German words (2026-12-10). */
    public static final float WITCH_DROP = 8f;
    /** The drawings on right leaves (the sun, the witch, and since #995 the knight, whose page 5 lies after page 7) step in from the corner, so that 4 px or more stay between them and the page number (#920). */
    public static final float WITCH_INSET = 4f, SUN_INSET = 11f, KNIGHT_INSET = 27f;
    private static final Mark WITCH = Mark.margin(Drawing.WITCH, WITCH_PAGE, WITCH_SCALE, WITCH_DROP, WITCH_INSET),
        SUN = Mark.margin(Drawing.SUN, SUN_PAGE, MARGIN_SCALE, 0f, SUN_INSET),
        KNIGHT = Mark.margin(Drawing.KNIGHT_SMALL, KNIGHT_PAGE, MARGIN_SCALE, 0f, KNIGHT_INSET);
    /** The guardian stands this much lower, into the foot of the page: at the foot its antlers touched the English words. */
    public static final float GUARDIAN_DROP = 8f;
    /** The Forest chapter's two leaves (#1181): the guardian under the first, scribbles under the second. */
    private static final int FOREST_LEAF = TaleSpreads.firstLeafOfEntry(TaleSpreads.FOREST_CHAPTER);
    private static final Mark GUARDIAN = Mark.foot(Drawing.GUARDIAN, FOREST_LEAF, CHAPTER_SCALE, GUARDIAN_DROP),
        SCRIBBLES = Mark.foot(Drawing.SCRIBBLES, FOREST_LEAF + 1, CHAPTER_SCALE, 0f);
    /** The sun and the knight on the last page, under the closing word. */
    public static final Mark ENDING_SUN = new Mark(Drawing.SUN, 64f, 130f, ENDING_SCALE),
        ENDING_KNIGHT = new Mark(Drawing.KNIGHT, 160f, 150f, ENDING_SCALE);
    /** Edgard lying dead, in the middle of the right leaf. */
    public static final Mark DEAD = new Mark(Drawing.DEAD, 354f, 96f, DEAD_SCALE);

    private final TextureRegion[] regions = new TextureRegion[Drawing.values().length];

    public ChildMarks(Assets assets) {
        for (Drawing drawing : Drawing.values()) regions[drawing.ordinal()] = assets.region(drawing.art, 0, 0, drawing.width, drawing.height);
    }

    /** The drawing in the margin of lore page {@code page}, or null for a page the child left alone. */
    public static Mark margin(int page) {
        if (page == WITCH_PAGE) return WITCH;
        if (page == SUN_PAGE) return SUN;
        if (page == KNIGHT_PAGE) return KNIGHT;
        return null;
    }

    /** The drawing on leaf {@code leaf} of the book (a chapter's leaf or a lore page), or null for a leaf the child left alone. */
    public static Mark leaf(int leaf) {
        if (leaf == FOREST_LEAF) return GUARDIAN;
        if (leaf == FOREST_LEAF + 1) return SCRIBBLES;
        if (leaf >= TaleSpreads.bookLeafCount()) return null;
        return margin(TaleSpreads.pageOf(TaleSpreads.entryOfLeaf(leaf)));
    }

    /** Draws {@code mark} at {@code alpha}; the batch is left white. */
    public void draw(Batch batch, Mark mark, float alpha) {
        batch.setColor(1f, 1f, 1f, alpha);
        batch.draw(regions[mark.drawing.ordinal()], mark.x, mark.top, mark.width, mark.height);
        batch.setColor(Color.WHITE);
    }
}
