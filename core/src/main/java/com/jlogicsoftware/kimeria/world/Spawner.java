package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.RoomObject;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.entity.Restorable;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.enemy.Bat;
import com.jlogicsoftware.kimeria.entity.enemy.Beetle;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.enemy.Frog;
import com.jlogicsoftware.kimeria.entity.enemy.Hedgehog;
import com.jlogicsoftware.kimeria.entity.enemy.Leech;
import com.jlogicsoftware.kimeria.entity.enemy.Magpie;
import com.jlogicsoftware.kimeria.entity.enemy.MosquitoSwarm;
import com.jlogicsoftware.kimeria.entity.Watch;
import com.jlogicsoftware.kimeria.entity.enemy.Owl;
import com.jlogicsoftware.kimeria.entity.objects.Crystal;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.enemy.Spider;
import com.jlogicsoftware.kimeria.entity.enemy.WalkingMob;
import com.jlogicsoftware.kimeria.entity.enemy.Wolf;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.entity.environment.Checkpoint;
import com.jlogicsoftware.kimeria.entity.items.Actionable;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.FireballRefill;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.items.FernFlower;
import com.jlogicsoftware.kimeria.entity.items.Lever;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.DripStalactite;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.RisingWater;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.FallingBranch;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.FalseHoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.FungusTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.HoneyFungus;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.LanceRoot;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.MagpieBough;
import com.jlogicsoftware.kimeria.entity.objects.OwlBough;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;

/**
 * Makes the objects of a room as it starts (#977). {@link #TYPES} is the one table of what a room may hold: a new monster or trap is one line in it, with its load
 * check and its maker. {@link RoomChecks} refuses a type the table has not. Room change only: it allocates.
 */
final class Spawner {
    /**
     * What the load checks of a type, for every room of a level, what makes one when its room starts, and the scenery that comes with it: that is the room's and not
     * the monster's, so it is there on every entry, whatever became of the monster (#1098). A maker makes its own object and nothing else.
     */
    record Type(BiConsumer<RoomChecks, TiledObject> check, BiConsumer<Spawner, TiledObject> maker, BiConsumer<Spawner, TiledObject> scenery) {
        Type {
            Objects.requireNonNull(check, "a type without a check");
            Objects.requireNonNull(maker, "a type without a maker");
            Objects.requireNonNull(scenery, "a type without its scenery");
        }
    }

    /** The check of a type whose maker takes every value a map can give it. */
    static final BiConsumer<RoomChecks, TiledObject> NOTHING = (checks, o) -> { };
    /** The scenery of a type that comes alone. */
    private static final BiConsumer<Spawner, TiledObject> ALONE = (spawner, o) -> { };
    /** By the object's type in Tiled. */
    static final Map<String, Type> TYPES = new LinkedHashMap<>();

