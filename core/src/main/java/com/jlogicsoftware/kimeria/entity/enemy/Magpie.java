package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.Watch;
import com.jlogicsoftware.kimeria.entity.objects.AimedThrow;
import com.jlogicsoftware.kimeria.entity.objects.GroundShadow;
import com.jlogicsoftware.kimeria.entity.objects.MagpieBough;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;
import java.util.Map;

/**
 * The forest magpie (#949, D221): the monster that hits the place where the hero will be. It sits on a bough about 160 px above
 * the floor, drawn by {@link MagpieBough}, tossing a pine cone and catching it, and never leaves it. It sees the hero's body within
 * {@link #SIGHT_RANGE} px either way, from a little above its bough down to the floor of its room, cut by solids (a line from its
 * beak to his centre); noticed, it freezes with the cone in its beak, cocks its head and gives its own rattling call (0.5 s, not
 * scaled by the assist). Standing still it only plays with its cone. Only a hero who is moving along (over {@link #MOVING_SPEED}
 * px/s) is thrown at: at that moment the spot is fixed (below), the shared warning starts ({@link TrapWarnings}, sampled once, its
 * facing locked) and the bird rears back while a shadow grows on the floor at the spot. Then the cone is thrown: a high lob,
 * one parabola that comes down on the spot {@link #FLIGHT_SECONDS} after the throw, and bursts there, hit or miss (D93). The bird then
 * reloads for {@link #RELOAD_SECONDS}, harmless, not scaled by the assist. A hero who stops, or turns back, once the shadow shows is
 * missed; the spot never follows him.
 *
 * <p>The spot is where the hero's speed will have carried him by the throw's landing, worked out from his speed, never rolled: his
 * centre plus {@code vx * (TrapWarnings.DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS)} plus {@link #SPOT_LEAD} (against his travel),
 * always with the base warning, so that with the longer-warnings assist the cone lands behind a runner (D220). It is clamped inside
 * the room; the surface it lands on is the first one at or below his feet at that column ({@code RoomGround.surfaceUnder}: a solid, a
 * one-way or moving platform), fixed then; over a pit or inside a wall it moves to the nearest edge of floor, {@link #LIP_INSET}
 * px onto it. The cone crosses the heights a jumping hero's body can be at (0 to 105 px above the floor) in about 0.1 s, so a hero who
 * jumps at an even run is hit as one who runs on the floor is, but for a throw from far off: it comes in at a slant, and some jumps
 * carry him over it (#1287).
 *
 * <p>The cone is owned here, one per magpie, with no allocation (D221): lethal is its core and the small burst at its landing. A
 * hit on the hero lands at the start of the magpie's next frame, so a blade that cuts the cone on the same frame wins. Every weapon
 * breaks it and flies on ({@link Breakable}): the sword's live box and a thrown stone cut it, a fireball and a thrown torch burn it
 * away. A cone in flight flies on when its magpie is killed; a magpie killed during its wind-up throws nothing.
 *
 * <p>Touching the bird is harmless. A stomp (from a ledge above the bough), a fireball, a thrown stone or torch and the sword (from a
 * ledge) kill it in any state; it falls to the floor below and lies there with its wings open as its body (D101, {@link Remains}),
 * which keeps its live palette (D117), lies still when anyone passes (a soft body, D291), is crumbled by the sword or a stomp and burnt by a fireball or a
 * torch; a stone flies through it (D119). Its effects are {@link com.jlogicsoftware.kimeria.effects.MagpieFx}; its sprites are one
 * strip ({@link SpriteSheets#MONSTER_MAGPIE}). World Y grows downward: the floor line is the body's bottom edge, a smaller Y is higher.
 */
public class Magpie extends BodyEnemy<Magpie.State> implements AimedThrow.Thrower, AimedThrow.Shot {
    /** {@code PLAY}: tosses its cone; {@code AIM}: aware, ready (it plays with the cone while the hero stands still); {@code DEAD}: the body. */
    public enum State { PLAY, NOTICE, AIM, WINDUP, THROW, RELOAD, DEAD, BURN }

