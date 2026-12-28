package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.TimeUtils;
import com.jlogicsoftware.kimeria.effects.BeetleFx;
import com.jlogicsoftware.kimeria.effects.BossFx;
import com.jlogicsoftware.kimeria.effects.DripFx;
import com.jlogicsoftware.kimeria.effects.EnvironmentFx;
import com.jlogicsoftware.kimeria.effects.FireballFx;
import com.jlogicsoftware.kimeria.effects.HedgehogFx;
import com.jlogicsoftware.kimeria.effects.KimeriaBloodSystem;
import com.jlogicsoftware.kimeria.effects.MagpieFx;
import com.jlogicsoftware.kimeria.effects.OwlFx;
import com.jlogicsoftware.kimeria.effects.RemainsFx;
import com.jlogicsoftware.kimeria.effects.SnailFx;
import com.jlogicsoftware.kimeria.effects.SpiderFx;
import com.jlogicsoftware.kimeria.effects.TwoPoolFx;
import com.jlogicsoftware.kimeria.effects.WolfFx;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * What a monster or a thrown thing shows in the room (#977): the effects, the camera's view and the shake. One per level, cleared with the room. The effects are
 * cosmetic: they are written into, tests read them, and nothing in play does. A new monster's effect class is a field here and its place in {@link #drawn}.
 */
public final class RoomFx {
    /**
     * Capacity of {@link #blood}: the boss cannot be hit again for HURT + WARNING (1.35 s), longer than a drop lives (.9 s),
     * so at most one burst of 48 drops is alive; twice that is the headroom (KimeriaBloodSystemCapacityTest measures the peak).
     */
    public static final int BLOOD_CAPACITY = 96;

    private final RandomXS128 seeds = new RandomXS128(TimeUtils.nanoTime());
    /** The shake, the dust, the chips and the grit. {@link Level} runs it itself: first in the frame, and a death clears it alone. */
    public final EnvironmentFx environment;
    /** What the traps and the swarms have sounded in this frame: a sound is heard once however many start together (#1099, #1103). */
    public final FrameSounds sounds = new FrameSounds();
    public final KimeriaBloodSystem blood = new KimeriaBloodSystem(BLOOD_CAPACITY, seeds.nextLong());
    public final FireballFx fireball = new FireballFx(seeds.nextLong());
    public final BossFx boss = new BossFx(seeds.nextLong());
    public final BeetleFx beetle = new BeetleFx(seeds.nextLong());
    public final SpiderFx spider = new SpiderFx(seeds.nextLong());
    public final SnailFx snail = new SnailFx(seeds.nextLong());
    public final HedgehogFx hedgehog = new HedgehogFx(seeds.nextLong());
    public final MagpieFx magpie = new MagpieFx(seeds.nextLong());
    public final WolfFx wolf = new WolfFx(seeds.nextLong());
    public final OwlFx owl = new OwlFx(seeds.nextLong());
    /** Every monster body's crumble and burn (D101). */
    public final RemainsFx remains = new RemainsFx(seeds.nextLong());
    public final DripFx drip = new DripFx(seeds.nextLong());
    /** Those over the blood, the first drawn lowest. */
    private final TwoPoolFx[] drawn = {fireball, boss, beetle, spider, snail, hedgehog, magpie, wolf, owl, remains, drip};
    private final Supplier<Rectangle> view;

    /** @param view the camera's visible world rect now, null before there is one */
    RoomFx(BooleanSupplier shakes, Supplier<Rectangle> view) {
        environment = new EnvironmentFx(shakes);
        this.view = view;
    }

    /** What the camera shows of the world now; {@code null} or empty without a camera. */
    Rectangle cameraView() { return view.get(); }

    /** True when {@code box} is within the camera's view: a cue that is heard only while it is on screen (D89, D90). */
    public boolean inCameraView(Rectangle box) {
        Rectangle seen = view.get();
        return seen != null && seen.width > 0 && seen.height > 0 && seen.overlaps(box);
    }

    /**
     * The jolt of a blast {@code hero} survived, at any distance (#448, D156). Call it after the blast's kill test: a lethal
     * one starts none, because {@link Level#playerDied} has cleared the camera and the death beat is its feedback.
     */
    public void shakeAfterBlast(Player hero, float amplitudePx, float seconds) { if (!hero.isGotHit()) environment.shake().start(amplitudePx, seconds); }

    /** Before the objects: a hit of this frame sprays after this point, so its drops first move on the next. */
    void update(float dt) {
        blood.update(dt);
        for (int i = 0; i < drawn.length; i++) drawn[i].update(dt);
    }

    void render(Batch batch) {
        blood.render(batch);
        for (int i = 0; i < drawn.length; i++) drawn[i].render(batch);
    }

    void clear() {
        blood.clear();
        for (int i = 0; i < drawn.length; i++) drawn[i].clear();
    }
}
