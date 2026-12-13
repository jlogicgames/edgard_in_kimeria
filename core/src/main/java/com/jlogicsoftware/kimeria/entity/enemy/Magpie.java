package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.MagpieBough;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.CollideBody;
import com.jlogicsoftware.kimeria.physics.ProjectileStep;
import com.jlogicsoftware.kimeria.world.Level;

import java.util.List;
import java.util.Map;

/**
 * The forest magpie (#949, D221): the monster that hits the place where the hero will be. It sits on a bough about 160 px above
 * the floor, drawn by {@link MagpieBough}, tossing a pine cone and catching it, and never leaves it. It sees the hero's body within
 * {@link #SIGHT_RANGE} px either way, from a little above its bough down to the floor of its room, cut by solids (a line from its
 * beak to his centre); noticed, it freezes with the cone in its beak, cocks its head and gives its own rattling call (0.5 s, not
 * scaled by the assist). Standing still it only plays with its cone. Only a hero who is moving along (over {@link #MOVING_SPEED}
 * px/s) is thrown at: at that moment the spot is fixed (below), the shared warning starts ({@link TrapWarnings}, sampled once, its
 * facing locked) and the bird rears back while a shadow grows on the floor at the spot. Then the cone is thrown: a short toss up and
 * a fast plummet that lands on the spot {@link #FLIGHT_SECONDS} after the throw, and bursts there, hit or miss (D93). The bird then
 * reloads for {@link #RELOAD_SECONDS}, harmless, not scaled by the assist. A hero who stops, or turns back, once the shadow shows is
 * missed; the spot never follows him.
 *
 * <p>The spot is where the hero's speed will have carried him by the throw's landing, worked out from his speed, never rolled: his
 * centre plus {@code vx * (TrapWarnings.DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS)} plus {@link #SPOT_LEAD} (against his travel),
 * always with the base warning, so that with the longer-warnings assist the cone lands behind a runner (D220). It is clamped inside
 * the room; the surface it lands on is the first one at or below his feet at that column ({@code Level.surfaceUnder}: a solid, a
 * one-way or moving platform), fixed then; over a pit or inside a wall it moves to the nearest edge of floor, {@link #LIP_INSET}
 * px onto it. The cone crosses the heights a jumping hero's body can be at (0 to 105 px above the floor) in about 0.1 s, centred on
 * the moment a runner passes, so a hero who jumps at an even run is hit as one who runs on the floor is.
 *
 * <p>The cone is owned here, one per magpie, with no allocation (D221): lethal is its core and the small burst at its landing. A
 * hit on the hero lands at the start of the magpie's next frame, so a blade that cuts the cone on the same frame wins. Every weapon
 * breaks it and flies on ({@link Breakable}): the sword's live box and a thrown stone cut it, a fireball and a thrown torch burn it
 * away. A cone in flight flies on when its magpie is killed; a magpie killed during its wind-up throws nothing.
 *
 * <p>Touching the bird is harmless. A stomp (from a ledge above the bough), a fireball, a thrown stone or torch and the sword (from a
 * ledge) kill it in any state; it falls to the floor below and lies there with its wings open as its body (D101, {@link Remains}),
 * which keeps its live palette (D117), rocks when anyone passes, is crumbled by the sword or a stomp and burnt by a fireball or a
 * torch; a stone flies through it (D119). Its effects are {@link com.jlogicsoftware.kimeria.effects.MagpieFx}; its sprites are one
 * strip ({@link SpriteSheets#MONSTER_MAGPIE}). World Y grows downward: the floor line is the body's bottom edge, a smaller Y is higher.
 */