    public static final float FRAME_WIDTH = 32, FRAME_HEIGHT = 24;
    /** The body hitbox in the 32x24 frame: the back, breast and head are x 9..28, y 5..23 (D10); the tail stays out. */
    private static final float BODY_X = 9, BODY_Y = 5, BODY_WIDTH = 20, BODY_HEIGHT = 19;
    /** The body lying with its wings open: the same centre line, flat on the frame's bottom. */
    private static final float LYING_X = 7, LYING_Y = 14, LYING_WIDTH = 24, LYING_HEIGHT = 10;
    private static final int SIDES = 2;
    private static final int HOLD = 0, TOSS1 = 1, TOSS2 = 2, CATCH = 3, COCK = 4, CALL = 5, REAR = 6, THROW_FRAME = 7, EMPTY1 = 8, EMPTY2 = 9,
        FALL = 10, DEAD_FRAME = 11, FRAMES = 11, CONE_CELL = 12, CONE_FRAMES = 2;

    /** Sight, both ways: the hero's centre this far from the bird's centre along x, from {@link #SIGHT_ABOVE} px over its feet line down. */
    public static final float SIGHT_RANGE = 224, SIGHT_ABOVE = 24;
    /** Only a hero moving along faster than this (px/s) is thrown at. */
    public static final float MOVING_SPEED = 40;
    /** Aware, it loses the hero after this long out of sight and goes back to its play. */
    public static final float LOSE_SECONDS = 1.5f;
    /** The notice in body language: head cocked, a rattling call, cocked, call, cocked (0.5 s, not scaled by the assist). */
    private static final int[] NOTICE_FRAMES = {COCK, CALL, COCK, CALL, COCK};
    private static final float[] NOTICE_SECONDS = {.1f, .1f, .1f, .1f, .1f};
    public static final float NOTICE_TOTAL = totalOf(NOTICE_SECONDS);
    /** The throw frame holds this long; the reload runs from the throw, harmless and not scaled by the assist. */
    public static final float THROW_SECONDS = .15f, RELOAD_SECONDS = 2f;
    private static final float RELOAD_FRAME_SECONDS = .4f;

    /**
     * The play: one cycle, the cone held (0.7 s), flicked up (0.1 s), watched in the air (0.45 s) and caught (0.15 s); the frames of
     * the held, flicked and caught cone carry it in the beak, so the cone is drawn apart only in the air frame, from {@link #AIR_FROM}
     * to {@link #AIR_TO} of the cycle, and rises {@link #PLAY_LIFT} px.
     */
    private static final float PLAY_CYCLE = 1.4f, HELD_UNTIL = .7f, TOSS1_UNTIL = .8f, TOSS2_UNTIL = 1.25f, AIR_FROM = TOSS1_UNTIL, AIR_TO = TOSS2_UNTIL, PLAY_LIFT = 26, ARC = 4;

    /** The beak in the 32x24 frame facing right: the cone is born here and drawn here while it plays. */
    private static final float BEAK_X = 30, BEAK_Y = 9;

