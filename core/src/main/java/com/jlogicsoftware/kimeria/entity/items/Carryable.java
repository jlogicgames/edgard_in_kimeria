package com.jlogicsoftware.kimeria.entity.items;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.physics.ProjectileStep;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.Restorable;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Breakable;
import com.jlogicsoftware.kimeria.entity.enemy.Remains;
import com.jlogicsoftware.kimeria.entity.objects.ExplosiveTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.LegHold;
import com.jlogicsoftware.kimeria.entity.objects.Snare;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.world.RoomGround;

import java.util.function.Predicate;

/** One reusable object: rest, held, placed, thrown, then rest again. */
public final class Carryable extends Entity implements Restorable<Carryable.Snapshot> {
    public static final float BODY_SIZE = 12;
    private static final float THROW_SPEED = 220, THROW_UPWARD_SPEED = 110;
    private static final float GRAVITY = 600, MAX_FALL_SPEED = 300;
    private static final float PLATFORM_TOLERANCE = .1f;
    private static final float HELD_BODY_OFFSET_X = 5, HELD_BODY_OFFSET_Y = 8;
    private static final float FLAME_BOUNDS_WIDTH = 8, FLAME_BOUNDS_HEIGHT = 12;
    private static final int FLAME_INTENSITY = 80;
    private static final float FLAME_OFFSET_X = 1, FLAME_OFFSET_Y = -7;

    public enum Kind { STONE, TORCH }
    public final int id;
    public final Kind kind;
    private final RoomGround ground;
    private final Player hero;
    /** Asked while a throw flies: true when it has reached a lever and pulled it (D39). */
    private final Predicate<Carryable> hitsLever;
    private final Vector2 velocity = new Vector2();
    private final Torch flame;
    private final TextureRegion sprite;
    private final SpriteSheets.Sheet artwork;
    private final Rectangle boundsScratch = new Rectangle(), blockBox = new Rectangle(), trapBox = new Rectangle();
    private Player holder;
    private boolean thrown;
    /** True from a throw until the object first moves (#505): the level flies it that step on its release frame. */
    private boolean firstStepPending;
    /** True from a throw until the object comes to rest: a throw-activated Trigger (a lever) touched meanwhile fires once (D39). */
    private boolean leverFlight;
    private final float homeX, homeY;
    /** Tiled bool {@code respawn}: the object returns to where it was authored when it falls out of the room or hits a lever (D39). */
    private boolean respawns;

    public Carryable(Assets assets, RoomGround ground, Player hero, Predicate<Carryable> hitsLever, int id, Kind kind, float x, float y) {
        super(x, y, BODY_SIZE, BODY_SIZE);
        this.ground = ground;
        this.hero = hero;
        this.hitsLever = hitsLever;
        this.id = id;
        this.kind = kind;
        homeX = x;
        homeY = y;
        artwork = kind == Kind.STONE ? SpriteSheets.STONE : SpriteSheets.TORCH;
        sprite = artwork.frame(assets);
        flame = kind == Kind.TORCH ? new Torch(x, y, FLAME_BOUNDS_WIDTH, FLAME_BOUNDS_HEIGHT, FLAME_INTENSITY, "") : null;
    }

    /** The body box, written into a field that the next call overwrites: copy it to keep it (it never allocates). */
    public Rectangle bounds() { return boundsScratch.set(getX(), getY(), size.x, size.y); }
    public Msg label() { return kind == Kind.STONE ? Msg.STONE : Msg.TORCH; }
    public boolean available() { return holder == null && !thrown && !removed; }
    public void pickUp(Player player) { holder = player; velocity.setZero(); followHolder(); }
    public void release(float x, float y, boolean throwObject, boolean right) {
        holder = null;
        position.set(x, y);
        thrown = throwObject;
        leverFlight = throwObject;
        firstStepPending = throwObject;
        velocity.set(throwObject ? (right ? THROW_SPEED : -THROW_SPEED) : 0, throwObject ? -THROW_UPWARD_SPEED : 0);
    }

