package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.PerchBough;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.GroundPicture;
import com.jlogicsoftware.kimeria.world.LevelPlan;
import com.jlogicsoftware.kimeria.world.RoomMap;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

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
    /** What grows from a side or hangs beside one; the branches, the boughs of the birds and the spider's walls and threads are read by their own lines. */
    private static final Set<String> FIXED = Set.of("Bramble", "HangingHive", "FallingBranch", "Ladder");
    /** How much of the open air beside a spider's wall is looked at: less than its body, enough to see a wall drawn too wide. */
    private static final int BESIDE = 8;

    @Test void everySolidCollisionBlockOfEveryShippedMapHasABackgroundTileUnderEveryCell() {
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.badlogic.gdx.Files previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        try {
            List<String> invisible = new ArrayList<>();
            for (String level : KimeriaGame.levelNames()) {
            for (RoomMap room : LevelPlan.load(assets, level).rooms) {
            GroundPicture ground = new GroundPicture(room);
            for (TiledObject c : ground.solids()) {
                TiledMapData map = room.map;
                for (int row = (int) (c.y / 16); row <= (int) ((c.y + c.height - 1) / 16); row++)
                    for (int col = (int) (c.x / 16); col <= (int) ((c.x + c.width - 1) / 16); col++)
                        if (row >= 0 && row < map.heightTiles && col >= 0 && col < map.widthTiles && (ground.gid(Math.max(col * 16, (int) c.x), row * 16) == 0
                            || ground.gid(Math.min(col * 16 + 16, (int) (c.x + c.width)) - 1, row * 16) == 0))
                            invisible.add(room.room.id() + " block " + c.id + " '" + c.name + "' at (" + (int) c.x + ", " + (int) c.y + "): no tile at col " + col + " row " + row);
            }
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

    /**
     * D297: the other way round, what looks like a place to stand carries a hero. The three pits of forest-roots-cave were painted as solid stone, so he fell
     * through drawn ground. In a cave every open top of drawn ground has a collision block in it; under the open sky every one that wears the grass or
     * touches a block at its side, where bare earth reads as the floor going on. Bare earth on its own is scenery there (D112: the hanging blocks of
     * forest-entry and forest-canopy). Under {@link #EDGE} px passes, as above.
     */
    @Test void noGroundIsDrawnWhereAHeroWouldFallThroughIt() {
        List<String> floating = new ArrayList<>();
        int[] caves = {0};
        everyRoom(room -> {
            if (room.room.cave()) caves[0]++;
            for (GroundPicture.Floating f : new GroundPicture(room).floating(EDGE))
                floating.add(room.room.id() + ": from x " + f.x() + ", " + f.width() + " px wide, top y " + f.y() + ", tile " + f.gid());
        });
        assertTrue(caves[0] > 10, "only " + caves[0] + " caves were read");
        assertTrue(floating.isEmpty(), "ground is drawn where nothing carries the hero (empty its Background cells):\n  " + String.join("\n  ", floating));
    }

    /**
     * D297: the hollow a hero hides in from a rolling trunk is 32 px wide, so the up to 15 px a side that pass elsewhere would draw half of it shut, as in
     * forest-logs-den. From the floor line down to the hollow's own floor nothing is drawn in it, and the ground begins right beside it.
     */
    @Test void everyHollowOfARollingTrunkIsDrawnAsWideAsItIs() {
        List<String> wrong = new ArrayList<>();
        int[] hollows = {0};
        everyRoom(room -> {
            GroundPicture ground = new GroundPicture(room);
            Rectangle bounds = room.room.bounds();
            for (TiledObject o : room.layer(RoomMap.SPAWN_POINTS)) {
                if (!"RollingTrunk".equals(o.type)) continue;
                float centre = o.x + o.width / 2;
                int dir = o.propFloat("trigger", Float.NaN) < centre ? -1 : 1;
                RollingTrunk.Course course = RollingTrunk.course(centre, o.y + o.height, dir, RollingTrunk.solidsOf(room.layer(RoomMap.COLLISIONS)),
                    dir > 0 ? bounds.x + bounds.width : bounds.x);
                for (float[] h : course.hollows) {
                    hollows[0]++;
                    int from = (int) h[0], to = (int) h[1], line = (int) course.level[(int) Math.abs(centre - (h[0] + h[1]) / 2)];
                    for (int y = line; y < line + (int) h[2]; y++) {
                        int shut = 0;
                        for (int x = from; x < to; x++) if (ground.drawn(x, y)) shut++;
                        boolean sides = y < line + GroundPicture.GRASS || ground.drawn(from - 1 - GroundPicture.GRASS, y) && ground.drawn(to + GroundPicture.GRASS, y);
                        if (shut == 0 && sides) continue;
                        wrong.add(room.room.id() + " hollow x " + from + " to " + to + " at y " + y + ": " + shut + " of its " + (to - from) + " px are drawn as ground"
                            + (sides ? "" : ", and none right beside it"));
                        break;
                    }
                }
            }
        });
        assertTrue(hollows[0] > 10, "only " + hollows[0] + " hollows were read");
        assertTrue(wrong.isEmpty(), "hollows not drawn where they are:\n  " + String.join("\n  ", wrong));
    }

    /**
     * #1100, D299: a thing fixed to the side of a block (a bramble, a branch, a bough, a hive, a ladder, the wall and the thread of a spider) grows from the
     * side that is drawn. A block off the tile columns is drawn up to 15 px wider than it is, and what is fixed to its true side then stands in its picture:
     * the brambles of forest-scar-den grew inside the stone, and the silk of forest-combs-cave hung in front of it. Such a block is drawn by a layer of play
     * tiles beside the columns ({@code play-aside-N}). Not one pixel of ground may be drawn behind the thing where no solid is.
     */
    @Test void nothingFixedToASideStandsInTheDrawnGround() {
        List<String> inside = new ArrayList<>();
        int[] read = {0};
        everyRoom(room -> {
            GroundPicture ground = new GroundPicture(room);
            List<Rectangle> solids = new ArrayList<>();
            for (TiledObject c : ground.solids()) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
            for (TiledObject o : room.layer(RoomMap.COLLISIONS))
                if ("Platform".equals(o.type) && "branch".equals(o.prop("skin", ""))) fixed(room, ground, o, new Rectangle(o.x, o.y, o.width, o.height), "", read, inside);
            for (TiledObject o : room.layer(RoomMap.SPAWN_POINTS)) {
                if (FIXED.contains(o.type)) fixed(room, ground, o, new Rectangle(o.x, o.y, o.width, o.height), "", read, inside);
                if ("FallingPlatform".equals(o.type) && "branch".equals(o.prop("skin", ""))) fixed(room, ground, o, new Rectangle(o.x, o.y, o.width, o.height), "", read, inside);
                if ("Magpie".equals(o.type)) bough(room, ground, o, Magpie.FRAME_WIDTH, Magpie.FRAME_HEIGHT, read, inside);
                if ("Owl".equals(o.type) && !Owl.PERCH_ROCK.equals(o.prop("perch", ""))) bough(room, ground, o, Owl.FRAME_WIDTH, Owl.FRAME_HEIGHT, read, inside);
                if (!"Spider".equals(o.type) || o.polyline == null) continue;
                Spider.Route route = Spider.Route.trace(o.polyline, solids);
                for (int side = 0; side < 2; side++) if (route.hasThread(side))
                    fixed(room, ground, o, new Rectangle(route.threadX(side), route.anchorY(side), 1, route.endY(side) - route.anchorY(side)), " thread", read, inside);
                for (int leg = 0; leg < route.legs(); leg++) if (route.isWall(leg))
                    fixed(room, ground, o, new Rectangle(route.line(leg) - (route.solidRight(leg) ? BESIDE : 0), route.lo(leg), BESIDE, route.hi(leg) - route.lo(leg)), " wall", read, inside);
            }
        });
        assertTrue(read[0] > 60, "only " + read[0] + " things were read");
        assertTrue(inside.isEmpty(), "fixed to a side, and drawn inside the ground (draw the block where it is, play-aside-N):\n  " + String.join("\n  ", inside));
    }

    /** The bough a bird sits on, which reaches past the bird to its trunk. */
    private static void bough(RoomMap room, GroundPicture ground, TiledObject bird, float width, float height, int[] read, List<String> inside) {
        float x = "left".equals(bird.prop("trunk", "")) ? bird.x - PerchBough.ROOT_TO_BIRD : bird.x + width + PerchBough.ROOT_TO_BIRD - PerchBough.WIDTH;
        fixed(room, ground, bird, new Rectangle(x, bird.y + height - PerchBough.RISE, PerchBough.WIDTH, PerchBough.HEIGHT), " bough", read, inside);
    }

    private static void fixed(RoomMap room, GroundPicture ground, TiledObject o, Rectangle box, String part, int[] read, List<String> inside) {
        read[0]++;
        int wide = ground.buried(box);
        if (wide > 0) inside.add(room.room.id() + " " + o.type + " " + o.id + part + " at (" + (int) box.x + ", " + (int) box.y + "): " + wide + " px of its width");
    }

    /** Hands every room of every shipped level to {@code judge}. */
    private static void everyRoom(Consumer<RoomMap> judge) {
        Assets assets = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) { return new TextureRegion(); }
        };
        com.badlogic.gdx.Files previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        try {
            for (String level : KimeriaGame.levelNames()) for (RoomMap room : LevelPlan.load(assets, level).rooms) judge.accept(room);
        } finally {
            Gdx.files = previous;
        }
    }
}
