package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.jlogicsoftware.kimeria.Assets;

/**
 * The fifth death in a room, once per room (#904, D217, D276): the little reader will not have it. In place of the silver thread the book
 * lies over the death, open on the child's drawing of Edgard lying dead with the child's words beside it in red, and then the page
 * turns back. It has its own clock of real seconds from the killing blow and is gone before the hero takes input again. The
 * rollback is a usual death's (D81), which the game still runs underneath, held back by {@link #HOLD_SECONDS} so that the words
 * can be read: control comes that much later, this once. The player presses nothing.
 * <p>The clock is a plain model (a test drives it without a picture); {@link #load} gives it the pictures. A frame allocates
 * nothing.
 */
public final class FifthDeathPage {
    /** Which death of a run opens the book. */
    public static final int DEATH = 5;
    /** How much longer than a death by a blow this one takes: the words stand for 1.5 s (the author, 2026-12-10). */
    public static final float HOLD_SECONDS = .90f;
    /**
     * Real seconds from the killing blow: the book is there from {@code SHOW_AT}, the page turns back from {@code TURN_AT} over
     * {@code TURN_SECONDS}, and the book fades from {@code FADE_AT} until it is gone at {@code GONE_AT}. This death gives control
     * back after 113 frames at 60 Hz, later than that.
     */
    public static final float SHOW_AT = .10f, TURN_AT = .70f + HOLD_SECONDS, TURN_SECONDS = .20f, FADE_AT = .85f + HOLD_SECONDS,
        GONE_AT = .95f + HOLD_SECONDS;
    /** The child's words: the top of the capitals, in the column of the left leaf. */
    public static final float WORDS_TOP = 148f;
    private static final float OFF = -1f;

    private float time = OFF;
    private IntroBook book;
    private ChildMarks marks;

    public void load(Assets assets) {
        book = new IntroBook(assets);
        marks = new ChildMarks(assets);
    }

    /** The killing blow of the fifth death. */
    public void start() { time = 0f; }

    /** Ends it at once: the level is left, or another screen takes the death over. */
    public void cancel() { time = OFF; }

    /** Advances the clock by {@code dt} real seconds; true on the one frame the page starts to turn back (its rustle). */
    public boolean update(float dt) {
        if (time < 0f) return false;
        float before = time;
        time += Math.max(0f, dt);
        boolean turns = before < TURN_AT && time >= TURN_AT;
        if (time >= GONE_AT) time = OFF;
        return turns;
    }

    /** True from the killing blow until the book is gone. */
    public boolean active() { return time >= 0f; }

    /** True while the book is on the screen. */
    public boolean showing() { return time >= SHOW_AT; }

    /** True while the words stand on the left leaf: until the page starts to turn. */
    public boolean wordsShown() { return showing() && time < TURN_AT; }

    /** How far the page has turned back: 0 before it starts and after it has landed on the drawing, between them its flight. */
    public float flight() {
        if (time < TURN_AT || time >= TURN_AT + TURN_SECONDS) return 0f;
        return 1f - (time - TURN_AT) / TURN_SECONDS;
    }

    /** True until the turning page has landed on the drawing. */
    public boolean drawingShown() { return showing() && time < TURN_AT + TURN_SECONDS; }

    /** How opaque the book is. */
    public float alpha() {
        if (!showing()) return 0f;
        if (time <= FADE_AT) return 1f;
        return Math.max(0f, (GONE_AT - time) / (GONE_AT - FADE_AT));
    }

    /** Draws the book, the drawing and the turning leaf (Y-down screen projection); the words are queued by the game. */
    public void render(Batch batch) {
        if (!showing() || book == null) return;
        float alpha = alpha();
        batch.setColor(1f, 1f, 1f, alpha);
        book.draw(batch, 0f);
        if (drawingShown()) marks.draw(batch, ChildMarks.DEAD, alpha);
        book.drawLeafInFlight(batch, flight(), alpha);
        batch.setColor(Color.WHITE);
    }
}
