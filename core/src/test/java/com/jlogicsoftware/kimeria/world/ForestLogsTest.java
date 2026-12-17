package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-logs} of forest-4: the rolling trunk and its hollow, the leg-hold, the thorn root and the leading stone (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestLogsTest extends Forest4RouteHero {

    /** The logs hero: {@code hide} he goes back into the hollow from the trunk (else he stands where he crossed the line); {@code jaws} waits for the leg-hold to shut; {@code wait} for the leading stone; {@code root} jumps the thorn root. */
    private Hero logsHero(Level start, boolean hide, boolean jaws, boolean wait, boolean root) {
        float B = start.ground.bounds().x;
        RollingTrunk a = trunksOf(start).get(0);
        LegHold hold = find(start, LegHold.class);
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Predicate<Level> shut = l -> !jaws || hold.phase() == LegHold.Phase.SHUT;
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        if (!wait) start.objects.remove(cloud);   // the wrong answer is asked of the stone alone: the swarm would hold him until the stone has fallen
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Step none = (l, me) -> true;
        Hero route = script(walkTo(B + 60), hop(B + 76, B + 130), hop(B + 138, B + 192), send(a), hide ? hide(B + 96, B + 186) : standUntilRolling(a),
            rolledPast(a, B + 96), hide ? out(B + 186) : none, hop(B + 270, B + 296), hop(B + 298, B + 320), hop(B + 322, B + 344), walkTo(B + 497), waitFor(shut), walkTo(B + 600),
            root ? hop(B + 598, B + 712) : walkTo(B + 700), walkTo(B + 788, l -> wait && (shards(l, B, B + 960) || sinking.test(l))), waitFor(l -> !wait || leading.isSpent()), walkTo(B + 930));
        return (l, me) -> { sink.see(cloud.position.y); route.act(l, me); };
    }

    @Sweep
    @Test void logsIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(17.53f, everyStart("forest-logs", l -> logsHero(l, true, true, true, true), false, 18.15f, 7, 3), PIN_MARGIN),
            () -> assertEquals(18.78f, everyStart("forest-logs", l -> logsHero(l, true, true, true, true), true, 18.98f, 7, 3), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "logs: required jumps"),
            () -> assertEquals(3, lastFacts[1], "logs: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void logsPassesFromStartZero() {
        assertAll(() -> assertEquals(17.83f, startZero("forest-logs", l -> logsHero(l, true, true, true, true), false, 7, 3), PIN_MARGIN),
            () -> assertEquals(18.78f, startZero("forest-logs", l -> logsHero(l, true, true, true, true), true, 7, 3), PIN_MARGIN));
    }

    @Sweep
    @Test void logsKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, false, true, true, true)), "stood where he crossed the trunk's line"),
            () -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, true, false, true, true)), "no wait for the jaws"),
            () -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, true, true, false, true)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-logs", l -> logsHero(l, true, true, true, false)), "walked on under the leading stone"));
    }

    /** A hero who runs back from the trunk past its hollow and stands with his left edge at {@code perch} (no hiding in the hollow): the trunk rolls over him. */
    @Sweep
    @Test void logsLeavesNoPlaceBehindTheHollow() {
        for (float perch : new float[]{52, 64, 76}) {
            Level level = h.room("forest-4", "forest-logs");
            float B = level.ground.bounds().x;
            int alive = 0;
            for (int d = 0; d < STARTS; d += STRIDE) {
                level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
                h.held.clear(); h.pressed.clear();
                for (int f = 0; f < d; f++) level.update(STEP);
                RollingTrunk trunk = trunksOf(level).get(0);
                Step out = (l, me) -> { if (me.x <= B + perch) return false; if (me.x < B + 220 && me.x > B + 76 && (me.x < B + 150 || me.x > B + 100) && l.player.isOnGround() && (me.x < B + 180 && me.x > B + 112 || me.x < B + 112 && me.x > B + 76)) jump(); walk(false); return false; };
                Hero hero = script(walkTo(B + 60), hop(B + 76, B + 130), hop(B + 138, B + 192), send(trunk), out);
                boolean survived = true;
                for (int f = 1; f <= RUN_FRAMES; f++) {
                    h.held.clear(); h.pressed.clear();
                    hero.act(level, level.player.hitboxBounds());
                    level.update(STEP);
                    if (dead(level)) { survived = false; break; }
                    if (trunk.phase() == RollingTrunk.Phase.BROKEN) break;
                }
                if (survived) alive++;
            }
            System.out.println("NEW forest-logs run back to " + perch + ": alive " + alive);
            assertEquals(0, alive, "logs: the run back to x " + perch);
        }
    }
}
