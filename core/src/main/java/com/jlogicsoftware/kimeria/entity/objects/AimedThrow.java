package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.LethalZones;
import com.jlogicsoftware.kimeria.entity.enemy.Breakable;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.ProjectileStep;
import com.jlogicsoftware.kimeria.world.RoomGround;

/**
 * A thing thrown or dropped at the place where a running hero will be (D221), one per thrower, with no allocation: the magpie's
 * pine cone (#949) and the dripping stalactite's drop (#1166). The spot is fixed once ({@link #aim}) where the hero's speed will
 * have carried him by the landing, a shadow grows there, {@link #launch} sends the thing along the owner's {@link Shot#path}, and
 * it bursts on the spot {@link #FLIGHT_SECONDS} later, hit or miss. Lethal is its core and the small burst; a hit lands at the
 * start of the next {@link #update}, so a blade that breaks it on the same frame wins. World Y grows downward.
 */
public final class AimedThrow {
    /** A thrower is broken by a weapon through its thing: every weapon asks the owner, the owner's throw answers. */
    public interface Thrower extends Breakable, LethalZones {
        AimedThrow thrown();
        @Override default boolean isBreakable() { return thrown().active(); }
        @Override default Rectangle breakableInto(Rectangle out) { return thrown().breakableInto(out); }
        @Override default void breakApart(boolean fire) { thrown().breakApart(fire); }
    }

    /** What the two throwers do differently: the way their thing flies, and what is seen and heard. */
    public interface Shot {
        /** Its core centre {@code t} seconds after the launch from ({@code fromX}, {@code fromY}) to a spot on {@code surface}, into {@code out} (x, y). */
        void path(float fromX, float fromY, float spotX, float surface, float t, float[] out);
        /** It flew from (fromX, fromY) to (x, y). */
        void flew(float fromX, float fromY, float x, float y);
        /** It ends at (x, y), on its spot or on the hero (D93). */
        void burst(float x, float y);
        /** A weapon reaches it at (x, y): a blade or a stone cuts it, {@code fire} steams it away. */
        void broken(float x, float y, boolean fire);
    }

    public static final float FLIGHT_SECONDS = .6f, CORE = 8, DRAW = 10, BREAK = 10;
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
    /** The shadow on the floor at the spot is the falling stone's own (D245, {@link GroundShadow}): this wide at its full growth. */
    public static final float SHADOW_WIDTH = GroundShadow.WIDTH;
    /** The floor must be free of solids this high over the shadow. */
    private static final float SHADOW_CLEAR = 8;
    private static final float SHADOW_PROBE = .5f;
    /**
     * The surface under the spot is looked for from this far above the hero's feet: the height of a jump (the player's apex is 74
     * px), so that a runner who jumps onto a step is thrown at where he will stand on it, not on the floor below it.
     */
    private static final float JUMP_REACH = 77;
    /** The flight is checked for solids in steps this long (px). */
    private static final float SOLID_STEP = 2;
    private static final int SIDES = 2;

    private final Shot shot;
    private final TextureRegion[] shadowFrames;
    private final float[] pathScratch = new float[SIDES];
    private final Rectangle boxScratch = new Rectangle(), sweptScratch = new Rectangle(), heroScratch = new Rectangle();
    private RoomGround ground;
    private Player hero;

    // The spot, fixed at the aim, and the shadow that grows there (D71: seen in time to stop; it is the warning).
    private boolean shadowOn;
    private float spotX, spotY, shadowClock, shadowTotal;
    /** The stretch of floor the grown shadow may cover, cut where the floor under the spot ends. */
    private float shadowFrom, shadowTo;

    private boolean active, hitPending;
    private float x, y, clock, startX, startY, burstLeft;

    public AimedThrow(Shot shot, TextureRegion[] shadowFrames) {
        this.shot = shot;
        this.shadowFrames = shadowFrames;
    }

    public boolean active() { return active; }
    /** True while anything of the last throw can still hurt. */
    public boolean busy() { return active || hitPending || burstLeft > 0; }
    public float x() { return x; }
    public float y() { return y; }
    public float clock() { return clock; }
    public boolean shadowOn() { return shadowOn; }
    public float spotX() { return spotX; }
    public float spotY() { return spotY; }
    public float shadowFrom() { return shadowFrom; }
    public float shadowTo() { return shadowTo; }
    public boolean burstActive() { return burstLeft > 0; }

    /** Puts everything away: nothing in the air, no shadow. */
    public void clear() {
        active = hitPending = shadowOn = false;
        burstLeft = 0;
    }

    /** A wind-up given up: the shadow goes, nothing is thrown. */
    public void dropShadow() { shadowOn = false; }

