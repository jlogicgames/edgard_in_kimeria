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
import com.jlogicsoftware.kimeria.tiled.TiledObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * The bramble chase (#957, D221, D252), a VISIBLE position trap: the left end of one room is a wall of thorns from its ceiling to its
 * floor. It heaves and throws short canes out and back, never past a ridge of torn earth {@value #LASH_REACH} px in front of it, for as
 * long as the hero stays on the left of the start line. When he crosses it the wall draws in, its tips turn pale and it rustles for the
 * shared warning; then it comes, {@value #SPEED} px/s, to the room's right end. Nothing stops it: it is drawn over blocks, pits,
 * platforms and monsters, passes them without effect, and no weapon or thrown thing does anything to it. Its drawn tips kill at any height.
 *
 * <p>Sequence, one way: {@code REST} -> {@code WARNING} -> {@code CHASE}, and {@code CAUGHT} once it has killed him. It moves only while
 * the hero is alive and free ({@code Player.canLeaveRoom()}; the supplier returns null otherwise), so in his death beat it stands
 * where it caught him, and a room change holds it with the rest of the world. Every room rebuild (a retry, an entry, the way back for a
 * collection, Continue, Restart Level) puts it behind its line: it keeps no state, the exception to D7 argued in D221.
 *
 * <p>The object's box is the resting wall; its right edge is the resting front. World Y grows downward. {@link #fromMap} and
 * {@link #problem} are the load checks; tools/check_tiled_links.py mirrors them.
 */
public class BrambleChase extends Entity implements LethalHazard {
    public enum Phase { REST, WARNING, CHASE, CAUGHT }

    /** What is heard: the rustle of the warning ({@code assisted} when it lasts twice as long), the creep at a share of the volume, the lash that takes him. */
    public interface Listener {
        void warned(boolean assisted);
        void crept(float volume);
        void lashed();
    }

    public static final float SPEED = 104f;
    /** The resting canes reach this far in front of the wall: the ridge of torn earth ends there. */
    public static final float LASH_REACH = 48f;
    public static final float MIN_WIDTH = 48f, MIN_START_GAP = 96f, TOLERANCE = 0.5f;
    /** The wall draws in this far in the first {@value #DRAW_IN_SECONDS} s of the warning and starts from there. */
    public static final float DRAW_IN_PX = 8f, DRAW_IN_SECONDS = 0.25f;
    /** The lethal edge stands this far behind the front and each resting cane's tip: over any 28 px of height some drawn tip stands at least there (D10). */
    public static final float TIP_INSET = 8f;
    /** The map property a bramble chase reads, the world x of the start line; any other key fails the load. */
    public static final Set<String> PROPERTIES = Set.of("start");
    /** What may not stand in its room: everything on a clock of its own (D26, the hero chooses when the chase starts). Mirrored by CHASE_CLOCKED in tools/check_tiled_links.py. */
    public static final Set<String> CLOCKED_TYPES = Set.of("HangingHive", "EmberFissure", "LanceRoot", "Bramble", "Puffball", "ThornVine", "MosquitoSwarm", "Bat",
        "Owl", "Escalator", "BossLift");

    /** The resting canes: one every {@value #LASH_PITCH} px from the ceiling, each on its own share of the cycle: out, held, back, then still. */
    public static final float LASH_TOP = 14f, LASH_PITCH = 44f, LASH_CYCLE = 1.7f, LASH_OUT = 0.12f, LASH_HELD = 0.24f, LASH_BACK = 0.6f;
    private static final float LASH_SHARE = 0.41f, LASH_STOP_SECONDS = 0.15f;
    private static final float[] LASH_FULL = {48f, 30f, 44f, 24f, 48f, 36f};
    /** The rows of the cane's frame that its picture fills, from the frame's top. */
    private static final float LASH_BAND_TOP = 4f, LASH_BAND_BOTTOM = 15f;

    /** The creep is heard from farther away than it is seen: the nearer it is, the louder and the more often (four steps). */
    public static final float[] CREEP_GAPS = {320f, 200f, 100f}, CREEP_SECONDS = {0.8f, 0.6f, 0.45f, 0.35f}, CREEP_VOLUMES = {0.3f, 0.5f, 0.75f, 1f};

    // The picture. The front is a stack of canes, the tips at the front's x, in two layers, over a dark thicket that fills the room behind it.
    public static final float CANE_WIDTH = 48f, CANE_HEIGHT = 24f, ROW_PITCH = 15f, ROW_TOP = 12f, EARTH_WIDTH = 48f, EARTH_HEIGHT = 10f, EARTH_RISE = 4f;
    private static final float BACK_DROP = 7f, BACK_SETBACK = 5f, INNER_PITCH_X = 40f, INNER_PITCH_Y = 18f, INNER_STAGGER = 13f, INNER_DROP = 7f, FILL_SETBACK = 34f,
        INNER_SETBACK = 60f;
    private static final float SWAY_PX = 1f, SWAY_REST = 3f, SWAY_CHASE = 9f, SWAY_ROW = 2.1f, INNER_SWAY = 2f;
    /** Which of the four canes a row draws, and how its tip stands back and shifts down, so the front never reads as a comb. */
    private static final int[] KINDS = {0, 1, 2, 3, 1, 0, 2, 1, 3, 0, 2, 1};
    private static final float[] SETBACKS = {0f, 3f, 0f, 4f, 2f, 0f, 4f, 1f}, SHIFTS = {0f, 3f, -2f, 2f, 4f, -3f, 1f, -1f};
    private static final int FRONT_STRIDE = 1, BACK_STRIDE = 7, INNER_STRIDE = 3, INNER_ROW_STRIDE = 5, STAGGERS = 3;
    private static final int CANES = 4, FILL = 4, LASH = 8, STEM = 9;

    // Torn leaves across the front and earth at its foot while it comes (KIND_GRIT, the project's pooled particles).
    public static final int SPECK_CAPACITY = 64;
    private static final float SPECK_SECONDS = 0.06f, SPECK_LIFE = 0.55f, SPECK_PX = 2f, SPECK_FLIGHT = 30f, SPECK_LIFT = 18f, SPECK_FALL = 26f;
    private static final float[] SPECK_R = {0.48f, 0.29f, 0.18f, 0.30f}, SPECK_G = {0.32f, 0.18f, 0.30f, 0.16f}, SPECK_B = {0.21f, 0.11f, 0.16f, 0.28f};
    private static final int EARTH_COLOURS = 2;
    private static final long SEED_MIX = 0x94D049BB133111EBL;
    private static final float HALF = 0.5f, TWO = 2f;

    private final TrapWarnings warnings;
    private final Rectangle room;
    private final float start, floorY, restFront;
    private final Supplier<Rectangle> heroBody;
    private final Listener listener;
    private final TextureRegion[] canes = new TextureRegion[CANES], pale = new TextureRegion[CANES], inner = new TextureRegion[CANES];
    private final TextureRegion fill, lash, stem, earth;
    private final KimeriaParticleSystem specks;
    private Phase phase = Phase.REST;
    private float clock, phaseTime, warningTotal, front, creepLeft, speckLeft;

    public BrambleChase(Assets assets, TiledObject o, float start, float floorY, Rectangle room, TrapWarnings warnings, Supplier<Rectangle> heroBody, Listener listener) {
        super(o.x, o.y, o.width, o.height);
        this.start = start;
        this.floorY = floorY;
        this.room = new Rectangle(room);
        this.warnings = warnings;
        this.heroBody = heroBody;
        this.listener = listener;
        restFront = front = o.x + o.width;
        for (int i = 0; i < CANES; i++) {
            canes[i] = SpriteSheets.TRAP_CHASE_CANE.frame(assets, i, 0);
            pale[i] = SpriteSheets.TRAP_CHASE_CANE.frame(assets, CANES + i, 0);
            inner[i] = SpriteSheets.TRAP_CHASE_INNER.frame(assets, i, 0);
        }
        fill = SpriteSheets.TRAP_CHASE_INNER.frame(assets, FILL, 0);
        lash = SpriteSheets.TRAP_CHASE_CANE.frame(assets, LASH, 0);
        stem = SpriteSheets.TRAP_CHASE_CANE.frame(assets, STEM, 0);
        earth = SpriteSheets.TRAP_CHASE_EARTH.frame(assets);
        specks = new KimeriaParticleSystem(SPECK_CAPACITY, SEED_MIX ^ o.id);
    }

    // ---- load checks ----

    /** Reads the {@code start} property strictly; the message is prefixed with {@code label}. */
    public static float startOf(TiledObject o, String label) {
        for (String key : o.properties.keySet())
            if (!PROPERTIES.contains(key)) throw new IllegalArgumentException("BrambleChase " + label + ": unknown property '" + key + "' (a bramble chase reads " + new TreeSet<>(PROPERTIES) + ")");
        String raw = o.properties.get("start");
        if (raw == null || raw.isBlank()) throw new IllegalArgumentException("BrambleChase " + label + ": needs the property start, the world x of its start line");
        try {
            float value = Float.parseFloat(raw.trim());
            if (Float.isFinite(value)) return value;
        } catch (NumberFormatException e) { /* reported below */ }
        throw new IllegalArgumentException("BrambleChase " + label + ": property start = '" + raw + "' is not a number");
    }

    /**
     * Where the wall, its line and the hero's entrance may stand, and what may not be in its room; null when all holds. {@code entrance} is the hero's body
     * at the room's start, {@code exit} the room's exit or null, {@code others} every spawn object of the room but this one.
     */
    public static String problem(TiledObject o, float start, Rectangle room, boolean sideRoom, Rectangle entrance, Rectangle exit, List<TiledObject> others, List<TiledObject> collisions) {
        if (sideRoom) return "may not stand in a side room";
        if (Math.abs(o.x - room.x) > TOLERANCE || Math.abs(o.y - room.y) > TOLERANCE || Math.abs(o.height - room.height) > TOLERANCE)
            return "must fill its room's left end from ceiling to floor (x " + room.x + ", y " + room.y + ", height " + room.height + ")";
        if (o.width < MIN_WIDTH) return "must be at least " + (int) MIN_WIDTH + " px wide";
        float front = o.x + o.width;
        if (start < front + MIN_START_GAP) return "its start line must stand at least " + (int) MIN_START_GAP + " px past its front (x " + front + "), not at x " + start;
        if (exit == null) return "its room needs an exit to run to";
        if (start >= exit.x) return "its start line must stand before the room exit";
        if (entrance.x < front + LASH_REACH) return "its resting canes reach the room entrance";
        if (entrance.x + entrance.width > start) return "the room entrance must stand before its start line";
        if (!Float.isFinite(tornFloor(front, entrance, collisions))) return "needs flat floor under its " + (int) LASH_REACH + " px of torn earth, at the entrance's height or lower";
        for (TiledObject other : others) {
            if (other.type.equals("BrambleChase")) return "is not the only one in its room";
            if (CLOCKED_TYPES.contains(other.type)) return "a " + other.type + " [" + other.id + "] on a clock stands in its room";
        }
        return null;
    }

    /** The highest floor under the torn earth that one level of solids covers and that is not over the entrance's feet; NaN without one. */
    public static float tornFloor(float front, Rectangle entrance, List<TiledObject> collisions) {
        float best = Float.NaN, feet = entrance.y + entrance.height;
        for (TiledObject c : collisions) {
            if ("QuickSand".equals(c.type) || c.y < feet - TOLERANCE || best <= c.y) continue;
            if (covered(collisions, c.y, front, front + LASH_REACH)) best = c.y;
        }
        return best;
    }

    private static boolean covered(List<TiledObject> collisions, float y, float from, float to) {
        List<float[]> spans = new ArrayList<>();
        for (TiledObject c : collisions) if (!"QuickSand".equals(c.type) && Math.abs(c.y - y) <= TOLERANCE) spans.add(new float[]{c.x, c.x + c.width});
        spans.sort((a, b) -> Float.compare(a[0], b[0]));
        float reached = from;
        for (float[] span : spans) if (span[0] <= reached + TOLERANCE) reached = Math.max(reached, span[1]);
        return reached >= to - TOLERANCE;
    }

    // ---- state ----

    public Phase phase() { return phase; }
    /** The world x of the drawn tips. */
    public float front() { return front; }
    /** Everything left of this kills: {@value #TIP_INSET} px behind the drawn tips. */
    public float lethalEdge() { return front - TIP_INSET; }
    public float startLine() { return start; }
    /** The floor line of its torn earth. */
    public float floorY() { return floorY; }
    public KimeriaParticleSystem specks() { return specks; }

    /** Called by {@code Level} when it has killed the hero: it stands where it caught him. */
    public void caught() {
        if (phase == Phase.CAUGHT) return;
        phase = Phase.CAUGHT;
        listener.lashed();
    }

    public int lashes() { return (int) ((size.y - LASH_TOP) / LASH_PITCH); }
    private float lashTop(int i) { return position.y + LASH_TOP + i * LASH_PITCH; }

    /** How far resting cane {@code i} stands out of the wall now, in px. */
    public float lashReach(int i) {
        if (phase != Phase.REST && phase != Phase.WARNING) return 0f;
        float t = (clock + i * LASH_SHARE) % LASH_CYCLE;
        float out = t < LASH_OUT ? t / LASH_OUT : t < LASH_HELD ? 1f : t < LASH_BACK ? (LASH_BACK - t) / (LASH_BACK - LASH_HELD) : 0f;
        if (phase == Phase.WARNING) out *= Math.max(0f, 1f - phaseTime / LASH_STOP_SECONDS);
        return out * LASH_FULL[i % LASH_FULL.length];
    }

    @Override
    public boolean lethalTo(Rectangle body) {
        if (body.x < lethalEdge()) return true; // at any height
        for (int i = 0, n = lashes(); i < n; i++) {
            float top = lashTop(i);
            if (body.x < front + lashReach(i) - TIP_INSET && body.y < top + LASH_BAND_BOTTOM && body.y + body.height > top + LASH_BAND_TOP) return true;
        }
        return false;
    }

    /** The wall comes to the room's right end: every place of the room is lethal at some moment. */
    @Override
    public boolean everLethalIn(Rectangle area) { return room.overlaps(area); }

    @Override
    public void update(float dt) {
        clock += dt;
        specks.update(dt);
        Rectangle hero = heroBody.get();
        switch (phase) {
            case REST -> {
                if (hero != null && hero.x + hero.width * HALF >= start) {
                    phase = Phase.WARNING;
                    phaseTime = 0f;
                    warningTotal = warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS);
                    listener.warned(warningTotal > TrapWarnings.DEFAULT_WARNING_SECONDS);
                }
            }
            case WARNING -> {
                phaseTime += dt;
                front = restFront - DRAW_IN_PX * Math.min(1f, phaseTime / DRAW_IN_SECONDS);
                if (phaseTime >= warningTotal) {
                    phase = Phase.CHASE;
                    front = restFront - DRAW_IN_PX + SPEED * (phaseTime - warningTotal);
                    creepLeft = 0f;
                }
            }
            case CHASE -> { if (hero != null) come(dt, hero); }
            case CAUGHT -> { }
        }
    }

    private void come(float dt, Rectangle hero) {
        float end = room.x + room.width;
        if (front >= end) return;
        front = Math.min(end, front + SPEED * dt);
        creepLeft -= dt;
        if (creepLeft <= 0f) {
            int step = creepStep(hero.x - front);
            creepLeft = CREEP_SECONDS[step];
            listener.crept(CREEP_VOLUMES[step]);
        }
        speckLeft -= dt;
        if (speckLeft <= 0f) {
            speckLeft += SPECK_SECONDS;
            shed();
        }
    }

    /** 0 for a wall farther behind him than half a screen, up to 3 for one at his heels. */
    public static int creepStep(float gap) {
        int step = 0;
        while (step < CREEP_GAPS.length && gap <= CREEP_GAPS[step]) step++;
        return step;
    }

    /** A clod thrown up from its foot and a torn leaf somewhere up its front, both ahead of the tips. */
    private void shed() {
        RandomXS128 random = specks.random();
        int c = random.nextInt(EARTH_COLOURS);
        float x = front - random.nextFloat() * CANE_WIDTH * HALF;
        specks.spawnArc(KimeriaParticleSystem.KIND_GRIT, x, floorY, x + SPECK_FLIGHT * random.nextFloat(), floorY, SPECK_LIFE, SPECK_PX, SPECK_R[c], SPECK_G[c], SPECK_B[c], SPECK_LIFT * (HALF + random.nextFloat()));
        c = EARTH_COLOURS + random.nextInt(SPECK_R.length - EARTH_COLOURS);
        float y = room.y + random.nextFloat() * (floorY - room.y);
        specks.spawn(KimeriaParticleSystem.KIND_GRIT, front - TIP_INSET, y, front + SPECK_FLIGHT * (random.nextFloat() - HALF), y + SPECK_FALL * random.nextFloat(), SPECK_LIFE, SPECK_PX, SPECK_R[c], SPECK_G[c], SPECK_B[c]);
    }

    // ---- drawing ----

    /** The torn earth, with the room's objects. The wall itself is {@link #renderWall}, drawn over everything else in the room. */
    @Override
    public void render(Batch batch) {
        batch.draw(earth, restFront, floorY - EARTH_RISE, EARTH_WIDTH, EARTH_HEIGHT);
    }

    /** The wall, only what lies in {@code view}. */
    public void renderWall(Batch batch, Rectangle view) {
        float tips = Math.round(front);
        float left = Math.max(view.x, room.x), top = Math.max(view.y, room.y), bottom = Math.min(view.y + view.height, room.y + room.height);
        if (tips + LASH_REACH < left || tips - CANE_WIDTH > view.x + view.width) return;
        drawThicket(batch, tips, left, top, bottom);
        for (int i = 0, n = lashes(); i < n; i++) {
            float reach = Math.round(lashReach(i));
            if (reach <= 0f) continue;
            batch.draw(stem, tips + reach - CANE_WIDTH - CANE_WIDTH, lashTop(i), CANE_WIDTH, CANE_HEIGHT);
            batch.draw(lash, tips + reach - CANE_WIDTH, lashTop(i), CANE_WIDTH, CANE_HEIGHT);
        }
        drawRows(batch, inner, BACK_STRIDE, BACK_DROP, BACK_SETBACK, tips, top, bottom);
        drawRows(batch, phase == Phase.WARNING ? pale : canes, FRONT_STRIDE, 0f, 0f, tips, top, bottom);
        if (specks.count() > 0) specks.render(batch, Shaders.whiteQuad());
    }

    private float swaySpeed() { return phase == Phase.CHASE ? SWAY_CHASE : SWAY_REST; }

    /** One layer of the front: a cane every {@value #ROW_PITCH} px from the ceiling down, its frame 0 to 6 px behind {@code tips} as it heaves. */
    private void drawRows(Batch batch, TextureRegion[] frames, int stride, float drop, float setback, float tips, float top, float bottom) {
        float y = room.y - ROW_TOP + drop;
        for (int r = 0; y < bottom; r++, y += ROW_PITCH) {
            float cy = y + SHIFTS[(r + stride) % SHIFTS.length];
            if (cy + CANE_HEIGHT <= top) continue;
            float sway = Math.round(SWAY_PX + SWAY_PX * MathUtils.sin(clock * swaySpeed() + r * SWAY_ROW));
            batch.draw(frames[KINDS[r * stride % KINDS.length]], tips - CANE_WIDTH - setback - SETBACKS[(r + stride) % SETBACKS.length] - sway, cy, CANE_WIDTH, CANE_HEIGHT);
        }
    }

    /** The dark inside: the opaque fill, then its dim canes, both from the front back to the room's left end. */
    private void drawThicket(Batch batch, float tips, float left, float top, float bottom) {
        float rowTop = room.y + MathUtils.floor((top - room.y) / CANE_HEIGHT) * CANE_HEIGHT;
        for (float y = rowTop; y < bottom; y += CANE_HEIGHT)
            for (float x = tips - FILL_SETBACK - CANE_WIDTH; x > left - CANE_WIDTH; x -= CANE_WIDTH) batch.draw(fill, x, y, CANE_WIDTH, CANE_HEIGHT);
        int first = Math.max(0, MathUtils.floor((top - room.y) / INNER_PITCH_Y) - 1);
        for (int r = first; room.y - ROW_TOP + r * INNER_PITCH_Y < bottom; r++) {
            float y = room.y - ROW_TOP + r * INNER_PITCH_Y, x = tips - INNER_SETBACK - (r % STAGGERS) * INNER_STAGGER;
            for (int c = 0; x > left - CANE_WIDTH; c++, x -= INNER_PITCH_X)
                batch.draw(inner[KINDS[(r * INNER_ROW_STRIDE + c * INNER_STRIDE) % KINDS.length]], x + Math.round(INNER_SWAY * MathUtils.sin(clock * TWO + r + c)), y + (c & 1) * INNER_DROP, CANE_WIDTH, CANE_HEIGHT);
        }
    }
}
