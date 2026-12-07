package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.utils.GdxNativesLoader;

/**
 * Run once by Gradle before the parallel test JVMs start: libGDX unpacks its native library into one file under
 * {@code java.io.tmpdir} and writes it in place, so on a machine that has never done it (a fresh CI runner) one JVM
 * could rewrite the file while another loads it.
 */
public final class UnpackNatives {
    private UnpackNatives() { }

    public static void main(String[] args) { GdxNativesLoader.load(); }
}
