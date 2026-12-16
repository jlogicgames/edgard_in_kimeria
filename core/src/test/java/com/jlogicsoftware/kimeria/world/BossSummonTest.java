package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessPreferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.enemy.BossArena;
import com.jlogicsoftware.kimeria.entity.enemy.BossSummon;
import com.jlogicsoftware.kimeria.entity.enemy.FlyingBeetle;
import com.jlogicsoftware.kimeria.entity.items.Fireball;
import com.jlogicsoftware.kimeria.entity.items.Carryable;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The forest boss's beetle summon (#713, D175; docs/BOSS.md, "Beetle summon") in the shipped arena: which special it is, the
 * wind-up, the arrival, the hover and the dive, the safe answers, every weapon, and what happens on a death or the boss's
 * defeat. World Y grows downward: higher up is a smaller Y.
 */
class BossSummonTest {
    private static final float BOSS_ROOM_X = RoomEdge.x("forest-4", "forest-boss");
    private static final float STEP = HeadlessLevelHarness.STEP;
    private static final float FLOOR = 304;
    private static final float HERO_CENTRE = HeroBody.CENTRE, HERO_FEET = 48;
    private static final float BOSS_CENTRE = 37;
    /** The boss far right and the hero in open floor between two platforms: nothing is over his head there. */
    private static final float BOSS_X = BOSS_ROOM_X + 370, OPEN_X = BOSS_ROOM_X + 250;
    /** The lower left platform at rest (x 224-256 of the room's map, top 240). */
    private static final float SHELTER_X = BOSS_ROOM_X + 144;

    @TempDir Path directory;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();
    private Level level;
    private Boss boss;

    @BeforeEach void setUp() {
        harness.setUp();
        harness.playSounds = true;
        harness.invulnerable = true;
    }
    @AfterEach void tearDown() { harness.restoreGlobals(); }

    private void fight(float bossX, float heroX) {
        level = harness.room("forest-4", "forest-boss");
        frames(40);
        boss = level.boss();
        place(boss.getX() + BOSS_CENTRE - 100, FLOOR);
        frames(1);
        assertEquals(Boss.State.WALK, boss.getState());
        boss.position.x = bossX - BOSS_CENTRE;
        place(heroX, FLOOR);
    }

    private void place(float heroX, float feet) {
        level.player.position.set(heroX - HERO_CENTRE, feet - HERO_FEET);
        level.player.velocity.setZero();
        level.player.setOnGround(true);
    }

