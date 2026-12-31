package com.jlogicsoftware.kimeria.web;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetInstance;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoader;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetLoaderListener;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.AssetType;
import com.github.xpenatan.gdx.teavm.backends.web.assetloader.WebBlob;
import com.jlogicsoftware.kimeria.DisplayControl;
import com.jlogicsoftware.kimeria.FrameTime;
import com.jlogicsoftware.kimeria.Settings;
import com.jlogicsoftware.kimeria.localization.Catalog;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.ui.BookCover;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.LoadingScene;
import com.jlogicsoftware.kimeria.ui.PlayfieldViewport;
import com.jlogicsoftware.kimeria.ui.TouchLayout;

/**
 * The web build's loading screen, in place of libGDX's stock one: the closed book on black and a bevelled pixel bar under it
 * that fills as the files arrive (#921, D217).
 *
 * <p>It follows the stock {@code WebPreloadApplicationListener} step by step (load the logo, then
 * {@code assetLoader.preload}, then watch the queue and call {@code setPreloadReady()}), because that is the contract the
 * backend expects. The logo is the one picture {@code images/ui/book-cover.png}, requested first so the book appears at once
 * on a slow line. The title on it needs the font and the chosen language's catalog: both are asked for ahead of the rest, and
 * the cover is drawn without a title until they are here (or for good, when loading ends first or one of them fails).
 * {@link LoadingScene} draws the whole picture through the game's own picture layout ({@link PlayfieldViewport#follow}), so
 * the book is exactly where the start screen draws it. This class only owns the batch, the textures and the asset queue. The
 * art is a nicety: if it fails to load, the scene is built without the cover and the bar still shows, and the game still loads.
 * When the bar is full the game starts at once (there is no hold).
 *
 * <p>{@code LoadingScene.draw}, which is everything drawn, allocates nothing ({@code AllocationBudgetTest.loadingScene} holds
 * its number). What is not measured is the rest of {@code render}: the backend's own asset queue calls and the screen clear,
 * which need a browser, and the {@code shown} update.
 */
final class KimeriaPreloader extends ApplicationAdapter {
    /** The bar fills this fast at most (fraction of the whole per second), so a cached reload is not a flash and a slow one is not a jump. */
    private static final float FILL_SPEED = 1.6f;
    private static final String TITLE_FONT = "fonts/generated/KimeriaChip-" + FontSizes.TITLE;
    private static final String TITLE_FONT_DATA = TITLE_FONT + ".fnt", TITLE_FONT_PAGE = TITLE_FONT + ".png";
    private static final String TITLE_KEY = "TITLE";
    /** The title needs the font's two files and the catalog. */
    private static final int TITLE_FILES = 3;

    private final boolean touch;
    private final DisplayControl screen;
    private final TouchLayout touchLayout = new TouchLayout(LoadingScene.SCREEN_WIDTH, LoadingScene.SCREEN_HEIGHT);
    private PlayfieldViewport viewport;

    private AssetLoader assetLoader;
    private WebApplication application;
    private SpriteBatch batch;
    private Texture artTexture, whiteTexture;
    private BitmapFont titleFont;
    private LoadingScene scene;
    private Language language;
    private int queued, titleFiles;
    /** Files in the queue when the asset list arrived; -1 until then. */
    private int assetsCount = -1;
    private float shown;
    private boolean done;

    KimeriaPreloader(boolean touch, DisplayControl screen) {
        this.touch = touch;
        this.screen = screen;
    }

