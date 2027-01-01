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
import com.jlogicsoftware.kimeria.entity.Watch;
import com.jlogicsoftware.kimeria.entity.objects.OwlBough;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;
import java.util.Map;

/**
 * The forest owl (#955, D250): the monster that punishes moving. It sits on a bough about 96 px up, drawn by {@link OwlBough}, and
 * never leaves it until it dives. Its eyes run a clock that starts with the room (on entry, a retry, a revisit): shut for
 * {@link #SHUT_SECONDS}, the lids lifting for the shared warning ({@link TrapWarnings#DEFAULT_WARNING_SECONDS}, 0.4 s, 0.8 s with the
 * longer-warnings assist, sampled again every cycle) with a creak that is the wind-up, open for {@link #OPEN_SECONDS}, and again.
 * The optional property {@code phase} starts the clock that many seconds into the cycle, so that two owls can open in turn. The clock,
 * the sight and the load checks of its place are {@link Watch}, which the caves' crystal shares; an owl has no place in a cave (D311).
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
 * wing spread, eyes shut, as its body (D101, {@link Remains}), which keeps its live palette (D117), lies still when anyone passes (a soft body, D291), is crumbled
 * by the sword or a stomp and burnt by a fireball or a torch; a stone flies through it (D119). Its effects are {@link OwlFx}; its
 * sprites are one strip ({@link SpriteSheets#MONSTER_OWL}). World Y grows downward: the floor line is the body's bottom edge.
 */
public class Owl extends BodyEnemy<Owl.State> {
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

    public static final float SIGHT_RANGE = Watch.SIGHT_RANGE, HEARING_RANGE = Watch.HEARING_RANGE;
    public static final float SHUT_SECONDS = Watch.SHUT_SECONDS, OPEN_SECONDS = Watch.OPEN_SECONDS, CYCLE_SECONDS = Watch.CYCLE_SECONDS;
    /** The look and hoot at the first sight (not scaled by the assist); the hoots come in these windows, 0.2 s each. */
    public static final float NOTICE_SECONDS = Watch.NOTICE_SECONDS;
    private static final float HOOT1_FROM = .04f, HOOT1_TO = .24f, HOOT2_FROM = .29f, HOOT2_TO = .49f;
    /** The dive, from the bough onto the hero, and the flight home. */
    public static final float DIVE_SECONDS = Watch.STRIKE_SECONDS, RETURN_SECONDS = .6f;
    private static final float DIVE_FLAP_SECONDS = .1f, SHED_SPACING = 12, SHED_PALE_RATE = 100;

    /** The pivot, in the 32x32 frame facing right: the middle of the bottom of the lying body. */
    private static final float PIVOT_X = LYING_X + LYING_WIDTH / 2f;
    private static final float BODY_CENTRE_ABOVE_FLOOR = 12;

    static final String NOTICE_SOUND = "owl_notice", LIDS_SOUND = "owl_lids", LIDS_LONG_SOUND = "owl_lids_long", DIVE_SOUND = "owl_dive";

