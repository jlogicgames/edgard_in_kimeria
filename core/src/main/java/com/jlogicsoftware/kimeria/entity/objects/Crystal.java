package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.KimeriaParticleSystem;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.Watch;
import com.jlogicsoftware.kimeria.entity.enemy.Breakable;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.ProjectileStep;
import com.jlogicsoftware.kimeria.world.RoomGround;

import java.util.List;
import java.util.Map;

/**
 * The watching crystal (#1165, D311): the owl's question, asked in a cave, where no owl lives. Three shards on a ledge of rock keep a
 * {@link Watch}: dark, the light climbing from the root for the shared warning, lit. While it is lit, a hero who is in the room, in its
 * sight and moving of his own is shot at: one splinter leaves the tall shard, follows him and arrives in {@link Watch#STRIKE_SECONDS}.
 * Solid rock shatters the splinter (a one-way ledge does not), and every weapon breaks it and flies on ({@link Breakable}). The shot
 * spends the light: the crystal is dark until the splinter is gone and then its clock starts again. A fireball that reaches the
 * crystal itself ({@link #shatter()}) breaks it for the rest of the attempt; it stays a low harmless stump. Touching it is harmless.
 * The first time he is in sight a glint runs to his side, a look only. A room retry rebuilds it, whole, its clock from the start.
 * <p>
 * Nothing allocates after the constructor. World Y grows downward: the frame's bottom edge is the ledge's top.
 */
public class Crystal extends Entity implements LethalHazard, Breakable, FireTarget {
    /** What the crystal is heard doing. */
    public interface Listener {
        void crystalLighting(boolean longWarning);
        void crystalNoticed();
        void crystalShot();
        void crystalBurst();
    }

    public static final float SIZE = 32;
    /** The heart in the frame, where its sight and its splinter start: the owl's eyes' place. */
    public static final float HEART_X = 16, HEART_Y = 13;
    /** The rock stub across the frame, which the ledge must carry, and the shards a fireball can break. */
    private static final float BASE_X = 5, BASE_WIDTH = 22, BODY_X = 5, BODY_Y = 3, BODY_WIDTH = 22, BODY_HEIGHT = 29;
    private static final float SPLINTER_WIDTH = 8, SPLINTER_HEIGHT = 3, LETHAL = 4, REACH = 8, GLINT_DISTANCE = 4;
    private static final int DARK = 0, KINDLE = 1, RISE = 2, LIT = 3, SHOT = 4, BROKEN = 5, FRAMES = 6;
    /** Gone dark by its clock, the light drains back to the heart: the two lighting frames backwards, this long in all. */
    private static final float DRAIN_SECONDS = .2f;
    // Chips: the splinter bursting, the crystal breaking.
    private static final int BURST_CHIPS = 8, SHATTER_CHIPS = 20, CHIP_CAPACITY = 40;
    private static final float CHIP_LIFE = .5f, CHIP_REACH = 14, CHIP_MIN_FRACTION = .4f, CHIP_PX = 1, FULL_TURN = (float) (Math.PI * 2);
    // crystal.grid's e ff6b57 (ember) and q c87896 (pale rose).
    private static final float EMBER_R = 1f, EMBER_G = .420f, EMBER_B = .341f, ROSE_R = .784f, ROSE_G = .471f, ROSE_B = .588f;
    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;

    private final Player player;
    private final RoomGround ground;
    private final Watch watch;
    private final TextureRegion[] frames = new TextureRegion[FRAMES];
    private final TextureRegion splinter, glint;
    private final KimeriaParticleSystem chips;
    private final Rectangle heroScratch = new Rectangle(), boxScratch = new Rectangle();
    private Listener listener;
    private boolean broken, flying;
    private float flight, splinterX, splinterY, angle, drain;
    private int side = 1;

    public Crystal(Assets assets, Player player, RoomGround ground, TrapWarnings warnings, float x, float y, float phase) {
        super(x, y, SIZE, SIZE);
        this.player = player;
        this.ground = ground;
        watch = new Watch(warnings, phase);
        for (int i = 0; i < FRAMES; i++) frames[i] = SpriteSheets.TRAP_CRYSTAL.frame(assets, i, 0);
        splinter = SpriteSheets.TRAP_CRYSTAL_SPLINTER.frame(assets, 0, 0);
        glint = SpriteSheets.TRAP_CRYSTAL_SPLINTER.frame(assets, 1, 0);
        chips = new KimeriaParticleSystem(CHIP_CAPACITY, (Float.floatToIntBits(x) * SEED_MIX) ^ Float.floatToIntBits(y));
    }

