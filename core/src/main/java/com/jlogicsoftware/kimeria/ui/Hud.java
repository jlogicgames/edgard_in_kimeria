package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Align;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.EnumMap;
import java.util.Map;

/**
 * Port of Dart's {@code Hud}: coin icon + count, drawn in fixed logical
 * (640x360) space. The count is drawn through a separate Y-up projection --
 * see {@link Overlay}'s class doc for why a {@link BitmapFont} needs that
 * instead of the Y-down-camera-plus-flipped-region trick used elsewhere.
 */
public class Hud {
    public static final float FPS_RIGHT_MARGIN = 6, FPS_TOP_MARGIN = 6;
    /**
     * The level and room label (#869, D208): centred at the bottom of the picture, its top 340 px down (the line is 15 px high, so 5 px stay
     * under it). The top of the picture is full: the coin row, the fireballs, the pause button (a touch button at x 320, {@link TouchControls#PAUSE_X})
     * and the boss label and bar leave no 300 px gap, and the top 52 px belong to the hints. The bottom is clear of every HUD element and of
     * both hint channels (their text never reaches below {@code 360 - HintLayout.BOTTOM_MARGIN + line height}, 335 px down), and between the
     * stick and the buttons of the touch layout drawn over the picture ({@link TouchControls#landscapeCircles}). Pinned by {@code RoomLabelTest}.
     */
    public static final float ROOM_LABEL_TOP = 340;
    private static final float FPS_STOCK_GAP = 12, ICON_TEXT_GAP = 8, INVENTORY_GAP = 8, INVENTORY_SECTION_GAP = 16;
    private static final String FPS_WIDTH_SAMPLE = "999 FPS";
    /**
     * #254 (D50), D185: the zone message is 24 px, 560 px wide (400 at 20 px: the doubled text needs the width to stay within two lines in
     * five languages); the label above the hero 200 px wide (D49 had 39/608 and 20/300); sizes come from {@link FontSizes}. Public so the
     * layout tests measure what is drawn.
     */
    public static final float ZONE_WIDTH = 560, CONTEXT_WIDTH = 200;
    private static final float TEXT_SHADOW_OFFSET = 1;
    private static final float ICON_X = 10, ICON_Y = 10, ICON_SIZE = 32;
    /** The bottom edge of the row of icons across the top (coins, ingredients, fireballs), for the layout tests. */
    public static final float TOP_ROW_BOTTOM = ICON_Y + ICON_SIZE;
    private static final float FIREBALL_GAP = 4, EMPTY_FIREBALL_BRIGHTNESS = 0.25f;

    private final GameContext game;
    private final BossHud bossHud;
    private final TextureRegion coinIcon;
    private final TextureRegion fireballIcon;
    private final Map<ItemType, TextureRegion> artifactIcons = new EnumMap<>(ItemType.class);
    private final Assets assets;
    private final BitmapFont font;
    /** The zone message is twice the size of other text (D185); the label above the hero and the FPS counter take the label size. */
    private final BitmapFont zoneFont, contextFont, hintFont;
    private final Matrix4 textProjection;
    private final float logicalWidth, logicalHeight;
    private final Vector2 hintPosition = new Vector2();
    private final Vector3 hintScreen = new Vector3();
    /** Immediate contextual label and the delayed, lingering zone message: separate channels (#211). */
    private final HintTransition hintTransition = new HintTransition(), zoneTransition = new HintTransition();
    private final Vector2 zonePosition = new Vector2(), contextPlace = new Vector2(), zonePlace = new Vector2();
    private final Color hintColor = new Color(Color.WHITE), hintShadow = new Color(Color.BLACK);
    /** The top and bottom of the zone message and of the label above the hero in this frame, in px from the top of the screen; a bottom of 0 is none. */
    private float zoneTop, zoneBottom, contextTop, contextBottom;
    private Player hintOwner;
    /** Per-frame scratch, so no frame allocates a layout or a matrix: the layouts are re-laid out in place with {@code setText}. */
    private final GlyphLayout measureLayout = new GlyphLayout(), shadowLayout = new GlyphLayout(), textLayout = new GlyphLayout(),
        fpsLayout = new GlyphLayout(), coinLayout = new GlyphLayout();
    private final Matrix4 previousProjection = new Matrix4();
    /** The count of pages and coins found, drawn during the level-end salute only (D274). */
    private final LevelEndFinds levelEnd;
    /** The width of {@link #FPS_WIDTH_SAMPLE}, measured once on first use (NaN until then). */
    private float fpsSampleWidth = Float.NaN;
    /** The coin count as text, rebuilt only when the count changes (the text and its layout are an event, not a frame). */
    private int shownCoins = -1;

