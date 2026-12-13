package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.OwlFx;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.OwlBough;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.CollideBody;
import com.jlogicsoftware.kimeria.world.Level;

import java.util.List;
import java.util.Map;

/**
 * The forest owl (#955, D250): the monster that punishes moving. It sits on a bough about 96 px up, drawn by {@link OwlBough}, and
 * never leaves it until it dives. Its eyes run a clock that starts with the room (on entry, a retry, a revisit): shut for
 * {@link #SHUT_SECONDS}, the lids lifting for the shared warning ({@link TrapWarnings#DEFAULT_WARNING_SECONDS}, 0.4 s, 0.8 s with the
 * longer-warnings assist, sampled again every cycle) with a creak that is the wind-up, open for {@link #OPEN_SECONDS}, and again.
 * The optional property {@code phase} starts the clock that many seconds into the cycle, so that two owls can open in turn.
 *
 * <p>While the eyes are open, a hero who is alive, in the room, within {@link #SIGHT_RANGE} px of its eyes along x, seen (a straight line
 * from its eyes to his head, chest or feet that no solid cuts; one-way platforms do not hide) and moving of his own ({@link
 * Player#isMovingOfOwn()}: in the air, walking, climbing, swinging, throwing, casting, pulling a lever) is dived on: {@link
 * #DIVE_SECONDS}, homing on him every frame, never missing. Standing still, in any pose, or carried by a lift, an escalator or a
 * moving platform, he is not touched; nothing happens in the shut or lifting part of the clock. A dive that has begun goes on whatever he
 * does, and if he dies of something else on the way it goes on, harmless. When the killing hit (the sword's live blade, a fireball, a
 * thrown stone or torch) and the owl's lethal touch meet on one frame the hit wins: the touch lands at the start of the owl's next frame,
 * as the spider's bite. After the dive it flies back to its bough and the clock starts again from shut.
 *
 * <p>The first time the hero is seen within {@link #SIGHT_RANGE} px the owl turns its head to him and hoots, {@link #NOTICE_SECONDS}:
 * a look only (the clock runs on, no chase, not scaled by the assist). It keeps its head turned to him while he is in range and seen.
 * No mark over its head (D100). The lifting lids are the wind-up (the card's exception, D221); the dive needs no second one.
 *
 * <p>Touching the bird is harmless. A fireball, a thrown stone or torch and the sword (when the blade reaches it, so also in the dive)
 * kill it in any state; a stomp never does (the hero bounces, as off the wolf). Killed, it falls to the floor below and lies there, one
 * wing spread, eyes shut, as its body (D101, {@link Remains}), which keeps its live palette (D117), rocks when anyone passes, is crumbled
 * by the sword or a stomp and burnt by a fireball or a torch; a stone flies through it (D119). Its effects are {@link OwlFx}; its
 * sprites are one strip ({@link SpriteSheets#MONSTER_OWL}). World Y grows downward: the floor line is the body's bottom edge.
 */
public class Owl extends Enemy<Owl.State> implements CollideBody, Remains {
    /** {@code SHUT}, {@code LIDS}, {@code OPEN}: the clock on the bough; {@code DIVE}, {@code RETURN}: the act; {@code DEAD}, {@code BURN}: the body. */
    public enum State { SHUT, LIDS, OPEN, DIVE, RETURN, DEAD, BURN }

    public static final float FRAME_WIDTH = 32, FRAME_HEIGHT = 32;
    /** The body hitbox in the 32x32 frame: the owl is 24 px wide and 28 tall, standing on the frame's bottom row (D10). */
    private static final float BODY_X = 4, BODY_Y = 4, BODY_WIDTH = 24, BODY_HEIGHT = 28;
    /** The body lying on its side, wing spread: the same centre line, flat on the frame's bottom. */
    private static final float LYING_X = 1, LYING_Y = 17, LYING_WIDTH = 30, LYING_HEIGHT = 15;
    private static final int SIDES = 2;
    private static final int SHUT_FRAME = 0, LIDS_FRAME = 1, OPEN_FRAME = 2, LOOK_OFFSET = 3, DIVE1 = 6, DIVE2 = 7, FALL = 8, DEAD_FRAME = 9, FRAMES = 9;
    /** The eyes in the 32x32 frame facing front: the sight's origin. */
    private static final float EYE_X = 16, EYE_Y = 13;

