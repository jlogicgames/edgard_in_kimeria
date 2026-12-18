package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;

import java.util.List;

import static com.jlogicsoftware.kimeria.world.Flyer.batHigh;
import static com.jlogicsoftware.kimeria.world.Flyer.swarmHigh;

/**
 * The learned way through {@code forest-1-tree-cave}, the thorn run (#1008, #960): jump the thorn root and the tuft in one leap, hop the first red mob, wait
 * under the bat until it is high, stand out the first stone that strikes ahead, bait the spider into its pounce, step back, wait out its miss and strike it in
 * its recovery, wait under the swarm's lane until it has risen, then walk through and wait for the second stone, hop the second mob and walk to the portal. The coin lies on the ledge under the bramble: from the floor past the second
 * mob he waits for the arm to withdraw, hops up, takes the coin and steps off the ledge's left end.
 */
final class ForestTreeCaveRoute {
    /** Timed actions: one leap, two mob hops, the bat, two stones, the bait and the blow, and the wait for the swarm. */
    static final int TIMED = 9;
    /** Timed actions of the way that fetches the coin: the hop up on to the ledge, and the wait for the arm. */
    static final int TIMED_WITH_COIN = TIMED + 2;
    /** Room x of the leap over the thorn root and tuft (take-off, landing steering), and the gap at which each red mob is hopped. */
    static final float LEAP_AT = 105, LEAP_TO = 204, MOB_GAP = 31;
    private static final float BODY_HALF = 7;
    /**
     * Where he waits for the swarm that rises and sinks over the way between the stones (body-centre room x; its lane is x 412 to 434, the cloud between y 246 and 286),
     * and the frames of its high stretch (the cloud's bottom over his head) that he asks for before he walks under it: a crossing takes about 19.
     */
    private static final float SWARM_WAIT_AT = 398;
    private static final int SWARM_FRAMES = 24;

    private ForestTreeCaveRoute() {}

    /** Walks on until the mob's body is {@code gap} px ahead of his right edge (moved by the shift), then jumps with the right key held until he stands past it. */
    static CaveHero.Custom hopOver(RedMob mob, float gap, int shift) {
        int[] state = {0, 0};   // before the jump or in the air; frames in the air
        return (hero, held, pressed) -> {
            if (state[0] == 0) {
                float mobLeft = mob.hitboxBounds().x - hero.roomX();
                if (mobLeft - (hero.centre() + BODY_HALF) <= gap + shift * CaveHero.WALK) {
                    held.add(Input.Keys.J);
                    pressed.add(Input.Keys.J);
                    held.add(Input.Keys.D);
                    state[0] = 1;
                } else held.add(Input.Keys.D);
                return false;
            }
            state[1]++;
            if (state[1] > 3 && hero.ground()) return true;
            float mobRight = mob.hitboxBounds().x + mob.hitboxBounds().width - hero.roomX();
            if (hero.centre() < mobRight + 20) held.add(Input.Keys.D);
            return false;
        };
    }

    /**
     * Walks on to the spider; when it commits to its pounce he steps back, waits out the miss, walks into its recovery and strikes it. Two timed
     * actions: the step back (late by the shift's frames after he saw it wind up) and the blow (late by the shift's frames after he was in reach in its recovery).
     */
    static CaveHero.Custom baitAndStrike(Spider spider, int backShift, int blowShift) {
        int[] state = {backShift, blowShift, 0, 0, 0};   // the shift of the step back, of the blow, frames waited since the wind-up, frames of the step back left, frames in reach
        boolean[] done = {false, false};   // the wind-up seen, the blow struck
        return (hero, held, pressed) -> {
            if (spider.isDefeated()) return true;
            Spider.State s = spider.state();
            if (s == Spider.State.WINDUP && !done[0]) { done[0] = true; state[2] = 0; state[3] = 12; }
            if (done[0] && state[3] == 12 && state[2] < Math.max(0, state[0])) { state[2]++; return false; }
            if (done[0] && state[3] > 0) { held.add(Input.Keys.A); state[3]--; return false; }
            if (s == Spider.State.WINDUP || s == Spider.State.LEAP || s == Spider.State.BITE) return false;
            held.add(Input.Keys.D);
            if (done[0] && s == Spider.State.RECOVER && inReach(hero, spider) && !done[1] && ++state[4] > Math.max(0, state[1])) { pressed.add(Input.Keys.K); done[1] = true; }
            return false;
        };
    }

    private static boolean inReach(CaveHero hero, Spider spider) {
        var e = spider.hitboxBounds();
        var me = hero.level().player.hitboxBounds();
        return e.x >= me.x && e.x - (me.x + me.width) < 8;
    }

    /** The arm has withdrawn {@code within} frames ago or less (the cycle begins with its rest). */
    private static java.util.function.BooleanSupplier restJustBegan(Bramble arm, int within) {
        int[] rested = {within};
        return () -> {
            rested[0] = arm.currentPhase() == Bramble.Phase.REST ? rested[0] + 1 : 0;
            return rested[0] > 0 && rested[0] <= within;
        };
    }

    static CaveHero out(Level level, int delay, int[] shifts) { return build(level, delay, shifts, false); }

    static CaveHero withTheCoin(Level level, int delay, int[] shifts) { return build(level, delay, shifts, true); }

    private static CaveHero build(Level level, int delay, int[] shifts, boolean coin) {
        List<RedMob> mobs = ForestVergeDenRoute.all(level, RedMob.class);
        Spider spider = ForestVergeDenRoute.all(level, Spider.class).get(0);
        CaveHero hero = new CaveHero(level, delay, shifts);
        hero.walkTo(LEAP_AT - 4).jump(LEAP_AT, LEAP_TO)
            .then(hopOver(mobs.get(0), MOB_GAP, hero.takeShift()))
            .walkTo(286).waitFor(batHigh(level, 304, 260, 266.5f, 14))
            .walkTo(332).waitFor(ForestTumbleCaveRoute.spent(level, 384))
            .walkTo(368);
        hero.then(baitAndStrike(spider, hero.takeShift(), hero.takeShift()))
            .walkTo(SWARM_WAIT_AT).waitFor(swarmHigh(level, 412, 246, 256, SWARM_FRAMES))
            .walkTo(444).waitFor(ForestTumbleCaveRoute.spent(level, 544))
            .then(hopOver(mobs.get(1), MOB_GAP, hero.takeShift()));
        if (!coin) return hero.walkTo(606);
        Bramble arm = ForestVergeDenRoute.all(level, Bramble.class).get(0);
        return hero.waitFor(restJustBegan(arm, 6)).hop(580).walkTo(592).walkBackTo(566).walkBackTo(548)
            .then((on, held, pressed) -> on.ground() && on.feet() > 300).walkTo(606);
    }

    /** A hero who holds right and does nothing else. */
    static CaveHero walker(Level level) { return new CaveHero(level, 0, null).walkTo(606); }
}
