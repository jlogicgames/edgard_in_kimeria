package com.jlogicsoftware.kimeria.lwjgl3;

import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Window;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowAdapter;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3WindowListener;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.macosx.ObjCRuntime;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;

import static org.lwjgl.system.JNI.invokePPP;
import static org.lwjgl.system.JNI.invokePPPP;
import static org.lwjgl.system.JNI.invokePPPPP;
import static org.lwjgl.system.JNI.invokePPPV;
import static org.lwjgl.system.macosx.ObjCRuntime.objc_getClass;
import static org.lwjgl.system.macosx.ObjCRuntime.sel_getUid;

/**
 * The Dock icon of a macOS process that is not inside an {@code .app} (D187, #820). A bundle gets its icon from
 * {@code Info.plist} ({@code CFBundleIconFile}, the {@code .icns} that jpackage writes); a bare {@code java} started by
 * {@code ./gradlew run}, {@code runDev}, {@code java -jar} or the fat jar has none, so the Dock shows the generic
 * "exec" tile. {@code -Xdock:icon} did not help (measured on macOS, #820: it was on the command line and the Dock still
 * showed "exec"; it is an AWT option and the game never loads AWT). So the icon is set on {@code NSApplication} directly
 * through the Objective-C runtime that LWJGL already ships ({@code [NSApp setApplicationIconImage:]}), with no AWT and no
 * new dependency. Call it on the main thread once the first window exists: measured, a call before GLFW has started leaves
 * the Dock tile generic. Runs once at start: it allocates, which is fine outside {@code update} and {@code render}.
 */
public final class MacDockIcon {
    /** The 256 px shield of the desktop icon set, written by {@code tools/icon_sprites.py}. */
    public static final String RESOURCE = "icons/icon-256.png";

    private MacDockIcon() {
    }

    /** True on macOS in a process that has no bundle of its own: not a jpackage {@code .app}, which carries its {@code .icns}. */
    public static boolean needed() {
        return System.getProperty("os.name", "").toLowerCase().startsWith("mac") && System.getProperty("jpackage.app-path") == null;
    }

    /** A window listener that sets the icon once GLFW has opened the first window: earlier the Dock tile does not take it. */
    public static Lwjgl3WindowListener whenWindowCreated() {
        return new Lwjgl3WindowAdapter() {
            @Override
            public void created(Lwjgl3Window window) {
                setFromClasspath();
            }
        };
    }

    /** The same for PNG bytes the caller already has (the dev launcher, whose classpath carries no game resources). */
    public static Lwjgl3WindowListener whenWindowCreated(byte[] png) {
        return new Lwjgl3WindowAdapter() {
            @Override
            public void created(Lwjgl3Window window) {
                report(set(png));
            }
        };
    }

    private static void report(boolean done) {
        if (!done) {
            System.err.println("[dock-icon] the system refused the Dock icon image");
        }
    }

    /** Sets the Dock icon from the classpath resource {@link #RESOURCE} when this process needs it; never throws. */
    public static void setFromClasspath() {
        if (!needed()) {
            return;
        }
        try (InputStream in = MacDockIcon.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                System.err.println("[dock-icon] missing classpath resource " + RESOURCE);
                return;
            }
            report(set(in.readAllBytes()));
        } catch (IOException | RuntimeException | LinkageError e) {
            System.err.println("[dock-icon] could not set the Dock icon: " + e);
        }
    }

    /** Sets the Dock icon from PNG bytes; {@code false} if the system refused the image. */
    public static boolean set(byte[] png) {
        long send = ObjCRuntime.getLibrary().getFunctionAddress("objc_msgSend");
        long application = invokePPP(objc_getClass("NSApplication"), sel_getUid("sharedApplication"), send);
        long data;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer bytes = stack.malloc(png.length);
            bytes.put(png).flip();
            // dataWithBytes:length: copies the bytes, so the stack buffer may go.
            data = invokePPPPP(objc_getClass("NSData"), sel_getUid("dataWithBytes:length:"), MemoryUtil.memAddress(bytes), png.length, send);
        }
        long blank = invokePPP(objc_getClass("NSImage"), sel_getUid("alloc"), send);
        long image = invokePPPP(blank, sel_getUid("initWithData:"), data, send);
        if (application == 0L || data == 0L || image == 0L) {
            return false;
        }
        invokePPPV(application, sel_getUid("setApplicationIconImage:"), image, send);
        return true;
    }
}
