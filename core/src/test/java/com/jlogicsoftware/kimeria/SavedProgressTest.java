package com.jlogicsoftware.kimeria;

import java.util.Set;
import java.util.List;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.WordlessOverlay;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SavedProgressTest {
    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    /** A level's exit opens the map, which reads its road and the keys held (D318). */
    @BeforeEach void globals() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    private Preferences preferences() {
        return new HeadlessPreferences(new FileHandle(directory.resolve("settings.xml").toFile()));
    }

    @Test
    void freshRunHasNoSaveAndCannotContinue() {
        SavedProgress progress = new SavedProgress(preferences(), 2);
        assertFalse(progress.exists());
        assertThrows(IllegalStateException.class, progress::nextLevelIndex);
    }

    @Test
    void savesFromTheChickenAndKeyEraStillLoadBecauseIngredientsAreRunOnly() {
        // Ingredients were never persisted (#229): a save holds only the next level.
        // Even stray ingredient-like keys are ignored, not interpreted.
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        prefs.putBoolean("chicken", true);
        prefs.putBoolean("key", true);
        prefs.flush();
        SavedProgress progress = new SavedProgress(preferences(), 3);
        assertTrue(progress.exists());
        assertEquals(1, progress.nextLevelIndex());
    }

    @Test
    void progressSurvivesRelaunchAndNewGameClearsOnlyTheSave() {
        Preferences prefs = preferences();
        prefs.putBoolean(Settings.KEY_LEFT_HANDED, true);
        SavedProgress progress = new SavedProgress(prefs, 2);
        progress.save(1);
        SavedProgress relaunched = new SavedProgress(preferences(), 2);
        assertTrue(relaunched.exists());
        assertEquals(1, relaunched.nextLevelIndex());
        assertEquals(3, preferences().get().size()); // Setting + level + order key; no coins or artifacts.
        relaunched.clear();
        assertFalse(new SavedProgress(preferences(), 2).exists());
        assertTrue(preferences().getBoolean(Settings.KEY_LEFT_HANDED));
    }

    @Test
    void removedNegativeAndMalformedLevelsHideContinue() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        for (int index : new int[]{-1, 2, 99}) {
            prefs.putInteger(Settings.KEY_NEXT_LEVEL, index);
            assertFalse(new SavedProgress(prefs, 2).exists());
        }
        prefs.putString(Settings.KEY_NEXT_LEVEL, "broken");
        assertFalse(new SavedProgress(prefs, 2).exists());
    }

    @Test
    void levelCompletionPersistsNextLevelWhileDeathLeavesItUntouched() throws Exception {
        SavedProgress progress = new SavedProgress(preferences(), 2);
        KimeriaGame game = new KimeriaGame();
        Field assets = KimeriaGame.class.getDeclaredField("assets");
        assets.setAccessible(true);
        assets.set(game, new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                return new TextureRegion();
            }
        });
        Field save = KimeriaGame.class.getDeclaredField("savedProgress");
        save.setAccessible(true);
        save.set(game, progress);
        Field overlay = KimeriaGame.class.getDeclaredField("overlay");
        overlay.setAccessible(true);
        overlay.set(game, new WordlessOverlay(new Assets() {
            @Override public com.badlogic.gdx.graphics.g2d.BitmapFont font(int size) { return null; }
        }));
        game.loadNextLevel();
        assertEquals(1, new SavedProgress(preferences(), 2).nextLevelIndex());
        game.resetRoom();
        assertEquals(1, new SavedProgress(preferences(), 2).nextLevelIndex());

    }

    /** D286: a save says in which order its level index counts; one of another order, or with none at all, is dropped without a crash. */
    @Test
    void aSaveOfAnotherOrderOrWithNoneIsNoSave() {
        Preferences prefs = preferences();
        for (int index : new int[]{-1, 0, 1, 2, 99}) {
            prefs.putInteger(Settings.KEY_NEXT_LEVEL, index);
            prefs.remove(Settings.KEY_LEVEL_ORDER);
            assertFalse(new SavedProgress(prefs, 3).exists(), "no order key, index " + index);
            for (int order : new int[]{-1, 0, 2, Settings.LEVEL_ORDER + 1}) {
                prefs.putInteger(Settings.KEY_LEVEL_ORDER, order);
                assertFalse(new SavedProgress(prefs, 3).exists(), "order " + order + ", index " + index);
            }
        }
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putString(Settings.KEY_LEVEL_ORDER, "broken");
        assertFalse(new SavedProgress(prefs, 3).exists());
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        assertEquals(1, new SavedProgress(prefs, 3).nextLevelIndex());
    }

    @Test
    void saveStampsTheOrderAndClearDropsIt() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        SavedProgress progress = new SavedProgress(prefs, 3);
        progress.save(2);
        assertEquals(2, new SavedProgress(preferences(), 3).nextLevelIndex());
        progress.save(1);
        assertEquals(1, new SavedProgress(preferences(), 3).nextLevelIndex());
        progress.clear();
        assertFalse(preferences().contains(Settings.KEY_LEVEL_ORDER));
    }

    @Test
    void corruptedOrNegativeValueWithAnOrderKeyHidesContinue() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        for (int index : new int[]{-1, -7, 3, 99}) {
            prefs.putInteger(Settings.KEY_NEXT_LEVEL, index);
            assertFalse(new SavedProgress(prefs, 3).exists(), "index " + index);
        }
        prefs.putString(Settings.KEY_NEXT_LEVEL, "broken");
        assertFalse(new SavedProgress(prefs, 3).exists());
    }

    // ---- the tale so far (#775, D191): the told spreads travel with the level save ----

    @Test
    void theToldSpreadsAreSavedWithTheLevelRestoredAndClearedByNewGame() {
        SavedProgress progress = new SavedProgress(preferences(), 3);
        progress.save(1, TaleSpreads.OPENING_MASK);
        SavedProgress relaunched = new SavedProgress(preferences(), 3);
        assertEquals(1, relaunched.nextLevelIndex());
        assertEquals(TaleSpreads.OPENING_MASK, relaunched.taleMask());
        progress.save(2, 0b1);
        assertEquals(0b1, new SavedProgress(preferences(), 3).taleMask(), "the next save replaces the mask");
        progress.clear();
        assertFalse(preferences().contains(Settings.KEY_TALE_UNLOCKED), "New Game and the ending clear it with the run");
        assertFalse(preferences().contains(Settings.KEY_NEXT_LEVEL));
    }

    @Test
    void aLegacySaveWithoutTheKeyShowsTheOpeningOnly() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        prefs.flush();
        assertEquals(TaleSpreads.OPENING_MASK, new SavedProgress(prefs, 3).taleMask());
        assertEquals(TaleSpreads.OPENING_MASK, new SavedProgress(null, 3).taleMask(), "no backend at all");
    }

    /** #1227: a piece the healer tells is added to the saved spreads at once; with no save there is nothing to add to. */
    @Test
    void whatTheHealerTellsIsAddedToTheSavedSpreadsAtOnce() {
        Preferences prefs = preferences();
        SavedProgress progress = new SavedProgress(prefs, 3);
        progress.addTold(TaleSpreads.bit(TaleSpreads.FAIRY));
        assertFalse(progress.exists(), "a tale alone is no save");
        progress.save(1, TaleSpreads.OPENING_MASK);
        progress.addTold(TaleSpreads.bit(TaleSpreads.WITCH));
        assertEquals(TaleSpreads.OPENING_MASK | TaleSpreads.bit(TaleSpreads.WITCH), new SavedProgress(prefs, 3).taleMask());
        assertTrue(progress.farewellTold(), "forest-1 lies past the tutorial");
        progress.save(0, TaleSpreads.OPENING_MASK);
        assertFalse(progress.farewellTold());
    }

    @Test
    void aMalformedValueFallsBackToTheOpeningAndUnknownHighBitsAreDropped() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        prefs.putString(Settings.KEY_TALE_UNLOCKED, "broken");
        assertEquals(TaleSpreads.OPENING_MASK, new SavedProgress(prefs, 3).taleMask());
        prefs.putBoolean(Settings.KEY_TALE_UNLOCKED, true);
        assertEquals(TaleSpreads.OPENING_MASK, new SavedProgress(prefs, 3).taleMask(), "a boolean is not a mask");
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, -1);
        assertEquals(TaleSpreads.ALL_MASK, new SavedProgress(prefs, 3).taleMask(), "every bit set keeps only the spreads there are");
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, 0b1 | (1 << 21));
        assertEquals(0b1, new SavedProgress(prefs, 3).taleMask(), "a bit of a later build's spread is dropped");
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, 0);
        assertEquals(0, new SavedProgress(prefs, 3).taleMask(), "a stored empty mask is empty, not the opening");
    }

    /** D276: the death count is per room and lives in memory; a New Game's clear still drops the key an older build wrote. */
    @Test
    void aNewGameDropsTheRunDeathsKeyAnOlderBuildWrote() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_RUN_DEATHS, 3);
        new SavedProgress(prefs, 3).clear();
        assertFalse(preferences().contains(Settings.KEY_RUN_DEATHS));
    }

    @Test
    void theLevelOnlySaveLeavesTheToldSpreadsAlone() {
        Preferences prefs = preferences();
        SavedProgress progress = new SavedProgress(prefs, 3);
        progress.save(1);
        assertFalse(prefs.contains(Settings.KEY_TALE_UNLOCKED), "save(int) never writes the key");
        progress.save(1, 0b10);
        progress.save(2);
        assertEquals(0b10, new SavedProgress(preferences(), 3).taleMask(), "and never changes it");
        assertThrows(IllegalArgumentException.class, () -> progress.save(3, 0b1));
        assertEquals(0b10, new SavedProgress(preferences(), 3).taleMask(), "a refused save writes nothing");
    }

    @Test
    void levelCompletionWritesTheTaleMaskOfTheRun() throws Exception {
        SavedProgress progress = new SavedProgress(preferences(), 2);
        KimeriaGame game = new KimeriaGame();
        Field assets = KimeriaGame.class.getDeclaredField("assets");
        assets.setAccessible(true);
        assets.set(game, new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        });
        Field save = KimeriaGame.class.getDeclaredField("savedProgress");
        save.setAccessible(true);
        save.set(game, progress);
        Field overlay = KimeriaGame.class.getDeclaredField("overlay");
        overlay.setAccessible(true);
        overlay.set(game, new WordlessOverlay(new Assets() {
            @Override public com.badlogic.gdx.graphics.g2d.BitmapFont font(int size) { return null; }
        }));
        Field mask = KimeriaGame.class.getDeclaredField("taleMask");
        mask.setAccessible(true);
        mask.setInt(game, 0b1);
        game.loadNextLevel();
        SavedProgress after = new SavedProgress(preferences(), 2);
        assertEquals(1, after.nextLevelIndex());
        assertEquals(0b1, after.taleMask(), "exactly the spreads told when the level was completed");
    }

    /** D200: the forest chapter is the next bit of the saved mask; a mask written before it keeps every bit it had and the bit after it is dropped. */
    @Test
    void theForestChapterIsTheNextBitOfTheMaskAndEarlierMasksKeepTheirBits() {
        int chapter = TaleSpreads.bit(TaleSpreads.FOREST_CHAPTER);
        assertEquals(1 << 8, chapter, "opening 0 and 1, page n is bit n + 1, the chapter bit 8");
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 2);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        int before = TaleSpreads.OPENING_MASK | TaleSpreads.spreadsOfPages(0b101010); // what a build before the chapter wrote
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, before);
        assertEquals(before, new SavedProgress(prefs, 3).taleMask(), "every bit it had, no chapter");
        new SavedProgress(prefs, 3).save(2, before | chapter);
        assertEquals(before | chapter, new SavedProgress(preferences(), 3).taleMask(), "the chapter's bit is kept");
        assertEquals(TaleSpreads.ALL_PAGES, TaleSpreads.pagesOf(before | chapter | TaleSpreads.PAGES_MASK), "a chapter bit is no page");
        int last = TaleSpreads.bit(TaleSpreads.OWLS_CHAPTER);
        assertEquals(1 << 10, last, "the wolves are bit 9, the owls bit 10 (D293)");
        assertEquals(1 << 11, TaleSpreads.spreadsOfPages(1 << 6), "pages 7 and 8 take the next bits after the owls, bits 11 and 12 (#995)");
        assertEquals(1 << 12, TaleSpreads.spreadsOfPages(1 << 7));
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, before | chapter | TaleSpreads.spreadsOfPages(0b11000000));
        assertEquals(before | chapter | TaleSpreads.spreadsOfPages(0b11000000), new SavedProgress(prefs, 3).taleMask(), "pages 7 and 8 are kept, beside every bit an older build wrote");
        assertEquals(0b11000000 | 0b101010, TaleSpreads.pagesOf(new SavedProgress(prefs, 3).taleMask()), "and read back as pages");
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, 1 << 21 | chapter);
        assertEquals(chapter, new SavedProgress(prefs, 3).taleMask(), "the bit after the last entry (a later build's entry) is dropped");
        prefs.putInteger(Settings.KEY_PAGES_READ, -1);
        assertEquals(TaleSpreads.ALL_PAGES, new SavedProgress(prefs, 3).pagesRead(), "the chapter has no read bit: only the eight pages");
    }

    /** #776: the book's chapter spread at the forest seam is saved like the tales: absent counts as told, written at once, cleared by New Game. */
    @Test
    void theForestChapterSpreadCountsAsToldWithoutItsKeyAndSurvivesARelaunchOnceWritten() {
        SavedProgress progress = new SavedProgress(preferences(), 3);
        assertTrue(progress.chapterTold(ChapterSeam.FOREST), "a save from before the spread: told");
        progress.setChapterTold(ChapterSeam.FOREST, false);
        SavedProgress relaunched = new SavedProgress(preferences(), 3);
        assertFalse(relaunched.chapterTold(ChapterSeam.FOREST), "written at once, no level save needed");
        assertFalse(relaunched.exists(), "the flag is no level save");
        relaunched.setChapterTold(ChapterSeam.FOREST, true);
        assertTrue(new SavedProgress(preferences(), 3).chapterTold(ChapterSeam.FOREST));
        relaunched.clear();
        assertFalse(preferences().contains(Settings.KEY_FOREST_CHAPTER_TOLD));
        assertTrue(new SavedProgress(preferences(), 3).chapterTold(ChapterSeam.FOREST), "cleared: absent counts as told until a New Game writes false");
    }

    /** D293: a save without the key of a later spread is told only past its seam, by the saved level or by the levels the run remembers leaving. */
    @Test
    void aMissingKeyOfALaterSpreadIsReadOffWhereTheRunIs() {
        for (int saved = 0; saved < 5; saved++) {
            preferences().clear();
            new SavedProgress(preferences(), 5).save(saved);
            SavedProgress progress = new SavedProgress(preferences(), 5);
            assertEquals(saved > 2, progress.chapterTold(ChapterSeam.WOLVES), "saved " + saved);
            assertEquals(saved > 3, progress.chapterTold(ChapterSeam.OWLS), "saved " + saved);
        }
        preferences().clear();
        SavedProgress back = new SavedProgress(preferences(), 5); // the healer's way back from forest-4 to forest-2 (#959): every level it left is recorded
        back.save(2, 0, 0, RoomSave.levelStart("forest-2", 0, 0, List.of(),
            Set.of("forest-1:" + RoomSave.RECORDED, "forest-2:" + RoomSave.RECORDED, "forest-3:" + RoomSave.RECORDED, "forest-4:" + RoomSave.RECORDED)));
        assertTrue(back.chapterTold(ChapterSeam.WOLVES));
        assertTrue(back.chapterTold(ChapterSeam.OWLS));
        back.save(2, 0, 0, RoomSave.levelStart("forest-2", 0, 0, List.of(), Set.of("forest-1:" + RoomSave.RECORDED, "forest-2:" + RoomSave.RECORDED)));
        assertFalse(back.chapterTold(ChapterSeam.WOLVES), "the seam's own level may have been left backwards: only a later one proves the seam");
        assertFalse(back.chapterTold(ChapterSeam.OWLS));
        back.setChapterTold(ChapterSeam.OWLS, false);
        assertFalse(back.chapterTold(ChapterSeam.OWLS), "a written key wins");
        back.clear();
        assertFalse(preferences().contains(Settings.KEY_OWLS_CHAPTER_TOLD));
    }

    /** #773: the witch and fire pieces are saved like the first-death line: absent or malformed counts as told, written at once, cleared by New Game. */
    @Test
    void theWitchAndFireTalesCountAsToldWithoutTheKeysAndSurviveARelaunchOnceWritten() {
        Preferences prefs = preferences();
        SavedProgress progress = new SavedProgress(prefs, 3);
        assertTrue(progress.witchTaleTold(), "a save from before the tales: told");
        assertTrue(progress.fireTaleTold());
        progress.setWitchTaleTold(false);
        progress.setFireTaleTold(false);
        SavedProgress relaunched = new SavedProgress(preferences(), 3);
        assertFalse(relaunched.witchTaleTold(), "written at once, no level save needed");
        assertFalse(relaunched.fireTaleTold());
        assertFalse(relaunched.exists(), "the flags are no level save");
        relaunched.setWitchTaleTold(true);
        assertTrue(new SavedProgress(preferences(), 3).witchTaleTold());
        assertFalse(new SavedProgress(preferences(), 3).fireTaleTold(), "each piece has its own key");
        relaunched.clear();
        assertFalse(preferences().contains(Settings.KEY_WITCH_TALE_TOLD));
        assertFalse(preferences().contains(Settings.KEY_FIRE_TALE_TOLD));
        assertTrue(new SavedProgress(preferences(), 3).fireTaleTold(), "cleared: absent counts as told until a New Game writes false");
    }

    /** #994: the tablet's piece has its own key, is cleared by New Game, and a save from before it counts as told only once the run is past forest-4, the last level: so never by the level alone. */
    @Test
    void theTabletTaleIsToldOnlyByAWrittenKeyOrARunPastForestFour() {
        for (int saved = 0; saved < 5; saved++) {
            preferences().clear();
            new SavedProgress(preferences(), 5).save(saved);
            assertFalse(new SavedProgress(preferences(), 5).tabletTaleTold(), "saved " + saved + ": a run still at or before forest-4 hears it");
        }
        preferences().clear();
        SavedProgress before = new SavedProgress(preferences(), 3);
        assertTrue(before.tabletTaleTold(), "no save at all: nothing to tell");
        before.setTabletTaleTold(false);
        assertFalse(new SavedProgress(preferences(), 3).tabletTaleTold(), "written at once");
        assertTrue(new SavedProgress(preferences(), 3).denTaleTold(), "each piece has its own key");
        new SavedProgress(preferences(), 3).setTabletTaleTold(true);
        assertTrue(new SavedProgress(preferences(), 3).tabletTaleTold());
        before.setTabletTaleTold(false);
        before.clear();
        assertFalse(preferences().contains(Settings.KEY_TABLET_TALE_TOLD));
    }

    /** #995: the dens' piece has its own key, is cleared by New Game, and a save from before it counts as told only once the run is past forest-3. */
    @Test
    void theDenTaleIsToldOnlyByAWrittenKeyOrARunPastForestThree() {
        for (int saved = 0; saved < 5; saved++) {
            preferences().clear();
            new SavedProgress(preferences(), 5).save(saved);
            assertEquals(saved > 3, new SavedProgress(preferences(), 5).denTaleTold(), "saved " + saved);
        }
        preferences().clear();
        SavedProgress before = new SavedProgress(preferences(), 3);
        assertTrue(before.denTaleTold(), "no save at all: nothing to tell");
        before.setDenTaleTold(false);
        assertFalse(new SavedProgress(preferences(), 3).denTaleTold(), "written at once");
        assertTrue(new SavedProgress(preferences(), 3).witchTaleTold(), "each piece has its own key");
        new SavedProgress(preferences(), 3).setDenTaleTold(true);
        assertTrue(new SavedProgress(preferences(), 3).denTaleTold());
        before.clear();
        assertFalse(preferences().contains(Settings.KEY_DEN_TALE_TOLD));
    }

    @Test
    void theLorePagesTheRunHeldAreBitsOfTheTaleMaskAndTheReadOnesHaveTheirOwnKey() {
        Preferences prefs = preferences();
        SavedProgress progress = new SavedProgress(prefs, 3);
        int held = TaleSpreads.spreadsOfPages(0b101010); // pages 2, 4 and 6
        progress.save(1, TaleSpreads.OPENING_MASK | held, 0b001010);
        SavedProgress relaunched = new SavedProgress(preferences(), 3);
        assertEquals(TaleSpreads.OPENING_MASK | held, relaunched.taleMask(), "the pages come back with the level save");
        assertEquals(0b101010, TaleSpreads.pagesOf(relaunched.taleMask()));
        assertEquals(0b001010, relaunched.pagesRead());
        assertEquals(1, relaunched.nextLevelIndex());
        relaunched.clear();
        assertEquals(TaleSpreads.OPENING_MASK, new SavedProgress(preferences(), 3).taleMask(), "a New Game: no page");
        assertFalse(preferences().contains(Settings.KEY_PAGES_READ));
        assertEquals(0, new SavedProgress(preferences(), 3).pagesRead());
    }

    @Test
    void aSaveFromBeforeThePagesLoadsWithNoneHeldAndNoneReadAndTheTwoArgumentSaveLeavesTheReadKeyAlone() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        prefs.putInteger(Settings.KEY_TALE_UNLOCKED, TaleSpreads.OPENING_MASK); // what #775 wrote
        prefs.flush();
        SavedProgress progress = new SavedProgress(prefs, 3);
        assertEquals(0, TaleSpreads.pagesOf(progress.taleMask()));
        assertEquals(0, progress.pagesRead());
        progress.save(2, TaleSpreads.OPENING_MASK);
        assertFalse(prefs.contains(Settings.KEY_PAGES_READ), "save(int, int) never touches it");
    }

    @Test
    void aMalformedOrOutOfRangeReadValueIsNoneOrDropsItsUnknownBits() {
        Preferences prefs = preferences();
        prefs.putString(Settings.KEY_PAGES_READ, "broken");
        assertEquals(0, new SavedProgress(prefs, 3).pagesRead());
        prefs.putInteger(Settings.KEY_PAGES_READ, -1);
        assertEquals(TaleSpreads.ALL_PAGES, new SavedProgress(prefs, 3).pagesRead(), "bits past the eight pages are dropped");
    }

    /** D205: the side-trip mark is one key, "level:side", valid only for the saved next level; no other value is read as a side room. */
    @Test
    void theSideTripMarkIsReadOnlyForTheSavedNextLevelAndEveryOtherValueIsNone() {
        Preferences prefs = preferences();
        SavedProgress progress = new SavedProgress(prefs, 3);
        progress.setSideTrip(1, "cellar");
        assertEquals("", progress.sideTrip(), "no save: there is nothing to continue");
        progress.save(1);
        progress.setSideTrip(1, "cellar");
        assertEquals("cellar", progress.sideTrip());
        assertEquals("cellar", new SavedProgress(preferences(), 3).sideTrip(), "it survives a relaunch");
        progress.setSideTrip(2, "cellar");
        assertEquals("", progress.sideTrip(), "a mark of another level is stale");
        for (String broken : new String[]{"cellar", ":cellar", "1:", "x:cellar", ""}) {
            prefs.putString(Settings.KEY_SIDE_TRIP, broken);
            assertEquals("", progress.sideTrip(), "'" + broken + "' is none");
        }
        prefs.putInteger(Settings.KEY_SIDE_TRIP, 4);
        assertEquals("", progress.sideTrip(), "a value of the wrong type is none");
    }

    /** D205: a finished level, a New Game and an explicit clear all drop the mark, and a save from before it (no key) loads as always. */
    @Test
    void theSideTripMarkIsDroppedByASaveAClearAndAnExplicitClearAndASaveWithoutItHasNone() {
        Preferences prefs = preferences();
        prefs.putInteger(Settings.KEY_NEXT_LEVEL, 1);
        prefs.putInteger(Settings.KEY_LEVEL_ORDER, Settings.LEVEL_ORDER);
        prefs.flush();
        SavedProgress old = new SavedProgress(preferences(), 3);
        assertTrue(old.exists());
        assertEquals("", old.sideTrip(), "a save without the mark has no side trip");
        SavedProgress progress = new SavedProgress(prefs, 3);
        progress.save(1);
        progress.setSideTrip(1, "cellar");
        progress.clearSideTrip();
        assertFalse(prefs.contains(Settings.KEY_SIDE_TRIP));
        assertEquals(1, progress.nextLevelIndex(), "clearing the mark keeps the save");
        progress.setSideTrip(1, "cellar");
        progress.save(2);
        assertEquals("", progress.sideTrip(), "the next level begins outside every side room");
        progress.setSideTrip(2, "cellar");
        progress.clear();
        assertFalse(prefs.contains(Settings.KEY_SIDE_TRIP), "New Game drops it");
        progress.clearSideTrip(); // nothing to drop: no error
    }
}
