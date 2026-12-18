package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.testsupport.Sweep;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-warren} of forest-4: the leg-hold, the two hedgehogs, the leading stone and the flying beetle (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestWarrenTest extends Forest4RouteHero {

    /** The warren hero: {@code jaws} waits for the leg-hold to shut, {@code strike} strikes the hedgehogs soft (else walks on), {@code shardWait} waits for the leading stone. */
    private Hero warrenHero(Level start, boolean jaws, boolean strike, boolean shardWait) { return warrenHero(start, jaws, strike, shardWait, false); }

    /** As above; {@code stand} he stands under the flying beetle after the pit instead of walking on. */
    private Hero warrenHero(Level start, boolean jaws, boolean strike, boolean shardWait, boolean stand) {
        float B = start.ground.bounds().x;
        LegHold hold = find(start, LegHold.class);
        List<Hedgehog> pigs = new ArrayList<>();
        for (var o : start.objects) if (o instanceof Hedgehog g) pigs.add(g);
        MosquitoSwarm low = find(start, MosquitoSwarm.class);
        Predicate<Level> shardHalt = l -> shardWait && shards(l, B, B + 1450);
        Hero route = script(hop(B + 66, B + 156), hop(B + 166, B + 250), walkTo(B + 272), waitFor(l -> !jaws || hold.phase() == LegHold.Phase.SHUT), walkTo(B + 345),
            strike ? strikeSoft(pigs.get(0), B + 412) : walkTo(B + 520), walkTo(B + 540), hop(B + 544, B + 634), stand ? standAt(B + 632, 420) : (l, me) -> true, hop(B + 636, B + 730), hop(B + 734, B + 806),
            strike ? strikeSoft(pigs.get(1), B + 862) : walkTo(B + 990), walkTo(B + 1030), waitFor(l -> !shardWait || find(l, FallingStone.class).isSpent()), hop(B + 1044, B + 1158), walkTo(B + 1194, shardHalt),
            hop(B + 1196, B + 1286), overSwarm(low, B + 1298, B + 1448), walkTo(B + 1456));
        return route;
    }

    @Sweep
    @Test void warrenKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, false, true, true)), "no wait for the jaws"),
            () -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, true, false, true)), "walked on into the hedgehogs"),
            () -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, true, true, false)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-warren", l -> warrenHero(l, true, true, true, true)), "stood under the flying beetle"));
    }

    @Sweep
    @Test void warrenIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(17.83f, everyStart("forest-warren", l -> warrenHero(l, true, true, true), false, 18.52f, 7, 3), PIN_MARGIN),
            () -> assertEquals(19.50f, everyStart("forest-warren", l -> warrenHero(l, true, true, true), true, 19.52f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "warren: required jumps"),
            () -> assertEquals(3, lastFacts[1], "warren: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void warrenPassesFromStartZero() {
        assertAll(() -> assertEquals(17.85f, startZero("forest-warren", l -> warrenHero(l, true, true, true), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(19.52f, startZero("forest-warren", l -> warrenHero(l, true, true, true), true, 7, 3), PIN_MARGIN));
    }
}
