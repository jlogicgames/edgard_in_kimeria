package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;
import java.util.Map;

/**
 * The forest mosquito swarm (#645, D151): a loose cloud that flies to and fro along an authored horizontal or vertical line,
 * as the {@link Bat} does at half its speed, and never reacts to the hero. Its mosquitoes fly freely all over a cloud of
 * {@value #WIDTH} by {@value #HEIGHT} px; what kills is the cloud's core, the oval {@value #CORE_INSET} px inside it all
 * round, where they are thickest, so the strays at the fringe are harmless. Touching the core kills on any side, also during
 * a swing and also from above (no stomp, no bounce); the death lands on the swarm's next frame, so a hit of the touching
 * frame wins (#503, #505). The sword never kills it: a swing that reaches the core blows the mosquitoes away from the hero,
 * once per swing, stretching the cloud and its core by up to {@value #SCATTER_REACH} px on the far side only, and they gather
 * again; the blade goes on through it. A thrown stone, a fireball or a thrown torch kills the whole swarm at once; it leaves
 * no body, only its mosquitoes, which drop and fade.
 *
 * <p>Every mosquito's place is a fixed function of the swarm's own clock, so a retry is the same (D7). World Y grows
 * downward: the oval's bottom edge is the larger y.
 */
public class MosquitoSwarm extends Enemy<MosquitoSwarm.State> {
    public enum State { FLY, DEAD }

    /** The gathered cloud its mosquitoes fly in: the oval inscribed in this box, whose top-left is {@code position}. */
    public static final float WIDTH = 22, HEIGHT = 18;
    /** The lethal core is the oval this far inside the box all round: 18 by 14 px gathered. */
    public static final float CORE_INSET = 2;
    /** Half the Bat's speed (px/s): the author's playtest, a real swarm drifts. */
    public static final float SPEED = 25;
    /** A swing stretches the far side of the cloud and its core by up to this many px. */
    public static final float SCATTER_REACH = 12;
    /** The scatter: blown out, held, gathered again; together as long as the swing. */
    public static final float SCATTER_OUT = .1f, SCATTER_HOLD = .2f, SCATTER_GATHER = .4f;
    public static final float SCATTER_SECONDS = SCATTER_OUT + SCATTER_HOLD + SCATTER_GATHER;

    /** How many mosquitoes are drawn, and the size of each one's sprite: a dot of 1 or 2 px. */
    public static final int COUNT = 28;
    public static final int MOSQUITO_WIDTH = 2, MOSQUITO_HEIGHT = 1;
    /**
     * Each mosquito wanders on its own over the whole cloud: on each axis a slow swing and a quicker, smaller one, mapped from
     * the square into the oval, whose middle it strays from by at most {@value #PATH_X} px across and {@value #PATH_Y} px up
     * or down, so every drawn pixel stays inside the cloud. No path keeps to the rim: a ring would read as a drawn circle.
     */
    private static final float PATH_X = 9.3f, PATH_Y = 8f;
    /** A mosquito's share of that reach, and the turns per second of its slow and quick swings, each from a least value over a spread. */
    private static final float REACH_MIN = .65f, REACH_SPREAD = .35f;
    private static final float SLOW_RATE = .07f, SLOW_SPREAD = .06f, QUICK_RATE = .22f, QUICK_SPREAD = .14f;
    private static final float SLOW_SHARE = .68f;
    /**
     * Irrational steps: the fractional part of {@code (i + 1) * STEPS[k]} spreads constant {@code k} of mosquito {@code i}, so
     * no two move together and every retry draws the same flight. Per axis (x, then y): reach, slow rate, quick rate, slow
     * phase, quick phase.
     */
    private static final float[] STEPS = {.618034f, .414214f, .732051f, .236068f, .645751f, .316625f, .162278f, .872983f, .123106f, .358899f};
    private static final int REACH = 0, SLOW = 1, QUICK = 2, SLOW_PHASE = 3, QUICK_PHASE = 4, AXIS_STEPS = 5;
    /** Wing frames per second, and the sheet's layout: two wing frames for a dark mosquito, two for a fed one, then the dead and the burning one. */
    private static final float WING_RATE = 20;
    private static final int WING_FRAMES = 2, DEAD_FRAME = 4, EMBER_FRAME = 5, FRAMES = 6;
    /** Every this many mosquitoes one has a rose body (the fed frames). */
    private static final int FED_EVERY = 4;
    private static final int NO_SWING = -1;

