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
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.RoomSave;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.effects.BeetleFx;
import com.jlogicsoftware.kimeria.effects.BossFx;
import com.jlogicsoftware.kimeria.effects.RemainsFx;
import com.jlogicsoftware.kimeria.effects.ParticleTextures;
import com.jlogicsoftware.kimeria.effects.MagpieFx;
import com.jlogicsoftware.kimeria.effects.SnailFx;
import com.jlogicsoftware.kimeria.effects.HedgehogFx;
import com.jlogicsoftware.kimeria.effects.OwlFx;
import com.jlogicsoftware.kimeria.effects.WolfFx;
import com.jlogicsoftware.kimeria.effects.SpiderFx;
import com.jlogicsoftware.kimeria.effects.EnvironmentFx;
import com.jlogicsoftware.kimeria.effects.FireballFx;
import com.jlogicsoftware.kimeria.effects.PickupSparksFx;
import com.jlogicsoftware.kimeria.effects.PortalFx;
import com.jlogicsoftware.kimeria.effects.RoomRippleFx;
import com.jlogicsoftware.kimeria.effects.KimeriaBloodSystem;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.effects.Firefly;
import com.jlogicsoftware.kimeria.effects.CrownGlintFx;
import com.jlogicsoftware.kimeria.effects.LeafFx;
import com.jlogicsoftware.kimeria.effects.RippleEffect;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.effects.VisualFx;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.ui.FairyGuide;
import com.jlogicsoftware.kimeria.ui.KeyCoach;
import com.jlogicsoftware.kimeria.ui.TouchCoach;
import com.jlogicsoftware.kimeria.physics.CollisionUtils;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.entity.environment.Checkpoint;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.items.Actionable;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.FallingBranch;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.OwlBough;
import com.jlogicsoftware.kimeria.entity.objects.LethalHazard;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.MagpieBough;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.HoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.ThornVine;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.objects.HangingVine;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.objects.StaticPlatform;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.function.Supplier;

/**
 * Port of Dart's {@code Level}: loads a .tmx, spawns everything from its
 * "SpawnPoints"/"Collisions" object layers, and owns the per-frame update
 * and render passes for the whole scene.
 */
public class Level implements WorldObject {
    private static final float CARRYABLE_SUPPORT_OVERLAP = 0.1f;
    private static final float CARRYABLE_SEARCH_STEP = 1f;
    public final String name;
    public final TiledMapData map;
    /** The scenery layers behind the play layer and the room's foreground in front of the world (#236); empty for a map without them. */
    private final ParallaxRenderer parallax;
    public Player player;
    public final RangedStock rangedStock;
    private int roomStartAmmo;

    public com.badlogic.gdx.graphics.g2d.TextureRegion objectSprite(SpriteSheets.Sheet sheet) {
        return sheet.frame(assets);
    }

    public final List<CollisionBlock> collisionBlocks = new ArrayList<>();
    public final List<Escalator> escalators = new ArrayList<>();
    /** The forest boss's lifted platforms (#699, D174), also in {@link #escalators} so they carry riders. */
    private final List<BossLift> bossLifts = new ArrayList<>();
    private final List<BossLift> bossLiftsView = java.util.Collections.unmodifiableList(bossLifts);
    public final List<Trigger> triggers = new ArrayList<>();
    public final List<Ladder> ladders = new ArrayList<>();
    public final List<FallingPlatform> fallingPlatforms = new ArrayList<>();
    /** Map-authored lethal volumes that bound play space across room ownership. */
    private final List<Rectangle> deadlines = new ArrayList<>();
    private final List<StaticPlatform> staticPlatforms = new ArrayList<>();
    /** The static one-way platforms of the current room as drawn (their colliders are in {@link #collisionBlocks}). */
    public List<StaticPlatform> staticPlatforms() { return java.util.Collections.unmodifiableList(staticPlatforms); }
    /** Everything else: enemies, collectables, bombs, checkpoints, torches, fireflies. */
    public final List<WorldObject> objects = new ArrayList<>();
    /** Cosmetic scenery (#239): drawn right after the background, behind platforms, objects and the hero; no collision. */
    public final List<Decor> decor = new ArrayList<>();
    /** Scenery vines (#239 step 5): drawn with {@link #decor}, swaying when a falling stone lands within reach. */
    public final List<HangingVine> vines = new ArrayList<>();
    private final Rectangle heroBodyScratch = new Rectangle(), actorBodyScratch = new Rectangle(), hintBodyScratch = new Rectangle(), lethalBodyScratch = new Rectangle(),
        exitBodyScratch = new Rectangle(), trapHeroScratch = new Rectangle();
    /** The targets one lever pull has already performed, so a target listed twice acts once (reused, never allocated per pull). */
    private static final int ACTIVATED_CAPACITY = 8;
    private final Array<Actionable> activatedScratch = new Array<>(false, ACTIVATED_CAPACITY);
    /** A hive's frame and band column, tested against the camera view for its sounds (D90, `hiveInView`); reused, never allocated per frame. */
    private final Rectangle hiveViewScratch = new Rectangle();
    /** A fissure's frame and column, tested against the camera view for its sounds (D91); reused, never allocated per frame. */
    private final Rectangle fissureViewScratch = new Rectangle();
    /** Each ember fissure as checked at load, by object id: a spawn builds from it instead of parsing and checking again (D91). */
    private final Map<Integer, EmberFissure> checkedFissures = new HashMap<>();
    /** The deadfalls' sounds and bark chips (D88, D75): one listener for every deadfall, built once. */
    private final DeadfallTrap.Listener deadfallListener = new DeadfallTrap.Listener() {
        @Override public void tripped(DeadfallTrap trap) { if (game.playSounds()) game.playSound(DEADFALL_CREAK_SOUND); }
        @Override public void caught(DeadfallTrap trap) {
            fx.barkChips(trap.snagX(), trap.snagY());
            if (game.playSounds()) game.playSound(DEADFALL_KNOCK_SOUND);
        }
    };
    /** The rolling trunks' sounds and shake (#951, D221, D93): one listener for every trunk; each beat is heard only while the trunk is in the camera's view. */
    private final RollingTrunk.Listener trunkListener = new RollingTrunk.Listener() {
        @Override public void warned(RollingTrunk trunk) { trunkSound(trunk, DEADFALL_CREAK_SOUND); }
        @Override public void released(RollingTrunk trunk) { trunkSound(trunk, PLATFORM_CRACK_SOUND); }
        @Override public void rumbled(RollingTrunk trunk) { trunkSound(trunk, TRUNK_RUMBLE_SOUND); }
        @Override public void broke(RollingTrunk trunk) {
            if (!trunkInView(trunk)) return;
            fx.shake().start(ScreenShake.TRUNK_AMPLITUDE_PX, ScreenShake.TRUNK_SECONDS);
            if (game.playSounds()) game.playSound(TRUNK_BREAK_SOUND);
        }
    };
    /** The hero's body for the honey fungi's zone test (D63): one box refilled on every ask, so no frame allocates. */
    private final Rectangle fungusHeroScratch = new Rectangle();
    /**
     * Objects spawned mid-frame (a coin's pickup ripple, a bomb's explosion,
     * ...) land here instead of straight into {@link #objects}: they're
     * typically spawned from inside {@code Player}'s own iteration over
     * {@code objects} (checking overlaps), and adding to a list while
     * iterating it throws {@code ConcurrentModificationException}. Drained
     * into {@code objects} once per frame, after that iteration is over.
     */
    private final List<WorldObject> pendingSpawns = new ArrayList<>();
    /**
     * Capacity of {@link #blood}: the boss cannot be hit again for HURT + WARNING (1.35 s), longer than a drop lives (.9 s),
     * so at most one burst of 48 drops is alive; twice that is the headroom (KimeriaBloodSystemCapacityTest measures the peak).
     */
    public static final int BLOOD_CAPACITY = 96;
    /** The map's {@code background} when it sets none (D92): only test maps fall back here; every shipped map sets it (ShippedBackgroundTest, check_contrast.py). */
    public static final String DEFAULT_BACKGROUND = "#4a92b8";
    /** Forest firefly light: the menu backdrop's lime (#472). Not a reserved hue (aqua, warm white, fire orange). */
    private static final Color FIREFLY_LIGHT = Color.valueOf("b8f23a");
    private static final int RGB = 3, HEX_RGB = 6, HEX_ARGB = 8, OPAQUE = 0xff, BYTE = 0xff, BITS_PER_CHANNEL = 8, HEX_RADIX = 16;
    private static final long BLOOD_SEED_MIX = 0x9E3779B97F4A7C15L;
    private static final long FX_SEED_MIX = 0xC2B2AE3D27D4EB4FL;
    /** All blood of the level: no object is queued per hit. Cleared with the room. */
    private final KimeriaBloodSystem blood = new KimeriaBloodSystem(BLOOD_CAPACITY, TimeUtils.nanoTime() ^ BLOOD_SEED_MIX);
    private static final long FIREBALL_FX_SEED_MIX = 0x94D049BB133111EBL;
    /** The fireballs' trails and hits (#397): one for the level, like the blood. Cleared with the room. */
    private final FireballFx fireballFx = new FireballFx(TimeUtils.nanoTime() ^ FIREBALL_FX_SEED_MIX);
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
    private static final String PORTAL_OPEN_SOUND = "portal_open";
    private final RoomRippleFx roomRipple = new RoomRippleFx();
    /** The side-room portal of the current room (D205, #854, #871), red with a red halo: cosmetic, drawn at rest from the room's first frame, behind every object like {@link #portal}. */
    private final PortalFx decoyPortal = new PortalFx();
    /** The leave in progress goes through the room's decoy and not its exit (D205). */
    private boolean decoyLeave;
    /**
     * The way back of a side room (#872): deaths in a row in this stay, and after {@link SideRoomReturn#DEATHS} of them a second violet portal that grows at the left of the room.
     * {@code returnPortal} is cosmetic like {@link #portal}; the leave reads {@code returnRect} and {@code returnClock} (seconds since it began to grow, -1 before; live when it
     * is {@link PortalFx#GROW_SECONDS}, as a lever-gated exit, D206), and nothing reads the portal for it (D123). Run state of the level, never saved.
     */
    private final PortalFx returnPortal = new PortalFx();
    private final SideRoomReturn sideReturn = new SideRoomReturn();
    private Rectangle returnRect;
    private float returnClock = -1;
    /**
     * The side trip (D205): while the hero is in a side room, the long room he left, what a retry would not undo there (a snapshot taken as he went in), the pickups
     * and ammunition he held, kept apart from the room's own secured visit so that a death in the long room afterwards still resets it as D3 says. All of this is made at a
     * room change, never per frame.
     */
    private static final String DECOY_ENTER_SOUND = "decoy_enter", DECOY_RETURN_SOUND = "decoy_return";
    private int tripLongRoom = -1, tripLongStartAmmo, tripSideEntryAmmo;
    private Visit tripVisit;
    private final Set<Integer> tripPending = new HashSet<>(), tripDefeated = new HashSet<>();
    /** True while the long room is rebuilt from the trip's snapshot: its provisional pickups are kept, not rolled back. */
    private boolean restoringTrip;
    /**
     * A room change that {@link #beginLeaving} started is under way, and how long it has run; only that sets {@link #heroLeft}, so the fade-in of the
     * next room, a boss fight's fade and the debug fade, which never begin a leave, cannot hide the hero.
     */
    private boolean leaving;
    private float leaveClock;
    /** True from the middle of the leaving pause until the next room starts: the hero has gone into the portal (drawing only). */
    private boolean heroLeft;
    private static final long BOSS_FX_SEED_MIX = 0x3C79AC492BA7B653L;
    private static final long BEETLE_FX_SEED_MIX = 0xBF58476D1CE4E5B9L;
    /** The beetles' wind-up specks, bursts and deaths (#327, D100): one for the level, like the blood. Cleared with the room. */
    private final BossFx bossFx = new BossFx(TimeUtils.nanoTime() ^ BOSS_FX_SEED_MIX);
    private final BeetleFx beetleFx = new BeetleFx(TimeUtils.nanoTime() ^ BEETLE_FX_SEED_MIX);
    private static final long SPIDER_FX_SEED_MIX = 0x94D049BB133111EBL, REMAINS_FX_SEED_MIX = 0x2545F4914F6CDD1DL;
    /** Objects that move or hang, which a spider's thread must not pass through (D103 load check). */
    private static final Set<String> SPIDER_BLOCKER_TYPES = Set.of("Actionable", "Escalator", "FallingPlatform", "FallingBranch",
        "HangingVine", "ThornVine", "HangingHive", "Deadfall");
    /** The spiders' silk glints, leap line, bites, drops and deaths (#328, D102, D103): one for the level. Cleared with the room. */
    private final SpiderFx spiderFx = new SpiderFx(TimeUtils.nanoTime() ^ SPIDER_FX_SEED_MIX);
    private static final long SNAIL_FX_SEED_MIX = 0xD1B54A32D192ED03L;
    private static final long HEDGEHOG_FX_SEED_MIX = 0x8CB92BA72F3D8DD7L;
    /** The snails' wind-up specks, gob drips and splats and deaths (#329, D106): one for the level. Cleared with the room. */
    private final SnailFx snailFx = new SnailFx(TimeUtils.nanoTime() ^ SNAIL_FX_SEED_MIX);
    /** The hedgehogs' roll-up specks, clink sparks and deaths (#950, D221): one for the level. Cleared with the room. */
    private final HedgehogFx hedgehogFx = new HedgehogFx(TimeUtils.nanoTime() ^ HEDGEHOG_FX_SEED_MIX);
    private static final long MAGPIE_FX_SEED_MIX = 0x9FB21C651E98DF25L;
    /** The magpies' cone sparks, landing bursts, cuts and deaths (#949, D221): one for the level. Cleared with the room. */
    private final MagpieFx magpieFx = new MagpieFx(TimeUtils.nanoTime() ^ MAGPIE_FX_SEED_MIX);
    private static final long WOLF_FX_SEED_MIX = 0xFF51AFD7ED558CCDL;
    /** The wolves' wind-up breath, skid and bite dust, jaw glints and deaths (#331, D115): one for the level. Cleared with the room. */
    private final WolfFx wolfFx = new WolfFx(TimeUtils.nanoTime() ^ WOLF_FX_SEED_MIX);
    private static final long OWL_FX_SEED_MIX = 0xA24BAED4963EE407L;
    /** The owls' dive feathers and deaths (#955, D250): one for the level. Cleared with the room. */
    private final OwlFx owlFx = new OwlFx(TimeUtils.nanoTime() ^ OWL_FX_SEED_MIX);
    /** Every monster body's crumble and burn (D101, #478): one for the level. Cleared with the room. */
    private final RemainsFx remainsFx = new RemainsFx(TimeUtils.nanoTime() ^ REMAINS_FX_SEED_MIX);

    private final Assets assets;
    private final GameContext game;
    /** The camera's visible world rect; the bramble's cues are heard only while it overlaps it (D89). */
    private final Supplier<Rectangle> visibleWorldRect;
    /**
     * The flat colour behind the world (D92): the map property {@code background}, a Tiled colour ({@code #RRGGBB} or
     * {@code #AARRGGBB}, opaque). Read once at load; {@link #backgroundRgb()} hands out this array, never a copy.
     */
    private final float[] background = new float[RGB];
    public final RoomLayout roomLayout;
    private int currentRoom;
    /**
     * A map-authored hint zone (object type {@code Hint} in the {@code Hints} layer). The hero's body
     * inside the zone shows {@code message} (a {@link Msg} name) and/or, when {@code controls} is
     * set, the contextual pickup/lever/ladder instructions. Zones are stateless: they apply again
     * on every retry and return. A level without zones never shows tutorial hints.
     *
     * <p>{@code touchMessage} (a {@link Msg} name, optional) replaces {@code message} while the player is guided by touch
     * ({@code TouchControls.touchGuided}, D139); {@code coach} (optional) names the touch tutorial step this zone arms
     * ({@link TouchCoach.Step}, D139). Both default to null.
     *
     * <p>{@code textY} (float, optional, the Tiled property of the same name) is the world y of the message's top edge; without it the
     * message hangs 45 % down the zone (D33). A zone keeps covering the whole room height so every standing place is inside it, so
     * a message that would hide a ledge, wall or lever takes its own {@code textY} above the object (D181, #726).
     */
    public record HintZone(String id, Rectangle bounds, Msg message, boolean controls, Msg touchMessage, TouchCoach.Step coach, KeyCoach.Step keyCoach, float textY) {
        /** The world y of the message's top edge: the authored {@code textY}, or 45 % down the zone (D33) when none is set (#726). */
        public float anchorY(float defaultFraction) { return Float.isNaN(textY) ? bounds.y + bounds.height * defaultFraction : textY; }
    }
    private final List<HintZone> hintZones = new ArrayList<>();
    public List<HintZone> hintZones() { return List.copyOf(hintZones); }

    private static boolean insideZone(HintZone zone, Rectangle body) {
        return zone.bounds.contains(body.x + body.width / 2, body.y + body.height / 2);
    }

    /** True while the hero stands in a zone that teaches the contextual controls. */
    public boolean controlHintsActive() {
        Rectangle body = player.hitboxBoundsInto(hintBodyScratch);
        for (int i = 0; i < hintZones.size(); i++) if (hintZones.get(i).controls && insideZone(hintZones.get(i), body)) return true;
        return false;
    }

    /** The authored message zone holding the hero, or null. */
    public HintZone messageHint() {
        Rectangle body = player.hitboxBoundsInto(hintBodyScratch);
        for (int i = 0; i < hintZones.size(); i++) {
            HintZone zone = hintZones.get(i);
            if (zone.message != null && insideZone(zone, body)) return zone;
        }
        return null;
    }

