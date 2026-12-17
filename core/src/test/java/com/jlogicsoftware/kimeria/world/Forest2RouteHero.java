package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.RouteHero;

/** What the route tests of forest-2 share: a run ends with the hero on the ground of the next room. */
abstract class Forest2RouteHero extends RouteHero {
    Forest2RouteHero() { super("forest-2"); settlesAfterExit = true; }
}
