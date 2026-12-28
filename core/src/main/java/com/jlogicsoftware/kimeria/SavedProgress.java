package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Preferences;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;

import java.util.List;

/** The saved run, using the platform's Preferences backend: the level to play and the room the hero last entered in it (D226). */
public final class SavedProgress {
    private final Preferences preferences;
    private final int levelCount;
    private int nextLevel = -1;

    public SavedProgress(Preferences preferences, int levelCount) {
        if (levelCount <= 0) throw new IllegalArgumentException("At least one level is required");
        this.preferences = preferences;
        this.levelCount = levelCount;
        reload();
    }

    /** Invalid or removed levels hide Continue, without modifying other preferences. */
    public void reload() {
        nextLevel = -1;
        if (preferences == null || !preferences.contains(Settings.KEY_NEXT_LEVEL)) return;
        try {
            // A save of an older form is no save (D286): it names levels, rooms and pickups another way.
            if (!preferences.contains(Settings.KEY_LEVEL_ORDER) || preferences.getInteger(Settings.KEY_LEVEL_ORDER) != Settings.LEVEL_ORDER) return;
            int saved = preferences.getInteger(Settings.KEY_NEXT_LEVEL);
            if (saved >= 0 && saved < levelCount) nextLevel = saved;
        } catch (ClassCastException | NumberFormatException ignored) {
            // A malformed value is not a playable save either.
        }
    }

    public boolean exists() {
        return nextLevel >= 0;
    }

    public int nextLevelIndex() {
        if (!exists()) throw new IllegalStateException("No playable save");
        return nextLevel;
    }

    /** Saves the start of the next level, with nothing carried into it, and leaves the told spreads as they are ({@link #taleMask}). */
    public void save(int nextLevelIndex) {
        if (nextLevelIndex < 0 || nextLevelIndex >= levelCount) {
            throw new IllegalArgumentException("Invalid next level");
        }
        if (preferences != null) {
            preferences.remove(Settings.KEY_SIDE_TRIP); // a new level begins outside every side room (D205)
            preferences.remove(Settings.KEY_ROOM_SAVE);
            preferences.putInteger(Settings.KEY_NEXT_LEVEL, nextLevelIndex);
            preferences.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
            preferences.flush();
        }
        nextLevel = nextLevelIndex;
    }

    /**
     * The level save with the spreads of the tale the run has told (#775, D191): a bitmask over the {@link TaleSpreads} registry,
     * written in one flush with the level so Continue shows exactly what the save knew.
     */
    public void save(int nextLevelIndex, int taleMask) {
        if (nextLevelIndex < 0 || nextLevelIndex >= levelCount) {
            throw new IllegalArgumentException("Invalid next level");
        }
        if (preferences != null) preferences.putInteger(Settings.KEY_TALE_UNLOCKED, taleMask & TaleSpreads.ALL_MASK);
        save(nextLevelIndex);
    }

    /**
     * The level save as above, and the lore pages whose spread the run has read (#777, D199): a bitmask, bit {@code n - 1} is page
     * {@code n}, written in the same flush ({@link #pagesRead}). The pages the run holds are bits of {@code taleMask} itself
     * ({@link TaleSpreads#PAGES_MASK}).
     */
    public void save(int nextLevelIndex, int taleMask, int pagesRead) {
        if (nextLevelIndex < 0 || nextLevelIndex >= levelCount) {
            throw new IllegalArgumentException("Invalid next level");
        }
        if (preferences != null) preferences.putInteger(Settings.KEY_PAGES_READ, pagesRead & TaleSpreads.ALL_PAGES);
        save(nextLevelIndex, taleMask);
    }

    /**
     * The save of a room (D226): the level as above, and {@code room}, what Continue opens it with, in one flush. The hero is on the main
     * route, so a side trip's mark goes.
     */
    public void save(int levelIndex, int taleMask, int pagesRead, RoomSave room) {
        if (levelIndex < 0 || levelIndex >= levelCount) throw new IllegalArgumentException("Invalid level");
        if (preferences != null) {
            preferences.remove(Settings.KEY_SIDE_TRIP);
            preferences.putInteger(Settings.KEY_PAGES_READ, pagesRead & TaleSpreads.ALL_PAGES);
            preferences.putInteger(Settings.KEY_TALE_UNLOCKED, taleMask & TaleSpreads.ALL_MASK);
            preferences.putString(Settings.KEY_ROOM_SAVE, room.encode());
            preferences.putInteger(Settings.KEY_NEXT_LEVEL, levelIndex);
            preferences.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
            preferences.flush();
        }
        nextLevel = levelIndex;
    }

