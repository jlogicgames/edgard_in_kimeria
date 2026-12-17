package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/** {@link FreshLevelTraces} of forest-4. */
class Forest4FreshTracesTest extends FreshLevelTraces {
    Forest4FreshTracesTest() { super("forest-4"); }

    @Sweep
    @Test void everyRunOnAFreshLevelEqualsTheRecord() throws IOException { compareWithTheRecord(); }
}