    static {
        type("Player", NOTHING, (spawner, o) -> { }); // the hero is placed by his room's start
        type("Collectable", RoomChecks::page, Spawner::collectable);
        type("FireballRefill", NOTHING, Spawner::refill);
        type("Checkpoint", RoomChecks::checkpoint, Spawner::checkpoint);
        type("Stone", NOTHING, Spawner::carryable);
        type("CarryableTorch", NOTHING, Spawner::carryable);
        type("Torch", NOTHING, Spawner::torch);
        type("Decor", RoomChecks::decor, Spawner::decor);
        type("HangingVine", RoomChecks::vine, Spawner::vine);

        type("Trigger", RoomChecks::trigger, Spawner::trigger);
        type("Actionable", RoomChecks::actionable, Spawner::actionable);
        type("Ladder", RoomChecks::ladder, Spawner::ladder);
        type("Escalator", RoomChecks::escalator, Spawner::escalator); // D331
        type("BossLift", NOTHING, Spawner::bossLift);
        type("FallingPlatform", RoomChecks::fallingPlatform, Spawner::fallingPlatform); // D46, D80
        type("Hummock", RoomChecks::hummock, Spawner::hummock); // the Swamp's ground, docs/SWAMP_1.md
        type("BlackWater", RoomChecks::blackWater, Spawner::blackWater);
        type("RisingWater", RoomChecks::risingWater, Spawner::risingWater); // D355

        type("Bat", NOTHING, Spawner::bat);
        type("RedMob", RoomChecks::walkingMob, Spawner::redMob);
        type("YellowMob", RoomChecks::walkingMob, Spawner::yellowMob);
        type("Beetle", RoomChecks::beetle, Spawner::beetle); // D100
        type("FlyingBeetle", RoomChecks::flyingBeetle, Spawner::flyingBeetle); // D145
        type("MosquitoSwarm", RoomChecks::swarm, Spawner::swarm); // D151
        type("Spider", RoomChecks::spider, Spawner::spider); // D102
        type("Snail", RoomChecks::snail, Spawner::snail); // D106
        type("Frog", RoomChecks::frog, Spawner::frog); // docs/SWAMP_1.md
        type("Leech", RoomChecks::leech, Spawner::leech);
        type("Hedgehog", RoomChecks::hedgehog, Spawner::hedgehog); // D221
        type("Magpie", RoomChecks::magpie, Spawner::magpie, Spawner::magpieBough); // D221
        type("Wolf", RoomChecks::wolf, Spawner::wolf); // D115
        type("Owl", RoomChecks::owl, Spawner::owl, Spawner::owlBough); // D250
        type("Boss", RoomChecks::boss, Spawner::boss); // D157, D175

        type("Bomb", NOTHING, Spawner::bomb);
        type("FallingBranch", RoomChecks::fallingTrap, Spawner::fallingTrap); // D45
        type("FallingStone", RoomChecks::fallingTrap, Spawner::fallingTrap); // D45
        type("ThornRoot", RoomChecks::thorn, Spawner::thorn); // D44
        type("ThornTuft", RoomChecks::thorn, Spawner::thorn); // D44
        type("ExplosiveStump", RoomChecks::explosive, Spawner::explosive); // D47
        type("ExplosiveRoot", RoomChecks::explosive, Spawner::explosive); // D47
        type("HoneyFungus", RoomChecks::fungus, Spawner::honeyFungus); // D63
        type("FalseHoneyFungus", RoomChecks::fungus, Spawner::falseHoneyFungus); // D63
        type("Puffball", RoomChecks::puffball, Spawner::puffball); // D46
        type("ThornVine", RoomChecks::thornVine, Spawner::thornVine); // D46
        type("Deadfall", RoomChecks::deadfall, Spawner::deadfall); // D88
        type("Bramble", RoomChecks::bramble, Spawner::bramble); // D89
        type("HangingHive", RoomChecks::hive, Spawner::hive); // D90
        type("EmberFissure", RoomChecks::fissure, Spawner::fissure); // D91
        type("LanceRoot", RoomChecks::fissure, Spawner::fissure); // D129
        type("LegHold", RoomChecks::legHold, Spawner::legHold); // D128
        type("RollingTrunk", RoomChecks::rollingTrunk, Spawner::rollingTrunk); // D221
        type("Snare", RoomChecks::snare, Spawner::snare); // D251
        type("Crystal", RoomChecks::crystal, Spawner::crystal); // D311
        type("BrambleChase", RoomChecks::chase, Spawner::chase); // D252
        type("DripStalactite", RoomChecks::dripStalactite, Spawner::dripStalactite); // D313
    }

    private static void type(String name, BiConsumer<RoomChecks, TiledObject> check, BiConsumer<Spawner, TiledObject> maker) { type(name, check, maker, ALONE); }

    private static void type(String name, BiConsumer<RoomChecks, TiledObject> check, BiConsumer<Spawner, TiledObject> maker, BiConsumer<Spawner, TiledObject> scenery) {
        if (TYPES.put(name, new Type(check, maker, scenery)) != null) throw new IllegalStateException("Two lines for " + name);
    }