    /**
     * Fixes where the thing lands: where the hero will be {@code DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS} from now at his speed (the
     * base warning, whatever the assist), a little short of it ({@link #SPOT_LEAD}), inside the room. {@code spotY} is the first
     * standing surface below a jump's height over his feet there that the thing can fall onto from {@code apex}: never inside a
     * solid or under a roof. A hero carried by a horizontal escalator is thrown at on its platform, where it will be then (his speed
     * already holds the platform's); anywhere else that has no surface, the nearest column that has one. The shadow grows over
     * {@code warning} and the flight.
     */
    public void aim(RoomGround ground, Player hero, float apex, float warning) {
        this.ground = ground;
        this.hero = hero;
        shadowOn = true;
        shadowClock = 0;
        shadowTotal = warning + FLIGHT_SECONDS;
        Rectangle body = hero.hitboxBoundsInto(heroScratch);
        float feet = body.y + body.height, vx = hero.velocity.x, dir = Math.signum(vx), centre = body.x + body.width / 2f;
        Rectangle room = ground != null ? ground.bounds() : null;
        float at = centre + vx * (TrapWarnings.DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS) + dir * SPOT_LEAD;
        if (room == null) { spotX = at; spotY = feet; shadowFrom = at - SHADOW_WIDTH / 2f; shadowTo = at + SHADOW_WIDTH / 2f; return; }
        float low = room.x + SPOT_MARGIN, high = room.x + room.width - SPOT_MARGIN;
        at = MathUtils.clamp(at, low, high);
        Escalator ride = hero.currentEscalator();
        if (ride != null && !ride.isVertical) {
            float shift = ride.riderVelocityX() * (TrapWarnings.DEFAULT_WARNING_SECONDS + FLIGHT_SECONDS);   // simply: it is not followed round its stop
            if (at >= ride.getX() + shift && at <= ride.getX() + ride.getWidth() + shift) {
                spotX = at;
                spotY = ride.getY();
                shadowFrom = Math.max(at - SHADOW_WIDTH / 2f, ride.getX() + shift);
                shadowTo = Math.min(at + SHADOW_WIDTH / 2f, ride.getX() + ride.getWidth() + shift);
                return;
            }
        }
        float surface = surfaceAt(at, feet, apex);
        if (Float.isNaN(surface)) {
            // Over a pit, inside a wall, under a roof: the nearest column that has a surface, on the hero's side first, a few px onto it.
            float towardHero = dir == 0 ? -1 : -dir;
            boolean found = false;
            for (float d = LIP_STEP; d <= LIP_SEARCH && !found; d += LIP_STEP) {
                for (int side = 0; side < SIDES && !found; side++) {
                    float way = side == 0 ? towardHero : -towardHero, edge = at + way * d;
                    if (edge < low || edge > high || Float.isNaN(surfaceAt(edge, feet, apex))) continue;
                    float inside = MathUtils.clamp(edge + way * LIP_INSET, low, high), s2 = surfaceAt(inside, feet, apex);
                    if (Float.isNaN(s2)) continue;
                    at = inside;
                    surface = s2;
                    found = true;
                }
            }
            if (!found) { at = MathUtils.clamp(centre, low, high); surface = feet; }
        }
        spotX = at;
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
        return !Float.isNaN(ground.surfaceUnder(x, spotY - SHADOW_PROBE, spotY + SHADOW_PROBE))
            && !ground.blocksObject(boxScratch.set(x - SHADOW_PROBE / 2, spotY - SHADOW_CLEAR, SHADOW_PROBE, SHADOW_CLEAR - 1), false);
    }

    /**
     * The surface the thing can land on in column {@code x}: the first standing surface from {@link #JUMP_REACH} px over
     * {@code heroFeet} down, with the column from {@code apex} to it free of solids; NaN when there is none.
     */
    private float surfaceAt(float x, float heroFeet, float apex) {
        Rectangle room = ground.bounds();
        float surface = ground.surfaceUnder(x, heroFeet - JUMP_REACH, room.y + room.height);
        if (Float.isNaN(surface) || surface - DRAW <= apex) return Float.NaN;
        if (ground.blocksObject(boxScratch.set(x - CORE / 2f, apex, CORE, surface - 1 - apex), false)) return Float.NaN;
        return surface;
    }

    /** The act (D93): the thing leaves its thrower at ({@code fromX}, {@code fromY}). */
    public void launch(float fromX, float fromY) {
        active = true;
        hitPending = false;
        startX = x = fromX;
        startY = y = fromY;
        clock = 0;
    }

