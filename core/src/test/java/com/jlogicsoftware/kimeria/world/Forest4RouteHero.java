package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.jlogicsoftware.kimeria.testsupport.Watch;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** What more than one room of forest-4 takes besides {@link RouteHero}: the owl's eyes, the lance roots, the snail's and the hedgehog's strike, the lift and the trunks. */
abstract class Forest4RouteHero extends RouteHero {
    Forest4RouteHero() { super("forest-4"); }

    protected static final float COLLECTION_LIMIT = 30f; // COLLECTION_LIMIT: the limit of RoomReplayTest for a trip that fetches an item

    protected static Method owlSees, owlInRange;

    static {
        try {
            owlSees = Owl.class.getDeclaredMethod("sees"); owlSees.setAccessible(true);
            owlInRange = Owl.class.getDeclaredMethod("inRange"); owlInRange.setAccessible(true);
        } catch (ReflectiveOperationException e) { throw new ExceptionInInitializerError(e); }
    }

    protected static boolean flag(Method m, Owl o) { try { return (Boolean) m.invoke(o); } catch (ReflectiveOperationException e) { throw new AssertionError(e); } }

    /** Seconds the owl still leaves free to move: the rest of its shut eyes and of the lifting lids; 0 while it is open or diving. */
    protected static float freeTime(Owl o) {
        return switch (o.state()) {
            case SHUT -> Owl.SHUT_SECONDS - o.stateClock() + o.warningTotal();
            case LIDS -> o.warningTotal() - o.stateClock();
            default -> 0f;
        };
    }

    /** Free seconds of the owls in range of the hero ({@code seen} only those that see him now); 99 with none. */
    protected static float window(Level l, boolean seen) {
        float w = 99;
        for (var o : l.objects) if (o instanceof Owl owl && !owl.isDefeated() && flag(owlInRange, owl) && (!seen || flag(owlSees, owl))) w = Math.min(w, freeTime(owl));
        return w;
    }

    /** The hero stands still: an owl that sees him will have its eyes open before {@code need} seconds are out. */
    protected static Predicate<Level> still(boolean look, float need) { return l -> look && window(l, true) < need; }

    /** A hop may begin: no owl in range has its eyes open within {@code need} seconds, seen or not. */
    protected static Predicate<Level> dark(boolean look, float need) { return l -> !look || window(l, false) >= need; }

    protected static final float HOP = 1.5f, STEP_MARGIN = .12f;

    /** Walks to {@code rightEdge}, then stands there for {@code frames}. */
    protected Step standAt(float rightEdge, int frames) {
        int[] n = {0};
        return (l, me) -> { if (right(me) < rightEdge) { walk(true); return false; } return ++n[0] > frames; };
    }

    /** {@code step}, but on the ground he stands still while {@code halt} says so. */
    protected static Step unless(Predicate<Level> halt, Step step) { return (l, me) -> !(l.player.isOnGround() && halt.test(l)) && step.act(l, me); }

    /** Leaps a low swarm that lies ahead: walks to {@code from} (right edge), then on until it is {@link #SWARM_LEAP} px ahead, jumps and holds right until {@code landRight}; done on landing. */
    protected Step overSwarm(MosquitoSwarm cloud, float from, float landRight) { return overSwarm(cloud, from, landRight, l -> true); }

    /** As above, and he leaps only when {@code ready} allows it, at any moment the cloud is in reach of the leap. */
    protected Step overSwarm(MosquitoSwarm cloud, float from, float landRight, Predicate<Level> ready) {
        Step leap = hop(from, landRight, l -> true);
        boolean[] near = {false};
        return (l, me) -> {
            if (!near[0]) { float gap = cloud.getX() - right(me);
                near[0] = right(me) >= from && gap <= SWARM_LEAP && ready.test(l);
                if (!near[0]) { if (right(me) < from || gap > SWARM_LEAP) walk(true); return false; } }
            return leap.act(l, me);
        };
    }

    /** The middle of the 55 px in which a leap clears a low swarm (D301). */
    protected static final float SWARM_LEAP = 39;

    /**
     * The hero stands still short of a rising swarm whose line runs from {@code top} to {@code bottom} (the cloud's y) over the floor {@code floor}: walking on now, he
     * would meet its core before he is past it. {@code watch} has seen its y every frame; the stand begins {@link #SWARM_STAND} px before the cloud.
     */
    protected static Predicate<Level> sinks(MosquitoSwarm cloud, Watch watch, float top, float bottom, float floor) {
        return l -> {
            float gap = cloud.getX() - right(l.player.hitboxBounds());
            if (gap < 0 || gap > SWARM_STAND) return false;
            for (float t = gap / Player.MOVE_SPEED; t <= (gap + MosquitoSwarm.WIDTH + Player.BODY_WIDTH) / Player.MOVE_SPEED + .1f; t += .05f)
                if (watch.in(t, MosquitoSwarm.SPEED, top, bottom) + MosquitoSwarm.HEIGHT > floor - Player.BODY_HEIGHT) return true;
            return false;
        };
    }

