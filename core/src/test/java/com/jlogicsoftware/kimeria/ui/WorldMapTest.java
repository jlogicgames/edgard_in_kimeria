package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.localization.Catalog;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The map of the book (D318): its table of places over the painting, its words in five languages and the clock of its walk. */
class WorldMapTest {
    /** The fold of the open book: nothing to be read or stood on lies in it. */
    private static final float FOLD_LEFT = 304, FOLD_RIGHT = 336;
    /** The healer's camp, four levels of the Forest and four in each of the three lands beyond. */
    private static final int STOPS = 17, LEVELS_A_LAND = 4, LANDS = 4;
    /** Half a road dot, a stone's half width and height, and the gaps a leg may leave. */
    private static final float DOT_HALF = 1, STONE_HALF_WIDTH = 9, STONE_HALF_HEIGHT = 6, DOT_GAP = 12, END_GAP = 20;
    private static final Msg[] NAMES = {Msg.MAP_FOREST, Msg.MAP_SWAMP, Msg.MAP_STEPPE, Msg.MAP_FORTRESS};

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private WorldMap.Road road;

    @BeforeEach void setUp() {
        harness.setUp();
        road = WorldMap.Road.parse(new HeadlessFiles().internal(WorldMap.ROAD).readString("UTF-8"));
    }

    @AfterEach void restore() { harness.restoreGlobals(); }

    private static float apart(float x0, float y0, float x1, float y1) { return (float) Math.hypot(x1 - x0, y1 - y0); }

    @Test void thereAreSeventeenStopsFourInEachLandAfterTheCamp() {
        assertEquals(STOPS, road.stopCount());
        assertEquals(1 + LANDS * LEVELS_A_LAND, road.stopCount());
        assertEquals(1 + LEVELS_A_LAND, WorldMap.AFTER_FOREST, "the Swamp's first stop");
    }

    @Test void stopsNamesTitleAndArmsStayOutOfTheFold() {
        for (int stop = 0; stop < road.stopCount(); stop++)
            assertFalse(road.stopX(stop) + STONE_HALF_WIDTH > FOLD_LEFT && road.stopX(stop) - STONE_HALF_WIDTH < FOLD_RIGHT, "stop " + stop);
        for (int land = 0; land < LANDS; land++) assertOutside(road.nameX(land), WorldMap.NAME_WIDTH, NAMES[land].name());
        assertOutside(road.titleX(), WorldMap.TITLE_WIDTH, "title");
    }

    private static void assertOutside(float centre, float width, String what) {
        assertTrue(centre + width / 2 <= FOLD_LEFT || centre - width / 2 >= FOLD_RIGHT, what);
    }

    @Test void everyLegStartsBesideItsStopAndEndsBesideTheNext() {
        for (int leg = 0; leg < road.stopCount() - 1; leg++) {
            int dots = road.dotCount(leg);
            assertTrue(dots > 0, "leg " + leg);
            assertTrue(apart(road.stopX(leg), road.stopY(leg), road.dotX(leg, 0), road.dotY(leg, 0)) <= END_GAP, "leg " + leg + " start");
            assertTrue(apart(road.stopX(leg + 1), road.stopY(leg + 1), road.dotX(leg, dots - 1), road.dotY(leg, dots - 1)) <= END_GAP, "leg " + leg + " end");
            for (int dot = 1; dot < dots; dot++)
                assertTrue(apart(road.dotX(leg, dot - 1), road.dotY(leg, dot - 1), road.dotX(leg, dot), road.dotY(leg, dot)) <= DOT_GAP, "leg " + leg + " dot " + dot);
        }
    }

    /** Where the words of a name lie, as cut: centred on its place. */
    private static Rectangle words(BitmapFont font, String text, float centre, float top, float width, String what) {
        GlyphLayout layout = new GlyphLayout(font, text);
        assertTrue(layout.width <= width, what + " is " + layout.width + " wide, its place " + width);
        return new Rectangle(centre - layout.width / 2, top, layout.width, layout.height);
    }

