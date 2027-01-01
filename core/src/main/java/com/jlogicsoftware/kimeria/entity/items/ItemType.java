package com.jlogicsoftware.kimeria.entity.items;

import java.util.Locale;

/**
 * Collectables. Each is a two-frame 32x16 strip in images/objects: the coin, which carries the sun of
 * the Kimeria arms (#350), and the healer ingredients (Bat, Mushroom, #229), whose frames are also
 * redrawn at 128px in images/HUD as the inventory icons. The lore page (#777, D199) is a strip of the same size: it is no
 * ingredient and no coin, so it counts toward neither the healer's recipe nor the coin total; the pages a run holds are
 * {@code ArtifactInventory#pagesMask}.
 */
public enum ItemType {
    COIN("images/objects/coin.png", 0, 0), BAT("images/objects/bat.png", 0, 0), MUSHROOM("images/objects/mushroom.png", 0, 0),
    PAGE("images/objects/page.png", 0, 0);

    public final String sheet;
    public final int spriteX, spriteY;

    ItemType(String sheet, int spriteX, int spriteY) {
        this.sheet = sheet;
        this.spriteX = spriteX;
        this.spriteY = spriteY;
    }

    /** The pages of the tale a run can find, ids 1 to {@link #PAGE_COUNT} (the Tiled property {@code page}, D199). */
    public static final int PAGE_COUNT = 10;

    /** Name of the sound the pickup plays (a file in assets/audio, listed in {@code Assets.SOUND_EFFECTS}). */
    public String pickupSound() {
        return this == PAGE ? PAGE_SOUND : "collect";
    }

    /** The paper rustle of a lore page (#777, D199), preloaded in {@code Assets.SOUND_EFFECTS}. */
    private static final String PAGE_SOUND = "page";

    /** Base name of the HUD icon under images/HUD (ingredients only). */
    public String iconName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ItemType fromMapName(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "coin" -> COIN;
            case "bat" -> BAT;
            case "mushroom" -> MUSHROOM;
            case "page" -> PAGE;
            default -> throw new IllegalArgumentException("Unknown collectable: " + name);
        };
    }
}