public class Magpie extends Enemy<Magpie.State> implements CollideBody, Remains, Breakable {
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
    public static final float NOTICE_TOTAL;
    static {
        float total = 0;
        for (float s : NOTICE_SECONDS) total += s;
        NOTICE_TOTAL = total;
    }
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
     * The cone. The throw's flight: it rises {@link #TOSS_RISE} px in {@link #TOSS_SECONDS} (slowing to a stop), then falls with its
     * distance growing as the cube of the time, so that it arrives at {@link #CRUISE_SPEED}-ish and crosses the hero's body heights
     * in about 0.1 s; its x goes from the beak to the spot by {@link #X_ARRIVE_SECONDS} (a smooth step), so it falls straight over
     * the spot's column for the rest. It lands {@link #FLIGHT_SECONDS} after the throw.
     */
    public static final float FLIGHT_SECONDS = .6f, TOSS_SECONDS = .2f, TOSS_RISE = 22, X_ARRIVE_SECONDS = .45f;
    /** The lethal core, inside the drawn cone (D10); the drawn cone is a 10x10 cell centred on it. */
    public static final float CONE_CORE = 8, CONE_DRAW = 10, CONE_WOBBLE_SECONDS = .1f;
    /** A weapon breaks what it visibly touches: the drawn cone, 10x10. */
    public static final float CONE_BREAK = 10;
    /** The cone sheds a spark every this many px it flies. */
    private static final float SPARK_SPACING = 10;
    /** The burst at the landing: lethal for this long, this wide either side of the spot and this high over its surface. */
    public static final float BURST_SECONDS = .12f, BURST_HALF_WIDTH = 9, BURST_HEIGHT = 14;
    /**
     * The spot's lead: px added to the hero's predicted centre, along his travel (negative: short of it). Tuned (MagpieTest,
     * {@code anEvenRunnerIsHitWhateverHeDoes}: 2352 runs, both ways, 30/60/144 fps, a jump at every sixtieth of a second): every run
     * is hit with a lead from -9 to +3 and some miss at -12 and +6; -3 is the middle of that range.
     */
    public static final float SPOT_LEAD = -3;
    /** The spot stays this far inside the room's sides; at a pit's lip it stands this far onto the floor; a pit's edge is searched this far. */
    public static final float SPOT_MARGIN = 16, LIP_INSET = 6, LIP_SEARCH = 192, LIP_STEP = 2;
    /**
     * The surface under the spot is looked for from this far above the hero's feet: the height of a jump (the player's apex is 74
     * px), so that a runner who jumps onto a step is thrown at where he will stand on it, not on the floor below it.
     */
    private static final float JUMP_REACH = 77;
    /** The cone's flight is checked for solids in steps this long (px). */
    private static final float SOLID_STEP = 2;
    /** The shadow on the floor at the spot is the falling stone's own (D245): this big at its full growth, its bottom edge on the surface line. */
    public static final float SHADOW_WIDTH = SpriteSheets.TRAP_SHADOW.width(), SHADOW_HEIGHT = SpriteSheets.TRAP_SHADOW.height();
    private static final float SHADOW_PROBE = .5f;

    /** The death: the poof starts this long after the hit. The active {@code dead} frame holds this long, then cross-fades into the body sheet over the second (D101). */
    public static final float POOF_DELAY = .08f;
    public static final float BODY_FADE_DELAY = .3f, BODY_FADE_SECONDS = .6f;
    /** The body rocks when the hero's body enters its box grown this many px left and right (D101). */
    public static final float NEAR_REACH = 6;
    /** The pivot, in the 32x24 frame facing right: the middle of the bottom of the lying body. */
    private static final float PIVOT_X = BODY_X + BODY_WIDTH / 2f, PIVOT_Y = FRAME_HEIGHT;
    public static final float BURN_SECONDS = .3f;
    private static final float BURN_FLAMES_PER_SECOND = 70, CHAR_TINT = .15f;
    private static final float LANDING_TOLERANCE = 2;
    private static final float BODY_CENTRE_ABOVE_FLOOR = 10;

    /** The load check: the floor under the perch lies this far below the bird's feet line (about 160 px), the toss needs this much room above. */
    public static final float MIN_HEIGHT = 120, MAX_HEIGHT = 200, TOSS_HEADROOM = 32;
    /** The load check: no spawn or checkpoint of the room within the sight plus this much (px). */
    public static final float SPAWN_CLEARANCE = 32;
    /** Sight is traced from the beak to the hero in steps this long (px). */
    private static final float SIGHT_STEP = 4, SIGHT_PROBE = 2, SMOOTH_A = 3, SMOOTH_B = 2;  // smoothstep: u * u * (3 - 2u)

    static final String NOTICE_SOUND = "magpie_notice", WINDUP_SOUND = "magpie_windup", WINDUP_LONG_SOUND = "magpie_windup_long",
        THROW_SOUND = "magpie_throw", BURST_SOUND = "magpie_burst", DEATH_SOUND = "bounce";
    public static final String CRUMBLE_SOUND = "remains_crumble", BURN_SOUND = "remains_burn";

    private static final Hitbox STANDING_HITBOX = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT), LYING_HITBOX = Hitbox.rect(LYING_X, LYING_Y, LYING_WIDTH, LYING_HEIGHT);

    private final TextureRegion[] frames = new TextureRegion[FRAMES + 1];
    private final TextureRegion[] coneFrames = new TextureRegion[CONE_FRAMES], shadowFrames = new TextureRegion[FallingStone.SHADOW_FRAMES];
    private final TextureRegion bodyFrame;
    private final float spawnX, spawnY;
    private final boolean trunkLeft;
    private final float[] pathScratch = new float[SIDES];
    private final Rectangle heroScratch = new Rectangle(), boxScratch = new Rectangle(), nearScratch = new Rectangle(), moverScratch = new Rectangle(),
        coneScratch = new Rectangle();
    private Level level;
    private boolean inQuickSand;
    private Escalator currentEscalator;
    private final RemainsSwing swing = new RemainsSwing();
    private float flameDue, deadClock, landClock;
    private boolean heroNear, moverNear, poofDone, gone, landed;
    private float stateClock, playClock, lostClock, reloadLeft, warningTotal;
    private int noticeStep;

    // The spot, fixed at the commit, and the shadow that grows there (D71: seen in time to stop; it is the warning).
    private boolean shadowOn;
    private float spotX, spotY, shadowClock, shadowTotal;
    /** The stretch of floor the grown shadow may cover, cut where the floor under the spot ends. */
    private float shadowFrom, shadowTo;

    // The cone, one per magpie (D221): plain fields, no allocation.
    private boolean coneActive, hitPending;
    private float coneX, coneY, coneClock, startX, startY, sparkDue, burstLeft;
    private boolean sparkTip;

    public Magpie(Assets assets, GameContext game, float x, float y, float w, float h, boolean trunkLeft) {
        super(assets, game, "magpie", x, y, w, h, 0, 0, State.class);
        spawnX = x;
        spawnY = y;
        this.trunkLeft = trunkLeft;
        hitbox = STANDING_HITBOX;
        for (int i = 0; i <= FRAMES; i++) frames[i] = SpriteSheets.MONSTER_MAGPIE.frame(assets, i, 0);
        for (int i = 0; i < CONE_FRAMES; i++)
            coneFrames[i] = assets.region(SpriteSheets.MONSTER_MAGPIE.path(), (int) (CONE_CELL * FRAME_WIDTH + i * CONE_DRAW), 0, (int) CONE_DRAW, (int) CONE_DRAW);
        for (int i = 0; i < FallingStone.SHADOW_FRAMES; i++) shadowFrames[i] = SpriteSheets.TRAP_SHADOW.frame(assets, i, 0);
        bodyFrame = SpriteSheets.MONSTER_MAGPIE_BODY.frame(assets, 0, 0);
        facingRight = trunkLeft;
        current = State.PLAY;
    }

    public void setLevel(Level level) { this.level = level; }

    public State state() { return current; }
    public boolean trunkLeft() { return trunkLeft; }
    public float warningTotal() { return warningTotal; }
    /** Seconds of the wind-up left (0 outside it). */
    public float warningRemaining() { return current == State.WINDUP ? Math.max(0, warningTotal - stateClock) : 0; }
    /** Seconds of reload left (0 when it is ready to throw again). */
    public float reloadLeft() { return reloadLeft; }
    public float rockAngle() { return swing.angle(); }
    public boolean coneActive() { return coneActive; }
    /** The cone's core centre (valid while {@link #coneActive()}). */
    public float coneX() { return coneX; }
    public float coneY() { return coneY; }
    /** True from the commit until the cone lands or is broken: the shadow shows on the floor. */
    public boolean shadowOn() { return shadowOn; }
    /** Where the cone will land: the spot's x and the surface's y (valid while {@link #shadowOn()}). */
    public float spotX() { return spotX; }
    public float spotY() { return spotY; }
    /** The stretch of floor the shadow may cover, at most {@link #SHADOW_WIDTH} px about the spot (valid while {@link #shadowOn()}). */
    public float shadowFrom() { return shadowFrom; }
    public float shadowTo() { return shadowTo; }
    /** True while the landing's burst is lethal. */
    public boolean burstActive() { return burstLeft > 0; }

    /** The floor line the bird stands on: the bottom of its frame. */
    public float floorY() { return position.y + hitbox.offsetY + hitbox.height; }
    public float centreX() { return hitboxBoundsInto(bodyScratch).x + hitbox.width / 2f; }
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
        coneActive = hitPending = gone = shadowOn = landed = false;
        hitbox = STANDING_HITBOX;
        burstLeft = reloadLeft = 0;
        enter(State.PLAY);
    }

