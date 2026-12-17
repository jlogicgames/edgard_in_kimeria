package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;

import java.util.Set;

/**
 * The mastered route of {@code forest-ridge} (#525, D158, D165): jump the first thorn root, jump on to the one-way ledge and wait
 * there while the wolf comes down its mounds, leaping trench and step, notices him, stands back and bays; step off the ledge's far
 * end, stop in the air as it leaps, and finish it with the sword ({@link WolfPerchRoute}); then cross the two mounds and the
 * trench, jump the thorn tuft and the second root, and walk to the exit. World Y grows downward; the take-offs and windows below
 * are measured from {@link #ORIGIN}, 664 px right of the room's left edge.
 */
final class ForestRidgeRoute extends WolfPerchRoute {
    /** The origin of the route's room x: ORIGIN px right of the room's left edge (#977). Every x below is measured from ORIGIN, not from the edge. */
    static final float ORIGIN = 664, LEDGE_TOP = 240, MOUND_TOP = 288;
    /** The ledge, and the first mound's left edge, from the room's left edge. */
    static final float LEDGE_LEFT = 888, LEDGE_RIGHT = 952, MOUND_LEFT = 1112;
    /** Take-offs: the first root, the ledge, the thorn tuft, the second root. */
    /** Take-offs of the hurdle row #975 added at the entrance, room x from {@link #ORIGIN} (negative: the room starts 664 px left of it): a log, the leg-hold, a log. */
    private static final float HURDLE1 = -656, HURDLE2 = -538, HURDLE3 = -412;
    private static final float ROOT_JUMP = 29, LEDGE_JUMP = 133, TUFT_JUMP = 573, ROOT2_JUMP = 695;
    /** Where the body's right edge leaves the floor before the fungus and before the first three roots (#1105), from the room's left edge. */
    private static final float FUNGUS_LEAP = 494, ROOTS_LEAP = 610;
    /**
     * The body's front edge, room-relative, from which he jumps up the first mound and out of the trench; each window ends past
     * the face, so a hero who has walked up against it jumps too.
     */
    private static final float MOUND_FROM = 432, MOUND_TO = 448.5f, TRENCH_FROM = 516, TRENCH_TO = 528.5f;

    /** The hurdles he has passed, and the one he walks into instead of jumping ({@code skipped}; -2 all of them, -1 none; never the route). */
    private int hurdles, skipped = -1;
    private boolean rootJumped, ledgeJumped, tuftJumped, root2Jumped, backing, down;
    /** The back way: frames still to stand on the ledge and then on the floor; {@code floorWait} negative: he goes the front way. */
    private int ledgeWait, floorWait = -1;

    /** He has seen a shadow for this many frames when he answers it; it lies in his way within this many px ahead of him. */
    private static final int REACT = 10;
    private static final float IN_HIS_WAY = 160, ON_HIM = 12;
    private final float[] lastLeaps;
    private final Magpie bird;
    private final boolean stops;
    /** He stands for no shadow from this room x on (the tuft's landing), or everywhere. */
    private float stopsUntil = Float.MAX_VALUE;
    private int shown;

    ForestRidgeRoute(Level level) { this(level, true, 0, true); }

    private ForestRidgeRoute(Level level, boolean patient, int pause, boolean stops) {
        super(level, patient, pause);
        this.stops = stops;
        float left = level.ground.bounds().x;
        lastLeaps = new float[]{left + FUNGUS_LEAP, left + ROOTS_LEAP};
        bird = level.objects.stream().filter(Magpie.class::isInstance).map(Magpie.class::cast).findFirst().orElse(null);
    }

    /** The mastered hero who runs on under the magpie (never the route). */
    static ForestRidgeRoute hasty(Level level) { return new ForestRidgeRoute(level, true, 0, false); }

    /** The mastered hero who stands for the cone at the trench and runs on past the thorns (never the route). */
    static ForestRidgeRoute hastyAtTheThorns(Level level) { ForestRidgeRoute route = new ForestRidgeRoute(level); route.stopsUntil = TUFT_JUMP; return route; }

    /** The mastered hero who leaves out hurdle {@code which} of the row at the entrance (0 the first log, 1 the leg-hold, 2 the second log; -2 all). */
    static ForestRidgeRoute unhurdled(Level level, int which) {
        ForestRidgeRoute route = new ForestRidgeRoute(level);
        route.skipped = which;
        return route;
    }

    /** The magpie's shadow lies ahead of him, or on him: he stands until the cone has burst (the magpie left the room with #975: none then). */
    @Override boolean stands(Level level) {
        if (bird == null || !stops || shown < REACT || !level.player.isOnGround()) return false;
        Rectangle me = level.player.hitboxBounds();
        if (me.x - (level.ground.bounds().x + ORIGIN) > stopsUntil) return false;
        return bird.spotX() > me.x - ON_HIM && bird.spotX() < me.x + me.width + IN_HIS_WAY;
    }

    /** A hero who only walks forward and stops on the ledge for {@code pause} frames (never the route). */
    static ForestRidgeRoute careless(Level level, int pause) { return new ForestRidgeRoute(level, false, pause, true); }

    /**
     * A careless hero who leaves the ledge by its back (left) end: after {@code ledgeWait} frames on it he walks off to the left,
     * stands on the floor where he lands for {@code floorWait} frames, then walks forward under the ledge and on (never the route).
     */
    static ForestRidgeRoute backWay(Level level, int ledgeWait, int floorWait) {
        ForestRidgeRoute route = careless(level, 0);
        route.ledgeWait = ledgeWait;
        route.floorWait = floorWait;
        return route;
    }

    @Override void drive(Level level, Set<Integer> held, Set<Integer> pressed) {
        shown = bird != null && bird.shadowOn() ? shown + 1 : 0;
        if (floorWait >= 0 && !down) {
            backing |= onPerch(level);
            if (backing) {
                if (ledgeWait > 0) { ledgeWait--; return; }
                Rectangle b = level.player.hitboxBounds();
                if (b.x + b.width > level.ground.bounds().x + LEDGE_LEFT) { held.add(Input.Keys.A); return; }
                if (!onFeet(level, FLOOR)) return;
                down = true;
            }
        }
        if (down && floorWait > 0) { floorWait--; return; }
        super.drive(level, held, pressed);
    }

    @Override float[] lastLeaps() { return lastLeaps; }

    @Override float perchTop() { return LEDGE_TOP; }

    @Override boolean onPerch(Level level) { return onFeet(level, LEDGE_TOP); }

    @Override boolean jumps(Level level) {
        if (!level.player.isOnGround()) return false;
        Rectangle b = level.player.hitboxBounds();
        float origin = level.ground.bounds().x + ORIGIN, x = level.player.position.x - origin, front = b.x + b.width - origin;
        if (hurdles < 3) {
            if (x < (hurdles == 0 ? HURDLE1 : hurdles == 1 ? HURDLE2 : HURDLE3)) return false;
            int at = hurdles++;
            return skipped != -2 && skipped != at;
        }
        if (!rootJumped && x >= ROOT_JUMP) return rootJumped = true;
        if (rootJumped && !ledgeJumped && x >= LEDGE_JUMP) return ledgeJumped = true;
        if (!ledgeJumped || !onFeet(level, FLOOR)) return false;
        if (front > MOUND_FROM && front <= MOUND_TO || front > TRENCH_FROM && front <= TRENCH_TO) return true;
        if (!tuftJumped && x >= TUFT_JUMP) return tuftJumped = true;
        if (tuftJumped && !root2Jumped && x >= ROOT2_JUMP) return root2Jumped = true;
        return false;
    }
}