    private final Level level;
    private final Assets assets;
    private final GameContext game;
    private final RoomMemory memory;
    private final TrapCues cues;
    private RoomChecks checks;
    /** The hero's body for the traps that watch for him: refilled on every ask, so no frame allocates. */
    private final Rectangle trapHeroScratch = new Rectangle();
    /** What a trap covers, for the sounds heard only on the screen; refilled in the same way. */
    private final Rectangle trapBoxScratch = new Rectangle();

    Spawner(Level level, Assets assets, GameContext game, RoomMemory memory) {
        this.level = level;
        this.assets = assets;
        this.game = game;
        this.memory = memory;
        cues = new TrapCues(game, level.fx, level.vines);
    }

    /** Fills the level's empty lists with the room {@code checks} read: its objects in the order of its map, then the levers, then what is solid. */
    void fill(RoomChecks checks) {
        cues.roomBegins();
        this.checks = checks;
        for (TiledObject o : checks.map.layer(RoomMap.SPAWN_POINTS)) {
            Type type = TYPES.get(o.type);
            type.scenery.accept(this, o); // before the monster, made or given back: it is drawn behind it
            if (!memory.retains(o.id, level.ground, level.player)) type.maker.accept(this, o);
        }
        for (Trigger trigger : level.triggers) {
            trigger.face = face(trigger);
            level.objects.add(trigger.flower ? new FernFlower(assets, trigger, trigger.face) : new Lever(assets, trigger, trigger.face));
        }
        for (TiledObject o : checks.map.layer(RoomMap.COLLISIONS)) {
            if ("Platform".equals(o.type)) level.staticPlatforms.add(checks.platform(o));
            if ("QuickSand".equals(o.type)) level.bogs.add(checks.bog(o, true));
            level.ground.collisionBlocks.add(checks.solid(o));
        }
        level.ground.collisionBlocks.add(RoomGround.ceiling(level.ground.bounds()));
    }

    /** The level's next frame begins. */
    void nextFrame() { level.fx.sounds.nextFrame(); }

    /** The one way into the room for an object of the map: it plays, and one with a state is found as it was left. */
    private void add(TiledObject o, WorldObject object) {
        level.objects.add(object);
        if (object instanceof Restorable<?> owner) memory.owners.put(o.id, owner);
    }

    /** The same for a monster, which comes back as it was left, alive or dead. */
    private void add(TiledObject o, Enemy<?> monster) {
        monster.setPlayer(level.player);
        monster.setRoom(level.ground, level.fx);
        level.objects.add(monster);
        memory.enemies.put(o.id, monster);
    }

    // ---- what the hero takes and what he sees ----

    private void collectable(TiledObject o) {
        ItemType type = ItemType.fromMapName(o.name);
        int page = checks.page(o);
        RoomObject at = memory.at(o.id);
        if (memory.taken(o.id) || (type != ItemType.COIN && game.artifacts().contains(level.name, at))) return;
        add(o, new Collectable(assets, game, type.name(), o.x, o.y, o.width, o.height, () -> {
            level.recordPickup(o.id);
            level.pickupSparks().burst(o.x + o.width / 2f, o.y + o.height / 2f);
            if (type == ItemType.PAGE) game.artifacts().collectPage(level.name, at, page);
            else if (type != ItemType.COIN) game.artifacts().collect(level.name, at, type);
        }));
    }

    private void refill(TiledObject o) { if (!memory.taken(o.id)) add(o, new FireballRefill(assets, game, level.rangedStock, () -> level.recordPickup(o.id), o.x, o.y)); }

    private void checkpoint(TiledObject o) { add(o, new Checkpoint(o.x, o.y, o.width, o.height)); }

    private void carryable(TiledObject o) {
        Carryable carryable = new Carryable(assets, level.ground, level.player, level::throwHitsLever, o.id,
            "Stone".equals(o.type) ? Carryable.Kind.STONE : Carryable.Kind.TORCH, o.x, o.y);
        carryable.setRespawns(o.propBool("respawn", false));
        add(o, carryable);
    }

    private void torch(TiledObject o) {
        add(o, new Torch(assets, o.x + o.width / 2f, o.y + o.height / 2f, o.width, o.height, (int) o.propFloat("Intensity", Torch.DEFAULT_INTENSITY), ""));
    }

