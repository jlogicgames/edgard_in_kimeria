package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.Sweep;
import org.junit.jupiter.api.Test;

import java.io.IOException;

/** {@link FreshLevelTraces} of forest-1. */
class Forest1FreshTracesTest extends FreshLevelTraces {
    Forest1FreshTracesTest() { super("forest-1"); }

    @Sweep
    @Test void everyRunOnAFreshLevelEqualsTheRecord() throws IOException { compareWithTheRecord(); }
}