    public void setListener(Listener listener) { this.listener = listener; }

    public Watch watch() { return watch; }
    public boolean isBroken() { return broken; }
    public boolean isShooting() { return flying; }
    public boolean isDraining() { return drain > 0; }
    public float heartX() { return position.x + HEART_X; }
    public float heartY() { return position.y + HEART_Y; }
    public KimeriaParticleSystem chips() { return chips; }

    @Override
    public void update(float dt) {
        chips.update(dt);
        watch.fade(dt);
        drain = Math.max(0, drain - dt);
        if (flying) flyInSteps(dt);
        else if (!broken) watchOver(dt);
    }

    private boolean heroPresent() { return !player.isRemoved() && player.canLeaveRoom(); }

    private void watchOver(float dt) {
        boolean wasLit = watch.part() == Watch.Part.OPEN;
        boolean lighting = watch.tick(dt), present = heroPresent();
        if (wasLit && watch.part() == Watch.Part.SHUT) drain = DRAIN_SECONDS;
        Rectangle hero = player.hitboxBoundsInto(heroScratch);
        float dx = hero.x + hero.width / 2f - heartX();
        if (lighting && present && Math.abs(dx) <= Watch.HEARING_RANGE && listener != null)
            listener.crystalLighting(watch.warningTotal() > TrapWarnings.DEFAULT_WARNING_SECONDS);
        boolean inSight = present && Watch.inRange(hero, heartX()) && watch.sees(ground, heartX(), heartY(), hero);
        if (inSight) side = dx < 0 ? -1 : 1;
        if (watch.look(inSight) && listener != null) listener.crystalNoticed();
        if (inSight && watch.part() == Watch.Part.OPEN && player.isMovingOfOwn()) shoot();
    }

    private void shoot() {
        flying = true;
        flight = 0;
        splinterX = heartX();
        splinterY = heartY();
        watch.shut();
        if (listener != null) listener.crystalShot();
    }

    /** In short steps, as the fireball flies, so a long frame cannot carry it over a corner of rock. */
    private void flyInSteps(float dt) {
        int steps = ProjectileStep.count(dt);
        float step = ProjectileStep.frameSeconds(dt) / steps;
        // Once it has arrived it stays this frame where the hero can be taken; the next frame ends it.
        for (int i = 0; i < steps && flying && (i == 0 || flight < Watch.STRIKE_SECONDS); i++) fly(step);
    }

    /** It homes on him every step, closing the whole distance by the end of the strike; rock stops it. */
    private void fly(float dt) {
        if (flight >= Watch.STRIKE_SECONDS) { burst(); return; } // there, and nobody left to take
        float left = Watch.STRIKE_SECONDS - flight;
        flight += dt;
        if (heroPresent()) {
            Rectangle hero = player.hitboxBoundsInto(heroScratch);
            float toX = hero.x + hero.width / 2f, toY = hero.y + hero.height / 2f, fraction = left <= dt ? 1f : dt / left;
            angle = MathUtils.atan2(toY - splinterY, toX - splinterX) * MathUtils.radiansToDegrees;
            splinterX += (toX - splinterX) * fraction;
            splinterY += (toY - splinterY) * fraction;
        }
        if (ground.blocksObject(box(LETHAL), false)) burst();
    }

    private Rectangle box(float size) { return boxScratch.set(splinterX - size / 2f, splinterY - size / 2f, size, size); }

    private void burst() {
        flying = false;
        scatter(splinterX, splinterY, BURST_CHIPS);
        if (listener != null) listener.crystalBurst();
    }

    private void scatter(float x, float y, int count) {
        RandomXS128 random = chips.random();
        for (int i = 0; i < count; i++) {
            float turn = random.nextFloat() * FULL_TURN, reach = CHIP_REACH * (CHIP_MIN_FRACTION + random.nextFloat() * (1f - CHIP_MIN_FRACTION));
            boolean ember = (i & 1) == 0;
            chips.spawn(KimeriaParticleSystem.KIND_GRIT, x, y, x + (float) Math.cos(turn) * reach, y + (float) Math.sin(turn) * reach,
                CHIP_LIFE, CHIP_PX, ember ? EMBER_R : ROSE_R, ember ? EMBER_G : ROSE_G, ember ? EMBER_B : ROSE_B);
        }
    }

