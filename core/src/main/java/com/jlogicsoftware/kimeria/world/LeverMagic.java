package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.items.FernFlower;
import com.jlogicsoftware.kimeria.entity.items.LeverDriven;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.entity.items.Wall;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.objects.SunkenLog;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;

import java.util.List;

/**
 * The forest answers a lever (D332, card: {@code docs/ART_DIRECTION.md}). A pull turns the thing's state at once and sends a {@link GrassWave}; the thing sets off,
 * is heard and glows when the light has come, and goes dark when it stops. Each moving thing of the room has a {@link Light} here, which holds the seconds it still
 * waits: no pull is lost however many waves run. Nothing of it is saved: a rebuilt room obeys its levers from the first frame.
 */
final class LeverMagic {
    static final float WAVE_PX_PER_SECOND = 800f, WAVE_MIN_SECONDS = .10f, WAVE_MAX_SECONDS = .30f;
    /** How fast a thing lights up and goes dark. */
    static final float GLOW_SECONDS = .1f, DARK_SECONDS = .4f;
    /** The light of a lift that runs by itself, or has run since the room began, beside one that a lever has started. */
    static final float OWN_LIGHT = .45f;
    private static final int THINGS = 8;
    private static final float HALF = .5f;

    /** Rings of light round a thing, one px further out each and weaker, their corners cut to {@code HALO_CORNER}: a soft round edge without a texture. */
    private static final int HALO_RINGS = 13;
    private static final float HALO_ALPHA = .05f, HALO_CORNER = .7f;
    /** The line of light under a thing: how far each row of it is drawn in from the sides, and how bright it is. */
    private static final float[] UNDER_INSET = {1, 0, 0, 1, 2, 3, 5, 7, 9}, UNDER_ALPHA = {1f, .85f, .65f, .48f, .34f, .24f, .16f, .09f, .04f};
    /** The plank of a lift ends this far under the line the hero stands on. */
    private static final float LIFT_BOTTOM = 6f;
    /** The light climbs the grooves of the wall in this time. */
    private static final float CLIMB_SECONDS = .35f;
    private static final float GROOVE_ALPHA = 1f;
    /** The grass under a thing on its way: its strength, and how far past the thing's sides it reaches. */
    private static final float TURF_LIGHT = 1f, TURF_REACH = 20f, TURF_CORE = .35f;

    static final int MOTE_CAPACITY = 256;
    private static final int MOTES_A_LARGE = 3;
    private static final float MOTES_PER_SECOND = 60f, MOTE_PX_PER_SECOND = 70f, MOTE_LIFE_MIN = .35f, MOTE_LIFE_MAX = 1.4f, MOTE_SMALL = 3f, MOTE_LARGE = 4f,
        MOTE_MARGIN = 3f, MOTE_DRIFT = 6f;
    /** Over a pit there is no grass: the motes come up out of the dark this far under the thing. */
    private static final float MOTE_FROM_PIT = 56f;
    private static final long MOTE_SEED_MIX = 0x9E3779B97F4A7C15L;

    /** The light of one thing. */
    private static final class Light {
        final Entity thing;
        final LeverDriven driven;
        /** Seconds until the wave comes; below zero when none is on its way. */
        float wait = -1, strength, climbed, moteDue;
        /** It was on its way in the last frame. */
        boolean moved;
        /** A pull has reached it since the room was built: only then does the grass answer under it. */
        boolean called;

        Light(Entity thing, LeverDriven driven) {
            this.thing = thing;
            this.driven = driven;
        }

        float full() { return called ? 1 : OWN_LIGHT; }
        float bottom() { return thing instanceof Escalator && !(thing instanceof SunkenLog) ? thing.getY() + LIFT_BOTTOM : thing.getY() + thing.getHeight(); }
    }