    protected static final float SWARM_STAND = 12;

    /** He stands at the last step before the swarm that rises and sinks. */
    protected static boolean beforeCloud(MosquitoSwarm cloud, Level l) { float gap = cloud.getX() - right(l.player.hitboxBounds()); return gap >= 0 && gap <= SWARM_STAND; }

    /** True while a lance root is calm and stays so for {@code spare} more seconds. */
    protected static boolean calm(LanceRoot root, float spare) { return root.currentPhase() == EmberFissure.Phase.CALM && root.cycleTime() < root.period() - root.jetSeconds() - root.warningSeconds() - spare; }

    /** Walks to {@code stand} (right edge), waits until the hedgehog has just unrolled, goes up to it and strikes it once; done when it lies. */
    protected Step strikeSoft(Hedgehog pig, float stand) {
        boolean[] go = {false, false};
        return (l, me) -> {
            if (pig.isDefeated()) return true;
            float gap = pig.hitboxBounds().x - right(me);
            if (right(me) < stand) { walk(true); return false; }
            if (!go[0]) { go[0] = pig.state() == Hedgehog.State.UNROLL || pig.state() == Hedgehog.State.SNIFF; return false; }
            if (gap > 14) { walk(true); return false; }
            if (!go[1]) { h.pressed.add(Input.Keys.K); go[1] = true; }
            return false;
        };
    }

    /** Kills a snail that sits ahead and fires at him: hops a gob only while the snail is 96 px or more away (a closer hop would carry him over it), steps in during the reload, one swing in reach; then walks to {@code rightEdge}. */
    protected Step killSnail(Snail snail, float rightEdge) {
        boolean[] swinging = {false};
        return (l, me) -> {
            if (snail.isDefeated()) { if (right(me) >= rightEdge) return true; walk(true); return false; }
            float gap = snail.hitboxBounds().x - right(me);
            boolean reach = ScriptedAnswers.snailInReach(l, snail);
            if (reach) { if (!swinging[0]) h.pressed.add(Input.Keys.K); swinging[0] = true; return false; }
            swinging[0] = false;
            if (ScriptedAnswers.gobClose(l, snail) && gap >= 96) { jump(); walk(true); return false; }
            boolean far = gap > 140, reloading = snail.state() == Snail.State.RELOAD && snail.reloadLeft() > (gap - 16) / 98f + .25f;
            if (!l.player.isOnGround()) { if (gap > 30) walk(true); return false; }
            if (far || reloading) walk(true);
            return false;
        };
    }

    protected static List<RollingTrunk> trunksOf(Level l) { List<RollingTrunk> r = new ArrayList<>(); for (var o : l.objects) if (o instanceof RollingTrunk t) r.add(t); return r; }

    /** Stands where he is until trunk {@code number} has stirred (it does not move him): done when it rolls. */
    protected Step standUntilRolling(RollingTrunk trunk) { return (l, me) -> trunk.phase() != RollingTrunk.Phase.REST; }

    /** Stands until the lift {@code plank} is at its lowest ({@code bottom}), hops onto it from {@code takeOff} and rides it up to {@code top}; done there. */
    protected Step ride(Escalator plank, float takeOff, float land, float bottom, float top) {
        Step board = hop(takeOff, land, l -> plank.getY() >= bottom - 3);
        boolean[] on = {false};
        return (l, me) -> {
            if (!on[0]) { on[0] = board.act(l, me); return false; }
            return plank.getY() <= top + 1.5f;
        };
    }

    @Override protected String deathNote(Level level) {
        String note = "";
        for (var o : level.objects) { if (o instanceof Owl ow) note += " owl " + ow.state() + " " + ow.stateClock(); if (o instanceof Snail sn) note += " snail " + (int) (sn.getX() - level.ground.bounds().x) + (sn.isDefeated() ? " dead" : ""); if (o instanceof MosquitoSwarm m) note += " swarm " + (int) (m.getX() - level.ground.bounds().x) + "," + (int) m.position.y; }
        return note;
    }

    /** The first start of a room's sweep is printed with the jumps it made, before they are checked. */
    @Override protected void firstStart(String room, Level level, int frames) {
        StringBuilder made = new StringBuilder();
        if (watching != null) for (var j : watching.jumps()) made.append(" ").append((int) (j.fromX() - level.ground.bounds().x)).append(">").append((int) (j.toX() - level.ground.bounds().x)).append("@").append((int) j.toY());
        System.out.println("NEW " + room + " start 0: frames " + frames + ", " + ended + ", jumps made " + (watching == null ? 0 : watching.jumps().size()) + made);
        super.firstStart(room, level, frames);
    }
}