    private void decor(TiledObject o) { level.decor.add(checks.decor(o)); }
    private void vine(TiledObject o) { level.vines.add(checks.vine(o)); }

    // ---- levers and what moves ----

    private void trigger(TiledObject o) {
        Trigger trigger = new Trigger(o.id, o.x, o.y, o.width, o.height, RoomChecks.triggerKey(o));
        trigger.throwActivated = o.propBool("throwActivated", false);
        trigger.flower = RoomChecks.flower(o);
        trigger.throwReach = o.propFloat("throwReach", 0);
        add(o, trigger);
        level.triggers.add(trigger);
    }

    /** What the lever of {@code trigger} shows: the state of the one mechanism it drives, which {@link RoomChecks#trigger} counted. */
    private BooleanSupplier face(Trigger trigger) {
        if (level.drivesExit(trigger)) return () -> !level.exitDormant(); // #852: down once pulled
        for (WorldObject object : level.objects) {
            if (!(object instanceof Actionable target) || !trigger.targetId.equals(target.getTargetId())) continue;
            if (target instanceof Torch torch) return torch::isBurning;
            if (target instanceof Ladder ladder) return ladder::isLowered;
            if (target instanceof Wall wall) return wall::isRaised;
        }
        // An escalator only supplies the state when nothing else shares the link (a name shared by a wall and a lift keeps the wall as the lever's face).
        for (Escalator escalator : level.ground.escalators) if (trigger.targetId.equals(escalator.getTargetId())) return escalator::isSwitchedOn;
        throw new IllegalStateException("The lever " + trigger.id + " drives nothing");
    }

    private void actionable(TiledObject o) {
        String key = checks.mechanismKey(o);
        if ("Torch".equals(o.prop("type", ""))) {
            Torch torch = new Torch(assets, o.x + o.width / 2f, o.y + o.height / 2f, o.width, o.height, (int) o.propFloat("Intensity", 0), key);
            add(o, torch);
            if (torch.intensity() == 0) torch.toggleFire(false);
        } else {
            Wall wall = new Wall(assets, o.x, o.y, o.width, o.height, key, "vertical".equals(o.prop("movement", "")),
                o.propFloat("time", Wall.DEFAULT_MOVE_DURATION_SECONDS));
            add(o, wall);
            level.ground.collisionBlocks.add(wall);
        }
    }

    private void ladder(TiledObject o) {
        Ladder ladder = checks.ladder(o);
        level.ground.ladders.add(ladder);
        add(o, ladder);
        // Resolve the ladder top before the floor platform underneath it, so a
        // falling player lands on the nearest support instead of the lower floor.
        level.ground.collisionBlocks.add(0, ladder.topSupport());
    }

    private void escalator(TiledObject o) {
        if (RoomChecks.sunken(o)) {
            SunkenLog log = new SunkenLog(assets, level.player, o.x, o.y, RoomChecks.back(o), RoomChecks.ahead(o), checks.mechanismKey(o), o.propBool("startNeg", false));
            level.ground.escalators.add(log);
            memory.owners.put(o.id, log);
            return;
        }
        Escalator escalator = new Escalator(assets, o.x, o.y, o.width, o.height, o.propBool("isVertical", false), RoomChecks.back(o), RoomChecks.ahead(o),
            checks.mechanismKey(o), o.propBool("running", true), o.propBool("startNeg", false));
        escalator.setOnTurn(() -> level.mechanisms.liftTurned(escalator));
        level.ground.escalators.add(escalator);
        memory.owners.put(o.id, escalator);
    }

    /** The boss raises and lowers its lifts, so they start at rest like the fight and no state is kept. */
    private void bossLift(TiledObject o) {
        BossLift lift = new BossLift(assets, o.x, o.y, o.width, o.height);
        level.ground.escalators.add(lift);
        level.bossLifts.add(lift);
    }

