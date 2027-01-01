package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.effects.SnailFx;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.player.Player;

/**
 * The Swamp's leech (docs/SWAMP_1.md). It crawls round and round one {@link Hummock}: up its left side, over its top, down its right side and back under the water, always
 * at one speed, and rides the post as it sinks and rises. It never reacts to the hero: its round is the warning (D173). Its touch kills, from above too, on its next frame, so a
 * weapon that reaches it in the same frame wins; under the water it neither hurts nor is hurt. The sword, a fireball or a stone kills it; its soft body lies still (D291).
 * World Y grows downward: it climbs to a smaller y.
 */
public class Leech extends BodyEnemy<Leech.State> {
    public enum State { CRAWL, DEAD, BURN }

    public static final float FRAME_WIDTH = 16, FRAME_HEIGHT = 8;
    /** Its body as it crawls: this long, this thick, its belly on what it crawls on. */
    private static final float LENGTH = 14, THICK = 5;
    private static final int FRAMES = 3, DEAD_FRAME = 2;
    private static final float CRAWL_FRAME_SECONDS = .3f;
    /** px/s; how much of a post's side it climbs, how far it goes round an edge, and its way back under the water, all in px of its round. */
    public static final float SPEED = 28, SIDE = 40, EDGE = 6, UNDER = 28, TOP = 48;
    public static final float ROUND = 2 * SIDE + 2 * EDGE + TOP + UNDER;
    /** The drawn post narrows towards its foot: this many px on either side for each px down. */
    private static final float LEAN = .1f;
    private static final float QUARTER = 90, STEEP = 45, FLIP_LIFT = 2;

    private final float phase;
    private Hummock post;
    /** How far it is round its post, in px from the foot of the left side; where its belly touches the post, and its turn in degrees (0: along the top). */
    private float round, touchX, touchY, turn;

    /** @param phase how much of its round it has done when the room starts, 0 to 1 */
    public Leech(Assets assets, GameContext game, float x, float y, float phase) {
        super(assets, game, "leech", x, y, FRAME_WIDTH, FRAME_HEIGHT, 0, 0, State.class, State.DEAD, State.BURN, SnailFx.SNAIL_CHIPS,
            SpriteSheets.MONSTER_LEECH, FRAMES, SpriteSheets.MONSTER_LEECH_BODY);
        this.phase = phase;
        hitbox = Hitbox.rect((FRAME_WIDTH - LENGTH) / 2, FRAME_HEIGHT - THICK, LENGTH, THICK);
        start();
    }

    private void start() {
        bitePending = false;
        post = null;
        round = phase * ROUND;
        calmAtSpawn(State.CRAWL);
        facingRight = true;
    }

    @Override public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        start();
    }

    @Override public void updateEnemy(float dt) {
        landBite();
        if (post == null) findPost();
        if (post == null) return;
        round = (round + SPEED * dt) % ROUND;
        animateWalk(dt, CRAWL_FRAME_SECONDS);
        place();
    }

    private void findPost() {
        if (ground == null) return;
        for (int i = 0; i < ground.fallingPlatforms.size(); i++) {
            FallingPlatform platform = ground.fallingPlatforms.get(i);
            if (platform instanceof Hummock hummock && spawnX >= hummock.getX() && spawnX < hummock.getX() + hummock.getWidth()) post = hummock;
        }
    }

    /** Where it is on its round, on the post as it stands now. */
    private void place() {
        float left = post.getX(), top = post.getY(), way = round;
        if (way < SIDE) set(left + LEAN * (SIDE - way), top + SIDE - way, -QUARTER);
        else if ((way -= SIDE) < EDGE) set(left, top, -QUARTER * (1 - way / EDGE));
        else if ((way -= EDGE) < TOP) set(left + way, top, 0);
        else if ((way -= TOP) < EDGE) set(left + TOP, top, QUARTER * way / EDGE);
        else set(left + TOP - LEAN * (way - EDGE), top + way - EDGE, QUARTER);
        position.set(touchX - FRAME_WIDTH / 2, touchY - FRAME_HEIGHT);
    }

    private void set(float x, float y, float degrees) {
        touchX = x;
        touchY = y;
        turn = degrees;
    }

    /** Out of the water: only then it hurts and can be hurt. */
    public boolean isOut() { return post != null && touchY < post.waterLine(); }

    /** The body as it is turned now; a dead one lies flat. */
    @Override public Rectangle boundsInto(Hitbox shape, Rectangle out) {
        if (shape != hitbox || isDefeated() || Math.abs(turn) <= STEEP) return super.boundsInto(shape, out);
        return out.set(turn < 0 ? touchX - THICK : touchX, touchY - LENGTH / 2, THICK, LENGTH);
    }

    @Override public void lethalZones(Zones out) { if (!isDefeated() && isOut()) out.box(true, hitboxBoundsInto(bodyScratch)); }

    @Override public boolean hitboxOverlaps(Rectangle rect) { return (isDefeated() || isOut()) && super.hitboxOverlaps(rect); }

    /** No stomp: whoever lands on it is bitten. */
    @Override public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (gotHit) setDefeated();
        else bitePending = true;
    }

    /** Killed on a side, it drops off the post and not onto its top. */
    @Override protected void setDefeated() {
        bitePending = false;
        if (Math.abs(turn) > STEEP) position.x += Math.signum(turn) * (LENGTH / 2 + 1);
        super.setDefeated();
    }

    @Override protected void drawPoof() { fx.snail.poof(centreX(), floorY() - THICK / 2, floorY()); }
    @Override protected void drawBody(Batch batch, TextureRegion frame) { drawSwung(batch, frame, FRAME_WIDTH / 2, FLIP_LIFT); }

    @Override public void render(Batch batch) {
        if (isDefeated()) renderBody(batch, frames[DEAD_FRAME]);
        else if (isOut() || post != null && touchY < post.waterLine() + LENGTH) // the water is drawn over the part that is in it
            batch.draw(frames[walkFrame ? 1 : 0], touchX - FRAME_WIDTH / 2, touchY - FRAME_HEIGHT, FRAME_WIDTH / 2, FRAME_HEIGHT, FRAME_WIDTH, FRAME_HEIGHT, 1, 1, turn);
    }
}