    public Hud(Assets assets, GameContext game, float logicalWidth, float logicalHeight) {
        this.assets = assets;
        this.game = game;
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
        this.coinIcon = assets.region("images/HUD/coin.png", com.badlogic.gdx.graphics.Texture.TextureFilter.Linear);
        this.fireballIcon = assets.region("images/HUD/fireball.png", com.badlogic.gdx.graphics.Texture.TextureFilter.Linear);
        for (ItemType type : new ItemType[]{ItemType.BAT, ItemType.MUSHROOM}) {
            artifactIcons.put(type, assets.region("images/HUD/" + type.iconName() + ".png",
                com.badlogic.gdx.graphics.Texture.TextureFilter.Linear));
        }
        this.font = assets.font(FontSizes.COUNT);
        this.zoneFont = assets.font(FontSizes.ZONE);
        this.hintFont = this.contextFont = assets.font(FontSizes.LABEL);

        OrthographicCamera textCamera = new OrthographicCamera();
        textCamera.setToOrtho(false, logicalWidth, logicalHeight);
        textCamera.update();
        textProjection = textCamera.combined.cpy();
        bossHud = new BossHud(assets, game, textProjection, logicalWidth, logicalHeight);
        levelEnd = new LevelEndFinds(assets, textProjection, logicalWidth, logicalHeight);
    }

    /**
     * Where the HUD draws the slot a pickup of {@code type} lands in (D132, #557): the coin icon's centre, or the newest inventory
     * icon of that type, from the same layout {@link #render} uses; false when the type has no slot (an ingredient not in the inventory,
     * and a lore page, which goes to the book of the pause menu and not to the HUD: D200, #821).
     */
    public boolean slotCenter(ItemType type, Vector2 out) {
        float half = ICON_SIZE / 2f;
        if (type == ItemType.COIN) { out.set(ICON_X + half, ICON_Y + half); return true; }
        var pickups = game.artifacts().items();
        float first = ICON_X + ICON_SIZE + ICON_TEXT_GAP + coinLayout.width + INVENTORY_SECTION_GAP;
        int slot = -1;
        for (int i = 0; i < pickups.size(); i++) if (pickups.get(i).type() == type) slot = i;
        if (slot < 0) return false;
        out.set(first + slot * (ICON_SIZE + INVENTORY_GAP) + half, ICON_Y + half);
        return true;
    }

    /** The left edge of a stock of {@code capacity} icons whose right end is {@code rightEdge}; the layout tests read the same sum the HUD draws. */
    public static float stockLeft(float rightEdge, int capacity) {
        return rightEdge - capacity * ICON_SIZE - (capacity - 1) * FIREBALL_GAP;
    }

    /** Where the stock's icons end: the picture's right margin, or, with the FPS counter of {@code fpsWidth} px, left of it. */
    public static float stockRight(float logicalWidth, float fpsWidth) {
        return fpsWidth <= 0 ? logicalWidth - ICON_X : logicalWidth - FPS_RIGHT_MARGIN - fpsWidth - FPS_STOCK_GAP;
    }

