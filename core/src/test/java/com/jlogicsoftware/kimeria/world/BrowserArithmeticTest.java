package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.testsupport.BrowserFloats;
import java.util.List;
import java.util.function.Function;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * No level may be broken on the web alone (#977). TeaVM computes a float as a double, so a load check can pass on the desktop and
 * refuse the same map in the browser: from 2026-12-11 forest-2 and from 2026-12-14 forest-4 did not open there, while every test was green. Here
 * every shipped level is loaded and every room built with the browser's arithmetic ({@link BrowserFloats}), in a few seconds and without a browser.
 */
class BrowserArithmeticTest {
    static List<String> levels() { return KimeriaGame.levelNames(); }

    @SuppressWarnings("unchecked")
    private static List<String> inBrowser(String question) throws ReflectiveOperationException {
        return ((Function<String, List<String>>) new BrowserFloats().loadClass(BrowserProbe.class.getName()).getConstructor().newInstance()).apply(question);
    }

    /** The loader itself: the sum that broke forest-2 fits on the desktop and does not in the browser, or the tests below prove nothing. */
    @Test void theBrowserNeverRoundsASum() throws ReflectiveOperationException {
        assertEquals(List.of("true"), new BrowserProbe().apply(BrowserProbe.SUM));
        assertEquals(List.of("false"), inBrowser(BrowserProbe.SUM));
    }

    @ParameterizedTest @MethodSource("levels") void everyRoomLoadsInTheBrowser(String level) throws ReflectiveOperationException {
        List<String> rooms = new BrowserProbe().apply(level);
        assertEquals(rooms.size(), rooms.stream().distinct().count(), "a room was not entered: " + rooms);
        assertEquals(rooms, inBrowser(level));
    }

    /** A period that is exactly long enough passes and one 0.01 s shorter fails, on the desktop and in the browser alike. */
    @Test void theShortestPeriodsPassOnBoth() throws ReflectiveOperationException {
        assertEquals(List.of(), new BrowserProbe().apply(BrowserProbe.LIMITS));
        assertEquals(List.of(), inBrowser(BrowserProbe.LIMITS));
    }
}
