package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.testsupport.BuiltLevels;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.Crystal;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.DripStalactite;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.FallingBranch;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.HoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every beat of every trap of the shipped levels (D93, #977): its sound, its volume, whether it is heard from out of the camera's view, its shake and its chips.
 * The trap's own callback is run as {@link Spawner} tied it; when it runs is the test of the trap's own class. The ember fissure, which no level has, is in
 * {@code EmberFissureTest}.
 */
class TrapCuesTest {
    private static final float VIEW_W = 640, VIEW_H = 360, FAR = 5000, TOUCH = 1;
    /** The beats that shake the picture, and those that throw dust or chips. */
    private static final Set<String> SHAKING = Set.of("stone_impact", "explosion", "trunk_break"),
        CHIPS = Set.of("stone_impact", "branch_impact", "platform_crack of FallingPlatform", "deadfall_knock", "thorn_spring of ROOT");

    /** @param everywhere heard with the trap out of the view too */
    private record Cue(Class<?> trap, Consumer<Object> beat, String heard, boolean everywhere, java.util.function.Predicate<Object> which) {
        Cue(Class<?> trap, Consumer<Object> beat, String heard, boolean everywhere) { this(trap, beat, heard, everywhere, t -> true); }
        /** The beat belongs to some traps of the class alone. */
        Cue only(java.util.function.Predicate<Object> traps) { return new Cue(trap, beat, heard, everywhere, traps); }
    }

    /** The rotten bough (D348) is a falling stone that hangs on a tree. */
    private static boolean bough(Object trap) { return ((FallingStone) trap).trunkSide() != 0; }

    private static Cue always(Class<?> trap, String callback, String sound) { return new Cue(trap, t -> ((Runnable) read(t, callback)).run(), sound + " 1.0", true); }
    private static Cue onScreen(Class<?> trap, String callback, String sound) { return new Cue(trap, t -> ((Runnable) read(t, callback)).run(), sound + " 1.0", false); }
    private static Cue trunk(Consumer<RollingTrunk> beat, String sound) { return new Cue(RollingTrunk.class, t -> beat.accept((RollingTrunk) t), sound + " 1.0", false); }
    private static Cue chase(Consumer<BrambleChase.Listener> beat, String heard) { return new Cue(BrambleChase.class, t -> beat.accept((BrambleChase.Listener) read(t, "listener")), heard, true); }
    private static Cue crystal(Consumer<Crystal.Listener> beat, String sound) { return new Cue(Crystal.class, t -> beat.accept((Crystal.Listener) read(t, "listener")), sound + " 1.0", true); }
    private static Cue drip(Consumer<DripStalactite.Listener> beat, String sound) { return new Cue(DripStalactite.class, t -> beat.accept((DripStalactite.Listener) read(t, "listener")), sound + " 1.0", true); }
    private static RollingTrunk.Listener listener(RollingTrunk trunk) { return (RollingTrunk.Listener) read(trunk, "listener"); }

    private static final List<Cue> CUES = List.of(
        always(FallingStone.class, "onImpact", "stone_impact").only(t -> ((FallingStone) t).trunkSide() == 0),
        always(FallingStone.class, "onImpact", "branch_impact").only(TrapCuesTest::bough),
        always(FallingStone.class, "onCrack", "platform_crack").only(TrapCuesTest::bough),
        always(FallingBranch.class, "onImpact", "branch_impact"),
        always(ThornTrap.class, "onSpring", "thorn_spring"),
        always(ExplosiveTrap.class, "onBlast", "explosion"),
        always(HoneyFungus.class, "onBurst", "spore_puff"),
        always(FalseHoneyFungus.class, "onBurst", "spore_puff"),
        always(FallingPlatform.class, "onGiveWay", "platform_crack"),
        new Cue(DeadfallTrap.class, t -> ((DeadfallTrap.Listener) read(t, "listener")).tripped((DeadfallTrap) t), "deadfall_creak 1.0", true),
        new Cue(DeadfallTrap.class, t -> ((DeadfallTrap.Listener) read(t, "listener")).caught((DeadfallTrap) t), "deadfall_knock 1.0", true),
        chase(l -> l.warned(false), "chase_rustle 1.0"),
        chase(l -> l.warned(true), "chase_rustle_long 1.0"),
        chase(l -> l.crept(.35f), "chase_creep 0.35"),
        chase(BrambleChase.Listener::lashed, "chase_lash 1.0"),
        crystal(l -> l.crystalLighting(false), "crystal_hum"),
        crystal(l -> l.crystalLighting(true), "crystal_hum_long"),
        crystal(Crystal.Listener::crystalNoticed, "crystal_chime"),
        crystal(Crystal.Listener::crystalShot, "crystal_shot"),
        crystal(Crystal.Listener::crystalBurst, "crystal_burst"),
        onScreen(Puffball.class, "onRelease", "puffball_burst"),
        onScreen(Bramble.class, "onWarning", "bramble_rustle"),
        onScreen(Bramble.class, "onGrow", "bramble_lash"),
        onScreen(HangingHive.class, "onWarning", "hive_buzz"),
        onScreen(HangingHive.class, "onRelease", "stinger_rain"),
        onScreen(HangingHive.class, "onKnockDown", "hive_fall"),
        onScreen(LanceRoot.class, "onWarning", "root_creak"),
        onScreen(LanceRoot.class, "onJet", "root_thrust"),
        onScreen(LegHold.class, "onWarning", "leghold_rattle"),
        onScreen(LegHold.class, "onSnap", "leghold_snap"),
        onScreen(Snare.class, "onWhip", "snare_whip"),
        onScreen(Snare.class, "onFray", "snare_fray"),
        onScreen(Snare.class, "onCut", "snare_cut"),
        trunk(t -> listener(t).warned(t), "deadfall_creak"),
        trunk(t -> listener(t).released(t), "platform_crack"),
        trunk(t -> listener(t).rumbled(t), "trunk_rumble"),
        trunk(t -> listener(t).broke(t), "trunk_break"),
        drip(l -> l.swelling(false), "drip_swell"),
        drip(l -> l.swelling(true), "drip_swell_long"),
        drip(DripStalactite.Listener::running, "drip_run"),
        drip(l -> l.splashed(100, 200), "drip_splash"),
        drip(l -> l.cut(100, 200, false), "drip_splash"),
        drip(l -> l.cut(100, 200, true), "drip_splash"));

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle();
    /** What the level is given: {@link #view}, or null while the camera has shown nothing. */
    private Rectangle seen = view;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    private static Object read(Object from, String field) {
        for (Class<?> c = from.getClass(); c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) if (f.getName().equals(field)) {
                f.setAccessible(true);
                try { return f.get(from); } catch (IllegalAccessException e) { throw new AssertionError(e); }
            }
        }
        throw new AssertionError(from.getClass() + " has no " + field);
    }

    /** What its sounds are tested against: the trap's own {@code extentInto}; the others have only their box. */
    private static Rectangle extent(Entity trap) {
        try {
            return (Rectangle) trap.getClass().getMethod("extentInto", Rectangle.class).invoke(trap, new Rectangle());
        } catch (NoSuchMethodException e) {
            return new Rectangle(trap.getX(), trap.getY(), trap.getWidth(), trap.getHeight());
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** Runs the beat in a frame of its own and gives the sounds it made. */
    private List<String> act(Level level, Cue cue, Object trap) {
        level.spawner.nextFrame();
        h.loudness.clear();
        level.fx.environment.clear();
        cue.beat.accept(trap);
        return List.copyOf(h.loudness);
    }

    /** Every room and cave of every level, with the traps of it. */
    private void everyTrap(java.util.function.BiConsumer<Level, Entity> test) {
        for (String name : BuiltLevels.names()) {
            Level level = h.roomOf(name, 0, () -> seen);
            for (int room = 0; room < level.roomCount(); room++) {
                level.memory.room = room;
                level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
                List<Entity> traps = new ArrayList<>(level.ground.fallingPlatforms);
                for (Object o : level.objects) if (o instanceof Entity e) traps.add(e);
                for (Entity trap : traps) test.accept(level, trap);
            }
        }
    }

    private static List<Cue> cuesOf(Entity trap) { return CUES.stream().filter(c -> c.trap == trap.getClass() && c.which.test(trap)).toList(); }

    @Test void everyBeatHasItsOwnSoundVolumeShakeAndChips() {
        Set<Cue> met = new java.util.HashSet<>();
        everyTrap((level, trap) -> {
            for (Cue cue : cuesOf(trap)) {
                met.add(cue);
                String where = level.currentRoomName() + " " + trap.getClass().getSimpleName() + " " + cue.heard, sound = cue.heard.split(" ")[0];
                Rectangle box = extent(trap);
                view.set(box.x + box.width / 2 - VIEW_W / 2, box.y + box.height / 2 - VIEW_H / 2, VIEW_W, VIEW_H);
                assertEquals(List.of(cue.heard), act(level, cue, trap), where);
                assertEquals(SHAKING.contains(sound), level.fx.environment.shake().running(), where + ": the shake");
                String kind = trap instanceof ThornTrap thorn ? thorn.kind().name() : trap.getClass().getSimpleName();
                assertEquals(CHIPS.contains(sound) || CHIPS.contains(sound + " of " + kind),
                    level.fx.environment.dust().count() + level.fx.environment.grit().count() > 0, where + ": dust and chips");
                h.playSounds = false;
                assertEquals(List.of(), act(level, cue, trap), where + " with the sound off");
                h.playSounds = true;
            }
        });
        Set<String> missing = new TreeSet<>();
        for (Cue cue : CUES) if (!met.contains(cue)) missing.add(cue.trap.getSimpleName() + " " + cue.heard);
        assertEquals(Set.of(), missing, "a beat no shipped trap has");
    }

    @Test void aTrapThatRunsByItselfIsHeardOnlyWhileItIsOnTheScreen() {
        everyTrap((level, trap) -> {
            for (Cue cue : cuesOf(trap)) {
                String where = level.currentRoomName() + " " + trap.getClass().getSimpleName() + " " + cue.heard;
                Rectangle box = extent(trap);
                view.set(box.x + FAR, box.y, VIEW_W, VIEW_H);
                assertEquals(cue.everywhere ? List.of(cue.heard) : List.of(), act(level, cue, trap), where + " far off");
                float[][] empty = {{0, 0}, {VIEW_W, 0}, {0, VIEW_H}}; // right over the trap, where an empty rect still overlaps its box
                for (float[] size : empty) {
                    view.set(box.x + (box.width - size[0]) / 2, box.y + (box.height - size[1]) / 2, size[0], size[1]);
                    assertTrue(view.overlaps(box), where + ": the empty view lies over it");
                    assertEquals(cue.everywhere ? List.of(cue.heard) : List.of(), act(level, cue, trap), where + " in an empty view");
                }
                seen = null;
                assertEquals(cue.everywhere ? List.of(cue.heard) : List.of(), act(level, cue, trap), where + " without a view");
                seen = view;
                if (cue.everywhere) continue;
                float[][] beside = {{box.x - VIEW_W, box.y, 1, 0}, {box.x + box.width, box.y, -1, 0}, {box.x, box.y - VIEW_H, 0, 1}, {box.x, box.y + box.height, 0, -1}};
                for (float[] at : beside) {
                    view.set(at[0], at[1], VIEW_W, VIEW_H);
                    assertEquals(List.of(), act(level, cue, trap), where + " at the edge of the view");
                    assertFalse(level.fx.environment.shake().running(), where + " shakes the picture from out of the view");
                    view.set(at[0] + at[2] * TOUCH, at[1] + at[3] * TOUCH, VIEW_W, VIEW_H);
                    assertEquals(List.of(cue.heard), act(level, cue, trap), where + " just inside the view");
                }
            }
        });
    }

    /** #1099: ten copies of one sound that start together are 20 dB louder than one. Every beat of every trap, but the chase's creep, which has its own volume and stands alone. */
    @Test void trapsThatActInOneFrameAreHeardAsOneAndInTheNextFrameAgain() {
        everyTrap((level, trap) -> {
            for (Cue cue : cuesOf(trap)) {
                if (cue.heard.startsWith("chase_creep")) continue;
                String where = level.currentRoomName() + " " + trap.getClass().getSimpleName() + " " + cue.heard;
                Rectangle box = extent(trap);
                view.set(box.x + box.width / 2 - VIEW_W / 2, box.y + box.height / 2 - VIEW_H / 2, VIEW_W, VIEW_H);
                assertEquals(List.of(cue.heard), act(level, cue, trap), where);
                cue.beat.accept(trap);
                assertEquals(List.of(cue.heard), h.loudness, where + ": a second one in the same frame");
                assertEquals(List.of(cue.heard), act(level, cue, trap), where + ": in the next frame");
            }
        });
    }

    /** Every comb of the shipped cave, through the real clock: ten roots in step give one creak and one thrust a turn, each comb its own. */
    @Test void aCombOfTenRootsGivesOneCreakAndOneThrust() {
        view.set(0, 0, 5000, 368);
        Level level = h.room("forest-4", "forest-combs", () -> view);
        level.memory.room = level.roomLayout.decoyNamed("forest-combs-cave").sideRoom();
        level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
        assertEquals("forest-combs-cave", level.currentRoomName());
        List<LanceRoot> roots = level.objects.stream().filter(LanceRoot.class::isInstance).map(LanceRoot.class::cast).toList();
        assertEquals(30, roots.size());
        int[] begun = new int[2];
        List<EmberFissure.Phase> before = new ArrayList<>(roots.stream().map(LanceRoot::currentPhase).toList());
        h.sounds.clear();
        for (int i = 0; i < 2 * 3.1f / HeadlessLevelHarness.STEP; i++) { // two turns of the roots' clock
            level.update(HeadlessLevelHarness.STEP);
            for (int r = 0; r < roots.size(); r++) {
                EmberFissure.Phase now = roots.get(r).currentPhase();
                if (now != before.set(r, now) && now != EmberFissure.Phase.CALM) begun[now == EmberFissure.Phase.WARNING ? 0 : 1]++;
            }
        }
        assertEquals(60, begun[0], "warnings: ten roots, three combs, two turns");
        assertEquals(60, begun[1], "thrusts");
        assertEquals(6, h.sounds.stream().filter("root_creak"::equals).count(), h.sounds.toString());
        assertEquals(6, h.sounds.stream().filter("root_thrust"::equals).count(), h.sounds.toString());
    }

    /** D93 stays: two roots out of step (0.6 s apart) are heard one by one. */
    @Test void twoRootsOutOfStepAreHeardOneByOne() {
        view.set(0, 0, 5000, 368);
        Level level = h.room("forest-2", "forest-fissure", () -> view);
        assertEquals(2, level.objects.stream().filter(LanceRoot.class::isInstance).count());
        h.sounds.clear();
        for (int i = 0; i < 3.5f / HeadlessLevelHarness.STEP; i++) level.update(HeadlessLevelHarness.STEP);
        assertEquals(2, h.sounds.stream().filter("root_creak"::equals).count(), h.sounds.toString());
        assertEquals(2, h.sounds.stream().filter("root_thrust"::equals).count(), h.sounds.toString());
    }

    @Test void aPuffballIsHeardAsFarAsItsCloudReaches() {
        Level level = h.roomOf("rhythm-test", 0);
        Puffball puffball = level.objects.stream().filter(Puffball.class::isInstance).map(Puffball.class::cast).findFirst().orElseThrow();
        Rectangle sac = new Rectangle(puffball.getX(), puffball.getY(), puffball.getWidth(), puffball.getHeight()), cloud = extent(puffball);
        assertEquals(new Rectangle(sac.x + sac.width / 2 - 12, sac.y + sac.height - 24, 24, 24), cloud);
        assertTrue(cloud.x <= sac.x && cloud.y <= sac.y && cloud.x + cloud.width >= sac.x + sac.width, "the sac stands inside it");
    }
}
