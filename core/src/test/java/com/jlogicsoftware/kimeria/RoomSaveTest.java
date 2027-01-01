package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The text of a room save (D226): read back whole, or not at all. */
class RoomSaveTest {
    private static RoomObject at(String room, int id) { return new RoomObject(room, id); }

    private static RoomSave full() {
        return new RoomSave("forest-2", "forest-gate", 1, 4, 3, 2, true, false, Set.of(at("forest-walls", 37), at("forest-walls", 39), at("forest-gate", 94)), Set.of(at("forest-entry", 41)), List.of(
            new ArtifactInventory.Pickup("forest-1", at("forest-1-tree", 7), ItemType.MUSHROOM),
            new ArtifactInventory.Pickup("forest-2", at("forest-gate", 94), ItemType.BAT),
            new ArtifactInventory.Pickup("forest-2", at("forest-gate", 1767), ItemType.PAGE, 4)));
    }

    @Test void everyFieldComesBack() {
        assertEquals(full(), RoomSave.decode(full().encode()));
        RoomSave start = RoomSave.levelStart("forest-1", 2, 1, List.of());
        assertEquals(start, RoomSave.decode(start.encode()));
    }

    @Test void whatRestartLevelKeepsIsToldFromWhatTheLevelGave() {
        assertEquals(List.of(7), full().earlierPickups().stream().map(ArtifactInventory.Pickup::at).map(RoomObject::id).toList());
        assertEquals(List.of(94, 1767), full().levelPickups().stream().map(ArtifactInventory.Pickup::at).map(RoomObject::id).toList());
    }

    @Test void anEarlierLevelsPageIsLeftToTheTaleMask() {
        RoomSave save = RoomSave.levelStart("forest-2", 0, 3, List.of(new ArtifactInventory.Pickup("forest-1", at("forest-1-deadfall", 1770), ItemType.PAGE, 1)));
        assertTrue(RoomSave.decode(save.encode()).pickups().isEmpty());
    }

    @Test void whatTheRunRemembersOfLevelsLeftBehindComesBackAndOldTextHasNone() {
        RoomSave save = new RoomSave("forest-4", "forest-gorge", 6, 6, 3, 3, true, false, Set.of(), Set.of(), List.of(),
            Set.of("forest-3:n", "forest-3:forest-copse-den/2137", "forest-3:forest-copse-den/2139", "forest-4:h6"));
        RoomSave back = RoomSave.decode(save.encode());
        assertEquals(save, back);
        assertTrue(back.recorded("forest-3"));
        assertFalse(back.recorded("forest-2"));
        assertEquals(Set.of(at("forest-copse-den", 2137), at("forest-copse-den", 2139)), back.coinsOf("forest-3"));
        assertEquals(6, back.healerPrice("forest-4"));
        assertEquals(0, back.healerPrice("forest-3"));
        assertEquals(Set.of(), RoomSave.decode(full().encode()).earlier(), "a save without the field has no memory, and never gains one from decoding");
        assertEquals(12, full().encode().split("\\|", -1).length, "no memory, no 13th field: the text is what it was");
        for (String bad : new String[]{full().encode() + "|", full().encode() + "|forest-3", full().encode() + "|forest-3:x", full().encode() + "|forest-3:7", full().encode() + "|forest-3:den/x", full().encode() + "|:5",
            full().encode() + "|forest-3:hx"})
            assertNull(RoomSave.decode(bad), bad);
    }

    @Test void anythingMalformedIsNoSave() {
        String good = full().encode();
        for (String bad : new String[]{null, "", "1", "|||||||||||", good + "|", "3" + good.substring(1), good.replace("|3|2|", "|3|4|"),
            good.replace("|1|4|", "|1|-4|"), good.replace("|1|4|", "|1|x|"), good.replace("|1|0|", "|yes|0|"), good.replace("BAT", "BOOT"),
            good.replace("BAT", "COIN"), good.replace("PAGE:4", "PAGE:11"), good.replace("PAGE:4", "PAGE:0"), good.replace("BAT:0", "BAT"),
            good.replace("walls/37,", "walls/37,,"), good.replace("walls/37,", "37,"), good.replace("walls/37,", "walls/,"), good.replace("forest-walls/37,", "/37,"), good.replace("forest-2|", "|")}) {
            assertNotEquals(good, bad);
            assertNull(RoomSave.decode(bad), bad);
        }
    }

