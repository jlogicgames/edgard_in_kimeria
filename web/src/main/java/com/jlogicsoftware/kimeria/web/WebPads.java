package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.controllers.Controllers;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSObject;

/**
 * Starts the web gamepad support with no pad in sight, so a pad that is already connected cannot crash the start.
 *
 * <p>{@code TeavmControllers} (gdx-controllers-web, unchanged up to 1.7.1) connects the pads it finds inside its own
 * constructor, and {@code TeavmController} asks for {@code TeavmControllers.getInstance()} there, which is still null: with
 * a pad already visible to the page the game stopped on the loading screen. Its poll, one frame later, connects the
 * same pad safely.
 */
final class WebPads {
    private WebPads() { }

    /**
     * Call first in the game's {@code create()}, before anything touches {@link Controllers}. Not earlier: the backend drops
     * every posted runnable just before that {@code create()}, and the pads' event queue is one (the pad would stay dead).
     */
    static void start() {
        JSObject real = hideGamepads();
        try {
            Controllers.getControllers();
        } finally {
            showGamepads(real);
        }
    }

    /** Null when there is nothing to hide (no Gamepad API). The own property is what a page script may have put over the browser's. */
    @JSBody(script = "try {"
        + "if (!navigator.getGamepads) return null;"
        + "var own = Object.getOwnPropertyDescriptor(navigator, 'getGamepads');"
        + "navigator.getGamepads = function () { return []; };"
        + "return {own: own};"
        + "} catch (e) { return null; }")
    private static native JSObject hideGamepads();

    @JSBody(params = "real", script = "if (!real) return;"
        + "if (real.own) Object.defineProperty(navigator, 'getGamepads', real.own);"
        + "else delete navigator.getGamepads;")
    private static native void showGamepads(JSObject real);
}
