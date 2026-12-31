package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;

/** What the rooms of swamp-1 share: the sword drawn along the whole route. */
abstract class SwampRouteHero extends RouteHero {
    SwampRouteHero() { super("swamp-1"); }

    /** The steps with the sword drawn at every monster before him. */
    protected final Hero armed(Step... steps) {
        Sword sword = new Sword();
        Hero route = script(steps);
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }
}
