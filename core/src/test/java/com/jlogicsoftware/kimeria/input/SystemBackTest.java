package com.jlogicsoftware.kimeria.input;

import com.badlogic.gdx.Input;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

/** The system's Back as one press (D178): the key's fresh press, dropped while it is the pad's own B. */
class SystemBackTest {
    private boolean justPressed;
    private final Input input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class},
        (proxy, method, args) -> method.getName().equals("isKeyJustPressed") ? justPressed && (int) args[0] == Input.Keys.BACK : null);

    @Test void onlyTheFreshPressCounts() {
        SystemBack back = new SystemBack();
        back.update(1 / 60f, false);
        assertFalse(back.pressed(input));
        justPressed = true;
        assertTrue(back.pressed(input), "the first frame of a run is not mistaken for a pad press");
    }

    /** A browser that ends full screen on Esc keeps the key (#1250). */
    @Test void aPressTheHostTookCountsForOneFrame() {
        SystemBack back = new SystemBack();
        back.update(1 / 60f, false);
        back.press();
        assertTrue(back.pressed(input));
        back.update(1 / 60f, false);
        assertFalse(back.pressed(input), "one press, one frame");
    }

    @Test void aBackDuringOrRightAfterThePadsBIsThatPress() {
        SystemBack back = new SystemBack();
        justPressed = true;
        back.update(1 / 60f, true);
        assertFalse(back.pressed(input), "B is down");
        back.update(SystemBack.SAME_PRESS_SECONDS / 2, false);
        assertFalse(back.pressed(input), "just released");
        back.update(SystemBack.SAME_PRESS_SECONDS / 2, false);
        assertTrue(back.pressed(input), "long enough after");
    }
}