    private final RoomGround ground;
    private final RoomFx fx;
    private final MechanismCues cues;
    private final TextureRegion grooves;
    private final Array<Light> lights = new Array<>(false, THINGS);
    private final GrassWave wave;
    private final KimeriaParticleSystem motes;

    LeverMagic(Assets assets, RoomGround ground, List<BogSurface> waters, RoomFx fx, MechanismCues cues, long seed) {
        this.ground = ground;
        this.fx = fx;
        this.cues = cues;
        grooves = SpriteSheets.WALL_LIGHT.frame(assets);
        wave = new GrassWave(ground, waters, seed);
        motes = new KimeriaParticleSystem(MOTE_CAPACITY, seed ^ MOTE_SEED_MIX);
    }

    GrassWave wave() { return wave; }
    KimeriaParticleSystem motes() { return motes; }

    /** The room is built and every thing in it stands as it was left: what runs is alight, everything else is dark. */
    void enter(List<WorldObject> objects) {
        clear();
        for (int i = 0; i < objects.size(); i++) if (objects.get(i) instanceof LeverDriven driven && objects.get(i) instanceof Entity thing) add(thing, driven);
        for (int i = 0; i < ground.escalators.size(); i++) add(ground.escalators.get(i), ground.escalators.get(i));
    }

    /** The boss moves its own lifts, with its own sound (D174): no forest helps it. */
    private void add(Entity thing, LeverDriven driven) {
        if (thing instanceof BossLift || light(thing) != null) return;
        Light light = new Light(thing, driven);
        light.moved = driven.moving();
        if (light.moved) { light.strength = light.full(); light.climbed = CLIMB_SECONDS; }
        lights.add(light);
    }

    void clear() {
        lights.clear();
        motes.clear();
        wave.clear();
    }

    private Light light(Entity thing) {
        for (int i = 0; i < lights.size; i++) if (lights.get(i).thing == thing) return lights.get(i);
        return null;
    }

    /** How brightly {@code thing} glows, 0 to 1. */
    float strength(Entity thing) {
        Light light = light(thing);
        return light == null ? 0 : light.strength;
    }

    /** The forest's light is on {@code thing}, or on its way to it: the fairy need not show it as well. */
    boolean tends(Entity thing) {
        Light light = light(thing);
        return light != null && (light.wait >= 0 || light.called && light.strength > 0);
    }

    /** A flower's light sets out when the fairy is in the bud, and is there within the same {@link #WAVE_MAX_SECONDS} of the reach. */
    static float flowerSeconds(float way) { return Math.min(WAVE_MAX_SECONDS, FernFlower.FLIGHT_SECONDS + secondsFor(way)); }

    static float secondsFor(float way) { return MathUtils.clamp(Math.abs(way) / WAVE_PX_PER_SECOND, WAVE_MIN_SECONDS, WAVE_MAX_SECONDS); }

    /** One pull reaches all it moves at the same moment, the time of the longest way. */
    static float secondsFor(Trigger lever, Array<Entity> things) {
        float way = 0;
        for (int i = 0; i < things.size; i++) way = Math.max(way, Math.abs(things.get(i).centerX() - lever.centerX()));
        return lever.flower ? flowerSeconds(way) : secondsFor(way);
    }

    /** {@code lever} was pulled: {@code driven} has its new state now and obeys it in {@code seconds}, when the wave is there. */
    void call(Trigger lever, LeverDriven driven, float seconds) {
        driven.command();
        Light light = driven instanceof Entity thing ? light(thing) : null;
        if (light == null) { driven.begin(); return; }
        light.wait = seconds;
        send(lever, light.thing.centerX(), light.bottom(), seconds);
    }

    /** The wave alone, for what has no {@link Light}: the portal. */
    void send(Trigger lever, float toX, float toY, float seconds) {
        wave.start(lever.centerX(), lever.getY() + lever.getHeight(), toX, toY, seconds, lever.flower ? FernFlower.FLIGHT_SECONDS : 0, fx.cameraView());
    }

