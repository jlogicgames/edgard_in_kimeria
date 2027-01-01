package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Align;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.effects.VideoFilter;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.DevKey;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import com.jlogicsoftware.kimeria.testsupport.MetricsFont;
import com.jlogicsoftware.kimeria.testsupport.NoopBatch;
import com.jlogicsoftware.kimeria.world.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/** The list of the debug keys that {@code ~} shows in a developer run (#1291). */
class DevKeyListTest {
    private static final float W = 640, H = 360;
    private final HeadlessLevelHarness harness = new HeadlessLevelHarness();

    @BeforeEach void setUp() { harness.setUp(); harness.font = new MetricsFont(FontSizes.LABEL); }
    @AfterEach void tearDown() { VideoFilter.set(VideoPalette.OFF, false, VideoText.OFF); harness.restoreGlobals(); }

    /** Counts the plates and the blocks of words a frame of the list puts on the screen, and draws none of them. */
    private static final class Counting extends Overlay {
        int plates, blocks;
        float top;
        Counting(HeadlessLevelHarness harness) { super(harness.assets(), W, H, null); }
        @Override public void panel(Batch batch, float x, float y, float w, float h, float alpha) { plates++; top = y; }
        @Override public void flushText(Batch batch) { blocks += queuedBlocks(); beginFrame(); }
    }

    private KimeriaGame game(boolean debug, Overlay overlay) throws Exception {
        KimeriaGame game = new KimeriaGame(false, debug);
        set(game, "overlay", overlay);
        set(game, "hud", new Hud(harness.assets(), harness.game(), W, H));
        return game;
    }

    private static void set(KimeriaGame game, String name, Object value) throws Exception {
        Field field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(game, value);
    }

    /** One frame: {@code key} goes down, the game polls its debug keys and draws the list. Returns whether it was drawn. */
    private boolean shownAfter(KimeriaGame game, Counting overlay, int key) throws Exception {
        harness.pressed.clear();
        harness.pressed.add(key);
        call(game, "handleDevHotkeys");
        harness.pressed.clear();
        overlay.plates = overlay.blocks = 0;
        Method draw = KimeriaGame.class.getDeclaredMethod("renderDevKeys", Batch.class);
        draw.setAccessible(true);
        draw.invoke(game, (Batch) null);
        assertEquals(overlay.plates * DevKeyList.COLUMNS, overlay.blocks, "the plate and its words come together");
        return overlay.plates > 0;
    }

    private static void call(KimeriaGame game, String name) throws Exception {
        Method method = KimeriaGame.class.getDeclaredMethod(name);
        method.setAccessible(true);
        method.invoke(game);
    }

    @Test void theTildeKeyOpensAndClosesTheListInADeveloperRun() throws Exception {
        Counting overlay = new Counting(harness);
        KimeriaGame game = game(true, overlay);
        assertFalse(shownAfter(game, overlay, Input.Keys.A), "closed at the start");
        assertTrue(shownAfter(game, overlay, Input.Keys.GRAVE));
        assertTrue(shownAfter(game, overlay, Input.Keys.F1), "another key leaves it open");
        assertFalse(shownAfter(game, overlay, Input.Keys.GRAVE));
    }

    @Test void aBuildHandedOutDoesNothingOnTheTildeKey() throws Exception {
        Counting overlay = new Counting(harness);
        assertFalse(shownAfter(game(false, overlay), overlay, Input.Keys.GRAVE));
    }

    /** A key added to the table without an action would be listed and do nothing. */
    @Test void everyKeyOfTheTableHasAnAction() throws Exception {
        Counting overlay = new Counting(harness);
        KimeriaGame game = game(true, overlay);
        for (DevKey key : DevKey.ALL) shownAfter(game, overlay, key.code);
        assertTrue(game.debugDraw());
        assertTrue(game.invulnerable());
    }

    @Test void everyKeyOfTheTableHasItsLineAndNoKeyStandsTwice() {
        List<String> lines = lines(false, false);
        assertEquals(DevKey.ALL.length, lines.size());
        Set<Integer> codes = new HashSet<>();
        for (int i = 0; i < DevKey.ALL.length; i++) {
            DevKey key = DevKey.ALL[i];
            assertTrue(lines.get(i).startsWith(key.key + " " + key.action), lines.get(i));
            assertTrue(codes.add(key.code), key + " shares its key");
        }
    }

    @Test void theColliderAndInvulnerabilityLinesSayWhetherTheyAreOn() {
        assertEquals(List.of("F1 colliders: off", "F2 invulnerable: off"), lines(false, false).subList(1, 3));
        assertEquals(List.of("F1 colliders: on", "F2 invulnerable: off"), lines(true, false).subList(1, 3));
        assertEquals(List.of("F1 colliders: off", "F2 invulnerable: on"), lines(false, true).subList(1, 3));
    }

