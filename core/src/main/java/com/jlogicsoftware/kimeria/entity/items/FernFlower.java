package com.jlogicsoftware.kimeria.entity.items;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.effects.SoftGlowFx;

import java.util.function.BooleanSupplier;

/**
 * The Swamp's lever (card: {@code docs/SWAMP_1.md}, "Fern flower card"): a bud that the fairy flies into. It opens when she is inside, burns with her light and is never put out;
 * a room built anew grows the bud again. It hurts nobody.
 */
public final class FernFlower extends Lever {
    /** From the reach to the moment she is in the bud, when the light sets out, and how long the petals take to open. */
    public static final float FLIGHT_SECONDS = .12f, OPEN_SECONDS = .16f;
    private static final int BUDS = 2, OPENS = 2, BURNS = 2;
    private static final float BREATH_SECONDS = .9f, BURN_SECONDS = .22f, CLOCK_SECONDS = 1.8f * 11;
    /** Where the petals are in the picture, from its top, and the size of the light round them. */
    private static final float HEART = 9, LIGHT_WIDE = 17, LIGHT_HIGH = 15;
    private static final long LIGHT_SEED = 0xFE12F1L;
    private final TextureRegion[] frames = new TextureRegion[BUDS + OPENS + BURNS];
    private final SoftGlowFx light = new SoftGlowFx(SoftGlowFx.FAIRY_TARGET, LIGHT_SEED);
    private float clock, lit;
    private boolean found;

    public FernFlower(Assets assets, Trigger trigger, BooleanSupplier active) {
        super(assets, trigger, active, SpriteSheets.FERN_FLOWER);
        for (int i = 0; i < frames.length; i++) frames[i] = SpriteSheets.FERN_FLOWER.frame(assets, i, 0);
    }

    public boolean burns() { return lit >= FLIGHT_SECONDS; }

    /** The petals, where the fairy goes in. */
    public float heartY() { return getY() + HEART; }

    @Override public void update(float dt) {
        clock = (clock + dt) % CLOCK_SECONDS;
        if (!found && isUp()) lit = FLIGHT_SECONDS + OPEN_SECONDS; // the room was left with it alight; its log is restored after it is built
        found = true;
        if (isUp()) lit = Math.min(FLIGHT_SECONDS + OPEN_SECONDS, lit + dt);
        else lit = 0;
        if (!burns()) { light.clear(); return; }
        light.place(centerX(), heartY(), LIGHT_WIDE, LIGHT_HIGH);
        light.update(dt);
    }

    /** The picture of this moment: the breathing bud, the opening petals, the burning flower. */
    int frame() {
        if (!burns()) return (int) (clock / BREATH_SECONDS) % BUDS;
        float open = lit - FLIGHT_SECONDS;
        if (open < OPEN_SECONDS) return BUDS + Math.min(OPENS - 1, (int) (open / OPEN_SECONDS * OPENS));
        return BUDS + OPENS + (int) (clock / BURN_SECONDS) % BURNS;
    }

    @Override public void render(Batch batch) {
        if (burns()) light.render(batch, 1);
        batch.draw(frames[frame()], getX(), getY(), getWidth(), getHeight());
    }
}