    void update(float dt) {
        wave.update(dt);
        motes.update(dt);
        for (int i = 0; i < lights.size; i++) {
            Light light = lights.get(i);
            if (light.wait >= 0 && (light.wait -= dt) <= 0) arrive(light);
            shine(light, dt);
        }
    }

    private void arrive(Light light) {
        light.wait = -1;
        light.called = true;
        if (!light.driven.begin()) return;
        if (light.thing instanceof Wall wall) {
            fx.environment.shake().start(ScreenShake.LEVER_AMPLITUDE_PX, wall.moveDurationSeconds());
            cues.wallMoved();
        } else if (light.thing instanceof Ladder) cues.ladderMoved();
        else if (light.thing instanceof SunkenLog) cues.logWoken();
        else cues.liftSwitched();
    }

    private void shine(Light light, float dt) {
        boolean moving = !light.thing.isRemoved() && light.driven.moving();
        if (light.moved && !moving && light.thing instanceof Wall) cues.wallStopped();
        light.moved = moving;
        if (!moving) {
            light.strength = Math.max(0, light.strength - dt / DARK_SECONDS);
            if (light.strength == 0) light.climbed = 0;
            return;
        }
        light.strength = Math.min(light.full(), light.strength + dt / GLOW_SECONDS);
        light.climbed = Math.min(CLIMB_SECONDS, light.climbed + dt);
        if (!light.called) return;
        for (light.moteDue += MOTES_PER_SECOND * dt; light.moteDue >= 1; light.moteDue--) mote(light);
    }

    /** A speck of light goes up from the grass to the thing. */
    private void mote(Light light) {
        RandomXS128 random = motes.random();
        Entity thing = light.thing;
        float x = thing.getX() + MOTE_MARGIN + random.nextFloat() * (thing.getWidth() - 2 * MOTE_MARGIN), to = light.bottom();
        float from = ground.turfBelow(x, to);
        if (Float.isNaN(from)) from = to + MOTE_FROM_PIT;
        if (from - to < MOTE_LARGE) return;
        motes.spawn(KimeriaParticleSystem.KIND_GLOW, x, from, x + (random.nextFloat() - HALF) * MOTE_DRIFT, to,
            MathUtils.clamp((from - to) / MOTE_PX_PER_SECOND, MOTE_LIFE_MIN, MOTE_LIFE_MAX), random.nextInt(MOTES_A_LARGE) == 0 ? MOTE_LARGE : MOTE_SMALL,
            GrassWave.SPARK_RED, GrassWave.SPARK_GREEN, GrassWave.SPARK_BLUE);
    }

    // ---- drawing ----

    /** The light on the grass, right over the ground tiles and under everything that stands on them. */
    void renderGround(Batch batch, TiledMapData map, Rectangle view) {
        if (!wave.running() && !turfLit()) return;
        groundPass(batch, map, view, false);
        groundPass(batch, map, view, true);
        GrassWave.endPasses(batch);
    }

    private void groundPass(Batch batch, TiledMapData map, Rectangle view, boolean adding) {
        GrassWave.beginPass(batch, adding);
        wave.renderPass(batch, map, view, adding);
        for (int i = 0; i < lights.size; i++) if (lights.get(i).called && lights.get(i).strength > 0) turfUnder(batch, map, lights.get(i), adding);
    }

    private boolean turfLit() {
        for (int i = 0; i < lights.size; i++) if (lights.get(i).called && lights.get(i).strength > 0) return true;
        return false;
    }