    private static List<String> lines(boolean colliders, boolean invulnerable) {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < DevKeyList.COLUMNS; i++) lines.addAll(Arrays.asList(DevKeyList.columnText(i, colliders, invulnerable).split("\n")));
        return lines;
    }

    /** In the real font: under the row of icons, the boss bar and the pause button, inside the picture, each line in its own column, every glyph baked. */
    @Test void theListCoversNoHudLineAndItsLinesFit() {
        assertTrue(DevKeyList.TOP > Hud.TOP_ROW_BOTTOM && DevKeyList.BOSS_TOP > BossHud.BOTTOM, "under the HUD's rows: " + DevKeyList.TOP);
        assertTrue(DevKeyList.TOP >= TouchControls.PAUSE_Y + TouchControls.PAUSE_HIT_RADIUS, "under the pause button");
        assertTrue(DevKeyList.BOSS_TOP + DevKeyList.HEIGHT < Hud.ROOM_LABEL_TOP && DevKeyList.WIDTH <= W, "inside the picture, over the room label");
        BitmapFont font = new MetricsFont(FontSizes.LABEL);
        assertEquals(FontSizes.TEXT_LINE, font.getLineHeight(), 0.01f);
        for (String line : lines(false, false)) {
            for (int c = 0; c < line.length(); c++) assertTrue(font.getData().hasGlyph(line.charAt(c)), "no glyph for '" + line.charAt(c) + "'");
            float width = new GlyphLayout(font, line, Color.WHITE, 0f, Align.left, false).width;
            assertTrue(width < DevKeyList.COLUMN_WIDTH, line + " is " + width + " px wide");
        }
    }

    /** A hero whose two hints are fixed texts at fixed places. */
    private static final class Hinted extends Player {
        private final String zone, context;
        private final float zoneY, contextY;
        Hinted(HeadlessLevelHarness harness, String zone, float zoneY, String context, float contextY) {
            super(harness.assets(), harness.game(), 0, 0);
            this.zone = zone; this.zoneY = zoneY; this.context = context; this.contextY = contextY;
        }
        @Override public String zoneHint() { return zone; }
        @Override public String contextHint() { return context; }
        @Override public void zoneHintPosition(Vector2 out) { out.set(W / 2, zoneY); }
        @Override public void contextHintPosition(Vector2 out) { out.set(W / 2, contextY); }
    }

    /** Where the open list stands in a frame of play in {@code level} with the hints of {@code hero} (null: none) drawn before it. */
    private float topInPlay(Level level, Player hero) throws Exception {
        Counting overlay = new Counting(harness);
        KimeriaGame game = game(true, overlay);
        set(game, "level", level);
        Field state = KimeriaGame.class.getDeclaredField("uiState");
        for (Object value : state.getType().getEnumConstants()) if (value.toString().equals("PLAYING")) set(game, "uiState", value);
        Hud hud = new Hud(harness.assets(), harness.game(), W, H);
        set(game, "hud", hud);
        OrthographicCamera camera = new OrthographicCamera();
        camera.setToOrtho(true, W, H);
        camera.update();
        NoopBatch batch = new NoopBatch();
        for (int i = 0; hero != null && i < 120; i++) {
            hud.render(batch, null, false, null, "");
            hud.renderInteractionHint(batch, hero, camera, 1 / 60f);
        }
        assertTrue(shownAfter(game, overlay, Input.Keys.GRAVE));
        float shown = overlay.top;
        hud.render(batch, null, false, null, ""); // the next frame draws no hint: a fade
        shownAfter(game, overlay, Input.Keys.A);
        assertEquals(level.boss() != null ? DevKeyList.BOSS_TOP : DevKeyList.TOP, overlay.top, "no hint is left from an earlier frame");
        return shown;
    }

    @Test void theListStandsClearOfTheBossBarAndOfBothHints() throws Exception {
        Level room = harness.room("forest-1", "forest-1-mob");
        assertEquals(DevKeyList.TOP, topInPlay(room, null));
        assertEquals(DevKeyList.BOSS_TOP, topInPlay(harness.room("forest-4", "forest-boss"), null));
        assertEquals(DevKeyList.TOP, topInPlay(room, new Hinted(harness, "One line", 166, "", 0)), "a low message leaves it alone");
        String twoLines = "Use the lever to move the ladder\nand the platform";
        float underZone = topInPlay(room, new Hinted(harness, twoLines, 104, "", 0));
        assertTrue(underZone > 104 && underZone < 150, "under a message of two lines: " + underZone);
        float underLabel = topInPlay(room, new Hinted(harness, "", 0, "Fireball inventory full", 72));
        assertTrue(underLabel > 82 && underLabel < 100, "under the label of a hero high in the room: " + underLabel);
        assertTrue(topInPlay(room, new Hinted(harness, twoLines, 104, "Fireball inventory full", 72)) > underZone, "under both");
    }

    /** The list keeps its place over a low zone message and goes under one that stands where it would be, as the two-line lessons of forest-0 do. */
    @Test void theListGoesUnderAMessageItWouldCover() {
        assertEquals(DevKeyList.TOP, HintLayout.clearTop(DevKeyList.TOP, DevKeyList.HEIGHT, 94, 114), "one line, 94 px down");
        float moved = HintLayout.clearTop(DevKeyList.TOP, DevKeyList.HEIGHT, 64, 114);
        assertTrue(moved > 114 && moved + DevKeyList.HEIGHT < 200, "two lines, 64 px down: " + moved);
        assertEquals(DevKeyList.BOSS_TOP, HintLayout.clearTop(DevKeyList.BOSS_TOP, DevKeyList.HEIGHT, 50, 70), "a message above it");
    }

    /** A debug key read past the table would be missing from the list: no other class of the game names an F key or the grave key. */
    @Test void onlyTheTableNamesADebugKey() throws IOException {
        Pattern named = Pattern.compile("Keys\\.(F\\d+|GRAVE)\\b");
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            List<Path> sources = files.filter(file -> file.toString().endsWith(".java")).toList();
            assertFalse(sources.isEmpty());
            for (Path file : sources)
                assertEquals(file.endsWith("DevKey.java"), named.matcher(Files.readString(file)).find(), file.toString());
        }
    }
}
