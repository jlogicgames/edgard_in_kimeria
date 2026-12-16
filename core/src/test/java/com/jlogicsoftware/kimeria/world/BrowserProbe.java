package com.jlogicsoftware.kimeria.world;

import com.jlogicsoftware.kimeria.entity.objects.Bramble;
import com.jlogicsoftware.kimeria.entity.objects.EmberFissure;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.HangingHive;
import com.jlogicsoftware.kimeria.entity.objects.Puffball;
import com.jlogicsoftware.kimeria.testsupport.BrowserFloats;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.badlogic.gdx.math.Vector2;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What {@link BrowserArithmeticTest} runs twice, once as it is and once inside {@link BrowserFloats}. The two copies are different classes, so
 * they speak only through strings: {@link #SUM} and {@link #LIMITS} are questions, anything else is the name of a level.
 */
public final class BrowserProbe implements Function<String, List<String>> {
    static final String SUM = "sum", LIMITS = "limits";
    private static final int HUNDREDTHS = 100, STEP = 5, FIRST = 10, LAST = 300, HALF_PIXELS = 400;
    /** What a map's period must cover beside the jet, cloud or curtain (0.8 s of warning, 0.8 s of calm) and beside a bramble's hold (with 0.25 s and 0.5 s of growing and sinking). */
    private static final int CLOCK_REST = 160, BRAMBLE_REST = 235;
    private static final float HEIGHT = 96f, WIDTH = 64f;
    private static final int GRAVITY = 900, MIN_FLIGHT_HUNDREDTHS = 30;

    @Override public List<String> apply(String question) {
        return switch (question) {
            case SUM -> List.of(String.valueOf(seconds(120) + seconds(80) + seconds(80) <= seconds(280)));
            case LIMITS -> limits();
            default -> rooms(question);
        };
    }

    /** Loads the level, which checks every room, and builds each room, the side rooms too: the names of the rooms built. */
    private static List<String> rooms(String map) {
        HeadlessLevelHarness harness = new HeadlessLevelHarness();
        harness.setUp();
        try {
            Level level = harness.roomOf(map, 0);
            List<String> built = new ArrayList<>();
            for (int i = 0; i < level.roomCount(); i++) {
                level.reloadAt(level.roomName(i), new Vector2(level.roomLayout.rooms.get(i).entrance()));
                built.add(level.currentRoomName());
            }
            return built;
        } finally {
            harness.restoreGlobals();
        }
    }

    /** A time as a map gives it: the text of a number with two decimals. */
    private static float seconds(int hundredths) { return Float.parseFloat(hundredths / HUNDREDTHS + "." + hundredths / 10 % 10 + hundredths % 10); }

    /** Every clocked trap at its exact shortest period, which must pass, and 0.01 s under it, which must not: the wrong answers. */
    private static List<String> limits() {
        List<String> wrong = new ArrayList<>();
        for (int part = FIRST; part <= LAST; part += STEP) {
            float own = seconds(part);
            int clock = part + CLOCK_REST, bramble = part + BRAMBLE_REST;
            for (int under = 0; under <= 1; under++) {
                boolean pass = under == 0;
                float period = seconds(clock - under);
                if (own >= EmberFissure.MIN_JET_SECONDS && own <= EmberFissure.MAX_JET_SECONDS) {
                    judge(wrong, "fissure, jet " + own + ", period " + period, EmberFissure.validate(period, 0f, own, HEIGHT), pass);
                    judge(wrong, "bramble, hold " + own, Bramble.validate(WIDTH, Bramble.HEIGHT, seconds(bramble - under), own), pass);
                }
                judge(wrong, "puffball, cloud " + own + ", period " + period, Puffball.validate(period, own, 0f), pass);
                for (int tenths = 2; tenths <= 12; tenths++) // the band's depth in tenths of a second of fall
                    judge(wrong, "hive, curtain " + own + ", fall " + tenths / 10f, HangingHive.validate(seconds(clock + tenths * 10 - under), own, 0f, HangingHive.FALL_SPEED * tenths / 10), pass);
            }
        }
        for (int half = 1; half <= HALF_PIXELS; half++) // flight = sqrt(2 * drop / 900) against 0.3 s, asked in whole numbers: half pixels * 100^2 against 900 * 30^2
            judge(wrong, "drop of " + half / 2f, FallingTrapLayout.tooShort(FallingTrap.flightSeconds(half / 2f)) ? "too short" : null,
                half * HUNDREDTHS * HUNDREDTHS >= GRAVITY * MIN_FLIGHT_HUNDREDTHS * MIN_FLIGHT_HUNDREDTHS);
        return wrong;
    }

    private static void judge(List<String> wrong, String what, String problem, boolean pass) {
        if ((problem == null) != pass) wrong.add(what + ": " + (problem == null ? "passes" : problem));
    }
}