    public void render(Batch batch, Boss boss, boolean empowered, Player player, String fpsText) {
        zoneBottom = contextBottom = 0; // the hints come after it in a frame, and not in every one
        batch.draw(coinIcon, ICON_X, ICON_Y, ICON_SIZE, ICON_SIZE);
        float rightEdge = logicalWidth - ICON_X;
        if (!fpsText.isEmpty()) {
            // Reserve a stable three-digit counter column; wider values can still push the HUD left.
            if (Float.isNaN(fpsSampleWidth)) { fpsLayout.setText(hintFont, FPS_WIDTH_SAMPLE); fpsSampleWidth = fpsLayout.width; }
            fpsLayout.setText(hintFont, fpsText);
            float fpsWidth = Math.max(fpsSampleWidth, fpsLayout.width);
            rightEdge = stockRight(logicalWidth, fpsWidth);
        }
        if (player != null) {
            float previousColor = batch.getPackedColor();
            int capacity = player.ammunitionCapacity(); // four icons from the healer's fireballs until the boss falls (D304), right-aligned like the three
            float stockX = stockLeft(rightEdge, capacity);
            for (int slot = 0; slot < capacity; slot++) {
                float brightness = slot < player.ammunition() ? 1 : EMPTY_FIREBALL_BRIGHTNESS;
                batch.setColor(brightness, brightness, brightness, 1);
                batch.draw(fireballIcon, stockX + slot * (ICON_SIZE + FIREBALL_GAP), ICON_Y, ICON_SIZE, ICON_SIZE);
            }
            batch.setPackedColor(previousColor);
        }

        int coins = game.coinsCollected();
        if (coins != shownCoins) { shownCoins = coins; coinLayout.setText(font, Integer.toString(coins)); }
        GlyphLayout layout = coinLayout;
        float x = ICON_X + ICON_SIZE + ICON_TEXT_GAP;
        float artifactX = x + layout.width + INVENTORY_SECTION_GAP;
        var pickups = game.artifacts().items();
        for (int i = 0; i < pickups.size(); i++) {
            batch.draw(artifactIcons.get(pickups.get(i).type()), artifactX, ICON_Y, ICON_SIZE, ICON_SIZE);
            artifactX += ICON_SIZE + INVENTORY_GAP;
        }
        // Vertically center the label on the icon's own center, both
        // measured "distance from top" before converting to the Y-up
        // text projection's bottom-left-origin y.
        float yFromTop = ICON_Y + (ICON_SIZE - layout.height) / 2f;

        // A copy: setProjectionMatrix() overwrites the batch's own matrix in place, so a bare reference
        // would already hold the text projection when it is "restored" below.
        previousProjection.set(batch.getProjectionMatrix());
        batch.setProjectionMatrix(textProjection);
        font.setColor(Color.WHITE);
        font.draw(batch, layout, x, logicalHeight - yFromTop);
        batch.setProjectionMatrix(previousProjection);
        bossHud.render(batch, boss, empowered);
    }

    /** The level-end count (D274): drawn only while {@code player} salutes at a level's end, in the salute's own time, over the world and under the hints and the touch controls. */
    public void renderLevelEnd(Batch batch, Player player) {
        levelEnd.render(batch, player.saluteElapsed(), player.saluteFinds());
    }

    /** The level-end count's layout, for the layout tests. */
    public LevelEndFinds levelEnd() { return levelEnd; }

