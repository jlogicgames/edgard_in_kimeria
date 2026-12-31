package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.Sway;
import com.jlogicsoftware.kimeria.entity.enemy.Leech;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.BodyEnemy;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.DrawnPixels;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FallenEnemy;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.RemainsEnemy;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The gate of D101 (monster bodies): every monster that leaves a body ({@link Remains}) is listed here and, through the real
 * {@code Level}, keeps the rule. Its body lies where it was killed quietly and counts as defeated; its pose differs from every
 * live frame (the readability guarantee); any actor passing sways a hard body (D119) and leaves a soft one still (D291, {@link Case#rocks}); the sword and a stomp crumble it, a fireball or a torch burns it (and flies on), a stone passes through;
 * it outlives neither a room reset nor a passed room. A burst or blast leaves nothing. A new {@code Remains} class that is not
 * listed in {@link #CASES}, with whether its body rocks, fails {@link #everyMonsterThatLeavesABodyIsCoveredHere()}.
 */
class RemainsTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final int SETTLE_FRAMES = 60, ROCK_FRAMES = 30, BURN_FRAMES = 60;
    /**
     * The body's silhouette must differ from every live frame, drawn either way round, in at least this share of the pixels
     * either covers. The beetle on its back differs from its closest live frames (look and wiggle, mirrored) in 30.5 % of them,
     * measured 2026-11-18; the spider on its back, legs curled up, from its closest (recover) in 48.3 %, measured 2026-11-19 (its
     * hanging frames of D103 are live frames too; its wall frames are 16x32 and upright, never lying on a floor); the snail's
     * empty shell on its back from its closest (draw) in 49.3 %, measured 2026-11-19 (#329); the wolf lying on its side from its
     * closest (bay) in 52.5 %, measured 2026-11-21 (#331); the flying beetle on its back, a wing flat, from its closest (clap) in
     * 76.8 %, measured 2026-11-26 (#330); the bat lying on its side, a wing flat (#478), from its closest (down) in 84.0 %, the
     * red mob's heap and the yellow mob face down (their death clips' last frames) from their closest (idle2, idle3) in 84.5 % each,
     * measured 2026-11-27; a recoloured live frame would differ in 0 %.
     */
    private static final float POSE_DIFFERENCE = .25f;

    /**
     * One monster that leaves a body: its test map, how to find it, where its art is, and whether its body rocks when somebody
     * passes (only one that lies on something hard and round: a shell, a wing case, spines, a chitin belly; D291). Frames are counted along the rows of
     * a sheet; {@code bodyFrame} is the dead frame in {@code sheet}, {@code lastingFrame} the same drawing as it stays, in
     * {@code bodySheet} (a strip of its own since D101's fade, or the monster's own sheet).
     */
    private record Case(String map, Function<Level, Enemy<?>> find, String sheet, int frameWidth, int frameHeight,
                        int[] liveFrames, int bodyFrame, String bodySheet, int lastingFrame, boolean rocks) { }

    private static final String BAT_SHEET = "assets/images/enemy/Bat.png", RED_SHEET = "assets/images/enemy/Mobs.png",
        YELLOW_SHEET = "assets/images/enemy/yellow_mob.png";

    private static final Map<String, Case> CASES = Map.ofEntries(
        // D145: killed in the air it falls to the floor and lies on its back, one wing spread flat.
        Map.entry("FlyingBeetle", new Case("flying-beetle-test", RemainsTest::flyingBeetle, "assets/images/objects/monster-flying-beetle.png", 40, 32,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}, 9, "assets/images/objects/monster-flying-beetle-body.png", 0, true)),
        Map.entry("Beetle", new Case("beetle-test", RemainsTest::beetle, "assets/images/objects/monster-beetle.png", 24, 16,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}, 9, "assets/images/objects/monster-beetle-body.png", 0, true)),
        Map.entry("Spider", new Case("spider-test", RemainsTest::spider, "assets/images/objects/monster-spider.png", 32, 16,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 9, 10}, 8, "assets/images/objects/monster-spider-body.png", 0, true)),
        // The snail's cell 8 is its gob's two 8x8 frames, not a pose of the body: its live frames are 0 to 6.
        Map.entry("Snail", new Case("snail-test", RemainsTest::snail, "assets/images/objects/monster-snail.png", 24, 16,
            new int[]{0, 1, 2, 3, 4, 5, 6}, 7, "assets/images/objects/monster-snail-body.png", 0, true)),
        // The hedgehog's live frames are 0 to 11 (soft and rolled up); frame 12 is its body, on its back.
        Map.entry("Hedgehog", new Case("hedgehog-test", RemainsTest::hedgehog, "assets/images/objects/monster-hedgehog.png", 24, 16,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11}, 12, "assets/images/objects/monster-hedgehog-body.png", 0, true)),
        // The magpie's cell 12 is its cone's two 10x10 frames, not poses of the body: its live frames are 0 to 10.
        Map.entry("Magpie", new Case("magpie-test", RemainsTest::magpie, "assets/images/objects/monster-magpie.png", 32, 24,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10}, 11, "assets/images/objects/monster-magpie-body.png", 0, false)),
        // The owl's frames 0 to 8 are its live poses (shut, lids, open, the head turned, the dive and the fall); frame 9 is the body, one wing spread, eyes shut.
        Map.entry("Owl", new Case("owl-test", RemainsTest::owl, "assets/images/objects/monster-owl.png", 32, 32,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8}, 9, "assets/images/objects/monster-owl-body.png", 0, false)),
        // The wolf's body lies on its side along the floor (frame 16, after its 16 live poses, 0 to 15): soft and heavy (D291).
        Map.entry("Wolf", new Case("wolf-test", RemainsTest::wolf, "assets/images/objects/monster-wolf.png", 48, 24,
            new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15}, 16, "assets/images/objects/monster-wolf-body.png",
            0, false)),
        // #478: the bat's body is its own cell (4, 4) of its 5-frame-wide sheet; its live frames are the flaps (rows 0 to 3).
        Map.entry("Bat", new Case("bat-test", level -> first(level, Bat.class), BAT_SHEET, 16, 16,
            new int[]{0, 1, 2, 3, 5, 10, 11, 12, 13, 15}, 24, BAT_SHEET, 24, false)),
        // The mobs' body is the last frame of the death clip (row 4, column 3); live: run (row 1), the whip (row 2), idle (row 5).
        Map.entry("RedMob", new Case("redmob-test", level -> first(level, RedMob.class), RED_SHEET, 48, 32,
            new int[]{4, 5, 6, 7, 8, 9, 10, 11, 20, 21, 22, 23}, 19, RED_SHEET, 19, false)),
        Map.entry("YellowMob", new Case("yellowmob-test", level -> first(level, YellowMob.class), YELLOW_SHEET, 48, 32,
            new int[]{4, 5, 6, 7, 20, 21, 22, 23}, 19, YELLOW_SHEET, 19, false)),
        // The Swamp's two on trial (docs/SWAMP_1.md), both soft. The frog's cell 8 is its tongue.
        Map.entry("Frog", new Case("frog-test", level -> first(level, Frog.class), "assets/images/objects/monster-frog.png", 24, 16,
            new int[]{0, 1, 2, 3, 4, 5, 6}, 7, "assets/images/objects/monster-frog-body.png", 0, false)),
        Map.entry("Leech", new Case("leech-test", level -> first(level, Leech.class), "assets/images/objects/monster-leech.png", 16, 8,
            new int[]{0, 1}, 2, "assets/images/objects/monster-leech-body.png", 0, false)));

    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.playSounds = true; }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private static <E extends Enemy<?>> E first(Level level, Class<E> type) {
        for (int i = 0; i < level.objects.size(); i++) if (type.isInstance(level.objects.get(i))) return type.cast(level.objects.get(i));
        return null;
    }

    private static Enemy<?> beetle(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Beetle b) return b;
        return null;
    }

    private static Enemy<?> flyingBeetle(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof FlyingBeetle b) return b;
        return null;
    }

    private static Enemy<?> wolf(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Wolf w) return w;
        return null;
    }

    private static Enemy<?> magpie(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Magpie m) return m;
        return null;
    }

    private static Enemy<?> owl(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Owl o) return o;
        return null;
    }

    private static Enemy<?> snail(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Snail s) return s;
        return null;
    }

    private static Enemy<?> hedgehog(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Hedgehog h) return h;
        return null;
    }

    private static Enemy<?> spider(Level level) {
        for (int i = 0; i < level.objects.size(); i++) if (level.objects.get(i) instanceof Spider s) return s;
        return null;
    }

    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isRegularFile(p.resolve("docs/DECISIONS.md"))) p = p.getParent();
        assertNotNull(p, "docs/DECISIONS.md not found above the working directory");
        return p;
    }

    private void frames(Level level, int n) { for (int i = 0; i < n; i++) { level.update(STEP); harness.pressed.clear(); } }

    /** A body of the case's monster, killed quietly (as a fireball or a stone would) with the hero far away, settled. */
    private Remains body(Case c, Level level) {
        Enemy<?> monster = c.find().apply(level);
        assertNotNull(monster, c.map() + ": no monster");
        level.player.position.set(32, level.player.position.y);
        monster.collidedWithActor(true);
        frames(level, SETTLE_FRAMES);
        assertFalse(monster.isRemoved(), "a quiet kill leaves the body");
        return (Remains) monster;
    }

    @Test void everyMonsterThatLeavesABodyIsCoveredHere() throws IOException, ClassNotFoundException {
        // Read from the compiled classes, so a monster that is Remains through a base class (FallenEnemy, #478) counts too.
        Path sources = root().resolve("core/src/main/java");
        Set<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(sources)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".java"))::iterator) {
                String path = sources.relativize(file).toString();
                String name = path.substring(0, path.length() - ".java".length()).replace(file.getFileSystem().getSeparator(), ".");
                addRemains(Class.forName(name, false, getClass().getClassLoader()), found);
            }
        }
        assertEquals(new TreeSet<>(CASES.keySet()), found, "every Remains implementer needs a Case in RemainsTest (D101)");
    }

    /** The concrete {@link Remains} classes among {@code type} and the classes declared inside it. */
    private static void addRemains(Class<?> type, Set<String> found) {
        if (Remains.class.isAssignableFrom(type) && !type.isInterface() && !Modifier.isAbstract(type.getModifiers()))
            found.add(type.getSimpleName());
        for (Class<?> inner : type.getDeclaredClasses()) addRemains(inner, found);
    }

    @Test void theBodysPoseDiffersFromEveryLiveFrame() throws IOException {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) {
            Case c = entry.getValue();
            BufferedImage sheet = javax.imageio.ImageIO.read(root().resolve(c.sheet()).toFile());
            BufferedImage body = javax.imageio.ImageIO.read(root().resolve(c.bodySheet()).toFile());
            boolean[] bodyMask = mask(sheet, c.bodyFrame(), c);
            assertArrayEquals(bodyMask, mask(body, c.lastingFrame(), c), entry.getKey() + ": the lasting body keeps the dead frame's shape");
            for (int live : c.liveFrames()) for (boolean mirrored : new boolean[]{false, true}) {
                boolean[] liveMask = mask(sheet, live, c);
                if (mirrored) liveMask = mirror(liveMask, c);
                int differ = 0, total = 0;
                for (int i = 0; i < bodyMask.length; i++) {
                    if (bodyMask[i] || liveMask[i]) total++;
                    if (bodyMask[i] != liveMask[i]) differ++;
                }
                assertTrue(differ >= POSE_DIFFERENCE * total, entry.getKey() + ": the body's pose must differ from live frame " + live
                    + (mirrored ? " mirrored" : "") + " (" + differ + " of " + total + " pixels differ)");
            }
        }
    }

    private static boolean[] mirror(boolean[] mask, Case c) {
        boolean[] out = new boolean[mask.length];
        for (int y = 0; y < c.frameHeight(); y++)
            for (int x = 0; x < c.frameWidth(); x++) out[y * c.frameWidth() + x] = mask[y * c.frameWidth() + c.frameWidth() - 1 - x];
        return out;
    }

    private static boolean[] mask(BufferedImage image, int frame, Case c) {
        boolean[] out = new boolean[c.frameWidth() * c.frameHeight()];
        int columns = image.getWidth() / c.frameWidth(), left = frame % columns * c.frameWidth(), top = frame / columns * c.frameHeight();
        for (int y = 0; y < c.frameHeight(); y++)
            for (int x = 0; x < c.frameWidth(); x++)
                out[y * c.frameWidth() + x] = (image.getRGB(left + x, top + y) >>> 24) >= 128;
        return out;
    }

    @Test void aQuietKillLeavesABodyThatCountsAsDefeatedAndIsHarmless() {
        for (Case c : CASES.values()) {
            Level level = harness.roomOf(c.map(), 0);
            Remains body = body(c, level);
            assertTrue(body.isRemains());
            assertTrue(((Enemy<?>) body).isDefeated(), "a body counts as defeated (D6), so the combat loops skip it as an enemy");
            assertFalse(level.player.isGotHit());
        }
    }

    @Test void theHeroPassingRocksAHardBodyAndNoOther() {
        for (Case c : CASES.values()) {
            Level level = harness.roomOf(c.map(), 0);
            Remains body = body(c, level);
            var box = body.remainsInto(new com.badlogic.gdx.math.Rectangle());
            level.player.position.set(box.x - HeroBody.RIGHT + 2, box.y + box.height - 48);   // the hero's body just touching it
            float max = 0;
            for (int f = 0; f < ROCK_FRAMES; f++) { frames(level, 1); max = Math.max(max, Math.abs(((RemainsEnemy<?>) body).rockAngle())); }
            if (c.rocks()) assertTrue(max > 0, c.map() + ": it rocks as the hero passes");
            else assertEquals(0, max, 0f, c.map() + ": a soft body lies still (D291)");
        }
    }

    @Test void aWeaponCrumblesOrBurnsItAndItIsGone() {
        for (Case c : CASES.values()) {
            Level crumbled = harness.roomOf(c.map(), 0);
            Remains a = body(c, crumbled);
            a.crumble();
            assertTrue(((Enemy<?>) a).isRemoved(), "crumbled: gone at once");
            Level burnt = harness.roomOf(c.map(), 0);
            Remains b = body(c, burnt);
            b.burnUp();
            assertFalse(b.isRemains(), "a burning body is out of reach");
            frames(burnt, BURN_FRAMES);
            assertTrue(((Enemy<?>) b).isRemoved(), "burnt: gone");
        }
    }

    /** A burning body darkens from white to the char as it burns (D101): never lighter from one frame to the next, dark at the end. */
    @Test void aBurningBodyDarkensToTheChar() {
        for (Case c : CASES.values()) {
            Level level = harness.roomOf(c.map(), 0);
            Remains b = body(c, level);
            if (!(b instanceof BodyEnemy<?>)) continue;   // the bat and the mobs have their own machine
            NoopBatch batch = new NoopBatch();
            b.burnUp();
            float previous = 1, last = 1;
            for (int f = 0; f < BURN_FRAMES && !((Enemy<?>) b).isRemoved(); f++) {
                frames(level, 1);
                batch.resetCounts();
                ((Enemy<?>) b).render(batch);
                last = batch.minDrawnRed();
                assertTrue(last <= previous + 1e-6f, c.map() + ": the body never lightens while it burns");
                previous = last;
            }
            assertTrue(last < .3f, c.map() + ": the body is dark at the end of the burn, red " + last);
            assertTrue(last > 0 || ((Enemy<?>) b).isRemoved(), c.map());
        }
    }

    /** The flames come at 70 a second while the body burns (D101): 21 in its 0.3 s. */
    @Test void aBurningBodyThrowsSeventyFlamesASecond() {
        for (Case c : CASES.values()) {
            Level level = harness.roomOf(c.map(), 0);
            Remains b = body(c, level);
            if (!(b instanceof BodyEnemy<?>)) continue;
            KimeriaParticleSystem hard = level.fx.remains.hard();
            hard.clear();
            b.burnUp();
            int flames = 0;
            for (int f = 0; f < BURN_FRAMES && !((Enemy<?>) b).isRemoved(); f++) {
                frames(level, 1);
                for (int i = 0; i < hard.count(); i++) if (hard.kind(i) == KimeriaParticleSystem.KIND_FLAME && hard.life(i) == hard.maxLife(i)) flames++;
            }
            assertEquals(Math.round(70 * BodyEnemy.BURN_SECONDS), flames, 1, c.map() + ": flames over the burn");
        }
    }

    @Test void itOutlivesNeitherARoomResetNorAPassedRoom() {
        for (Case c : CASES.values()) {
            Level level = harness.roomOf(c.map(), 0);
            Remains body = body(c, level);
            level.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
            Enemy<?> fresh = c.find().apply(level);
            assertNotNull(fresh, "a death rebuilds the room as authored: the monster is back alive");
            assertNotSame(body, fresh);
            assertFalse(((Remains) fresh).isRemains());
            Level passed = harness.roomOf(c.map(), 0);
            body(c, passed);
            passed.memory.secure(passed.player);
            passed.resetCurrentRoom(new Player(harness.assets(), harness.game(), 0, 0));
            assertNull(c.find().apply(passed), "killed in a passed room: neither the monster nor its body");
        }
    }

    @Test void aBurstLeavesNoBody() {
        Level level = harness.roomOf("beetle-test", 0);
        Beetle b = (Beetle) beetle(level);
        b.burst();
        frames(level, 1);
        assertTrue(b.isRemoved());
        assertFalse(b.isRemains());
        assertNull(beetle(level), "a burst or blast leaves nothing");
    }

    /** D103: a spider killed on a wall or on its thread leaves its body on the floor below, a body like any other. */
    @Test void aSpiderKilledOnAWallOrAThreadLiesOnTheFloorBelow() {
        Level climb = harness.roomOf("spider-climb", 0);
        Spider climber = (Spider) spider(climb);
        climb.player.position.set(430 - HeroBody.RIGHT, 224 - 48);
        for (int f = 0; f < 60 * 4 && !climber.onWall(); f++) frames(climb, 1);
        assertTrue(climber.onWall(), "it climbs towards the hero on the ledge");
        frames(climb, 20);
        climber.collidedWithActor(true);
        frames(climb, SETTLE_FRAMES);
        assertTrue(climber.isRemains());
        assertEquals(320, climber.floorY(), .5f);
        Level drop = harness.roomOf("spider-drop", 0);
        Spider dropper = (Spider) spider(drop);
        drop.player.position.set(480 - HeroBody.RIGHT, 320 - 48);
        for (int f = 0; f < 60 * 4 && dropper.state() != Spider.State.SET; f++) {
            if (f == 0) drop.player.position.set(460 - HeroBody.RIGHT, 320 - 48);
            frames(drop, 1);
        }
        drop.player.position.set(480 - HeroBody.RIGHT, 320 - 48);
        for (int f = 0; f < 60 * 2 && dropper.state() != Spider.State.HANG; f++) frames(drop, 1);
        assertEquals(Spider.State.HANG, dropper.state());
        dropper.collidedWithActor(true);
        frames(drop, SETTLE_FRAMES);
        assertTrue(dropper.isRemains());
        assertEquals(320, dropper.floorY(), .5f);
        dropper.crumble();
        assertTrue(dropper.isRemoved(), "a weapon finishes it as any body");
    }

    // ---- the bat and the mobs (#478, FallenEnemy) ---------------------------------------------------------------------

    @Test void theSettledBodyDrawsTheFrameListedHere() {
        for (String name : new String[]{"Bat", "RedMob", "YellowMob"}) {
            Case c = CASES.get(name);
            Level level = harness.roomOf(c.map(), 0);
            FallenEnemy<?> body = (FallenEnemy<?>) body(c, level);
            int columns = name.equals("Bat") ? 5 : 4;
            var frame = (HeadlessLevelHarness.CellRegion) body.bodyFrame();
            assertTrue(c.sheet().endsWith(frame.path), name + ": drawn from " + frame.path);
            assertEquals(c.bodyFrame() % columns * c.frameWidth(), frame.sheetX, name + ": body cell x");
            assertEquals(c.bodyFrame() / columns * c.frameHeight(), frame.sheetY, name + ": body cell y");
        }
    }

    /** The body's box is what is drawn: every opaque pixel's row and column inside the frame, mirrored with the facing. */
    @Test void theBodysBoxCoversItsDrawingFacingEitherWay() throws IOException {
        for (String name : new String[]{"Bat", "RedMob", "YellowMob"}) {
            Case c = CASES.get(name);
            boolean[] drawn = mask(javax.imageio.ImageIO.read(root().resolve(c.sheet()).toFile()), c.bodyFrame(), c);
            for (boolean right : new boolean[]{true, false}) {
                Level level = harness.roomOf(c.map(), 0);
                Enemy<?> monster = c.find().apply(level);
                monster.facingRight = right;
                Remains body = body(c, level);
                Rectangle box = body.remainsInto(new Rectangle());
                boolean[] seen = right ? drawn : mirror(drawn, c);
                int minX = c.frameWidth(), maxX = 0, minY = c.frameHeight(), maxY = 0;
                for (int y = 0; y < c.frameHeight(); y++)
                    for (int x = 0; x < c.frameWidth(); x++)
                        if (seen[y * c.frameWidth() + x]) { minX = Math.min(minX, x); maxX = Math.max(maxX, x); minY = Math.min(minY, y); maxY = Math.max(maxY, y); }
                // A mob mirrors about its body hitbox's centre (Actor.pivotX), which is not the frame's.
                float shift = right ? 0 : 2 * (monster.hitbox.offsetX + monster.hitbox.width / 2) - c.frameWidth();
                assertEquals(monster.position.x + shift + minX, box.x, .01f, name + " left, facing right " + right);
                assertEquals(monster.position.x + shift + maxX + 1, box.x + box.width, .01f, name + " right, facing right " + right);
                assertEquals(monster.position.y + minY, box.y, .01f, name + " top");
                assertEquals(monster.position.y + maxY + 1, box.y + box.height, .01f, name + " floor line");
                assertEquals(320, box.y + box.height, .5f, name + ": it lies on the floor");
            }
        }
    }

    @Test void aBatKilledInTheAirFallsAndLiesOnTheFloor() {
        Level level = harness.roomOf("bat-test", 0);
        Bat bat = first(level, Bat.class);
        bat.collidedWithActor(true);
        float from = bat.position.y;
        frames(level, 6);
        assertTrue(bat.position.y > from, "it falls");
        assertEquals(0, bat.rockAngle(), "nothing moves it: nobody is near");
        frames(level, SETTLE_FRAMES);
        assertTrue(bat.isRemains());
        assertEquals(320, bat.floorY(), .5f);
    }

    @Test void aBatKilledOverAPitLeavesNothing() {
        Level level = harness.roomOf("bat-test", 0);
        Bat bat = first(level, Bat.class);
        bat.position.x = 870;
        bat.collidedWithActor(true);
        frames(level, 2 * SETTLE_FRAMES);
        assertTrue(bat.isRemoved(), "it fell out of the room");
        assertTrue(bat.isDefeated(), "and stays a kill");
        assertFalse(bat.isRemains());
    }

    @Test void aStompOnAMobsBodyCrumblesItWithTheBounce() {
        for (String name : new String[]{"Bat", "RedMob", "YellowMob"}) {
            Case c = CASES.get(name);
            Level level = harness.roomOf(c.map(), 0);
            Remains body = body(c, level);
            Rectangle box = body.remainsInto(new Rectangle());
            // The hero's feet just above the body, falling onto it.
            level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y - 48 - 1);
            level.player.velocity.set(0, 120);
            for (int f = 0; f < ROCK_FRAMES && body.isRemains(); f++) frames(level, 1);
            assertTrue(((Enemy<?>) body).isRemoved(), name + ": the stomp crumbles it");
            assertTrue(level.player.velocity.y < 0, name + ": with the normal bounce");
        }
    }

    @Test void aRedMobKilledMidWhipLeavesNoLiveAttack() {
        Level level = harness.roomOf("redmob-test", 0);
        RedMob mob = first(level, RedMob.class);
        level.player.position.set(mob.attackBounds().x - HeroBody.CENTRE, level.player.position.y);
        for (int f = 0; f < 60 && !mob.isAttackActive(); f++) {
            frames(level, 1);
            if (mob.getState() == RedMob.State.ATTACK) level.player.position.set(32, level.player.position.y);
        }
        assertTrue(mob.isAttackActive(), "the whip is out");
        mob.collidedWithActor(true);
        assertFalse(mob.isAttackActive());
    }

    /** The swing that kills a monster does not crumble its body (D101), also when it goes on to kill a second one. */
    @Test void aSwingThatKillsTwoMonstersLeavesBothBodies() {
        Level level = harness.roomOf("redmob-test", 0);
        RedMob first = first(level, RedMob.class);
        YellowMob second = new YellowMob(harness.assets(), harness.game(), first.position.x, first.position.y, 48, 32, 0, 0);
        second.setPlayer(level.player);
        second.setRoom(level.ground, level.fx);
        level.objects.add(second);
        // The hero just left of both, facing them: his blade reaches the two standing boxes and, after, the lying ones.
        level.player.position.set(first.position.x + first.hitbox.offsetX - 38, 320 - 48);
        frames(level, 2);
        harness.pressed.add(Input.Keys.K);
        frames(level, SETTLE_FRAMES);
        assertTrue(first.isDefeated() && second.isDefeated(), "one swing kills both");
        assertFalse(first.isRemoved(), "the first body stays");
        assertFalse(second.isRemoved(), "the second body stays");
    }

    // ---- one sway for every hard body (#1055, D291) ----------------------------------------------------------------------------

    /** A monster of the case killed high over its floor, the hero far away: it falls for a good while, whatever it is. */
    private RemainsEnemy<?> falling(Case c, Level level) {
        RemainsEnemy<?> m = (RemainsEnemy<?>) c.find().apply(level);
        level.player.position.set(32, level.player.position.y);
        if (m instanceof Bat || m instanceof Owl || m instanceof Magpie || m instanceof FlyingBeetle) { m.collidedWithActor(true); frames(level, 3); return m; }
        m.collidedWithActor(true);
        m.position.y -= 80;
        m.setOnGround(false);
        frames(level, 3);
        return m;
    }

    private static void assertInTheAir(String name, Remains body) {
        Rectangle box = body.remainsInto(new Rectangle());
        assertTrue(box.y + box.height < 320 - 4, name + ": still falling, its bottom at " + (box.y + box.height));
    }

    @Test void aPasserSwaysAFallingHardBodyAndNoSoftOne() {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) {
            String name = entry.getKey();
            for (int direction : new int[]{1, -1}) {
                Level level = harness.roomOf(entry.getValue().map(), 0);
                RemainsEnemy<?> body = falling(entry.getValue(), level);
                float first = 0, max = 0;
                for (int f = 0; f < 8; f++) {
                    Rectangle box = body.remainsInto(new Rectangle());
                    level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y + box.height / 2 - 30);   // beside it all the way down
                    level.player.velocity.set(120 * direction, 0);
                    frames(level, 1);
                    if (body.isRemoved()) break;
                    if (f < 3) assertInTheAir(name, body);
                    if (first == 0) first = body.rockAngle();
                    max = Math.max(max, Math.abs(body.rockAngle()));
                }
                if (!entry.getValue().rocks()) assertEquals(0, max, 0f, name + ": a soft body, no sway");
                else assertTrue(first * direction > 1, name + ": pushed the way the hero goes, " + direction + ", by " + first);
            }
        }
    }

    @Test void aStompTheSwordAndAFireFinishABodyInTheAirForEveryMonster() {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) for (String how : new String[]{"stomp", "sword", "fire"}) {
            String name = entry.getKey() + ", " + how;
            Level level = harness.roomOf(entry.getValue().map(), 0);
            RemainsEnemy<?> body = falling(entry.getValue(), level);
            assertInTheAir(name, body);
            assertTrue(body.isRemains(), name + ": a body from the kill on");
            switch (how) {
                case "stomp" -> {
                    Rectangle box = body.remainsInto(new Rectangle());
                    level.player.position.set(box.x + box.width / 2 - HeroBody.CENTRE, box.y - 48 - 1);
                    level.player.velocity.set(0, 300);
                    for (int f = 0; f < 6 && !body.isRemoved(); f++) frames(level, 1);
                    assertTrue(level.player.velocity.y < 0, name + ": with the bounce");
                }
                case "sword" -> body.hitBySword();
                default -> {
                    body.burnUp();
                    assertFalse(body.isRemains(), name + ": it burns");
                    frames(level, (int) Math.ceil(RemainsEnemy.BURN_SECONDS / STEP) + 1);
                }
            }
            assertTrue(body.isRemoved(), name + ": gone");
        }
    }

    /** A falling bird is reached in the box it stood in, and in the smaller, wider one of its lying pose once it has landed (D291). */
    @Test void aFallingBirdIsReachedInItsStandingBox() {
        for (String name : new String[]{"Owl", "Magpie"}) {
            Level level = harness.roomOf(CASES.get(name).map(), 0);
            RemainsEnemy<?> bird = falling(CASES.get(name), level);
            Rectangle air = bird.remainsInto(new Rectangle());
            frames(level, 2 * SETTLE_FRAMES);
            Rectangle lying = bird.remainsInto(new Rectangle());
            boolean owl = name.equals("Owl");
            assertEquals(owl ? "24 x 28, then 30 x 15" : "20 x 19, then 24 x 10", String.format(java.util.Locale.ROOT, "%.0f x %.0f, then %.0f x %.0f",
                air.width, air.height, lying.width, lying.height), name);
        }
    }

    /** A monster passing pushes a body the way it flies, not always one way (the review of #1061, its fault 6). */
    @Test void aPassingMonsterPushesABodyTheWayItHeads() {
        for (String name : new String[]{"Beetle", "Snail", "Hedgehog"}) for (int direction : new int[]{1, -1}) {
            Case c = CASES.get(name);
            Level level = harness.roomOf(c.map(), 0);
            RemainsEnemy<?> body = (RemainsEnemy<?>) body(c, level);
            frames(level, SETTLE_FRAMES);
            Rectangle box = body.remainsInto(new Rectangle());
            Bat flying = new Bat(harness.assets(), harness.game(), box.x + box.width / 2 - 8 - 48 * direction, box.y, 16, 16, false, direction < 0 ? 6 : 0, direction < 0 ? 0 : 6);   // it turns at once at the end it starts on
            flying.setPlayer(level.player);
            flying.setRoom(level.ground, level.fx);
            level.objects.add(flying);
            float first = 0;
            for (int f = 0; f < SETTLE_FRAMES && first == 0; f++) { frames(level, 1); first = body.rockAngle(); }
            assertEquals(direction, Math.signum(first), 0f, name + ": pushed the way the bat flies");
        }
    }

    @Test void aPassingMonsterLeavesASoftBodyStill() {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (!entry.getValue().rocks()) {
            Case c = entry.getValue();
            Level level = harness.roomOf(c.map(), 0);
            RemainsEnemy<?> body = (RemainsEnemy<?>) body(c, level);
            frames(level, SETTLE_FRAMES);
            Rectangle box = body.remainsInto(new Rectangle());
            Bat passer = passer(level, box);
            assertEquals(0, stepWith(level, body, passer, passer.position.x), 0f, entry.getKey());
        }
    }

    /**
     * The joint with the floor (D291): at every angle up to the cap, facing either way, the lowest drawn pixel of a swaying body is on the floor line,
     * never under it and never over it, so the body rolls on its low corner. The corners are typed per monster ({@code CORNERS}); this measures them on
     * the shipped sheets. At rest the frame is drawn upright on whole px.
     */
    @Test void aSwayingBodyRollsOnItsLowCornerAndNeverSinksIntoTheFloor() throws ReflectiveOperationException {
        var angle = Sway.class.getDeclaredField("angle");
        angle.setAccessible(true);
        var swing = RemainsEnemy.class.getDeclaredField("swing");
        swing.setAccessible(true);
        for (Map.Entry<String, Case> entry : CASES.entrySet()) for (boolean right : new boolean[]{true, false}) {
            Case c = entry.getValue();
            Level level = harness.roomOf(c.map(), 0);
            Enemy<?> monster = c.find().apply(level);
            RemainsEnemy<?> body = (RemainsEnemy<?>) body(c, level);
            frames(level, 2 * SETTLE_FRAMES);
            body.facingRight = right;
            String name = entry.getKey() + " facing " + (right ? "right" : "left");
            DrawLog log = new DrawLog();
            body.render(log);
            assertEquals(0, log.lastPlace.m01, 0f, name + ": upright at rest");
            assertEquals(body.position.y, log.lastPlace.m12, 0f, name + ": not lifted at rest");
            assertEquals(body.floorY(), new DrawnPixels(log, c.frameWidth(), c.frameHeight()).bottom, .001f, name + ": on the floor at rest");
            if (!c.rocks()) continue;
            for (float a = -Sway.MAX_DEGREES; a <= Sway.MAX_DEGREES; a += .5f) {
                angle.setFloat(swing.get(body), a);
                body.render(log);
                DrawnPixels drawn = new DrawnPixels(log, c.frameWidth(), c.frameHeight());
                assertEquals(body.floorY(), drawn.bottom, .1f, name + " at " + a + " degrees: its lowest corner on the floor line");
                Rectangle frame = new Rectangle(right ? body.position.x : body.position.x + 2 * (monster.hitbox.offsetX + monster.hitbox.width / 2) - c.frameWidth(), body.position.y, c.frameWidth(), c.frameHeight());
                assertTrue(drawn.left >= frame.x - 12 && drawn.right <= frame.x + frame.width + 12 && drawn.top >= frame.y - 12, name + " at " + a + ": within its frame grown by 12 px");
            }
        }
    }

    // ---- a body over an edge (#1055, the review of PR 1074) ----------------------------------------------------------------

    /** Where the test floors lie, clear of every test map's own things. */
    private static final float LEDGE = 200;
    /**
     * The most (px) a body may be farther from its floor than at rest, up to the peak of one push and up to the cap, and the most it may dig into it: measured 1.22
     * (a snail's shell held by its last px), 2.41 and 0.52. The most its picture may move up or down in a frame: 2.75 measured, the owl's wide wing at the fastest.
     */
    private static final float OFF_FLOOR = 1.3f, OFF_FLOOR_AT_CAP = 2.5f, IN_FLOOR = .6f, MAX_STEP = 2.9f, ONE_PUSH_DEGREES = 25;

    /** A body of the case in a room whose only floors are the hero's, far away, and what {@code floors} adds round the body's box; it falls onto them and lies. */
    private RemainsEnemy<?> bodyOn(Case c, Level level, boolean right, java.util.function.Consumer<Rectangle> floors) {
        RemainsEnemy<?> body = (RemainsEnemy<?>) c.find().apply(level);
        body.facingRight = right;
        body(c, level);
        body.facingRight = right;
        level.ground.collisionBlocks.clear();
        level.ground.escalators.clear();
        level.ground.collisionBlocks.add(CollisionBlock.plain(level.player.position.x - 64, 320, 160, 32));
        body.position.y += LEDGE - 30 - body.floorY();   // over the 24 px from which a one-way platform catches a body at rest
        body.velocity.setZero();
        floors.accept(body.remainsInto(new Rectangle()));
        frames(level, SETTLE_FRAMES);
        assertFalse(body.isRemoved(), c.map() + ": it lies on the test floor");
        return body;
    }

    /** The swing of a body put at {@code degrees}, drawn. */
    private static DrawnPixels drawnAt(Case c, RemainsEnemy<?> body, float degrees) throws ReflectiveOperationException {
        var swing = RemainsEnemy.class.getDeclaredField("swing");
        var angle = Sway.class.getDeclaredField("angle");
        swing.setAccessible(true);
        angle.setAccessible(true);
        angle.setFloat(swing.get(body), degrees);
        DrawLog log = new DrawLog();
        body.render(log);
        return new DrawnPixels(log, c.frameWidth(), c.frameHeight());
    }

    /** At every angle up to the cap the part of the body between {@code from} and {@code to} stays as near its floor as at rest, within the bounds above. */
    private static void assertRests(Case c, RemainsEnemy<?> body, float from, float to, String label) throws ReflectiveOperationException {
        float rest = Math.max(0, drawnAt(c, body, 0).offFloor(body.floorY(), from, to));
        for (float a = -Sway.MAX_DEGREES; a <= Sway.MAX_DEGREES; a += 4) {
            float off = drawnAt(c, body, a).offFloor(body.floorY(), from, to);
            assertTrue(off - rest <= (Math.abs(a) <= ONE_PUSH_DEGREES ? OFF_FLOOR : OFF_FLOOR_AT_CAP), label + " at " + a + " degrees: " + off + " px over its floor, " + rest + " at rest");
            assertTrue(-off <= IN_FLOOR, label + " at " + a + " degrees: " + -off + " px in its floor");
        }
    }

    /** The fault of the review: a body leaning towards the pit it hangs over stayed up on the corner that had nothing under it, up to 12 px in the air. */
    @Test void aBodyOverAnEdgeRollsOnThePartItsFloorHolds() throws ReflectiveOperationException {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks())
            for (boolean right : new boolean[]{true, false}) for (boolean pitRight : new boolean[]{true, false}) for (float held = 1; held <= 25; held += 4) {
                Case c = entry.getValue();
                Level level = harness.roomOf(c.map(), 0);
                float[] edge = new float[1];
                float share = held;
                RemainsEnemy<?> body = bodyOn(c, level, right, box -> {
                    edge[0] = pitRight ? box.x + Math.min(share, box.width) : box.x + box.width - Math.min(share, box.width);
                    level.ground.collisionBlocks.add(CollisionBlock.plain(pitRight ? edge[0] - 160 : edge[0], LEDGE, 160, 32));
                });
                assertEquals(LEDGE, body.floorY(), .01f);
                assertRests(c, body, pitRight ? -10_000 : edge[0], pitRight ? edge[0] : 10_000,
                    entry.getKey() + " facing " + (right ? "right" : "left") + ", the pit " + (pitRight ? "right" : "left") + ", held by " + held + " px");
            }
    }

    /** On a one-way platform narrower than the body, and on one in two pieces that join. */
    @Test void aBodyOnANarrowPlatformRollsOnIt() throws ReflectiveOperationException {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks())
            for (boolean right : new boolean[]{true, false}) for (float at = -4; at <= 20; at += 6) {
                Case c = entry.getValue();
                Level level = harness.roomOf(c.map(), 0);
                float[] from = new float[1];
                float offset = at;
                RemainsEnemy<?> body = bodyOn(c, level, right, box -> {
                    from[0] = box.x + Math.min(offset, box.width - 2);
                    level.ground.collisionBlocks.add(CollisionBlock.platform(from[0] + 4, LEDGE, 4, 8));
                    level.ground.collisionBlocks.add(CollisionBlock.platform(from[0], LEDGE, 4, 8));
                });
                assertRests(c, body, from[0], from[0] + 8, entry.getKey() + " facing " + (right ? "right" : "left") + ", a platform 8 px wide at " + at);
            }
    }

    /** On a lift, up and down, and on one that slides away under it: the edge is the lift's own, where it is now. */
    @Test void aBodyOverTheEdgeOfALiftRollsOnIt() throws ReflectiveOperationException {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks()) for (boolean vertical : new boolean[]{true, false}) {
            Case c = entry.getValue();
            Level level = harness.roomOf(c.map(), 0);
            Escalator[] lift = new Escalator[1];
            RemainsEnemy<?> body = bodyOn(c, level, true, box -> {
                lift[0] = new Escalator(harness.assets(), box.x + box.width / 2 - 32, LEDGE, 32, 16, vertical, vertical ? 2 : 0, 2, "", true);
                level.ground.escalators.add(lift[0]);
                level.objects.add(lift[0]);
            });
            for (int f = 0; f < SETTLE_FRAMES; f++) {
                drawnAt(c, body, 0);
                frames(level, 1);
                if (body.currentEscalator() == null || f % 6 != 0) continue;
                // Both are drawn after the update; the lift may have moved on by one frame after it carried the body.
                assertRests(c, body, lift[0].getX(), lift[0].getX() + lift[0].getWidth(), entry.getKey() + " on a lift, " + (vertical ? "up and down" : "sideways") + ", frame " + f);
            }
        }
    }

    /** A lift stopped at the ground it docks at holds the body together with that ground, not alone. */
    @Test void aBodyOnADockedLiftRestsOnTheGroundBesideItToo() throws ReflectiveOperationException {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks()) for (boolean liftRight : new boolean[]{true, false}) {
            Case c = entry.getValue();
            Level level = harness.roomOf(c.map(), 0);
            Escalator[] lift = new Escalator[1];
            RemainsEnemy<?> body = bodyOn(c, level, true, box -> {   // the lift is exactly as wide as the body's box: nothing else holds it
                lift[0] = new Escalator(harness.assets(), box.x, LEDGE, box.width, 16, true, 2, 2, "", false);
                level.ground.escalators.add(lift[0]);
                level.objects.add(lift[0]);
            });
            Rectangle box = body.remainsInto(new Rectangle());
            float edge = liftRight ? lift[0].getX() : lift[0].getX() + lift[0].getWidth();
            level.ground.collisionBlocks.add(CollisionBlock.plain(liftRight ? edge - 160 : edge, LEDGE, 160, 32));
            Bat passer = passer(level, box);
            for (int f = 0; f < 30; f++) stepWith(level, body, passer, box.x + box.width / 2 - 8);
            String label = entry.getKey() + " on a docked lift, " + (liftRight ? "right" : "left") + " of the ground";
            assertNotNull(body.currentEscalator(), label + ": the lift still carries it");
            float held = liftRight ? heldBy(body, "heldLeft") : heldBy(body, "heldRight");
            assertTrue(liftRight ? held < edge - 1 : held > edge + 1, label + ": the ground holds it too, to " + held + " past " + edge);
            assertRests(c, body, liftRight ? -10_000 : lift[0].getX(), liftRight ? lift[0].getX() + lift[0].getWidth() : 10_000, label);
        }
    }

    /** Where (world x) the floor holding a body ends on one side, {@code heldLeft} or {@code heldRight}. */
    private static float heldBy(RemainsEnemy<?> body, String side) throws ReflectiveOperationException {
        var field = RemainsEnemy.class.getDeclaredField(side);
        field.setAccessible(true);
        return body.position.x + field.getFloat(body);
    }

    /** Before the game starts (the book, a healer scene) no monster with a body of its own moves or counts time; then it does. */
    @Test void noMonsterActsBeforeTheGameStarts() throws ReflectiveOperationException {
        var clock = BodyEnemy.class.getDeclaredField("stateClock");
        clock.setAccessible(true);
        for (Map.Entry<String, Case> entry : CASES.entrySet()) {
            Level level = harness.roomOf(entry.getValue().map(), 0);
            if (!(entry.getValue().find().apply(level) instanceof BodyEnemy<?> monster)) continue;
            float x = monster.position.x, y = monster.position.y, was = clock.getFloat(monster);
            harness.notStarted = true;
            for (int f = 0; f < 30; f++) monster.update(STEP);
            harness.notStarted = false;
            assertEquals(was, clock.getFloat(monster), 0f, entry.getKey() + ": no time passes");
            assertEquals(x, monster.position.x, 0f, entry.getKey());
            assertEquals(y, monster.position.y, 0f, entry.getKey());
            monster.collidedWithActor(true);
            harness.notStarted = true;
            for (int f = 0; f < 30; f++) monster.update(STEP);
            harness.notStarted = false;
            assertEquals(0, clock.getFloat(monster), 0f, entry.getKey() + ": nor over its body");
        }
    }

    /** What counts as floor under a body: a wall on the line, a lift that stands and a platform that has not dropped; a dropped one no longer does. */
    @Test void aWallAStoppedLiftAndAStandingPlatformAreFloorADroppedPlatformIsNot() {
        Level level = harness.roomOf("beetle-test", 0);
        level.ground.collisionBlocks.clear();
        level.ground.escalators.clear();
        level.ground.fallingPlatforms.clear();
        level.ground.collisionBlocks.add(CollisionBlock.plain(0, LEDGE, 100, 16));
        Rectangle floor = new Rectangle();

        level.ground.collisionBlocks.add(CollisionBlock.plain(100, LEDGE - 32, 16, 64));
        assertTrue(level.ground.floorInto(LEDGE, 80, 110, floor));
        assertEquals(116, floor.x + floor.width, 0f, "the wall standing on the line");
        level.ground.collisionBlocks.remove(1);

        level.ground.escalators.add(new Escalator(harness.assets(), 100, LEDGE, 32, 16, true, 2, 2, "", false));
        assertTrue(level.ground.floorInto(LEDGE, 80, 110, floor));
        assertEquals(132, floor.x + floor.width, 0f, "the stopped lift");
        level.ground.escalators.clear();
        level.ground.escalators.add(new Escalator(harness.assets(), 100, LEDGE, 32, 16, true, 2, 2, "", true));
        assertTrue(level.ground.floorInto(LEDGE, 80, 110, floor));
        assertEquals(100, floor.x + floor.width, 0f, "a lift under way is not");
        level.ground.escalators.clear();

        FallingPlatform platform = new FallingPlatform(harness.assets(), 100, LEDGE, 32, 16, o -> { }, null);
        level.ground.fallingPlatforms.add(platform);
        assertTrue(level.ground.floorInto(LEDGE, 80, 110, floor));
        assertEquals(132, floor.x + floor.width, 0f, "the platform before it drops");
        platform.restore(new FallingPlatform.Snapshot(100, LEDGE, true, 0f, 1f, true, 0f, false));
        assertTrue(platform.hasDropped());
        assertTrue(level.ground.floorInto(LEDGE, 80, 110, floor));
        assertEquals(100, floor.x + floor.width, 0f, "a dropped platform is not, though still at the line");
    }

    /** A floor that shrank under a lying body (a lift that left, a platform that broke off) counts at the next push. */
    @Test void aPushLooksAtTheFloorAnew() throws ReflectiveOperationException {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks()) {
            Case c = entry.getValue();
            Level level = harness.roomOf(c.map(), 0);
            RemainsEnemy<?> body = bodyOn(c, level, true, box -> level.ground.collisionBlocks.add(CollisionBlock.plain(box.x - 80, LEDGE, 200, 32)));
            Rectangle box = body.remainsInto(new Rectangle());
            float edge = box.x + 5;
            level.ground.collisionBlocks.remove(level.ground.collisionBlocks.size() - 1);
            level.ground.collisionBlocks.add(CollisionBlock.plain(edge - 160, LEDGE, 160, 32));
            Bat passer = passer(level, box);
            for (int f = 0; f < 30; f++) stepWith(level, body, passer, box.x + box.width / 2 - 8);
            assertRests(c, body, -10_000, edge, entry.getKey() + " on a floor that broke off");
        }
    }

    /** A kill starts the body still, whatever the swing was: the boss's flying beetle is the same object at every summons. */
    @Test void aKillStartsTheBodyStill() throws ReflectiveOperationException {
        var swing = RemainsEnemy.class.getDeclaredField("swing");
        swing.setAccessible(true);
        for (Map.Entry<String, Case> entry : CASES.entrySet()) {
            Level level = harness.roomOf(entry.getValue().map(), 0);
            RemainsEnemy<?> monster = (RemainsEnemy<?>) entry.getValue().find().apply(level);
            ((Sway) swing.get(monster)).push(1);
            ((Sway) swing.get(monster)).update(STEP);
            level.player.position.set(32, level.player.position.y);
            monster.collidedWithActor(true);
            assertEquals(0, monster.rockAngle(), 0f, entry.getKey());
        }
    }

    /** No jump: wherever the edge is, also just under a corner, and when the body lands on it in mid swing, the picture never moves up or down by more than a swing does. */
    @Test void aSwayingBodyOverAnEdgeNeverJumps() throws ReflectiveOperationException {
        var swingField = RemainsEnemy.class.getDeclaredField("swing");
        swingField.setAccessible(true);
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks())
            for (boolean right : new boolean[]{true, false}) for (float held = 1; held <= 25; held += 2) for (float push : new float[]{1, -1}) for (float falls : new float[]{0, 6, 24}) {
                Case c = entry.getValue();
                Level level = harness.roomOf(c.map(), 0);
                float share = held;
                RemainsEnemy<?> body = bodyOn(c, level, right, box -> level.ground.collisionBlocks.add(
                    CollisionBlock.plain(box.x + Math.min(share, box.width) - 160, LEDGE, 160, 32)));
                body.position.y -= falls;   // 6 px: it lands at the first peak
                ((Sway) swingField.get(body)).push(push);
                DrawLog log = new DrawLog();
                body.render(log);
                float was = lift(log, c, body);
                for (int f = 0; f < 240; f++) {
                    frames(level, 1);
                    body.render(log);
                    float now = lift(log, c, body);
                    assertTrue(Math.abs(now - was) <= MAX_STEP, entry.getKey() + " facing " + (right ? "right" : "left") + " held by " + held + " pushed " + push + " falling " + falls + " px"
                        + ", frame " + f + ": lifted from " + was + " to " + now);
                    was = now;
                }
                assertEquals(0, body.rockAngle(), 0f);
                assertEquals(0, was, 0f, "back at rest exactly where it lay");
            }
    }

    /** How far the picture is drawn above where the body is: the pivot, the point that does not turn, is the middle of the turn at the floor line. */
    private static float lift(DrawLog log, Case c, RemainsEnemy<?> body) {
        double a = Math.toRadians(body.rockAngle());
        var m = log.lastPlace;
        // The pivot p (frame px) goes to its own x: solve from the mirrored or plain turn about (p, floor).
        float side = Math.signum(m.m00), floor = body.floorY() - body.position.y;
        float middle = pivot(body);
        float y = m.m10 * middle + m.m11 * floor + m.m12;
        assertEquals(Math.cos(a), m.m00 * side, .001, c.map());
        return body.floorY() - y;
    }

    private static float pivot(RemainsEnemy<?> body) {
        try {
            var field = body.getClass().getDeclaredField("PIVOT_X");
            field.setAccessible(true);
            return ((Number) field.get(null)).floatValue();
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** A monster's every arrival pushes the body again, and neither the hero nor a monster hides the other's (the review's faults 16 and 29). */
    @Test void theHeroAndMonstersPushABodyApartAndAtEveryArrival() {
        for (Map.Entry<String, Case> entry : CASES.entrySet()) if (entry.getValue().rocks()) {
            Case c = entry.getValue();
            Level level = harness.roomOf(c.map(), 0);
            RemainsEnemy<?> body = (RemainsEnemy<?>) body(c, level);
            for (var o : List.copyOf(level.objects)) if (o instanceof Enemy<?> e && e != body) level.objects.remove(o);
            frames(level, SETTLE_FRAMES);
            Rectangle box = body.remainsInto(new Rectangle());
            Bat passer = passer(level, box);
            float far = passer.position.x + 2000, near = passer.position.x;
            for (int arrival = 0; arrival < 3; arrival++) {
                assertTrue(stepWith(level, body, passer, near) > 3, entry.getKey() + ", arrival " + arrival + ": the monster pushes it");
                assertTrue(stepWith(level, body, passer, near) < 5.5f, entry.getKey() + ": once while it stays");
                while (body.rockAngle() != 0) stepWith(level, body, passer, far);
            }
            for (boolean heroFirst : new boolean[]{true, false}) {
                float hero = box.x + box.width / 2 - HeroBody.CENTRE, away = level.player.position.x, floor = level.player.position.y;
                if (heroFirst) level.player.position.x = hero;
                stepWith(level, body, passer, heroFirst ? far : near);
                for (int f = 0; f < 240; f++) { if (heroFirst) level.player.position.set(hero, floor); stepWith(level, body, passer, heroFirst ? far : near); }
                assertEquals(0, body.rockAngle(), 0f, entry.getKey() + ": still, though one passer stays");
                level.player.position.set(hero, floor);
                stepWith(level, body, passer, near);
                assertNotEquals(0, body.rockAngle(), entry.getKey() + ": the other's arrival pushes it, the hero first: " + heroFirst);
                level.player.position.set(away, floor);
                for (int f = 0; f < 240; f++) stepWith(level, body, passer, far);
            }
        }
    }

    private Bat passer(Level level, Rectangle box) {
        Bat bat = new Bat(harness.assets(), harness.game(), box.x + box.width / 2 - 8, box.y + box.height - 16, 16, 16, false, 0, 1);
        bat.setPlayer(level.player);
        level.objects.add(bat);
        return bat;
    }

    /** One frame with the bat held at {@code x}, moving right; how far the body's swing went in it. */
    private float stepWith(Level level, RemainsEnemy<?> body, Bat passer, float x) {
        float before = body.rockAngle(), y = body.floorY() - 16;
        passer.position.set(x, y);
        passer.velocity.set(60, 0);
        body.update(STEP);
        return body.rockAngle() - before;
    }

    @Test void aFlyingBatRocksABodyItPasses() {
        Level level = harness.roomOf("beetle-test", 0);
        Beetle lying = (Beetle) beetle(level);
        lying.collidedWithActor(true);
        level.player.position.set(32, level.player.position.y);
        frames(level, SETTLE_FRAMES);
        Bat flying = new Bat(harness.assets(), harness.game(), lying.position.x - 48, lying.floorY() - 16, 16, 16, false, 0, 6);
        flying.setPlayer(level.player);
        flying.setRoom(level.ground, level.fx);
        level.objects.add(flying);
        float max = 0;
        for (int f = 0; f < SETTLE_FRAMES; f++) { frames(level, 1); max = Math.max(max, Math.abs(lying.rockAngle())); }
        assertTrue(max > 0, "any actor passing moves a body (D119)");
    }

    @Test void theListIsNotEmpty() { assertFalse(List.copyOf(CASES.keySet()).isEmpty()); }
}
