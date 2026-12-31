package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A monster put back by a revisit in the middle of its action acts as a fresh one does (#977, the reset faults the review of #1059 found
 * that nothing caught: {@code flameDue}, {@code noticeStep}, the frame clocks of the hedgehog and the wolf, the effect timers of the wolf and
 * the snail, {@code burstDue} and {@code arrived} of the flying beetle). The hero walks up to a monster, across it and stands behind it, as in
 * {@code MonsterPinsTest}; at every {@link #EVERY}th frame of that the monster is revisited and the same walk starts again. Each frame of the
 * walk after it is recorded (the state, the place, the facing and the particles born that frame in every monster effect) and must
 * be the frame a fresh monster in a fresh room gave.
 * <p>Seen and kept (a change in play): a revisit does not put back the animation phase or the leg toggle ({@code crawlFrame}, {@code walkFrame}) of the
 * beetle, the hedgehog, the snail, the spider and the magpie, so a put-back one may show another picture for a few frames than a fresh one; the pictures
 * of walking and standing are not compared (the notice's are), which leaves the frame clocks, that only change those, unpinned.
 */
class MonsterResetTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int WALK = 420, EVERY = 5, RESETS = 84, PARK = 60;

    private record Mon(String name, String map, Class<? extends Enemy<?>> type) {
        Enemy<?> find(Level level) {
            for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
            throw new AssertionError(map + ": no " + name);
        }
    }

    /** Not the owl: it dives when the hero moves of his own accord, which the hero this test moves by hand does not show the same way after a revisit as before it. Nor the
     * leech: its height is its hummock's, which the walk presses down and a revisit of the monster alone does not put back; {@code SwampTrialTest} pins its reset. */
    private static final List<Mon> MONSTERS = List.of(
        new Mon("Beetle", "beetle-test", Beetle.class), new Mon("Hedgehog", "hedgehog-test", Hedgehog.class), new Mon("Snail", "snail-test", Snail.class),
        new Mon("Magpie", "magpie-test", Magpie.class), new Mon("FlyingBeetle", "flying-beetle-test", FlyingBeetle.class),
        new Mon("Spider", "spider-test", Spider.class), new Mon("Wolf", "wolf-test", Wolf.class),
        new Mon("Frog", "frog-test", Frog.class));

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final DrawLog draws = new DrawLog();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; harness.invulnerable = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static KimeriaParticleSystem[] systems(Level l) {
        return new KimeriaParticleSystem[]{l.fx.beetle.soft(), l.fx.beetle.hard(), l.fx.hedgehog.soft(), l.fx.hedgehog.hard(), l.fx.snail.soft(), l.fx.snail.hard(),
            l.fx.owl.soft(), l.fx.owl.hard(), l.fx.magpie.soft(), l.fx.magpie.hard(), l.fx.spider.soft(), l.fx.spider.hard(), l.fx.wolf.soft(), l.fx.wolf.hard()};
    }

    private static void clearEffects(Level l) { for (KimeriaParticleSystem ps : systems(l)) ps.clear(); }

    /** The particles born on the last frame in each effect: not older than a frame and a half, whatever their random lifetimes. */
    private static String births(Level l) {
        StringBuilder s = new StringBuilder();
        for (KimeriaParticleSystem ps : systems(l)) {
            int n = 0;
            for (int i = 0; i < ps.count(); i++) if (ps.maxLife(i) - ps.life(i) < 1.5f * STEP) n++;
            s.append(n).append('/');
        }
        return s.toString();
    }

    /** The hero parked far away for {@link #PARK} frames, then the walk of {@code MonsterPinsTest.live} for {@link #WALK}; one line per frame. */
    private List<String> walk(Level level, Enemy<?> m) {
        Rectangle home = m.hitboxBoundsInto(new Rectangle());
        float cx = home.x + home.width / 2, floor = home.y + home.height;
        List<String> lines = new ArrayList<>();
        for (int f = -PARK; f < WALK; f++) {
            float dx = f < 0 ? 0 : f < 260 ? 220 - 0.8f * f : f < 380 ? 12 - 0.4f * (f - 260) : -36;
            if (f < 0) { level.player.position.set(32, level.player.position.y); level.player.velocity.setZero(); }
            else { level.player.position.set(cx - dx - HeroBody.CENTRE, floor - 48); level.player.velocity.set(60, 0); }
            level.update(STEP);
            String noticed = "";   // the notice's pose is picked by its step, which every state change puts back; the walking and idle poses by clocks no revisit puts back
            if ("NOTICE".equals(String.valueOf(m.getState()))) { draws.reset(); m.render(draws); for (String draw : draws.frame()) noticed += draw.substring(0, draw.indexOf(' ')) + ";"; }
            lines.add(String.format(Locale.ROOT, "%d %s %08x %08x %s %s %s", f, m.getState(), Float.floatToIntBits(m.position.x), Float.floatToIntBits(m.position.y),
                m.facingRight, births(level), noticed));
        }
        return lines;
    }

    private Level room(Mon mon) { harness.sounds.clear(); return harness.roomOf(mon.map(), 0); }

    @Test void aMonsterPutBackMidActionActsAsAFreshOne() {
        List<String> faults = new ArrayList<>();
        int resets = 0;
        for (Mon mon : MONSTERS) {
            Level fresh = room(mon);
            Enemy<?> first = mon.find(fresh);
            first.revisit(fresh.player);   // the reset ones are put back as well, so both start the same way: a revisit stands off the ground for a frame
            clearEffects(fresh);
            List<String> want = walk(fresh, first);
            for (int k = 1; k <= RESETS; k++) {
                int at = k * EVERY;
                Level level = room(mon);
                Enemy<?> m = mon.find(level);
                Rectangle home = m.hitboxBoundsInto(new Rectangle());
                float cx = home.x + home.width / 2, floor = home.y + home.height;
                for (int f = 0; f < at; f++) {
                    float dx = f < 260 ? 220 - 0.8f * f : f < 380 ? 12 - 0.4f * (f - 260) : -36;
                    level.player.position.set(cx - dx - HeroBody.CENTRE, floor - 48);
                    level.player.velocity.set(60, 0);
                    level.update(STEP);
                }
                if (m.isDefeated()) continue;   // a monster that has burst or died is not put back: the room is rebuilt
                resets++;
                m.revisit(level.player);
                clearEffects(level);
                List<String> got = walk(level, m);
                for (int f = 0; f < PARK + WALK; f++) {
                    if (!want.get(f).equals(got.get(f))) { faults.add(mon.name() + " revisited at frame " + at + ", differs at frame " + f + ":\n  fresh " + want.get(f) + "\n  reset " + got.get(f)); break; }
                }
            }
        }
        assertTrue(resets > 4 * MONSTERS.size(), "most of the walks leave the monster alive to be put back: " + resets);
        assertTrue(faults.isEmpty(), faults.size() + " resets differ from a fresh monster:\n" + String.join("\n", faults.subList(0, Math.min(8, faults.size()))));
    }
}
