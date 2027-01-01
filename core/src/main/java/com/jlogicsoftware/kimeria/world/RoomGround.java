package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.jlogicsoftware.kimeria.entity.Entity;
import com.jlogicsoftware.kimeria.entity.LethalZones;
import com.jlogicsoftware.kimeria.entity.WorldObject;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.CollisionUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * The room being played as what moves in it meets it (#977): what carries and stops a body, the room's edges and the objects a thrown thing can hit. Monsters and
 * thrown things take this and never the {@link Level}. {@link Spawner} fills it when a room starts. The questions are asked every frame and allocate nothing, but
 * for {@link #findSafeCarryablePlacement}.
 */
public final class RoomGround {
    private static final float CARRYABLE_SUPPORT_OVERLAP = 0.1f;
    private static final float CARRYABLE_SEARCH_STEP = 1f;
    /** How far above the hero's feet a block's top may sit and still be the floor under him: rounding only. */
    private static final float FLOOR_SLACK = .5f;
    /** What a floor can be made of: blocks, lifts, falling platforms. */
    private static final int FLOOR_KINDS = 3;
    /** How thick the invisible ceiling is: far more than one frame of jump travel, so nothing tunnels through. */
    private static final float CEILING_THICKNESS = 64f;

    public final List<CollisionBlock> collisionBlocks = new ArrayList<>();
    public final List<Escalator> escalators = new ArrayList<>();
    public final List<FallingPlatform> fallingPlatforms = new ArrayList<>();
    public final List<Ladder> ladders = new ArrayList<>();
    /** {@link Level#objects}, the level's own list. */
    public final List<WorldObject> objects;
    private Rectangle bounds;
    /** The lethal strip under the room ({@link RoomMap#deadline}). */
    Rectangle deadline;
    private Vector2 entrance;

    RoomGround(List<WorldObject> objects) { this.objects = objects; }

    /** The room starts: its edges are known, what stands in it is still to come. */
    void enter(RoomMap map) {
        bounds = map.room.bounds();
        deadline = map.deadline();
        entrance = map.room.entrance();
        collisionBlocks.clear(); escalators.clear(); fallingPlatforms.clear(); ladders.clear();
    }

    /** What was removed this frame is gone. */
    void sweep() {
        escalators.removeIf(WorldObject::isRemoved);
        fallingPlatforms.removeIf(WorldObject::isRemoved);
        collisionBlocks.removeIf(CollisionBlock::isRemoved);
    }

    public Rectangle bounds() { return bounds; }

    /** True when the player's body has fallen into the strip under the room. */
    public boolean touchesDeadline(Rectangle playerBounds) { return playerBounds.overlaps(deadline); }

    /**
     * Every room is closed from above (D38, #215). Walls cannot be grabbed since D121, so the slab no longer
     * stops a climb; it still closes the room from above, so no jump, thrown object or push can leave the
     * level through the top. The slab sits entirely above the room (its underside is the room's top edge), so it cuts no jump, ladder,
     * platform or hint zone inside the room. Added here rather than authored in each map so that
     * every present and future room, in every level, has it.
     */
    static CollisionBlock ceiling(Rectangle room) {
        return CollisionBlock.plain(room.x, room.y - CEILING_THICKNESS, room.width, CEILING_THICKNESS);
    }

    /** {@code Rectangle.overlaps} against an object's box, without building the rectangle. */
    private static boolean overlapsBox(Rectangle bounds, Entity box) {
        return CollisionUtils.aabb(bounds.x, bounds.y, bounds.width, bounds.height, box.getX(), box.getY(), box.getWidth(), box.getHeight());
    }

    /** Solid placement/flight check. One-way platforms only block placement, never horizontal flight. */
    public boolean blocksObject(Rectangle bounds, boolean placement) {
        if (!this.bounds.contains(bounds)) return true;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isQuickSand() || (!placement && block.isPlatform())) continue;
            if (overlapsBox(bounds, block)) return true;
        }
        for (int i = 0; i < escalators.size(); i++) if (overlapsBox(bounds, escalators.get(i))) return true;
        for (int i = 0; i < fallingPlatforms.size(); i++) if (overlapsBox(bounds, fallingPlatforms.get(i))) return true;
        return false;
    }

    /**
     * The top of the highest solid, one-way platform or moving platform at {@code x} whose top lies between {@code fromY} and
     * {@code toY} (larger is lower), or {@code NaN} when there is none: what a flying beetle (D145) dives on and falls to. No
     * allocation.
     */
    public float surfaceUnder(float x, float fromY, float toY) {
        float surface = Float.NaN;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (block.isActive() && !block.isQuickSand()) surface = higherTop(block, x, fromY, toY, surface);
        }
        for (int i = 0; i < escalators.size(); i++) surface = higherTop(escalators.get(i), x, fromY, toY, surface);
        for (int i = 0; i < fallingPlatforms.size(); i++) if (!fallingPlatforms.get(i).hasDropped()) surface = higherTop(fallingPlatforms.get(i), x, fromY, toY, surface);
        return surface;
    }

    /**
     * The floor at the line {@code floor} under a box from {@code left} to {@code right}, with all that joins it on either side, written into {@code out} as x and
     * width; false when there is none. A wall standing on the line counts, a lift or a platform under way does not. For a body that has just landed or
     * been pushed ({@code RemainsEnemy}), not for every frame; no allocation.
     */
    public boolean floorInto(float floor, float left, float right, Rectangle out) {
        boolean found = false, grown = true;
        float from = left, to = right;
        while (grown) {
            grown = false;
            for (int kind = 0; kind < FLOOR_KINDS; kind++) {
                int count = kind == 0 ? collisionBlocks.size() : kind == 1 ? escalators.size() : fallingPlatforms.size();
                for (int i = 0; i < count; i++) {
                    Entity box = kind == 0 ? collisionBlocks.get(i) : kind == 1 ? escalators.get(i) : fallingPlatforms.get(i);
                    if (!holdsAt(box, floor)) continue;
                    float boxLeft = box.getX(), boxRight = boxLeft + box.getWidth();
                    if (!found) {
                        if (boxRight <= left || boxLeft >= right) continue;
                        found = grown = true;
                        from = boxLeft;
                        to = boxRight;
                    } else if (boxLeft <= to + FLOOR_SLACK && boxRight >= from - FLOOR_SLACK || boxLeft < right && boxRight > left) {
                        if (boxLeft < from) { from = boxLeft; grown = true; }
                        if (boxRight > to) { to = boxRight; grown = true; }
                    }
                }
            }
        }
        out.set(from, floor, to - from, 0);
        return found;
    }

    private static boolean holdsAt(Entity box, float floor) {
        boolean top = Math.abs(box.getY() - floor) <= FLOOR_SLACK;
        if (box instanceof Escalator lift) return top && lift.isActive() && !lift.isRunning();
        if (box instanceof FallingPlatform platform) return top && !platform.hasDropped();
        CollisionBlock block = (CollisionBlock) box;
        return block.isActive() && (top || !block.isPlatform() && block.getY() < floor && block.getY() + block.getHeight() > floor + FLOOR_SLACK);
    }

    private static float higherTop(Entity box, float x, float fromY, float toY, float best) {
        float top = box.getY();
        if (x < box.getX() || x > box.getX() + box.getWidth() || top < fromY || top > toY) return best;
        return Float.isNaN(best) || top < best ? top : best;
    }

    /**
     * True when floor a spider could have crawled on covers {@code bounds}: an authored collision box (what the load checks of a
     * spider count as floor, {@link RoomMap#floors}), not quicksand, a ladder's top step or an object that moves (#497).
     */
    public boolean spiderFloorAt(Rectangle bounds) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isQuickSand() || !overlapsBox(bounds, block)) continue;
            if (!isLadderTop(block)) return true;
        }
        return false;
    }

    private boolean isLadderTop(CollisionBlock block) {
        for (int i = 0; i < ladders.size(); i++) if (ladders.get(i).topSupport() == block) return true;
        return false;
    }

    /** True when a solid block of the room (not a one-way platform, not quicksand) overlaps the square of half side {@code half} round (x, y): the fairy's wall clearance (#728). Index loop, no allocation. */
    boolean solidWithin(float x, float y, float half) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isPlatform() || block.isQuickSand()) continue;
            if (block.getX() < x + half && block.getX() + block.getWidth() > x - half
                && block.getY() < y + half && block.getY() + block.getHeight() > y - half) return true;
        }
        return false;
    }

    /**
     * The top of the ground at {@code x} nearest to the line {@code y}, no more than {@code reach} away and open to the air, or {@code NaN} over a pit: what the light
     * of a lever runs along (D332). A wall, a ladder's top step and quicksand are no ground. No allocation.
     */
    float turfNear(float x, float y, float reach) { return turf(x, y, reach, reach); }

    /** The first ground at {@code x} at or under the line {@code y}, or {@code NaN}: the grass under a thing in the air. */
    float turfBelow(float x, float y) { return turf(x, y, FLOOR_SLACK, Float.MAX_VALUE); }

    private float turf(float x, float y, float up, float down) {
        float best = Float.NaN;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            float top = block.getY();
            if (!carriesTurf(block, x) || top < y - up || top > y + down || Math.abs(top - y) >= Math.abs(best - y)) continue; // false while best is NaN
            if (!buried(x, top)) best = top;
        }
        return best;
    }

    private boolean carriesTurf(CollisionBlock block, float x) {
        return block.isActive() && !block.isWall() && !block.isQuickSand() && block.getY() > bounds.y && x >= block.getX() && x < block.getX() + block.getWidth()
            && !isLadderTop(block);
    }

    /** Another solid block lies on the top at ({@code x}, {@code top}). */
    private boolean buried(float x, float top) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (carriesTurf(block, x) && !block.isPlatform() && block.getY() < top && block.getY() + block.getHeight() >= top) return true;
        }
        return false;
    }

    /** Where quicksand drowns him (#1290): from the depth his feet may sink to down to its bottom; at least a line, for he sinks through a shallower pool and drowns under it. */
    void showDrowning(LethalZones.Zones out) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock pool = collisionBlocks.get(i);
            if (!pool.isActive() || !pool.isQuickSand()) continue;
            out.box(true, pool.getX(), pool.getY() + Player.QUICKSAND_DROWN_DEPTH, pool.getWidth(), Math.max(1, pool.getHeight() - Player.QUICKSAND_DROWN_DEPTH));
        }
    }

    /** The top of the highest solid block under the span {@code x} to {@code x + width} at or below {@code from} (larger Y is lower); {@code from} if there is none. */
    float floorBelow(float x, float width, float from) {
        float floor = Float.MAX_VALUE;
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (!block.isActive() || block.isPlatform() || block.isQuickSand()) continue;
            if (block.getX() >= x + width || block.getX() + block.getWidth() <= x) continue;
            if (block.getY() >= from - FLOOR_SLACK) floor = Math.min(floor, block.getY());
        }
        return floor == Float.MAX_VALUE ? from : floor;
    }

    /** Finds the nearest clear, supported location for a room-owned carryable. */
    public Rectangle findSafeCarryablePlacement(float carryableSize, Vector2 heroSize) {
        float standingY = entrance.y + heroSize.y;
        Rectangle best = null;
        float bestVerticalDistance = Float.POSITIVE_INFINITY;
        float bestHorizontalDistance = Float.POSITIVE_INFINITY;
        for (var block : collisionBlocks) {
            if (!block.isActive() || block.isQuickSand()) continue;
            Rectangle candidate = supportedCandidate(heroSize, standingY, carryableSize,
                block.getX(), block.getY(), block.getWidth());
            if (candidate != null) {
                float verticalDistance = Math.abs(candidate.y + carryableSize - standingY);
                float horizontalDistance = Math.abs(candidate.x - entrance.x);
                if (verticalDistance < bestVerticalDistance
                    || (verticalDistance == bestVerticalDistance && horizontalDistance < bestHorizontalDistance)) {
                    best = candidate;
                    bestVerticalDistance = verticalDistance;
                    bestHorizontalDistance = horizontalDistance;
                }
            }
        }
        return best;
    }

    private Rectangle supportedCandidate(Vector2 heroSize, float standingY, float carryableSize,
                                         float supportX, float supportY, float supportWidth) {
        float anchorX = entrance.x;
        float minimumX = Math.max(bounds.x, supportX + CARRYABLE_SUPPORT_OVERLAP);
        float maximumX = Math.min(bounds.x + bounds.width - carryableSize,
            supportX + supportWidth - carryableSize - CARRYABLE_SUPPORT_OVERLAP);
        minimumX = Math.max(minimumX, anchorX - heroSize.x);
        maximumX = Math.min(maximumX, anchorX + heroSize.x);
        if (minimumX > maximumX) return null;
        float candidateY = supportY - carryableSize;
        if (Math.abs(supportY - standingY) > heroSize.y) return null;
        float nearestX = Math.max(minimumX, Math.min(maximumX, anchorX));
        int steps = (int) Math.ceil((maximumX - minimumX) / CARRYABLE_SEARCH_STEP);
        for (int step = 0; step <= steps; step++) {
            float offset = step * CARRYABLE_SEARCH_STEP;
            Rectangle right = candidateAt(nearestX + offset, candidateY, carryableSize,
                minimumX, maximumX);
            if (right != null) return right;
            if (step > 0) {
                Rectangle left = candidateAt(nearestX - offset, candidateY, carryableSize,
                    minimumX, maximumX);
                if (left != null) return left;
            }
        }
        return null;
    }

    private Rectangle candidateAt(float x, float y, float carryableSize,
                                  float minimumX, float maximumX) {
        if (x < minimumX || x > maximumX) return null;
        Rectangle candidate = new Rectangle(x, y, carryableSize, carryableSize);
        if (x < bounds.x || x > bounds.x + bounds.width - carryableSize
            || !bounds.contains(candidate) || blocksObject(candidate, true) || quickSandAt(candidate) != null) return null;
        return candidate;
    }

    /** The quicksand (the Swamp's mire) that {@code box} reaches into, or null; a box that only stands beside it or on its bank reaches into none. No allocation. */
    CollisionBlock quickSandAt(Rectangle box) {
        for (int i = 0; i < collisionBlocks.size(); i++) {
            CollisionBlock block = collisionBlocks.get(i);
            if (block.isActive() && block.isQuickSand() && overlapsBox(box, block)) return block;
        }
        return null;
    }
}
