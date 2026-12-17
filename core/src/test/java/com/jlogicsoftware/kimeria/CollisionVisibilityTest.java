package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.testsupport.GroundPicture;
import com.jlogicsoftware.kimeria.world.LevelPlan;
import com.jlogicsoftware.kimeria.world.RoomMap;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A solid {@code Collisions} block has no render path of its own: what the player sees of it is the Background tile layer. So a block over
 * empty tiles is an invisible wall (the fallen log of #500 shipped that way once). Every solid block of every shipped level map must have a
 * non-empty Background tile under every cell it covers.
 *
 * <p>Excluded, each on its merits: {@code Platform} blocks (one-way: the branches and steps are drawn as sprites by their own classes,
 * {@code StaticPlatform}, and a floating step has no tile under it by design) and {@code QuickSand} (a liquid drawn by its own class, not by
 * tiles; forest-1 has none).
 */
class CollisionVisibilityTest {
    /**
     * A block that does not begin on a tile column is drawn wider than it is, so the edge tile of a step covers up to 15 px of the ground beside it.
     * From 16 px on, a whole tile, a hero stands in the wrong picture and not beside a step.
     */
    private static final int EDGE = 16;

    @Test void everySolidCollisionBlockOfEveryShippedMapHasABackgroundTileUnderEveryCell() {
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.badlogic.gdx.Files previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        try {
            List<String> invisible = new ArrayList<>();
            for (String level : KimeriaGame.levelNames()) {
            for (RoomMap room : LevelPlan.load(assets, level).rooms) for (TiledObject c : room.layer("Collisions")) {
                TiledMapData map = room.map;
                if ("Platform".equals(c.type) || "QuickSand".equals(c.type)) continue;
                for (int row = (int) (c.y / 16); row <= (int) ((c.y + c.height - 1) / 16); row++)
                    for (int col = (int) (c.x / 16); col <= (int) ((c.x + c.width - 1) / 16); col++)
                        if (row >= 0 && row < map.heightTiles && col >= 0 && col < map.widthTiles && map.backgroundGrid[row][col] == 0)
                            invisible.add(room.room.id() + " block " + c.id + " '" + c.name + "' at (" + (int) c.x + ", " + (int) c.y + "): no tile at col " + col + " row " + row);
            }
            }
            assertTrue(invisible.isEmpty(), "invisible solid blocks (paint the Background layer under them):\n  " + String.join("\n  ", invisible));
        } finally {
            Gdx.files = previous;
        }
    }

    /**
     * #1012: what a hero stands on is where the ground is drawn. A tile under every cell is not enough: 24 steps of forest-4 lay 8 px under the top of
     * their tiles and covered his feet, the hill of forest-logs-den was drawn up to 48 px over its solid top, and a step of forest-hollow was drawn as twigs.
     */
    @Test void everySolidTopOfEveryShippedMapLiesWhereTheGroundIsDrawn() {
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.badlogic.gdx.Files previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        try {
            List<String> sunk = new ArrayList<>();
            int tops = 0;
            for (String level : KimeriaGame.levelNames()) for (RoomMap room : LevelPlan.load(assets, level).rooms) {
                GroundPicture ground = new GroundPicture(room);
                for (TiledObject c : ground.solids()) {
                    if (c.y <= 0) continue; // a wall or ceiling from the room's top edge: nothing stands on it
                    tops++;
                    for (GroundPicture.Miss m : ground.misses(c, EDGE))
                        sunk.add(room.room.id() + " block " + c.id + ", top y " + (int) c.y + ": from x " + m.x() + ", " + m.width() + " px wide, the ground is drawn from y " + ((int) c.y + m.off()));
                }
            }
            assertTrue(tops > 300, "only " + tops + " tops were read");
            assertTrue(sunk.isEmpty(), "solid tops that are not where the ground is drawn (move the block or its tiles):\n  " + String.join("\n  ", sunk));
        } finally {
            Gdx.files = previous;
        }
    }

    /**
     * #1092, D295: grass lies on every top under the open sky, and a lip of bare stone on every top in a cave (D209, D296), so the lit edge always says
     * "stand here". Judged is every open solid top of every room; a stretch under {@link #EDGE} px passes, the foot of a step that is drawn wider than it is. There is no exception: no room has a solid top
     * of wood or rock. The first one needs its own list here, with the reason why a hero still sees that he can stand on it. Earth with no solid under it is
     * scenery and must not wear the grass (D112, {@code tools/parallax_game.py}).
     */
    @Test void everyOpenTopWearsTheGrassAndInACaveTheStoneLip() {
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.badlogic.gdx.Files previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        try {
            List<String> bare = new ArrayList<>();
            int tops = 0;
            for (String level : KimeriaGame.levelNames()) for (RoomMap room : LevelPlan.load(assets, level).rooms) {
                GroundPicture ground = new GroundPicture(room);
                for (TiledObject c : ground.solids()) {
                    if (c.y <= 0) continue; // a wall or ceiling from the room's top edge: nothing stands on it
                    tops++;
                    for (GroundPicture.Bare b : ground.bare(c, EDGE))
                        bare.add(room.room.id() + " block " + c.id + ", top y " + (int) c.y + ": from x " + b.x() + ", " + b.width() + " px wide, tile " + b.gid());
                }
            }
            assertTrue(tops > 300, "only " + tops + " tops were read");
            assertTrue(bare.isEmpty(), bare.size() + " solid tops without grass or, in a cave, without the stone lip (run python3 tools/parallax_game.py):\n  " + String.join("\n  ", bare));
        } finally {
            Gdx.files = previous;
        }
    }
}
