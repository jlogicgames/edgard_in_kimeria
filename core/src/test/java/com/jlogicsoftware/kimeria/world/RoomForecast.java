package com.jlogicsoftware.kimeria.world;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Foretells how long the author plays from the start to the end (#1013), from the lines of {@link RoomDifficulty#sweepOne}. A room costs the seconds of the try that
 * gets through and the tries lost before it, {@code 1 / share - 1} of them, each as long as a lost try lasts in the measure and {@link #RESTART} more; a cave lets
 * him out after {@link SideRoomReturn#DEATHS} deaths. What the measure does not play is {@link #FIXED}.
 *
 * <p>The one free number is the hero's imprecision. It was set so that the game of 2026-12-17 ({@code 55fabfee}) gives the author's own run on it, 50:52; it stays
 * {@link #JITTER} while rooms are rebuilt, or the forecast of two builds cannot be compared. Set it anew only after the author has played again.
 */
final class RoomForecast {
    /** Frames either way by which the hero misses each of his moments. */
    static final double JITTER = 21.6;
    /** Seconds from the blow to the next try: the thread draws taut (0.45 s) and the fade (0.5 s). */
    static final double RESTART = .95;
    /** Minutes assumed, not measured: tutorial 1.2, boss 2.0, about 100 room changes 1.7, the book's texts, menus and the healer 2.9. */
    static final double FIXED = 7.8;
    /** No room is taken to let fewer than this through: the measure is too short to tell less. */
    private static final double FLOOR = .02;

    /** A measured room or cave: the seconds of its undisturbed route from the entrance, the wait for the best moment counted, and, for each of {@link RoomDifficulty#SWEEP}, share (0 to 1), seconds of the way out, seconds of a lost try. */
    record Room(String name, int level, boolean cave, double perfect, double[][] at) {
        double[] with(double jitter) {
            int[] js = RoomDifficulty.SWEEP;
            int i = 0;
            while (i < js.length - 2 && jitter > js[i + 1]) i++;
            double t = Math.min(1, (jitter - js[i]) / (js[i + 1] - js[i]));
            double[] a = at[i], b = at[i + 1];
            return new double[] {a[0] + (b[0] - a[0]) * t, between(a[1], b[1], t), between(a[2], b[2], t)};
        }

        /** Seconds are 0 where no try ended that way. */
        private static double between(double a, double b, double t) { return a == 0 ? b : b == 0 ? a : a + (b - a) * t; }

        double lostTries(double jitter) {
            double share = Math.max(FLOOR, with(jitter)[0]), miss = 1 - share;
            return miss * (cave ? 1 - Math.pow(miss, SideRoomReturn.DEATHS) : 1) / share;
        }

        double minutes(double jitter) {
            double[] v = with(jitter);
            return (v[1] + lostTries(jitter) * (v[2] + RESTART)) / 60;
        }
    }

    private RoomForecast() { }

    static List<Room> read(List<String> lines) throws IOException {
        Map<String, Integer> levels = new TreeMap<>();
        for (String spec : RoomDifficulty.rooms()) levels.put(spec.substring(spec.indexOf('/') + 1), spec.charAt("forest-".length()) - '0');
        List<Room> rooms = new ArrayList<>();
        for (String line : lines) {
            if (line.startsWith("room\t")) continue;
            String[] p = line.split("\t");
            boolean cave = !p[0].contains("/");
            String name = p[0].substring(p[0].indexOf('/') + 1);
            double[][] at = new double[p.length - 2][3];
            for (int i = at.length - 1; i >= 0; i--) {
                String[] v = p[i + 2].split(",");
                at[i] = new double[] {Double.parseDouble(v[0]) / 100, Double.parseDouble(v[1]), Double.parseDouble(v[2])};
                if (i + 1 < at.length) at[i][0] = Math.max(at[i][0], at[i + 1][0]); // the aim is chosen anew for each imprecision, so a steadier hand does no worse; what is left is the noise of 1000 tries
            }
            rooms.add(new Room(name, levels.get(cave ? name.replaceAll("-(cave|den)$", "") : name), cave, Double.parseDouble(p[1]), at));
        }
        return rooms;
    }

    static double total(List<Room> rooms, double jitter) { return FIXED + rooms.stream().mapToDouble(r -> r.minutes(jitter)).sum(); }

    /** The imprecision with which these rooms take {@code minutes}. */
    static double calibrate(List<Room> rooms, double minutes) {
        double low = 0, high = RoomDifficulty.SWEEP[RoomDifficulty.SWEEP.length - 1];
        for (int i = 0; i < 40; i++) { double mid = (low + high) / 2; if (total(rooms, mid) < minutes) low = mid; else high = mid; }
        return low;
    }

    /** {@code played} is the author's time on this very build in minutes, or 0: then the imprecision that explains it is added. */
    static String report(List<Room> rooms, double played) {
        StringBuilder s = new StringBuilder(String.format(Locale.ROOT, "Forecast %.1f min at +-%.1f frames (%.1f of it assumed, not measured)%n%n", total(rooms, JITTER), JITTER, FIXED));
        s.append(String.format(Locale.ROOT, "%-8s %14s %14s %14s %16s%n", "level", "rooms perfect", "rooms author", "caves perfect", "caves author"));
        for (int level = 1; level <= 4; level++) {
            double[] v = new double[4];
            for (Room r : rooms) if (r.level == level) { v[r.cave ? 2 : 0] += r.perfect / 60; v[r.cave ? 3 : 1] += r.minutes(JITTER); }
            s.append(String.format(Locale.ROOT, "forest-%d %14.1f %14.1f %14.1f %16.1f%n", level, v[0], v[1], v[2], v[3]));
        }
        s.append(String.format(Locale.ROOT, "%n%-24s %5s %9s %7s %10s %8s%n", "room", "level", "perfect s", "share %", "lost tries", "minutes"));
        for (Room r : rooms.stream().sorted(java.util.Comparator.comparingInt(Room::level).thenComparing(Room::cave).thenComparing(Room::name)).toList())
            s.append(String.format(Locale.ROOT, "%-24s %5d %9.1f %7.0f %10.1f %8.2f%n", r.name, r.level, r.perfect, 100 * r.with(JITTER)[0], r.lostTries(JITTER), r.minutes(JITTER)));
        if (played > 0) s.append(String.format(Locale.ROOT, "%n%.1f min played: +-%.1f frames%n", played, calibrate(rooms, played)));
        return s.toString();
    }
}
