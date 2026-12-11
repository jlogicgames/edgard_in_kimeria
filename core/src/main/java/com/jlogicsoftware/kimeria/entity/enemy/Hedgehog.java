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
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.CollideBody;
import com.jlogicsoftware.kimeria.world.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The forest hedgehog (#950, D221): the monster that closes the three answers of a careless player (swing, stomp, run) for a
 * moment and asks whether he can wait. It shuffles slowly inside its authored range and pauses at each end before it turns. It
 * hears {@link #HEAR_RANGE} px either side of its body, through solids, from its floor line up {@link #HEAR_BAND} px (D167: a hero on
 * a 48 px step is heard); heard, it stops, lifts its snout and huffs (0.5 s, not scaled by the assist, its own call, D100), and
 * then, for as long as he is near, goes round a cycle without moving from its spot: it rolls up for the shared D7 warning
 * ({@link TrapWarnings}, sampled once, the spines rising, harmless and still soft), is rolled up for {@link #ROLLED_SECONDS},
 * unrolls for {@link #UNROLL_SECONDS} (soft), sniffs for {@link #SNIFF_SECONDS} (soft), and rolls up again. A hero out of its hearing
 * for {@link #LOSE_SECONDS} goes back to its shuffle, but only at the sniff: it never leaves the middle of the roll or of being rolled up.
 *
 * <p>Only the spines kill, and only while it is rolled up: touching it, also in the middle of a swing, and landing on it (no
 * stomp, no bounce). Its touch lands at the start of its next frame, so a fireball, a stone or a torch that kills it on the same
 * frame wins the tie (as the snail's gob and the mosquito swarm's touch). In every other state it is soft and harmless to touch.
 * Rolled up, the sword clinks on the spines ({@link #CLINK_SOUND}, pale sparks, once a swing) and does nothing: the swing reaches
 * further than the spines, so a hero who swings from a distance is safe. Soft, the sword (with the usual blood) and a stomp (with the
 * usual bounce) kill it. Fireball, a thrown stone or torch kill it in every state, at a price, never needed.
 *
 * <p>The sword, a fireball, a thrown stone or torch and a stomp leave its body (D101, {@link Remains}): on its back, spines down,
 * four paws up, in its live palette (D117); it rocks when anyone passes, is crumbled by the sword or a stomp and burnt by a fireball
 * or a torch; a stone flies through it (D119). Its effects are {@link com.jlogicsoftware.kimeria.effects.HedgehogFx}; its sprite
 * is one strip ({@link SpriteSheets#MONSTER_HEDGEHOG}). World Y grows downward: the floor line is the body's bottom edge.
 */
public class Hedgehog extends Enemy<Hedgehog.State> implements CollideBody, Remains {
    /** {@code PAUSE}: at a range end before it turns; {@code ROLL}: the roll-up (soft); {@code ROLLED}: the spines, lethal; {@code DEAD}: the body; {@code BURN}: it burns. */
    public enum State { SHUFFLE, PAUSE, NOTICE, ROLL, ROLLED, UNROLL, SNIFF, DEAD, BURN }

    public static final float FRAME_WIDTH = 24, FRAME_HEIGHT = 16;
    /** The body hitbox in the 24x16 frame: the spined back and the ball, x 3..20, y 3..15 (D10); the snout stays out. */
    private static final float BODY_X = 3f, BODY_Y = 3, BODY_WIDTH = 18f, BODY_HEIGHT = 13;
    private static final int SIDES = 2;
    private static final int WALK1 = 0, WALK2 = 1, LOOK = 2, HUFF = 3, CURL1 = 4, CURL2 = 5, BALL1 = 6, BALL2 = 7, OPEN1 = 8, OPEN2 = 9,
        SNIFF1 = 10, SNIFF2 = 11, DEAD_FRAME = 12, FRAMES = 13;

    /** It shuffles this slowly (px/s) and stops this long at each end before it turns. */
    public static final float PATROL_SPEED = 20, PAUSE_SECONDS = .8f;
    private static final float WALK_FRAME_SECONDS = .25f;
    /**
     * Hearing: this far either side of its body (it hears through solids), from its floor line up this high. The band rose to 80 px
     * with the one-way platforms (D167), so that a hero on a step 64 px up is still heard, above its line.
     */
    public static final float HEAR_RANGE = 160, HEAR_BAND = 80;
    /** Aware, it loses the hero after this long out of hearing (decided at the sniff). */
    public static final float LOSE_SECONDS = 1.5f;
    /** The notice in body language: snout up, huff, up, huff (0.5 s, not scaled by the assist). */
    private static final int[] NOTICE_FRAMES = {LOOK, HUFF, LOOK, HUFF};
    private static final float[] NOTICE_SECONDS = {.15f, .1f, .15f, .1f};
    public static final float NOTICE_TOTAL;
    static {
        float total = 0;
        for (float s : NOTICE_SECONDS) total += s;
        NOTICE_TOTAL = total;
    }
    /** Rolled up (lethal), unrolling (soft), sniffing (soft): none of them is scaled by the assist. */
    public static final float ROLLED_SECONDS = 1.6f, UNROLL_SECONDS = .3f, SNIFF_SECONDS = 1.0f;
    /** The spines bristle between two frames this often while rolled up; the nose moves this often while it sniffs. */
    private static final float BALL_FRAME_SECONDS = .12f, SNIFF_FRAME_SECONDS = .12f;
    /** The ball's rim, in the 24x16 frame: where the roll-up's specks are born and where a clink's sparks fly from. */
    private static final float BALL_CENTRE_ABOVE_FLOOR = 7, BALL_RADIUS = 10;
    /** Roll-up specks per second. */
    public static final float SPECKS_PER_SECOND = 40;

    /** The death: the poof starts this long after the hit; the body rolls over in a hop this high and long. */
    public static final float POOF_DELAY = .08f;
    private static final float FLIP_LIFT = 3, FLIP_SECONDS = .2f;
    /** The active {@code dead} frame holds this long, then cross-fades into the body sheet over the second (D101; the same live palette since D117). */
    public static final float BODY_FADE_DELAY = .3f, BODY_FADE_SECONDS = .6f;
    /** The body rocks when the hero's body enters its box grown this many px left and right (D101). */
    public static final float NEAR_REACH = 6;
    /** The pivot, in the 24x16 frame facing right: the middle of the bottom of the body on its back. */
    private static final float PIVOT_X = 12, PIVOT_Y = FRAME_HEIGHT;
    public static final float BURN_SECONDS = .3f;
    private static final float BURN_FLAMES_PER_SECOND = 70, CHAR_TINT = .15f;
    private static final float LANDING_TOLERANCE = 2;
    private static final float BODY_CENTRE_ABOVE_FLOOR = 6;
    private static final int NO_SWING = -1;
    /** The load check walks the range in whole steps; this much float slack keeps its far end in. */
    private static final float SPAN_SLACK = 1f;

    static final String NOTICE_SOUND = "hedgehog_notice", ROLL_SOUND = "hedgehog_roll", ROLL_LONG_SOUND = "hedgehog_roll_long",
        CLINK_SOUND = "hedgehog_clink", DEATH_SOUND = "bounce";
    public static final String CRUMBLE_SOUND = "remains_crumble", BURN_SOUND = "remains_burn";

    private final TextureRegion[] frames = new TextureRegion[FRAMES];
    private final TextureRegion bodyFrame;
    private final float spawnX, spawnY;
    private final Rectangle heroScratch = new Rectangle(), nearScratch = new Rectangle(), moverScratch = new Rectangle(),
        hearScratch = new Rectangle();
    private Level level;
    private boolean inQuickSand;
    private Escalator currentEscalator;
    private final RemainsSwing swing = new RemainsSwing();
    private float flameDue, deadClock;
    private boolean heroNear, moverNear, poofDone;
    private float stateClock, frameClock, lostClock, speckDue, warningTotal;
    private boolean walkFrame, contactDue;
    private int noticeStep, lastClink = NO_SWING;

    public Hedgehog(Assets assets, GameContext game, float x, float y, float w, float h, float offNeg, float offPos) {
        super(assets, game, "hedgehog", x, y, w, h, offNeg, offPos, State.class);
        spawnX = x;
        spawnY = y;
        hitbox = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT);
        for (int i = 0; i < FRAMES; i++) frames[i] = SpriteSheets.MONSTER_HEDGEHOG.frame(assets, i, 0);
        bodyFrame = SpriteSheets.MONSTER_HEDGEHOG_BODY.frame(assets, 0, 0);
        rangeNeg = x - offNeg * TILE_SIZE;
        rangePos = x + offPos * TILE_SIZE;
        moveDirection = -1;
        facingRight = false;
        current = State.SHUFFLE;
    }

    public void setLevel(Level level) { this.level = level; }

    public float rangeNeg() { return rangeNeg; }
    public float rangePos() { return rangePos; }
    public State state() { return current; }
    public float warningTotal() { return warningTotal; }
    /** Seconds of the roll-up left (0 outside it). */
    public float warningRemaining() { return current == State.ROLL ? Math.max(0, warningTotal - stateClock) : 0; }
    /** Seconds of being rolled up left (0 outside it). */
    public float rolledRemaining() { return current == State.ROLLED ? Math.max(0, ROLLED_SECONDS - stateClock) : 0; }
    public float rockAngle() { return swing.angle(); }

    /** The floor line the hedgehog stands on: the bottom of its body. */
    public float floorY() { return position.y + hitbox.offsetY + hitbox.height; }
    public float centreX() { return hitboxBoundsInto(bodyScratch).x + hitbox.width / 2f; }

    /** The hearing box: {@link #HEAR_RANGE} px either side of the body, from the floor line up {@link #HEAR_BAND} px, written into {@code out}. */
    public Rectangle hearingInto(Rectangle out) {
        Rectangle body = hitboxBoundsInto(out);
        return out.set(body.x - HEAR_RANGE, floorY() - HEAR_BAND, body.width + SIDES * HEAR_RANGE, HEAR_BAND);
    }

    @Override
    public boolean touchesDuringSwing() { return current == State.ROLLED; }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        // A hedgehog left behind returns calm at its spawn, soft (D3, D6).
        position.set(spawnX, spawnY);
        velocity.setZero();
        moveDirection = -1;
        facingRight = false;
        contactDue = false;
        lastClink = NO_SWING;
        enter(State.SHUFFLE);
    }

    private void enter(State state) {
        current = state;
        stateClock = frameClock = speckDue = flameDue = 0;
        noticeStep = 0;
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
        // A touch of the last frame lands now: a ball, a stone or a torch that killed it on that frame has already ended it (D93).
        if (contactDue) {
            contactDue = false;
            if (current == State.ROLLED && heroPresent() && !player.isGotHit()) player.collidedWithActor(false);
        }
        stateClock += dt;
        velocity.x = 0;
        if (current != State.SHUFFLE && current != State.PAUSE) lostClock = heroPresent() && hears() ? 0 : lostClock + dt;
        switch (current) {
            case SHUFFLE -> shuffle(dt);
            case PAUSE -> pause();
            case NOTICE -> notice();
            case ROLL -> roll(dt);
            case ROLLED -> { if (stateClock >= ROLLED_SECONDS) enter(State.UNROLL); }
            case UNROLL -> { if (stateClock >= UNROLL_SECONDS) enter(State.SNIFF); }
            case SNIFF -> sniff();
            default -> { }
        }
        if (isRemoved()) return;
        position.x += velocity.x * dt;
        if (position.x < rangeNeg) position.x = rangeNeg;
        else if (position.x > rangePos) position.x = rangePos;
        checkHorizontalCollisions(level);
        applyGravity(dt);
        checkVerticalCollisions(level, dt);
    }

    private boolean heroPresent() { return player != null && !player.isRemoved() && player.canLeaveRoom(); }

    /** The hero's body is in the hearing box; solids do not cut it. */
    private boolean hears() { return hearingInto(hearScratch).overlaps(player.hitboxBoundsInto(heroScratch)); }

    private void shuffle(float dt) {
        if (heroPresent() && hears()) { startNotice(); return; }
        if (rangePos <= rangeNeg) return;   // no range: it stands where it is
        boolean atEnd = (moveDirection < 0 && position.x <= rangeNeg) || (moveDirection > 0 && position.x >= rangePos);
        if (atEnd) { enter(State.PAUSE); return; }
        facingRight = moveDirection > 0;
        velocity.x = moveDirection * PATROL_SPEED;
        frameClock += dt;
        while (frameClock >= WALK_FRAME_SECONDS) { frameClock -= WALK_FRAME_SECONDS; walkFrame = !walkFrame; }
    }

    /** At a range end: it stops, then turns round; it may still hear the hero. */
    private void pause() {
        if (heroPresent() && hears()) { startNotice(); return; }
        if (stateClock < PAUSE_SECONDS) return;
        moveDirection = -moveDirection;
        facingRight = moveDirection > 0;
        enter(State.SHUFFLE);
    }

    /** It hears the hero: it turns to him and the notice starts, with its own call (D100). */
    private void startNotice() {
        facingRight = directionToPlayer(facingRight ? 1 : -1) > 0;
        enter(State.NOTICE);
        lostClock = 0;
        if (game.playSounds()) game.playSound(NOTICE_SOUND);
    }

    private void notice() {
        float elapsed = 0;
        noticeStep = NOTICE_FRAMES.length - 1;
        for (int i = 0; i < NOTICE_SECONDS.length; i++) {
            elapsed += NOTICE_SECONDS[i];
            if (stateClock < elapsed) { noticeStep = i; break; }
        }
        if (stateClock >= NOTICE_TOTAL) startRoll();
    }

    /** It rolls up: the shared warning, sampled once, its facing to the hero; the spines come out when it ends. */
    private void startRoll() {
        facingRight = directionToPlayer(facingRight ? 1 : -1) > 0;
        enter(State.ROLL);
        TrapWarnings warnings = game.trapWarnings();
        warningTotal = warnings != null ? warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS) : TrapWarnings.DEFAULT_WARNING_SECONDS;
        if (game.playSounds()) game.playSound(warningTotal > TrapWarnings.DEFAULT_WARNING_SECONDS ? ROLL_LONG_SOUND : ROLL_SOUND);
    }

    private void roll(float dt) {
        if (level != null) {
            speckDue += SPECKS_PER_SECOND * dt;
            while (speckDue >= 1) { speckDue -= 1; level.hedgehogFx().speck(centreX(), floorY() - BALL_CENTRE_ABOVE_FLOOR, BALL_RADIUS); }
        }
        if (stateClock >= warningTotal) enter(State.ROLLED);   // the act (D93): the spines are out, seen and heard (the roll's last sound)
    }

    /** Soft again and sniffing: out of hearing for {@link #LOSE_SECONDS} it shuffles on, else it rolls up once more. */
    private void sniff() {
        boolean lost = lostClock >= LOSE_SECONDS;
        if (lost) { moveDirection = facingRight ? 1 : -1; enter(State.SHUFFLE); }
        else if (stateClock >= SNIFF_SECONDS) startRoll();
    }

    // ---- death and the body (D101) -------------------------------------------------------------------------------------

    private void poof() {
        poofDone = true;
        float floor = floorY();
        if (level != null) level.hedgehogFx().poof(centreX(), floor - BODY_CENTRE_ABOVE_FLOOR, floor);
    }

    private boolean fall(float dt) {
        if (level == null) return false;
        velocity.x = 0;
        applyGravity(dt);
        checkVerticalCollisions(level, dt);
        Rectangle room = level.currentRoomBounds();
        if (position.y <= room.y + room.height) return false;
        removeFromParent();
        return true;
    }

    private void lie(float dt) {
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

    @Override public boolean isRemains() { return current == State.DEAD && !isRemoved(); }
    @Override public Rectangle remainsInto(Rectangle out) { return hitboxBoundsInto(out); }

    @Override
    public void crumble() {
        if (!isRemains()) return;
        if (!poofDone) poof();
        if (level != null) level.remainsFx().crumble(centreX(), floorY(), com.jlogicsoftware.kimeria.effects.HedgehogFx.HEDGEHOG_CHIPS);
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

    /**
     * A fireball, a thrown stone or torch ({@code gotHit}) kills it in every state; a stomp kills it with the bounce while it is soft;
     * rolled up, any touch, a landing too, is lethal to the hero at the start of its next frame (no stomp, no bounce); soft, touch is harmless.
     */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (gotHit) { die(); return; }
        if (current == State.ROLLED) { contactDue = true; return; }
        if (!stompedByPlayer()) return;
        player.velocity.y = -BOUNCE_HEIGHT;
        die();
    }

    /**
     * The sword: soft, it kills it with the usual spray of blood ({@link Enemy#hitBySword}); rolled up, it clinks on the spines, once a
     * swing, and kills nothing; on the body, it crumbles it.
     */
    @Override
    public void hitBySword(Level level) {
        if (isRemains()) { crumble(); return; }
        if (isDefeated()) return;
        if (current != State.ROLLED) { super.hitBySword(level); return; }
        int swingNumber = level.player.swingNumber();
        if (swingNumber == lastClink) return;
        lastClink = swingNumber;
        Rectangle body = hitboxBoundsInto(nearScratch);
        boolean fromRight = level.player.hitboxBoundsInto(heroScratch).x > body.x;
        level.hedgehogFx().clink(fromRight ? body.x + body.width : body.x, floorY() - BALL_CENTRE_ABOVE_FLOOR, fromRight ? 1 : -1);
        if (game.playSounds()) game.playSound(CLINK_SOUND);
    }

    /** Killed: it rolls onto its back and stays as the body (D101). */
    private void die() {
        enter(State.DEAD);
        pendingRemoval = true;
        poofDone = heroNear = moverNear = contactDue = false;
        swing.reset();
        deadClock = 0;
        velocity.setZero();
        if (game.playSounds()) game.playSound(DEATH_SOUND);
    }

    @Override
    protected void setDefeated() { die(); }

    // ---- drawing -------------------------------------------------------------------------------------------------

    int frameIndex() {
        return switch (current) {
            case SHUFFLE -> rangePos > rangeNeg && walkFrame ? WALK1 : WALK2;
            case PAUSE -> WALK2;
            case NOTICE -> NOTICE_FRAMES[noticeStep];
            case ROLL -> stateClock < warningTotal / 2f ? CURL1 : CURL2;
            case ROLLED -> ((int) (stateClock / BALL_FRAME_SECONDS)) % SIDES == 0 ? BALL1 : BALL2;
            case UNROLL -> stateClock < UNROLL_SECONDS / 2f ? OPEN1 : OPEN2;
            case SNIFF -> ((int) (stateClock / SNIFF_FRAME_SECONDS)) % SIDES == 0 ? SNIFF1 : SNIFF2;
            case DEAD, BURN -> DEAD_FRAME;
        };
    }

    public float bodyFade() {
        if (current != State.DEAD && current != State.BURN) return 0;
        return Math.min(1f, Math.max(0f, (deadClock - BODY_FADE_DELAY) / BODY_FADE_SECONDS));
    }

    @Override
    public void render(Batch batch) {
        if (current == State.DEAD || current == State.BURN) renderBody(batch);
        else {
            TextureRegion frame = frames[frameIndex()];
            if (facingRight) batch.draw(frame, position.x, position.y, FRAME_WIDTH, FRAME_HEIGHT);
            else batch.draw(frame, position.x + SIDES * pivotX(), position.y, -FRAME_WIDTH, FRAME_HEIGHT);
        }
    }

    private void renderBody(Batch batch) {
        float lift = deadClock < FLIP_SECONDS ? FLIP_LIFT * MathUtils.sin(MathUtils.PI * deadClock / FLIP_SECONDS) : 0;
        float drawX = facingRight ? position.x : position.x + SIDES * (pivotX() - PIVOT_X), y = position.y - lift;
        float scaleX = facingRight ? 1 : -1;
        float saved = batch.getPackedColor();
        float fade = bodyFade();
        float tint = current == State.BURN ? 1f - (1f - CHAR_TINT) * Math.min(1f, stateClock / BURN_SECONDS) : 1f;
        if (fade < 1) {
            batch.setColor(tint, tint, tint, 1f - fade);
            batch.draw(frames[DEAD_FRAME], drawX, y, PIVOT_X, PIVOT_Y, FRAME_WIDTH, FRAME_HEIGHT, scaleX, 1, swing.angle());
        }
        if (fade > 0) {
            batch.setColor(tint, tint, tint, fade);
            batch.draw(bodyFrame, drawX, y, PIVOT_X, PIVOT_Y, FRAME_WIDTH, FRAME_HEIGHT, scaleX, 1, swing.angle());
        }
        batch.setPackedColor(saved);
    }

    // ---- load-time checks (D221) -----------------------------------------------------------------------------------

    /**
     * The load-time checks (D221), on the 24x16 hedgehog whatever the Tiled object's size: its range inside the room on floor without
     * gaps under the body; the body, over its whole range, in no solid ({@code solids}: the collision boxes but one-way platforms and
     * quicksand); and the entrance, a checkpoint and the return portal ({@code standing}) horizontally outside {@link #HEAR_RANGE}
     * px of its range, so a retry point never starts inside its hearing and gives a free pass. {@code floors}: every collision box it can stand on. Null when the hedgehog is fine, else what is
     * wrong.
     */
    public static String problem(float x, float y, float w, float h, float offNeg, float offPos, List<Rectangle> floors,
                                 List<Rectangle> solids, Rectangle room, Map<String, Rectangle> standing) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        if (!Float.isFinite(offNeg) || !Float.isFinite(offPos) || offNeg < 0 || offPos < 0) return "needs finite, non-negative offNeg and offPos";
        float floor = y + h, low = x - offNeg * TILE_SIZE, high = x + offPos * TILE_SIZE;
        if (low < room.x || high + FRAME_WIDTH > room.x + room.width || floor - FRAME_HEIGHT < room.y || floor > room.y + room.height)
            return "has its range leaving the room";
        float left = low + BODY_X, right = high + BODY_X + BODY_WIDTH, covered = left;
        List<Rectangle> spans = new ArrayList<>();
        for (Rectangle f : floors) if (Math.abs(f.y - floor) < 1f) spans.add(f);
        spans.sort((a, b) -> Float.compare(a.x, b.x));
        for (Rectangle f : spans) if (f.x <= covered + SPAN_SLACK) covered = Math.max(covered, f.x + f.width);
        if (covered < right) return "must shuffle on floor without gaps under its whole range";
        Rectangle path = new Rectangle(left, floor - BODY_HEIGHT, right - left, BODY_HEIGHT);
        for (Rectangle s : solids) if (s.overlaps(path)) return "has a solid in its body's way at x " + (int) s.x;
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) {
            Rectangle at = place.getValue();
            if (!"exit".equals(place.getKey()) && at.x < right + HEAR_RANGE && at.x + at.width > left - HEAR_RANGE)
                return "has the room " + place.getKey() + " within hearing, " + (int) HEAR_RANGE + " px, of its range";
        }
        return null;
    }

    @Override public Hitbox hitbox() { return hitbox; }
    @Override public boolean isInQuickSand() { return inQuickSand; }
    @Override public void setInQuickSand(boolean value) { inQuickSand = value; }
    @Override public Escalator currentEscalator() { return currentEscalator; }
    @Override public void setCurrentEscalator(Escalator escalator) { currentEscalator = escalator; }
}
