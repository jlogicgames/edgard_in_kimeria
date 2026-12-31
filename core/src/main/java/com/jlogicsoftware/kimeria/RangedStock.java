package com.jlogicsoftware.kimeria;

/**
 * The run's fireballs, shared by the Forest levels; the room save keeps them as they were on entering the room (D226). A new game starts
 * with {@link #START}, the healer's own gift (D339), and the refills on the road fill it up. Capacity is {@link #CAPACITY} in normal play.
 * The healer's fireballs (D304) lift it to {@link #BONUS_CAPACITY} from the purchase until the boss falls.
 */
public final class RangedStock {
    public static final int START = 1, CAPACITY = 3, BONUS_CAPACITY = 4;
    private int count = START, levelEntry = START;
    /** The healer's fireballs are bought and the boss is not yet defeated: the stock holds {@link #BONUS_CAPACITY}. */
    private boolean bonus;
    /** The purchase stood already when the level began (the hero bought it in a later level and went back across levels): Restart Level keeps it. */
    private boolean levelBonus;
    /** A stock filled to {@link #CAPACITY}: a level opened by itself, with no run behind it. */
    public static RangedStock full() { RangedStock stock = new RangedStock(); stock.count = stock.levelEntry = CAPACITY; return stock; }
    public int count() { return count; }
    /** The most the stock holds now: {@link #CAPACITY}, or {@link #BONUS_CAPACITY} while the healer's fireballs are bought and the boss stands. */
    public int capacity() { return bonus ? BONUS_CAPACITY : CAPACITY; }
    public boolean bonus() { return bonus; }
    public boolean isFull() { return count >= capacity(); }
    public boolean refill() { if (isFull()) return false; count++; return true; }
    public boolean spend() { if (count == 0) return false; count--; return true; }
    public void restore(int value) { count = Math.max(0, Math.min(capacity(), value)); }
    public void beginLevel() { levelEntry = count; levelBonus = bonus; }
    public int levelEntry() { return levelEntry; }
    /** The purchase stood when the level began. */
    public boolean levelBonus() { return levelBonus; }
    /**
     * Restart Level goes back to the level's start: a purchase made in this level is undone with the coins it cost, one that stood on entering it
     * (the healer's way back across levels, D304) stays with the coins held then.
     */
    public void restartLevel() { bonus = levelBonus; count = Math.min(levelEntry, capacity()); levelEntry = count; }
    /** A new game (D339). */
    public void reset() { bonus = levelBonus = false; count = levelEntry = START; }

    /** The healer's fireballs (D304): the capacity becomes four and the stock four, whatever it held. */
    public void buyBonus() { bonus = true; count = BONUS_CAPACITY; }

    /** A save or a retry puts the purchase back as it was: the capacity first, so that {@link #restore} may reach four. */
    public void restoreBonus(boolean bought) { bonus = bought; count = Math.min(count, capacity()); }

    /** The boss is defeated: the capacity is three again in every level after, and the stock is cut to it. */
    public void endBonus() {
        bonus = levelBonus = false;
        count = Math.min(count, CAPACITY);
        levelEntry = Math.min(levelEntry, CAPACITY);
    }
}
