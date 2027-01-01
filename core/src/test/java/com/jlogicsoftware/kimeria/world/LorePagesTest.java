package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.PickupSparksFx;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.FixtureFiles;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The lore page (#777, D199) through the real Level: the pickup path of the ingredients (D26, D132), no ingredient and no coin.
 * Fixture {@code tiles/lore-pages-test.level}: page 3 in the first room, page 1 in the hall, then a boss room.
 */
class LorePagesTest {
    private final Files previousFiles = Gdx.files;

    @AfterEach void restoreFiles() { Gdx.files = previousFiles; }

    private static final String LEVEL = "lore-pages-test";
    private static final int PAGE_3 = 0b000100, PAGE_1 = 0b000001;

    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
    };
    private final AtomicInteger coins = new AtomicInteger();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private final List<String> sounds = new ArrayList<>();
    private final List<ItemType> flights = new ArrayList<>();
    private final GameContext game = (GameContext) Proxy.newProxyInstance(GameContext.class.getClassLoader(),
        new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> new TrapWarnings();
            case "coinsCollected" -> coins.get();
            case "artifacts" -> artifacts;
            case "addCoin" -> { coins.incrementAndGet(); yield null; }
            case "playSounds" -> true;
            case "playSound" -> { sounds.add((String) args[0]); yield null; }
            case "startPickupFlight" -> { flights.add((ItemType) args[0]); yield null; }
            default -> method.getReturnType() == boolean.class ? false : null;
        });

    private Player player() { return new Player(assets, game, 0, 0); }

    private Level level(String map) {
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        return new Level(assets, game, player(), map, Rectangle::new);
    }

    private Collectable page(Level level) {
        return level.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(item -> item.type() == ItemType.PAGE).findFirst().orElseThrow();
    }

    private boolean hasPageOnTheFloor(Level level) {
        return level.objects.stream().anyMatch(o -> o instanceof Collectable c && c.type() == ItemType.PAGE);
    }

    @Test void aPageIsAMapObjectNamedPageAndNoIngredientNoCoin() {
        assertEquals(ItemType.PAGE, ItemType.fromMapName("Page"));
        Level level = level(LEVEL);
        Collectable page = page(level);
        page.collideWithPlayer();
        page.collideWithPlayer();
        assertEquals(PAGE_3, artifacts.pagesMask(), "the property page = 3 is the page");
        assertTrue(artifacts.items().isEmpty(), "never an ingredient icon");
        assertFalse(artifacts.hasFullSet(LEVEL));
        assertEquals(0, coins.get(), "never a coin");
        assertEquals(0, level.forestCoinsSecured());
        assertEquals(1, level.forestCoinTotal(), "the level's one coin is the only coin; a page is not counted in the healer's total");
        assertThrows(IllegalArgumentException.class, () -> artifacts.requireForLevel(LEVEL, java.util.Set.of(ItemType.PAGE)), "a page is never a recipe ingredient");
    }

    @Test void thePickupHasTheSharedCueAndTheSoundAndNoFlightToTheHud() {
        Level level = level(LEVEL);
        page(level).collideWithPlayer();
        assertEquals(List.of(ItemType.PAGE.pickupSound()), sounds, "one pickup sound, the page's");
        assertEquals(List.of(), flights, "a page has no HUD slot, so no flight is asked for (D200)");
        assertEquals(PickupSparksFx.SPARKS, level.pickupSparks().sparks().count(), "the same burst as every pickup");
    }

    @Test void aPageWithoutItsPropertyFailsTheLoadLoudly() {
        assertThrows(IllegalArgumentException.class, () -> level("lore-pages-bad-test"));
    }

    @Test void deathBeforeACheckpointLosesThePageWithTheRoomAndTheRetryPutsItBack() {
        Level level = level(LEVEL);
        page(level).collideWithPlayer();
        assertEquals(PAGE_3, artifacts.pagesMask(), "provisional pages are held at once (the pause menu's mark shows them)");
        assertEquals(0, artifacts.securedPagesMask(), "but not secured");
        level.resetCurrentRoom(player());
        assertEquals(0, artifacts.pagesMask(), "D26: lost with the room");
        assertFalse(page(level).isCollected(), "and put back where it was");
    }

    @Test void aRoomExitSecuresThePageAndALaterDeathKeepsIt() {
        Level level = level(LEVEL);
        page(level).collideWithPlayer();
        level.enterNextRoom(player());
        assertEquals(PAGE_3, artifacts.securedPagesMask());
        page(level).collideWithPlayer(); // the hall's page 1, provisional
        assertEquals(PAGE_3 | PAGE_1, artifacts.pagesMask());
        level.resetCurrentRoom(player());
        assertEquals(PAGE_3, artifacts.pagesMask(), "only this attempt's page is lost");
        assertTrue(hasPageOnTheFloor(level), "the hall's page is back");
    }

    @Test void aSecuredPageIsNeverPutBackWhenTheRoomIsEnteredAgain() {
        Level level = level(LEVEL);
        page(level).collideWithPlayer();
        level.enterNextRoom(player());
        assertTrue(artifacts.contains(LEVEL, new com.jlogicsoftware.kimeria.RoomObject("bombs", 60)), "its identity is secured: no second copy to farm");
        level.enterNextRoom(player()); // the hall -> the boss room
        level.resetCurrentRoom(player());
        assertEquals(PAGE_3, artifacts.pagesMask());
    }

    @Test void restartLevelGivesBackThePagesOfTheLevelStart() {
        Level level = level(LEVEL);
        artifacts.collectPage("earlier-level", new com.jlogicsoftware.kimeria.RoomObject("den", 5), 6);
        artifacts.keepRoom();
        artifacts.beginLevel(); // the level starts holding page 6
        page(level).collideWithPlayer();
        level.enterNextRoom(player());
        assertEquals(PAGE_3 | 0b100000, artifacts.pagesMask());
        artifacts.restartLevel();
        assertEquals(0b100000, artifacts.pagesMask(), "Restart Level: the pages found in this level are gone, the earlier ones stay");
    }
}
