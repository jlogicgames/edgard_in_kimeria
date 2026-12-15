package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import java.util.ArrayList;
import java.util.List;

/**
 * The floor check of the load rules (#977), written once for eight traps: blocks whose tops lie on one line (nearer than {@value #TOLERANCE} px), side by
 * side, cover a stretch to its very end. A block may start {@value #TOLERANCE} px past the covered end and counts only if it reaches more than that
 * beyond it (or reaches the end of the stretch), so a sliver carries nothing on. A floor without a gap is accepted in every order of its blocks; across a gap under 0.5 px the order may still decide. Each trap keeps its own message and its own choice of whether a one-way platform is a floor.
 */
final class FloorCover {
    private static final float TOLERANCE = 0.5f;

    private FloorCover() {}

    /** The collision blocks as boxes, quicksand never; one-way platforms only when {@code platforms}. */
    static List<Rectangle> of(List<TiledObject> collisions, boolean platforms) {
        List<Rectangle> out = new ArrayList<>();
        for (TiledObject c : collisions)
            if (!"QuickSand".equals(c.type) && (platforms || !"Platform".equals(c.type))) out.add(new Rectangle(c.x, c.y, c.width, c.height));
        return out;
    }

    /** True when blocks with their top on {@code y} cover {@code from} to {@code to}. */
    static boolean covers(List<Rectangle> floors, float y, float from, float to) {
        float covered = from;
        boolean progress = true;
        while (covered < to && progress) {
            progress = false;
            for (Rectangle r : floors)
                if (Math.abs(r.y - y) < TOLERANCE && r.x <= covered + TOLERANCE && (r.x + r.width > covered + TOLERANCE || r.x + r.width >= to)) { covered = r.x + r.width; progress = true; }
        }
        return covered >= to;
    }
}