    /**
     * The cone's flight (#1287): one parabola, its speed along x even and its fall steady, {@link #CONE_GRAVITY} px/s². It leaves the
     * beak as fast as it must to land {@link #FLIGHT_SECONDS} after the throw: with the floor 160 px under the bird it rises 88 px over
     * the beak in 0.22 s, and higher the higher the spot lies. The lob is high on purpose: a flatter one comes in so low that it strikes
     * a hero who has already stopped short of the spot, when the bird is behind him.
     */
    public static final float FLIGHT_SECONDS = AimedThrow.FLIGHT_SECONDS, CONE_GRAVITY = 3600;
    /** The lethal core, inside the drawn cone (D10); the drawn cone is a 10x10 cell centred on it. */
    public static final float CONE_CORE = AimedThrow.CORE, CONE_DRAW = AimedThrow.DRAW, CONE_WOBBLE_SECONDS = .1f;
    /** A weapon breaks what it visibly touches: the drawn cone, 10x10. */
    public static final float CONE_BREAK = AimedThrow.BREAK;
    /** The cone sheds a spark every this many px it flies. */
    private static final float SPARK_SPACING = 10;
    public static final float BURST_SECONDS = AimedThrow.BURST_SECONDS, BURST_HALF_WIDTH = AimedThrow.BURST_HALF_WIDTH, BURST_HEIGHT = AimedThrow.BURST_HEIGHT;
    public static final float SPOT_LEAD = AimedThrow.SPOT_LEAD, SPOT_MARGIN = AimedThrow.SPOT_MARGIN, LIP_INSET = AimedThrow.LIP_INSET,
        LIP_SEARCH = AimedThrow.LIP_SEARCH, LIP_STEP = AimedThrow.LIP_STEP;
    public static final float SHADOW_WIDTH = AimedThrow.SHADOW_WIDTH;

    /** The pivot, in the 32x24 frame facing right: the middle of the bottom of the lying body. */
    private static final float PIVOT_X = BODY_X + BODY_WIDTH / 2f;
    private static final float BODY_CENTRE_ABOVE_FLOOR = 10;

    /** The load check: the floor under the perch lies this far below the bird's feet line (about 160 px). */
    public static final float MIN_HEIGHT = 120, MAX_HEIGHT = 200;
    /**
     * The load check: no solid and not the room's top this close over the bird, for both end the lob. The cone rises at most 103 px over
     * the beak to a floor {@link #MIN_HEIGHT} px down; a ledge higher than the floor is lobbed at higher still, and is not checked here.
     */
    public static final float LOB_HEADROOM = 104;
    /** The spot's column is looked at for a roof from this far over the beak down; a roof higher than that stops the cone in its flight. */
    private static final float ROOF_ABOVE = 22;
    /** The load check: no spawn or checkpoint of the room within the sight plus this much (px). */
    public static final float SPAWN_CLEARANCE = 32;

    static final String NOTICE_SOUND = "magpie_notice", WINDUP_SOUND = "magpie_windup", WINDUP_LONG_SOUND = "magpie_windup_long",
        THROW_SOUND = "magpie_throw", BURST_SOUND = "magpie_burst";
    public static final String CRUMBLE_SOUND = "remains_crumble", BURN_SOUND = "remains_burn";

