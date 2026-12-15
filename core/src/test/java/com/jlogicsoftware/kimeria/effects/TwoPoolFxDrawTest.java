package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What {@code TwoPoolFx.render} puts on the screen and what {@code clear} drops (#977): the recording of the spawns sees neither. The soft pool
 * is drawn with the soft dot, then the hard pool on top with the white quad, each alone when the other is empty; the fireball also tries its
 * rings; a cleared boss effect has no pops left to go off.
 */
class TwoPoolFxDrawTest {
    private Application previousApp;
    private Graphics previousGraphics;
    private GL20 previousGl, previousGl20;
    private final List<String> errors = new ArrayList<>();

    @BeforeEach void setUp() {
        previousApp = Gdx.app; previousGraphics = Gdx.graphics; previousGl = Gdx.gl; previousGl20 = Gdx.gl20;
        GdxNativesLoader.load();
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class}, (proxy, method, args) -> switch (method.getName()) {
            case "getType" -> Application.ApplicationType.HeadlessDesktop;
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            case "error" -> { errors.add(String.valueOf(args[1])); yield null; }
            default -> null;
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class}, (proxy, method, args) -> method.getReturnType() == boolean.class ? false : null);
        Gdx.gl = Gdx.gl20 = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[]{GL20.class}, (proxy, method, args) -> method.getReturnType() == int.class ? 1 : method.getReturnType() == boolean.class ? false : null);
        Shaders.dispose();
        SoftDot.dispose();
    }

    @AfterEach void tearDown() {
        Shaders.dispose();
        SoftDot.dispose();
        Gdx.app = previousApp; Gdx.graphics = previousGraphics; Gdx.gl = previousGl; Gdx.gl20 = previousGl20;
    }

    /** The region of every region draw, in order; a texture draw (the dome) is none of these. */
    private static Batch recording(List<TextureRegion> regions) {
        return (Batch) Proxy.newProxyInstance(TwoPoolFxDrawTest.class.getClassLoader(), new Class<?>[]{Batch.class}, (proxy, method, args) -> {
            if (method.getName().equals("draw") && args[0] instanceof TextureRegion region) regions.add(region);
            return null;
        });
    }

    private static int last(List<TextureRegion> regions, TextureRegion region) { return regions.lastIndexOf(region); }

    @Test void bothPoolsAreDrawnTheSoftOneUnderTheHardOne() {
        BeetleFx fx = new BeetleFx(1);
        fx.soft().spawn(KimeriaParticleSystem.KIND_SMOKE, 10, 10, 10, 0, 1, 8, 1, 1, 1);
        fx.hard().spawn(KimeriaParticleSystem.KIND_GRIT, 10, 10, 10, 20, 1, 2, 1, 1, 1);
        List<TextureRegion> drawn = new ArrayList<>();
        fx.render(recording(drawn));
        TextureRegion dot = SoftDot.region(), quad = Shaders.whiteQuad();
        assertTrue(drawn.contains(dot), "the soft pool is drawn with the soft dot");
        assertTrue(drawn.contains(quad), "the hard pool is drawn with the white quad");
        assertTrue(last(drawn, dot) < drawn.indexOf(quad), "the hard pool on top of the soft one");
        assertFalse(drawn.stream().anyMatch(r -> r != dot && r != quad), "no other region");
    }

    @Test void eachPoolIsDrawnWhenTheOtherIsEmpty() {
        BeetleFx hardOnly = new BeetleFx(1);
        hardOnly.hard().spawn(KimeriaParticleSystem.KIND_GRIT, 10, 10, 10, 20, 1, 2, 1, 1, 1);
        List<TextureRegion> drawn = new ArrayList<>();
        hardOnly.render(recording(drawn));
        assertFalse(drawn.isEmpty(), "the hard pool alone is drawn");
        assertEquals(Shaders.whiteQuad(), drawn.get(0));
        BeetleFx softOnly = new BeetleFx(1);
        softOnly.soft().spawn(KimeriaParticleSystem.KIND_SMOKE, 10, 10, 10, 0, 1, 8, 1, 1, 1);
        drawn.clear();
        softOnly.render(recording(drawn));
        assertFalse(drawn.isEmpty(), "the soft pool alone is drawn");
        assertEquals(SoftDot.region(), drawn.get(0));
    }

    @Test void anEmptyEffectDrawsNothing() {
        List<TextureRegion> drawn = new ArrayList<>();
        new BeetleFx(1).render(recording(drawn));
        assertTrue(drawn.isEmpty());
    }

    @Test void theFireballDrawsItsRingsAfterThePools() {
        FireballFx fx = new FireballFx(1);
        fx.hit(100, 100, 1);
        assertEquals(1, fx.ringCount());
        errors.clear();
        fx.render(recording(new ArrayList<>()));
        assertTrue(errors.stream().anyMatch(e -> e.contains("shockwave.frag")), "the ring is tried: with no shader to build here it is reported once, not drawn");
        errors.clear();
        FireballFx none = new FireballFx(1);
        none.render(recording(new ArrayList<>()));
        assertTrue(errors.isEmpty(), "no ring, no attempt");
    }

    @Test void clearDropsBothPoolsAndTheFireballRings() {
        FireballFx fx = new FireballFx(1);
        fx.hit(100, 100, 1);
        fx.update(0.01f);
        assertTrue(fx.soft().count() + fx.hard().count() > 0 && fx.ringCount() > 0);
        fx.clear();
        assertEquals(0, fx.soft().count());
        assertEquals(0, fx.hard().count());
        assertEquals(0, fx.ringCount());
    }

    @Test void clearDropsTheBossPopsThatHaveNotGoneOff() {
        BossFx fx = new BossFx(1);
        fx.stompBlast(200, 150, 200, 40, 40);
        fx.clear();
        for (int f = 0; f < 120; f++) {
            fx.update(1f / 60f);
            assertEquals(0, fx.soft().count() + fx.hard().count(), "nothing goes off after a clear, frame " + f);
        }
    }
}
