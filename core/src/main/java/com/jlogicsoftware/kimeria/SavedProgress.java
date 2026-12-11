package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Preferences;
import com.jlogicsoftware.kimeria.ui.FifthDeathPage;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;

/** The saved run, using the platform's Preferences backend: the level to play and the room the hero last entered in it (D226). */
public final class SavedProgress {
    /** Levels inserted before the original first level (forest-1) since saves had no order key. */
    static final int LEGACY_INDEX_SHIFT = 1;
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
            int saved = preferences.getInteger(Settings.KEY_NEXT_LEVEL);
            // A save without a level-order key predates forest-0 (index 0 = forest-1, 1 = forest-2, then named forest-3):
            // every such index moves by the one level inserted in front.
            if (saved >= 0 && !preferences.contains(Settings.KEY_LEVEL_ORDER)) saved += LEGACY_INDEX_SHIFT;
            saved = MovedRooms.level(saved, savedRoom(), sideTripOf(saved)); // D243: a room that moved to another level since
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

    /** The room the saved run last entered, or null: an absent or malformed value (an older save) starts the level from its beginning. */
    public RoomSave room() {
        return exists() ? MovedRooms.room(savedRoom()) : null;
    }

    /** The room save as it was written, before {@link MovedRooms}. */
    private RoomSave savedRoom() {
        if (preferences == null || !preferences.contains(Settings.KEY_ROOM_SAVE)) return null;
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
     * The side room the saved run left off in, for the saved next level, or the empty string: an absent, malformed or other-level value is none, so an older save and a stale
     * mark both simply continue at the level's start (D205).
     */
    public String sideTrip() {
        if (!exists()) return "";
        String side = sideTripOf(nextLevel);
        if (!side.isEmpty()) return side;
        String old = sideTripOf(KimeriaGame.levelNames().indexOf(MovedRooms.FROM)); // D243: written before its room moved
        return nextLevel == MovedRooms.level(KimeriaGame.levelNames().indexOf(MovedRooms.FROM), null, old) ? old : "";
    }

    /** The side room the mark names when it was written in level {@code levelIndex}, or the empty string. */
    private String sideTripOf(int levelIndex) {
        if (preferences == null || !preferences.contains(Settings.KEY_SIDE_TRIP)) return "";
        try {
            String value = preferences.getString(Settings.KEY_SIDE_TRIP);
            int colon = value.indexOf(':');
            if (colon <= 0 || colon == value.length() - 1) return "";
            return Integer.parseInt(value.substring(0, colon)) == levelIndex ? value.substring(colon + 1) : "";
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
            preferences.remove(Settings.KEY_FOREST_CHAPTER_TOLD);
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

    /**
     * The deaths of this run (#904), from zero to {@link FifthDeathPage#DEATH}; absent or malformed counts as the last, so the
     * child's page never opens in a run that began before it.
     */
    public int runDeaths() {
        if (preferences == null || !preferences.contains(Settings.KEY_RUN_DEATHS)) return FifthDeathPage.DEATH;
        try {
            int deaths = preferences.getInteger(Settings.KEY_RUN_DEATHS, FifthDeathPage.DEATH);
            return deaths < 0 || deaths > FifthDeathPage.DEATH ? FifthDeathPage.DEATH : deaths;
        } catch (RuntimeException malformed) {
            return FifthDeathPage.DEATH;
        }
    }

    /** Written at once: zero when a New Game starts, then at each death. */
    public void setRunDeaths(int deaths) {
        if (preferences == null) return;
        preferences.putInteger(Settings.KEY_RUN_DEATHS, deaths);
        preferences.flush();
    }

    /** Whether the witch's piece (#773) was told in this run; absent or malformed counts as told, like {@link #firstDeathTold}. */
    public boolean witchTaleTold() { return told(Settings.KEY_WITCH_TALE_TOLD); }

    /** Whether the fire piece (#773) was told in this run; absent or malformed counts as told. */
    public boolean fireTaleTold() { return told(Settings.KEY_FIRE_TALE_TOLD); }

    /** Written at once, false when a New Game starts and true when the piece opens, as {@link #setFirstDeathTold}. */
    public void setWitchTaleTold(boolean told) { put(Settings.KEY_WITCH_TALE_TOLD, told); }

    public void setFireTaleTold(boolean told) { put(Settings.KEY_FIRE_TALE_TOLD, told); }

    /** Whether the book's spread about the forest guardian (#776) was shown in this run; absent or malformed counts as told. */
    public boolean forestChapterTold() { return told(Settings.KEY_FOREST_CHAPTER_TOLD); }

    /** Written at once, false when a New Game starts and true when the spread opens, so Continue never repeats it. */
    public void setForestChapterTold(boolean told) { put(Settings.KEY_FOREST_CHAPTER_TOLD, told); }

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
