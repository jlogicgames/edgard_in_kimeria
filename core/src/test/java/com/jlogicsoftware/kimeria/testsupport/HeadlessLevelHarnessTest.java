package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Gdx;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The harness leaves the JVM's globals as it found them: the classes of one Gradle fork share them, in an order nobody picks. */
class HeadlessLevelHarnessTest {
    private static Object[] globals() { return new Object[]{Gdx.app, Gdx.graphics, Gdx.input, Gdx.files, Gdx.gl, Gdx.gl20}; }

    @Test void aSecondSetUpStillRestoresTheGlobalsFromBeforeTheFirst() {
        Object[] before = globals();
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        harness.setUp();
        try { harness.setUp(); } finally { harness.restoreGlobals(); }
        assertArrayEquals(before, globals());
    }

    @Test void theStubApplicationIsASoundMapKey() {
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        harness.setUp();
        try {
            var map = new java.util.HashMap<Object, String>();
            map.put(Gdx.app, "textures");
            assertEquals("textures", map.get(Gdx.app));
            assertNotNull(Gdx.app.toString());
        } finally { harness.restoreGlobals(); }
    }
}
