package com.jlogicsoftware.kimeria.entity.items;

/**
 * An {@link Actionable} that a wave of light reaches a moment after its lever was pulled (D332). The pull is done at once: {@link #command} turns the state the
 * lever shows and a room remembers. The thing itself goes on as it was until {@link #begin}, when the light has come.
 */
public interface LeverDriven extends Actionable {
    void command();

    /** Obeys the last {@link #command}; false when there is nothing to change, as after two pulls within one wave. */
    boolean begin();

    /** True while it is on its way. */
    boolean moving();

    /** A pull with no light between: for what is moved without a lever. */
    @Override default void performAction() {
        command();
        begin();
    }
}
