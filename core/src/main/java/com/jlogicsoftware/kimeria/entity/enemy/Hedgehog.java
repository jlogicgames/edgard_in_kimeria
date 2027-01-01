package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.player.Player;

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
 * four paws up, in its live palette (D117); it sways when anyone passes (D291), is crumbled by the sword or a stomp and burnt by a fireball
 * or a torch; a stone flies through it (D119). Its effects are {@link com.jlogicsoftware.kimeria.effects.HedgehogFx}; its sprite
 * is one strip ({@link SpriteSheets#MONSTER_HEDGEHOG}). World Y grows downward: the floor line is the body's bottom edge.
 */
public class Hedgehog extends BodyEnemy<Hedgehog.State> {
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
    public static final float NOTICE_TOTAL = totalOf(NOTICE_SECONDS);
    /** Rolled up (lethal), unrolling (soft), sniffing (soft): none of them is scaled by the assist. */
    public static final float ROLLED_SECONDS = 1.6f, UNROLL_SECONDS = .3f, SNIFF_SECONDS = 1.0f;
    /** The spines bristle between two frames this often while rolled up; the nose moves this often while it sniffs. */
    private static final float BALL_FRAME_SECONDS = .12f, SNIFF_FRAME_SECONDS = .12f;
    /** The ball's rim, in the 24x16 frame: where the roll-up's specks are born and where a clink's sparks fly from. */
    private static final float BALL_CENTRE_ABOVE_FLOOR = 7, BALL_RADIUS = 10;
    /** Roll-up specks per second. */
    public static final float SPECKS_PER_SECOND = 40;

    /** The death: the body rolls over in a hop this high and long. */
    private static final float FLIP_LIFT = 3;
    /** The pivot, in the 24x16 frame facing right: the middle of the bottom of the body on its back. */
    private static final float PIVOT_X = 12;
    /** The underside of the lying body from left to right: x from the pivot, height above its floor line (RemainsTest measures it). */
    private static final float[] CORNERS = {-12, 2, -11, 1, -9, 0, 5, 0, 12, 2};
    private static final float BODY_CENTRE_ABOVE_FLOOR = 6;
    private static final int NO_SWING = -1;
    private static final Walker WALKER = new Walker(FRAME_WIDTH, FRAME_HEIGHT, BODY_X, BODY_WIDTH, "shuffle");

    static final String NOTICE_SOUND = "hedgehog_notice", ROLL_SOUND = "hedgehog_roll", ROLL_LONG_SOUND = "hedgehog_roll_long",
        CLINK_SOUND = "hedgehog_clink";

    private final Rectangle nearScratch = new Rectangle(), hearScratch = new Rectangle();
    private float lostClock, speckDue;
    private boolean contactDue;
    private int lastClink = NO_SWING;

    public Hedgehog(Assets assets, GameContext game, float x, float y, float w, float h, float offNeg, float offPos) {
        super(assets, game, "hedgehog", x, y, w, h, offNeg, offPos, State.class, State.DEAD, State.BURN, com.jlogicsoftware.kimeria.effects.HedgehogFx.HEDGEHOG_CHIPS,
            SpriteSheets.MONSTER_HEDGEHOG, FRAMES, SpriteSheets.MONSTER_HEDGEHOG_BODY, CORNERS);
        hitbox = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT);
        calmAtSpawn(State.SHUFFLE);
    }

    /** Seconds of the roll-up left (0 outside it). */
    public float warningRemaining() { return warningLeft(current == State.ROLL); }
    /** Seconds of being rolled up left (0 outside it). */
    public float rolledRemaining() { return current == State.ROLLED ? Math.max(0, ROLLED_SECONDS - stateClock) : 0; }

    /** The hearing box: {@link #HEAR_RANGE} px either side of the body, from the floor line up {@link #HEAR_BAND} px, written into {@code out}. */
    public Rectangle hearingInto(Rectangle out) {
        Rectangle body = hitboxBoundsInto(out);
        return out.set(body.x - HEAR_RANGE, floorY() - HEAR_BAND, body.width + SIDES * HEAR_RANGE, HEAR_BAND);
    }

    @Override public void lethalZones(Zones out) { if (current == State.ROLL || current == State.ROLLED) out.box(current == State.ROLLED, hitboxBoundsInto(bodyScratch)); }

    @Override
    public boolean touchesDuringSwing() { return current == State.ROLLED; }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        // A hedgehog left behind returns calm at its spawn, soft (D3, D6).
        contactDue = false;
        lastClink = NO_SWING;
        calmAtSpawn(State.SHUFFLE);
    }

    @Override protected void entered() {
        speckDue = 0;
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
            case NOTICE -> { if (noticeOver(NOTICE_SECONDS)) startRoll(); }
            case ROLL -> roll(dt);
            case ROLLED -> { if (stateClock >= ROLLED_SECONDS) enter(State.UNROLL); }
            case UNROLL -> { if (stateClock >= UNROLL_SECONDS) enter(State.SNIFF); }
            case SNIFF -> sniff();
            default -> { }
        }
        if (isRemoved()) return;
        walkInRange(dt);
    }

    /** The hero's body is in the hearing box; solids do not cut it. */
    private boolean hears() { return hearingInto(hearScratch).overlaps(player.hitboxBoundsInto(heroScratch)); }

    private void shuffle(float dt) {
        if (heroPresent() && hears()) { startNotice(); return; }
        if (rangePos <= rangeNeg) return;   // no range: it stands where it is
        if (atRangeEnd()) { enter(State.PAUSE); return; }
        walkOn(dt, PATROL_SPEED, WALK_FRAME_SECONDS);
    }

    /** At a range end: it stops, then turns round; it may still hear the hero. */
    private void pause() {
        if (heroPresent() && hears()) { startNotice(); return; }
        if (stateClock < PAUSE_SECONDS) return;
        turnBack(State.SHUFFLE);
    }

    /** It hears the hero: it turns to him and the notice starts, with its own call (D100). */
    private void startNotice() {
        faceHero();
        lostClock = 0;
        startNotice(State.NOTICE, NOTICE_SOUND);
    }

    /** It rolls up: the shared warning, sampled once, its facing to the hero; the spines come out when it ends. */
    private void startRoll() {
        faceHero();
        enter(State.ROLL);
        startWarning(TrapWarnings.DEFAULT_WARNING_SECONDS, ROLL_SOUND, ROLL_LONG_SOUND);
    }

    private void roll(float dt) {
        if (ground != null) {
            speckDue += SPECKS_PER_SECOND * dt;
            while (speckDue >= 1) { speckDue -= 1; fx.hedgehog.speck(centreX(), floorY() - BALL_CENTRE_ABOVE_FLOOR, BALL_RADIUS); }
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

    @Override
    protected void drawPoof() {
        float floor = floorY();
        fx.hedgehog.poof(centreX(), floor - BODY_CENTRE_ABOVE_FLOOR, floor);
    }

    /**
     * A fireball, a thrown stone or torch ({@code gotHit}) kills it in every state; a stomp kills it with the bounce while it is soft;
     * rolled up, any touch, a landing too, is lethal to the hero at the start of its next frame (no stomp, no bounce); soft, touch is harmless.
     */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (!gotHit && current == State.ROLLED && !isDefeated()) contactDue = true;
        else super.collidedWithActor(gotHit);
    }

    /**
     * The sword: soft, it kills it with the usual spray of blood ({@link Enemy#hitBySword}); rolled up, it clinks on the spines, once a
     * swing, and kills nothing.
     */
    @Override
    protected void strike() {
        if (isDefeated()) return;
        if (current != State.ROLLED) { super.strike(); return; }
        int swingNumber = player.swingNumber();
        if (swingNumber == lastClink) return;
        lastClink = swingNumber;
        Rectangle body = hitboxBoundsInto(nearScratch);
        boolean fromRight = player.hitboxBoundsInto(heroScratch).x > body.x;
        fx.hedgehog.clink(fromRight ? body.x + body.width : body.x, floorY() - BALL_CENTRE_ABOVE_FLOOR, fromRight ? 1 : -1);
        if (game.playSounds()) game.playSound(CLINK_SOUND);
    }

    @Override
    protected void setDefeated() {
        super.setDefeated();
        contactDue = false;
    }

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

    @Override
    public void render(Batch batch) {
        if (current == State.DEAD || current == State.BURN) renderBody(batch, frames[DEAD_FRAME]);
        else {
            TextureRegion frame = frames[frameIndex()];
            drawFacing(batch, frame, position.x, position.y, FRAME_WIDTH, FRAME_HEIGHT);
        }
    }

    @Override
    protected void drawBody(Batch batch, TextureRegion frame) { drawSwung(batch, frame, PIVOT_X, FLIP_LIFT); }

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
        String ground = WALKER.problem(x, y, w, h, offNeg, offPos, floors, room);
        if (ground != null) return ground;
        float floor = y + h, left = x - offNeg * TILE_SIZE + BODY_X, right = x + offPos * TILE_SIZE + BODY_X + BODY_WIDTH;
        Rectangle path = new Rectangle(left, floor - BODY_HEIGHT, right - left, BODY_HEIGHT);
        for (Rectangle s : solids) if (s.overlaps(path)) return "has a solid in its body's way at x " + (int) s.x;
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) {
            Rectangle at = place.getValue();
            if (!"exit".equals(place.getKey()) && at.x < right + HEAR_RANGE && at.x + at.width > left - HEAR_RANGE)
                return "has the room " + place.getKey() + " within hearing, " + (int) HEAR_RANGE + " px, of its range";
        }
        return null;
    }

}
