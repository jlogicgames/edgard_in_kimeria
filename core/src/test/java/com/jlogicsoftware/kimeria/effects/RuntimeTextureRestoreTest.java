package com.jlogicsoftware.kimeria.effects;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D178: Android can drop the graphics context while the app is away. libGDX then uploads its managed textures again, so
 * the textures made at run time from a Pixmap must be managed; and a game built again in the same process must not reuse
 * textures of the context that is gone.
 */
class RuntimeTextureRestoreTest {
    private Application previousApp;
    private Graphics previousGraphics;
    private GL20 previousGl, previousGl20;
    private int uploads, deletes;

    @BeforeEach void setUp() {
        previousApp = Gdx.app; previousGraphics = Gdx.graphics; previousGl = Gdx.gl; previousGl20 = Gdx.gl20;
        GdxNativesLoader.load();
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> Application.ApplicationType.Android;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> null;
            });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> method.getReturnType() == boolean.class ? false : null);
        Gdx.gl = Gdx.gl20 = (GL20) Proxy.newProxyInstance(GL20.class.getClassLoader(), new Class<?>[]{GL20.class},
            (proxy, method, args) -> {
                if (method.getName().equals("glTexImage2D")) uploads++;
                if (method.getName().equals("glDeleteTexture")) deletes++;
                return method.getReturnType() == int.class ? 1 : method.getReturnType() == boolean.class ? false : null;
            });
        SoftDot.forget();
        FogNoise.forget();
        Shaders.forget();
    }

    @AfterEach void restore() {
        SoftDot.dispose();
        FogNoise.dispose();
        Shaders.dispose();
        Gdx.app = previousApp; Gdx.graphics = previousGraphics; Gdx.gl = previousGl; Gdx.gl20 = previousGl20;
    }

    @Test void aLostContextUploadsEveryRunTimeTextureAgain() {
        TextureRegion[] regions = {SoftDot.region(), SoftDot.glowRegion(), Shaders.whiteQuad()};
        for (TextureRegion region : regions) assertTrue(region.getTexture().isManaged());
        Texture noise = FogNoise.texture();
        assertTrue(noise.isManaged());
        uploads = 0;
        Texture.invalidateAllTextures(Gdx.app); // what the Android backend does on a new context
        assertEquals(regions.length + 1, uploads, "the three regions and the noise of the fog");
        assertSame(regions[0], SoftDot.region(), "the cached regions stay valid");
    }

    @Test void disposingARunTimeTextureTwiceDoesNothingTheSecondTime() {
        Texture dot = SoftDot.region().getTexture();
        dot.dispose();
        deletes = 0;
        assertDoesNotThrow(dot::dispose);
        assertEquals(0, deletes);
    }

    @Test void aForgottenCacheIsBuiltAnew() {
        TextureRegion dot = SoftDot.region(), glow = SoftDot.glowRegion(), white = Shaders.whiteQuad();
        Texture noise = FogNoise.texture();
        SoftDot.forget();
        FogNoise.forget();
        Shaders.forget();
        assertNotSame(dot.getTexture(), SoftDot.region().getTexture());
        assertNotSame(glow.getTexture(), SoftDot.glowRegion().getTexture());
        assertNotSame(white.getTexture(), Shaders.whiteQuad().getTexture());
        assertNotSame(noise, FogNoise.texture());
        noise.dispose();
        dot.getTexture().dispose();
        glow.getTexture().dispose();
        white.getTexture().dispose();
    }
}
