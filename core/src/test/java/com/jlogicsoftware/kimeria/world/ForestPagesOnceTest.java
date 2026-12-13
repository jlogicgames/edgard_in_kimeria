package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/**
 * Each of the six lore pages lies in one place only in the whole Forest (#960, D199): the maps {@code forest-0} to {@code forest-4} are read as shipped
 * and every pickup that carries the int property {@code page} is counted by that number. The pages go by the order they are met: 1 and 2 on the
 * ledges, 1 in {@code forest-1-deadfall} and 2 in {@code forest-fissure} (the plan of 2026-12-11), 3 in {@code forest-burrow-cave}, 4 in {@code forest-tumble-cave}, 5 in {@code forest-roots-cave}, 6 in
 * {@code forest-pale-cave}. The old pages 3 to 6 that lay on ledges moved into the caves with their ledges; page 2, which had lain in {@code forest-1-spider}, is back in the fissure where the plan put it.
 */
class ForestPagesOnceTest {
    private static final String[] MAPS = {"forest-0", "forest-1", "forest-2", "forest-3", "forest-4"};
    private static final int PAGES = 6;

    private static Path root() {
        Path p = Paths.get("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("docs/ROOM_CARDS.md"))) p = p.getParent();
        assertNotNull(p, "docs/ROOM_CARDS.md not found above the working directory");
        return p;
    }

    /** page number -> where it lies, as "map object id N", for every page pickup of the shipped Forest. */
    private static Map<Integer, List<String>> pages() throws Exception {
        Map<Integer, List<String>> found = new TreeMap<>();
        for (String map : MAPS) {
            Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(root().resolve("assets/tiles/" + map + ".tmx").toFile());
            NodeList objects = doc.getElementsByTagName("object");
            for (int i = 0; i < objects.getLength(); i++) {
                Element o = (Element) objects.item(i);
                NodeList props = o.getElementsByTagName("property");
                for (int k = 0; k < props.getLength(); k++) {
                    Element p = (Element) props.item(k);
                    if (!"page".equals(p.getAttribute("name")) || !"Collectable".equals(o.getAttribute("type"))) continue;
                    found.computeIfAbsent(Integer.parseInt(p.getAttribute("value")), n -> new ArrayList<>()).add(map + " object " + o.getAttribute("id"));
                }
            }
        }
        return found;
    }

    @Test void everyPageLiesInExactlyOnePlaceInTheForest() throws Exception {
        Map<Integer, List<String>> found = pages();
        for (int page = 1; page <= PAGES; page++)
            assertEquals(1, found.getOrDefault(page, List.of()).size(), "page " + page + " lies in: " + found.get(page));
        assertEquals(PAGES, found.size(), "no page past the sixth: " + found);
    }

    @Test void pagesOneAndTwoLieOnLedgesOfTheWay() throws Exception {
        Map<Integer, List<String>> found = pages();
        assertTrue(found.get(1).get(0).startsWith("forest-1 "), "the deadfall: " + found.get(1));
        assertTrue(found.get(2).get(0).startsWith("forest-2 "), "the fissure: " + found.get(2));
    }

    @Test void theCavesHoldPagesThreeToSix() throws Exception {
        Map<Integer, List<String>> found = pages();
        assertTrue(found.get(3).get(0).startsWith("forest-2 "), "the burrow cave: " + found.get(3));
        assertTrue(found.get(4).get(0).startsWith("forest-3 "), "the tumble cave: " + found.get(4));
        assertTrue(found.get(5).get(0).startsWith("forest-4 "), "the roots cave: " + found.get(5));
        assertTrue(found.get(6).get(0).startsWith("forest-4 "), "the pale cave: " + found.get(6));
    }
}
