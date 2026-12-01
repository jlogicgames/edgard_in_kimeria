package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

/** D178: a game created again drops cached graphics objects on Android only; elsewhere they are live and stay. */
class KimeriaGameLostGraphicsTest {
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }

    @AfterEach void restore() {
        SoftDot.dispose();
        Shaders.dispose();
        harness.restoreGlobals();
    }

    private static void runningOn(Application.ApplicationType type) {
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> type;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                default -> null;
            });
    }

    @Test void onlyAndroidForgetsTheCaches() {
        for (Application.ApplicationType type : Application.ApplicationType.values()) {
            runningOn(type);
            TextureRegion dot = SoftDot.region(), white = Shaders.whiteQuad();
            KimeriaGame.forgetLostGraphics();
            boolean forgotten = type == Application.ApplicationType.Android;
            assertEquals(!forgotten, dot == SoftDot.region(), "dot on " + type);
            assertEquals(!forgotten, white == Shaders.whiteQuad(), "white pixel on " + type);
            if (forgotten) { dot.getTexture().dispose(); white.getTexture().dispose(); }
            SoftDot.dispose();
            Shaders.dispose();
        }
    }
}
