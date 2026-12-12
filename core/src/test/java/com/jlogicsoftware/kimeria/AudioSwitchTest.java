package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Audio;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.IntroBook;
import com.jlogicsoftware.kimeria.ui.IntroScreen;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.Overlay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The Sound and Music levels (#494, #969), on Options, Audio (D216), on the real {@link KimeriaGame}: each is applied at once and after a relaunch,
 * a channel at 0 starts nothing, and neither level touches the other channel. The audio backend records every call.
 */
class AudioSwitchTest {
    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Audio previousAudio;
    private KimeriaGame game;
    /** Every Sound call that makes noise ({@code play}, {@code loop}) and every {@code stop}, in order. */
    private final List<String> effects = new ArrayList<>(), effectStops = new ArrayList<>();
    /** The volume of every effect that made noise, in order ({@code "play jump 0.5"}), and every change of a running loop's volume. */
    private final List<String> effectVolumes = new ArrayList<>(), loopVolumes = new ArrayList<>();
    private final List<String> menuTrack = new ArrayList<>(), storyTrack = new ArrayList<>(), fanfareTrack = new ArrayList<>();
    private float menuVolume, storyVolume, fanfareVolume;

    private Object get(String name) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); return f.get(game); }
    private void set(String name, Object value) throws Exception { Field f = KimeriaGame.class.getDeclaredField(name); f.setAccessible(true); f.set(game, value); }
    private void call(String name) throws Exception { Method m = KimeriaGame.class.getDeclaredMethod(name); m.setAccessible(true); m.invoke(game); }
    private void menuMusic(float dt) throws Exception {
        Method m = KimeriaGame.class.getDeclaredMethod("updateMenuMusic", float.class, boolean.class);
        m.setAccessible(true); m.invoke(game, dt, true);
    }

    private Preferences preferences() { return new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile())); }

    private Music music(List<String> calls, boolean story) {
        return (Music) Proxy.newProxyInstance(Music.class.getClassLoader(), new Class<?>[]{Music.class}, (p, m, a) -> {
            switch (m.getName()) {
                case "setVolume" -> { if (calls == fanfareTrack) fanfareVolume = (float) a[0]; else if (story) storyVolume = (float) a[0]; else menuVolume = (float) a[0]; }
                case "play", "stop" -> calls.add(m.getName());
            }
            return null;
        });
    }

    @BeforeEach void setUp() throws Exception {
        harness.setUp();
        previousAudio = Gdx.audio;
        Gdx.audio = (Audio) Proxy.newProxyInstance(Audio.class.getClassLoader(), new Class<?>[]{Audio.class}, (p, m, a) -> {
            if (!m.getName().equals("newSound")) return null;
            String name = ((FileHandle) a[0]).nameWithoutExtension();
            return Proxy.newProxyInstance(Sound.class.getClassLoader(), new Class<?>[]{Sound.class}, (sound, method, args) -> {
                switch (method.getName()) {
                    case "play", "loop" -> { effects.add(method.getName() + " " + name); effectVolumes.add(method.getName() + " " + name + " " + args[0]); }
                    case "stop" -> effectStops.add(name);
                    case "setVolume" -> loopVolumes.add(name + " " + args[1]);
                }
                return method.getReturnType() == long.class ? 1L : null;
            });
        });
        build();
    }

    /** A game as {@code create} leaves it for audio: settings loaded from disk, both levels applied, menus built. */
    private void build() throws Exception {
        game = new KimeriaGame();
        set("assets", harness.assets());
        set("menuMusic", music(menuTrack, false));
        set("introMusic", music(storyTrack, true));
        set("fanfareMusic", music(fanfareTrack, false));
        Settings settings = new Settings(preferences());
        set("settings", settings);
        set("savedProgress", new SavedProgress(settings.preferences(), KimeriaGame.levelNames().size()));
        call("loadAudioSwitches");
        call("buildMenus");
    }

    @AfterEach void restore() { Gdx.audio = previousAudio; harness.restoreGlobals(); }

    private Menu options() throws Exception { return (Menu) get("optionsMenu"); }
    private Menu audio() throws Exception { return (Menu) get("audioMenu"); }
    /** Presses the Audio screen row whose label starts with {@code label}. */
    private void press(Msg label) throws Exception {
        for (var item : audio().items) if (item.label.get().startsWith(label.t(Language.ENGLISH) + ":")) { item.action.run(); return; }
        fail("no Audio row " + label);
    }
    private List<String> labels() throws Exception { return audio().items.stream().map(item -> item.label.get()).toList(); }
    /** Presses the row until it shows {@code percent} (0 reads "Off"), at most a full turn. */
    private void level(Msg label, int percent) throws Exception {
        String shown = label.t(Language.ENGLISH) + ": " + (percent == 0 ? "Off" : percent + "%");
        for (int press = 0; press < 12 && !labels().contains(shown); press++) press(label);
        assertTrue(labels().contains(shown), shown + " in " + labels());
    }

    /** Every way the game starts an effect: one-shot, scaled, looped, the menu hover blip and the desktop keep-alive loop. */
    private void everyEffect() throws Exception {
        game.playSound("jump");
        game.playSound("collect", .5f);
        game.loopSound("wall_rumble");
        call("playHoverSound");
        game.setAudioKeepAlive(true);
        call("updateAudioKeepAlive");
    }

    @Test void theLevelsSitOnTheAudioScreenAndNotOnOptions() throws Exception {
        assertEquals(List.of("Sound: 100%", "Music: 100%", "Back"), labels());
        List<String> onOptions = options().items.stream().map(item -> item.label.get()).toList();
        assertTrue(onOptions.contains("Audio"), onOptions.toString());
        assertTrue(onOptions.stream().noneMatch(label -> label.startsWith("Sound") || label.startsWith("Music")), onOptions.toString());
    }

    @Test void aPressStepsByTenPercentAndPastFullTheChannelGoesOff() throws Exception {
        List<String> seen = new ArrayList<>();
        for (int press = 0; press < 11; press++) { press(Msg.SOUND_LABEL); seen.add(labels().get(0)); }
        assertEquals(List.of("Sound: Off", "Sound: 10%", "Sound: 20%", "Sound: 30%", "Sound: 40%", "Sound: 50%", "Sound: 60%",
            "Sound: 70%", "Sound: 80%", "Sound: 90%", "Sound: 100%"), seen);
        assertEquals("Music: 100%", labels().get(1), "Sound does not step Music");
        for (int press = 0; press < 3; press++) press(Msg.MUSIC_LABEL);
        assertEquals(List.of("Sound: 100%", "Music: 20%", "Back"), labels());
    }

    @Test void bothAreFullAtFirstStartAndBothChannelsPlay() throws Exception {
        assertTrue(game.playSounds());
        assertEquals(1f, game.soundVolume());
        everyEffect();
        assertEquals(List.of("play jump", "play collect", "loop wall_rumble", "play button_click", "loop keepalive"), effects);
        menuMusic(3f);
        assertEquals(List.of("play"), menuTrack);
        assertEquals(1f, menuVolume);
    }

    @Test void theSoundLevelScalesEveryEffectButNotTheKeepAlive() throws Exception {
        level(Msg.SOUND_LABEL, 50);
        assertEquals(.5f, game.soundVolume());
        effectVolumes.clear();
        everyEffect();
        assertEquals(List.of("play jump 0.5", "play collect 0.25", "loop wall_rumble 0.5", "play button_click 0.175",
            "loop keepalive " + KimeriaGame.KEEPALIVE_VOLUME), effectVolumes, "each effect at the level, the keep-alive at its own");
    }

    @Test void aSoundLevelChangeReachesTheRunningLoopsAtOnce() throws Exception {
        level(Msg.SOUND_LABEL, 50); // a press goes through Off on the way from 100 %: reach the level before the loops start
        game.setAudioKeepAlive(true);
        call("updateAudioKeepAlive");
        game.loopSound("wall_rumble");
        press(Msg.SOUND_LABEL);
        assertEquals(.6f, game.soundVolume());
        assertEquals(List.of("wall_rumble 0.6"), loopVolumes);
        assertTrue(loopVolumes.stream().noneMatch(change -> change.startsWith("keepalive")), "the keep-alive does not follow the level: " + loopVolumes);
        assertEquals(List.of(), effectStops, "no loop ends while the level is above 0");
    }

    @Test void soundAtZeroPlaysNoEffectEndsRunningLoopsAndLeavesTheMusic() throws Exception {
        everyEffect();
        effects.clear();
        level(Msg.SOUND_LABEL, 0);
        assertTrue(labels().containsAll(List.of("Sound: Off", "Music: 100%")), labels().toString());
        assertFalse(game.playSounds());
        assertEquals(List.of("keepalive", "wall_rumble"), effectStops.stream().sorted().toList(), "the loops end at once, the keep-alive too");
        everyEffect();
        assertEquals(List.of(), effects, "not even the keep-alive runs at 0");
        menuMusic(1f);
        assertEquals(List.of("play"), menuTrack);
        assertTrue(menuVolume > 0f);

        build(); // relaunch
        assertTrue(labels().contains("Sound: Off"));
        everyEffect();
        assertEquals(List.of(), effects, "still silent after a relaunch");
        level(Msg.SOUND_LABEL, 70);
        effectVolumes.clear();
        game.playSound("jump");
        assertEquals(List.of("play jump 0.7"), effectVolumes, "back on at once, at the new level");
        assertEquals(70, new Settings(preferences()).get(Settings.SOUND_VOLUME));
    }

    @Test void aLevelIsKeptAfterARelaunch() throws Exception {
        level(Msg.SOUND_LABEL, 50);
        level(Msg.MUSIC_LABEL, 20);
        build();
        assertEquals(List.of("Sound: 50%", "Music: 20%", "Back"), labels());
        assertEquals(.5f, game.soundVolume());
        menuMusic(3f);
        assertEquals(.2f, menuVolume, 1e-6);
    }

    @Test void aSaveFromBeforeTheLevelsKeepsItsSwitches() throws Exception {
        Preferences old = preferences();
        old.putBoolean(Settings.KEY_SOUND_ENABLED, false);
        old.putBoolean(Settings.KEY_MUSIC, true);
        old.flush();
        build();
        assertEquals(List.of("Sound: Off", "Music: 100%", "Back"), labels());
        assertFalse(game.playSounds());
    }

    @Test void musicPlaysAtItsLevelAndAHigherLevelGlidesUpToIt() throws Exception {
        level(Msg.MUSIC_LABEL, 20);
        menuMusic(5f);
        assertEquals(.2f, menuVolume, 1e-6);
        press(Msg.MUSIC_LABEL);
        menuMusic(1f / 60f); // one frame: on its way, no jump
        assertTrue(menuVolume > .2f && menuVolume < .3f, "volume " + menuVolume);
        menuMusic(5f);
        assertEquals(.3f, menuVolume, 1e-6);
        assertEquals(List.of("play"), menuTrack, "the track runs on");
        game.playSound("jump");
        assertEquals(List.of("play jump"), effects, "Music does not touch the effects");
    }

    @Test void musicAtZeroStopsTheMenuTrackAtOnceAndLeavesTheEffects() throws Exception {
        menuMusic(1f);
        level(Msg.MUSIC_LABEL, 0);
        assertTrue(labels().containsAll(List.of("Sound: 100%", "Music: Off")), labels().toString());
        menuMusic(1f / 60f); // one frame: no fade out
        assertEquals(List.of("play", "stop"), menuTrack);
        assertEquals(0f, menuVolume);
        menuMusic(1f);
        assertEquals(List.of("play", "stop"), menuTrack);
        game.playSound("jump");
        assertEquals(List.of("play jump"), effects);

        menuTrack.clear();
        build(); // relaunch
        for (int frame = 0; frame < 60; frame++) menuMusic(1f / 60f);
        assertEquals(List.of(), menuTrack, "never started after a relaunch");
        level(Msg.MUSIC_LABEL, 10);
        menuMusic(1f);
        assertEquals(List.of("play"), menuTrack, "back on at once");
        assertEquals(.1f, menuVolume, 1e-6);
    }

    @Test void theStoryTrackFollowsTheMusicLevelOnly() throws Exception {
        Overlay overlay = new Overlay(new Assets() {
            @Override public BitmapFont font(int size) { return new MetricsFont(size); }
        }, 640, 360, null);
        IntroScreen story = IntroScreen.openEnding(Language.ENGLISH, overlay, harness.assets(), 640, false, null);
        story.update(2f); // faded in
        float faded = story.volume();
        assertTrue(faded > 0f);
        set("intro", story);
        level(Msg.SOUND_LABEL, 0); // effects off: the story still has its music
        call("updateIntroMusic");
        assertEquals(List.of("play"), storyTrack);
        assertEquals(faded, storyVolume, 1e-6);
        level(Msg.MUSIC_LABEL, 50);
        call("updateIntroMusic");
        assertEquals(faded * .5f, storyVolume, 1e-6, "the story track at the music level");
        level(Msg.MUSIC_LABEL, 0);
        call("updateIntroMusic");
        assertEquals(List.of("play", "stop"), storyTrack);
        assertEquals(0f, storyVolume);
        call("updateIntroMusic");
        assertEquals(List.of("play", "stop"), storyTrack);
    }

    /** The exit fanfare (the checkpoint's salute) is a one-shot cue: Music off leaves it, the Sound level scales it and 0 silences it at once and after a relaunch (D189, #793). */
    @Test void theExitFanfareFollowsTheSoundLevelOnly() throws Exception {
        level(Msg.MUSIC_LABEL, 0); // music off: the fanfare still plays, as it did for the player who reported #793
        game.playFanfare();
        assertEquals(List.of("stop", "play"), fanfareTrack, "a fresh start of the track");
        assertEquals(1f, fanfareVolume, "at the sound volume");
        assertEquals(List.of(), effects, "a track, never a Sound");
        press(Msg.SOUND_LABEL); // 100 % to Off: the fanfare ends at once
        assertEquals(List.of("stop", "play", "stop"), fanfareTrack);
        level(Msg.SOUND_LABEL, 40);
        fanfareTrack.clear();
        game.playFanfare();
        press(Msg.SOUND_LABEL); // a fanfare in the air follows the level at once
        assertEquals(.5f, fanfareVolume, 1e-6);
        assertEquals(List.of("stop", "play"), fanfareTrack, "it plays on");
        level(Msg.SOUND_LABEL, 0); // and ends at once at 0
        assertEquals(List.of("stop", "play", "stop"), fanfareTrack);
        game.playFanfare();
        assertEquals(List.of("stop", "play", "stop"), fanfareTrack, "nothing starts while Sound is 0");
        build(); // relaunch: the choice was saved
        fanfareTrack.clear();
        game.playFanfare();
        assertEquals(List.of(), fanfareTrack, "still silent after a relaunch");
        level(Msg.SOUND_LABEL, 80);
        game.playFanfare();
        assertEquals(List.of("stop", "play"), fanfareTrack, "back on at once");
        assertEquals(.8f, fanfareVolume, 1e-6);
    }

    /**
     * The six rows of the desktop Options page (D141, D216; on the book since #903) keep inside the page, and the menu hint stands
     * on the black under the book, in every language.
     */
    @Test void theOptionRowsFitThePage() throws Exception {
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (p, m, a) -> m.getName().equals("getType") ? Application.ApplicationType.Desktop : null);
        call("buildMenus");
        Menu menu = options();
        assertEquals(6, menu.visibleCount());
        // Five one-line rows and the Language row, whose value stands on a line under its name.
        float height = (menu.visibleCount() - 1) * BookPage.rowHeight(BookPage.ROW_TIGHT_H, 1) + BookPage.rowHeight(BookPage.ROW_TIGHT_H, 2)
            + BookPage.SETTING_GAP;
        float top = BookPage.centredTop(height), bottom = top + height;
        assertTrue(top >= BookPage.TOP && bottom <= BookPage.BOTTOM, "rows " + top + ".." + bottom);
        for (Language language : Language.values()) {
            BitmapFont hint = new MetricsFont(FontSizes.LABEL);
            GlyphLayout line = new GlyphLayout(hint, Msg.MENU_HINT.t(language), com.badlogic.gdx.graphics.Color.WHITE, 608,
                com.badlogic.gdx.utils.Align.center, true);
            float hintTop = Overlay.hintTop(360 - Overlay.HINT_BOTTOM_MARGIN, line.height, 360);
            assertTrue(IntroBook.COVER_BOTTOM <= hintTop, language.code() + " hint starts " + hintTop);
        }
    }
}
