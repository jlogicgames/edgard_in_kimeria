package com.jlogicsoftware.kimeria.ui;

import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import java.util.Set;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HealerDialogueTest {
    private Files previousFiles;
    @BeforeEach void catalogs() {
        previousFiles = Gdx.files;
        Gdx.files = new HeadlessFiles();
    }
    @AfterEach void restoreFiles() { Gdx.files = previousFiles; }

    private void toChoices(HealerDialogue dialogue, Language language) {
        for (int i = 0; i < 20 && !dialogue.choosing(); i++) dialogue.advance(language);
        assertTrue(dialogue.choosing());
    }

    @Test void instantTextShowsTheWholeLineOnTheFirstFrameAndTheFirstPressAdvances() {
        for (Language language : Language.values()) {
            HealerDialogue dialogue = HealerDialogue.afterVictory(true);
            dialogue.setInstantText(true);
            assertEquals(Msg.HEALER_VICTORY.t(language), dialogue.text(language), "whole line before any update");
            assertTrue(dialogue.fullyRevealed(language));
            dialogue.advance(language); // no "skip the reveal" press first
            assertEquals(Msg.EDGARD_DARKNESS.t(language), dialogue.completeText(language));
            assertEquals(Msg.EDGARD_DARKNESS.t(language), dialogue.text(language));
        }
    }

    @Test void instantTextOnAtOpeningShowsEveryKindOfDialogueWholeBeforeAnyUpdate() {
        Language language = Language.ENGLISH;
        for (HealerDialogue dialogue : new HealerDialogue[]{HealerDialogue.taleFairy(false), HealerDialogue.taleWitch(true), HealerDialogue.taleFire(false), HealerDialogue.taleDen(true), HealerDialogue.taleTablet(true),
            HealerDialogue.tutorialEnd(true), HealerDialogue.firstDeath(), HealerDialogue.afterVictory(true), new HealerDialogue(true, true, true, true, false, false, true), new HealerDialogue(false, false, false, false, false, true, true)}) {
            dialogue.setInstantText(true);
            String page = dialogue.completeText(language).substring(dialogue.pageStart(language), dialogue.pageEnd(language));
            assertEquals(page, dialogue.text(language));
            assertEquals(page.length(), dialogue.visibleCharacters(language));
            assertTrue(dialogue.fullyRevealed(language), "the press hint may show on the first frame");
        }
    }

    @Test void instantTextNPressesAdvanceExactlyNLinesAndTheLastPressFinishesOnce() {
        Language language = Language.ENGLISH;
        HealerDialogue dialogue = HealerDialogue.tutorialEnd(false); // 4 lines: the farewell
        dialogue.setInstantText(true);
        java.util.List<Msg> lines = java.util.List.of(Msg.HEALER_TALE_PRAISE, Msg.EDGARD_TALE_READY, Msg.HEALER_TALE_HEROES, Msg.HEALER_TALE_BLESSING);
        for (int press = 1; press <= 3; press++) {
            assertNull(dialogue.advance(language));
            assertEquals(lines.get(press).t(language), dialogue.completeText(language), "after press " + press);
        }
        assertEquals(HealerDialogue.Choice.CONTINUE, dialogue.advance(language)); // the 4th press leaves the last line
        assertNull(dialogue.advance(language), "a press after the end does nothing");
        assertEquals(Msg.HEALER_TALE_BLESSING.t(language), dialogue.completeText(language));
        for (HealerDialogue piece : new HealerDialogue[]{HealerDialogue.taleFairy(false), HealerDialogue.taleWitch(false), HealerDialogue.taleFire(false), HealerDialogue.taleDen(false), HealerDialogue.taleTablet(false), HealerDialogue.firstDeath()}) {
            piece.setInstantText(true); // #773: a short piece is one line, so its last page closes it, once
            assertEquals(HealerDialogue.Choice.CONTINUE, passLine(piece, language), piece.kind().toString());
            assertNull(piece.advance(language), piece.kind() + " completes once");
        }
    }

    @Test void instantTextOffNeedsTwoPressesPerLineAndOnNeedsOne() {
        Language language = Language.ENGLISH;
        HealerDialogue slow = HealerDialogue.afterVictory(true);
        slow.advance(language);
        assertEquals(Msg.HEALER_VICTORY.t(language), slow.completeText(language), "first press only completes the line");
        slow.advance(language);
        assertEquals(Msg.EDGARD_DARKNESS.t(language), slow.completeText(language));
        HealerDialogue fast = HealerDialogue.afterVictory(true);
        fast.setInstantText(true);
        fast.advance(language);
        assertEquals(Msg.EDGARD_DARKNESS.t(language), fast.completeText(language));
    }

    @Test void togglingMidLineCompletesOrResumesTheReveal() {
        Language language = Language.ENGLISH;
        HealerDialogue dialogue = HealerDialogue.afterVictory(true);
        dialogue.update(HealerDialogue.OPEN_SECONDS); // the screen opens first (D78); letters start after it
        dialogue.update(0.1f);
        int partial = dialogue.visibleCharacters(language);
        assertTrue(partial > 0 && partial < dialogue.completeText(language).length());
        dialogue.setInstantText(true); // switching on shows the whole line at once
        assertEquals(dialogue.completeText(language).length(), dialogue.visibleCharacters(language));
        dialogue.setInstantText(false); // off again: the reveal position it had is kept, not reset to blank
        assertEquals(partial, dialogue.visibleCharacters(language));
        dialogue.advance(language);
        assertEquals(Msg.HEALER_VICTORY.t(language), dialogue.completeText(language));
        assertTrue(dialogue.fullyRevealed(language));
    }

    @Test void instantTextOffKeepsTheLetterByLetterReveal() {
        HealerDialogue dialogue = HealerDialogue.afterVictory(true);
        dialogue.setInstantText(false);
        assertEquals("", dialogue.text(Language.ENGLISH));
        assertFalse(dialogue.fullyRevealed(Language.ENGLISH));
        dialogue.advance(Language.ENGLISH); // first press only completes the line
        assertEquals(Msg.HEALER_VICTORY.t(Language.ENGLISH), dialogue.completeText(Language.ENGLISH));
        assertTrue(dialogue.fullyRevealed(Language.ENGLISH));
    }

    @Test void victoryReusesRevealRulesWithNoChoicesAndCompletesOnlyOnceInBothLanguages() {
        for (Language language : Language.values()) {
            HealerDialogue dialogue = HealerDialogue.afterVictory(true);
            dialogue.update(HealerDialogue.OPEN_SECONDS); // the screen is open (D78); input before that is ignored
            assertTrue(dialogue.postVictory());
            for (Msg line : java.util.List.of(Msg.HEALER_VICTORY, Msg.EDGARD_DARKNESS, Msg.HEALER_GUIDE)) {
                assertEquals(line.t(language), dialogue.completeText(language));
                assertEquals(line == Msg.EDGARD_DARKNESS, dialogue.edgardSpeaking());
                assertEquals("", dialogue.text(language));
                assertNull(dialogue.interact(language, false, 0, false, -1));
                assertNull(dialogue.advance(language));
                assertEquals(line.t(language), dialogue.text(language));
                assertEquals(line == Msg.HEALER_GUIDE ? HealerDialogue.Choice.CONTINUE : null,
                    dialogue.advance(language));
                assertFalse(dialogue.choosing()); assertTrue(dialogue.choices().isEmpty());
            }
            assertNull(dialogue.advance(language));
        }
    }

    /**
     * D304 (the author, 2026-12-18): the healer hints early, in the fire gift told in forest-1, that coins buy more of his fire, so that the player has a reason
     * to look for them. Two pages (D217), the second one saying it, with no number.
     */
    @Test void theFireGiftTellsEarlyThatCoinsBuyMoreFire() {
        assertTrue(Msg.HEALER_TALE_FIREGIFT.t(Language.ENGLISH).split("\n\n")[1].contains("coins"), "the second page names the coins");
        for (Language language : Language.values()) {
            HealerDialogue gift = HealerDialogue.taleFire(false);
            assertEquals(2, gift.pageCount(language), language + ": two pages, not three");
            assertFalse(Msg.HEALER_TALE_FIREGIFT.t(language).matches("(?s).*\\d.*"), language + ": no number in the tale");
        }
    }

    @Test void tutorialTalesAreScriptedWithoutChoicesChecklistOrRepeatedCompletion() {
        Object[][] scripts = {
            {HealerDialogue.Kind.TALE_FAIRY, java.util.List.of(Msg.HEALER_TALE_FAIRY)},
            {HealerDialogue.Kind.TALE_WITCH, java.util.List.of(Msg.HEALER_TALE_WITCH)},
            {HealerDialogue.Kind.TALE_FIRE, java.util.List.of(Msg.HEALER_TALE_FIREGIFT)},
            {HealerDialogue.Kind.TALE_DEN, java.util.List.of(Msg.HEALER_TALE_DEN)},
            {HealerDialogue.Kind.TALE_TABLET, java.util.List.of(Msg.HEALER_TALE_TABLET)},
            {HealerDialogue.Kind.FIRST_DEATH, java.util.List.of(Msg.HEALER_FIRST_DEATH)},
            {HealerDialogue.Kind.TUTORIAL_END, java.util.List.of(Msg.HEALER_TALE_PRAISE, Msg.EDGARD_TALE_READY,
                Msg.HEALER_TALE_HEROES, Msg.HEALER_TALE_BLESSING)}};
        for (Language language : Language.values()) {
            for (Object[] script : scripts) {
                HealerDialogue dialogue = switch ((HealerDialogue.Kind) script[0]) {
                    case TALE_FAIRY -> HealerDialogue.taleFairy(false);
                    case TALE_WITCH -> HealerDialogue.taleWitch(false);
                    case TALE_FIRE -> HealerDialogue.taleFire(false);
                    case TALE_DEN -> HealerDialogue.taleDen(false);
                    case TALE_TABLET -> HealerDialogue.taleTablet(false);
                    case FIRST_DEATH -> HealerDialogue.firstDeath();
                    default -> HealerDialogue.tutorialEnd(false);
                };
                @SuppressWarnings("unchecked") java.util.List<Msg> lines = (java.util.List<Msg>) script[1];
                assertEquals(script[0], dialogue.kind());
                assertTrue(dialogue.scripted()); assertFalse(dialogue.postVictory()); assertFalse(dialogue.showsChecklist());
                for (int i = 0; i < lines.size(); i++) {
                    Msg line = lines.get(i);
                    assertEquals(line.t(language), dialogue.completeText(language));
                    assertEquals(line.name().startsWith("EDGARD_"), dialogue.edgardSpeaking());
                    String[] pages = line.t(language).split("\n\n");
                    for (int page = 0; page < pages.length; page++) {
                        assertNull(dialogue.advance(language), "first press reveals");
                        assertEquals(pages[page], dialogue.text(language));
                        boolean end = i == lines.size() - 1 && page == pages.length - 1;
                        assertEquals(end ? HealerDialogue.Choice.CONTINUE : null, dialogue.advance(language));
                    }
                    assertFalse(dialogue.choosing()); assertTrue(dialogue.choices().isEmpty());
                }
                assertNull(dialogue.advance(language), "completion fires once");
            }
        }
    }

    /** The repository root, found by walking up from the working directory (Gradle runs in core/, an IDE may not). */
    private static java.nio.file.Path repositoryRoot() {
        java.nio.file.Path p = java.nio.file.Path.of("").toAbsolutePath();
        while (p != null && !java.nio.file.Files.isRegularFile(p.resolve("tools/text_style.json"))) p = p.getParent();
        assertNotNull(p, "tools/text_style.json not found above " + java.nio.file.Path.of("").toAbsolutePath());
        return p;
    }

    private static com.badlogic.gdx.utils.JsonValue register() throws java.io.IOException {
        String json = java.nio.file.Files.readString(repositoryRoot().resolve("tools/text_style.json"));
        return new com.badlogic.gdx.utils.JsonReader().parse(json).get("register");
    }

    /**
     * The register groups of docs/TEXT_STYLE.md for one language, shared with tools/check_text_style.py (T2):
     * stems match at the start of a word, words only as whole words, case-insensitive.
     */
    private static java.util.Map<String, java.util.List<java.util.regex.Pattern>> registerGroups(Language language) throws java.io.IOException {
        var groups = new java.util.LinkedHashMap<String, java.util.List<java.util.regex.Pattern>>();
        int flags = java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE
            | java.util.regex.Pattern.UNICODE_CHARACTER_CLASS;
        for (com.badlogic.gdx.utils.JsonValue group : register()) {
            var patterns = new java.util.ArrayList<java.util.regex.Pattern>();
            com.badlogic.gdx.utils.JsonValue terms = group.get(language.code());
            if (terms != null) {
                for (String stem : terms.get("stems").asStringArray())
                    patterns.add(java.util.regex.Pattern.compile("(?<!\\w)" + java.util.regex.Pattern.quote(stem), flags));
                for (String word : terms.get("words").asStringArray())
                    patterns.add(java.util.regex.Pattern.compile("(?<!\\w)" + java.util.regex.Pattern.quote(word) + "(?!\\w)", flags));
            }
            groups.put(group.name, patterns);
        }
        return groups;
    }

    /**
     * Every word this test pinned before the list moved to tools/text_style.json, with the group and language that
     * must hold it: the data may grow, never drop or move them. (Before D74 each word was checked in every language as
     * a substring; now each is checked in its own language, at a word start, so "alive" no longer trips "live".)
     */
    @Test void sharedRegisterListKeepsEveryWordThisTestUsedToPin() throws java.io.IOException {
        String[][] floor = {
            {"controls", "en", "lever", "button", "press", "jump", "key", "stick"},
            {"controls", "de", "hebel", "taste", "drück", "spring", "knopf"},
            {"controls", "pl", "dźwign", "przycisk", "naciśn", "skocz", "klawisz", "drążek"},
            {"controls", "uk", "важіл", "кнопк", "натисн", "стрибк", "клавіш"},
            {"controls", "be", "рычаг", "націсн", "скачк", "клавіш"},
            {"lives", "en", "live", "lives"}, {"lives", "de", "leben"}, {"lives", "pl", "życi"},
            {"lives", "uk", "життя", "життів"}, {"lives", "be", "жыцц"},
            {"respawn", "en", "respawn"}, {"respawn", "de", "wiederbele"}, {"respawn", "pl", "odrodz"},
            {"respawn", "uk", "відродж"}, {"respawn", "be", "адраджэн"},
            {"retry", "en", "retry", "restart"}, {"retry", "de", "neustart"}, {"retry", "pl", "ponown", "restart"},
            {"retry", "uk", "повтор", "рестарт"}, {"retry", "be", "паўтор", "рэстарт"},
            {"checkpoint", "en", "checkpoint"}, {"checkpoint", "de", "kontrollpunkt", "speicherpunkt"},
            {"checkpoint", "pl", "punkt kontrol"}, {"checkpoint", "uk", "контрольн"}, {"checkpoint", "be", "кантрольн"}};
        com.badlogic.gdx.utils.JsonValue register = register();
        for (String[] row : floor) {
            com.badlogic.gdx.utils.JsonValue terms = register.get(row[0]) == null ? null : register.get(row[0]).get(row[1]);
            assertNotNull(terms, "tools/text_style.json lost the group " + row[0] + "/" + row[1]);
            var held = new java.util.HashSet<String>(java.util.List.of(terms.get("stems").asStringArray()));
            held.addAll(java.util.List.of(terms.get("words").asStringArray()));
            for (int i = 2; i < row.length; i++)
                assertTrue(held.contains(row[i]), "tools/text_style.json lost " + row[i] + " from " + row[0] + "/" + row[1]);
        }
    }

    @Test void tutorialTalesStayInFairyTaleRegisterWithoutNamingControlsOrMechanics() throws java.io.IOException {
        // #228: the thread explains the returns in images; no control and no game term in any language.
        for (Language language : Language.values()) {
            var groups = registerGroups(language);
            for (HealerDialogue d : new HealerDialogue[]{HealerDialogue.taleFairy(false), HealerDialogue.taleWitch(false),
                HealerDialogue.taleFire(false), HealerDialogue.taleDen(false), HealerDialogue.taleTablet(false), HealerDialogue.tutorialEnd(false)}) {
                String text = "";
                for (int i = 0; i < 12; i++) { text += d.completeText(language) + " "; if (d.advance(language) == null) d.advance(language); }
                for (var group : groups.entrySet()) for (var pattern : group.getValue())
                    assertFalse(pattern.matcher(text).find(), language + " names " + group.getKey() + ": " + pattern);
            }
        }
    }

    @Test void firstPressRevealsAndNextAdvancesInBothLanguagesWithoutChoosing() {
        for (Language language : Language.values()) {
            HealerDialogue dialogue = new HealerDialogue(false, false, false, false, false, false, true);
            assertEquals("", dialogue.text(language));
            dialogue.update(HealerDialogue.OPEN_SECONDS);
            assertEquals("", dialogue.text(language), "no letter while the screen opens");
            dialogue.update(.1f);
            assertTrue(dialogue.text(language).length() > 0);
            assertTrue(dialogue.text(language).length() < dialogue.completeText(language).length());
            dialogue.advance(language);
            assertEquals(Msg.HEALER_GREETING.t(language).split("\n\n")[0], dialogue.text(language));
            passLine(dialogue, language);
            assertEquals("", dialogue.text(language));
            assertTrue(dialogue.edgardSpeaking());
            toChoices(dialogue, language);
            assertEquals(2, dialogue.choices().size());
            assertFalse(dialogue.choices().contains(HealerDialogue.Choice.BREW));
        }
    }

    /** #763, D183: two healer lines, then the two choices of the pre-boss meeting's navigation; no checklist, no CONTINUE. */
    @Test void theBossRetryOfferIsTwoHealerLinesThenGatherOrFightOnWithTheSameNavigation() {
        for (Language language : Language.values()) {
            HealerDialogue offer = HealerDialogue.bossRetry(true);
            assertEquals(HealerDialogue.Kind.BOSS_RETRY, offer.kind());
            assertFalse(offer.showsChecklist());
            assertTrue(offer.choices().size() == 2, "the choices are known from the start, the view builds them once");
            assertEquals(java.util.List.of(HealerDialogue.Choice.GATHER, HealerDialogue.Choice.FIGHT_ON), offer.choices());
            offer.update(HealerDialogue.OPEN_SECONDS);
            for (Msg line : java.util.List.of(Msg.HEALER_RETRY_WEAK, Msg.HEALER_RETRY_GATHER)) {
                assertEquals(line.t(language), offer.completeText(language));
                assertFalse(offer.edgardSpeaking());
                assertNull(offer.interact(language, true, 0, true, 0), "the first press reveals the line");
                assertFalse(offer.choosing());
                assertNull(offer.interact(language, true, 0, true, 0), "the next press advances; it never also picks a choice");
            }
            assertTrue(offer.choosing(), "after the last line the choices open");
            offer.update(HealerDialogue.CHOICE_SETTLE_SECONDS);
            assertNull(offer.interact(language, true, 0, false, -1), "a fresh advance press picks nothing once the choices are open");
            assertEquals(0, offer.selected());
            assertNull(offer.interact(language, true, 1, true, -1), "navigation wins over confirmation, even with the mirrored action held");
            assertEquals(HealerDialogue.Choice.FIGHT_ON, offer.choices().get(offer.selected()));
            assertEquals(HealerDialogue.Choice.FIGHT_ON, offer.interact(language, false, 0, true, -1));
            assertEquals(HealerDialogue.Choice.GATHER, offer.interact(language, false, 0, false, 0), "a tap picks the first choice");
            assertNull(offer.interact(language, false, 0, false, -1), "holding picks nothing");
            assertTrue(offer.scripted(), "no checklist, so the level-exit guard treats it as a scene");
        }
    }

    /** #763: the offer's two lines stay short; their places are measured by {@link #noLineGrowsPastItsMeasuredHeight}. */
    @Test void theBossRetryTextStaysWithinTheTaleLimit() {
        for (Language language : Language.values()) for (Msg line : new Msg[]{Msg.HEALER_RETRY_WEAK, Msg.HEALER_RETRY_GATHER})
            assertTrue(line.t(language).length() <= 152, language + " " + line + " stays within the tale limit of 152 characters");
    }

    @Test void theBossRetryTextKeepsTheTaleRegisterWithoutNamingControlsOrMechanics() throws java.io.IOException {
        for (Language language : Language.values()) {
            var groups = registerGroups(language);
            String text = Msg.HEALER_RETRY_WEAK.t(language) + " " + Msg.HEALER_RETRY_GATHER.t(language);
            assertFalse(text.isBlank(), language + " has the offer's two lines");
            for (var group : groups.entrySet()) for (var pattern : group.getValue())
                assertFalse(pattern.matcher(text).find(), language + " names " + group.getKey() + ": " + pattern);
        }
    }

    @Test void navigationCannotConfirmEvenWhenMirroredGamepadActionIsSimultaneous() {
        HealerDialogue dialogue = new HealerDialogue(false, true, true, false, false, false, true);
        dialogue.update(HealerDialogue.OPEN_SECONDS); // the screen is open (D78); input before that is ignored
        toChoices(dialogue, Language.ENGLISH);
        dialogue.update(HealerDialogue.CHOICE_SETTLE_SECONDS);
        assertNull(dialogue.interact(Language.ENGLISH, true, 1, true, -1));
        assertEquals(HealerDialogue.Choice.FIGHT, dialogue.choices().get(dialogue.selected()));
        assertEquals(HealerDialogue.Choice.FIGHT, dialogue.interact(Language.ENGLISH, false, 0, true, -1));
        assertEquals(HealerDialogue.Choice.RETURN, dialogue.interact(Language.ENGLISH, false, 0, false, 0));
    }

    @Test void fullRecipeKeepsIntroductionThenBrewsWithoutReturnOrUnempoweredFightChoice() {
        for (Language language : Language.values()) {
            HealerDialogue dialogue = new HealerDialogue(true, true, true, true, false, false, true);
            dialogue.update(HealerDialogue.OPEN_SECONDS); // the screen is open (D78); input before that is ignored
            for (Msg message : java.util.List.of(Msg.HEALER_GREETING, Msg.EDGARD_REPLY)) {
                assertEquals(message.t(language), dialogue.completeText(language));
                assertEquals(message == Msg.EDGARD_REPLY, dialogue.edgardSpeaking());
                for (int press = 0; press < 4 && dialogue.currentLine() == message; press++)
                    assertNull(dialogue.interact(language, true, 0, true, 0), "Reading the introduction never brews");
            }
            assertEquals(Msg.HEALER_READY.t(language), dialogue.completeText(language));
            assertFalse(dialogue.edgardSpeaking());
            assertTrue(dialogue.choices().isEmpty());
            while (dialogue.page() + 1 < dialogue.pageCount(language))
                assertNull(dialogue.interact(language, true, 0, true, 0), "An earlier page never brews");
            assertNull(dialogue.interact(language, true, 0, true, 0), "First fresh press only reveals the line");
            assertFalse(dialogue.choosing());
            assertNull(dialogue.interact(language, false, 0, false, -1), "Holding cannot brew");
            assertEquals(HealerDialogue.Choice.BREW, dialogue.interact(language, true, 0, false, -1));
            HealerDialogue paid = new HealerDialogue(false, false, true, false, true, false, true);
            toChoices(paid, language);
            assertEquals(java.util.List.of(HealerDialogue.Choice.FIGHT), paid.choices());
        }
    }

    @Test void completingLastLineDoesNotActivateAChoiceWithTheSamePressOrTap() {
        HealerDialogue dialogue = new HealerDialogue(true, true, true, true, true, false, true);
        dialogue.update(HealerDialogue.OPEN_SECONDS); // the screen is open (D78); input before that is ignored
        dialogue.advance(Language.ENGLISH); dialogue.advance(Language.ENGLISH); dialogue.advance(Language.ENGLISH);
        assertFalse(dialogue.choosing());
        assertNull(dialogue.interact(Language.ENGLISH, true, 0, true, 0));
        assertTrue(dialogue.choosing());
        assertEquals(java.util.List.of(HealerDialogue.Choice.FIGHT), dialogue.choices());
    }

    @Test void refusalDistinguishesIngredientsPaymentAndBoth() {
        for (Language language : Language.values()) {
            boolean[][] cases = {{false, true, true}, {true, false, true}, {true, true, false}, {false, false, false}};
            Msg[] expected = {Msg.HEALER_INGREDIENTS, Msg.HEALER_INGREDIENTS, Msg.HEALER_PAYMENT, Msg.HEALER_BOTH};
            for (int i = 0; i < cases.length; i++) {
                var c = cases[i];
                HealerDialogue dialogue = new HealerDialogue(c[0], c[1], c[2], false, false, false, true);
                passLine(dialogue, language);
                passLine(dialogue, language);
                assertEquals(expected[i], dialogue.currentLine());
            }
        }
    }

    @Test void returningGreetingChecksCurrentRecipeStateForEveryLanguage() {
        for (Language language : Language.values()) {
            boolean[][] cases = {{false, true, true}, {true, false, true}, {true, true, false}, {false, true, false}};
            Msg[] expected = {Msg.HEALER_INGREDIENTS, Msg.HEALER_INGREDIENTS, Msg.HEALER_PAYMENT, Msg.HEALER_BOTH};
            for (int i = 0; i < cases.length; i++) {
                boolean[] c = cases[i];
                HealerDialogue dialogue = new HealerDialogue(c[0], c[1], c[2], false, false, true, true);
                assertEquals(Msg.HEALER_RETURN_GREETING.t(language), dialogue.completeText(language));
                assertFalse(dialogue.edgardSpeaking());
                passLine(dialogue, language);
                assertEquals(Msg.HEALER_RETURN_CHECK.t(language), dialogue.completeText(language));
                passLine(dialogue, language);
                assertEquals(expected[i].t(language), dialogue.completeText(language));
                passLine(dialogue, language);
                assertEquals(Msg.HEALER_OFFER.t(language), dialogue.completeText(language));
                toChoices(dialogue, language);
                assertEquals(java.util.List.of(HealerDialogue.Choice.RETURN, HealerDialogue.Choice.FIGHT), dialogue.choices());
                assertEquals(0, dialogue.selected(), "Return remains the initial selection after repeat visits");
            }

            HealerDialogue newlyComplete = new HealerDialogue(true, true, true, true, false, true, true);
            for (Msg line : java.util.List.of(Msg.HEALER_RETURN_GREETING, Msg.HEALER_RETURN_CHECK)) {
                assertEquals(line.t(language), newlyComplete.completeText(language));
                passLine(newlyComplete, language);
            }
            assertEquals(Msg.HEALER_READY.t(language), newlyComplete.completeText(language));
            assertEquals(HealerDialogue.Choice.BREW, passLine(newlyComplete, language));

            HealerDialogue paid = new HealerDialogue(false, false, false, false, true, true, true);
            assertEquals(Msg.HEALER_PAID.t(language), paid.completeText(language));
            assertFalse(paid.completeText(language).equals(Msg.HEALER_RETURN_GREETING.t(language)));
        }
    }

    /** D304: the healer's fireballs are a choice of their own, with one new line before it, whatever else the meeting offers. */
    @Test void theFireballsAreAChoiceOfTheirOwnBesideTheElixirTheWayBackAndTheFight() {
        for (Language language : Language.values()) {
            // The elixir can be brewed: the brewing is a choice too now, the line of the fireballs after the ready line.
            HealerDialogue brewable = new HealerDialogue(true, true, true, true, false, true, true, true);
            assertEquals(Msg.HEALER_RETURN_GREETING.t(language), brewable.completeText(language));
            passLine(brewable, language); passLine(brewable, language);
            assertEquals(Msg.HEALER_READY.t(language), brewable.completeText(language));
            assertNull(passLine(brewable, language), "no automatic brewing while the fireballs are on offer");
            assertEquals(Msg.HEALER_FIREBALLS.t(language), brewable.completeText(language));
            assertFalse(brewable.edgardSpeaking());
            assertNull(passLine(brewable, language));
            assertTrue(brewable.choosing());
            assertEquals(java.util.List.of(HealerDialogue.Choice.BREW, HealerDialogue.Choice.FIREBALLS), brewable.choices());
            // The elixir cannot be brewed: back, fireballs, fight, in that order, the way back first.
            HealerDialogue missing = new HealerDialogue(true, false, true, false, false, true, true, true);
            for (Msg expected : java.util.List.of(Msg.HEALER_RETURN_GREETING, Msg.HEALER_RETURN_CHECK, Msg.HEALER_INGREDIENTS, Msg.HEALER_FIREBALLS, Msg.HEALER_OFFER)) {
                assertEquals(expected.t(language), missing.completeText(language));
                passLine(missing, language);
            }
            assertEquals(java.util.List.of(HealerDialogue.Choice.RETURN, HealerDialogue.Choice.FIREBALLS, HealerDialogue.Choice.FIGHT), missing.choices());
            assertEquals(0, missing.selected(), "the way back stays the first selection");
            // After the elixir is paid: the fireballs between the two lines, then the fireballs or the fight.
            HealerDialogue paid = new HealerDialogue(false, false, true, false, true, false, true, true);
            for (Msg expected : java.util.List.of(Msg.HEALER_PAID, Msg.HEALER_FIREBALLS, Msg.HEALER_LOCK)) {
                assertEquals(expected.t(language), paid.completeText(language));
                passLine(paid, language);
            }
            assertEquals(java.util.List.of(HealerDialogue.Choice.FIREBALLS, HealerDialogue.Choice.FIGHT), paid.choices());
        }
    }

    /**
     * D304, the author's decision: the two purchases are separate. The meeting that goes on after the fireballs were bought, with the elixir still within the
     * hero's means, ends in the choice of brewing or fighting; the last press never brews it.
     */
    @Test void afterTheFireballsTheElixirIsAChoiceBesideTheFightNeverAutomatic() {
        for (Language language : Language.values()) {
            HealerDialogue resumed = new HealerDialogue(true, true, true, true, false, true, true, false, true);
            resumed.setInstantText(true);
            resumed.update(HealerDialogue.OPEN_SECONDS);
            assertEquals(Msg.HEALER_READY.t(language), resumed.completeText(language), "no greeting again");
            for (int press = 0; press < 6 && !resumed.choosing(); press++) assertNull(resumed.advance(language), "no press of the ready line brews anything");
            assertTrue(resumed.choosing());
            assertEquals(java.util.List.of(HealerDialogue.Choice.BREW, HealerDialogue.Choice.FIGHT), resumed.choices());
            resumed.update(HealerDialogue.CHOICE_SETTLE_SECONDS);
            assertEquals(HealerDialogue.Choice.BREW, resumed.interact(language, false, 0, true, -1), "the elixir first");
            resumed.select(1);
            assertEquals(HealerDialogue.Choice.FIGHT, resumed.interact(language, false, 0, true, -1), "or the fight with the fire alone");
        }
        HealerDialogue untouched = new HealerDialogue(true, true, true, true, false, true, true, false, false);
        untouched.setInstantText(true);
        HealerDialogue.Choice taken = null;
        for (int press = 0; press < 8 && taken == null; press++) taken = untouched.advance(Language.ENGLISH);
        assertEquals(HealerDialogue.Choice.BREW, taken, "with nothing else to buy the brewing is still automatic");
    }

    /** D304: the fireballs bought in a paid scene take their choice away and nothing else, and the press that bought cannot also start the fight. */
    @Test void buyingTheFireballsInAPaidSceneLeavesTheFightAloneOnTheLeaf() {
        Language language = Language.ENGLISH;
        HealerDialogue paid = new HealerDialogue(false, false, true, false, true, false, true, true);
        paid.setInstantText(true);
        paid.update(HealerDialogue.OPEN_SECONDS);
        toChoices(paid, language);
        paid.update(HealerDialogue.CHOICE_SETTLE_SECONDS);
        assertTrue(paid.fireballsOffered());
        paid.select(1);
        assertEquals(HealerDialogue.Choice.FIGHT, paid.choices().get(paid.selected()));
        paid.select(0);
        assertEquals(HealerDialogue.Choice.FIREBALLS, paid.interact(language, false, 0, true, -1));
        paid.boughtFireballs();
        assertFalse(paid.fireballsOffered());
        assertTrue(paid.choosing(), "the scene stays where it is");
        assertEquals(java.util.List.of(HealerDialogue.Choice.FIGHT), paid.choices());
        assertEquals(0, paid.selected());
        assertNull(paid.interact(language, false, 0, true, -1), "the same press does not start the fight");
        paid.update(HealerDialogue.CHOICE_SETTLE_SECONDS);
        assertEquals(HealerDialogue.Choice.FIGHT, paid.interact(language, false, 0, true, -1));
    }

    /** D304: with nothing to buy a meeting is what it was: the same lines, the same choices, an elixir brewed by the press that ends the ready line. */
    @Test void withNoFireballsOnOfferTheMeetingIsUnchanged() {
        for (Language language : Language.values()) {
            HealerDialogue ready = new HealerDialogue(true, true, true, true, false, true, true, false);
            passLine(ready, language); passLine(ready, language);
            assertEquals(HealerDialogue.Choice.BREW, passLine(ready, language));
            assertFalse(ready.fireballsOffered());
            HealerDialogue refused = new HealerDialogue(false, false, false, false, false, true, true, false);
            toChoices(refused, language);
            assertEquals(java.util.List.of(HealerDialogue.Choice.RETURN, HealerDialogue.Choice.FIGHT), refused.choices());
            HealerDialogue paid = new HealerDialogue(false, false, true, false, true, false, true, false);
            toChoices(paid, language);
            assertEquals(java.util.List.of(HealerDialogue.Choice.FIGHT), paid.choices());
        }
    }

    /** Reads the line on screen to its end, every page of it, and goes to the next line (or the choices, or the end). */
    private static HealerDialogue.Choice passLine(HealerDialogue dialogue, Language language) {
        Msg line = dialogue.currentLine();
        HealerDialogue.Choice choice = null;
        for (int press = 0; press < 8 && choice == null && dialogue.currentLine() == line && !dialogue.choosing(); press++)
            choice = dialogue.advance(language);
        return choice;
    }

    /**
     * Review of #903 (2026-12-10): quick taps turned the pages and the next one, on the same leaf, started the boss fight. The
     * choices wait before they take an answer, and a press meanwhile starts the wait again: by key, pad or touch alike.
     */
    @Test void pressesThatWereTurningThePagesNeverAnswerTheChoices() {
        Language language = Language.ENGLISH;
        for (HealerDialogue dialogue : new HealerDialogue[]{new HealerDialogue(false, false, false, false, false, false, true),
            new HealerDialogue(false, false, false, false, true, false, true), HealerDialogue.bossRetry(true)}) {
            dialogue.setInstantText(true);
            dialogue.update(HealerDialogue.OPEN_SECONDS);
            int last = dialogue.kind() == HealerDialogue.Kind.BOSS_RETRY ? 1 : 0;
            for (int press = 0; press < 60; press++) { // a press every 0.2 s, each a confirm and a tap on a choice at once
                assertNull(dialogue.interact(language, true, 0, true, last), dialogue.kind() + " press " + press);
                dialogue.update(.2f);
            }
            assertTrue(dialogue.choosing());
            assertFalse(dialogue.choicesReady(), "still waiting while the presses go on");
            assertNull(dialogue.interact(language, false, 1, false, -1), "the selection moves meanwhile");
            assertNull(dialogue.interact(language, false, 0, true, -1), "one more press starts the wait again");
            dialogue.update(HealerDialogue.CHOICE_SETTLE_SECONDS - .05f);
            assertFalse(dialogue.choicesReady());
            dialogue.update(.1f);
            assertTrue(dialogue.choicesReady(), "a pause of the wait's length opens them");
            assertEquals(dialogue.choices().get(last), dialogue.interact(language, false, 0, false, last), dialogue.kind().name());
        }
    }

    @Test void touchTargetsAreDistinctAndLargeEnoughInLogicalPixels() {
        HealerDialogueView view = new HealerDialogueView(new com.jlogicsoftware.kimeria.Assets() {
            @Override public com.badlogic.gdx.graphics.g2d.TextureRegion region(String path, com.badlogic.gdx.graphics.Texture.TextureFilter filter) {
                return new com.badlogic.gdx.graphics.g2d.TextureRegion();
            }
        });
        // D217: the choices are rows on the right leaf, 120 px each from y 48; a single one stands between them.
        assertEquals(0, view.choiceAt(new Vector2(450, 100), 2));
        assertEquals(1, view.choiceAt(new Vector2(450, 220), 2));
        assertEquals(0, view.choiceAt(new Vector2(450, 170), 1));
        assertEquals(-1, view.choiceAt(new Vector2(450, 60), 1), "above the one choice nothing is chosen");
        assertEquals(-1, view.choiceAt(new Vector2(150, 100), 2), "the left leaf is not a button");
        assertEquals(-1, view.choiceAt(new Vector2(450, 300), 2), "below the rows nothing is chosen");
        assertTrue(HealerDialogueView.CHOICE_STEP >= BookPage.ROW_TIGHT_H, "touch targets stay as large as a menu row");
        // D304: three rows (the way back, the fireballs, the fight) stand 84 px apart from the same top and stay on the page.
        assertEquals(0, view.choiceAt(new Vector2(450, 60), 3));
        assertEquals(1, view.choiceAt(new Vector2(450, 140), 3));
        assertEquals(2, view.choiceAt(new Vector2(450, 220), 3));
        assertEquals(-1, view.choiceAt(new Vector2(450, 304), 3), "below the third row nothing is chosen");
        assertTrue(HealerDialogueView.CHOICE_STEP_OF_THREE >= BookPage.ROW_TIGHT_H, "touch targets of three rows stay as large as a menu row");
        assertTrue(HealerDialogueView.CHOICE_Y + 3 * HealerDialogueView.CHOICE_STEP_OF_THREE <= BookPage.BOTTOM, "three choices on the page");
    }

    /** D217: the words stand in the story's column of the right leaf, and eight lines of the 24 px font end on the page. */
    @Test void theWordsColumnHoldsEightLines() {
        assertEquals(IntroBook.COLUMN_WIDTH, HealerDialogueView.LINE_W, .001f);
        assertTrue(HealerDialogueView.LINE_TOP + HealerDialogueView.TEXT_LINES * FontSizes.LARGE_LINE <= BookPage.BOTTOM);
    }

    /**
     * D217: every page of every spoken message fits its leaf in all five languages, and no message takes more than two pages, so a
     * rewrite or translation that grows one past that fails here. Replaces the line counts of the 12 px column (#903).
     */
    @Test void everyPageOfEveryLineFitsItsLeaf() {
        var font = dialogueFont(FontSizes.DIALOGUE);
        for (Msg message : Msg.values()) {
            if (!isSpokenDialogueLine(message)) continue;
            for (Language language : Language.values()) {
                String[] pages = message.t(language).split("\n\n", -1);
                assertTrue(pages.length <= 2, language + " " + message + " takes " + pages.length + " pages");
                for (String page : pages) {
                    assertEquals(page.strip(), page, language + " " + message + ": a page neither starts nor ends in a blank");
                    assertFalse(page.isEmpty() || page.contains("\n"), language + " " + message + ": a break is one blank line");
                    assertPageFits(font, page, language, message);
                }
            }
        }
        for (Language language : Language.values()) assertFalse(Msg.HEALER_TALE_THREAD_BOSS.t(language).contains("\u2014"), "no em dash");
        font.dispose();
    }

    /** The most letters on one page, in any language (measured 2026-12-10, D217). */
    private static final int LONGEST_PAGE = 153;

    private static BitmapFont dialogueFont(int size) {
        var fontData = new BitmapFont.BitmapFontData(Gdx.files.internal("fonts/generated/KimeriaChip-" + size + ".fnt"), false);
        return new BitmapFont(fontData, new TextureRegion(new MetricsTexture()), false);
    }

    /**
     * The typewriter's glyph map covers every glyph of every spoken line in all five languages, laid out as the view lays it
     * out: the whole page reveals at its last letter, none shows before the first. Its starting room is above the longest
     * real page, so it never grows in play; a glyph that is not in the text fails loudly instead of hiding the rest.
     */
    @Test void theGlyphMapCoversEveryLineAndFailsLoudly() {
        var fontData = new BitmapFont.BitmapFontData(Gdx.files.internal("fonts/generated/KimeriaChip-" + FontSizes.DIALOGUE + ".fnt"), false);
        var font = new BitmapFont(fontData, new TextureRegion(new MetricsTexture()), false);
        com.badlogic.gdx.utils.IntArray map = new com.badlogic.gdx.utils.IntArray();
        int longestGlyphs = 0, longestLetters = 0;
        for (Language language : Language.values()) for (Msg message : Msg.values()) {
            if (!isSpokenDialogueLine(message)) continue;
            String text = message.t(language);
            for (int start = 0; start < text.length(); ) {
                int at = text.indexOf("\n\n", start), end = at < 0 ? text.length() : at;
                GlyphLayout layout = new GlyphLayout();
                layout.setText(font, text, start, end, Color.WHITE, HealerDialogueView.LINE_W, Align.left, true, null);
                HealerDialogueView.mapGlyphs(layout, text, start, map);
                int glyphs = 0;
                for (int r = 0; r < layout.runs.size; r++) glyphs += layout.runs.get(r).glyphs.size;
                assertEquals(glyphs, map.size, language + " " + message + ": every glyph is mapped");
                assertEquals(glyphs, HealerDialogueView.glyphsFor(map, end - start), language + " " + message + ": the whole page reveals");
                assertEquals(0, HealerDialogueView.glyphsFor(map, 0));
                longestGlyphs = Math.max(longestGlyphs, glyphs);
                longestLetters = Math.max(longestLetters, end - start);
                start = end + 2;
            }
        }
        assertEquals(LONGEST_PAGE, longestLetters, "the longest page of any line");
        assertTrue(HealerDialogueView.LINE_GLYPHS >= longestGlyphs, "the glyph map never grows in play: " + longestGlyphs);
        GlyphLayout other = new GlyphLayout(font, "abc");
        assertThrows(IllegalStateException.class, () -> HealerDialogueView.mapGlyphs(other, "xyz", 0, map));
        font.dispose();
    }

    /** The speaker follows the script line by line: the lit window and the text side name the same speaker. */
    @Test void theSpeakerFollowsEveryScript() {
        assertSpeakers(HealerDialogue.taleFairy(false), "H"); // #773: each short piece is one healer line
        assertSpeakers(HealerDialogue.taleWitch(false), "H");
        assertSpeakers(HealerDialogue.taleFire(false), "H");
        assertSpeakers(HealerDialogue.taleDen(false), "H");
        assertSpeakers(HealerDialogue.taleTablet(false), "H"); // #994
        assertSpeakers(HealerDialogue.firstDeath(), "H");
        assertSpeakers(HealerDialogue.tutorialEnd(false), "HEHH");
        assertSpeakers(HealerDialogue.afterVictory(true), "HEH");
        assertSpeakers(new HealerDialogue(false, false, false, false, false, false, true), "HEHH");
        assertSpeakers(new HealerDialogue(true, true, true, true, false, false, true), "HEH");
        assertSpeakers(new HealerDialogue(true, true, true, true, false, true, true), "HHH");
        assertSpeakers(new HealerDialogue(false, false, false, false, false, false, false), "HEHHH"); // #773: the thread line after Edgard's reply
        assertSpeakers(new HealerDialogue(true, true, true, true, false, false, false), "HEHH");
        assertSpeakers(new HealerDialogue(true, true, true, true, false, true, false), "HHH"); // a return visit has no thread line
        assertSpeakers(new HealerDialogue(false, false, false, false, true, false, false), "HH");
        assertSpeakers(new HealerDialogue(false, false, false, false, true, false, true), "HH");
    }

    private static void assertSpeakers(HealerDialogue dialogue, String expected) {
        Language language = Language.ENGLISH;
        dialogue.setInstantText(true);
        for (int i = 0; i < expected.length(); i++) {
            boolean edgard = expected.charAt(i) == 'E';
            assertEquals(edgard, dialogue.edgardSpeaking(), "line " + i + " " + dialogue.currentLine());
            assertEquals(edgard, dialogue.currentLine().name().startsWith("EDGARD_"), "line " + i + " key");
            if (i + 1 < expected.length()) passLine(dialogue, language);
        }
        Msg last = dialogue.currentLine();
        passLine(dialogue, language);
        assertSame(last, dialogue.currentLine(), "the script has exactly " + expected.length() + " lines");
    }

    /** D78: the screen opens in at most 0.3 s, letters wait for it, and paused time (no update) does not open it. */
    @Test void theScreenOpensInAtMostAThirdOfASecondBeforeAnyLetter() {
        assertTrue(HealerDialogue.OPEN_SECONDS <= .3f);
        HealerDialogue dialogue = HealerDialogue.tutorialEnd(false);
        assertEquals(0f, dialogue.openProgress());
        dialogue.update(HealerDialogue.OPEN_SECONDS / 2f);
        assertEquals(.5f, dialogue.openProgress(), .001f);
        assertEquals(0, dialogue.visibleCharacters(Language.ENGLISH));
        assertEquals(0f, dialogue.lineTime());
        dialogue.update(HealerDialogue.OPEN_SECONDS); // overshoots the opening by half of it: that half reveals letters
        assertEquals(1f, dialogue.openProgress(), .001f);
        assertEquals(HealerDialogue.OPEN_SECONDS / 2f, dialogue.lineTime(), .001f);
        assertTrue(dialogue.visibleCharacters(Language.ENGLISH) > 0);
        dialogue.advance(Language.ENGLISH);
        dialogue.advance(Language.ENGLISH);
        assertEquals(0f, dialogue.lineTime(), "a new line restarts the glint");
        assertEquals(1f, dialogue.openProgress(), .001f, "the screen opens once, not per line");
    }

    /**
     * D78 review: the view draws no text until the screen is open, so presses and taps during the opening act on nothing:
     * with instant text off a press does not skip the typewriter; with it on, quick presses do not advance unseen lines, and
     * a tap on a choice does nothing either. After the opening the same input works as before.
     */
    @Test void inputDuringTheOpeningIsIgnored() {
        for (boolean instant : new boolean[]{false, true}) {
            Language language = Language.ENGLISH;
            HealerDialogue tale = HealerDialogue.tutorialEnd(false);
            tale.setInstantText(instant);
            tale.update(HealerDialogue.OPEN_SECONDS / 3f);
            assertNull(tale.interact(language, true, 0, true, -1));
            assertNull(tale.interact(language, true, 1, true, 0));
            assertEquals(Msg.HEALER_TALE_PRAISE, tale.currentLine(), "instant text " + instant + ": no line skipped unseen");
            assertEquals(instant ? tale.completeText(language).length() : 0, tale.visibleCharacters(language),
                "instant text " + instant + ": the typewriter is not skipped");
            tale.update(HealerDialogue.OPEN_SECONDS);
            assertTrue(tale.openProgress() >= 1f);
            tale.interact(language, true, 0, true, -1);
            if (!instant) {
                assertTrue(tale.fullyRevealed(language), "after the opening the first press reveals the line");
                tale.interact(language, true, 0, true, -1);
            }
            assertEquals(Msg.EDGARD_TALE_READY, tale.currentLine(), "after the opening a press advances");

            HealerDialogue stop = new HealerDialogue(false, false, false, false, true, false, true);
            stop.setInstantText(instant);
            for (int i = 0; i < 10 && !stop.choosing(); i++) stop.advance(language);
            assertTrue(stop.choosing());
            assertNull(stop.interact(language, false, 0, true, 0), "no choice is taken before the screen is open");
            stop.update(HealerDialogue.OPEN_SECONDS + HealerDialogue.CHOICE_SETTLE_SECONDS);
            assertEquals(HealerDialogue.Choice.FIGHT, stop.interact(language, false, 0, true, 0));
        }
    }

    /** The screen's parts stay on their leaves and apart (logical px, Y down). */
    @Test void theScreenPartsDoNotOverlap() {
        assertTrue(HealerDialogueView.WINDOW_Y >= BookPage.TOP, "the windows start with the page's band");
        assertTrue(HealerDialogueView.EDGARD_WINDOW_X >= BookPage.LEFT && HealerDialogueView.EDGARD_WINDOW_X + HealerDialogueView.WINDOW < HealerDialogueView.HEALER_WINDOW_X,
            "Edgard's window, then the healer's");
        assertTrue(HealerDialogueView.HEALER_WINDOW_X + HealerDialogueView.WINDOW <= BookPage.LEFT + BookPage.WIDTH, "both on the left leaf");
        assertTrue(HealerDialogueView.LINE_X >= IntroBook.SPINE_X, "the words on the right leaf");
        assertTrue(HealerDialogueView.WINDOW_Y + HealerDialogueView.WINDOW < HealerDialogueView.NAME_TOP, "names under the windows");
        assertTrue(HealerDialogueView.NAME_TOP < HealerDialogueView.THREAD_Y, "the thread hangs under the names");
        assertTrue(HealerDialogueView.CHOICE_Y + 2 * HealerDialogueView.CHOICE_STEP <= BookPage.BOTTOM, "two choices on the page");
        assertTrue(HealerDialogueView.HINT_Y >= IntroBook.COVER_BOTTOM, "the prompt is on the black under the book");
        assertTrue(HealerDialogueView.HINT_Y + FontSizes.DIALOGUE <= HealerDialogueView.SCREEN_H - 6f);
    }

    /** "Next >" and "&lt; Back" in the large face, in every language: on the screen, and each wholly on its own side of the tap zones. */
    @Test void thePromptsUnderTheBookFitInEveryLanguage() {
        BitmapFont font = dialogueFont(FontSizes.DIALOGUE);
        for (Language language : Language.values()) {
            GlyphLayout next = new GlyphLayout(font, Msg.HEALER_HINT.t(language));
            GlyphLayout back = new GlyphLayout(font, Msg.HEALER_HINT_BACK.t(language));
            assertTrue(next.width <= HealerDialogueView.HINT_W && back.width <= HealerDialogueView.HINT_W, () -> language + " wraps");
            assertTrue(HealerDialogueView.HINT_NEXT_RIGHT - next.width > HealerDialogueView.BACK_ZONE_W, () -> language + " Next reaches the back zone");
            assertTrue(HealerDialogueView.HINT_BACK_X + back.width <= HealerDialogueView.BACK_ZONE_W, () -> language + " Back leaves its zone");
        }
        float lowest = HealerDialogueView.HINT_Y + font.getCapHeight() - font.getDescent();
        assertTrue(lowest <= HealerDialogueView.SCREEN_H, "descenders stay on the screen: " + lowest);
    }

    private static boolean isSpokenDialogueLine(Msg message) {
        if (message == Msg.HEALER_RETURN || message == Msg.HEALER_BREW || message == Msg.HEALER_BUY_FIREBALLS || message == Msg.HEALER_FIGHT
            || message == Msg.HEALER_RETRY_GO_BACK || message == Msg.HEALER_RETRY_FIGHT_ON || message == Msg.HEALER_HINT || message == Msg.HEALER_HINT_BACK) return false;
        return message.name().startsWith("HEALER_") || message.name().startsWith("EDGARD_");
    }

    private static void assertPageFits(BitmapFont font, String text, Language language, Msg message) {
        float width = HealerDialogueView.LINE_W;
        GlyphLayout layout = new GlyphLayout(font, text, Color.WHITE, width, Align.left, true);
        assertTrue(layout.width <= width + 1f, () -> language + " " + message + " exceeds the column: " + layout.width + " > " + width);
        int lines = layout.runs.size == 0 ? 0 : 1;
        for (int i = 1; i < layout.runs.size; i++) if (layout.runs.get(i).y != layout.runs.get(i - 1).y) lines++;
        int count = lines;
        assertTrue(count <= HealerDialogueView.TEXT_LINES,
            () -> language + " " + message + " takes " + count + " lines; a page holds " + HealerDialogueView.TEXT_LINES + ": " + text);
    }

    private static final class MetricsTexture extends Texture {
        MetricsTexture() { super(); }
        @Override public int getWidth() { return 1024; }
        @Override public int getHeight() { return 1024; }
        @Override public int getDepth() { return 0; }
        @Override public boolean isManaged() { return false; }
        @Override protected void reload() {}
    }
}
