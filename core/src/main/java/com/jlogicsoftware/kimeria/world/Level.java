package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.TimeUtils;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.RoomObject;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.entity.LethalZones;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.effects.ParticleTextures;
import com.jlogicsoftware.kimeria.effects.EnvironmentFx;
import com.jlogicsoftware.kimeria.effects.PickupSparksFx;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.effects.RoomRippleFx;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.effects.Firefly;
import com.jlogicsoftware.kimeria.effects.CrownGlintFx;
import com.jlogicsoftware.kimeria.effects.LeafFx;
import com.jlogicsoftware.kimeria.effects.RainFx;
import com.jlogicsoftware.kimeria.effects.RippleEffect;
import com.jlogicsoftware.kimeria.entity.objects.TabletPiece;
import com.jlogicsoftware.kimeria.effects.VisualFx;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.ui.FairyGuide;
import com.jlogicsoftware.kimeria.physics.CollisionUtils;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.environment.Checkpoint;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.items.Actionable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.FernFlower;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.items.LeverDriven;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.objects.HangingVine;
import com.jlogicsoftware.kimeria.entity.objects.StaticPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.EnumSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Supplier;

/**
 * A level in play: loads its list of rooms ({@link LevelPlan}), spawns the current room from the "SpawnPoints"/"Collisions" object layers of its
 * map, and owns the per-frame update and render passes for the whole scene.
 */
public class Level implements WorldObject {
    public final String name;
    /** What the level's files say (D286): its rooms, each with its map, its properties and the world's backdrop. */
    private final LevelPlan plan;
    /** The scenery layers behind the play layer and the room's foreground in front of the world (#236); empty without them. */
    private final ParallaxRenderer parallax;
    public Player player;
    public final RangedStock rangedStock;
    private int roomStartAmmo;

    /** The forest boss's lifted platforms (#699, D174), also in {@link RoomGround#escalators} so they carry riders. */
    final List<BossLift> bossLifts = new ArrayList<>();
    private final List<BossLift> bossLiftsView = java.util.Collections.unmodifiableList(bossLifts);
    public final List<Trigger> triggers = new ArrayList<>();
    final List<StaticPlatform> staticPlatforms = new ArrayList<>();
    /** The surfaces of the black water and the mire (docs/SWAMP_1.md), drawn over the hero. */
    final List<BogSurface> bogs = new ArrayList<>();
    /** The static one-way platforms of the current room as drawn (their colliders are in {@link RoomGround#collisionBlocks}). */
    public List<StaticPlatform> staticPlatforms() { return java.util.Collections.unmodifiableList(staticPlatforms); }
    /** Everything else: enemies, collectables, bombs, checkpoints, torches, fireflies. */
    public final List<WorldObject> objects = new ArrayList<>();
    /** What monsters and thrown things know of the room: what is solid in it, and what they show there. They never take the level itself (#977). */
    public final RoomGround ground = new RoomGround(objects);
    public final RoomFx fx;
    /** The sounds of the room's ladders and lifts (#1218). */
    final MechanismCues mechanisms;
    /** The light a pulled lever sends through the grass, and on what it moves (D332). */
    final LeverMagic magic;
    /** Cosmetic scenery (#239): drawn right after the background, behind platforms, objects and the hero; no collision. */
    public final List<Decor> decor = new ArrayList<>();
    private final WaterStir waterStir = new WaterStir(ground, bogs, decor, objects);
    /** Scenery vines (#239 step 5): drawn with {@link #decor}, swaying when a falling stone lands within reach. */
    public final List<HangingVine> vines = new ArrayList<>();
    private final Rectangle heroBodyScratch = new Rectangle(), actorBodyScratch = new Rectangle(), lethalBodyScratch = new Rectangle(),
        exitBodyScratch = new Rectangle();
    /** The targets one lever pull has already performed, so a target listed twice acts once (reused, never allocated per pull). */
    private static final int ACTIVATED_CAPACITY = 8;
    private final Array<Actionable> activatedScratch = new Array<>(false, ACTIVATED_CAPACITY);
    /**
     * Objects spawned mid-frame (a coin's pickup ripple, a bomb's explosion,
     * ...) land here instead of straight into {@link #objects}: they're
     * typically spawned from inside {@code Player}'s own iteration over
     * {@code objects} (checking overlaps), and adding to a list while
     * iterating it throws {@code ConcurrentModificationException}. Drained
     * into {@code objects} once per frame, after that iteration is over.
     */
    private final List<WorldObject> pendingSpawns = new ArrayList<>();
    /** The map's {@code background} when it sets none (D92): only test maps fall back here; every shipped map sets it (ShippedBackgroundTest, check_contrast.py). */
    public static final String DEFAULT_BACKGROUND = "#4a92b8";
    /** Forest firefly light: the menu backdrop's lime (#472). Not a reserved hue (aqua, warm white, fire orange). */
    private static final Color FIREFLY_LIGHT = Color.valueOf("b8f23a");
    private static final int RGB = 3, HEX_RGB = 6, HEX_ARGB = 8, OPAQUE = 0xff, BYTE = 0xff, BITS_PER_CHANNEL = 8, HEX_RADIX = 16;
    private static final long PICKUP_SPARKS_SEED_MIX = 0xD6E8FEB86659FD93L;
    /** The spark burst of every pickup (#402): one for the level. Cleared with the room, so a pickup that returns after a death replays nothing. */
    private final PickupSparksFx pickupSparks = new PickupSparksFx(TimeUtils.nanoTime() ^ PICKUP_SPARKS_SEED_MIX);
    /** The portal on the current room's exit (#552) and the ripple of a room change (#553): cosmetic, owned here like the other effects. */
    private final PortalFx portal = new PortalFx();
    /**
     * The lever-gated exit of the current room (#852, D206): the Tiled id of its {@code RoomExit} while it is dormant (-1 for a plain exit), and the seconds since
     * the pull (-1 before it). The exit is live once the portal has grown ({@link PortalFx#GROW_SECONDS}); the clock is this level's own and nothing reads the
     * cosmetic portal for it (D123). Both start over in {@link #placePortal}, so a death, a restart and a collection return close the portal again.
     */
    private int gatedExitId = -1;
    private String gatedExitKey = "";
    private float exitOpenClock = -1;
    /** Seconds until the light of the pull comes under the dormant portal (D332); below zero when none is on its way. */
    private float exitWait = -1;
    private static final String PORTAL_OPEN_SOUND = "portal_open";
    private final RoomRippleFx roomRipple = new RoomRippleFx();
    /** The side-room portal of the current room (D205, #854, #871), red with a red halo: cosmetic, drawn at rest from the room's first frame, behind every object like {@link #portal}. */
    private final PortalFx decoyPortal = new PortalFx();
    /** The leave in progress goes through the room's decoy and not its exit (D205). */
    private boolean decoyLeave;
    /** The pit of the room's den (#995), drawn from the room's first frame; and the fall into it, which {@link #update} raises when the hero's feet pass the room's lower edge inside it. */
    private final DenPitView denPit;
    private boolean denDrop;
    private final Rectangle denBodyScratch = new Rectangle();
    /**
     * The way back of a side room (#872): deaths in a row in this stay, and after {@link SideRoomReturn#DEATHS} of them a second violet portal that grows at the left of the room.
     * {@code returnPortal} is cosmetic like {@link #portal}; the leave reads {@code returnRect} and {@code returnClock} (seconds since it began to grow, -1 before; live when it
     * is {@link PortalFx#GROW_SECONDS}, as a lever-gated exit, D206), and nothing reads the portal for it (D123). Run state of the level, never saved.
     */
    private final PortalFx returnPortal = new PortalFx();
    private final SideRoomReturn sideReturn = new SideRoomReturn();
    private Rectangle returnRect;
    private float returnClock = -1;
    private static final String DECOY_ENTER_SOUND = "decoy_enter", DECOY_RETURN_SOUND = "decoy_return";
    /** The side trip (D205): what the long room he left started with over what he held as he left it. */
    private int tripStartAmmoLead;
    /**
     * A room change that {@link #beginLeaving} started is under way, and how long it has run; only that sets {@link #heroLeft}, so the fade-in of the
     * next room, a boss fight's fade and the debug fade, which never begin a leave, cannot hide the hero.
     */
    private boolean leaving;
    private float leaveClock;
    /** True from the middle of the leaving pause until the next room starts: the hero has gone into the portal (drawing only). */
    private boolean heroLeft;
    private final Assets assets;
    private final GameContext game;
    /** The camera's visible world rect. */
    private final Supplier<Rectangle> visibleWorldRect;
    /**
     * The flat colour behind the world (D92): the map property {@code background}, a Tiled colour ({@code #RRGGBB} or
     * {@code #AARRGGBB}, opaque). Read once at load; {@link #backgroundRgb()} hands out this array, never a copy.
     */
    private final float[] background = new float[RGB];
    public final RoomLayout roomLayout;
    /** The rooms of {@link #roomLayout}, each with its own objects, under the same indices. */
    private final List<RoomMap> rooms;
    /** The load checks of each of {@link #rooms}, kept for what the spawner builds through them. */
    private final List<RoomChecks> checks = new ArrayList<>();
    /** What the level holds and what its healer asks. */
    private final LevelFacts facts;
    /** The hints of every room, under the room's index: only the current room speaks, as rooms share their coordinates. */
    private final List<RoomHints> hints = new ArrayList<>();
    /** What the current room teaches. */
    public RoomHints hints() { return hints.get(memory.room); }

    /** What is remembered of the rooms, which of them is played, and what makes their objects. */
    final RoomMemory memory;
    final Spawner spawner;
    private final List<WorldObject> ambience = new ArrayList<>();
    private boolean fightCommitted, brewed, healerMet;

    Boss boss;
    private int retryBossEnergy = -1;
    /** Deaths in the boss fight without the elixir and when the healer offers the way back (#763); run state of this level. */
    private final BossRetryOffers retryOffers = new BossRetryOffers();

