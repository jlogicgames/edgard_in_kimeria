package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The crowd of {@code forest-teeth-den} (#995, D300, D304): twelve bats, twelve mosquito swarms and six falling stones over five wolves. Half the bats and half the swarms threaten the learned
 * way (what kills on them can touch the way or the room a standing hero and his highest jump take up over the places he stands on), the other half only fill the air and never come where
 * his head can be, from any place of the den, running jumps off its ends included ({@link CaveReach}), nor where the page lies. The stones hang in groups with a place to stand between
 * them and wake only a hero who stands where they land; a hero who looks at the wolves leaves with every one of them. Which flyer is which is pinned by its object id in the map. World Y grows downward.
 */
class ForestTeethDenCrowdTest {
    private static final float STEP = HeadlessLevelHarness.STEP, JUMP = 77, BODY = Player.BODY_HEIGHT, STEP_ASIDE = 2, STONE = 16, ROOM_TO_STAND = 17;
    private static final int ROUND = 480, LONGEST = 60 * 120;
    /** The object ids of the flyers that threaten the learned way: six bats and six swarms. */
    private static final Set<Integer> THREATS = Set.of(13012, 13013, 13014, 13015, 13016, 13017, 13024, 13025, 13026, 13027, 13028, 13029);
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    /** The den entered by falling into the host room's pit, as in the game. */
    private Level den() {
        Level level = h.room("forest-3", ForestTeethDenTest.HOST);
        RoomTraces.enterSide(level, h, level.roomLayout.decoyNamed(ForestTeethDenTest.DEN));   // the crowd at its first frame, the hero on the landing plateau
        return level;
    }

    private static List<Enemy<?>> flyers(Level level) {
        List<Enemy<?>> out = new ArrayList<>();
        for (var o : level.objects) if (o instanceof Bat || o instanceof MosquitoSwarm) out.add((Enemy<?>) o);
        return out;
    }

    private static List<FallingStone> stones(Level level) {
        List<FallingStone> found = new ArrayList<>();
        for (var o : level.objects) if (o instanceof FallingStone s) found.add(s);
        found.sort(Comparator.comparingDouble(s -> s.bodyBounds().x));
        return found;
    }

    /** Everywhere each flyer can kill in a whole round. */
    private List<Rectangle> reaches(Level level) {
        List<Enemy<?>> flyers = flyers(level);
        List<Rectangle> out = new ArrayList<>();
        for (Enemy<?> f : flyers) out.add(new Rectangle(f.hurtBounds()));
        h.held.clear();
        h.pressed.clear();
        for (int i = 0; i < ROUND; i++) {
            level.update(STEP);
            for (int k = 0; k < flyers.size(); k++) out.get(k).merge(flyers.get(k).hurtBounds());
        }
        return out;
    }

    /** The object ids of the flyers, in the order of {@link #flyers}. */
    private List<Integer> ids(Level level) {
        var objects = TiledMapData.load("tiles/forest/" + ForestTeethDenTest.DEN + ".tmx", h.assets()).layer("SpawnPoints");
        Rectangle room = level.ground.bounds();
        List<Integer> out = new ArrayList<>();
        for (Enemy<?> f : flyers(level)) {
            out.add(objects.stream().filter(o -> o.type.equals(f.getClass().getSimpleName())
            && Math.abs(o.x - f.position.x + room.x) < 1 && Math.abs(o.y - f.position.y + room.y) < 1).findFirst().orElseThrow().id);
        }
        return out;
    }

    /** What the hero takes up on the learned way: his body in every frame, and over each place he stands on the room a full jump takes up, to the first solid over him. */
    private List<Rectangle> wayOf(Level level) {
        List<Rectangle> way = new ArrayList<>();
        ForestTeethDenRoute hero = new ForestTeethDenRoute(level);
        for (int f = 0; f < LONGEST && !level.atRoomExit(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(level, h.held, h.pressed);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), "nothing hits him on the learned way");
            Rectangle body = new Rectangle(level.player.hitboxBounds());
            way.add(body);
            if (!level.player.isOnGround()) continue;
            float top = Math.max(body.y - JUMP, solidOver(level, body.x - STEP_ASIDE, body.x + body.width + STEP_ASIDE, body.y));
            way.add(new Rectangle(body.x - STEP_ASIDE, top, body.width + 2 * STEP_ASIDE, body.y + body.height - top));
        }
        assertTrue(level.atRoomExit(), "the learned way leaves");
        return way;
    }

    private static float solidOver(Level level, float from, float to, float y) {
        float under = level.ground.bounds().y;
        for (var b : level.ground.collisionBlocks) {
            float bottom = b.getY() + b.getHeight();
            if (!b.isPlatform() && b.getX() < to && b.getX() + b.getWidth() > from && bottom <= y + 0.5f) under = Math.max(under, bottom);
        }
        return under;
    }

    @Test void theDenHoldsFiveWolvesTwelveBatsTwelveSwarmsAndSixStones() {
        Level level = den();
        int wolves = 0, bats = 0, swarms = 0, stones = 0;
        for (var o : level.objects) {
            if (o instanceof Wolf) wolves++;
            if (o instanceof Bat) bats++;
            if (o instanceof MosquitoSwarm) swarms++;
            if (o instanceof FallingStone) stones++;
        }
        assertEquals(List.of(5, 12, 12, 6), List.of(wolves, bats, swarms, stones), "wolves, bats, swarms, stones");
    }

    @Test void halfOfTheBatsAndHalfOfTheSwarmsThreatenOnTheLearnedWay() {
        Level level = den();
        List<Enemy<?>> flyers = flyers(level);
        List<Integer> ids = ids(level);
        List<Rectangle> reaches = reaches(level), way = wayOf(den());
        int bats = 0, swarms = 0;
        Set<Integer> threats = new TreeSet<>();
        for (int k = 0; k < flyers.size(); k++) {
            if (way.stream().noneMatch(reaches.get(k)::overlaps)) continue;
            threats.add(ids.get(k));
            if (flyers.get(k) instanceof Bat) bats++; else swarms++;
        }
        assertEquals(new TreeSet<>(THREATS), threats, "the flyers that threaten on the learned way, by object id");
        assertEquals(List.of(6, 6), List.of(bats, swarms), "threatening bats, swarms");
    }

    /** Wherever he stands in the den, with any jump: the harmless half never comes where his head can be, and the page's perch is clear. */
    @Test void theOtherHalfNeverComesWhereTheHeroCanBe() {
        CaveReach.Arc arc = CaveReach.measure(den(), h);
        float high = 0;
        for (float over : arc.over()) high = Math.max(high, over);
        assertEquals(JUMP, high, 1, "the measured jump is a full one");
        Level level = den();
        List<Integer> ids = ids(level);
        List<Rectangle> reaches = reaches(level);
        float roomX = level.ground.bounds().x, roomY = level.ground.bounds().y;
        CaveReach hero = CaveReach.of(den(), h, arc);
        List<String> problems = new ArrayList<>();
        for (int k = 0; k < ids.size(); k++) if (!THREATS.contains(ids.get(k))) {
            Rectangle kills = reaches.get(k), here = new Rectangle(kills.x - roomX, kills.y - roomY, kills.width, kills.height);
            if (hero.touches(here)) problems.add("flyer " + ids.get(k) + " kills down to y " + (here.y + here.height) + " over x " + here.x + " to " + (here.x + here.width)
                + ", his head comes up to " + hero.head(here.x, here.x + here.width));
        }
        assertEquals(List.of(), problems);
    }

    /** They fill the air like animals, not like a grid: no two fly the same line. */
    @Test void noTwoFlyersFlyAlike() {
        List<Rectangle> reaches = reaches(den());
        for (int a = 0; a < reaches.size(); a++) for (int b = a + 1; b < reaches.size(); b++) assertNotEquals(reaches.get(a), reaches.get(b));
    }

    // ---- the stones ----

    /** The room y a stone lands on: the top of the highest platform under its column, or the floor. */
    private static float landing(Level level, FallingStone s) {
        float mid = s.bodyBounds().x + s.bodyBounds().width / 2, top = 304;
        for (var b : level.ground.collisionBlocks) {
            float y = b.getY() - level.ground.bounds().y;
            if (b.isPlatform() && mid >= b.getX() && mid < b.getX() + b.getWidth() && y < top) top = y;
        }
        return top;
    }

    @Test void theStonesHangFromTheCeilingInGroupsWithAPlaceToStandBetween() {
        Level level = den();
        List<FallingStone> stones = stones(level);
        assertEquals(6, stones.size());
        int row = 1;
        for (int i = 0; i < stones.size(); i++) {
            FallingStone s = stones.get(i);
            assertEquals(48, s.lipBounds().y, 0.01f, "the lip on the ceiling's underside");
            assertTrue(s.bodyBounds().x - level.ground.bounds().x >= 160, "none over the landing ledge");
            if (i == 0) continue;
            FallingStone left = stones.get(i - 1);
            String where = "between the stones at x " + Math.round(left.bodyBounds().x - level.ground.bounds().x) + " and " + Math.round(s.bodyBounds().x - level.ground.bounds().x);
            assertTrue(left.lipBounds().x + left.lipBounds().width < s.lipBounds().x, where + ": the lips do not touch");
            float gap = s.bodyBounds().x - (left.bodyBounds().x + STONE);
            row = gap >= ROOM_TO_STAND ? 1 : row + 1;
            assertTrue(row <= 3, where + ": the fourth in a row without a place to stand");
        }
    }

    private Level stonesOnly() {
        Level level = den();
        level.objects.removeIf(o -> !(o instanceof FallingStone));
        return level;
    }

    @Test void aHeroWhoStandsWhereAStoneLandsIsHitByIt() {
        for (int i = 0; i < stones(stonesOnly()).size(); i++) {
            Level level = stonesOnly();
            FallingStone s = stones(level).get(i);
            float ground = level.ground.bounds().y + landing(level, s);
            level.player.position.set(s.bodyBounds().x + s.bodyBounds().width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, ground - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT);
            int frames = 0;
            while (!level.player.isGotHit() && frames++ < 240) level.update(STEP);
            assertTrue(level.player.isGotHit(), "stone at x " + (s.bodyBounds().x - level.ground.bounds().x));
            float warns = landing(level, s) == 304 ? 1.0f : landing(level, s) == 240 ? 0.97f : 0.69f;   // a platform is nearer: the shadow warns as long as the fall to it takes (D300)
            assertTrue(frames * STEP > warns, "the shadow warns first, " + frames * STEP + " s");
        }
    }

    @Test void theLearnedWayLeavesWithTheLongerWarningsToo() throws Exception {
        var longer = TrapWarnings.class.getDeclaredField("longer");
        longer.setAccessible(true);
        for (boolean on : new boolean[]{false, true}) {
            Level level = den();
            longer.setBoolean(h.game().trapWarnings(), on);
            wayOf(level);
        }
        longer.setBoolean(h.game().trapWarnings(), false);
    }
}