    /**
     * Load checks: a way under needs the cloud this far above the floor (2 px over the 28 px hero, D166; 24 before it), a way
     * over its top at most this high with this headroom.
     */
    public static final float UNDER_CLEARANCE = 30, OVER_TOP = 32, OVER_HEADROOM = 80;
    /** A vertical line leaves one of the two ways open at least this long in every cycle (seconds). */
    public static final float MIN_OPEN_SECONDS = .75f;
    private static final String SHUT = "leaves no way past open for " + MIN_OPEN_SECONDS + " s of a cycle";
    /** The load check samples the floor under the sweep in columns this wide. */
    private static final float CHECK_STEP = 1;
    private static final float HALF = .5f;

    /**
     * The death (D151): every mosquito drops where it was, drifting a little sideways and down (never under the surface below
     * it), whole for the first part, then fading; killed by fire, it burns as an ember first. All gone after
     * {@value #DEATH_SECONDS} s.
     */
    public static final float DEATH_SECONDS = .8f, EMBER_SECONDS = .25f;
    private static final float FADE_FROM = .35f;
    private static final int[] DRIFT = {-3, 4, 1, -2, 2, -4, 3, 0, -1, 3, -3, 1, 4, -2, 2, -1, 3, -4, 0, 4, -3, 1, -2, 2, -4, 3, -1, 0};
    private static final int[] FALL = {12, 8, 16, 6, 14, 10, 7, 15, 9, 13, 17, 11, 8, 14, 7, 12, 9, 16, 13, 6, 15, 10, 17, 8, 11, 14, 9, 12};

    /** The only two sounds, quiet whines: one mosquito darting out of the sword's way, several dying. No loop while it flies. */
    static final String SCATTER_SOUND = "mosquito_scatter", DIE_SOUND = "mosquito_die";

    public final boolean isVertical;
    private final TextureRegion[] frames;
    private final float spawnX, spawnY;
    /** The ends of its line as placed, and how far the water under it has lifted it ({@link #ride}). */
    private final float placedNeg, placedPos;
    private float lifted;
    private float clock;
    /** Seconds into the scatter, or negative when gathered; the side it is blown to (+1 right, -1 left). */
    private float scatterClock = -1;
    private int blow = 1;
    private int lastSwing = NO_SWING;
    private boolean contactDue;
    /** Where each mosquito was when the swarm died, how far each may fall, the seconds since, and whether fire took it. */
    private final float[] deadX = new float[COUNT], deadY = new float[COUNT], deadFall = new float[COUNT];
    private float deadClock;
    private boolean burnt;

