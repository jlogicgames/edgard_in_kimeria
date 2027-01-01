package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A {@link RisingWater} as its map lays it: the object's box is the water at the start. Properties: {@code marks}, the y of each stop from the lowest up, as
 * {@code "256,192,128"}; {@code bankEnd}, the x where the first bank ends; {@code plugX} and {@code plugY}, the middle of the plug. Load only: it allocates.
 * World Y grows downward: a higher mark has a smaller y.
 */
public record RisingWaterLayout(Rectangle box, float[] marks, float bankEnd, float plugX, float plugY, float roof, float[][] wall) {
    /** A stretch of open wall is two numbers: where it begins and where it ends. */
    static final int ENDS = 2;
    private static final int TILE = 16;
    private static final String MARKS = "marks";

    /** Reads {@code o} in the room {@code bounds} among its {@code solids}; an {@link IllegalArgumentException} says what is wrong. */
    public static RisingWaterLayout of(TiledObject o, Rectangle bounds, List<Rectangle> solids) {
        Rectangle box = new Rectangle(o.x, o.y, o.width, o.height);
        if (box.y + box.height != bounds.y + bounds.height) throw new IllegalArgumentException("reaches down to the room's lower edge");
        String[] parts = o.prop(MARKS, "").split(",");
        float[] marks = new float[parts.length];
        float below = box.y;
        for (int i = 0; i < parts.length; i++) {
            try {
                marks[i] = Float.parseFloat(parts[i].trim());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("needs marks, the y of each stop: '" + o.prop(MARKS, "") + "'", e);
            }
            if (!(marks[i] < below) || marks[i] % TILE != 0 || marks[i] <= bounds.y) throw new IllegalArgumentException("its marks rise one over the other, in the room and on the 16 px grid");
            below = marks[i];
        }
        float roof = bounds.y, middle = box.x + box.width / 2;
        for (Rectangle s : solids) if (s.y <= bounds.y && s.x <= middle && s.x + s.width >= middle) roof = Math.max(roof, s.y + s.height);
        float[][] wall = new float[marks.length][];
        for (int i = 0; i < marks.length; i++) wall[i] = open(box, marks[i], solids);
        return new RisingWaterLayout(box, marks, o.propFloat("bankEnd", Float.NaN), o.propFloat("plugX", Float.NaN), o.propFloat("plugY", Float.NaN), roof, wall);
    }

    /** The stretches of the line {@code y} that no solid covers. */
    private static float[] open(Rectangle box, float y, List<Rectangle> solids) {
        List<Float> ends = new ArrayList<>();
        float from = Float.NaN;
        for (float x = box.x; x <= box.x + box.width; x += TILE) {
            boolean free = x < box.x + box.width;
            for (Rectangle s : solids) if (x + 1 > s.x && x + 1 < s.x + s.width && y > s.y && y <= s.y + s.height) free = false;
            if (free && Float.isNaN(from)) from = x;
            if (!free && !Float.isNaN(from)) { ends.add(from); ends.add(x); from = Float.NaN; }
        }
        float[] out = new float[ends.size()];
        for (int i = 0; i < out.length; i++) out[i] = ends.get(i);
        return out;
    }

    /** How high the water stands at each stop, the start first. */
    public float[] levels() {
        float[] levels = new float[marks.length + 1];
        levels[0] = box.y;
        System.arraycopy(marks, 0, levels, 1, marks.length);
        return levels;
    }

    public float lastMark() { return marks[marks.length - 1]; }

    /**
     * What is wrong with it among the {@code floors} of its room, or null. The first bank ends where it says and is dry at the start, as is what the hero meets there
     * ({@code atStart}: the entrance, the way back); what he goes for ({@code goals}) stands {@link RisingWater#DRY} px over the last mark; the plug hangs over the water in the first view.
     */
    public String problem(List<Rectangle> floors, Map<String, Rectangle> atStart, Map<String, Rectangle> goals) {
        boolean bank = false;
        for (Rectangle f : floors) bank |= f.x + f.width == bankEnd && f.y < box.y && f.y + f.height >= box.y;
        if (!bank) return "no dry bank ends at its bankEnd " + bankEnd;
        if (!(plugX > box.x && plugX < box.x + box.width && plugY > roof && plugY < box.y)) return "its plug (plugX, plugY) hangs on the back wall, over the water";
        for (Map.Entry<String, Rectangle> e : atStart.entrySet()) if (e.getValue().y + e.getValue().height > box.y) return "covers the room " + e.getKey() + " at the start";
        for (Map.Entry<String, Rectangle> e : goals.entrySet())
            if (e.getValue().y + e.getValue().height > lastMark() - RisingWater.DRY) return "its last mark is less than " + (int) RisingWater.DRY + " px under the room " + e.getKey();
        return null;
    }

    /**
     * The ways over the open water between two neighbouring banks that stand in it, for the check of a swarm: each twice, at the height of the one bank and of the other, which the
     * swarm must leave open both. A bank the water has reached when it stands at {@code level} is no place to jump from or to.
     */
    public List<Rectangle> ways(List<Rectangle> floors, float level) {
        List<Rectangle> ways = new ArrayList<>();
        for (Rectangle from : floors) {
            Rectangle to = null;
            float end = from.x + from.width;
            for (Rectangle f : floors) if (standsIn(f) && f.x >= end && (to == null || f.x < to.x)) to = f;
            if (!standsIn(from) || to == null || to.x == end || from.y >= level || to.y >= level) continue;
            ways.add(new Rectangle(end, from.y, to.x - end, box.height));
            ways.add(new Rectangle(end, to.y, to.x - end, box.height));
        }
        return ways;
    }

    private boolean standsIn(Rectangle f) { return f.y < box.y && f.y > roof && f.y + f.height >= box.y; }
}
