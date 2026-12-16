package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The learned way through {@code forest-noose-den}, the two arches of rotten logs: the first arch (five logs) stands over a floor the
 * wolf patrols and a pit in front of it, the second (three logs) over a pit, the thorn root between them. Hop each log a step after the
 * magpie's stone has fallen behind him, take the thorn root with a jump, and wait for the last magpie's burst before the walk to the exit.
 * The second arch's middle log carries the coin, so the route takes it.
 */
final class Forest4NooseDenRoute {
    /** Where on a log (px from its left edge) the body centre lands. */
    private static final float LAND = 6, LAST_LAND = 4;
    /** Where on each of the eight logs (from its left edge) the next take-off is. #977: the last two were 34 and 6; on the room's own map the jump off the last log met the last magpie's burst by under a frame, so the seventh log is left a little later and the eighth at once. */
    private static final float[] OFF = {28, 28, 28, 28, 28, 34, 38, 0};
    /** Between the arches: the thorn root's x and the floor spot he lands on past the first arch. */
    private static final float ROOT = 808, PAST_ARCH_ONE = 740, EXIT_JUMP = 1236;
    /** Timed actions: eight log hops, the jump over the thorn root, the two jumps off the arches and the wait for the last burst. */
    static final int TIMED = 12;

    private Forest4NooseDenRoute() {}

    /** The logs of the room, left edge and top, room x, in order. */
    private static List<float[]> logs(Level level) {
        List<float[]> out = new ArrayList<>();
        float rx = level.ground.bounds().x;
        for (FallingPlatform f : level.ground.fallingPlatforms) if (f.getX() >= rx) out.add(new float[]{f.getX() - rx, f.getY()});
        out.sort(Comparator.comparingDouble(a -> a[0]));
        return out;
    }

    static CaveHero out(Level level, int delay, int[] shifts) {
        List<float[]> logs = logs(level);
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(100);
        float at = logs.get(0)[0] - 60;
        for (int i = 0; i < 5; i++) { hero.jump(at, logs.get(i)[0] + LAND, logs.get(i)[1]); at = logs.get(i)[0] + OFF[i]; }
        hero.jump(at, PAST_ARCH_ONE);
        hero.jump(ROOT - 40, ROOT + 40);
        at = logs.get(5)[0] - 62;
        hero.walkTo(at);
        for (int i = 5; i < logs.size(); i++) {
            hero.jump(at, logs.get(i)[0] + (i == logs.size() - 1 ? LAST_LAND : LAND), logs.get(i)[1]);
            at = logs.get(i)[0] + OFF[i];
        }
        hero.jump(at, EXIT_JUMP);
        Magpie last = null;
        for (var o : level.objects) if (o instanceof Magpie m && (last == null || m.position.x > last.position.x)) last = m;
        Magpie lastMagpie = last;
        hero.waitFor(() -> lastMagpie.state() != Magpie.State.WINDUP && !lastMagpie.coneActive() && !lastMagpie.burstActive());
        return hero.walkTo(1262);
    }

    /** The coin lies on the second arch's middle log, on the route. */
    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return out(level, delay, shifts); }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
