package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/** {@link FreshLevelTraces} of forest-3. */
class Forest3FreshTracesTest extends FreshLevelTraces {
    Forest3FreshTracesTest() { super("forest-3"); }

    @Sweep
    @Test void everyRunOnAFreshLevelEqualsTheRecord() throws IOException { compareWithTheRecord(); }
}
