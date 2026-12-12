package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The falling stones of the two cave side rooms (#873, the author's addition of 2026-12-06): ten in {@code forest-copse-den} (five a screen, #960),
 * four in {@code forest-fork-den}, all landing on the floor, none by the start or the portals. The far stones of each den (two on a screen)
 * lead (the author's decision of 2026-12-07): their zone starts {@link #LEAD} px before the column, so they catch a hero who
 * keeps running; the others start 16 px before it and catch only one who stops. The monsters and roots are taken out of the
 * room here, so a death is a stone's. World Y grows downward: the room top is y 0, the underside of the solid ceiling y 48 (the
 * author, 2026-12-07), the floor top y 304.
 */
class DenFallingStonesTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304, CEILING = 48;
    private static final float CLEAR_OF_START = 48;
    /** How far before its column a zone starts: a leading stone's and any other's. The zone ends at the column's far side. */
    private static final float LEAD = 136, SHORT = 16, STONE = 16;
    private static final int[] COPSE = {128, 216, 312, 440, 520, 768, 856, 952, 1080, 1160}, FORK = {128, 216, 352, 496};
    private static final int[] COPSE_LEADING = {440, 520, 1080, 1160}, FORK_LEADING = {352, 496};
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private Level den(String side) {
        RoomLayout layout = h.room("forest-3", "forest-copse").roomLayout;
        RoomLayout.Decoy decoy = layout.decoyNamed(side);
        Level level = h.room("forest-3", layout.rooms.get(decoy.longRoom()).id());
        level.player.position.set(decoy.rect().x + decoy.rect().width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
            decoy.rect().y + decoy.rect().height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals(side, level.currentRoomName());
        return level;
    }

    private static List<FallingStone> stones(Level level) {
        List<FallingStone> found = new ArrayList<>();
        for (var o : level.objects) if (o instanceof FallingStone s) found.add(s);
        found.sort(Comparator.comparingDouble(s -> s.bodyBounds().x));
        return found;
    }

    private static boolean leads(Level level, FallingStone s) {
        int x = Math.round(s.bodyBounds().x - level.currentRoomBounds().x);
        for (int column : level.currentRoomName().equals("forest-copse-den") ? COPSE_LEADING : FORK_LEADING) if (column == x) return true;
        return false;
    }

    private void check(String side, int[] columns) {
        Level level = den(side);
        Rectangle room = level.currentRoomBounds();
        RoomLayout.Room data = level.roomLayout.rooms.stream().filter(r -> r.id().equals(side)).findFirst().orElseThrow();
        float startRight = data.entrance().x + Player.BODY_OFFSET_X + Player.BODY_WIDTH;
        List<FallingStone> stones = stones(level);
        assertEquals(columns.length, stones.size(), side);
        for (int i = 0; i < columns.length; i++) {
            FallingStone s = stones.get(i);
            String where = side + " stone " + columns[i];
            assertEquals(room.x + columns[i], s.bodyBounds().x, 0.01f, where);
            assertEquals(room.y + CEILING, s.bodyBounds().y, 0.01f, where + ": from under the ceiling");
            assertEquals(CEILING, s.lipBounds().y, 0.01f, where + ": the lip on the ceiling's underside");
            assertEquals(leads(level, s), s.ahead(), where + ": a leading stone looks it and no other does (#945)");
            assertEquals(FLOOR, s.landingBottom(), 0.01f, where + ": it lands on the floor, never on a platform");
            assertEquals(s.bodyBounds().x - (leads(level, s) ? LEAD : SHORT), s.zone().x, 0.01f, where + ": where its zone starts");
            assertEquals(s.bodyBounds().x + STONE, s.zone().x + s.zone().width, 0.01f, where + ": the zone ends with the column");
            assertTrue(s.zone().x > startRight, where + ": the start is outside its zone");
            assertTrue(s.bodyBounds().x - startRight >= CLEAR_OF_START, where + ": it lands clear of the start");
            assertTrue(s.bodyBounds().x + s.bodyBounds().width <= data.exit().x, where + ": it lands short of the portal");
        }
    }

    @Test void theStonesStandWhereTheCardsPutThem() {
        check("forest-copse-den", COPSE);
        check("forest-fork-den", FORK);
    }

    /** The den with the stones alone: nothing else can hit the hero. */
    private Level stonesOnly(String side) {
        Level level = den(side);
        level.objects.removeIf(o -> !(o instanceof FallingStone));
        return level;
    }

    private static void stand(Level level, float centerX) {
        level.player.position.set(centerX - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, FLOOR - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
    }

    @Test void aHeroWhoStandsUnderAStoneIsHitByIt() {
        for (String side : new String[]{"forest-copse-den", "forest-fork-den"}) {
            for (int i = 0; i < stones(stonesOnly(side)).size(); i++) {
                Level level = stonesOnly(side);
                FallingStone s = stones(level).get(i);
                stand(level, s.bodyBounds().x + s.bodyBounds().width / 2);
                int frames = 0;
                while (!level.player.isGotHit() && frames++ < 180) level.update(STEP);
                String where = side + " stone at x " + s.bodyBounds().x;
                assertTrue(level.player.isGotHit(), where);
                assertNotEquals(FallingTrap.State.ARMED, s.state(), where);
                assertTrue(frames * STEP > 1.0f, where + ": the shadow warns for over a second first, " + frames * STEP + " s");
            }
        }
    }

    private void setLonger(boolean longer) throws Exception {
        var field = TrapWarnings.class.getDeclaredField("longer");
        field.setAccessible(true);
        field.setBoolean(h.game().trapWarnings(), longer);
    }

    /** Walks right from the start until the portal, a hit or fourteen seconds, standing for the frames {@code stand} answers. */
    private void walk(Level level, java.util.function.BooleanSupplier stand) {
        for (int f = 0; f < 60 * 14 && !level.atRoomExit() && !level.player.isGotHit(); f++) {
            h.held.clear();
            h.pressed.clear();
            if (!stand.getAsBoolean()) h.held.add(Input.Keys.D);
            level.update(STEP);
        }
        h.held.clear();
    }

    /** One stone alone and a hero who never stops: a leading stone hits him, any other lands behind him. */
    @Test void aHeroWhoKeepsRunningIsHitByEachLeadingStoneAndByNoOther() {
        for (String side : new String[]{"forest-copse-den", "forest-fork-den"}) {
            for (int i = 0; i < stones(stonesOnly(side)).size(); i++) {
                Level level = stonesOnly(side);
                FallingStone s = stones(level).get(i);
                level.objects.removeIf(o -> o != s);
                String where = side + " stone at x " + s.bodyBounds().x;
                int[] since = {0};
                walk(level, () -> {
                    if (s.state() != FallingTrap.State.ARMED) since[0]++;
                    return false;
                });
                assertEquals(leads(level, s), level.player.isGotHit(), where);
                assertNotEquals(FallingTrap.State.ARMED, s.state(), where + ": it was triggered");
                if (level.player.isGotHit()) assertTrue(since[0] * STEP > 1.0f, where + ": over a second of warning, " + since[0] * STEP + " s");
                else assertTrue(level.atRoomExit(), where);
            }
        }
    }

    /** A beat of 0.3 s for each leading stone that starts, with every stone of the den in: the way through is learned, not luck. */
    @Test void aHeroWhoStopsABeatForEachLeadingStonePassesThemAll() {
        for (String side : new String[]{"forest-copse-den", "forest-fork-den"}) {
            Level level = stonesOnly(side);
            List<FallingStone> stones = stones(level);
            boolean[] seen = new boolean[stones.size()];
            int[] beat = {0};
            walk(level, () -> {
                for (int i = 0; i < seen.length; i++) {
                    if (seen[i] || stones.get(i).state() == FallingTrap.State.ARMED || !leads(level, stones.get(i))) continue;
                    seen[i] = true;
                    beat[0] = 18;
                }
                return beat[0]-- > 0;
            });
            assertFalse(level.player.isGotHit(), side);
            assertTrue(level.atRoomExit(), side);
            for (FallingStone s : stones) assertNotEquals(FallingTrap.State.ARMED, s.state(), side + ": triggered at x " + s.bodyBounds().x);
        }
    }

    /** Waiting short of a leading stone's shadow until it lands works with the longer warnings too; with them a running hero is past it anyway. */
    @Test void waitingForTheLandingWorksAndTheLongerWarningsSpareARunner() throws Exception {
        for (boolean longer : new boolean[]{false, true}) {
            for (String side : new String[]{"forest-copse-den", "forest-fork-den"}) {
                Level level = stonesOnly(side);
                setLonger(longer);
                List<FallingStone> stones = stones(level);
                walk(level, () -> {
                    Rectangle body = level.player.hitboxBounds();
                    for (FallingStone stone : stones) {
                        float gap = stone.bodyBounds().x - (body.x + body.width);
                        if (leads(level, stone) && gap >= 0 && gap <= 3
                            && (stone.state() == FallingTrap.State.WARNING || stone.state() == FallingTrap.State.FALLING)) return true;
                    }
                    return false;
                });
                assertTrue(level.atRoomExit(), side + " waiting, longer warnings " + longer);
                if (!longer) continue;
                Level run = stonesOnly(side);
                setLonger(true);
                walk(run, () -> false);
                assertTrue(run.atRoomExit(), side + " running with the longer warnings");
            }
        }
    }
}