    public MosquitoSwarm(Assets assets, GameContext game, float x, float y, boolean isVertical, float offNeg, float offPos) {
        super(assets, game, "mosquito", x, y, WIDTH, HEIGHT, offNeg, offPos, State.class);
        this.isVertical = isVertical;
        spawnX = x;
        spawnY = y;
        hitbox = Hitbox.rect(0, 0, WIDTH, HEIGHT);
        frames = SpriteSheets.MONSTER_MOSQUITO.row(assets, FRAMES);
        rangeNeg = (isVertical ? y : x) - offNeg * TILE_SIZE;
        rangePos = (isVertical ? y : x) + offPos * TILE_SIZE;
        placedNeg = rangeNeg;
        placedPos = rangePos;
        moveDirection = 1;
        facingRight = true; // the box is never mirrored: the mosquitoes face their own ways
        current = State.FLY;
    }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        // Left behind, it returns whole to its spawn (D6).
        position.set(spawnX, spawnY);
        rangeNeg = placedNeg;
        rangePos = placedPos;
        lifted = 0;
        moveDirection = 1;
        clock = 0;
        scatterClock = -1;
        lastSwing = NO_SWING;
        contactDue = false;
    }

    @Override
    public void update(float dt) {
        if (!game.isGameStarted() || isRemoved()) return;
        if (current == State.DEAD) {
            if ((deadClock += dt) >= DEATH_SECONDS) removeFromParent();
            return;
        }
        updateEnemy(dt);
    }

    @Override
    public void updateEnemy(float dt) {
        // A touch of the last frame lands now: a ball cast or a stone thrown on that frame has had its first step (#503, #505).
        if (contactDue) {
            contactDue = false;
            if (player != null) player.collidedWithActor(false);
        }
        clock += dt;
        if (scatterClock >= 0 && (scatterClock += dt) >= SCATTER_SECONDS) scatterClock = -1;
        fly(dt);
    }

    /**
     * The water under an up-and-down swarm has come up by {@code lift} px in all ({@code RisingWater}): its line and the swarm on it go up as far, so it keeps its height
     * over the water, but the line's upper end never passes {@code ceiling} (a smaller y is higher). No allocation.
     */
    public void ride(float lift, float ceiling) {
        position.y -= lift - lifted;
        lifted = lift;
        rangePos = Math.max(ceiling, placedPos - lift);
        rangeNeg = Math.max(ceiling, placedNeg - lift);
        position.y = MathUtils.clamp(position.y, rangeNeg, rangePos);
    }

    private void fly(float dt) {
        float at = isVertical ? position.y : position.x;
        if (at >= rangePos) moveDirection = -1;
        else if (at <= rangeNeg) moveDirection = 1;
        at = MathUtils.clamp(at + moveDirection * SPEED * dt, rangeNeg, rangePos);
        if (isVertical) position.y = at;
        else position.x = at;
    }

    /** How far the swarm is blown apart now: 0 gathered, 1 at its widest. */
    public float scatterAmount() {
        if (scatterClock < 0) return 0;
        if (scatterClock < SCATTER_OUT) return scatterClock / SCATTER_OUT;
        if (scatterClock < SCATTER_OUT + SCATTER_HOLD) return 1;
        return Math.max(0, 1 - (scatterClock - SCATTER_OUT - SCATTER_HOLD) / SCATTER_GATHER);
    }

    /** +1 while it is blown to the right, -1 to the left. */
    public int blowDirection() { return blow; }

    /** The box round the lethal core now: its near side stays, its far side moves out while scattered. */
    public Rectangle shapeInto(Rectangle out) {
        float spread = scatterAmount() * SCATTER_REACH;
        return out.set((blow > 0 ? position.x : position.x - spread) + CORE_INSET, position.y + CORE_INSET,
            WIDTH - CORE_INSET - CORE_INSET + spread, HEIGHT - CORE_INSET - CORE_INSET);
    }

    /** The body's bounds are the core's box, scattered or not. */
    @Override
    public Rectangle boundsInto(Hitbox box, Rectangle out) {
        return box == hitbox ? shapeInto(out) : super.boundsInto(box, out);
    }

    @Override public void lethalZones(Zones out) {
        if (isDefeated()) return;
        Rectangle shape = shapeInto(bodyScratch);
        float rx = shape.width * HALF, ry = shape.height * HALF;
        out.oval(true, shape.x + rx, shape.y + ry, rx, ry, shape.x, shape.x + shape.width, shape.y + shape.height);
    }

    /** What kills is the thick of what is drawn (D5, D10): the core's oval, not its box. Touching its edge is not a hit. */
    @Override
    public boolean hitboxOverlaps(Rectangle rect) {
        Rectangle shape = shapeInto(bodyScratch);
        float rx = shape.width * HALF, ry = shape.height * HALF, cx = shape.x + rx, cy = shape.y + ry;
        float dx = (MathUtils.clamp(cx, rect.x, rect.x + rect.width) - cx) / rx;
        float dy = (MathUtils.clamp(cy, rect.y, rect.y + rect.height) - cy) / ry;
        return dx * dx + dy * dy < 1;
    }

    /** A fireball or a thrown torch ({@link #hitByFire}) or a stone ({@code gotHit}) kills it; any touch kills the hero. */
    @Override
    public void collidedWithActor(boolean gotHit) {
        if (isDefeated()) return;
        if (gotHit) die(false);
        else contactDue = true;
    }

    @Override
    public void hitByFire() {
        if (!isDefeated()) die(true);
    }

    /** The sword only scatters it, once per swing, away from the hero (D151). */
    @Override
    public void hitBySword() {
        if (isDefeated()) return;
        int swing = player.swingNumber();
        if (swing == lastSwing) return;
        lastSwing = swing;
        Rectangle hero = player.hitboxBoundsInto(otherScratch);
        int away = position.x + WIDTH * HALF >= hero.x + hero.width * HALF ? 1 : -1;
        // Blown again the same way while still apart, it goes on from where it is; the other way, it starts gathered.
        float amount = away == blow ? scatterAmount() : 0;
        blow = away;
        scatterClock = amount * SCATTER_OUT;
        sound(SCATTER_SOUND);
    }

    /** One name sounds once in a frame, however many swarms are struck or killed in it (#1103); out of a room it plays as it is. */
    private void sound(String name) {
        if (fx != null) fx.sounds.play(game, name);
        else if (game.playSounds()) game.playSound(name);
    }

    @Override public boolean stopsSword() { return false; }

    @Override public boolean touchesDuringSwing() { return true; }

    /** It is defeated at once, harmless and out of every weapon's way; only its falling mosquitoes stay to be seen. */
    private void die(boolean fire) {
        for (int i = 0; i < COUNT; i++) {
            deadX[i] = mosquitoX(i);
            deadY[i] = mosquitoY(i);
            deadFall[i] = fall(i);
        }
        current = State.DEAD;
        contactDue = false;
        pendingRemoval = true;
        burnt = fire;
        deadClock = 0;
        sound(DIE_SOUND);
    }

    /** How far mosquito {@code i} falls: its own drop, cut at the surface under it. */
    private float fall(int i) {
        if (ground == null) return FALL[i];
        float bottom = deadY[i] + MOSQUITO_HEIGHT;
        float surface = ground.surfaceUnder(deadX[i] + MOSQUITO_WIDTH * HALF, bottom, bottom + FALL[i]);
        return Float.isNaN(surface) ? FALL[i] : surface - bottom;
    }

    /** The seconds since the death (0 while it lives). */
    public float deadSeconds() { return current == State.DEAD ? deadClock : 0; }

    @Override
    protected void setDefeated() { die(false); }

    public State state() { return current; }

    /** Left and right ends (top and bottom for a vertical one) of the line the box's top-left stays in. */
    public float rangeNeg() { return rangeNeg; }
    public float rangePos() { return rangePos; }

    /**
     * The left edge of mosquito {@code i}'s sprite now: whole px from the box, spread with the cloud while scattered, and
     * rounded towards the box's middle, so a mosquito at the rim never leaves the cloud.
     */
    public float mosquitoX(int i) {
        if (current == State.DEAD) return deadX[i] + MathUtils.round(DRIFT[i] * deadShare());
        float u = stray(i, 0), v = stray(i, 1);
        float middle = WIDTH * HALF + u * (float) Math.sqrt(1 - v * v * HALF) * PATH_X;
        float stretch = 1 + scatterAmount() * SCATTER_REACH / WIDTH;
        float spread = blow > 0 ? middle * stretch : WIDTH - (WIDTH - middle) * stretch;
        float left = spread - MOSQUITO_WIDTH * HALF;
        return position.x + (middle > WIDTH * HALF ? MathUtils.floor(left) : MathUtils.ceil(left));
    }

    /** The top edge of mosquito {@code i}'s sprite now. */
    public float mosquitoY(int i) {
        if (current == State.DEAD) return deadY[i] + MathUtils.round(deadFall[i] * deadShare());
        float u = stray(i, 0), v = stray(i, 1);
        float middle = HEIGHT * HALF + v * (float) Math.sqrt(1 - u * u * HALF) * PATH_Y;
        return position.y + MathUtils.round(middle - MOSQUITO_HEIGHT * HALF);
    }

    private float deadShare() { return Math.min(1, deadClock / DEATH_SECONDS); }

    /** Where mosquito {@code i} is on one axis (0 x, 1 y) of its wander now, -1..1. */
    private float stray(int i, int axis) {
        int base = axis * AXIS_STEPS;
        float slow = MathUtils.sin((clock * (SLOW_RATE + SLOW_SPREAD * share(i, base + SLOW)) + share(i, base + SLOW_PHASE)) * MathUtils.PI2);
        float quick = MathUtils.sin((clock * (QUICK_RATE + QUICK_SPREAD * share(i, base + QUICK)) + share(i, base + QUICK_PHASE)) * MathUtils.PI2);
        return (REACH_MIN + REACH_SPREAD * share(i, base + REACH)) * (SLOW_SHARE * slow + (1 - SLOW_SHARE) * quick);
    }

    /** Constant {@code k} of mosquito {@code i}, 0..1 ({@link #STEPS}). */
    private static float share(int i, int k) {
        float turns = (i + 1) * STEPS[k];
        return turns - (int) turns;
    }

    /** The sheet frame of mosquito {@code i} now. */
    public int frameIndex(int i) {
        if (current == State.DEAD) return burnt && deadClock < EMBER_SECONDS ? EMBER_FRAME : DEAD_FRAME;
        return (i % FED_EVERY == 0 ? WING_FRAMES : 0) + ((int) (clock * WING_RATE) + i) % WING_FRAMES;
    }

    /** How opaque the mosquitoes are drawn: whole while they live, fading in the later part of the death. */
    public float opacity() {
        if (current != State.DEAD || deadClock <= FADE_FROM) return 1;
        return Math.max(0, 1 - (deadClock - FADE_FROM) / (DEATH_SECONDS - FADE_FROM));
    }

    @Override
    public void render(Batch batch) {
        float saved = batch.getPackedColor();
        float opacity = opacity();
        if (opacity < 1) batch.setColor(1, 1, 1, opacity);
        for (int i = 0; i < COUNT; i++) {
            TextureRegion frame = frames[frameIndex(i)];
            float x = mosquitoX(i), y = mosquitoY(i);
            drawTurned(batch, frame, x, y, MOSQUITO_WIDTH, MOSQUITO_HEIGHT, (i & 1) != 0, MOSQUITO_WIDTH);
        }
        batch.setPackedColor(saved);
    }

    /**
     * The load checks (D151), on the {@value #WIDTH} by {@value #HEIGHT} swarm whatever the object's size. Along the whole
     * line, with the scatter's reach either side: inside the room and the camera's view, clear of {@code blockers} (solids,
     * platforms, hanging and moving objects, the falls of branches and stones), and over no standing place. A floor lies under
     * every column of that sweep. A free way past is open (D26): a horizontal line passes either high enough to walk under or
     * low enough to jump over with clear height; a vertical line leaves one of the two open at least
     * {@value #MIN_OPEN_SECONDS} s in every cycle. A way round is not judged. Null when it is fine, else what is wrong.
     */
    public static String problem(float x, float y, float w, float h, boolean vertical, float offNeg, float offPos,
                                 List<Rectangle> floors, List<Rectangle> blockers, Rectangle room, float cameraTop,
                                 Map<String, Rectangle> standing) {
        String range = rangeProblem(w, h, offNeg, offPos);
        if (range != null) return range;
        float left = x - (vertical ? 0 : offNeg * TILE_SIZE) - SCATTER_REACH;
        float right = x + (vertical ? 0 : offPos * TILE_SIZE) + WIDTH + SCATTER_REACH;
        float highest = y - (vertical ? offNeg * TILE_SIZE : 0), lowest = y + (vertical ? offPos * TILE_SIZE : 0);
        Rectangle sweep = new Rectangle(left, highest, right - left, lowest + HEIGHT - highest);
        if (sweep.x < room.x || sweep.x + sweep.width > room.x + room.width || sweep.y < room.y
            || sweep.y + sweep.height > room.y + room.height) return "has its sweep leaving the room";
        if (highest < cameraTop) return "flies above the camera's view of its room";
        for (Rectangle blocker : blockers) if (sweep.overlaps(blocker)) return "has something solid, one-way or moving on its line";
        String place = crosses(sweep, standing);
        if (place != null) return "flies over the room " + place;
        // The floor under the sweep: its highest and lowest points.
        float near = Float.MAX_VALUE, far = -Float.MAX_VALUE;
        for (float column = left + HALF; column < right; column += CHECK_STEP) {
            float surface = surfaceAt(floors, column, lowest + HEIGHT);
            if (surface == Float.MAX_VALUE) return "needs a floor under x " + (int) column;
            near = Math.min(near, surface);
            far = Math.max(far, surface);
        }
        // Under: the oval's bottom at most near - UNDER_CLEARANCE. Over: its top at least far - OVER_TOP, with clear height.
        boolean headroom = true;
        Rectangle jump = new Rectangle(left, near - OVER_HEADROOM, right - left, OVER_HEADROOM);
        for (Rectangle blocker : blockers) if (jump.overlaps(blocker)) { headroom = false; break; }
        if (!vertical) {
            boolean under = y + HEIGHT <= near - UNDER_CLEARANCE, over = headroom && y >= far - OVER_TOP;
            return under || over ? null : "leaves no way past: pass at least " + (int) UNDER_CLEARANCE + " px above the floor, or at most "
                + (int) OVER_TOP + " px high with " + (int) OVER_HEADROOM + " px of clear height";
        }
        return opensUnder(near, highest, lowest) || headroom && opensOver(far, highest, lowest) ? null : SHUT;
    }

    /** The same for a way over open water from one bank to another, both at the height {@code way}: null when an up-and-down line {@code highest..lowest} leaves it open. */
    public static String wayProblem(float way, float highest, float lowest) { return opensUnder(way, highest, lowest) || opensOver(way, highest, lowest) ? null : SHUT; }

    private static boolean opensUnder(float way, float highest, float lowest) { return openLongEnough(highest, Math.min(lowest, way - UNDER_CLEARANCE - HEIGHT), highest, lowest); }
    private static boolean opensOver(float way, float highest, float lowest) { return openLongEnough(Math.max(highest, way - OVER_TOP), lowest, highest, lowest); }

    /**
     * Whether the box's top spends long enough in each cycle in {@code from..to} of its travel {@code highest..lowest}:
     * all of the travel is always enough; a part of it is flown twice a cycle.
     */
    private static boolean openLongEnough(float from, float to, float highest, float lowest) {
        if (from > to) return false;
        return from <= highest && to >= lowest || 2 * (to - from) / SPEED >= MIN_OPEN_SECONDS;
    }

    /** The highest surface at {@code x} no higher than {@code from}, or {@link Float#MAX_VALUE} over open air. */
    private static float surfaceAt(List<Rectangle> floors, float x, float from) {
        float surface = Float.MAX_VALUE;
        for (Rectangle f : floors) if (x >= f.x && x <= f.x + f.width && f.y >= from && f.y < surface) surface = f.y;
        return surface;
    }
}
