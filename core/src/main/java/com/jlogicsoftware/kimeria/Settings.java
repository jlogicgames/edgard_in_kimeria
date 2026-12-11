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
     * Level-order generation of the saved index. Absent = the original two-level order
     * (forest-1, forest-2; the latter then named forest-3), before forest-0 was inserted in front; see {@link SavedProgress}.
     */
    public static final String KEY_LEVEL_ORDER = "level-order";
    public static final int LEVEL_ORDER = 2;
    /**
     * Whether the healer's first-death line (#341, D81) was shown in the current run: false is written when a New Game
     * starts and true when the line opens. Absent (a save from before the line existed) counts as told.
     */
    public static final String KEY_FIRST_DEATH_TOLD = "first-death-told";
    /**
     * How many times the hero has died in the current run, counted no further than the death that opens the child's page (#904,
     * D217): zero is written when a New Game starts and the new count at each death. Absent (a save from before the page) counts
     * as past it.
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
     * Whether the healer's witch and fire tales (#773), told on entering rooms of forest-1, were shown in the current run: false
     * is written when a New Game starts and true when the piece opens. Absent (a save from before the tales) counts as told.
     */
    public static final String KEY_WITCH_TALE_TOLD = "witch-tale-told", KEY_FIRE_TALE_TOLD = "fire-tale-told";
    /**
     * Whether the book's chapter spread at the forest-1 to forest-2 seam (#776) was shown in the current run: false is written when
     * a New Game starts and true when the spread opens. Absent (a save from before the spread) counts as told.
     * Continue also reads it to hold the chapter in the book's reader (D200): the chapter's bit of {@link #KEY_TALE_UNLOCKED} is derived from it.
     */
    public static final String KEY_FOREST_CHAPTER_TOLD = "forest-chapter-told";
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
     * Sound effects (Options, #494): every {@code Sound} the game plays, one-shot or looped. On by default. Not named
     * {@code KEY_SOUND}: {@code SoundPreloadTest} reads every {@code *_SOUND} string constant as an effect's file name.
     */
    public static final String KEY_SOUND_ENABLED = "sound";
    public static final boolean DEFAULT_SOUND = true;

    /** Music (Options, #494): the menu track and the story track. On by default, independent of the sound effects. */
    public static final String KEY_MUSIC = "music";
    public static final boolean DEFAULT_MUSIC = true;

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
    public static final Option<Boolean> SOUND = bool(KEY_SOUND_ENABLED, DEFAULT_SOUND);
    public static final Option<Boolean> MUSIC = bool(KEY_MUSIC, DEFAULT_MUSIC);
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

        private Option(String key, T fallback, Function<Object, T> decode) {
            this.key = key;
            this.fallback = fallback;
            this.decode = decode;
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
        if (value == null) return option.fallback;
        try {
            return option.decode.apply(value);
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
}
