package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.Watch;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.RoomGround;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The dripping stalactite (#1166, D313): the magpie's question in a cave, "can you stop?". It hangs from the ceiling with a caustic
 * bead at its tip, and a wet groove runs from its root both ways. When a hero in reach and in sight moves along, the bead swells
 * for the shared warning while a shadow grows at the spot ({@link AimedThrow}, the magpie's aim); then the drop runs along the
 * groove to the point over that spot and falls, landing {@link AimedThrow#FLIGHT_SECONDS} after it left the tip. A new drop
 * gathers for {@link #RELOAD_SECONDS}. The stalactite itself cannot be broken; a drop can, as the cone. World Y grows downward:
 * {@code position.y} is the ceiling's underside.
 */
public class DripStalactite extends Entity implements AimedThrow.Thrower, AimedThrow.Shot {
    /** What it is heard and seen doing (D93); {@link com.jlogicsoftware.kimeria.world.TrapCues} listens. */
    public interface Listener {
        void swelling(boolean assisted);
        void running();
        /** It ends at (x, y): on its spot, on the hero, or on a solid. */
        void splashed(float x, float y);
        void cut(float x, float y, boolean fire);
    }

    public static final float WIDTH = 16, HEIGHT = 24;
    /** Sight, both ways, from the middle of the growth, and the speed over which a hero is dripped on: the magpie's. */
    public static final float SIGHT_RANGE = 224, MOVING_SPEED = 40, SPAWN_CLEARANCE = 32;
    public static final float RELOAD_SECONDS = 2f;
    /** The drop climbs into the groove, runs along it to over the spot, then falls; seconds from leaving the tip. */
    public static final float CLIMB_SECONDS = .08f, RUN_SECONDS = .35f;
    /** How far the groove runs either side: a runner's furthest spot is within it ({@link #SIGHT_RANGE} and his lead). */
    public static final float GROOVE_REACH = 352, GROOVE_INSET = 16, GROOVE_TILE = 16, GROOVE_RISE = 4;
    /** The drop's centre under the ceiling while it runs, and the bead's while it swells. */
    private static final float GROOVE_Y = 5, BEAD_Y = 19;
    private static final float STAIN_SECONDS = 1f, SMOOTH_A = 3, SMOOTH_B = 2;
    private static final int FULL = 0, SWELL = 1, RIPE = 2, EMPTY = 3, FRAMES = 4;
    private static final int RUN = 0, FALL = 1, DROP_FRAMES = 2;
    /** How far a solid's bottom may lie from the growth's top and still be its ceiling. */
    private static final float CEILING_SLACK = .5f;

    private final GameContext game;
    private final RoomGround ground;
    private final Supplier<Player> hero;
    private final Listener listener;
    private final TextureRegion[] growth, drop;
    private final TextureRegion groove, stain;
    private final AimedThrow shot;
    private final Rectangle heroScratch = new Rectangle(), sightScratch = new Rectangle();
    private final float grooveFrom, grooveTo;
    private boolean swelling;
    private float warningClock, warning, reloadLeft, stainLeft, stainX, stainY;

    public DripStalactite(Assets assets, GameContext game, float x, float y, RoomGround ground, Supplier<Player> hero, Listener listener) {
        super(x, y, WIDTH, HEIGHT);
        this.game = game;
        this.ground = ground;
        this.hero = hero;
        this.listener = listener;
        growth = SpriteSheets.TRAP_DRIPSTONE.row(assets, FRAMES);
        drop = SpriteSheets.TRAP_DRIP.row(assets, DROP_FRAMES);
        groove = SpriteSheets.TRAP_DRIP_GROOVE.frame(assets);
        stain = SpriteSheets.TRAP_DRIP_STAIN.frame(assets);
        shot = new AimedThrow(this, SpriteSheets.TRAP_SHADOW.row(assets, GroundShadow.FRAMES));
        Rectangle room = ground.bounds();
        grooveFrom = grooveFrom(x, room);
        grooveTo = grooveTo(x, room);
    }

    private static float grooveFrom(float x, Rectangle room) { return Math.max(room.x + GROOVE_INSET, x + WIDTH / 2f - GROOVE_REACH); }
    private static float grooveTo(float x, Rectangle room) { return Math.min(room.x + room.width - GROOVE_INSET, x + WIDTH / 2f + GROOVE_REACH); }

    /** True while the bead swells: the warning. */
    public boolean swelling() { return swelling; }
    /** Seconds until a new drop has gathered (0 when it is ready). */
    public float reloadLeft() { return reloadLeft; }
    public AimedThrow drip() { return shot; }

    @Override
    public void update(float dt) {
        if (!game.isGameStarted()) return;
        stainLeft = Math.max(0, stainLeft - dt);
        Player player = hero.get();
        shot.update(dt, ground, player);
        reloadLeft = Math.max(0, reloadLeft - dt);
        if (swelling) {
            warningClock += dt;
            if (warningClock >= warning) release();
        } else if (reloadLeft <= 0 && player != null && !player.isRemoved() && player.canLeaveRoom()
                && Math.abs(player.velocity.x) > MOVING_SPEED && sees(player)) {
            swelling = true;
            warningClock = 0;
            warning = game.trapWarnings().duration(TrapWarnings.DEFAULT_WARNING_SECONDS);
            shot.aim(ground, player, position.y, warning);
            listener.swelling(warning > TrapWarnings.DEFAULT_WARNING_SECONDS);
        }
    }

    /** The drop leaves the tip (D93), and the next one starts to gather. */
    private void release() {
        swelling = false;
        reloadLeft = RELOAD_SECONDS;
        shot.launch(centerX(), position.y + BEAD_Y);
        listener.running();
    }

    /** The hero's centre within {@link #SIGHT_RANGE} px along x, with nothing solid between the tip and it. */
    private boolean sees(Player player) {
        Rectangle body = player.hitboxBoundsInto(heroScratch);
        float hx = body.x + body.width / 2f, hy = body.y + body.height / 2f, fromX = centerX(), fromY = position.y + HEIGHT;
        if (Math.abs(hx - fromX) > SIGHT_RANGE) return false;
        return Watch.clearLine(ground, sightScratch, fromX, fromY, hx, hy);
    }

    @Override
    public void path(float fromX, float fromY, float spotX, float surface, float t, float[] out) {
        float run = position.y + GROOVE_Y;
        if (t < CLIMB_SECONDS) {
            out[0] = fromX;
            out[1] = fromY + (run - fromY) * t / CLIMB_SECONDS;
        } else if (t < RUN_SECONDS) {
            float u = (t - CLIMB_SECONDS) / (RUN_SECONDS - CLIMB_SECONDS);
            out[0] = fromX + (spotX - fromX) * u * u * (SMOOTH_A - SMOOTH_B * u);
            out[1] = run;
        } else {
            float f = Math.min(1f, (t - RUN_SECONDS) / (AimedThrow.FLIGHT_SECONDS - RUN_SECONDS));
            out[0] = spotX;
            out[1] = run + (surface - AimedThrow.DRAW / 2f - run) * f * f;
        }
    }

    @Override public void flew(float fromX, float fromY, float x, float y) { }

    @Override
    public void burst(float x, float y) {
        stainX = x;
        stainY = shot.spotY();
        stainLeft = y >= stainY - AimedThrow.DRAW ? STAIN_SECONDS : 0;   // ended on him in the air: nothing to stain
        listener.splashed(x, y);
    }

    @Override public void broken(float x, float y, boolean fire) { listener.cut(x, y, fire); }

    @Override public void lethalZones(Zones out) { shot.lethalZones(out); }

    @Override public AimedThrow thrown() { return shot; }

    private int frame() {
        if (swelling) return warningClock * 2 < warning ? SWELL : RIPE;
        return reloadLeft > 0 ? EMPTY : FULL;
    }

    @Override
    public void render(Batch batch) {
        for (float x = grooveFrom; x + GROOVE_TILE <= grooveTo; x += GROOVE_TILE) batch.draw(groove, x, position.y, GROOVE_TILE, GROOVE_RISE);
        batch.draw(growth[frame()], position.x, position.y, WIDTH, HEIGHT);
        // gone with its floor: a rotten log that drops, a lift that leaves
        if (stainLeft > 0 && !Float.isNaN(ground.surfaceUnder(stainX, stainY - CEILING_SLACK, stainY + CEILING_SLACK))) {
            Color was = batch.getColor();
            float r = was.r, g = was.g, b = was.b, a = was.a, w = stain.getRegionWidth(), h = stain.getRegionHeight();
            batch.setColor(r, g, b, a * stainLeft / STAIN_SECONDS);
            AimedThrow.floorStrip(batch, stain, stainX - w / 2f, w, stainY - h, h, shot.shadowFrom(), shot.shadowTo());
            batch.setColor(r, g, b, a);
        }
        shot.renderShadow(batch);
        if (shot.active()) {
            TextureRegion cell = drop[shot.clock() < RUN_SECONDS ? RUN : FALL];
            batch.draw(cell, shot.x() - AimedThrow.DRAW / 2f, shot.y() - AimedThrow.DRAW / 2f, AimedThrow.DRAW, AimedThrow.DRAW);
        }
    }

    /**
     * The load-time checks (D313): the object is 16x24; a solid ceiling ends at its y along the whole groove; nothing solid lies in
     * the growth or in the groove's strip under the ceiling; no standing place (the entrance body, a checkpoint, the return portal)
     * is within its sight. Null when it is fine, else what is wrong. Mirrored in {@code tools/check_tiled_links.py}.
     */
    public static String problem(float x, float y, float w, float h, List<Rectangle> solids, Rectangle room, Map<String, Rectangle> standing) {
        if (w != WIDTH || h != HEIGHT) return "must be " + (int) WIDTH + "x" + (int) HEIGHT;
        float from = grooveFrom(x, room), to = grooveTo(x, room);
        if (x < from || x + WIDTH > to || y + HEIGHT > room.y + room.height) return "leaves its room";
        float covered = from;
        for (boolean grown = true; grown && covered < to;) {
            grown = false;
            for (Rectangle s : solids)
                if (Math.abs(s.y + s.height - y) < CEILING_SLACK && s.x <= covered && s.x + s.width > covered) { covered = s.x + s.width; grown = true; }
        }
        if (covered < to) return "needs a flat solid ceiling over its whole groove, x " + (int) from + " to " + (int) to;
        Rectangle strip = new Rectangle(from, y, to - from, AimedThrow.DRAW), body = new Rectangle(x, y, WIDTH, HEIGHT);
        for (Rectangle s : solids) if (s.overlaps(strip) || s.overlaps(body)) return "has a solid in its growth or its groove";
        float centre = x + WIDTH / 2f;
        for (Map.Entry<String, Rectangle> place : standing.entrySet()) {
            if (place.getKey().equals("exit")) continue;
            Rectangle box = place.getValue();
            if (Math.abs(box.x + box.width / 2f - centre) <= SIGHT_RANGE + SPAWN_CLEARANCE)
                return "sees the " + place.getKey() + " (within " + (int) (SIGHT_RANGE + SPAWN_CLEARANCE) + " px)";
        }
        return null;
    }
}
