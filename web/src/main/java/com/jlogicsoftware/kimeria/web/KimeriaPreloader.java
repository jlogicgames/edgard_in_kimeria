package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetInstance;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoader;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoaderListener;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetType;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.WebBlob;
import com.jlogicsoftware.kimeria.ui.LoadingArms;
import com.jlogicsoftware.kimeria.ui.LoadingScene;

/**
 * The web build's loading screen, in place of libGDX's stock one: the arms of Kimeria under the moon, the sun lighting up
 * as the files arrive (#822, #824).
 *
 * <p>It follows the stock {@code WebPreloadApplicationListener} step by step (load the logo, then
 * {@code assetLoader.preload}, then watch the queue and call {@code setPreloadReady()}), because that is the contract the
 * backend expects. The logo is the one small illustration {@code images/ui/loading-arms.png} (about 47 KB at 2x), requested first so
 * the screen appears at once on a slow line; {@link LoadingArms} draws it (the shield dim, the sun lit to the progress, an
 * ember in whatever is still dark) with linear filtering, because it is a painted picture and not pixel art. {@link LoadingScene}
 * draws the whole picture (the sky, the slowly twinkling stars, the arms); this class only owns the batch, the textures and the
 * asset queue. When the sun is fully lit it is held for {@link LoadingArms#HOLD_SECONDS} before {@code setPreloadReady()}
 * (none if the art failed to load). There is no text on purpose (nothing to localise, D185 never comes into play) and no separate bar: the sun is the
 * progress.
 *
 * <p>The screen uses the game's own Y-down projection. {@code LoadingScene.draw}, which is everything drawn, allocates nothing
 * ({@code AllocationBudgetTest.loadingScene} holds its number). What is not measured is the rest of {@code render}: the
 * backend's own asset queue calls and the screen clear, which need a browser, and the hold's wiring ({@link LoadingArms#advanceHold} and
 * {@link LoadingArms#holdOver}, static float arithmetic on a field, and the {@code held} and {@code shown} updates).
 */
final class KimeriaPreloader extends ApplicationAdapter {
    /** The sun lights this fast at most (fraction of the whole per second), so a cached reload is not a flash and a slow one is not a jump. */
    private static final float FILL_SPEED = 1.6f;

    private AssetLoader assetLoader;
    private WebApplication application;
    private SpriteBatch batch;
    private Texture artTexture, whiteTexture;
    private LoadingScene scene;
    private int queued;
    /** Files in the queue when the asset list arrived; -1 until then. */
    private int assetsCount = -1;
    private float shown, time, held = LoadingArms.HOLD_NOT_STARTED;
    private boolean done;

    @Override
    public void create() {
        application = WebApplication.get();
        assetLoader = AssetInstance.getLoaderInstance();
        queued++;
        assetLoader.loadAsset(LoadingArms.ART, AssetType.Binary, Files.FileType.Internal, new AssetLoaderListener<WebBlob>() {
            @Override public void onSuccess(String url, WebBlob result) {
                queued--;
                buildScene();
                preloadGame();
            }

            // The logo is a nicety: without it the screen stays dark and the game still loads.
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
        artTexture = new Texture(Gdx.files.internal(LoadingArms.ART));
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        whiteTexture = new Texture(pixel);
        pixel.dispose();
        scene = new LoadingScene(whiteTexture, LoadingArms.of(artTexture));
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        if (batch == null) return;
        // The game's own projection: (0, 0) top left, Y down.
        batch.getProjectionMatrix().setToOrtho(0, width, height, 0, 0, 1);
        scene.resize(width, height);
    }

    @Override
    public void render() {
        ScreenUtils.clear(0, 0, 0, 1);
        float delta = Gdx.graphics.getDeltaTime();
        time += delta;
        float target = 0f;
        if (queued == 0 && assetsCount >= 0) {
            target = assetsCount == 0 ? 1f : (float) (assetsCount - assetLoader.getQueue()) / assetsCount;
        }
        shown = Math.min(target, shown + FILL_SPEED * delta);
        if (batch != null) scene.draw(batch, Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), shown, time);
        // The fully lit sun is held for a moment (LoadingArms.HOLD_SECONDS); with no art there is no sun, so no hold.
        if (scene != null) held = LoadingArms.advanceHold(held, shown, delta);
        boolean holdOver = scene == null || LoadingArms.holdOver(held);
        if (!done && queued == 0 && assetsCount >= 0 && shown >= 1f && holdOver && !assetLoader.isDownloading()) {
            done = true;
            application.setPreloadReady();
        }
    }

    @Override
    public void dispose() {
        if (batch != null) batch.dispose();
        if (artTexture != null) artTexture.dispose();
        if (whiteTexture != null) whiteTexture.dispose();
    }
}
