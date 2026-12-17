package com.jlogicsoftware.kimeria.testsupport;

import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.world.RoomMap;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.IntPredicate;

/**
 * The ground of a room as it is drawn: the opaque pixels of its Background tiles, read from the shipped sheet (#1012). World Y grows downward.
 *
 * <p>The sheet also holds scenery that stands behind the hero on the same layer: boulders, dead trees, bushes, grass, the honey fungus. It is no
 * ground, in no room solid, so here it is as good as empty: a hero in front of a boulder has not sunk into it, and a twig is no floor.
 */
public final class GroundPicture {
    /** From and to (both in it) of the scenery's tiles in {@code ForestTerrain.tsx}, as gids. */
    private static final int[][] SCENERY = {{1, 1}, {20, 21}, {40, 41}, {60, 61}, {80, 81}, {100, 101}, {120, 120}, // leaves of a bush
        {45, 51}, {67, 67}, {74, 78}, {82, 87},                                                                    // boulders
        {91, 97}, {110, 117}, {130, 137}, {138, 138},                                                              // dead trees, grass
        {30, 32}, {104, 104}, {106, 108}, {121, 123}, {126, 128}};                                                 // twigs, trunks, the honey fungus
    /** From and to (both in it) of the tiles with the grass cap, as gids: left edge, middle, right edge and the pillar; the floating slab's three. */
    private static final int[][] CAPS = {{22, 25}, {26, 28}};
    /** From and to (both in it) of a cave's lip of bare stone, as gids. */
    private static final int[][] LIPS = {{39, 39}, {52, 52}};
    private static final int TILE = 16, OPAQUE = 128;
    /** The grass and the worn corner of a ledge begin up to 2 px under the top of their tile. */
    public static final int GRASS = 2;
    private static final Map<String, BufferedImage> SHEETS = new HashMap<>();

    /** A stretch of a solid top that does not lie where the ground is drawn; {@code off} is of its middle column: less than 0, the picture begins that much higher. */
    public record Miss(int x, int width, int off) { }

    /** A stretch of an open solid top whose tiles do not carry the cap of its place; {@code gid} is the tile in its middle. */
    public record Bare(int x, int width, int gid) { }

    private final TiledMapData map;
    private final int[][] caps;
    private final List<TiledObject> solids = new ArrayList<>();

    public GroundPicture(RoomMap room) {
        map = room.map;
        caps = room.room.cave() ? LIPS : CAPS;
        for (TiledObject o : room.layer("Collisions")) if (solid(o)) solids.add(o);
    }

    /** A block the tiles draw; a {@code Platform} and the {@code QuickSand} are drawn by their own classes, at their own y. */
    public static boolean solid(TiledObject o) { return !"Platform".equals(o.type) && !"QuickSand".equals(o.type); }

    public List<TiledObject> solids() { return solids; }

    private static boolean in(int[][] spans, int gid) {
        for (int[] span : spans) if (gid >= span[0] && gid <= span[1]) return true;
        return false;
    }

    /** Is the ground drawn in the world pixel (x, y)? */
    public boolean drawn(int x, int y) {
        int col = Math.floorDiv(x, TILE), row = Math.floorDiv(y, TILE);
        if (row < 0 || col < 0 || row >= map.heightTiles || col >= map.widthTiles) return false;
        int gid = map.backgroundGrid[row][col];
        if (gid == 0 || in(SCENERY, gid)) return false;
        TiledMapData.TileSource source = map.tileSource(gid);
        return sheet(source.image()).getRGB(source.x() + x - col * TILE, source.y() + y - row * TILE) >>> 24 >= OPAQUE;
    }

    /** How far under {@code y} the ground's picture begins in column {@code x}: 0 when it begins there, less than 0 when it reaches higher and covers feet that stand at y. */
    public int off(int x, int y) {
        int at = y;
        if (drawn(x, y - 1)) while (drawn(x, at - 1)) at--;
        else while (at < map.heightPx() && !drawn(x, at)) at++;
        return at - y;
    }

    /** May a hero stand on the block in this column: no other solid lies on it there. */
    private boolean open(TiledObject block, int x) {
        for (TiledObject o : solids) if (o != block && o.x <= x && x < o.x + o.width && o.y < block.y && block.y <= o.y + o.height) return false;
        return true;
    }

    /** The stretches of a block's open top, {@code least} px wide or more, where the picture does not begin within {@link #GRASS} px under it. */
    public List<Miss> misses(TiledObject block, int least) {
        List<Miss> found = new ArrayList<>();
        int top = (int) block.y;
        stretches(block, least, x -> off(x, top) < 0 || off(x, top) > GRASS, (x, width) -> found.add(new Miss(x, width, off(x + width / 2, top))));
        return found;
    }

    /** The stretches of a block's open top, {@code least} px wide or more, drawn without the grass cap (#1092), in a cave without the lip of bare stone. */
    public List<Bare> bare(TiledObject block, int least) {
        List<Bare> found = new ArrayList<>();
        int[] row = map.backgroundGrid[(int) block.y / TILE];
        stretches(block, least, x -> !in(caps, row[x / TILE]), (x, width) -> found.add(new Bare(x, width, row[(x + width / 2) / TILE])));
        return found;
    }

    /** Hands every unbroken stretch of the block's open top that is {@code wrong} and {@code least} px wide or more to {@code found}: its x and its width. */
    private void stretches(TiledObject block, int least, IntPredicate wrong, BiConsumer<Integer, Integer> found) {
        int wide = 0, end = (int) (block.x + block.width);
        for (int x = (int) block.x; x <= end; x++) {
            if (x < end && open(block, x) && wrong.test(x)) { wide++; continue; }
            if (wide >= least) found.accept(x - wide, wide);
            wide = 0;
        }
    }

    private static BufferedImage sheet(String path) {
        return SHEETS.computeIfAbsent(path, p -> {
            try (var in = GroundPicture.class.getClassLoader().getResourceAsStream(p)) { return ImageIO.read(in); }
            catch (IOException e) { throw new UncheckedIOException(e); }
        });
    }
}
