package com.jlogicsoftware.kimeria.web;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The two places a JVM cannot run, since they start the browser: the launcher and the application's {@code getPreferences}. Read off
 * their compiled classes that the game starts in {@link KimeriaWebApplication} and that it asks {@link BrowserStores} (#977).
 */
class WebWiringTest {
    private static final String PACKAGE = "com/jlogicsoftware/kimeria/web/";
    private static final String BACKEND = "com/github/xpenatan/gdx/teavm/backends/web/";

    @Test void theLauncherStartsOurApplication() throws IOException {
        List<String> used = instructions(WebLauncher.class, "launch");
        assertTrue(used.contains("new " + PACKAGE + "KimeriaWebApplication"), "WebLauncher does not start KimeriaWebApplication");
        assertFalse(used.contains("new " + BACKEND + "WebApplication"), "WebLauncher starts the backend's application, whose preferences keep removed values");
        assertFalse(used.contains("set storagePrefix"), "another storage prefix hides every player's save");
    }

    @Test void theApplicationHandsOutOurStores() throws IOException {
        assertEquals(List.of(
            "new " + PACKAGE + "BrowserStores",
            "call org/teavm/jso/browser/Storage.getLocalStorage",
            "call " + PACKAGE + "BrowserStores.<init>",
            "call " + PACKAGE + "BrowserStores.open"), instructions(KimeriaWebApplication.class, "getPreferences"));
    }

    /** The allocations, calls, field writes, string constants and joins of the method {@code name}, in order. */
    private static List<String> instructions(Class<?> type, String name) throws IOException {
        List<String> used = new ArrayList<>();
        try (InputStream bytes = type.getResourceAsStream(type.getSimpleName() + ".class")) {
            new ClassReader(bytes).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override public MethodVisitor visitMethod(int access, String method, String descriptor, String signature, String[] thrown) {
                    if (!method.equals(name)) return null;
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override public void visitTypeInsn(int opcode, String of) { if (opcode == Opcodes.NEW) used.add("new " + of); }
                        @Override public void visitMethodInsn(int opcode, String owner, String called, String of, boolean onInterface) { used.add("call " + owner + "." + called); }
                        @Override public void visitFieldInsn(int opcode, String owner, String field, String of) { if (opcode == Opcodes.PUTFIELD && "storagePrefix".equals(field)) used.add("set " + field); }
                        @Override public void visitInvokeDynamicInsn(String built, String of, Handle by, Object... with) { used.add("built " + built); } // a joined string
                        @Override public void visitLdcInsn(Object value) { if (value instanceof String) used.add("text " + value); }
                    };
                }
            }, 0);
        }
        assertFalse(used.isEmpty(), "no method " + name + " in " + type.getSimpleName());
        return used;
    }
}