    private void fallingPlatform(TiledObject o) {
        FallingPlatform platform = checks.fallingPlatform(o, level::queueSpawn);
        if (platform.skin() == FallingPlatform.Skin.CRUST) {
            platform.onWarning(() -> cues.crustCracked(platform));
            platform.onGiveWay(() -> cues.crustGaveWay(platform, level.player));
        } else platform.onGiveWay(() -> cues.platformGaveWay(platform));
        support(o, platform);
    }

    private void hummock(TiledObject o) { support(o, checks.hummock(o)); }

    private void support(TiledObject o, FallingPlatform platform) {
        level.ground.fallingPlatforms.add(platform);
        memory.owners.put(o.id, platform);
    }

    private void blackWater(TiledObject o) { level.bogs.add(checks.bog(o, false)); }

    private void risingWater(TiledObject o) {
        level.flood = new RisingWater(assets, checks.flood(o), level.ground, game.trapWarnings(), this::trapHero, cues);
        add(o, level.flood);
        level.bogs.add(level.flood.surface());
    }

    // ---- monsters ----

    private void bat(TiledObject o) {
        add(o, new Bat(assets, game, o.x, o.y, o.width, o.height, o.propBool("isVertical", false), RoomChecks.back(o), RoomChecks.ahead(o)));
    }