    private void turfUnder(Batch batch, TiledMapData map, Light light, boolean adding) {
        float centre = light.thing.centerX(), reach = light.thing.getWidth() * HALF + TURF_REACH, bottom = light.bottom();
        for (int c = MathUtils.floor((centre - reach) / GrassWave.COLUMN_PX); c * GrassWave.COLUMN_PX < centre + reach; c++) {
            float x = c * GrassWave.COLUMN_PX, middle = x + GrassWave.COLUMN_PX * HALF, turf = ground.turfBelow(middle, bottom);
            float lit = light.strength * TURF_LIGHT * Math.max(0, 1 - Math.abs(middle - centre) / reach);
            if (!Float.isNaN(turf)) GrassWave.turf(batch, map, x, turf, lit, TURF_CORE * lit, adding);
        }
    }

    /** The soft edge behind each lit thing. */
    public void renderBehind(Batch batch) {
        if (dark()) return;
        TextureRegion quad = Shaders.whiteQuad();
        GrassWave.beginPass(batch, true);
        for (int i = 0; i < lights.size; i++) {
            Light light = lights.get(i);
            if (light.strength <= 0) continue;
            Entity t = light.thing;
            float height = light.bottom() - t.getY();
            for (int r = 1; r <= HALO_RINGS; r++) {
                float cut = r * HALO_CORNER;
                batch.setColor(GrassWave.RED, GrassWave.GREEN, GrassWave.BLUE, HALO_ALPHA * light.strength * (HALO_RINGS + 1 - r) / HALO_RINGS);
                batch.draw(quad, t.getX() - r, t.getY(), t.getWidth() + 2 * r, height);
                batch.draw(quad, t.getX(), t.getY() - r, t.getWidth(), height + 2 * r);
                batch.draw(quad, t.getX() - cut, t.getY() - cut, t.getWidth() + 2 * cut, height + 2 * cut);
            }
        }
        GrassWave.endPasses(batch);
    }

    /** The light in the wall's grooves, the line under each thing, and the specks in the air: over the things, under the hero. */
    public void renderFront(Batch batch) {
        if (!dark()) {
            GrassWave.beginPass(batch, true);
            for (int i = 0; i < lights.size; i++) if (lights.get(i).strength > 0) {
                if (lights.get(i).thing instanceof Wall) grooves(batch, lights.get(i));
                under(batch, lights.get(i));
            }
            GrassWave.endPasses(batch);
        }
        motes.render(batch, Shaders.whiteQuad());
        wave.renderSparks(batch);
    }

    /** Over the picture of the water: the light that runs under its surface, and the glow on it below a woken log. */
    void renderWater(Batch batch, Rectangle view) {
        if (!wave.running() && dark()) return;
        GrassWave.beginPass(batch, true);
        wave.renderWater(batch, view);
        for (int i = 0; i < lights.size; i++) if (lights.get(i).strength > 0 && lights.get(i).thing instanceof SunkenLog) under(batch, lights.get(i));
        GrassWave.endPasses(batch);
    }

    private boolean dark() {
        for (int i = 0; i < lights.size; i++) if (lights.get(i).strength > 0) return false;
        return true;
    }

    /** The lower part of the grooves, as high as the light has climbed. */
    private void grooves(Batch batch, Light light) {
        Entity wall = light.thing;
        float high = light.climbed / CLIMB_SECONDS, height = wall.getHeight() * high;
        batch.setColor(1, 1, 1, GROOVE_ALPHA * light.strength);
        GrassWave.strip(batch, grooves, wall.getX(), wall.getY() + wall.getHeight() - height, wall.getWidth(), height, 0, 1, 1 - high, 1);
    }

    private void under(Batch batch, Light light) {
        TextureRegion quad = Shaders.whiteQuad();
        float bottom = light.bottom();
        for (int row = 0; row < UNDER_INSET.length; row++) {
            float inset = Math.min(UNDER_INSET[row], light.thing.getWidth() * HALF);
            batch.setColor(GrassWave.RED, GrassWave.GREEN, GrassWave.BLUE, UNDER_ALPHA[row] * light.strength);
            batch.draw(quad, light.thing.getX() + inset, bottom + row, light.thing.getWidth() - 2 * inset, 1);
        }
    }
}
