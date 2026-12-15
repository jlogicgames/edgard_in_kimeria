package com.jlogicsoftware.kimeria.tools;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.Torch;
import com.jlogicsoftware.kimeria.effects.VisualFx;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import com.jlogicsoftware.kimeria.world.Level;
import com.jlogicsoftware.kimeria.world.ParallaxRenderer;
import com.jlogicsoftware.kimeria.world.RoomLayout;

import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;

/**
 * Draws every room and cave of the named levels as the game does, at its first, middle and last camera, nothing moving and no torch lit, into PNG files named
 * {@code <room>-<camera>.png} (#977). Two runs, before and after a change of the maps, are compared with {@code tools/compare_pictures.py}.
 * Run it with {@code ./gradlew :lwjgl3:roomPictures -Pout=<folder> -Plevels=<level>,<level>}.
 */
public final class RoomPictures extends ApplicationAdapter {
    private static final int VIEW_W = 640, VIEW_H = 360, SCALE = 2;
    private static final String[] CAMERAS = {"first", "middle", "last"};
    private final String out;
    private final String[] levels;

    private RoomPictures(String out, String[] levels) { this.out = out; this.levels = levels; }

    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setInitialVisible(false);
        config.disableAudio(true);
        config.setWindowedMode(VIEW_W, VIEW_H);
        new Lwjgl3Application(new RoomPictures(args[0], args[1].split(",")), config);
    }

    @Override public void create() {
        VisualFx.enabled = false; // the effects stand still: they draw from clock-seeded random streams
        Assets assets = new Assets();
        GameContext game = game(assets);
        SpriteBatch batch = new SpriteBatch();
        FrameBuffer buffer = new FrameBuffer(Pixmap.Format.RGBA8888, VIEW_W * SCALE, VIEW_H * SCALE, false);
        int pictures = 0;
        for (String name : levels) {
            Level level = new Level(assets, game, new Player(assets, game, 0, 0), name, Rectangle::new);
            int rooms = level.roomLayout.linearCount;
            for (int i = 0; i < rooms; i++) {
                pictures += draw(level, batch, buffer);
                RoomLayout.Decoy decoy = level.roomLayout.decoyIn(level.currentRoomIndex());
                if (decoy != null) { // into the cave through its portal and back
                    through(level, decoy.rect(), assets, game);
                    pictures += draw(level, batch, buffer);
                    through(level, level.roomLayout.rooms.get(level.currentRoomIndex()).exit(), assets, game);
                }
                if (i + 1 < rooms) level.enterNextRoom(new Player(assets, game, 0, 0));
            }
        }
        System.out.println(pictures + " pictures in " + out);
        Gdx.app.exit();
    }

    /** The hero stands in a portal and leaves by it. */
    private static void through(Level level, Rectangle portal, Assets assets, GameContext game) {
        level.player.position.set(portal.x + portal.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f,
            portal.y + portal.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
        level.beginLeaving();
        level.enterNextRoom(new Player(assets, game, 0, 0));
    }

    private int draw(Level level, SpriteBatch batch, FrameBuffer buffer) {
        level.roomRipple().clear();
        level.objects.removeIf(Torch.class::isInstance); // a torch's fire flickers from a clock-seeded stream, at rest too
        Rectangle room = level.currentRoomBounds();
        float spare = room.width - VIEW_W, top = ParallaxRenderer.originY(room, VIEW_H);
        OrthographicCamera camera = new OrthographicCamera();
        for (int i = 0; i < CAMERAS.length; i++) {
            float left = room.x + (spare <= 0 ? spare / 2 : spare * i / (CAMERAS.length - 1));
            Rectangle view = new Rectangle(left, top, VIEW_W, VIEW_H);
            camera.setToOrtho(true, VIEW_W, VIEW_H);
            camera.position.set(left + VIEW_W / 2f, top + VIEW_H / 2f, 0);
            camera.update();
            float[] clear = level.backgroundRgb();
            buffer.begin();
            ScreenUtils.clear(clear[0], clear[1], clear[2], 1);
            batch.setProjectionMatrix(camera.combined);
            batch.begin();
            level.render(batch, view);
            batch.end();
            Pixmap shot = Pixmap.createFromFrameBuffer(0, 0, VIEW_W * SCALE, VIEW_H * SCALE);
            buffer.end();
            opaque(shot);
            PixmapIO.writePNG(new FileHandle(out + "/" + level.currentRoomName() + "-" + CAMERAS[i] + ".png"), shot, java.util.zip.Deflater.BEST_SPEED, true);
            shot.dispose();
        }
        return CAMERAS.length;
    }

    /** The screen has no alpha: what the blending left there is not part of the picture. */
    private static void opaque(Pixmap shot) {
        final int bytes = 4;
        ByteBuffer pixels = shot.getPixels();
        for (int i = bytes - 1; i < pixels.limit(); i += bytes) pixels.put(i, (byte) 0xff);
    }

    /** The game as the level sees it at rest. */
    private static GameContext game(Assets assets) {
        TrapWarnings warnings = new TrapWarnings();
        GamepadInput pad = new GamepadInput();
        ArtifactInventory artifacts = new ArtifactInventory();
        TouchControls[] touch = new TouchControls[1];
        GameContext game = (GameContext) Proxy.newProxyInstance(GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "assets" -> assets;
            case "logicalResolution" -> new Vector2(VIEW_W, VIEW_H);
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch[0];
            case "artifacts" -> artifacts;
            case "language" -> Language.ENGLISH;
            case "isGameStarted", "screenShakeDisabled" -> true;
            default -> {
                if (method.getReturnType() == boolean.class) yield false;
                if (method.getReturnType() == int.class) yield 0;
                if (method.getReturnType() == float.class) yield 0f;
                yield null;
            }
        });
        touch[0] = new TouchControls(assets, game, null, VIEW_W, VIEW_H, false);
        return game;
    }
}
