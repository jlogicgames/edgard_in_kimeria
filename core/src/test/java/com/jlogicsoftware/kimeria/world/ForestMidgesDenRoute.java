package com.jlogicsoftware.kimeria.world;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The learned way through {@code forest-midges-den}, the wolves' pit of {@code forest-midges} (#995): the hero drops onto the landing plateau, hops from it over the
 * floor the wolves hold, over four one-way perches (the second holds page 8) to the exit plateau, over the thorn root and out at the portal. Seven jumps between the
 * places and one over the root. The places are read off the map (top y 240), so a moved perch moves the route.
 */
final class ForestMidgesDenRoute {
    /** Where on the next place he comes down (px past its edge), and the take-off before the edge he leaves (px, the body's centre). */
    static final float LAND = 8;
    /** The take-off, px past the edge of the place (the body's centre): a jump over a gap {@code g} wide lands from about {@code g - 125} on and from at most 40 px past the edge (the coyote time); he leaves 8 px inside the early end. */
    static float takeOff(float gap) { return gap - 117; }
    static final float ROOT = 1184, EXIT = 1250;
    /** Timed actions: the five jumps between the places and the one over the thorn root. */
    static final int TIMED = 6;
    /** The top of the places he stands on over the wolves' floor. */
    static final float TOP = 240;

    private ForestMidgesDenRoute() {}

    /** The places he stands on, left to right, as {left, right} room x: the landing plateau, the perches, the exit plateau. */
    static List<float[]> places(Level level) {
        List<float[]> out = new ArrayList<>();
        float roomX = level.ground.bounds().x, roomY = level.ground.bounds().y;
        for (var b : level.ground.collisionBlocks) if (Math.abs(b.getY() - roomY - TOP) < 0.5f) out.add(new float[]{b.getX() - roomX, b.getX() - roomX + b.getWidth()});
        out.sort(Comparator.comparingDouble(a -> a[0]));
        return out;
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        CaveHero hero = new CaveHero(level, delay, shifts);
        List<float[]> places = places(level);
        for (int i = 0; i + 1 < places.size(); i++) hero.jump(places.get(i)[1] + takeOff(places.get(i + 1)[0] - places.get(i)[1]), places.get(i + 1)[0] + LAND, TOP);
        hero.jump(ROOT - 40, ROOT + 40);
        return hero.walkTo(EXIT);
    }
}
