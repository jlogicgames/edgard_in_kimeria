package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;

/**
 * The mastered route of {@code forest-glade} (#331, D115, D165): jump the thorn root, jump on to the trunk and walk out on the
 * one-way branch, where the trunk's face no longer cuts the wolf's sight; wait there while it notices him, sprints up, stands back
 * and bays; step off the branch's end, stop in the air as it leaps, and finish it with the sword ({@link WolfPerchRoute}); then walk
 * on, jump the second thorn root and walk to the exit. Shared by {@code ForestGladeTest} (the answers, the assist) and
 * {@code RoomReplayTest} (D19 time). World Y grows downward.
 */
final class ForestGladeRoute extends WolfPerchRoute {
    /** Hero frame x (the body's left edge is 17 px right of it, D166) of the two ground take-offs: the thorn root, the trunk. Every x below is measured from the room's left edge (#977); the route adds it. */
    static final float ROOT_JUMP = 279f, TRUNK_JUMP = 392f;
    /** Hero frame x of the take-offs of the stretch #975 added at the entrance (D271): the leg-hold (x 3512), the log (x 3664). */
    static final float LEG_JUMP = 33f, LOG_JUMP = 185f;
    /** Where the second thorn root (x 4288-4304) is jumped (hero frame x: the body's right edge is 31 px on, 40 px short of the footprint). */
    static final float ROOT2_JUMP = 807f;
    /** Where the body's right edge leaves the floor before the fungus and before the last three roots (#1105). */
    private static final float FUNGUS_LEAP = 986f, LAST_ROOTS_LEAP = 1262f;
    /** The tops of the trunk and the branch. */
    static final float BRANCH_TOP = 240f;
    private static final float BRANCH_FROM = 464f;

    private final boolean jumpsSecondRoot, waitsForStone;
    private final FallingStone stone;
    private final float left;
    private float root2Jump;
    private final float[] lastLeaps;
    /** The hurdles at the entrance he leaves out: the leg-hold, the log (never the route). */
    private boolean skipLeg, skipLog;
    private boolean legJumped, logJumped, rootJumped, trunkJumped, root2Jumped;

    ForestGladeRoute(Level level) { this(level, true, 0, true, true); }

    /** {@code jumpsSecondRoot} false: the hero walks straight into the second thorn root (a death, never the route). */
    ForestGladeRoute(Level level, boolean jumpsSecondRoot) { this(level, true, 0, jumpsSecondRoot, true); }

    private ForestGladeRoute(Level level, boolean patient, int pause, boolean jumpsSecondRoot, boolean waitsForStone) {
        super(level, patient, pause);
        left = level.ground.bounds().x;
        root2Jump = left + ROOT2_JUMP;
        lastLeaps = new float[]{left + FUNGUS_LEAP, left + LAST_ROOTS_LEAP};
        this.jumpsSecondRoot = jumpsSecondRoot;
        this.waitsForStone = waitsForStone;
        stone = level.objects.stream().filter(FallingStone.class::isInstance).map(FallingStone.class::cast).findFirst().orElseThrow();
    }

    /** The mastered hero who walks into the leg-hold ({@code leg}) or the log ({@code log}) instead of jumping it (never the route). */
    static ForestGladeRoute unhurdled(Level level, boolean leg, boolean log) {
        ForestGladeRoute route = new ForestGladeRoute(level);
        route.skipLeg = leg;
        route.skipLog = log;
        return route;
    }

    /** A hero who only walks forward and stops on the branch for {@code pause} frames (never the route). */
    static ForestGladeRoute careless(Level level, int pause) { return new ForestGladeRoute(level, false, pause, true, true); }

    /** The mastered hero who jumps the second root at a run, with no eye for the stone that lands behind it (never the route). */
    static ForestGladeRoute hasty(Level level, float takeOff) {
        ForestGladeRoute route = new ForestGladeRoute(level, true, 0, true, false);
        route.root2Jump = takeOff;
        return route;
    }

    /** The stone that strikes ahead lands where the jump over the second root comes down: he stands at its foot until it has landed. */
    @Override boolean stands(Level level) {
        return waitsForStone && jumpsSecondRoot && !root2Jumped && !stone.isSpent() && level.player.isOnGround() && level.player.position.x >= root2Jump;
    }

    @Override float[] lastLeaps() { return lastLeaps; }

    @Override float perchTop() { return BRANCH_TOP; }

    @Override boolean onPerch(Level level) {
        Rectangle b = level.player.hitboxBounds();
        return onFeet(level, BRANCH_TOP) && b.x + b.width > left + BRANCH_FROM + 2;
    }

    @Override boolean jumps(Level level) {
        float x = level.player.position.x;
        if (!level.player.isOnGround()) return false;
        if (!legJumped && x >= left + LEG_JUMP) { legJumped = true; if (!skipLeg) return true; }
        if (legJumped && !logJumped && x >= left + LOG_JUMP) { logJumped = true; if (!skipLog) return true; }
        if (logJumped && !rootJumped && x >= left + ROOT_JUMP) return rootJumped = true;
        if (rootJumped && !trunkJumped && x >= left + TRUNK_JUMP) return trunkJumped = true;
        if (jumpsSecondRoot && trunkJumped && !root2Jumped && x >= root2Jump) return root2Jumped = true;
        return false;
    }
}