    private static final Hitbox STANDING_HITBOX = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT), LYING_HITBOX = Hitbox.rect(LYING_X, LYING_Y, LYING_WIDTH, LYING_HEIGHT);

    private final TextureRegion[] coneFrames;
    private final boolean trunkLeft;
    private final Rectangle boxScratch = new Rectangle();
    /** The cone and its shadow, one per magpie (D221). */
    private final AimedThrow cone;
    private float landClock;
    private boolean gone, landed;
    private float playClock, lostClock, reloadLeft, sparkDue;
    private boolean sparkTip;

    public Magpie(Assets assets, GameContext game, float x, float y, float w, float h, boolean trunkLeft) {
        super(assets, game, "magpie", x, y, w, h, 0, 0, State.class, State.DEAD, State.BURN, com.jlogicsoftware.kimeria.effects.MagpieFx.MAGPIE_CHIPS,
            SpriteSheets.MONSTER_MAGPIE, FRAMES + 1, SpriteSheets.MONSTER_MAGPIE_BODY);
        this.trunkLeft = trunkLeft;
        hitbox = STANDING_HITBOX;
        coneFrames = SpriteSheets.MONSTER_MAGPIE.cells(assets, CONE_CELL, CONE_FRAMES, (int) CONE_DRAW);
        cone = new AimedThrow(this, SpriteSheets.TRAP_SHADOW.row(assets, GroundShadow.FRAMES));
        facingRight = trunkLeft;
        current = State.PLAY;
    }

    public boolean trunkLeft() { return trunkLeft; }
    /** Seconds of the wind-up left (0 outside it). */
    public float warningRemaining() { return warningLeft(current == State.WINDUP); }
    /** Seconds of reload left (0 when it is ready to throw again). */
    public float reloadLeft() { return reloadLeft; }
    /** Its cone flies on without it. */
    @Override public void lethalZones(Zones out) { cone.lethalZones(out); }

    public boolean coneActive() { return cone.active(); }
    /** The cone's core centre (valid while {@link #coneActive()}). */
    public float coneX() { return cone.x(); }
    public float coneY() { return cone.y(); }
    /** True from the commit until the cone lands or is broken: the shadow shows on the floor. */
    public boolean shadowOn() { return cone.shadowOn(); }
    /** Where the cone will land: the spot's x and the surface's y (valid while {@link #shadowOn()}). */
    public float spotX() { return cone.spotX(); }
    public float spotY() { return cone.spotY(); }
    /** The stretch of floor the shadow may cover, at most {@link #SHADOW_WIDTH} px about the spot (valid while {@link #shadowOn()}). */
    public float shadowFrom() { return cone.shadowFrom(); }
    public float shadowTo() { return cone.shadowTo(); }
    /** True while the landing's burst is lethal. */
    public boolean burstActive() { return cone.burstActive(); }

    /** Where the cone is born: its beak, mirrored about the body's centre when it faces left. */
    public float beakX() { return facingRight ? position.x + BEAK_X : position.x + SIDES * pivotX() - BEAK_X; }
    public float beakY() { return position.y + BEAK_Y; }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        // A magpie left behind returns calm on its bough, with no cone in the air and no shadow (D3, D6).
        position.set(spawnX, spawnY);
        velocity.setZero();
        facingRight = trunkLeft;
        cone.clear();
        gone = landed = false;
        hitbox = STANDING_HITBOX;
        reloadLeft = 0;
        enter(State.PLAY);
    }

    @Override
    public void update(float dt) {
        if (!game.isGameStarted() || isRemoved()) return;
        cone.update(dt, ground, player);
        if (isRemoved()) return;
        if (gone) { if (!cone.busy()) removeFromParent(); return; }
        updateBodyOrEnemy(dt);
    }

    @Override
    public void updateEnemy(float dt) {
        stateClock += dt;
        reloadLeft = Math.max(0, reloadLeft - dt);
        velocity.x = 0;
        switch (current) {
            case PLAY -> play(dt);
            case NOTICE -> { if (noticeOver(NOTICE_SECONDS)) enter(State.AIM); }
            case AIM -> aim(dt);
            case WINDUP -> windup(dt);
            case THROW -> { if (track(dt) && stateClock >= THROW_SECONDS) enter(State.RELOAD); }
            case RELOAD -> reload(dt);
            default -> { }
        }
    }

    private boolean heroMoving() { return Math.abs(player.velocity.x) > MOVING_SPEED; }

    private void play(float dt) {
        playClock += dt;
        if (heroPresent() && sees()) startNotice();
    }

    /** It sees the hero: the notice starts, with its own call (D100), and it turns to face him. */
    private void startNotice() {
        lostClock = 0;
        turnToHero();
        startNotice(State.NOTICE, NOTICE_SOUND);
    }

    /** Aware and ready: it follows the hero round; it plays with its cone while he stands still and commits once he moves along. */
    private void aim(float dt) {
        if (!track(dt)) return;
        if (!heroMoving()) { playClock += dt; return; }
        if (reloadLeft <= 0) commit();
    }

    private void reload(float dt) {
        if (!track(dt)) return;
        if (reloadLeft <= 0) enter(State.AIM);
    }

    /** Aware: a hero in sight keeps it watching and facing him; one out of sight for {@link #LOSE_SECONDS} is lost. False when it went back to its play. */
    private boolean track(float dt) {
        if (!heroPresent()) { lose(); return false; }
        if (sees()) {
            lostClock = 0;
            if (current != State.THROW) turnToHero();
            return true;
        }
        lostClock += dt;
        if (lostClock >= LOSE_SECONDS) { lose(); return false; }
        return true;
    }

    private void lose() { enter(State.PLAY); }

    /** It turns to him; on its bough, with him right under it, it keeps the way it faces. */
    private void turnToHero() {
        float hx = player.hitboxBoundsInto(heroScratch).x + heroScratch.width / 2f, dx = hx - centreX();
        if (Math.abs(dx) > 1) facingRight = dx > 0;
    }

    /** It commits: the shared warning, sampled once, its facing locked and the spot fixed; the throw follows whatever the hero does. */
    private void commit() {
        enter(State.WINDUP);
        turnToHero();
        startWarning(TrapWarnings.DEFAULT_WARNING_SECONDS, WINDUP_SOUND, WINDUP_LONG_SOUND);
        cone.aim(ground, player, beakY() - ROOF_ABOVE - CONE_CORE / 2f, warningTotal);
    }

    private void windup(float dt) {
        if (stateClock >= warningTotal) throwCone();
    }

    /** The act (D93): the cone leaves the beak, and the reload starts. */
    private void throwCone() {
        cone.launch(beakX(), beakY());
        sparkDue = 0;
        sparkTip = false;
        reloadLeft = RELOAD_SECONDS;
        enter(State.THROW);
        if (game.playSounds()) game.playSound(THROW_SOUND);
    }

    // ---- sight ---------------------------------------------------------------------------------------------------------

    /** The hero's body is within {@link #SIGHT_RANGE} px either way, not above the band, and nothing solid lies between the beak and him. */
    private boolean sees() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        float hx = hero.x + hero.width / 2f, hy = hero.y + hero.height / 2f;
        if (Math.abs(hx - centreX()) > SIGHT_RANGE) return false;
        if (hero.y + hero.height < position.y + FRAME_HEIGHT - SIGHT_ABOVE) return false;
        return Watch.clearLine(ground, boxScratch, beakX(), beakY(), hx, hy);
    }

    /** The cone's place {@code t} seconds after a throw from ({@code startX}, {@code startY}) to a spot on {@code spotSurface}: its core centre, into {@code out} (x, y). */
    public static void conePath(float startX, float startY, float spotX, float spotSurface, float t, float[] out) {
        float launch = (spotSurface - CONE_DRAW / 2f - startY) / FLIGHT_SECONDS - CONE_GRAVITY * FLIGHT_SECONDS / 2f;   // upward: negative
        out[0] = startX + (spotX - startX) * t / FLIGHT_SECONDS;
        out[1] = startY + (launch + CONE_GRAVITY * t / 2f) * t;
    }

    @Override
    public void path(float fromX, float fromY, float spotX, float surface, float t, float[] out) { conePath(fromX, fromY, spotX, surface, t, out); }

    @Override
    public void flew(float fromX, float fromY, float x, float y) {
        sparkDue += (float) Math.hypot(x - fromX, y - fromY);
        for (; sparkDue >= SPARK_SPACING; sparkDue -= SPARK_SPACING) { sparkTip = !sparkTip; fx.magpie.spark(x, y, sparkTip); }
    }

    @Override
    public void burst(float x, float y) {
        if (fx != null) fx.magpie.burst(x, y);
        if (game.playSounds()) game.playSound(BURST_SOUND);
    }

    @Override
    public void broken(float x, float y, boolean fire) {
        if (ground != null) {
            if (fire) fx.magpie.steam(x, y);
            else fx.magpie.cut(x, y);
        }
        if (game.playSounds()) game.playSound(BURST_SOUND);
    }

    /** The cone in the air, for the weapons: the blade or a stone cuts it, fire steams it away; the weapon flies on (D221). */
    @Override public AimedThrow thrown() { return cone; }

    // ---- death and the body (D101) -------------------------------------------------------------------------------------

    @Override
    protected void drawPoof() { fx.magpie.poof(centreX(), position.y + FRAME_HEIGHT - BODY_CENTRE_ABOVE_FLOOR); }

    @Override public boolean isRemains() { return !gone && super.isRemains(); }
    @Override protected float fadeClock() { return landed ? landClock : 0; }

    /** The bird falls from its bough to the floor below and lies there: a body from the kill on, reached in its standing box until it lands. */
    @Override
    protected void settle(float dt) {
        super.settle(dt);
        if (isOnGround() && !landed) { landed = true; hitbox = LYING_HITBOX; velocity.y = 0; landClock = 0; }
        if (landed) landClock += dt;
    }

    /** The body is gone: at once, or, while its cone still flies, once the cone has ended (the cone flies on, D221). */
    @Override
    protected void finish() {
        if (cone.busy()) gone = true;
        else removeFromParent();
    }

    /** Killed: it falls from its bough and lies with its wings open (D101). Killed winding up, it throws nothing; a cone in flight flies on. */
    @Override
    protected void setDefeated() {
        if (current == State.WINDUP) cone.dropShadow();
        super.setDefeated();
        landed = false;
        setOnGround(false);
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------

    /** The play cycle's frame: the cone held, flicked up, watched in the air, caught. */
    private int playFrame() {
        float t = playClock % PLAY_CYCLE;
        return t < HELD_UNTIL ? HOLD : t < TOSS1_UNTIL ? TOSS1 : t < TOSS2_UNTIL ? TOSS2 : CATCH;
    }

    /** True while the cone it plays with is in the air (drawn as a cone over its head). */
    private boolean playConeUp() {
        if (current != State.PLAY && !(current == State.AIM && player != null && !heroMoving())) return false;
        float t = playClock % PLAY_CYCLE;
        return t >= AIR_FROM && t < AIR_TO;
    }

    int frameIndex() {
        return switch (current) {
            case PLAY -> playFrame();
            case NOTICE -> NOTICE_FRAMES[noticeStep];
            case AIM -> heroPresent() && heroMoving() ? COCK : playFrame();
            case WINDUP -> REAR;
            case THROW -> THROW_FRAME;
            case RELOAD -> ((int) (stateClock / RELOAD_FRAME_SECONDS)) % SIDES == 0 ? EMPTY1 : EMPTY2;
            case DEAD, BURN -> landed ? DEAD_FRAME : FALL;
        };
    }

    @Override
    public void render(Batch batch) {
        cone.renderShadow(batch);
        if (!gone) {
            if (current == State.DEAD || current == State.BURN) renderBody(batch, frames[frameIndex()]);
            else {
                TextureRegion frame = frames[frameIndex()];
                drawFacing(batch, frame, position.x, position.y, FRAME_WIDTH, FRAME_HEIGHT);
                if (playConeUp()) renderPlayCone(batch);
            }
        }
        if (cone.active()) {
            TextureRegion frame = coneFrames[((int) (cone.clock() / CONE_WOBBLE_SECONDS)) % CONE_FRAMES];
            batch.draw(frame, cone.x() - CONE_DRAW / 2f, cone.y() - CONE_DRAW / 2f, CONE_DRAW, CONE_DRAW);
        }
    }

    /** The cone it plays with, in the air: up from the beak and down again in an arc, tumbling. */
    private void renderPlayCone(Batch batch) {
        float u = ((playClock % PLAY_CYCLE) - AIR_FROM) / (AIR_TO - AIR_FROM);
        float x = beakX(), y = beakY() - PLAY_LIFT * ARC * u * (1 - u);
        TextureRegion cone = coneFrames[((int) (playClock / CONE_WOBBLE_SECONDS)) % CONE_FRAMES];
        batch.draw(cone, x - CONE_DRAW / 2f, y - CONE_DRAW / 2f, CONE_DRAW, CONE_DRAW);
    }

    @Override
    protected void drawBody(Batch batch, TextureRegion frame) { drawSwung(batch, frame, PIVOT_X, 0); }

    // ---- load-time checks (D221) -----------------------------------------------------------------------------------------

    /**
     * The load-time checks (D221), on the 32x24 magpie whatever the Tiled object's size: {@code trunk} is {@code left} or
     * {@code right}; the bird and its bough lie inside the room with {@link #LOB_HEADROOM} px over it for the lob; the
     * bird is not inside a solid and none lies in that room over it; the first floor under its body lies {@link #MIN_HEIGHT} to {@link #MAX_HEIGHT} px below its feet
     * line (a free column, so its body falls to it); and no standing place that is a spawn (the entrance body, a checkpoint, the
     * return portal) is within its sight ({@link #SIGHT_RANGE} plus {@link #SPAWN_CLEARANCE} px along x, from its band down): the
     * hero is never seen the moment he appears. {@code floors}: every collision box a body can land on; {@code solids}: those that
     * stop a body or a line (not one-way platforms). Null when the magpie is fine, else what is wrong.
     */
    /** Null when a magpie may live here: not in a cave (D311), and with no {@code perch} property (it sits on a bough only). */
    public static String perchProblem(String perch, boolean cave) {
        if (cave) return "does not live in a cave (D311); a cave has the dripping stalactite";
        return perch.isEmpty() ? null : "has a perch property (it sits on a bough on a trunk only)";
    }

    public static String problem(float x, float y, float w, float h, String trunk, List<Rectangle> floors, List<Rectangle> solids,
                                 Rectangle room, Map<String, Rectangle> standing) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        boolean left = "left".equals(trunk);
        if (!left && !"right".equals(trunk)) return "needs a trunk property, left or right (the side its bough grows from)";
        float feet = y + FRAME_HEIGHT, boughLeft = left ? x - MagpieBough.ROOT_TO_BIRD : x + FRAME_WIDTH + MagpieBough.ROOT_TO_BIRD - MagpieBough.WIDTH;
        if (x < room.x || x + FRAME_WIDTH > room.x + room.width || boughLeft < room.x || boughLeft + MagpieBough.WIDTH > room.x + room.width
            || y - LOB_HEADROOM < room.y || feet > room.y + room.height)
            return "has its bird, bough or throw leaving the room";
        Rectangle bird = new Rectangle(x, y, FRAME_WIDTH, FRAME_HEIGHT), air = new Rectangle(x, y - LOB_HEADROOM, FRAME_WIDTH, LOB_HEADROOM);
        if (hits(bird, solids)) return "stands inside a solid";
        if (hits(air, solids)) return "has a solid within " + (int) LOB_HEADROOM + " px over it, in the way of its throw";
        float columnLeft = x + BODY_X, columnRight = x + BODY_X + BODY_WIDTH, top = Float.MAX_VALUE;
        for (Rectangle f : floors) if (f.x < columnRight && f.x + f.width > columnLeft && f.y >= feet - 1f) top = Math.min(top, f.y);
        if (top == Float.MAX_VALUE) return "has no floor under its bough";
        if (top - feet < MIN_HEIGHT || top - feet > MAX_HEIGHT)
            return "must sit " + (int) MIN_HEIGHT + " to " + (int) MAX_HEIGHT + " px over its floor, not " + (int) (top - feet);
        float centre = x + BODY_X + BODY_WIDTH / 2f;
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) {
            String name = place.getKey();
            if (name.equals("exit")) continue;
            Rectangle box = place.getValue();
            float dx = Math.abs(box.x + box.width / 2f - centre), bottom = box.y + box.height;
            if (dx <= SIGHT_RANGE + SPAWN_CLEARANCE && bottom >= feet - SIGHT_ABOVE) return "sees the " + name + " (within " + (int) (SIGHT_RANGE + SPAWN_CLEARANCE) + " px)";
        }
        return null;
    }
}