    public Boss boss() { return boss; }

    public void updatePresentation(float realDt) {
        if (boss != null) boss.updatePresentation(realDt);
    }
    private boolean victory, completionSent;
    /** The victory scene's piece of the tablet (#994, D308): null until the guardian is gone, then lying where it stood until the hero takes it. */
    private TabletPiece piece;
    private boolean pieceTaken, pieceRippling;
    private final Rectangle pieceScratch = new Rectangle();
    private boolean pieceStopped;
    private float pieceStopX, pieceStand;
    /**
     * The wave of taking the piece (#1167): numbers of its own, the only effect of the pickup (#136). Against the coin ripple it lasts 3.6
     * times as long, reaches 4 times as far and pushes 3.5 times as hard; the ring is 4 times as wide (frequency and decay down), so
     * that the stronger push does not fold at the ring; it is {@code guarded} against folding at the centre and the edges.
     */
    public static final float PIECE_RIPPLE_SECONDS = 2.7f, PIECE_RIPPLE_RADIUS = 480f, PIECE_RIPPLE_STRENGTH = 42f,
        PIECE_RIPPLE_FREQUENCY = 15f, PIECE_RIPPLE_DECAY = 7.5f;
    /** The hero stops this far from the piece's centre, stands this long, then steps up to it at this share of his walking pace. */
    public static final float PIECE_STOP_DISTANCE = 32f, PIECE_STOP_SECONDS = .7f, PIECE_STEP_PACE = .5f;
    private final RippleEffect pieceRipple = new RippleEffect(0, 0, PIECE_RIPPLE_SECONDS, PIECE_RIPPLE_RADIUS, PIECE_RIPPLE_STRENGTH, PIECE_RIPPLE_FREQUENCY, PIECE_RIPPLE_DECAY).guarded();
    public static final String PIECE_SOUND = "tablet_piece";
    /** Seconds the looping wall rumble still has to run (0 when it is not playing). */
    private float rumbleSeconds;
    private boolean rumbling;
    private static final String WALL_RUMBLE_SOUND = "wall_rumble", GRIT_FALL_SOUND = "grit_fall";
    /** The room's bramble chase or null: its wall is drawn over everything else in the room, and it stands still once it has caught the hero. */
    BrambleChase chase;
    private final LeafFx leafFx = new LeafFx();
    public LeafFx leafFx() { return leafFx; }
    /** Objects whose column or cloud must stay clear of falling leaves (#473): the traps. Package-private: {@code LeafRoomsTest} checks it covers every trap of the catalogue (docs/TRAPS.md). */
    static final java.util.Set<String> LEAF_AVOIDED = java.util.Set.of("FallingBranch", "FallingStone", "Deadfall",
        "HangingHive", "ThornVine", "Bramble", "EmberFissure", "LanceRoot", "LegHold", "ThornRoot", "ThornTuft", "ExplosiveStump", "ExplosiveRoot",
        "FalseHoneyFungus", "HoneyFungus", "FallingPlatform", "Puffball", "Bomb", "RollingTrunk", "Snare", "BrambleChase", "Crystal", "DripStalactite");
    private static final float LEAF_AVOID_MARGIN_PX = 24;
    /** The world's drizzle (#781): the drops on a screen, the {@value #RAIN_PROPERTY} property of its backdrop map; none in a cave. */
    private static final String RAIN_PROPERTY = "rain";
    private final RainFx rain = new RainFx();
    private RainGround rainGround;
    public RainFx rain() { return rain; }
    private void startRain() {
        if (rainGround == null) rainGround = new RainGround(ground, bogs, objects);
        rain.start(ground.bounds(), VisualFx.enabled && !room().room.cave() ? plan.world.propInt(RAIN_PROPERTY, 0) : 0);
    }
    public void updateRain(float dt) { rain.update(dt, rainGround.under(player)); }

    private void startLeaves() {
        startRain();
        RoomLayout.Room room = room().room;
        if (!VisualFx.enabled || room.leaves() <= 0) { leafFx.start(room.bounds(), 0); return; }
        leafFx.start(room.bounds(), room.leaves(), trapColumns());
    }

    /** The current room's trap columns as (min, max) x pairs, each trap's x range plus the margin: no leaf and no wind glint starts there. */
    private float[] trapColumns() {
        com.badlogic.gdx.utils.FloatArray columns = new com.badlogic.gdx.utils.FloatArray();
        for (TiledObject o : room().layer(RoomMap.SPAWN_POINTS)) {
            if (!LEAF_AVOIDED.contains(o.type)) continue;
            columns.add(o.x - LEAF_AVOID_MARGIN_PX); columns.add(o.x + o.width + LEAF_AVOID_MARGIN_PX);
        }
        return columns.toArray();
    }

