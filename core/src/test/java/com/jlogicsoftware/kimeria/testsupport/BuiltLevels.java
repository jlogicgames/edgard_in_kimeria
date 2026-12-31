package com.jlogicsoftware.kimeria.testsupport;

import com.jlogicsoftware.kimeria.KimeriaGame;

import java.util.ArrayList;
import java.util.List;

/**
 * The levels whose rooms the room gates judge: the campaign's, and those being built room by room that no campaign plays yet (the Swamp's first,
 * docs/SWAMP_1.md). A room of theirs meets every rule of a room from its first day. The tests of the campaign itself (saves, traces, the baselines
 * of shipped rooms) go on reading {@link KimeriaGame#levelNames()}: there is nothing of an unfinished level in them to break.
 */
public final class BuiltLevels {
    private static final List<String> UNDER_CONSTRUCTION = List.of("swamp-1");

    private BuiltLevels() { }

    /** The campaign's levels in play order, then those under construction. */
    public static List<String> names() {
        List<String> names = new ArrayList<>(KimeriaGame.levelNames());
        for (String level : UNDER_CONSTRUCTION) if (!names.contains(level)) names.add(level);
        return names;
    }
}
