package com.jlogicsoftware.kimeria.world;

import java.util.function.Predicate;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import com.jlogicsoftware.kimeria.testsupport.Watch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@code forest-pack} of forest-4: the wolf, the leading stone, the loops and the yellow mob (#958, #977).
 * A scripted hero who looks before he acts passes it with no charge whenever he sets off (0 to {@link #STARTS} frames at the entrance), in both
 * settings of the longer-warnings assist; the wrong answers die, from every fourth of those starts ({@link #SAMPLE}).
 * Scripted measurements, not playtests. World Y grows downward: the floor top is y 304.
 */
class ForestPackTest extends Forest4RouteHero {

    /** Stands at {@code stand} (right edge) until the wolf commits, jumps its lunge on the spot (it runs under him into the stump behind) and lands on its back while it recovers (D165); done when it lies. */
    private Step stompWolf(Wolf wolf, float stand, boolean dodge) {
        return (l, me) -> {
            if (wolf.isDefeated()) return true;
            if (l.player.isOnGround() && right(me) < stand) { walk(true); return false; }
            if (dodge && l.player.isOnGround() && wolf.state() == Wolf.State.WINDUP) jump();
            return false;
        };
    }

    /** The pack hero: {@code dodge} he jumps the wolf's lunge by the stump, {@code wait} he stops for the leading stone, {@code loop} he jumps the loops. */
    private Hero packHero(Level start, boolean dodge, boolean wait, boolean loop) { return packHero(start, dodge, wait, loop, false); }

    /** As above; {@code run} he never stops for the wolf and runs on past it. */
    private Hero packHero(Level start, boolean dodge, boolean wait, boolean loop, boolean run) {
        float B = start.ground.bounds().x;
        Wolf wolf = find(start, Wolf.class);
        MosquitoSwarm cloud = find(start, MosquitoSwarm.class);
        Watch sink = new Watch();
        Predicate<Level> sinking = sinks(cloud, sink, 188, 268, 304);
        Sword sword = new Sword();
        FallingStone lead = null;
        for (var o : start.objects) if (o instanceof FallingStone s && s.ahead()) lead = s;
        FallingStone leading = lead;
        Hero route = script(loop ? hop(B + 98, B + 212) : walkTo(B + 210), hop(B + 212, B + 296), run ? walkTo(B + 330) : stompWolf(wolf, B + 296, dodge),
            walkTo(B + 460), waitFor(l -> !wait || leading.isSpent()), walkTo(B + 620, sinking),
            hop(B + 626, B + 740), hop(B + 754, B + 868), hop(B + 888, B + 914), hop(B + 934, B + 962), hop(B + 982, B + 1008), hop(B + 1030, B + 1056), walkTo(B + 1114));
        return (l, me) -> { sink.see(cloud.position.y); route.act(l, me); if (right(me) > B + 902) sword.answer(l, me); };
    }

    @Sweep
    @Test void packIsPassedFromEveryStart() {
        assertAll(() -> assertEquals(13.27f, everyStart("forest-pack", l -> packHero(l, true, true, true), false, 18.78f, 7, 4), PIN_MARGIN),
            () -> assertEquals(13.68f, everyStart("forest-pack", l -> packHero(l, true, true, true), true, 19.20f, 7, 4), PIN_MARGIN),
            () -> assertEquals(7, lastFacts[0], "pack: required jumps"),
            () -> assertEquals(4, lastFacts[1], "pack: jump chain"));
    }

    /** The mastered route passes from start 0 in both settings, in the pinned seconds (the pull request path; the sweep above pins its fastest start and its slowest). */
    @Test void packPassesFromStartZero() {
        assertAll(() -> assertEquals(13.50f, startZero("forest-pack", l -> packHero(l, true, true, true), false, 7, 4), PIN_MARGIN),
            () -> assertEquals(13.92f, startZero("forest-pack", l -> packHero(l, true, true, true), true, 7, 4), PIN_MARGIN));
    }

    @Sweep
    @Test void packKillsAHeroWhoLeavesOutAnAnswer() {
        assertAll(() -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, false, true, true)), "stood and did not jump the lunge"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, true, true, true)), "ran on past the wolf"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, false, true)), "no wait for the leading stone"),
            () -> assertEquals(0, goodOfSample("forest-pack", l -> packHero(l, true, true, false)), "walked on under the leading stone"));
    }

    /**
     * The false honey fungus of the shipped map acts on a hero who comes into its zone (the look of 2026-12-17 saw it still): placed at x 700
     * on the floor past the wolf's range, he walks until his right edge is 8 px short of the cloud and stands there. It swells as he enters its
     * zone, for the shared warning of the setting, bursts and is spent, and the cloud beside him leaves him alive; a hero who stands in the
     * cloud dies of it.
     */
    @ParameterizedTest @ValueSource(booleans = {false, true})
    void fungusActsOnAHeroInItsZone(boolean longer) {
        for (boolean inCloud : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = h.room("forest-4", "forest-pack");
            float B = level.ground.bounds().x;
            FalseHoneyFungus fungus = find(level, FalseHoneyFungus.class);
            float cloudLeft = fungus.cloudBounds().x, stand = inCloud ? cloudLeft + 8 : cloudLeft - 8;
            place(level, B + 700, 304);
            int swellFrame = -1, burstFrame = -1;
            boolean spent = false;
            for (int f = 1; f <= 60 * 5 && !dead(level); f++) {
                Rectangle me = level.player.hitboxBounds();
                frame(level, (l, body) -> { if (right(body) < stand) walk(true); });
                if (swellFrame < 0 && fungus.state() == FungusTrap.State.SWELL) {
                    swellFrame = f;
                    assertTrue(fungus.triggerZone().overlaps(me), "it swells only once he is in its zone");
                }
                if (burstFrame < 0 && fungus.state() == FungusTrap.State.BURST) burstFrame = f;
                spent |= fungus.isSpent();
            }
            float warning = h.game().trapWarnings().duration(com.jlogicsoftware.kimeria.TrapWarnings.DEFAULT_WARNING_SECONDS);
            setLonger(false);
            String c = "longer=" + longer + " inCloud=" + inCloud + ": ";
            assertTrue(swellFrame > 0, c + "it swells");
            assertEquals(warning,
                (burstFrame - swellFrame) * STEP, 1.5f * STEP, c + "it bursts after the warning of the setting");
            if (inCloud) assertTrue(dead(level), c + "the cloud kills a hero who stands in it");
            else assertTrue(!dead(level) && spent, c + "beside the cloud he lives and the fungus is spent");
        }
    }

    /** The room's own mastered route meets the fungus: it swells and bursts behind or under the hero, who lives, in both settings. */
    @Test void packRouteSetsOffTheFungus() {
        for (boolean longer : new boolean[]{false, true}) {
            setLonger(longer);
            Level level = h.room("forest-4", "forest-pack");
            level.rangedStock.restore(0);
            boolean[] burst = {false};
            int frames = run(level, 0, l -> { // the room is rebuilt at the start of the run: the fungus is the new one
                FalseHoneyFungus fungus = find(l, FalseHoneyFungus.class);
                Hero route = packHero(l, true, true, true);
                return (lv, me) -> { burst[0] |= fungus.state() == FungusTrap.State.BURST; route.act(lv, me); };
            });
            setLonger(false);
            assertTrue(frames > 0, "longer=" + longer + ": " + ended);
            assertTrue(burst[0], "longer=" + longer + ": the route sets the fungus off");
        }
    }
}