    private void field(String name, float value) {
        try {
            var field = Boss.class.getDeclaredField(name);
            field.setAccessible(true);
            if (field.getType() == int.class) field.setInt(boss, (int) value);
            else field.setFloat(boss, value);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private void fieldFalse(String name) {
        try {
            var field = Boss.class.getDeclaredField(name);
            field.setAccessible(true);
            field.setBoolean(boss, false);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) { level.update(STEP); harness.pressed.clear(); }
    }

    private static int seconds(float s) { return Math.round(s / STEP); }
    private BossSummon summon() { return boss.summon(); }
    private FlyingBeetle beetle(int i) { return summon().beetle(i); }

    /** A special ready with {@code placeSpecials} chosen by place since the last summon, one frame on. */
    private Boss.State ready(int placeSpecials) {
        field("placeSinceSummon", placeSpecials);
        field("specialClock", Boss.SPECIAL_COOLDOWN);
        frames(1);
        return boss.getState();
    }

    /** The summon called and its three beetles out, the boss held far to the right and walking nowhere near. */
    private void summoned(float heroX) {
        fight(BOSS_X, heroX);
        assertEquals(Boss.State.SUMMON, ready(2));
        frames(seconds(TrapWarnings.BOSS_SUMMON_WARNING_SECONDS) + 2);
        assertTrue(summon().anyAlive());
    }

    private int committedNow() {
        int count = 0;
        for (int i = 0; i < BossSummon.BEETLES; i++)
            if (beetle(i).isLiveSummon() && beetle(i).isCommitted()) count++;
        return count;
    }

    /** Runs until a beetle winds up, the hero held on {@code heroX}; returns it. */
    private FlyingBeetle firstCommit(float heroX) {
        for (int frame = 0; frame < seconds(8); frame++) {
            place(heroX, FLOOR);
            frames(1);
            for (int i = 0; i < BossSummon.BEETLES; i++)
                if (beetle(i).isLiveSummon() && beetle(i).isCommitted()) return beetle(i);
        }
        return null;
    }

    private void holdBoss() {
        boss.position.x = BOSS_X - BOSS_CENTRE;
        boss.velocity.setZero();
    }

    @Test void everyThirdReadySpecialIsTheSummonWhereverTheHeroStands() {
        fight(BOSS_ROOM_X + 320, BOSS_ROOM_X + 200);
        assertEquals(Boss.State.ROOTS, ready(0));
        frames(seconds(4));
        back(BOSS_ROOM_X + 320, BOSS_ROOM_X + 200);
        assertEquals(Boss.State.ROOTS, ready(1));
        frames(seconds(4));
        back(BOSS_ROOM_X + 320, BOSS_ROOM_X + 280); // near: place would choose the blow
        assertEquals(Boss.State.SUMMON, ready(2));
        assertEquals(2, boss.placeSpecials(), "the summon is not one chosen by place");
    }

    @Test void theThirdSpecialOfARunningFightIsTheSummon() {
        fight(BOSS_ROOM_X + 320, BOSS_ROOM_X + 200);
        StringBuilder order = new StringBuilder();
        Boss.State last = null;
        for (int frame = 0; frame < seconds(20) && order.indexOf("SUMMON") < 0; frame++) {
            field("liftClock", 0);
            boss.position.x = BOSS_ROOM_X + 320 - BOSS_CENTRE;
            place(BOSS_ROOM_X + 210, FLOOR);
            frames(1);
            Boss.State now = boss.getState();
            if (now != last && boss.isSpecial()) order.append(now).append(' ');
            last = now;
        }
        assertEquals("ROOTS ROOTS SUMMON ", order.toString());
    }

    @Test void aDueLiftGoesFirstAndTheSummonStaysDue() {
        fight(BOSS_ROOM_X + 320, BOSS_ROOM_X + 200);
        field("liftClock", Boss.LIFT_COOLDOWN);
        assertEquals(Boss.State.LIFT, ready(2));
        frames(seconds(2));
        place(BOSS_ROOM_X + 200, FLOOR);
        assertEquals(Boss.State.SUMMON, ready(placeSinceSummon()), "still due, with the platforms up");
    }

    /** The boss walking again at {@code bossX}, the hero on the floor at {@code heroX}. */
    private void back(float bossX, float heroX) {
        setState(Boss.State.WALK);
        boss.position.x = bossX - BOSS_CENTRE;
        place(heroX, FLOOR);
    }

    private int placeSinceSummon() {
        try {
            var field = Boss.class.getDeclaredField("placeSinceSummon");
            field.setAccessible(true);
            return field.getInt(boss);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    @Test void theWindUpCallsGathersAndThenThreeComeOutAtTheirPlaces() {
        fight(BOSS_X, OPEN_X);
        assertEquals(Boss.State.SUMMON, ready(2));
        assertTrue(boss.isSpecial() && boss.isPoised());
        assertTrue(harness.sounds.contains("boss_summon_call"));
        frames(seconds(TrapWarnings.BOSS_SUMMON_WARNING_SECONDS) - 3);
        assertFalse(summon().anyAlive(), "nothing is out during the wind-up");
        assertTrue(level.fx.beetle.hard().count() > 0, "specks gather at the places");
        frames(5);
        assertEquals(Boss.State.RECOVERY, boss.getState());
        BossArena arena = boss.attacks().arena();
        for (int i = 0; i < BossSummon.BEETLES; i++) {
            assertTrue(beetle(i).isLiveSummon());
            assertEquals(FlyingBeetle.State.ARRIVE, beetle(i).state());
            assertEquals(arena.entryCentreX(i), beetle(i).centreX(), 8);
            assertTrue(level.objects.indexOf(beetle(i)) < level.objects.indexOf(boss), "met before the boss");
        }
        assertEquals(1, harness.sounds.stream().filter("boss_summon_arrive"::equals).count(), "one sound a summon");
    }

    @Test void theAssistDoublesTheWindUp() {
        harness.game().trapWarnings().toggle(new Settings(new HeadlessPreferences(
            new FileHandle(directory.resolve("prefs.xml").toFile()))));
        fight(BOSS_X, OPEN_X);
        assertEquals(Boss.State.SUMMON, ready(2));
        frames(seconds(2 * TrapWarnings.BOSS_SUMMON_WARNING_SECONDS) - 3);
        assertFalse(summon().anyAlive());
        frames(5);
        assertTrue(summon().anyAlive());
    }

    @Test void oneHitLandsInTheWindUpAndALethalOneCancelsTheSummon() {
        fight(BOSS_X, OPEN_X);
        assertEquals(Boss.State.SUMMON, ready(2));
        boss.collidedWithActor(true);
        assertEquals(Boss.State.SUMMON, boss.getState(), "poised");
        assertEquals(Boss.MAX_ENERGY - 1, boss.energy());
        field("energy", 1);
        fieldFalse("poiseSpent");
        boss.collidedWithActor(true);
        assertTrue(boss.isDefeated());
        frames(seconds(1));
        assertFalse(summon().anyAlive());
    }

    @Test void theyHoverOverTheHeroOutOfTheStandingSwordsReach() {
        summoned(OPEN_X);
        for (int frame = 0; frame < seconds(1.2f); frame++) {
            place(OPEN_X, FLOOR);
            holdBoss();
            frames(1);
            for (int i = 0; i < BossSummon.BEETLES; i++)
                if (beetle(i).state() == FlyingBeetle.State.CHASE)
                    assertTrue(beetle(i).floorY() <= FLOOR - 46, "over the sword: " + beetle(i).floorY());
        }
        assertTrue(harness.sounds.contains("flying_beetle_notice"));
    }

    @Test void aBeetleDivesOnAStandingHeroAndKillsHim() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        for (int frame = 0; frame < seconds(8) && level.player.canFight(); frame++) {
            place(OPEN_X, FLOOR);
            holdBoss();
            frames(1);
        }
        assertFalse(level.player.canFight());
        assertTrue(boss.isAbandoned());
        assertTrue(harness.sounds.contains("flying_beetle_dive"));
    }

    @Test void aHeroWhoRunsFromTheLineOrStandsUnderAPlatformIsNotCaught() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        FlyingBeetle diver = firstCommit(OPEN_X);
        assertNotNull(diver);
        // 47 px past the end of the line: the blast is 40 px to a side and the hero's body 7.
        place(diver.targetX() - 48, FLOOR);
        for (int frame = 0; frame < seconds(.7f); frame++) { holdBoss(); frames(1); }
        assertTrue(level.player.canFight(), "47 px past the end of the line is out of the blast");
        for (int frame = 0; frame < seconds(5); frame++) {
            place(SHELTER_X, FLOOR);
            holdBoss();
            frames(1);
            assertEquals(0, committedNow(), "no dive at a hero under a platform");
        }
        assertTrue(level.player.canFight());
    }

    @Test void onlyOneDivesAtATimeAndASecondPassesBetweenThem() {
        summoned(OPEN_X);
        int dives = 0, sinceBurst = Integer.MAX_VALUE / 2;
        boolean was = false;
        for (int frame = 0; frame < seconds(14) && summon().anyAlive(); frame++) {
            place(OPEN_X, FLOOR);
            holdBoss();
            frames(1);
            int now = committedNow();
            assertTrue(now <= 1, "two at once");
            if (now == 1 && !was) {
                dives++;
                assertTrue(sinceBurst >= seconds(BossSummon.QUIET_SECONDS) - 1, "too soon after a burst: " + sinceBurst);
            }
            sinceBurst = now == 1 ? 0 : sinceBurst + 1;
            was = now == 1;
        }
        assertEquals(3, dives);
        assertFalse(summon().anyAlive(), "every one ends itself by diving: nothing has to be killed");
    }

    @Test void noSpecialStartsAndTheClockStandsWhileOneLives() {
        summoned(SHELTER_X);
        field("liftClock", Boss.LIFT_COOLDOWN);
        for (int frame = 0; frame < seconds(8); frame++) {
            place(SHELTER_X, FLOOR);
            holdBoss();
            frames(1);
            assertFalse(boss.isSpecial());
        }
        assertFalse(boss.specialReady());
        for (int i = 0; i < BossSummon.BEETLES; i++) beetle(i).collidedWithActor(true);
        field("liftClock", 0);
        int waited = 0;
        while (!boss.isSpecial() && waited < seconds(6)) {
            place(SHELTER_X, FLOOR);
            holdBoss();
            frames(1);
            waited++;
        }
        assertEquals(seconds(Boss.SPECIAL_COOLDOWN), waited, 3, "3 s from zero once all are gone");
    }

    @Test void theBossStandsAndStartsNoSweepWhileOneDives() {
        summoned(OPEN_X);
        assertNotNull(firstCommit(OPEN_X));
        while (committedNow() == 1) {
            place(boss.getX() + BOSS_CENTRE - 30, FLOOR);
            float before = boss.getX();
            frames(1);
            if (committedNow() == 0) break;
            assertNotEquals(Boss.State.NORMAL, boss.getState());
            assertEquals(before, boss.getX(), .01f);
        }
    }

    @Test void noneCommitsWhileTheBossSwings() {
        summoned(OPEN_X);
        for (int frame = 0; frame < seconds(6); frame++) {
            holdBoss();
            field("elapsed", 0);
            setState(Boss.State.WARNING);
            place(OPEN_X, FLOOR);
            frames(1);
            assertEquals(0, committedNow());
        }
    }

    private void setState(Boss.State state) {
        try {
            var change = Boss.class.getDeclaredMethod("change", Boss.State.class);
            change.setAccessible(true);
            change.invoke(boss, state);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    @Test void noneDivesWhereItsBurstWouldReachTheEntrance() {
        harness.invulnerable = false;
        fight(BOSS_X, OPEN_X);
        assertEquals(Boss.State.SUMMON, ready(2));
        frames(seconds(TrapWarnings.BOSS_SUMMON_WARNING_SECONDS) + 2);
        float refuge = boss.attacks().arena().entranceRight() - 10;
        for (int frame = 0; frame < seconds(8); frame++) {
            place(refuge, FLOOR);
            holdBoss();
            frames(1);
            assertEquals(0, committedNow());
        }
        assertTrue(level.player.canFight());
    }

    @Test void theSwordBurstsOneAndASwingThatAlsoReachesTheBossLeavesItUntouched() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        frames(seconds(1));
        FlyingBeetle target = beetle(0);
        Rectangle body = boss.hitboxBounds();
        target.position.set(body.x - 20, FLOOR - 40);
        place(body.x - 14, FLOOR);
        level.player.facingRight = true;
        harness.pressed.add(Input.Keys.K);
        harness.held.add(Input.Keys.K);
        int energy = boss.energy();
        for (int frame = 0; frame < seconds(.45f) && level.player.canFight(); frame++) {
            target.position.set(body.x - 20, FLOOR - 40);
            holdBoss();
            frames(1);
        }
        assertFalse(level.player.canFight(), "the burst catches the hero");
        assertTrue(target.isRemoved());
        assertEquals(energy, boss.energy());
    }

    @Test void aFireballThatReachesOneAndTheBossIsSpentOnTheBeetleWhichLeavesItsBody() {
        summoned(OPEN_X);
        FlyingBeetle target = beetle(1);
        Rectangle body = boss.hitboxBounds();
        target.position.set(body.x - 20, body.y);
        int energy = boss.energy();
        Fireball ball = harness.fireball(level,
            body.x - 12, body.y + 18, true);
        ball.update(STEP);
        assertTrue(ball.isRemoved());
        assertEquals(energy, boss.energy());
        assertEquals(FlyingBeetle.State.DEAD, target.state());
        assertFalse(target.isLiveSummon());
    }

    /** Drops the hero on a beetle's back, six px over it. */
    private void dropOnto(FlyingBeetle target) {
        Rectangle body = target.hitboxBounds();
        level.player.position.set(body.x + body.width / 2 - HERO_CENTRE, body.y - HERO_FEET - 6);
        level.player.velocity.setZero();
        level.player.setOnGround(false);
    }

    @Test void aStompBurstsOneThatHasNotCommittedAndCatchesTheHero() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        frames(seconds(1));
        FlyingBeetle target = beetle(0);
        assertFalse(target.isCommitted());
        harness.sounds.clear();
        dropOnto(target);
        for (int frame = 0; frame < seconds(1) && !target.isRemoved(); frame++) { holdBoss(); frames(1); }
        assertTrue(target.isRemoved());
        assertFalse(target.isRemains(), "a burst leaves nothing");
        assertTrue(harness.sounds.contains("beetle_pop"));
        assertFalse(level.player.canFight(), "landing on it is melee too");
    }

    @Test void aStompOnACommittedOneBouncesTheHeroOff() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        FlyingBeetle diver = firstCommit(OPEN_X);
        assertNotNull(diver);
        dropOnto(diver);
        for (int frame = 0; frame < seconds(.5f) && level.player.velocity.y >= 0; frame++) { holdBoss(); frames(1); }
        assertTrue(level.player.velocity.y < 0, "bounced");
        assertTrue(diver.isCommitted());
        assertTrue(diver.isLiveSummon());
        assertTrue(level.player.canFight());
    }

    @Test void aThrownTorchKillsOneQuietlyHoveringOrCommittedAndItLeavesItsBody() {
        for (boolean committed : new boolean[]{false, true}) {
            summoned(OPEN_X);
            frames(seconds(1));
            FlyingBeetle target = committed ? firstCommit(OPEN_X) : beetle(0);
            assertNotNull(target);
            assertEquals(committed, target.isCommitted());
            Rectangle body = target.hitboxBounds();
            Carryable torch = harness.carryable(level, 9001, Carryable.Kind.TORCH, body.x, body.y);
            level.objects.add(torch);
            harness.sounds.clear();
            torch.release(body.x - 2, body.y + 2, true, true);
            holdBoss();
            frames(1);
            assertEquals(FlyingBeetle.State.DEAD, target.state(), "committed " + committed);
            assertFalse(target.isLiveSummon());
            assertFalse(harness.sounds.contains("beetle_pop"), "no burst");
            for (int frame = 0; frame < seconds(1.5f); frame++) { place(SHELTER_X, FLOOR); holdBoss(); frames(1); }
            assertTrue(target.isRemains(), "its body stays (D101), committed " + committed);
        }
    }

    @Test void aBodyStillLyingCrumblesAtTheNextSummonAndTheBeetleComesOutAgain() {
        summoned(SHELTER_X);
        for (int i = 0; i < BossSummon.BEETLES; i++) beetle(i).collidedWithActor(true);
        for (int frame = 0; frame < seconds(1.5f); frame++) { place(SHELTER_X, FLOOR); holdBoss(); frames(1); }
        for (int i = 0; i < BossSummon.BEETLES; i++) assertTrue(beetle(i).isRemains(), "bodies lie");
        harness.sounds.clear();
        field("liftClock", 0);
        assertEquals(Boss.State.SUMMON, ready(2));
        frames(seconds(TrapWarnings.BOSS_SUMMON_WARNING_SECONDS) + 2);
        assertTrue(harness.sounds.contains("remains_crumble"));
        for (int i = 0; i < BossSummon.BEETLES; i++) {
            assertTrue(beetle(i).isLiveSummon());
            FlyingBeetle one = beetle(i);
            assertEquals(1, level.objects.stream().filter(o -> o == one).count());
        }
    }

    @Test void afterTheHerosDeathADiveFinishesHarmlessAndTheOthersCommitNoMore() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        FlyingBeetle diver = firstCommit(OPEN_X);
        assertNotNull(diver);
        level.player.collidedWithActor(false);
        for (int frame = 0; frame < seconds(1); frame++) frames(1);
        assertTrue(diver.isRemoved(), "the dive under way finishes and is seen");
        assertTrue(harness.sounds.contains("beetle_pop"));
        assertEquals(0, committedNow());
    }

