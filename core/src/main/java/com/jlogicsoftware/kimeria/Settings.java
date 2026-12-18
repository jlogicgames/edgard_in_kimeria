package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Preferences;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.localization.Language;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Names and defaults for persisted player settings. Shared between the game
 * and the desktop launcher, which has to read the fullscreen choice before
 * libGDX (and so {@code Gdx.app.getPreferences}) exists.
 */
public final class Settings {
    public static final String PREFS_NAME = "edgard-in-kimeria";
    /** Zero-based next level; absence means no saved run. */
    public static final String KEY_NEXT_LEVEL = "next-level";
    /**
     * The form of the saved run: which levels its index counts and how it names rooms and pickups. {@link SavedProgress} drops a save of another form
     * or of none; raise it with every change of that kind. Form 3 names an object by its room and id (D286).
     */
    public static final String KEY_LEVEL_ORDER = "level-order";
    public static final int LEVEL_ORDER = 3;
    /**
     * Whether the healer's first-death line (#341, D81) was shown in the current run: false is written when a New Game
     * starts and true when the line opens. Absent (a save from before the line existed) counts as told.
     */
    public static final String KEY_FIRST_DEATH_TOLD = "first-death-told";
    /**
     * Legacy (#904, D217, D276): the run's death count, kept by the first build of the child's page. The count is now per location and
     * lives in memory, so nothing writes this key; a New Game's clear still removes it from a save that has it.
     */
    public static final String KEY_RUN_DEATHS = "run-deaths";
    /**
     * The spreads of the tale the run has told, a bitmask over the {@code ui.TaleSpreads} registry (#775, D191), written with the level
     * save. Absent (a save from before the reader existed) means the opening only.
     */
    public static final String KEY_TALE_UNLOCKED = "tale-unlocked";
    /**
     * The lore pages (#777, D199) whose spread the player has opened in the reader, a bitmask (bit {@code n - 1} is page {@code n}),
     * written with the level save so the "new page" mark does not come back after Continue. Absent means none read.
     */
    public static final String KEY_PAGES_READ = "pages-read";
    /**
     * The hero is in the side room of a decoy portal (D205, #854), which the room save (D226) does not tell. {@code "<level index>:<side room name>"}, written when he goes
     * in, removed when he comes back, when a level is completed, by a New Game and by Restart Level. Absent (every older save) means no side trip; Continue lands beside the
     * decoy in the long room only when the level index equals the saved next level and the map still has that side room.
     */
    public static final String KEY_SIDE_TRIP = "side-trip";
    /**
     * The room the hero last entered and what is secured there (D226, {@link RoomSave}): one text value, written at every room entry and
     * with the level save. Absent or malformed (every older save) means Continue starts the saved next level.
     */
    public static final String KEY_ROOM_SAVE = "room-save";
    /**
     * Whether the healer's tales (#773: witch and fire in forest-1; #995: the dens in forest-3; #994: the tablet in forest-4), told on entering their rooms, were shown in the current run: false
     * is written when a New Game starts and true when the piece opens. Absent (a save from before the tales) counts as told.
     */
    public static final String KEY_WITCH_TALE_TOLD = "witch-tale-told", KEY_FIRE_TALE_TOLD = "fire-tale-told", KEY_DEN_TALE_TOLD = "den-tale-told", KEY_TABLET_TALE_TOLD = "tablet-tale-told";
    /**
     * Whether the book's chapter spread at the forest-1 to forest-2 seam (#776) was shown in the current run: false is written when
     * a New Game starts and true when the spread opens. Absent (a save from before the spread) counts as told.
     * Continue also reads it to hold the chapter in the book's reader (D200): the chapter's bit of {@link #KEY_TALE_UNLOCKED} is derived from it.
     */
    public static final String KEY_FOREST_CHAPTER_TOLD = "forest-chapter-told";
    /**
     * The same for the spreads at the forest-2 to forest-3 and forest-3 to forest-4 seams (D293). Absent (a save from before them) counts
     * as told only when the saved run is already past the seam ({@code SavedProgress.chapterTold}).
     */
    public static final String KEY_WOLVES_CHAPTER_TOLD = "wolves-chapter-told", KEY_OWLS_CHAPTER_TOLD = "owls-chapter-told";
    public static final String KEY_FULLSCREEN = "fullscreen";
    public static final boolean DEFAULT_FULLSCREEN = true;

    /** Mirrors the touch layout and swaps the keyboard bindings for the left-hand set. */
    public static final String KEY_LEFT_HANDED = "left-handed";
    public static final boolean DEFAULT_LEFT_HANDED = false;