    /** The room the saved run last entered, or null: an absent or malformed value starts the level from its beginning. */
    public RoomSave room() {
        if (!exists() || preferences == null || !preferences.contains(Settings.KEY_ROOM_SAVE)) return null;
        try {
            return RoomSave.decode(preferences.getString(Settings.KEY_ROOM_SAVE));
        } catch (ClassCastException malformed) {
            return null;
        }
    }

    /** The lore pages the saved run has read; an absent or malformed value is none. */
    public int pagesRead() {
        if (preferences == null || !preferences.contains(Settings.KEY_PAGES_READ)) return 0;
        try {
            return preferences.getInteger(Settings.KEY_PAGES_READ) & TaleSpreads.ALL_PAGES;
        } catch (ClassCastException | NumberFormatException ignored) {
            return 0;
        }
    }

    /**
     * The spreads the saved run has told. Unknown bits (a spread a later build knew) are dropped; an absent key (a save from before
     * the reader existed) or a malformed value is the opening only, which every such run has been told.
     */
    public int taleMask() {
        if (preferences == null || !preferences.contains(Settings.KEY_TALE_UNLOCKED)) return TaleSpreads.OPENING_MASK;
        try {
            return preferences.getInteger(Settings.KEY_TALE_UNLOCKED) & TaleSpreads.ALL_MASK;
        } catch (ClassCastException | NumberFormatException ignored) {
            return TaleSpreads.OPENING_MASK;
        }
    }

    /** Adds what the healer has just told to the saved spreads (#1227), at once like the flags beside it; with no save yet the first room save writes it. */
    public void addTold(int bits) {
        if (preferences == null || !exists()) return;
        preferences.putInteger(Settings.KEY_TALE_UNLOCKED, (taleMask() | bits) & TaleSpreads.ALL_MASK);
        preferences.flush();
    }

    /** Whether the saved run is past the tutorial, whose end the healer's farewell is (#1227): its page is held even by a save from before it was one. */
    public boolean farewellTold() { return past(TUTORIAL_LEVEL); }

    /** Marks that the hero is in the side room {@code side} of level {@code levelIndex} (D205); written at once. */
    public void setSideTrip(int levelIndex, String side) {
        if (preferences == null) return;
        preferences.putString(Settings.KEY_SIDE_TRIP, levelIndex + ":" + side);
        preferences.flush();
    }

    /** The hero is no longer in a side room (D205). */
    public void clearSideTrip() {
        if (preferences == null || !preferences.contains(Settings.KEY_SIDE_TRIP)) return;
        preferences.remove(Settings.KEY_SIDE_TRIP);
        preferences.flush();
    }

    /**
     * The side room the saved run left off in, for the saved next level, or the empty string: an absent, malformed or other-level value is none, so a stale
     * mark simply continues at the level's start (D205).
     */
    public String sideTrip() {
        if (!exists() || preferences == null || !preferences.contains(Settings.KEY_SIDE_TRIP)) return "";
        try {
            String value = preferences.getString(Settings.KEY_SIDE_TRIP);
            int colon = value.indexOf(':');
            if (colon <= 0 || colon == value.length() - 1) return "";
            return Integer.parseInt(value.substring(0, colon)) == nextLevel ? value.substring(colon + 1) : "";
        } catch (ClassCastException | NumberFormatException ignored) {
            return "";
        }
    }

    /** New Game removes the old run; its first save is written as it enters its first room (D226). */
    public void clear() {
        if (preferences != null) {
            preferences.remove(Settings.KEY_NEXT_LEVEL);
            preferences.remove(Settings.KEY_ROOM_SAVE);
            preferences.remove(Settings.KEY_SIDE_TRIP);
            preferences.remove(Settings.KEY_LEVEL_ORDER);
            preferences.remove(Settings.KEY_FIRST_DEATH_TOLD);
            preferences.remove(Settings.KEY_RUN_DEATHS);
            preferences.remove(Settings.KEY_TALE_UNLOCKED);
            preferences.remove(Settings.KEY_PAGES_READ);
            preferences.remove(Settings.KEY_WITCH_TALE_TOLD);
            preferences.remove(Settings.KEY_FIRE_TALE_TOLD);
            preferences.remove(Settings.KEY_DEN_TALE_TOLD);
            preferences.remove(Settings.KEY_TABLET_TALE_TOLD);
            for (ChapterSeam seam : ChapterSeam.ALL) preferences.remove(seam.key);
            preferences.flush();
        }
        nextLevel = -1;
    }

