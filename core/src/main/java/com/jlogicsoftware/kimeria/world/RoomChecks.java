package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The authoring checks of one room (#977): a broken object, link or marker fails the load with the object named, never mid-play. {@link #run} covers the
 * room when its level loads. A trap whose check needs the built trap is built and checked by one method, which the spawn calls too. Most rules have a
 * mirror in {@code tools/check_tiled_links.py}. Load and room change only: it allocates.
 */
final class RoomChecks {
    /** D126: nothing the hero picks up or operates stands within this gap of a ladder zone (px), so Up never means two things. */
    private static final float LADDER_CLEARANCE = 32f;
    /** The hero at a portal's start is the hero's start body in its 48 px box; it must stand clear of the portal or it would send him back at once (D205). */
    private static final float DECOY_START_CLEAR = 24;
    /** Objects that move or hang, which a spider's thread must not pass through (D103). */
    private static final Set<String> SPIDER_BLOCKER_TYPES = Set.of("Actionable", "Escalator", "FallingPlatform", "FallingBranch",
        "HangingVine", "ThornVine", "HangingHive", "Deadfall");
    /** The boss's marker is its frame's top left; its feet stand {@value} px under it. */
    private static final float BOSS_FEET_BELOW_MARKER = 32;
    /** What a room spawns with nothing to check here; any other type fails the load, or a mistyped trap would silently be missing. */
    private static final Set<String> UNCHECKED_TYPES = Set.of("Player", "Collectable", "FireballRefill", "Bat", "RedMob", "YellowMob", "Bomb", "Torch", "Stone", "CarryableTorch",
        "Actionable", "Ladder", "Escalator", "BossLift", "Decor", "HangingVine");
    private static final Set<String> COLLISION_TYPES = Set.of("", "Platform", "QuickSand", "Wall");
    /** A check builds its trap for nobody: no hero stands in a room that is only being read. */
    private static final Supplier<Rectangle> NOBODY = () -> null;

    private final RoomMap map;
    private final RoomLayout.Room room;
    private final Rectangle bounds;
    private final Assets assets;
    private final TrapWarnings warnings;
    private final float viewHeight;
    private final List<TiledObject> spawns, collisions;
    private final List<Rectangle> floors, solids;
    private final Map<String, Rectangle> standing;
    /** Each ember fissure and lance root as checked, by object id. */
    private final Map<Integer, EmberFissure> fissures = new HashMap<>();

    RoomChecks(RoomMap map, Assets assets, GameContext game) {
        this.map = map;
        this.assets = assets;
        room = map.room;
        bounds = room.bounds();
        warnings = game.trapWarnings();
        viewHeight = game.logicalResolution().y;
        spawns = map.layer(RoomMap.SPAWN_POINTS);
        collisions = map.layer(RoomMap.COLLISIONS);
        floors = map.floors();
        solids = map.solids();
        standing = standingPlaces();
    }

    /** Every check of the room. */
    void run() {
        portalStarts();
        for (TiledObject o : collisions) if (!COLLISION_TYPES.contains(o.type)) require(o, "unknown collision type");
        for (TiledObject o : spawns) check(o);
        ladderClearance();
        gatedExit();
    }

    private void check(TiledObject o) {
        switch (o.type) {
            case "FallingBranch", "FallingStone" -> fallingTrap(o); // D45
            case "ThornRoot", "ThornTuft" -> thorn(o); // D44
            case "ExplosiveStump", "ExplosiveRoot" -> explosive(o); // D47
            case "HoneyFungus", "FalseHoneyFungus" -> fungus(o); // D63
            case "Puffball" -> puffball(o); // D46
            case "ThornVine" -> thornVine(o); // D46
            case "FallingPlatform" -> { if ("branch".equals(o.prop("skin", ""))) branch(o); } // D80
            case "Deadfall" -> deadfall(o); // D88
            case "Bramble" -> bramble(o); // D89
            case "HangingHive" -> hive(o); // D90
            case "EmberFissure", "LanceRoot" -> fissure(o); // D91, D129
            case "LegHold" -> legHold(o, NOBODY); // D128
            case "RollingTrunk" -> rollingTrunk(o, NOBODY, null); // D221
            case "Snare" -> snare(o); // D251
            case "BrambleChase" -> chase(o, NOBODY, null); // D252
            case "Boss" -> boss(o); // D157, D175
            case "Beetle" -> beetle(o); // D100
            case "FlyingBeetle" -> flyingBeetle(o); // D145
            case "MosquitoSwarm" -> swarm(o); // D151
            case "Spider" -> spider(o); // D102
            case "Snail" -> snail(o); // D106
            case "Hedgehog" -> hedgehog(o); // D221
            case "Magpie" -> magpie(o); // D221
            case "Wolf" -> wolf(o); // D115
            case "Owl" -> owl(o); // D250
            case "Trigger" -> trigger(o);
            case "Checkpoint" -> { if (o != map.checkpoint) require(o, "no map holds one: the exit of the last room ends the level"); }
            default -> { if (!UNCHECKED_TYPES.contains(o.type)) require(o, "unknown object type"); }
        }
    }

    private static void require(TiledObject o, String problem) {
        if (problem != null) throw new IllegalArgumentException(o.type + " " + o.describe() + ": " + problem);
    }

    // ---- the room ----

    /** The hero's body when his 48 px box stands at {@code start}. */
    private static Rectangle bodyAt(Vector2 start) {
        return new Rectangle(start.x + Player.BODY_OFFSET_X, start.y + Player.BODY_OFFSET_Y, Player.BODY_WIDTH, Player.BODY_HEIGHT);
    }

    /** Where the hero must be able to stand in the room: its entrance body, its exit, its return portal (#872) and its checkpoints. */
    private Map<String, Rectangle> standingPlaces() {
        Map<String, Rectangle> places = new LinkedHashMap<>();
        places.put("entrance", bodyAt(room.entrance()));
        if (room.exit() != null) places.put("exit", room.exit());
        if (map.decoyTo != null) places.put("return portal", map.decoyTo.back());
        for (TiledObject o : spawns) if ("Checkpoint".equals(o.type)) places.put("checkpoint [" + o.id + "]", RoomLayout.rect(o));
        return places;
    }

    /** A danger area must lie inside its room and never cover a place the hero has to stand: every retry restarts at the authored phase. */
    private void requireSafeSetting(TiledObject o, LethalHazard hazard, Rectangle area) {
        if (!map.holds(area)) require(o, "its danger area leaves the room");
        requireClear(o, "its danger area", hazard::everLethalIn);
    }

    private void requireClear(TiledObject o, String what, Predicate<Rectangle> covers) {
        for (Map.Entry<String, Rectangle> place : standing.entrySet())
            if (covers.test(place.getValue())) require(o, what + " covers the room " + place.getKey());
    }

    /** D205, #872: the hero beside the decoy portal of this room, and the hero at the start of a side room, stand clear of the portal there. */
    private void portalStarts() {
        if (map.decoy != null && gap(bodyAt(map.decoy.start()), map.decoy.rect()) < DECOY_START_CLEAR)
            throw new IllegalArgumentException("The hero at the decoy start of " + map.decoy.side() + " stands less than " + DECOY_START_CLEAR + " px from the decoy: it would send him back at once");
        if (map.decoyTo != null && gap(bodyAt(room.entrance()), map.decoyTo.back()) < DECOY_START_CLEAR)
            throw new IllegalArgumentException("The hero at the start of " + room.id() + " stands less than " + DECOY_START_CLEAR + " px from its return portal: it would send him back at once");
    }

    /** The distance between two boxes: 0 when they touch or overlap. */
    private static float gap(Rectangle a, Rectangle b) {
        float dx = Math.max(Math.max(a.x - (b.x + b.width), b.x - (a.x + a.width)), 0), dy = Math.max(Math.max(a.y - (b.y + b.height), b.y - (a.y + a.height)), 0);
        return (float) Math.hypot(dx, dy);
    }

    /**
     * Up picks up and uses, and also climbs (D126), so no hand-operated object (a lever that is not thrown at, a stone
     * or a carried torch) may stand within {@link #LADDER_CLEARANCE} of a ladder's zone, the union of its raised and
     * lowered spans. Mirrors {@code check_ladder_clearance} in {@code tools/check_tiled_links.py}.
     */
    private void ladderClearance() {
        for (TiledObject ladder : spawns) {
            if (!"Ladder".equals(ladder.type)) continue;
            Rectangle zone = ladderZone(ladder);
            for (TiledObject o : spawns) {
                boolean hand = "Stone".equals(o.type) || "CarryableTorch".equals(o.type)
                    || "Trigger".equals(o.type) && !o.propBool("throwActivated", false);
                if (hand && gap(RoomLayout.rect(o), zone) < LADDER_CLEARANCE)
                    require(o, "stands within " + (int) LADDER_CLEARANCE + " px of ladder " + ladder.describe() + " (D126)");
            }
        }
    }

    private static Rectangle ladderZone(TiledObject ladder) {
        return new Rectangle(ladder.x, ladder.y, ladder.width, ladder.height + ladder.propFloat("dropDistance", 0));
    }

    /** A dormant exit has exactly one lever, or the room could never be left (#852, D206). Mirrors {@code check_gated_exits} in {@code tools/check_tiled_links.py}. */
    private void gatedExit() {
        if (!room.dormantExit()) return;
        int levers = 0;
        for (TiledObject o : spawns) if ("Trigger".equals(o.type) && String.valueOf(room.exitId()).equals(o.prop("target", "").trim())) levers++;
        if (levers != 1) throw new IllegalArgumentException("The dormant exit of room " + room.id() + " needs exactly one Trigger whose target is it, found " + levers);
    }

    /**
     * A lever drives a mechanism of its own room: the object its {@code target} names (an Actionable, an Escalator, a Ladder or the room's dormant exit, #852),
     * or, without a target, one that shares its name.
     */
    private void trigger(TiledObject o) {
        String target = o.prop("target", "").trim();
        if (room.dormantExit() && target.equals(String.valueOf(room.exitId()))) return;
        for (TiledObject other : spawns) {
            boolean mechanism = "Actionable".equals(other.type) || "Escalator".equals(other.type) || "Ladder".equals(other.type);
            if (mechanism && (target.isEmpty() ? o.name.equals(other.name) : target.equals(String.valueOf(other.id)))) return;
        }
        require(o, (target.isEmpty() ? "no mechanism of its room has its name" : "its target [" + target + "] is no mechanism of its room")
            + "; it drives an Actionable, an Escalator or a Ladder, or the room's RoomExit with dormant = true");
    }

    // ---- traps ----

    FallingTrapLayout.Spec fallingTrap(TiledObject o) { return FallingTrapLayout.validate(o, map, viewHeight); }

    /** Proximity traps (D44) fail at load when they could not be jumped, float, or start triggered. */
    private void thorn(TiledObject o) { require(o, ThornTrap.problem(o, collisions, spawns, bounds, standing.get("entrance"))); }

    /** Honey fungi (D63) fail at load without open floor and a bypass, or with the zone over the entrance, or a lethal cloud near a standing place. */
    private void fungus(TiledObject o) { require(o, FungusTrap.problem(o, "FalseHoneyFungus".equals(o.type), collisions, spawns, bounds, standing)); }

    /**
     * Explosive traps (D47) fail at load when they have no bypass (open floor and headroom around them) or when their
     * blast square leaves the room or covers a standing place.
     */
    private void explosive(TiledObject o) { require(o, ExplosiveTrap.problem(o, collisions, spawns, bounds, standing)); }

    /**
     * The trip-line deadfall (D88) fails at load without its floor run and free swing, with its vine under the entrance, or
     * with its log passing a standing place at body height.
     */
    private void deadfall(TiledObject o) { require(o, DeadfallTrap.problem(o, collisions, spawns, bounds, standing)); }

    /** Rotten tree branches (D80) fail at load above a sound branch (D69) or when they are the only way up (D26). */
    private void branch(TiledObject o) {
        List<Rectangle> goals = map.boxes(RoomMap.SPAWN_POINTS, other -> "Checkpoint".equals(other.type));
        if (room.exit() != null) goals.add(0, room.exit());
        require(o, FallingPlatform.branchProblem(o, collisions, bounds, room.entrance().x, room.entrance().y, goals));
    }

    /** D89: the bramble's root is against a solid face over its band, and the tip end has floor and room to stand beyond it. */
    private void bramble(TiledObject o) {
        Bramble bramble = Bramble.fromMap(assets, o, warnings, o.describe());
        require(o, Bramble.placementProblem(RoomLayout.rect(o), bramble.rootRight(), solids, floors));
        requireSafeSetting(o, bramble, bramble.fullBounds());
    }

    Puffball puffball(TiledObject o) {
        Puffball puffball = Puffball.fromMap(assets, o, warnings, o.describe());
        requireSafeSetting(o, puffball, puffball.cloudBounds());
        return puffball;
    }

    ThornVine thornVine(TiledObject o) {
        ThornVine vine = ThornVine.fromMap(assets, o, o.describe());
        float reach = vine.length() + ThornVine.LETHAL_HALF_WIDTH;
        requireSafeSetting(o, vine, new Rectangle(vine.anchorX() - reach, vine.anchorY(), 2 * reach, reach));
        return vine;
    }

    /**
     * The hanging hive (#365, D90): its stingers stop on the first solid under its mouth; a moving or switchable solid in the band fails, the band
     * stays inside the room and never covers a standing place (D46's rule).
     */
    HangingHive hive(TiledObject o) {
        float floor = HangingHive.floorBelow(o, collisions, bounds);
        HangingHive hive = HangingHive.fromMap(assets, o, warnings, floor, o.describe());
        require(o, HangingHive.movingSolidProblem(o, spawns, floor));
        requireSafeSetting(o, hive, hive.columnInto(new Rectangle()));
        return hive;
    }

    /**
     * The ember fissure (#366, D91) and the lance root (D129): it stands on a solid floor, a solid block above may cut its column (one-way platforms do
     * not), no moving or switchable solid stands in the column, and the column stays inside the room and never covers a standing place (D46's rule).
     * It is checked once: a spawn builds a fresh one from the values the load checked.
     */
    EmberFissure fissure(TiledObject o) {
        EmberFissure checked = fissures.get(o.id);
        if (checked == null) fissures.put(o.id, checked = checkedFissure(o));
        return "LanceRoot".equals(o.type) ? new LanceRoot(assets, o.x, o.y, warnings, checked.period(), checked.phase(), checked.jetSeconds(), checked.columnHeight())
            : new EmberFissure(assets, o.x, o.y, warnings, checked.period(), checked.phase(), checked.jetSeconds(), checked.columnHeight());
    }

    private EmberFissure checkedFissure(TiledObject o) {
        EmberFissure fissure = "LanceRoot".equals(o.type) ? LanceRoot.fromMap(assets, o, warnings, collisions, o.describe())
            : EmberFissure.fromMap(assets, o, warnings, collisions, o.describe());
        require(o, EmberFissure.floorProblem(o, solids));
        require(o, EmberFissure.movingSolidProblem(o, spawns, fissure.columnHeight()));
        requireSafeSetting(o, fissure, fissure.columnInto(new Rectangle()));
        return fissure;
    }

    /** The leg-hold (#561, D128): the floor and headroom of {@link LegHold#problem}, its snapped arch inside the room and never over a standing place. */
    LegHold legHold(TiledObject o, Supplier<Rectangle> hero) {
        LegHold legHold = LegHold.fromMap(assets, warnings, o, hero, o.describe());
        require(o, LegHold.problem(o, collisions));
        requireSafeSetting(o, legHold, legHold.snapBoxInto(new Rectangle()));
        return legHold;
    }

    /** The rolling trunk (#951, D221): {@link RollingTrunk#problem} reads the floor it rolls on, its hollows, the trigger line and the standing places. */
    RollingTrunk rollingTrunk(TiledObject o, Supplier<Rectangle> hero, RollingTrunk.Listener listener) {
        return RollingTrunk.fromMap(assets, warnings, o, collisions, spawns, bounds, standing, hero, listener, o.describe());
    }

    /**
     * The snare (#956, D251): {@link Snare#fromMap}'s strict properties and size, the floor, the headroom and the tree's picture inside the room of
     * {@link Snare#problem}, and the loop never over a standing place. The snare never kills, so these are about where it stands, not what it does.
     */
    Snare snare(TiledObject o) {
        Snare snare = Snare.fromMap(assets, o, o.describe());
        require(o, Snare.problem(o, snare.bendsLeft(), collisions, bounds));
        requireClear(o, "its loop", snare.loopBoxInto(new Rectangle())::overlaps);
        return snare;
    }

    /** The bramble chase (#957, D252). */
    BrambleChase chase(TiledObject o, Supplier<Rectangle> hero, BrambleChase.Listener listener) {
        List<TiledObject> others = new ArrayList<>(spawns);
        others.remove(o);
        Rectangle entrance = standing.get("entrance");
        float start = BrambleChase.startOf(o, o.describe());
        require(o, BrambleChase.problem(o, start, bounds, room.side(), entrance, room.exit(), others, collisions));
        return new BrambleChase(assets, o, start, BrambleChase.tornFloor(o.x + o.width, entrance, collisions), bounds, warnings, hero, listener);
    }

    // ---- monsters and the boss ----

    /** The route a monster without a polyline crawls or flies, in tiles either way of its marker. */
    private static float back(TiledObject o) { return o.propFloat("offNeg", 0); }
    private static float ahead(TiledObject o) { return o.propFloat("offPos", 0); }

    private float cameraTop() { return FallingTrapLayout.floorCameraTop(bounds, viewHeight); }

    /**
     * Where the boss may strike with its special attacks (#625, D157): the protected spans are the hero's spawn frame at the entrance and the place of the
     * level's exit portal (D59).
     */
    BossArena bossArena(TiledObject o) {
        BossArena arena = BossArena.of(bounds, o.y + BOSS_FEET_BELOW_MARKER, room.entrance().x, Player.BOX_SIZE,
            map.levelEnd.x, RoomMap.VICTORY_PORTAL_WIDTH, collisions);
        arena.seenFrom(cameraTop());
        return arena;
    }

    /** The boss's arena (D157) and the places its beetles come out of (D175). */
    private void boss(TiledObject o) {
        if (map.levelEnd == null) require(o, "stands in a room that is not the last of its level");
        List<Rectangle> blockers = new ArrayList<>(floors), platforms = map.boxes(RoomMap.COLLISIONS, c -> "Platform".equals(c.type));
        for (TiledObject lift : spawns)
            if ("BossLift".equals(lift.type)) {
                // The lift's whole travel blocks a place, and it is highest when raised.
                blockers.add(new Rectangle(lift.x, lift.y - BossLift.RISE_PX, lift.width, lift.height + BossLift.RISE_PX));
                platforms.add(new Rectangle(lift.x, lift.y - BossLift.RISE_PX, lift.width, lift.height));
            }
        require(o, bossArena(o).entryProblem(bounds, blockers, platforms));
    }

    /** The beetle (D100) fails at load when its range and blast leave the room, its floor has a gap, or a burst could cover a standing place. */
    private void beetle(TiledObject o) { require(o, Beetle.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, bounds, standing)); }

    /**
     * The flying beetle (D145, D146) fails at load when its route leaves the room or the camera's view, meets a platform or a
     * solid too tall to fly over, a hanging object or anything a moving one passes through, runs lower or higher than its
     * allowed height over a surface, or lets a burst or a dive reach a standing place.
     */
    private void flyingBeetle(TiledObject o) {
        List<Rectangle> movers = movingAreas(), blockers = new ArrayList<>(floors);
        blockers.addAll(spiderBlockers());
        blockers.addAll(movers);
        require(o, FlyingBeetle.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, movers, blockers, bounds, cameraTop(), standing));
    }

    /**
     * The mosquito swarm (D151) fails at load when its line, with the scatter's reach, leaves the room or the camera's view,
     * meets anything solid, one-way, hanging or moving or the fall of a branch or stone, flies over a standing place or open air,
     * or leaves no free way past.
     */
    private void swarm(TiledObject o) {
        List<Rectangle> blockers = new ArrayList<>(floors);
        blockers.addAll(spiderBlockers());
        blockers.addAll(movingAreas());
        blockers.addAll(fallColumns());
        require(o, MosquitoSwarm.problem(o.x, o.y, o.width, o.height, o.propBool("isVertical", false), back(o), ahead(o), floors, blockers, bounds, cameraTop(), standing));
    }

    /**
     * The spider (D102) fails at load when its range leaves the room, its floor has a gap, or its reach could cover a standing
     * place. A spider on a traced route (a Tiled polyline, D103) also fails when a piece is not a floor, a wall or a thread, when it
     * leaves the camera's view, or when a drop could not be stepped out of or could fall on a standing place.
     */
    private void spider(TiledObject o) {
        require(o, o.polyline != null ? Spider.routeProblem(o.polyline, floors, solids, spiderBlockers(), spiderNoDrop(), bounds, cameraTop(), standing)
            : Spider.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, bounds, standing));
    }

    /**
     * The snail (D106) fails at load when its range leaves the room or has a gap under it, or when a firing line, from any point of
     * its range facing either way, does not end on a solid face or a floor inside the room, rises above the camera's view, or
     * crosses a standing place.
     */
    private void snail(TiledObject o) { require(o, Snail.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, solids, bounds, cameraTop(), standing)); }

    /**
     * The hedgehog (D221) fails at load when its range leaves the room or has a gap under it, when its body would stand in a solid, or
     * when the entrance, a checkpoint or the return portal is within {@link Hedgehog#HEAR_RANGE} px (horizontally) of its range.
     */
    private void hedgehog(TiledObject o) { require(o, Hedgehog.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, solids, bounds, standing)); }

    /**
     * The magpie (D221) fails at load without a {@code trunk} side, when its bird, bough or toss leaves the room, when it stands in a
     * solid, when its floor is not 120 to 200 px under it, or when a spawn or a checkpoint of its room is within its sight.
     */
    private void magpie(TiledObject o) {
        require(o, Magpie.perchProblem(o.prop("perch", ""), room.cave()));
        require(o, Magpie.problem(o.x, o.y, o.width, o.height, o.prop("trunk", ""), floors, solids, bounds, standing));
    }

    /**
     * The wolf (D115) fails at load when its range is shorter than {@link Wolf#MIN_RANGE}, leaves the room or has a gap under it,
     * when a standing place (the entrance body, the room exit, a checkpoint) is within its sight or reach, or when a solid hangs into
     * the {@link Wolf#HEADROOM} px above its floor over its reach. A wolf on a route (a Tiled polyline, D158) also fails when the
     * polyline is not a route of steps and gaps it can leap, or a solid is in the way of a leap.
     */
    private void wolf(TiledObject o) {
        require(o, o.polyline != null ? Wolf.routeProblem(o.polyline, floors, solids, bounds, standing)
            : Wolf.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, solids, bounds, standing));
    }

    /**
     * The owl (D250) fails at load without a {@code trunk} side or with a {@code phase} that is not a number of seconds in its cycle,
     * when its bird, eyes or bough leave the room, when it stands in a solid, when its floor is less than 64 px under it, or when a
     * spawn or a checkpoint of its room is within its sight and not hidden by a solid.
     */
    private void owl(TiledObject o) {
        require(o, Owl.problem(o.x, o.y, o.width, o.height, o.prop("trunk", ""), o.prop("phase", ""), o.prop("perch", ""), room.cave(), floors, solids, bounds, standing));
    }

    /**
     * The whole area each solid or supporting object that moves passes through: escalators along their range, falling platforms
     * down their fall, vertical walls to their raised stop and ladders down their drop (D145).
     */
    private List<Rectangle> movingAreas() {
        List<Rectangle> areas = new ArrayList<>();
        for (TiledObject s : spawns) {
            switch (s.type) {
                case "Escalator" -> areas.add(Escalator.travel(s.x, s.y, s.width, s.height, s.propBool("isVertical", false), back(s), ahead(s)));
                case "FallingPlatform" -> areas.add(new Rectangle(s.x, s.y, s.width, s.height + FallingPlatform.FALL_DISTANCE));
                case "Actionable" -> {
                    if ("Wall".equals(s.prop("type", "")) && "vertical".equals(s.prop("movement", "")))
                        areas.add(new Rectangle(s.x, s.y - s.height, s.width, s.height + s.height));
                }
                case "Ladder" -> areas.add(ladderZone(s));
                default -> { }
            }
        }
        return areas;
    }

    /** The columns the room's falling branches and stones drop through, from where each hangs to where it lands. */
    private List<Rectangle> fallColumns() {
        List<Rectangle> columns = new ArrayList<>();
        for (TiledObject s : spawns) {
            if (!FallingTrapLayout.isFallingTrap(s.type)) continue;
            FallingTrapLayout.Spec spec = fallingTrap(s);
            columns.add(new Rectangle(spec.body().x, spec.body().y, spec.body().width, spec.landing() - spec.body().y));
        }
        return columns;
    }

    /** What a spider's thread must not pass through besides solids: one-way platforms and objects that move or hang (D103). */
    private List<Rectangle> spiderBlockers() {
        List<Rectangle> blockers = map.boxes(RoomMap.COLLISIONS, c -> "Platform".equals(c.type));
        blockers.addAll(map.boxes(RoomMap.SPAWN_POINTS, s -> SPIDER_BLOCKER_TYPES.contains(s.type)));
        return blockers;
    }

    /** Where a drop must not land: climbables (the hero on them cannot step aside) and quicksand (D103). */
    private List<Rectangle> spiderNoDrop() {
        List<Rectangle> places = map.boxes(RoomMap.COLLISIONS, c -> "QuickSand".equals(c.type));
        places.addAll(map.boxes(RoomMap.SPAWN_POINTS, s -> "Ladder".equals(s.type) || "HangingVine".equals(s.type)));
        return places;
    }
}
