package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.SnailFx;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;
import java.util.Map;

/**
 * The Swamp's frog (docs/SWAMP_1.md). It leaps along its authored route, there and back, and sits a moment at every landing; a {@link Hummock} goes down under it as
 * under the hero, and one that is gone under the water leaves it swimming there. It looks only the way it is going. A hero ahead makes it swell its throat and croak once
 * (the notice, not scaled by the assist), then it gapes for the shared warning ({@link TrapWarnings}), specks marking the line, and its tongue lashes out straight and level:
 * once for each landing. Only the tongue kills, on the frog's next frame, so a weapon that cuts it in the same frame wins ({@link Breakable}). Cut, the frog sits stunned.
 * Touching the frog is harmless; the sword, a stomp, a fireball or a stone kills it in any state, and its soft body lies still (D291).
 * World Y grows downward: the tongue flies {@link #TONGUE_HEIGHT} px above the line it sits on, at a smaller y.
 */
public class Frog extends BodyEnemy<Frog.State> implements Breakable {
    public enum State { SIT, NOTICE, WINDUP, LASH, STUN, HOP, DEAD, BURN }

    public static final float FRAME_WIDTH = 24, FRAME_HEIGHT = 16;
    private static final float BODY_X = 3, BODY_Y = 4, BODY_WIDTH = 17, BODY_HEIGHT = 12, MIDDLE = BODY_X + BODY_WIDTH / 2f;
    private static final int SIT_FRAME = 0, SWELL = 1, GAPE = 2, LASH_FRAME = 3, STUN_FRAME = 4, RISE = 5, FALL = 6, DEAD_FRAME = 7, FRAMES = 8;
    /** The strip's last cell: the tongue's strap and its tip, 8 px each. */
    private static final int TONGUE_CELL = 8, TONGUE_PIECES = 2, PIECE = 8;

    /** It sits this long at a landing, and again after a lash; a hop takes this long and rises this high over the straight line. */
    public static final float SIT_SECONDS = .8f, HOP_SECONDS = .55f, HOP_LIFT = 30;
    /** The tongue: how far it reaches from the mouth, how high over the frog's floor, how thick it kills; the seconds out, held and back. */
    public static final float TONGUE_RANGE = 96, TONGUE_HEIGHT = 7, TONGUE_CORE = 4, OUT_SECONDS = .12f, HOLD_SECONDS = .1f, BACK_SECONDS = .2f;
    private static final float TONGUE_SECONDS = OUT_SECONDS + HOLD_SECONDS + BACK_SECONDS;
    /** A weapon cuts what it visibly touches: the drawn strap. */
    private static final float TONGUE_DRAWN = 6;
    public static final float STUN_SECONDS = 1.2f;
    /** It sees this far past its mouth, this high over its floor, and as far under it as a hummock goes down. */
    public static final float SIGHT_RANGE = 112, SIGHT_BAND = 64;
    private static final float SIGHT_BELOW = 32;
    /** The mouth in the frame facing right; the strap is drawn from inside it. */
    private static final float MOUTH_X = 21, STRAP_X = 17, STRAP_TOP = 4;
    private static final int[] NOTICE_FRAMES = {SWELL, SIT_FRAME, SWELL, SIT_FRAME};
    private static final float[] NOTICE_SECONDS = {.15f, .1f, .15f, .1f};
    /** How far under a point of the route its support may have gone: a hummock's whole way. */
    private static final float SUPPORT_BELOW = 40;
    private static final float FLIP_LIFT = 3, PIVOT_X = 12, BODY_CENTRE_ABOVE_FLOOR = 6;
    /** The longest hop and the highest step of a route, and into how many pieces the load check cuts a hop. */
    static final float LONGEST_HOP = 128, HIGHEST_STEP = 48;
    /** Makes a parabola over 0 to 1 rise to 1 in its middle. */
    private static final float ARCH = 4;
    private static final int HOP_CHECKS = 24, POINT = 2, SIDES = 2;

    static final String NOTICE_SOUND = "frog_notice", WINDUP_SOUND = "frog_windup", WINDUP_LONG_SOUND = "frog_windup_long", LASH_SOUND = "frog_lash", CUT_SOUND = "snail_splat";

