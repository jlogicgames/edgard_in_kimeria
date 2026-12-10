package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The Back action of a healer conversation (#797, D196): the previous line of the same conversation, whole and settled; ignored on
 * the first line, while the screen opens, across a choice and once the conversation is over; it never also advances, and it does not
 * replay the typing or the tying of the thread.
 */
class HealerBackTest {
    private static final Language EN = Language.ENGLISH;
    private Files previousFiles;

    @BeforeEach void catalogs() { previousFiles = Gdx.files; Gdx.files = new HeadlessFiles(); }
    @AfterEach void restoreFiles() { Gdx.files = previousFiles; }

    /** The farewell (four lines), opened and past its opening, with the first line typed out. */
    private static HealerDialogue farewell() {
        HealerDialogue dialogue = HealerDialogue.tutorialEnd(true);
        dialogue.update(HealerDialogue.OPEN_SECONDS);
        dialogue.update(30f);
        return dialogue;
    }

    /** A press once the line is typed out: goes to the next line. */
    private static void next(HealerDialogue dialogue) { dialogue.update(30f); dialogue.advance(EN); }

    @Test void backOnTheSecondLineShowsTheFirstWholeAtOnce() {
        HealerDialogue dialogue = farewell();
        dialogue.advance(EN);
        assertEquals(Msg.EDGARD_TALE_READY, dialogue.currentLine());
        assertTrue(dialogue.back(EN));
        assertEquals(Msg.HEALER_TALE_PRAISE, dialogue.currentLine());
        assertTrue(dialogue.fullyRevealed(EN), "no typing again");
        assertEquals(Msg.HEALER_TALE_PRAISE.t(EN), dialogue.text(EN));
        assertNull(dialogue.interact(EN, true, 0, false, -1), "the next press goes forward");
        assertEquals(Msg.EDGARD_TALE_READY, dialogue.currentLine());
        assertTrue(dialogue.fullyRevealed(EN), "a line already read is not typed again either");
        assertEquals(Msg.EDGARD_TALE_READY.t(EN), dialogue.text(EN));
    }

    @Test void backOnTheFirstLineDoesNothingAndIsSpent() {
        HealerDialogue dialogue = farewell();
        assertFalse(dialogue.canGoBack());
        assertFalse(dialogue.back(EN));
        assertNull(dialogue.interact(EN, true, 0, false, -1, true), "a Back press is not an advance");
        assertEquals(Msg.HEALER_TALE_PRAISE, dialogue.currentLine());
    }

    @Test void aBackPressNeverAlsoAdvances() {
        HealerDialogue dialogue = farewell();
        next(dialogue);
        next(dialogue);
        assertEquals(Msg.HEALER_TALE_HEROES, dialogue.currentLine());
        assertNull(dialogue.interact(EN, true, 0, false, -1, true));
        assertEquals(Msg.EDGARD_TALE_READY, dialogue.currentLine(), "one step back, not back and forward");
    }

    @Test void backWhileTheScreenOpensIsIgnored() {
        HealerDialogue dialogue = HealerDialogue.tutorialEnd(true);
        dialogue.setInstantText(true);
        dialogue.update(HealerDialogue.OPEN_SECONDS);
        dialogue.advance(EN);
        HealerDialogue opening = HealerDialogue.tutorialEnd(true);
        assertFalse(opening.canGoBack());
        assertNull(opening.interact(EN, false, 0, false, -1, true));
        assertEquals(Msg.HEALER_TALE_PRAISE, opening.currentLine());
        assertTrue(dialogue.canGoBack(), "past the opening it works");
    }

    @Test void backAcrossAChoiceAndAfterTheEndDoesNothing() {
        HealerDialogue meeting = new HealerDialogue(false, false, false, false, false, false, true);
        meeting.update(HealerDialogue.OPEN_SECONDS);
        meeting.setInstantText(true);
        for (int i = 0; i < 20 && !meeting.choosing(); i++) meeting.advance(EN);
        assertTrue(meeting.choosing());
        Msg last = meeting.currentLine();
        assertFalse(meeting.canGoBack());
        assertFalse(meeting.back(EN));
        assertNull(meeting.interact(EN, true, 0, false, -1, true), "Back at the choices does not choose");
        assertNull(meeting.interact(EN, true, 0, true, -1, true), "nor when the same press also confirms (the pad's B is an action button)");
        assertTrue(meeting.choosing());
        assertEquals(last, meeting.currentLine());

        HealerDialogue tale = farewell();
        tale.setInstantText(true);
        for (int i = 0; i < 3; i++) tale.advance(EN);
        assertEquals(HealerDialogue.Choice.CONTINUE, tale.advance(EN));
        assertFalse(tale.canGoBack());
        assertFalse(tale.back(EN), "a finished conversation is left alone");
        assertEquals(Msg.HEALER_TALE_BLESSING, tale.currentLine());
        assertNull(tale.advance(EN), "and it does not finish twice");
    }

    /** D217: a line of two pages is read, left and stepped back through page by page; a page already read shows whole. */
    @Test void theTwoPagesOfALineAreTurnedLikeLines() {
        HealerDialogue death = HealerDialogue.firstDeath();
        death.update(HealerDialogue.OPEN_SECONDS);
        String line = Msg.HEALER_FIRST_DEATH.t(EN);
        assertEquals(2, death.pageCount(EN));
        death.update(30f);
        assertEquals(line.substring(0, line.indexOf("\n\n")), death.text(EN));
        assertNull(death.advance(EN), "the second page, not the end");
        assertEquals("", death.text(EN), "typed like a new line");
        assertTrue(death.canGoBack(), "the first page is behind");
        assertTrue(death.back(EN));
        assertEquals(0, death.page());
        assertEquals(line.substring(0, line.indexOf("\n\n")), death.text(EN));
        assertNull(death.advance(EN));
        assertEquals(line.substring(line.indexOf("\n\n") + 2), death.text(EN), "a page already read is not typed again");
        assertEquals(HealerDialogue.Choice.CONTINUE, death.advance(EN));
    }

    @Test void theBossRetryOfferIsSteppedBackToo() {
        HealerDialogue offer = HealerDialogue.bossRetry(true);
        offer.update(HealerDialogue.OPEN_SECONDS);
        offer.update(30f);
        offer.advance(EN);
        assertEquals(Msg.HEALER_RETRY_GATHER, offer.currentLine());
        assertTrue(offer.back(EN));
        assertEquals(Msg.HEALER_RETRY_WEAK, offer.currentLine());
    }

    @Test void theThreadStaysTiedWhenSteppingBackAndTheTyingIsNotReplayed() {
        HealerDialogue meeting = new HealerDialogue(false, false, false, false, false, false, false); // ties the thread on its third line
        meeting.update(HealerDialogue.OPEN_SECONDS);
        meeting.update(30f);
        next(meeting);
        next(meeting);
        assertEquals(Msg.HEALER_TALE_THREAD_BOSS, meeting.currentLine());
        assertEquals(0f, meeting.threadTied(), "the tying line starts untied");
        meeting.update(HealerDialogue.THREAD_TIE_SECONDS);
        next(meeting);
        assertEquals(Msg.HEALER_TALE_THREAD_BOSS, meeting.currentLine(), "its second page");
        assertEquals(1, meeting.page());
        assertEquals(1f, meeting.threadTied(), "turning the page does not start the draw-in again");
        next(meeting);
        assertEquals(1f, meeting.threadTied());
        assertTrue(meeting.back(EN));
        assertEquals(Msg.HEALER_TALE_THREAD_BOSS, meeting.currentLine());
        assertEquals(1, meeting.page(), "back to the previous line's last page");
        assertEquals(1f, meeting.threadTied(), "the tying line is not drawn again");
        assertTrue(meeting.lineTime() >= HealerDialogue.THREAD_TIE_SECONDS, "and its draw-in has run: " + meeting.lineTime());
        assertTrue(meeting.back(EN));
        assertEquals(0, meeting.page());
        assertEquals(1f, meeting.threadTied());
        assertTrue(meeting.back(EN));
        assertEquals(Msg.EDGARD_REPLY, meeting.currentLine());
        assertEquals(1f, meeting.threadTied(), "before the tying line the thread is still there once it was tied");
        meeting.advance(EN);
        meeting.advance(EN);
        assertNotEquals(Msg.EDGARD_REPLY, meeting.currentLine());
        assertEquals(1f, meeting.threadTied(), "forward again does not tie it afresh");
        assertEquals(1f, meeting.threadTied());
    }

    @Test void aThreadNotYetTiedIsNotDrawnWhenSteppingBackToo() {
        HealerDialogue meeting = new HealerDialogue(false, false, false, false, false, false, false);
        meeting.update(HealerDialogue.OPEN_SECONDS);
        meeting.update(30f);
        meeting.advance(EN);
        assertEquals(0f, meeting.threadTied());
        assertTrue(meeting.back(EN));
        assertEquals(0f, meeting.threadTied(), "not reached yet: nothing to keep");
    }

    @Test void theTouchZoneIsTheLowerLeftOfTheScreen() {
        float low = HealerDialogueView.BACK_ZONE_TOP + 20f;
        assertTrue(HealerDialogueView.inBackZone(BookPage.LEFT + 5f, low));
        assertTrue(HealerDialogueView.inBackZone(HealerDialogueView.HINT_BACK_X, HealerDialogueView.HINT_Y + 2f), "the < Back hint itself");
        assertFalse(HealerDialogueView.inBackZone(HealerDialogueView.BACK_ZONE_W + 1f, low), "the rest of the screen advances");
        assertFalse(HealerDialogueView.inBackZone(HealerDialogueView.HINT_NEXT_RIGHT - 5f, HealerDialogueView.HINT_Y + 2f), "the Next > hint advances");
        assertFalse(HealerDialogueView.inBackZone(BookPage.LEFT + 5f, HealerDialogueView.BACK_ZONE_TOP - 5f), "above it a tap advances");
    }
}
