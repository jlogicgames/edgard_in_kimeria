package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.TwoPoolFx;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A monster's effect class is a field of {@link RoomFx} and a place in its list; without the place it would fill its pools and never move or show. */
class RoomFxTest {
    @Test void everyEffectClassIsDrawnOnce() throws Exception {
        RoomFx fx = new RoomFx(() -> true, Rectangle::new);
        List<Object> fields = new ArrayList<>();
        for (Field field : RoomFx.class.getFields()) if (TwoPoolFx.class.isAssignableFrom(field.getType())) fields.add(field.get(fx));
        Field drawn = RoomFx.class.getDeclaredField("drawn");
        drawn.setAccessible(true);
        assertEquals(fields, List.of((Object[]) drawn.get(fx)), "in the order of the fields, the first drawn lowest");
    }

    /** The blood first, then a monster's effects, both over the room's objects and under the hero. */
    @Test void bloodAndEffectsAreDrawnOverTheObjects() {
        HeadlessLevelHarness h = new HeadlessLevelHarness();
        h.setUp();
        try {
            Level level = h.roomOf("forest-1", 0);
            List<String> objects = new ArrayList<>(), plain = picture(level), hero = new ArrayList<>();
            DrawLog log = new DrawLog();
            for (WorldObject o : level.objects) o.render(log);
            objects.addAll(log.frame());
            log.clear();
            level.player.render(log);
            hero.addAll(log.frame());
            assertFalse(objects.isEmpty() || hero.isEmpty());
            int over = Collections.indexOfSubList(plain, objects) + objects.size(), under = Collections.lastIndexOfSubList(plain, hero);
            assertTrue(over >= objects.size() && over <= under, "objects to " + over + ", hero from " + under);

            level.fx.blood.spray(100, 100, 1, 200, true);
            List<String> bloody = picture(level);
            int drops = bloody.size() - plain.size(), at = firstDifference(plain, bloody);
            assertTrue(drops > 0, "the blood is drawn");
            assertTrue(at >= over && at <= under, "the blood at " + at + ", objects to " + over + ", hero from " + under);
            level.fx.fireball.fizzle(100, 100);
            List<String> both = picture(level);
            assertTrue(both.size() > bloody.size(), "the effect is drawn");
            assertEquals(at + drops, firstDifference(bloody, both), "right over the blood");
        } finally {
            h.restoreGlobals();
        }
    }

    private static List<String> picture(Level level) {
        DrawLog log = new DrawLog();
        level.render(log, new Rectangle(level.ground.bounds()));
        return List.copyOf(log.frame());
    }

    private static int firstDifference(List<String> before, List<String> after) {
        int i = 0;
        while (i < before.size() && before.get(i).equals(after.get(i))) i++;
        return i;
    }
}
