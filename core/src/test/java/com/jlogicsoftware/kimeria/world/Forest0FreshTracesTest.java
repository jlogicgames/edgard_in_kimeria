package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/** {@link FreshLevelTraces} of forest-0. */
class Forest0FreshTracesTest extends FreshLevelTraces {
    Forest0FreshTracesTest() { super("forest-0"); }

    @Sweep
    @Test void everyRunOnAFreshLevelEqualsTheRecord() throws IOException { compareWithTheRecord(); }
}
