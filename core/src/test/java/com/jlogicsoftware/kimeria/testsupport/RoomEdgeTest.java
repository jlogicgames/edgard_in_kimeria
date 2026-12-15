package com.jlogicsoftware.kimeria.testsupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.badlogic.gdx.Gdx;
import com.jlogicsoftware.kimeria.effects.VisualFx;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Reading a room's edge in the middle of a test must leave the globals the harness touches as the test had them (#977). */
class RoomEdgeTest {
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    @Test void readingAnEdgeKeepsTheVisualEffectsFlagAndTheGdxStubs() {
        for (boolean fx : new boolean[]{false, true}) {
            VisualFx.enabled = fx;
            Object app = Gdx.app, graphics = Gdx.graphics, input = Gdx.input, files = Gdx.files, gl = Gdx.gl, gl20 = Gdx.gl20;
            RoomEdge.walk("forest-1");
            assertEquals(fx, VisualFx.enabled, "VisualFx.enabled");
            assertSame(app, Gdx.app); assertSame(graphics, Gdx.graphics); assertSame(input, Gdx.input);
            assertSame(files, Gdx.files); assertSame(gl, Gdx.gl); assertSame(gl20, Gdx.gl20);
        }
    }

    @Test void aWalkThatThrowsKeepsThemToo() {
        VisualFx.enabled = false;
        Object app = Gdx.app, gl = Gdx.gl;
        assertThrows(RuntimeException.class, () -> RoomEdge.walk("no-such-map"));
        assertEquals(false, VisualFx.enabled);
        assertSame(app, Gdx.app); assertSame(gl, Gdx.gl);
    }
}
