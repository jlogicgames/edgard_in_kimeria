package com.jlogicsoftware.kimeria;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The fireball stock (D27), the one fireball a new game starts with (D339) and the fourth fireball the healer sells for the boss fight (D304). */
class RangedStockTest {
    @Test void aNewGameStartsWithOneOfThreeAndTheRefillsFillItUp() {
        RangedStock stock = new RangedStock();
        assertEquals(1, stock.count(), "the healer's own gift (D339)");
        assertEquals(1, stock.levelEntry());
        assertEquals(3, stock.capacity());
        assertTrue(stock.refill());
        assertEquals(2, stock.count());
        assertTrue(stock.refill());
        assertEquals(3, stock.count());
        assertFalse(stock.refill());
    }

    @Test void aFullStockHoldsThreeAtMostAndRefillsOneAtATimeToThat() {
        RangedStock stock = RangedStock.full();
        assertEquals(3, stock.capacity());
        assertEquals(3, stock.count());
        assertEquals(3, stock.levelEntry());
        assertTrue(stock.isFull());
        assertFalse(stock.refill(), "a full stock takes no refill");
        stock.spend();
        stock.spend();
        assertTrue(stock.refill());
        assertEquals(2, stock.count());
        stock.restore(9);
        assertEquals(3, stock.count(), "a restored stock never passes the capacity");
    }

    @Test void thePurchaseFillsTheStockToFourWhateverItHeld() {
        for (int held = 0; held <= RangedStock.CAPACITY; held++) {
            RangedStock stock = new RangedStock();
            stock.restore(held);
            stock.buyBonus();
            assertEquals(4, stock.capacity(), "held " + held);
            assertEquals(4, stock.count(), "held " + held + ": a full refill and one more");
            assertTrue(stock.isFull());
            assertFalse(stock.refill(), "the refill pickups respect the capacity of four");
        }
    }

    @Test void withFourAMissingChargeIsRefilledUpToFourAndNoFurther() {
        RangedStock stock = new RangedStock();
        stock.buyBonus();
        stock.spend();
        assertFalse(stock.isFull());
        assertTrue(stock.refill());
        assertEquals(4, stock.count());
        assertFalse(stock.refill());
        stock.restore(9);
        assertEquals(4, stock.count(), "a stock of four is restored to four");
    }

    @Test void whenTheBossFallsTheCapacityIsThreeAgainAndTheStockIsCut() {
        RangedStock stock = new RangedStock();
        stock.buyBonus();
        stock.endBonus();
        assertFalse(stock.bonus());
        assertEquals(3, stock.capacity());
        assertEquals(3, stock.count(), "four is cut to three");
        stock.buyBonus();
        stock.spend();
        stock.spend();
        stock.endBonus();
        assertEquals(2, stock.count(), "a stock of two keeps its two");
        stock.refill();
        assertFalse(stock.refill(), "and fills to three in every level after");
    }

    @Test void restartLevelAndANewRunUndoThePurchase() {
        RangedStock stock = new RangedStock();
        stock.restore(1);
        stock.beginLevel();
        stock.buyBonus();
        stock.restartLevel();
        assertFalse(stock.bonus());
        assertEquals(1, stock.count(), "the stock the level began with");
        stock.buyBonus();
        stock.reset();
        assertFalse(stock.bonus());
        assertEquals(3, stock.capacity());
        assertEquals(1, stock.count(), "a new game, whatever the last one held (D339)");
        assertEquals(1, stock.levelEntry());
    }

    /** D304: a purchase that stood when the level began (the way back across levels) is kept by Restart Level, as the coins held then are. */
    @Test void aLevelThatBeganWithThePurchaseKeepsItAtRestartLevel() {
        RangedStock stock = new RangedStock();
        stock.buyBonus();
        stock.beginLevel(); // the healer's way back led into an earlier level with the fourth fireball held
        assertTrue(stock.levelBonus());
        stock.spend();
        stock.spend();
        stock.restartLevel();
        assertTrue(stock.bonus());
        assertEquals(4, stock.capacity());
        assertEquals(4, stock.count());
        assertEquals(4, stock.levelEntry());
    }

    /** D304: only the purchase made in the level is undone. */
    @Test void aPurchaseMadeInTheLevelIsUndoneButOneBeforeItIsNot() {
        RangedStock stock = new RangedStock();
        stock.restore(2);
        stock.beginLevel();
        stock.buyBonus();
        assertFalse(stock.levelBonus());
        stock.restartLevel();
        assertFalse(stock.bonus());
        assertEquals(2, stock.count());
        stock.buyBonus();
        stock.beginLevel(); // the next level begins with it
        stock.endBonus(); // the boss falls
        assertFalse(stock.levelBonus());
        stock.restartLevel();
        assertEquals(3, stock.capacity());
        assertEquals(3, stock.count());
    }

    @Test void aSavedPurchaseIsPutBackBeforeItsStock() {
        RangedStock stock = new RangedStock();
        stock.restoreBonus(true);
        stock.restore(4);
        assertEquals(4, stock.count());
        stock.restoreBonus(false);
        assertEquals(3, stock.count(), "no purchase, no fourth fireball");
        assertEquals(3, stock.capacity());
    }
}
