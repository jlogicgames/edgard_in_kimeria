package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.entity.enemy.RedMob;
import com.jlogicsoftware.kimeria.entity.enemy.WalkingMob;
import com.jlogicsoftware.kimeria.entity.enemy.YellowMob;
import com.jlogicsoftware.kimeria.testsupport.DrawLog;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * #240, D173: a calm Forest mob walks and stands on its ground in a fixed rhythm, notices the hero for half a second in its
 * own voice, runs, stays alert for a second after losing him, and the RedMob's whip cuts all of that short. The shipped mob of
 * forest-1-mob (range room x 192-352, a solid log at room x 208-240, the room at {@link Forest1MobTest#ROOM_X}) and of forest-entry; the hero is placed by hand. Y grows
 * downward: floor top y 304.
 */
class MobWalkTest {
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float MOB_X = Forest1MobTest.ROOM_X + 256, RANGE_LEFT = Forest1MobTest.ROOM_X + 192, RANGE_RIGHT = Forest1MobTest.ROOM_X + 304, LOG_RIGHT = Forest1MobTest.ROOM_X + 240, BODY_LEFT = 6;
    /** Hero frame positions on the floor: far from every range, and short of the log inside it, where a chase reaches him (D336). */
    private static final float FAR = Forest1MobTest.ROOM_X + 32, IN_RANGE = Forest1MobTest.ROOM_X + 182, HERO_Y = 256;
    private static final int THIRTY_SECONDS = 1800;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    @TempDir Path directory;
    private Level level;
    private RedMob mob;

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; h.invulnerable = true; }
    @AfterEach void restoreGlobals() { h.restoreGlobals(); }

    private void mobRoom() {
        level = h.room("forest-1", "forest-1-mob");
        mob = level.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).findFirst().orElseThrow();
        h.sounds.clear();
    }

    private void hero(float x, float y) {
        level.player.position.set(x, y);
        level.player.velocity.setZero();
        level.player.setOnGround(true);
    }

    private void frame(float heroX) { hero(heroX, HERO_Y); level.update(STEP); }
    private int cues(String name) { return Collections.frequency(h.sounds, name); }

    private List<String> watch(int frames) {
        List<String> seen = new ArrayList<>();
        for (int f = 0; f < frames; f++) {
            frame(FAR);
            seen.add(mob.position.x + " " + mob.getState() + " " + mob.facingRight);
        }
        return seen;
    }

    @Test void aCalmMobWalksAndStandsInsideItsRangeAndNeverIntoTheLog() {
        mobRoom();
        boolean walked = false, stood = false;
        float left = mob.position.x, right = mob.position.x;
        for (int f = 0; f < THIRTY_SECONDS; f++) {
            frame(FAR);
            assertEquals(WalkingMob.Mood.CALM, mob.mood(), "the hero is far at frame " + f);
            walked |= mob.getState() == RedMob.State.WALK;
            stood |= mob.getState() == RedMob.State.IDLE;
            left = Math.min(left, mob.position.x);
            right = Math.max(right, mob.position.x);
            assertTrue(mob.isOnGround(), "never off its floor at frame " + f);
        }
        assertTrue(walked && stood, "it walks and it stands");
        assertTrue(right - left > 16, "it covers ground: " + left + " to " + right);
        assertTrue(left >= RANGE_LEFT && right <= RANGE_RIGHT, "inside its range: " + left + " to " + right);
        assertTrue(left + BODY_LEFT >= LOG_RIGHT - .01f, "the solid log turns it: " + left);
    }

    @Test void theRhythmRepeatsAfterARetryAndForAFreshLevel() {
        mobRoom();
        List<String> first = watch(THIRTY_SECONDS);
        level.resetCurrentRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
        mob = level.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).findFirst().orElseThrow();
        assertEquals(first, watch(THIRTY_SECONDS), "the same after a retry");
        mobRoom();
        assertEquals(first, watch(THIRTY_SECONDS), "and in a fresh level");
    }

    @Test void aLivingMobComesBackCalmAtItsSpawnOnARevisit() {
        mobRoom();
        for (int f = 0; f < 300; f++) frame(FAR);
        frame(IN_RANGE);
        mob.revisit(level.player);
        assertEquals(MOB_X, mob.position.x, 0f);
        assertEquals(WalkingMob.Mood.CALM, mob.mood());
        assertEquals(0, mob.beat());
        assertFalse(mob.facingRight, "facing left, as at its spawn");
    }

    @Test void eachMobHasItsOwnRhythmWithinTheCardsBounds() {
        mobRoom();
        mob.setRhythmSeed(11);
        float[] walk = new float[WalkingMob.BEATS];
        for (int i = 0; i < WalkingMob.BEATS; i++) {
            walk[i] = mob.beatWalkSeconds(i);
            assertTrue(walk[i] >= WalkingMob.WALK_MIN_SECONDS && walk[i] <= WalkingMob.WALK_MAX_SECONDS, "walk " + walk[i]);
            float stand = mob.beatStandSeconds(i);
            assertTrue(stand >= WalkingMob.STAND_MIN_SECONDS && stand <= WalkingMob.STAND_MAX_SECONDS, "stand " + stand);
        }
        mob.setRhythmSeed(16);
        boolean differs = false;
        for (int i = 0; i < WalkingMob.BEATS; i++) differs |= walk[i] != mob.beatWalkSeconds(i);
        assertTrue(differs, "another object id, another rhythm");
        mob.setRhythmSeed(11);
        for (int i = 0; i < WalkingMob.BEATS; i++) assertEquals(walk[i], mob.beatWalkSeconds(i), 0f);
    }

    @Test void theTunnelGuardNeverWalks() {
        level = h.room("forest-1", "forest-1-guard");
        RedMob guard = level.objects.stream().filter(RedMob.class::isInstance).map(RedMob.class::cast).findFirst().orElseThrow();
        float x = guard.position.x;
        assertFalse(guard.walks());
        for (int f = 0; f < THIRTY_SECONDS; f++) {
            level.update(STEP);
            assertEquals(x, guard.position.x, 0f, "frame " + f);
            assertEquals(RedMob.State.IDLE, guard.getState());
            assertFalse(guard.facingRight);
        }
    }

    @Test void theNoticeIsHalfASecondInItsOwnVoiceOnceAndTheAssistDoesNotStretchIt() {
        for (boolean assisted : new boolean[]{false, true}) {
            if (assisted) {
                Preferences preferences = new HeadlessPreferences(new FileHandle(directory.resolve("p.xml").toFile()));
                h.game().trapWarnings().toggle(new Settings(preferences));
            }
            mobRoom();
            frame(IN_RANGE);
            assertEquals(WalkingMob.Mood.NOTICING, mob.mood());
            assertEquals(RedMob.State.NOTICE, mob.getState());
            assertFalse(mob.facingRight, "it turns to the hero");
            float x = mob.position.x;
            int frames = 1;
            while (mob.mood() == WalkingMob.Mood.NOTICING && frames < 120) {
                frame(IN_RANGE);
                if (mob.mood() == WalkingMob.Mood.NOTICING) { assertEquals(x, mob.position.x, 0f, "it stands while it notices"); frames++; }
            }
            assertEquals(WalkingMob.NOTICE_SECONDS, frames * STEP, 2 * STEP, "assist " + assisted);
            assertEquals(WalkingMob.Mood.CHASING, mob.mood());
            assertEquals(RedMob.State.RUN, mob.getState());
            assertEquals(1, cues("red_mob_notice"), "one call");
        }
    }

    @Test void losingTheHeroItStaysAlertForASecondAndOnlyThenIsCalmAgain() {
        mobRoom();
        for (int f = 0; f < 60; f++) frame(IN_RANGE);
        for (int f = 0; f < 30; f++) frame(FAR);
        assertEquals(WalkingMob.Mood.ALERT, mob.mood());
        assertEquals(0, mob.velocity.x, 0f, "it stands");
        frame(IN_RANGE);
        assertEquals(WalkingMob.Mood.CHASING, mob.mood(), "back within the second: it runs at once");
        assertEquals(1, cues("red_mob_notice"), "with no new notice");
        int alert = 0;
        frame(FAR);
        while (mob.mood() == WalkingMob.Mood.ALERT && alert < 200) { frame(FAR); alert++; }
        assertEquals(WalkingMob.ALERT_SECONDS, alert * STEP, 2 * STEP);
        assertEquals(WalkingMob.Mood.CALM, mob.mood());
        frame(IN_RANGE);
        assertEquals(WalkingMob.Mood.NOTICING, mob.mood(), "forgotten: it notices anew");
        assertEquals(2, cues("red_mob_notice"));
    }

    @Test void aWalkingMobNoticesAHeroJustAheadOfItsBodyEvenOutsideItsRange() {
        mobRoom();
        Rectangle hero = level.player.hitboxBounds();
        float offset = hero.x - level.player.position.x;
        for (int f = 0; f < THIRTY_SECONDS * 2; f++) {
            Rectangle body = mob.hitboxBoundsInto(new Rectangle());
            // 12 px ahead of the body of a mob walking right, with the hero's centre past the range: only the reach can see him.
            float ahead = body.x + body.width + 12;
            if (mob.getState() == RedMob.State.WALK && mob.facingRight && ahead + hero.width / 2 > RANGE_RIGHT) {
                frame(ahead - offset);
                assertEquals(WalkingMob.Mood.NOTICING, mob.mood());
                return;
            }
            frame(FAR);
        }
        fail("the mob never walked right near the end of its range in 60 s");
    }

    @Test void theWhipCutsTheNoticeShortAndIsHeardWindingUp() {
        mobRoom();
        frame(IN_RANGE);
        assertEquals(WalkingMob.Mood.NOTICING, mob.mood());
        Rectangle whip = mob.attackBounds(), body = level.player.hitboxBoundsInto(new Rectangle());
        float x = level.player.position.x + whip.x + whip.width - body.width - body.x; // facing left: from the whip's far side
        frame(x);
        assertEquals(RedMob.State.ATTACK, mob.getState());
        assertEquals(1, cues("whip_windup"));
        assertEquals(0, cues("whip_windup_long"));
    }

    @Test void aWeaponKillsAMobWhileItWalksAndWhileItNotices() {
        mobRoom();
        for (int f = 0; f < 600 && mob.getState() != RedMob.State.WALK; f++) frame(FAR);
        assertEquals(RedMob.State.WALK, mob.getState());
        mob.collidedWithActor(true);
        assertTrue(mob.isDefeated());
        mobRoom();
        frame(IN_RANGE);
        mob.collidedWithActor(true);
        assertTrue(mob.isDefeated());
        int calls = cues("red_mob_notice");
        for (int f = 0; f < 120; f++) frame(IN_RANGE);
        assertEquals(calls, cues("red_mob_notice"), "a body calls no more");
    }

    /** Before its first frame a mob stands: a room is drawn once before it is updated. */
    @Test void aMobStandsFromTheStart() {
        RedMob red = new RedMob(h.assets(), h.game(), 0, 0, 48, 32, 0, 0);
        YellowMob yellow = new YellowMob(h.assets(), h.game(), 0, 0, 48, 32, 0, 0);
        assertEquals(RedMob.State.IDLE, red.getState());
        assertEquals(YellowMob.State.IDLE, yellow.getState());
        DrawLog log = new DrawLog();
        red.render(log);
        yellow.render(log);
        assertEquals(2, log.frame().size(), "both are drawn");
    }

    @Test void theYellowMobNoticesThenRunsInItsOwnVoice() {
        level = h.room("forest-2", "forest-entry");
        float entry = com.jlogicsoftware.kimeria.testsupport.RoomEdge.x("forest-2", "forest-entry");
        h.sounds.clear();
        YellowMob yellow = level.objects.stream().filter(YellowMob.class::isInstance).map(YellowMob.class::cast).findFirst().orElseThrow();
        frame(entry + 100);
        assertEquals(WalkingMob.Mood.NOTICING, yellow.mood());
        assertEquals(YellowMob.State.NOTICE, yellow.getState());
        for (int f = 0; f < 40; f++) frame(entry + 100);
        assertEquals(YellowMob.State.RUN, yellow.getState());
        assertEquals(1, cues("yellow_mob_notice"));
    }

    /** #1081 review: the load check asks for floor under the body's feet (x 6 to 26 of the frame, 32 px down), not under the 48 px frame. */
    @Test void aMobNeedsFloorUnderItsOwnFeetWhereItStarts() {
        List<Rectangle> floors = List.of(new Rectangle(752, 304, 128, 16), new Rectangle(928, 304, 64, 16));   // the thicket's: a pit x 880 to 928
        for (float stands : new float[]{752, 848, 873, 903, 940}) assertNull(WalkingMob.problem(stands, 272, 0, 0, floors, List.of()), "x " + stands);
        for (float falls : new float[]{726, 874, 880, 902}) assertNotNull(WalkingMob.problem(falls, 272, 0, 0, floors, List.of()), "x " + falls);
        assertNull(WalkingMob.problem(848, 272.5f, 0, 0, floors, List.of()), "half a pixel off is still its floor");
        for (float y : new float[]{256, 271, 273, 288}) assertNotNull(WalkingMob.problem(848, y, 0, 0, floors, List.of()), "y " + y + ": its feet are not on that floor");
    }

    /** D336: a mob that runs at a hero behind a solid 16 px high hops over it in one smooth arc and touches him; it does not stop there (#1253). */
    @Test void aChaseHopsOverABlockInAnArc() {
        mobRoom();
        float floor = mob.position.y, highest = floor, before = floor;
        boolean reached = false;
        for (int f = 0; f < 180 && !reached; f++) {
            frame(IN_RANGE);
            assertTrue(Math.abs(mob.position.y - before) <= 153f * STEP + .01f, "no leap in one frame, at " + f);
            before = mob.position.y;
            highest = Math.min(highest, before);
            reached = mob.isAttackActive();
        }
        assertTrue(reached, "it comes over the log and whips");
        assertTrue(floor - highest > 16 && floor - highest < 24, "a hop, just over the log: " + (floor - highest));
    }

    /** D336: a mob that lost the hero past the block or on it walks and hops back to its own floor; it is not left on the block. */
    @Test void aMobThatLostTheHeroComesHomeToItsOwnFloor() {
        homeAgain("forest-2", "forest-entry", 300, 0);   // it runs through him (the cheat is on) to the end of its range, past the block
        for (int stepBack = 30; stepBack <= 140; stepBack += 2) {   // he steps back in time: the mob stops short of the block, over it or on it
            if (stepBack <= 100) homeAgain("forest-2", "forest-entry", stepBack, 0);   // later he is hit already, only the cheat keeps him
            homeAgain("forest-1", "forest-1-mob", stepBack, 0);
        }
        homeAgain("forest-1", "forest-1-mob", 60, 5);   // he draws it on to the block, crosses to the far side and leaves: it is running off the edge
        homeAgain("forest-2", "forest-entry", 80, 2);
    }

    /** The hero stands a pixel inside the range for {@code frames}, then {@code across} frames at its far end, then he is gone: within 30 s the mob stands on its spawn's floor inside its range, and stays there. */
    private void homeAgain(String map, String room, int frames, int across) {
        level = h.room(map, room);
        WalkingMob<?> lost = mobsOf(level).get(0);
        float centre = level.player.centerX() - level.player.position.x, floor = lost.position.y;
        for (int f = 0; f < frames; f++) frame(lost.rangeLeft() + 1 - centre);
        for (int f = 0; f < across; f++) frame(lost.rangeRight() - 1 - centre);
        String from = room + " after " + frames + " frames, from " + lost.position;
        boolean goesHome = false;
        int still = 0;
        com.badlogic.gdx.math.Rectangle middle = new com.badlogic.gdx.math.Rectangle();
        for (int f = 0; f < THIRTY_SECONDS; f++) {
            boolean faced = lost.facingRight;
            frame(lost.rangeRight() + 300);
            if (goesHome && lost.velocity.y != 0) assertEquals(faced, lost.facingRight, from + ": it does not turn in the air, at " + lost.position + " in frame " + f);
            boolean away = lost.position.x < lost.rangeLeft() || Math.abs(lost.position.y - floor) > 1;
            if (f > 0 && away && lost.velocity.x == 0 && lost.velocity.y == 0) { // frame 0 is the one that loses him
                assertFalse(goesHome, from + ": it does not stop on its way, at " + lost.position);
                var body = lost.hitboxBounds();
                assertTrue(level.ground.spiderFloorAt(middle.set(body.x + body.width / 2, body.y + body.height + 1, 1, 1)),
                    from + ": it stands with its middle over the block, not in the air beside it, at " + lost.position + " in frame " + f);
            }
            still = away && lost.mood() == WalkingMob.Mood.CALM && lost.velocity.x == 0 && lost.velocity.y == 0 ? still + 1 : 0;
            assertTrue(still <= 1, from + ": calm again, it sets off for home at once, at " + lost.position + " in frame " + f);
            goesHome = away && (goesHome || lost.mood() == WalkingMob.Mood.CALM && lost.velocity.x != 0);
        }
        for (int f = 0; f < THIRTY_SECONDS; f++) {
            frame(lost.rangeRight() + 300);
            assertEquals(floor, lost.position.y, .01f, from + ": on its own floor, not at " + lost.position);
            assertTrue(lost.position.x >= lost.rangeLeft() && lost.position.x <= lost.rangeRight(), from + ": inside its range, not at " + lost.position);
        }
    }

    /** #1253: a mob that notices the hero is a threat to him: whoever stands still anywhere in the range of any mob of a level's main rooms is hit; a cave's mob is held by the load check alone. */
    @Test void everyMobReachesAHeroWhoStandsAnywhereInItsRange() throws java.io.IOException {
        h.invulnerable = false;
        int mobs = 0;
        for (String name : List.of("forest-0", "forest-1", "forest-2", "forest-3", "forest-4"))
            for (String room : roomsOf(name))
                for (int i = 0; i < mobsOf(h.room(name, room)).size(); i++) {
                    mobs++;
                    for (int px = 1; standsStill(name, room, i, px); px += 8) { /* every 8 px of the range */ }
                }
        assertTrue(mobs >= 20, "the levels hold their mobs: " + mobs);
    }

    /** The main rooms of a level in play order. */
    private List<String> roomsOf(String name) {
        List<String> rooms = new ArrayList<>();
        Level walked = h.roomOf(name, 0);
        rooms.add(walked.currentRoomName());
        while (walked.hasNextRoom()) {
            walked.enterNextRoom(new com.jlogicsoftware.kimeria.entity.player.Player(h.assets(), h.game(), 0, 0));
            rooms.add(walked.currentRoomName());
        }
        return rooms;
    }

    private static List<WalkingMob<?>> mobsOf(Level level) {
        List<WalkingMob<?>> mobs = new ArrayList<>();
        for (var o : level.objects) if (o instanceof WalkingMob<?> m) mobs.add(m);
        return mobs;
    }

    /** False past the range's end; else the hero stands {@code px} into the range, on the highest floor from the mob's head down, and is hit within 3 s. */
    private boolean standsStill(String name, String room, int index, int px) {
        level = h.room(name, room);
        WalkingMob<?> target = mobsOf(level).get(index);
        float centre = target.rangeLeft() + px, half = 7, top = Float.MAX_VALUE, head = target.hitboxBounds().y;
        if (centre > target.rangeRight()) return false;
        for (var b : level.ground.collisionBlocks)
            if (!b.isWall() && b.getX() < centre + half && b.getX() + b.getWidth() > centre - half && b.getY() >= head) top = Math.min(top, b.getY());
        level.objects.removeIf(o -> o != target && o instanceof com.jlogicsoftware.kimeria.entity.enemy.Enemy<?>);
        hero(centre - level.player.getWidth() / 2, top - level.player.getHeight());
        for (int f = 0; f < 180; f++) { level.update(STEP); if (level.player.isGotHit()) return true; }
        fail(room + ": " + target.getClass().getSimpleName() + " never reaches a hero who stands at " + centre + ", it is at " + target.position.x);
        return false;
    }
}