    @Test void theNamesInFiveLanguagesFitTheirPlacesAndKeepClearOfTheRoad() {
        BitmapFont body = new MetricsFont(FontSizes.BODY), title = new MetricsFont(FontSizes.TITLE);
        for (Language language : Language.values()) {
            List<Rectangle> places = new ArrayList<>();
            for (int land = 0; land < LANDS; land++)
                places.add(words(body, NAMES[land].t(language), road.nameX(land), road.nameTop(land), WorldMap.NAME_WIDTH, language + " " + NAMES[land]));
            places.add(words(title, Msg.MAP_TITLE.t(language), road.titleX(), road.titleTop(), WorldMap.TITLE_WIDTH, language + " title"));
            for (Rectangle place : places) {
                for (int stop = 0; stop < road.stopCount(); stop++)
                    assertFalse(place.overlaps(new Rectangle(road.stopX(stop) - STONE_HALF_WIDTH, road.stopY(stop) - STONE_HALF_HEIGHT,
                        2 * STONE_HALF_WIDTH, 2 * STONE_HALF_HEIGHT)), language + " " + place + " over stop " + stop);
                for (int leg = 0; leg < road.stopCount() - 1; leg++)
                    for (int dot = 0; dot < road.dotCount(leg); dot++)
                        assertFalse(place.overlaps(new Rectangle(road.dotX(leg, dot) - DOT_HALF, road.dotY(leg, dot) - DOT_HALF, 2 * DOT_HALF, 2 * DOT_HALF)),
                            language + " " + place + " over leg " + leg);
            }
        }
    }

    /** The ribbon's drawn size and the clear middle of its painted panel, px from its top left corner. */
    private static final float RIBBON_WIDTH = 165, RIBBON_HEIGHT = 50, CLEAR_X = 82, CLEAR_Y = 23, CLEAR_WIDTH = 134, CLEAR_HEIGHT = 41, ARMS_WIDTH = 24, ARMS_HEIGHT = 36;
    /** The title's ink, px from the top of its capitals: the dot of an i over them, a descender under. */
    private static final float INK_TOP = -2, INK_BOTTOM = 22, TITLE_MIDDLE = (INK_TOP + INK_BOTTOM) / 2;
    /** The air the title keeps to the edge of the ribbon's clear middle: at its sides, over it and under it. */
    private static final float AIR = 8;

    @Test void theTitleLiesOnTheClearMiddleOfItsRibbonWithAirRoundItInEveryLanguage() {
        BitmapFont title = new MetricsFont(FontSizes.TITLE);
        assertEquals(road.ribbonX() + CLEAR_X, road.titleX(), 1f);
        assertEquals(road.ribbonTop() + CLEAR_Y, road.titleTop() + TITLE_MIDDLE, 1f);
        for (Language language : Language.values())
            assertTrue(new GlyphLayout(title, Msg.MAP_TITLE.t(language)).width <= CLEAR_WIDTH - 2 * AIR, language.name());
        assertTrue(INK_BOTTOM - INK_TOP <= CLEAR_HEIGHT - 2 * AIR, "over and under it");
    }