    @Override
    public void create() {
        application = WebApplication.get();
        assetLoader = AssetInstance.getLoaderInstance();
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, LoadingScene.SCREEN_WIDTH, LoadingScene.SCREEN_HEIGHT);
        viewport = new PlayfieldViewport(LoadingScene.SCREEN_WIDTH, LoadingScene.SCREEN_HEIGHT, camera);
        queued++;
        assetLoader.loadAsset(BookCover.ART, AssetType.Binary, Files.FileType.Internal, new AssetLoaderListener<WebBlob>() {
            @Override public void onSuccess(String url, WebBlob result) {
                queued--;
                buildScene(true);
                preloadTitle();
                preloadGame();
            }

            // The cover is a nicety: without it the bar still shows and the game still loads.
            @Override public void onFailure(String url) {
                queued--;
                buildScene(false);
                preloadGame();
            }
        });
    }

    /** Asked for before {@link #preloadGame}: a file already on its way is skipped by the list, never the other way round. */
    private void preloadTitle() {
        language = Settings.load(() -> Gdx.app.getPreferences(Settings.PREFS_NAME)).get(Settings.LANGUAGE);
        for (String path : new String[]{TITLE_FONT_DATA, TITLE_FONT_PAGE, catalogPath()}) {
            assetLoader.loadAsset(path, AssetType.Binary, Files.FileType.Internal, new AssetLoaderListener<WebBlob>() {
                @Override public void onSuccess(String url, WebBlob result) {
                    if (++titleFiles == TITLE_FILES) addTitle();
                }

                @Override public void onFailure(String url) { }
            });
        }
    }

    private String catalogPath() {
        return "localization/" + language.code() + ".json";
    }

    private void addTitle() {
        try {
            String title = Catalog.parse(language.code(), Gdx.files.internal(catalogPath()).readString("UTF-8")).get(TITLE_KEY);
            if (title == null) return;
            titleFont = new BitmapFont(Gdx.files.internal(TITLE_FONT_DATA));
            for (TextureRegion page : titleFont.getRegions()) page.getTexture().setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            scene.setTitle(LoadingScene.titleBlock(titleFont, title));
        } catch (RuntimeException ignored) {
            // The cover stays without its title; the start screen draws it.
        }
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

    /** The bar always; the cover only when its picture arrived and decodes. */
    private void buildScene(boolean withCover) {
        batch = new SpriteBatch();
        BookCover cover = null;
        if (withCover) {
            try {
                artTexture = new Texture(Gdx.files.internal(BookCover.ART));
                cover = BookCover.of(artTexture);
            } catch (RuntimeException e) {
                if (artTexture != null) artTexture.dispose();
                artTexture = null;
            }
        }
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setColor(Color.WHITE);
        pixel.fill();
        whiteTexture = new Texture(pixel);
        pixel.dispose();
        scene = new LoadingScene(whiteTexture, cover);
        resize(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
    }

    @Override
    public void resize(int width, int height) {
        if (viewport == null) return;
        int left = screen.safeInsetLeft(), top = screen.safeInsetTop(), right = screen.safeInsetRight(), bottom = screen.safeInsetBottom();
        touchLayout.setPixelRatio(screen.pixelRatio());
        touchLayout.setSafeInsets(left, top, right, bottom);
        touchLayout.update(width, height, touch);
        viewport.follow(touchLayout, width, height, left, top, right, bottom);
    }

    @Override
    public void render() {
        clear();
        float delta = FrameTime.seconds();
        float target = 0f;
        if (queued == 0 && assetsCount >= 0) {
            target = assetsCount == 0 ? 1f : (float) (assetsCount - assetLoader.getQueue()) / assetsCount;
        }
        shown = Math.min(target, shown + FILL_SPEED * delta);
        if (batch != null) {
            viewport.apply();
            batch.setProjectionMatrix(viewport.getCamera().combined);
            scene.draw(batch, shown);
        }
        if (!done && queued == 0 && assetsCount >= 0 && shown >= 1f && !assetLoader.isDownloading()) {
            done = true;
            application.setPreloadReady();
        }
    }

    /** As the game clears the start screen: black behind the picture, the strip and the side bars of a phone in their own colour. */
    private void clear() {
        if (!touchLayout.portrait() && !touchLayout.sideBars()) {
            ScreenUtils.clear(0, 0, 0, 1);
            return;
        }
        ScreenUtils.clear(TouchLayout.STRIP_RED, TouchLayout.STRIP_GREEN, TouchLayout.STRIP_BLUE, 1);
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
        HdpiUtils.glScissor(viewport.getScreenX(), viewport.getScreenY(), viewport.getScreenWidth(), viewport.getScreenHeight());
        ScreenUtils.clear(0, 0, 0, 1);
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
    }

    @Override
    public void dispose() {
        if (batch != null) batch.dispose();
        if (artTexture != null) artTexture.dispose();
        if (whiteTexture != null) whiteTexture.dispose();
        if (titleFont != null) titleFont.dispose();
    }
}
