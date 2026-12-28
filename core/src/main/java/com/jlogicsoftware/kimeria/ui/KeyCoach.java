package com.jlogicsoftware.kimeria.ui;

/**
 * The keyboard and gamepad tutorial (#979, D282, D283 of the playtest follow-up): each control is named at the place where it is first used,
 * until its action is done, and long enough to be read. Pure state, no drawing and no libGDX; {@code Player} feeds it once a frame
 * ({@link #update}) and shows the key in the label above the hero, the channel of the lever's "W: ..." label. The touch tutorial
 * ({@link TouchCoach}) is the counterpart for a touch player and this one stays silent for them.
 *
 * <p>Four steps, authored by the {@code coach} property of a {@code Hint} zone in the map (the same property as D139; a value that
 * names a {@link Step} arms this coach, any other names a touch step):
 * <ul>
 * <li>{@link Step#MOVE}: from the first room's start, until the hero has walked {@value #WALKED_UNITS} px.</li>
 * <li>{@link Step#JUMP}: at the first obstacle that needs a jump, until the first jump.</li>
 * <li>{@link Step#THROW}: while the hero carries the stone, until the first throw.</li>
 * <li>{@link Step#SWORD}: before the first monster, until the first swing.</li>
 * </ul>
 * A step that has been shown stays on for at least {@value #MIN_SHOW_SECONDS} s, even if the action is done at once or the hero runs out of its
 * zone, so a player who rushes in can still read it; only the throw ends with the thing in hand (D333). The steps start again whenever a room starts, is retried or is entered again
 * ({@link #restart}): a player who forgot a key sees it again until the action is done. Nothing here allocates.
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

    /** A step stays on screen at least this long once it has been shown. */
    public static final float MIN_SHOW_SECONDS = 3f;

    private static final Step[] STEPS = Step.values();

    private int over;
    private boolean anchored, keyboardSeen;
    private float anchorX, holdLeft;
    private Step shown;

    /** A room starts, is retried or is entered again: every step is open again and nothing is on screen. */
    public void restart() { over = 0; anchored = false; holdLeft = 0f; shown = null; }

    /** One frame passes: the time a shown step is still held runs down. Call once a frame, however often {@link #update} is asked. */
    public void tick(float dt) { if (holdLeft > 0f) holdLeft = Math.max(0f, holdLeft - dt); }

    /** A key of the keyboard moved the hero or was pressed in play: from now on the keyboard is the device before any other input says otherwise. */
    public void keyboardSeen() { keyboardSeen = true; }

    /** True once the keyboard has been used in this game. */
    public boolean wasKeyboardSeen() { return keyboardSeen; }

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
            if (step != shown) { shown = step; holdLeft = MIN_SHOW_SECONDS; }
            return step;
        }
        // Nothing is armed now (the action is done or the hero has left the zone): the last step is held until it has been readable long enough.
        // The throw is not held once the hand is empty (D333): the label goes with the hero and would name a throw he cannot make.
        if (shown != null && holdLeft > 0f && (shown != Step.THROW || carrying)) return shown;
        shown = null;
        return null;
    }

    /** The bit a zone of {@code step} sets in the mask {@link #update} reads. */
    public static int zoneBit(Step step) { return step.bit(); }
}
