package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.world.RoomTraces.Room;
import com.jlogicsoftware.kimeria.world.RoomTraces.Trace;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sweep of {@link RoomTracesTest} over fresh levels, for one level (#977): every run of every room, on a level built for that run alone, equals the record,
 * which was made on a reused level, so a reset leaves nothing behind. One subclass per level, so the nightly slices can share the levels out.
 */
abstract class FreshLevelTraces {
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private final RoomTraces traces = new RoomTraces(harness);
    /** The level this class sweeps; {@link RoomTracesTest} reads it. */
    final String level;

    FreshLevelTraces(String level) { this.level = level; }

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    final void compareWithTheRecord() throws IOException {
        Map<String, List<Trace>> record = RoomTracesTest.read();
        List<String> failures = new ArrayList<>();
        int rooms = 0;
        for (Room room : traces.rooms()) {
            if (!room.map().equals(level)) continue;
            rooms++;
            for (int run = 0; run < RoomTraces.RUNS; run++) {
                String why = RoomTracesTest.firstDifference(record.get(room.name()).get(run), traces.recordFresh(room, run));
                if (why != null && failures.size() < RoomTracesTest.MAX_LISTED) failures.add("room " + room.name() + ", run " + run + " (seed " + traces.seed(room.name(), run) + "): " + why);
            }
        }
        assertTrue(rooms > 0, level + " has no room");
        assertTrue(failures.isEmpty(), "a fresh level differs from the record:\n" + String.join("\n", failures));
    }
}
