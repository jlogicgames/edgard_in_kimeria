package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.WalkingMob;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/**
 * D105 (#499): a new element's first meeting has a safe pocket. Each test stands the hero still, for
 * {@link #POCKET_SECONDS}, at the pocket its room card names (hero centre room x, on the required route just before that beat; the helpers add
 * the room's left edge, {@code RoomEdge.x(map, room)}, so the literal in a test is the card's number, #977)
 * and checks, every frame: nothing harms him; the element is inside the game camera's view (the target the player hands
 * the camera, {@code Player.roomCameraTarget}, at the logical resolution); and over the wait the element is seen acting
 * (a named state or phase, or {@link #MOVES} for one that patrols). {@code RoomCardsTest} checks that each card's
 * `First meeting` names one of these methods, with the room, the element and the pocket x in it; the 96 px clearance is
 * measured on the map there. Two kinds of element that act only on contact have a pocket all the same: an enemy that
 * comes for a hero in its range, watched on its walk from short of the range (the RedMob, {@code forest1MobTheRedMob}; the YellowMob,
 * {@code forestEntryTheYellowMob}, D336), and a touch trap whose trigger lies outside its lethal band, tripped and stood on (the
 * deadfall's vine, {@code forest1DeadfallTheDeadfall}; the false honey fungus's zone, {@code forestCanopyTheFalseFungus}, D105). A trap
 * whose trigger is the lethal spot has no pocket. A skill never acts (D109): its pocket is {@code skillPocket}, the whole first
 * obstacle in view while nothing lethal in the room stirs.
 */
class FirstMeetingPocketTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    /** Longer than every clock in these rooms (the slowest, the hive under the ladder, runs 4.5 s), twice over. */
    private static final float POCKET_SECONDS = 12f;
    /** The signal of an element whose position changed during the wait (a bat on its patrol). */
    static final String MOVES = "MOVES";

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    /** What the element is doing: its state, its clock's phase, and whether it has moved from where it started. */
    private static void signals(Entity e, float startX, float startY, Set<String> out) {
        if (e instanceof Actor<?> a) out.add(String.valueOf(a.getState()));
        if (e instanceof Bramble b) out.add(String.valueOf(b.currentPhase()));
        if (e instanceof BrambleChase c) { out.add(c.phase().name()); for (int n = 0; n < c.lashes(); n++) if (c.lashReach(n) > 3f) out.add("LASH"); } // the wall at rest heaves and throws its canes out and back
        if (e instanceof HangingHive b) out.add(String.valueOf(b.currentPhase()));
        if (e instanceof Puffball b) out.add(String.valueOf(b.currentPhase())); // the puffball neither moves nor acts: its phase is the signal
        if (e instanceof DeadfallTrap b) out.add(b.phase().name());
        if (e instanceof EmberFissure b) out.add(String.valueOf(b.currentPhase()));
        if (e instanceof LegHold b) out.add(b.phase().name());
        if (e instanceof Snare b) out.add(b.phase().name());
        if (e instanceof FungusTrap b) out.add(b.state().name());
        if (e instanceof ThornTrap b) out.add(b.phase().name());
        if (e instanceof ExplosiveTrap b) out.add(b.phase().name());
        if (e instanceof FallingTrap b) out.add(b.state().name());
        if (e instanceof ThornVine v && v.angle() != 0f) out.add(v.angle() < 0 ? "SWING_LEFT" : "SWING_RIGHT");
        if (e.getX() != startX || e.getY() != startY) out.add(MOVES);
    }

    /**
     * Stands the hero with his centre at {@code pocketX} in {@code room} and checks the pocket around the first (lowest x)
     * {@code type} there, the {@code element} of the room card, which must show {@code acting} during the wait.
     */
    private Set<String> pocket(String map, String room, String element, Class<? extends Entity> type, float pocketX, String acting) {
        return pocket(map, room, element, type, pocketX, Float.NaN, acting);
    }

    /**
     * As {@link #pocket(String, String, String, Class, float, String)}, with the hero standing on a support whose top is at
     * {@code standY} (world Y, growing downward) instead of the room's floor: a pocket raised out of a firing line (the snail, D106).
     */
    private Set<String> pocket(String map, String room, String element, Class<? extends Entity> type, float pocketX, float standY, String acting) {
        float edge = RoomEdge.x(map, room);
        Rectangle view = new Rectangle();
        Level level = h.room(map, room, () -> view);
        Rectangle bounds = level.ground.bounds();
        assertEquals(edge, bounds.x, 0.01f, room + ": the room's left edge");
        Entity target = null;
        for (var o : level.objects)
            if (type.isInstance(o) && ((Entity) o).getX() >= bounds.x && ((Entity) o).getX() < bounds.x + bounds.width
                && (target == null || ((Entity) o).getX() < target.getX())) target = (Entity) o;
        for (var o : level.ground.escalators) // escalators are kept apart from the other objects
            if (type.isInstance(o) && o.getX() >= bounds.x && o.getX() < bounds.x + bounds.width && (target == null || o.getX() < target.getX())) target = o;
        assertNotNull(target, room + " holds no " + type.getSimpleName() + " (" + element + ")");
        level.player.position.x = edge + pocketX - level.player.getWidth() / 2;
        if (!Float.isNaN(standY)) {
            level.player.position.y = standY - level.player.getHeight();
            level.player.velocity.setZero();
        }
        assertEquals(edge + pocketX, level.player.centerX(), 0.01f);
        float startX = target.getX(), startY = target.getY();
        Vector2 resolution = h.game().logicalResolution();
        Set<String> seen = new TreeSet<>();
        Rectangle box = new Rectangle();
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) {
            Vector2 camera = level.player.roomCameraTarget();
            view.set(camera.x, camera.y, resolution.x, resolution.y);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), room + ": the hero in the pocket at x " + pocketX + " was hit at " + f * STEP + " s");
            assertTrue(view.overlaps(box.set(target.getX(), target.getY(), target.getWidth(), target.getHeight())), room + ": the " + element + " left the camera's view at " + f * STEP + " s");
            signals(target, startX, startY, seen);
            if (!Float.isNaN(standY)) assertEquals(standY, level.player.position.y + level.player.getHeight(), 0.5f, room + ": the hero left the raised pocket");
        }
        assertTrue(seen.contains(acting), room + ": the " + element + " never showed " + acting + " from the pocket, only " + seen);
        return seen;
    }

    /** Anything in the room that can kill the hero: an enemy, a lethal hazard, or a trap with a trigger (D109). */
    private static boolean lethal(Object o) {
        return o instanceof Enemy<?> || o instanceof LethalHazard || o instanceof DeadfallTrap || o instanceof FungusTrap
            || o instanceof FallingTrap || o instanceof ExplosiveTrap || o instanceof ThornTrap || o instanceof LegHold;
    }

    /** A lethal object's position and everything it shows ({@link #signals}): the sum of what could stir. */
    private static String stir(Entity e) {
        Set<String> out = new TreeSet<>();
        signals(e, e.getX(), e.getY(), out);
        return e.getX() + "," + e.getY() + out;
    }

    /**
     * The pocket of a skill (D109): it never acts, so the hero stands at {@code pocketX} for {@link #POCKET_SECONDS} and, every
     * frame, is never hit, has the whole first obstacle (the room's collision block, a wall or a one-way branch, at {@code geometryX}) inside the
     * camera's view, and sees nothing lethal stir: no enemy, hazard or trap of the room (enemies, lethal hazards, deadfalls, fungus, falling,
     * exploding and thorn traps, puffballs) changes position, state or phase. The view check is trivial in a room narrower than the view (the whole room is in view from anywhere); it bites in a wide
     * room, as {@link #aSkillPocketTooFarFromTheWallFails} shows.
     */
    private void skillPocket(String map, String room, String element, float pocketX, float geometryX) {
        float edge = RoomEdge.x(map, room);
        Rectangle view = new Rectangle();
        Level level = h.room(map, room, () -> view);
        Rectangle bounds = level.ground.bounds();
        CollisionBlock wall = null;
        for (CollisionBlock b : level.ground.collisionBlocks)
            if ((b.isWall() || b.isPlatform()) && b.getX() == edge + geometryX && b.getX() >= bounds.x && b.getX() < bounds.x + bounds.width) wall = b;
        assertNotNull(wall, room + NO_OBSTACLE + geometryX + " (" + element + ")");
        level.player.position.x = edge + pocketX - level.player.getWidth() / 2;
        assertEquals(edge + pocketX, level.player.centerX(), 0.01f);
        java.util.List<Entity> watched = new java.util.ArrayList<>();
        java.util.List<String> rest = new java.util.ArrayList<>();
        for (var o : level.objects) if (lethal(o)) { watched.add((Entity) o); rest.add(stir((Entity) o)); }
        for (var o : level.ground.escalators) if (lethal(o)) { watched.add(o); rest.add(stir(o)); }
        Vector2 resolution = h.game().logicalResolution();
        Rectangle box = new Rectangle();
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) {
            Vector2 camera = level.player.roomCameraTarget();
            view.set(camera.x, camera.y, resolution.x, resolution.y);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), room + ": the hero in the pocket at x " + pocketX + " was hit at " + f * STEP + " s");
            assertTrue(view.contains(box.set(wall.getX(), wall.getY(), wall.getWidth(), wall.getHeight())), room + ": the whole " + element + " obstacle is not in the camera's view at " + f * STEP + " s");
            for (int i = 0; i < watched.size(); i++)
                assertEquals(rest.get(i), stir(watched.get(i)), room + ": " + watched.get(i).getClass().getSimpleName() + " stirred at " + f * STEP + " s while the " + element + " pocket stood");
        }
    }

    /** What {@link #skillPocket} says when the wall or branch it was asked for is not at that room x: a wrong x is no way for a pocket to "fail". */
    private static final String NO_OBSTACLE = " holds no wall or branch at x ";

    /**
     * The two ways a skill pocket fails: the wall out of the view in a wide room, and a lethal object that stirs. Each is asked for its own reason
     * (the message), so a wall that is not where the call says fails these tests too: the pocket would otherwise "fail" for the wrong reason.
     * Room x of {@code forest-walls} (its edge is x 736 on the map): the right wall at 544, the RedMob's wake at 390, the branch's wall at 240.
     */
    @Test void aSkillPocketTooFarFromTheWallFails() {
        AssertionError far = assertThrows(AssertionError.class, () -> skillPocket("forest-2", "forest-walls", "skill", 160, 544), "the room's right wall (room x 544) is beyond the view from room x 160");
        assertFalse(far.getMessage().contains(NO_OBSTACLE), "the wall must stand at room x 544: " + far.getMessage());
        assertTrue(far.getMessage().contains("obstacle is not in the camera's view"), far.getMessage());
        AssertionError stirred = assertThrows(AssertionError.class, () -> skillPocket("forest-2", "forest-walls", "skill", 390, 240), "the RedMob wakes for a hero at room x 390");
        assertFalse(stirred.getMessage().contains(NO_OBSTACLE), "the wall must stand at room x 240: " + stirred.getMessage());
        assertTrue(stirred.getMessage().contains("stirred"), stirred.getMessage());
    }

    /** The map x of room x {@code x} in {@code room}: a card's number, as the room's left edge and that number add up (#977). */
    private static float at(String map, String room, float x) { return RoomEdge.x(map, room) + x; }

    /** A hero's body width, the margin a trip-and-stand pocket needs (D109). */
    private static final float BODY = 16;

    /**
     * How far the trap's trigger reaches past its lethal band, and how far the pocket's body edge stands from the band, both measured on
     * the map's object: {@code {reach, clear}}; the band is the cloud (fungus), the swept log (deadfall) or the blast (stump, root).
     */
    private float[] tripAndStandMeasure(Level level, Entity trap, float pocketX) {
        float bodyLeft = pocketX - HeroBody.HALF, bodyRight = pocketX + HeroBody.HALF, triggerLeft, triggerRight, bandLeft, bandRight;
        if (trap instanceof FalseHoneyFungus f) {
            Rectangle zone = f.triggerZone(), band = f.cloudBounds();
            triggerLeft = zone.x; triggerRight = zone.x + zone.width; bandLeft = band.x; bandRight = band.x + band.width;
        } else if (trap instanceof DeadfallTrap d) {
            Rectangle vine = d.vineBox(), log = new Rectangle();
            triggerLeft = vine.x; triggerRight = vine.x + vine.width; bandLeft = Float.MAX_VALUE; bandRight = -Float.MAX_VALUE;
            for (float deg = DeadfallTrap.SNAG_DEGREES; deg <= 0; deg += 2) { d.logBoxAt(deg, log); bandLeft = Math.min(bandLeft, log.x); bandRight = Math.max(bandRight, log.x + log.width); }
        } else if (trap instanceof ExplosiveTrap x) {
            Rectangle trigger = x.triggerBox(), band = x.blastBox();
            triggerLeft = trigger.x; triggerRight = trigger.x + trigger.width; bandLeft = band.x; bandRight = band.x + band.width;
        } else if (trap instanceof ThornTrap th) {
            Rectangle zone = th.triggerZone(), band = th.lethalBounds();
            triggerLeft = zone.x; triggerRight = zone.x + zone.width; bandLeft = band.x; bandRight = band.x + band.width;
        } else if (trap instanceof LegHold l) { // D128: the open teeth and the snapped arch share one 24 px span; the zone reaches 24 px past it
            Rectangle zone = l.zoneInto(new Rectangle()), band = l.snapBoxInto(new Rectangle());
            triggerLeft = zone.x; triggerRight = zone.x + zone.width; bandLeft = band.x; bandRight = band.x + band.width;
        } else if (trap instanceof Bomb b) { // the Bomb's blast is a 64 px square centred on it (Bomb.BLAST_SIZE, private)
            Rectangle trigger = b.hitboxBounds();
            triggerLeft = trigger.x; triggerRight = trigger.x + trigger.width;
            bandLeft = b.getX() + b.getWidth() / 2f - 32; bandRight = bandLeft + 64;
        } else throw new AssertionError(trap.getClass().getSimpleName() + " has no measured trip-and-stand condition");
        float reach = Math.max(bandLeft - triggerLeft, triggerRight - bandRight);
        float clear = Math.max(bandLeft - bodyRight, bodyLeft - bandRight);
        return new float[]{reach, clear};
    }

    /** The first {@code type} of {@code room} (map order), for the measure. */
    private Entity firstOf(Level level, Class<? extends Entity> type) {
        for (var o : level.objects) if (type.isInstance(o)) return (Entity) o;
        throw new AssertionError("no " + type.getSimpleName());
    }

    /**
     * The condition of a trip-and-stand pocket (D109), asserted from the map for the pocket's own trap and x: the trigger reaches at least
     * {@link #BODY} px past the lethal band, and the pocket's body stands at least that clear of the band.
     */
    private void tripAndStand(String map, String room, Class<? extends Entity> type, float pocketX) {
        Level level = h.room(map, room, Rectangle::new);
        float[] m = tripAndStandMeasure(level, firstOf(level, type), RoomEdge.x(map, room) + pocketX);
        assertTrue(m[0] >= BODY, room + ": the " + type.getSimpleName() + " trigger reaches only " + m[0] + " px past its lethal band");
        assertTrue(m[1] >= BODY, room + ": the pocket at x " + pocketX + " stands only " + m[1] + " px from the lethal band");
    }

    /** The thorn root and tuft meet the condition: their trigger zone reaches 64 px or more past the kill band, and a pocket at the zone's edge stands clear of it (D109). */
    @Test void aThornRootOrTuftMeetsTheTripAndStandCondition() {
        for (String[] room : new String[][]{{"forest-1", "forest-1-bramble"}, {"forest-1", "forest-1-spider"}}) {
            Level level = h.room(room[0], room[1], Rectangle::new);
            ThornTrap thorn = (ThornTrap) firstOf(level, ThornTrap.class);
            float edge = thorn.triggerZone().x + 8;
            float[] m = tripAndStandMeasure(level, thorn, edge);
            assertTrue(m[0] >= BODY, room[1] + ": the thorn's trigger reaches " + m[0] + " px past its kill band");
            assertTrue(m[1] >= BODY, room[1] + ": a pocket at the zone's edge (x " + edge + ") stands " + m[1] + " px from the kill band");
        }
    }

    /** The Bomb's trigger box (10 x 13) lies inside its 64 px blast, so it fails the condition too: no pocket (D109). Measured on {@code bomb-test.tmx}: no forest map places it since D128. */
    @Test void aBombFailsTheTripAndStandCondition() {
        Level level = new Level(h.assets(), h.game(), new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0), "bomb-test", Rectangle::new);
        Bomb bomb = (Bomb) firstOf(level, Bomb.class);
        float[] m = tripAndStandMeasure(level, bomb, bomb.getX() - 40);
        assertTrue(m[0] < BODY, "the Bomb's trigger reaches " + m[0] + " px past its blast");
    }

    /** The stump and the root, whose trigger box lies inside their blast, fail the condition: no pocket (D109). */
    @Test void anExplodingStumpOrRootFailsTheTripAndStandCondition() {
        Level level = h.room("forest-1", "forest-1-mob", Rectangle::new);
        ExplosiveTrap stump = (ExplosiveTrap) firstOf(level, ExplosiveTrap.class);
        float[] m = tripAndStandMeasure(level, stump, stump.getX() - 40);
        assertTrue(m[0] < BODY, "the stump's trigger reaches " + m[0] + " px past its blast");
        Level canopy = h.room("forest-2", "forest-canopy", Rectangle::new);
        ExplosiveTrap root = (ExplosiveTrap) firstOf(canopy, ExplosiveTrap.class);
        assertTrue(tripAndStandMeasure(canopy, root, root.getX() - 40)[0] < BODY, "the root's trigger lies inside its blast");
    }

    /** The snail sees him on the one-way step (inside its sight, above its firing line): it notices and watches, never spits (D106). */
    @Test void forest1SpiderTheSnail() {
        Set<String> seen = pocket("forest-1", "forest-1-spider", "snail", Snail.class, 576, 240, "NOTICE");
        for (Snail.State never : new Snail.State[]{Snail.State.WINDUP, Snail.State.SPIT, Snail.State.RELOAD})
            assertFalse(seen.contains(never.name()), "the snail never spits at the hero on the step: it showed " + seen);
        assertTrue(seen.contains(Snail.State.WATCH.name()), "it watches him after the notice: " + seen);
    }
    /** Short of the RedMob's range (from x 192) and of the log it hops over: it walks its ground in view (D336). */
    @Test void forest1MobTheRedMob() { mobPocket("forest-1", "forest-1-mob", "redmob", RedMob.class, 160, 196); }

    private static final int REACTION_FRAMES = 30;

    /**
     * A mob's pocket lies short of its range (D336: a block does not hold it): he watches it walk there; and from {@code seenX}, inside the range, he
     * sees it notice him and run, takes {@value #REACTION_FRAMES} frames to react, and is back in the pocket before it is on him, since it is slower than he is and lets him go at its range's end.
     */
    private void mobPocket(String map, String room, String element, Class<? extends WalkingMob<?>> type, float pocketX, float seenX) {
        pocket(map, room, element, type, pocketX, "WALK");
        Level level = h.room(map, room);
        float edge = RoomEdge.x(map, room);
        WalkingMob<?> mob = level.objects.stream().filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
        level.player.position.x = edge + seenX - level.player.getWidth() / 2;
        int ran = 0;
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) {
            h.held.clear();
            if (ran > 0 || mob.mood() == WalkingMob.Mood.CHASING) ran++;
            if (ran > REACTION_FRAMES && level.player.centerX() > edge + pocketX) h.held.add(com.badlogic.gdx.Input.Keys.A);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), room + ": hit at " + f * STEP + " s though he ran back to the pocket");
        }
        h.held.clear();
        assertTrue(ran > 0, room + ": the " + element + " ran at him");
    }
    /**
     * On the trip vine (x 132-148): he trips it and stands, 75 px short of the swing band (x 222-322), and sees the log slip and
     * swing past. Only for a touch trap whose trigger lies outside its lethal band, measured by {@link #tripAndStand} (D88, D105, D109); the
     * stump, the root and the Bomb, whose trigger lies inside their blast, fail it and have no such pocket.
     */
    @Test void forest1DeadfallTheDeadfall() { tripAndStand("forest-1", "forest-1-deadfall", DeadfallTrap.class, 140); pocket("forest-1", "forest-1-deadfall", "deadfall", DeadfallTrap.class, 140, "SWING"); }
    /** Between the falling platforms (room x 96-224) and the first escalator's patrol (room x 256-384): the platform is seen running (D105, D107). */
    @Test void forest1EscalatorsTheEscalator() { pocket("forest-1", "forest-1-escalators", "running-platform", Escalator.class, 240, MOVES); }
    /** Between the entrance and the cloud (x 126-146): the cloud is out at the entry and sinks, then swells (D110, #500); the RedMob (span x 256-368) is far off and never wakes. */
    @Test void forest1TrapsThePuffball() { pocket("forest-1", "forest-1-traps", "puffball", Puffball.class, 104, "CLOUD"); }
    /** The tunnel's mouth under the roof: the beetle hears him, notices, chases and waits at its range end, never committing; its blast stops short of the tunnel (D105, #500). */
    @Test void forest1GuardTheBeetle() { pocket("forest-1", "forest-1-guard", "beetle", Beetle.class, 438, "NOTICE"); }
    @Test void forest1SpiderTheSpider() { pocket("forest-1", "forest-1-spider", "spider", Spider.class, 150, "NOTICE"); }
    @Test void forest1BrambleTheBramble() { pocket("forest-1", "forest-1-bramble", "bramble", Bramble.class, 570, "GROW"); }
    @Test void forest1RouteTheBat() { pocket("forest-1", "forest-1-route", "bat-enemy", Bat.class, 480, MOVES); }
    @Test void forest1HiveTheFloorHive() { pocket("forest-1", "forest-1-hive", "hanging-hive", HangingHive.class, 500, "RELEASE"); }
    /** Short of the YellowMob's range (from x 96), on the near side of the block it hops over: it walks its ground in view (D336). */
    @Test void forestEntryTheYellowMob() { mobPocket("forest-2", "forest-entry", "yellowmob", YellowMob.class, 72, 100); }
    /** D128: the leg-hold's pocket is on the floor after the stair, in the zone and 16 px clear of the teeth; it rattles, snaps empty and shuts (#561). */
    @Test void forestEntryTheLegHold() { tripAndStand("forest-2", "forest-entry", LegHold.class, 476); pocket("forest-2", "forest-entry", "leg-hold", LegHold.class, 476, "SNAP"); }
    /** In the trigger zone (from x 328), 26 px short of the cloud: it swells and bursts in front of him and is spent (D105). */
    @Test void forestCanopyTheFalseFungus() { tripAndStand("forest-2", "forest-canopy", FalseHoneyFungus.class, 360); pocket("forest-2", "forest-canopy", "false-honey-fungus", FalseHoneyFungus.class, 360, "BURST"); }
    /** 20 px short of the tip's sweep: the vine is seen swinging at him and back, never reaching (D46). */
    @Test void forestCanopyTheThornVine() { pocket("forest-2", "forest-canopy", "thorn-vine", ThornVine.class, 522, "SWING_LEFT"); }
    /**
     * Under the one-way ledge (x 320-384) the beetle's line crosses: it hears him, notices, flies up over the ledge and hangs
     * above him, and cannot commit, because the ledge cuts the line of its dive (D145, D146, #330).
     */
    @Test void forestRoostTheFlyingBeetle() {
        Set<String> seen = pocket("forest-2", "forest-roost", "flying-beetle", FlyingBeetle.class, 536, "NOTICE");
        for (FlyingBeetle.State never : new FlyingBeetle.State[]{FlyingBeetle.State.WINDUP, FlyingBeetle.State.DIVE})
            assertFalse(seen.contains(never.name()), "the beetle never commits to a hero under the ledge: it showed " + seen);
        assertTrue(seen.contains(FlyingBeetle.State.CHASE.name()), "the pocket shows it coming over the ledge: " + seen);
    }

    /** #958: from the entrance, beyond the 256 px it sees, the owl shuts and opens its eyes on its bough and never dives. */
    @Test void forest4HushTheOwl() {
        Set<String> seen = pocket("forest-4", "forest-hush", "owl", Owl.class, 64, "OPEN");
        assertFalse(seen.contains(Owl.State.DIVE.name()), "it never dives at a hero out of its sight: " + seen);
    }

    /** #958: short of its start line the wall heaves and throws its canes out and back, never past its 48 px of torn earth, and does not come (D252). */
    @Test void forest4FlightTheBrambleChase() {
        Set<String> seen = pocket("forest-4", "forest-flight", "bramble-chase", BrambleChase.class, 190, "LASH");
        assertFalse(seen.contains(BrambleChase.Phase.CHASE.name()) || seen.contains(BrambleChase.Phase.WARNING.name()), "it does not come short of its line: " + seen);
    }

    /** #958: he stands in the first loop on safe floor: the tree whips up and holds him, harmless, and lets him down at 3 s (D251). */
    @Test void forest4NooseTheSnare() { pocket("forest-4", "forest-noose", "snare", Snare.class, 184, "HELD"); }

    /** #954: from the entrance, beyond the 224 px it sees, the magpie plays with its cone and never throws it. */
    @Test void forestNestTheMagpie() {
        Set<String> seen = pocket("forest-3", "forest-nest", "magpie", Magpie.class, 64, "PLAY");
        assertEquals(Set.of("PLAY"), seen, "it plays and does not notice him");
    }

    /** #954: from the step it hears him, rolls up and unrolls below, and stays where it stands. */
    @Test void forestBurrTheHedgehog() {
        Set<String> seen = pocket("forest-3", "forest-burr", "hedgehog", Hedgehog.class, 240, 272, "ROLLED");
        assertTrue(seen.contains(Hedgehog.State.SNIFF.name()), "it unrolls again: " + seen);
    }

    /** #954: he sets the trunk off at its line and stands in the hollow: it rolls over him, breaks on the step behind and never reaches him. */
    @Test void forestTumbleTheTrunk() {
        float floor = 352;
        Rectangle view = new Rectangle();
        Level level = h.room("forest-3", "forest-tumble", () -> view);
        RollingTrunk trunk = null; // the rolling-trunk of the first beat
        for (var o : level.objects) if (o instanceof RollingTrunk t && (trunk == null || t.getX() < trunk.getX())) trunk = t;
        assertNotNull(trunk, "rolling-trunk");
        level.player.position.set(at("forest-3", "forest-tumble", 232) - level.player.getWidth() / 2, 304 - level.player.getHeight());
        for (int f = 0; f < 60 && trunk.phase() == RollingTrunk.Phase.REST; f++) { h.held.clear(); h.held.add(com.badlogic.gdx.Input.Keys.D); level.update(STEP); }
        h.held.clear();
        assertNotEquals(RollingTrunk.Phase.REST, trunk.phase(), "he sets it off at its line");
        level.player.position.set(at("forest-3", "forest-tumble", 176) - level.player.getWidth() / 2, floor - level.player.getHeight());
        level.player.velocity.setZero();
        Vector2 resolution = h.game().logicalResolution();
        Rectangle box = new Rectangle();
        Set<String> seen = new TreeSet<>();
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) {
            Vector2 camera = level.player.roomCameraTarget();
            view.set(camera.x, camera.y, resolution.x, resolution.y);
            level.update(STEP);
            assertFalse(level.player.isGotHit(), "the hero in the hollow was hit at " + f * STEP + " s");
            assertEquals(floor, level.player.position.y + level.player.getHeight(), 0.5f, "he stands in the hollow");
            if (trunk.phase() == RollingTrunk.Phase.ROLLING) assertTrue(view.overlaps(box.set(trunk.centreX(), 240, 1, 48)), "the trunk is in view while it rolls");
            seen.add(trunk.phase().name());
        }
        assertTrue(seen.contains("ROLLING") && seen.contains("BROKEN"), "it rolls over him and breaks: " + seen);
    }

    /**
     * On open floor just short of the low swarm's sweep (x 180), the stone beside him: the swarm flies to and fro in front of him
     * and cannot reach him; the second swarm is out of view (#645, D151; {@code ForestHollowTest.theSecondSwarmIsOutOfViewFromThePocket}).
     */
    @Test void forestHollowTheSwarm() { pocket("forest-2", "forest-hollow", "mosquito-swarm", MosquitoSwarm.class, 134, MOVES); }
    @Test void forestFissureTheFirstFissure() { pocket("forest-2", "forest-fissure", "clocked-column", EmberFissure.class, 384, "JET"); }
    /**
     * On the one-way branch (x 464-592, 64 px above the wolf's floor, D167), where the trunk's face does not cut its sight (a platform is not a
     * solid): it notices him, sprints up, stands back, bays and gives up, and he is never committed to or leapt at (D115, D165,
     * #331).
     */
    @Test void forestGladeTheWolf() {
        Set<String> seen = pocket("forest-3", "forest-glade", "wolf", Wolf.class, 552, 240, "BAY");
        for (Wolf.State never : new Wolf.State[]{Wolf.State.WINDUP, Wolf.State.LUNGE, Wolf.State.BITE, Wolf.State.POUNCE_COIL, Wolf.State.POUNCE})
            assertFalse(seen.contains(never.name()), "the wolf never commits to a hero 64 px up: it showed " + seen);
        for (Wolf.State shown : new Wolf.State[]{Wolf.State.NOTICE, Wolf.State.CHASE, Wolf.State.TROT})
            assertTrue(seen.contains(shown.name()), "the pocket shows the wolf's " + shown + ": " + seen);
    }

    /**
     * The wolf's develop (#525, D158, D165): on the one-way ledge (x 584-648, 64 px above the floor, D167), the hero watches it leap the
     * step and the trench, notice him, leap down, stand back and bay; it never commits and nothing starts at him.
     */
    @Test void forestRidgeTheWolfLeaps() {
        Set<String> seen = pocket("forest-3", "forest-ridge", "wolf", Wolf.class, 920, 240, "LEAP");
        for (Wolf.State never : new Wolf.State[]{Wolf.State.WINDUP, Wolf.State.LUNGE, Wolf.State.BITE, Wolf.State.READ, Wolf.State.POUNCE_COIL, Wolf.State.POUNCE})
            assertFalse(seen.contains(never.name()), "a hero standing on the ledge is not attacked: it showed " + seen);
        for (Wolf.State shown : new Wolf.State[]{Wolf.State.LEAP_COIL, Wolf.State.NOTICE, Wolf.State.BAY})
            assertTrue(seen.contains(shown.name()), "the pocket shows the wolf's " + shown + ": " + seen);
    }

    /** On the bank before the first pool: nothing reaches him, he steps in and is pulled down to his shins, and one jump back puts him on dry ground (D98). */
    @Test void swampMireTheQuicksand() {
        trial("swamp-mire", "quicksand", 176, com.badlogic.gdx.Input.Keys.D, l -> l.player.sunk() >= 8, l -> l.player.isOnGround() && l.player.sunk() == 0 && l.player.centerX() < 192);
    }

    /** On the bank before the first water: he hops on to the hummock, feels it go down, and hops back (#646). */
    @Test void swampPostsTheHummock() {
        trial("swamp-posts", "hummock", 152, com.badlogic.gdx.Input.Keys.J, l -> ((com.jlogicsoftware.kimeria.entity.objects.Hummock) l.ground.fallingPlatforms.get(0)).getY() >= 296,
            l -> l.player.isOnGround() && l.player.centerX() < 176);
    }

    /** Beside the bud: nothing reaches him, he lights it, and the log comes up out of the water and goes (#1267, D350). */
    @Test void swampFernTheFlower() {
        Level level = h.room("swamp-1", "swamp-fern");
        var log = (com.jlogicsoftware.kimeria.entity.objects.SunkenLog) level.ground.escalators.get(0);
        String element = "fern-flower";
        level.player.position.x = centred(level, 416);
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) { level.update(STEP); assertFalse(level.player.isGotHit() || log.isRunning(), "he is hurt in the pocket, or the log goes by itself"); }
        h.held.add(com.badlogic.gdx.Input.Keys.W); h.pressed.add(com.badlogic.gdx.Input.Keys.W);
        boolean rose = false;
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) {
            level.update(STEP);
            h.held.clear(); h.pressed.clear();
            assertFalse(level.player.isGotHit(), element + ": hit beside the burning bud");
            rose |= log.afloat() && log.getX() > 600;
        }
        assertTrue(rose, "he saw the log come up and cross the water");
    }

    /** On the first bank of the beaver's lodge: nothing reaches him however long he looks; he leaves it by a jump, the plug bursts and the water comes up (D355). */
    @Test void swampFernLodgeTheRisingWater() {
        Level level = h.room("swamp-1", "swamp-fern");
        RoomTraces.enterSide(level, h, level.roomLayout.decoyNamed("swamp-fern-lodge"));
        com.jlogicsoftware.kimeria.entity.objects.RisingWater water = null;
        for (var o : level.objects) if (o instanceof com.jlogicsoftware.kimeria.entity.objects.RisingWater w) water = w;
        assertNotNull(water, "swamp-fern-lodge holds no RisingWater (rising-water)");
        level.player.position.x = centred(level, 100);
        float still = water.level();
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) { level.update(STEP); assertFalse(level.player.isGotHit(), "hit in the pocket"); }
        assertEquals(still, water.level(), "it waits for him");
        h.held.add(com.badlogic.gdx.Input.Keys.D);
        boolean rose = false;
        for (int f = 0; f < 120 && !level.player.isGotHit(); f++) {
            h.held.clear(); h.pressed.clear();
            if (level.player.centerX() < 230) h.held.add(com.badlogic.gdx.Input.Keys.D);
            if (level.player.centerX() > 128 && level.player.centerX() < 136) { h.held.add(com.badlogic.gdx.Input.Keys.J); h.pressed.add(com.badlogic.gdx.Input.Keys.J); }
            level.update(STEP);
            rose |= water.level() < still;
        }
        assertTrue(rose, "he saw the water come up");
    }

    private static float centred(Level level, float x) { return x - level.player.getWidth() / 2; }

    /** On the bank before the footbridge: he steps on the first plank, it shakes, and one jump back puts him on dry ground (D350). */
    @Test void swampFernTheFootbridge() {
        trial("swamp-fern", "footbridge", 152, com.badlogic.gdx.Input.Keys.D, l -> l.ground.fallingPlatforms.get(0).isFalling(), l -> l.player.isOnGround() && l.player.centerX() < 176);
    }

    /** Ground that answers only to feet: he stands at {@code pocketX} unhurt, goes right with {@code key} until he has {@code seen} it act, and goes back by a jump until he is {@code safe}. */
    private void trial(String room, String element, float pocketX, int key, java.util.function.Predicate<Level> seen, java.util.function.Predicate<Level> safe) {
        Level level = h.room("swamp-1", room);
        level.player.position.x = pocketX - level.player.getWidth() / 2;
        for (int f = 0; f < POCKET_SECONDS / STEP; f++) { level.update(STEP); assertFalse(level.player.isGotHit(), room + ": hit in the pocket"); }
        int went = 0, back = 0, limit = 180;
        for (; went < limit && !seen.test(level); went++) {
            h.held.clear(); h.pressed.clear();
            if (level.player.centerX() < 236) h.held.add(com.badlogic.gdx.Input.Keys.D);
            if (went == 0) { h.held.add(key); h.pressed.add(key); }
            level.update(STEP);
        }
        assertTrue(went < limit, room + ": he saw the " + element + " act");
        for (; back < limit && !safe.test(level); back++) {
            h.held.clear(); h.pressed.clear();
            h.held.add(com.badlogic.gdx.Input.Keys.A);
            if (level.player.isOnGround()) { h.held.add(com.badlogic.gdx.Input.Keys.J); h.pressed.add(com.badlogic.gdx.Input.Keys.J); }
            level.update(STEP);
            assertFalse(level.player.isGotHit(), room + ": hit on the way back");
        }
        h.held.clear(); h.pressed.clear();
        assertTrue(back < limit, room + ": he is back on dry ground");
    }
}