    /** Optional assist; standard trap warning times remain the default. */
    public static final String KEY_LONGER_TRAP_WARNINGS = "longer-trap-warnings";
    public static final boolean DEFAULT_LONGER_TRAP_WARNINGS = false;

    /**
     * Screen shake (Assist, #239). Desktop default: on. The web build passes the browser's reduced-motion preference
     * as a platform default (see {@link #get(Option, Object)}), so a visitor who asked for less motion starts with it off.
     */
    public static final String KEY_SCREEN_SHAKE = "screen-shake";
    public static final boolean DEFAULT_SCREEN_SHAKE = true;

    /**
     * Instant text (Assist, #342, playtest F8): dialogue lines appear whole instead of letter by letter.
     * Off by default. The paged intro (#336) reads the same option.
     */
    public static final String KEY_INSTANT_TEXT = "instant-text";
    public static final boolean DEFAULT_INSTANT_TEXT = false;

    /**
     * Sound effects (Options, Audio; #494, #969): every {@code Sound} the game plays, one-shot or looped, and the exit fanfare, as a level in
     * percent, 0 to 100 in steps of 10, 100 by default; 0 is off. Not named {@code KEY_SOUND}: {@code SoundPreloadTest} reads every
     * {@code *_SOUND} string constant as an effect's file name.
     */
    public static final String KEY_SOUND_VOLUME = "sound-volume";
    /** Music (Options, Audio; #494, #969): the menu track and the story track, a level as the sound's, independent of it. */
    public static final String KEY_MUSIC_VOLUME = "music-volume";
    public static final int DEFAULT_VOLUME = 100, MAX_VOLUME = 100, VOLUME_STEP = 10;
    /**
     * The two On/Off switches before volume (#494, D141): a save that has no level yet keeps its choice, Off as 0 and On as 100 (#969).
     * Nothing writes these keys any more.
     */
    public static final String KEY_SOUND_ENABLED = "sound", KEY_MUSIC = "music";

    /**
     * The video modes (Options, #905): the colour palette, the CRT monitor look and how much of them the text takes. All off by default:
     * the contrast and readability gates measure the picture without them. Enums are stored by name.
     */
    public static final String KEY_VIDEO_PALETTE = "video-palette";
    public static final VideoPalette DEFAULT_VIDEO_PALETTE = VideoPalette.OFF;
    public static final String KEY_VIDEO_CRT = "video-crt";
    public static final boolean DEFAULT_VIDEO_CRT = false;
    public static final String KEY_VIDEO_TEXT = "video-text";
    public static final VideoText DEFAULT_VIDEO_TEXT = VideoText.OFF;

    /** Size of the window when the player opts out of fullscreen. */
    public static final int WINDOWED_WIDTH = 1280, WINDOWED_HEIGHT = 720;

    public static final String KEY_LANGUAGE = "language";
    /** First launch and unknown languages use English, independent of the system locale. */
    public static final Language DEFAULT_LANGUAGE = Language.ENGLISH;

    public static final Option<Language> LANGUAGE = new Option<>(KEY_LANGUAGE, DEFAULT_LANGUAGE,
        value -> Language.valueOf((String) value));
    public static final Option<Boolean> FULLSCREEN = bool(KEY_FULLSCREEN, DEFAULT_FULLSCREEN);
    public static final Option<Boolean> LEFT_HANDED = bool(KEY_LEFT_HANDED, DEFAULT_LEFT_HANDED);
    public static final Option<Boolean> LONGER_TRAP_WARNINGS =
        bool(KEY_LONGER_TRAP_WARNINGS, DEFAULT_LONGER_TRAP_WARNINGS);
    public static final Option<Boolean> SCREEN_SHAKE = bool(KEY_SCREEN_SHAKE, DEFAULT_SCREEN_SHAKE);
    public static final Option<Boolean> INSTANT_TEXT = bool(KEY_INSTANT_TEXT, DEFAULT_INSTANT_TEXT);
    public static final Option<Integer> SOUND_VOLUME = volume(KEY_SOUND_VOLUME, KEY_SOUND_ENABLED);
    public static final Option<Integer> MUSIC_VOLUME = volume(KEY_MUSIC_VOLUME, KEY_MUSIC);
    public static final Option<VideoPalette> VIDEO_PALETTE = new Option<>(KEY_VIDEO_PALETTE, DEFAULT_VIDEO_PALETTE,
        value -> VideoPalette.valueOf((String) value));
    public static final Option<Boolean> VIDEO_CRT = bool(KEY_VIDEO_CRT, DEFAULT_VIDEO_CRT);
    public static final Option<VideoText> VIDEO_TEXT = new Option<>(KEY_VIDEO_TEXT, DEFAULT_VIDEO_TEXT,
        value -> VideoText.valueOf((String) value));

