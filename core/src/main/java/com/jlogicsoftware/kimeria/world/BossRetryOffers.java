package com.jlogicsoftware.kimeria.world;

/**
 * When the healer offers to send Edgard back after deaths in the boss fight (#763, D183). Run state of one
 * {@link Level}, never saved: a new level, Restart Level, New Game and leaving the run all start a fresh one.
 *
 * <p>The count is of deaths in the committed fight without the elixir. The first offer is due after the
 * {@value #FIRST_OFFER_DEATHS}th; after a refusal the next is due after {@value #FIRST_REFUSAL_DEATHS} more deaths
 * counted from the refusal, then 20, 25 and so on ({@value #STEP_DEATHS} more each time), without end. Allocation free.
 */
public final class BossRetryOffers {
    /** Deaths before the first offer. */
    public static final int FIRST_OFFER_DEATHS = 10;
    /** Deaths, counted from the first refusal, before the second offer. */
    public static final int FIRST_REFUSAL_DEATHS = 15;
    /** What each further refusal adds to the wait. */
    public static final int STEP_DEATHS = 5;

    private int deaths, refusals;
    private boolean due;

    /** Counts one death in the fight without the elixir; true when it brings the offer due. */
    public boolean recordDeath() {
        deaths++;
        if (deaths >= deathsForNextOffer()) due = true;
        return due;
    }

    /** True once, from the death that made the offer due until the healer opens (or the offer is answered). */
    public boolean takeDue() {
        boolean was = due;
        due = false;
        return was;
    }

    /** "Fight on": the next offer is {@link #deathsForNextOffer()} deaths from now. */
    public void refuse() {
        refusals++;
        deaths = 0;
        due = false;
    }

    /** The fight is over, the hero went back to gather or the elixir was brewed: the count and the schedule start again. */
    public void reset() {
        deaths = refusals = 0;
        due = false;
    }

    /** How many deaths, counted from the last refusal (or from the start), bring the next offer. */
    public int deathsForNextOffer() {
        return refusals == 0 ? FIRST_OFFER_DEATHS : FIRST_REFUSAL_DEATHS + (refusals - 1) * STEP_DEATHS;
    }

    public int deaths() { return deaths; }
    public int refusals() { return refusals; }
}
