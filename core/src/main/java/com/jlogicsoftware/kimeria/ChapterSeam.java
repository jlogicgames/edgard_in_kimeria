package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.ui.TaleSpreads;

/**
 * The level seams with no healer scene, each with one spread of the book (#776, D192, D292), in the order of the story: the level whose
 * exit opens it, its entry in {@link TaleSpreads} and the key of its "told" flag ({@link SavedProgress#chapterTold}).
 */
public enum ChapterSeam {
    FOREST("forest-1", TaleSpreads.FOREST_CHAPTER, Settings.KEY_FOREST_CHAPTER_TOLD),
    WOLVES("forest-2", TaleSpreads.WOLVES_CHAPTER, Settings.KEY_WOLVES_CHAPTER_TOLD),
    OWLS("forest-3", TaleSpreads.OWLS_CHAPTER, Settings.KEY_OWLS_CHAPTER_TOLD);

    /** {@code values()} copies its array on every call. */
    public static final ChapterSeam[] ALL = values();

    final String level;
    final int entry;
    final String key;

    ChapterSeam(String level, int entry, String key) {
        this.level = level;
        this.entry = entry;
        this.key = key;
    }
}
