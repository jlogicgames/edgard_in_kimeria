package com.jlogicsoftware.kimeria;

import com.jlogicsoftware.kimeria.entity.items.ItemType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The run's artifacts. Pending pickups are visible, but only room exits secure them, and the room save (D226) keeps what is secured. Lore pages (#777, D199) live in the same
 * pending and kept sets, so they follow the same rules as the ingredients (lost with the room on a death before a checkpoint, kept
 * at a checkpoint or a level change, back to the level's start on Restart Level), but they are no ingredient: {@link #items()}
 * leaves them out and no recipe counts them. The page a pickup carries is its id, 1 to {@link ItemType#PAGE_COUNT}.
 */
public final class ArtifactInventory {
    /** The boss elixir's sword damage multiplier (#874: 5, so a full-energy boss of 12 takes three hits; it was 10). Fireballs ignore it. */
    public static final float BOSS_ELIXIR_MULTIPLIER = 5f;
    /** {@code page} is the lore page's id (1 to 6) for {@link ItemType#PAGE} and 0 for every other type. */
    public record Pickup(String level, int objectId, ItemType type, int page) {
        public Pickup(String level, int objectId, ItemType type) { this(level, objectId, type, 0); }
    }
    private record Id(String level, int objectId) { }

    private final Map<Id, Pickup> kept = new LinkedHashMap<>();
    private final Map<Id, Pickup> pending = new LinkedHashMap<>();
    /** The immutable list {@link #items()} returns, rebuilt only after a change: the HUD asks for it every frame. */
    private List<Pickup> itemsCache;
    /** {@link #pagesMask} and {@link #securedPagesMask}, cached like {@link #itemsCache}: the pause menu asks every frame (the unread mark) (-1 is not computed). */
    private int pagesCache = -1, securedCache = -1;
    private final Map<Id, Pickup> levelStart = new LinkedHashMap<>();
    private String elixirLevel;
    /** The pages a Continue brought back from the level save (bit {@code n - 1} is page {@code n}): secured, from levels already done. */
    private int restoredPages;
    private final Map<Id, Pickup> spent = new LinkedHashMap<>();

    private void invalidate() {
        itemsCache = null;
        pagesCache = securedCache = -1;
    }

    /** Level configuration (from the map), not run state; survives {@link #clear()}. */
    private final Map<String, Set<ItemType>> required = new LinkedHashMap<>();

    /** Declares the artifacts a level's healer recipe needs. An empty set means none. */
    public void requireForLevel(String level, Set<ItemType> types) {
        if (types.contains(ItemType.COIN)) throw new IllegalArgumentException("Coins are not artifacts");
        if (types.contains(ItemType.PAGE)) throw new IllegalArgumentException("Lore pages are not ingredients");
        required.put(level, Set.copyOf(types));
    }

    public Set<ItemType> requiredForLevel(String level) {
        return required.getOrDefault(level, Set.of());
    }

    public void beginLevel() {
        elixirLevel = null;
        invalidate();
        pending.clear();
        shelved.clear();
        levelStart.clear();
        levelStart.putAll(kept);
        spent.clear();
    }

    public void collect(String level, int objectId, ItemType type) {
        if (type == ItemType.COIN) throw new IllegalArgumentException("Coins are not artifacts");
        if (type == ItemType.PAGE) throw new IllegalArgumentException("A lore page is collected with collectPage");
        Id id = new Id(level, objectId);
        invalidate();
        if (!contains(level, objectId)) pending.putIfAbsent(id, new Pickup(level, objectId, type));
    }

    /** A lore page found at {@code objectId} of {@code level} (#777, D199): provisional until a room exit secures it, like {@link #collect}. */
    public void collectPage(String level, int objectId, int page) {
        if (page < 1 || page > ItemType.PAGE_COUNT) throw new IllegalArgumentException("Lore page ids are 1 to " + ItemType.PAGE_COUNT + ": " + page);
        Id id = new Id(level, objectId);
        invalidate();
        if (!contains(level, objectId)) pending.putIfAbsent(id, new Pickup(level, objectId, ItemType.PAGE, page));
    }

    /** The pages held now, secured or provisional (bit {@code n - 1} is page {@code n}): what the pause menu's tale shows. Allocation free. */
    public int pagesMask() {
        if (pagesCache < 0) pagesCache = restoredPages | pagesOf(kept) | pagesOf(pending);
        return pagesCache;
    }

    /**
     * The lore pages of {@code level} that are secured (found and kept past a room exit, a checkpoint or a level change), for the level-end count (D274).
     * Counted per level from the pickups (a Continue brings them back with the room save, D226), not from {@link #pagesMask}, which is global and
     * says only which of the six pages the run holds. Not per frame.
     */
    public int pagesSecured(String level, java.util.Set<Integer> mapPages) {
        int count = 0;
        for (Pickup pickup : kept.values())
            if (pickup.type() == ItemType.PAGE && pickup.level().equals(level) && mapPages.contains(pickup.objectId())) count++; // only pages the map still holds: a stale id in a save never makes found exceed total
        return count;
    }

    /** The pages that survive a death: what a level save writes. Allocation free. */
    public int securedPagesMask() {
        if (securedCache < 0) securedCache = restoredPages | pagesOf(kept);
        return securedCache;
    }

    /** Continue: the pages the saved run held, secured. Bits outside the six pages are dropped. Call after {@link #clear()}. */
    public void restorePages(int mask) {
        invalidate();
        restoredPages = mask & ((1 << ItemType.PAGE_COUNT) - 1);
    }

    /** The secured pickups, lore pages among them, then those paid to the healer of this level: what the room save writes (D226). Allocates. */
    public List<Pickup> secured() {
        List<Pickup> result = new ArrayList<>(kept.values());
        result.addAll(spent.values());
        return List.copyOf(result);
    }

    /** Continue (D226): pickups the save held, secured. Call before {@link #beginLevel} for those of earlier levels, after it for the level's own. */
    public void restoreSecured(List<Pickup> pickups) {
        invalidate();
        for (Pickup p : pickups) kept.put(new Id(p.level(), p.objectId()), p);
    }

    private static int pagesOf(Map<Id, Pickup> pickups) {
        int mask = 0;
        for (Pickup pickup : pickups.values()) if (pickup.type() == ItemType.PAGE) mask |= 1 << (pickup.page() - 1);
        return mask;
    }

    public boolean contains(String level, int objectId) {
        Id id = new Id(level, objectId);
        return kept.containsKey(id) || pending.containsKey(id) || spent.containsKey(id);
    }

    public void keepRoom() {
        invalidate();
        kept.putAll(pending);
        pending.clear();
    }

    public void resetRoom() { invalidate(); pending.clear(); }

    private final Map<Id, Pickup> shelved = new LinkedHashMap<>();

    /**
     * A side trip (D205): sets the provisional pickups aside so the side room starts with none of the long room's, and {@link #unshelve} brings them back, still
     * provisional, when the hero returns. Nothing is secured or lost by the trip itself.
     */
    public void shelve() {
        invalidate();
        shelved.clear();
        shelved.putAll(pending);
        pending.clear();
    }

    /** The long room's provisional pickups back, after the side room's own were secured (or rolled back by a death there). */
    public void unshelve() {
        invalidate();
        for (Map.Entry<Id, Pickup> e : shelved.entrySet()) if (!kept.containsKey(e.getKey())) pending.putIfAbsent(e.getKey(), e.getValue());
        shelved.clear();
    }

    public void restartLevel() {
        elixirLevel = null;
        invalidate();
        spent.clear();
        pending.clear();
        shelved.clear();
        kept.clear();
        kept.putAll(levelStart);
    }

    public void clear() {
        elixirLevel = null;
        invalidate();
        spent.clear();
        kept.clear();
        pending.clear();
        shelved.clear();
        levelStart.clear();
        restoredPages = 0;
        invalidate();
    }

    /** Collection order, including provisional items, ingredients only (never a lore page: {@link #pagesMask}); callers cannot mutate the inventory. */
    public List<Pickup> items() {
        if (itemsCache == null) {
            List<Pickup> result = new ArrayList<>();
            for (Pickup pickup : kept.values()) if (pickup.type() != ItemType.PAGE) result.add(pickup);
            for (Pickup pickup : pending.values()) if (pickup.type() != ItemType.PAGE) result.add(pickup);
            itemsCache = List.copyOf(result);
        }
        return itemsCache;
    }

    /** Whether {@code level}'s recipe was ever gathered, paid or not; an ingredient counts whichever level it was found in (D227). */
    public boolean hasFullSet(String level) {
        Set<ItemType> required = requiredForLevel(level);
        return !required.isEmpty() && required.stream().allMatch(type -> java.util.stream.Stream.concat(kept.values().stream(), spent.values().stream())
            .anyMatch(pickup -> pickup.type() == type));
    }

    /** Payment removes inventory icons but preserves the identities and collection result. */
    public boolean consumeIngredients(String level) {
        Set<ItemType> required = requiredForLevel(level);
        if (required.isEmpty() || !required.stream().allMatch(this::hasIngredient)) return false;
        List<Id> ids = new ArrayList<>();
        for (ItemType type : required) // one of each
            ids.add(kept.entrySet().stream().filter(e -> e.getValue().type() == type).findFirst().orElseThrow().getKey());
        invalidate();
        for (Id id : ids) spent.put(id, kept.remove(id));
        drinkBossElixir(level);
        return true;
    }

    /** An ingredient is secured, whichever level it was found in (D227). */
    public boolean hasIngredient(ItemType type) {
        return kept.values().stream().anyMatch(p -> p.type() == type);
    }

    public void endBossElixir(String level) {
        if (level.equals(elixirLevel)) elixirLevel = null;
    }

    /** Called by the healer bargain (#84) after payment and immediate consumption. Run-only. */
    public void drinkBossElixir(String level) { elixirLevel = level; }

    /** True while the elixir drunk for {@code level}'s boss is in effect (#763: deaths with it never count toward the healer's offer). */
    public boolean bossElixirActive(String level) { return level.equals(elixirLevel); }

    /** Artifacts alone never grant combat bonuses. Room retries leave consumption intact. */
    public float bossWeaponDamageMultiplier(String level) {
        return level.equals(elixirLevel) ? BOSS_ELIXIR_MULTIPLIER : 1f;
    }
}
