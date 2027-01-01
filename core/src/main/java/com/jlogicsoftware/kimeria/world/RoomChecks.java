package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.Crystal;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.WalkingMob;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.objects.DripStalactite;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.HangingVine;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.objects.StaticPlatform;
import com.jlogicsoftware.kimeria.entity.objects.RisingWater;
import com.jlogicsoftware.kimeria.entity.objects.RisingWaterLayout;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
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
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The authoring checks of one room (#977): a broken object, link or marker fails the load with the object named, never mid-play. {@link #run} covers the
 * room when its level loads, each object by the check of its type in {@link Spawner#TYPES}. What can only be judged once it is built is built and checked by
 * one method, which the spawner calls too. Most rules have a mirror in {@code tools/check_tiled_links.py}. Load and room change only: it allocates.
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
    /** A check builds its trap for nobody: no hero stands in a room that is only being read. */
    private static final Supplier<Rectangle> NOBODY = () -> null;

    final RoomMap map;
    private final RoomLayout.Room room;
    /** Centre to centre: a stone's 24 px lip and the 16 px stalactite do not touch. */
    private static final float DRIP_LIP_CLEARANCE = 24;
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
        for (TiledObject o : collisions) solid(o);
        for (TiledObject o : spawns) check(o);
        for (TiledObject o : collisions) if ("Platform".equals(o.type)) platform(o);
        ladderClearance();
        gatedExit();
    }

    private void check(TiledObject o) {
        Spawner.Type type = Spawner.TYPES.get(o.type);
        if (type == null) require(o, "unknown object type"); // or a mistyped trap would silently be missing
        type.check().accept(this, o);
    }

    /** {@code build}, whose refusal does not say which object it is about. */
    private static <T> T built(TiledObject o, Supplier<T> build) {
        try {
            return build.get();
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(o.type + " " + o.describe() + ": " + e.getMessage(), e);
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
        if (map.decoy != null && !map.decoy.den() && gap(bodyAt(map.decoy.start()), map.decoy.rect()) < DECOY_START_CLEAR) // a den's start lies beyond its pit (#995)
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

    /** What a lever's trigger names: the object its {@code target} holds the id of, "#id", or without one its own name. */
    static String triggerKey(TiledObject o) {
        String target = o.prop("target", "").trim();
        return target.isEmpty() ? o.name : "#" + target;
    }

    /** What a mechanism answers to: "#id" when a trigger of the room names its id, else its name. */
    String mechanismKey(TiledObject o) {
        String key = "#" + o.id;
        for (TiledObject t : spawns) if ("Trigger".equals(t.type) && triggerKey(t).equals(key)) return key;
        return o.name;
    }

    /**
     * A lever shows the state of one mechanism of its own room: the object its {@code target} names (an Actionable, a Ladder, an Escalator or the room's dormant
     * exit, #852), or, without a target, the one that shares its name. An Escalator counts only when nothing else shares the link.
     */
    void trigger(TiledObject o) {
        String key = triggerKey(o);
        if (key.isEmpty()) require(o, "needs a name or a target"); // what has no name either is no link
        if (room.dormantExit() && key.equals("#" + room.exitId())) {
            if (flower(o)) require(o, "a flower wakes a sunken log or a wall, not the room's exit");
            return;
        }
        int found = 0, escalators = 0;
        for (TiledObject other : spawns) {
            if (("Actionable".equals(other.type) || "Ladder".equals(other.type)) && mechanismKey(other).equals(key)) found++;
            if ("Escalator".equals(other.type) && mechanismKey(other).equals(key)) escalators++;
        }
        if (found == 0) found = escalators;
        if (flower(o)) {
            if (o.propBool("throwActivated", false)) require(o, "a flower answers the hero's hand only");
            for (TiledObject other : spawns) if (mechanismKey(other).equals(key) && !(sunken(other) || "Actionable".equals(other.type) && "Wall".equals(other.prop("type", ""))))
                if ("Actionable".equals(other.type) || "Ladder".equals(other.type) || "Escalator".equals(other.type)) require(o, "a flower wakes a sunken log or a wall, not " + other.describe());
        }
        if (found > 1) require(o, found + " mechanisms of its room have its name; set its property target to the id of one");
        if (found == 0) require(o, (key.equals(o.name) ? "no mechanism of its room has its name" : "its target [" + key.substring(1) + "] is no mechanism of its room")
            + "; it drives an Actionable, an Escalator or a Ladder, or the room's RoomExit with dormant = true");
    }

    /** A fern flower stands where a lever would ({@code skin=flower}). */
    static boolean flower(TiledObject o) { return "flower".equals(skin(o, "flower")); }

    /** The log asleep in black water ({@code skin=sunken}). */
    static boolean sunken(TiledObject o) { return "Escalator".equals(o.type) && "sunken".equals(skin(o, "sunken")); }

    private static String skin(TiledObject o, String known) {
        String skin = o.prop("skin", "").trim();
        if (!skin.isEmpty() && !skin.equals(known) && ("Escalator".equals(o.type) || "Trigger".equals(o.type)))
            throw new IllegalArgumentException(o.type + " " + o.describe() + ": unknown skin '" + skin + "' (expected " + known + ")");
        return skin;
    }

    // ---- what stands in the room ----

    /** What the hero stands on or runs against. */
    CollisionBlock solid(TiledObject o) {
        return switch (o.type) {
            case "Platform" -> CollisionBlock.platform(o.x, o.y, o.width, o.height);
            case "QuickSand" -> CollisionBlock.quickSand(o.x, o.y, o.width, o.height);
            case "Wall" -> CollisionBlock.wall(o.x, o.y, o.width, o.height);
            case "" -> CollisionBlock.plain(o.x, o.y, o.width, o.height);
            default -> throw new IllegalArgumentException(o.type + " " + o.describe() + ": unknown collision type");
        };
    }

    /** A one-way platform as drawn. */
    StaticPlatform platform(TiledObject o) {
        return built(o, () -> new StaticPlatform(assets, o.x, o.y, o.width, o.height, StaticPlatform.Skin.fromMap(o.prop("skin", "")), o.propBool("mirror", false)));
    }

    Decor decor(TiledObject o) { return Decor.fromMap(assets, o, o.describe()); }
    HangingVine vine(TiledObject o) { return HangingVine.fromMap(assets, o, o.describe()); }

    Ladder ladder(TiledObject o) {
        return built(o, () -> new Ladder(assets, o.x, o.y, o.width, o.height, mechanismKey(o), o.propFloat("dropDistance", 0)));
    }

    void actionable(TiledObject o) {
        String type = o.prop("type", "");
        if (!"Torch".equals(type) && !"Wall".equals(type)) require(o, "its property type is Torch or Wall, not '" + type + "'");
    }

    /**
     * A moving platform fails at load when its way runs into a solid (D331): it would be drawn over the earth, and the block would carry the hero, not
     * the platform. To touch is no fault: it is flush with a lip or rests on a floor. A one-way platform and quicksand stop nothing and are not judged.
     */
    void escalator(TiledObject o) {
        Rectangle travel = travel(o);
        if (sunken(o)) sunkenLog(o, travel);
        for (Rectangle solid : solids) if (travel.overlaps(solid)) require(o, "its travel " + travel + " runs into the solid " + solid + " (D331)");
    }

    /** It sleeps, goes level, floats on black water all its way, and a flower of its room wakes it: a lever could stop it again, and what is lit stays lit. */
    private void sunkenLog(TiledObject o, Rectangle travel) {
        if (o.width != SunkenLog.WIDTH || o.height != SunkenLog.HEIGHT) require(o, "a sunken log is " + (int) SunkenLog.WIDTH + " x " + (int) SunkenLog.HEIGHT + " px");
        if (o.propBool("isVertical", false) || o.propBool("running", true)) require(o, "a sunken log needs running = false and goes to the side, never up");
        boolean floats = false, woken = false;
        for (TiledObject other : spawns) {
            floats |= "BlackWater".equals(other.type) && other.y == o.y + o.height && other.x <= travel.x && other.x + other.width >= travel.x + travel.width;
            woken |= "Trigger".equals(other.type) && flower(other) && triggerKey(other).equals(mechanismKey(o));
        }
        if (!floats) require(o, "its foot must lie on the surface of one BlackWater all its way");
        if (!woken) require(o, "no fern flower of its room wakes it");
    }

    private static Rectangle travel(TiledObject o) {
        return Escalator.travel(o.x, o.y, o.width, o.height, o.propBool("isVertical", false), back(o), ahead(o));
    }

    void checkpoint(TiledObject o) { if (o != map.checkpoint) require(o, "no map holds one: the exit of the last room ends the level"); }

    /** Which page of the tale a lore page is (#777, D199), the int property {@code page}; 0 for every other collectable. */
    int page(TiledObject o) {
        if (built(o, () -> ItemType.fromMapName(o.name)) != ItemType.PAGE) return 0;
        int page = (int) o.propFloat("page", 0);
        if (page < 1 || page > ItemType.PAGE_COUNT) require(o, "needs the property page, 1 to " + ItemType.PAGE_COUNT);
        return page;
    }

    // ---- traps ----

    FallingTrapLayout.Spec fallingTrap(TiledObject o) { return FallingTrapLayout.validate(o, map, viewHeight); }

    /** Proximity traps (D44) fail at load when they could not be jumped, float, or start triggered. */
    void thorn(TiledObject o) { require(o, ThornTrap.problem(o, collisions, spawns, bounds, standing.get("entrance"))); }

    /** Honey fungi (D63) fail at load without open floor and a bypass, or with the zone over the entrance, or a lethal cloud near a standing place. */
    void fungus(TiledObject o) { require(o, FungusTrap.problem(o, "FalseHoneyFungus".equals(o.type), collisions, spawns, bounds, standing)); }

    /**
     * Explosive traps (D47) fail at load when they have no bypass (open floor and headroom around them) or when their
     * blast square leaves the room or covers a standing place.
     */
    void explosive(TiledObject o) { require(o, ExplosiveTrap.problem(o, collisions, spawns, bounds, standing)); }

    /**
     * The trip-line deadfall (D88) fails at load without its floor run and free swing, with its vine under the entrance, or
     * with its log passing a standing place at body height.
     */
    void deadfall(TiledObject o) { require(o, DeadfallTrap.problem(o, collisions, spawns, bounds, standing)); }

    void fallingPlatform(TiledObject o) {
        if (fallingPlatform(o, null).skin() == FallingPlatform.Skin.BRANCH) branch(o);
    }

    FallingPlatform fallingPlatform(TiledObject o, Consumer<WorldObject> spawner) {
        return built(o, () -> new FallingPlatform(assets, o.x, o.y, o.width, o.height, spawner, warnings,
            FallingPlatform.Skin.fromMap(o.prop("skin", "")), o.propBool("mirror", false)));
    }

    /** The Swamp's peat post: its {@code water} property says how far under its top the black water lies (px). */
    Hummock hummock(TiledObject o) {
        return built(o, () -> new Hummock(assets, o.x, o.y, o.width, o.height, o.y + o.propFloat("water", 0), warnings));
    }

    void blackWater(TiledObject o) { bog(o, false); }

    RisingWaterLayout flood(TiledObject o) { return built(o, () -> RisingWaterLayout.of(o, bounds, solids)); }

    /** The water that comes up in a beaver's lodge (D355): one in a room, {@link RisingWaterLayout#problem}, and no message or key hint under it. */
    void risingWater(TiledObject o) {
        bog(o, false);
        Map<String, Rectangle> atStart = new LinkedHashMap<>(), goals = new LinkedHashMap<>();
        standing.forEach((place, box) -> ("entrance".equals(place) || "return portal".equals(place) ? atStart : goals).put(place, box));
        for (TiledObject hint : map.layer(RoomMap.HINTS)) atStart.put("hint " + hint.describe(), RoomLayout.rect(hint));
        for (TiledObject other : spawns) {
            if ("Collectable".equals(other.type)) goals.put("pickup " + other.describe(), RoomLayout.rect(other));
            if (o != other && o.type.equals(other.type)) require(o, "a room has one rising water");
        }
        require(o, flood(o).problem(floors, atStart, goals));
    }

    BogSurface bog(TiledObject o, boolean mire) { return built(o, () -> new BogSurface(assets, o.x, o.y, o.width, o.height, mire)); }

    /** Rotten tree branches (D80) fail at load above a sound branch (D69) or when they are the only way up (D26). */
    private void branch(TiledObject o) {
        List<Rectangle> goals = map.boxes(RoomMap.SPAWN_POINTS, other -> "Checkpoint".equals(other.type));
        if (room.exit() != null) goals.add(0, room.exit());
        require(o, FallingPlatform.branchProblem(o, collisions, bounds, room.entrance().x, room.entrance().y, goals));
    }

    /** D89: the bramble's root is against a solid face over its band, and the tip end has floor and room to stand beyond it. */
    Bramble bramble(TiledObject o) {
        Bramble bramble = Bramble.fromMap(assets, o, warnings, o.describe());
        require(o, Bramble.placementProblem(RoomLayout.rect(o), bramble.rootRight(), solids, floors));
        requireSafeSetting(o, bramble, bramble.fullBounds());
        return bramble;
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
    void legHold(TiledObject o) { legHold(o, NOBODY); }

    LegHold legHold(TiledObject o, Supplier<Rectangle> hero) {
        LegHold legHold = LegHold.fromMap(assets, warnings, o, hero, o.describe());
        require(o, LegHold.problem(o, collisions));
        requireSafeSetting(o, legHold, legHold.snapBoxInto(new Rectangle()));
        return legHold;
    }

    /** The rolling trunk (#951, D221): {@link RollingTrunk#problem} reads the floor it rolls on, its hollows, the trigger line and the standing places. */
    void rollingTrunk(TiledObject o) { rollingTrunk(o, NOBODY, null); }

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
    void chase(TiledObject o) { chase(o, NOBODY, null); }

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
    static float back(TiledObject o) { return o.propFloat("offNeg", 0); }
    static float ahead(TiledObject o) { return o.propFloat("offPos", 0); }

    /** The highest row the hero can see in this room (a monster's route and a boss's summon places must lie below it). */
    private float cameraTop() { return FallingTrapLayout.seenTop(bounds, room.cave(), viewHeight); }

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
    void boss(TiledObject o) {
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

    /** The red and the yellow mob fail at load over nothing: they would fall out of the room before the hero comes (#977). */
    void walkingMob(TiledObject o) { require(o, WalkingMob.problem(o.x, o.y, back(o), ahead(o), floors, solids)); }

    /** The beetle (D100) fails at load when its range and blast leave the room, its floor has a gap, or a burst could cover a standing place. */
    void beetle(TiledObject o) { require(o, Beetle.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, bounds, standing)); }

    /**
     * The flying beetle (D145, D146) fails at load when its route leaves the room or the camera's view, meets a platform or a
     * solid too tall to fly over, a hanging object or anything a moving one passes through, runs lower or higher than its
     * allowed height over a surface, or lets a burst or a dive reach a standing place.
     */
    void flyingBeetle(TiledObject o) {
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
    void swarm(TiledObject o) {
        List<Rectangle> blockers = new ArrayList<>(floors);
        blockers.addAll(spiderBlockers());
        blockers.addAll(movingAreas());
        blockers.addAll(fallColumns());
        for (TiledObject water : spawns) if ("RisingWater".equals(water.type)) { ridingSwarm(o, flood(water), blockers); return; }
        require(o, MosquitoSwarm.problem(o.x, o.y, o.width, o.height, o.propBool("isVertical", false), back(o), ahead(o), swarmWays(), blockers, bounds, cameraTop(), standing));
    }

    /** A swarm that rides on rising water is judged at every mark, over the water as its floor, with its line cut off under the roof; it leaves the way from bank to bank open at the height of either. */
    private void ridingSwarm(TiledObject o, RisingWaterLayout water, List<Rectangle> blockers) {
        if (!o.propBool("isVertical", false)) require(o, "a swarm over rising water flies up and down");
        int tile = map.map.tileHeight;
        for (float level : water.levels()) {
            float lift = water.box().y - level, ceiling = water.roof() + RisingWater.ROOF_GAP;
            float highest = Math.max(ceiling, o.y - back(o) * tile - lift), lowest = Math.max(ceiling, o.y + ahead(o) * tile - lift);
            List<Rectangle> under = List.of(new Rectangle(water.box().x, level, water.box().width, water.box().height));
            requireAt(o, level, MosquitoSwarm.problem(o.x, lowest, o.width, o.height, true, (lowest - highest) / tile, 0, under, blockers, bounds, cameraTop(), standing));
            for (Rectangle way : water.ways(floors, level))
                if (o.x < way.x + way.width && o.x + o.width > way.x) requireAt(o, level, MosquitoSwarm.wayProblem(way.y, highest, lowest));
        }
    }

    private void requireAt(TiledObject o, float level, String problem) { require(o, problem == null ? null : problem + " (with the water at " + (int) level + ")"); }

    /**
     * What a hero passes a swarm on (D151): the floors, and in the Swamp the crust he runs over, the mire he wades and hops through, water with hummocks, crossed from one to
     * the next and so measured from their tops, and open water between two banks of one height, crossed by a jump and so measured from the banks.
     */
    private List<Rectangle> swarmWays() {
        List<Rectangle> ways = new ArrayList<>(floors);
        ways.addAll(map.boxes(RoomMap.COLLISIONS, c -> "QuickSand".equals(c.type)));
        for (TiledObject other : spawns) if (sunken(other)) ways.add(travel(other)); // a log carries him along the whole of it
        for (TiledObject other : spawns) if ("FallingPlatform".equals(other.type) && "crust".equals(other.prop("skin", ""))) ways.add(RoomLayout.rect(other));
        for (TiledObject water : spawns) if ("BlackWater".equals(water.type)) {
            for (TiledObject post : spawns)
                if ("Hummock".equals(post.type) && post.x < water.x + water.width && water.x < post.x + post.width) ways.add(new Rectangle(water.x, post.y, water.width, post.height));
            for (Rectangle left : floors) for (Rectangle right : floors)
                if (left.x + left.width == water.x && right.x == water.x + water.width && left.y == right.y) ways.add(new Rectangle(water.x, left.y, water.width, water.height));
        }
        return ways;
    }

    /**
     * The spider (D102) fails at load when its range leaves the room, its floor has a gap, or its reach could cover a standing
     * place. A spider on a traced route (a Tiled polyline, D103) also fails when a piece is not a floor, a wall or a thread, when it
     * leaves the camera's view, or when a drop could not be stepped out of or could fall on a standing place.
     */
    void spider(TiledObject o) {
        require(o, o.polyline != null ? Spider.routeProblem(o.polyline, floors, solids, spiderBlockers(), spiderNoDrop(), bounds, cameraTop(), standing)
            : Spider.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, bounds, standing));
    }

    /**
     * The snail (D106) fails at load when its range leaves the room or has a gap under it, or when a firing line, from any point of
     * its range facing either way, does not end on a solid face or a floor inside the room, rises above the camera's view, or
     * crosses a standing place.
     */
    void snail(TiledObject o) { require(o, Snail.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, solids, bounds, cameraTop(), standing)); }

    private List<Rectangle> hummocks() { return map.boxes(RoomMap.SPAWN_POINTS, o -> "Hummock".equals(o.type)); }

    /** The Swamp's frog fails at load when it has no place to land, when a hop is too long or runs into a solid, or when it or its tongue crosses a standing place. */
    void frog(TiledObject o) { require(o, Frog.problem(o.polyline, floors, hummocks(), solids, bounds, standing)); }

    /** The Swamp's leech fails at load without a hummock to crawl round, or with a {@code phase} that is no part of a round. */
    void leech(TiledObject o) {
        float phase = o.propFloat("phase", 0);
        if (!(phase >= 0 && phase < 1)) require(o, "its phase is a part of its round, from 0 to less than 1");
        if (hummocks().stream().noneMatch(post -> post.contains(o.x, o.y))) require(o, "stands on no Hummock of its room");
    }

    /**
     * The hedgehog (D221) fails at load when its range leaves the room or has a gap under it, when its body would stand in a solid, or
     * when the entrance, a checkpoint or the return portal is within {@link Hedgehog#HEAR_RANGE} px (horizontally) of its range.
     */
    void hedgehog(TiledObject o) { require(o, Hedgehog.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, solids, bounds, standing)); }

    /**
     * The magpie (D221) fails at load without a {@code trunk} side, when its bird or bough leaves the room or its lob has no {@link Magpie#LOB_HEADROOM} px over it, when it stands in a
     * solid, when its floor is not 120 to 200 px under it, or when a spawn or a checkpoint of its room is within its sight.
     */
    void magpie(TiledObject o) {
        require(o, Magpie.perchProblem(o.prop("perch", ""), room.cave()));
        require(o, Magpie.problem(o.x, o.y, o.width, o.height, o.prop("trunk", ""), floors, solids, bounds, standing));
    }

    /** The dripping stalactite (D313): {@link DripStalactite#problem}, and no falling stone's lip against the growth. */
    void dripStalactite(TiledObject o) {
        require(o, DripStalactite.problem(o.x, o.y, o.width, o.height, solids, bounds, standing));
        for (TiledObject s : spawns)
            if ("FallingStone".equals(s.type) && Math.abs(s.x + s.width / 2f - (o.x + o.width / 2f)) < DRIP_LIP_CLEARANCE)
                require(o, "stands within " + (int) DRIP_LIP_CLEARANCE + " px of the stone lip " + s.describe());
    }

    /**
     * The wolf (D115) fails at load when its range is shorter than {@link Wolf#MIN_RANGE}, leaves the room or has a gap under it,
     * when a standing place (the entrance body, the room exit, a checkpoint) is within its sight or reach, or when a solid hangs into
     * the {@link Wolf#HEADROOM} px above its floor over its reach. A wolf on a route (a Tiled polyline, D158) also fails when the
     * polyline is not a route of steps and gaps it can leap, or a solid is in the way of a leap.
     */
    void wolf(TiledObject o) {
        require(o, o.polyline != null ? Wolf.routeProblem(o.polyline, floors, solids, bounds, standing)
            : Wolf.problem(o.x, o.y, o.width, o.height, back(o), ahead(o), floors, solids, bounds, standing));
    }

    /**
     * The owl (D250) fails at load without a {@code trunk} side or with a {@code phase} that is not a number of seconds in its cycle,
     * when its bird, eyes or bough leave the room, when it stands in a solid, when its floor is less than 64 px under it, or when a
     * spawn or a checkpoint of its room is within its sight and not hidden by a solid. It also fails in a cave (D311).
     */
    void owl(TiledObject o) {
        require(o, Owl.problem(o.x, o.y, o.width, o.height, o.prop("trunk", ""), o.prop("phase", ""), room.cave(), floors, solids, bounds, standing));
    }

    /** The crystal (D311) watches as the owl does, but only in a cave, from a ledge of rock. */
    void crystal(TiledObject o) {
        require(o, Crystal.problem(o.x, o.y, o.width, o.height, o.prop("phase", ""), room.cave(), floors, solids, bounds, standing));
    }

    /**
     * The whole area each solid or supporting object that moves passes through: escalators along their range, falling platforms
     * down their fall, vertical walls to their raised stop and ladders down their drop (D145).
     */
    private List<Rectangle> movingAreas() {
        List<Rectangle> areas = new ArrayList<>();
        for (TiledObject s : spawns) {
            switch (s.type) {
                case "Escalator" -> areas.add(travel(s));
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
