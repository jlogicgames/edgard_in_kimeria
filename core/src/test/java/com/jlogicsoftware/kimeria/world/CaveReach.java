package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * How high the hero's head can come over every px column of a cave (#1103): from each place he can stand on and get to in it (the floor, every ledge and rock step, a
 * platform along its whole travel) with a full jump up, and with a running jump off either end. Whether he has a reason to be there does not matter, nor does
 * a wall or a ledge in his way: what lies higher than this he never meets. World Y grows downward: the highest place is the smallest y.
 */
final class CaveReach {
    /** The running jump, one entry a frame: px the body has gone sideways and px its feet stand over the take-off (negative: under it). */
    record Arc(float[] along, float[] over) {}

    /** Where the solid ceiling of a cave ends. */
    private static final float CEILING = 48;

    /** How far under a monster's top the hero's feet may start the frame and still stomp it (Enemy's STOMP_TOLERANCE). */
    private static final float STOMP_TOLERANCE = 2;

    /**
     * Frames of an open jump that are played (by the last he falls at his top speed), and the frames it is drawn on after them: deeper than the tallest cave is high.
     * A jump with its walls left in ends where he lands and is drawn on for fewer.
     */
    private static final int FRAMES_FOLLOWED = 70, FRAMES_ON = 90, FRAMES_ON_WALLED = 60;

    /** The smallest y the top of the body reaches over each px column of the room. */
    private final float[] top;
    /** The solid blocks of the cave in room px: a bounce stops at the first one over it. */
    private final List<Rectangle> solids;

    private CaveReach(float[] top, List<Rectangle> solids) { this.top = top; this.solids = solids; }

    /** {@code level} stands in the cave and is played for a round of its platforms; {@code arc} from {@link #measure}. */
    static CaveReach of(Level level, HeadlessLevelHarness h, Arc arc) {
        Rectangle room = level.ground.bounds();
        List<Rectangle> stands = new ArrayList<>(), solids = new ArrayList<>();
        for (CollisionBlock b : level.ground.collisionBlocks) if (!b.isPlatform()) solids.add(new Rectangle(b.getX() - room.x, b.getY() - room.y, b.getWidth(), b.getHeight()));
        for (CollisionBlock b : level.ground.collisionBlocks) if (b.getY() > room.y) stands.add(new Rectangle(b.getX() - room.x, b.getY() - room.y, b.getWidth(), b.getHeight()));
        stands.removeIf(s -> s.height > 200);   // the side walls reach up into the ceiling: nobody stands on them
        for (Escalator e : level.ground.escalators) stands.add(travel(level, h, e, room));
        for (var p : level.ground.fallingPlatforms) stands.add(new Rectangle(p.position.x - room.x, p.position.y - room.y, p.size.x, p.size.y));
        float[] top = new float[(int) room.width];
        Arrays.fill(top, room.height);
        Rectangle body = new Rectangle(level.player.hitboxBounds()).setPosition(level.player.hitboxBounds().x - room.x, level.player.hitboxBounds().y - room.y), first = null;
        for (Rectangle s : stands) if (s.x < body.x + body.width && s.x + s.width > body.x && s.y >= body.y + body.height - 2 && (first == null || s.y < first.y)) first = s;
        List<Rectangle> climbed = new ArrayList<>(List.of(first));
        stands.remove(first);
        for (int i = 0; i < climbed.size(); i++) {   // from every place he can be on, to every place a jump from it comes up to
            lift(top, climbed.get(i), arc, room.height);
            for (var left = stands.iterator(); left.hasNext();) {
                Rectangle s = left.next();
                if (head(top, s.x - HeroBody.W, s.x + s.width + HeroBody.W) + HeroBody.H > s.y) continue;
                climbed.add(s);
                left.remove();
            }
        }
        return new CaveReach(top, solids);
    }

    private static void lift(float[] top, Rectangle s, Arc arc, float floor) {
        for (int x = 0; x < top.length; x++) {
            float beside = Math.max(s.x - x - 1, x - s.x - s.width), head = floor;
            for (int f = 0; f < arc.along.length; f++) if (beside <= 0 || arc.along[f] + HeroBody.W >= beside) head = Math.min(head, s.y - HeroBody.H - arc.over[f]);
            top[x] = Math.min(top[x], head);
        }
    }

    /** The place a moving platform's top takes up in a whole round. */
    private static Rectangle travel(Level level, HeadlessLevelHarness h, Escalator e, Rectangle room) {
        Rectangle all = new Rectangle(e.position.x, e.position.y, e.size.x, e.size.y);
        h.held.clear();
        h.pressed.clear();
        for (int f = 0; f < 480; f++) {
            level.update(HeadlessLevelHarness.STEP);
            all.merge(new Rectangle(e.position.x, e.position.y, e.size.x, e.size.y));
        }
        return all.setPosition(all.x - room.x, all.y - room.y);
    }

    /**
     * One real running jump to the right off the highest ledge with air for a full jump over it, of the cave {@code level} stands in, down to its floor, with nothing
     * left in it to meet but its walls and steps: a wall near the ledge cuts the way he goes sideways short. The wolf dens' tests take this one.
     */
    static Arc measure(Level level, HeadlessLevelHarness h) { return measure(level, h, false); }

    /**
     * The same jump with no wall or step either, so that no cave's shape cuts the way he goes sideways short (#1103): followed until he falls at his top speed, and
     * from there in a straight line.
     */
    static Arc measureOpen(Level level, HeadlessLevelHarness h) { return measure(level, h, true); }

