package com.jlogicsoftware.kimeria;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Where the harmless honey fungi stand (#1182, D314): one or two in every open forest room but the ones named in {@link #WITHOUT} (and
 * in docs/TRAPS.md, "Placed"), none in a cave or a den, and none whose zone lies over the pocket where a card's room shows something new.
 */
class HarmlessFungiTest {
    private static final Set<String> WITHOUT = Set.of("forest-0-platform", "forest-1-escalators", "forest-1-lever",
        "forest-entry", "forest-fissure", "forest-canopy", "forest-sieve", "forest-tumble", "forest-ruts", "forest-thicket", "forest-watch", "forest-boss");
    private static final Pattern ROOM = Pattern.compile("(?m)^room (\\S+)"), FUNGUS = Pattern.compile("type=\"HoneyFungus\" x=\"([-\\d.]+)\""),
        POCKET = Pattern.compile("pocket at x (\\d+)");
    /** {@code FungusTrap.DEFAULT_ZONE}, the footprint's width and half a hero body. */
    private static final int ZONE = 64, WIDE = 24, BODY = 16;

    @Test void oneOrTwoInEveryOpenRoomButTheNamedOnesNoneInACaveAndNoneOverAPocket() throws IOException {
        Path root = RoomCardsTest.root(), tiles = root.resolve("assets/tiles");
        Set<String> open = new TreeSet<>(), without = new TreeSet<>();
        for (int level = 0; level <= 4; level++) {
            Matcher m = ROOM.matcher(Files.readString(tiles.resolve("forest-" + level + ".level")));
            while (m.find()) open.add(m.group(1));
        }
        List<String> problems = new ArrayList<>();
        try (var maps = Files.newDirectoryStream(tiles.resolve("forest"), "*.tmx")) {
            for (Path map : maps) {
                String room = map.getFileName().toString().replace(".tmx", "");
                List<Float> xs = new ArrayList<>();
                Matcher m = FUNGUS.matcher(Files.readString(map));
                while (m.find()) xs.add(Float.parseFloat(m.group(1)));
                if (!open.contains(room)) {
                    if (!xs.isEmpty() && !room.equals("backdrop")) problems.add(room + ": a harmless fungus in a cave");
                    continue;
                }
                if (xs.isEmpty()) without.add(room);
                if (xs.size() > 2) problems.add(room + ": " + xs.size() + " harmless fungi");
                Matcher pocket = POCKET.matcher(Files.readString(root.resolve("docs/rooms/" + room + ".md")));
                while (pocket.find()) {
                    int p = Integer.parseInt(pocket.group(1));
                    for (float x : xs) if (x - ZONE < p + BODY && p - BODY < x + WIDE + ZONE) problems.add(room + ": the fungus at x " + x + " lies over the pocket at x " + p);
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
        assertEquals(new TreeSet<>(WITHOUT), without, "the open forest rooms without a harmless fungus");
    }
}
