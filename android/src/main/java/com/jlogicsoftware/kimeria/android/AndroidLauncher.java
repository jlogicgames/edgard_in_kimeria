package com.jlogicsoftware.kimeria.android;

import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;
import com.jlogicsoftware.kimeria.DisplayControl;
import com.jlogicsoftware.kimeria.KimeriaGame;
import java.util.ArrayList;
import java.util.List;

/** The Android app (D178): always full screen and in landscape, with the screen kept on while it is in front. */
public class AndroidLauncher extends AndroidApplication {
    private final Screen screen = new Screen();
    private KimeriaGame game;
    private final Runnable leave = () -> game.pause(), comeBack = () -> game.resume();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
        config.useImmersiveMode = true;
        config.useWakelock = true; // keeps the screen on; a window flag, so no permission
        config.useAccelerometer = false;
        config.useCompass = false;
        screen.density = getResources().getDisplayMetrics().density;
        boolean debuggable = (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        game = new KimeriaGame(true, debuggable || KimeriaGame.TESTER_TOOLS, screen);
        initialize(game, config);
        // Caught, Back never closes the app: libGDX reports it as Keys.BACK, through the system's Back callback from
        // API 33 and through the key below that. An uncaught Esc of a hardware keyboard would come again as Back.
        Gdx.input.setCatchKey(Input.Keys.BACK, true);
        Gdx.input.setCatchKey(Input.Keys.ESCAPE, true);
        // The game polls its keys, but the Android backend marks a key "just pressed" only while a processor is set.
        Gdx.input.setInputProcessor(new InputAdapter());
        screen.surface = graphics.getView();
        ViewCompat.setOnApplyWindowInsetsListener(getWindow().getDecorView(), this::onInsets);
        hideSystemBars();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
        // D164: a window that loses focus while still visible (the notification shade, another app beside it) pauses too.
        postRunnable(hasFocus ? comeBack : leave);
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        screen.density = getResources().getDisplayMetrics().density; // before the resize this change may bring
        super.onConfigurationChanged(configuration);
    }

    /** Immersive sticky: an edge swipe shows the bars over the game for a moment. */
    private void hideSystemBars() {
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        bars.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        bars.hide(WindowInsetsCompat.Type.systemBars());
    }

    private WindowInsetsCompat onInsets(View view, WindowInsetsCompat insets) {
        Insets cutout = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
        screen.left = cutout.left;
        screen.top = cutout.top;
        screen.right = cutout.right;
        screen.bottom = cutout.bottom;
        return ViewCompat.onApplyWindowInsets(view, insets);
    }

    /** No windowed mode to offer. Written on the UI thread and read by the game's render thread. */
    private static final class Screen implements DisplayControl {
        private volatile float density = 1f;
        private volatile int left, top, right, bottom;
        /** The game's view, which fills the window: its pixels are the game's. */
        private View surface;

        @Override public boolean available() { return false; }
        @Override public boolean active() { return true; }
        @Override public void toggle() { }
        @Override public float pixelRatio() { return density; }
        @Override public int safeInsetLeft() { return left; }
        @Override public int safeInsetTop() { return top; }
        @Override public int safeInsetRight() { return right; }
        @Override public int safeInsetBottom() { return bottom; }

        /**
         * Keeps the system's Back edge swipe off the controls, so a thumb on them never pauses play. Android limits such
         * areas to 200 dp of an edge's height, but not while the navigation bar is hidden stickily, as it is here; the
         * swipe still works elsewhere on the edge and, with no rectangle given, on every screen outside a level.
         */
        @Override public void setTouchAreas(int[] rects, int count) {
            List<Rect> areas = new ArrayList<>(count);
            int at = 0;
            for (int i = 0; i < count; i++) areas.add(new Rect(rects[at++], rects[at++], rects[at++], rects[at++]));
            surface.post(() -> ViewCompat.setSystemGestureExclusionRects(surface, areas));
        }
    }
}