    private void enter(State state) {
        current = state;
        stateClock = flameDue = 0;
        noticeStep = 0;
    }

    @Override
    public void update(float dt) {
        if (!game.isGameStarted() || isRemoved()) return;
        updateCone(dt);
        if (isRemoved()) return;
        if (gone) { if (!coneActive && !hitPending && burstLeft <= 0) removeFromParent(); return; }
        if (current == State.DEAD || current == State.BURN) {
            deadClock += dt;
            if (!poofDone && deadClock >= POOF_DELAY) poof();
            if (fall(dt)) return;
            if (current == State.DEAD) lie(dt);
            else burn(dt);
            return;
        }
        updateEnemy(dt);
    }

    @Override
    public void updateEnemy(float dt) {
        stateClock += dt;
        reloadLeft = Math.max(0, reloadLeft - dt);
        velocity.x = 0;
        switch (current) {
            case PLAY -> play(dt);
            case NOTICE -> notice();
            case AIM -> aim(dt);
            case WINDUP -> windup(dt);
            case THROW -> { if (track(dt) && stateClock >= THROW_SECONDS) enter(State.RELOAD); }
            case RELOAD -> reload(dt);
            default -> { }
        }
    }

    private boolean heroPresent() { return player != null && !player.isRemoved() && player.canLeaveRoom(); }

    private boolean heroMoving() { return Math.abs(player.velocity.x) > MOVING_SPEED; }

    private void play(float dt) {
        playClock += dt;
        if (heroPresent() && sees()) startNotice();
    }

    /** It sees the hero: the notice starts, with its own call (D100), and it turns to face him. */
    private void startNotice() {
        enter(State.NOTICE);
        lostClock = 0;
        faceHero();
        if (game.playSounds()) game.playSound(NOTICE_SOUND);
    }