    private static final Hitbox STANDING_HITBOX = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT), LYING_HITBOX = Hitbox.rect(LYING_X, LYING_Y, LYING_WIDTH, LYING_HEIGHT);

    private final Watch watch;
    private final boolean trunkLeft;
    private float landClock;
    private boolean landed;

    // The clock, the look and the dive.
    private float flapClock, shedDue;
    private boolean hitPending;
    private float diveX, diveY, targetX, targetY, fromX, fromY;

    public Owl(Assets assets, GameContext game, float x, float y, float w, float h, boolean trunkLeft, float phase) {
        super(assets, game, "owl", x, y, w, h, 0, 0, State.class, State.DEAD, State.BURN, OwlFx.OWL_CHIPS,
            SpriteSheets.MONSTER_OWL, FRAMES + 1, SpriteSheets.MONSTER_OWL_BODY);
        this.trunkLeft = trunkLeft;
        watch = new Watch(game.trapWarnings(), phase);
        hitbox = STANDING_HITBOX;
        facingRight = trunkLeft;
        startClock();
    }

    public boolean trunkLeft() { return trunkLeft; }
    public float phase() { return watch.phase(); }
    /** The time into the current part of the clock. */
    public float stateClock() { return stateClock; }
    /** True once the hero has been seen in range: the head is turned to him while he is in range. */
    public boolean noticed() { return watch.noticed(); }
    /** True while the head is turned to the hero (drawn in the look frames). */
    public boolean looking() { return watch.looking(); }
    /** Seconds of the first look and hoot left (0 outside it). */
    public float lookLeft() { return watch.noticeLeft(); }
    /** The owl's eyes: where its sight starts. */
    public float eyeX() { return position.x + (facingRight ? EYE_X : SIDES * pivotX() - EYE_X); }
    public float eyeY() { return position.y + EYE_Y; }

    private float centreY() { return hitboxBoundsInto(bodyScratch).y + hitbox.height / 2f; }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        // An owl left behind returns calm on its bough, its clock started anew (D3, D6).
        position.set(spawnX, spawnY);
        velocity.setZero();
        facingRight = trunkLeft;
        hitbox = STANDING_HITBOX;
        hitPending = false;
        watch.restart();
        startClock();
    }

    /** The bird takes its watch's part of the clock. */
    private void startClock() {
        current = switch (watch.part()) {
            case SHUT -> State.SHUT;
            case WARNING -> State.LIDS;
            case OPEN -> State.OPEN;
        };
        stateClock = watch.clock();
        warningTotal = watch.warningTotal();
    }

    @Override
    public void updateEnemy(float dt) {
        velocity.x = 0;
        if (hitPending) { // last frame's touch: nothing killed the owl since, so it lands
            hitPending = false;
            if (heroPresent()) player.collidedWithActor(false);
            beginReturn();
        }
        watch.fade(dt);
        switch (current) {
            case SHUT, LIDS, OPEN -> perch(dt);
            case DIVE -> dive(dt);
            case RETURN -> fly(dt);
            default -> { }
        }
    }

    // ---- the clock, the look and the strike -------------------------------------------------------------------------------

    private void perch(float dt) {
        tickClock(dt);
        observe();
        if (current == State.OPEN && heroPresent() && inRange() && player.isMovingOfOwn() && sees()) startDive();
    }

    /** One step of the clock, with the creak as the lids begin to lift. */
    private void tickClock(float dt) {
        boolean lifting = watch.tick(dt);
        startClock();
        if (lifting && game.playSounds() && heroPresent() && Math.abs(heroCentreX() - eyeX()) <= HEARING_RANGE)
            game.playSound(warningTotal > TrapWarnings.DEFAULT_WARNING_SECONDS ? LIDS_LONG_SOUND : LIDS_SOUND);
    }

    /** The head turns to a hero in range and in sight, and hoots the first time (a look only: the clock runs on, D100). */
    private void observe() {
        boolean inSight = heroPresent() && inRange() && sees();
        if (inSight) turnToHero();
        if (watch.look(inSight) && game.playSounds()) game.playSound(NOTICE_SOUND);
    }

    private float heroCentreX() {
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        return hero.x + hero.width / 2f;
    }

    private boolean inRange() { return Watch.inRange(player.hitboxBoundsInto(heroScratch), eyeX()); }

    private void turnToHero() {
        float dx = heroCentreX() - eyeX();
        if (Math.abs(dx) > 1) facingRight = dx > 0;
    }

    private boolean sees() { return watch.sees(ground, eyeX(), eyeY(), player.hitboxBoundsInto(heroScratch)); }

    // ---- the dive ------------------------------------------------------------------------------------------------------------

    private void startDive() {
        turnToHero();
        enter(State.DIVE);
        watch.lookAway();
        diveX = centreX();
        diveY = centreY();
        shedDue = 0;
        flapClock = 0;
        stateClock = 0;
        aim();
        if (fx != null) fx.owl.launch(diveX, diveY);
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
        for (; shedDue >= SHED_SPACING; shedDue -= SHED_SPACING) if (fx != null) fx.owl.shed(diveX, diveY, ((int) (shedDue + flapClock * SHED_PALE_RATE)) % SIDES == 0);
        if (heroPresent() && !player.isGotHit() && hitboxBoundsInto(bodyScratch).overlaps(player.hitboxBoundsInto(heroScratch))) hitPending = true;
        else if (stateClock >= DIVE_SECONDS) beginReturn();
    }

    /** Its dive follows the hero, so there is no place to show before it. */
    @Override public void lethalZones(Zones out) { if (current == State.DIVE) out.box(true, hitboxBoundsInto(bodyScratch)); }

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
            watch.shut();
            warningTotal = watch.warningTotal();
        }
    }

    // ---- death and the body (D101) -------------------------------------------------------------------------------------------

    @Override
    protected void drawPoof() { fx.owl.poof(centreX(), position.y + FRAME_HEIGHT - BODY_CENTRE_ABOVE_FLOOR); }

    @Override protected float fadeClock() { return landed ? landClock : 0; }

    /** The bird falls from where it was to the floor below and lies there: a body from the kill on, reached in its standing box until it lands. */
    @Override
    protected void settle(float dt) {
        super.settle(dt);
        if (isOnGround() && !landed) { landed = true; hitbox = LYING_HITBOX; velocity.y = 0; landClock = 0; }
        if (landed) landClock += dt;
    }

    /** A fireball, a thrown stone or torch ({@code gotHit}) kills it in any state; a stomp only bounces the hero; touch is harmless (its touch is the dive's). */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (gotHit) { setDefeated(); return; }
        if (stompedByPlayer()) player.velocity.y = -BOUNCE_HEIGHT; // a stomp never kills it (D250)
    }

    /** Killed: it falls from where it is and lies with one wing spread (D101). A dive in the air ends with it: the touch it had found is void. */
    @Override
    protected void setDefeated() {
        super.setDefeated();
        hitPending = landed = false;
        watch.lookAway();
        setOnGround(false);
    }

    // ---- drawing -------------------------------------------------------------------------------------------------------------

    int frameIndex() {
        return switch (current) {
            case SHUT -> (watch.looking() ? LOOK_OFFSET : 0) + SHUT_FRAME;
            case LIDS -> (watch.looking() ? LOOK_OFFSET : 0) + LIDS_FRAME;
            case OPEN -> (watch.looking() ? LOOK_OFFSET : 0) + OPEN_FRAME;
            case DIVE, RETURN -> ((int) (flapClock / DIVE_FLAP_SECONDS)) % SIDES == 0 ? DIVE1 : DIVE2;
            case DEAD, BURN -> landed ? DEAD_FRAME : FALL;
        };
    }

    /** A 1 px bob at each of the two hoots of the first look. */
    private float bob() {
        if (watch.noticeLeft() <= 0) return 0;
        float elapsed = NOTICE_SECONDS - watch.noticeLeft();
        return elapsed >= HOOT1_FROM && elapsed < HOOT1_TO || elapsed >= HOOT2_FROM && elapsed < HOOT2_TO ? -1 : 0;
    }

    @Override
    public void render(Batch batch) {
        if (current == State.DEAD || current == State.BURN) { renderBody(batch, frames[frameIndex()]); return; }
        TextureRegion frame = frames[frameIndex()];
        float y = position.y + bob();
        drawFacing(batch, frame, position.x, y, FRAME_WIDTH, FRAME_HEIGHT);
    }

    @Override
    protected void drawBody(Batch batch, TextureRegion frame) { drawSwung(batch, frame, PIVOT_X, 0); }

    // ---- load-time checks (D250) ---------------------------------------------------------------------------------------------

    /**
     * The load-time checks (D250), on the 32x32 owl whatever the Tiled object's size: not in a cave (D311: no tree and no owl there);
     * {@code trunk} is {@code left} or {@code right}; {@code phase}, if present, is a number of seconds from 0 to under the cycle; the
     * bird and its bough lie inside the room, so its eyes do; and the place is a watcher's ({@link Watch#placeProblem}). Null when the
     * owl is fine, else what is wrong.
     */
    public static String problem(float x, float y, float w, float h, String trunk, String phase, boolean cave, List<Rectangle> floors,
                                 List<Rectangle> solids, Rectangle room, Map<String, Rectangle> standing) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        if (cave) return "has no place in a cave (no owl lives there: a Crystal watches in a cave, D311)";
        boolean left = "left".equals(trunk);
        if (!left && !"right".equals(trunk)) return "needs a trunk property, left or right (the side its bough grows from)";
        String problem = Watch.phaseProblem(phase);
        if (problem != null) return problem;
        float boughLeft = left ? x - OwlBough.ROOT_TO_BIRD : x + FRAME_WIDTH + OwlBough.ROOT_TO_BIRD - OwlBough.WIDTH;
        if (x < room.x || x + FRAME_WIDTH > room.x + room.width || boughLeft < room.x || boughLeft + OwlBough.WIDTH > room.x + room.width
            || y < room.y || y + FRAME_HEIGHT > room.y + room.height)
            return "has its bird, eyes or bough leaving the room";
        return Watch.placeProblem(new Rectangle(x, y, FRAME_WIDTH, FRAME_HEIGHT), BODY_X, BODY_WIDTH, x + EYE_X, y + EYE_Y, false,
            floors, solids, standing);
    }
}
