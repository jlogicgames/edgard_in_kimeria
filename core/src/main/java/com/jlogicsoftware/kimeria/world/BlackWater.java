package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.LethalZones;
import com.jlogicsoftware.kimeria.entity.objects.BogSurface;
import com.jlogicsoftware.kimeria.entity.objects.Hummock;
import com.jlogicsoftware.kimeria.entity.player.Drowning;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;

/**
 * The Swamp's black water as the hero meets it (docs/SWAMP_1.md, "Drowning card"): which water has him, and what is heard and seen of it: one heavy splash, rings round
 * him while he struggles, and rings and bubbles where he went under. {@link Drowning} moves him. World Y grows downward.
 */
public final class BlackWater {
    static final String SOUND = "water_drown";
    private static final int DROPS = 8, SPLASH_FRAMES = 4, LAP_FRAMES = 2, RING_FRAMES = 4, BUBBLES = 3;
    private static final float SPLASH_FRAME = .07f, LAP_FRAME = .10f, RING_FRAME = .09f, BUBBLE_EVERY = .08f, BUBBLE_SPREAD = 7;
    /** The sheets' surface line, px under their top. */
    private static final int SPLASH_LINE = 25, RINGS_LINE = 1;

    private final GameContext game;
    private final RoomFx fx;
    private final RoomGround ground;
    private final List<BogSurface> bogs;
    private final WaterStir stir;
    private final TextureRegion[] splash = new TextureRegion[SPLASH_FRAMES], rings = new TextureRegion[LAP_FRAMES + RING_FRAMES];
    /** The water that has him, where he went in, the time since, and the bubbles that have come up. */
    private BogSurface taken;
    private float x, clock;
    private int bubbles;

    BlackWater(Assets assets, GameContext game, RoomFx fx, RoomGround ground, List<BogSurface> bogs, WaterStir stir) {
        this.game = game;
        this.fx = fx;
        this.ground = ground;
        this.bogs = bogs;
        this.stir = stir;
        for (int i = 0; i < splash.length; i++) splash[i] = SpriteSheets.BOG_SPLASH.frame(assets, i, 0);
        for (int i = 0; i < rings.length; i++) rings[i] = SpriteSheets.BOG_RINGS.frame(assets, i, 0);
    }

    /** The water a hero with this body has sunk into, or null. No allocation. */
    public BogSurface taking(Rectangle body) {
        float middle = body.x + body.width / 2, feet = body.y + body.height;
        for (int i = 0; i < bogs.size(); i++) {
            BogSurface water = bogs.get(i);
            if (water.drowns() && middle > water.getX() && middle < water.getX() + water.getWidth()
                && feet >= water.getY() + Drowning.CAUGHT_DEPTH && body.y < water.getY() + water.getHeight()) return water;
        }
        return null;
    }

    void clear() { taken = null; }

    /** After the hero has moved. */
    void update(Player hero, float dt) {
        Drowning drowning = hero.drowning();
        if (drowning.water() == null) { taken = null; return; }
        x = hero.centerX();
        if (taken == null) {
            taken = drowning.water();
            clock = 0;
            bubbles = 0;
            fx.environment.waterDrops(x, taken.getY(), DROPS);
            stir.wave(taken, x);
            fx.sounds.play(game, SOUND);
        } else clock += dt;
        holdPosts();
        if (bubbles < BUBBLES && clock >= Drowning.GONE + bubbles * BUBBLE_EVERY) fx.environment.waterBubble(x + (bubbles++ - 1) * BUBBLE_SPREAD, taken.getY());
    }

    /** A hummock that went under with him stays under: it does not lift itself through him. */
    private void holdPosts() {
        for (int i = 0; i < ground.fallingPlatforms.size(); i++)
            if (ground.fallingPlatforms.get(i) instanceof Hummock post && !post.carries() && x > post.getX() && x < post.getX() + post.getWidth()) post.collideWithActor();
    }

    /** Over the water's own picture and over him. */
    void render(Batch batch) {
        if (taken == null) return;
        int under = (int) ((clock - Drowning.GONE) / RING_FRAME), burst = (int) (clock / SPLASH_FRAME);
        if (clock < Drowning.GONE) { if (burst > 0) draw(batch, rings[(int) (clock / LAP_FRAME) % LAP_FRAMES], SpriteSheets.BOG_RINGS, RINGS_LINE); }
        else if (under < RING_FRAMES) draw(batch, rings[LAP_FRAMES + under], SpriteSheets.BOG_RINGS, RINGS_LINE);
        if (burst < SPLASH_FRAMES) draw(batch, splash[burst], SpriteSheets.BOG_SPLASH, SPLASH_LINE);
    }

    /** On whole pixels, its line on the surface, cut off at the water's banks. */
    private void draw(Batch batch, TextureRegion frame, SpriteSheets.Sheet sheet, int line) {
        float left = MathUtils.round(x) - sheet.width() / 2f, from = Math.max(left, taken.getX()), to = Math.min(left + sheet.width(), taken.getX() + taken.getWidth());
        float texel = (frame.getU2() - frame.getU()) / sheet.width(), top = MathUtils.ceil(taken.getY()) - line;
        batch.draw(frame.getTexture(), from, top, to - from, sheet.height(), frame.getU() + (from - left) * texel, frame.getV2(), frame.getU() + (to - left) * texel, frame.getV());
    }

    /** Where it takes him (F1, #1290): from the depth his feet must reach down to its bottom. */
    void showDrowning(LethalZones.Zones out) {
        for (int i = 0; i < bogs.size(); i++) {
            BogSurface water = bogs.get(i);
            if (water.drowns()) out.box(true, water.getX(), water.getY() + Drowning.CAUGHT_DEPTH, water.getWidth(), water.getHeight() - Drowning.CAUGHT_DEPTH);
        }
    }
}
