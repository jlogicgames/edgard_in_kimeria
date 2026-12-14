package com.jlogicsoftware.kimeria.testsupport;

import org.junit.jupiter.api.Tag;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a statistical or exhaustive sweep: a room passed from each of 1200 start delays, a wrong-answer sample, an
 * escape or imprecision share over several seeds. These take over 5 s each (measured, D285), so {@code :core:test}
 * leaves them out and {@code :core:sweepTest} (the nightly workflow, and {@code :core:check}) runs them. Put it on the
 * method, not the class, so the cheap checks of the same class stay on the pull request path.
 */
@Tag("sweep")
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD, ElementType.TYPE})
public @interface Sweep {
}