    @Test void theRibbonKeepsClearOfTheFoldTheArmsTheNamesAndTheRoad() {
        Rectangle ribbon = new Rectangle(road.ribbonX(), road.ribbonTop(), RIBBON_WIDTH, RIBBON_HEIGHT);
        assertTrue(ribbon.x >= FOLD_RIGHT || ribbon.x + ribbon.width <= FOLD_LEFT, "fold");
        assertFalse(ribbon.overlaps(new Rectangle(road.armsX(), road.armsTop(), ARMS_WIDTH, ARMS_HEIGHT)), "arms");
        BitmapFont body = new MetricsFont(FontSizes.BODY);
        for (Language language : Language.values())
            for (int land = 0; land < LANDS; land++)
                assertFalse(ribbon.overlaps(words(body, NAMES[land].t(language), road.nameX(land), road.nameTop(land), WorldMap.NAME_WIDTH, NAMES[land].name())),
                    language + " " + NAMES[land]);
        for (int stop = 0; stop < road.stopCount(); stop++)
            assertFalse(ribbon.contains(road.stopX(stop), road.stopY(stop)), "stop " + stop);
        for (int leg = 0; leg < road.stopCount() - 1; leg++)
            for (int dot = 0; dot < road.dotCount(leg); dot++) assertFalse(ribbon.contains(road.dotX(leg, dot), road.dotY(leg, dot)), "leg " + leg);
    }

    @Test void theRibbonIsDrawnAtItsPlaceUnderTheTitle() {
        NoopBatch batch = new NoopBatch();
        batch.record(DRAWS);
        wordless(harness).drawStill(batch, 0, 1f);
        int found = 0;
        for (int i = 0; i < batch.drawnCount(); i++) {
            if (batch.drawnWidth(i) != RIBBON_WIDTH || batch.drawnHeight(i) != RIBBON_HEIGHT) continue;
            found++;
            assertEquals(road.ribbonX(), batch.drawnX(i), .01f);
            assertEquals(road.ribbonTop(), batch.drawnY(i), .01f);
        }
        assertEquals(1, found, "one ribbon");
    }

    @Test void aMapOpensAndDrawsInEveryLanguage() {
        harness.font = new MetricsFont(FontSizes.BODY);
        for (Language language : Language.values()) {
            Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
            WorldMap map = WorldMap.open(language, overlay, harness.assets());
            WorldMapWalk walk = new WorldMapWalk(0, 1, false);
            for (int step = 0; step < 100; step++) {
                walk.update(.05f);
                overlay.beginFrame();
                assertDoesNotThrow(() -> map.draw(new NoopBatch(), walk));
                map.queueNames(overlay);
                map.drawCurtain(new NoopBatch(), overlay, walk);
            }
        }
    }

    @Test void heStandsOnTheStopHeLeavesThenOnTheNewOne() {
        WorldMap map = WorldMap.open(Language.ENGLISH, new com.jlogicsoftware.kimeria.testsupport.WordlessOverlay(harness.assets()), harness.assets());
        for (int leg = 0; leg < road.stopCount() - 1; leg++) {
            map.place(leg, 0);
            assertEquals(road.stopX(leg), map.feetX(), .01f);
            assertEquals(road.stopY(leg), map.feetY(), .01f);
            map.place(leg, 1);
            assertEquals(road.stopX(leg + 1), map.feetX(), .01f);
            assertEquals(road.stopY(leg + 1), map.feetY(), .01f);
        }
    }

    /** The legs from forest-2 to forest-3 (right, down, then left) and the samples of a walk. */
    private static final int BENT_LEG = 2, SAMPLES = 400;

    @Test void heFacesTheRoadHeIsOnNotTheEndOfTheLeg() {
        WorldMap map = wordless(harness);
        assertTrue(road.stopX(BENT_LEG + 1) < road.stopX(BENT_LEG), "the leg ends to the left of where it starts");
        int steps = road.dotCount(BENT_LEG) + 1;
        map.place(BENT_LEG, .9f / steps);
        assertEquals(1f, map.turn(), 0f, "its first step goes right, and so does he");
        map.place(BENT_LEG, 1);
        assertEquals(-1f, map.turn(), 0f);
    }

