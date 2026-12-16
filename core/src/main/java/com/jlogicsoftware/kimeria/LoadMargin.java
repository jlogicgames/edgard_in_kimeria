package com.jlogicsoftware.kimeria;

/**
 * The margin of the load checks that add up times (#977). The desktop rounds a float sum after every step and the web build (TeaVM) never
 * does, so a period that is exactly long enough (1.2 + 0.8 + 0.8 = 2.8) came out 0.00000012 s short in the browser and the level did not
 * load there. {@code BrowserArithmeticTest} loads every level and tries these limits with the browser's arithmetic.
 */
public final class LoadMargin {
    /**
     * Far above the rounding of a sum (a float under 16 s is off by at most 0.0000005 s, and a check adds at most five), far
     * below the 0.01 s steps a map is written in.
     */
    public static final float SECONDS = 0.00001f;

    private LoadMargin() { }

    /** True when {@code seconds} is less than the sum {@code needed} by more than rounding can make. */
    public static boolean shorter(float seconds, float needed) { return seconds < needed - SECONDS; }
}
