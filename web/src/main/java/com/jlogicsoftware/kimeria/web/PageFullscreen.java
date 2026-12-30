package com.jlogicsoftware.kimeria.web;

import com.jlogicsoftware.kimeria.DisplayControl;
import org.teavm.jso.JSBody;
import org.teavm.jso.JSFunctor;
import org.teavm.jso.JSObject;
import org.teavm.jso.browser.Window;
import org.teavm.jso.dom.events.Event;
import org.teavm.jso.dom.events.EventListener;

/**
 * The browser's Fullscreen API on the whole page; absent on iPhone Safari, where {@link #available()} is false. A browser
 * takes Esc in full screen for itself (#1250). Where the Keyboard Lock API exists (Chrome, Edge) the page asks for that key,
 * so the press reaches the game and full screen stays; elsewhere, or when the lock is refused, a full screen that ends
 * without {@link #toggle()} is reported once by {@link #takeEscape()}.
 */
final class PageFullscreen implements DisplayControl {
    private final EscapeWatch watch = new EscapeWatch();
    private boolean was, escapeHeld;

    PageFullscreen() { listen(); }

    @Override public boolean available() { return fullscreenAvailable(); }
    @Override public boolean active() { return fullscreenActive(); }
    @Override public void toggle() {
        if (fullscreenActive()) {
            watch.ask(true);
            leaveFullscreen(() -> watch.ask(false));
        } else enterFullscreen();
    }
    @Override public boolean takeEscape() { return watch.take(); }
    @Override public boolean takeHeldEnd() { return watch.takeHeldEnd(); }
    @Override public boolean holdsEscape() { return escapeHeld; }
    @Override public float pixelRatio() { return (float) Math.max(1, devicePixelRatio()); }

    /** In capture on the window, before the backend: a keydown the watch refuses never reaches the game. */
    private void listen() {
        Window window = Window.current();
        window.addEventListener("keydown", (EventListener<Event>) event -> {
            if (isEscape(event) && !watch.keyDown(now(), isRepeat(event))) swallow(event);
        }, true);
        window.addEventListener("keyup", (EventListener<Event>) event -> { if (isEscape(event)) watch.keyUp(); }, true);
        window.addEventListener("blur", (EventListener<Event>) event -> watch.blur());
        EventListener<Event> change = event -> changed();
        window.getDocument().addEventListener("fullscreenchange", change);
        window.getDocument().addEventListener("webkitfullscreenchange", change);
    }

    /** A browser may send both the plain and the prefixed event for one change. */
    private void changed() {
        boolean on = fullscreenActive();
        if (on == was) return;
        was = on;
        boolean locked = escapeHeld;
        escapeHeld = false;
        if (on) lockEscape(() -> escapeHeld = was); else unlockEscape(); // granted later, and perhaps after full screen has ended
        if (on) watch.entered(); else watch.left(now(), present(), locked);
    }

    @JSBody(params = "event", script = "return event.key === 'Escape' || event.keyCode === 27;")
    private static native boolean isEscape(Event event);

    @JSBody(params = "event", script = "return !!event.repeat;")
    private static native boolean isRepeat(Event event);

    @JSBody(params = "event", script = "event.stopImmediatePropagation(); event.preventDefault();")
    private static native void swallow(Event event);

    @JSBody(script = "return performance.now();")
    private static native double now();

    @JSBody(script = "return document.visibilityState === 'visible' && document.hasFocus();")
    private static native boolean present();

    /** Refused or missing, Esc stays the browser's and the end of full screen stands for it. */
    @JSBody(params = "granted", script = "try { var k = navigator.keyboard;"
        + "if (k && k.lock) k.lock(['Escape']).then(function () { granted(); }, function () {});"
        + "} catch (e) {}")
    private static native void lockEscape(Answer granted);

    @JSBody(script = "try { var k = navigator.keyboard; if (k && k.unlock) k.unlock(); } catch (e) {}")
    private static native void unlockEscape();

    /** The same ratio the backend sizes the canvas with ({@code devicePixelRatio || 1}). */
    @JSBody(script = "return window.devicePixelRatio || 1;")
    private static native double devicePixelRatio();

    @JSBody(script = "var d = document, e = d.documentElement;"
        + "return !!((d.fullscreenEnabled && e.requestFullscreen) || (d.webkitFullscreenEnabled && e.webkitRequestFullscreen));")
    private static native boolean fullscreenAvailable();

    @JSBody(script = "var d = document; return !!(d.fullscreenElement || d.webkitFullscreenElement);")
    private static native boolean fullscreenActive();

    @JSFunctor
    private interface Answer extends JSObject { void run(); }

    @JSBody(params = "refused", script = "var d = document, r = (d.exitFullscreen || d.webkitExitFullscreen).call(d);"
        + "if (r && r.catch) r.catch(function () { refused(); });")
    private static native void leaveFullscreen(Answer refused);

    @JSBody(script = "var e = document.documentElement, r = (e.requestFullscreen || e.webkitRequestFullscreen).call(e);"
        + "if (r && r.catch) r.catch(function () {});")
    private static native void enterFullscreen();
}