    @Test void heTurnsOverThroughHisEdgeAndOnlyWhereTheRoadTurnsBack() {
        WorldMap map = wordless(harness);
        for (int leg = 0; leg < road.stopCount() - 1; leg++) {
            float last = map.arrivalFacing(leg), side = last;
            int turns = 0, sides = 0;
            boolean narrowed = false;
            for (int i = 0; i <= SAMPLES; i++) {
                map.place(leg, i / (float) SAMPLES);
                float turn = map.turn();
                narrowed |= Math.abs(turn) < .5f;
                if (Math.signum(turn) != 0f && Math.signum(turn) != side) { side = Math.signum(turn); sides++; }
                if (Math.abs(last) == 1f && Math.abs(turn) < 1f) turns++;
                last = turn;
            }
            assertEquals(map.arrivalFacing(leg + 1), map.turn(), 0f, "leg " + leg + ": he ends facing the last step");
            assertEquals(sides, turns, "leg " + leg + ": every change of side is a turn");
            assertEquals(sides > 0, narrowed, "leg " + leg + ": through the edge");
        }
    }

    @Test void aNearlyUpOrDownStepKeepsTheSideHeHad() {
        assertEquals(PaperMoves.RIGHT, PaperMoves.facing(-1, 18, PaperMoves.RIGHT), 0f);
        assertEquals(PaperMoves.LEFT, PaperMoves.facing(1, -18, PaperMoves.LEFT), 0f);
        assertEquals(PaperMoves.LEFT, PaperMoves.facing(-16, 9, PaperMoves.RIGHT), 0f);
        assertEquals(0f, PaperMoves.turn(PaperMoves.RIGHT, PaperMoves.LEFT, PaperMoves.TURN_SECONDS / 2), 1e-3f);
    }

    @Test void standingOnAStopAndWithInstantTextHeShowsTheSideHeArrivedWith() {
        WorldMap map = wordless(harness);
        NoopBatch batch = new NoopBatch();
        for (int stop = 0; stop < road.stopCount(); stop++) {
            map.drawStill(batch, stop, 1f);
            assertEquals(map.arrivalFacing(stop), batch.lastRotatedScaleX(), 0f, "stop " + stop);
        }
        map.draw(batch, new WorldMapWalk(BENT_LEG, BENT_LEG + 1, true));
        assertEquals(map.arrivalFacing(BENT_LEG + 1), batch.lastRotatedScaleX(), 0f);
    }

    /** The sizes the marks are drawn at, screen px. */
    private static final float CROSS_WIDTH = 17, CROSS_HEIGHT = 13;
    private static final int DRAWS = 512;

    private static WorldMap wordless(HeadlessLevelHarness harness) {
        return WorldMap.open(Language.ENGLISH, new com.jlogicsoftware.kimeria.testsupport.WordlessOverlay(harness.assets()), harness.assets());
    }

    /** The one rotated draw of the figure's size: it stands on {@code stop}, its bottom edge at the stop's y (Y down). */
    private void assertStandsOn(int stop, NoopBatch batch) {
        int found = 0;
        for (int i = 0; i < Math.min(8, batch.rotatedCount()); i++) {
            if (batch.rotatedWidth(i) != WorldMap.FIGURE_WIDTH || batch.rotatedHeight(i) != WorldMap.FIGURE_HEIGHT) continue;
            found++;
            assertEquals(road.stopY(stop), batch.rotatedY(i) + batch.rotatedHeight(i), .01f, "feet on stop " + stop);
            assertEquals(road.stopX(stop), batch.rotatedX(i) + batch.rotatedWidth(i) / 2, .01f, "over stop " + stop);
        }
        assertEquals(1, found, "one figure");
    }

