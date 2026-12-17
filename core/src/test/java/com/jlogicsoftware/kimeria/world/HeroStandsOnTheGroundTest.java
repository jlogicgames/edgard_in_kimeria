package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.GroundPicture;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * #1012: the hero lands and his feet are where the ground is drawn. He is let fall on each of the 24 steps of {@code forest-4} that lay 8 px under
 * their picture, and on flat floor ({@code forest-hush} 9307); the box's bottom edge is compared with the block's top and with the first drawn row.
 * That every other solid top of the game lies where it is drawn is {@code CollisionVisibilityTest}'s to check. World Y grows downward.
 */
class HeroStandsOnTheGroundTest {
    private static final float DROP = 40, FROM_EDGE = 16;
    private static final int FRAMES = 60;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void restoreGlobals() { harness.restoreGlobals(); }

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"forest-hush, 9307", "forest-hush, 9313", "forest-eaves, 9330", "forest-eaves, 9331", "forest-noose, 9350", "forest-noose, 9351",
        "forest-roots, 9389", "forest-roots, 9390", "forest-roots, 9391", "forest-roots, 9392", "forest-midges, 9433", "forest-midges, 9434",
        "forest-warren, 9453", "forest-warren, 9455", "forest-warren, 9456", "forest-pack, 9475", "forest-hook, 9516", "forest-combs, 9531",
        "forest-combs, 9534", "forest-scar, 9563", "forest-spines, 9579", "forest-spines, 9580", "forest-spines, 9582", "forest-spines, 9583", "forest-flight, 9656"})
    void hisFeetAreOnTheDrawnTop(String room, int id) {
        Level level = harness.room("forest-4", room);
        GroundPicture ground = new GroundPicture(LevelPlan.load(harness.assets(), "forest-4").rooms.stream().filter(r -> r.room.id().equals(room)).findFirst().orElseThrow());
        TiledObject block = ground.solids().stream().filter(o -> o.id == id).findFirst().orElseThrow();
        level.objects.clear(); // the traps and monsters round the step are not what he lands on
        Player hero = level.player;
        int x = (int) (block.x + FROM_EDGE);
        hero.position.set(x - HeroBody.CENTRE, block.y - DROP - HeroBody.FEET);
        hero.velocity.setZero();
        for (int i = 0; i < FRAMES; i++) level.update(HeadlessLevelHarness.STEP);
        float feet = hero.position.y + HeroBody.FEET;
        int drawn = (int) block.y + ground.off(x, (int) block.y);
        System.out.println("STANDS " + room + " " + id + ": feet " + feet + ", block top " + block.y + ", drawn from " + drawn);
        assertTrue(hero.position.x + HeroBody.CENTRE == x && hero.velocity.y >= 0, "he fell straight down and stands");
        assertEquals(block.y, feet, 0.01f, "the box stands on the block");
        assertEquals(drawn, feet, GroundPicture.GRASS, "the feet stand where the ground is drawn");
    }
}