    /** One frame: a pending hit lands first (the hit of last frame; a blade since would have broken it), then the thing moves. */
    public void update(float dt, RoomGround ground, Player hero) {
        this.ground = ground;
        this.hero = hero;
        if (hitPending) {
            hitPending = false;
            if (active || burstLeft > 0) {
                if (heroPresent()) hero.collidedWithActor(false);
                if (active) end();
            }
        }
        if (shadowOn) shadowClock += dt;
        if (burstLeft > 0) {
            burstLeft = Math.max(0, burstLeft - dt);
            if (burstLeft > 0 && heroPresent() && !hero.isGotHit() && heroInBurst()) hitPending = true;
        }
        if (!active || ground == null) return;
        int steps = ProjectileStep.count(dt);
        float step = ProjectileStep.frameSeconds(dt) / steps;
        for (int i = 0; i < steps && active; i++) {
            float fromX = x, fromY = y;
            clock += step;
            boolean landing = clock >= FLIGHT_SECONDS;
            if (landing) clock = FLIGHT_SECONDS;
            shot.path(startX, startY, spotX, spotY, clock, pathScratch);
            x = pathScratch[0];
            y = pathScratch[1];
            boolean stopped = stoppedBySolid(fromX, fromY);
            shot.flew(fromX, fromY, x, y);
            float half = CORE / 2f, left = Math.min(fromX, x) - half, top = Math.min(fromY, y) - half;
            Rectangle swept = sweptScratch.set(left, top, Math.abs(x - fromX) + CORE, Math.abs(y - fromY) + CORE);
            if (heroPresent() && !hero.isGotHit() && swept.overlaps(hero.hitboxBoundsInto(heroScratch))) { hitPending = true; return; }
            if (stopped) { end(); return; }
            if (landing) { land(); return; }
        }
    }

    private boolean heroPresent() { return hero != null && !hero.isRemoved() && hero.canLeaveRoom(); }

    /**
     * It flew from ({@code fromX}, {@code fromY}) to its new place: along that way, in steps of {@link #SOLID_STEP}, the first
     * solid (a wall, a slab, a lift; not a one-way platform) stops it on the last free place. True when it was stopped.
     */
    private boolean stoppedBySolid(float fromX, float fromY) {
        float dx = x - fromX, dy = y - fromY, half = CORE / 2f, lastX = fromX, lastY = fromY;
        int steps = Math.max(1, (int) Math.ceil(Math.max(Math.abs(dx), Math.abs(dy)) / SOLID_STEP));
        for (int i = 1; i <= steps; i++) {
            float px = fromX + dx * i / steps, py = fromY + dy * i / steps;
            if (ground.blocksObject(boxScratch.set(px - half, py - half, CORE, CORE), false)) {
                x = lastX;
                y = lastY;
                return true;
            }
            lastX = px;
            lastY = py;
        }
        return false;
    }

    /** It reaches its spot: the burst, hit or miss (D93), lethal for {@link #BURST_SECONDS}. */
    private void land() {
        active = false;
        shadowOn = false;
        burstLeft = BURST_SECONDS;
        shot.burst(spotX, spotY);
        if (heroPresent() && !hero.isGotHit() && heroInBurst()) hitPending = true;
    }

    private Rectangle burstBox() { return sweptScratch.set(spotX - BURST_HALF_WIDTH, spotY - BURST_HEIGHT, SIDES * BURST_HALF_WIDTH, BURST_HEIGHT); }

    /** Its core in the air, and the burst: to come where its shadow grows, live on its spot. The thrower hands it on (#1290). */
    public void lethalZones(LethalZones.Zones out) {
        if (shadowOn || burstLeft > 0) out.box(burstLeft > 0, burstBox());
        if (active) out.box(true, x - CORE / 2f, y - CORE / 2f, CORE, CORE);
    }

    private boolean heroInBurst() {
        return burstBox().overlaps(hero.hitboxBoundsInto(heroScratch));
    }

    /** It ends where it is, on the hero (D93): its burst there. */
    private void end() {
        active = false;
        shadowOn = false;
        shot.burst(x, y);
    }

    /** The box a weapon breaks: what is drawn, 10x10. */
    public Rectangle breakableInto(Rectangle out) { return out.set(x - BREAK / 2f, y - BREAK / 2f, BREAK, BREAK); }

    /** A weapon reaches it; the weapon flies on (D221). */
    public void breakApart(boolean fire) {
        if (!active) return;
        active = hitPending = shadowOn = false;
        shot.broken(x, y, fire);
    }

    /**
     * The falling stone's dark shadow (D245) on the floor at the spot: it grows as the stone's does, over the wind-up and the flight, and is
     * seen until the thing lands; the part of it past the floor's edge is left out.
     */
    public void renderShadow(Batch batch) {
        if (!shadowOn) return;
        GroundShadow.draw(batch, shadowFrames, Math.min(1f, shadowClock / shadowTotal), spotX, spotY, shadowFrom, shadowTo);
    }

    /** A flat picture from {@code left}, {@code full} wide, cut to what lies between {@code from} and {@code to}: nothing on a floor hangs past it. */
    static void floorStrip(Batch batch, TextureRegion frame, float left, float full, float top, float height, float from, float to) {
        float start = Math.max(left, from), width = Math.min(left + full, to) - start;
        if (left >= from && left + full <= to) batch.draw(frame, left, top, full, height);
        else if (width > 0) {
            float texel = (frame.getU2() - frame.getU()) / full, u = frame.getU() + (start - left) * texel;
            batch.draw(frame.getTexture(), start, top, width, height, u, frame.getV2(), u + width * texel, frame.getV());
        }
    }
}
