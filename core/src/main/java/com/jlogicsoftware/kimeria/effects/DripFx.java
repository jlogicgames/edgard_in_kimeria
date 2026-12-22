package com.jlogicsoftware.kimeria.effects;

/**
 * The dripping stalactite's effects (#1166, D313): the splash where its drop ends, hit or miss (D93), the pieces when a weapon cuts
 * the drop and the steam when fire takes it. The growth, the groove, the drop and the stain are authored sprites. One per
 * {@code Level}. The colours are the drop's own (the danger family, #236) and the smoke's pale and grey. World Y grows downward.
 */
public final class DripFx extends TwoPoolFx {
    /** Two stalactites reload for 2 s, so at most a splash of each and a cut are alive together; a full pool only drops the oldest. */
    public static final int SOFT_CAPACITY = 24, HARD_CAPACITY = 48;
    private static final long HARD_SEED_MIX = 0x6A09E667F3BCC909L;
    private static final float[][] DROPS = {{1f, .420f, .341f}, {.604f, .227f, .110f}, {1f, .816f, .541f}};

    private static final int HISS = 4;
    private static final float SPREAD_DEGREES = 70, FLOOR_INSET = 1;
    private static final Pieces SPATTER = new Pieces(12, 5, 14, .2f, .32f, 1, 2.5f, DROPS), CUT = new Pieces(6, 5, 14, .2f, .32f, 1, 2.5f, DROPS);

    public DripFx(long seed) { super(SOFT_CAPACITY, HARD_CAPACITY, seed, HARD_SEED_MIX); }

    /** The drop ends at ({@code x}, {@code y}): it spatters up and out, with a hiss of vapour. */
    public void splash(float x, float y) {
        fan(SPATTER, SPREAD_DEGREES, x, y - FLOOR_INSET);
        steamUp(HISS, x, y - FLOOR_INSET);
    }

    /** A weapon cuts the drop at ({@code x}, {@code y}): it flies apart. */
    public void cut(float x, float y) { apart(CUT, x, y); }

    /** Fire takes the drop: steam, and its pieces. */
    public void steam(float x, float y) {
        steamUp(HISS, x, y);
        cut(x, y);
    }
}
