package com.jlogicsoftware.kimeria.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.Sweep;
import java.util.Random;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * {@code forest-noose-den} (a hell den, one coin; the draft's question: the wolf below or the magpie above) and its portal in {@code forest-noose}, through the real shipped map and real Level
 * updates, one frame at a time. The share of "imprecise" heroes is a measurement of the map, not a chance: each hero starts 0 to 59 frames late and every timed action is shifted
 * by -12 to +12 frames, from a seeded generator; four seeds of 1000 tries each; the mean must meet the aim of 8 % within D277's band (+-3 points). A missed hop is played on: only OUT counts.
 */
class Forest4NooseDenTest {
    private static final float NOOSE_DEN_X = RoomEdge.x("forest-4", "forest-noose-den");
    private static final float NOOSE_X = RoomEdge.x("forest-4", "forest-noose");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final String DEN = "forest-noose-den";
    private static final String ROOM = "forest-noose";
    private static final int[] SEEDS = {77, 4242, 9001, 31337};
    /** D277: an aim is met within 2 points, 3 still accepted. */
    private static final double AIM_TOLERANCE = 3;
    private static final int TRIES = 1000;

    private void assertShareNear(double aim, Level level, Factory route, int timed, String name) {
        double sum = 0;
        for (int seed : SEEDS) {
            double v = share(level, route, timed, seed, TRIES);
            System.out.println("SHARE " + name + " seed " + seed + ": " + v + " %");
            sum += v;
        }
        double mean = sum / SEEDS.length;
        System.out.println("SHARE " + name + " mean: " + mean + " %");
        assertTrue(Math.abs(mean - aim) <= AIM_TOLERANCE, name + ": mean " + mean + " % against the aim " + aim + " %");
    }
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private Level room(String room) { return h.room("forest-4", room); }

    private Level cave(String room, String side) {
        Level level = room(room);
        enter(level, side);
        assertTrue(level.inSideRoom());
        assertEquals(side, level.sideRoomName());
        return level;
    }

    private void enter(Level level, String side) {
        Rectangle r = level.roomLayout.decoyNamed(side).rect();
        level.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(fresh());
        level.roomRipple().clear();
    }

    private enum End { OUT, HIT, FELL, MISSED, STILL_THERE }

    private End play(Level level, CaveHero hero, int maxFrames) { return play(level, hero, maxFrames, true); }

    private End play(Level level, CaveHero hero, int maxFrames, boolean stopOnMiss) {
        for (int f = 0; f < maxFrames; f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
            if (stopOnMiss && hero.missed()) return End.MISSED;
            if (level.player.isGotHit()) return End.HIT;
            if (level.player.hitboxBounds().y > level.currentRoomBounds().height) return End.FELL;
            if (level.atRoomExit()) return End.OUT;
        }
        return End.STILL_THERE;
    }

    private interface Factory { CaveHero make(Level level, int delay, int[] shifts); }

    private double share(Level level, Factory factory, int timed, long seed, int runs) {
        Random rnd = new Random(seed);
        int out = 0;
        for (int i = 0; i < runs; i++) {
            int[] shifts = new int[timed];
            for (int k = 0; k < timed; k++) shifts[k] = rnd.nextInt(25) - 12;
            int delay = rnd.nextInt(60);
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            if (play(level, factory.make(level, delay, shifts), 60 * 40, false) == End.OUT) out++;
        }
        return 100.0 * out / runs;
    }

    // ---- the portals are a choice (ROOMS.md, "walking never overlaps"; a jump needs a reason) ----

    /** Runs right from body centre {@code from} on a floor at {@code floorY}, jumps at {@code takeOff} with the key held, and says whether he met the portal. */
    private boolean entersThePortal(Level level, float from, float floorY, float takeOff) {
        level.player.position.set(from - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        boolean jumped = false;
        for (int f = 0; f < 150; f++) {
            h.held.clear();
            h.pressed.clear();
            float c = level.player.position.x + HeroBody.CENTRE;
            h.held.add(Input.Keys.D);
            if (!jumped && c >= takeOff) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); jumped = true; }
            else if (jumped && f < 140) h.held.add(Input.Keys.J);
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) {
                assertTrue(jumped, "he died before the take-off at " + takeOff);
                return false;
            }
        }
        return false;
    }

    /** Hops straight up in place, again each time he lands, until the portal takes him or the frames run out: the way in is a climb he chooses. */
    private boolean climbsIntoThePortal(Level level, float centreX, float floorY) {
        level.player.position.set(centreX - HeroBody.CENTRE, floorY - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        for (int f = 0; f < 600; f++) {
            h.held.clear();
            h.pressed.clear();
            if (level.player.isOnGround()) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); }
            level.update(STEP);
            if (level.atDecoy()) return true;
            if (level.player.isGotHit()) return false;
        }
        return false;
    }

    private Level nooseRoom() {
        Level level = room(ROOM);
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        return level;
    }

    @Test void noRunningJumpFromTheNoosesFloorEntersItsPortal() {
        Level level = nooseRoom();
        for (float x = NOOSE_X + 26; x <= NOOSE_X + 140; x += 2) {
            level.resetCurrentRoom(fresh());
            level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
            assertFalse(entersThePortal(level, NOOSE_X + 26, 304, x), "a jump from the start floor at " + x);
        }
    }

    @Test void theNoosesPortalIsOnTheTopLedgeAndTakesHimInOnlyThere() {
        Level level = nooseRoom();
        Rectangle portal = level.roomLayout.decoyNamed(DEN).rect();
        level.resetCurrentRoom(fresh());
        level.player.position.set(portal.x + portal.width / 2 - HeroBody.CENTRE, 88 - HeroBody.FEET);   // the control: on the top ledge he is in it
        boolean in = false;
        for (int f = 0; f < 10; f++) { h.held.clear(); h.pressed.clear(); level.update(STEP); in |= level.atDecoy(); }
        assertTrue(in, "on the top ledge at " + portal);
    }

    @Test void theNoosesPortalCanBeClimbedToOnPurpose() {
        Level level = nooseRoom();
        level.resetCurrentRoom(fresh());
        level.objects.removeIf(com.jlogicsoftware.kimeria.entity.enemy.Enemy.class::isInstance);
        assertTrue(climbsIntoThePortal(level, NOOSE_X + 40, 304), "three hops up the stacked ledges from the floor");
    }

    // ---- the den ----

    @Test void theDensLearnedRouteLeavesFromAnyStart() {
        Level level = cave(ROOM, DEN);
        for (int delay = 0; delay < 60; delay += 6) {
            level.resetCurrentRoom(fresh());
            level.roomRipple().clear();
            assertEquals(End.OUT, play(level, Forest4NooseDenRoute.out(level, delay, null), 60 * 40), "delay " + delay);
        }
    }

    @Test void aHeroWhoWalksOnFallsIntoTheFirstPitOrIsBitten() {
        Level level = cave(ROOM, DEN);
        End end = play(level, Forest4NooseDenRoute.walker(level), 60 * 20);
        assertTrue(end == End.FELL || end == End.HIT, "the first pit takes him: " + end);
        assertTrue(level.player.position.x + HeroBody.CENTRE - level.currentRoomBounds().x < 400, "in the first pit, at " + level.player.position);
    }

    @Test void aHeroWhoJumpsEverythingOnTheRunIsCaughtInTheDen() {
        Level level = cave(ROOM, DEN);
        CaveHero hero = new CaveHero(level, 0, null);
        for (float x = 100; x < 1250; x += 60) hero.jump(x, x + 50);
        hero.walkTo(1262);
        End end = play(level, hero, 60 * 60);
        assertTrue(end == End.HIT || end == End.FELL, "a pit, the wolf, a stone or the thorn root takes him: " + end);
    }

    @Sweep
    @Test void aboutOneInTwelveImpreciseTriesLeaveTheDen() {
        Level level = cave(ROOM, DEN);
        assertShareNear(8, level, Forest4NooseDenRoute::out, Forest4NooseDenRoute.TIMED, "noose den");
    }

    @Test void theCoinOnTheSecondArchIsTakenAndKeptWhenCarriedOut() {
        Level level = cave(ROOM, DEN);
        Collectable coin = coinOf(level);
        assertTrue(coin != null && !coin.isRemoved(), "a coin in the den");
        int before = level.keptPickups().size();
        End end = play(level, Forest4NooseDenRoute.withTheCoin(level, 0, null), 60 * 40);
        assertEquals(End.OUT, end);
        assertTrue(coin.isRemoved(), "taken");
        level.beginLeaving();
        level.enterNextRoom(fresh());
        assertEquals(before + 1, level.keptPickups().size(), "the coin is kept once he is out");
    }

    @Test void theCoinIsLostWithADeathInTheDen() {
        Level level = cave(ROOM, DEN);
        int before = level.keptPickups().size();
        CaveHero hero = Forest4NooseDenRoute.withTheCoin(level, 0, null);
        Collectable coin = coinOf(level);
        for (int f = 0; f < 60 * 40 && !coin.isRemoved(); f++) {
            h.held.clear();
            h.pressed.clear();
            hero.drive(h.held, h.pressed);
            level.update(STEP);
        }
        assertTrue(coin.isRemoved(), "taken on the way");
        level.resetCurrentRoom(fresh());   // a death before the way out
        level.roomRipple().clear();
        assertEquals(before, level.keptPickups().size(), "a coin not carried out is not kept");
        Collectable again = coinOf(level);
        assertTrue(again != null && !again.isRemoved(), "and it lies on its log again");
    }

    private static Collectable coinOf(Level level) {
        Collectable coin = null;
        for (var o : level.objects) if (o instanceof Collectable c && c.type() == ItemType.COIN && level.currentRoomBounds().contains(c.getX(), c.getY())) coin = c;
        return coin;
    }

    @Test void theDensWayBackAndContinueLeaveTheRoomFinishable() {
        Level level = cave(ROOM, DEN);
        assertEquals(End.OUT, play(level, Forest4NooseDenRoute.out(level, 0, null), 60 * 40));
        level.beginLeaving();
        level.enterNextRoom(fresh());
        standClear(level, ROOM);
        Level again = room(ROOM);
        assertTrue(again.startAtDecoy(DEN, fresh()));
        again.roomRipple().clear();
        assertFalse(again.inSideRoom());
        standClear(again, ROOM);
    }

    // ---- no tree grows in a cave (D209, D162, D122): the magpies sit on stone shelves rooted in far columns ----

    private static java.nio.file.Path repositoryRoot() {
        java.nio.file.Path p = java.nio.file.Paths.get("").toAbsolutePath();
        while (p != null && !java.nio.file.Files.isRegularFile(p.resolve("docs/ROOM_CARDS.md"))) p = p.getParent();
        assertTrue(p != null, "docs/ROOM_CARDS.md not found above the working directory");
        return p;
    }

    private static String prop(org.w3c.dom.Element o, String name) {
        org.w3c.dom.NodeList props = o.getElementsByTagName("property");
        for (int k = 0; k < props.getLength(); k++) {
            org.w3c.dom.Element p = (org.w3c.dom.Element) props.item(k);
            if (name.equals(p.getAttribute("name"))) return p.getAttribute("value");
        }
        return "";
    }

    @Test void theDenHoldsNoTreeAndItsMagpiesSitOnRockShelvesRootedInFarColumns() throws Exception {
        org.w3c.dom.Document doc = javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(repositoryRoot().resolve("assets/tiles/forest-4.tmx").toFile());
        org.w3c.dom.NodeList objects = doc.getElementsByTagName("object");
        int magpies = 0;
        for (int i = 0; i < objects.getLength(); i++) {
            org.w3c.dom.Element o = (org.w3c.dom.Element) objects.item(i);
            int id = Integer.parseInt(o.getAttribute("id"));
            if (id < 11000 || id > 11199) continue;
            assertFalse("Decor".equals(o.getAttribute("type")), "no tree, snag or trunk in the den: object " + id);
            if (!"Magpie".equals(o.getAttribute("type"))) continue;
            magpies++;
            assertEquals("rock", prop(o, "perch"), "magpie " + id + " sits on a stone shelf");
            assertEquals("left", prop(o, "trunk"), "magpie " + id + ": the shelf's root side");
        }
        assertEquals(2, magpies, "the den's two magpies");
        // The shelf's root (16 px left of the bird) lies over a tile of the far layer, a column of the cave's rock, on the shelf's rows.
        org.w3c.dom.NodeList layers = doc.getElementsByTagName("layer");
        int[][] rows = null;
        for (int i = 0; i < layers.getLength(); i++) {
            org.w3c.dom.Element l = (org.w3c.dom.Element) layers.item(i);
            if (!"cave-far".equals(l.getAttribute("name"))) continue;
            String[] lines = l.getElementsByTagName("data").item(0).getTextContent().trim().split("\\R");
            rows = new int[lines.length][];
            for (int r = 0; r < lines.length; r++) {
                String[] cells = lines[r].trim().replaceAll(",$", "").split(",");
                rows[r] = new int[cells.length];
                for (int c = 0; c < cells.length; c++) rows[r][c] = Integer.parseInt(cells[c].trim());
            }
        }
        assertTrue(rows != null, "the map's cave-far layer");
        for (float birdX : new float[] {NOOSE_DEN_X + 512, NOOSE_DEN_X + 1220}) {
            int col = (int) ((birdX - 16) / 16);
            int shelfTop = 119; // the bird's feet line less the bough's rise; the layer is shifted up 16 px (offsety)
            int row = (shelfTop + 16) / 16;
            assertTrue(rows[row][col] != 0 && rows[row + 1][col] != 0, "a far column under the shelf's root at x " + (birdX - 16));
        }
    }

    /** From beside the portal (D205): standing there takes him nowhere. The way back lands him on the room's own ledge, so he is not walked on. */
    private void standClear(Level level, String room) {
        assertEquals(room, level.currentRoomName());
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 60; f++) level.update(STEP);
        assertFalse(level.atDecoy(), "he stands clear of the portal");
        assertFalse(level.player.isGotHit());
    }
}
