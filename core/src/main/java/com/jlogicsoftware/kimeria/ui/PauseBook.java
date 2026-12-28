package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;

/**
 * The pause as a page of the book (D326, #1224): the paused frame moves back onto the left leaf and becomes an ink drawing there
 * ({@code pause_ink.frag}), Edgard alone in his colours, and the menu's rows are uncovered on the right leaf. Resume plays it
 * backwards. This class holds the clock and the geometry; the game fills the buffer that is drawn. Allocation free.
 */
public final class PauseBook {
    /** The way in and the way back each take this long; with Instant text neither is shown. */
    public static final float SECONDS = 0.4f;
    /** The drawing of a room on the left leaf: a part of the screen twice as large, at half its size. */
    public static final float X = 56f, Y = 62f, WIDTH = 236f, HEIGHT = 148f, REDUCTION = 2f;
    /** A paused conversation is on this leaf already: its portraits, names and thread turn to ink where they are. */
    public static final float TALK_X = 50f, TALK_Y = 30f, TALK_WIDTH = 246f, TALK_HEIGHT = 262f;
    /** The inks of a night room and of a bright page: gamma, tones per unit of light, their offset, the light above which a line is grey. */
    private static final float[] ROOM_CURVE = {0.6f, 9f, -0.3f, 0.6f}, TALK_CURVE = {1f, 6.3f, 0f, 0.4f};
    private static final int GAMMA = 0, TONES = 1, OFFSET = 2, GREY_LINE = 3;
    /** The room's code under the drawing. */
    public static final float CODE_TOP = 222f;

    private final PageTurn turn = new PageTurn(SECONDS);
    private boolean closing;
    /** The picture on the screen, and the part of the paused frame it shows; both in logical pixels, Y down. */
    private float x, y, width, height, fromX, fromY, fromWidth, fromHeight;

    /** The game is paused: the frame starts back, from where it is if it was just returning. */
    public void open(boolean instant) {
        closing = false;
        turn.start(false);
        if (instant) turn.stop();
    }

    /** Resume: the drawing comes forward; {@link #update} tells when it is the room again. */
    public void close() {
        closing = true;
        turn.start(true);
    }

    /** On the way back to the game: nothing on the page answers any more. */
    public boolean closing() { return closing; }

    /** Whether the drawing lies on its leaf, so that the page is whole. */
    public boolean still() { return !closing && !turn.running(); }

    /** Returns true once, when the way back has ended and the game goes on. */
    public boolean update(float dt) {
        turn.update(dt);
        if (!closing || turn.running()) return false;
        closing = false;
        return true;
    }

    /** 0 the frame as it was, 1 the drawing on its leaf; eased at both ends. */
    public float progress() { return Interpolation.smooth.apply(turn.flight()); }

    /** The right edge of the picture: what is written on the page shows only past it while it moves. */
    public float right(boolean talk) {
        return MathUtils.lerp(IntroBook.SCREEN_WIDTH, talk ? TALK_X + TALK_WIDTH : X + WIDTH, progress());
    }

    /** Places the picture for this frame; the hero's centre on the screen decides which part of a room is drawn. */
    void place(float heroX, float heroY, boolean talk) {
        float at = progress(), screenW = IntroBook.SCREEN_WIDTH, screenH = IntroBook.SCREEN_HEIGHT;
        float partW = talk ? TALK_WIDTH : WIDTH * REDUCTION, partH = talk ? TALK_HEIGHT : HEIGHT * REDUCTION;
        float partX = talk ? TALK_X : Math.round(MathUtils.clamp(heroX - partW / 2f, 0f, screenW - partW));
        float partY = talk ? TALK_Y : Math.round(MathUtils.clamp(heroY - partH / 2f, 0f, screenH - partH));
        x = MathUtils.lerp(0f, talk ? TALK_X : X, at);
        y = MathUtils.lerp(0f, talk ? TALK_Y : Y, at);
        width = MathUtils.lerp(screenW, talk ? TALK_WIDTH : WIDTH, at);
        height = MathUtils.lerp(screenH, talk ? TALK_HEIGHT : HEIGHT, at);
        fromX = MathUtils.lerp(0f, partX, at);
        fromY = MathUtils.lerp(0f, partY, at);
        fromWidth = MathUtils.lerp(screenW, partW, at);
        fromHeight = MathUtils.lerp(screenH, partH, at);
    }

    /**
     * Draws the picture over the open book. {@code frame} is the paused frame, filled by the game's Y-down camera, so its first row is
     * the screen's last. {@code fade} is the black that lay over the room (a death, a room change): it lifts as the drawing forms.
     * Without a {@code shader} (a driver that rejects it) the plain picture moves to the leaf.
     */
    public void draw(Batch batch, ShaderProgram shader, Texture frame, float heroX, float heroY, boolean talk, float fade) {
        place(heroX, heroY, talk);
        float u = fromX / IntroBook.SCREEN_WIDTH, v = 1f - fromY / IntroBook.SCREEN_HEIGHT;
        float across = fromWidth / IntroBook.SCREEN_WIDTH, down = -fromHeight / IntroBook.SCREEN_HEIGHT;
        if (shader == null) {
            batch.disableBlending(); // the buffer's alpha marks the hero, it is no transparency
            float shade = 1f - fade * (1f - progress());
            batch.setColor(shade, shade, shade, 1f);
        } else {
            batch.setShader(shader);
            shader.setUniformf("uPart", u, v, across, down);
            shader.setUniformf("uSize", width, height);
            shader.setUniformf("uInk", progress());
            float[] curve = talk ? TALK_CURVE : ROOM_CURVE;
            shader.setUniformf("uCurve", curve[GAMMA], curve[TONES], curve[OFFSET], curve[GREY_LINE]);
            shader.setUniformf("uShade", 1f - fade);
        }
        batch.draw(frame, x, y, width, height, u, v, u + across, v + down);
        if (shader == null) {
            batch.enableBlending();
            batch.setColor(Color.WHITE);
        } else batch.setShader(null);
    }

    float x() { return x; }
    float y() { return y; }
    float width() { return width; }
    float height() { return height; }
    float fromX() { return fromX; }
    float fromY() { return fromY; }
}
