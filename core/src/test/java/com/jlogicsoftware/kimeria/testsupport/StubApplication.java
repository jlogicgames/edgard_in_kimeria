package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.Application;

import java.lang.reflect.Proxy;

/**
 * An {@code Application} that knows its type and answers null to the rest of the interface. libGDX keeps its managed textures in a map
 * keyed by {@code Gdx.app}, so the stub must be a sound map key: a bare proxy answers {@code hashCode} with null, and the first
 * {@code Texture} built while it is set throws.
 */
public final class StubApplication {
    private StubApplication() {}

    public static Application of(Application.ApplicationType type) {
        return (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getType" -> type;
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "StubApplication " + type;
                default -> null;
            });
    }
}
