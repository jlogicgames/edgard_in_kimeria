package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.ScreenUtils;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetInstance;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoader;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoaderListener;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetType;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.WebBlob;

/**
 * The web build's loading screen, in place of libGDX's stock one: the Kimeria arms and a pixel bar, on black.
 *
 * <p>It follows the stock {@code WebPreloadApplicationListener} step by step (load the logo, then
 * {@code assetLoader.preload}, then watch the queue and call {@code setPreloadReady()}), because that is the contract the
 * backend expects. No new art: the logo is the lit frame of the game's own arms strip (the same file and frame as
 * {@code ui.KimeriaArms.LIT}), drawn Nearest at a whole-number scale so the pixels stay crisp. The bar uses the arms'
 * gold on the arms' ink. There is no text on purpose (nothing to localise, D185 never comes into play).
 *
 * <p>Drawing allocates nothing after the first frame: one batch, fixed regions and a reused projection.
 */
final class KimeriaPreloader extends ApplicationAdapter {
    private static final String ART = "images/ui/kimeria-arms.png";
    /** Native size of one arms frame, and the lit (reference) frame's column in the strip. */
    private static final int FRAME_W = 24, FRAME_H = 36, LIT_FRAME = 4;
    /** Layout in "units" (one unit is one native art pixel scaled up): shield, gap, bar. */
    private static final int GAP = 4, BAR_H = 3, BLOCK_H = FRAME_H + GAP + BAR_H;
    /** The bar's border, in units, and the width of its inside (the cells the fill steps through). */
    private static final int BORDER = 1, BAR_INNER_W = FRAME_W - 2 * BORDER, BAR_INNER_H = BAR_H - 2 * BORDER;
    /** The block takes at most this share of the screen height and of its width. */
    private static final float MAX_HEIGHT_SHARE = 0.6f, MAX_WIDTH_SHARE = 0.7f;
    /** The bar fills this fast at most (fraction per second), so a cached reload is not a flash and a slow one is not a jump. */
    private static final float FILL_SPEED = 2.5f;

    private static final Color GOLD = new Color(255 / 255f, 210 / 255f, 58 / 255f, 1f);
    private static final Color INK = new Color(11 / 255f, 8 / 255f, 20 / 255f, 1f);

    private AssetLoader assetLoader;
    private WebApplication application;
    private SpriteBatch batch;
    private Texture artTexture, whiteTexture;
    private TextureRegion shield;
    private int queued;
    /** Files in the queue when the asset list arrived; -1 until then. */
    private int assetsCount = -1;
    private float shown;
    private boolean done;

    @Override
    public void create() {
        application = WebApplication.get();
        assetLoader = AssetInstance.getLoaderInstance();
        queued++;
        assetLoader.loadAsset(ART, AssetType.Binary, Files.FileType.Internal, new AssetLoaderListener<WebBlob>() {
            @Override public void onSuccess(String url, WebBlob result) {
                queued--;
                buildScene();
                preloadGame();
            }

            // The logo is a nicety: without it the bar still loads the game.
            @Override public void onFailure(String url) {
                queued--;
                preloadGame();
            }
        });
    }

    private void preloadGame() {
        queued++;
        assetLoader.preload(new AssetLoaderListener<Void>() {
            @Override public void onSuccess(String url, Void result) {
                queued--;
                assetsCount = assetLoader.getQueue();
            }
        });
    }

    private void buildScene() {
        batch = new SpriteBatch();
        artTexture = new Texture(Gdx.files.internal(ART));
        artTexture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        shield = new TextureRegion(artTexture, LIT_FRAME * FRAME_W, 0, FRAME_W, FRAME_H);
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        whiteTexture = new Texture(pixel);
        pixel.dispose();
        batch.getProjectionMatrix().setToOrtho2D(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        if (batch != null) batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0, 0, 0, 1);
        float target = 0f;
        if (queued == 0 && assetsCount >= 0) {
            target = assetsCount == 0 ? 1f : (float) (assetsCount - assetLoader.getQueue()) / assetsCount;
        }
        shown = Math.min(target, shown + FILL_SPEED * Gdx.graphics.getDeltaTime());
        if (batch != null) draw(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        if (!done && queued == 0 && assetsCount >= 0 && shown >= 1f && !assetLoader.isDownloading()) {
            done = true;
            application.setPreloadReady();
        }
    }

    /** The block (arms, gap, bar) is centred on the screen at the largest whole unit within the shares above. */
    private void draw(int width, int height) {
        int unit = Math.max(1, Math.min((int) (height * MAX_HEIGHT_SHARE / BLOCK_H), (int) (width * MAX_WIDTH_SHARE / FRAME_W)));
        int left = (width - FRAME_W * unit) / 2;
        int bottom = (height - BLOCK_H * unit) / 2;
        batch.begin();
        // Screen is Y-up here (the batch projection is the plain window one), so the bar sits at the bottom of the block.
        batch.setColor(Color.WHITE);
        batch.draw(shield, left, bottom + (BAR_H + GAP) * unit, FRAME_W * unit, FRAME_H * unit);
        rect(left, bottom, FRAME_W * unit, BAR_H * unit, GOLD);
        rect(left + BORDER * unit, bottom + BORDER * unit, BAR_INNER_W * unit, BAR_INNER_H * unit, INK);
        int fill = (int) (BAR_INNER_W * shown) * unit;
        if (fill > 0) rect(left + BORDER * unit, bottom + BORDER * unit, fill, BAR_INNER_H * unit, GOLD);
        batch.end();
    }

    private void rect(float x, float y, float w, float h, Color color) {
        batch.setColor(color);
        batch.draw(whiteTexture, x, y, w, h);
    }

    @Override
    public void dispose() {
        if (batch != null) batch.dispose();
        if (artTexture != null) artTexture.dispose();
        if (whiteTexture != null) whiteTexture.dispose();
    }
}
