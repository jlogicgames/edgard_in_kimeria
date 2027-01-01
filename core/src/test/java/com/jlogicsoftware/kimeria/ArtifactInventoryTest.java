package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ArtifactInventoryTest {
    private static RoomObject at(int id) { return new RoomObject("den", id); }

    private static ArtifactInventory inventory() {
        ArtifactInventory inventory = new ArtifactInventory();
        inventory.requireForLevel("forest-2", java.util.Set.of(ItemType.BAT, ItemType.MUSHROOM));
        return inventory;
    }

    @Test void artifactsAloneNeverGrantCombatBonus() {
        ArtifactInventory inventory = inventory();
        inventory.beginLevel();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.collect("forest-2", at(94), ItemType.BAT);
        inventory.keepRoom();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.collect("forest-2", at(95), ItemType.MUSHROOM);
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.keepRoom();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.beginLevel();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"), "Artifacts alone still grant no damage bonus");
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-1"), "An empty set does not grant a reward");
    }

    @Test void aMushroomAloneAndArtifactsFromDifferentLevelsDoNotCompleteTheSet() {
        ArtifactInventory inventory = inventory();
        inventory.collect("forest-2", at(95), ItemType.MUSHROOM);
        inventory.keepRoom();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.collect("other", at(94), ItemType.BAT);
        inventory.keepRoom();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
    }

    @Test void consumedElixirSurvivesRoomRetryButNeverLeaksToAnotherLevelOrRun() {
        ArtifactInventory inventory = inventory();
        inventory.beginLevel();
        inventory.drinkBossElixir("forest-2");
        assertEquals(3f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.resetRoom();
        assertEquals(3f, inventory.bossWeaponDamageMultiplier("forest-2"));
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("other"));
        inventory.restartLevel();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.drinkBossElixir("forest-2"); inventory.beginLevel();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.drinkBossElixir("forest-2"); inventory.clear();
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
    }

    @Test void identityUsesBothLevelAndMapObjectIdAndReturnedItemsAreImmutable() {
        ArtifactInventory inventory = inventory();
        inventory.collect("forest-2", at(94), ItemType.BAT);
        inventory.collect("forest-2", at(94), ItemType.BAT);
        inventory.keepRoom();
        inventory.collect("forest-2", at(94), ItemType.BAT);
        inventory.collect("other", at(94), ItemType.BAT);
        assertEquals(2, inventory.items().size());
        assertThrows(UnsupportedOperationException.class, () -> inventory.items().clear());
        assertThrows(IllegalArgumentException.class, () -> inventory.collect("forest-2", at(37), ItemType.COIN));
    }

    @Test void restartLevelRestoresItsEntryStateAndNewRunClearsEverything() {
        ArtifactInventory inventory = inventory();
        inventory.collect("earlier", at(1), ItemType.MUSHROOM);
        inventory.keepRoom();
        inventory.beginLevel();
        inventory.collect("forest-2", at(94), ItemType.BAT);
        inventory.keepRoom();
        inventory.collect("forest-2", at(95), ItemType.MUSHROOM);
        inventory.restartLevel();
        assertEquals(1, inventory.items().size());
        assertEquals("earlier", inventory.items().get(0).level());
        assertFalse(inventory.contains("forest-2", at(94)));
        assertEquals(1f, inventory.bossWeaponDamageMultiplier("forest-2"));
        inventory.clear();
        inventory.restartLevel();
        assertTrue(inventory.items().isEmpty());
    }

    @Test void lorePagesFollowTheIngredientRulesButAreNoIngredient() {
        ArtifactInventory inventory = new ArtifactInventory();
        inventory.collectPage("forest-1", at(10), 4);
        inventory.collectPage("forest-1", at(10), 4); // the same object twice is one page
        assertEquals(0b1000, inventory.pagesMask(), "held at once");
        assertEquals(0, inventory.securedPagesMask(), "not secured until a room exit");
        assertTrue(inventory.items().isEmpty(), "never an ingredient icon");
        inventory.resetRoom();
        assertEquals(0, inventory.pagesMask(), "a death before a checkpoint loses it");
        inventory.collectPage("forest-1", at(10), 4);
        inventory.keepRoom();
        assertEquals(0b1000, inventory.securedPagesMask());
        inventory.collectPage("forest-1", at(11), 1);
        inventory.resetRoom();
        assertEquals(0b1000, inventory.pagesMask(), "a later death keeps the secured page");
        assertTrue(inventory.contains("forest-1", at(10)));
        assertFalse(inventory.hasFullSet("forest-1"));
        assertThrows(IllegalArgumentException.class, () -> inventory.collectPage("forest-1", at(12), 0));
        assertThrows(IllegalArgumentException.class, () -> inventory.collectPage("forest-1", at(12), 11));
        assertThrows(IllegalArgumentException.class, () -> inventory.collect("forest-1", at(12), ItemType.PAGE), "a page has its own call");
    }

    @Test void restoredPagesAreSecuredSurviveRestartLevelAndEndWithTheRun() {
        ArtifactInventory inventory = new ArtifactInventory();
        inventory.restorePages(0b101 | (1 << 10)); // bits that are no page are dropped
        assertEquals(0b101, inventory.pagesMask());
        assertEquals(0b101, inventory.securedPagesMask());
        inventory.beginLevel();
        inventory.collectPage("forest-2", at(3), 2);
        inventory.keepRoom();
        assertEquals(0b111, inventory.securedPagesMask());
        inventory.restartLevel();
        assertEquals(0b101, inventory.pagesMask(), "Restart Level keeps what the save brought and drops what this level found");
        inventory.clear();
        assertEquals(0, inventory.pagesMask(), "a New Game, an exit to the menu and the ending end it");
    }
}
