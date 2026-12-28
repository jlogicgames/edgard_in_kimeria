package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.objects.Ladder;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.entity.items.Trigger;
import com.jlogicsoftware.kimeria.testsupport.AllocationProbe;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.*;

/** The ladder and the lift are heard when they move (#1218): a lever's pull always, a lift's own turn softly, on the screen and not as a constant noise. */
class MechanismCuesTest {
    private static final float STEP = HeadlessLevelHarness.STEP, WATCHED_SECONDS = 20, FAR = 5000;
    /** D324: the least time between two turns heard in one room, written out so that a shorter gap in the game fails. */
    private static final float LEAST_GAP = 1.5f;
    private static final String LADDER = "ladder_move 1.0", LIFT = "lift_move 1.0", TURN = "lift_move 0.5";
    /** Measured 0.3 B/frame (2026-12-28): the harness's proxy packs the arguments of a call that sounds; the ceiling is the 8 B of the other isolated paths. */
    private static final double CEILING = 8;

    private final HeadlessLevelHarness h = new HeadlessLevelHarness();
    private final Rectangle view = new Rectangle();

    @BeforeEach void setUp() { h.setUp(); h.playSounds = true; h.invulnerable = true; }
    @AfterEach void tearDown() { h.restoreGlobals(); }

    /** The room with all of it in the camera's view. */
    private Level room(String map, String name) {
        Level level = h.room(map, name, () -> view);
        view.set(level.ground.bounds());
        h.loudness.clear();
        return level;
    }

    /** What the ladders and lifts have sounded since the last call. */
    private List<String> heard() {
        List<String> heard = h.loudness.stream().filter(s -> s.startsWith("ladder_move") || s.startsWith("lift_move")).toList();
        h.loudness.clear();
        return heard;
    }

    private static void run(Level level, float seconds) { for (int i = 0; i < Math.round(seconds / STEP); i++) level.update(STEP); }

    /** A pull in a frame of its own. */
    private static void pull(Level level, Trigger lever) {
        level.spawner.nextFrame();
        level.activateTrigger(lever);
    }

    @Test void theLadderSoundsAtEveryPullAndNeverByItself() {
        Level level = room("forest-0", "forest-0-ladder");
        run(level, 2);
        assertEquals(List.of(), heard());
        for (int i = 0; i < 3; i++) {
            pull(level, level.triggers.get(0));
            assertEquals(List.of(), heard(), "the light is on its way");
            run(level, 2);
            assertEquals(List.of(LADDER), heard(), "pull " + i + ": one sound for one pull");
        }
    }

    @Test void aLeverIsHeardStartingAndStoppingTheLift() {
        Level level = room("forest-0", "forest-0-lever");
        run(level, 2);
        assertEquals(List.of(), heard(), "a lift that stands is silent");
        pull(level, level.triggers.get(0));
        run(level, 1);
        assertEquals(List.of(LIFT), heard(), "the start, and not also the turn of its first frame");
        pull(level, level.triggers.get(0));
        run(level, 5);
        assertEquals(List.of(LIFT), heard(), "the stop, then silence");
    }

    @Test void aLeverThatMovesBothSoundsBoth() {
        Level level = room("forest-1", "forest-1-lever");
        pull(level, level.triggers.get(0));
        run(level, LeverMagic.WAVE_MAX_SECONDS + STEP);
        assertEquals(List.of(LADDER, LIFT), heard());
    }

    @Test void nothingSoundsWithTheSoundOff() {
        h.playSounds = false;
        Level level = room("forest-1", "forest-1-lever");
        run(level, 5);
        pull(level, level.triggers.get(0));
        run(level, 5);
        assertEquals(List.of(), h.loudness);
    }

    /** Each room and cave with a running lift: its turns sound at half volume, at least the gap apart, on the screen only. */
    @Test void everyLiftTurnsSoftlyOnTheScreenAndIsNoConstantNoise() {
        TreeSet<String> withLift = new TreeSet<>();
        for (String name : KimeriaGame.levelNames()) {
            Level level = h.roomOf(name, 0, () -> view);
            for (int room = 0; room < level.roomCount(); room++) {
                level.memory.room = room;
                level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
                if (level.ground.escalators.stream().noneMatch(e -> e.isRunning() && !(e instanceof BossLift))) continue;
                withLift.add(level.currentRoomName());
                view.set(level.ground.bounds());
                List<Float> times = turns(level);
                assertTrue(times.get(0) > .1f, level.currentRoomName() + ": no lift is heard setting off as the room begins, heard at " + times);
                assertTrue(times.size() >= 2, level.currentRoomName() + ": heard at " + times);
                for (int i = 1; i < times.size(); i++)
                    assertTrue(times.get(i) - times.get(i - 1) >= LEAST_GAP - STEP, level.currentRoomName() + ": heard at " + times);
                view.x += FAR;
                assertEquals(List.of(), turns(level), level.currentRoomName() + " off the screen");
            }
        }
        assertTrue(withLift.containsAll(List.of("forest-1-climb", "forest-combs", "forest-swing")), "rooms with a running lift: " + withLift);
    }

    /** Runs the whole level and gives the seconds at which one was heard. */
    private List<Float> turns(Level level) {
        List<Float> times = new ArrayList<>();
        h.loudness.clear();
        for (int i = 0; i < WATCHED_SECONDS / STEP; i++) {
            level.update(STEP);
            for (String sound : heard()) {
                assertEquals(TURN, sound, level.currentRoomName());
                times.add(i * STEP);
            }
        }
        return times;
    }

    @Test void everyTryOfARoomSoundsTheSame() {
        Level level = room("forest-4", "forest-combs");
        List<Float> first = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            level.resetCurrentRoom(new Player(h.assets(), h.game(), 0, 0));
            List<Float> heard = turns(level);
            if (first == null) first = heard;
            assertEquals(first, heard, "try " + attempt);
            run(level, .4f * attempt); // the next try begins at another moment of the gap
        }
    }

    @Test void theSoundOfALiftAllocatesNothingPerFrame() {
        Level level = room("forest-4", "forest-combs");
        assertEquals(2, level.ground.escalators.stream().filter(Escalator::isRunning).count());
        int[] played = new int[1];
        GameContext quiet = (GameContext) java.lang.reflect.Proxy.newProxyInstance(GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "playSounds" -> true;
                case "playSound" -> { played[0]++; yield null; }
                default -> throw new AssertionError(method.getName());
            });
        MechanismCues cues = new MechanismCues(quiet, level.fx);
        for (Escalator lift : level.ground.escalators) lift.setOnTurn(() -> cues.liftTurned(lift));
        double bytes = AllocationProbe.bytesPerFrame(i -> {
            cues.update(STEP);
            for (int e = 0; e < level.ground.escalators.size(); e++) level.ground.escalators.get(e).update(STEP);
        });
        assertTrue(played[0] > 5, "the scene must sound: " + played[0]);
        System.out.printf("ALLOCATION lift turns heard: %.1f B/frame (ceiling %.1f)%n", bytes, CEILING);
        assertTrue(bytes <= CEILING, "a lift's turn allocates " + bytes + " B/frame");
    }

    @Test void onlyALadderWithALeverAndAWayMoves() {
        assertFalse(new Ladder(h.assets(), 0, 0, 16, 32).moves());
        assertFalse(new Ladder(h.assets(), 0, 0, 16, 32, "lever", 0).moves());
        assertTrue(new Ladder(h.assets(), 0, 0, 16, 32, "lever", 16).moves());
    }
}
