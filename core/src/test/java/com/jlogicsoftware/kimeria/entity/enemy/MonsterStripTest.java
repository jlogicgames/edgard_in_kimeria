package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.SpriteSheets.Sheet;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness.CellRegion;
import com.jlogicsoftware.kimeria.testsupport.HeroArt;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** How a sheet is cut into the frames a monster draws (#977): the draws of the other tests name a cell's corner, not its size, and no pose but the wolf's leap uses its last frame. */
class MonsterStripTest {
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private static void cell(String what, TextureRegion region, Sheet sheet, float x, float y, float width, float height) {
        CellRegion cell = (CellRegion) region;
        assertEquals(sheet.path() + " " + x + "," + y + " " + width + "x" + height, cell.path + " " + cell.sheetX + "," + cell.sheetY + " " + cell.width + "x" + cell.height, what);
    }

    @Test void aSheetIsCutIntoItsCells() {
        Sheet sheet = SpriteSheets.MONSTER_MAGPIE; // 32x24
        cell("the first frame", sheet.frame(h.assets()), sheet, 0, 0, 32, 24);
        cell("a frame", sheet.frame(h.assets(), 3, 2), sheet, 96, 48, 32, 24);
        TextureRegion[] row = sheet.row(h.assets(), 3), cells = sheet.cells(h.assets(), 12, 2, 10);
        assertEquals(3, row.length);
        for (int i = 0; i < row.length; i++) cell("frame " + i + " of the row", row[i], sheet, i * 32, 0, 32, 24);
        assertEquals(2, cells.length);
        for (int i = 0; i < cells.length; i++) cell("cell " + i, cells[i], sheet, 12 * 32 + i * 10, 0, 10, 10);
    }

    /** @param others the cells after the frames: the snail's gob, the magpie's cone */
    private record Strip(String map, Class<? extends BodyEnemy<?>> type, Sheet sheet, int others) { }

    private static final List<Strip> STRIPS = List.of(
        new Strip("beetle-test", Beetle.class, SpriteSheets.MONSTER_BEETLE, 0), new Strip("hedgehog-test", Hedgehog.class, SpriteSheets.MONSTER_HEDGEHOG, 0),
        new Strip("snail-test", Snail.class, SpriteSheets.MONSTER_SNAIL, 1), new Strip("owl-test", Owl.class, SpriteSheets.MONSTER_OWL, 0),
        new Strip("magpie-test", Magpie.class, SpriteSheets.MONSTER_MAGPIE, 1), new Strip("flying-beetle-test", FlyingBeetle.class, SpriteSheets.MONSTER_FLYING_BEETLE, 0),
        new Strip("spider-test", Spider.class, SpriteSheets.MONSTER_SPIDER, 0), new Strip("wolf-test", Wolf.class, SpriteSheets.MONSTER_WOLF, 0),
        new Strip("frog-test", Frog.class, SpriteSheets.MONSTER_FROG, 1), new Strip("leech-test", Leech.class, SpriteSheets.MONSTER_LEECH, 0));

    @Test void everyMonsterTakesItsWholeStrip() {
        for (Strip strip : STRIPS) {
            Level level = h.roomOf(strip.map, 0);
            BodyEnemy<?> monster = level.objects.stream().filter(strip.type::isInstance).map(strip.type::cast).findFirst().orElseThrow();
            assertEquals(HeroArt.sheet(strip.sheet).getWidth() / strip.sheet.width(), monster.frames.length + strip.others, strip.type.getSimpleName());
        }
    }
}
