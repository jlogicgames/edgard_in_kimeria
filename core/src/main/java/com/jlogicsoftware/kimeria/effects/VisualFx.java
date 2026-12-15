package com.jlogicsoftware.kimeria.effects;

/**
 * The switch for the purely ambient effects (the exit portals' particles, the falling leaves, the fireflies, the wind glints):
 * on in the game, always. Only the headless gameplay tests turn it off ({@code testsupport.HeadlessLevelHarness.setUp}), so a
 * room sweep does not simulate thousands of particles nobody reads. No gameplay state hangs on what it skips: the portals still
 * grow on their own clock, and every skipped effect draws from its own seeded generator, except {@code Firefly}, which uses the shared {@code MathUtils.random}. Only {@code Firefly} uses it in core/src/main, so skipping it changes no gameplay; a gameplay system must never take the global generator. A test
 * that asserts on an effect turns it back on with {@code harness.visualEffects(true)}.
 */
public final class VisualFx {
    /** Read each frame by the effects it silences; written only by test set-up. */
    public static boolean enabled = true;

    private VisualFx() {}
}
