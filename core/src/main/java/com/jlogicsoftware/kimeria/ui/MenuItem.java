package com.jlogicsoftware.kimeria.ui;

import java.util.function.Supplier;
import java.util.function.BooleanSupplier;

/** One button in a {@link Menu}. */
public class MenuItem {
    public final Supplier<String> label;
    public final Runnable action;
    public final BooleanSupplier visible;
    /** True while the row carries the "new" mark (a small dot, no text; #777, D199): something behind it has not been seen yet. */
    public final BooleanSupplier mark;

    public MenuItem(Supplier<String> label, Runnable action) {
        this(label, action, () -> true);
    }

    public MenuItem(Supplier<String> label, Runnable action, BooleanSupplier visible) {
        this(label, action, visible, () -> false);
    }

    public MenuItem(Supplier<String> label, Runnable action, BooleanSupplier visible, BooleanSupplier mark) {
        this.label = label;
        this.action = action;
        this.visible = visible;
        this.mark = mark;
    }

    public MenuItem(String label, Runnable action) {
        this(() -> label, action);
    }
}