    /**
     * Two independent hint channels (#211): the map-authored zone message (delayed, animated, lingering) and
     * the immediate contextual label (pickup, lever, mechanism, ladder, controls, fireball-full). Neither
     * hides, replaces or resets the other; {@link HintLayout} keeps them apart.
     */
    public void renderInteractionHint(Batch batch, Player player, OrthographicCamera camera, float dt) {
        if (hintOwner != player) { hintTransition.clear(); zoneTransition.clear(); hintOwner = player; }
        if (!player.canFight()) { // Death, checkpoint and victory end a lingering tutorial message.
            hintTransition.clear(); zoneTransition.clear();
        }
        float step = HintTransition.clampFrame(dt);
        String text = player.contextHint();
        if (!text.isEmpty()) player.contextHintPosition(hintPosition);
        hintTransition.update(text, hintPosition, step);
        String zone = player.zoneHint();
        if (!zone.isEmpty()) player.zoneHintPosition(zonePosition);
        zoneTransition.update(zone, zonePosition, step, true);

        boolean contextShown = hintTransition.alpha() > 0, zoneShown = zoneTransition.alpha() > 0;
        // The zone message is present while requested, delayed or lingering. Reserving its place from that,
        // not from its opacity, keeps the contextual label still while the message fades or crossfades.
        boolean zonePresent = !zone.isEmpty() || !zoneTransition.text().isEmpty();
        if (!contextShown && !zoneShown) return;
        float zoneHeight = 0, zoneAnchorY = 0;
        if (zonePresent) {
            boolean held = !zoneTransition.text().isEmpty();
            measureLayout.setText(zoneFont, held ? zoneTransition.text() : zone, hintColor, ZONE_WIDTH, Align.center, true);
            zoneHeight = measureLayout.height;
            zoneAnchorY = place(held ? zoneTransition.anchor() : zonePosition, zoneHeight, zoneFont, ZONE_WIDTH, camera, zonePlace, HintLayout.ZONE_LIFT);
            zoneTop = logicalHeight - zonePlace.y;
            zoneBottom = zoneTop + zoneHeight;
        }
        if (contextShown) {
            measureLayout.setText(contextFont, hintTransition.text(), hintColor, CONTEXT_WIDTH, Align.center, true);
            float height = measureLayout.height;
            float anchorY = place(hintTransition.anchor(), height, contextFont, CONTEXT_WIDTH, camera, contextPlace, 0f);
            contextPlace.y = HintLayout.contextTop(anchorY, height, zonePresent, zoneAnchorY, zoneHeight,
                contextFont.getCapHeight(), zoneFont.getCapHeight(), logicalHeight);
            contextTop = logicalHeight - contextPlace.y;
            contextBottom = contextTop + height;
        }

        previousProjection.set(batch.getProjectionMatrix());
        batch.setProjectionMatrix(textProjection);
        if (zoneShown) draw(batch, zoneTransition, zonePlace, zoneFont, ZONE_WIDTH);
        if (contextShown) draw(batch, hintTransition, contextPlace, contextFont, CONTEXT_WIDTH);
        batch.setProjectionMatrix(previousProjection);
    }

    /**
     * {@code top}, or the nearest place below it where a box {@code height} px high covers neither hint of this frame ({@link HintLayout#clearTop});
     * the label above the hero is never over the zone message, so it is asked second. Valid only in a frame that drew the HUD.
     */
    public float clearOfHints(float top, float height) {
        float y = zoneBottom > 0 ? HintLayout.clearTop(top, height, zoneTop, zoneBottom) : top;
        return contextBottom > 0 ? HintLayout.clearTop(y, height, contextTop, contextBottom) : y;
    }

    /** Sets the label's left x and top edge at its world anchor; returns the anchor's screen y. */
    private float place(Vector2 anchor, float height, BitmapFont font, float width, OrthographicCamera camera, Vector2 out, float lift) {
        hintScreen.set(anchor.x, anchor.y, 0);
        camera.project(hintScreen, 0, 0, logicalWidth, logicalHeight);
        hintScreen.y += lift;
        out.set(Math.max(HintLayout.SIDE_MARGIN, Math.min(logicalWidth - width - HintLayout.SIDE_MARGIN, hintScreen.x - width / 2)),
            HintLayout.top(hintScreen.y, height, font.getCapHeight(), logicalHeight));
        return hintScreen.y;
    }

    private void draw(Batch batch, HintTransition transition, Vector2 place, BitmapFont font, float width) {
        hintColor.a = hintShadow.a = transition.alpha();
        float y = place.y - transition.offsetY(); // Text projection is Y-up, slide offset is Y-down.
        // Glyph colours are fixed when a layout is built, so build them after the alpha is set.
        shadowLayout.setText(font, transition.text(), hintShadow, width, Align.center, true);
        textLayout.setText(font, transition.text(), hintColor, width, Align.center, true);
        font.draw(batch, shadowLayout, place.x + TEXT_SHADOW_OFFSET, y - TEXT_SHADOW_OFFSET);
        font.setColor(Color.WHITE);
        font.draw(batch, textLayout, place.x, y);
    }
}
