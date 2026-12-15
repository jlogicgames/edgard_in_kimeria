package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.LevelMaps;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Each of the six lore pages lies in one place only in the whole Forest (#960, D199): the maps {@code forest-0} to {@code forest-4} are read as shipped
 * and every pickup that carries the int property {@code page} is counted by that number. The pages go by the order they are met: 1 and 2 on the
 * ledges, 1 in {@code forest-1-deadfall} and 2 in {@code forest-fissure} (the plan of 2026-12-11), 3 in {@code forest-burrow-cave}, 4 in {@code forest-tumble-cave}, 5 in {@code forest-roots-cave}, 6 in
 * {@code forest-pale-cave}. The old pages 3 to 6 that lay on ledges moved into the caves with their ledges; page 2, which had lain in {@code forest-1-spider}, is back in the fissure where the plan put it.
 */
class ForestPagesOnceTest {
    private static final String[] MAPS = {"forest-0", "forest-1", "forest-2", "forest-3", "forest-4"};
    private static final int PAGES = 6;

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    /** page number -> where it lies, as "map object id N", for every page pickup of the shipped Forest. */
    private Map<Integer, List<String>> pages() {
        Map<Integer, List<String>> found = new TreeMap<>();
        for (String map : MAPS)
            for (TiledObject o : LevelMaps.objects(LevelPlan.load(harness.assets(), map), "SpawnPoints"))
                if ("Collectable".equals(o.type) && o.properties.containsKey("page"))
                    found.computeIfAbsent(Integer.parseInt(o.prop("page", "")), n -> new ArrayList<>()).add(map + " object " + o.id);
        return found;
    }

    @Test void everyPageLiesInExactlyOnePlaceInTheForest() {
        Map<Integer, List<String>> found = pages();
        for (int page = 1; page <= PAGES; page++)
            assertEquals(1, found.getOrDefault(page, List.of()).size(), "page " + page + " lies in: " + found.get(page));
        assertEquals(PAGES, found.size(), "no page past the sixth: " + found);
    }

    @Test void pagesOneAndTwoLieOnLedgesOfTheWay() {
        Map<Integer, List<String>> found = pages();
        assertTrue(found.get(1).get(0).startsWith("forest-1 "), "the deadfall: " + found.get(1));
        assertTrue(found.get(2).get(0).startsWith("forest-2 "), "the fissure: " + found.get(2));
    }

    @Test void theCavesHoldPagesThreeToSix() {
        Map<Integer, List<String>> found = pages();
        assertTrue(found.get(3).get(0).startsWith("forest-2 "), "the burrow cave: " + found.get(3));
        assertTrue(found.get(4).get(0).startsWith("forest-3 "), "the tumble cave: " + found.get(4));
        assertTrue(found.get(5).get(0).startsWith("forest-4 "), "the roots cave: " + found.get(5));
        assertTrue(found.get(6).get(0).startsWith("forest-4 "), "the pale cave: " + found.get(6));
    }
}
