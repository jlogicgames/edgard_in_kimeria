package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Collidable;
import com.jlogicsoftware.kimeria.entity.Sway;
import com.jlogicsoftware.kimeria.entity.items.Actionable;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.HoneyFungus;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.DrawnPixels;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The one-kind {@code Decor} object (#239 step 4, docs/ART_DIRECTION.md section 4): the Tiled type, the brush-past
 * animation, the placement of the bushes in the shipped maps and the absence of any collision.
 *
 * <p>Y grows downward: a bush stands on a floor when {@code y + height} equals the top (y) of a solid block under it.
 */
class DecorTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** Bushes authored per shipped map (docs/ART_DIRECTION.md, placement table). */
    private static final Map<String, Integer> BUSHES = Map.of("forest-0", 12, "forest-1", 4, "forest-2", 10, "forest-3", 0, "forest-4", 1);
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private Decor bush() { return new Decor(harness.assets(), "bush", 100, 296, 32, 24, false); }

    private static Rectangle hero(float x) { return new Rectangle(x, 270, HeroBody.W, HeroBody.H + HeroBody.TOP); }

    private static TiledObject object(String kind) {
        TiledObject o = new TiledObject();
        o.id = 7; o.name = "Bush"; o.type = "Decor"; o.x = 100; o.y = 296; o.width = 32; o.height = 24;
        if (kind != null) o.properties.put("kind", kind);
        return o;
    }

    @Test void theBushKindLoadsAndAnUnknownOrMissingKindFailsTheLoad() {
        assertEquals(java.util.Set.of("bush", "flowers", "flower-one", "flower-tall", "flower-two", "lookalike", "trunk", "trunk-knot", "snag", "crown-droop", "crown-broad", "crown-round",
            "crown-droop-fine", "crown-broad-fine", "crown-round-fine"), Decor.kindNames());
        assertEquals(Decor.FRAMES, Decor.fromMap(harness.assets(), object("Bush"), "x").frameCount());
        var unknown = assertThrows(IllegalArgumentException.class, () -> Decor.fromMap(harness.assets(), object("tree"), "'Bush' [7]"));
        assertTrue(unknown.getMessage().contains("Decor 'Bush' [7]") && unknown.getMessage().contains("tree"), unknown.getMessage());
        assertThrows(IllegalArgumentException.class, () -> Decor.fromMap(harness.assets(), object(null), "x"));
        TiledObject flat = object("bush"); flat.width = 0;
        assertThrows(IllegalArgumentException.class, () -> Decor.fromMap(harness.assets(), flat, "x"));
    }

    /** D119: a bush sways for every actor moving through it, not only the hero (here a crawling beetle, hero far away). */
    @Test void aMonsterWalkingThroughABushMakesItSway() {
        harness.playSounds = false;
        Level level = harness.roomOf("beetle-test", 0);
        Decor bush = new Decor(harness.assets(), "bush", 280, 296, 32, 24, false);
        level.decor.add(bush);
        level.player.position.set(32, level.player.position.y);
        boolean swayed = false;
        for (int f = 0; f < 60 * 8 && !swayed; f++) { level.update(STEP); harness.pressed.clear(); swayed = bush.playing(); }
        assertTrue(swayed, "the beetle patrolling through the bush brushed it");
    }

    @Test void aWalkingHeroStartsTheBrushOnceAndItRestartsOnlyWhenFinished() {
        Decor d = bush();
        assertEquals(0, d.frameIndex());
        d.notice(hero(110), 100);
        assertTrue(d.playing());
        assertEquals(1, d.frameIndex());
        // Noticing again while playing must not restart: the animation reaches its end on schedule (3 frames of 0.25 s, D291).
        List<Integer> seen = new ArrayList<>(List.of(1));
        int frames = 0;
        while (d.playing() && frames < 60) {
            d.notice(hero(110), 100);
            d.update(STEP);
            frames++;
            if (d.playing() && seen.get(seen.size() - 1) != d.frameIndex()) seen.add(d.frameIndex());
        }
        assertEquals(List.of(1, 2, 3), seen, "brush1, brush2, settle");
        assertEquals(45, frames, 1, "0.75 s in total, not stretched by the repeated notices");
        assertEquals(0, d.frameIndex(), "back to the rest frame");
        // The hero is still walking through it, so it starts again, but only now that it has finished.
        d.notice(hero(110), 100);
        assertTrue(d.playing());
    }

    @Test void aStandingHeroOrOneBesideTheVisibleBodyStartsNothing() {
        // The bush rectangle is x 100..132, y 296..320; its drawn body is x 103..130, y 302..320 (Decor.BODY_INSET_*).
        Decor d = bush();
        d.notice(hero(110), 0);
        assertFalse(d.playing(), "standing inside the bush");
        d.notice(hero(100 + 32 - Decor.BODY_INSET_RIGHT), 100);
        assertFalse(d.playing(), "touching the right edge of the body, still beside it");
        d.notice(hero(100 + 32), 100);
        assertFalse(d.playing(), "in the empty right margin of the frame");
        d.notice(hero(100 + Decor.BODY_INSET_LEFT - HeroBody.W), 100);
        assertFalse(d.playing(), "touching the left edge of the body");
        d.notice(hero(100 - HeroBody.W - 6), 100);
        assertFalse(d.playing(), "6 px to the left, where the old widened zone started the shake");
        d.notice(new Rectangle(110, 296 + 24, HeroBody.W, HeroBody.H), 100);
        assertFalse(d.playing(), "below the floor line");
        d.notice(new Rectangle(110, 296 + Decor.BODY_INSET_TOP - HeroBody.H, HeroBody.W, HeroBody.H), 100);
        assertFalse(d.playing(), "above the top of the body");
    }

    @Test void aHeroOverlappingTheVisibleBodyStartsTheBrushHeadingDecidesTheLean() {
        Decor d = bush();
        d.notice(hero(100 + 32 - Decor.BODY_INSET_RIGHT - 1), 100);
        assertTrue(d.playing(), "one pixel into the body from the right");
        d = bush();
        d.notice(hero(100 + Decor.BODY_INSET_LEFT - HeroBody.W + 1), -100);
        assertTrue(d.playing(), "one pixel into the body from the left");
        d = bush();
        d.notice(new Rectangle(110, 296 + Decor.BODY_INSET_TOP - HeroBody.H + 1, HeroBody.W, HeroBody.H), 100);
        assertTrue(d.playing(), "the hero's feet one pixel into the body from above");
    }

    @Test void pauseFreezesTheBrush() {
        Decor d = bush();
        d.notice(hero(110), 100);
        d.update(STEP);
        int frame = d.frameIndex();
        // A paused game never calls update, so nothing may advance on its own.
        for (int i = 0; i < 100; i++) d.notice(hero(110), 100);
        assertEquals(frame, d.frameIndex());
        assertTrue(d.playing());
    }

    @Test void aHeroWalkingPastABushInTheRealLevelStartsItsBrush() {
        Level level = harness.roomOf("forest-0", 0);
        Decor first = level.decor.stream().filter(d -> "bush".equals(d.kind())).min((a, b) -> Float.compare(a.getX(), b.getX())).orElseThrow(); // a bush, not a tree (#635) or the flowers (#833)
        level.player.position.x = first.getX() - 60;
        level.player.position.y = first.getY() + first.getHeight() - level.player.getHeight();
        int starts = 0;
        boolean was = false;
        harness.held.add(Input.Keys.D);
        for (int i = 0; i < 360; i++) {
            level.update(STEP);
            if (first.playing() && !was) starts++;
            was = first.playing();
        }
        harness.held.clear();
        assertTrue(level.player.getX() > first.getX() + first.getWidth(), "the hero walked right through the bush");
        assertTrue(starts >= 1, "the brush must start while the hero passes");
        assertTrue(starts <= 2, "a pass of about a second restarts at most once, only after finishing");
    }

    /** The bush never rotates (author, 2026-12-15, D291): whoever passes, its draw is an upright frame on the floor line, each brush frame held 0.25 s. */
    @Test void theBushNeverRotatesAndHoldsEachBrushFrameForAQuarterOfASecond() {
        for (boolean left : new boolean[] {false, true}) {
            Decor d = bush();
            DrawLog log = new DrawLog();
            int[] held = new int[Decor.FRAMES];
            d.notice(hero(110), left ? -100 : 100);
            for (int f = 0; f < 60; f++) {
                d.render(log);
                assertEquals(0, log.lastPlace.m01, 0f, "upright");
                assertEquals(0, log.lastPlace.m10, 0f, "upright");
                assertEquals(FLOOR_LINE, new DrawnPixels(log, 32, 24).bottom, 0f, "on the floor line");
                assertEquals(0, d.swayAngle(), 0f);
                held[d.frameIndex()]++;
                d.update(STEP);
            }
            for (int i = 1; i < Decor.FRAMES; i++) assertEquals(15, held[i], 1, "frame " + i);
            assertFalse(d.playing(), "still again");
        }
    }

    @Test void everyShippedBushStandsOnAFloorHasNoCollisionAndIsNotAnObject() {
        assertFalse(Collidable.class.isAssignableFrom(Decor.class) || Actionable.class.isAssignableFrom(Decor.class),
            "a Decor object is neither collidable nor actionable");
        BUSHES.forEach((map, expected) -> {
            int found = 0;
            for (int room = 0; ; room++) {
                Level level = harness.roomOf(map, room);
                final int roomIndex = room;
                for (Decor d : level.decor) {
                    if (!"bush".equals(d.kind())) continue; // the flower kinds (#833, #840, tests below), the static look-alikes (#299) and the tree trunks (#349, Forest1TreeTest) are not bushes
                    found++;
                    Rectangle rect = new Rectangle(d.getX(), d.getY(), d.getWidth(), d.getHeight());
                    String label = map + " bush at " + rect;
                    boolean onFloor = false;
                    for (CollisionBlock block : level.ground.collisionBlocks) {
                        Rectangle b = new Rectangle(block.getX(), block.getY(), block.getWidth(), block.getHeight());
                        assertFalse(block.isActive() && !block.isQuickSand() && rect.overlaps(b),
                            label + " overlaps a solid block " + b + ": a bush has no collision and must not sink into one");
                        if (!block.isQuickSand() && rect.x < b.x + b.width && b.x < rect.x + rect.width && b.y == rect.y + rect.height) onFloor = true;
                    }
                    assertTrue(onFloor, label + ": y + height must equal the top of a solid block (floor line), world Y grows downward");
                    assertTrue(level.ground.bounds().contains(rect), label + " must lie inside its room");
                    assertEquals(24f, d.getHeight(), label);
                }
                for (var o : level.objects) {
                    assertFalse(o instanceof Decor, "decor is not in the object list that is drawn after the platforms");
                }
                if (!level.hasNextRoom()) break;
            }
            assertEquals(expected, found, map + ": bushes authored");
        });
    }

    @Test void aRoomRebuildRecreatesTheBushesAtTheRestFrame() {
        Level level = harness.roomOf("forest-0", 0);
        int count = level.decor.size();
        assertTrue(count > 0);
        level.decor.get(0).notice(new Rectangle(level.decor.get(0).getX(), level.decor.get(0).getY(), HeroBody.W, HeroBody.H), 100);
        assertTrue(level.decor.get(0).playing());
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(harness.assets(), harness.game(), 0, 0));
        assertEquals(count, level.decor.size(), "cleared and respawned, not accumulated");
        assertFalse(level.decor.get(0).playing());
        assertEquals(0, level.decor.get(0).frameIndex());
    }

    // ---- The flower decoys (#833, #840, D202): the four flower kinds, bright and harmless, sway when someone passes (#1055, D291) and are rare ----

    /** Flower objects authored per shipped map, all four kinds together (docs/ART_DIRECTION.md, "The flower decoy"): 6 in the whole forest (#946 took the one of forest-1-escalators: a pit stands there). */
    private static final Map<String, Integer> FLOWERS = Map.of("forest-0", 4, "forest-1", 2, "forest-2", 0, "forest-3", 0);
    private static final int TOTAL_FLOWERS = 6;
    private static final int MAX_FLOWERS_PER_LEVEL = 8; // tools/check_tiled_links.py FLOWERS_MAX_PER_MAP
    private static final float FLOWERS_LETHAL_GAP = 48f; // tools/check_tiled_links.py FLOWERS_LETHAL_GAP
    private static final float FLOWERS_APART = 32f;      // tools/check_tiled_links.py FLOWERS_APART
    private static final float FLOWERS_STANDING_GAP = 48f; // tools/check_tiled_links.py FLOWERS_STANDING_GAP: checkpoints, entrances, exits
    private static final float FLOWERS_DECOR_GAP = 16f;    // tools/check_tiled_links.py FLOWERS_DECOR_GAP: bushes and trunks
    private static final float FLOWERS_WIDTH = 24f, FLOWERS_HEIGHT = 16f, FLOOR_LINE = 320f;
    /** The four flower kinds and their sheets' sizes (tools/sprite_layouts.py DECOR_SHEETS): kind -> {width, height}. */
    private static final Map<String, float[]> FLOWER_KINDS = Map.of("flowers", new float[] {24, 16}, "flower-one", new float[] {12, 16},
        "flower-tall", new float[] {12, 24}, "flower-two", new float[] {16, 16});
    private static final Map<String, SpriteSheets.Sheet> FLOWER_SHEETS = Map.of("flowers", SpriteSheets.DECOR_FLOWERS, "flower-one", SpriteSheets.DECOR_FLOWER_ONE,
        "flower-tall", SpriteSheets.DECOR_FLOWER_TALL, "flower-two", SpriteSheets.DECOR_FLOWER_TWO);

    private Decor flowers() { return new Decor(harness.assets(), "flowers", 100, FLOOR_LINE - FLOWERS_HEIGHT, FLOWERS_WIDTH, FLOWERS_HEIGHT, false); }

    /** A flower of `kind` at x 100 standing on the floor line with its own sheet's size. */
    private Decor flower(String kind) { return flower(kind, false); }

    private Decor flower(String kind, boolean mirror) {
        float[] size = FLOWER_KINDS.get(kind);
        return new Decor(harness.assets(), kind, 100, FLOOR_LINE - size[1], size[0], size[1], mirror);
    }

    @Test void everyFlowerKindSwaysIsNotStillShowsFrameZeroAndStandsExactlyAtRestWithoutAPasser() {
        assertEquals(java.util.Set.of("flowers", "flower-one", "flower-tall", "flower-two"), FLOWER_KINDS.keySet());
        for (String kind : FLOWER_KINDS.keySet()) {
            Decor d = flower(kind);
            assertTrue(d.brushes(), kind);
            assertFalse(d.isStill(), kind + ": not the static look-alike");
            assertFalse(Decor.isStillKind(kind), kind);
            assertFalse(d.behindTiles(), kind);
            assertEquals(1, d.frameCount(), kind + ": its rest frame is the one that sways, the brush frames of its sheet are not played");
            for (int i = 0; i < 120; i++) {
                d.update(STEP);
                assertFalse(d.playing(), kind);
                assertEquals(0, d.swayAngle(), 0f, kind + ": no motion with no hero");
            }
            for (boolean mirror : new boolean[] {false, true}) assertRestPose(kind, flower(kind, mirror), mirror);
            d.notice(hero(100), 100);
            assertTrue(d.playing(), kind + ": a hero walking through it brushes it");
        }
    }

    /** The rest pose exact: the frame's px on whole px of the world, upright, on the floor line; `mirror` turns it about its own middle. */
    private void assertRestPose(String kind, Decor d, boolean mirror) {
        DrawLog log = new DrawLog();
        d.render(log);
        float w = FLOWER_KINDS.get(kind)[0], h = FLOWER_KINDS.get(kind)[1];
        var at = log.lastPlace;
        assertArrayEquals(new float[] {mirror ? -1 : 1, 0, mirror ? 100 + w : 100, 0, 1, FLOOR_LINE - h}, new float[] {at.m00, at.m01 + 0f, at.m02, at.m10 + 0f, at.m11, at.m12}, 0f, kind);
        assertEquals(0, ((HeadlessLevelHarness.CellRegion) log.lastRegion).sheetX, 0f, kind + ": the rest frame");
    }

    @Test void theFlowersAreNotStillAndNeverMoveAtRest() {
        Decor d = flowers();
        assertTrue(d.brushes());
        assertFalse(d.isStill(), "the flowers are not the static look-alike: they react to the hero");
        assertFalse(Decor.isStillKind("flowers"));
        assertFalse(d.behindTiles());
        // Never glows or pulses at rest: with no hero near, frame 0 for as long as the game runs.
        for (int i = 0; i < 600; i++) {
            d.update(STEP);
            assertFalse(d.playing());
            assertEquals(0, d.swayAngle(), 0f, "the flowers do not move at rest");
        }
        for (int i = 0; i < 60; i++) { d.notice(new Rectangle(400, 300, HeroBody.W, HeroBody.H), 100); d.update(STEP); }
        assertFalse(d.playing(), "a hero far away starts nothing");
        assertEquals(0, d.frameIndex());
    }

    /** One push per arrival (D291): a hero who stays inside adds nothing, one who comes back adds to the swing still under way, the bush's rule apart. */
    @Test void aHeroWalkingThroughAFlowerPushesItOncePerArrivalAndItSettlesExactly() {
        for (String kind : FLOWER_KINDS.keySet()) {
            Decor once = flower(kind), inside = flower(kind), back = flower(kind);
            float peakOnce = 0, peakBack = 0;
            int frames = 0;
            for (int f = 0; f < 300; f++) {
                if (f == 0) once.notice(hero(100), 100);
                if (f < 40) inside.notice(hero(100), 100);
                if (f == 0 || f == 33) back.notice(hero(100), 100);   // 33 frames: one whole swing later, so the pushes add up
                once.update(STEP); inside.update(STEP); back.update(STEP);
                assertEquals(once.swayAngle(), inside.swayAngle(), 0f, kind + ": staying inside pushes it no more");
                peakOnce = Math.max(peakOnce, once.swayAngle());
                peakBack = Math.max(peakBack, back.swayAngle());
                if (once.playing()) frames = f + 1;
            }
            float share = kind.equals("flower-one") || kind.equals("flower-tall") ? 1 : .6f;
            assertEquals(24.9f * share, peakOnce, .3f, kind + ": the first peak");
            assertEquals(3.5f, frames * STEP, .35f, kind + ": seconds to rest");
            assertTrue(peakBack > peakOnce * 1.2f && peakBack <= Sway.MAX_DEGREES * share, kind + ": a second pass adds, up to the cap: " + peakBack);
            assertEquals(0, once.swayAngle(), 0f, kind + ": exactly at rest again");
            assertRestPose(kind, once, false);
            Decor standing = flower(kind);
            standing.notice(hero(100), 0);
            standing.update(STEP);
            assertFalse(standing.playing(), kind + ": a standing hero does not move it");
        }
    }

    @Test void theFlowersLeanTheWayTheHeroIsHeadingAlsoMirrored() {
        for (String kind : FLOWER_KINDS.keySet()) for (boolean mirror : new boolean[] {false, true}) for (boolean left : new boolean[] {false, true}) {
            float w = FLOWER_KINDS.get(kind)[0], h = FLOWER_KINDS.get(kind)[1];
            Decor d = flower(kind, mirror);
            DrawLog log = new DrawLog();
            d.notice(hero(100), left ? -100 : 100);
            for (int f = 0; f < 8; f++) d.update(STEP);   // the first peak, after about a quarter of a swing
            d.render(log);
            float top = log.lastPlace.m00 * w / 2 + log.lastPlace.m02 - (100 + w / 2);   // where the middle of the frame's top edge went
            float want = h * .42f * (kind.equals("flower-one") || kind.equals("flower-tall") ? 1 : .61f);
            assertEquals(left ? -want : want, top, 1f, kind + " mirror " + mirror + ": its top goes " + want + " px the way the hero heads");
        }
    }

    /**
     * Over the whole swing, at every angle up to the cap either way, mirrored or not (D291): its roots go at
     * most 1 px under the floor line, and it stays within 12 px of its frame, so the 48 px it keeps from lethal objects and standing places hold.
     */
    @Test void aSwayingFlowerKeepsItsRootsAndItsPlace() throws Exception {
        var angle = Sway.class.getDeclaredField("angle");
        angle.setAccessible(true);
        var sway = Decor.class.getDeclaredField("sway");
        sway.setAccessible(true);
        for (String kind : FLOWER_KINDS.keySet()) for (boolean mirror : new boolean[] {false, true}) {
            int w = (int) FLOWER_KINDS.get(kind)[0], h = (int) FLOWER_KINDS.get(kind)[1];
            Decor d = flower(kind, mirror);
            DrawLog log = new DrawLog();
            float cap = Sway.MAX_DEGREES * (kind.equals("flower-one") || kind.equals("flower-tall") ? 1 : Decor.WIDE_SWAY);
            for (float a = -cap; a <= cap; a += .25f) {
                angle.setFloat(sway.get(d), a);
                d.render(log);
                DrawnPixels p = new DrawnPixels(log, w, h);
                String label = kind + " mirror " + mirror + " at " + a;
                assertTrue(p.bottom <= FLOOR_LINE + 1, label + ": roots at " + p.bottom);
                assertTrue(p.left >= 100 - 12 && p.right <= 100 + w + 12 && p.top >= FLOOR_LINE - h - 12, label + ": inside its frame grown by 12 px");
            }
        }
    }

    /** A monster walking through a flower sways it (D119), the way it heads, and one that stays inside pushes once. */
    @Test void aMonsterPassingSwaysAFlowerTheWayItHeads() {
        harness.playSounds = false;
        Level level = harness.roomOf("beetle-test", 0);
        Decor tall = new Decor(harness.assets(), "flower-tall", 280, 296, 12, 24, false);
        level.decor.add(tall);
        level.player.position.set(32, level.player.position.y);
        int pushes = 0;
        for (int f = 0; f < 60 * 8 && pushes == 0; f++) {
            level.update(STEP);
            harness.pressed.clear();
            if (tall.playing()) {
                pushes++;
                float heading = 0;
                for (var o : level.objects) if (o instanceof com.jlogicsoftware.kimeria.entity.enemy.Beetle b) heading = Math.signum(b.velocity.x);
                assertEquals(heading, Math.signum(tall.swayAngle()), 0f, "it leans the way the beetle crawls");
            }
        }
        assertEquals(1, pushes, "the beetle crawling through it moved it");
        float peak = 0;
        for (int f = 0; f < 12; f++) { level.update(STEP); peak = Math.max(peak, Math.abs(tall.swayAngle())); }
        assertEquals(24.9f, peak, .3f, "one push, though the slow beetle is inside for many frames");
    }

    /** A monster pushes a flower at every arrival, also while it still sways, and neither the hero nor a monster hides the other's arrival (D291). */
    @Test void theHeroAndAMonsterPushAFlowerApartAndAgainWhileItSways() {
        Decor d = flower("flower-tall", false);
        Rectangle in = hero(100), out = hero(300);
        for (int arrival = 0; arrival < 3; arrival++) {
            d.noticeMonster(in, 60);
            float one = speedAfterAStep(d);
            assertTrue(one > 0, "arrival " + arrival + ": pushed right");
            d.noticeMonster(in, 60);
            assertTrue(speedAfterAStep(d) < one, "still inside: no second push");
            for (int f = 0; f < 15 || d.swayAngle() > 0; f++) { d.noticeMonster(out, 60); d.update(STEP); }
            assertTrue(d.playing(), "it still sways at the next arrival");
        }
        for (boolean heroFirst : new boolean[] {true, false}) {
            Decor f = flower("flower-tall", false);
            if (heroFirst) f.notice(in, 60); else f.noticeMonster(in, 60);
            float one = speedAfterAStep(f);
            f.notice(in, 60);
            f.noticeMonster(in, 60);
            assertTrue(speedAfterAStep(f) > one * 1.5f, "the second passer pushes too, the hero first: " + heroFirst);
        }
    }

    /** One frame; how far the sway went in it. */
    private static float speedAfterAStep(Decor d) {
        float before = d.swayAngle();
        d.update(STEP);
        return d.swayAngle() - before;
    }

    /** Through the level too a monster's arrival pushes a flower that still sways: the second arrival swings it further than the first alone does. */
    @Test void aMonsterPushesAStillSwayingFlowerAgainThroughTheLevel() {
        float again = peakAfterAPush(true), alone = peakAfterAPush(false);
        assertTrue(again > alone + 5, "the second arrival adds to the swing: " + again + " and without it " + alone);
    }

    /** The beetle walks into the flower, is taken away until the swing comes back the way it first went, and is put back or not; the widest the flower then leans. */
    private float peakAfterAPush(boolean comesBack) {
        harness.playSounds = false;
        Level level = harness.roomOf("beetle-test", 0);
        Decor tall = new Decor(harness.assets(), "flower-tall", 280, 296, 12, 24, false);
        level.decor.add(tall);
        level.player.position.set(32, level.player.position.y);
        com.jlogicsoftware.kimeria.entity.enemy.Beetle beetle = null;
        for (var o : level.objects) if (o instanceof com.jlogicsoftware.kimeria.entity.enemy.Beetle b) beetle = b;
        for (int f = 0; f < 60 * 8 && !tall.playing(); f++) { level.update(STEP); harness.pressed.clear(); }
        assertTrue(tall.playing(), "the beetle reaches the flower");
        float in = beetle.position.x, side = Math.signum(tall.swayAngle());
        // Away until the flower has swung over to the other side and is on its way back, where a push the same way adds to it.
        for (int f = 0; f < 15 || tall.swayAngle() * side > 0; f++) { beetle.position.x = in + 100; level.update(STEP); }
        while (tall.swayAngle() * side <= 0) { beetle.position.x = in + 100; level.update(STEP); }
        assertTrue(tall.playing(), "it still sways");
        float peak = 0;
        for (int f = 0; f < 40; f++) {
            beetle.position.x = comesBack ? in : in + 100;
            level.update(STEP);
            peak = Math.max(peak, Math.abs(tall.swayAngle()));
        }
        return peak;
    }

    /**
     * Each brushing kind has its own body insets (the bush keeps exactly its measured ones: x 3..30, y 6..24 of 32x24; the clump fills
     * its whole 24x16 frame, so every inset is 0; the three single flowers (#840) have one pixel of empty column or row, measured over
     * all four frames). Measured on the baked sheets, and pinned here by the hero's box at each edge.
     */
    @Test void eachBrushingKindHasItsOwnBodyInsets() throws Exception {
        assertEquals(3f, Decor.BODY_INSET_LEFT);
        assertEquals(2f, Decor.BODY_INSET_RIGHT);
        assertEquals(6f, Decor.BODY_INSET_TOP);
        assertEquals(0f, Decor.FLOWERS_INSET_LEFT);
        assertEquals(0f, Decor.FLOWERS_INSET_RIGHT);
        assertEquals(0f, Decor.FLOWERS_INSET_TOP);
        // The opaque pixels of the four frames together, measured on the shipped sheets: {frames, minX, minY, maxX, maxY}.
        assertArrayEquals(new int[] {Decor.FRAMES, 3, 6, 30, 24}, opaqueBody(SpriteSheets.DECOR_BUSH, Decor.FRAMES), "the bush body: x 3..30, y 6..24");
        assertArrayEquals(new int[] {Decor.FRAMES, 0, 0, 24, 16}, opaqueBody(SpriteSheets.DECOR_FLOWERS, Decor.FRAMES), "the clump body fills the 24x16 frame");
        assertArrayEquals(new int[] {Decor.FRAMES, 1, 1, 12, 16}, opaqueBody(SpriteSheets.DECOR_FLOWER_ONE, Decor.FRAMES), "flower-one body: x 1..12, y 1..16 of 12x16");
        assertArrayEquals(new int[] {Decor.FRAMES, 1, 1, 12, 24}, opaqueBody(SpriteSheets.DECOR_FLOWER_TALL, Decor.FRAMES), "flower-tall body: x 1..12, y 1..24 of 12x24");
        assertArrayEquals(new int[] {Decor.FRAMES, 0, 1, 16, 16}, opaqueBody(SpriteSheets.DECOR_FLOWER_TWO, Decor.FRAMES), "flower-two body: x 0..16, y 1..16 of 16x16");
        assertEquals(1f, Decor.FLOWER_ONE_INSET_LEFT); assertEquals(0f, Decor.FLOWER_ONE_INSET_RIGHT); assertEquals(1f, Decor.FLOWER_ONE_INSET_TOP);
        assertEquals(1f, Decor.FLOWER_TALL_INSET_LEFT); assertEquals(0f, Decor.FLOWER_TALL_INSET_RIGHT); assertEquals(1f, Decor.FLOWER_TALL_INSET_TOP);
        assertEquals(0f, Decor.FLOWER_TWO_INSET_LEFT); assertEquals(0f, Decor.FLOWER_TWO_INSET_RIGHT); assertEquals(1f, Decor.FLOWER_TWO_INSET_TOP);
        // The pins above are the insets in use: for each flower kind, its own box edges: touching starts nothing, one pixel into the body does.
        float[][] insets = {{0, 0, 0}, {1, 0, 1}, {1, 0, 1}, {0, 0, 1}}; // left, right, top, in the order of the kinds below
        String[] kinds = {"flowers", "flower-one", "flower-tall", "flower-two"};
        for (int k = 0; k < kinds.length; k++) {
            String kind = kinds[k];
            float w = FLOWER_KINDS.get(kind)[0], h = FLOWER_KINDS.get(kind)[1], left = insets[k][0], right = insets[k][1], top = insets[k][2];
            Decor d = flower(kind);
            d.notice(hero(100 + w - right), 100);
            assertFalse(d.playing(), kind + ": touching the right edge of the body");
            d.notice(hero(100 + left - HeroBody.W), 100);
            assertFalse(d.playing(), kind + ": touching the left edge of the body");
            d.notice(new Rectangle(100, FLOOR_LINE - h + top - HeroBody.H, HeroBody.W, HeroBody.H), 100);
            assertFalse(d.playing(), kind + ": standing on the top edge of the body");
            d.notice(hero(100 + w - right - 1), 100);
            assertTrue(d.playing(), kind + ": one pixel into the body from the right");
            d = flower(kind);
            d.notice(hero(100 + left - HeroBody.W + 1), -100);
            assertTrue(d.playing(), kind + ": one pixel into the body from the left");
            d = flower(kind);
            d.notice(new Rectangle(100, FLOOR_LINE - h + top - HeroBody.H + 1, HeroBody.W, HeroBody.H), 100);
            assertTrue(d.playing(), kind + ": the feet one pixel into the top of the body");
        }
    }

    /** {frames, minX, minY, maxX, maxY} over the opaque pixels of every frame of a sheet (max exclusive, per-frame x). */
    private int[] opaqueBody(SpriteSheets.Sheet sheet, int frames) throws Exception {
        java.awt.image.BufferedImage png;
        try (var input = getClass().getClassLoader().getResourceAsStream(sheet.path())) {
            assertNotNull(input, sheet.path());
            png = javax.imageio.ImageIO.read(input);
        }
        int w = sheet.width(), h = sheet.height(), minX = w, minY = h, maxX = 0, maxY = 0;
        for (int f = 0; f < frames; f++) for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
            if ((png.getRGB(f * w + x, y) >>> 24) == 0) continue;
            minX = Math.min(minX, x); minY = Math.min(minY, y); maxX = Math.max(maxX, x + 1); maxY = Math.max(maxY, y + 1);
        }
        assertEquals(frames * w, png.getWidth(), sheet.path() + " is one strip of " + frames + " frames");
        return new int[] {frames, minX, minY, maxX, maxY};
    }

    @Test void theShippedFlowersAreRareStandOnTheFloorKeepApartAndComeAfterTheFirstHarmlessFungus() {
        java.util.Map<String, Integer> perKind = new java.util.TreeMap<>();
        FLOWERS.forEach((map, expected) -> {
            int found = 0;
            List<Rectangle> placed = new ArrayList<>();
            String previousKind = null; // the flowers in play order (room by room, then by x): neighbours are never of one kind
            float firstHarmlessFungusX = Float.MAX_VALUE;
            for (int room = 0; ; room++) {
                Level level = harness.roomOf(map, room);
                final int roomIndex = room;
                placed.clear(); // each room has its own coordinates (#977), and a fungus met in an earlier room comes before all of this one
                if (firstHarmlessFungusX != Float.MAX_VALUE) firstHarmlessFungusX = -Float.MAX_VALUE;
                for (var o : level.objects) if (o instanceof HoneyFungus f) firstHarmlessFungusX = Math.min(firstHarmlessFungusX, f.getX() + f.getWidth());
                List<Decor> inOrder = new ArrayList<>(level.decor);
                inOrder.sort((a, b) -> Float.compare(a.getX(), b.getX()));
                for (Decor d : inOrder) {
                    if (!FLOWER_KINDS.containsKey(d.kind())) continue;
                    found++;
                    assertNotEquals(previousKind, d.kind(), map + ": two flowers of one kind back to back in play order at x " + d.getX());
                    previousKind = d.kind();
                    perKind.merge(d.kind(), 1, Integer::sum);
                    Rectangle rect = new Rectangle(d.getX(), d.getY(), d.getWidth(), d.getHeight());
                    String label = map + " " + d.kind() + " at " + rect;
                    assertEquals(FLOWER_KINDS.get(d.kind())[0], d.getWidth(), label + ": its sheet's width");
                    assertEquals(FLOWER_KINDS.get(d.kind())[1], d.getHeight(), label + ": its sheet's height");
                    assertEquals(FLOWER_SHEETS.get(d.kind()).width(), d.getWidth(), label);
                    assertEquals(FLOWER_SHEETS.get(d.kind()).height(), d.getHeight(), label);
                    for (Rectangle other : placed) {
                        assertFalse(new Rectangle(rect.x - FLOWERS_APART / 2, rect.y - FLOWERS_APART / 2, rect.width + FLOWERS_APART, rect.height + FLOWERS_APART)
                            .overlaps(new Rectangle(other.x - FLOWERS_APART / 2, other.y - FLOWERS_APART / 2, other.width + FLOWERS_APART, other.height + FLOWERS_APART)),
                            label + " lies within " + FLOWERS_APART + " px of the flowers at " + other);
                    }
                    placed.add(rect);
                    // Nobody walks through a decoy to save, to start or to leave: 48 px edge to edge from checkpoints, the entrance body and the exit.
                    Rectangle grown = new Rectangle(rect.x - FLOWERS_STANDING_GAP, rect.y - FLOWERS_STANDING_GAP, rect.width + 2 * FLOWERS_STANDING_GAP, rect.height + 2 * FLOWERS_STANDING_GAP);
                    for (var o : level.objects) {
                        if (o instanceof com.jlogicsoftware.kimeria.entity.environment.Checkpoint cp) {
                            assertFalse(grown.overlaps(new Rectangle(cp.position.x, cp.position.y, cp.size.x, cp.size.y)), label + " lies within 48 px of a checkpoint at " + cp.position);
                        }
                    }
                    var layout = level.roomLayout.rooms.get(roomIndex);
                    Rectangle entrance = new Rectangle(layout.entrance().x + com.jlogicsoftware.kimeria.entity.player.Player.BODY_OFFSET_X,
                        layout.entrance().y + com.jlogicsoftware.kimeria.entity.player.Player.BODY_OFFSET_Y, HeroBody.W, HeroBody.H);
                    assertFalse(grown.overlaps(entrance), label + " lies within 48 px of the room entrance " + entrance);
                    if (layout.exit() != null) assertFalse(grown.overlaps(layout.exit()), label + " lies within 48 px of the room exit " + layout.exit());
                    // 16 px from every bush or trunk, and never inside one
                    for (Decor other : level.decor) {
                        if (FLOWER_KINDS.containsKey(other.kind())) continue;
                        Rectangle o = new Rectangle(other.getX() - FLOWERS_DECOR_GAP, other.getY() - FLOWERS_DECOR_GAP, other.getWidth() + 2 * FLOWERS_DECOR_GAP, other.getHeight() + 2 * FLOWERS_DECOR_GAP);
                        assertFalse(o.overlaps(rect), label + " lies within 16 px of the " + other.kind() + " at " + other.getX());
                    }
                    boolean onFloor = false;
                    for (CollisionBlock block : level.ground.collisionBlocks) {
                        Rectangle b = new Rectangle(block.getX(), block.getY(), block.getWidth(), block.getHeight());
                        assertFalse(block.isActive() && !block.isQuickSand() && rect.overlaps(b), label + " sinks into a solid block " + b);
                        if (!block.isQuickSand() && rect.x < b.x + b.width && b.x < rect.x + rect.width && b.y == rect.y + rect.height) onFloor = true;
                    }
                    assertTrue(onFloor, label + ": y + height must equal the top of a solid block (floor line), world Y grows downward");
                    // Doubting a flower must never cost a life: unbroken floor FLOWERS_LETHAL_GAP either side, no pit edge or floor end within a hesitant step.
                    Rectangle bounds = level.ground.bounds(); // the room's wall closes the floor: a floor end at the wall is no pit
                    float covered = Math.max(rect.x - FLOWERS_LETHAL_GAP, bounds.x);
                    for (int pass = 0; pass < level.ground.collisionBlocks.size(); pass++) {
                        for (CollisionBlock block : level.ground.collisionBlocks) {
                            if (block.isQuickSand() || Math.abs(block.getY() - (rect.y + rect.height)) > 0.5f) continue;
                            if (block.getX() <= covered + 0.5f) covered = Math.max(covered, block.getX() + block.getWidth());
                        }
                    }
                    assertTrue(covered >= Math.min(rect.x + rect.width + FLOWERS_LETHAL_GAP, bounds.x + bounds.width), label + ": solid floor must run " + FLOWERS_LETHAL_GAP + " px either side of the flowers (floor covered to x " + covered + ")");
                    assertTrue(level.ground.bounds().contains(rect), label + " must lie inside its room");
                    for (var o : level.objects) {
                        if (o instanceof FungusTrap f) assertFalse(rect.overlaps(f.triggerZone()), label + " lies on the zone of " + f.getClass().getSimpleName());
                    }
                    if (map.equals("forest-0")) {
                        assertTrue(d.getX() >= firstHarmlessFungusX, label + " lies to the right of the first harmless honey fungus (x " + firstHarmlessFungusX + ")");
                    }
                }
                if (!level.hasNextRoom()) break;
            }
            assertEquals(expected, found, map + ": flowers authored");
            assertTrue(found <= MAX_FLOWERS_PER_LEVEL, map + ": at most eight per map");
        });
        assertEquals(TOTAL_FLOWERS, FLOWERS.values().stream().mapToInt(Integer::intValue).sum(), "six flowers of the four kinds in the whole forest");
        assertEquals(java.util.Set.of("flowers", "flower-one", "flower-tall", "flower-two"), perKind.keySet(), "every kind is met in the shipped forest");
        assertEquals(TOTAL_FLOWERS, perKind.values().stream().mapToInt(Integer::intValue).sum());
    }

    /** The first harmless honey fungus of forest-0 is `forest-0-lever`'s (x 150); the flowers stand in a later room of the same map. */
    @Test void forestZeroMeetsTheHarmlessFungusBeforeTheFlowers() {
        Level first = harness.roomOf("forest-0", 0);
        float fungus = first.objects.stream().filter(o -> o instanceof HoneyFungus).map(o -> ((HoneyFungus) o).getX()).min(Float::compare).orElseThrow();
        assertEquals(150f, fungus, "the first harmless honey fungus of the forest, in forest-0-lever");
        assertTrue(first.decor.stream().noneMatch(d -> FLOWER_KINDS.containsKey(d.kind())), "no flowers of any kind in the room that holds the first fungus");
    }

    // ---- Static look-alike mushrooms (#299): the "lookalike" kind, a pale cap-and-stem tuft that never reacts ----

    /** Static look-alikes authored per shipped map: one, in forest-2 only (docs/ORIGINAL_TRAPS.md, "Static look-alikes"). */
    private static final Map<String, Integer> LOOKALIKES = Map.of("forest-0", 0, "forest-1", 0, "forest-2", 1, "forest-3", 0);
    private static final int MAX_STILL_PER_LEVEL = 2;
    private static final float LOOKALIKE_WIDTH = 24f, LOOKALIKE_HEIGHT = 16f;

    private Decor lookalike() { return new Decor(harness.assets(), "lookalike", 100, 304, LOOKALIKE_WIDTH, LOOKALIKE_HEIGHT, false); }

    @Test void theLookAlikeIsOneStillFrameThatNeverMoves() {
        Decor d = lookalike();
        assertTrue(d.isStill());
        assertFalse(bush().isStill());
        assertFalse(d.brushes(), "a still kind never brushes");
        assertTrue(bush().brushes());
        assertEquals(1, d.frameCount());
        assertEquals(0, d.frameIndex());
        // The hero walks right through it, any number of times: no state change at all, and updates change nothing either.
        for (int i = 0; i < 120; i++) {
            d.notice(new Rectangle(104, 282, 11, 48), 100);
            d.notice(new Rectangle(104, 282, 11, 48), -100);
            d.update(STEP);
            assertFalse(d.playing(), "motion is the cue that an active mushroom is alive; the static one has none");
            assertEquals(0, d.frameIndex());
        }
        assertTrue(Decor.isStillKind("lookalike") && Decor.isStillKind("Lookalike"));
        assertFalse(Decor.isStillKind("bush") || Decor.isStillKind("tree"));
    }

    @Test void theShippedStaticLookAlikesComeAfterBothActiveMushroomsAndSitOnNoZoneOrFloorGap() {
        LOOKALIKES.forEach((map, expected) -> {
            int found = 0;
            for (int room = 0; ; room++) {
                Level level = harness.roomOf(map, room);
                final int roomIndex = room;
                for (Decor d : level.decor) {
                    if (!d.isStill()) continue;
                    found++;
                    Rectangle rect = new Rectangle(d.getX(), d.getY(), d.getWidth(), d.getHeight());
                    String label = map + " look-alike mushroom at " + rect;
                    assertEquals(LOOKALIKE_HEIGHT, d.getHeight(), label);
                    boolean onFloor = false;
                    for (CollisionBlock block : level.ground.collisionBlocks) {
                        Rectangle b = new Rectangle(block.getX(), block.getY(), block.getWidth(), block.getHeight());
                        if (!block.isQuickSand() && rect.x < b.x + b.width && b.x < rect.x + rect.width && b.y == rect.y + rect.height) onFloor = true;
                    }
                    assertTrue(onFloor, label + ": the tuft stands on the floor line (world Y grows downward)");
                    float lastActiveRight = 0f;
                    for (var o : level.objects) {
                        if (!(o instanceof FungusTrap f)) continue;
                        assertFalse(rect.overlaps(f.triggerZone()), label + " lies on the zone of " + f.getClass().getSimpleName() + " at " + f.triggerZone());
                        assertFalse(rect.overlaps(new Rectangle(f.getX(), f.getY(), f.getWidth(), f.getHeight())), label + " covers an active mushroom");
                        lastActiveRight = Math.max(lastActiveRight, f.triggerZone().x + f.triggerZone().width);
                    }
                    // Only after the player has met an active mushroom in this map: forest-2 has the lethal one at x 1672.
                    assertTrue(map.equals("forest-2") && level.objects.stream().anyMatch(o -> o instanceof FalseHoneyFungus),
                        label + ": the first look-alike is in forest-2, in the room that holds the lethal mushroom");
                    assertTrue(d.getX() >= lastActiveRight, label + " lies after the active mushroom's zone, not before it");
                }
                if (!level.hasNextRoom()) break;
            }
            assertEquals(expected, found, map + ": static look-alikes authored");
            assertTrue(found <= MAX_STILL_PER_LEVEL, map + ": one or two per level");
        });
    }

    @Test void aStaticLookAlikeIsNeverAnActiveMushroomObject() {
        assertFalse(FungusTrap.class.isAssignableFrom(Decor.class) || HoneyFungus.class.isAssignableFrom(Decor.class),
            "the static look-alike is a picture, not an object with logic");
    }

    /**
     * #555, D130 (playtest 2 F17: "pale, see-through trees and bushes"): every frame of the tree and bush sheets is solid. Its alpha is
     * 0 or 255, nothing in between, and no transparent pixel is enclosed by the drawing (each one reaches the frame's edge through
     * transparent 4-neighbours), so the background never shows through a trunk, a crown or a bush.
     */
    @Test void theTreesAndBushesAreSolidWithNoTranslucentPixelAndNoHole() throws Exception {
        SpriteSheets.Sheet[] sheets = {SpriteSheets.DECOR_TRUNK, SpriteSheets.DECOR_TRUNK_KNOT, SpriteSheets.DECOR_SNAG,
            SpriteSheets.DECOR_CROWN_DROOP, SpriteSheets.DECOR_CROWN_BROAD, SpriteSheets.DECOR_CROWN_ROUND, SpriteSheets.DECOR_CROWN_DROOP_FINE,
            SpriteSheets.DECOR_CROWN_BROAD_FINE, SpriteSheets.DECOR_CROWN_ROUND_FINE, SpriteSheets.DECOR_BUSH};
        int[] frames = {1, 1, 1, 1, 1, 1, 1, 1, 1, Decor.FRAMES};
        for (int s = 0; s < sheets.length; s++) {
            java.awt.image.BufferedImage png;
            try (var input = getClass().getClassLoader().getResourceAsStream(sheets[s].path())) {
                assertNotNull(input, sheets[s].path());
                png = javax.imageio.ImageIO.read(input);
            }
            int w = sheets[s].width(), h = sheets[s].height();
            for (int f = 0; f < frames[s]; f++) {
                boolean[][] outside = new boolean[w][h];
                java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
                for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
                    int alpha = png.getRGB(f * w + x, y) >>> 24;
                    assertTrue(alpha == 0 || alpha == 255, sheets[s].path() + " frame " + f + " (" + x + "," + y + ") alpha " + alpha);
                    if (alpha == 0 && (x == 0 || y == 0 || x == w - 1 || y == h - 1)) { outside[x][y] = true; open.add(new int[] {x, y}); }
                }
                while (!open.isEmpty()) {
                    int[] p = open.poll();
                    int[][] next = {{p[0] + 1, p[1]}, {p[0] - 1, p[1]}, {p[0], p[1] + 1}, {p[0], p[1] - 1}};
                    for (int[] n : next) {
                        if (n[0] < 0 || n[1] < 0 || n[0] >= w || n[1] >= h || outside[n[0]][n[1]]) continue;
                        if ((png.getRGB(f * w + n[0], n[1]) >>> 24) != 0) continue;
                        outside[n[0]][n[1]] = true;
                        open.add(n);
                    }
                }
                for (int x = 0; x < w; x++) for (int y = 0; y < h; y++)
                    assertFalse((png.getRGB(f * w + x, y) >>> 24) == 0 && !outside[x][y],
                        sheets[s].path() + " frame " + f + ": a hole at (" + x + "," + y + ") shows the background through the drawing");
            }
        }
    }

    /**
     * Crowns per shipped map (#635, D162; docs/ART_DIRECTION.md, decor tier): about one tree per screen. forest-3's two side rooms
     * are caves and hold none (#873).
     */
    /** forest-1: 13 since #973 (the mob room, 1184 px, has a second tree between its two pits; the spider room, 1504 px, a second tree in its added stretch; the route room a tree in its entry stretch, trunk x 11864). */
    private static final Map<String, Integer> CROWNS = Map.of("forest-0", 7, "forest-1", 13, "forest-2", 23, "forest-3", 28, "forest-4", 27);
    private static final Map<String, SpriteSheets.Sheet> CROWN_SHEETS = Map.of("crown-droop", SpriteSheets.DECOR_CROWN_DROOP,
        "crown-broad", SpriteSheets.DECOR_CROWN_BROAD, "crown-round", SpriteSheets.DECOR_CROWN_ROUND,
        "crown-droop-fine", SpriteSheets.DECOR_CROWN_DROOP_FINE, "crown-broad-fine", SpriteSheets.DECOR_CROWN_BROAD_FINE,
        "crown-round-fine", SpriteSheets.DECOR_CROWN_ROUND_FINE);
    /**
     * D162: no opaque crown pixel within 12 px of a gameplay object where it stands at the start (its travel and fall are measured by hand with the
     * placement), in every level (#1091), with two exceptions. The first is the wall that closes the room at its left or right edge (a full-height {@code Wall}
     * from y 0 to the floor line, y 304, {@link #isEdgeWall}): a tree may stand against it, its leaves reaching the room's side (D162); the second is {@code CROWN_SHORT}.
     */
    private static final float CROWN_CLEAR = 12f;
    /**
     * A crown that stands short of {@code CROWN_CLEAR} on purpose, by room and crown, with the least gap the test accepts (11 px). forest-walls' tree A is the
     * climbing tree: its four branches grow from the trunk (D122) and the leap from its top over wall 1 is the room's lesson (D193), so the tree cannot move 8 px
     * without rebuilding the room; every other kind or mirror of the crown comes within 10.8 px of wall 1 or onto the bat, and the leaf is
     * 11 px from wall 1's top corner, 1 px short (the author accepted it, 2026-12-18, #1091).
     */
    private static final Map<String, Float> CROWN_SHORT = Map.of("forest-walls crown-round-fine at x 72.0", 11f);

    /** The wall at the room's left or right edge: 16 px wide, from y 0 to the floor line, flush with the room's side. */
    private static boolean isEdgeWall(Rectangle r, Rectangle room) {
        return r.y == 0 && r.y + r.height == 304f && r.width == 16 && (r.x == room.x || r.x + r.width == room.x + room.width);
    }
    /** The trunk's middle column, from its 16 px object's x (its 23 px bark runs x - 3 to x + 19, D122). */
    private static final float TRUNK_MIDDLE = 8f;

    /**
     * #635 (D162): the forest's trees are decor. Every trunk kind stands on the floor and is drawn behind the play tiles; every
     * crown hangs from the room's top, centred over a trunk of its room, and is drawn as the decor tier draws it (before the
     * objects). None is solid or an object. No opaque pixel of a crown, as drawn (mirroring included), lies over a gameplay object
     * of its room (anything in {@code objects}, a platform, ladder, escalator, lever trigger or solid block), so leaves never cover
     * what the hero must read. World Y grows downward: a crown's top edge is y 0 and its frame hangs down from it.
     */
    @Test void everyShippedCrownHangsOverATrunkAndNoLeafCoversAGameplayObject() throws Exception {
        Map<String, java.awt.image.BufferedImage> images = new java.util.HashMap<>();
        for (var e : CROWN_SHEETS.entrySet()) {
            try (var input = getClass().getClassLoader().getResourceAsStream(e.getValue().path())) {
                assertNotNull(input, e.getValue().path());
                images.put(e.getKey(), javax.imageio.ImageIO.read(input));
            }
        }
        CROWNS.forEach((map, expected) -> {
            int found = 0;
            Level last = null;
            for (int room = 0; ; room++) {
                Level level = harness.roomOf(map, room);
                found += crownsChecked(map, level, images);
                last = level;
                if (!level.hasNextRoom()) break;
            }
            // A side room (a decoy's den, D205) is a room too: the same crown rules hold in it (D162).
            for (int decoy = 0; decoy < last.roomLayout.decoys.size(); decoy++) {
                Level level = harness.roomOf(map, last.roomLayout.decoys.get(decoy).longRoom());
                Rectangle door = level.roomLayout.decoys.get(decoy).rect();
                level.player.position.set(door.x + door.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, door.y + door.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
                level.beginLeaving();
                level.enterNextRoom(new Player(harness.assets(), harness.game(), 0, 0));
                assertTrue(level.inSideRoom(), map + ": the decoy leads into a side room");
                found += crownsChecked(map, level, images);
            }
            assertEquals(expected, found, map + ": crowns authored");
        });
    }

    /** The least distance from an opaque pixel of the crown, as drawn, to the box; -1 where a leaf lies over it. */
    private static float leafGap(java.awt.image.BufferedImage image, Decor crown, Rectangle box) {
        double least = Double.MAX_VALUE;
        for (int x = 0; x < image.getWidth(); x++) for (int y = 0; y < image.getHeight(); y++) {
            if (image.getRGB(crown.mirror() ? image.getWidth() - 1 - x : x, y) >>> 24 == 0) continue;
            float left = crown.getX() + x, top = crown.getY() + y;
            if (left + 1 > box.x && left < box.x + box.width && top + 1 > box.y && top < box.y + box.height) return -1;
            least = Math.min(least, Math.hypot(Math.max(0, Math.max(box.x - left - 1, left - box.x - box.width)), Math.max(0, Math.max(box.y - top - 1, top - box.y - box.height))));
        }
        return (float) least;
    }

    /** The crown rules of {@link #everyShippedCrownHangsOverATrunkAndNoLeafCoversAGameplayObject} for the room the level now holds; the number of crowns it checked. */
    private int crownsChecked(String map, Level level, Map<String, java.awt.image.BufferedImage> images) {
        int found = 0;
        List<Rectangle> gameplay = new ArrayList<>();
        for (var o : level.objects) {
            if (o instanceof com.jlogicsoftware.kimeria.entity.Entity e) {
                gameplay.add(new Rectangle(e.getX(), e.getY(), e.getWidth(), e.getHeight()));
            }
        }
        List<com.jlogicsoftware.kimeria.entity.Entity> parts = new ArrayList<>(level.ground.collisionBlocks);
        parts.addAll(level.ground.ladders);
        parts.addAll(level.ground.escalators);
        parts.addAll(level.triggers);
        parts.addAll(level.ground.fallingPlatforms);
        parts.addAll(level.staticPlatforms());
        for (var e : parts) gameplay.add(new Rectangle(e.getX(), e.getY(), e.getWidth(), e.getHeight()));
        for (Decor d : level.decor) {
            if (d.behindTiles()) {
                float foot = d.getY() + d.getHeight(), stem = d.getX() + TRUNK_MIDDLE;
                String trunk = map + " " + d.kind() + " at x " + d.getX() + ": its foot at y " + foot;
                assertTrue(foot == 304f || level.ground.collisionBlocks.stream().anyMatch(b -> b.getY() == foot && b.getX() <= stem && b.getX() + b.getWidth() >= stem), trunk + " is no floor of its room");
                // The ground covers the foot: the floor it stands on, or a step in front of it (forest-noose's trunk at 888 stands behind one).
                assertTrue(level.ground.collisionBlocks.stream().anyMatch(b -> b.getX() <= stem && b.getX() + b.getWidth() >= stem && b.getY() <= foot && b.getY() + b.getHeight() > foot),
                    trunk + " hangs over no ground");
                continue;
            }
            java.awt.image.BufferedImage image = images.get(d.kind());
            if (image == null) continue; // a bush or a look-alike
            found++;
            String label = map + " " + d.kind() + " at x " + d.getX();
            assertEquals(0f, d.getY(), 0.01f, label + " hangs from the room's top");
            assertEquals(image.getWidth(), d.getWidth(), 0.01f, label);
            assertEquals(image.getHeight(), d.getHeight(), 0.01f, label);
            float middle = d.getX() + d.getWidth() / 2f;
            assertTrue(level.decor.stream().anyMatch(t -> t.behindTiles() && t.getX() + TRUNK_MIDDLE == middle),
                label + " is centred over a trunk of its room");
            for (Rectangle r : gameplay) {
                if (r.y + r.height <= 0) continue; // the room's lid over the picture: every crown hangs from there
                float gap = leafGap(image, d, r);
                assertTrue(gap >= 0, label + ": a leaf covers a gameplay object " + r);
                float need = CROWN_SHORT.getOrDefault(level.currentRoomName() + " " + d.kind() + " at x " + d.getX(), CROWN_CLEAR);
                if (!isEdgeWall(r, level.ground.bounds())) assertTrue(gap >= need, label + ": a leaf " + gap + " px from a gameplay object " + r);
            }
        }
        return found;
    }
}
