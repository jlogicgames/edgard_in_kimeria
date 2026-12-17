package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/** {@link FreshLevelTraces} of forest-2. */
class Forest2FreshTracesTest extends FreshLevelTraces {
    Forest2FreshTracesTest() { super("forest-2"); }

    @Sweep
    @Test void everyRunOnAFreshLevelEqualsTheRecord() throws IOException { compareWithTheRecord(); }
}
