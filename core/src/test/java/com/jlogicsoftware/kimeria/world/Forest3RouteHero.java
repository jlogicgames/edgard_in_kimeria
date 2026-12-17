package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What more than one room of forest-3 takes besides {@link RouteHero}: the magpie's shadow, the hedgehog's strike, the wolf rooms' walker, the run
 * back from a rolling trunk, the checks of a cave's portal. */
abstract class Forest3RouteHero extends RouteHero {
    Forest3RouteHero() { super("forest-3"); }

    /** What a hero who watches a magpie sees: how long each shadow has lain on the floor, and whether it lies in his way. */
    protected static final class Cones {
        protected static final int REACT = 10;
        protected final List<Magpie> magpies = new ArrayList<>();
        protected int shown;
        Cones(Level level) { for (var o : level.objects) if (o instanceof Magpie m) magpies.add(m); }
        /** Called once a frame. */
        void look() { boolean on = false; for (Magpie m : magpies) on |= m.shadowOn(); shown = on ? shown + 1 : 0; }
        /** A shadow he has had time to see lies ahead of him, or on him: he stands. */
        boolean ahead(Level l) {
            if (shown < REACT) return false;
            Rectangle me = l.player.hitboxBounds();
            for (Magpie m : magpies) if (m.shadowOn() && m.spotX() > me.x - 12 && m.spotX() < right(me) + 160) return true;
            return false;
        }
        /** The shadow he has seen lies on the very place where he stands: he steps out of it, +1 to the right, -1 to the left; 0: none does. */
        int sidestep(Level l) {
            if (shown < REACT || !l.player.isOnGround()) return 0;
            Rectangle me = l.player.hitboxBounds();
            float centre = me.x + me.width / 2;
            for (Magpie m : magpies) if (m.shadowOn() && Math.abs(m.spotX() - centre) < Magpie.BURST_HALF_WIDTH + me.width / 2 + SIDE) return m.spotX() < centre ? 1 : -1;
            return 0;
        }
        private static final float SIDE = 4;
        boolean shadow() { return shown > 0; }
        /** Seconds until any of them can throw again. */
        float calm() { float c = 9; for (Magpie m : magpies) c = Math.min(c, m.reloadLeft()); return c; }
    }

    /** Walks to {@code stand} (right edge), waits there until the hedgehog has just unrolled and {@code ready} says yes, goes up to it and strikes it; done when it lies. */
    protected Step strike(Hedgehog h2, float stand, Predicate<Level> ready) {
        boolean[] go = {false, false};
        return (l, me) -> {
            if (h2.isDefeated()) return true;
            float gap = h2.hitboxBounds().x - right(me);
            if (right(me) < stand) { walk(true); return false; }
            if (!go[0]) { go[0] = (h2.state() == Hedgehog.State.UNROLL || h2.state() == Hedgehog.State.SNIFF) && ready.test(l); return false; }
            if (gap > 14) { walk(true); return false; }
            if (!go[1]) { h.pressed.add(Input.Keys.K); go[1] = true; }
            return false;
        };
    }

    /** From a jump's take-off (the body's right edge) to the kill column of the first thorn of a group of two or three, and from the last thorn's object to the
     * right edge he holds on to in the air: both lie in the middle of what the jump clears. */
    protected static final float THORN_TAKE_OFF = 26, THORN_LAND = 46;

    /** Jumps the thorns whose objects begin at {@code first} to {@code last} (map x) in one leap. */
    protected final Step leap(float first, float last) { return leap(first, last, l -> true); }

    protected final Step leap(float first, float last, Predicate<Level> ready) { return over(first, first - THORN_TAKE_OFF, last + THORN_LAND, ready); }

    /** Jumps the danger whose object begins at {@code at} (map x); when it is the one {@link #leftOut}, he walks on through it. */
    protected final Step over(float at, float takeOff, float landRight, Predicate<Level> ready) { return at == leftOut ? walkTo(landRight) : hop(takeOff, landRight, ready); }

    /** Map x of the danger the hero does not answer: a thorn group, a fungus or a swarm (#1105); none on the route. */
    private float leftOut = Float.NaN;

    /** The route without its answer to the danger at {@code at} passes from {@code plain} of the sampled starts, and from {@code assisted} with the longer warnings. */
    protected final void unanswered(String room, float at, Function<Level, Hero> hero, int plain, int assisted) {
        leftOut = at;
        passesFrom(room, "nothing done about the danger at " + at, hero, plain, assisted);
        leftOut = Float.NaN;
    }