    /**
     * Whether this run's healer has said the first-death line (#341, D81). Absent or malformed counts as told: a save
     * written before the line existed belongs to a player who has already died, and a "first death" would be false.
     */
    public boolean firstDeathTold() {
        if (preferences == null || !preferences.contains(Settings.KEY_FIRST_DEATH_TOLD)) return true;
        try {
            return preferences.getBoolean(Settings.KEY_FIRST_DEATH_TOLD, true);
        } catch (ClassCastException ignored) {
            return true;
        }
    }

    /**
     * Written at once (false when a New Game starts, true when the line opens), not with the room save: a death can
     * come before the next room is entered, and Continue must not repeat the line.
     */
    public void setFirstDeathTold(boolean told) {
        if (preferences == null) return;
        preferences.putBoolean(Settings.KEY_FIRST_DEATH_TOLD, told);
        preferences.flush();
    }

    /** Whether the witch's piece (#773) was told in this run; absent or malformed counts as told, like {@link #firstDeathTold}. */
    public boolean witchTaleTold() { return told(Settings.KEY_WITCH_TALE_TOLD); }

    /** Whether the fire piece (#773) was told in this run; absent or malformed counts as told. */
    public boolean fireTaleTold() { return told(Settings.KEY_FIRE_TALE_TOLD); }

    /**
     * Whether the wolf dens' piece (#995, told on entering forest-teeth in forest-3) was told in this run; malformed counts as told. An
     * absent key is a save from before it: told only when the saved run is already past forest-3, so a run still before it hears it.
     */
    public boolean denTaleTold() {
        if (preferences != null && !preferences.contains(Settings.KEY_DEN_TALE_TOLD)) return past(DEN_TALE_LEVEL);
        return told(Settings.KEY_DEN_TALE_TOLD);
    }

    /**
     * Whether the tablet's piece (#994, told on entering forest-flight in forest-4) was told in this run; malformed counts as told. An absent
     * key is a save from before it: told only when the saved run is already past forest-4, so a run still before it hears it.
     */
    public boolean tabletTaleTold() {
        if (preferences != null && !preferences.contains(Settings.KEY_TABLET_TALE_TOLD)) return past(TABLET_TALE_LEVEL);
        return told(Settings.KEY_TABLET_TALE_TOLD);
    }

    /** Written at once, false when a New Game starts and true when the piece opens, as {@link #setFirstDeathTold}. */
    public void setWitchTaleTold(boolean told) { put(Settings.KEY_WITCH_TALE_TOLD, told); }

    public void setFireTaleTold(boolean told) { put(Settings.KEY_FIRE_TALE_TOLD, told); }

    public void setDenTaleTold(boolean told) { put(Settings.KEY_DEN_TALE_TOLD, told); }

    public void setTabletTaleTold(boolean told) { put(Settings.KEY_TABLET_TALE_TOLD, told); }

    /**
     * Whether the book's spread at {@code seam} (#776, D192, D293) was shown in this run; a malformed value counts as told. An absent
     * key is a save from before the spread: the guardian's counts as told (D192); a later one only when the saved run is already past its
     * seam, so a run still before it hears it.
     */
    public boolean chapterTold(ChapterSeam seam) {
        if (seam != ChapterSeam.FOREST && preferences != null && !preferences.contains(seam.key)) return past(seam);
        return told(seam.key);
    }

    /**
     * The saved level is after the seam's, or the run remembers a level after it (the healer's way back goes to earlier levels, #959).
     * The seam's own mark is no proof: the way back records a level it leaves backwards too.
     */
    private boolean past(ChapterSeam seam) { return past(seam.level); }

    /** The level that ends with the healer's farewell. */
    static final String TUTORIAL_LEVEL = "forest-0";
    /** The level holding the room that tells the dens' piece. */
    static final String DEN_TALE_LEVEL = "forest-3";
    /** The level holding the room that tells the tablet's piece. */
    static final String TABLET_TALE_LEVEL = "forest-4";

    private boolean past(String level) {
        List<String> levels = KimeriaGame.levelNames();
        int at = levels.indexOf(level);
        if (!exists() || nextLevel > at) return true;
        RoomSave room = room();
        if (room == null) return false;
        for (int later = at + 1; later < levels.size(); later++) if (room.recorded(levels.get(later))) return true;
        return false;
    }

    /** Written at once, false when a New Game starts and true when the spread opens, so Continue never repeats it. */
    public void setChapterTold(ChapterSeam seam, boolean told) { put(seam.key, told); }

    private boolean told(String key) {
        if (preferences == null || !preferences.contains(key)) return true;
        try {
            return preferences.getBoolean(key, true);
        } catch (ClassCastException ignored) {
            return true;
        }
    }

    private void put(String key, boolean told) {
        if (preferences == null) return;
        preferences.putBoolean(key, told);
        preferences.flush();
    }
}