    /** Sets the bit of every touch coach step whose zone holds the hero (D139); allocation free, so the touch controls can ask every frame. */
    public void coachZones(TouchCoach.Signals out) {
        Rectangle body = player.hitboxBoundsInto(hintBodyScratch);
        for (int i = 0; i < hintZones.size(); i++) {
            HintZone zone = hintZones.get(i);
            if (zone.coach != null && insideZone(zone, body)) out.zone(zone.coach);
        }
    }

    /** One bit per keyboard tutorial step whose zone holds the hero (#979, D282); allocation free. */
    public int keyCoachZones() {
        Rectangle body = player.hitboxBoundsInto(hintBodyScratch);
        int zones = 0;
        for (int i = 0; i < hintZones.size(); i++) {
            HintZone zone = hintZones.get(i);
            if (zone.keyCoach != null && insideZone(zone, body)) zones |= KeyCoach.zoneBit(zone.keyCoach);
        }
        return zones;
    }

    private void loadHintZones() {
        Set<String> ids = new HashSet<>();
        for (TiledObject o : map.layer("Hints")) {
            if (!"Hint".equals(o.type))
                throw new IllegalArgumentException("Hints layer holds only Hint objects: " + describe(o));
            if (o.width <= 0 || o.height <= 0)
                throw new IllegalArgumentException("Hint needs positive bounds: " + describe(o));
            roomLayout.owner(o); // A zone belongs to exactly one room.
            Rectangle zone = new Rectangle(o.x, o.y, o.width, o.height);
            if (!currentRoomBoundsOf(zone))
                throw new IllegalArgumentException("Hint crosses a room boundary: " + describe(o));
            String message = o.prop("message", "");
            boolean controls = o.propBool("controls", false);
            String coach = o.prop("coach", ""), touchMessage = o.prop("touchMessage", "");
            if (message.isEmpty() && !controls && coach.isEmpty())
                throw new IllegalArgumentException("Hint needs a message, controls or a coach step: " + describe(o));
            if (!touchMessage.isEmpty() && message.isEmpty())
                throw new IllegalArgumentException("Hint touchMessage needs a message to replace: " + describe(o));
            KeyCoach.Step keyStep = KeyCoach.Step.find(coach); // key-move, key-jump, key-throw, key-sword (#979); other values are touch steps
            Msg msg = message.isEmpty() ? null : Msg.valueOf(message); // A mistyped key fails loudly.
            Msg touchMsg = touchMessage.isEmpty() ? null : Msg.valueOf(touchMessage);
            hintZones.add(new HintZone(o.name, zone, msg, controls, touchMsg, keyStep != null || coach.isEmpty() ? null : TouchCoach.Step.parse(coach), keyStep,
                o.properties.containsKey("textY") ? o.propFloat("textY", Float.NaN) : Float.NaN));
        }
    }

    private boolean currentRoomBoundsOf(Rectangle zone) {
        for (RoomLayout.Room room : roomLayout.rooms) {
            Rectangle b = room.bounds(); // Inclusive, unlike Rectangle.contains(Rectangle).
            if (zone.x >= b.x && zone.y >= b.y && zone.x + zone.width <= b.x + b.width
                && zone.y + zone.height <= b.y + b.height) return true;
        }
        return false;
    }

    private final List<WorldObject> ambience = new ArrayList<>();
    private sealed interface ObjectSnapshot permits CarryableState, TorchState, WallState,
        EscalatorState, FallingPlatformState, LadderState, ExplosiveState { }
    private record CarryableState(Carryable.Snapshot value) implements ObjectSnapshot { }
    private record TorchState(float x, float y, int intensity, boolean burning,
                              boolean removed) implements ObjectSnapshot { }
    private record WallState(boolean active, boolean removed, float y, boolean raised) implements ObjectSnapshot { }
    private record EscalatorState(Escalator.Snapshot value) implements ObjectSnapshot { }
    private record FallingPlatformState(FallingPlatform.Snapshot value) implements ObjectSnapshot { }
    private record LadderState(Ladder.Snapshot value) implements ObjectSnapshot { }
    private record ExplosiveState(ExplosiveTrap.Snapshot value) implements ObjectSnapshot { }

    /** One bounded secured entry per room, including immutable snapshots of mutable world owners. */
    private record Visit(Map<Integer, Enemy<?>> enemies, Set<Integer> defeated,
                         Map<Integer, Bomb.Snapshot> traps,
                         Map<Integer, ObjectSnapshot> objects) { }
    private final Map<Integer, Visit> visits = new HashMap<>();
    private final Map<Integer, Enemy<?>> roomEnemies = new HashMap<>();
    private final Map<Integer, Bomb> roomTraps = new HashMap<>();
    /** Current-room owner registry retains identity even after an owner leaves a live list. */
    private final Map<Integer, WorldObject> roomStateOwners = new HashMap<>();
    private boolean revisiting, fightCommitted, brewed, healerMet;
    private final Set<Integer> authoredCoins = new HashSet<>();
    /** The ids of the lore pages the map holds, its cave side rooms' among them (D274). */
    private final Set<Integer> authoredPages = new HashSet<>();
    /** Ids of mechanisms that some Trigger points at through its {@code target} object property. */
    private final Set<Integer> referencedMechanisms = new HashSet<>();
    /** What the healer asks in coins, the map's {@code coinPrice} (D227); 0 in a level that sells no elixir. */
    private final int coinPrice;
    private final Set<Integer> pendingPickups = new HashSet<>();
    private final Set<Integer> keptPickups = new HashSet<>();

    private Boss boss;
    private int retryBossEnergy = -1;
    /** Deaths in the boss fight without the elixir and when the healer offers the way back (#763); run state of this level. */
    private final BossRetryOffers retryOffers = new BossRetryOffers();

    public Boss boss() { return boss; }

    public void updatePresentation(float realDt) {
        if (boss != null) boss.updatePresentation(realDt);
    }
    private boolean victory, completionSent;
    /** Seconds the looping wall rumble still has to run (0 when it is not playing). */
    private float rumbleSeconds;
    private boolean rumbling;
    private static final String WALL_RUMBLE_SOUND = "wall_rumble", GRIT_FALL_SOUND = "grit_fall", STONE_IMPACT_SOUND = "stone_impact", BRANCH_IMPACT_SOUND = "branch_impact";
    private static final String DEADFALL_CREAK_SOUND = "deadfall_creak", DEADFALL_KNOCK_SOUND = "deadfall_knock";
    /** The rolling trunk's rumble while it rolls and its crack at the break (#951, D221); its creak is the deadfall's and its stake's snap the platform's. */
    private static final String TRUNK_RUMBLE_SOUND = "trunk_rumble", TRUNK_BREAK_SOUND = "trunk_break";
    /** The bramble's warning rustle and its grow lash (#364, D89). */
    static final String BRAMBLE_RUSTLE_SOUND = "bramble_rustle", BRAMBLE_LASH_SOUND = "bramble_lash";
    /** The spore puff (#445): both honey fungi's burst (D63: one sound for the pair). */
    private static final String SPORE_PUFF_SOUND = "spore_puff";
    /** The puffball's release (#558): its own, harsher sound; it is no look-alike of the honey fungi. */
    static final String PUFFBALL_BURST_SOUND = "puffball_burst";
    /** The thorn root's and tuft's spring (#446): one sound for the family. */
    private static final String THORN_SPRING_SOUND = "thorn_spring";
    /** The falling platform, rotten log and rotten branch give way (#444): one crack, all are wood. */
    private static final String PLATFORM_CRACK_SOUND = "platform_crack";
    /** Where the break shows in the platform's frame: this share of its height under its top edge. */
    private static final float PLATFORM_CRACK_DEPTH = .4f;
    /** The hanging hive's sounds (#365): the warning buzz, the stinger patter of a release, the knock-down. */
    private static final String HIVE_BUZZ_SOUND = "hive_buzz", STINGER_RAIN_SOUND = "stinger_rain", HIVE_FALL_SOUND = "hive_fall";
    /** The ember fissure's sounds (#366): the warning rumble and the jet's roar. */
    static final String FISSURE_RUMBLE_SOUND = "fissure_rumble", EMBER_JET_SOUND = "ember_jet";
    /** The lance root's sounds (#562, D129): the warning creak and the thrust. */
    static final String ROOT_CREAK_SOUND = "root_creak", ROOT_THRUST_SOUND = "root_thrust";
    /** The leg-hold's sounds (#561, D128): the warning rattle and the snap. */
    static final String LEGHOLD_RATTLE_SOUND = "leghold_rattle", LEGHOLD_SNAP_SOUND = "leghold_snap";
    /** The snare's sounds (#956, D251): the tree whipping up, the cord fraying in its last half second, the cord parting. */
    static final String SNARE_WHIP_SOUND = "snare_whip", SNARE_FRAY_SOUND = "snare_fray", SNARE_CUT_SOUND = "snare_cut";
    /** The bramble chase's sounds (#957, D252): the warning's rustle (and the assist's), its creep as it comes, the lash that takes the hero. */
    static final String CHASE_RUSTLE_SOUND = "chase_rustle", CHASE_RUSTLE_LONG_SOUND = "chase_rustle_long", CHASE_CREEP_SOUND = "chase_creep", CHASE_LASH_SOUND = "chase_lash";
    /** The room's bramble chase or null: its wall is drawn over everything else in the room, and it stands still once it has caught the hero. */
    private BrambleChase chase;
    private final BrambleChase.Listener chaseListener = new BrambleChase.Listener() {
        @Override public void warned(boolean assisted) { if (game.playSounds()) game.playSound(assisted ? CHASE_RUSTLE_LONG_SOUND : CHASE_RUSTLE_SOUND); }
        @Override public void crept(float volume) { if (game.playSounds()) game.playSound(CHASE_CREEP_SOUND, volume); }
        @Override public void lashed() { if (game.playSounds()) game.playSound(CHASE_LASH_SOUND); }
    };
    /** The fireball going out on terrain or at the end of its life (#397); the burn-out plays it quieter. */
    static final String FIREBALL_FIZZLE_SOUND = "fireball_fizzle";
    private static final float BURN_OUT_VOLUME = .6f;
    private final EnvironmentFx fx;
    private final LeafFx leafFx = new LeafFx();
    public LeafFx leafFx() { return leafFx; }
    /** D126: nothing the hero picks up or operates stands within this gap of a ladder zone (px), so Up never means two things. */
    public static final float LADDER_CLEARANCE = 32f;

    /**
     * Up picks up and uses, and also climbs (D126), so no hand-operated object (a lever that is not thrown at, a stone
     * or a carried torch) may stand within {@link #LADDER_CLEARANCE} of a ladder's zone, the union of its raised and
     * lowered spans. Mirrors {@code check_ladder_clearance} in {@code tools/check_tiled_links.py}.
     */
    private void validateLadderClearance() {
        for (TiledObject ladder : map.layer("SpawnPoints")) {
            if (!"Ladder".equals(ladder.type)) continue;
            float bottom = ladder.y + ladder.height + ladder.propFloat("dropDistance", 0);
            for (TiledObject o : map.layer("SpawnPoints")) {
                boolean hand = "Stone".equals(o.type) || "CarryableTorch".equals(o.type)
                    || "Trigger".equals(o.type) && !o.propBool("throwActivated", false);
                if (!hand) continue;
                float gapX = Math.max(Math.max(ladder.x - (o.x + o.width), o.x - (ladder.x + ladder.width)), 0);
                float gapY = Math.max(Math.max(ladder.y - (o.y + o.height), o.y - bottom), 0);
                if (Math.hypot(gapX, gapY) < LADDER_CLEARANCE)
                    throw new IllegalArgumentException(o.type + " " + describe(o) + " stands within " + (int) LADDER_CLEARANCE
                        + " px of ladder " + describe(ladder) + " (D126)");
            }
        }
    }

    /** Objects whose column or cloud must stay clear of falling leaves (#473): the traps. Package-private: {@code LeafRoomsTest} checks it covers every trap of the catalogue (docs/TRAPS.md). */
    static final java.util.Set<String> LEAF_AVOIDED = java.util.Set.of("FallingBranch", "FallingStone", "Deadfall",
        "HangingHive", "ThornVine", "Bramble", "EmberFissure", "LanceRoot", "LegHold", "ThornRoot", "ThornTuft", "ExplosiveStump", "ExplosiveRoot",
        "FalseHoneyFungus", "HoneyFungus", "FallingPlatform", "Puffball", "Bomb", "RollingTrunk", "Snare", "BrambleChase");
    private static final float LEAF_AVOID_MARGIN_PX = 24;
    private void startLeaves() {
        RoomLayout.Room room = roomLayout.rooms.get(currentRoom);
        if (!VisualFx.enabled || room.leaves() <= 0) { leafFx.start(room.bounds(), 0); return; }
        leafFx.start(room.bounds(), room.leaves(), trapColumns());
    }

    /** The current room's trap columns as (min, max) x pairs, each trap's x range plus the margin: no leaf and no wind glint starts there. */
    private float[] trapColumns() {
        com.badlogic.gdx.utils.FloatArray columns = new com.badlogic.gdx.utils.FloatArray();
        for (java.util.List<TiledObject> group : map.objectGroups.values()) for (TiledObject o : group) {
            if (!LEAF_AVOIDED.contains(o.type) || roomLayout.owner(o) != currentRoom) continue;
            columns.add(o.x - LEAF_AVOID_MARGIN_PX); columns.add(o.x + o.width + LEAF_AVOID_MARGIN_PX);
        }
        return columns.toArray();
    }

    /** The map property that blows the wind through a map's crowns (#593). */
    private static final String WIND_PROPERTY = "wind";
    /** Objects no crown glint starts near (#593): the lever and what it drives, escalators, the checkpoint, what can be picked up and every monster, at their placed boxes. */
    static final java.util.Set<String> GLINT_PROTECTED = java.util.Set.of("Trigger", "Actionable", "Escalator", "Checkpoint", "Collectable", "Owl",
        "FireballRefill", "Stone", "CarryableTorch", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Spider", "Snail", "Hedgehog", "Magpie", "Wolf", "RedMob", "YellowMob", "Boss");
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
        windy = VisualFx.enabled && map.propBool(WIND_PROPERTY, false) && !roomLayout.rooms.get(currentRoom).cave(); // a cave has no leaf and no wind (#873)
        if (!windy) return;
        if (windSpots == null) windSpots = WindSpots.load();
        midLayer = WindSpots.layerIndex(map, CrownGlintFx.MID);
        groveLayer = WindSpots.layerIndex(map, CrownGlintFx.GROVE);
        RoomLayout.Room room = roomLayout.rooms.get(currentRoom);
        Rectangle bounds = room.bounds();
        int seed = room.id().hashCode();
        wind.reset(seed, bounds.x, bounds.x + bounds.width);
        glints.start(seed, windSpots.forRoom(map, roomLayout, currentRoom, game.logicalResolution().x), trapColumns(), glintProtectedBoxes());
    }

    private static final int POLYLINE_XY = 2;