    /** D304: the healer's fireballs bought, and the fourth fireball with them; the text of every save without them is what it was. */
    @Test void theHealersFireballsComeBackAndOlderTextHasNone() {
        RoomSave bought = new RoomSave("forest-4", "forest-boss", 0, 0, 3, 4, true, true, Set.of(), Set.of(), List.of(), Set.of(), true);
        RoomSave back = RoomSave.decode(bought.encode());
        assertEquals(bought, back);
        assertTrue(back.fireballs());
        assertEquals(4, back.ammo());
        RoomSave remembering = new RoomSave("forest-4", "forest-boss", 0, 0, 3, 2, true, false, Set.of(), Set.of(), List.of(), Set.of("forest-3:n"), true);
        assertEquals(remembering, RoomSave.decode(remembering.encode()), "with the run's memory beside them");
        assertFalse(RoomSave.decode(full().encode()).fireballs(), "a save written before them reads as no purchase");
        assertEquals(12, full().encode().split("\\|", -1).length, "no purchase, no extra field: the text is what it was");
        assertEquals(14, bought.encode().split("\\|", -1).length);
    }

    /** D304: a purchase made before the level began (the way back across levels) is its own value, and with it the level's entry stock may be four. */
    @Test void aPurchaseFromBeforeTheLevelKeepsTheEntryStockOfFour() {
        RoomSave start = RoomSave.levelStart("forest-4", 0, 4, List.of(), Set.of("forest-3:n"), true);
        assertTrue(start.fireballs() && start.levelFireballs());
        assertEquals(start, RoomSave.decode(start.encode()));
        assertTrue(start.encode().endsWith("|2"), start.encode());
        assertFalse(RoomSave.decode(RoomSave.levelStart("forest-4", 0, 3, List.of(), Set.of(), false).encode()).fireballs());
        RoomSave inLevel = new RoomSave("forest-4", "forest-boss", 0, 0, 3, 4, true, true, Set.of(), Set.of(), List.of(), Set.of(), true);
        assertFalse(RoomSave.decode(inLevel.encode()).levelFireballs(), "bought in this level: Restart Level undoes it");
        assertNull(RoomSave.decode(start.encode().replace("|2", "|1")), "an entry stock of four needs the purchase to have stood at the level's start");
    }

    /** D304: a stock of four with no purchase is no save, and neither is a purchase that is not written as one. */
    @Test void aFourthFireballWithoutThePurchaseIsNoSave() {
        RoomSave bought = new RoomSave("forest-4", "forest-boss", 0, 0, 3, 4, true, true, Set.of(), Set.of(), List.of(), Set.of(), true);
        String text = bought.encode();
        assertNull(RoomSave.decode(text.substring(0, text.lastIndexOf('|'))), "four fireballs, thirteen fields");
        assertNull(RoomSave.decode(text.substring(0, text.lastIndexOf('|')) + "|0"), "a purchase written as 0");
        assertNull(RoomSave.decode(text.substring(0, text.lastIndexOf('|')) + "|3"), "only 1 and 2 are purchases");
        assertNull(RoomSave.decode(full().encode().replace("|3|2|", "|3|5|")), "five is more than any stock");
        assertNull(RoomSave.decode(full().encode().replace("|3|2|", "|4|2|")), "the level began with four and no purchase");
        assertNull(RoomSave.decode(text + "|"), "a fifteenth field");
    }

    /** The form before D286 named a pickup by its id alone, once unique in a level: what it took is nowhere to be found again, so the text is no save. */
    @Test void theFormBeforeRoomsHadTheirOwnIdsIsNoSave() {
        assertNull(RoomSave.decode("1|forest-2|forest-gate|1|4|3|2|1|0|37,39,94|41|forest-1:7:MUSHROOM:0"));
        assertNull(RoomSave.decode("1|forest-2||0|0|3|3|0|0||||"));
    }

    /** One id in two rooms is two objects. */
    @Test void oneIdInTwoRoomsIsTwoPickups() {
        RoomSave save = new RoomSave("forest-2", "forest-gate", 0, 2, 3, 3, false, false, Set.of(at("a", 5), at("b", 5)), Set.of(), List.of(
            new ArtifactInventory.Pickup("forest-2", at("a", 6), ItemType.BAT), new ArtifactInventory.Pickup("forest-2", at("b", 6), ItemType.MUSHROOM)));
        RoomSave back = RoomSave.decode(save.encode());
        assertEquals(Set.of(at("a", 5), at("b", 5)), back.taken());
        assertEquals(2, back.pickups().size());
    }
}
