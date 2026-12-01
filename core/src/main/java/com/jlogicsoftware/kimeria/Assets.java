package com.jlogicsoftware.kimeria;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;

import java.util.HashMap;
import java.util.Map;

/**
 * Central texture/sound cache. Every texture is loaded once and every
 * {@link TextureRegion} handed out is pre-flipped vertically, because the
 * whole game renders through a Y-down camera (see {@link KimeriaGame}) to
 * keep world-space math identical to the original Flame/Bevy sources, where
 * (0,0) is the top-left corner and Y grows downward.
 */
public class Assets implements Disposable {
    private final Map<String, Texture> textures = new HashMap<>();
    private final Map<String, Sound> sounds = new HashMap<>();
    private final Map<String, BitmapFont> fonts = new HashMap<>();
    private boolean largeText;
    private int textGeneration;

    public Texture texture(String path) {
        return textures.computeIfAbsent(path, p -> {
            Texture t = new Texture(Gdx.files.internal(p));
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            return t;
        });
    }

    /**
     * Every sound effect the game plays through {@code KimeriaGame.playSound} / {@code loopSound}, by file name without the
     * folder and extension. {@link #preloadSounds} creates them all at start-up (a test checks the list against the
     * sources and {@code assets/audio}).
     */
    public static final String[] SOUND_EFFECTS = {"jump", "bounce", "collect", "hit", "disappear", "boss_hit", "boss_restore",
        "button_click", "dust_puff", "wall_rumble", "grit_fall", "explosion", "stone_impact", "branch_impact", "keepalive", "thread",
        "deadfall_creak", "deadfall_knock", "bramble_rustle", "bramble_lash", "thorn_spring", "hive_buzz", "stinger_rain", "hive_fall",
        "fissure_rumble", "ember_jet", "leghold_rattle", "leghold_snap", "root_creak", "root_thrust", "fireball_fizzle", "beetle_notice", "beetle_windup", "beetle_windup_long", "beetle_pop",
        "remains_crumble", "remains_burn", "spider_notice", "spider_windup", "spider_windup_long", "spider_leap", "spider_bite",
        "spider_drop", "spider_reel", "spider_snap", "snail_notice", "snail_windup", "snail_windup_long", "snail_spit", "snail_splat",
        "whip_crack", "boss_sweep", "boss_sweep_counter", "boss_call", "boss_lift_call", "boss_blow_charge", "boss_blow_charge_long", "boss_blow", "spore_puff", "puffball_burst", "wolf_notice", "wolf_windup", "wolf_windup_long", "wolf_lunge",
        "wolf_bite", "wolf_bay", "wolf_run", "wolf_read", "wolf_pounce", "wolf_flinch", "wolf_leap", "handover", "elixir", "flying_beetle_notice", "flying_beetle_windup",
        "flying_beetle_windup_long", "flying_beetle_dive", "mosquito_scatter", "mosquito_die", "platform_crack",
        "red_mob_notice", "yellow_mob_notice", "whip_windup", "whip_windup_long",
        "boss_sweep_windup", "boss_sweep_windup_long",
        "boss_summon_call", "boss_summon_arrive"};

    /**
     * Creates every sound effect now. A sound made on its first play is decoded then (a hitch on desktop), and on the web it
     * is a new Howler instance that creates the audio context in the middle of the game, after the key press that would
     * have unlocked it: the first jump was silent and the second was heard.
     */
    public void preloadSounds() {
        for (String name : SOUND_EFFECTS) sound("audio/" + name + ".wav");
    }

    public Sound sound(String path) {
        return sounds.computeIfAbsent(path, p -> Gdx.audio.newSound(Gdx.files.internal(p)));
    }

    /** Entire image, using its current dimensions and the shared Y-down orientation. */
    public TextureRegion region(String path) {
        Texture texture = texture(path);
        return region(path, 0, 0, texture.getWidth(), texture.getHeight());
    }