    /** The shards a fireball can reach, written into {@code out}. */
    public Rectangle bodyInto(Rectangle out) { return out.set(position.x + BODY_X, position.y + BODY_Y, BODY_WIDTH, BODY_HEIGHT); }

    /** A fireball reached the crystal: it breaks, whole no more this attempt. True when it was whole (the ball is spent). */
    public boolean shatter() {
        if (broken) return false;
        broken = true;
        scatter(heartX(), heartY(), SHATTER_CHIPS);
        if (listener != null) listener.crystalBurst();
        return true;
    }

    @Override
    public boolean hitByFireball(Rectangle ball, Rectangle scratch) { return bodyInto(scratch).overlaps(ball) && shatter(); }

    @Override public boolean isBreakable() { return flying; }
    @Override public Rectangle breakableInto(Rectangle out) { return out.set(splinterX - REACH / 2f, splinterY - REACH / 2f, REACH, REACH); }
    @Override public void breakApart(boolean fire) { if (flying) burst(); }

    @Override public boolean lethalTo(Rectangle heroBody) { return flying && box(LETHAL).overlaps(heroBody); }

    /** At rest it has no place of its own: the splinter takes a hero anywhere in its sight. */
    @Override public void lethalZones(Zones out) { if (flying) out.box(true, box(LETHAL)); }

    /** It takes only a hero who moves: a hero can always stand anywhere. */
    @Override public boolean everLethalIn(Rectangle area) { return false; }

    private int frameIndex() {
        if (broken) return BROKEN;
        if (flying) return SHOT;
        return switch (watch.part()) {
            case SHUT -> drain <= 0 ? DARK : drain * 2 > DRAIN_SECONDS ? RISE : KINDLE;
            case WARNING -> watch.clock() * 2 < watch.warningTotal() ? KINDLE : RISE;
            case OPEN -> LIT;
        };
    }

    @Override
    public void render(Batch batch) {
        batch.draw(frames[frameIndex()], position.x, position.y, size.x, size.y);
        if (!broken && !flying && watch.looking()) {
            // The glint runs from the heart to the hero's side and stays there.
            float run = GLINT_DISTANCE * (1f - watch.noticeLeft() / Watch.NOTICE_SECONDS);
            batch.draw(glint, heartX() + side * run - SPLINTER_WIDTH / 2f, heartY() - SPLINTER_HEIGHT / 2f, SPLINTER_WIDTH, SPLINTER_HEIGHT);
        }
        if (flying) batch.draw(splinter, splinterX - SPLINTER_WIDTH / 2f, splinterY - SPLINTER_HEIGHT / 2f, SPLINTER_WIDTH / 2f, SPLINTER_HEIGHT / 2f,
            SPLINTER_WIDTH, SPLINTER_HEIGHT, 1f, 1f, angle);
        if (chips.count() > 0) chips.render(batch, Shaders.whiteQuad());
    }

    /**
     * The load-time checks: in a cave only; {@code phase}, if present, a number of seconds from 0 to under the cycle; the 32 px frame
     * inside the room; and the place is a watcher's on a ledge of rock ({@link Watch#placeProblem}). Null when fine, else what is wrong.
     */
    public static String problem(float x, float y, float w, float h, String phase, boolean cave, List<Rectangle> floors, List<Rectangle> solids,
                                 Rectangle room, Map<String, Rectangle> standing) {
        if (!(w > 0) || !(h > 0)) return "needs positive bounds";
        if (!cave) return "watches only in a cave (the forest's watcher is the Owl)";
        String problem = Watch.phaseProblem(phase);
        if (problem != null) return problem;
        if (x < room.x || x + SIZE > room.x + room.width || y < room.y || y + SIZE > room.y + room.height) return "leaves the room";
        return Watch.placeProblem(new Rectangle(x, y, SIZE, SIZE), BASE_X, BASE_WIDTH, x + HEART_X, y + HEART_Y, true, floors, solids, standing);
    }
}
