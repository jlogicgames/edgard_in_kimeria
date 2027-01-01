package com.jlogicsoftware.kimeria;

/**
 * One source of truth for timed trap warnings (D7/D11). Every trap passes its
 * base warning through {@link #duration(float)} when the warning starts, and so does a monster's lethal wind-up taken
 * from the constants here. The boss's sweep and counter warning and the RedMob's whip keep their own, never halved base
 * lengths and pass them through {@link #unhalvedDuration(float)} (D170, D171).
 * Movement, cooldowns and lethal contact without a timed warning are not scaled.
 */
public final class TrapWarnings {
    public static final float FALLING_PLATFORM_SECONDS = 0.5f;
    /** A piece of the Swamp's crust: it holds a runner, who is over it in 0.12 s, and drops one who stops. */
    public static final float CRUST_SECONDS = 0.3f;
    /** The water of a beaver's lodge (D355): from the burst of its plug, or the first bubbles of a stop, to its climb; and the whole stop at a mark. */
    public static final float FLOOD_WARNING_SECONDS = 0.8f, FLOOD_REST_SECONDS = 2f;
    /** Default warning before a trap's lethal event; reusable by new traps. */
    public static final float DEFAULT_WARNING_SECONDS = 0.4f;
    /** The forest spider's bite wind-up (D102): shorter than the default, since its target is locked and the dodge is one step. */
    public static final float BITE_WARNING_SECONDS = 0.25f;
    /** The forest boss's special attacks (#625, D157): the warning of each falling rock, of the roots and of the blow. */
    public static final float BOSS_ROCKS_WARNING_SECONDS = 0.5f, BOSS_ROOTS_WARNING_SECONDS = 0.35f, BOSS_BLOW_WARNING_SECONDS = 0.45f;
    /**
     * The forest boss's head-stomp blast (D204): its tell lasts one bounce's flight, from the third stomp on the head to the
     * hero's fall back to it (measured 0.85 s by {@code BossStompBlastTest}). The assist doubles it, and the tell then starts one
     * stomp earlier, so it is shown for two bounces.
     */
    public static final float BOSS_STOMP_BLAST_WARNING_SECONDS = 0.85f;
    /** The forest boss's platform lift (#699, D174): the treant rears up this long before the platforms start to rise. */
    public static final float BOSS_LIFT_WARNING_SECONDS = 0.6f;
    /** The forest boss's beetle summon (#713, D175): the treant calls this long before the beetles come out. */
    public static final float BOSS_SUMMON_WARNING_SECONDS = 0.5f;
    /**
     * The forest wolf's other tells (D158): reading a jump, gathering a jump bite, coiling away from a swing. The assist turns
     * those moves off instead of lengthening them; the coil before a leap on its route is movement, never scaled.
     */
    public static final float WOLF_READ_SECONDS = 0.25f, WOLF_POUNCE_SECONDS = 0.25f, WOLF_FLINCH_SECONDS = 0.1f, WOLF_LEAP_SECONDS = 0.3f;
    /** The assist doubles the warnings above: their defaults were halved, so with it they last as long as before (D170). */
    private static final float ASSIST_MULTIPLIER = 2f;
    /** The assist's multiplier for the three enemy wind-ups D170 left at their full base lengths (D171). */
    private static final float UNHALVED_ASSIST_MULTIPLIER = 1.5f;
    private boolean longer = Settings.DEFAULT_LONGER_TRAP_WARNINGS;

    public void load(Settings settings) {
        longer = settings.get(Settings.LONGER_TRAP_WARNINGS);
    }

    public boolean longer() {
        return longer;
    }

    /** Toggle only this assist, persisting it alongside the other player settings. */
    public void toggle(Settings settings) {
        longer = !longer;
        settings.set(Settings.LONGER_TRAP_WARNINGS, longer);
    }

    public float duration(float baseSeconds) {
        return baseSeconds * (longer ? ASSIST_MULTIPLIER : 1f);
    }

    /** A wind-up D170 did not halve (the RedMob's whip, the boss's sweep and counter warning, D171), as it lasts now. */
    public float unhalvedDuration(float baseSeconds) {
        return baseSeconds * (longer ? UNHALVED_ASSIST_MULTIPLIER : 1f);
    }

    /** The longest the assist can make a warning, for authoring checks that must hold with it on. */
    public static float longestDuration(float baseSeconds) {
        return baseSeconds * ASSIST_MULTIPLIER;
    }
}