    private static int crosses(NoopBatch batch) {
        int count = 0;
        for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnWidth(i) == CROSS_WIDTH && batch.drawnHeight(i) == CROSS_HEIGHT) count++;
        return count;
    }

    @Test void theStopsLeftBehindAreCrossedAndTheOneHeLeavesOnceHeMoves() {
        WorldMap map = wordless(harness);
        int from = 2;
        WorldMapWalk walk = new WorldMapWalk(from, from + 1, false);
        NoopBatch batch = new NoopBatch();
        batch.record(DRAWS);
        map.draw(batch, walk);
        assertEquals(from, crosses(batch), "before the walk");
        assertStandsOn(from, batch);
        walk.update(WorldMapWalk.STAND_FROM);
        batch = new NoopBatch();
        batch.record(DRAWS);
        map.draw(batch, walk);
        assertEquals(from + 1, crosses(batch), "once he has moved on");
        assertStandsOn(from + 1, batch);
    }

    @Test void theMapDrawsItsNextArrowOnlyOnceItWaits() {
        harness.font = new MetricsFont(FontSizes.BODY);
        WorldMap map = WorldMap.open(Language.ENGLISH, new Overlay(harness.assets(), 640, 360, null), harness.assets());
        WorldMapWalk walk = new WorldMapWalk(0, 1, false);
        for (float wait : new float[]{0f, WorldMapWalk.STAND_FROM, WorldMapWalk.WAIT_FROM}) {
            walk.update(wait);
            NoopBatch batch = new NoopBatch();
            batch.record(DRAWS);
            map.draw(batch, walk);
            int arrows = 0;
            for (int i = 0; i < batch.drawnCount(); i++) if (batch.drawnY(i) == BookNav.ARROW_TOP) arrows++;
            assertEquals(wait == WorldMapWalk.WAIT_FROM ? 1 : 0, arrows, "after " + wait);
        }
    }

    @Test void theReadersMapShowsHimOnItsStop() {
        int stop = 3;
        harness.font = new MetricsFont(FontSizes.BODY);
        Overlay overlay = new Overlay(harness.assets(), 640, 360, null);
        TaleReader reader = TaleReader.open(TaleSpreads.ALL_MASK, TaleSpreads.ALL_PAGES, 0, stop, Language.ENGLISH, overlay, harness.assets(), true);
        assertTrue(reader.previous());
        NoopBatch batch = new NoopBatch();
        batch.record(DRAWS);
        reader.render(batch, overlay);
        assertStandsOn(stop, batch);
        assertEquals(stop, crosses(batch));
    }

    /** The Forest guardian's figure: its stop, the level forest-4, and where its feet stand (route.txt). */
    private static final int BOSS_STOP = 4, BOSS_X = 66, BOSS_Y = 162;

    private static Rectangle bossPlace() {
        return new Rectangle(BOSS_X - WorldMap.BOSS_WIDTH / 2, BOSS_Y - WorldMap.BOSS_HEIGHT, WorldMap.BOSS_WIDTH, WorldMap.BOSS_HEIGHT);
    }

    /** The index of the boss's draw among the rotated ones, -1 when its figure is not drawn. */
    private static int bossDraw(NoopBatch batch) {
        int found = -1;
        for (int i = 0; i < Math.min(8, batch.rotatedCount()); i++) {
            if (batch.rotatedWidth(i) != WorldMap.BOSS_WIDTH || batch.rotatedHeight(i) != WorldMap.BOSS_HEIGHT) continue;
            assertEquals(-1, found, "one boss");
            found = i;
        }
        return found;
    }

    private static NoopBatch walked(WorldMap map, int from, float seconds, boolean instant) {
        WorldMapWalk walk = new WorldMapWalk(from, from + 1, instant);
        walk.update(seconds);
        NoopBatch batch = new NoopBatch();
        map.draw(batch, walk);
        return batch;
    }

    private static void assertBossStands(NoopBatch batch) {
        int i = bossDraw(batch);
        assertTrue(i >= 0, "the figure is on the map");
        assertEquals(bossPlace().x, batch.rotatedX(i), .01f);
        assertEquals(bossPlace().y, batch.rotatedY(i), .01f);
        assertEquals(0f, batch.rotationOf(i), 0f, "still");
    }

    @Test void theForestGuardiansFigureKeepsClearOfTheStopsTheRoadTheNamesAndEdgard() {
        assertEquals(1, road.bossCount());
        assertEquals(BOSS_STOP, road.bossStop(0));
        assertEquals(BOSS_X, road.bossX(0));
        assertEquals(BOSS_Y, road.bossY(0));
        Rectangle place = bossPlace();
        assertTrue(place.x + place.width <= FOLD_LEFT, "fold");
        assertTrue(place.x + place.width <= road.stopX(BOSS_STOP) - WorldMap.FIGURE_WIDTH / 2, "left of Edgard on its stop, facing him");
        for (int stop = 0; stop < road.stopCount(); stop++)
            assertFalse(place.contains(road.stopX(stop), road.stopY(stop)), "stop " + stop);
        for (int leg = 0; leg < road.stopCount() - 1; leg++)
            for (int dot = 0; dot < road.dotCount(leg); dot++) assertFalse(place.contains(road.dotX(leg, dot), road.dotY(leg, dot)), "leg " + leg);
        BitmapFont body = new MetricsFont(FontSizes.BODY);
        for (Language language : Language.values())
            for (int land = 0; land < LANDS; land++)
                assertFalse(place.overlaps(words(body, NAMES[land].t(language), road.nameX(land), road.nameTop(land), WorldMap.NAME_WIDTH, NAMES[land].name())),
                    language + " " + NAMES[land]);
    }

    @Test void theGuardianIsPutDownOnceEdgardStandsOnItsLevelByHopsAndLiesStill() {
        WorldMap map = wordless(harness);
        int from = BOSS_STOP - 1;
        assertEquals(-1, bossDraw(walked(map, from, WorldMapWalk.BOSS_ON_FROM - .05f, false)), "not before he is there");
        NoopBatch hopping = walked(map, from, WorldMapWalk.BOSS_ON_FROM + .06f, false);
        int i = bossDraw(hopping);
        assertTrue(i >= 0 && hopping.rotatedX(i) < bossPlace().x, "carried in from the side");
        assertTrue(hopping.rotatedY(i) < bossPlace().y, "up in a hop");
        assertNotEquals(0f, hopping.rotationOf(i), "tilted");
        assertBossStands(walked(map, from, WorldMapWalk.WAIT_FROM, false));
        WorldMapWalk hurried = new WorldMapWalk(from, from + 1, false);
        hurried.update(WorldMapWalk.PRESS_LOCK_SECONDS);
        hurried.press();
        NoopBatch batch = new NoopBatch();
        batch.record(DRAWS);
        map.draw(batch, hurried);
        assertBossStands(batch); // a press that finishes the walk puts it down too
    }

    @Test void theBeatenGuardianIsTakenOffBeforeEdgardSetsOut() {
        WorldMap map = wordless(harness);
        assertBossStands(walked(map, BOSS_STOP, WorldMapWalk.BOSS_OFF_FROM / 2, false));
        NoopBatch hopping = walked(map, BOSS_STOP, WorldMapWalk.BOSS_OFF_FROM + .06f, false);
        assertTrue(hopping.rotatedX(bossDraw(hopping)) < bossPlace().x, "on its way off");
        assertTrue(WorldMapWalk.BOSS_OFF_FROM + WorldMapWalk.BOSS_MOVE_SECONDS < WorldMapWalk.WALK_FROM, "gone before he moves");
        assertEquals(-1, bossDraw(walked(map, BOSS_STOP, WorldMapWalk.BOSS_OFF_FROM + WorldMapWalk.BOSS_MOVE_SECONDS, false)));
        assertEquals(-1, bossDraw(walked(map, BOSS_STOP, WorldMapWalk.WAIT_FROM, false)));
    }

    @Test void noOtherWalkShowsTheGuardianAndInstantTextShowsTheEndOfTheMove() {
        WorldMap map = wordless(harness);
        for (int from = 0; from < road.stopCount() - 1; from++) {
            if (from == BOSS_STOP || from + 1 == BOSS_STOP) continue;
            for (float at = 0; at <= WorldMapWalk.WAIT_FROM; at += .25f) assertEquals(-1, bossDraw(walked(map, from, at, false)), "from " + from);
        }
        assertBossStands(walked(map, BOSS_STOP - 1, 0f, true));
        assertEquals(-1, bossDraw(walked(map, BOSS_STOP, 0f, true)));
    }

    @Test void theReadersMapShowsTheGuardianOnlyAtItsLevelWhileItIsNotBeaten() {
        WorldMap map = wordless(harness);
        NoopBatch batch = new NoopBatch();
        map.drawStill(batch, BOSS_STOP, 1f);
        assertBossStands(batch);
        for (int stop = 0; stop < road.stopCount(); stop++) {
            if (stop == BOSS_STOP) continue;
            batch = new NoopBatch();
            map.drawStill(batch, stop, 1f);
            assertEquals(-1, bossDraw(batch), "stop " + stop);
        }
        map.bossFallen(true);
        batch = new NoopBatch();
        map.drawStill(batch, BOSS_STOP, 1f);
        assertEquals(-1, bossDraw(batch), "beaten");
    }

    @Test void theWalkGoesThroughItsPhasesAndThenWaitsForAPress() {
        WorldMapWalk walk = new WorldMapWalk(0, 1, false);
        assertEquals(1f, walk.fade());
        assertEquals(0f, walk.road());
        walk.update(WorldMapWalk.WALK_FROM);
        assertEquals(0f, walk.fade());
        assertEquals(1f, walk.road(), .001f);
        assertEquals(0f, walk.walked(), .001f);
        walk.update(WorldMapWalk.STAND_FROM - WorldMapWalk.WALK_FROM);
        assertEquals(1f, walk.walked(), .001f);
        assertFalse(walk.waiting(), "a boss's figure may still be on its way");
        walk.update(LONG_WAIT);
        assertTrue(walk.waiting());
        assertFalse(walk.done(), "it never ends by itself (#1220)");
        assertEquals(0f, walk.close());
        walk.press();
        assertFalse(walk.waiting(), "leaving");
        assertFalse(walk.done(), "the picture closes first");
        walk.update(WorldMapWalk.CLOSE_SECONDS / 2);
        assertEquals(.5f, walk.close(), .001f);
        walk.press();
        assertEquals(.5f, walk.close(), .001f, "a second press changes nothing");
        walk.update(WorldMapWalk.CLOSE_SECONDS);
        assertEquals(1f, walk.close(), .001f);
        assertTrue(walk.done());
    }

    @Test void aPressDuringTheWalkFinishesItAndLeavesTheMapOpen() {
        WorldMapWalk walk = new WorldMapWalk(0, 1, false);
        walk.update(WorldMapWalk.PRESS_LOCK_SECONDS / 2);
        walk.press();
        assertFalse(walk.waiting(), "not in its first moment");
        walk.update(WorldMapWalk.PRESS_LOCK_SECONDS);
        walk.press();
        assertEquals(1f, walk.walked(), "he stands on the new stop");
        assertTrue(walk.waiting());
        walk.update(LONG_WAIT);
        assertFalse(walk.done());
        walk.press();
        walk.update(WorldMapWalk.CLOSE_SECONDS);
        assertTrue(walk.done());
    }

    @Test void withInstantTextThereIsNoWalkAndNoClosingAndItWaitsToo() {
        WorldMapWalk walk = new WorldMapWalk(0, 1, true);
        assertEquals(0f, walk.fade());
        assertEquals(1f, walk.road());
        assertEquals(1f, walk.walked());
        walk.press();
        assertFalse(walk.done(), "not in its first moment");
        walk.update(LONG_WAIT);
        assertTrue(walk.waiting());
        assertFalse(walk.done());
        walk.press();
        assertTrue(walk.done());
        assertEquals(0f, walk.close());
    }

    /** Seconds nobody presses anything. */
    private static final float LONG_WAIT = 600f;
}