    /** A typed key and its default/decoder; new options need no load/save wiring. */
    public static final class Option<T> {
        private final String key;
        private final T fallback;
        private final Function<Object, T> decode;
        /** An older key that stands in while this one is absent, and how its value reads as this option's; null for none. */
        private final String legacyKey;
        private final Function<Object, T> legacyDecode;

        private Option(String key, T fallback, Function<Object, T> decode) {
            this(key, fallback, decode, null, null);
        }

        private Option(String key, T fallback, Function<Object, T> decode, String legacyKey, Function<Object, T> legacyDecode) {
            this.key = key;
            this.fallback = fallback;
            this.decode = decode;
            this.legacyKey = legacyKey;
            this.legacyDecode = legacyDecode;
        }
    }

    private final Preferences preferences;
    private final Map<String, Object> values = new HashMap<>();

    /** Load a snapshot once. The factory also works before Gdx.app exists on desktop. */
    public static Settings load(Supplier<Preferences> factory) {
        Preferences prefs;
        try {
            prefs = factory.get();
        } catch (RuntimeException failure) {
            System.err.println("Player preferences unavailable: " + failure.getMessage());
            prefs = null;
        }
        return new Settings(prefs);
    }

    public Settings(Preferences preferences) {
        Preferences readable = preferences;
        try {
            if (preferences != null) values.putAll(preferences.get());
        } catch (RuntimeException failure) {
            System.err.println("Cannot read player settings; using defaults: " + failure.getMessage());
            readable = null;
        }
        this.preferences = readable;
    }

    /** The same backend is shared with SavedProgress; null means storage is unavailable. */
    public Preferences preferences() {
        return preferences;
    }

    public <T> T get(Option<T> option) {
        Object value = values.get(option.key);
        if (value == null) return legacy(option);
        try {
            return option.decode.apply(value);
        } catch (RuntimeException invalidValue) {
            return option.fallback;
        }
    }

    /** What an older key says while the option's own is absent; the option's default when there is none or it is unreadable. */
    private <T> T legacy(Option<T> option) {
        Object old = option.legacyKey == null ? null : values.get(option.legacyKey);
        if (old == null) return option.fallback;
        try {
            return option.legacyDecode.apply(old);
        } catch (RuntimeException invalidValue) {
            return option.fallback;
        }
    }

    /**
     * Like {@link #get(Option)}, but while the key is absent (or unreadable) the platform's own default applies
     * instead of the option's. A saved value always wins, so a player's choice survives whatever the platform says.
     */
    public <T> T get(Option<T> option, T platformDefault) {
        Object value = values.get(option.key);
        if (value == null) return platformDefault;
        try {
            return option.decode.apply(value);
        } catch (RuntimeException invalidValue) {
            return platformDefault;
        }
    }

    /** Apply immediately in memory and flush only this key, preserving saved progress. */
    public <T> void set(Option<T> option, T value) {
        if (value == null) throw new IllegalArgumentException("A setting cannot be null");
        Object stored = value instanceof Enum<?> ? ((Enum<?>) value).name() : value;
        values.put(option.key, stored);
        if (preferences == null) return;
        try {
            preferences.put(Map.of(option.key, stored));
            preferences.flush();
        } catch (RuntimeException failure) {
            System.err.println("Cannot persist player settings: " + failure.getMessage());
        }
    }

    private static Option<Boolean> bool(String key, boolean fallback) {
        return new Option<>(key, fallback, value -> {
            // Desktop/mobile backends may return strings, while web returns typed values.
            if (Boolean.TRUE.equals(value) || "true".equals(value)) return true;
            if (Boolean.FALSE.equals(value) || "false".equals(value)) return false;
            throw new IllegalArgumentException("Invalid boolean setting");
        });
    }

    /** A volume in percent, a multiple of 10 from 0 to 100; anything else is unreadable. The old On/Off key reads as 100 and 0. */
    private static Option<Integer> volume(String key, String legacyKey) {
        Option<Boolean> legacySwitch = bool(legacyKey, true);
        return new Option<>(key, DEFAULT_VOLUME, value -> {
            // Desktop/mobile backends may return strings, while web returns typed values.
            int percent = value instanceof Number number ? number.intValue() : Integer.parseInt((String) value);
            if (percent < 0 || percent > MAX_VOLUME || percent % VOLUME_STEP != 0) throw new IllegalArgumentException("Invalid volume setting");
            return percent;
        }, legacyKey, value -> legacySwitch.decode.apply(value) ? DEFAULT_VOLUME : 0);
    }
}
