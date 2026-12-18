package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-gorge} of forest-4: the thorn vine over the moving platform, the bat, and the Bat ingredient (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestGorgeTest extends Forest4RouteHero {

    /**
     * The gorge hero: {@code vineWatch} he walks on the running platform so that the swinging vine never touches him, {@code batWatch} he leaves the log when the bat is low, {@code tower} he climbs on to the shelf for the Bat instead of going on.
     */
    private Hero gorgeHero(Level start, boolean vineWatch, boolean batWatch, boolean tower) {
        float B = start.ground.bounds().x;
        Escalator raft = start.ground.escalators.get(0);
        ThornVine vine = find(start, ThornVine.class);
        Bat flyer = find(start, Bat.class);
        Watch watch = new Watch();
        MosquitoSwarm low = find(start, MosquitoSwarm.class);
        float[] last = {raft.getX(), 0};
        int[] st = {0, 0};
        Predicate<Level> halt = l -> false;
        Predicate<Level> go = l -> true;
        Predicate<Level> early = l -> { if (!batWatch) return true; for (float t = .65f; t <= .95f; t += .05f) if (watch.in(t, 50, 142, 242) < 214) return false; return true; };
        // the platform: board at the bank's edge as it comes back, ride it, walk so that the vine's tip never meets the head, leave at the far end
        Step ride = (l, me) -> {
            float rx = raft.getX() - B;
            switch (st[0]) {
                case 0 -> {
                    if (right(me) < B + 264) { if (l.player.isOnGround() && right(me) >= B + 112 && right(me) < B + 130) jump(); walk(true); return false; }
                    if (last[1] < 0 && rx < 300) { st[0] = 1; st[1] = 0; jump(); walk(true); }
                    return false;
                }
                case 1 -> {
                    if (++st[1] > 3 && l.player.isOnGround()) st[0] = 2;
                    else if (right(me) < raft.getX() + 24) walk(true);
                    return false;
                }
                case 2 -> {
                    if (rx >= 364 && right(me) >= raft.getX() + 52) { st[0] = 3; st[1] = 0; jump(); walk(true); return false; }
                    int key = vineWatch ? vineKey(raft, vine, me) : 0;
                    if (key > 0 && right(me) >= raft.getX() + 52) key = 0;
                    if (key > 0) walk(true); else if (key < 0) walk(false);
                    return false;
                }
                default -> {
                    if (++st[1] > 3 && l.player.isOnGround()) return true;
                    if (right(me) < B + 488) walk(true);
                    return false;
                }
            }
        };
        Step toBank = (l, me) -> { boolean done = ride.act(l, me); if (done) st[0] = 4; return done; };
        List<Step> steps = new ArrayList<>(List.of(toBank, hop(B + 504, B + 534, go), hop(B + 552, B + 582, go), hop(B + 600, B + 630, go)));
        if (tower) {
            steps.addAll(List.of(walkTo(B + 680, halt), hop(B + 680, B + 714, go), hop(B + 724, B + 768, go), waitFor(l -> false)));
        } else {
            steps.addAll(List.of(walkTo(B + 778, halt), hop(B + 778, B + 818, early), hop(B + 826, B + 928), overSwarm(low, B + 930, B + 1070), hop(B + 1094, B + 1208), walkTo(B + 1246)));
        }
        Hero route = script(steps.toArray(new Step[0]));
        return (l, me) -> { float d = raft.getX() - last[0]; if (d != 0) last[1] = d; last[0] = raft.getX(); watch.see(flyer.getY()); route.act(l, me); };
    }

    /** Which way the hero walks on the platform: 1 right, 0 stand, -1 left; the first of these that keeps the vine's tip off him for the next 0.4 s. */
    private int vineKey(Escalator raft, ThornVine vine, Rectangle me) {
        float v = raft.riderVelocityX();
        for (int key : new int[]{1, 0, -1}) {
            boolean safe = true;
            for (int k = 0; k <= 40 && safe; k++) {
                float t = k / 60f, x = me.x + (v + key * Player.MOVE_SPEED) * t, rel = x - (raft.getX() + v * t);
                if (rel < 0) x -= rel; else if (rel > 50) x -= rel - 50;   // he stops at the plank's ends
                if (vine.lethalAt(vine.angleAt(vine.elapsed() + t), new Rectangle(x, me.y, me.width, me.height))) safe = false;
            }
            if (safe) return key;
        }
        return 0;
    }

    @Sweep
    @Test void gorgeIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(14.93f, everyStart("forest-gorge", l -> gorgeHero(l, true, true, false), false, 19.55f, 9, 4), PIN_MARGIN),
            () -> assertEquals(14.93f, everyStart("forest-gorge", l -> gorgeHero(l, true, true, false), true, 19.55f, 9, 4), PIN_MARGIN),
            () -> assertEquals(9, lastFacts[0], "gorge: required jumps"),
            () -> assertEquals(4, lastFacts[1], "gorge: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void gorgePassesFromStartZero() {
        assertAll(() -> assertEquals(17.17f, startZero("forest-gorge", l -> gorgeHero(l, true, true, false), false, 9, 4), PIN_MARGIN),
            () -> assertEquals(17.17f, startZero("forest-gorge", l -> gorgeHero(l, true, true, false), true, 9, 4), PIN_MARGIN));
    }

    @Test void gorgeKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-gorge", l -> gorgeHero(l, false, true, false)), "rode the platform standing under the vine"),
            () -> { int good = goodOfSample("forest-gorge", l -> gorgeHero(l, true, false, false)); assertTrue(good < SAMPLE * 2 / 5, "no look at the bat: a rhythm obstacle that kills about two starts in three, it passes " + good + " of " + SAMPLE); });
    }

    /** D26: the Bat on the shelf is reached from the floor by the rotten log and the shelf, from every start tried. */
    @Test void gorgeBatIsReachable() {
        Level level = h.room("forest-4", "forest-gorge");
        for (int d = 0; d < 1200; d += 75) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            Collectable item = null;
            for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.BAT) item = c;
            assertNotNull(item, "the Bat is in the room");
            h.held.clear(); h.pressed.clear();
            for (int f = 0; f < d; f++) level.update(STEP);
            Hero script = gorgeHero(level, true, true, true);
            boolean got = false;
            int taken = 0;
            for (int f = 0; f < RUN_FRAMES && !got && !dead(level); f++) {
                h.held.clear(); h.pressed.clear();
                script.act(level, level.player.hitboxBounds());
                level.update(STEP);
                got = item.isCollected();
                if (got) taken = f;
            }
            assertTrue(taken * STEP <= COLLECTION_LIMIT, "the Bat is taken within the collection limit (L4): " + taken * STEP + " s from start " + d);
            Rectangle at = level.player.hitboxBounds();
            assertTrue(got && !dead(level), "the Bat is reached from start " + d + ": dead " + dead(level) + " right " + (int) (right(at) - level.ground.bounds().x) + " feet " + (int) feet(at));
        }
    }
}