    /**
     * A throw flies its first step on the frame it was thrown (#505), as a fireball does (#503): the hero updates after the
     * monsters, so a bite or a gob pending from this frame (D102, D106) then meets the stone before it lands and the hit wins
     * the tie. Called by {@code Level.stepNewThrows} straight after the hero's update; a no-op for everything not thrown this
     * frame. The next frame's update is its second step, so nothing moves twice in one frame.
     */
    public void stepIfJustThrown(float dt) {
        if (!firstStepPending) return;
        firstStepPending = false;
        fly(dt);
    }

    public void setRespawns(boolean respawns) { this.respawns = respawns; }

    private void returnHome() {
        position.set(homeX, homeY);
        velocity.setZero();
        thrown = false;
        leverFlight = false;
    }

    public boolean isHeld() { return holder != null; }

    public record Snapshot(float x, float y, float velocityX, float velocityY,
                           boolean thrown, boolean removed) { }

    @Override public Snapshot snapshot() {
        return new Snapshot(getX(), getY(), velocity.x, velocity.y, thrown, removed);
    }

    @Override public void restore(Snapshot snapshot) {
        holder = null;
        position.set(snapshot.x(), snapshot.y());
        velocity.set(snapshot.velocityX(), snapshot.velocityY());
        firstStepPending = false;
        thrown = snapshot.thrown();
        leverFlight = false;
        removed = snapshot.removed();
        if (flame != null) positionFlame();
    }

    /** Throws the object from where a hand at (gripX, gripY) holds it, as {@link #followHolder} places it. */
    public void throwFrom(float gripX, float gripY, boolean right) {
        release(gripX - HELD_BODY_OFFSET_X, gripY - HELD_BODY_OFFSET_Y, true, right);
    }

    public void followHolder() {
        if (holder == null) return;
        holder.heldObjectGrip(position);
        // Native 8x16 torch: grip is (3,12), sprite origin is (bounds.x+2,bounds.y-4).
        position.sub(HELD_BODY_OFFSET_X, HELD_BODY_OFFSET_Y);
    }

    @Override public void update(float dt) {
        firstStepPending = false;
        if (holder != null) followHolder(); else fly(dt);
        if (flame != null) { positionFlame(); flame.update(dt); }
    }