    /** A hero who answers wrongly ({@code how}) passes from {@code plain} of the sampled starts, and from {@code assisted} with the longer warnings. */
    protected final void passesFrom(String room, String how, Function<Level, Hero> hero, int plain, int assisted) {
        int[] good = new int[2];
        for (int i = 0; i < 2; i++) { setLonger(i == 1); good[i] = goodOfSample(room, hero); }
        setLonger(false);
        System.out.println("LEFT " + room + ", " + how + ": " + good[0] + ", " + good[1]);
        assertArrayEquals(new int[]{plain, assisted}, good, room + ": " + how + "; {without, with longer warnings}");
    }

    /** The route without its answer to the danger at {@code at}: he dies of it {@code atOnce} s after setting off when he does so at once, and after at most {@code latest} s from the sampled starts. */
    protected final void lateDeath(String room, float at, Function<Level, Hero> hero, float atOnce, float latest) {
        leftOut = at;
        lateDeath(room, hero, atOnce, latest);
        leftOut = Float.NaN;
    }

    /** The same for a hero who answers wrongly by himself. */
    protected final void lateDeath(String room, Function<Level, Hero> hero, float atOnce, float latest) {
        Level level = h.room("forest-3", room);
        float first = 0, worst = 0;
        for (int d = 0; d < STARTS; d += STRIDE) {
            int[] frames = {0};
            run(level, d, l -> { Hero route = hero.apply(l); return (at, me) -> { frames[0]++; route.act(at, me); }; });
            assertTrue(dead(level), room + ": start " + d + " " + ended);
            worst = Math.max(worst, frames[0] * STEP);
            if (d == 0) first = worst;
        }
        System.out.printf(Locale.ROOT, "LATE %s: %.2f s at once, at most %.2f s%n", room, first, worst);
        assertEquals(atOnce, first, PIN_MARGIN, room + ": the death of a run begun at once");
        assertEquals(latest, worst, PIN_MARGIN, room + ": the latest death");
    }

    /** Several steps as one. */
    protected static Step inTurn(Step... steps) {
        int[] at = {0};
        return (l, me) -> { while (at[0] < steps.length && steps[at[0]].act(l, me)) at[0]++; return at[0] >= steps.length; };
    }

    /** Walks up to the swarm that rises and sinks, waits there until the way under it stays open, and goes under. */
    protected final Step under(MosquitoSwarm swarm) { return under(swarm, l -> true); }

    /** The same, setting off only when {@code ready} says yes too. */
    protected final Step under(MosquitoSwarm swarm, Predicate<Level> ready) {
        if (swarm.getX() == leftOut) return (l, me) -> { walk(true); return me.x > swarm.getX() + MosquitoSwarm.WIDTH; };
        UnderSwarm way = new UnderSwarm(swarm);
        return (l, me) -> {
            way.look();
            if (way.behind(me)) return true;
            if (!way.stands(me, ready.test(l))) walk(true);
            return false;
        };
    }

    /** The trunk a hero does not hide from, 0 or 1 (-1: none): he runs back past its hollow instead, and stands with his left edge at {@link #perch}. */
    protected int fled = -1;

    protected float perch;

    /** His cover from the room's trunk {@code number}: {@code hide}, or the run back past the hollow when {@link #fled} says so. */
    protected Step cover(int number, RollingTrunk trunk, boolean hides, Step hide) { return number == fled ? runBack(trunk) : hides ? hide : (l, me) -> true; }

    /** Runs left to {@link #perch}, jumping every hollow and every thorn root on the way, and stands there. */
    protected Step runBack(RollingTrunk trunk) {
        return (l, me) -> {
            if (me.x <= perch) return false;
            for (float[] hollow : trunk.course().hollows) if (me.x <= hollow[1] + 28 && me.x > hollow[0] - 4 && l.player.isOnGround()) jump();
            for (ThornTrap root : all(l, ThornTrap.class)) if (me.x > root.getX() && me.x < root.getX() + 60 && l.player.isOnGround()) jump();
            walk(false);
            return false;
        };
    }