    private void redMob(TiledObject o) { walkingMob(o, new RedMob(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o))); }
    private void yellowMob(TiledObject o) { walkingMob(o, new YellowMob(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o))); }

    private void walkingMob(TiledObject o, WalkingMob mob) {
        mob.setRhythmSeed((int) o.propFloat("rhythm", o.id)); // D173
        add(o, mob);
    }

    private void beetle(TiledObject o) { add(o, new Beetle(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o))); }

    private void flyingBeetle(TiledObject o) {
        FlyingBeetle beetle = new FlyingBeetle(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o));
        beetle.flyOver(checks.map.floors());
        add(o, beetle);
    }

    private void swarm(TiledObject o) {
        add(o, new MosquitoSwarm(assets, game, o.x, o.y, o.propBool("isVertical", false), RoomChecks.back(o), RoomChecks.ahead(o)));
    }

    private void spider(TiledObject o) {
        add(o, o.polyline != null ? new Spider(assets, game, Spider.Route.trace(o.polyline, checks.map.solids()))
            : new Spider(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o)));
    }

    private void snail(TiledObject o) { add(o, new Snail(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o))); }
    private void frog(TiledObject o) { add(o, new Frog(assets, game, o.polyline)); }
    private void leech(TiledObject o) { add(o, new Leech(assets, game, o.x, o.y, o.propFloat("phase", 0))); }
    private void hedgehog(TiledObject o) { add(o, new Hedgehog(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o))); }

    /** On which side of the bird the trunk of its bough stands. */
    private static boolean trunkLeft(TiledObject o) { return "left".equals(o.prop("trunk", "")); }

    private void magpie(TiledObject o) { add(o, new Magpie(assets, game, o.x, o.y, o.width, o.height, trunkLeft(o))); }

    private void magpieBough(TiledObject o) {
        level.objects.add(new MagpieBough(assets, o.x, o.y + Magpie.FRAME_HEIGHT, Magpie.FRAME_WIDTH, trunkLeft(o)));
    }

    private void dripStalactite(TiledObject o) { add(o, new DripStalactite(assets, game, o.x, o.y, level.ground, () -> level.player, cues)); }

    private void wolf(TiledObject o) {
        add(o, o.polyline != null ? new Wolf(assets, game, Wolf.Route.trace(o.polyline))
            : new Wolf(assets, game, o.x, o.y, o.width, o.height, RoomChecks.back(o), RoomChecks.ahead(o)));
    }

    private void owl(TiledObject o) { add(o, new Owl(assets, game, o.x, o.y, o.width, o.height, trunkLeft(o), Watch.parsePhase(o.prop("phase", "")))); }

    private void owlBough(TiledObject o) {
        level.objects.add(new OwlBough(assets, o.x, o.y + Owl.FRAME_HEIGHT, Owl.FRAME_WIDTH, trunkLeft(o)));
    }

    /** The boss is no monster of the room's memory: its fight starts over on every entry. */
    private void boss(TiledObject o) {
        level.boss = new Boss(assets, game, level, o.x, o.y, checks.bossArena(o));
        level.boss.setPlayer(level.player);
        level.boss.setRoom(level.ground, level.fx);
        level.objects.add(level.boss);
    }

    // ---- traps ----

    /** The hero's body box for the traps that watch for him, or null while he cannot be hurt. */
    private Rectangle trapHero() { return level.player.canLeaveRoom() ? level.player.hitboxBoundsInto(trapHeroScratch) : null; }

    private void kill() { level.player.collidedWithActor(false); }

    private void bomb(TiledObject o) {
        add(o, new Bomb(assets, game, level::queueSpawn, blast -> {
            if (blast.overlaps(level.player.hitboxBoundsInto(trapHeroScratch))) kill();
            level.fx.shakeAfterBlast(level.player, ScreenShake.BLAST_AMPLITUDE_PX, ScreenShake.BLAST_SECONDS);
        }, o.x, o.y, o.width, o.height));
    }

    /**
     * FallingBranch / FallingStone (D45, #232). Properties: {@code zoneX, zoneY, zoneWidth, zoneHeight} (the
     * trigger zone, absolute world px, required, inside this room); stone only: {@code skin} (default forest) and {@code ahead} (it strikes ahead of a runner, #945), and {@code trunk} for the skin {@code bough} (the side its tree stands on, D348; a {@code roof-bough} has none, D355). A stone's y is where its lip hangs (#792); {@code lipTop} was removed.
     * The object's own rectangle is the hanging position and the lethal footprint; it falls to the first solid
     * (Collisions layer, not QuickSand) below it. Traps are rebuilt with every room activation, so retry,
     * Restart Level and room re-entry all re-arm them.
     */
    private void fallingTrap(TiledObject o) {
        FallingTrapLayout.Spec spec = checks.fallingTrap(o);
        float x = spec.body().x + spec.body().width / 2f, floor = spec.landing(), width = spec.body().width;
        boolean bough = spec.wood();
        FallingTrap trap = spec.stone()
            ? new FallingStone(assets, spec.skin(), spec.ahead(), spec.body(), spec.zone(), floor, spec.lipTop(), game.trapWarnings(), this::fallingTrapHero, this::heroGrounded, this::kill)
                .shadowOnFloor(spec.shadowFrom(), spec.shadowTo(), spec.offFloor())
            : new FallingBranch(assets, spec.body(), spec.zone(), floor, game.trapWarnings(), this::fallingTrapHero, this::heroGrounded, this::kill);
        if (bough) ((FallingStone) trap).onCrack(cues::boughCracked);
        if (bough && spec.skin().onTrunk()) ((FallingStone) trap).fromTrunk(spec.trunkRight());
        trap.onImpact(spec.stone() && !bough ? () -> cues.stoneLanded(x, floor, width) : () -> {
            if (level.flood != null && level.flood.level() <= floor) cues.branchSank(x, level.flood.level());
            else cues.branchLanded(x, floor, width);
        });
        add(o, trap);
    }

    /** A falling trap sees the hero while he cannot be hurt too. */
    private Rectangle fallingTrapHero() { return level.player.hitboxBoundsInto(trapHeroScratch); }
    private boolean heroGrounded() { return level.player.isOnGround(); }

    private void crystal(TiledObject o) {
        Crystal crystal = new Crystal(assets, level.player, level.ground, game.trapWarnings(), o.x, o.y, Watch.parsePhase(o.prop("phase", "")));
        crystal.setListener(cues);
        add(o, crystal);
    }

    private void thorn(TiledObject o) {
        ThornTrap thorn = ThornTrap.fromMap(assets, game.trapWarnings(), o, this::trapHero, this::kill);
        thorn.onSpring(() -> cues.thornSprung(thorn));
        add(o, thorn);
    }

    private void explosive(TiledObject o) { add(o, ExplosiveTrap.fromMap(assets, game.trapWarnings(), o, this::trapHero, this::kill, () -> cues.explosiveBlast(level.player))); }
    private void honeyFungus(TiledObject o) { fungus(o, HoneyFungus.fromMap(assets, game.trapWarnings(), o, this::trapHero)); }
    private void falseHoneyFungus(TiledObject o) { fungus(o, FalseHoneyFungus.fromMap(assets, game.trapWarnings(), o, this::trapHero)); }

    private void fungus(TiledObject o, FungusTrap fungus) {
        fungus.onBurst(() -> cues.play(TrapCues.SPORE_PUFF_SOUND));
        add(o, fungus);
    }

    private void puffball(TiledObject o) {
        Puffball puffball = checks.puffball(o);
        puffball.onRelease(() -> cues.heard(puffball.extentInto(trapBoxScratch), TrapCues.PUFFBALL_BURST_SOUND));
        add(o, puffball);
    }

    private void thornVine(TiledObject o) { add(o, checks.thornVine(o)); }
    private void deadfall(TiledObject o) { add(o, DeadfallTrap.fromMap(assets, game.trapWarnings(), o, this::trapHero, this::kill, cues)); }

    private void bramble(TiledObject o) {
        Bramble bramble = checks.bramble(o);
        bramble.onCues(() -> cues.heard(bramble.extentInto(trapBoxScratch), TrapCues.BRAMBLE_RUSTLE_SOUND), () -> cues.heard(bramble.extentInto(trapBoxScratch), TrapCues.BRAMBLE_LASH_SOUND));
        add(o, bramble);
    }

    private void hive(TiledObject o) {
        HangingHive hive = checks.hive(o);
        hive.onWarning(() -> cues.heard(hive.extentInto(trapBoxScratch), TrapCues.HIVE_BUZZ_SOUND));
        hive.onRelease(() -> cues.heard(hive.extentInto(trapBoxScratch), TrapCues.STINGER_RAIN_SOUND));
        hive.onKnockDown(() -> cues.heard(hive.extentInto(trapBoxScratch), TrapCues.HIVE_FALL_SOUND));
        add(o, hive);
    }

    private void fissure(TiledObject o) {
        EmberFissure fissure = checks.fissure(o);
        boolean root = fissure instanceof LanceRoot;
        fissure.onWarning(() -> cues.heard(fissure.extentInto(trapBoxScratch), root ? TrapCues.ROOT_CREAK_SOUND : TrapCues.FISSURE_RUMBLE_SOUND));
        fissure.onJet(() -> cues.heard(fissure.extentInto(trapBoxScratch), root ? TrapCues.ROOT_THRUST_SOUND : TrapCues.EMBER_JET_SOUND));
        add(o, fissure);
    }

    private void legHold(TiledObject o) {
        LegHold legHold = checks.legHold(o, this::trapHero);
        legHold.onWarning(() -> cues.heard(legHold.extentInto(trapBoxScratch), TrapCues.LEGHOLD_RATTLE_SOUND));
        legHold.onSnap(() -> cues.heard(legHold.extentInto(trapBoxScratch), TrapCues.LEGHOLD_SNAP_SOUND));
        add(o, legHold);
    }

    private void rollingTrunk(TiledObject o) { add(o, checks.rollingTrunk(o, this::trapHero, cues)); }

    private void snare(TiledObject o) {
        Snare snare = checks.snare(o);
        snare.setPlayer(level.player);
        snare.onWhip(() -> cues.heard(snare.extentInto(trapBoxScratch), TrapCues.SNARE_WHIP_SOUND));
        snare.onFray(() -> cues.heard(snare.extentInto(trapBoxScratch), TrapCues.SNARE_FRAY_SOUND));
        snare.onCut(() -> cues.heard(snare.extentInto(trapBoxScratch), TrapCues.SNARE_CUT_SOUND));
        add(o, snare);
    }

    private void chase(TiledObject o) { add(o, level.chase = checks.chase(o, this::trapHero, cues)); }
}