    private final TextureRegion[] tongue;
    /** The landing places: x of its middle, y of the line it sits on. */
    private final float[] route;
    private final Rectangle box = new Rectangle();
    private int at, way;
    private boolean lashed, aware;
    private float hopFrom, speckDue, reach;

    public Frog(Assets assets, GameContext game, float[] route) {
        super(assets, game, "frog", route[0] - MIDDLE, route[1] - FRAME_HEIGHT, FRAME_WIDTH, FRAME_HEIGHT, 0, 0, State.class, State.DEAD, State.BURN, SnailFx.SNAIL_CHIPS,
            SpriteSheets.MONSTER_FROG, FRAMES, SpriteSheets.MONSTER_FROG_BODY);
        this.route = route.clone();
        hitbox = Hitbox.rect(BODY_X, BODY_Y, BODY_WIDTH, BODY_HEIGHT);
        tongue = SpriteSheets.MONSTER_FROG.cells(assets, TONGUE_CELL, TONGUE_PIECES, PIECE);
        start();
    }

    private void start() {
        at = 0;
        way = 1;
        lashed = aware = bitePending = false;
        calmAtSpawn(State.SIT);
        lookAhead();
    }

    @Override public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        start();
    }

    @Override protected void entered() { speckDue = reach = 0; }

    // ---- its route ---------------------------------------------------------------------------------------------------

    private int points() { return route.length / POINT; }
    private float pointX(int point) { return route[POINT * point]; }
    private float pointY(int point) { return route[POINT * point + 1]; }

    /** At an end of the route it turns; it looks to where it leaps next. */
    private void lookAhead() {
        if (at + way < 0 || at + way >= points()) way = -way;
        facingRight = pointX(at + way) > pointX(at);
    }

    /** What it sits on at a point, wherever that has gone. */
    private float supportAt(int point) {
        float y = pointY(point), top = ground == null ? Float.NaN : ground.surfaceUnder(pointX(point), y - FLOOR_SLACK, y + SUPPORT_BELOW);
        return Float.isNaN(top) ? y : top;
    }

    /** It sits, and what is under it knows it. */
    private void settleAt(int point) {
        float x = pointX(point), top = supportAt(point);
        position.set(x - MIDDLE, top - FRAME_HEIGHT);
        if (ground == null) return;
        for (int i = 0; i < ground.fallingPlatforms.size(); i++) {
            FallingPlatform post = ground.fallingPlatforms.get(i);
            if (post.getY() == top && x >= post.getX() && x <= post.getX() + post.getWidth()) post.collideWithActor();
        }
    }

    // ---- the living ----------------------------------------------------------------------------------------------------

    @Override public void updateEnemy(float dt) {
        landBite();
        stateClock += dt;
        if (current == State.HOP) { hop(); return; }
        settleAt(at);
        switch (current) {
            case SIT -> sit();
            case NOTICE -> { if (noticeOver(NOTICE_SECONDS)) gape(); }
            case WINDUP -> windup(dt);
            case LASH -> lash();
            case STUN -> { if (stateClock >= STUN_SECONDS) enter(State.SIT); }
            default -> { }
        }
    }

    private void sit() {
        if (!lashed && heroPresent() && sees()) {
            if (aware) gape();
            else { aware = true; startNotice(State.NOTICE, NOTICE_SOUND); }
        } else if (stateClock >= SIT_SECONDS) {
            if (!lashed) aware = false; // a whole rest without him: the next time it is surprised again
            hopFrom = floorY();
            enter(State.HOP);
        }
    }

    private void hop() {
        float t = Math.min(1, stateClock / HOP_SECONDS), to = supportAt(at + way);
        position.set(MathUtils.lerp(pointX(at), pointX(at + way), t) - MIDDLE, arc(hopFrom, to, t) - FRAME_HEIGHT);
        if (t < 1) return;
        at += way;
        lashed = false;
        enter(State.SIT);
        lookAhead();
    }

    /** The height of its feet, {@code t} of the way through a hop. */
    private static float arc(float from, float to, float t) { return MathUtils.lerp(from, to, t) - HOP_LIFT * ARCH * t * (1 - t); }

    private void gape() {
        enter(State.WINDUP);
        startWarning(TrapWarnings.DEFAULT_WARNING_SECONDS, WINDUP_SOUND, WINDUP_LONG_SOUND);
    }

    private void windup(float dt) {
        if (fx != null) {
            float mouth = mouthX(), far = lineEnd(mouth, lineTop(), facingRight, TONGUE_RANGE, TONGUE_CORE);
            for (speckDue += Snail.SPECKS_PER_SECOND * dt; speckDue >= 1; speckDue -= 1) fx.snail.speck(mouth, far, lineY());
        }
        if (stateClock < warningTotal) return;
        lashed = true;
        enter(State.LASH);
        if (game.playSounds()) game.playSound(LASH_SOUND);
    }

    private void lash() {
        if (stateClock >= TONGUE_SECONDS) { enter(State.SIT); return; }
        float out = Math.min(1, stateClock / OUT_SECONDS), back = Math.max(0, (stateClock - OUT_SECONDS - HOLD_SECONDS) / BACK_SECONDS);
        reach = Math.min(TONGUE_RANGE * (out - back), Math.abs(lineEnd(mouthX(), lineTop(), facingRight, TONGUE_RANGE, TONGUE_CORE) - mouthX()));
        if (heroPresent() && !player.isGotHit() && tongueInto(box, TONGUE_CORE).overlaps(player.hitboxBoundsInto(heroScratch))) bitePending = true;
    }

    // ---- sight and the tongue ------------------------------------------------------------------------------------------

    /** The mouth, where the tongue starts. */
    public float mouthX() { return facingRight ? position.x + MOUTH_X : position.x + 2 * MIDDLE - MOUTH_X; }
    /** The middle of the tongue's line. */
    public float lineY() { return floorY() - TONGUE_HEIGHT; }
    private float lineTop() { return lineY() - TONGUE_CORE / 2f; }
    /** How far the tongue is out now, in px. */
    public float tongueReach() { return current == State.LASH ? reach : 0; }

    private boolean sees() {
        float from = mouthX(), end = lineEnd(from, lineTop(), facingRight, SIGHT_RANGE, TONGUE_CORE), floor = floorY();
        return box.set(Math.min(from, end), floor - SIGHT_BAND, Math.abs(end - from), SIGHT_BAND + SIGHT_BELOW).overlaps(player.hitboxBoundsInto(heroScratch));
    }

    private Rectangle tongueInto(Rectangle out, float thick) {
        float mouth = mouthX();
        return out.set(facingRight ? mouth : mouth - reach, lineY() - thick / 2f, reach, thick);
    }

    @Override public void lethalZones(Zones out) {
        if (current == State.LASH && reach > 0) out.box(true, tongueInto(box, TONGUE_CORE));
        if (current != State.WINDUP) return;
        float mouth = mouthX(), end = lineEnd(mouth, lineTop(), facingRight, TONGUE_RANGE, TONGUE_CORE);
        out.box(false, Math.min(mouth, end), lineTop(), Math.abs(end - mouth), TONGUE_CORE);
    }

    @Override public boolean isBreakable() { return tongueReach() > 0; }
    @Override public Rectangle breakableInto(Rectangle out) { return tongueInto(out, TONGUE_DRAWN); }

    /** Any weapon cuts the tongue and flies on: no hit comes of it, and the frog sits stunned. */
    @Override public void breakApart(boolean fire) {
        if (!isBreakable()) return;
        bitePending = false;
        float tip = mouthX() + (facingRight ? reach : -reach), away = facingRight ? -1 : 1;
        if (fx != null) {
            if (fire) fx.snail.steam(tip, lineY(), away);
            else fx.snail.splat(tip, lineY(), away, false);
        }
        enter(State.STUN);
        if (game.playSounds()) game.playSound(CUT_SOUND);
    }

    // ---- the dead ------------------------------------------------------------------------------------------------------

    @Override protected void setDefeated() {
        bitePending = false;
        super.setDefeated();
    }

    @Override protected void drawPoof() { fx.snail.poof(centreX(), floorY() - BODY_CENTRE_ABOVE_FLOOR, floorY()); }
    @Override protected void drawBody(Batch batch, TextureRegion frame) { drawSwung(batch, frame, PIVOT_X, FLIP_LIFT); }

    // ---- drawing -------------------------------------------------------------------------------------------------------

    int frameIndex() {
        return switch (current) {
            case SIT -> SIT_FRAME;
            case NOTICE -> NOTICE_FRAMES[noticeStep];
            case WINDUP -> GAPE;
            case LASH -> LASH_FRAME;
            case STUN -> STUN_FRAME;
            case HOP -> stateClock < HOP_SECONDS / 2 ? RISE : FALL;
            case DEAD, BURN -> DEAD_FRAME;
        };
    }

    @Override public void render(Batch batch) {
        if (isDefeated()) { renderBody(batch, frames[DEAD_FRAME]); return; }
        drawFacing(batch, frames[frameIndex()], position.x, position.y, FRAME_WIDTH, FRAME_HEIGHT);
        if (tongueReach() <= 0) return;
        float strap = Math.max(0, reach - PIECE) + MOUTH_X - STRAP_X, top = lineY() - STRAP_TOP;
        float from = facingRight ? position.x + STRAP_X : position.x + 2 * MIDDLE - STRAP_X - strap;
        batch.draw(tongue[0], from, top, strap, PIECE);
        drawTurned(batch, tongue[1], facingRight ? from + strap : from - PIECE, top, PIECE, PIECE, !facingRight, PIECE);
    }

    // ---- the load check ------------------------------------------------------------------------------------------------

    /**
     * What is wrong with a route, or null: every landing on a floor or at a hummock's top, hops no longer than {@value #LONGEST_HOP} px and clear of the solids, and neither the
     * frog nor its tongue over a place where the hero has to stand.
     */
    public static String problem(float[] route, List<Rectangle> floors, List<Rectangle> posts, List<Rectangle> solids, Rectangle room, Map<String, Rectangle> standing) {
        if (route == null || route.length < 2 * POINT) return "needs a polyline of at least two landing places";
        Rectangle body = new Rectangle();
        for (int i = 0; i < route.length; i += POINT) {
            float x = route[i], y = route[i + 1];
            if (!room.contains(bodyAt(body, x, y))) return "leaves the room at x " + (int) x;
            if (!gapless(floors, body.x, body.x + BODY_WIDTH, y) && !gapless(posts, body.x, body.x + BODY_WIDTH, y)) return "has neither floor nor hummock under it at x " + (int) x;
            if (i == 0) continue;
            float fromX = route[i - POINT], fromY = route[i - 1], far = Math.abs(x - fromX);
            if (far < FRAME_WIDTH || far > LONGEST_HOP || Math.abs(y - fromY) > HIGHEST_STEP) return "cannot hop from x " + (int) fromX + " to x " + (int) x;
            for (int k = 0; k <= HOP_CHECKS; k++) {
                float t = (float) k / HOP_CHECKS;
                bodyAt(body, MathUtils.lerp(fromX, x, t), arc(fromY, y, t));
                if (hits(body, solids)) return "hops into a solid between x " + (int) fromX + " and x " + (int) x;
                String place = crosses(body, standing);
                if (place != null) return "hops over the room " + place;
            }
            String place = lashProblem(fromX, fromY, x > fromX, solids, standing);
            if (place == null) place = lashProblem(x, y, x < fromX, solids, standing);
            if (place != null) return place;
        }
        return null;
    }

    private static Rectangle bodyAt(Rectangle out, float x, float feet) { return out.set(x - BODY_WIDTH / 2f, feet - BODY_HEIGHT, BODY_WIDTH, BODY_HEIGHT); }

    /** Its tongue from a landing, up to the first solid. */
    private static String lashProblem(float x, float y, boolean right, List<Rectangle> solids, Map<String, Rectangle> standing) {
        Rectangle tip = new Rectangle(0, y - TONGUE_HEIGHT - TONGUE_CORE / 2f, SIDES, TONGUE_CORE);
        for (float d = MOUTH_X - MIDDLE; d < MOUTH_X - MIDDLE + TONGUE_RANGE; d += SIDES) {
            tip.x = right ? x + d : x - d - SIDES;
            if (hits(tip, solids)) return null;
            String place = crosses(tip, standing);
            if (place != null) return "lashes from x " + (int) x + " over the room " + place;
        }
        return null;
    }
}
