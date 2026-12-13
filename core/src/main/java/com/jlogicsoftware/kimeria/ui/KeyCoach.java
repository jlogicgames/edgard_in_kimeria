package com.jlogicsoftware.kimeria.ui;

/**
 * The keyboard and gamepad tutorial (#979, D282): each control is named once, at its first use, then never again. Pure state, no drawing
 * and no libGDX; {@code Player} feeds it once a frame ({@link #update}) and shows the key in the label above the hero, the channel of
 * the lever's "W: ..." label. The touch tutorial ({@link TouchCoach}) is the counterpart for a touch player and this one stays silent for them.
 *
 * <p>Four steps, authored by the {@code coach} property of a {@code Hint} zone in the map (the same property as D139; a value that
 * names a {@link Step} arms this coach, any other names a touch step):
 * <ul>
 * <li>{@link Step#MOVE}: from the first room's start, until the hero has walked {@value #WALKED_UNITS} px.</li>
 * <li>{@link Step#JUMP}: at the first obstacle that needs a jump, until the first jump.</li>
 * <li>{@link Step#THROW}: while the hero carries the stone, until the first throw.</li>
 * <li>{@link Step#SWORD}: before the first monster, until the first swing.</li>
 * </ul>
 * A step that has ended never returns in the same session (this object lives as long as the game does). The action ends a step
 * wherever it is done ({@link #done}), so a player who jumped long before the obstacle is not told how. Nothing here allocates.
 */
public final class KeyCoach {
    /** What the coach can show; {@link #property()} is the value of a Hint's {@code coach} property. */
    public enum Step {
        MOVE("key-move"), JUMP("key-jump"), THROW("key-throw"), SWORD("key-sword");

        private final String property;

        Step(String property) { this.property = property; }

        public String property() { return property; }

        /** The step a map value names, or null when the value is not one of this coach's (it may be a touch step). */
        public static Step find(String value) {
            for (Step step : values()) if (step.property.equals(value)) return step;
            return null;
        }

        int bit() { return 1 << ordinal(); }
    }

    /** Walked this far from where the first step began and it is over. */
    public static final float WALKED_UNITS = 24f;

    private static final Step[] STEPS = Step.values();

    private int over;
    private boolean anchored;
    private float anchorX;

    /** Records that the action of {@code step} was done, anywhere: the step has ended for the session. */
    public void done(Step step) { over |= step.bit(); }

    /** True when {@code step} has ended for the session. */
    public boolean over(Step step) { return (over & step.bit()) != 0; }

    /**
     * The step to show this frame, or null.
     *
     * @param zones    one bit per {@link Step} whose zone holds the hero ({@link #zoneBit})
     * @param heroX    the hero's x, in world units
     * @param carrying the hero carries something (the stone)
     */
    public Step update(int zones, float heroX, boolean carrying) {
        if ((zones & Step.MOVE.bit()) != 0 && !over(Step.MOVE)) {
            if (!anchored) { anchored = true; anchorX = heroX; }
            if (Math.abs(heroX - anchorX) >= WALKED_UNITS) done(Step.MOVE);
        }
        for (int i = 0; i < STEPS.length; i++) {
            Step step = STEPS[i];
            if ((zones & step.bit()) == 0 || over(step)) continue;
            if (step == Step.THROW && !carrying) continue;
            return step;
        }
        return null;
    }

    /** The bit a zone of {@code step} sets in the mask {@link #update} reads. */
    public static int zoneBit(Step step) { return step.bit(); }
}
