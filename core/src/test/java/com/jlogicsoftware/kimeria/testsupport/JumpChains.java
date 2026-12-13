package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.math.Rectangle;

import java.util.List;

/**
 * The jump chain of D271 read as {@code docs/ROOMS.md} words it: required jumps in a row, each take-off within
 * {@link RouteJumps#CHAIN_GAP_PX} of the last landing, with a lethal object <b>other than the thing jumped</b> within
 * {@link RouteJumps#THREAT_PX} of the whole chain. {@link RouteJumps#longestChain} counts every trap of the room as a threat, a trap the
 * chain itself jumps included; here a floor trap under the arc of one of the chain's own jumps never counts, so a run of three hops over
 * three traps beside nothing else is no chain. The monsters, the stones and the other mechanisms are {@code monsters}; the traps
 * are {@code floorTraps}, and a trap the chain does not jump (the next one along the route, one beside it) is a threat.
 */
public final class JumpChains {
    private JumpChains() {}

    /** The length of the longest such chain on the route. */
    public static int longest(List<RouteJumps.Jump> jumps, List<Rectangle> solids, List<Rectangle> floorTraps, List<Rectangle> monsters) {
        int best = 0, start = 0;
        for (int i = 0; i <= jumps.size(); i++) {
            boolean required = i < jumps.size() && RouteJumps.isRequired(jumps.get(i), solids, floorTraps);
            boolean continues = required && (i == start || Math.abs(jumps.get(i).fromX() - jumps.get(i - 1).toX()) <= RouteJumps.CHAIN_GAP_PX);
            if (continues) continue;
            if (i > start && beside(jumps.subList(start, i), floorTraps, monsters)) best = Math.max(best, i - start);
            start = required ? i : i + 1;
        }
        return best;
    }

    private static boolean beside(List<RouteJumps.Jump> run, List<Rectangle> floorTraps, List<Rectangle> monsters) {
        float left = Float.MAX_VALUE, right = -Float.MAX_VALUE;
        for (RouteJumps.Jump j : run) { left = Math.min(left, Math.min(j.fromX(), j.toX())); right = Math.max(right, Math.max(j.fromX(), j.toX())); }
        for (Rectangle m : monsters) if (m.x < right + RouteJumps.THREAT_PX && m.x + m.width > left - RouteJumps.THREAT_PX) return true;
        for (Rectangle t : floorTraps) {
            if (!(t.x < right + RouteJumps.THREAT_PX && t.x + t.width > left - RouteJumps.THREAT_PX)) continue;
            boolean jumpedHere = false;
            for (RouteJumps.Jump j : run) {
                float l = Math.min(j.fromX(), j.toX()), r = Math.max(j.fromX(), j.toX());
                if (t.x < r && t.x + t.width > l && t.y + t.height >= Math.min(j.fromY(), j.toY()) - 8f && t.y <= Math.max(j.fromY(), j.toY()) + 8f) { jumpedHere = true; break; }
            }
            if (!jumpedHere) return true;
        }
        return false;
    }
}