    /** A hero who runs back past the hollow and stands on any place he can reach behind it is alive when the trunk breaks, from none of the starts. */
    protected void theRunBackFails(String room, int number, Function<Level, Hero> hero, float... perches) {
        Level level = h.room("forest-3", room);
        float roomX = level.ground.bounds().x;
        fled = number;
        for (float at : perches) {
            perch = roomX + at;
            int alive = 0;
            byTrunk = 0;
            String first = "";
            for (int d = 0; d < STARTS; d++) if (!rolledOver(level, d, hero, number)) { if (alive++ < 3) first += "\n  start " + d + ": " + ended; }
            System.out.println("NEW " + room + " trunk " + number + " run back to " + at + ": alive " + alive + ", by the trunk " + byTrunk + ", last " + ended + first);
            assertEquals(0, alive, room + ": the run back from trunk " + number + " to x " + at + first);
        }
        fled = -1;
    }

    /** How many of the last runs of {@link #theRunBackFails} the trunk itself ended. */
    protected int byTrunk;

    /** True when the trunk of this number kills the hero; false when he outlives it, or dies before it rolls. */
    protected boolean rolledOver(Level level, int delay, Function<Level, Hero> hero, int number) {
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        h.held.clear(); h.pressed.clear();
        for (int f = 0; f < delay; f++) level.update(STEP);
        Hero script = hero.apply(level);
        RollingTrunk trunk = all(level, RollingTrunk.class).get(number);
        for (int f = 1; f <= RUN_FRAMES; f++) {
            h.held.clear(); h.pressed.clear();
            script.act(level, level.player.hitboxBounds());
            level.update(STEP);
            Rectangle me = level.player.hitboxBounds();
            boolean hit = trunk.phase() == RollingTrunk.Phase.ROLLING && trunk.lethalTo(me);
            if (hit && dead(level)) byTrunk++;
            ended = String.format(Locale.ROOT, "%s right %.0f feet %.0f frame %d trunk %s", dead(level) ? "dead" : "alive", right(me) - level.ground.bounds().x, feet(me), f, trunk.phase());
            if (dead(level)) return trunk.phase() == RollingTrunk.Phase.ROLLING;
            if (trunk.phase() == RollingTrunk.Phase.BROKEN) return false;
        }
        return false;
    }

    /** The bank or bump behind a hollow is a wall from below: a hero who jumps at it from its foot for 10 s never stands on it. */
    protected void neverClimbed(String room, float wall) {
        Level level = h.room("forest-3", room);
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        Rectangle me = level.player.hitboxBounds();
        float edge = level.ground.bounds().x + wall;
        level.player.position.x += edge + 1 - me.x;
        level.player.position.y += 304 - feet(me);
        for (int f = 0; f < 600; f++) {
            h.held.clear(); h.pressed.clear();
            walk(false);
            if (f % 2 == 0) jump();
            level.update(STEP);
            me = level.player.hitboxBounds();
            assertFalse(dead(level), room + ": at the foot of " + wall);
            assertTrue(me.x >= edge - 1, room + ": he gets on to the bank at " + wall + " in frame " + f);
        }
    }

    protected Hero walker(WolfPerchRoute route) { return (l, me) -> route.drive(l, h.held, h.pressed); }

    @AfterEach @Override protected void tearDown() { Shaders.dispose(); SoftDot.dispose(); super.tearDown(); }

    protected Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    protected Level room(String room) { return h.room("forest-3", room); }

    /** Runs right from body centre {@code from} on a floor at {@code floorY}, jumps at {@code takeOff} with the key held, and says whether he met the portal. */
    protected boolean entersThePortal(Level level, float from, float floorY, float takeOff) {
        level.player.position.set(from - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        boolean jumped = false;
        for (int f = 0; f < 150; f++) {
            h.held.clear();
            h.pressed.clear();
            float c = level.player.position.x + HeroBody.CENTRE;
            h.held.add(Input.Keys.D);
            if (!jumped && c >= takeOff) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true; }
            else if (jumped && f < 140) h.held.add(Input.Keys.J);
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) {
                assertTrue(jumped, "he died before the take-off at " + takeOff);
                return false;
            }
        }
        return false;
    }

    /** Hops straight up in place, again each time he lands, until the portal takes him or the frames run out: the way in is a climb he chooses. */
    protected boolean climbsIntoThePortal(Level level, float centreX, float floorY) {
        level.player.position.set(centreX - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        for (int f = 0; f < 600; f++) {
            h.held.clear();
            h.pressed.clear();
            if (level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) return false;
        }
        return false;
    }
}
