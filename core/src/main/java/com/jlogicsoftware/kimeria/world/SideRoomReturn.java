package com.jlogicsoftware.kimeria.world;

/**
 * When a side room opens its way back (#872, D205): after {@value #DEATHS} deaths in a row in one stay a second, violet return portal grows at the left of
 * the room. Run state of one {@link Level}, never saved, like {@link BossRetryOffers}: it starts at 0 on entering a side room, and leaving by any portal, a new
 * visit, a Continue and Restart Level (a new {@code Level}) start it again. Once open it stays open until the hero leaves. Allocation free.
 */
public final class SideRoomReturn {
    /** Deaths in a row in one stay that open the way back. */
    public static final int DEATHS = 15;

    private int deaths, limit = DEATHS;
    private boolean due, open;

    /** Counts one death in the stay; true when this death brings the way back due (or it is already open). */
    public boolean recordDeath() {
        if (open || due) return true;
        deaths++;
        if (deaths >= limit) due = true;
        return due;
    }

    /** True from the death that made the way back due until {@link #takeDue}: the portal is to grow as the next try starts. */
    public boolean due() { return due; }

    /** True once, when the due portal begins to grow: from then on it is {@link #open}. */
    public boolean takeDue() {
        boolean was = due;
        if (was) { due = false; open = true; }
        return was;
    }

    /** True from the moment the portal began to grow until the hero leaves. */
    public boolean open() { return open; }

    /** The hero left (or a new visit or level begins): the count and the portal start again. */
    public void reset() { deaths = 0; due = open = false; }

    /** How many deaths in a row open this stay's way back: {@link #DEATHS}, or the {@code returnAfterDeaths} of a den (#995). Set as a stay begins, after {@link #reset}. */
    public void limit(int deaths) { limit = deaths; }

    public int deaths() { return deaths; }
}
