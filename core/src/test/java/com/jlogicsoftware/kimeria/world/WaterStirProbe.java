package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.Batch;

/** Opens the Swamp's {@link WaterStir} and the down of its cattails to the allocation probe, which lives in another package. */
public final class WaterStirProbe {
    private final Level level;
    private final WaterStir stir;

    public WaterStirProbe(Level level) { this.level = level; stir = new WaterStir(level.ground, level.bogs, level.decor, level.objects); }

    public void update(float dt) { stir.update(level.player, dt); }
    public void down(float x, float topY, float way) { level.fx.environment.cattailDown(x, topY, way); }
    public void effects(Batch batch, float dt) { level.fx.environment.update(dt); level.fx.environment.render(batch); }
}