    /** One frame of flight: substeps, collisions and what the object reaches. Never touches the torch's flame, so a first step (#505) leaves it for the frame's one update. */
    private void fly(float dt) {
        // Substeps prevent fast throws crossing a thin wall or an enemy in one frame.
        int steps = ProjectileStep.count(dt);
        float step = ProjectileStep.frameSeconds(dt) / steps;
        for (int i = 0; i < steps; i++) {
            float oldY = position.y;
            boolean landed = false;
            position.x += velocity.x * step;
            if (ground.blocksObject(bounds(), false)) { position.x -= velocity.x * step; velocity.x = 0; thrown = false; }
            velocity.y = Math.min(MAX_FALL_SPEED, velocity.y + GRAVITY * step);
            position.y += velocity.y * step;
            for (int b = 0; b < ground.collisionBlocks.size(); b++) {
                var block = ground.collisionBlocks.get(b);
                if (!block.isActive() || block.isQuickSand()) continue;
                if (!bounds().overlaps(blockBox.set(block.getX(), block.getY(), block.getWidth(), block.getHeight()))) continue;
                if (block.isPlatform() && (velocity.y < 0 || oldY + size.y > blockBox.y + PLATFORM_TOLERANCE)) continue;
                position.y = velocity.y >= 0 ? blockBox.y - size.y : blockBox.y + blockBox.height;
                velocity.setZero(); thrown = false; landed = true;
                break;
            }
            // Checked before a landing ends the flight, so a stone dropping onto the lever still counts.
            if (leverFlight && hitsLever.test(this)) {
                leverFlight = false;
                if (respawns) { returnHome(); break; }
            }
            if (landed) leverFlight = false;
            // D106: a thrown stone breaks every snail's gob it reaches apart, a thrown torch burns it away; either flies on.
            // Tested before the enemies, so a throw stopped by an enemy in the same step still breaks the gob it reached.
            if (thrown && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof Breakable gob && gob.isBreakable() && gob.breakableInto(trapBox).overlaps(bounds()))
                    gob.breakApart(kind != Kind.STONE);
            }
            if (thrown && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof Enemy<?> enemy && !enemy.isDefeated() && enemy.hitboxOverlaps(bounds())) {
                    if (!(enemy instanceof Boss)) {
                        if (kind == Kind.STONE) enemy.collidedWithActor(true); else enemy.hitByFire();
                    }
                    velocity.x = 0; thrown = false;
                    break;
                }
            }
            // D119: a thrown stone flies through a monster's body (Remains), which it does not crumble; a thrown torch burns it
            // and flies on (the author accepted that, 2026-11-21).
            if (thrown && kind == Kind.TORCH && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof Remains body && body.isRemains() && body.remainsInto(trapBox).overlaps(bounds())) body.burnUp();
            }
            // D47: a thrown stone that reaches an intact explosive trap lights it from afar, then drops like after any hit
            // (it is not consumed and can be picked up again). A torch does not: only the stone is ammunition for this.
            if (thrown && kind == Kind.STONE && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof ExplosiveTrap trap && trap.triggerBoxInto(trapBox).overlaps(bounds()) && trap.igniteFromAfar()) {
                    velocity.x = 0; thrown = false;
                    break;
                }
            }
            // #561 (D128): a thrown stone that reaches open leg-hold jaws snaps them empty, then drops (not consumed), as above. A fireball cannot: it flies over the 6 px litter.
            if (thrown && kind == Kind.STONE && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof LegHold legHold && legHold.openBoxInto(trapBox).overlaps(bounds()) && legHold.snapFromAfar()) {
                    velocity.x = 0; thrown = false;
                    break;
                }
            }
            // #956 (D251): a thrown stone or torch that reaches a snare's loop springs the tree empty, then drops (not consumed), as above. A fireball and the monsters do nothing.
            if (thrown && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof Snare snare && snare.loopBoxInto(trapBox).overlaps(bounds()) && snare.springFromAfar()) {
                    velocity.x = 0; thrown = false;
                    break;
                }
            }
            // #365 (D90): a thrown stone that reaches a hanging hive knocks it down, then drops (not consumed), as above.
            if (thrown && kind == Kind.STONE && hero.canFight()) for (int o = 0; o < ground.objects.size(); o++) {
                if (ground.objects.get(o) instanceof HangingHive hive && hive.bodyInto(trapBox).overlaps(bounds()) && hive.knockDown()) {
                    velocity.x = 0; thrown = false;
                    break;
                }
            }
        }
        // A throw that starts inside a wall the hero presses against is lifted onto that wall's top, outside the room.
        if (respawns && getY() + size.y <= ground.bounds().y) returnHome();
        if (getY() > ground.bounds().y + ground.bounds().height) {
            if (respawns) returnHome(); else removeFromParent();
        }
    }

    @Override public void render(Batch batch) {
        if (holder != null) return;
        renderSprite(batch);
    }

    /** The one held object stays visible in the player's foreground pass (D23). */
    public void renderHeld(Batch batch) {
        if (holder != null) renderSprite(batch);
    }

    private void renderSprite(Batch batch) {
        batch.draw(sprite, getX() + (BODY_SIZE - artwork.width()) / 2f,
            getY() + (BODY_SIZE - artwork.height()), artwork.width(), artwork.height());
        if (kind == Kind.TORCH) {
            positionFlame();
            flame.render(batch);
        }
    }

    private void positionFlame() {
        // Flame emitter belongs at the torch head, not at the grip or the hero's waist.
        flame.position.set(getX() + FLAME_OFFSET_X, getY() + FLAME_OFFSET_Y);
    }
}
