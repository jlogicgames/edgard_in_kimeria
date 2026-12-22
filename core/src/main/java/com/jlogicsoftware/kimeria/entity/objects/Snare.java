package com.jlogicsoftware.kimeria.entity.objects;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The snare (#956, D251), a VISIBLE touch trap that never kills by itself: a young tree bent in a bow, a taut pale cord from its tip
 * and a cord loop lying on the floor. A hero who stands in the loop (grounded, alive) is whipped up by the tree: in
 * {@value #LIFT_SECONDS} s he rises to hang under the loop's x with his feet {@value #HANG_FEET} px over the floor, his upright 14x28 body
 * kept, harmless in itself and exposed to everything else that flies, falls or stings there. He cannot walk, jump, climb, throw or use
 * a mechanism; he turns and swings the sword (the one exception to D10's grounded sword), and the moment the blade goes live the cord is
 * cut and he falls. Left alone, the cord frays in its last {@value #FRAY_SECONDS} s and lets him down after {@value #HANG_SECONDS} s; no
 * assist changes that. A jump clears the loop; a thrown stone or torch that reaches it springs the tree empty; a fireball and monsters
 * do nothing. Once sprung it stays up until the room is rebuilt.
 *
 * <p>The hold itself (the lift, the pose, the swing and the cut) is {@code Player}'s; this class is the trap's picture and its clock:
 * {@link #heldSeconds()} counts from the catch and ticks in {@link #update(float)} only, so pause stops it. World Y grows downward: the
 * loop's bottom is the floor line. {@code bend} is the side the tree stands on; a right bend draws the same frames mirrored.
 */
public class Snare extends Entity {
    public enum Phase { SET, HELD, SPRUNG }
    /** Why a hanging hero came down: the blade went live, the cord frayed through, or something else ended it (death, victory, a new room). */
    public enum Release { CUT, FRAYED, ENDED }

    /** The loop on the floor: this wide, this tall, its bottom on the floor line. The object's box. */
    public static final float WIDTH = 24f, HEIGHT = 6f;
    /** The hero's feet hang this far over the floor (his hit box spans floor - 92 to floor - 64). */
    public static final float HANG_FEET = 64f;
    public static final float LIFT_SECONDS = 0.2f, HANG_SECONDS = 3f, FRAY_SECONDS = 0.5f;
    /** The hanging hero swings this far to each side, one full swing in this long. A picture only: his box stays under the loop. */
    public static final float SWAY_PX = 2f, SWAY_SECONDS = 1.4f;
    /** Free height over the loop (solid blocks; a one-way platform is none), checked at load. */
    public static final float HEADROOM = 96f;
    public static final float SIZE_TOLERANCE = 0.5f;
    public static final String BEND_LEFT = "left", BEND_RIGHT = "right";
    /** The map properties a snare reads; any other key fails the load. */
    public static final Set<String> PROPERTIES = Set.of("bend");

    /** The pictures: the rest frame is 40x48 with the loop in columns 8 to 31; the tree frames are 24x120 and keep the sprung tree's root at column 3. */
    public static final float REST_WIDTH = 40f, REST_HEIGHT = 48f, PAD = 8f, TREE_WIDTH = 24f, TREE_HEIGHT = 120f;
    /** The cord-and-ring sprites: the ring round his chest 12x6, the cut or empty stub 12x22, the cord's 1-row tile 6 wide. */
    public static final float RING_WIDTH = 12f, RING_HEIGHT = 6f, STUB_WIDTH = 12f, STUB_HEIGHT = 22f, CORD_WIDTH = 6f;
    /** How high over the floor the tree's tip is in each picture (the cord starts there): at rest bent, whipping, sprung. Pinned to the grids by {@code SnareArtTest}. */
    public static final float TIP_REST = 34f, TIP_WHIP = 72f, TIP_UP = 114f;
    /** The tree shows the whipping frame for this long after the catch or the spring, then the sprung one. */
    public static final float WHIP_SECONDS = 0.1f;
    /** From the hero's body top down to the top of the ring round his chest. */
    public static final float RING_DROP = 6f;
    /** The tree's root stands this far outside the loop's near edge, and its picture reaches {@link #PAD} px outside the loop. */
    public static final float ROOT_FROM = 7f, ROOT_TO = 2f;
    /** The fray: a fibre every this many px down the cord. */
    private static final float FRAY_STEP = 5f;
    private static final int FRAMES_REST = 0, WHIP = 0, UP = 1, CORD = 0, FIBRE = 1, STUB_LOOP = 0, STUB_CUT = 1;
    private static final float TWO = 2f;

    private final boolean bendLeft;
    private final float floor;
    private final TextureRegion rest, whip, up, ring, stubLoop, stubCut, cord, fibre;
    private final Rectangle scratch = new Rectangle(), heroScratch = new Rectangle();
    private Player player;
    private Phase phase = Phase.SET;
    private float clock, heldClock;
    private boolean wasHeld, frayAnnounced;
    private Runnable onWhip = () -> { }, onCut = () -> { }, onFray = () -> { };

    public Snare(Assets assets, float x, float y, boolean bendLeft) {
        super(x, y, WIDTH, HEIGHT);
        this.bendLeft = bendLeft;
        this.floor = y + HEIGHT;
        rest = SpriteSheets.TRAP_SNARE.frame(assets, FRAMES_REST, 0);
        whip = SpriteSheets.TRAP_SNARE_TREE.frame(assets, WHIP, 0);
        up = SpriteSheets.TRAP_SNARE_TREE.frame(assets, UP, 0);
        ring = SpriteSheets.TRAP_SNARE_RING.frame(assets);
        stubLoop = SpriteSheets.TRAP_SNARE_STUB.frame(assets, STUB_LOOP, 0);
        stubCut = SpriteSheets.TRAP_SNARE_STUB.frame(assets, STUB_CUT, 0);
        cord = SpriteSheets.TRAP_SNARE_CORD.frame(assets, CORD, 0);
        fibre = SpriteSheets.TRAP_SNARE_CORD.frame(assets, FIBRE, 0);
        facingRight = !bendLeft;
    }

    /** Reads and checks the map object strictly (the {@code bend} property, the size); the floor and the room are {@link #problem}. */
    public static Snare fromMap(Assets assets, TiledObject o, String label) {
        for (String key : o.properties.keySet())
            if (!PROPERTIES.contains(key)) throw new IllegalArgumentException("Snare " + label + ": unknown property '" + key + "' (a snare reads " + new TreeSet<>(PROPERTIES) + ")");
        String bend = o.properties.get("bend");
        if (bend == null || !(BEND_LEFT.equals(bend) || BEND_RIGHT.equals(bend)))
            throw new IllegalArgumentException("Snare " + label + ": property bend must be '" + BEND_LEFT + "' or '" + BEND_RIGHT + "', got " + (bend == null ? "none" : "'" + bend + "'"));
        if (Math.abs(o.width - WIDTH) > SIZE_TOLERANCE || Math.abs(o.height - HEIGHT) > SIZE_TOLERANCE)
            throw new IllegalArgumentException("Snare " + label + ": must be " + (int) WIDTH + "x" + (int) HEIGHT + " (the loop)");
        return new Snare(assets, o.x, o.y, BEND_LEFT.equals(bend));
    }

    /**
     * The loop and its tree stand on a floor: solids (a block or a one-way platform, never quicksand) whose tops lie on the loop's bottom edge
     * within {@link #SIZE_TOLERANCE} cover all of the loop's width and the root's columns (split blocks merged); no solid block (a one-way
     * platform is none) stands within {@link #HEADROOM} px over the loop; and the tree's picture lies inside the room. Null when all hold.
     */
    public static String problem(TiledObject o, boolean bendLeft, List<TiledObject> collisions, Rectangle room) {
        float floorY = o.y + HEIGHT;
        List<Rectangle> floors = FloorCover.of(collisions, true);
        if (!FloorCover.covers(floors, floorY, o.x, o.x + WIDTH)) return "needs a floor whose top is its bottom edge under all of its " + (int) WIDTH + " px";
        float rootFrom = bendLeft ? o.x - ROOT_FROM : o.x + WIDTH + ROOT_TO, rootTo = bendLeft ? o.x - ROOT_TO : o.x + WIDTH + ROOT_FROM;
        if (!FloorCover.covers(floors, floorY, rootFrom, rootTo)) return "needs a floor under the root of its tree, on the " + (bendLeft ? BEND_LEFT : BEND_RIGHT) + " (" + (int) ROOT_FROM + " px out)";
        for (TiledObject c : collisions) {
            if ("Platform".equals(c.type) || "QuickSand".equals(c.type)) continue;
            if (c.x < o.x + WIDTH && c.x + c.width > o.x && c.y < floorY - SIZE_TOLERANCE && c.y + c.height > floorY - HEADROOM)
                return "needs " + (int) HEADROOM + " px of free height over its loop (a solid block stands in it)";
        }
        float left = bendLeft ? o.x - PAD : o.x, right = bendLeft ? o.x + WIDTH : o.x + WIDTH + PAD;
        if (left < room.x || right > room.x + room.width) return "its tree must lie inside the room";
        return null;
    }

    public void setPlayer(Player player) { this.player = player; }
    public void onWhip(Runnable listener) { onWhip = listener; }
    public void onCut(Runnable listener) { onCut = listener; }
    public void onFray(Runnable listener) { onFray = listener; }

    public Phase phase() { return phase; }
    public boolean bendsLeft() { return bendLeft; }
    public float floorY() { return floor; }
    /** The loop's centre: where the hero hangs. */
    public float hangX() { return position.x + WIDTH / TWO; }
    /** Seconds since the catch (0 until then); the hold's clock, advanced by {@link #update}. */
    public float heldSeconds() { return heldClock; }
    /**
     * How far the hanging picture is drawn to the side now, whole px: a pendulum that starts when the lift ends, first away from the
     * tree's root. 0 outside a hold.
     */
    public float swayX() {
        if (phase != Phase.HELD || heldClock <= LIFT_SECONDS) return 0f;
        float swing = MathUtils.round(SWAY_PX * MathUtils.sin(MathUtils.PI2 * (heldClock - LIFT_SECONDS) / SWAY_SECONDS));
        return bendLeft ? swing : -swing;
    }
    /** True in the cord's last {@value #FRAY_SECONDS} s of a hold. */
    public boolean fraying() { return phase == Phase.HELD && heldClock >= HANG_SECONDS - FRAY_SECONDS; }

    /** The loop's box, the part that catches (and that a thrown stone springs): {@value #WIDTH} x {@value #HEIGHT} px on the floor line. */
    public Rectangle loopBoxInto(Rectangle out) { return out.set(position.x, position.y, WIDTH, HEIGHT); }

    /** The tree's picture box when sprung (the tallest it ever draws), for the camera-view test of its sounds. */
    public Rectangle extentInto(Rectangle out) {
        float left = bendLeft ? position.x - PAD : position.x;
        return out.set(left, floor - TREE_HEIGHT, WIDTH + PAD, TREE_HEIGHT);
    }

    /** A thrown stone or torch reached the loop: the tree springs up empty (kept, drops). True when this sprang it, false when it was already up. */
    public boolean springFromAfar() {
        if (phase != Phase.SET) return false;
        phase = Phase.SPRUNG;
        clock = 0f;
        onWhip.run();
        return true;
    }

    /** Called by {@code Player.hangOn}: the tree whips up with the hero in the loop. */
    public void caught() {
        phase = Phase.HELD;
        clock = heldClock = 0f;
        wasHeld = true;
        frayAnnounced = false;
        onWhip.run();
    }

    /** Called by {@code Player} when the hero is let go: the tree stays up, harmless. A cut or a fray makes the cord's sound; the end of a death or a room makes none. */
    public void freed(Release why) {
        phase = Phase.SPRUNG;
        if (why != Release.ENDED) onCut.run();
    }

    /** Whether the hero is in the loop this frame and may be caught: grounded, alive, free ({@code Player.canBeSnared}). */
    private boolean heroInLoop() {
        return player != null && player.canBeSnared() && loopBoxInto(scratch).overlaps(player.hitboxBoundsInto(heroScratch));
    }

    @Override
    public void update(float dt) {
        switch (phase) {
            case SET -> { if (heroInLoop()) player.hangOn(this); }
            case HELD -> {
                clock += dt;
                heldClock += dt;
                if (!frayAnnounced && heldClock >= HANG_SECONDS - FRAY_SECONDS) { frayAnnounced = true; onFray.run(); }
            }
            case SPRUNG -> clock += dt;
        }
    }

    // ---- drawing ----

    /** The tip's height over the floor in the picture drawn now. */
    public float tipHeight() {
        if (phase == Phase.SET) return TIP_REST;
        return clock < WHIP_SECONDS ? TIP_WHIP : TIP_UP;
    }

    /** The cord's top: the picture's tip, world Y. */
    public float tipY() { return floor - tipHeight(); }

    private void drawMirrored(Batch batch, TextureRegion region, float width, float height) {
        float left = bendLeft ? position.x - PAD : position.x + WIDTH + PAD;
        batch.draw(region, left, floor - height, bendLeft ? width : -width, height);
    }

    @Override
    public void render(Batch batch) {
        if (phase == Phase.SET) { drawMirrored(batch, rest, REST_WIDTH, REST_HEIGHT); return; }
        drawMirrored(batch, clock < WHIP_SECONDS ? whip : up, TREE_WIDTH, TREE_HEIGHT);
        if (phase == Phase.SPRUNG && clock >= WHIP_SECONDS) {
            // The tip's empty cord hangs from it: a loop after a stone, the cut end after a hero.
            float tipX = hangX();
            batch.draw(wasHeld ? stubCut : stubLoop, tipX - STUB_WIDTH / TWO, tipY() + 1f, STUB_WIDTH, STUB_HEIGHT);
        }
    }

    /**
     * Drawn by {@code Player} before the hanging hero, so it runs up behind his head: the cord from
     * the tree's tip at {@code tipX} down to the ring ({@code ringTopY}, the ring's top), fraying in its last half second. Its lower end
     * follows the swing ({@link #swayX()}), in whole-pixel steps.
     */
    public void renderCord(Batch batch, float tipX, float ringTopY) {
        float top = tipY() + 1f, length = ringTopY - top, left = tipX - CORD_WIDTH / TWO, sway = swayX();
        if (length <= 0f) return;
        if (sway == 0f) batch.draw(cord, left, top, CORD_WIDTH, length);
        else for (float y = top; y < ringTopY; y += 1f)
            batch.draw(cord, left + MathUtils.round(sway * (y - top) / length), y, CORD_WIDTH, Math.min(1f, ringTopY - y));
        if (fraying()) for (float y = top + FRAY_STEP; y < ringTopY - 1f; y += FRAY_STEP)
            batch.draw(fibre, left + MathUtils.round(sway * (y - top) / length), y, CORD_WIDTH, 1f);
    }

    /** Drawn by {@code Player} over the hanging hero: the ring round his chest, its top {@code ringTopY}. */
    public void renderRing(Batch batch, float centreX, float ringTopY) {
        batch.draw(ring, centreX - RING_WIDTH / TWO, ringTopY, RING_WIDTH, RING_HEIGHT);
    }
}
