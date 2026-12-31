package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;

import java.util.function.Predicate;

/** What the rooms of swamp-1 share: the sword drawn along the whole route. */
abstract class SwampRouteHero extends RouteHero {
    SwampRouteHero() { super("swamp-1"); }

    /** The steps with the sword drawn at every monster before him. */
    protected final Hero armed(Step... steps) {
        Sword sword = new Sword();
        Hero route = script(steps);
        return (l, me) -> { route.act(l, me); sword.answer(l, me); };
    }

    /** Stands where he is until the first leading bough past {@code x} has fallen. */
    protected static Step fallen(float x) {
        return waitFor(l -> {
            for (var o : l.objects) if (o instanceof FallingStone s && s.ahead() && s.shardBounds().x > x) return s.isSpent();
            return true;
        });
    }

    /** Where a swarm may be when he sets off: its place along its line, and whether it flies on (right or down) or back. */
    protected interface Moment { boolean good(float at, boolean on); }

    protected static Predicate<Level> when(MosquitoSwarm swarm, Moment moment) {
        float[] last = {Float.NaN};
        return l -> {
            float at = swarm.isVertical ? swarm.position.y : swarm.position.x, was = last[0];
            last[0] = at;
            return at != was && !Float.isNaN(was) && moment.good(at, at > was);
        };
    }
}