    /** Sight, along x from the eyes to the hero's centre; the same on every try (it must not see farther than the player does, 320 px in view). */
    public static final float SIGHT_RANGE = 256;
    /** The creak of the lids is heard this far along x (before it can see him). */
    public static final float HEARING_RANGE = 384;
    /** The clock: shut, lifting (the shared warning), open. */
    public static final float SHUT_SECONDS = 2.4f, OPEN_SECONDS = 1.2f;
    /** The clock's length with the base warning: where {@code phase} wraps (the longer assist only makes the lifting longer). */
    public static final float CYCLE_SECONDS = SHUT_SECONDS + TrapWarnings.DEFAULT_WARNING_SECONDS + OPEN_SECONDS;
    /** The look and hoot at the first sight (not scaled by the assist); the hoots come in these windows, 0.2 s each. */
    public static final float NOTICE_SECONDS = .5f;
    private static final float HOOT1_FROM = .04f, HOOT1_TO = .24f, HOOT2_FROM = .29f, HOOT2_TO = .49f;
    /** The dive, from the bough onto the hero (not scaled by the assist: the lids were the warning), and the flight home. */
    public static final float DIVE_SECONDS = .35f, RETURN_SECONDS = .6f;
    private static final float DIVE_FLAP_SECONDS = .1f, SHED_SPACING = 12, SHED_PALE_RATE = 100;

    /** Sight is traced from the eyes to the hero's head, chest or feet in steps this long (px); the 2 px probe is as the magpie's. */
    private static final float SIGHT_STEP = 4, HEAD_INSET = 3, FEET_INSET = 3, PROBE = 2, PROBE_HALF = 1;

    /** The death: the poof starts this long after the hit. The active {@code dead} frame holds this long, then cross-fades into the body sheet (D101). */
    public static final float POOF_DELAY = .08f;
    public static final float BODY_FADE_DELAY = .3f, BODY_FADE_SECONDS = .6f;
    /** The body rocks when the hero's body enters its box grown this many px left and right (D101). */
    public static final float NEAR_REACH = 6;
    /** The pivot, in the 32x32 frame facing right: the middle of the bottom of the lying body. */
    private static final float PIVOT_X = LYING_X + LYING_WIDTH / 2f, PIVOT_Y = FRAME_HEIGHT;
    public static final float BURN_SECONDS = .3f;
    private static final float BURN_FLAMES_PER_SECOND = 70, CHAR_TINT = .15f;
    private static final float LANDING_TOLERANCE = 2;
    private static final float BODY_CENTRE_ABOVE_FLOOR = 12;

    /** The load check: the floor under the perch lies at least this far below the bird's feet line, for its body to fall on. */
    public static final float MIN_HEIGHT = 64;
    /** The load check: a standing place (a spawn) within the sight plus this much, and not hidden by a solid, fails (px). */
    public static final float SPAWN_CLEARANCE = 32;
    /** The {@code perch} property of an owl that stands on a ledge of rock instead of a bough (a cave, where no tree grows, D209). */
    public static final String PERCH_ROCK = "rock";

    static final String NOTICE_SOUND = "owl_notice", LIDS_SOUND = "owl_lids", LIDS_LONG_SOUND = "owl_lids_long", DIVE_SOUND = "owl_dive",
        DEATH_SOUND = "bounce";
    public static final String CRUMBLE_SOUND = "remains_crumble", BURN_SOUND = "remains_burn";

