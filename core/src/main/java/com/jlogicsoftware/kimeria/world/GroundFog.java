package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.FogNoise;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.tiled.SceneryLayer;
import com.jlogicsoftware.kimeria.tiled.TiledColour;

import java.util.List;
import java.util.Map;

/**
 * The low fog of a backdrop, drawn by {@code ground_fog.frag} (the Swamp; docs/ART_DIRECTION.md, "The fog of the Swamp"). A scenery layer with the property
 * {@code fogtop} has a bank of fog straight over it, which moves with that layer's parallax and is covered by every later layer. A bank is one low quad:
 * {@code fogtop} and {@code fogheight} in map px, {@code fogcolor}, {@code fogalpha} (of its thickest step) and {@code fogdrift} in px/s.
 *
 * <p>The noise is read twice, and each reading's way is kept wrapped on its own period, so nothing grows with the time played and no wrap is ever seen.
 * It advances with the world's time, as the clouds do. Nothing allocates per frame.
 */
final class GroundFog {
    /** Art pixels one texel of the noise covers, across and down: the large reading, then the small one. */
    private static final float BROAD_X = 5, BROAD_Y = 2, FINE_X = 3, FINE_Y = 1.5f;
    /** The small reading goes the other way at this share of the drift, and rises: so the fog changes its shape and does not slide as one picture. */
    private static final float FINE_DRIFT = -0.5f, FINE_RISE = 0.8f;
    /** Px drawn past each side of the view: the camera's shake is applied after the view is taken. */
    private static final int MARGIN = 16, SIDES = 2;
    private static final float BROAD_WIDTH = BROAD_X * FogNoise.COLUMNS, FINE_WIDTH = FINE_X * FogNoise.COLUMNS, FINE_HEIGHT = FINE_Y * FogNoise.ROWS;
    private static final String SHADER = "ground_fog.frag";
    private static final int RGB = 3, GREEN = 1, BLUE = 2;

    /** One bank: what its layer says of it, and how far its two readings have gone. */
    static final class Bank {
        final float top, drift, alpha;
        final int height;
        final float[] rgb = new float[RGB];
        float broad, fine, rise;

        Bank(SceneryLayer layer) {
            top = number(layer, "fogtop") - layer.offsetY;
            height = Math.round(number(layer, "fogheight"));
            drift = number(layer, "fogdrift");
            alpha = number(layer, "fogalpha");
            if (height <= 0 || alpha <= 0 || alpha > 1) throw new IllegalArgumentException("layer " + layer.name + ": fogheight must be over 0 and fogalpha in (0, 1]");
            TiledColour.parse(text(layer, "fogcolor"), rgb);
        }

        private static float number(SceneryLayer layer, String key) {
            String value = text(layer, key);
            try { return Float.parseFloat(value); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("layer " + layer.name + ": " + key + " is no number: '" + value + "'", e); }
        }

        private static String text(SceneryLayer layer, String key) {
            String value = layer.properties.get(key);
            if (value == null) throw new IllegalArgumentException("layer " + layer.name + ": a bank of fog needs the property " + key);
            return value;
        }
    }

    /** By scenery layer, null for one without fog. */
    private final Bank[] banks;

    GroundFog(List<SceneryLayer> layers) {
        boolean any = false;
        banks = new Bank[layers.size()];
        for (int i = 0; i < banks.length; i++) {
            Map<String, String> properties = layers.get(i).properties;
            if (!properties.containsKey("fogtop")) continue;
            banks[i] = new Bank(layers.get(i));
            any = true;
        }
        if (any && Gdx.gl != null) { // at load, never on the first frame that shows the fog (#483)
            FogNoise.texture();
            Shaders.tryLoad(SHADER);
        }
    }

    /** The bank over scenery layer {@code index}; null if it has none. */
    Bank bank(int index) { return banks[index]; }

    void update(float dt) {
        for (int i = 0; i < banks.length; i++) {
            Bank bank = banks[i];
            if (bank == null) continue;
            bank.broad = ParallaxRenderer.driftOffset(bank.broad + bank.drift * dt, BROAD_WIDTH);
            bank.fine = ParallaxRenderer.driftOffset(bank.fine + bank.drift * FINE_DRIFT * dt, FINE_WIDTH);
            bank.rise = ParallaxRenderer.driftOffset(bank.rise + FINE_RISE * dt, FINE_HEIGHT);
        }
    }

    /** The bank over scenery layer {@code index}, whose origin lies at ({@code baseX}, {@code baseY}) in the world; nothing if it has none or the shader does not build. */
    void render(Batch batch, int index, float baseX, float baseY, Rectangle view) {
        Bank bank = banks[index];
        if (bank == null) return;
        ShaderProgram shader = Shaders.tryLoad(SHADER);
        if (shader == null) return;
        // The quad starts on a whole art pixel of its layer, so the fog's pixels glide with the layer and never swim against it.
        int first = (int) Math.floor(view.x - MARGIN - baseX);
        int columns = (int) Math.ceil(view.width) + SIDES * MARGIN + 1;
        Texture noise = FogNoise.texture();
        ShaderProgram previous = batch.getShader();
        batch.setShader(shader);
        shader.setUniformf("uCells", columns, bank.height);
        shader.setUniformf("uOffsets", start(first, bank.broad, BROAD_WIDTH), 0, start(first, bank.fine, FINE_WIDTH), bank.rise / FINE_HEIGHT);
        shader.setUniformf("uScales", 1 / BROAD_WIDTH, 1 / (BROAD_Y * FogNoise.ROWS), 1 / FINE_WIDTH, 1 / FINE_HEIGHT);
        shader.setUniformf("uFog", bank.rgb[0], bank.rgb[GREEN], bank.rgb[BLUE], bank.alpha);
        batch.draw(noise, baseX + first, baseY + bank.top, columns, bank.height, 0, 0, 1, 1);
        batch.setShader(previous);
    }

    /** Where a reading starts at layer pixel {@code first}, in noise textures, from 0 to 1, when it has gone {@code way} px. */
    static float start(int first, float way, float width) { return ParallaxRenderer.driftOffset(first - way, width) / width; }
}