    @Test void theBossesDefeatDropsTheLiveOnesWithoutABurstAndBodiesStay() {
        harness.invulnerable = false;
        summoned(OPEN_X);
        beetle(0).collidedWithActor(true);
        frames(seconds(1));
        harness.sounds.clear();
        field("energy", 1);
        boss.collidedWithActor(true);
        frames(2);
        assertTrue(boss.isDefeated());
        assertFalse(summon().anyAlive());
        assertTrue(beetle(0).isRemains(), "a lying body stays");
        assertTrue(beetle(1).isRemoved() && beetle(2).isRemoved());
        assertFalse(harness.sounds.contains("beetle_pop"));
        assertTrue(level.player.canLeaveRoom());
    }

    @Test void aRetryStartsWithNoBeetles() {
        summoned(OPEN_X);
        fight(BOSS_X, OPEN_X);
        assertFalse(summon().anyAlive());
        assertEquals(0, level.objects.stream().filter(o -> o instanceof FlyingBeetle).count());
        assertEquals(0, placeSinceSummon());
    }

    @Test void aBeetleNeverAppearsOnTheHero() {
        fight(BOSS_X, OPEN_X);
        assertEquals(Boss.State.SUMMON, ready(2));
        Rectangle place = boss.attacks().arena().entryBoundsInto(1, new Rectangle());
        for (int frame = 0; frame < seconds(1); frame++) {
            this.place(place.x + 11, place.y + place.height + 8);
            holdBoss();
            frames(1);
        }
        assertFalse(summon().anyAlive(), "it waits while the hero is in a place");
        place(OPEN_X, FLOOR);
        frames(2);
        assertTrue(summon().anyAlive());
    }

    @Test void theShippedPlacesAreCheckedAtLoad() {
        fight(BOSS_X, OPEN_X);
        BossArena arena = boss.attacks().arena();
        Rectangle room = level.ground.bounds(), place = new Rectangle();
        for (int i = 0; i < BossSummon.BEETLES; i++) {
            arena.entryBoundsInto(i, place);
            assertTrue(room.contains(place));
            assertTrue(place.y + place.height <= 176, "above the platforms at their highest");
        }
        assertNull(arena.entryProblem(room, List.of(), List.of()));
        arena.entryBoundsInto(1, place);
        assertNotNull(arena.entryProblem(room, List.of(new Rectangle(place)), List.of()));
        assertNotNull(arena.entryProblem(room, List.of(), List.of(new Rectangle(place.x, place.y - 8, 32, 8))));
        arena.seenFrom(place.y);
        assertTrue(arena.entryBoundsInto(1, place).y > place.height + 88, "the places drop under a lower view");
    }
}