    private static Arc measure(Level level, HeadlessLevelHarness h, boolean open) {
        CollisionBlock ledge = null;
        for (CollisionBlock b : level.ground.collisionBlocks) if (b.isPlatform() && b.getY() - level.ground.bounds().y > CEILING + HeroBody.H + 80 && (ledge == null || b.getY() < ledge.getY())) ledge = b;
        CollisionBlock from = ledge;
        float right = from.getX() + from.getWidth();
        level.objects.clear();
        level.ground.collisionBlocks.removeIf(b -> b != from && (open || b.isPlatform()));
        level.player.position.set(from.getX() + 1 - HeroBody.LEFT, from.getY() - HeroBody.FEET);
        level.player.velocity.set(0, 0);
        List<float[]> path = new ArrayList<>();
        float startX = 0, startY = 0;
        boolean jumped = false;
        for (int f = 0; f < 600; f++) {
            Rectangle body = level.player.hitboxBounds();
            if (!jumped && f > 10 && level.player.isOnGround() && body.x > right - 6) {
                jumped = true;
                startX = body.x;
                startY = body.y;
                h.pressed.add(Input.Keys.J);
            } else h.pressed.clear();
            h.held.clear();
            h.held.add(Input.Keys.D);
            if (jumped) h.held.add(Input.Keys.J);
            level.update(HeadlessLevelHarness.STEP);
            body = level.player.hitboxBounds();
            if (jumped) path.add(new float[]{body.x - startX, startY - body.y});
            if (open ? path.size() == FRAMES_FOLLOWED : path.size() > 5 && level.player.isOnGround()) break;
        }
        if (open) assertEquals(FRAMES_FOLLOWED, path.size(), "the jump was followed");
        else path.remove(path.size() - 1);   // the frame that lands is cut short
        // deeper than the jump was followed he goes on as steeply as he came down
        float[] last = path.get(path.size() - 1), before = path.get(path.size() - 2);
        for (int k = 1, on = open ? FRAMES_ON : FRAMES_ON_WALLED; k <= on; k++) path.add(new float[]{last[0] + k * (last[0] - before[0]), last[1] + k * (last[1] - before[1])});
        float[] along = new float[path.size()], over = new float[path.size()];
        for (int i = 0; i < along.length; i++) { along[i] = path.get(i)[0]; over[i] = path.get(i)[1]; }
        return new Arc(along, over);
    }

    /**
     * The body in {@code bodies} (room px: a monster's body box in each frame of a round) whose stomp can throw any part of him into {@code box}, or null (#1103,
     * D300). He stomps one his feet can come over, as far as a jump from where he can stand takes them. The stomp throws him at his jump's launch speed, so he is
     * followed along {@code arc} from the monster's body as from a surface he jumps off ({@link #lift}): in every frame of the arc, the fall included, over every
     * px column within the way he has gone sideways by then, plus his width, of the body's edges, from his head to his feet ({@value HeroBody#H} px), cut at the
     * first solid over and under the monster's top in that column. A stomp that lifts him to another monster to stomp is not followed.
     */
    Rectangle stompThrowsOver(Rectangle box, List<Rectangle> bodies, Arc arc) {
        for (Rectangle b : bodies) {
            if (head(top, b.x - HeroBody.W, b.x + b.width + HeroBody.W) + HeroBody.H > b.y + STOMP_TOLERANCE) continue;   // his feet are never over it
            for (int x = Math.max(0, (int) box.x); x < Math.min(top.length, box.x + box.width); x++) {
                float beside = Math.max(b.x - x - 1, x - b.x - b.width), over = solidOver(x, b.y), under = solidUnder(x, b.y);
                for (int f = 0; f < arc.along.length; f++) {
                    if (beside > 0 && arc.along[f] + HeroBody.W < beside) continue;
                    float head = Math.max(b.y - arc.over[f] - HeroBody.H, over), feet = Math.min(Math.max(b.y - arc.over[f], head + HeroBody.H), under);
                    if (head < feet && head < box.y + box.height && feet > box.y) return b;
                }
            }
        }
        return null;
    }

    /** The lowest underside of a solid over px column {@code x} that lies over {@code y}, or 0, the room's top. */
    private float solidOver(int x, float y) {
        float under = 0;
        for (Rectangle b : solids) if (b.x <= x && b.x + b.width > x && b.y + b.height <= y + 0.5f) under = Math.max(under, b.y + b.height);
        return under;
    }

    /** The highest top of a solid over px column {@code x} that lies under {@code y}, or none. */
    private float solidUnder(int x, float y) {
        float over = Float.MAX_VALUE;
        for (Rectangle b : solids) if (b.x <= x && b.x + b.width > x && b.y >= y - 0.5f) over = Math.min(over, b.y);
        return over;
    }

    /** Whether {@code box} (room px) comes down to where his head can be. */
    boolean touches(Rectangle box) {
        for (int x = Math.max(0, (int) box.x); x < Math.min(top.length, box.x + box.width); x++) if (box.y + box.height > top[x]) return true;
        return false;
    }

    /** The smallest y of his head over the columns {@code from} to {@code to}, for a message. */
    float head(float from, float to) { return head(top, from, to); }

    private static float head(float[] top, float from, float to) {
        float head = Float.MAX_VALUE;
        for (int x = Math.max(0, (int) from); x < Math.min(top.length, to); x++) head = Math.min(head, top[x]);
        return head;
    }
}