    private static final Hitbox STANDING_HITBOX = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT), LYING_HITBOX = Hitbox.rect(LYING_X, LYING_Y, LYING_WIDTH, LYING_HEIGHT);

    private final TextureRegion[] frames = new TextureRegion[FRAMES + 1];
    private final TextureRegion bodyFrame;
    private final float spawnX, spawnY, phase;
    private final boolean trunkLeft;
    private final RemainsSwing swing = new RemainsSwing();
    private final Rectangle heroScratch = new Rectangle(), boxScratch = new Rectangle(), nearScratch = new Rectangle(), moverScratch = new Rectangle();
    private Level level;
    private boolean inQuickSand;
    private Escalator currentEscalator;
    private float flameDue, deadClock, landClock;
    private boolean heroNear, moverNear, poofDone, landed;

    // The clock, the look and the dive.
    private float stateClock, warningTotal, lookClock, flapClock, shedDue;
    private boolean noticed, looking, hitPending;
    private float diveX, diveY, targetX, targetY, fromX, fromY;

    public Owl(Assets assets, GameContext game, float x, float y, float w, float h, boolean trunkLeft, float phase) {
        super(assets, game, "owl", x, y, w, h, 0, 0, State.class);
        spawnX = x;
        spawnY = y;
        this.trunkLeft = trunkLeft;
        this.phase = phase;
        hitbox = STANDING_HITBOX;
        for (int i = 0; i <= FRAMES; i++) frames[i] = SpriteSheets.MONSTER_OWL.frame(assets, i, 0);
        bodyFrame = SpriteSheets.MONSTER_OWL_BODY.frame(assets, 0, 0);
        facingRight = trunkLeft;
        startClock();
    }

    public void setLevel(Level level) { this.level = level; }

    public State state() { return current; }
    public boolean trunkLeft() { return trunkLeft; }
    public float phase() { return phase; }
    /** The time into the current part of the clock. */
    public float stateClock() { return stateClock; }
    /** The length of the lifting of this cycle: the warning sampled when the lids began to lift. */
    public float warningTotal() { return warningTotal; }
    /** True once the hero has been seen in range: the head is turned to him while he is in range. */
    public boolean noticed() { return noticed; }
    /** True while the head is turned to the hero (drawn in the look frames). */
    public boolean looking() { return looking; }
    /** Seconds of the first look and hoot left (0 outside it). */
    public float lookLeft() { return lookClock; }
    public float rockAngle() { return swing.angle(); }
    /** The owl's eyes: where its sight starts. */
    public float eyeX() { return position.x + (facingRight ? EYE_X : SIDES * pivotX() - EYE_X); }
    public float eyeY() { return position.y + EYE_Y; }

    /** The floor line the bird stands on: the bottom of its frame. */
    public float floorY() { return position.y + hitbox.offsetY + hitbox.height; }
    public float centreX() { return hitboxBoundsInto(bodyScratch).x + hitbox.width / 2f; }
    private float centreY() { return hitboxBoundsInto(bodyScratch).y + hitbox.height / 2f; }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        // An owl left behind returns calm on its bough, its clock started anew (D3, D6).
        position.set(spawnX, spawnY);
        velocity.setZero();
        facingRight = trunkLeft;
        hitbox = STANDING_HITBOX;
        noticed = looking = hitPending = false;
        lookClock = 0;
        startClock();
    }

    /** The clock starts with the room: {@code phase} seconds into the cycle (0 when it has none). */
    private void startClock() {
        current = State.SHUT;
        stateClock = phase;
        warningTotal = sampleWarning();
        if (stateClock >= SHUT_SECONDS) { current = State.LIDS; stateClock -= SHUT_SECONDS; }
        if (current == State.LIDS && stateClock >= warningTotal) { current = State.OPEN; stateClock -= warningTotal; }
    }

    private float sampleWarning() {
        TrapWarnings warnings = game.trapWarnings();
        return warnings != null ? warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS) : TrapWarnings.DEFAULT_WARNING_SECONDS;
    }

    private void enter(State state) {
        current = state;
        stateClock = flameDue = 0;
    }

    @Override
    public void update(float dt) {
        if (!game.isGameStarted() || isRemoved()) return;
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
        velocity.x = 0;
        if (hitPending) { // last frame's touch: nothing killed the owl since, so it lands
            hitPending = false;
            if (heroPresent()) player.collidedWithActor(false);
            beginReturn();
        }
        lookClock = Math.max(0, lookClock - dt);
        switch (current) {
            case SHUT, LIDS, OPEN -> perch(dt);
            case DIVE -> dive(dt);
            case RETURN -> fly(dt);
            default -> { }
        }
    }

    private boolean heroPresent() { return player != null && !player.isRemoved() && player.canLeaveRoom(); }

    // ---- the clock, the look and the strike -------------------------------------------------------------------------------

    private void perch(float dt) {
        tickClock(dt);
        observe();
        if (current == State.OPEN && heroPresent() && inRange() && player.isMovingOfOwn() && sees()) startDive();
    }

    /** One step of the clock: shut, lifting (sampled afresh, with its creak), open, and round again; the overshoot of a frame is kept. */
    private void tickClock(float dt) {
        stateClock += dt;
        if (current == State.SHUT && stateClock >= SHUT_SECONDS) {
            stateClock -= SHUT_SECONDS;
            current = State.LIDS;
            warningTotal = sampleWarning();
            if (game.playSounds() && heroPresent() && Math.abs(heroCentreX() - eyeX()) <= HEARING_RANGE)
                game.playSound(warningTotal > TrapWarnings.DEFAULT_WARNING_SECONDS ? LIDS_LONG_SOUND : LIDS_SOUND);
        }
        if (current == State.LIDS && stateClock >= warningTotal) { stateClock -= warningTotal; current = State.OPEN; }
        if (current == State.OPEN && stateClock >= OPEN_SECONDS) { stateClock -= OPEN_SECONDS; current = State.SHUT; }
    }

    /** The head turns to a hero in range and in sight, and hoots the first time (a look only: the clock runs on, D100). */
    private void observe() {
        looking = false;
        if (!heroPresent() || !inRange() || !sees()) return;
        faceHero();
        if (!noticed) {
            noticed = true;
            lookClock = NOTICE_SECONDS;
            if (game.playSounds()) game.playSound(NOTICE_SOUND);
        }
        looking = true;
    }

    private float heroCentreX() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        return hero.x + hero.width / 2f;
    }

    private boolean inRange() { return Math.abs(heroCentreX() - eyeX()) <= SIGHT_RANGE; }

    private void faceHero() {
        float dx = heroCentreX() - eyeX();
        if (Math.abs(dx) > 1) facingRight = dx > 0;
    }

    /** True when a straight line from the eyes to the hero's head, chest or feet is cut by no solid (a one-way platform does not hide him). */
    private boolean sees() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        float hx = hero.x + hero.width / 2f;
        return clearLine(hx, hero.y + hero.height / 2f) || clearLine(hx, hero.y + HEAD_INSET) || clearLine(hx, hero.y + hero.height - FEET_INSET);
    }

    /** True when no solid lies on the line from the eyes to the point, traced in steps of {@link #SIGHT_STEP} (a missing level is a wall). */
    private boolean clearLine(float toX, float toY) {
        if (level == null) return false;
        float fromX = eyeX(), fromY = eyeY(), dx = toX - fromX, dy = toY - fromY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / SIGHT_STEP));
        for (int i = 1; i < steps; i++) {
            float px = fromX + dx * i / steps, py = fromY + dy * i / steps;
            if (level.blocksObject(boxScratch.set(px - PROBE_HALF, py - PROBE_HALF, PROBE, PROBE), false)) return false;
        }
        return true;
    }

    // ---- the dive ------------------------------------------------------------------------------------------------------------

    private void startDive() {
        faceHero();
        enter(State.DIVE);
        looking = false;
        diveX = centreX();
        diveY = centreY();
        shedDue = 0;
        flapClock = 0;
        stateClock = 0;
        aim();
        if (level != null) level.owlFx().launch(diveX, diveY);
        if (game.playSounds()) game.playSound(DIVE_SOUND);
    }

    private void aim() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        targetX = hero.x + hero.width / 2f;
        targetY = hero.y + hero.height / 2f;
    }

    /** It homes on him every frame, closing the whole distance by the end of {@link #DIVE_SECONDS}; it does not miss. */
    private void dive(float dt) {
        float before = stateClock;
        stateClock += dt;
        flapClock += dt;
        if (heroPresent()) aim(); // dead of something else, he leaves the last spot: the dive goes on, harmless
        float left = DIVE_SECONDS - before, fraction = left <= dt ? 1f : dt / left;
        float fromX = diveX, fromY = diveY;
        diveX += (targetX - diveX) * fraction;
        diveY += (targetY - diveY) * fraction;
        position.set(diveX - BODY_X - BODY_WIDTH / 2f, diveY - BODY_Y - BODY_HEIGHT / 2f);
        shedDue += (float) Math.hypot(diveX - fromX, diveY - fromY);
        for (; shedDue >= SHED_SPACING; shedDue -= SHED_SPACING) if (level != null) level.owlFx().shed(diveX, diveY, ((int) (shedDue + flapClock * SHED_PALE_RATE)) % SIDES == 0);
        if (heroPresent() && !player.isGotHit() && hitboxBoundsInto(bodyScratch).overlaps(player.hitboxBoundsInto(heroScratch))) hitPending = true;
        else if (stateClock >= DIVE_SECONDS) beginReturn();
    }

    /** True between the frame its dive touched him and the next, when the strike lands unless a hit kills the owl first (the tie). */
    public boolean strikePending() { return hitPending; }

    private void beginReturn() {
        enter(State.RETURN);
        fromX = position.x;
        fromY = position.y;
    }

    /** Back to the bough, harmless, and the clock starts again from shut. */
    private void fly(float dt) {
        stateClock += dt;
        flapClock += dt;
        float u = Math.min(1f, stateClock / RETURN_SECONDS), ease = com.badlogic.gdx.math.Interpolation.smooth.apply(u);
        position.set(fromX + (spawnX - fromX) * ease, fromY + (spawnY - fromY) * ease);
        if (u >= 1f) {
            position.set(spawnX, spawnY);
            enter(State.SHUT);
            warningTotal = sampleWarning();
        }
    }

    // ---- death and the body (D101) -------------------------------------------------------------------------------------------

    private void poof() {
        poofDone = true;
        if (level != null) level.owlFx().poof(centreX(), position.y + FRAME_HEIGHT - BODY_CENTRE_ABOVE_FLOOR);
    }

    /** The bird falls from where it was to the floor below and lies there; the body is Remains once it has landed. True when it left the room. */
    private boolean fall(float dt) {
        if (level == null) return false;
        velocity.x = 0;
        applyGravity(dt);
        checkVerticalCollisions(level, dt);
        if (isOnGround() && !landed) { landed = true; hitbox = LYING_HITBOX; velocity.y = 0; landClock = 0; }
        if (landed) landClock += dt;
        Rectangle room = level.currentRoomBounds();
        if (position.y <= room.y + room.height) return false;
        removeFromParent();
        return true;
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
            removeFromParent();
        }
    }

    @Override public boolean isRemains() { return current == State.DEAD && landed && !isRemoved(); }
    @Override public Rectangle remainsInto(Rectangle out) { return hitboxBoundsInto(out); }

    @Override
    public void crumble() {
        if (!isRemains()) return;
        if (!poofDone) poof();
        if (level != null) level.remainsFx().crumble(centreX(), floorY(), OwlFx.OWL_CHIPS);
        if (game.playSounds()) game.playSound(CRUMBLE_SOUND);
        removeFromParent();
    }

    @Override
    public void burnUp() {
        if (!isRemains()) return;
        if (!poofDone) poof();
        enter(State.BURN);
        if (level != null) level.remainsFx().burnGlow(centreX(), floorY(), BURN_SECONDS);
        if (game.playSounds()) game.playSound(BURN_SOUND);
    }

    /** A fireball, a thrown stone or torch ({@code gotHit}) kills it in any state; a stomp only bounces the hero; touch is harmless (its touch is the dive's). */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (gotHit) { die(); return; }
        if (stompedByPlayer()) player.velocity.y = -BOUNCE_HEIGHT; // a stomp never kills it (D250)
    }

    /** The sword kills it in any state it reaches, with the light spray of D65 (through {@link Enemy#hitBySword}); on the body, it crumbles it. */
    @Override
    public void hitBySword(Level level) {
        if (isRemains()) { crumble(); return; }
        super.hitBySword(level);
    }

    /** Killed: it falls from where it is and lies with one wing spread (D101). A dive in the air ends with it: the touch it had found is void. */
    private void die() {
        enter(State.DEAD);
        pendingRemoval = true;
        hitPending = looking = false;
        poofDone = heroNear = moverNear = landed = false;
        swing.reset();
        deadClock = 0;
        velocity.setZero();
        setOnGround(false);
        if (game.playSounds()) game.playSound(DEATH_SOUND);
    }

    @Override
    protected void setDefeated() { die(); }

    // ---- drawing -------------------------------------------------------------------------------------------------------------

    int frameIndex() {
        return switch (current) {
            case SHUT -> (looking ? LOOK_OFFSET : 0) + SHUT_FRAME;
            case LIDS -> (looking ? LOOK_OFFSET : 0) + LIDS_FRAME;
            case OPEN -> (looking ? LOOK_OFFSET : 0) + OPEN_FRAME;
            case DIVE, RETURN -> ((int) (flapClock / DIVE_FLAP_SECONDS)) % SIDES == 0 ? DIVE1 : DIVE2;
            case DEAD, BURN -> landed ? DEAD_FRAME : FALL;
        };
    }

    /** A 1 px bob at each of the two hoots of the first look. */
    private float bob() {
        if (lookClock <= 0) return 0;
        float elapsed = NOTICE_SECONDS - lookClock;
        return elapsed >= HOOT1_FROM && elapsed < HOOT1_TO || elapsed >= HOOT2_FROM && elapsed < HOOT2_TO ? -1 : 0;
    }

    public float bodyFade() {
        if ((current != State.DEAD && current != State.BURN) || !landed) return 0;
        return Math.min(1f, Math.max(0f, (landClock - BODY_FADE_DELAY) / BODY_FADE_SECONDS));
    }

    @Override
    public void render(Batch batch) {
        if (current == State.DEAD || current == State.BURN) { renderBody(batch); return; }
        TextureRegion frame = frames[frameIndex()];
        float y = position.y + bob();
        if (facingRight) batch.draw(frame, position.x, y, FRAME_WIDTH, FRAME_HEIGHT);
        else batch.draw(frame, position.x + SIDES * pivotX(), y, -FRAME_WIDTH, FRAME_HEIGHT);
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

    // ---- load-time checks (D250) ---------------------------------------------------------------------------------------------

    /**
     * Reads the optional {@code phase} property strictly: empty or missing is 0; otherwise a finite number of seconds from 0 up to
     * (not including) {@link #CYCLE_SECONDS}. NaN when it is anything else.
     */
    public static float parsePhase(String text) {
        if (text == null || text.isEmpty()) return 0;
        try {
            float value = Float.parseFloat(text.trim());
            return Float.isFinite(value) && value >= 0 && value < CYCLE_SECONDS ? value : Float.NaN;
        } catch (NumberFormatException e) {
            return Float.NaN;
        }
    }

    /**
     * The load-time checks (D250), on the 32x32 owl whatever the Tiled object's size: {@code trunk} is {@code left} or {@code right};
     * {@code phase}, if present, is a number of seconds from 0 to under the cycle; the bird and its bough lie inside the room, so its
     * eyes do; the bird is not inside a solid; the first floor under its body lies at least {@link #MIN_HEIGHT} px below its feet line
     * (a free column, so its body falls to it); and no standing place that is a spawn (the entrance body, a checkpoint, the return
     * portal) within {@link #SIGHT_RANGE} plus {@link #SPAWN_CLEARANCE} px along x is in its sight (a line from its eyes to his head,
     * chest or feet that no solid cuts): the hero is never seen the moment he appears. {@code floors}: every collision box a body can land
     * on; {@code solids}: those that stop a body or a line (not one-way platforms). Null when the owl is fine, else what is wrong.
     */
    public static String problem(float x, float y, float w, float h, String trunk, String phase, List<Rectangle> floors, List<Rectangle> solids,
                                 Rectangle room, Map<String, Rectangle> standing) {
        return problem(x, y, w, h, trunk, phase, "", false, floors, solids, room, standing);
    }

    /**
     * The same with the owl's {@code perch}: empty (a bough rooted on a trunk, the forest's) or {@link #PERCH_ROCK} (a cave: no tree grows
     * there, D162/D209, so the bird stands on a ledge of rock, a collision box whose top lies on its feet line under its whole body, and no
     * bough is drawn). Rock is allowed only in a cave ({@code cave}); the ledge is not the floor its body must fall to (it lands on the
     * ledge or past it, and the floor under the ledge is still {@link #MIN_HEIGHT} px lower). {@code trunk} then only says which way it faces.
     */
    public static String problem(float x, float y, float w, float h, String trunk, String phase, String perch, boolean cave, List<Rectangle> floors,
                                 List<Rectangle> solids, Rectangle room, Map<String, Rectangle> standing) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        boolean left = "left".equals(trunk);
        if (!left && !"right".equals(trunk)) return "needs a trunk property, left or right (the side its bough grows from)";
        boolean rock = PERCH_ROCK.equals(perch);
        if (!rock && !perch.isEmpty()) return "has a perch property that is neither empty nor " + PERCH_ROCK;
        if (rock && !cave) return "perches on rock only in a cave (no tree grows there, so its bough is the ledge; a forest owl needs a trunk)";
        if (Float.isNaN(parsePhase(phase))) return "has a phase property that is not a number of seconds from 0 to under " + CYCLE_SECONDS;
        float feet = y + FRAME_HEIGHT, boughLeft = left ? x - OwlBough.ROOT_TO_BIRD : x + FRAME_WIDTH + OwlBough.ROOT_TO_BIRD - OwlBough.WIDTH;
        if (x < room.x || x + FRAME_WIDTH > room.x + room.width || (!rock && (boughLeft < room.x || boughLeft + OwlBough.WIDTH > room.x + room.width))
            || y < room.y || feet > room.y + room.height)
            return "has its bird, eyes or bough leaving the room";
        if (hits(new Rectangle(x, y, FRAME_WIDTH, FRAME_HEIGHT), solids)) return "stands inside a solid";
        float columnLeft = x + BODY_X, columnRight = x + BODY_X + BODY_WIDTH, top = Float.MAX_VALUE;
        boolean ledge = false;
        float ledgeLeft = Float.MAX_VALUE, ledgeRight = -Float.MAX_VALUE;
        for (Rectangle f : floors) {
            if (!(f.x < columnRight && f.x + f.width > columnLeft && f.y >= feet - 1f)) continue;
            if (rock && f.y <= feet + 1f) { ledge = true; ledgeLeft = Math.min(ledgeLeft, f.x); ledgeRight = Math.max(ledgeRight, f.x + f.width); continue; }
            top = Math.min(top, f.y);
        }
        if (rock && (!ledge || ledgeLeft > columnLeft || ledgeRight < columnRight)) return "has no ledge of rock under its feet for its whole body to stand on";
        if (top == Float.MAX_VALUE) return "has no floor under its bough for its body to fall on";
        if (top - feet < MIN_HEIGHT) return "must sit at least " + (int) MIN_HEIGHT + " px over its floor, not " + (int) (top - feet);
        float eyeX = x + EYE_X, eyeY = y + EYE_Y, reach = SIGHT_RANGE + SPAWN_CLEARANCE;
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) {
            String name = place.getKey();
            if (name.equals("exit")) continue;
            Rectangle box = place.getValue();
            if (Math.abs(box.x + box.width / 2f - eyeX) > reach) continue;
            float hx = box.x + box.width / 2f;
            if (clear(eyeX, eyeY, hx, box.y + box.height / 2f, solids) || clear(eyeX, eyeY, hx, box.y + HEAD_INSET, solids)
                || clear(eyeX, eyeY, hx, box.y + box.height - FEET_INSET, solids)) return "sees the " + name + " (within " + (int) reach + " px, in the open)";
        }
        return null;
    }

    /** The load-time twin of {@link #clearLine}: no solid on the line, traced in the same steps with the same 2 px probe. */
    private static boolean clear(float fromX, float fromY, float toX, float toY, List<Rectangle> solids) {
        float dx = toX - fromX, dy = toY - fromY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / SIGHT_STEP));
        Rectangle probe = new Rectangle();
        for (int i = 1; i < steps; i++) {
            float px = fromX + dx * i / steps, py = fromY + dy * i / steps;
            if (hits(probe.set(px - PROBE_HALF, py - PROBE_HALF, PROBE, PROBE), solids)) return false;
        }
        return true;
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
