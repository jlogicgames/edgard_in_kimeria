package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The rolling trunk (#951, D221), a VISIBLE position trap (D71): a thick cut trunk seen end on, resting on a bump and held by one
 * stake on the side it will roll to. The hero's body centre crossing the trigger line (from the side of the hollow, once per
 * attempt) makes it rock against the stake; then the stake snaps and it rolls at {@value #SPEED} px/s along the floor towards the
 * line's side, hopping down steps of {@value #STEP} px, over any hollow at most {@value #MAX_HOLLOW_WIDTH} px wide, and breaks on
 * the first wall or pit.
 *
 * <p>Sequence, one way: {@code REST} -> {@code WARNING} -> {@code ROLLING} -> {@code BROKEN}.
 * <ul>
 *   <li><b>Trigger</b>: the hero's body centre has been seen on the hollow's side of the line and is now on or past it. Nothing
 *       else (stone, fireball, sword) triggers it.
 *   <li><b>Warning</b>: the shared D7 time ({@link TrapWarnings#DEFAULT_WARNING_SECONDS}, sampled once): the trunk rocks against the
 *       stake, the stake bends and creaks. It always runs to the end.
 *   <li><b>Rolling</b>: a lethal circle of {@value #LETHAL_DIAMETER} px, its centre {@value #CENTRE_ABOVE_FLOOR} px over the floor it
 *       rolls on. The floor under it is the {@link Course} read from the map at load; a hollow of at most {@value #MAX_HOLLOW_WIDTH}
 *       px that the floor comes back out of at the same height is rolled straight over (a hero standing in it, 48 px down, is
 *       {@value #SHELTER_CLEARANCE} px clear of the circle). It never kills while at rest, rocking or broken.
 *   <li><b>Broken</b>: on a wall (a step up of {@value #STEP} px or more, or any solid in its way) or at a pit lip it cracks and
 *       throws bark chips, seen and heard hit or miss (D93), and leaves nothing: harmless, nothing to stand on.
 * </ul>
 * Weapons, monsters, one-way platforms, bodies and pickups neither stop nor trigger it. Timers tick in {@link #update(float)} only,
 * so pause stops them. The hero is seen only while {@code Player.canLeaveRoom()} (the supplier returns null otherwise). A retry
 * rebuilds the object at rest. World Y grows downward: the box's bottom is the floor line. {@link #problem} is the load check;
 * tools/check_tiled_links.py mirrors it.
 */
public class RollingTrunk extends Entity implements LethalHazard {
    public enum Phase { REST, WARNING, ROLLING, BROKEN }

    /** What {@code TrapCues} does at each beat: the creak, the stake's snap, the rumble every {@link #RUMBLE_PERIOD} s, and the break. */
    public interface Listener {
        void warned(RollingTrunk trunk);
        void released(RollingTrunk trunk);
        void rumbled(RollingTrunk trunk);
        void broke(RollingTrunk trunk);
    }

    /** The Tiled object is the resting trunk's own box: the sprite's frame, its bottom on the bump's top. */
    public static final float SIZE = 48f, SIZE_TOLERANCE = 0.5f;
    public static final float LETHAL_DIAMETER = 44f, RADIUS = LETHAL_DIAMETER / 2f, CENTRE_ABOVE_FLOOR = 24f;
    public static final float SPEED = 160f;
    /** The steps it hops down and the widest hollow and deepest hollow it rolls over; shallower dips are rolled over too. */
    public static final float STEP = 16f, MAX_HOLLOW_WIDTH = 32f, HOLLOW_DEPTH = 48f, MIN_SHELTER_WIDTH = 32f;
    /** Free space between the lowest point of the circle and a hero's head standing in the hollow: 48 px down minus the 28 px body, plus the 2 px the circle's lowest point lies over the floor line. */
    public static final float SHELTER_CLEARANCE = HOLLOW_DEPTH - 28f + (CENTRE_ABOVE_FLOOR - RADIUS);
    /** The trigger line stands at least this far past the hollow, the trunk at least this far past the line (the card: 96 and 224). */
    public static final float MIN_LINE_PAST_HOLLOW = 64f, MIN_TRUNK_PAST_LINE = 160f, MAX_TRUNK_PAST_LINE = 288f;
    /** The gravity of a hop, and how far a trunk rolls on past a pit's lip, tipping, before it breaks. */
    public static final float GRAVITY = 1200f, TIP_PX = 24f;
    public static final float RUMBLE_PERIOD = 0.35f;
    /** A step of the sprite's rotation: one frame per this many px rolled (a quarter turn of its four-fold pattern takes four frames of 22.5 degrees at radius 23). */
    public static final float PX_PER_FRAME = 9f;
    public static final float ROCK_STEP_SECONDS = 0.1f, ROCK_PX = 1f, ROCK_HARD_PX = 2f;
    private static final float EPS = 0.5f;
    // Bark chips thrown up at the break (specks, KIND_GRIT) and at the stake's snap.
    public static final int BREAK_CHIPS = 14, STAKE_CHIPS = 5, PARTICLE_CAPACITY = 32;
    public static final float CHIP_LIFE = 0.5f, CHIP_RISE_PX = 22f, CHIP_SPREAD_PX = 26f, CHIP_LIFT_PX = 12f, SPECK_PX = 2f;
    private static final float[] SPECK_R = {0.290f, 0.541f, 0.753f, 0.910f, 0.612f}, SPECK_G = {0.180f, 0.353f, 0.541f, 0.784f, 0.416f},
        SPECK_B = {0.110f, 0.188f, 0.298f, 0.565f, 0.204f};
    private static final long SEED_MIX = 0x9E3779B97F4A7C15L;
    private static final float HALF = 0.5f, TWO = 2f;
    /** The worn lips drawn over the two top corners of every hollow on the roll: an 8x4 piece each, two of its columns over the hollow, 1 px under the floor line (the floor tile's top row is clear). */
    private static final float LIP_WIDTH = 8f, LIP_HEIGHT = 4f, LIP_OVER = 2f, LIP_DROP = 1f;
    /** Indices into a solid (x0, y0, x1, y1) and a hollow (lo, hi, depth). */
    private static final int X1 = 2, Y1 = 3, DEPTH = 2;
    public static final int FRAMES = 4, STAKE_WHOLE = 0, STAKE_STRAIN = 1, STAKE_SNAPPED = 2, STAKE_FRAMES = 3;
    private static final float STAKE_WIDTH = 8f, STAKE_HEIGHT = 24f;
    /** The map properties a rolling trunk reads; any other key fails the load. */
    public static final Set<String> PROPERTIES = Set.of("trigger");

    /**
     * The floor a trunk rolls on, read from the map: one level per pixel of centre travel, from the trunk's centre to where it breaks.
     * {@code level[i]} is the floor line under the centre after {@code i} px (infinite past a pit's lip); {@code last} is the
     * travel at which it breaks; a {@code hollow} is {low x, high x, depth} of a dip it rolls over.
     */
    public static final class Course {
        public final float[] level;
        public final int last, dropFrom;
        public final boolean wall, openEnded;
        public final List<float[]> hollows = new ArrayList<>();
        public final float minLevel, maxLevel;

        Course(float[] level, int last, int dropFrom, boolean wall, boolean openEnded) {
            this.level = level;
            this.last = last;
            this.dropFrom = dropFrom;
            this.wall = wall;
            this.openEnded = openEnded;
            float lo = Float.POSITIVE_INFINITY, hi = Float.NEGATIVE_INFINITY;
            for (int i = 0; i <= last; i++) if (Float.isFinite(level[i])) { lo = Math.min(lo, level[i]); hi = Math.max(hi, level[i]); }
            minLevel = lo;
            maxLevel = hi;
        }
    }

    /**
     * Rolls the trunk's centre from {@code centreX} on the floor {@code floorY} in direction {@code dir} (+1 or -1) across the
     * solids (x0, y0, x1, y1) until a wall, a pit or {@code roomEdge}; see the class comment for the rules.
     */
    public static Course course(float centreX, float floorY, int dir, List<float[]> solids, float roomEdge) {
        int max = (int) Math.max(0f, Math.ceil(dir > 0 ? roomEdge - centreX : centreX - roomEdge));
        float[] level = new float[max + 1];
        float cur = floorY;
        java.util.Arrays.fill(level, cur);
        List<float[]> hollows = new ArrayList<>();
        int i = 0, last = max, dropFrom = -1;
        boolean wall = false, open = true;
        while (i <= max) {
            float cx = centreX + dir * i;
            if (blocked(solids, cx, dir, cur)) { last = i; wall = true; open = false; level[i] = cur; break; }
            float raw = rawTop(solids, cx, cur);
            if (raw - cur <= EPS) { level[i++] = cur; continue; }
            int k = i;
            while (k <= max && rawTop(solids, centreX + dir * k, cur) - cur > EPS && k - i <= MAX_HOLLOW_WIDTH) k++;
            if (k <= max && k - i <= MAX_HOLLOW_WIDTH) {
                float depth = 0f;
                int stop = -1;
                for (int j = i; j < k; j++) {
                    depth = Math.max(depth, rawTop(solids, centreX + dir * j, cur) - cur);
                    level[j] = cur;
                    if (stop < 0 && blocked(solids, centreX + dir * j, dir, cur)) stop = j;
                }
                float a = centreX + dir * i, b = centreX + dir * k;
                hollows.add(dir > 0 ? new float[] {a, b, depth} : new float[] {b + 1f, a + 1f, depth});
                if (stop >= 0) { last = stop; wall = true; open = false; break; }
                i = k;
            } else if (raw - cur <= STEP + EPS) {
                cur = raw;
                level[i++] = cur;
            } else {
                dropFrom = i;
                last = Math.min(max, i + (int) TIP_PX);
                open = last == max && max < i + (int) TIP_PX;
                for (int j = i; j <= last; j++) level[j] = Float.POSITIVE_INFINITY;
                break;
            }
        }
        Course course = new Course(level, last, dropFrom, wall, open);
        course.hollows.addAll(hollows);
        return course;
    }

    /** True when a solid stands in the front half of the circle's box at centre {@code cx} resting on floor {@code cur}. */
    private static boolean blocked(List<float[]> solids, float cx, int dir, float cur) {
        float fx0 = dir > 0 ? cx : cx - RADIUS, fx1 = dir > 0 ? cx + RADIUS : cx;
        float top = cur - (CENTRE_ABOVE_FLOOR + RADIUS), bottom = cur - EPS;
        for (int s = 0; s < solids.size(); s++) {
            float[] r = solids.get(s);
            if (r[0] < fx1 && r[X1] > fx0 && r[1] < bottom && r[Y1] > top) return true;
        }
        return false;
    }

    /** The top of the highest solid under the point {@code x} that is not above floor {@code cur}, or infinity. */
    private static float rawTop(List<float[]> solids, float x, float cur) {
        float best = Float.POSITIVE_INFINITY;
        for (int s = 0; s < solids.size(); s++) {
            float[] r = solids.get(s);
            if (r[0] <= x && x < r[X1] && r[1] >= cur - EPS && r[1] < best) best = r[1];
        }
        return best;
    }

    /** The solids a trunk meets: every Collisions box but one-way platforms and quicksand, as (x0, y0, x1, y1). */
    public static List<float[]> solidsOf(List<TiledObject> collisions) {
        List<float[]> solids = new ArrayList<>();
        for (TiledObject c : collisions)
            if (!"Platform".equals(c.type) && !"QuickSand".equals(c.type)) solids.add(new float[] {c.x, c.y, c.x + c.width, c.y + c.height});
        return solids;
    }

    private final TrapWarnings warnings;
    private final Supplier<Rectangle> heroBody;
    private final Listener listener;
    private final int dir;
    private final float triggerX, centreX0, floor0;
    private final Course course;
    private final Rectangle swept = new Rectangle();
    private final TextureRegion[] frames = new TextureRegion[FRAMES], stakeFrames = new TextureRegion[STAKE_FRAMES];
    private final KimeriaParticleSystem specks;
    private final TextureRegion lipLeft, lipRight;
    private final float[] lipX, lipY;
    private Phase phase = Phase.REST;
    private boolean armed;
    private float phaseTime, warningTotal, travelled, bottom, fall, rumbleClock;
    private int emitted;

    public RollingTrunk(Assets assets, TrapWarnings warnings, float x, float y, float triggerX, Course course, Supplier<Rectangle> heroBody,
                        Listener listener) {
        super(x, y, SIZE, SIZE);
        this.warnings = warnings;
        this.heroBody = heroBody;
        this.listener = listener;
        this.triggerX = triggerX;
        this.course = course;
        centreX0 = x + SIZE / TWO;
        floor0 = y + SIZE;
        dir = triggerX < centreX0 ? -1 : 1;
        bottom = floor0;
        swept.set(sweptOf(centreX0, dir, course));
        for (int i = 0; i < FRAMES; i++) frames[i] = SpriteSheets.TRAP_ROLLING_TRUNK.frame(assets, i, 0);
        for (int i = 0; i < STAKE_FRAMES; i++) stakeFrames[i] = SpriteSheets.TRAP_ROLLING_TRUNK_STAKE.frame(assets, i, 0);
        lipLeft = SpriteSheets.TRAP_ROLLING_TRUNK_LIP.frame(assets, 0, 0);
        lipRight = SpriteSheets.TRAP_ROLLING_TRUNK_LIP.frame(assets, 1, 0);
        lipX = new float[course.hollows.size() * 2];
        lipY = new float[course.hollows.size()];
        for (int i = 0; i < course.hollows.size(); i++) {
            float[] h = course.hollows.get(i);
            lipX[i * 2] = h[0] - (LIP_WIDTH - LIP_OVER);
            lipX[i * 2 + 1] = h[1] - LIP_OVER;
            lipY[i] = course.level[Math.max(0, Math.min(course.last, (int) Math.abs(centreX0 - (h[0] + h[1]) / TWO)))];
        }
        specks = new KimeriaParticleSystem(PARTICLE_CAPACITY, (Float.floatToIntBits(x) * SEED_MIX) ^ Float.floatToIntBits(y));
    }

    /** Reads and checks the map object strictly; {@link #problem} is the placement check against the map. */
    public static RollingTrunk fromMap(Assets assets, TrapWarnings warnings, TiledObject o, List<TiledObject> collisions,
                                       List<TiledObject> spawn, Rectangle room, Map<String, Rectangle> standing,
                                       Supplier<Rectangle> heroBody, Listener listener, String label) {
        String problem = problem(o, collisions, spawn, room, standing);
        if (problem != null) throw new IllegalArgumentException("RollingTrunk " + label + " " + problem);
        float trigger = o.propFloat("trigger", Float.NaN);
        return new RollingTrunk(assets, warnings, o.x, o.y, trigger, planOf(o, collisions, room, trigger), heroBody, listener);
    }

    private static Course planOf(TiledObject o, List<TiledObject> collisions, Rectangle room, float trigger) {
        float cx = o.x + SIZE / TWO;
        int dir = trigger < cx ? -1 : 1;
        return course(cx, o.y + SIZE, dir, solidsOf(collisions), dir > 0 ? room.x + room.width : room.x);
    }

    /**
     * Placement rules for a {@code RollingTrunk} object; returns a message or null. The object is the trunk's own
     * {@value #SIZE}x{@value #SIZE} box and needs {@code trigger}, a number in its room, at least {@value #MIN_TRUNK_PAST_LINE} and at most
     * {@value #MAX_TRUNK_PAST_LINE} px from the trunk's centre (so the trunk is in view when the line is crossed, D71); the trunk rolls towards it. It must rest on solid floor under its whole width; the floor must run on
     * to a wall or pit inside the room, with hollows no wider than {@value #MAX_HOLLOW_WIDTH} px and no deeper than
     * {@value #HOLLOW_DEPTH} px; at least one hollow exactly {@value #MAX_HOLLOW_WIDTH} px wide and exactly
     * {@value #HOLLOW_DEPTH} px deep lies behind the line, at least {@value #MIN_LINE_PAST_HOLLOW} px from it, with the roll
     * reaching past it; no hollow lies between the line and the trunk; no moving solid stands in the swept area, and the sweep never covers a standing place (entrance, exit,
     * checkpoint).
     */
    public static String problem(TiledObject o, List<TiledObject> collisions, List<TiledObject> spawn, Rectangle room,
                                 Map<String, Rectangle> standing) {
        for (String key : o.properties.keySet())
            if (!PROPERTIES.contains(key)) return "has unknown property '" + key + "' (a rolling trunk reads " + PROPERTIES + ")";
        if (Math.abs(o.width - SIZE) > SIZE_TOLERANCE || Math.abs(o.height - SIZE) > SIZE_TOLERANCE)
            return "must be the trunk's own " + (int) SIZE + "x" + (int) SIZE + " box";
        String raw = o.prop("trigger", "");
        float trigger;
        try { trigger = Float.parseFloat(raw.trim()); } catch (NumberFormatException e) { return "needs a numeric trigger property (the x of its trigger line), has '" + raw + "'"; }
        if (!Float.isFinite(trigger)) return "needs a finite trigger line x";
        float cx = o.x + SIZE / TWO, floorY = o.y + SIZE;
        if (Math.abs(trigger - cx) > MAX_TRUNK_PAST_LINE) return "needs its trigger line at most " + (int) MAX_TRUNK_PAST_LINE + " px from its centre, so the trunk is in view when the line is crossed (the line is at " + (int) trigger + ", the centre at " + (int) cx + ")";
        if (Math.abs(trigger - cx) < MIN_TRUNK_PAST_LINE) return "needs its trigger line at least " + (int) MIN_TRUNK_PAST_LINE + " px from its centre (the line is at " + (int) trigger + ", the centre at " + (int) cx + ")";
        if (o.x < room.x || o.x + SIZE > room.x + room.width || o.y < room.y || floorY > room.y + room.height || trigger < room.x || trigger > room.x + room.width)
            return "needs the trunk and its trigger line inside its room";
        List<float[]> solids = solidsOf(collisions);
        if (!FloorCover.covers(FloorCover.of(collisions, false), floorY, o.x, o.x + SIZE))
            return "needs solid floor whose top is its bottom edge under all of its " + (int) SIZE + " px (a bump to stand on)";
        int dir = trigger < cx ? -1 : 1;
        Course course = course(cx, floorY, dir, solids, dir > 0 ? room.x + room.width : room.x);
        if (course.openEnded) return "rolls to the room's edge: the floor must end in a wall or a pit inside the room";
        boolean shelter = false;
        float breakX = cx + dir * course.last;
        for (float[] h : course.hollows) {
            float width = h[1] - h[0];
            if (dir < 0 ? h[1] > trigger : h[0] < trigger) return "has a hollow at x " + (int) h[0] + " to " + (int) h[1] + " between its trigger line and the trunk: every hollow must lie behind the line";
            if (h[DEPTH] > HOLLOW_DEPTH + EPS) return "has a hollow at x " + (int) h[0] + " to " + (int) h[1] + " deeper than " + (int) HOLLOW_DEPTH + " px (" + (Float.isInfinite(h[DEPTH]) ? "no floor" : String.valueOf((int) h[DEPTH])) + "): the hero must climb out of it";
            float gap = dir < 0 ? trigger - h[1] : h[0] - trigger;
            if (width >= MIN_SHELTER_WIDTH && Math.abs(h[DEPTH] - HOLLOW_DEPTH) <= EPS && gap >= MIN_LINE_PAST_HOLLOW && (dir < 0 ? breakX <= h[0] : breakX >= h[1]))
                shelter = true;
        }
        if (!shelter) return "needs a hollow " + (int) MAX_HOLLOW_WIDTH + " px wide and " + (int) HOLLOW_DEPTH
            + " px deep behind its trigger line (at least " + (int) MIN_LINE_PAST_HOLLOW + " px from it) that the roll passes over";
        for (TiledObject c : spawn) {
            Rectangle moving = ThornTrap.sweptBounds(c);
            if (moving != null && moving.overlaps(sweptOf(cx, dir, course))) return "has a moving solid in its roll (a platform, wall, ladder or escalator)";
        }
        Rectangle sweep = sweptOf(cx, dir, course);
        if (sweep.x < room.x || sweep.x + sweep.width > room.x + room.width) return "rolls out of its room";
        for (Map.Entry<String, Rectangle> e : standing.entrySet())
            if (e.getValue().overlaps(sweep)) return "rolls through the room " + e.getKey();
        return null;
    }

    private static Rectangle sweptOf(float cx, int dir, Course course) {
        float lo = Math.min(cx, cx + dir * course.last) - RADIUS, hi = Math.max(cx, cx + dir * course.last) + RADIUS;
        float top = course.minLevel - CENTRE_ABOVE_FLOOR - RADIUS;
        return new Rectangle(lo, top, hi - lo, course.maxLevel + STEP - top);
    }

    /** The worn lips drawn at the hollows of the roll: how many hollows, and the left of each lip piece and the floor line it sits on. */
    public int lipCount() { return lipY.length; }
    public float lipLeftX(int hollow) { return lipX[hollow * 2]; }
    public float lipRightX(int hollow) { return lipX[hollow * 2 + 1]; }
    public float lipY(int hollow) { return lipY[hollow]; }
    public Phase phase() { return phase; }
    public Course course() { return course; }
    /** +1 when the trunk rolls towards +x, -1 towards -x. */
    public int direction() { return dir; }
    public float triggerX() { return triggerX; }
    public float warningTotal() { return warningTotal; }
    public float warningRemaining() { return phase == Phase.WARNING ? Math.max(0f, warningTotal - phaseTime) : 0f; }
    public KimeriaParticleSystem specks() { return specks; }
    /** Px of centre travel since the stake snapped. */
    public float travelled() { return travelled; }
    /** The floor line under the trunk now: the resting floor, or the height a hop has reached. */
    public float bottom() { return bottom; }
    public float centreX() { return centreX0 + dir * travelled; }
    public float centreY() { return bottom - CENTRE_ABOVE_FLOOR; }
    /** Where it breaks, as a centre x. */
    public float breakCentreX() { return centreX0 + dir * course.last; }
    /** The area it can ever cover. */
    public Rectangle sweptBounds() { return new Rectangle(swept); }

    /** The sprite's box as drawn now, for the camera-view test of its sounds. */
    public Rectangle extentInto(Rectangle out) { return out.set(centreX() - SIZE / TWO, bottom - SIZE, SIZE, SIZE); }

    @Override
    public boolean lethalTo(Rectangle body) {
        if (phase != Phase.ROLLING) return false;
        float cx = centreX(), cy = centreY();
        float dx = Math.max(Math.max(body.x - cx, 0f), cx - (body.x + body.width));
        float dy = Math.max(Math.max(body.y - cy, 0f), cy - (body.y + body.height));
        return dx * dx + dy * dy < RADIUS * RADIUS;
    }

    /** The trunk, and until it stops the trunk at every {@link #SIZE} px of the way it still has to roll, to its wall or a pit's lip. */
    @Override public void lethalZones(Zones out) {
        if (phase == Phase.BROKEN) return;
        int end = course.dropFrom < 0 ? course.last : Math.max(0, course.dropFrom - 1);
        for (float at = travelled + SIZE; at < end; at += SIZE) showAt(out, false, centreX0 + dir * at, course.level[(int) at] - CENTRE_ABOVE_FLOOR);
        showAt(out, false, centreX0 + dir * end, course.level[end] - CENTRE_ABOVE_FLOOR);
        showAt(out, phase == Phase.ROLLING, centreX(), centreY());
    }

    private static void showAt(Zones out, boolean live, float cx, float cy) { out.oval(live, cx, cy, RADIUS, RADIUS, cx - RADIUS, cx + RADIUS, cy + RADIUS); }

    @Override
    public boolean everLethalIn(Rectangle area) { return swept.overlaps(area); }

    @Override
    public void update(float dt) {
        if (isRemoved()) return;
        Rectangle hero = heroBody.get();
        switch (phase) {
            case REST -> {
                if (hero == null) break;
                float side = (hero.x + hero.width / TWO - triggerX) * -dir;
                if (side < 0f) armed = true;
                else if (armed) {
                    phase = Phase.WARNING;
                    phaseTime = 0f;
                    warningTotal = warnings.duration(TrapWarnings.DEFAULT_WARNING_SECONDS);
                    listener.warned(this);
                }
            }
            case WARNING -> {
                phaseTime += dt;
                if (phaseTime >= warningTotal) {
                    phase = Phase.ROLLING;
                    phaseTime -= warningTotal;
                    rumbleClock = 0f;
                    stakeChips();
                    listener.released(this);
                    listener.rumbled(this);
                }
            }
            case ROLLING -> roll(dt);
            case BROKEN -> { }
        }
        specks.update(dt);
    }

    private void roll(float dt) {
        phaseTime += dt;
        travelled = Math.min(travelled + SPEED * dt, course.last);
        float target = course.level[Math.min((int) travelled, course.last)];
        if (target > bottom) {
            fall += GRAVITY * dt;
            bottom = Math.min(bottom + fall * dt, target);
            if (bottom >= target) fall = 0f;
        } else {
            bottom = target;
            fall = 0f;
        }
        rumbleClock += dt;
        if (rumbleClock >= RUMBLE_PERIOD) { rumbleClock -= RUMBLE_PERIOD; listener.rumbled(this); }
        if (travelled >= course.last) {
            phase = Phase.BROKEN;
            breakChips();
            listener.broke(this);
        }
    }

    /** D93: bark and pale wood thrown up from the break, falling back. */
    private void breakChips() {
        RandomXS128 random = specks.random();
        float cx = centreX(), cy = centreY();
        for (int i = 0; i < BREAK_CHIPS; i++) {
            float side = random.nextFloat() * TWO - 1f;
            chip(cx + side * RADIUS * HALF, cy + (random.nextFloat() - HALF) * RADIUS, cx + side * CHIP_SPREAD_PX,
                bottom - CHIP_RISE_PX * (HALF + random.nextFloat() * HALF) + CHIP_RISE_PX, CHIP_LIFE, CHIP_LIFT_PX + random.nextFloat() * CHIP_LIFT_PX);
        }
    }

    private void stakeChips() {
        RandomXS128 random = specks.random();
        float x = stakeLeft() + STAKE_WIDTH * HALF, y = floor0 - STAKE_HEIGHT * HALF;
        for (int i = 0; i < STAKE_CHIPS; i++) {
            float side = random.nextFloat() * TWO - 1f;
            chip(x, y, x + side * CHIP_SPREAD_PX * HALF, floor0 - TWO, CHIP_LIFE * HALF, CHIP_LIFT_PX);
        }
    }

    private void chip(float x0, float y0, float x1, float y1, float life, float lift) {
        int c = emitted++ % SPECK_R.length;
        specks.spawnArc(KimeriaParticleSystem.KIND_GRIT, x0, y0, x1, y1, life, SPECK_PX, SPECK_R[c], SPECK_G[c], SPECK_B[c], lift);
    }

    private float stakeLeft() { return dir < 0 ? centreX0 - SIZE / TWO - STAKE_WIDTH * HALF : centreX0 + SIZE / TWO - STAKE_WIDTH * HALF; }

    /** The rotation frame for the distance rolled: one every {@value #PX_PER_FRAME} px, the pattern turning the way it rolls. */
    public int trunkFrame() {
        int step = ((int) (travelled / PX_PER_FRAME)) & (FRAMES - 1);
        return dir < 0 ? step : (FRAMES - step) & (FRAMES - 1);
    }

    /** The trunk's push against its stake in the warning, in px towards the stake (0 at rest and while rolling). */
    public float rockOffset() {
        if (phase != Phase.WARNING) return 0f;
        float px = phaseTime < warningTotal * HALF ? ROCK_PX : ROCK_HARD_PX;
        return ((int) (phaseTime / ROCK_STEP_SECONDS) & 1) == 1 ? dir * px : 0f;
    }

    public int stakeFrame() {
        return switch (phase) {
            case REST -> STAKE_WHOLE;
            case WARNING -> phaseTime < warningTotal * HALF ? STAKE_WHOLE : STAKE_STRAIN;
            default -> STAKE_SNAPPED;
        };
    }

    @Override
    public void render(Batch batch) {
        for (int i = 0; i < lipY.length; i++) {
            batch.draw(lipLeft, lipX[i * 2], lipY[i] + LIP_DROP, LIP_WIDTH, LIP_HEIGHT);
            batch.draw(lipRight, lipX[i * 2 + 1], lipY[i] + LIP_DROP, LIP_WIDTH, LIP_HEIGHT);
        }
        if (phase != Phase.BROKEN) batch.draw(frames[trunkFrame()], centreX() - SIZE / TWO + rockOffset(), bottom - SIZE, SIZE, SIZE);
        TextureRegion stake = stakeFrames[stakeFrame()];
        drawTurned(batch, stake, stakeLeft(), floor0 - STAKE_HEIGHT, STAKE_WIDTH, STAKE_HEIGHT, dir >= 0, STAKE_WIDTH);
        if (specks.count() > 0) specks.render(batch, Shaders.whiteQuad());
    }
}
