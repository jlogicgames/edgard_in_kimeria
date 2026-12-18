package com.jlogicsoftware.kimeria.world;

import static com.jlogicsoftware.kimeria.world.Flyer.batHigh;
import static com.jlogicsoftware.kimeria.world.Flyer.both;
import static com.jlogicsoftware.kimeria.world.Flyer.swarmHigh;

/**
 * The learned way through {@code forest-ruts-cave}, the spore run (#960, #1103): walk to each bat and each swarm that comes down to his head, wait a step
 * short of it until it has risen and will stay up long enough, run under it, and jump over each puffball whatever its breath (the cloud is a square, the jump
 * clears it by half the apex). He never stops under a lip, so the four stones fall behind him.
 */
final class ForestRutsCaveRoute {
    /** Timed actions: ten waits for a flyer (two of them for two at once), two take-offs. */
    static final int TIMED = 12;

    private ForestRutsCaveRoute() {}

    static CaveHero out(Level level, int delay, int[] shifts) {
        return new CaveHero(level, delay, shifts)
            .walkTo(102).waitFor(swarmHigh(level, 128, 246, 260, 50))
            .walkTo(157).waitFor(both(batHigh(level, 180, 248, 262.5f, 24), swarmHigh(level, 223, 246, 260, 46)))
            .walkTo(206).jump(260, 360).walkTo(378).waitFor(batHigh(level, 400, 248, 262.5f, 24))
            .walkTo(426).walkTo(446).waitFor(swarmHigh(level, 470, 246, 260, 50))
            .walkTo(499).waitFor(batHigh(level, 520, 208, 262.5f, 60))
            .walkTo(546).walkTo(596).waitFor(swarmHigh(level, 620, 246, 260, 50))
            .walkTo(737).waitFor(both(batHigh(level, 760, 248, 262.5f, 24), swarmHigh(level, 798, 246, 260, 48)))
            .walkTo(786).jump(828, 928).walkTo(937).waitFor(batHigh(level, 960, 248, 262.5f, 24))
            .walkTo(985).waitFor(swarmHigh(level, 1010, 246, 260, 50))
            .walkTo(1050).walkTo(1118).waitFor(batHigh(level, 1140, 208, 262.5f, 60))
            .walkTo(1262);
    }

    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(1262); }
}