    /** The map property that blows the wind through a map's crowns (#593). */
    private static final String WIND_PROPERTY = "wind";
    /** Objects no crown glint starts near (#593): the lever and what it drives, escalators, the checkpoint, what can be picked up and every monster, at their placed boxes. */
    static final java.util.Set<String> GLINT_PROTECTED = java.util.Set.of("Trigger", "Actionable", "Escalator", "Checkpoint", "Collectable", "Owl",
        "FireballRefill", "Stone", "CarryableTorch", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Spider", "Snail", "Hedgehog", "Magpie", "Wolf", "RedMob", "YellowMob", "Boss", "Frog", "Leech");
    /** The room's gusts (#593, D163) and the glints they light; both stay idle in a map without the {@value #WIND_PROPERTY} property. */
    private final Wind wind = new Wind(CrownGlintFx.FOREST_WIND);
    private final CrownGlintFx glints = new CrownGlintFx();
    private boolean windy;
    private WindSpots windSpots;
    private int midLayer = -1, groveLayer = -1;
    /** Draws a depth's glints straight after its scenery layer, so every nearer layer covers them. */
    private final ParallaxRenderer.LayerOverlay glintOverlay = new ParallaxRenderer.LayerOverlay() {
        @Override public void afterLayer(Batch batch, int layerIndex, float baseX, float baseY) {
            if (layerIndex == groveLayer) glints.render(batch, CrownGlintFx.GROVE, baseX, baseY);
            else if (layerIndex == midLayer) glints.render(batch, CrownGlintFx.MID, baseX, baseY);
        }
    };

    public Wind wind() { return wind; }
    public CrownGlintFx glints() { return glints; }

    /** Room start, death, retry and revisit: the same gusts from the beginning (the seed is the room's id). */
    private void startWind() {
        glints.clear();
        windy = VisualFx.enabled && plan.world.propBool(WIND_PROPERTY, false) && !room().room.cave(); // a cave has no leaf and no wind (#873)
        if (!windy) return;
        if (windSpots == null) windSpots = WindSpots.load();
        midLayer = WindSpots.layerIndex(plan.world, CrownGlintFx.MID);
        groveLayer = WindSpots.layerIndex(plan.world, CrownGlintFx.GROVE);
        RoomLayout.Room room = room().room;
        Rectangle bounds = room.bounds();
        int seed = room.id().hashCode();
        wind.reset(seed, bounds.x, bounds.x + bounds.width);
        glints.start(seed, windSpots.forRoom(plan.world, room(), game.logicalResolution().x), trapColumns(), glintProtectedBoxes());
    }

    private static final int POLYLINE_XY = 2;

    /** x, y, width and height of every protected object of the current room; a polyline route counts by its bounds. */
    private com.badlogic.gdx.utils.FloatArray glintProtectedBoxes() {
        com.badlogic.gdx.utils.FloatArray boxes = new com.badlogic.gdx.utils.FloatArray();
        for (TiledObject o : room().layer(RoomMap.SPAWN_POINTS)) {
            if (!GLINT_PROTECTED.contains(o.type)) continue;
            float left = o.x, top = o.y, right = o.x + o.width, bottom = o.y + o.height;
            if (o.polyline != null) for (int i = 0; i + 1 < o.polyline.length; i += POLYLINE_XY) {
                left = Math.min(left, o.polyline[i]); right = Math.max(right, o.polyline[i]);
                top = Math.min(top, o.polyline[i + 1]); bottom = Math.max(bottom, o.polyline[i + 1]);
            }
            boxes.add(left, top, right - left, bottom - top);
        }
        return boxes;
    }

    /** The wind runs on the world's time: it holds in the pause menu, the healer scene and a room change, and slows with the death slow motion. */
    private void updateWind(float dt) {
        wind.update(dt);
        Rectangle view = visibleWorldRect.get();
        if (view != null) {
            placeGlintLayer(CrownGlintFx.MID, midLayer, view);
            placeGlintLayer(CrownGlintFx.GROVE, groveLayer, view);
        }
        glints.update(dt, wind, view);
    }

    /** Where {@code ParallaxRenderer.renderBack} will put the layer for this view. */
    private void placeGlintLayer(int depth, int layerIndex, Rectangle view) {
        if (layerIndex < 0) return;
        com.jlogicsoftware.kimeria.tiled.SceneryLayer layer = plan.world.sceneryLayers.get(layerIndex);
        glints.setLayerBase(depth, parallax.sharedBaseX(layerIndex, view.x),
            ParallaxRenderer.layerBaseY(layer, view.y, ParallaxRenderer.originY(ground.bounds(), view.height)));
    }
    private final FairyGuide fairy;

    /** The fairy helper (D82): shows the interaction target the hero's Up will affect. */
    public FairyGuide fairy() { return fairy; }

    /** True only after the death presentation and the completed automatic exit. */
    public boolean victoryExitComplete() { return victory && completionSent; }

    /** Checkpoints, including the debug shortcut, cannot bypass an authored boss. */
    public boolean hasBossEncounter() { return facts.bossRoom >= 0; }

    public void playerDied() {
        clearCameraEffects();
        if (inSideRoom()) sideReturn.recordDeath(); // #872: the way back opens after a number of deaths in a row in the stay: 15 in a cave, a den's own count in a wolf den (#995)
        if (boss != null) {
            retryBossEnergy = boss.energy();
            boss.abandonAttack();
            // #763, D183: a death in the committed fight without the elixir counts toward the healer's offer to send him back.
            if (fightCommitted && !victory && !game.artifacts().bossElixirActive(name)) retryOffers.recordDeath();
        }
    }

    /** True once, after the death that brought the healer's offer due (#763): the game opens it as the room is rebuilt. */
    public boolean takeBossRetryOffer() { return retryOffers.takeDue(); }

    /** "Fight on" (#763): the hero stays in the fight and the next offer comes after more deaths, counted from now. */
    public void refuseBossRetryOffer() { retryOffers.refuse(); }

    /** The death counter and the offer schedule of this fight, for tests and the debug overlay. */
    public BossRetryOffers bossRetryOffers() { return retryOffers; }

    public void bossDefeated() {
        clearCameraEffects();
        game.artifacts().endBossElixir(name);
        rangedStock.endBonus(); // the healer's fourth fireball lasts only until the guardian falls (D304)
        victory = true;
        player.beginVictoryWalk();
        placeVictoryPortal();
        game.setNormalTime();
    }

    public void shakeAfterBossAttack() { if (!victory) fx.environment.shake().start(ScreenShake.BOSS_AMPLITUDE_PX, ScreenShake.BOSS_SECONDS); }
    public void shakeAfterEmpoweredHit() { fx.environment.shake().start(ScreenShake.BOSS_AMPLITUDE_PX, ScreenShake.BOSS_SECONDS); }
    public void clearCameraEffects() { fx.environment.clear(); stopRumble(); }

    private void stopRumble() {
        if (!rumbling) return;
        rumbling = false;
        rumbleSeconds = 0;
        game.stopSound(WALL_RUMBLE_SOUND);
    }

    /**
     * Visual displacement only; narrow rooms keep their existing centred framing.
     *
     * <p>The returned vector is a field of this level and is overwritten by the next call: read {@code x} and
     * {@code y} at once and do not store it (copy it with {@code new Vector2(offset)} outside per-frame code if
     * it must be kept). It is not safe to mutate.
     */
    public Vector2 cameraShakeOffset(Rectangle view) { return fx.environment.shake().offset(ground.bounds(), view); }

    private RoomMap room() { return rooms.get(memory.room); }
    /** The current room's map. */
    public TiledMapData map() { return room().map; }
    /** The map with the distant layers, the colour behind them and the wind ({@link LevelPlan#world}). */
    public TiledMapData worldMap() { return plan.world; }
    /** Every room's own objects, under the indices of {@link #roomLayout}; read at load. */
    public List<RoomMap> roomMaps() { return rooms; }
    public String currentRoomName() { return room().room.id(); }
    /** The current room's place in the level's straight list, counted from 1 (the label of #869); in a side room, that of the room it hangs off. */
    public int currentRoomNumber() { return (inSideRoom() ? roomLayout.decoyTo(memory.room).longRoom() : memory.room) + 1; }
    /** The current location's index in {@link RoomLayout#rooms}: a room of the straight list or a side room (cave), each its own (D276). */
    public int currentRoomIndex() { return memory.room; }
    /** How many locations the level holds, side rooms counted. */
    public int roomCount() { return roomLayout.rooms.size(); }
    /** How many rooms the level's straight list holds, side rooms not counted. */
    public int linearRoomCount() { return roomLayout.linearCount; }
    /** The healer's short tale the current room opens on entering (#773: {@code "witch"}, {@code "fire"}), or an empty string; a stored value, nothing is built. */
    public String currentRoomTale() { return room().room.tale(); }

    /**
     * True when the hero stands in the room's exit, once it is live (D206), or in the side room's return portal once it has grown ({@link #atReturnPortal}, #872):
     * both leave the same way, so the door test and {@link #beginLeaving} need no second case.
     */
    public boolean atRoomExit() {
        Rectangle exit = room().room.exit();
        return (!victory && exit != null && exitLive() && player.canLeaveRoom() && exit.overlaps(player.hitboxBoundsInto(exitBodyScratch))) || atReturnPortal();
    }

    /** True when the hero stands in the side room's return portal (#872): open and fully grown, his body box in its rectangle; it leads where the room's own exit leads. */
    public boolean atReturnPortal() {
        return returnClock >= PortalFx.GROW_SECONDS && returnRect != null && !victory && player.canLeaveRoom() && returnRect.overlaps(player.hitboxBoundsInto(exitBodyScratch));
    }

    /** The side room's return portal, for tests and the preview: placed only in a side room whose way back is due or open (#872). */
    public PortalFx returnPortal() { return returnPortal; }

    /** The deaths in a row of this stay in a side room and whether its way back is open (#872), for tests and the debug overlay. */
    public SideRoomReturn sideRoomReturn() { return sideReturn; }

    /** True when the side room's way back is live: open and fully grown (#872). */
    public boolean returnPortalLive() { return returnClock >= PortalFx.GROW_SECONDS; }

    /** The way back begins to grow (#872): called when the room is playing again after the death that made it due, so the hero sees it swell and hears it. */
    private void openReturnPortal() {
        if (!sideReturn.takeDue()) return;
        returnClock = 0;
        returnPortal.open();
        if (game.playSounds()) game.playSound(PORTAL_OPEN_SOUND);
    }
    /** True when the current room's exit is live: a plain exit always, a lever-gated one once its portal has grown to full size (#852, D206). */
    public boolean exitLive() { return gatedExitId < 0 || exitOpenClock >= PortalFx.GROW_SECONDS; }

    /** True when the current room's exit is lever-gated and the lever has not been pulled (#852, D206): no portal, no exit. */
    public boolean exitDormant() { return gatedExitId >= 0 && exitOpenClock < 0; }

    /** True when the current room's exit is lever-gated (#852, D206), pulled or not. */
    public boolean exitGated() { return gatedExitId >= 0; }

    /** The lever of this room's dormant exit (#852). */
    boolean drivesExit(Trigger trigger) { return gatedExitId >= 0 && trigger.targetId.equals(gatedExitKey); }

    /** The lever is pulled (#852, D206): the dormant portal starts to grow and the exit goes live when it is done. Pulling it again does nothing: the way out can never be shut. */
    private void callGatedExit(Trigger trigger) {
        if (gatedExitId < 0 || exitOpenClock >= 0) return;
        exitOpenClock = 0;
        exitWait = LeverMagic.secondsFor(portal.centreX() - trigger.centerX());
        magic.send(trigger, portal.centreX(), portal.centreY(), exitWait);
    }

    /** The light is there: the portal grows. */
    private void openGatedExit() {
        exitWait = -1;
        portal.open();
        magic.wave().burst(portal.centreX(), ground.floorBelow(portal.centreX(), 1, portal.centreY()));
        if (game.playSounds()) game.playSound(PORTAL_OPEN_SOUND);
    }

    /** True when the hero stands in the decoy portal of this room (D205): his body box in its rectangle, the same test as {@link #atRoomExit}. */
    public boolean atDecoy() {
        RoomLayout.Decoy decoy = roomLayout.decoyIn(memory.room);
        return decoy != null && !decoy.den() && !victory && player.canLeaveRoom() && decoy.rect().overlaps(player.hitboxBoundsInto(exitBodyScratch));
    }

    /**
     * #995: the hero's feet (his body {@code body}) are past the room's lower edge inside the pit of this room's den. A den's pit is no death: {@code Player} lets the
     * deadline pass it, and the game takes the hero into the den's room by {@link #dropIntoDen}. False in any room without a den.
     */
    public boolean fallsIntoDen(Rectangle body) {
        RoomLayout.Decoy den = roomLayout.decoyIn(memory.room);
        if (den == null || !den.den() || victory || player.isGotHit()) return false; // a lethal overlap beats the pit, as it beats a door
        Rectangle room = ground.bounds();
        float centre = body.x + body.width / 2;
        return body.y + body.height > room.y + room.height && centre >= den.rect().x && centre <= den.rect().x + den.rect().width;
    }

    /** The pit's picture is placed in this room (#995), for tests. */
    public boolean denPitPlaced() { return denPit.placed(); }

    /** Where the pit's picture starts on the left and right side (world y), for tests (#995). */
    public float denPitLeftTop() { return denPit.leftTop(); }
    public float denPitRightTop() { return denPit.rightTop(); }

    /** True from the frame the hero fell into a den's pit until {@link #dropIntoDen} (#995): the game takes him in then, with no fade. */
    public boolean denDropDue() { return denDrop; }

    /**
     * The hero falls into the den (#995): the side trip begins as through a decoy (D205), but with no ripple and no pause. {@code nextPlayer} appears in the den's room at its
     * top edge, over its shaft, with the sideways and downward speed the old hero had in the pit, and falls onto the landing ledge; a death there sets him on that ledge at once.
     */
    public void dropIntoDen(Player nextPlayer) {
        RoomLayout.Decoy den = roomLayout.decoyIn(memory.room);
        player.hitboxBoundsInto(denBodyScratch);
        float offset = denBodyScratch.x + denBodyScratch.width / 2 - (den.rect().x + den.rect().width / 2), vx = player.velocity.x, vy = player.velocity.y;
        boolean facingRight = player.facingRight;
        float reach = den.shaft().width / 2 - Player.BODY_WIDTH / 2 - 1;
        enterSideRoom(nextPlayer, false);
        float centre = den.shaft().x + den.shaft().width / 2 + Math.max(-reach, Math.min(reach, offset));
        player.position.set(centre - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2, room().room.bounds().y - Player.BODY_OFFSET_Y);
        player.velocity.set(vx, vy);
        player.facingRight = facingRight;
        player.resetCamera();
    }

    /** The hero is at a door of this room: its exit, or its decoy (D205). */
    public boolean atDoor() { return atRoomExit() || atDecoy(); }

    /** True while the hero is in a side room (D205). */
    public boolean inSideRoom() { return roomLayout.isSide(memory.room); }

    /** True when the room change that {@link #beginLeaving} started goes into a side room (D205). */
    public boolean decoyLeaving() { return decoyLeave; }

    /** The side room the hero is in, or the empty string. */
    public String sideRoomName() { return inSideRoom() ? room().room.id() : ""; }

    /** The decoy's portal, for tests and the preview: placed in a room that has a decoy. */
    public PortalFx decoyPortal() { return decoyPortal; }

    public void recordPickup(int id) { memory.pending.add(memory.at(id)); }
    public void keepPickups() {
        memory.keepPickups();
        game.artifacts().keepRoom();
    }
    public Set<RoomObject> keptPickups() { return Set.copyOf(memory.kept); }

    public boolean hasNextRoom() { return memory.room + 1 < roomLayout.linearCount; }

    public void enterNextRoom(Player nextPlayer) {
        if (decoyLeave) { enterSideRoom(nextPlayer, true); return; }
        if (inSideRoom()) { returnFromSideRoom(nextPlayer); return; }
        if (!hasNextRoom()) throw new IllegalStateException("No next room");
        keepPickups();
        memory.secure(player);
        activateRoom(memory.room + 1, nextPlayer, true);
        roomRipple.enter(player.centerX(), player.centerY());
    }

    /** Dev-only map reload: keep a valid position in the room of that name and activate the room without a transition. */
    public void reloadAt(String room, Vector2 savedPosition) {
        for (int i = 0; i < roomLayout.rooms.size(); i++) {
            if (roomLayout.rooms.get(i).id().equals(room) && roomLayout.rooms.get(i).bounds().contains(savedPosition.x + player.size.x / 2,
                                                        savedPosition.y + player.size.y / 2)) {
                activateRoom(i, player, false);
                player.position.set(savedPosition);
                player.resetCamera();
                return;
            }
        }
        // If the edited map removed this position, keep the first room's safe entrance.
    }

    /**
     * The hero goes into the decoy (D205): the long room is snapshotted as he leaves it (levers and what they drive, dead monsters, traps, what he carried), his
     * provisional pickups and ammunition are set aside, and the side room is built fresh, as on any first entry. The room's own visit is not touched, so a death in the long room
     * later still resets it. {@code KimeriaGame} keeps the coins and writes the side-trip mark of the level save.
     */
    private void enterSideRoom(Player nextPlayer, boolean ripple) {
        RoomLayout.Decoy decoy = roomLayout.decoyIn(memory.room);
        decoyLeave = denDrop = false;
        sideReturn.reset(); // a new visit: the count starts at 0 (#872)
        sideReturn.limit(decoy.deaths()); // a den opens its way back sooner (#995)
        memory.startTrip(player);
        tripStartAmmoLead = roomStartAmmo - rangedStock.count();
        game.artifacts().shelve();
        activateRoom(decoy.sideRoom(), nextPlayer, true);
        if (ripple) roomRipple.enter(player.centerX(), player.centerY(), true);
        game.sideTripChanged(decoy.side());
    }

    /**
     * The hero comes back through the side room's own portal (D205): what he picked up there is secured, the long room is rebuilt as he left it, with what he
     * carried into the side room back and his ammunition kept as it stands (a charge won in the side room is his), and he stands beside the decoy.
     */
    private void returnFromSideRoom(Player nextPlayer) {
        RoomLayout.Decoy decoy = roomLayout.decoyTo(memory.room);
        sideReturn.reset(); // left by a portal: the count and the open way back are gone (#872)
        keepPickups(); // the side room's pickups: secured on return (the default)
        game.artifacts().unshelve();
        memory.comeBack();
        activateRoom(decoy.longRoom(), nextPlayer, true);
        memory.endTrip();
        roomStartAmmo = Math.max(0, Math.min(rangedStock.capacity(), tripStartAmmoLead + rangedStock.count()));
        placePlayerAt(decoy.start());
        roomRipple.enter(player.centerX(), player.centerY());
        game.sideTripChanged("");
    }

    /**
     * Continue inside a side room (D205): the level opens in the long room that holds the decoy of {@code side}, the hero beside the decoy, the room as authored.
     * The room is the current room, so a death there is D3's and he restarts at its normal start. False (nothing changed) when the map has no such decoy.
     */
    public boolean startAtDecoy(String side, Player nextPlayer) {
        RoomLayout.Decoy decoy = roomLayout.decoyNamed(side);
        if (decoy == null) return false;
        sideReturn.reset();
        activateRoom(decoy.longRoom(), nextPlayer, true);
        placePlayerAt(decoy.start());
        return true;
    }

    /**
     * Continue (D226): the hero enters the room the save names, with what was secured there. The rooms left behind keep their taken
     * pickups and killed monsters and are otherwise as authored, as after the healer's way back (D183). The map must have the room
     * ({@link #hasRoom}); the carried inventory is the game's to restore first.
     */
    public void restore(RoomSave save, Player nextPlayer) {
        int room = linearRoom(save.room());
        if (room < 0) throw new IllegalArgumentException("No room " + save.room());
        memory.restore(save);
        healerMet |= save.healerMet(); // a meeting seeded from an earlier visit (the thread, #959) survives the continue room
        brewed = save.elixir();
        fightCommitted = facts.healerBeforeBoss && room == facts.bossRoom; // the boss's room is entered only from the healer
        activateRoom(room, nextPlayer, true);
    }

    /** The level's main route has a room of this name. */
    public boolean hasRoom(String room) { return linearRoom(room) >= 0; }

    private int linearRoom(String name) {
        for (int i = 0; i < roomLayout.linearCount; i++) if (roomLayout.rooms.get(i).id().equals(name)) return i;
        return -1;
    }

    /** What the room save (D226) writes about this level beside {@link #keptPickups}: the killed monsters of the rooms left behind. */
    public Set<RoomObject> defeatedMonsters() { return memory.defeated(); }
    /** The healer has been met in this level. */
    public boolean healerMet() { return healerMet; }
    /** The fireballs a death in this room goes back to. */
    public int roomStartAmmo() { return roomStartAmmo; }

    private void placePlayerAt(Vector2 start) {
        player.position.set(start);
        player.facingRight = true;
        player.setLevel(this);
        player.spawned();
    }

    public void resetCurrentRoom(Player nextPlayer) {
        activateRoom(memory.room, nextPlayer, false);
    }

    void activateRoom(int room, Player nextPlayer, boolean revisit) {
        if (game.keyCoach() != null) game.keyCoach().restart(); // a room starts, is retried or is entered again: its key prompts are open again (#979, D282)
        if (revisit) roomStartAmmo = rangedStock.count();
        else rangedStock.restore(roomStartAmmo);
        memory.enter(room, revisit);
        if (!memory.comingBack) game.artifacts().resetRoom();
        objects.clear(); decor.clear(); vines.clear(); bossLifts.clear(); triggers.clear(); staticPlatforms.clear(); bogs.clear();
        pendingSpawns.clear(); fx.clear(); pickupSparks.clear(); mechanisms.clear();
        enterMap();
        startLeaves();
        startWind();
        boss = null;
        chase = null;
        victory = completionSent = false;
        piece = null;
        pieceTaken = pieceRippling = pieceStopped = false;
        pieceStand = 0;
        clearCameraEffects();
        fairy.reset(); // the marks belong to the room that was left (D87)
        player = nextPlayer;
        heroLeft = leaving = decoyLeave = denDrop = false;
        leaveClock = 0;
        roomRipple.clear();
        resetGatedExit();
        spawner.fill(checks.get(memory.room));
        memory.restoreObjects(ground);
        magic.enter(objects);
        placePlayerAt(room().room.entrance());
        placePortal();
        if (boss != null && retryBossEnergy >= 0) boss.showRestoration(retryBossEnergy);
        retryBossEnergy = -1;
    }

    private static final float VICTORY_PORTAL_HEIGHT = 48;

    private void placePortal() {
        RoomLayout.Decoy decoy = roomLayout.decoyIn(memory.room);
        if (decoy != null && !decoy.den()) decoyPortal.placeDecoy(decoy.rect().x, decoy.rect().y, decoy.rect().width, decoy.rect().height); else decoyPortal.clear();
        if (decoy != null && decoy.den()) denPit.place(decoy.rect(), ground); else denPit.clear(); // #995: a den's pit has its own picture, not the red portal
        placeReturnPortal();
        Rectangle exit = room().room.exit();
        if (exit != null && gatedExitId >= 0) { portal.placeDormant(exit.x, exit.y, exit.width, exit.height); return; } // #852: nothing drawn until the lever is pulled
        if (exit != null) { portal.place(exit.x, exit.y, exit.width, exit.height); return; }
        portal.clear();
        // The last room of a level without a boss ends it on its Checkpoint: the amber portal marks it (#605). A boss level shows it when the boss is dead.
        for (int i = 0; i < objects.size(); i++)
            if (objects.get(i) instanceof Checkpoint cp) { portal.placeLevelEnd(cp.position.x, cp.position.y, cp.size.x, cp.size.y); return; }
    }

    /**
     * The side room's way back (#872): nothing before the 15th death; the room rebuilt after it holds the portal dormant until the first update opens it (it grows in
     * the hero's sight); once open it is placed at full size from the first frame of every later try.
     */
    private void placeReturnPortal() {
        returnPortal.clear();
        returnClock = -1;
        returnRect = null;
        RoomLayout.Decoy side = roomLayout.decoyTo(memory.room);
        if (side == null) return;
        Rectangle back = side.back();
        returnRect = back;
        if (sideReturn.open()) { returnPortal.place(back.x, back.y, back.width, back.height); returnClock = PortalFx.GROW_SECONDS; }
        else if (sideReturn.due()) returnPortal.placeDormant(back.x, back.y, back.width, back.height);
    }

    /** The boss is dead: the amber portal opens at the right end of the room, where the victory walk leaves, on the floor there (#605). */
    private void placeVictoryPortal() {
        float x = room().levelEnd.x;
        float floor = ground.floorBelow(x, RoomMap.VICTORY_PORTAL_WIDTH, player.position.y + player.hitbox.offsetY + player.hitbox.height);
        player.setVictoryFloor(floor);
        portal.placeLevelEnd(x, floor - VICTORY_PORTAL_HEIGHT, RoomMap.VICTORY_PORTAL_WIDTH, VICTORY_PORTAL_HEIGHT);
    }

    /** The portal of the current room, for tests: violet on a room exit, amber where the level ends (a boss level shows it only after the kill). */
    public PortalFx portal() { return portal; }
    public RoomRippleFx roomRipple() { return roomRipple; }
    public boolean heroLeft() { return heroLeft; }

    /** The hero reaches the exit: the ripple plays where he stands and he goes into the portal when the pause has half run (see {@link #updateRoomChange}). */
    public void beginLeaving() {
        decoyLeave = !atRoomExit() && atDecoy();
        if (game.playSounds()) { if (decoyLeave) game.playSound(DECOY_ENTER_SOUND); else if (inSideRoom()) game.playSound(DECOY_RETURN_SOUND); }
        roomRipple.leave(player.centerX(), player.centerY(), decoyLeave);
        leaving = true;
        heroLeft = false;
        leaveClock = 0;
    }

    /** The room change was cancelled (the healer meeting): the hero is back and the ripple ends. */
    public void cancelLeaving() { heroLeft = leaving = decoyLeave = false; leaveClock = 0; roomRipple.clear(); }

    /** Advances only the effects of a room change while the rest of the world is held: the portal and the ripple, and, in a leave, the moment the hero is gone. */
    public void updateRoomChange(float dt) {
        if (leaving) advanceLeaving(dt);
        portal.update(dt);
        decoyPortal.update(dt);
        returnPortal.update(dt);
        roomRipple.update(dt);
    }

    private void advanceLeaving(float dt) {
        leaveClock += dt;
        if (leaveClock >= RoomRippleFx.LEAVE_HOLD_SECONDS / 2f) heroLeft = true;
    }

    /** Queues {@code obj} to join {@link #objects} after the current update pass finishes. */
    public void queueSpawn(WorldObject obj) {
        pendingSpawns.add(obj);
    }

    /** The spark burst and ring of every pickup (#402); {@code Collectable}'s callback fires it, tests read it. */
    public PickupSparksFx pickupSparks() { return pickupSparks; }
    public Level(Assets assets, GameContext game, Player player, String levelName,
                 Supplier<Rectangle> visibleWorldRect) {
        this(assets, game, player, levelName, visibleWorldRect, RangedStock.full());
    }

    public Level(Assets assets, GameContext game, Player player, String levelName,
                 Supplier<Rectangle> visibleWorldRect, RangedStock rangedStock) {
        this(assets, game, player, levelName, visibleWorldRect, rangedStock, LevelPlan.load(assets, levelName));
    }

    /** As above over a plan already loaded: the level keeps this plan, so pass a copy if the plan is used again (#1119). */
    public Level(Assets assets, GameContext game, Player player, String levelName,
                 Supplier<Rectangle> visibleWorldRect, RangedStock rangedStock, LevelPlan plan) {
        this.rangedStock = rangedStock;
        roomStartAmmo = rangedStock.count();
        this.assets = assets;
        denPit = new DenPitView(assets);
        this.game = game;
        fx = new RoomFx(() -> !game.screenShakeDisabled(), visibleWorldRect);
        mechanisms = new MechanismCues(game, fx);
        magic = new LeverMagic(assets, ground, bogs, fx, mechanisms, TimeUtils.nanoTime());
        fairy = new FairyGuide(assets);
        ParticleTextures.prepare(); // the shared particle textures, once at load, never on the first frame that draws one (#483)
        fairy.setView(visibleWorldRect);
        fairy.setSolids(ground::solidWithin);
        fairy.setLit(magic::tends);
        this.visibleWorldRect = visibleWorldRect;
        this.player = player;
        this.name = levelName;
        this.plan = plan;
        parallax = new ParallaxRenderer(plan.world);
        roomLayout = plan.layout;
        rooms = plan.rooms;
        facts = new LevelFacts(plan);
        for (RoomMap room : rooms) checks.add(new RoomChecks(room, assets, game));
        for (RoomChecks room : checks) room.run(); // every room, at load: a broken one never waits for the hero to reach it
        for (RoomMap room : rooms) hints.add(new RoomHints(room));
        memory = new RoomMemory(rooms);
        spawner = new Spawner(this, assets, game, memory);
        enterMap();
        resetGatedExit();
        spawner.fill(checks.get(memory.room));
        magic.enter(objects);

        startLeaves();
        startWind();
        game.artifacts().requireForLevel(name, facts.ingredients);
        parseBackground(plan.world.prop("background", DEFAULT_BACKGROUND), background);

        placePlayerAt(room().room.entrance());
        placePortal();
    }

    /** The map whose fireflies fly now. */
    private TiledMapData firefliesOf;

    /** Turns to the current room's map: what lies behind it, its lethal strip and its own fireflies; a retry keeps the swarm as it flies. */
    private void enterMap() {
        parallax.enter(room());
        ground.enter(room());
        if (firefliesOf == map()) return;
        firefliesOf = map();
        ambience.clear();
        for (int i = 0, fireflies = map().propInt("fireflies", 0); i < fireflies; i++)
            ambience.add(Firefly.smallGlow(new Vector2(map().widthPx(), map().heightPx()), FIREFLY_LIGHT));
    }

    /** The flat colour behind the world as RGB in 0..1 (D92); the level's own array, read every frame, never modified. */
    public float[] backgroundRgb() { return background; }

    /**
     * Parses a Tiled colour property into {@code rgb}: {@code #RRGGBB}, or {@code #AARRGGBB} with alpha ff. Anything else
     * throws IllegalArgumentException: a mistyped colour must fail the load, never fall back to a default.
     */
    public static void parseBackground(String value, float[] rgb) {
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (hex.length() != HEX_RGB && hex.length() != HEX_ARGB) throw new IllegalArgumentException("background: expected #RRGGBB or #AARRGGBB, got '" + value + "'");
        long argb = 0;
        for (int i = 0; i < hex.length(); i++) { // digit by digit: Long.parseLong would accept a sign ("#-4a92b")
            int digit = Character.digit(hex.charAt(i), HEX_RADIX);
            if (digit < 0) throw new IllegalArgumentException("background: not a hex colour: '" + value + "'");
            argb = argb * HEX_RADIX + digit;
        }
        if (hex.length() == HEX_ARGB && (argb >>> (RGB * BITS_PER_CHANNEL)) != OPAQUE)
            throw new IllegalArgumentException("background: must be opaque (alpha ff), got '" + value + "'");
        for (int i = 0; i < RGB; i++) rgb[i] = ((argb >>> ((RGB - 1 - i) * BITS_PER_CHANNEL)) & BYTE) / (float) BYTE;
    }

    public boolean healerAhead() {
        if (decoyLeave || inSideRoom()) return false; // a side trip never goes to the next room, so no healer waits at it (D205)
        return facts.healerBeforeBoss && !fightCommitted && memory.room + 1 == facts.bossRoom;
    }

    /** Records one genuine pre-boss dialogue entry and reports whether it is a return visit. */
    public boolean beginPreBossHealerMeeting() {
        if (!healerAhead()) throw new IllegalStateException("No healer before this room");
        boolean returning = healerMet;
        healerMet = true;
        return returning;
    }

    /** Securing here is idempotent, including the second call when the return is chosen. */
    public void prepareHealer() {
        if (!healerAhead()) throw new IllegalStateException("No healer before this room");
        keepPickups();
        memory.secure(player);
        roomStartAmmo = rangedStock.count();
    }

    /** The healer's price in coins (D227). */
    public int coinPrice() { return facts.coinPrice; }
    /** The coins Edgard can pay with: all he holds, from every level of the Forest (D227). */
    public int coinsHeld() { return game.coinsCollected(); }
    /** The healer's price for his fireballs (D304); 0 where he sells none. */
    public int fireballPrice() { return facts.fireballPrice; }
    /** The level sells the elixir and Edgard's coins meet its price. */
    public boolean priceMet() { return facts.coinPrice > 0 && coinsHeld() >= facts.coinPrice; }
    /** The coins this level's map holds and how many of them are secured, for tests; the healer counts {@link #coinsHeld} (D227). */
    public int forestCoinTotal() { return facts.coins.size(); }
    /**
     * The level-end count (D274, #980): the pages and the coins of this map, its cave side rooms included, and how many are secured. Call it after
     * {@link #keepPickups}, as the salute does, so that what was picked up on the way to the checkpoint counts. Coins come from the secured pickups, so
     * coins paid to the healer still count as found. Allocates once: the salute takes it once, never per frame.
     */
    public LevelFinds finds() {
        return new LevelFinds(game.artifacts().pagesSecured(name, facts.pages), facts.pages.size(), forestCoinsSecured(), facts.coins.size());
    }
    public int forestCoinsSecured() {
        return (int) facts.coins.stream().filter(memory.kept::contains).count();
    }
    public boolean canBrew() {
        return !brewed && healerAhead() && priceMet()
            && !game.artifacts().requiredForLevel(name).isEmpty()
            && game.artifacts().requiredForLevel(name).stream()
                .allMatch(type -> game.artifacts().hasIngredient(type));
    }
    public boolean brewElixir() {
        if (!canBrew()) return false;
        if (!game.artifacts().consumeIngredients(name)) return false;
        game.spendCoins(facts.coinPrice);
        brewed = true;
        retryOffers.reset(); // the elixir is drunk: no counting, no offers (#763)
        return true;
    }
    /**
     * The fireballs are on offer (D304): the healer is ahead, sells them here, they are not bought yet (the capacity of four stands from the purchase
     * until the boss falls) and Edgard's coins meet their price. They need no ingredient, and the elixir's price is not reserved for it.
     */
    public boolean canBuyFireballs() {
        return !rangedStock.bonus() && healerAhead() && facts.fireballPrice > 0 && coinsHeld() >= facts.fireballPrice;
    }
    /** Pays for the fireballs: the capacity becomes four and the stock four, whatever it held (D304). False, and nothing changes, when {@link #canBuyFireballs} is not. */
    public boolean buyFireballs() {
        if (!canBuyFireballs()) return false;
        game.spendCoins(facts.fireballPrice);
        rangedStock.buyBonus();
        return true;
    }
    public void commitBossEncounter() {
        if (!healerAhead()) throw new IllegalStateException("No uncommitted boss encounter");
        prepareHealer();
        fightCommitted = true;
    }
    public void returnForCollection(Player nextPlayer) {
        if (!healerAhead()) throw new IllegalStateException("Collection return unavailable");
        prepareHealer();
        activateRoom(wayBackRoom(), nextPlayer, true);
    }

    /**
     * The healer's way back (#959): the last room of this level from which the elixir can still be gathered. Going back room by room from
     * the one before the boss, the first where every ingredient Edgard lacks lies from there on, untaken, and the coins that lie from there
     * on (untaken, a cave counting for the room that holds its portal) make up what the price still wants of the coins he holds. With nothing to
     * gather in this level it is the first room, as before. Level load and room change only: it allocates.
     */
    public int wayBackRoom() { return Math.max(0, wayBackWithinLevel()); }

    /**
     * {@link #wayBackRoom} without its fallback: -1 when no room of this level will do, because the coins that still lie here do not make up the
     * price (the way back then crosses into an earlier level, #959). With nothing lacking at all it is the healer's own room, where the elixir is
     * brewed at once (the first room in a level that sells no elixir).
     */
    public int wayBackWithinLevel() {
        Set<ItemType> lacking = EnumSet.noneOf(ItemType.class);
        for (ItemType type : game.artifacts().requiredForLevel(name)) if (!game.artifacts().hasIngredient(type)) lacking.add(type);
        int coinsWanted = Math.max(0, facts.coinPrice - coinsHeld());
        if (lacking.isEmpty() && coinsWanted == 0) return facts.ingredients.isEmpty() ? 0 : healerRoom(); // a level that sells nothing sends him to its start, as before
        return facts.lastRoomWith(lacking, coinsWanted, memory.kept);
    }

    /** The coins of this level not taken yet, those in caves too. */
    public int untakenCoins() { return (int) facts.coins.stream().filter(id -> !memory.kept.contains(id)).count(); }

    /** The room where the healer waits ({@link LevelFacts#healerRoom}). */
    public int healerRoom() { return facts.healerRoom(); }

    public String roomName(int room) { return roomLayout.rooms.get(room).id(); }

    /** The level holds the boss in the room the hero is in. */
    public boolean inBossRoom() { return memory.room == facts.bossRoom; }

    /** The silver thread pulls the hero to the healer's room (#959): this room's gains are secured as a way out of it secures them. */
    public void pullToHealer(Player nextPlayer) {
        keepPickups();
        memory.secure(player);
        activateRoom(healerRoom(), nextPlayer, true);
    }

    /** The coins taken so far in this level, secured or not: what a way out of it must remember. */
    public Set<RoomObject> keptCoins() {
        Set<RoomObject> out = new HashSet<>();
        for (RoomObject at : memory.kept) if (facts.coins.contains(at)) out.add(at);
        return out;
    }

    /** A visit to a level that was left before (#959): its coins are taken already, and the healer, if any, has been met. */
    public void seedEarlier(Set<RoomObject> coins, boolean healerWasMet) {
        for (RoomObject at : coins) if (facts.coins.contains(at)) memory.kept.add(at);
        healerMet |= healerWasMet;
    }

    /**
     * The healer's offer after repeated deaths in the boss fight, accepted (#763, D183): the fight lock is lifted and the hero
     * goes back like {@link #returnForCollection}, but every room's mutable world is rebuilt as authored
     * (platforms, traps, levers, doors, carried objects, surviving monsters), keeping only the loot already secured and the
     * monsters already killed. The boss and its room reset as on any retry. The death counter and the schedule start again.
     */
    public void returnAfterBossRetryOffer(Player nextPlayer) {
        if (!fightCommitted || boss == null) throw new IllegalStateException("No committed boss fight to leave");
        fightCommitted = false;
        retryOffers.reset();
        memory.forgetAllButTheDead();
        activateRoom(wayBackRoom(), nextPlayer, true); // the same rule as the healer's own way back (#959)
    }

    /** The room's exit is lever-gated or plain, and shut: every entry of a room starts here, so a death, a restart and a collection return close it again (#852, D206). Before the levers spawn. */
    private void resetGatedExit() {
        RoomLayout.Room room = room().room;
        gatedExitId = room.exit() != null && room.dormantExit() ? room.exitId() : -1;
        gatedExitKey = gatedExitId < 0 ? "" : "#" + gatedExitId;
        exitOpenClock = exitWait = -1;
    }

    /** Feedback belongs to a visible linked object, never to the invisible trigger rectangle. */
    public Entity mechanismFeedbackTarget(Trigger trigger) {
        if (trigger == null) return null;
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i) instanceof Lever lever && !lever.isRemoved() && lever.trigger == trigger) return lever;
        }
        Entity nearest = null;
        for (int i = 0; i < objects.size(); i++) {
            WorldObject object = objects.get(i);
            if (object instanceof Entity entity && object instanceof Actionable actionable
                && !object.isRemoved() && trigger.targetId.equals(actionable.getTargetId())) {
                nearest = nearerFeedbackTarget(trigger, nearest, entity);
            }
        }
        for (int i = 0; i < ground.escalators.size(); i++) {
            Escalator escalator = ground.escalators.get(i);
            if (!escalator.isRemoved() && trigger.targetId.equals(escalator.getTargetId()))
                nearest = nearerFeedbackTarget(trigger, nearest, escalator);
        }
        return nearest;
    }

    /**
     * Adds the visible mechanisms {@code trigger} drives to {@code out}, each once (identity), so the player can see what a
     * lever will affect (D82: the fairy guide's passive glow). Index loops, no allocation: it runs every frame a lever is selected.
     */
    public void linkedMechanismsInto(Trigger trigger, Array<Entity> out) {
        if (trigger == null) return;
        for (int i = 0; i < objects.size(); i++) {
            WorldObject object = objects.get(i);
            if (object instanceof Entity entity && object instanceof Actionable actionable && !object.isRemoved()
                && trigger.targetId.equals(actionable.getTargetId()) && !out.contains(entity, true)) out.add(entity);
        }
        for (int i = 0; i < ground.escalators.size(); i++) {
            Escalator escalator = ground.escalators.get(i);
            if (!escalator.isRemoved() && trigger.targetId.equals(escalator.getTargetId()) && !out.contains(escalator, true))
                out.add(escalator);
        }
    }

    private static Entity nearerFeedbackTarget(Trigger trigger, Entity current, Entity candidate) {
        if (current == null) return candidate;
        float distance = Vector2.dst2(trigger.centerX(), trigger.centerY(), candidate.centerX(), candidate.centerY());
        float currentDistance = Vector2.dst2(trigger.centerX(), trigger.centerY(), current.centerX(), current.centerY());
        if (distance < currentDistance || (distance == currentDistance &&
            (candidate.getX() < current.getX() || (candidate.getX() == current.getX() && candidate.getY() < current.getY()))))
            return candidate;
        return current;
    }

    /**
     * A thrown carryable touching a {@code throwActivated} trigger operates it once per throw (D39).
     * Returns true when it did, which ends the throw's lever check.
     */
    public boolean throwHitsLever(Carryable thrown) {
        Rectangle bounds = thrown.bounds();
        for (int i = 0; i < triggers.size(); i++) {
            Trigger trigger = triggers.get(i);
            if (!trigger.throwActivated || trigger.isRemoved() || trigger.spent()) continue;
            float reach = trigger.throwReach;
            if (!CollisionUtils.aabb(bounds.x, bounds.y, bounds.width, bounds.height, trigger.getX() - reach, trigger.getY(),
                trigger.getWidth() + 2 * reach, trigger.getHeight())) continue;
            activateTrigger(trigger);
            return true;
        }
        return false;
    }

    /** True the first time {@code actionable} is seen in this pull (identity, like the HashSet it replaces). */
    private static boolean markActivated(Array<Actionable> activated, Actionable actionable) {
        if (activated.contains(actionable, true)) return false;
        activated.add(actionable);
        return true;
    }

    /** The lever turns now, and what it moves sets off when the light of the pull has reached it (D332). */
    public void activateTrigger(Trigger trigger) {
        if (drivesExit(trigger)) { callGatedExit(trigger); return; } // #852: the lever of a dormant exit drives no mechanism
        Array<Entity> linked = fairy.beginChanged(); // D87: the fairy points at what this pull changes out of sight
        linkedMechanismsInto(trigger, linked);
        float seconds = LeverMagic.secondsFor(trigger, linked);
        if (trigger.flower) openFlower(trigger);
        Array<Actionable> activated = activatedScratch;
        activated.clear();
        for (int i = 0; i < objects.size(); i++)
            if (objects.get(i) instanceof Actionable actionable) perform(trigger, actionable, seconds);
        for (int i = 0; i < ground.collisionBlocks.size(); i++)
            if (ground.collisionBlocks.get(i) instanceof Actionable actionable) perform(trigger, actionable, seconds);
        for (int i = 0; i < ground.escalators.size(); i++) perform(trigger, ground.escalators.get(i), seconds);
        activated.clear();
    }

    /** The fairy goes into the bud; the light sets out when she is there. */
    private void openFlower(Trigger trigger) {
        if (mechanismFeedbackTarget(trigger) instanceof FernFlower flower) fairy.enter(flower.centerX(), flower.heartY());
        mechanisms.flowerLit();
    }

    private void perform(Trigger trigger, Actionable actionable, float seconds) {
        if (!trigger.targetId.equals(actionable.getTargetId()) || !markActivated(activatedScratch, actionable)) return;
        if (actionable instanceof LeverDriven driven) magic.call(trigger, driven, seconds);
        else actionable.performAction();
    }

    /**
     * The forest boss lifts its platforms (#699, D174): each starts to rise, and the move is seen and heard
     * (#239): the screen shakes for the move time, grit falls from the room top over the whole arena, the rumble loops for
     * exactly the move and the falling grit plays. The shake obeys the Screen shake option; grit and sounds do not.
     */
    public void raiseBossLifts() { moveBossLifts(true); }

    /** The platforms come down again, with the same effects; nothing happens when none is up. */
    public void lowerBossLifts() { moveBossLifts(false); }

    private void moveBossLifts(boolean up) {
        boolean moved = false;
        for (int i = 0; i < bossLifts.size(); i++) moved |= up ? bossLifts.get(i).raise() : bossLifts.get(i).lower();
        if (moved) bossLiftMove();
    }

    /** True when the room has boss lifts and every one lies at rest. */
    public boolean bossLiftsAtRest() {
        if (bossLifts.isEmpty()) return false;
        for (int i = 0; i < bossLifts.size(); i++) if (!bossLifts.get(i).isAtRest()) return false;
        return true;
    }

    /** True when the room has boss lifts and every one stands at its full height. */
    public boolean bossLiftsFullyRaised() {
        if (bossLifts.isEmpty()) return false;
        for (int i = 0; i < bossLifts.size(); i++) if (!bossLifts.get(i).isFullyRaised()) return false;
        return true;
    }

    /** The boss lifts of the room, for tests. */
    public List<BossLift> bossLifts() { return bossLiftsView; }

    private void bossLiftMove() {
        Rectangle room = ground.bounds();
        fx.environment.shake().start(ScreenShake.LEVER_AMPLITUDE_PX, BossLift.MOVE_SECONDS);
        fx.environment.ceilingGrit(room.x + room.width / 2f, room.width - 2 * EnvironmentFx.GRIT_EXTRA_SPREAD_PX, room.y, EnvironmentFx.GRIT_CAPACITY);
        if (game.playSounds()) {
            game.loopSound(WALL_RUMBLE_SOUND);
            rumbling = true;
            rumbleSeconds = BossLift.MOVE_SECONDS;
            game.playSound(GRIT_FALL_SOUND);
        }
    }

    /**
     * The most recently spawned coin ripple still running, or null. Like Dart and Rust, only
     * one is drawn at a time, so a second coin collected mid-ripple takes over from the first.
     */
    public RippleEffect activeRipple() {
        if (pieceRippling && !pieceRipple.isRemoved()) return pieceRipple;
        RippleEffect change = roomRipple.distortion();
        if (change != null) return change;
        for (int i = objects.size() - 1; i >= 0; i--) {
            if (objects.get(i) instanceof RippleEffect ripple && !ripple.isRemoved()) return ripple;
        }
        return null;
    }

    @Override
    public void update(float dt) {
        spawner.nextFrame();
        fx.environment.update(dt);
        if (rumbling && (rumbleSeconds -= dt) <= 0) stopRumble();
        if (victory) {
            if (player.victoryPausePressed()) { game.togglePause(); return; }
            dt = Math.min(dt, .05f);
            updateWorld(dt);
            finishUpdate(dt);
            updateVictoryExit(dt);
            return;
        }
        updateWorld(dt);
        player.update(dt);
        stepNewFireballs(dt);
        stepNewThrows(dt);
        killOnLethalHazards();
        for (int i = 0; i < objects.size(); i++) if (objects.get(i) instanceof Carryable c) c.followHolder();
        if (boss != null) boss.resolveCombat();
        if (!denDrop && fallsIntoDen(player.hitboxBoundsInto(denBodyScratch))) denDrop = true; // last, so a lethal touch of this frame stands (a hit hero is no drop)

        finishUpdate(dt);
    }

    private void updateVictoryExit(float dt) {
        if (completionSent) return;
        if (leaving) {
            advanceLeaving(dt);
            if (leaveClock >= RoomRippleFx.LEAVE_HOLD_SECONDS) {
                completionSent = true;
                keepPickups();
                game.loadNextLevel();
            }
            return;
        }
        player.settleVictory(dt);
        if (!boss.deathFinished()) return;
        if (piece == null) placePiece();
        if (!pieceTaken) {
            if (piece.ready()) approachPiece(dt);
            return;
        }
        if (pieceRippling) { player.standInVictory(dt); return; } // he waits for the whole wave (#1167)
        if (player.advanceVictoryWalk(dt, portal.centreX())) {
            beginLeaving();
            if (game.playSounds()) game.playSound("disappear");
        }
    }

    /** Stop short of the piece, stand facing it, then step up and take it (#1167). */
    private void approachPiece(float dt) {
        if (!pieceStopped) {
            if (player.advanceVictoryWalk(dt, pieceStopX)) {
                pieceStopped = true;
                player.faceInVictory(piece.centerX());
            }
            return;
        }
        if ((pieceStand += dt) <= PIECE_STOP_SECONDS) { player.standInVictory(dt); return; }
        if (player.advanceVictoryWalk(dt * PIECE_STEP_PACE, piece.centerX())) takePiece();
    }

    /** The guardian is gone: a piece of the tablet appears on the floor where it stood (#994). */
    private void placePiece() {
        Rectangle body = boss.hitboxBoundsInto(pieceScratch);
        float x = body.x + body.width / 2f;
        piece = new TabletPiece(assets, x, ground.floorBelow(x - TabletPiece.SIZE / 2f, TabletPiece.SIZE, body.y + body.height));
        objects.add(piece);
        pieceStopX = stopBeside(x);
        pieceStopped = false;
        pieceStand = 0;
    }

    /** Where the hero stops before the piece at {@code x}: on his own side of it, or on the other when that one is past the room's wall. */
    private float stopBeside(float x) {
        Rectangle hero = player.hitboxBoundsInto(pieceScratch);
        float side = hero.x + hero.width / 2f > x ? PIECE_STOP_DISTANCE : -PIECE_STOP_DISTANCE;
        Rectangle room = ground.bounds();
        boolean past = x + side < room.x + PIECE_STOP_DISTANCE || x + side > room.x + room.width - PIECE_STOP_DISTANCE;
        return past ? x - side : x + side;
    }

    /** The hero stands on the piece: it is gone and its wave runs over the screen, centred on it, with its sound and nothing else (#994, #136). */
    private void takePiece() {
        pieceTaken = true;
        piece.removeFromParent();
        pieceRipple.restart(piece.centerX(), piece.centerY());
        pieceRippling = true;
        if (game.playSounds()) game.playSound(PIECE_SOUND);
    }

    /** The piece of the tablet in the victory scene, for tests: null before the guardian is gone, and its place after it is taken. */
    public TabletPiece tabletPiece() { return piece; }
    public boolean tabletPieceTaken() { return pieceTaken; }

    /**
     * A fireball cast this frame flies its first step now, on the frame it was cast (#503), as the sword resolves on its own
     * frame: a monster's bite pending from this frame (D102) then meets the ball before the bite lands, so the hit wins the tie.
     * It joins the object list at the end of the frame and first updates, as its second step, on the next.
     */
    private void stepNewFireballs(float dt) {
        for (int i = 0; i < pendingSpawns.size(); i++) if (pendingSpawns.get(i) instanceof Fireball ball) ball.update(dt);
    }

    /**
     * A stone or torch thrown this frame flies its first step now (#505), as a fireball does: a bite or a gob pending from this
     * frame (D102, D106) then meets it before it lands, so the hit wins the tie. It is already in the object list and updated
     * this frame as held, so only its release frame is stepped here; the next frame's update is its second step.
     */
    private void stepNewThrows(float dt) {
        for (int i = 0; i < objects.size(); i++) if (objects.get(i) instanceof Carryable c) c.stepIfJustThrown(dt);
    }

    /** Rhythmic traps (D46) kill by the hero's body box, exactly like the bomb blast: Player.die holds the only guards. */
    private void killOnLethalHazards() {
        Rectangle body = player.hitboxBoundsInto(lethalBodyScratch);
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i) instanceof LethalHazard hazard && hazard.lethalTo(body)) {
                boolean alive = !player.isGotHit();
                player.collidedWithActor(false);
                if (hazard == chase && alive && player.isGotHit()) chase.caught(); // D252: it stops where it caught him
                return;
            }
        }
    }

    /** The world keeps moving during victory; only the hero uses a protected scripted walk. */
    private void updateWorld(float dt) {
        if (VisualFx.enabled) for (int i = 0; i < ambience.size(); i++) ambience.get(i).update(dt);
        fx.update(dt);
        pickupSparks.update(dt);
        mechanisms.update(dt);
        magic.update(dt);
        portal.update(dt);
        if (exitWait >= 0) { if ((exitWait -= dt) <= 0) openGatedExit(); }
        else if (exitOpenClock >= 0 && exitOpenClock < PortalFx.GROW_SECONDS) exitOpenClock += dt;
        decoyPortal.update(dt);
        if (sideReturn.due() && returnPortal.dormant()) openReturnPortal(); // #872: after the rebuild, in the hero's sight
        if (returnClock >= 0 && returnClock < PortalFx.GROW_SECONDS) returnClock += dt;
        returnPortal.update(dt);
        roomRipple.update(dt);
        if (pieceRippling) { pieceRipple.update(dt); pieceRippling = !pieceRipple.isRemoved(); }
        if (VisualFx.enabled) leafFx.update(dt);
        if (rain.count() > 0) updateRain(dt);
        if (windy) updateWind(dt);
        for (int i = 0; i < ground.escalators.size(); i++) ground.escalators.get(i).update(dt);
        for (int i = 0; i < ground.fallingPlatforms.size(); i++) ground.fallingPlatforms.get(i).update(dt);
        for (int i = 0; i < bogs.size(); i++) bogs.get(i).update(dt);
        waterStir.update(player, dt);
        updateDecor(dt);
        for (int i = 0; i < vines.size(); i++) vines.get(i).update(dt);
        for (int i = 0; i < objects.size(); i++) objects.get(i).update(dt);
    }

    /** The hero brushing past scenery (#239): reads the hero's box and heading, changes nothing in gameplay. */
    private void updateDecor(float dt) {
        boolean hero = !player.isRemoved();
        if (hero) player.hitboxBoundsInto(heroBodyScratch);
        for (int i = 0; i < decor.size(); i++) {
            Decor d = decor.get(i);
            if (hero) d.notice(heroBodyScratch, player.velocity.x);
            // D119: a bush and a flower sway for every actor moving through them (monsters, the boss), not only the hero.
            if (d.brushes()) for (int o = 0; o < objects.size(); o++)
                if (objects.get(o) instanceof Enemy<?> e && !e.isDefeated() && !e.isRemoved()) d.noticeMonster(e.hitboxBoundsInto(actorBodyScratch), e.velocity.x);
            d.update(dt);
            float way = d.takeDown();
            if (way != 0) fx.environment.cattailDown(d.centerX(), d.getY(), way);
        }
    }

    /**
     * Ends every path that advances the world. The fairy guide is updated here, once, after the hero has moved, so she
     * moves exactly when the world does and her selection is the one the label and the hero's next action see (D82).
     * The one early return, the victory pause, opens the pause menu before the world steps: she holds with it on purpose.
     */
    private void finishUpdate(float dt) {
        ground.sweep();
        objects.removeIf(WorldObject::isRemoved);

        if (!pendingSpawns.isEmpty()) {
            for (int i = 0; i < pendingSpawns.size(); i++) if (!pendingSpawns.get(i).isRemoved()) objects.add(pendingSpawns.get(i)); // a ball spent on its cast frame (#503) never joins
            pendingSpawns.clear();
        }
        fairy.update(dt, player);
        parallax.update(dt); // the clouds drift with the world's time, not the camera's
    }

    /**
     * Draws only the tiles overlapping {@code visibleWorldRect} (with a
     * 1-tile margin), instead of every tile in the map regardless of the
     * camera. For forest-1 (180x23 = 4140 tiles) that's the difference
     * between ~4140 draw calls a frame and the ~40x23 actually on screen.
     */
    public void renderBackground(Batch batch, Rectangle visibleWorldRect) {
        TiledMapData map = map();
        int colStart = Math.max(0, (int) Math.floor(visibleWorldRect.x / map.tileWidth) - 1);
        int colEnd = Math.min(map.widthTiles - 1, (int) Math.ceil((visibleWorldRect.x + visibleWorldRect.width) / map.tileWidth) + 1);
        int rowStart = Math.max(0, (int) Math.floor(visibleWorldRect.y / map.tileHeight) - 1);
        int rowEnd = Math.min(map.heightTiles - 1, (int) Math.ceil((visibleWorldRect.y + visibleWorldRect.height) / map.tileHeight) + 1);

        for (int r = rowStart; r <= rowEnd; r++) {
            for (int c = colStart; c <= colEnd; c++) {
                int gid = map.backgroundGrid[r][c];
                var region = map.tile(gid);
                if (region != null) {
                    batch.draw(region, c * map.tileWidth, r * map.tileHeight, map.tileWidth, map.tileHeight);
                }
            }
        }
    }

    public void render(Batch batch, Rectangle visibleWorldRect) {
        if (!parallax.isEmpty()) parallax.renderBack(batch, visibleWorldRect, ParallaxRenderer.originY(ground.bounds(), visibleWorldRect.height), glintOverlay,
            room().room.cave());
        // D122: a trunk is drawn behind the play tiles, so a tree whose branch hangs under a ledge passes behind that ledge.
        for (int i = 0; i < decor.size(); i++) if (decor.get(i).behindTiles()) decor.get(i).render(batch);
        renderBackground(batch, visibleWorldRect);
        magic.renderGround(batch, map(), visibleWorldRect);
        for (int i = 0; i < decor.size(); i++) if (!decor.get(i).behindTiles() && !decor.get(i).floats()) decor.get(i).render(batch);
        glints.render(batch, CrownGlintFx.CROWN, 0, 0); // on the crowns, under every object, trap and the hero (#593)
        for (int i = 0; i < vines.size(); i++) vines.get(i).render(batch);
        magic.renderBehind(batch); // the light round a thing on its way (D332)
        fairy.renderBehind(batch); // the target glows: light behind the objects, the objects stay crisp (D82)
        portal.render(batch); // behind every object and the hero: it marks the exit and never covers anything (#552)
        decoyPortal.render(batch); // the side-room portal (D205): the same, in red with its halo
        denPit.render(batch); // a den's pit (#995): always drawn, so it is seen before it is jumped
        returnPortal.render(batch); // the side room's way back (#872): the violet portal of D123, grown from its centre
        for (int i = 0; i < staticPlatforms.size(); i++) staticPlatforms.get(i).render(batch);
        for (int i = 0; i < ground.escalators.size(); i++) ground.escalators.get(i).render(batch);
        for (int i = 0; i < ground.fallingPlatforms.size(); i++) ground.fallingPlatforms.get(i).render(batch);
        for (int i = 0; i < objects.size(); i++) objects.get(i).render(batch);
        magic.renderFront(batch);
        fx.render(batch);
        fx.environment.render(batch);
        leafFx.render(batch);
        rain.render(batch);
        if (chase != null) chase.renderWall(batch, visibleWorldRect); // D252: over the room and its monsters, under the hero
        // Fireflies are small lights: added onto the scene like the menu's, then the normal blend is restored.
        // Rooms without fireflies skip the switch, which would otherwise flush the batch twice a frame.
        if (!ambience.isEmpty()) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            for (int i = 0; i < ambience.size(); i++) ambience.get(i).render(batch);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        renderHero(batch);
        for (int i = 0; i < bogs.size(); i++) bogs.get(i).render(batch); // over the hero: what sinks goes out of sight
        if (!bogs.isEmpty()) {
            for (int i = 0; i < ground.escalators.size(); i++) if (ground.escalators.get(i) instanceof SunkenLog log) log.renderOverWater(batch);
            magic.renderWater(batch, visibleWorldRect);
        }
        for (int i = 0; i < decor.size(); i++) if (decor.get(i).floats()) decor.get(i).render(batch); // on that surface (D344)
        roomRipple.render(batch);
        pickupSparks.render(batch); // over the hero: the item is at his hand when he takes it, and behind him the burst stays hidden until it leaves his outline
        fairy.renderFront(batch);
        if (!parallax.isEmpty()) parallax.renderFront(batch, visibleWorldRect, ParallaxRenderer.originY(ground.bounds(), visibleWorldRect.height));
        rain.renderFront(batch);
    }

    /** The hero alone, with what he holds, as {@link #render} draws him; nothing while he is out of sight. The pause marks him with it (D326). */
    public void renderHero(Batch batch) {
        if (!player.isRemoved() && !heroLeft && !roomRipple.heroUnseen()) player.render(batch);
    }

    private final Rectangle debugBodyScratch = new Rectangle();
    private final ZonePainter zonePainter = new ZonePainter();

    /**
     * F1 debug gizmos: collision blocks in green, ladders in blue, the lethal strip in orange, actor hitboxes in red, what the hero throws in white;
     * over them everything that kills (#1290), magenta where it kills now and yellow where it will ({@link LethalZones}).
     */
    public void renderDebug(ShapeRenderer sr) {
        sr.setColor(0.2f, 0.9f, 0.4f, 1f);
        for (CollisionBlock block : ground.collisionBlocks) {
            if (block.isActive()) {
                sr.rect(block.getX(), block.getY(), block.getWidth(), block.getHeight());
            }
        }
        for (Escalator e : ground.escalators) {
            sr.rect(e.getX(), e.getY(), e.getWidth(), e.getHeight());
        }

        sr.setColor(com.badlogic.gdx.graphics.Color.SKY);
        for (Ladder ladder : ground.ladders) sr.rect(ladder.getX(), ladder.getY(), ladder.getWidth(), ladder.getHeight());

        sr.setColor(1f, 0.55f, 0.1f, 1f);
        sr.rect(ground.deadline.x, ground.deadline.y, ground.deadline.width, ground.deadline.height);

        sr.setColor(0.9f, 0.3f, 0.3f, 1f);
        drawHitbox(sr, player);
        for (WorldObject o : objects) {
            if (o instanceof Remains body && body.isRemains()) {
                // A body (D101) is reached by its own box, not by the one it stood in.
                Rectangle r = body.remainsInto(debugBodyScratch);
                sr.rect(r.x, r.y, r.width, r.height);
            } else if (o instanceof Actor<?> actor) {
                drawHitbox(sr, actor);
            }
        }

        sr.setColor(Color.WHITE);
        for (WorldObject o : objects)
            if (o instanceof Fireball || o instanceof Carryable) sr.rect(((Entity) o).getX(), ((Entity) o).getY(), ((Entity) o).getWidth(), ((Entity) o).getHeight());

        zonePainter.sr = sr;
        showLethalZones(zonePainter);
    }

    /** Everything in the room that kills, now or later, with its places; the fall out of the room and the water are the ground's. */
    void showLethalZones(LethalZones.Zones out) {
        for (int i = 0; i < objects.size(); i++) if (objects.get(i) instanceof LethalZones lethal) lethal.lethalZones(out);
    }

    private static void drawHitbox(ShapeRenderer sr, Actor<?> actor) {
        Hitbox hb = actor.hitbox;
        Rectangle b = actor.hitboxBounds();
        if (hb.radius > 0) {
            sr.circle(b.x + b.width / 2f, b.y + b.height / 2f, hb.radius);
        } else if (hb.width > 0 && hb.height > 0) {
            sr.rect(b.x, b.y, b.width, b.height);
        }
    }
}