    /** x, y, width and height of every protected object of the current room; a polyline route counts by its bounds. */
    private com.badlogic.gdx.utils.FloatArray glintProtectedBoxes() {
        com.badlogic.gdx.utils.FloatArray boxes = new com.badlogic.gdx.utils.FloatArray();
        for (TiledObject o : map.layer("SpawnPoints")) {
            if (!GLINT_PROTECTED.contains(o.type) || roomLayout.owner(o) != currentRoom) continue;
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
        com.jlogicsoftware.kimeria.tiled.SceneryLayer layer = map.sceneryLayers.get(layerIndex);
        glints.setLayerBase(depth, ParallaxRenderer.layerBaseX(layer, view.x),
            ParallaxRenderer.layerBaseY(layer, view.y, ParallaxRenderer.originY(currentRoomBounds(), view.height)));
    }
    private final FairyGuide fairy;

    /** The environment effects of this level (screen shake, jump dust, ceiling grit). */
    public EnvironmentFx fx() { return fx; }

    /** The fairy helper (D82): shows the interaction target the hero's Up will affect. */
    public FairyGuide fairy() { return fairy; }

    /** True only after the death presentation and the completed automatic exit. */
    public boolean victoryExitComplete() { return victory && completionSent; }

    /** Checkpoints, including the debug shortcut, cannot bypass an authored boss. */
    public boolean hasBossEncounter() {
        return map.layer("SpawnPoints").stream().anyMatch(o -> "Boss".equals(o.type));
    }

    public void playerDied() {
        clearCameraEffects();
        if (inSideRoom()) sideReturn.recordDeath(); // #872: the way back opens after 15 deaths in a row in the stay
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
        victory = true;
        player.beginVictoryWalk();
        placeVictoryPortal();
        game.setNormalTime();
    }

    public void shakeAfterBossAttack() { if (!victory) fx.shake().start(ScreenShake.BOSS_AMPLITUDE_PX, ScreenShake.BOSS_SECONDS); }
    public void shakeAfterEmpoweredHit() { fx.shake().start(ScreenShake.BOSS_AMPLITUDE_PX, ScreenShake.BOSS_SECONDS); }
    /**
     * The jolt of a blast the hero survived, at any distance (#448, D156). Call it after the blast's kill test: a lethal
     * one starts none, because {@link #playerDied} has cleared the camera and the death beat is its feedback.
     */
    public void shakeAfterBlast(float amplitudePx, float seconds) { if (!player.isGotHit()) fx.shake().start(amplitudePx, seconds); }
    public void clearCameraEffects() { fx.clear(); stopRumble(); }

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
    public Vector2 cameraShakeOffset(Rectangle view) { return fx.shake().offset(currentRoomBounds(), view); }

    public Rectangle currentRoomBounds() { return roomLayout.rooms.get(currentRoom).bounds(); }
    public String currentRoomName() { return roomLayout.rooms.get(currentRoom).id(); }
    /** The current room's place in the level's straight list, counted from 1 (the label of #869); in a side room, the number of the room it hangs off is not meaningful. */
    public int currentRoomNumber() { return currentRoom + 1; }
    /** The current location's index in {@link RoomLayout#rooms}: a room of the straight list or a side room (cave), each its own (D276). */
    public int currentRoomIndex() { return currentRoom; }
    /** How many locations the level holds, side rooms counted. */
    public int roomCount() { return roomLayout.rooms.size(); }
    /** How many rooms the level's straight list holds, side rooms not counted. */
    public int linearRoomCount() { return roomLayout.linearCount; }
    /** The healer's short tale the current room opens on entering (#773: {@code "witch"}, {@code "fire"}), or an empty string; a stored value, nothing is built. */
    public String currentRoomTale() { return roomLayout.rooms.get(currentRoom).tale(); }

    /** Finds the nearest clear, supported location for a room-owned carryable. */
    public Rectangle findSafeCarryablePlacement(float carryableSize) {
        Rectangle room = currentRoomBounds();
        Vector2 entrance = roomLayout.rooms.get(currentRoom).entrance();
        float standingY = entrance.y + player.size.y;
        Rectangle best = null;
        float bestVerticalDistance = Float.POSITIVE_INFINITY;
        float bestHorizontalDistance = Float.POSITIVE_INFINITY;
        for (var block : collisionBlocks) {
            if (!block.isActive() || block.isQuickSand()) continue;
            Rectangle candidate = supportedCandidate(entrance.x, standingY, room, carryableSize,
                block.getX(), block.getY(), block.getWidth());
            if (candidate != null) {
                float verticalDistance = Math.abs(candidate.y + carryableSize - standingY);
                float horizontalDistance = Math.abs(candidate.x - entrance.x);
                if (verticalDistance < bestVerticalDistance
                    || (verticalDistance == bestVerticalDistance && horizontalDistance < bestHorizontalDistance)) {
                    best = candidate;
                    bestVerticalDistance = verticalDistance;
                    bestHorizontalDistance = horizontalDistance;
                }
            }
        }
        return best;
    }

    private Rectangle supportedCandidate(float anchorX, float standingY, Rectangle room,
                                         float carryableSize, float supportX, float supportY,
                                         float supportWidth) {
        float minimumX = Math.max(room.x, supportX + CARRYABLE_SUPPORT_OVERLAP);
        float maximumX = Math.min(room.x + room.width - carryableSize,
            supportX + supportWidth - carryableSize - CARRYABLE_SUPPORT_OVERLAP);
        minimumX = Math.max(minimumX, anchorX - player.size.x);
        maximumX = Math.min(maximumX, anchorX + player.size.x);
        if (minimumX > maximumX) return null;
        float candidateY = supportY - carryableSize;
        if (Math.abs(supportY - standingY) > player.size.y) return null;
        float nearestX = Math.max(minimumX, Math.min(maximumX, anchorX));
        int steps = (int) Math.ceil((maximumX - minimumX) / CARRYABLE_SEARCH_STEP);
        for (int step = 0; step <= steps; step++) {
            float offset = step * CARRYABLE_SEARCH_STEP;
            Rectangle right = candidateAt(nearestX + offset, candidateY, carryableSize, room,
                minimumX, maximumX);
            if (right != null) return right;
            if (step > 0) {
                Rectangle left = candidateAt(nearestX - offset, candidateY, carryableSize, room,
                    minimumX, maximumX);
                if (left != null) return left;
            }
        }
        return null;
    }

    private Rectangle candidateAt(float x, float y, float carryableSize, Rectangle room,
                                  float minimumX, float maximumX) {
        if (x < minimumX || x > maximumX) return null;
        Rectangle candidate = new Rectangle(x, y, carryableSize, carryableSize);
        if (x < room.x || x > room.x + room.width - carryableSize
            || !room.contains(candidate) || blocksObject(candidate, true) || overlapsQuickSand(candidate)) return null;
        return candidate;
    }

    private boolean overlapsQuickSand(Rectangle bounds) {
        for (var block : collisionBlocks) {
            if (!block.isActive() || !block.isQuickSand()) continue;
            if (bounds.overlaps(new Rectangle(block.getX(), block.getY(), block.getWidth(), block.getHeight())))
                return true;
        }
        return false;
    }
    /**
     * True when the hero stands in the room's exit, once it is live (D206), or in the side room's return portal once it has grown ({@link #atReturnPortal}, #872):
     * both leave the same way, so the door test and {@link #beginLeaving} need no second case.
     */
    public boolean atRoomExit() {
        Rectangle exit = roomLayout.rooms.get(currentRoom).exit();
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

    /** The lever is pulled (#852, D206): the dormant portal starts to grow and the exit goes live when it is done. Pulling it again does nothing: the way out can never be shut. */
    private void openGatedExit() {
        if (gatedExitId < 0 || exitOpenClock >= 0) return;
        exitOpenClock = 0;
        portal.open();
        if (game.playSounds()) game.playSound(PORTAL_OPEN_SOUND);
    }

    /** True when the hero stands in the decoy portal of this room (D205): his body box in its rectangle, the same test as {@link #atRoomExit}. */
    public boolean atDecoy() {
        RoomLayout.Decoy decoy = roomLayout.decoyIn(currentRoom);
        return decoy != null && !victory && player.canLeaveRoom() && decoy.rect().overlaps(player.hitboxBoundsInto(exitBodyScratch));
    }

    /** The hero is at a door of this room: its exit, or its decoy (D205). */
    public boolean atDoor() { return atRoomExit() || atDecoy(); }

    /** True while the hero is in a side room (D205). */
    public boolean inSideRoom() { return roomLayout.isSide(currentRoom); }

    /** True when the room change that {@link #beginLeaving} started goes into a side room (D205). */
    public boolean decoyLeaving() { return decoyLeave; }

    /** The side room the hero is in, or the empty string. */
    public String sideRoomName() { return inSideRoom() ? roomLayout.rooms.get(currentRoom).id() : ""; }

    /** The decoy's portal, for tests and the preview: placed in a room that has a decoy. */
    public PortalFx decoyPortal() { return decoyPortal; }

    public void recordPickup(int id) { pendingPickups.add(id); }
    public void keepPickups() {
        keptPickups.addAll(pendingPickups);
        pendingPickups.clear();
        game.artifacts().keepRoom();
    }
    public Set<Integer> keptPickups() { return Set.copyOf(keptPickups); }

    public boolean hasNextRoom() { return currentRoom + 1 < roomLayout.linearCount; }

    public void enterNextRoom(Player nextPlayer) {
        if (decoyLeave) { enterSideRoom(nextPlayer); return; }
        if (inSideRoom()) { returnFromSideRoom(nextPlayer); return; }
        if (!hasNextRoom()) throw new IllegalStateException("No next room");
        keepPickups();
        secureVisit();
        currentRoom++;
        activateRoom(nextPlayer, true);
        roomRipple.enter(player.centerX(), player.centerY());
    }

    /** Dev-only map reload: keep a valid position and activate its room without a transition. */
    public void reloadAt(Vector2 savedPosition) {
        for (int i = 0; i < roomLayout.rooms.size(); i++) {
            if (roomLayout.rooms.get(i).bounds().contains(savedPosition.x + player.size.x / 2,
                                                        savedPosition.y + player.size.y / 2)) {
                currentRoom = i;
                resetCurrentRoom(player);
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
    private void enterSideRoom(Player nextPlayer) {
        RoomLayout.Decoy decoy = roomLayout.decoyIn(currentRoom);
        decoyLeave = false;
        sideReturn.reset(); // a new visit: the count starts at 0 (#872)
        tripVisit = snapshotVisit();
        tripLongRoom = currentRoom;
        tripLongStartAmmo = roomStartAmmo;
        tripSideEntryAmmo = rangedStock.count();
        tripPending.clear(); tripPending.addAll(pendingPickups);
        game.artifacts().shelve();
        currentRoom = decoy.sideRoom();
        activateRoom(nextPlayer, true);
        roomRipple.enter(player.centerX(), player.centerY(), true);
        game.sideTripChanged(decoy.side());
    }

    /**
     * The hero comes back through the side room's own portal (D205): what he picked up there is secured, the long room is rebuilt as he left it, with what he
     * carried into the side room back and his ammunition kept as it stands (a charge won in the side room is his), and he stands beside the decoy.
     */
    private void returnFromSideRoom(Player nextPlayer) {
        RoomLayout.Decoy decoy = roomLayout.decoyTo(currentRoom);
        sideReturn.reset(); // left by a portal: the count and the open way back are gone (#872)
        keepPickups(); // the side room's pickups: secured on return (the default)
        int gained = rangedStock.count() - tripSideEntryAmmo;
        game.artifacts().unshelve();
        pendingPickups.clear(); pendingPickups.addAll(tripPending);
        Visit previous = visits.get(tripLongRoom);
        visits.put(tripLongRoom, tripVisit);
        currentRoom = tripLongRoom;
        restoringTrip = true;
        activateRoom(nextPlayer, true);
        restoringTrip = false;
        if (previous == null) visits.remove(currentRoom); else visits.put(currentRoom, previous);
        tripDefeated.clear(); tripDefeated.addAll(tripVisit.defeated());
        roomStartAmmo = Math.max(0, Math.min(RangedStock.CAPACITY, tripLongStartAmmo + gained));
        tripLongRoom = -1;
        tripVisit = null;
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
        currentRoom = decoy.longRoom();
        activateRoom(nextPlayer, true);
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
        Map<Integer, Set<Integer>> dead = new HashMap<>();
        for (TiledObject o : map.layer("SpawnPoints")) {
            if ("Deadline".equals(o.type)) continue; // the one object that belongs to no room
            if (save.taken().contains(o.id)) keptPickups.add(o.id);
            if (save.defeated().contains(o.id)) dead.computeIfAbsent(roomLayout.owner(o), r -> new HashSet<>()).add(o.id);
        }
        dead.forEach((r, ids) -> visits.put(r, new Visit(Map.of(), Set.copyOf(ids), Map.of(), Map.of())));
        healerMet |= save.healerMet(); // a meeting seeded from an earlier visit (the thread, #959) survives the continue room
        brewed = save.elixir();
        currentRoom = room;
        fightCommitted = map.propBool("healerBeforeBoss", false) && hasBossIn(room); // the boss's room is entered only from the healer
        activateRoom(nextPlayer, true);
    }

    /** The level's main route has a room of this name. */
    public boolean hasRoom(String room) { return linearRoom(room) >= 0; }

    private int linearRoom(String name) {
        for (int i = 0; i < roomLayout.linearCount; i++) if (roomLayout.rooms.get(i).id().equals(name)) return i;
        return -1;
    }

    private boolean hasBossIn(int room) {
        return map.layer("SpawnPoints").stream().anyMatch(o -> "Boss".equals(o.type) && roomLayout.owner(o) == room);
    }

    /** What the room save (D226) writes about this level beside {@link #keptPickups}: the killed monsters of the rooms left behind. */
    public Set<Integer> defeatedIds() {
        Set<Integer> out = new HashSet<>();
        visits.values().forEach(visit -> out.addAll(visit.defeated()));
        return out;
    }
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
        activateRoom(nextPlayer, false);
    }

    private void activateRoom(Player nextPlayer, boolean revisit) {
        if (game.keyCoach() != null) game.keyCoach().restart(); // a room starts, is retried or is entered again: its key prompts are open again (#979, D282)
        if (revisit) roomStartAmmo = rangedStock.count();
        else rangedStock.restore(roomStartAmmo);
        revisiting = revisit;
        if (!restoringTrip) game.artifacts().resetRoom();
        if (!restoringTrip) tripDefeated.clear();
        objects.clear(); decor.clear(); vines.clear(); collisionBlocks.clear(); escalators.clear(); bossLifts.clear(); triggers.clear(); ladders.clear();
        fallingPlatforms.clear(); staticPlatforms.clear();
        pendingSpawns.clear(); if (!restoringTrip) pendingPickups.clear(); blood.clear(); fireballFx.clear(); pickupSparks.clear(); beetleFx.clear(); spiderFx.clear(); snailFx.clear(); hedgehogFx.clear(); magpieFx.clear(); wolfFx.clear(); remainsFx.clear(); bossFx.clear();
        startLeaves();
        owlFx.clear();
        startWind();
        boss = null;
        chase = null;
        roomEnemies.clear(); roomTraps.clear(); roomStateOwners.clear();
        victory = completionSent = false;
        clearCameraEffects();
        fairy.reset(); // the marks belong to the room that was left (D87)
        player = nextPlayer;
        heroLeft = leaving = decoyLeave = false;
        leaveClock = 0;
        roomRipple.clear();
        spawnObjects();
        addCollisions();
        restoreRoomObjects();
        placePlayer();
        placePortal();
        if (boss != null && retryBossEnergy >= 0) boss.showRestoration(retryBossEnergy);
        retryBossEnergy = -1;
    }

    private static final float VICTORY_PORTAL_WIDTH = 24, VICTORY_PORTAL_HEIGHT = 48, VICTORY_PORTAL_MARGIN = 16;
    /** How far above the hero's feet a block's top may sit and still be the floor under him: rounding only. */
    private static final float VICTORY_FLOOR_SLACK = .5f;

    /** The boss's marker is its frame's top left; its feet stand {@value} px under it. */
    private static final float BOSS_FEET_BELOW_MARKER = 32;

    /**
     * Where the boss of room {@code owner} may strike with its special attacks (#625, D157), checked at load: the protected
     * spans are the hero's spawn frame at the entrance and the place of the level's exit portal (D59).
     */
    private BossArena bossArena(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        Rectangle bounds = room.bounds();
        BossArena arena = BossArena.of(bounds, o.y + BOSS_FEET_BELOW_MARKER, room.entrance().x, player.size.x,
            victoryPortalX(bounds), VICTORY_PORTAL_WIDTH, map.layer("Collisions"));
        arena.seenFrom(FallingTrapLayout.floorCameraTop(bounds, game.logicalResolution().y));
        return arena;
    }

    /** The boss's arena (D157) and the places its beetles come out of (D175), checked at load. */
    private void validateBoss(TiledObject o, int owner) {
        BossArena arena = bossArena(o, owner);
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> blockers = monsterFloors(), platforms = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if ("Platform".equals(c.type) && room.contains(c.x, c.y)) platforms.add(new Rectangle(c.x, c.y, c.width, c.height));
        for (TiledObject lift : map.layer("SpawnPoints"))
            if ("BossLift".equals(lift.type) && roomLayout.owner(lift) == owner) {
                // The lift's whole travel blocks a place, and it is highest when raised.
                blockers.add(new Rectangle(lift.x, lift.y - BossLift.RISE_PX, lift.width, lift.height + BossLift.RISE_PX));
                platforms.add(new Rectangle(lift.x, lift.y - BossLift.RISE_PX, lift.width, lift.height));
            }
        String problem = arena.entryProblem(room, blockers, platforms);
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * Puts a summoned beetle into the room just before its boss, so a sword or a fireball that reaches both meets it first
     * (D175). Called outside every pass over {@link #objects}; the instance is reused, so a stale entry goes first.
     */
    public void addSummoned(FlyingBeetle beetle, Boss owner) {
        objects.remove(beetle);
        objects.add(objects.indexOf(owner), beetle);
    }

    private static float victoryPortalX(Rectangle room) { return room.x + room.width - VICTORY_PORTAL_WIDTH - VICTORY_PORTAL_MARGIN; }

    private void placePortal() {
        RoomLayout.Decoy decoy = roomLayout.decoyIn(currentRoom);
        if (decoy != null) decoyPortal.placeDecoy(decoy.rect().x, decoy.rect().y, decoy.rect().width, decoy.rect().height); else decoyPortal.clear();
        placeReturnPortal();
        Rectangle exit = roomLayout.rooms.get(currentRoom).exit();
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
        RoomLayout.Decoy side = roomLayout.decoyTo(currentRoom);
        if (side == null) return;
        Rectangle back = side.back();
        returnRect = back;
        if (sideReturn.open()) { returnPortal.place(back.x, back.y, back.width, back.height); returnClock = PortalFx.GROW_SECONDS; }
        else if (sideReturn.due()) returnPortal.placeDormant(back.x, back.y, back.width, back.height);
    }

    /** The boss is dead: the amber portal opens at the right end of the room, where the victory walk leaves, on the floor there (#605). */
    private void placeVictoryPortal() {
        Rectangle room = currentRoomBounds();
        float x = victoryPortalX(room);
        float floor = floorBelow(x, VICTORY_PORTAL_WIDTH, player.position.y + player.hitbox.offsetY + player.hitbox.height);
        player.setVictoryFloor(floor);
        portal.placeLevelEnd(x, floor - VICTORY_PORTAL_HEIGHT, VICTORY_PORTAL_WIDTH, VICTORY_PORTAL_HEIGHT);
    }

    /** True when a solid block of the room (not a one-way platform, not quicksand) overlaps the square of half side {@code half} round (x, y): the fairy's wall clearance (#728). Index loop, no allocation. */
    private boolean solidWithin(float x, float y, float half) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isPlatform() || block.isQuickSand()) continue;
            if (block.getX() < x + half && block.getX() + block.getWidth() > x - half
                && block.getY() < y + half && block.getY() + block.getHeight() > y - half) return true;
        }
        return false;
    }

    /** The top of the highest solid block under the span {@code x} to {@code x + width} at or below {@code from} (larger Y is lower); {@code from} if there is none. */
    private float floorBelow(float x, float width, float from) {
        float floor = Float.MAX_VALUE;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isPlatform() || block.isQuickSand()) continue;
            if (block.getX() >= x + width || block.getX() + block.getWidth() <= x) continue;
            if (block.getY() >= from - VICTORY_FLOOR_SLACK) floor = Math.min(floor, block.getY());
        }
        return floor == Float.MAX_VALUE ? from : floor;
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

    private void placePlayer() {
        player.position.set(roomLayout.rooms.get(currentRoom).entrance());
        player.facingRight = true;
        player.setLevel(this);
        player.spawned();
    }

    /** Queues {@code obj} to join {@link #objects} after the current update pass finishes. */
    public void queueSpawn(WorldObject obj) {
        pendingSpawns.add(obj);
    }

    /** Sprays blood from a landed hit (see {@link KimeriaBloodSystem#spray}); it joins the very next update, like a queued object. */
    public void blood(float x, float y, float direction, float floorY, boolean empowered) {
        blood.spray(x, y, direction, floorY, empowered);
    }

    /** Sprays the light blood of a monster killed by the sword (#319); fireballs and other killers never call this. */
    public void mobBlood(float x, float y, float direction, float floorY) {
        blood.sprayLight(x, y, direction, floorY);
    }

    /** The level's blood, for tests. */
    public KimeriaBloodSystem bloodParticles() { return blood; }

    /** The fireballs' trail and hit particles (#397); the fireball writes into them, tests read them. */
    public FireballFx fireballFx() { return fireballFx; }
    /** The spark burst and ring of every pickup (#402); {@code Collectable}'s callback fires it, tests read it. */
    public PickupSparksFx pickupSparks() { return pickupSparks; }
    /** The forest boss's blow and root particles (#625); its attacks write into them, tests read them. */
    public BossFx bossFx() { return bossFx; }
    /** One of the boss's rocks lands: the falling stone's dust and chips (#625, D157). */
    public void bossRockImpact(float centreX, float floorY, float width) { fx.stoneImpact(centreX, floorY, width); }
    /** The beetles' specks, bursts and deaths (#327); {@code Beetle} writes into them, tests read them. */
    public BeetleFx beetleFx() { return beetleFx; }
    /** The spiders' silk, leap, bite and death effects (#328); {@code Spider} writes into them, tests read them. */
    public SpiderFx spiderFx() { return spiderFx; }
    /** The snails' specks, gob drips and splats and deaths (#329, D106); {@code Snail} writes into them, tests read them. */
    public SnailFx snailFx() { return snailFx; }

    /** The hedgehogs' specks, sparks and deaths (#950, D221); {@code Hedgehog} writes into them, tests read them. */
    public HedgehogFx hedgehogFx() { return hedgehogFx; }
    /** The magpies' cone sparks, landing bursts, cuts and deaths (#949, D221); {@code Magpie} writes into them, tests read them. */
    public MagpieFx magpieFx() { return magpieFx; }
    /** The wolves' breath, dust, jaw glints and deaths (#331, D115); {@code Wolf} writes into them, tests read them. */
    public WolfFx wolfFx() { return wolfFx; }
    /** The owls' dive feathers and deaths (#955, D250); {@code Owl} writes into them, tests read them. */
    public OwlFx owlFx() { return owlFx; }
    /** Every monster body's crumble and burn (D101, #478); the bodies write into them, tests read them. */
    public RemainsFx remainsFx() { return remainsFx; }

    /** The fireball's fizzle (#397): a hit on terrain at full volume, a burn-out at the end of its life quieter. */
    public void fireballFizzle(boolean burnOut) {
        if (game.playSounds()) game.playSound(FIREBALL_FIZZLE_SOUND, burnOut ? BURN_OUT_VOLUME : 1);
    }

    public Level(Assets assets, GameContext game, Player player, String levelName,
                 Supplier<Rectangle> visibleWorldRect) {
        this(assets, game, player, levelName, visibleWorldRect, new RangedStock());
    }

    public Level(Assets assets, GameContext game, Player player, String levelName,
                 Supplier<Rectangle> visibleWorldRect, RangedStock rangedStock) {
        this.rangedStock = rangedStock;
        roomStartAmmo = rangedStock.count();
        this.assets = assets;
        this.game = game;
        fx = new EnvironmentFx(() -> !game.screenShakeDisabled(), TimeUtils.nanoTime() ^ FX_SEED_MIX);
        fairy = new FairyGuide(assets);
        ParticleTextures.prepare(); // the shared particle textures, once at load, never on the first frame that draws one (#483)
        fairy.setView(visibleWorldRect);
        fairy.setSolids(this::solidWithin);
        this.visibleWorldRect = visibleWorldRect;
        this.player = player;
        this.name = levelName;
        this.map = TiledMapData.load("tiles/" + levelName + ".tmx", assets);
        this.parallax = new ParallaxRenderer(map);
        this.coinPrice = map.propInt("coinPrice", 0);

        roomLayout = new RoomLayout(map);
        for (RoomLayout.Decoy decoy : roomLayout.decoys) validateDecoy(decoy); // D205: every decoy, at load.
        // Fail early on ambiguous ownership and cross-room trigger links.
        for (TiledObject o : map.layer("SpawnPoints")) {
            if ("Deadline".equals(o.type)) {
                if (o.width <= 0 || o.height <= 0)
                    throw new IllegalArgumentException("Deadline needs positive bounds: " + o.id);
                deadlines.add(new Rectangle(o.x, o.y, o.width, o.height));
                continue;
            }
            int owner = roomLayout.owner(o);
            if (FallingTrapLayout.isFallingTrap(o.type)) FallingTrapLayout.validate(o, roomLayout, owner, map, game.logicalResolution().y); // D45: every room, at load.
            if ("ThornRoot".equals(o.type) || "ThornTuft".equals(o.type)) validateThorn(o, owner);
            if (ExplosiveTrap.isExplosive(o.type)) validateExplosive(o, owner); // D47: every room, at load.
            if ("HoneyFungus".equals(o.type) || "FalseHoneyFungus".equals(o.type)) validateFungus(o, owner); // D63: every room, at load.
            if ("FallingPlatform".equals(o.type) && "branch".equals(o.prop("skin", ""))) validateBranch(o, owner); // D80: every room, at load.
            if ("Deadfall".equals(o.type)) validateDeadfall(o, owner); // D88: every room, at load.
            if ("Bramble".equals(o.type)) validateBramble(o, owner); // D89: every room, at load.
            if ("HangingHive".equals(o.type)) hiveFor(o, owner); // D90: every room, at load.
            if ("EmberFissure".equals(o.type) || "LanceRoot".equals(o.type)) checkedFissures.put(o.id, fissureFor(o, owner)); // D91, D129: every room, at load.
            if ("LegHold".equals(o.type)) legHoldFor(o, owner); // D128: every room, at load.
            if ("RollingTrunk".equals(o.type)) rollingTrunkFor(o, owner); // D221: every room, at load.
            if ("Snare".equals(o.type)) snareFor(o, owner); // D251: every room, at load.
            if ("BrambleChase".equals(o.type)) chaseFor(o, owner); // D252: every room, at load.
            if ("Beetle".equals(o.type)) validateBeetle(o, owner); // D100: every room, at load.
            if ("Boss".equals(o.type)) validateBoss(o, owner); // D157, D175: every room, at load.
            if ("Spider".equals(o.type)) validateSpider(o, owner); // D102: every room, at load.
            if ("Snail".equals(o.type)) validateSnail(o, owner); // D106: every room, at load.
            if ("Hedgehog".equals(o.type)) validateHedgehog(o, owner); // D221: every room, at load.
            if ("Magpie".equals(o.type)) validateMagpie(o, owner); // D221: every room, at load.
            if ("Wolf".equals(o.type)) validateWolf(o, owner); // D115: every room, at load.
            if ("FlyingBeetle".equals(o.type)) validateFlyingBeetle(o, owner); // D145: every room, at load.
            if ("MosquitoSwarm".equals(o.type)) validateSwarm(o, owner); // D151: every room, at load.
            if ("Owl".equals(o.type)) validateOwl(o, owner); // D250: every room, at load.
            if ("Trigger".equals(o.type) && !o.prop("target", "").isEmpty()) {
                TiledObject target = findMechanism(o);
                referencedMechanisms.add(target.id);
                if (roomLayout.owner(target) != owner)
                    throw new IllegalArgumentException("Trigger crosses room boundary: " + describe(o));
            } else if ("Trigger".equals(o.type)) for (TiledObject target : map.layer("SpawnPoints")) {
                if (("Actionable".equals(target.type) || "Escalator".equals(target.type)
                    || "Ladder".equals(target.type))
                    && o.name.equals(target.name) && roomLayout.owner(target) != owner)
                    throw new IllegalArgumentException("Trigger crosses room boundary: " + o.name);
            }
        }
        if (deadlines.isEmpty()) throw new IllegalArgumentException("Level needs a Deadline SpawnPoint");
        validateLadderClearance(); // D126: every room, at load.
        validateGatedExits(); // #852, D206: every room, at load.
        loadHintZones();
        for (TiledObject o : map.layer("Collisions")) roomLayout.owner(o);
        for (TiledObject o : map.layer("SpawnPoints")) {
            if ("Collectable".equals(o.type) && ItemType.fromMapName(o.name) == ItemType.COIN)
                authoredCoins.add(o.id);
            else if ("Collectable".equals(o.type) && ItemType.fromMapName(o.name) == ItemType.PAGE)
                authoredPages.add(o.id);
        }
        spawnObjects();
        addCollisions();

        startLeaves();
        startWind();
        for (int i = 0, fireflies = map.propInt("fireflies", 0); i < fireflies; i++) {
            ambience.add(Firefly.smallGlow(new Vector2(map.widthPx(), map.heightPx()), FIREFLY_LIGHT));
        }
        // The healer recipe's artifacts are level configuration read from the map, e.g. "BAT,MUSHROOM".
        // A mistyped name throws IllegalArgumentException from ItemType.fromMapName: failing loudly is intended.
        Set<ItemType> ingredients = EnumSet.noneOf(ItemType.class);
        for (String token : map.prop("ingredients", "").split(",")) {
            if (!token.isBlank()) ingredients.add(ItemType.fromMapName(token.trim()));
        }
        game.artifacts().requireForLevel(name, ingredients);
        parseBackground(map.prop("background", DEFAULT_BACKGROUND), background);

        placePlayer();
        placePortal();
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
        return map.propBool("healerBeforeBoss", false) && !fightCommitted && hasBossIn(currentRoom + 1);
    }

    /** True when the player's body has entered a map-authored out-of-play volume. */
    public boolean touchesDeadline(Rectangle playerBounds) {
        for (int i = 0, n = deadlines.size(); i < n; i++) if (playerBounds.overlaps(deadlines.get(i))) return true;
        return false;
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
        secureVisit();
        roomStartAmmo = rangedStock.count();
    }

    /** The healer's price in coins (D227). */
    public int coinPrice() { return coinPrice; }
    /** The coins Edgard can pay with: all he holds, from every level of the Forest (D227). */
    public int coinsHeld() { return game.coinsCollected(); }
    /** The level sells the elixir and Edgard's coins meet its price. */
    public boolean priceMet() { return coinPrice > 0 && coinsHeld() >= coinPrice; }
    /** The coins this level's map holds and how many of them are secured, for tests; the healer counts {@link #coinsHeld} (D227). */
    public int forestCoinTotal() { return authoredCoins.size(); }
    /**
     * The level-end count (D274, #980): the pages and the coins of this map, its cave side rooms included, and how many are secured. Call it after
     * {@link #keepPickups}, as the salute does, so that what was picked up on the way to the checkpoint counts. Coins come from the secured pickups, so
     * coins paid to the healer still count as found. Allocates once: the salute takes it once, never per frame.
     */
    public LevelFinds finds() {
        return new LevelFinds(game.artifacts().pagesSecured(name, authoredPages), authoredPages.size(), forestCoinsSecured(), authoredCoins.size());
    }
    public int forestCoinsSecured() {
        return (int) authoredCoins.stream().filter(keptPickups::contains).count();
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
        game.spendCoins(coinPrice);
        brewed = true;
        retryOffers.reset(); // the elixir is drunk: no counting, no offers (#763)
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
        currentRoom = wayBackRoom();
        activateRoom(nextPlayer, true);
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
        int coinsWanted = Math.max(0, coinPrice - coinsHeld());
        if (lacking.isEmpty() && coinsWanted == 0) return game.artifacts().requiredForLevel(name).isEmpty() ? 0 : healerRoom(); // a level that sells nothing sends him to its start, as before
        Set<ItemType> found = EnumSet.noneOf(ItemType.class);
        int coinsFound = 0;
        for (int room = roomLayout.linearCount - 1; room >= 0; room--) {
            for (TiledObject o : map.layer("SpawnPoints")) {
                if (!"Collectable".equals(o.type) || keptPickups.contains(o.id)) continue;
                ItemType type = ItemType.fromMapName(o.name);
                if (type == ItemType.PAGE) continue;
                int owner = roomLayout.owner(o);
                if (roomLayout.isSide(owner)) owner = roomLayout.decoyTo(owner).longRoom();
                if (owner != room) continue;
                if (type == ItemType.COIN) coinsFound++; else if (lacking.contains(type)) found.add(type);
            }
            if (found.containsAll(lacking) && coinsFound >= coinsWanted) return room;
        }
        return -1;
    }

    /** The coins of this level not taken yet, those in caves too. */
    public int untakenCoins() { return (int) authoredCoins.stream().filter(id -> !keptPickups.contains(id)).count(); }

    /** The room before the boss's, where the healer waits at its exit; 0 in a level with none. */
    public int healerRoom() {
        for (int room = 0; room < roomLayout.linearCount; room++) if (hasBossIn(room + 1)) return room;
        return 0;
    }

    public String roomName(int room) { return roomLayout.rooms.get(room).id(); }

    /** The level holds the boss in the room the hero is in. */
    public boolean inBossRoom() { return !inSideRoom() && hasBossIn(currentRoom); }

    /** The silver thread pulls the hero to the healer's room (#959): this room's gains are secured as a way out of it secures them. */
    public void pullToHealer(Player nextPlayer) {
        keepPickups();
        secureVisit();
        currentRoom = healerRoom();
        activateRoom(nextPlayer, true);
    }

    /** The name of the room before the boss's in the level {@code levelName}, where its healer waits; "" if it has none. Loads the map and drops it. */
    public static String healerRoomName(Assets assets, String levelName) {
        TiledMapData data = TiledMapData.load("tiles/" + levelName + ".tmx", assets);
        if (!data.propBool("healerBeforeBoss", false)) return "";
        RoomLayout layout = new RoomLayout(data);
        for (TiledObject o : data.layer("SpawnPoints")) {
            if (!"Boss".equals(o.type)) continue;
            int room = layout.owner(o);
            return room > 0 ? layout.rooms.get(room - 1).id() : "";
        }
        return "";
    }

    /** The coins taken so far in this level, secured or not: what a way out of it must remember. */
    public Set<Integer> keptCoinIds() {
        Set<Integer> out = new HashSet<>();
        for (int id : keptPickups) if (authoredCoins.contains(id)) out.add(id);
        return out;
    }

    /** A visit to a level that was left before (#959): its coins are taken already, and the healer, if any, has been met. */
    public void seedEarlier(Set<Integer> coins, boolean healerWasMet) {
        for (int id : coins) if (authoredCoins.contains(id)) keptPickups.add(id);
        healerMet |= healerWasMet;
    }

    /**
     * The coins of the level {@code levelName} not in {@code taken}, by main-route room in route order (a cave's coin counts for the room that
     * holds its portal), for the way back across levels. Loads the map and drops it again: room change only.
     */
    public static LinkedHashMap<String, Integer> untakenCoinRooms(Assets assets, String levelName, Set<Integer> taken) {
        TiledMapData data = TiledMapData.load("tiles/" + levelName + ".tmx", assets);
        RoomLayout layout = new RoomLayout(data);
        LinkedHashMap<String, Integer> out = new LinkedHashMap<>();
        for (int room = 0; room < layout.linearCount; room++) out.put(layout.rooms.get(room).id(), 0);
        for (TiledObject o : data.layer("SpawnPoints")) {
            if (!"Collectable".equals(o.type) || ItemType.fromMapName(o.name) != ItemType.COIN || taken.contains(o.id)) continue;
            int owner = layout.owner(o);
            if (layout.isSide(owner)) owner = layout.decoyTo(owner).longRoom();
            out.merge(layout.rooms.get(owner).id(), 1, Integer::sum);
        }
        return out;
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
        visits.replaceAll((room, visit) -> new Visit(Map.of(), visit.defeated(), Map.of(), Map.of()));
        currentRoom = wayBackRoom(); // the same rule as the healer's own way back (#959)
        activateRoom(nextPlayer, true);
    }

    /** Package-private for the tests that secure a room the way a forward exit does. */
    void secureVisit() { visits.put(currentRoom, snapshotVisit()); }

    /** What a room leaves behind as it is left: the room's monsters, its dead, its traps and every mutable owner. Allocates; room changes only. */
    private Visit snapshotVisit() {
        player.releaseCarriedForRoomSecure();
        Set<Integer> defeated = new HashSet<>(tripDefeated); // the dead of a side trip's snapshot stay dead while this room is still the same visit
        Visit previous = visits.get(currentRoom);
        if (previous != null) defeated.addAll(previous.defeated());
        roomEnemies.forEach((id, enemy) -> { if (enemy.isDefeated()) defeated.add(id); });
        Map<Integer, Bomb.Snapshot> traps = new HashMap<>();
        roomTraps.forEach((id, bomb) -> traps.put(id, bomb.snapshot()));
        Map<Integer, ObjectSnapshot> objectSnapshots = new HashMap<>();
        roomStateOwners.forEach((id, owner) -> {
            ObjectSnapshot snapshot = snapshotRoomObject(owner);
            if (snapshot != null) objectSnapshots.put(id, snapshot);
        });
        return new Visit(Map.copyOf(roomEnemies), Set.copyOf(defeated), Map.copyOf(traps), Map.copyOf(objectSnapshots));
    }

    private ObjectSnapshot snapshotRoomObject(WorldObject owner) {
        if (owner instanceof Carryable carryable) return new CarryableState(carryable.snapshot());
        if (owner instanceof Torch torch) return new TorchState(torch.getX(), torch.getY(),
            torch.intensity(), torch.isBurning(), torch.isRemoved());
        if (owner instanceof Wall wall) return new WallState(wall.isActive(), wall.isRemoved(), wall.getY(), wall.isRaised());
        if (owner instanceof Escalator escalator) return new EscalatorState(escalator.snapshot());
        if (owner instanceof FallingPlatform platform) return new FallingPlatformState(platform.snapshot());
        if (owner instanceof Ladder ladder) return new LadderState(ladder.snapshot());
        if (owner instanceof ExplosiveTrap trap) return new ExplosiveState(trap.snapshot());
        return null;
    }

    private void restoreRoomObjects() {
        Visit saved = visits.get(currentRoom);
        if (saved == null) return;
        saved.objects().forEach((id, snapshot) -> {
            WorldObject owner = roomStateOwners.get(id);
            if (owner == null) return;
            if (owner instanceof Carryable carryable && snapshot instanceof CarryableState state) {
                carryable.restore(state.value());
            } else if (owner instanceof Torch torch && snapshot instanceof TorchState state) {
                torch.position.set(state.x(), state.y());
                torch.restoreState(state.intensity(), state.burning());
                if (state.removed()) torch.removeFromParent();
            } else if (owner instanceof Wall wall && snapshot instanceof WallState state) {
                wall.restoreState(state.active(), state.removed(), state.y(), state.raised());
            } else if (owner instanceof Escalator escalator && snapshot instanceof EscalatorState state) {
                escalator.restore(state.value());
            } else if (owner instanceof FallingPlatform platform && snapshot instanceof FallingPlatformState state) {
                platform.restore(state.value());
            } else if (owner instanceof Ladder ladder && snapshot instanceof LadderState state) {
                ladder.restore(state.value());
            } else if (owner instanceof ExplosiveTrap trap && snapshot instanceof ExplosiveState state) {
                trap.restore(state.value());
            }
        });
        roomStateOwners.forEach((id, owner) -> {
            if (owner.isRemoved()) {
                objects.remove(owner);
                escalators.remove(owner);
                fallingPlatforms.remove(owner);
                collisionBlocks.remove(owner);
            }
        });
    }

    private void registerRoomStateOwner(int id, WorldObject owner) {
        if (roomStateOwners.put(id, owner) != null)
            throw new IllegalArgumentException("Duplicate mutable room-state object ID: " + id);
    }

    private boolean restoreRetainedObject(TiledObject o) {
        Visit saved = visits.get(currentRoom);
        if (saved == null) return false;
        if (saved.defeated().contains(o.id)) return true;
        Enemy<?> enemy = saved.enemies().get(o.id);
        if (revisiting && enemy != null) {
            enemy.revisit(player);
            roomEnemies.put(o.id, enemy);
            objects.add(enemy);
            return true;
        }
        return false;
    }

    /** A dormant exit has exactly one lever, or the room could never be left: fails the load otherwise (#852, D206). Mirrors {@code check_gated_exits} in {@code tools/check_tiled_links.py}. */
    private void validateGatedExits() {
        for (RoomLayout.Room room : roomLayout.rooms) {
            if (!room.dormantExit()) continue;
            int levers = 0;
            for (TiledObject o : map.layer("SpawnPoints"))
                if ("Trigger".equals(o.type) && String.valueOf(room.exitId()).equals(o.prop("target", "").trim())) levers++;
            if (levers != 1) throw new IllegalArgumentException("The dormant exit of room " + room.id() + " needs exactly one Trigger whose target is it, found " + levers);
        }
    }

    /** The room's exit is lever-gated or plain, and shut: every entry of a room starts here, so a death, a restart and a collection return close it again (#852, D206). Before the levers spawn. */
    private void resetGatedExit() {
        RoomLayout.Room room = roomLayout.rooms.get(currentRoom);
        gatedExitId = room.exit() != null && room.dormantExit() ? room.exitId() : -1;
        gatedExitKey = gatedExitId < 0 ? "" : "#" + gatedExitId;
        exitOpenClock = -1;
    }

    private void spawnObjects() {
        resetGatedExit();
        for (TiledObject o : map.layer("SpawnPoints")) {
            if ("Deadline".equals(o.type)) continue;
            if (roomLayout.owner(o) != currentRoom) continue;
            if (restoreRetainedObject(o)) continue;
            switch (o.type) {
                case "Player" -> {
                    player.position.set(o.x, o.y);
                    player.facingRight = true;
                }
                case "Collectable" -> spawnCollectable(o, ItemType.fromMapName(o.name));
                case "FireballRefill" -> {
                    if (!keptPickups.contains(o.id) && !(restoringTrip && pendingPickups.contains(o.id))) objects.add(new com.jlogicsoftware.kimeria.entity.items.FireballRefill(this, game, o.id, o.x, o.y));
                }
                case "Bat" -> {
                    boolean vertical = o.propBool("isVertical", false);
                    Bat bat = new Bat(assets, game, o.x, o.y, o.width, o.height, vertical,
                        o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    bat.setPlayer(player);
                    bat.setLevel(this);
                    objects.add(bat);
                    roomEnemies.put(o.id, bat);
                }
                case "Checkpoint" -> objects.add(new Checkpoint(o.x, o.y, o.width, o.height));
                case "Beetle" -> {
                    Beetle beetle = new Beetle(assets, game, o.x, o.y, o.width, o.height,
                        o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    beetle.setPlayer(player);
                    beetle.setLevel(this);
                    objects.add(beetle);
                    roomEnemies.put(o.id, beetle);
                }
                case "FlyingBeetle" -> {
                    FlyingBeetle beetle = new FlyingBeetle(assets, game, o.x, o.y, o.width, o.height,
                        o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    beetle.setPlayer(player);
                    beetle.setLevel(this);
                    beetle.flyOver(monsterFloors());
                    objects.add(beetle);
                    roomEnemies.put(o.id, beetle);
                }
                case "MosquitoSwarm" -> {
                    MosquitoSwarm swarm = new MosquitoSwarm(assets, game, o.x, o.y, o.propBool("isVertical", false),
                        o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    swarm.setPlayer(player);
                    swarm.setLevel(this);
                    objects.add(swarm);
                    roomEnemies.put(o.id, swarm);
                }
                case "Spider" -> {
                    Spider spider = o.polyline != null ? new Spider(assets, game, Spider.Route.trace(o.polyline, spiderSolids()))
                        : new Spider(assets, game, o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    spider.setPlayer(player);
                    spider.setLevel(this);
                    objects.add(spider);
                    roomEnemies.put(o.id, spider);
                }
                case "Snail" -> {
                    Snail snail = new Snail(assets, game, o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    snail.setPlayer(player);
                    snail.setLevel(this);
                    objects.add(snail);
                    roomEnemies.put(o.id, snail);
                }
                case "Hedgehog" -> {
                    Hedgehog hedgehog = new Hedgehog(assets, game, o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    hedgehog.setPlayer(player);
                    hedgehog.setLevel(this);
                    objects.add(hedgehog);
                    roomEnemies.put(o.id, hedgehog);
                }
                case "Magpie" -> {
                    boolean trunkLeft = "left".equals(o.prop("trunk", ""));
                    objects.add(new MagpieBough(assets, o.x, o.y + Magpie.FRAME_HEIGHT, Magpie.FRAME_WIDTH, trunkLeft, Magpie.PERCH_ROCK.equals(o.prop("perch", ""))));
                    Magpie magpie = new Magpie(assets, game, o.x, o.y, o.width, o.height, trunkLeft);
                    magpie.setPlayer(player);
                    magpie.setLevel(this);
                    objects.add(magpie);
                    roomEnemies.put(o.id, magpie);
                }
                case "Wolf" -> {
                    Wolf wolf = o.polyline != null ? new Wolf(assets, game, Wolf.Route.trace(o.polyline))
                        : new Wolf(assets, game, o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    wolf.setPlayer(player);
                    wolf.setLevel(this);
                    objects.add(wolf);
                    roomEnemies.put(o.id, wolf);
                }
                case "Owl" -> {
                    boolean trunkLeft = "left".equals(o.prop("trunk", ""));
                    if (!Owl.PERCH_ROCK.equals(o.prop("perch", ""))) objects.add(new OwlBough(assets, o.x, o.y + Owl.FRAME_HEIGHT, Owl.FRAME_WIDTH, trunkLeft));
                    Owl owl = new Owl(assets, game, o.x, o.y, o.width, o.height, trunkLeft, Owl.parsePhase(o.prop("phase", "")));
                    owl.setPlayer(player);
                    owl.setLevel(this);
                    objects.add(owl);
                    roomEnemies.put(o.id, owl);
                }
                case "YellowMob" -> {
                    YellowMob mob = new YellowMob(assets, game, o.x, o.y, o.width, o.height,
                        o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    mob.setRhythmSeed((int) o.propFloat("rhythm", o.id)); // D173
                    mob.setPlayer(player);
                    mob.setLevel(this);
                    objects.add(mob);
                    roomEnemies.put(o.id, mob);
                }
                case "Boss" -> {
                    boss = new Boss(assets, game, this, o.x, o.y, bossArena(o, currentRoom));
                    boss.setPlayer(player);
                    objects.add(boss);
                }
                case "RedMob" -> {
                    RedMob mob = new RedMob(assets, game, o.x, o.y, o.width, o.height,
                        o.propFloat("offNeg", 0), o.propFloat("offPos", 0));
                    mob.setRhythmSeed((int) o.propFloat("rhythm", o.id)); // D173
                    mob.setPlayer(player);
                    mob.setLevel(this);
                    objects.add(mob);
                    roomEnemies.put(o.id, mob);
                }
                case "Bomb" -> {
                    Bomb bomb = new Bomb(assets, game, this::queueSpawn, blast -> {
                        if (blast.overlaps(player.hitboxBoundsInto(trapHeroScratch))) player.collidedWithActor(false);
                        shakeAfterBlast(ScreenShake.BLAST_AMPLITUDE_PX, ScreenShake.BLAST_SECONDS);
                    }, o.x, o.y, o.width, o.height);
                    Visit saved = visits.get(currentRoom);
                    if (saved != null && saved.traps().containsKey(o.id)) bomb.restore(saved.traps().get(o.id));
                    roomTraps.put(o.id, bomb);
                    if (!bomb.isRemoved()) objects.add(bomb);
                }
                case "Torch" -> {
                    int intensity = (int) o.propFloat("Intensity", 80);
                    Torch torch = new Torch(assets, o.x + o.width / 2f, o.y + o.height / 2f, o.width, o.height, intensity, "");
                    objects.add(torch);
                    registerRoomStateOwner(o.id, torch);
                }
                case "Stone", "CarryableTorch" -> {
                    Carryable carryable = new Carryable(this, o.id,
                        "Stone".equals(o.type) ? Carryable.Kind.STONE : Carryable.Kind.TORCH, o.x, o.y);
                    carryable.setRespawns(o.propBool("respawn", false));
                    objects.add(carryable);
                    registerRoomStateOwner(o.id, carryable);
                }
                case "Trigger" -> {
                    Trigger trigger = new Trigger(o.id, o.x, o.y, o.width, o.height, triggerKey(o));
                    trigger.throwActivated = o.propBool("throwActivated", false);
                    trigger.throwReach = o.propFloat("throwReach", 0);
                    objects.add(trigger);
                    triggers.add(trigger);
                }
                case "Actionable" -> spawnActionable(o);
                case "Ladder" -> {
                    Ladder ladder = new Ladder(assets, o.x, o.y, o.width, o.height, mechanismKey(o),
                        o.propFloat("dropDistance", 0));
                    ladders.add(ladder);
                    objects.add(ladder);
                    // Resolve the ladder top before the floor platform underneath it, so a
                    // falling player lands on the nearest support instead of the lower floor.
                    collisionBlocks.add(0, ladder.topSupport());
                    if (o.propFloat("dropDistance", 0) > 0) registerRoomStateOwner(o.id, ladder);
                }
                case "Escalator" -> {
                    Escalator escalator = new Escalator(assets, o.x, o.y, o.width, o.height,
                        o.propBool("isVertical", false), o.propFloat("offNeg", 0), o.propFloat("offPos", 0), mechanismKey(o), o.propBool("running", true),
                        o.propBool("startNeg", false));
                    escalators.add(escalator);
                    registerRoomStateOwner(o.id, escalator);
                }
                case "BossLift" -> {
                    BossLift lift = new BossLift(assets, o.x, o.y, o.width, o.height);
                    escalators.add(lift);
                    bossLifts.add(lift);
                }
                case "FallingPlatform" -> {
                    FallingPlatform platform = new FallingPlatform(assets, o.x, o.y, o.width, o.height, this::queueSpawn, game.trapWarnings(),
                        FallingPlatform.Skin.fromMap(o.prop("skin", "")), o.propBool("mirror", false));
                    platform.onGiveWay(() -> platformGaveWay(platform));
                    fallingPlatforms.add(platform);
                    registerRoomStateOwner(o.id, platform);
                }
                case "FallingBranch", "FallingStone" -> spawnFallingTrap(o);
                case "ThornRoot", "ThornTuft" -> {
                    ThornTrap thorn = ThornTrap.fromMap(assets, game.trapWarnings(), o,
                        () -> player.canLeaveRoom() ? player.hitboxBoundsInto(trapHeroScratch) : null, () -> player.collidedWithActor(false));
                    thorn.onSpring(() -> thornSprung(thorn));
                    objects.add(thorn);
                }
                case "ExplosiveStump", "ExplosiveRoot" -> {
                    ExplosiveTrap trap = ExplosiveTrap.fromMap(assets, game.trapWarnings(), o,
                        () -> player.canLeaveRoom() ? player.hitboxBoundsInto(trapHeroScratch) : null, () -> player.collidedWithActor(false),
                        this::explosiveBlast);
                    objects.add(trap);
                    registerRoomStateOwner(o.id, trap);
                }
                case "Deadfall" -> objects.add(DeadfallTrap.fromMap(assets, game.trapWarnings(), o,
                    () -> player.canLeaveRoom() ? player.hitboxBoundsInto(trapHeroScratch) : null, () -> player.collidedWithActor(false),
                    deadfallListener));
                case "Puffball" -> {
                    Puffball puffball = Puffball.fromMap(assets, o, game.trapWarnings(), describe(o));
                    requireSafeSetting(o, puffball, puffball.cloudBounds());
                    puffball.onRelease(() -> puffballSound(puffball));
                    objects.add(puffball);
                }
                case "Bramble" -> {
                    Bramble bramble = Bramble.fromMap(assets, o, game.trapWarnings(), describe(o)); // placement checked at load (D89)
                    bramble.onCues(() -> brambleSound(bramble, BRAMBLE_RUSTLE_SOUND), () -> brambleSound(bramble, BRAMBLE_LASH_SOUND));
                    objects.add(bramble);
                }
                case "HangingHive" -> spawnHive(o);
                case "EmberFissure", "LanceRoot" -> spawnFissure(o);
                case "LegHold" -> {
                    LegHold legHold = legHoldFor(o, currentRoom);
                    legHold.onWarning(() -> legHoldSound(legHold, LEGHOLD_RATTLE_SOUND));
                    legHold.onSnap(() -> legHoldSound(legHold, LEGHOLD_SNAP_SOUND));
                    objects.add(legHold);
                }
                case "RollingTrunk" -> objects.add(rollingTrunkFor(o, currentRoom));
                case "Snare" -> {
                    Snare snare = snareFor(o, currentRoom);
                    snare.setPlayer(player);
                    snare.onWhip(() -> snareSound(snare, SNARE_WHIP_SOUND));
                    snare.onFray(() -> snareSound(snare, SNARE_FRAY_SOUND));
                    snare.onCut(() -> snareSound(snare, SNARE_CUT_SOUND));
                    objects.add(snare);
                }
                case "BrambleChase" -> objects.add(chase = chaseFor(o, currentRoom));
                case "HoneyFungus" -> {
                    HoneyFungus fungus = HoneyFungus.fromMap(assets, game.trapWarnings(), o, this::fungusHero);
                    fungus.onBurst(this::sporePuff);
                    objects.add(fungus);
                }
                case "FalseHoneyFungus" -> {
                    FalseHoneyFungus fungus = FalseHoneyFungus.fromMap(assets, game.trapWarnings(), o, this::fungusHero);
                    requireSafeSetting(o, fungus, fungus.cloudBounds());
                    fungus.onBurst(this::sporePuff);
                    objects.add(fungus);
                }
                case "Decor" -> decor.add(Decor.fromMap(assets, o, describe(o)));
                case "HangingVine" -> vines.add(HangingVine.fromMap(assets, o, describe(o)));
                case "ThornVine" -> {
                    ThornVine vine = ThornVine.fromMap(assets, o, describe(o));
                    float reach = vine.length() + ThornVine.LETHAL_HALF_WIDTH;
                    requireSafeSetting(o, vine, new Rectangle(vine.anchorX() - reach, vine.anchorY(), 2 * reach, reach));
                    objects.add(vine);
                }
                default -> {
                }
            }
        }
        spawnLevers();
    }

    /** The hero at the decoy's start is the hero's start body in its 48 px box; it must stand clear of the decoy or it would send him back at once (D205). */
    private static final float DECOY_START_CLEAR = 24;

    private void validateDecoy(RoomLayout.Decoy decoy) {
        if (bodyGap(decoy.start(), decoy.rect()) < DECOY_START_CLEAR)
            throw new IllegalArgumentException("The hero at the decoy start of " + decoy.side() + " stands less than " + DECOY_START_CLEAR + " px from the decoy: it would send him back at once");
        // #872: the side room's way back opens beside the hero's start, so his respawn there must not touch it either.
        if (bodyGap(roomLayout.rooms.get(decoy.sideRoom()).entrance(), decoy.back()) < DECOY_START_CLEAR)
            throw new IllegalArgumentException("The hero at the start of " + decoy.side() + " stands less than " + DECOY_START_CLEAR + " px from its return portal: it would send him back at once");
    }

    /** The distance from the hero's body, standing with his 48 px box at {@code start}, to {@code rect}: 0 when they touch or overlap (load-time check). */
    private static float bodyGap(Vector2 start, Rectangle rect) {
        float bx = start.x + Player.BODY_OFFSET_X, by = start.y + Player.BODY_OFFSET_Y;
        float dx = Math.max(Math.max(bx - (rect.x + rect.width), rect.x - (bx + Player.BODY_WIDTH)), 0), dy = Math.max(Math.max(by - (rect.y + rect.height), rect.y - (by + Player.BODY_HEIGHT)), 0);
        return (float) Math.hypot(dx, dy);
    }

    /** D89: the bramble's root is against a solid face over its band, and the tip end has floor and room to stand beyond it. */
    private void validateBramble(TiledObject o, int owner) {
        Bramble bramble = Bramble.fromMap(assets, o, game.trapWarnings(), describe(o));
        List<Rectangle> solids = new ArrayList<>(), floors = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions")) {
            if ("QuickSand".equals(c.type)) continue;
            Rectangle r = new Rectangle(c.x, c.y, c.width, c.height);
            floors.add(r);
            if (!"Platform".equals(c.type)) solids.add(r);
        }
        String problem = Bramble.placementProblem(new Rectangle(o.x, o.y, o.width, o.height), bramble.rootRight(), solids, floors);
        if (problem != null) throw new IllegalArgumentException("Bramble " + describe(o) + ": " + problem);
        requireSafeSetting(o, bramble, bramble.fullBounds(), owner);
    }

    /** The puffball's clocked release is heard only while the puffball is inside the camera view (#445): off screen it must not puff every period. */
    private void puffballSound(Puffball puffball) {
        if (game.playSounds() && puffballInView(puffball)) game.playSound(PUFFBALL_BURST_SOUND);
    }

    /** True when {@code box} is within the camera's visible world rect: a cue that is heard only while it is on screen (D89, D90). */
    public boolean inCameraView(Rectangle box) {
        Rectangle view = visibleWorldRect.get();
        return view != null && view.width > 0 && view.height > 0 && view.overlaps(box);
    }

    boolean puffballInView(Puffball puffball) {
        Rectangle view = visibleWorldRect.get();
        return view != null && view.width > 0 && view.height > 0 && puffball.inView(view);
    }

    /** Both honey fungi burst with this one sound (D63: it must not tell which one kills); the hero's own trigger puts them in view. */
    private void sporePuff() {
        if (game.playSounds()) game.playSound(SPORE_PUFF_SOUND);
    }

    /** The thorns turn lethal (#446): one sound for the root and the tuft; the root also throws a few specks from its mound. */
    public void thornSprung(ThornTrap thorn) {
        if (game.playSounds()) game.playSound(THORN_SPRING_SOUND);
        if (thorn.kind() == ThornTrap.Kind.ROOT)
            fx.thornSpecks(thorn.position.x + thorn.size.x / 2f, thorn.position.y + thorn.size.y);
    }

    /** A stump or a root goes off (D47): its sound, then the jolt for a hero it did not kill (#448). */
    private void explosiveBlast() {
        if (game.playSounds()) game.playSound("explosion");
        shakeAfterBlast(ScreenShake.BLAST_AMPLITUDE_PX, ScreenShake.BLAST_SECONDS);
    }

    /** A falling platform starts to drop (#444, D93): the crack, hit or miss, and splinters from the break. */
    public void platformGaveWay(FallingPlatform platform) {
        if (game.playSounds()) game.playSound(PLATFORM_CRACK_SOUND);
        fx.splinters(platform.getX() + platform.getWidth() / 2f, platform.getY() + platform.getHeight() * PLATFORM_CRACK_DEPTH,
            platform.getY() + platform.getHeight(), platform.skin() == FallingPlatform.Skin.BRANCH);
    }

    /** A bramble cue is heard only while the bramble is inside the camera view: a clocked trap off screen must not tick every period. */
    private void brambleSound(Bramble bramble, String sound) {
        if (game.playSounds() && brambleInView(bramble)) game.playSound(sound);
    }

    /** True while any part of the bramble's box is inside the camera's visible world rect (D89). */
    boolean brambleInView(Bramble bramble) {
        Rectangle view = visibleWorldRect.get();
        return view != null && view.width > 0 && view.height > 0 && bramble.boxOverlaps(view);
    }

    /**
     * A rhythmic trap's danger area must lie inside its room and must never cover a place the hero has to stand:
     * the entrance (every retry restarts at the authored phase), the room exit or a checkpoint.
     */
    private void requireSafeSetting(TiledObject o, LethalHazard hazard, Rectangle area) {
        requireSafeSetting(o, hazard, area, currentRoom);
    }

    private void requireSafeSetting(TiledObject o, LethalHazard hazard, Rectangle area, int owner) {
        if (!currentRoomBoundsOf(area))
            throw new IllegalArgumentException(o.type + " " + describe(o) + ": its danger area leaves the room");
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        var box = player.hitbox;
        if (hazard.everLethalIn(new Rectangle(room.entrance().x + box.offsetX, room.entrance().y + box.offsetY, box.width, box.height)))
            throw new IllegalArgumentException(o.type + " " + describe(o) + ": its danger area covers the room entrance");
        if (room.exit() != null && hazard.everLethalIn(room.exit()))
            throw new IllegalArgumentException(o.type + " " + describe(o) + ": its danger area covers the room exit");
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner
                && hazard.everLethalIn(new Rectangle(other.x, other.y, other.width, other.height)))
                throw new IllegalArgumentException(o.type + " " + describe(o) + ": its danger area covers a checkpoint");
    }

    /**
     * FallingBranch / FallingStone (D45, #232). Properties: {@code zoneX, zoneY, zoneWidth, zoneHeight} (the
     * trigger zone, absolute world px, required, inside this room); stone only: {@code skin} (default forest) and {@code ahead} (it strikes ahead of a runner, #945). A stone's y is where its lip hangs (#792); {@code lipTop} was removed.
     * The object's own rectangle is the hanging position and the lethal footprint; it falls to the first solid
     * (Collisions layer, not QuickSand) below it. Traps are rebuilt with every room activation, so retry,
     * Restart Level and room re-entry all re-arm them.
     */
    private void spawnFallingTrap(TiledObject o) {
        FallingTrapLayout.Spec spec = FallingTrapLayout.validate(o, roomLayout, currentRoom, map, game.logicalResolution().y);
        java.util.function.Supplier<Rectangle> hero = () -> player.hitboxBoundsInto(trapHeroScratch);
        java.util.function.BooleanSupplier grounded = () -> player.isOnGround();
        Runnable kill = () -> player.collidedWithActor(false);
        float x = spec.body().x + spec.body().width / 2f;
        float floor = spec.landing(), width = spec.body().width;
        FallingTrap trap;
        if (spec.stone()) {
            trap = new FallingStone(assets, spec.skin(), spec.ahead(), spec.body(), spec.zone(), spec.landing(), spec.lipTop(), game.trapWarnings(), hero, grounded, kill);
            trap.onImpact(() -> {
                groundShake(x, HangingVine.STONE_STRENGTH);
                fx.stoneImpact(x, floor, width);
                fx.shake().start(ScreenShake.STONE_AMPLITUDE_PX, ScreenShake.STONE_SECONDS);
                if (game.playSounds()) game.playSound(STONE_IMPACT_SOUND);
            });
        } else {
            trap = new FallingBranch(assets, spec.body(), spec.zone(), spec.landing(), game.trapWarnings(), hero, grounded, kill);
            // D155: lighter than the stone, with no shake and no swaying vines.
            trap.onImpact(() -> {
                fx.branchImpact(x, floor, width);
                if (game.playSounds()) game.playSound(BRANCH_IMPACT_SOUND);
            });
        }
        objects.add(trap);
    }

    /**
     * The hanging hive (#365, D90), built and checked for the room {@code owner}: its stingers stop on the first solid under
     * its mouth in that room; a moving or switchable solid in the band fails, the band stays inside the room and never covers
     * the entrance, the exit or a checkpoint (D46's rule). Called for every room at load and again when the room spawns.
     */
    private HangingHive hiveFor(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        float floor = HangingHive.floorBelow(o, map.layer("Collisions"), room);
        HangingHive hive = HangingHive.fromMap(assets, o, game.trapWarnings(), floor, describe(o));
        String moving = HangingHive.movingSolidProblem(o, map.layer("SpawnPoints"), floor);
        if (moving != null) throw new IllegalArgumentException("HangingHive " + describe(o) + ": " + moving);
        Rectangle column = hive.columnInto(new Rectangle());
        if (column.x < room.x || column.x + column.width > room.x + room.width || column.y < room.y || column.y + column.height > room.y + room.height)
            throw new IllegalArgumentException("HangingHive " + describe(o) + ": its danger area leaves the room");
        requireSafeSetting(o, hive, column, owner);
        return hive;
    }

    private void spawnHive(TiledObject o) {
        HangingHive hive = hiveFor(o, currentRoom);
        hive.onWarning(() -> hiveSound(hive, HIVE_BUZZ_SOUND));
        hive.onRelease(() -> hiveSound(hive, STINGER_RAIN_SOUND));
        hive.onKnockDown(() -> hiveSound(hive, HIVE_FALL_SOUND));
        objects.add(hive);
    }

    /** A hive's sound is heard only while the hive or its band is inside the camera view: a clocked trap off screen must not buzz. */
    private void hiveSound(HangingHive hive, String sound) {
        if (game.playSounds() && hiveInView(hive)) game.playSound(sound);
    }

    /** True while the hive's frame or the column its band can cover overlaps the camera's visible world rect (D90). */
    boolean hiveInView(HangingHive hive) {
        Rectangle view = visibleWorldRect.get();
        return view != null && view.width > 0 && view.height > 0
            && hive.extentInto(hiveViewScratch).overlaps(view);
    }

    /**
     * The ember fissure (#366, D91), built and checked for the room {@code owner}: it stands on a solid floor, a solid block
     * above may cut its column (one-way platforms do not), no moving or switchable solid stands in the column, and the column
     * stays inside the room and never covers the entrance, the exit or a checkpoint (D46's rule). Called for every room at
     * load; the result is kept in {@code checkedFissures}, so a spawn does not check again.
     */
    private EmberFissure fissureFor(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<TiledObject> collisions = new ArrayList<>();
        List<Rectangle> floors = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions")) {
            if (c.x + c.width <= room.x || c.x >= room.x + room.width) continue;
            collisions.add(c);
            if (!"QuickSand".equals(c.type) && !"Platform".equals(c.type)) floors.add(new Rectangle(c.x, c.y, c.width, c.height));
        }
        EmberFissure fissure = "LanceRoot".equals(o.type) ? LanceRoot.fromMap(assets, o, game.trapWarnings(), collisions, describe(o))
            : EmberFissure.fromMap(assets, o, game.trapWarnings(), collisions, describe(o));
        String problem = EmberFissure.floorProblem(o, floors);
        if (problem == null) problem = EmberFissure.movingSolidProblem(o, map.layer("SpawnPoints"), fissure.columnHeight());
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + ": " + problem);
        Rectangle column = fissure.columnInto(new Rectangle());
        if (column.x < room.x || column.x + column.width > room.x + room.width || column.y < room.y || column.y + column.height > room.y + room.height)
            throw new IllegalArgumentException(o.type + " " + describe(o) + ": its danger area leaves the room");
        requireSafeSetting(o, fissure, column, owner);
        return fissure;
    }

    private void spawnFissure(TiledObject o) {
        EmberFissure checked = checkedFissures.get(o.id);
        if (checked == null) { checked = fissureFor(o, currentRoom); checkedFissures.put(o.id, checked); } // added to the map after load (tests)
        boolean root = "LanceRoot".equals(o.type);
        EmberFissure fissure = root ? new LanceRoot(assets, o.x, o.y, game.trapWarnings(), checked.period(), checked.phase(), checked.jetSeconds(), checked.columnHeight())
            : new EmberFissure(assets, o.x, o.y, game.trapWarnings(), checked.period(), checked.phase(), checked.jetSeconds(), checked.columnHeight());
        fissure.onWarning(() -> fissureSound(fissure, root ? ROOT_CREAK_SOUND : FISSURE_RUMBLE_SOUND));
        fissure.onJet(() -> fissureSound(fissure, root ? ROOT_THRUST_SOUND : EMBER_JET_SOUND));
        objects.add(fissure);
    }

    /**
     * The leg-hold (#561, D128), built and checked for the room {@code owner}: the floor and headroom of {@link LegHold#problem},
     * its snapped arch inside the room and never over the entrance, the exit or a checkpoint. Called for every room at load and
     * again at each spawn (it has no state to keep: the hero supplier is the live one).
     */
    private LegHold legHoldFor(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<TiledObject> collisions = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions")) if (c.x + c.width > room.x && c.x < room.x + room.width) collisions.add(c);
        LegHold legHold = LegHold.fromMap(assets, game.trapWarnings(), o, () -> player.canLeaveRoom() ? player.hitboxBoundsInto(trapHeroScratch) : null, describe(o));
        String problem = LegHold.problem(o, collisions);
        if (problem != null) throw new IllegalArgumentException("LegHold " + describe(o) + ": " + problem);
        requireSafeSetting(o, legHold, legHold.snapBoxInto(new Rectangle()), owner);
        return legHold;
    }

    /**
     * The rolling trunk (#951, D221), built and checked for the room {@code owner}: {@link RollingTrunk#problem} reads the floor it
     * rolls on, its hollows, the trigger line and the standing places. Called for every room at load and again at each spawn.
     */
    private RollingTrunk rollingTrunkFor(TiledObject o, int owner) {
        return RollingTrunk.fromMap(assets, game.trapWarnings(), o, map.layer("Collisions"), map.layer("SpawnPoints"), roomLayout.rooms.get(owner).bounds(),
            standingPlaces(owner), () -> player.canLeaveRoom() ? player.hitboxBoundsInto(trapHeroScratch) : null, trunkListener, describe(o));
    }

    /** True while the trunk's sprite box is inside the camera's view (D93: nothing off screen is heard or shakes the picture). */
    private boolean trunkInView(RollingTrunk trunk) {
        Rectangle view = visibleWorldRect.get();
        return view != null && view.width > 0 && view.height > 0 && trunk.extentInto(fissureViewScratch).overlaps(view);
    }

    private void trunkSound(RollingTrunk trunk, String sound) {
        if (game.playSounds() && trunkInView(trunk)) game.playSound(sound);
    }

    /**
     * The snare (#956, D251), built and checked for the room {@code owner}: {@link Snare#fromMap}'s strict properties and size, the floor, the
     * headroom and the tree's picture inside the room of {@link Snare#problem}, and the loop never over the entrance, the exit or a checkpoint.
     * The snare never kills, so these are about where it stands, not what it does. Called for every room at load and again at each spawn.
     */
    private Snare snareFor(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<TiledObject> collisions = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions")) if (c.x + c.width > room.x && c.x < room.x + room.width) collisions.add(c);
        Snare snare = Snare.fromMap(assets, o, describe(o));
        String problem = Snare.problem(o, snare.bendsLeft(), collisions, room);
        if (problem != null) throw new IllegalArgumentException("Snare " + describe(o) + ": " + problem);
        Rectangle loop = snare.loopBoxInto(new Rectangle());
        RoomLayout.Room layout = roomLayout.rooms.get(owner);
        var box = player.hitbox;
        if (loop.overlaps(new Rectangle(layout.entrance().x + box.offsetX, layout.entrance().y + box.offsetY, box.width, box.height)))
            throw new IllegalArgumentException("Snare " + describe(o) + ": its loop covers the room entrance");
        if (layout.exit() != null && loop.overlaps(layout.exit())) throw new IllegalArgumentException("Snare " + describe(o) + ": its loop covers the room exit");
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner && loop.overlaps(new Rectangle(other.x, other.y, other.width, other.height)))
                throw new IllegalArgumentException("Snare " + describe(o) + ": its loop covers a checkpoint");
        return snare;
    }

    /** The bramble chase (#957, D252), built and checked for the room {@code owner}. Called for every room at load and again at each spawn. */
    private BrambleChase chaseFor(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        List<TiledObject> others = new ArrayList<>();
        for (TiledObject other : map.layer("SpawnPoints")) if (other != o && !"Deadline".equals(other.type) && roomLayout.owner(other) == owner) others.add(other);
        var box = player.hitbox;
        Rectangle entrance = new Rectangle(room.entrance().x + box.offsetX, room.entrance().y + box.offsetY, box.width, box.height);
        float start = BrambleChase.startOf(o, describe(o));
        String problem = BrambleChase.problem(o, start, room.bounds(), room.side(), entrance, room.exit(), others, map.layer("Collisions"));
        if (problem != null) throw new IllegalArgumentException("BrambleChase " + describe(o) + ": " + problem);
        return new BrambleChase(assets, o, start, BrambleChase.tornFloor(o.x + o.width, entrance, map.layer("Collisions")), room.bounds(), game.trapWarnings(),
            () -> player.canLeaveRoom() ? player.hitboxBoundsInto(trapHeroScratch) : null, chaseListener);
    }

    /** The snare's sounds are heard only while its picture is inside the camera view (D93). */
    private void snareSound(Snare snare, String sound) {
        Rectangle view = visibleWorldRect.get();
        if (game.playSounds() && view != null && view.width > 0 && view.height > 0 && snare.extentInto(fissureViewScratch).overlaps(view)) game.playSound(sound);
    }

    /** The leg-hold's sounds are heard only while its frame or its specks' reach is inside the camera view (D93). */
    private void legHoldSound(LegHold legHold, String sound) {
        Rectangle view = visibleWorldRect.get();
        if (game.playSounds() && view != null && view.width > 0 && view.height > 0 && legHold.extentInto(fissureViewScratch).overlaps(view)) game.playSound(sound);
    }

    /** A fissure's sound is heard only while its frame or column is inside the camera view: a clocked trap off screen is silent. */
    private void fissureSound(EmberFissure fissure, String sound) {
        if (game.playSounds() && fissureInView(fissure)) game.playSound(sound);
    }

    /** True while the fissure's frame or the column its jet can cover overlaps the camera's visible world rect (D91). */
    boolean fissureInView(EmberFissure fissure) {
        Rectangle view = visibleWorldRect.get();
        return view != null && view.width > 0 && view.height > 0 && fissure.extentInto(fissureViewScratch).overlaps(view);
    }

    /** A falling stone landed at {@code x}: every scenery vine within reach sways, unless the Screen shake option is off. */
    private void groundShake(float x, float strength) {
        if (!fx.shake().enabled()) return;
        for (int i = 0; i < vines.size(); i++) vines.get(i).shake(x, strength);
    }

    /** Proximity traps (D44) fail at load when they could not be jumped, float, or start triggered. */
    private void validateThorn(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        Rectangle entranceBody = new Rectangle(room.entrance().x + player.hitbox.offsetX, room.entrance().y + player.hitbox.offsetY,
            player.hitbox.width, player.hitbox.height);
        String problem = ThornTrap.problem(o, map.layer("Collisions"), map.layer("SpawnPoints"), room.bounds(), entranceBody);
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /** The hero's body box for the honey fungi, or null while the hero cannot be hurt (the thorn traps' rule). */
    private Rectangle fungusHero() {
        return player.canLeaveRoom() ? player.hitboxBoundsInto(fungusHeroScratch) : null;
    }

    /** Honey fungi (D63) fail at load without open floor and a bypass, or with the zone over the entrance, or a lethal cloud near a standing place. */
    private void validateFungus(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        Map<String, Rectangle> standing = new java.util.LinkedHashMap<>();
        standing.put("entrance", new Rectangle(room.entrance().x + player.hitbox.offsetX, room.entrance().y + player.hitbox.offsetY,
            player.hitbox.width, player.hitbox.height));
        if (room.exit() != null) standing.put("exit", room.exit());
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner)
                standing.put("checkpoint [" + other.id + "]", new Rectangle(other.x, other.y, other.width, other.height));
        String problem = FungusTrap.problem(o, "FalseHoneyFungus".equals(o.type), map.layer("Collisions"), map.layer("SpawnPoints"), room.bounds(), standing);
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * Explosive traps (D47) fail at load when they have no bypass (open floor and headroom around them) or when their
     * blast square leaves the room or covers the entrance, the room exit or a checkpoint.
     */
    private void validateExplosive(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        Map<String, Rectangle> standing = new java.util.LinkedHashMap<>();
        standing.put("entrance", new Rectangle(room.entrance().x + player.hitbox.offsetX, room.entrance().y + player.hitbox.offsetY,
            player.hitbox.width, player.hitbox.height));
        if (room.exit() != null) standing.put("exit", room.exit());
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner)
                standing.put("checkpoint [" + other.id + "]", new Rectangle(other.x, other.y, other.width, other.height));
        String problem = ExplosiveTrap.problem(o, map.layer("Collisions"), map.layer("SpawnPoints"), room.bounds(), standing);
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The trip-line deadfall (D88) fails at load without its floor run and free swing, with its vine under the entrance, or
     * with its log passing a standing place at body height.
     */
    private void validateDeadfall(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        Map<String, Rectangle> standing = new java.util.LinkedHashMap<>();
        standing.put("entrance", new Rectangle(room.entrance().x + player.hitbox.offsetX, room.entrance().y + player.hitbox.offsetY,
            player.hitbox.width, player.hitbox.height));
        if (room.exit() != null) standing.put("exit", room.exit());
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner)
                standing.put("checkpoint [" + other.id + "]", new Rectangle(other.x, other.y, other.width, other.height));
        String problem = DeadfallTrap.problem(o, map.layer("Collisions"), map.layer("SpawnPoints"), room.bounds(), standing);
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /** The beetle (D100) fails at load when its range and blast leave the room, its floor has a gap, or a burst could cover a standing place. */
    private void validateBeetle(TiledObject o, int owner) {
        String problem = Beetle.problem(o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0), monsterFloors(),
            roomLayout.rooms.get(owner).bounds(), standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The flying beetle (D145, D146) fails at load when its route leaves the room or the camera's view, meets a platform or a
     * solid too tall to fly over, a hanging object or anything a moving one passes through, runs lower or higher than its
     * allowed height over a surface, or lets a burst or a dive reach a standing place.
     */
    /**
     * The owl (D250) fails at load without a {@code trunk} side or with a {@code phase} that is not a number of seconds in its cycle,
     * when its bird, eyes or bough leave the room, when it stands in a solid, when its floor is less than 64 px under it, or when a
     * spawn or a checkpoint of its room is within its sight and not hidden by a solid.
     */
    private void validateOwl(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (!"Platform".equals(c.type) && !"QuickSand".equals(c.type)) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        String problem = Owl.problem(o.x, o.y, o.width, o.height, o.prop("trunk", ""), o.prop("phase", ""), o.prop("perch", ""),
            roomLayout.rooms.get(owner).cave(), monsterFloors(), solids, room, standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    private void validateFlyingBeetle(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> blockers = monsterFloors();
        blockers.addAll(spiderBlockers());
        List<Rectangle> movers = movingAreas();
        blockers.addAll(movers);
        String problem = FlyingBeetle.problem(o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0),
            monsterFloors(), movers, blockers, room, FallingTrapLayout.floorCameraTop(room, game.logicalResolution().y),
            standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The mosquito swarm (D151) fails at load when its line, with the scatter's reach, leaves the room or the camera's view,
     * meets anything solid, one-way, hanging or moving or the fall of a branch or stone, flies over a standing place or open air,
     * or leaves no free way past.
     */
    private void validateSwarm(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> blockers = monsterFloors();
        blockers.addAll(spiderBlockers());
        blockers.addAll(movingAreas());
        blockers.addAll(fallColumns(owner));
        String problem = MosquitoSwarm.problem(o.x, o.y, o.width, o.height, o.propBool("isVertical", false), o.propFloat("offNeg", 0),
            o.propFloat("offPos", 0), monsterFloors(), blockers, room,
            FallingTrapLayout.floorCameraTop(room, game.logicalResolution().y), standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The spider (D102) fails at load when its range leaves the room, its floor has a gap, or its reach could cover a standing
     * place. A spider on a traced route (a Tiled polyline, D103) also fails when a piece is not a floor, a wall or a thread, when it
     * leaves the camera's view, or when a drop could not be stepped out of or could fall on a standing place.
     */
    private void validateSpider(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        String problem = o.polyline != null
            ? Spider.routeProblem(o.polyline, monsterFloors(), spiderSolids(), spiderBlockers(), spiderNoDrop(), room,
                FallingTrapLayout.floorCameraTop(room, game.logicalResolution().y), standingPlaces(owner))
            : Spider.problem(o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0), monsterFloors(),
                room, standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The snail (D106) fails at load when its range leaves the room or has a gap under it, or when a firing line, from any point of
     * its range facing either way, does not end on a solid face or a floor inside the room, rises above the camera's view, or
     * crosses a standing place.
     */
    private void validateSnail(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (!"Platform".equals(c.type) && !"QuickSand".equals(c.type)) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        String problem = Snail.problem(o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0), monsterFloors(),
            solids, room, FallingTrapLayout.floorCameraTop(room, game.logicalResolution().y), standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The hedgehog (D221) fails at load when its range leaves the room or has a gap under it, when its body would stand in a solid, or
     * when the entrance, a checkpoint or the return portal is within {@link Hedgehog#HEAR_RANGE} px (horizontally) of its range.
     */
    private void validateHedgehog(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (!"Platform".equals(c.type) && !"QuickSand".equals(c.type)) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        String problem = Hedgehog.problem(o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0), monsterFloors(),
            solids, room, standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The magpie (D221) fails at load without a {@code trunk} side, when its bird, bough or toss leaves the room, when it stands in a
     * solid, when its floor is not 120 to 200 px under it, or when a spawn or a checkpoint of its room is within its sight.
     */
    private void validateMagpie(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (!"Platform".equals(c.type) && !"QuickSand".equals(c.type)) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        String problem = Magpie.perchProblem(o.prop("perch", ""), roomLayout.rooms.get(owner).cave());
        if (problem == null) problem = Magpie.problem(o.x, o.y, o.width, o.height, o.prop("trunk", ""), monsterFloors(), solids, room, standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /**
     * The wolf (D115) fails at load when its range is shorter than {@link Wolf#MIN_RANGE}, leaves the room or has a gap under it,
     * when a standing place (the entrance body, the room exit, a checkpoint) is within its sight or reach, or when a solid hangs into
     * the {@link Wolf#HEADROOM} px above its floor over its reach. A wolf on a route (a Tiled polyline, D158) also fails when the
     * polyline is not a route of steps and gaps it can leap, or a solid is in the way of a leap.
     */
    private void validateWolf(TiledObject o, int owner) {
        Rectangle room = roomLayout.rooms.get(owner).bounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (!"Platform".equals(c.type) && !"QuickSand".equals(c.type)) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        String problem = o.polyline != null
            ? Wolf.routeProblem(o.polyline, monsterFloors(), solids, room, standingPlaces(owner))
            : Wolf.problem(o.x, o.y, o.width, o.height, o.propFloat("offNeg", 0), o.propFloat("offPos", 0), monsterFloors(),
                solids, room, standingPlaces(owner));
        if (problem != null) throw new IllegalArgumentException(o.type + " " + describe(o) + " " + problem);
    }

    /** The static solids a spider's walls run along and its threads must miss: untyped and {@code Wall} collision boxes (D103). */
    private List<Rectangle> spiderSolids() {
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (c.type.isEmpty() || "Wall".equals(c.type)) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        return solids;
    }

    /**
     * The whole area each solid or supporting object that moves passes through: escalators along their range, falling platforms
     * down their fall, vertical walls to their raised stop and ladders down their drop (D145).
     */
    private List<Rectangle> movingAreas() {
        List<Rectangle> areas = new ArrayList<>();
        for (TiledObject s : map.layer("SpawnPoints")) {
            switch (s.type) {
                case "Escalator" -> areas.add(Escalator.travel(s.x, s.y, s.width, s.height, s.propBool("isVertical", false),
                    s.propFloat("offNeg", 0), s.propFloat("offPos", 0)));
                case "FallingPlatform" -> areas.add(new Rectangle(s.x, s.y, s.width, s.height + FallingPlatform.FALL_DISTANCE));
                case "Actionable" -> {
                    if ("Wall".equals(s.prop("type", "")) && "vertical".equals(s.prop("movement", "")))
                        areas.add(new Rectangle(s.x, s.y - s.height, s.width, s.height + s.height));
                }
                case "Ladder" -> areas.add(new Rectangle(s.x, s.y, s.width, s.height + s.propFloat("dropDistance", 0)));
                default -> { }
            }
        }
        return areas;
    }

    /** The columns the falling branches and stones of room {@code owner} drop through, from where each hangs to where it lands. */
    private List<Rectangle> fallColumns(int owner) {
        List<Rectangle> columns = new ArrayList<>();
        for (TiledObject s : map.layer("SpawnPoints")) {
            if (!FallingTrapLayout.isFallingTrap(s.type) || roomLayout.owner(s) != owner) continue;
            FallingTrapLayout.Spec spec = FallingTrapLayout.validate(s, roomLayout, owner, map, game.logicalResolution().y);
            columns.add(new Rectangle(spec.body().x, spec.body().y, spec.body().width, spec.landing() - spec.body().y));
        }
        return columns;
    }

    /** What a spider's thread must not pass through besides solids: one-way platforms and objects that move or hang (D103). */
    private List<Rectangle> spiderBlockers() {
        List<Rectangle> blockers = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if ("Platform".equals(c.type)) blockers.add(new Rectangle(c.x, c.y, c.width, c.height));
        for (TiledObject s : map.layer("SpawnPoints"))
            if (SPIDER_BLOCKER_TYPES.contains(s.type)) blockers.add(new Rectangle(s.x, s.y, s.width, s.height));
        return blockers;
    }

    /** Where a drop must not land: climbables (the hero on them cannot step aside) and quicksand (D103). */
    private List<Rectangle> spiderNoDrop() {
        List<Rectangle> places = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if ("QuickSand".equals(c.type)) places.add(new Rectangle(c.x, c.y, c.width, c.height));
        for (TiledObject s : map.layer("SpawnPoints"))
            if ("Ladder".equals(s.type) || "HangingVine".equals(s.type)) places.add(new Rectangle(s.x, s.y, s.width, s.height));
        return places;
    }

    /** Where the hero must be able to stand in a room: its entrance body, its exit and its checkpoints (load-time checks). */
    private Map<String, Rectangle> standingPlaces(int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        Map<String, Rectangle> standing = new java.util.LinkedHashMap<>();
        standing.put("entrance", new Rectangle(room.entrance().x + player.hitbox.offsetX, room.entrance().y + player.hitbox.offsetY,
            player.hitbox.width, player.hitbox.height));
        if (room.exit() != null) standing.put("exit", room.exit());
        RoomLayout.Decoy side = roomLayout.decoyTo(owner);
        if (side != null) standing.put("return portal", side.back()); // #872: the hero must be able to stand in it
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner)
                standing.put("checkpoint [" + other.id + "]", new Rectangle(other.x, other.y, other.width, other.height));
        return standing;
    }

    /** The floors a crawling monster may stand on: every collision box but quicksand (load-time checks). */
    private List<Rectangle> monsterFloors() {
        List<Rectangle> floors = new ArrayList<>();
        for (TiledObject c : map.layer("Collisions"))
            if (!"QuickSand".equals(c.type)) floors.add(new Rectangle(c.x, c.y, c.width, c.height));
        return floors;
    }

    /** Rotten tree branches (D80) fail at load above a sound branch (D69) or when they are the only way up (D26). */
    private void validateBranch(TiledObject o, int owner) {
        RoomLayout.Room room = roomLayout.rooms.get(owner);
        List<Rectangle> goals = new ArrayList<>();
        if (room.exit() != null) goals.add(room.exit());
        for (TiledObject other : map.layer("SpawnPoints"))
            if ("Checkpoint".equals(other.type) && roomLayout.owner(other) == owner)
                goals.add(new Rectangle(other.x, other.y, other.width, other.height));
        String problem = FallingPlatform.branchProblem(o, map.layer("Collisions"), room.bounds(), room.entrance().x,
            room.entrance().y, goals);
        if (problem != null) throw new IllegalArgumentException("FallingPlatform " + describe(o) + " " + problem);
    }

    /** "Name [id] at (x, y)" -- enough to find the object in Tiled without guessing. */
    private static String describe(TiledObject o) {
        return "'" + o.name + "' [" + o.id + "] at (" + (int) o.x + ", " + (int) o.y + ")";
    }

    private static boolean isMechanismType(String type) {
        return "Actionable".equals(type) || "Escalator".equals(type) || "Ladder".equals(type);
    }

    /** Resolves a Trigger's {@code target} object property to a mechanism in SpawnPoints, or fails with a precise message. */
    private TiledObject findMechanism(TiledObject trigger) {
        String raw = trigger.prop("target", "");
        int targetId;
        try {
            targetId = Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Trigger " + describe(trigger) + ": target '" + raw + "' is not an object reference");
        }
        for (TiledObject candidate : map.layer("SpawnPoints")) {
            if (candidate.id != targetId) continue;
            if (!isMechanismType(candidate.type))
                throw new IllegalArgumentException("Trigger " + describe(trigger) + ": target " + describe(candidate)
                    + " has type '" + candidate.type + "', expected Actionable, Escalator or Ladder");
            return candidate;
        }
        for (TiledObject candidate : map.layer("Rooms")) { // #852, D206: the lever of a dormant exit
            if (candidate.id != targetId) continue;
            if (!"RoomExit".equals(candidate.type) || !candidate.propBool("dormant", false))
                throw new IllegalArgumentException("Trigger " + describe(trigger) + ": target " + describe(candidate)
                    + " is in the Rooms layer; only a RoomExit with dormant = true may be a lever's target");
            return candidate;
        }
        for (TiledObject candidate : map.layer("Collisions")) {
            if (candidate.id == targetId)
                throw new IllegalArgumentException("Trigger " + describe(trigger) + ": target " + describe(candidate)
                    + " is in the Collisions layer; mechanisms must be in SpawnPoints");
        }
        throw new IllegalArgumentException("Trigger " + describe(trigger) + ": target object " + targetId + " does not exist");
    }

    /** Link key a Trigger uses: the referenced object's id when {@code target} is set, else its legacy name. */
    private static String triggerKey(TiledObject o) {
        String target = o.prop("target", "").trim();
        return target.isEmpty() ? o.name : "#" + target;
    }

    /** Link key a mechanism answers to: "#id" when some Trigger references it, else its legacy name. */
    private String mechanismKey(TiledObject o) {
        return referencedMechanisms.contains(o.id) ? "#" + o.id : o.name;
    }

    private void spawnLevers() {
        for (TiledObject o : map.layer("SpawnPoints")) {
            if (!"Trigger".equals(o.type) || roomLayout.owner(o) != currentRoom) continue;
            Trigger trigger = triggers.stream().filter(t -> t.id == o.id).findFirst().orElseThrow();
            if (!gatedExitKey.isEmpty() && trigger.targetId.equals(gatedExitKey)) { objects.add(new Lever(assets, trigger, () -> exitOpenClock >= 0)); continue; } // #852: down once pulled
            List<Actionable> linked = new ArrayList<>();
            for (WorldObject object : objects)
                if (object instanceof Actionable actionable && trigger.targetId.equals(actionable.getTargetId()))
                    linked.add(actionable);
            // Escalators only supply the lever's visual state when nothing else shares the link
            // (a name shared by a wall and a lift keeps the wall as the lever's face).
            if (linked.isEmpty()) for (Escalator escalator : escalators)
                if (trigger.targetId.equals(escalator.getTargetId())) linked.add(escalator);
            if (linked.size() != 1) throw new IllegalArgumentException("Trigger " + describe(o)
                + " needs exactly one linked mechanism in SpawnPoints (Actionable, Escalator or Ladder), found "
                + linked.size() + (o.prop("target", "").isEmpty() ? " by name; set its 'target' property" : ""));
            Actionable target = linked.get(0);
            if (target instanceof Torch torch) objects.add(new Lever(assets, trigger, torch));
            else if (target instanceof Ladder ladder) objects.add(new Lever(assets, trigger, ladder::isLowered));
            else if (target instanceof Wall wall) objects.add(new Lever(assets, trigger, wall::isRaised));
            else if (target instanceof Escalator escalator) objects.add(new Lever(assets, trigger, escalator::isRunning));
            else throw new IllegalArgumentException("Trigger " + describe(o) + " has no lever visual for its linked mechanism");
        }
    }

    private void spawnCollectable(TiledObject o, ItemType type) {
        // A lore page (#777, D199) names which page of the tale it is: the int property "page", 1 to 6; a missing or bad one fails the load.
        int page = type == ItemType.PAGE ? (int) o.propFloat("page", 0) : 0;
        if (type == ItemType.PAGE && (page < 1 || page > ItemType.PAGE_COUNT))
            throw new IllegalArgumentException("Page " + describe(o) + " needs the property page, 1 to " + ItemType.PAGE_COUNT);
        if (keptPickups.contains(o.id) || (restoringTrip && pendingPickups.contains(o.id)) || (type != ItemType.COIN && game.artifacts().contains(name, o.id))) return;
        objects.add(new Collectable(assets, game, type.name(), o.x, o.y, o.width, o.height, () -> {
            recordPickup(o.id);
            pickupSparks.burst(o.x + o.width / 2f, o.y + o.height / 2f);
            if (type == ItemType.PAGE) game.artifacts().collectPage(name, o.id, page);
            else if (type != ItemType.COIN) game.artifacts().collect(name, o.id, type);
        }));
    }

    private void spawnActionable(TiledObject o) {
        String type = o.prop("type", "");
        String targetId = mechanismKey(o);
        if ("Torch".equals(type)) {
            int intensity = (int) o.propFloat("Intensity", 0);
            Torch torch = new Torch(assets, o.x + o.width / 2f, o.y + o.height / 2f, o.width, o.height, intensity, targetId);
            objects.add(torch);
            registerRoomStateOwner(o.id, torch);
            if (intensity == 0) torch.toggleFire(false);
        } else if ("Wall".equals(type)) {
            boolean verticalMovement = "vertical".equals(o.prop("movement", ""));
            float moveDurationSeconds = o.propFloat("time", Wall.DEFAULT_MOVE_DURATION_SECONDS);
            Wall wall = new Wall(assets, o.x, o.y, o.width, o.height, targetId,
                verticalMovement, moveDurationSeconds);
            objects.add(wall);
            collisionBlocks.add(wall);
            registerRoomStateOwner(o.id, wall);
        }
    }

    private void addCollisions() {
        for (TiledObject o : map.layer("Collisions")) {
            if (roomLayout.owner(o) != currentRoom) continue;
            CollisionBlock block = switch (o.type) {
                case "Platform" -> {
                    staticPlatforms.add(new StaticPlatform(assets, o.x, o.y, o.width, o.height,
                        StaticPlatform.Skin.fromMap(o.prop("skin", "")), o.propBool("mirror", false)));
                    yield CollisionBlock.platform(o.x, o.y, o.width, o.height);
                }
                case "QuickSand" -> CollisionBlock.quickSand(o.x, o.y, o.width, o.height);
                case "Wall" -> CollisionBlock.wall(o.x, o.y, o.width, o.height);
                default -> CollisionBlock.plain(o.x, o.y, o.width, o.height);
            };
            collisionBlocks.add(block);
        }
        collisionBlocks.add(ceiling(currentRoomBounds()));
    }

    /** How thick the invisible ceiling is: far more than one frame of jump travel, so nothing tunnels through. */
    static final float CEILING_THICKNESS = 64f;

    /**
     * Every room is closed from above (D38, #215). Walls cannot be grabbed since D121, so the slab no longer
     * stops a climb; it still closes the room from above, so no jump, thrown object or push can leave the
     * level through the top. The slab sits entirely above the room (its underside is the room's top edge), so it cuts no jump, ladder,
     * platform or hint zone inside the room. Added here rather than authored in each map so that
     * every present and future room, in every level, has it.
     */
    static CollisionBlock ceiling(Rectangle room) {
        return CollisionBlock.plain(room.x, room.y - CEILING_THICKNESS, room.width, CEILING_THICKNESS);
    }

    /** {@code Rectangle.overlaps} against an object's box, without building the rectangle. */
    private static boolean overlapsBox(Rectangle bounds, Entity box) {
        return CollisionUtils.aabb(bounds.x, bounds.y, bounds.width, bounds.height, box.getX(), box.getY(), box.getWidth(), box.getHeight());
    }

    /** Solid placement/flight check. One-way platforms only block placement, never horizontal flight. */
    public boolean blocksObject(Rectangle bounds, boolean placement) {
        if (!currentRoomBounds().contains(bounds)) return true;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isQuickSand() || (!placement && block.isPlatform())) continue;
            if (overlapsBox(bounds, block)) return true;
        }
        for (int i = 0; i < escalators.size(); i++) if (overlapsBox(bounds, escalators.get(i))) return true;
        for (int i = 0; i < fallingPlatforms.size(); i++) if (overlapsBox(bounds, fallingPlatforms.get(i))) return true;
        return false;
    }

    /**
     * The top of the highest solid, one-way platform or moving platform at {@code x} whose top lies between {@code fromY} and
     * {@code toY} (larger is lower), or {@code NaN} when there is none: what a flying beetle (D145) dives on and falls to. No
     * allocation.
     */
    public float surfaceUnder(float x, float fromY, float toY) {
        float surface = Float.NaN;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (block.isActive() && !block.isQuickSand()) surface = higherTop(block, x, fromY, toY, surface);
        }
        for (int i = 0; i < escalators.size(); i++) surface = higherTop(escalators.get(i), x, fromY, toY, surface);
        for (int i = 0; i < fallingPlatforms.size(); i++) if (!fallingPlatforms.get(i).hasDropped()) surface = higherTop(fallingPlatforms.get(i), x, fromY, toY, surface);
        return surface;
    }

    private static float higherTop(Entity box, float x, float fromY, float toY, float best) {
        float top = box.getY();
        if (x < box.getX() || x > box.getX() + box.getWidth() || top < fromY || top > toY) return best;
        return Float.isNaN(best) || top < best ? top : best;
    }

    /**
     * True when floor a spider could have crawled on covers {@code bounds}: an authored collision box (what the load checks of a
     * spider count as floor, {@code monsterFloors}), not quicksand, a ladder's top step or an object that moves (#497).
     */
    public boolean spiderFloorAt(Rectangle bounds) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isQuickSand() || !overlapsBox(bounds, block)) continue;
            if (!isLadderTop(block)) return true;
        }
        return false;
    }

    private boolean isLadderTop(CollisionBlock block) {
        for (int i = 0; i < ladders.size(); i++) if (ladders.get(i).topSupport() == block) return true;
        return false;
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
        for (int i = 0; i < escalators.size(); i++) {
            Escalator escalator = escalators.get(i);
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
        for (int i = 0; i < escalators.size(); i++) {
            Escalator escalator = escalators.get(i);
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
            if (!trigger.throwActivated || trigger.isRemoved()) continue;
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

    public void activateTrigger(Trigger trigger) {
        if (gatedExitId >= 0 && trigger.targetId.equals(gatedExitKey)) { openGatedExit(); return; } // #852: the lever of a dormant exit drives no mechanism
        Array<Actionable> activated = activatedScratch;
        activated.clear();
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i) instanceof Actionable actionable && trigger.targetId.equals(actionable.getTargetId())
                && markActivated(activated, actionable)) {
                perform(actionable);
            }
        }
        for (int i = 0; i < collisionBlocks.size(); i++) {
            if (collisionBlocks.get(i) instanceof Actionable actionable && trigger.targetId.equals(actionable.getTargetId())
                && markActivated(activated, actionable)) {
                perform(actionable);
            }
        }
        for (int i = 0; i < escalators.size(); i++) {
            Escalator escalator = escalators.get(i);
            if (trigger.targetId.equals(escalator.getTargetId()) && markActivated(activated, escalator)) {
                escalator.performAction();
            }
        }
        activated.clear();
        linkedMechanismsInto(trigger, fairy.beginChanged()); // D87: the fairy keeps a cue on what this pull changed
    }

    /**
     * A vertically moving wall that really starts to travel shakes the screen for its move time, drops ceiling grit and
     * plays the rumble and the falling grit (#239). The shake obeys the Screen shake option; grit and sounds do not.
     */
    private void perform(Actionable actionable) {
        actionable.performAction();
        if (actionable instanceof Wall wall && wall.movesVertically() && wall.isActive()) {
            fx.shake().start(ScreenShake.LEVER_AMPLITUDE_PX, wall.moveDurationSeconds());
            fx.ceilingGrit(wall.getX() + wall.getWidth() / 2f, wall.getWidth(), currentRoomBounds().y);
            if (game.playSounds()) {
                // The rumble loops for exactly the wall's move time (stopped in update, or by clearCameraEffects).
                game.loopSound(WALL_RUMBLE_SOUND);
                rumbling = true;
                rumbleSeconds = wall.moveDurationSeconds();
                game.playSound(GRIT_FALL_SOUND);
            }
        }
    }

    /**
     * The forest boss lifts its platforms (#699, D174): each starts to rise, and the move is seen and heard as the wall door's
     * (#239): the screen shakes for the move time, grit falls from the room top over the whole arena, the rumble loops for
     * exactly the move and the falling grit plays. The shake obeys the Screen shake option; grit and sounds do not.
     */
    public void raiseBossLifts() {
        boolean moved = false;
        for (int i = 0; i < bossLifts.size(); i++) moved |= bossLifts.get(i).raise();
        if (moved) bossLiftMove();
    }

    /** The platforms come down again, with the same effects; nothing happens when none is up. */
    public void lowerBossLifts() {
        boolean moved = false;
        for (int i = 0; i < bossLifts.size(); i++) moved |= bossLifts.get(i).lower();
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
        Rectangle room = currentRoomBounds();
        fx.shake().start(ScreenShake.LEVER_AMPLITUDE_PX, BossLift.MOVE_SECONDS);
        fx.ceilingGrit(room.x + room.width / 2f, room.width - 2 * EnvironmentFx.GRIT_EXTRA_SPREAD_PX, room.y, EnvironmentFx.GRIT_CAPACITY);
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
        RippleEffect change = roomRipple.distortion();
        if (change != null) return change;
        for (int i = objects.size() - 1; i >= 0; i--) {
            if (objects.get(i) instanceof RippleEffect ripple && !ripple.isRemoved()) return ripple;
        }
        return null;
    }

    @Override
    public void update(float dt) {
        fx.update(dt);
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
        if (boss.deathFinished() && player.advanceVictoryWalk(dt, portal.centreX())) {
            beginLeaving();
            if (game.playSounds()) game.playSound("disappear");
        }
    }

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
        // Before the objects: a hit this frame sprays after this point, so its drops first move next frame, as queued objects did.
        blood.update(dt);
        fireballFx.update(dt);
        pickupSparks.update(dt);
        portal.update(dt);
        if (exitOpenClock >= 0 && exitOpenClock < PortalFx.GROW_SECONDS) exitOpenClock += dt;
        decoyPortal.update(dt);
        if (sideReturn.due() && returnPortal.dormant()) openReturnPortal(); // #872: after the rebuild, in the hero's sight
        if (returnClock >= 0 && returnClock < PortalFx.GROW_SECONDS) returnClock += dt;
        returnPortal.update(dt);
        roomRipple.update(dt);
        bossFx.update(dt);
        beetleFx.update(dt);
        spiderFx.update(dt);
        snailFx.update(dt);
        hedgehogFx.update(dt);
        magpieFx.update(dt);
        wolfFx.update(dt);
        owlFx.update(dt);
        remainsFx.update(dt);
        if (VisualFx.enabled) leafFx.update(dt);
        if (windy) updateWind(dt);
        for (int i = 0; i < escalators.size(); i++) escalators.get(i).update(dt);
        for (int i = 0; i < fallingPlatforms.size(); i++) fallingPlatforms.get(i).update(dt);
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
            // D119: a bush sways for every actor moving through it (monsters, the boss), not only the hero.
            if (d.brushes() && !d.playing()) for (int o = 0; o < objects.size(); o++)
                if (objects.get(o) instanceof Enemy<?> e && !e.isDefeated() && !e.isRemoved()) d.notice(e.hitboxBoundsInto(actorBodyScratch), e.velocity.x);
            d.update(dt);
        }
    }

    /**
     * Ends every path that advances the world. The fairy guide is updated here, once, after the hero has moved, so she
     * moves exactly when the world does and her selection is the one the label and the hero's next action see (D82).
     * The one early return, the victory pause, opens the pause menu before the world steps: she holds with it on purpose.
     */
    private void finishUpdate(float dt) {
        escalators.removeIf(WorldObject::isRemoved);
        fallingPlatforms.removeIf(WorldObject::isRemoved);
        collisionBlocks.removeIf(CollisionBlock::isRemoved);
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
        if (!parallax.isEmpty()) parallax.renderBack(batch, visibleWorldRect, ParallaxRenderer.originY(currentRoomBounds(), visibleWorldRect.height), glintOverlay,
            roomLayout.rooms.get(currentRoom).cave());
        // D122: a trunk is drawn behind the play tiles, so a tree whose branch hangs under a ledge passes behind that ledge.
        for (int i = 0; i < decor.size(); i++) if (decor.get(i).behindTiles()) decor.get(i).render(batch);
        renderBackground(batch, visibleWorldRect);
        for (int i = 0; i < decor.size(); i++) if (!decor.get(i).behindTiles()) decor.get(i).render(batch);
        glints.render(batch, CrownGlintFx.CROWN, 0, 0); // on the crowns, under every object, trap and the hero (#593)
        for (int i = 0; i < vines.size(); i++) vines.get(i).render(batch);
        fairy.renderBehind(batch); // the target glows: light behind the objects, the objects stay crisp (D82)
        portal.render(batch); // behind every object and the hero: it marks the exit and never covers anything (#552)
        decoyPortal.render(batch); // the side-room portal (D205): the same, in red with its halo
        returnPortal.render(batch); // the side room's way back (#872): the violet portal of D123, grown from its centre
        for (int i = 0; i < staticPlatforms.size(); i++) staticPlatforms.get(i).render(batch);
        for (int i = 0; i < escalators.size(); i++) escalators.get(i).render(batch);
        for (int i = 0; i < fallingPlatforms.size(); i++) fallingPlatforms.get(i).render(batch);
        for (int i = 0; i < objects.size(); i++) objects.get(i).render(batch);
        blood.render(batch);
        fireballFx.render(batch);
        bossFx.render(batch);
        beetleFx.render(batch);
        spiderFx.render(batch);
        snailFx.render(batch);
        hedgehogFx.render(batch);
        magpieFx.render(batch);
        wolfFx.render(batch);
        owlFx.render(batch);
        remainsFx.render(batch);
        fx.render(batch);
        leafFx.render(batch);
        if (chase != null) chase.renderWall(batch, visibleWorldRect); // D252: over the room and its monsters, under the hero
        // Fireflies are small lights: added onto the scene like the menu's, then the normal blend is restored.
        // Rooms without fireflies skip the switch, which would otherwise flush the batch twice a frame.
        if (!ambience.isEmpty()) {
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            for (int i = 0; i < ambience.size(); i++) ambience.get(i).render(batch);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }
        if (!player.isRemoved() && !heroLeft && !roomRipple.heroUnseen()) player.render(batch);
        roomRipple.render(batch);
        pickupSparks.render(batch); // over the hero: the item is at his hand when he takes it, and behind him the burst stays hidden until it leaves his outline
        fairy.renderFront(batch);
        if (!parallax.isEmpty()) parallax.renderFront(batch, visibleWorldRect, currentRoomBounds(), ParallaxRenderer.originY(currentRoomBounds(), visibleWorldRect.height));
    }

    private final Rectangle debugBodyScratch = new Rectangle();

    /** F1 debug gizmos: collision blocks in green, Deadlines in orange, actor hitboxes in red. */
    public void renderDebug(ShapeRenderer sr) {
        sr.setColor(0.2f, 0.9f, 0.4f, 1f);
        for (CollisionBlock block : collisionBlocks) {
            if (block.isActive()) {
                sr.rect(block.getX(), block.getY(), block.getWidth(), block.getHeight());
            }
        }
        for (Escalator e : escalators) {
            sr.rect(e.getX(), e.getY(), e.getWidth(), e.getHeight());
        }

        sr.setColor(com.badlogic.gdx.graphics.Color.SKY);
        for (Ladder ladder : ladders) sr.rect(ladder.getX(), ladder.getY(), ladder.getWidth(), ladder.getHeight());

        sr.setColor(1f, 0.55f, 0.1f, 1f);
        for (Rectangle deadline : deadlines) sr.rect(deadline.x, deadline.y, deadline.width, deadline.height);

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

        // What kills on touch, where it differs from the body box.
        sr.setColor(1f, 0.55f, 0.1f, 1f);
        for (WorldObject o : objects) {
            if (o instanceof Enemy<?> enemy && !enemy.isDefeated() && enemy.hasSeparateHurtbox()) {
                Rectangle r = enemy.hurtBounds();
                sr.rect(r.x, r.y, r.width, r.height);
            }
        }

        // Melee attack colliders: yellow while winding up, magenta on the frames that hurt.
        for (WorldObject o : objects) {
            if (o instanceof Enemy<?> enemy && !enemy.isDefeated() && enemy.attackBounds() != null) {
                Rectangle r = enemy.attackBounds();
                if (enemy.isAttackActive()) sr.setColor(1f, 0.2f, 1f, 1f);
                else sr.setColor(1f, 0.9f, 0.2f, 1f);
                sr.rect(r.x, r.y, r.width, r.height);
            }
        }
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
