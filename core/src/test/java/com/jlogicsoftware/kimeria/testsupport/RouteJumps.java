package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;

/**
 * D271 (#971): counts the jumps a scripted mastered route makes and which of them the room asks for. A route test calls
 * {@link #observe} once per frame after {@code level.update}, then asserts {@link #required} and {@link #longestChain} against
 * the card's {@code Jumps} and {@code Jump chain}. World Y grows downward: a landing with a smaller Y is a landing higher up.
 *
 * <p>A jump is <b>required</b> when without it the hero could not be where he lands: he lands at least {@link #RISE_PX} higher
 * (a ledge or step; there is no step-up), a block stands on the floor under the arc and rises at least {@link #RISE_PX} (a log), a column under the
 * arc has no floor (a pit), or a floor trap stands under the arc.
 * A <b>chain</b> is required jumps in a row, each take-off within {@link #CHAIN_GAP_PX} of the last landing (no flat floor between
 * them), with a lethal object other than the one jumped within {@link #THREAT_PX} of the whole chain. The caller decides what counts as a
 * threat ({@link JumpRules}): in {@code forest-2} a thorn root does, the one jumped included (D310, #1004), so a jumped thorn root is its own threat there.
 */
public final class RouteJumps {
    /** A landing this much higher is a ledge the hero cannot walk up. */
    public static final float RISE_PX = 12f;
    /** Closer than this between a landing and the next take-off is no flat floor between two jumps. */
    public static final float CHAIN_GAP_PX = 32f;
    /** A threat within this horizontal distance of a chain stands beside it. */
    public static final float THREAT_PX = 96f;
    /** How far under the feet a column must have a floor to be no pit. */
    private static final float PIT_DEPTH_PX = 48f;

    /** One jump: the body's centre x and feet y at take-off and at landing. */
    public record Jump(float fromX, float fromY, float toX, float toY) {}

    private final List<Jump> jumps = new ArrayList<>();
    private boolean wasOnGround = true, airborne;
    private float lastY, fromX, fromY;

    /** Watch the hero for one frame; call after the level update. */
    public void observe(Player player) {
        Rectangle body = player.hitboxBounds();
        float feet = body.y + body.height, centre = body.x + body.width / 2f;
        boolean ground = player.isOnGround();
        if (wasOnGround && !ground && feet < lastY - 0.01f) { airborne = true; fromX = centre; fromY = lastY; }
        else if (airborne && ground) { jumps.add(new Jump(fromX, fromY, centre, feet)); airborne = false; }
        wasOnGround = ground;
        if (ground) lastY = feet;
    }

    public List<Jump> jumps() { return jumps; }

    /** The jumps a room asks for: the others are decoration. */
    public int required(List<Rectangle> solids, List<Rectangle> floorTraps) { return required(jumps, solids, floorTraps); }

    public int longestChain(List<Rectangle> solids, List<Rectangle> floorTraps, List<Rectangle> threats) {
        return longestChain(jumps, solids, floorTraps, threats);
    }

    public static int required(List<Jump> jumps, List<Rectangle> solids, List<Rectangle> floorTraps) {
        int n = 0;
        for (Jump j : jumps) if (isRequired(j, solids, floorTraps)) n++;
        return n;
    }

    public static boolean isRequired(Jump j, List<Rectangle> solids, List<Rectangle> floorTraps) {
        if (j.toY < j.fromY - RISE_PX) return true;
        float left = Math.min(j.fromX, j.toX), right = Math.max(j.fromX, j.toX);
        float top = Math.min(j.fromY, j.toY) - 16f, bottom = Math.max(j.fromY, j.toY) + PIT_DEPTH_PX;
        for (float x = left; x <= right; x += 8f) {
            boolean floor = false;
            for (Rectangle s : solids) if (x >= s.x && x <= s.x + s.width && s.y >= top && s.y <= bottom) { floor = true; break; }
            if (!floor) return true;
        }
        float feet = Math.min(j.fromY, j.toY);
        for (Rectangle s : solids) // a block on the floor: its foot is on the hero's floor and it rises over the step he can take
            if (s.x < right && s.x + s.width > left && s.y < feet - RISE_PX && s.y + s.height >= feet - 1f && s.y + s.height <= feet + 1f + RISE_PX) return true;
        for (Rectangle t : floorTraps)
            if (t.x < right && t.x + t.width > left && t.y + t.height >= Math.min(j.fromY, j.toY) - 8f && t.y <= Math.max(j.fromY, j.toY) + 8f) return true;
        return false;
    }

    /**
     * The longest run of required jumps in a row that has a lethal object beside it. The objects in {@code threats} are the caller's choice: floor
     * traps are not among them unless the level's {@link JumpRules} lists them, and in {@code forest-2} the thorn root is, the one the run jumps
     * included (D310, #1004).
     */
    public static int longestChain(List<Jump> jumps, List<Rectangle> solids, List<Rectangle> floorTraps, List<Rectangle> threats) {
        int best = 0, start = 0;
        for (int i = 0; i <= jumps.size(); i++) {
            boolean continues = i < jumps.size() && isRequired(jumps.get(i), solids, floorTraps)
                && (i == start || jumps.get(i).fromX - jumps.get(i - 1).toX <= CHAIN_GAP_PX && jumps.get(i).fromX - jumps.get(i - 1).toX >= -CHAIN_GAP_PX);
            if (continues) continue;
            // the run is start..i-1
            if (i > start && besideThreat(jumps.subList(start, i), threats)) best = Math.max(best, i - start);
            start = i < jumps.size() && isRequired(jumps.get(i), solids, floorTraps) ? i : i + 1;
        }
        return best;
    }

    private static boolean besideThreat(List<Jump> run, List<Rectangle> threats) {
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
        for (Jump j : run) { left = Math.min(left, Math.min(j.fromX, j.toX)); right = Math.max(right, Math.max(j.fromX, j.toX)); }
        for (Rectangle t : threats) if (t.x < right + THREAT_PX && t.x + t.width > left - THREAT_PX) return true;
        return false;
    }

    /** The boxes of the map's objects of the given group and types, for the lists above. */
    public static List<Rectangle> boxes(Iterable<TiledObject> objects, java.util.Set<String> types, float left, float right) {
        List<Rectangle> boxes = new ArrayList<>();
        for (TiledObject o : objects)
            if (types.contains(o.type) && o.x + o.width > left && o.x < right) boxes.add(new Rectangle(o.x, o.y, o.width, o.height));
        return boxes;
    }
}
