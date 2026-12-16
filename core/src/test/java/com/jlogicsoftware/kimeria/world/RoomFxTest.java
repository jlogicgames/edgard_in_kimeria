package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.TwoPoolFx;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
