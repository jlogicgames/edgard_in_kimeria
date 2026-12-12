package com.jlogicsoftware.kimeria.world;

/**
 * What a level held of the two finds the level-end count shows (D274, #980) and how many of them the run has secured: the lore pages and the
 * coins of the whole map, its cave side rooms included (they are rooms of the same map). A kind the level does not hold has total 0 and is not
 * shown. Coins spent at the healer still count as found: {@code coinsFound} is read from the pickups, not from the purse.
 */
public record LevelFinds(int pagesFound, int pagesTotal, int coinsFound, int coinsTotal) {
    public boolean showsPages() { return pagesTotal > 0; }
    public boolean showsCoins() { return coinsTotal > 0; }
    /** At least one kind to show: the tutorial and the boss's level hold nothing here and draw no count. */
    public boolean any() { return pagesTotal > 0 || coinsTotal > 0; }
}
