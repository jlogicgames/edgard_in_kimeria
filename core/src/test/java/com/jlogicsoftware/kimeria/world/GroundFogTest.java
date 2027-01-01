package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.FogNoise;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.testsupport.StubGL20;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The fog of the Swamp as it is placed and moved (D353). What the shader draws is looked at, not tested here. */
class GroundFogTest {
    private static final float STEP = 1 / 60f, TOP = 8;
    private static final int BANKS = 3;
    /** Map px after which a reading repeats: the noise's 256 x 64 texels at 5 px, 3 px across and 1.5 px down. */
    private static final float BROAD_PERIOD = 1280, FINE_PERIOD = 768, RISE_PERIOD = 96;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final NoopBatch batch = new NoopBatch();
    private final Rectangle view = new Rectangle(0, TOP, 640, 360);
    private Application previousApp;

    @BeforeEach void setUp() {
        harness.setUp();
        previousApp = Gdx.app;
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.Desktop;
                case "hashCode" -> System.identityHashCode(proxy); // libGDX keys its managed textures by the application
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.gl = Gdx.gl20 = new StubGL20();
        Shaders.dispose();
        FogNoise.dispose();
    }

    @AfterEach void tearDown() {
        Shaders.dispose();
        FogNoise.dispose();
        Gdx.app = previousApp;
        harness.restoreGlobals();
    }

    private int quads(Level level) {
        batch.resetCounts();
        level.render(batch, view);
        return batch.croppedCount();
    }

    @Test void theSwampHasThreeLowBanksAndTheForestNone() {
        Level swamp = harness.roomOf("swamp-1", 0);
        int others = quads(swamp);
        Shaders.dispose();
        ((StubGL20) Gdx.gl).reject = "uScales"; // the fog's shader does not build: the room is drawn without it, and nothing fails
        assertEquals(BANKS, others - quads(swamp));
        assertTrue(harness.roomOf("forest-1", 0).worldMap().sceneryLayers.stream().noneMatch(l -> l.properties.containsKey("fogtop")));

        int rows = 0;
        float pace = 0;
        for (SceneryLayer layer : swamp.worldMap().sceneryLayers) {
            if (!layer.properties.containsKey("fogtop")) continue;
            rows += Integer.parseInt(layer.properties.get("fogheight"));
            float drift = Float.parseFloat(layer.properties.get("fogdrift"));
            assertTrue(drift > pace, layer.name + ": the nearer bank is the faster, and all go the way of the clouds");
            pace = drift;
        }
        assertTrue(rows <= view.height, "together the banks fill at most one screen: " + rows);
    }

    @Test void aStepOfTheCameraOrOfTheWrapMovesTheReadingByOnePixel() {
        float width = 1280;
        for (int first : new int[]{-5000, -1281, -1, 0, 1, 1279, 1280, 99999}) {
            float here = GroundFog.start(first, 3.25f, width), next = GroundFog.start(first + 1, 3.25f, width);
            assertTrue(here >= 0 && here < 1, "never grows: " + here);
            float step = (next - here + 1) % 1;
            assertEquals(1 / width, step, 1e-4f);
        }
        assertEquals(GroundFog.start(7, 0, width), GroundFog.start(7, width, width), 1e-6f, "a whole period on, the same picture");
    }

    /** The complaint behind D353: a fog that stands still. Its two readings part, so it also changes its shape. */
    @Test void theFogDriftsAndItsTwoReadingsPart() {
        GroundFog fog = new GroundFog(List.of(bank()));
        float[] before = starts(fog);
        for (int i = 0; i < 600; i++) fog.update(STEP); // 10 s at 3 px/s
        GroundFog.Bank bank = fog.bank(0);
        assertEquals(30, bank.broad, 0.05f);
        assertEquals(FINE_PERIOD - 15, bank.fine, 0.05f, "the other way, at half the pace");
        assertEquals(8, bank.rise, 0.05f);
        float[] after = starts(fog);
        assertEquals(1 - 30 / BROAD_PERIOD, part(after[0] - before[0]), 1e-4f, "drawn 30 px to the right, as the clouds go");
        assertEquals(15 / FINE_PERIOD, part(after[2] - before[2]), 1e-4f, "drawn 15 px to the left");
        assertEquals(8 / RISE_PERIOD, part(after[3] - before[3]), 1e-4f, "and 8 px up");
    }

    @Test void theWayOfTheFogStaysInItsPeriodHoweverLongIsPlayed() {
        GroundFog fog = new GroundFog(List.of(bank()));
        GroundFog.Bank bank = fog.bank(0);
        for (int i = 0; i < 200_000; i++) {
            fog.update(STEP);
            assertTrue(bank.broad >= 0 && bank.broad < BROAD_PERIOD && bank.fine >= 0 && bank.fine < FINE_PERIOD && bank.rise >= 0 && bank.rise < RISE_PERIOD,
                bank.broad + " " + bank.fine + " " + bank.rise);
        }
    }

    @Test void theBankLiesAtItsTopInTheMapAndCoversTheShake() {
        SceneryLayer layer = bank();
        layer.offsetY = -16;
        new GroundFog(List.of(layer)).render(batch, 0, 0, 24, view);
        assertEquals(1, batch.croppedCount());
        assertEquals(24 + 150 + 16, batch.lastCroppedY(), 0.001f, "fogtop is a place in the map: the layer's own offset, in baseY already, is taken out");
        assertTrue(batch.lastCroppedWidth() >= view.width + 2 * 5, "covers the view and the camera's shake");
    }

    private float[] starts(GroundFog fog) {
        fog.render(batch, 0, 0, 0, view);
        return ((StubGL20) Gdx.gl).uniformArray("uOffsets", "uOffsets").clone();
    }

    private static float part(float value) { return (value % 1 + 1) % 1; }

    @Test void aBankWithoutOneOfItsNumbersFailsTheLoad() {
        for (String key : new String[]{"fogheight", "fogalpha", "fogdrift", "fogcolor"}) {
            SceneryLayer layer = bank();
            layer.properties.remove(key);
            assertTrue(assertThrows(IllegalArgumentException.class, () -> new GroundFog(List.of(layer))).getMessage().contains(key));
        }
        SceneryLayer misspelt = bank();
        misspelt.properties.put("fogdrift", "slow");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> new GroundFog(List.of(misspelt))).getMessage().contains("fogdrift"));
        SceneryLayer layer = bank();
        layer.properties.put("fogalpha", "1.5");
        assertThrows(IllegalArgumentException.class, () -> new GroundFog(List.of(layer)));
    }

    private static SceneryLayer bank() {
        SceneryLayer layer = new SceneryLayer();
        layer.name = "bank";
        layer.properties.putAll(java.util.Map.of("fogtop", "150", "fogheight", "90", "fogalpha", "0.5", "fogdrift", "3", "fogcolor", "#ff2b4632"));
        return layer;
    }
}
