package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The text of a room save (D226): read back whole, or not at all. */
class RoomSaveTest {
    private static RoomSave full() {
        return new RoomSave("forest-2", "forest-gate", 1, 4, 3, 2, true, false, Set.of(37, 39, 94), Set.of(41), List.of(
            new ArtifactInventory.Pickup("forest-1", 7, ItemType.MUSHROOM),
            new ArtifactInventory.Pickup("forest-2", 94, ItemType.BAT),
            new ArtifactInventory.Pickup("forest-2", 1767, ItemType.PAGE, 4)));
    }

    @Test void everyFieldComesBack() {
        assertEquals(full(), RoomSave.decode(full().encode()));
        RoomSave start = RoomSave.levelStart("forest-1", 2, 1, List.of());
        assertEquals(start, RoomSave.decode(start.encode()));
    }

    @Test void whatRestartLevelKeepsIsToldFromWhatTheLevelGave() {
        assertEquals(List.of(7), full().earlierPickups().stream().map(ArtifactInventory.Pickup::objectId).toList());
        assertEquals(List.of(94, 1767), full().levelPickups().stream().map(ArtifactInventory.Pickup::objectId).toList());
    }

    @Test void anEarlierLevelsPageIsLeftToTheTaleMask() {
        RoomSave save = RoomSave.levelStart("forest-2", 0, 3, List.of(new ArtifactInventory.Pickup("forest-1", 1770, ItemType.PAGE, 1)));
        assertTrue(RoomSave.decode(save.encode()).pickups().isEmpty());
    }

    @Test void whatTheRunRemembersOfLevelsLeftBehindComesBackAndOldTextHasNone() {
        RoomSave save = new RoomSave("forest-4", "forest-gorge", 6, 6, 3, 3, true, false, Set.of(), Set.of(), List.of(),
            Set.of("forest-3:n", "forest-3:2137", "forest-3:2139", "forest-4:h6"));
        RoomSave back = RoomSave.decode(save.encode());
        assertEquals(save, back);
        assertTrue(back.recorded("forest-3"));
        assertFalse(back.recorded("forest-2"));
        assertEquals(Set.of(2137, 2139), back.coinsOf("forest-3"));
        assertEquals(6, back.healerPrice("forest-4"));
        assertEquals(0, back.healerPrice("forest-3"));
        assertEquals(Set.of(), RoomSave.decode(full().encode()).earlier(), "a save without the field has no memory, and never gains one from decoding");
        assertEquals(12, full().encode().split("\\|", -1).length, "no memory, no 13th field: the text is what it was");
        for (String bad : new String[]{full().encode() + "|", full().encode() + "|forest-3", full().encode() + "|forest-3:x", full().encode() + "|:5",
            full().encode() + "|forest-3:hx"})
            assertNull(RoomSave.decode(bad), bad);
    }

    @Test void anythingMalformedIsNoSave() {
        String good = full().encode();
        for (String bad : new String[]{null, "", "1", "|||||||||||", good + "|", "2" + good.substring(1), good.replace("|3|2|", "|3|4|"),
            good.replace("|1|4|", "|1|-4|"), good.replace("|1|4|", "|1|x|"), good.replace("|1|0|", "|yes|0|"), good.replace("BAT", "BOOT"),
            good.replace("BAT", "COIN"), good.replace("PAGE:4", "PAGE:7"), good.replace("PAGE:4", "PAGE:0"), good.replace("BAT:0", "BAT"),
            good.replace("37,", "37,,"), good.replace("forest-2|", "|")}) {
            assertNotEquals(good, bad);
            assertNull(RoomSave.decode(bad), bad);
        }
    }
}