    /** Full image with explicit filtering; filtering is shared by every region of this texture. */
    public TextureRegion region(String path, Texture.TextureFilter filter) {
        TextureRegion region = region(path);
        region.getTexture().setFilter(filter, filter);
        return region;
    }

    /** A single frame region, flipped for the Y-down camera. */
    public TextureRegion region(String path, float x, float y, float w, float h) {
        TextureRegion region = new TextureRegion(texture(path), (int) x, (int) y, (int) w, (int) h);
        region.flip(false, true);
        return region;
    }

    /**
     * Builds a frame-sequenced animation exactly like Flame's
     * {@code SpriteAnimationData.sequenced}: frames run left-to-right from
     * {@code (originX, originY)} and wrap to a new row (advancing by
     * frameHeight) after {@code amountPerRow} frames.
     */
    public Animation<TextureRegion> animation(String path, int amount, float stepTime,
                                               float frameW, float frameH,
                                               float originX, float originY, int amountPerRow) {
        TextureRegion[] frames = new TextureRegion[amount];
        for (int i = 0; i < amount; i++) {
            int col = i % amountPerRow;
            int row = i / amountPerRow;
            frames[i] = region(path, originX + col * frameW, originY + row * frameH, frameW, frameH);
        }
        return new Animation<>(stepTime, frames);
    }

    public Animation<TextureRegion> animation(String path, int amount, float stepTime,
                                               float frameW, float frameH,
                                               float originX, float originY) {
        int amountPerRow = amount > 4 ? 4 : amount;
        return animation(path, amount, stepTime, frameW, frameH, originX, originY, amountPerRow);
    }

    /**
     * Loads a font pre-baked to bitmap files by {@code FontBaker} (see that
     * class for why: the TeaVM/web build can't run FreeTypeFontGenerator at
     * all, so every platform, including desktop, uses the same baked
     * files). {@code sizePx} must be one of the sizes actually baked --
     * see the call sites in {@code Overlay}/{@code Hud} and keep
     * {@code FontBaker.SIZES} in sync with them.
     */
    public BitmapFont font(int sizePx) {
        return fonts.computeIfAbsent("QuestSquare@" + sizePx, key -> {
            String path = "fonts/generated/QuestSquare-" + sizePx + ".fnt";
            if (!Gdx.files.internal(path).exists()) {
                throw new GdxRuntimeException("No baked font at " + path
                    + " -- add " + sizePx + " to FontBaker.SIZES and run `./gradlew lwjgl3:bakeFonts`.");
            }
            BitmapFont font = new BitmapFont(Gdx.files.internal(path));
            for (TextureRegion page : font.getRegions()) {
                page.getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            }
            // Deliberately NOT flipped like region(): a BitmapFont's glyph
            // quads are built from Glyph.u/v/u2/v2 baked in the .fnt file,
            // not from the page TextureRegion object, so flipping that
            // region has no effect on what's actually drawn -- flipping a
            // font for a Y-down camera needs a real UV rewrite, not this
            // trick. Text is instead drawn through a separate Y-up camera
            // pass (see Overlay/Hud), where an unmodified font is correct
            // by construction.
            return font;
        });
    }

    /**
     * D137 (#491): whether text is drawn in the large tier ({@link com.jlogicsoftware.kimeria.ui.FontSizes}), set by the game from the picture's
     * scale each time the window changes. A view that keeps fonts or laid-out text compares {@link #textGeneration()} each frame and
     * rebuilds when it moved.
     */
    public void setLargeText(boolean large) {
        if (large == largeText) return;
        largeText = large;
        textGeneration++;
    }

    public boolean largeText() { return largeText; }

    /** Counts the changes of {@link #largeText()}; an int compare, so a view can poll it every frame without allocating. */
    public int textGeneration() { return textGeneration; }

    @Override
    public void dispose() {
        textures.values().forEach(Texture::dispose);
        sounds.values().forEach(Sound::dispose);
        fonts.values().forEach(BitmapFont::dispose);
        textures.clear();
        sounds.clear();
        fonts.clear();
    }
}