    private void notice() {
        float elapsed = 0;
        noticeStep = NOTICE_FRAMES.length - 1;
        for (int i = 0; i < NOTICE_SECONDS.length; i++) {
            elapsed += NOTICE_SECONDS[i];
            if (stateClock < elapsed) { noticeStep = i; break; }
        }
        if (stateClock >= NOTICE_TOTAL) enter(State.AIM);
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
            if (current != State.THROW) faceHero();
            return true;
        }
        lostClock += dt;
        if (lostClock >= LOSE_SECONDS) { lose(); return false; }
        return true;
    }

    private void lose() { enter(State.PLAY); }

    private void faceHero() {
        float hx = player.hitboxBoundsInto(heroScratch).x + heroScratch.width / 2f, dx = hx - centreX();
        if (Math.abs(dx) > 1) facingRight = dx > 0;
    }

    /** It commits: the shared warning, sampled once, its facing locked and the spot fixed; the throw follows whatever the hero does. */
    private void commit() {
        enter(State.WINDUP);
        faceHero();
        TrapWarnings warnings = game.trapWarnings();
        warningTotal = warnings != null ? warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS) : TrapWarnings.DEFAULT_WARNING_SECONDS;
        chooseSpot();
        shadowOn = true;
        shadowClock = 0;
        shadowTotal = warningTotal + FLIGHT_SECONDS;
        if (game.playSounds()) game.playSound(warningTotal > TrapWarnings.DEFAULT_WARNING_SECONDS ? WINDUP_LONG_SOUND : WINDUP_SOUND);
    }

    private void windup(float dt) {
        if (stateClock >= warningTotal) throwCone();
    }

    /** The act (D93): the cone leaves the beak, and the reload starts. */
    private void throwCone() {
        coneActive = true;
        hitPending = false;
        startX = coneX = beakX();
        startY = coneY = beakY();
        coneClock = sparkDue = 0;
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
        return clearLine(beakX(), beakY(), hx, hy);
    }

    /** True when no solid lies on the straight line between the two points, traced in steps of {@link #SIGHT_STEP} (a missing level is a wall). */
    private boolean clearLine(float fromX, float fromY, float toX, float toY) {
        if (level == null) return false;
        float dx = toX - fromX, dy = toY - fromY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / SIGHT_STEP));
        for (int i = 1; i < steps; i++) {
            float px = fromX + dx * i / steps, py = fromY + dy * i / steps;
            if (level.blocksObject(boxScratch.set(px - SIGHT_PROBE / 2, py - SIGHT_PROBE / 2, SIGHT_PROBE, SIGHT_PROBE), false)) return false;
        }
        return true;
    }

    // ---- the spot ------------------------------------------------------------------------------------------------------

    /**
     * Fixes where the cone lands: where the hero will be {@code DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS} from now at his speed (the
     * base warning, whatever the assist), a little short of it ({@link #SPOT_LEAD}), inside the room. {@code spotY} is the first
     * standing surface below a jump's height over his feet there ({@link #JUMP_REACH}) that the cone can fall onto: never inside a
     * solid or under a roof. A hero carried by a horizontal escalator is thrown at on its platform, where it will be then (his speed
     * already holds the platform's); anywhere else that has no surface, the nearest column that has one.
     */
    private void chooseSpot() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        float feet = hero.y + hero.height, vx = player.velocity.x, dir = Math.signum(vx), centre = hero.x + hero.width / 2f;
        Rectangle room = level != null ? level.currentRoomBounds() : null;
        float x = centre + vx * (TrapWarnings.DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS) + dir * SPOT_LEAD;
        if (room == null) { spotX = x; spotY = feet; shadowFrom = x - SHADOW_WIDTH / 2f; shadowTo = x + SHADOW_WIDTH / 2f; return; }
        float low = room.x + SPOT_MARGIN, high = room.x + room.width - SPOT_MARGIN;
        x = MathUtils.clamp(x, low, high);
        Escalator ride = player.currentEscalator();
        if (ride != null && !ride.isVertical) {
            float shift = ride.riderVelocityX() * (TrapWarnings.DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS);   // simply: it is not followed round its stop
            if (x >= ride.getX() + shift && x <= ride.getX() + ride.getWidth() + shift) {
                spotX = x;
                spotY = ride.getY();
                shadowFrom = Math.max(x - SHADOW_WIDTH / 2f, ride.getX() + shift);
                shadowTo = Math.min(x + SHADOW_WIDTH / 2f, ride.getX() + ride.getWidth() + shift);
                return;
            }
        }
        float surface = surfaceAt(x, feet);
        if (Float.isNaN(surface)) {
            // Over a pit, inside a wall, under a roof: the nearest column that has a surface, on the hero's side first, a few px onto it.
            float towardHero = dir == 0 ? -1 : -dir;
            boolean found = false;
            for (float d = LIP_STEP; d <= LIP_SEARCH && !found; d += LIP_STEP) {
                for (int side = 0; side < SIDES && !found; side++) {
                    float way = side == 0 ? towardHero : -towardHero, edge = x + way * d;
                    if (edge < low || edge > high || Float.isNaN(surfaceAt(edge, feet))) continue;
                    float inside = MathUtils.clamp(edge + way * LIP_INSET, low, high), s2 = surfaceAt(inside, feet);
                    if (Float.isNaN(s2)) continue;
                    x = inside;
                    surface = s2;
                    found = true;
                }
            }
            if (!found) { x = MathUtils.clamp(centre, low, high); surface = feet; }
        }
        spotX = x;
        spotY = surface;
        fitShadow();
    }

    /** The shadow lies on the floor only: from the spot outwards as far as that floor goes, at most its full width. The spot does not move. */
    private void fitShadow() {
        shadowFrom = shadowTo = spotX;
        if (!shadowFloorAt(spotX)) { shadowFrom -= SHADOW_WIDTH / 2f; shadowTo += SHADOW_WIDTH / 2f; return; }   // no floor anywhere: the whole warning is drawn
        for (int i = 0; i < SHADOW_WIDTH / 2f && shadowFloorAt(shadowFrom - 1); i++) shadowFrom--;
        for (int i = 0; i < SHADOW_WIDTH / 2f && shadowFloorAt(shadowTo + 1); i++) shadowTo++;
    }

    /** True when the spot's floor goes on in column {@code x}: a standing surface at its height, with nothing solid on it. */
    private boolean shadowFloorAt(float x) {
        return !Float.isNaN(level.surfaceUnder(x, spotY - SHADOW_PROBE, spotY + SHADOW_PROBE))
            && !level.blocksObject(boxScratch.set(x - SHADOW_PROBE / 2, spotY - SHADOW_HEIGHT, SHADOW_PROBE, SHADOW_HEIGHT - 1), false);
    }

    /**
     * The surface the cone can land on in column {@code x}: the first standing surface from {@link #JUMP_REACH} px over
     * {@code heroFeet} down, with the column from the cone's apex to it free of solids; NaN when there is none.
     */
    private float surfaceAt(float x, float heroFeet) {
        Rectangle room = level.currentRoomBounds();
        float surface = level.surfaceUnder(x, heroFeet - JUMP_REACH, room.y + room.height), apex = beakY() - TOSS_RISE - CONE_CORE / 2f;
        if (Float.isNaN(surface) || surface - CONE_DRAW <= apex) return Float.NaN;
        if (level.blocksObject(boxScratch.set(x - CONE_CORE / 2f, apex, CONE_CORE, surface - 1 - apex), false)) return Float.NaN;
        return surface;
    }

    // ---- the cone ------------------------------------------------------------------------------------------------------

    /** The cone's place {@code t} seconds after the throw (see {@link #FLIGHT_SECONDS}), written into {@link #coneX} and {@link #coneY}. */
    private void coneAt(float t) {
        conePath(startX, startY, spotX, spotY, t, pathScratch);
        coneX = pathScratch[0];
        coneY = pathScratch[1];
    }

    /** The cone's place {@code t} seconds after a throw from ({@code startX}, {@code startY}) to a spot on {@code spotSurface}: its core centre, into {@code out} (x, y). */
    public static void conePath(float startX, float startY, float spotX, float spotSurface, float t, float[] out) {
        float landY = spotSurface - CONE_DRAW / 2f, apex = startY - TOSS_RISE;
        float u = Math.min(1f, t / X_ARRIVE_SECONDS);
        out[0] = startX + (spotX - startX) * u * u * (SMOOTH_A - SMOOTH_B * u);
        if (t < TOSS_SECONDS) {
            float r = 1f - t / TOSS_SECONDS;
            out[1] = startY - TOSS_RISE * (1f - r * r);
        } else {
            float f = Math.min(1f, (t - TOSS_SECONDS) / (FLIGHT_SECONDS - TOSS_SECONDS));
            out[1] = apex + (landY - apex) * f * f * f;
        }
    }

    /** The cone in flight: a pending hit lands first (the hit of last frame; a blade since would have cut it), then it moves. */
    private void updateCone(float dt) {
        if (hitPending) {
            hitPending = false;
            if (coneActive || burstLeft > 0) {
                if (heroPresent()) player.collidedWithActor(false);
                if (coneActive) endCone();
            }
        }
        if (shadowOn) shadowClock += dt;
        if (burstLeft > 0) {
            burstLeft = Math.max(0, burstLeft - dt);
            if (burstLeft > 0 && heroPresent() && !player.isGotHit() && heroInBurst()) hitPending = true;
        }
        if (!coneActive || level == null) return;
        int steps = ProjectileStep.count(dt);
        float step = ProjectileStep.frameSeconds(dt) / steps;
        for (int i = 0; i < steps && coneActive; i++) {
            float fromX = coneX, fromY = coneY;
            coneClock += step;
            boolean landing = coneClock >= FLIGHT_SECONDS;
            if (landing) coneClock = FLIGHT_SECONDS;
            coneAt(coneClock);
            boolean stopped = stoppedBySolid(fromX, fromY);
            sparkDue += (float) Math.hypot(coneX - fromX, coneY - fromY);
            for (; sparkDue >= SPARK_SPACING; sparkDue -= SPARK_SPACING) { sparkTip = !sparkTip; level.magpieFx().spark(coneX, coneY, sparkTip); }
            float half = CONE_CORE / 2f, left = Math.min(fromX, coneX) - half, top = Math.min(fromY, coneY) - half;
            Rectangle swept = coneScratch.set(left, top, Math.abs(coneX - fromX) + CONE_CORE, Math.abs(coneY - fromY) + CONE_CORE);
            if (heroPresent() && !player.isGotHit() && swept.overlaps(player.hitboxBoundsInto(heroScratch))) { hitPending = true; return; }
            if (stopped) { endCone(); return; }
            if (landing) { land(); return; }
        }
    }

    /**
     * The cone flew from ({@code fromX}, {@code fromY}) to its new place: along that way, in steps of {@link #SOLID_STEP}, the first
     * solid (a wall, a slab, a lift; not a one-way platform) stops it on the last free place. True when it was stopped.
     */
    private boolean stoppedBySolid(float fromX, float fromY) {
        float dx = coneX - fromX, dy = coneY - fromY, half = CONE_CORE / 2f, lastX = fromX, lastY = fromY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / SOLID_STEP));
        for (int i = 1; i <= steps; i++) {
            float px = fromX + dx * i / steps, py = fromY + dy * i / steps;
            if (level.blocksObject(boxScratch.set(px - half, py - half, CONE_CORE, CONE_CORE), false)) {
                coneX = lastX;
                coneY = lastY;
                return true;
            }
            lastX = px;
            lastY = py;
        }
        return false;
    }

    /** The cone reaches its spot: the burst, hit or miss (D93), lethal for {@link #BURST_SECONDS}. */
    private void land() {
        coneActive = false;
        shadowOn = false;
        burstLeft = BURST_SECONDS;
        if (level != null) level.magpieFx().burst(spotX, spotY);
        if (game.playSounds()) game.playSound(BURST_SOUND);
        if (heroPresent() && !player.isGotHit() && heroInBurst()) hitPending = true;
    }

    private boolean heroInBurst() {
        return coneScratch.set(spotX - BURST_HALF_WIDTH, spotY - BURST_HEIGHT, SIDES * BURST_HALF_WIDTH, BURST_HEIGHT).overlaps(player.hitboxBoundsInto(heroScratch));
    }

    /** The cone ends where it is, on the hero (D93): its burst there, and its sound. */
    private void endCone() {
        coneActive = false;
        shadowOn = false;
        if (level != null) level.magpieFx().burst(coneX, coneY);
        if (game.playSounds()) game.playSound(BURST_SOUND);
    }

    @Override public boolean isBreakable() { return coneActive; }

    @Override public Rectangle breakableInto(Rectangle out) {
        return out.set(coneX - CONE_BREAK / 2f, coneY - CONE_BREAK / 2f, CONE_BREAK, CONE_BREAK);
    }

    /** A weapon reaches the cone: the blade or a stone cuts it, fire steams it away; the weapon flies on (D221). */
    @Override public void breakApart(boolean fire) {
        if (!coneActive) return;
        coneActive = hitPending = shadowOn = false;
        if (level != null) {
            if (fire) level.magpieFx().steam(coneX, coneY);
            else level.magpieFx().cut(coneX, coneY);
        }
        if (game.playSounds()) game.playSound(BURST_SOUND);
    }

    // ---- death and the body (D101) -------------------------------------------------------------------------------------

    private void poof() {
        poofDone = true;
        if (level != null) level.magpieFx().poof(centreX(), position.y + FRAME_HEIGHT - BODY_CENTRE_ABOVE_FLOOR);
    }

    /** The bird falls from its bough to the floor below and lies there; the body is Remains once it has landed. True when it left the room. */
    private boolean fall(float dt) {
        if (level == null) return false;
        velocity.x = 0;
        applyGravity(dt);
        checkVerticalCollisions(level, dt);
        if (isOnGround() && !landed) { landed = true; hitbox = LYING_HITBOX; velocity.y = 0; landClock = 0; }
        if (landed) landClock += dt;
        Rectangle room = level.currentRoomBounds();
        if (position.y <= room.y + room.height) return false;
        finish();
        return true;
    }

    /** The body is gone: at once, or, while its cone still flies, once the cone has ended (the cone flies on, D221). */
    private void finish() {
        if (coneActive || hitPending || burstLeft > 0) gone = true;
        else removeFromParent();
    }

    private void lie(float dt) {
        if (!landed) return;
        stateClock += dt;
        if (heroPresent() && stompedOn()) { player.velocity.y = -BOUNCE_HEIGHT; crumble(); return; }
        boolean near = heroPresent() && heroNear();
        if (near && !heroNear) push();
        heroNear = near;
        // D119: anyone moving through the body rocks it, not only the hero (monsters, the boss).
        Enemy<?> mover = Remains.moverNear(level, this, grownBox(), moverScratch);
        if (mover != null && !moverNear) swing.push(Math.signum(mover.velocity.x));
        moverNear = mover != null;
        swing.update(dt);
    }

    /** The body's box grown {@link #NEAR_REACH} left and right, in {@code nearScratch}. */
    private Rectangle grownBox() {
        Rectangle body = hitboxBoundsInto(nearScratch);
        body.set(body.x - NEAR_REACH, body.y, body.width + SIDES * NEAR_REACH, body.height);
        return body;
    }

    private boolean heroNear() {
        return grownBox().overlaps(player.hitboxBoundsInto(heroScratch));
    }

    private boolean stompedOn() {
        Rectangle body = hitboxBoundsInto(nearScratch);
        return body.overlaps(player.hitboxBoundsInto(heroScratch)) && player.velocity.y > 0
            && player.previousFeetY() <= body.y + LANDING_TOLERANCE;
    }

    private void push() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        float direction = player.velocity.x != 0 ? Math.signum(player.velocity.x) : hero.x + hero.width / 2f < centreX() ? 1 : -1;
        swing.push(direction);
    }

    private void burn(float dt) {
        stateClock += dt;
        float cx = centreX(), floor = floorY();
        flameDue += BURN_FLAMES_PER_SECOND * dt;
        while (flameDue >= 1) { flameDue -= 1; if (level != null) level.remainsFx().burnFlame(cx, floor); }
        if (stateClock >= BURN_SECONDS) {
            if (level != null) level.remainsFx().burnOut(cx, floor);
            finish();
        }
    }

    @Override public boolean isRemains() { return current == State.DEAD && landed && !gone && !isRemoved(); }
    @Override public Rectangle remainsInto(Rectangle out) { return hitboxBoundsInto(out); }

    @Override
    public void crumble() {
        if (!isRemains()) return;
        if (!poofDone) poof();
        if (level != null) level.remainsFx().crumble(centreX(), floorY(), com.jlogicsoftware.kimeria.effects.MagpieFx.MAGPIE_CHIPS);
        if (game.playSounds()) game.playSound(CRUMBLE_SOUND);
        finish();
    }

    @Override
    public void burnUp() {
        if (!isRemains()) return;
        if (!poofDone) poof();
        enter(State.BURN);
        if (level != null) level.remainsFx().burnGlow(centreX(), floorY(), BURN_SECONDS);
        if (game.playSounds()) game.playSound(BURN_SOUND);
    }

    /** A fireball, a thrown stone or torch ({@code gotHit}) kills it in any state; a stomp kills it with the bounce; touch is harmless. */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (gotHit) { die(); return; }
        if (!stompedByPlayer()) return; // touch is harmless (D221)
        player.velocity.y = -BOUNCE_HEIGHT;
        die();
    }

    /** The sword kills it in any state, with the light spray of D65 (through {@link Enemy#hitBySword}); on the body, it crumbles it. */
    @Override
    public void hitBySword(Level level) {
        if (isRemains()) { crumble(); return; }
        super.hitBySword(level);
    }

    /** Killed: it falls from its bough and lies with its wings open (D101). Killed winding up, it throws nothing; a cone in flight flies on. */
    private void die() {
        if (current == State.WINDUP) shadowOn = false;
        enter(State.DEAD);
        pendingRemoval = true;
        poofDone = heroNear = moverNear = landed = false;
        swing.reset();
        deadClock = 0;
        velocity.setZero();
        setOnGround(false);
        if (game.playSounds()) game.playSound(DEATH_SOUND);
    }

    @Override
    protected void setDefeated() { die(); }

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

    public float bodyFade() {
        if ((current != State.DEAD && current != State.BURN) || !landed) return 0;
        return Math.min(1f, Math.max(0f, (landClock - BODY_FADE_DELAY) / BODY_FADE_SECONDS));
    }

    @Override
    public void render(Batch batch) {
        if (shadowOn) renderShadow(batch);
        if (!gone) {
            if (current == State.DEAD || current == State.BURN) renderBody(batch);
            else {
                TextureRegion frame = frames[frameIndex()];
                if (facingRight) batch.draw(frame, position.x, position.y, FRAME_WIDTH, FRAME_HEIGHT);
                else batch.draw(frame, position.x + SIDES * pivotX(), position.y, -FRAME_WIDTH, FRAME_HEIGHT);
                if (playConeUp()) renderPlayCone(batch);
            }
        }
        if (coneActive) {
            TextureRegion cone = coneFrames[((int) (coneClock / CONE_WOBBLE_SECONDS)) % CONE_FRAMES];
            batch.draw(cone, coneX - CONE_DRAW / 2f, coneY - CONE_DRAW / 2f, CONE_DRAW, CONE_DRAW);
        }
    }

    /** The cone it plays with, in the air: up from the beak and down again in an arc, tumbling. */
    private void renderPlayCone(Batch batch) {
        float u = ((playClock % PLAY_CYCLE) - AIR_FROM) / (AIR_TO - AIR_FROM);
        float x = beakX(), y = beakY() - PLAY_LIFT * ARC * u * (1 - u);
        TextureRegion cone = coneFrames[((int) (playClock / CONE_WOBBLE_SECONDS)) % CONE_FRAMES];
        batch.draw(cone, x - CONE_DRAW / 2f, y - CONE_DRAW / 2f, CONE_DRAW, CONE_DRAW);
    }

    /**
     * The falling stone's dark shadow (D245) on the floor at the spot: it grows as the stone's does, over the wind-up and the flight, and is
     * seen until the cone lands; the part of it past the floor's edge is left out.
     */
    private void renderShadow(Batch batch) {
        float progress = Math.min(1f, shadowClock / shadowTotal), full = SHADOW_WIDTH * FallingStone.shadowScale(progress);
        TextureRegion frame = shadowFrames[FallingStone.shadowFrame(progress)];
        float left = spotX - full / 2f, from = Math.max(left, shadowFrom), width = Math.min(left + full, shadowTo) - from;
        if (left >= shadowFrom && left + full <= shadowTo) batch.draw(frame, left, spotY - SHADOW_HEIGHT, full, SHADOW_HEIGHT);
        else if (width > 0) {
            float texel = (frame.getU2() - frame.getU()) / full, u = frame.getU() + (from - left) * texel;
            batch.draw(frame.getTexture(), from, spotY - SHADOW_HEIGHT, width, SHADOW_HEIGHT, u, frame.getV2(), u + width * texel, frame.getV());
        }
    }

    private void renderBody(Batch batch) {
        float drawX = facingRight ? position.x : position.x + SIDES * (pivotX() - PIVOT_X), y = position.y;
        float scaleX = facingRight ? 1 : -1;
        float saved = batch.getPackedColor();
        float fade = bodyFade();
        float tint = current == State.BURN ? 1f - (1f - CHAR_TINT) * Math.min(1f, stateClock / BURN_SECONDS) : 1f;
        if (fade < 1) {
            batch.setColor(tint, tint, tint, 1f - fade);
            batch.draw(frames[frameIndex()], drawX, y, PIVOT_X, PIVOT_Y, FRAME_WIDTH, FRAME_HEIGHT, scaleX, 1, swing.angle());
        }
        if (fade > 0) {
            batch.setColor(tint, tint, tint, fade);
            batch.draw(bodyFrame, drawX, y, PIVOT_X, PIVOT_Y, FRAME_WIDTH, FRAME_HEIGHT, scaleX, 1, swing.angle());
        }
        batch.setPackedColor(saved);
    }

    // ---- load-time checks (D221) -----------------------------------------------------------------------------------------

    /**
     * The load-time checks (D221), on the 32x24 magpie whatever the Tiled object's size: {@code trunk} is {@code left} or
     * {@code right}; the bird and its bough lie inside the room with {@link #TOSS_HEADROOM} px of free air over it for the toss; the
     * bird is not inside a solid; the first floor under its body lies {@link #MIN_HEIGHT} to {@link #MAX_HEIGHT} px below its feet
     * line (a free column, so its body falls to it); and no standing place that is a spawn (the entrance body, a checkpoint, the
     * return portal) is within its sight ({@link #SIGHT_RANGE} plus {@link #SPAWN_CLEARANCE} px along x, from its band down): the
     * hero is never seen the moment he appears. {@code floors}: every collision box a body can land on; {@code solids}: those that
     * stop a body or a line (not one-way platforms). Null when the magpie is fine, else what is wrong.
     */
    /** The one perch other than a bough on a trunk: a shelf of rock, in a cave only (D209: no tree grows there). */
    public static final String PERCH_ROCK = "rock";

    /** Null when the magpie's {@code perch} is allowed here: empty (a bough on a trunk), or {@link #PERCH_ROCK} in a cave. */
    public static String perchProblem(String perch, boolean cave) {
        if (perch.isEmpty()) return null;
        if (!PERCH_ROCK.equals(perch)) return "has a perch property that is neither empty nor " + PERCH_ROCK;
        return cave ? null : "perches on rock only in a cave (no tree grows there; a forest magpie needs its bough on a trunk)";
    }

    public static String problem(float x, float y, float w, float h, String trunk, List<Rectangle> floors, List<Rectangle> solids,
                                 Rectangle room, Map<String, Rectangle> standing) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        boolean left = "left".equals(trunk);
        if (!left && !"right".equals(trunk)) return "needs a trunk property, left or right (the side its bough grows from)";
        float feet = y + FRAME_HEIGHT, boughLeft = left ? x - MagpieBough.ROOT_TO_BIRD : x + FRAME_WIDTH + MagpieBough.ROOT_TO_BIRD - MagpieBough.WIDTH;
        if (x < room.x || x + FRAME_WIDTH > room.x + room.width || boughLeft < room.x || boughLeft + MagpieBough.WIDTH > room.x + room.width
            || y - TOSS_HEADROOM < room.y || feet > room.y + room.height)
            return "has its bird, bough or toss leaving the room";
        Rectangle bird = new Rectangle(x, y, FRAME_WIDTH, FRAME_HEIGHT), air = new Rectangle(x, y - TOSS_HEADROOM, FRAME_WIDTH, TOSS_HEADROOM);
        if (hits(bird, solids)) return "stands inside a solid";
        if (hits(air, solids)) return "has a solid within " + (int) TOSS_HEADROOM + " px over it, in the way of its toss";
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

    private static boolean hits(Rectangle box, List<Rectangle> rects) {
        for (Rectangle r : rects) if (r.overlaps(box)) return true;
        return false;
    }

    @Override public Hitbox hitbox() { return hitbox; }
    @Override public boolean isInQuickSand() { return inQuickSand; }
    @Override public void setInQuickSand(boolean value) { inQuickSand = value; }
    @Override public Escalator currentEscalator() { return currentEscalator; }
    @Override public void setCurrentEscalator(Escalator escalator) { currentEscalator = escalator; }
}
