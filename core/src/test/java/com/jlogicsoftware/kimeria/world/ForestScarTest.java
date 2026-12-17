package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-scar} of forest-4: the owl, the rolling trunk and its hollow, the thorn root and the yellow mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestScarTest extends Forest4RouteHero {

    /** The scar hero: {@code look} he moves only in the owl's dark; {@code hide} he goes back into the hollow when the trunk stirs (else he stands where he crossed the line); {@code root} he jumps the thorn root; {@code mob} he strikes the yellow mob. */
    private Hero scarHero(Level start, boolean look, boolean hide, boolean root, boolean mob) {
        float B = start.ground.bounds().x;
        Owl owl = find(start, Owl.class);
        RollingTrunk trunk = trunksOf(start).get(0);
        Sword sword = new Sword();
        Predicate<Level> halt = still(look, STEP_MARGIN);
        Predicate<Level> gate = l -> halt.test(l) || look && right(l.player.hitboxBounds()) > B + 476 && right(l.player.hitboxBounds()) < B + owl.getX() + 16 - Owl.SIGHT_RANGE + 4 && owl.state() != Owl.State.SHUT;
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Step none = (l, me) -> true;
        Hero route = script(walkTo(B + 60), hop(B + 76, B + 130), walkTo(B + 140), send(trunk),
            hide ? hide(B + 96, 0) : standUntilRolling(trunk), rolledPast(trunk, B + 96), hide ? out(B + 186) : none,
            walkTo(B + 266, sinking), hop(B + 270, B + 296), hop(B + 298, B + 320), hop(B + 322, B + 344), walkTo(B + 462, gate), hop(B + 466, B + 530, l -> !look || freeTime(owl) >= STUMP), walkTo(B + 556, halt), hop(B + 560, B + 674, dark(look, HOP)), walkTo(B + 706, halt),
            root ? hop(B + 712, B + 800, dark(look, HOP)) : walkTo(B + 800), walkTo(B + 886, halt), hop(B + 886, B + 916), walkTo(B + 931));
        return (l, me) -> { sink.see(cloud.position.y); route.act(l, me); if (mob && right(me) > B + 756 && right(me) < B + 876 && (!look || freeTime(owl) >= .5f)) sword.answer(l, me); };
    }

    private static final float SCAR_CROSS = 1.9f, SCAR_OUT = 1.2f;
    /** The dark he needs to hop the stump into the owl's sight and stand. */
    private static final float STUMP = 1.2f;

    @Sweep
    @Test void scarIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(15.10f, everyStart("forest-scar", l -> scarHero(l, true, true, true, true), false, 18.68f, 7, 3), PIN_MARGIN),
            () -> assertEquals(15.52f, everyStart("forest-scar", l -> scarHero(l, true, true, true, true), true, 19.13f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "scar: required jumps"),
            () -> assertEquals(3, lastFacts[1], "scar: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void scarPassesFromStartZero() {
        assertAll(() -> assertEquals(16.75f, startZero("forest-scar", l -> scarHero(l, true, true, true, true), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(17.98f, startZero("forest-scar", l -> scarHero(l, true, true, true, true), true, 7, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void scarKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, false, true, true, true)), "no look at the owl"),
            () -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, true, false, true, true)), "stood where he crossed the trunk's line"),
            () -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, true, true, false, true)), "walked into the thorn root"),
            () -> assertEquals(0, goodOfSample("forest-scar", l -> scarHero(l, true, true, true, false)), "no swing at the yellow mob"));
    }
}
