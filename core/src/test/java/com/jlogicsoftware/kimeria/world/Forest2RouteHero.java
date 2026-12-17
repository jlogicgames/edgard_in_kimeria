package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RouteHero;

/** What the room tests of forest-2 share. */
abstract class Forest2RouteHero extends RouteHero {
    /** For the rooms passed from every start: a run ends with the hero on the ground of the next room. */
    Forest2RouteHero() { super("forest-2"); settlesAfterExit = true; }

    /** For the knot rooms (#947): a run is given up after {@code runFrames} and ends at the exit. */
    Forest2RouteHero(int runFrames) { super("forest-2", runFrames); }
}
