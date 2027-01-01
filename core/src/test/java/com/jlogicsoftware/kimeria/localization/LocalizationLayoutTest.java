package com.jlogicsoftware.kimeria.localization;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.effects.VideoPalette;
import com.jlogicsoftware.kimeria.effects.VideoText;
import com.jlogicsoftware.kimeria.ui.BookCover;
import com.jlogicsoftware.kimeria.ui.BookPage;
import com.jlogicsoftware.kimeria.ui.BossHud;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.FontSizes;
import com.jlogicsoftware.kimeria.ui.HealerDialogue;
import com.jlogicsoftware.kimeria.ui.HealerDialogueView;
import com.jlogicsoftware.kimeria.ui.HintLayout;
import com.jlogicsoftware.kimeria.ui.IntroBook;
import com.jlogicsoftware.kimeria.ui.IntroPages;
import com.jlogicsoftware.kimeria.ui.TaleSpreads;
import com.jlogicsoftware.kimeria.ui.ControlsView;
import com.jlogicsoftware.kimeria.ui.Hud;
import com.jlogicsoftware.kimeria.ui.Menu;
import com.jlogicsoftware.kimeria.ui.MenuItem;
import com.jlogicsoftware.kimeria.ui.Overlay;
import com.jlogicsoftware.kimeria.ui.RotatePrompt;
import com.jlogicsoftware.kimeria.ui.TouchLayout;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Real shipped font metrics, without GPU textures. Rendering itself is checked separately. */
class LocalizationLayoutTest {
    private static class MetricsFont extends BitmapFont {
        MetricsFont(int size) {
            super(new BitmapFontData(new HeadlessFiles().internal("fonts/generated/KimeriaChip-" + size + ".fnt"), false),
                new TextureRegion(), true);
        }
        @Override protected void load(BitmapFontData data) { /* Metrics require no texture UVs. */ }
    }

    private static float height(BitmapFont font, String text, float width) {
        return new GlyphLayout(font, text, Color.WHITE, width, Align.center, true).height;
    }

    /** Wrapped line count (not a pixel threshold: the two-line limit must not depend on the font size). */
    /** The height of a setting's row: its name's lines and one more for its value. */
    private static float setting(BitmapFont font, Language language, Msg name, float rowH) {
        return BookPage.rowHeight(rowH, lines(font, name.t(language), BookPage.ROW_TEXT_W) + 1);
    }

    private static int lines(BitmapFont font, String text, float width) {
        return new GlyphLayout(font, text, Color.WHITE, width, Align.center, true).runs.size;
    }

    /** #1227, D328: a healer's line in the book fills the same number of leaves in every language, one for each page of the dialogue. */
    @Test void everyPageOfTheHealersPiecesHasItsLeafInEveryLanguage() {
        for (int entry = TaleSpreads.FAIRY; entry <= TaleSpreads.THREAD_BOSS; entry++)
            for (Language language : Language.values()) {
                String[] leaves = TaleSpreads.entryLeaves(entry, language);
                StringBuilder told = new StringBuilder(), book = new StringBuilder();
                for (Msg line : Msg.values()) if (TaleSpreads.entryOfLine(line) == entry) for (String page : line.t(language).split("\n\n")) told.append(page).append('|');
                for (String leaf : leaves) book.append(leaf).append('|');
                assertEquals(sorted(told), sorted(book), language.code() + " entry " + entry + ": the book has every page once");
            }
    }

    private static List<String> sorted(StringBuilder pages) { return java.util.Arrays.stream(pages.toString().split("\\|")).sorted().toList(); }

    /** #920, D215: every numbered leaf of the book ends above its page number, in every language, with the real story font. */
    @Test void theTextOfANumberedLeafEndsAboveItsPageNumberInEveryLanguage() {
        var previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        GdxNativesLoader.load();
        try {
            Overlay overlay = new Overlay(new Assets() {
                @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            }, 640, 360, null);
            assertTrue(IntroPages.NUMBERED_BOTTOM < IntroBook.NUMBER_TOP);
            float lowest = 0f;
            for (int mask : new int[]{TaleSpreads.ALL_MASK, TaleSpreads.ALL_MASK & ~TaleSpreads.bit(TaleSpreads.THREAD)}) // the thread's two ways
                for (Language language : Language.values()) for (int leaf = 0; leaf < TaleSpreads.bookLeafCount(); leaf++) {
                    IntroPages pages = IntroPages.ofLeaves(new String[]{TaleSpreads.leafText(mask, leaf, language)},
                        p -> overlay.storyHeight(p, IntroBook.COLUMN_WIDTH), IntroPages.TEXT_TOP, IntroBook.PARAGRAPH_GAP);
                    lowest = Math.max(lowest, pages.bottom(0));
                    assertTrue(pages.bottom(0) <= IntroPages.NUMBERED_BOTTOM,
                        language.code() + " page " + (leaf + 1) + " ends at " + pages.bottom(0));
                }
            System.out.printf("NUMBERED LEAVES: the lowest text ends at %.1f, limit %.1f, number at %.1f%n", lowest, IntroPages.NUMBERED_BOTTOM,
                IntroBook.NUMBER_TOP);
        } finally { Gdx.files = previous; }
    }

    /** BossHud centres the label over the frame; the elixir icon sits on the same row, ELIXIR_OFFSET (176 px) in. */
    @Test void bossHudLabelEndsBeforeTheElixirIconInEveryLanguage() {
        var previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        GdxNativesLoader.load();
        try {
            BitmapFont label = new MetricsFont(FontSizes.LABEL);
            {
                for (Language language : Language.values()) {
                    String text = Msg.BOSS.t(language);
                    float width = new GlyphLayout(label, text).width;
                    float end = Math.round((BossHud.FRAME_WIDTH - width) / 2f) + width;
                    assertTrue(end <= BossHud.ELIXIR_OFFSET, language.code() + " boss label \"" + text + "\" is " + width + " px wide, centred it ends at " + end + " px; the elixir icon starts at " + BossHud.ELIXIR_OFFSET + " px");
                }
            }
        } finally {
            Gdx.files = previous;
        }
    }

    /** D185: the one face's sizes must fit every box in five languages. */
    @Test void localizedTextFitsActualMenusDialogueHelpAndTouchBounds() {
        var previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        GdxNativesLoader.load();
        try {
            BitmapFont body = new MetricsFont(FontSizes.BODY), dialogue = new MetricsFont(FontSizes.DIALOGUE),
                hint = new MetricsFont(FontSizes.LABEL), rotate = new MetricsFont(FontSizes.ROTATE_PROMPT), title = new MetricsFont(FontSizes.TITLE),
                zone = new MetricsFont(FontSizes.ZONE), context = new MetricsFont(FontSizes.LABEL);
            Assets assets = new Assets() {
                @Override public BitmapFont font(int size) { return new MetricsFont(size); }
            };
            Overlay overlay = new Overlay(assets, 640, 360, null);
            for (Language language : Language.values()) {
                String prefix = language.code() + " ";
                assertTrue(new GlyphLayout(title, Msg.LOADING.t(language)).width <= 608, prefix + "loading");
                // The book (#903, D217): every heading is one line of its column and every plain row one line beside the arms.
                for (Msg message : new Msg[]{Msg.TITLE, Msg.NEW_GAME, Msg.OPTIONS, Msg.VIDEO, Msg.AUDIO, Msg.ASSIST, Msg.ABOUT, Msg.RIGHT_HAND, Msg.LEFT_HAND})
                    assertTrue(new GlyphLayout(title, message.t(language)).width <= BookPage.WIDTH, prefix + message);
                for (Msg message : new Msg[]{Msg.CONTINUE, Msg.NEW_GAME, Msg.CONFIRM, Msg.CANCEL, Msg.ABOUT, Msg.OPTIONS, Msg.ASSIST,
                    Msg.EXIT, Msg.BACK, Msg.CONTROLS, Msg.VIDEO, Msg.AUDIO, Msg.RESUME, Msg.EXIT_TO_MENU})
                    assertTrue(new GlyphLayout(title, message.t(language)).width <= BookPage.ROW_TEXT_W, prefix + message);
                assertTrue(new GlyphLayout(title, Msg.PLAY.t(language)).width <= BookCover.TITLE_WIDTH, prefix + "play");
                assertTrue(BookPage.CONFIRM_TEXT_TOP + lines(body, Msg.NEW_GAME_CONFIRMATION.t(language), BookPage.WIDTH) * FontSizes.TEXT_LINE
                    <= BookPage.BOTTOM, prefix + "confirmation");
                // A setting's row: its name on two lines at most, no word broken, and its value on one line under it.
                for (Msg name : new Msg[]{Msg.LANGUAGE_LABEL, Msg.DISPLAY_LABEL, Msg.SOUND_LABEL, Msg.MUSIC_LABEL, Msg.LEFT_HANDED_LABEL,
                    Msg.LONGER_TRAP_WARNINGS, Msg.SCREEN_SHAKE, Msg.INSTANT_TEXT, Msg.VIDEO_COLOURS, Msg.VIDEO_CRT, Msg.VIDEO_TEXT_FILTER}) {
                    String[] values = name == Msg.LANGUAGE_LABEL ? new String[]{language.nativeName()}
                        : name == Msg.DISPLAY_LABEL ? new String[]{Msg.FULLSCREEN.t(language), Msg.WINDOWED.t(language)}
                        : name == Msg.VIDEO_COLOURS ? Arrays.stream(VideoPalette.values()).map(v -> v.label().t(language)).toArray(String[]::new)
                        : name == Msg.VIDEO_TEXT_FILTER ? Arrays.stream(VideoText.values()).map(v -> v.label().t(language)).toArray(String[]::new)
                        : name == Msg.SOUND_LABEL || name == Msg.MUSIC_LABEL ? new String[]{"100%", "50%", Msg.OFF.t(language)} // the levels (#969)
                        : new String[]{Msg.ON.t(language), Msg.OFF.t(language)};
                    for (String value : values)
                        assertTrue(new GlyphLayout(title, value).width <= BookPage.ROW_TEXT_W, prefix + name + " / " + value);
                    assertTrue(lines(title, name.t(language), BookPage.ROW_TEXT_W) <= 2, prefix + name);
                    for (String word : name.t(language).split(" "))
                        assertTrue(new GlyphLayout(title, word).width <= BookPage.ROW_TEXT_W, prefix + name + " breaks the word " + word);
                }
                // Every page's rows stay on the leaf: Options and Audio on one, Video and Accessibility across the spread.
                float options = setting(title, language, Msg.LANGUAGE_LABEL, BookPage.ROW_TIGHT_H) + BookPage.SETTING_GAP + 5 * BookPage.ROW_TIGHT_H;
                float audio = setting(title, language, Msg.SOUND_LABEL, BookPage.ROW_H) + setting(title, language, Msg.MUSIC_LABEL, BookPage.ROW_H)
                    + 2 * BookPage.SETTING_GAP + BookPage.ROW_H;
                for (float height : new float[]{options, audio, 5 * BookPage.ROW_H})
                    assertTrue(BookPage.centredTop(height) >= BookPage.TOP && BookPage.centredTop(height) + height <= BookPage.BOTTOM, prefix + "rows " + height);
                Msg[][] spread = {{Msg.DISPLAY_LABEL, Msg.VIDEO_COLOURS, Msg.VIDEO_CRT, Msg.VIDEO_TEXT_FILTER}, {Msg.VIDEO_COLOURS, Msg.VIDEO_CRT, Msg.VIDEO_TEXT_FILTER},
                    {Msg.LONGER_TRAP_WARNINGS, Msg.SCREEN_SHAKE, Msg.INSTANT_TEXT}};
                for (Msg[] page : spread) {
                    float left = BookPage.SPREAD_ROWS_TOP, right = BookPage.SPREAD_ROWS_TOP + BookPage.ROW_H; // Back
                    for (int row = 0; row < page.length; row++) {
                        if (row < BookPage.SPREAD_LEFT_ROWS)
                            left += setting(title, language, page[row], BookPage.ROW_H) + (row + 1 < BookPage.SPREAD_LEFT_ROWS ? BookPage.SETTING_GAP : 0f);
                        else right += setting(title, language, page[row], BookPage.ROW_H) + BookPage.SETTING_GAP; // Back follows
                    }
                    assertTrue(left <= BookPage.BOTTOM && right <= BookPage.BOTTOM, prefix + page[0] + " page ends at " + left + " / " + right);
                }
                assertTrue(ControlsView.ROWS_TOP + setting(title, language, Msg.LEFT_HANDED_LABEL, BookPage.ROW_FOOT_H) <= BookPage.BOTTOM, prefix + "left-handed row");
                assertTrue(height(dialogue, Msg.HEALER.t(language), 100) <= 20, prefix + "speaker name");
                assertTrue(new GlyphLayout(body, language.nativeName()).width <= 260, prefix + "language name");
                assertTrue(height(hint, Msg.MENU_HINT.t(language), 608) <= 26, prefix + "menu hint");
                assertTrue(height(hint, Msg.MENU_HINT_GAMEPAD.t(language), 608) <= 26, prefix + "gamepad menu hint");
                for (Msg line : new Msg[]{Msg.MENU_HINT_FULLSCREEN, Msg.MENU_HINT_GAMEPAD_FULLSCREEN}) { // D335: one line, clear of the bookmark and the edge
                    float width = new GlyphLayout(hint, line.t(language)).width, middle = BookPage.LONG_KEYS_X;
                    assertTrue(middle - width / 2 >= BookPage.TASSEL_RIGHT + 6 && middle + width / 2 <= 640 - 16, prefix + line + " is " + width + " px wide");
                }
                assertTrue(lines(context, Msg.FIREBALL_STOCK_FULL.t(language), Hud.CONTEXT_WIDTH) <= 2, prefix + "full ammunition hint");
                // Map-authored tutorial hints (#249: 39 px, 608 px wide) must stay within two lines.
                for (Msg message : new Msg[]{Msg.HINT_TUTORIAL_WALK, Msg.HINT_TUTORIAL_WALK_TOUCH, Msg.HINT_LEVER_TORCH, Msg.HINT_LEVER_EXIT,
                    Msg.HINT_LADDER_LEVER, Msg.HINT_LADDER_CLIMB, Msg.HINT_LADDER_EXIT,
                    Msg.HINT_WALL_LEVER, Msg.HINT_WALL_PASS, Msg.HINT_PLATFORM_LEVER, Msg.HINT_PLATFORM_RIDE,
                    Msg.HINT_STONE_THROW, Msg.HINT_STONE_EXIT, Msg.HINT_STONE_ACROSS,
                    Msg.HINT_TRAP_PLATFORM, Msg.HINT_TRAP_STUMP,
                    Msg.HINT_LADDER_ROOT, Msg.HINT_WALL_BRANCH, Msg.HINT_PLATFORM_STONE, Msg.HINT_STONE_STUMP})
                    assertTrue(lines(zone, message.t(language), Hud.ZONE_WIDTH) <= 2, prefix + message);
                // Spoken healer/player lines are measured against the actual two-thirds regions
                // and frame-derived height in HealerDialogueTest, including every typed dialogue key.
                for (Msg message : new Msg[]{Msg.HEALER_RETURN, Msg.HEALER_BREW, Msg.HEALER_BUY_FIREBALLS, Msg.HEALER_FIGHT, Msg.HEALER_RETRY_GO_BACK, Msg.HEALER_RETRY_FIGHT_ON})
                    assertTrue(new GlyphLayout(dialogue, message.t(language)).width <= 512, prefix + message);
                // D138 (#492): the touch buttons carry pictograms, so the only touch text is the portrait strip's rotate prompt (D140, #493):
                // at most two lines in the strip's 360 units minus the side margins, at the prompt's own large size.
                assertTrue(lines(rotate, Msg.ROTATE_HINT.t(language), RotatePrompt.TEXT_WIDTH) <= 2, prefix + "rotate prompt");
                // About (D135, #901, on the book since #903): the story and the play on the left leaf, the rest and the rules on the
                // right one, above its Back row.
                assertTrue(BookPage.ABOUT_TEXT_TOP + FontSizes.TEXT_LINE * (lines(body, Msg.ABOUT_GAME_STORY.t(language), BookPage.WIDTH)
                    + lines(body, Msg.ABOUT_GAME_PLAY.t(language), BookPage.WIDTH)) + BookPage.ABOUT_GAP <= BookPage.BOTTOM, prefix + "about, left");
                assertTrue(BookPage.ABOUT_RIGHT_TOP + FontSizes.TEXT_LINE * (lines(body, Msg.ABOUT_GAME_MORE.t(language), BookPage.WIDTH)
                    + lines(body, Msg.ABOUT_RULES.t(language), BookPage.WIDTH)) + BookPage.ABOUT_GAP <= BookPage.ABOUT_BACK_TOP, prefix + "about, right");
                // Controls (D135): the touch preview's button and stick labels; the tables are measured in ControlsViewTest.
                for (Msg message : new Msg[]{Msg.ATTACK, Msg.FIREBALL, Msg.JUMP})
                    assertTrue(lines(body, message.t(language), ControlsView.BUTTON_LABEL_W) <= 1, prefix + message);
                assertTrue(lines(body, Msg.STICK.t(language), ControlsView.STICK_LABEL_W) <= 1, prefix + "stick label");
                // The pause menu is a page of the book (D326): its rows stay on the right leaf, and the "new" mark (D199) beside the tale's.
                MenuItem tale = new MenuItem(Msg.TALE_SO_FAR.t(language), () -> {});
                Menu pause = new Menu(null, null, List.of(new MenuItem(Msg.RESUME.t(language), () -> {}), new MenuItem(Msg.RESTART_LEVEL.t(language), () -> {}),
                    tale, new MenuItem(Msg.EXIT_TO_MENU.t(language), () -> {})), null);
                float rows = overlay.pageRowsHeight(pause, 0, BookPage.ROW_H);
                assertTrue(BookPage.centredTop(rows) >= BookPage.TOP && BookPage.centredTop(rows) + rows <= BookPage.BOTTOM, prefix + "pause rows " + rows);
                for (String word : Msg.RESTART_LEVEL.t(language).split(" "))
                    assertTrue(new GlyphLayout(title, word).width <= BookPage.ROW_TEXT_W, prefix + "restart breaks the word " + word);
                float markRight = BookPage.RIGHT + BookPage.ROW_INDENT + overlay.newMarkRight(tale);
                assertTrue(markRight <= IntroBook.SPINE_X + IntroBook.LEAF_WIDTH - 8f, prefix + "the mark stays on the leaf, 8 px inside its edge: " + markRight);
            }
        } finally { Gdx.files = previous; }
    }

    /**
     * #903, D217: the meeting before the boss in every language, at the story's size: each count fits under its icon, the words of
     * the payment fit under the icons on the left leaf, and every choice fits its row on the right leaf beside the arms.
     */
    @Test void ingredientCountsPaymentAndChoicesFitTheirLeaves() {
        var previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        GdxNativesLoader.load();
        try {
            BitmapFont dialogue = new MetricsFont(FontSizes.DIALOGUE);
            for (int row = 0; row < HealerDialogueView.ROWS; row++) {
                String text = HealerDialogueView.countText(row, true, false, 99, 99); // two digits each; the maps hold 6 coins at most
                assertTrue(new GlyphLayout(dialogue, text).width <= HealerDialogueView.COUNT_W, text + " under its icon");
            }
            float capital = FontSizes.CAP_HEIGHT * FontSizes.DIALOGUE / (float) FontSizes.TEXT;
            assertTrue(HealerDialogueView.CHECKLIST_Y + HealerDialogueView.ROW_ICON <= HealerDialogueView.PAID_TOP, "the words stand under the icons");
            for (Language language : Language.values()) {
                GlyphLayout paid = new GlyphLayout(dialogue, Msg.PAID.t(language), Color.WHITE, BookPage.WIDTH, Align.center, true);
                assertTrue(paid.width <= BookPage.WIDTH + 1, language.code() + " paid message width");
                float paidBottom = HealerDialogueView.PAID_TOP + (paid.runs.size - 1) * FontSizes.LARGE_LINE + capital;
                assertTrue(paidBottom <= BookPage.BOTTOM, language.code() + " the payment's words end on the page: " + paidBottom);
                for (Msg message : new Msg[]{Msg.HEALER_RETURN, Msg.HEALER_BREW, Msg.HEALER_BUY_FIREBALLS, Msg.HEALER_FIGHT, Msg.HEALER_RETRY_GO_BACK, Msg.HEALER_RETRY_FIGHT_ON}) {
                    String text = message == Msg.HEALER_BUY_FIREBALLS ? HealerDialogueView.choiceText(HealerDialogue.Choice.FIREBALLS, language, 99) : message.t(language); // the price follows the words (D304)
                    GlyphLayout label = new GlyphLayout(dialogue, text, Color.WHITE, HealerDialogueView.CHOICE_TEXT_W, Align.left, true);
                    assertTrue(label.width <= HealerDialogueView.CHOICE_TEXT_W + 1 && label.runs.size <= 3, language.code() + " " + message + " lines: " + label.runs.size);
                    // Three rows of the leaf (the way back, the fireballs, the fight) are 84 px apart: three lines of the label fit one.
                    float height = (label.runs.size - 1) * FontSizes.LARGE_LINE + capital;
                    assertTrue(height + 2f <= HealerDialogueView.CHOICE_STEP_OF_THREE, language.code() + " " + message + " fits a row of three: " + height);
                }
            }
        } finally { Gdx.files = previous; }
    }

    /**
     * #211: the zone message (anchored 30% down the 368 px room, two lines at most, #249: 39 px font, 608 px wide) and the widest
     * contextual stack of every language, for keyboard, gamepad (both handedness) and touch wording, on screen
     * together. Hero standing (head at world y 272) or at a jump apex (58 px higher), label anchor 12 px below
     * the head, camera 0 and 8 px down. The placed label must clear the message by the gap as rectangles.
     */
    @Test void zoneMessageAndTheWidestContextualLabelNeverOverlapInAnyLanguageOrDevice() {

        var previous = Gdx.files;
        Gdx.files = new HeadlessFiles();
        GdxNativesLoader.load();
        try {
            BitmapFont zone = new MetricsFont(FontSizes.ZONE), contextFont = new MetricsFont(FontSizes.LABEL);
            float cap = contextFont.getCapHeight(), zoneCap = zone.getCapHeight(), zoneWorldY = 368 * .3f;
            for (Language language : Language.values()) {
                String up = Msg.UP.t(language), down = Msg.DOWN.t(language);
                for (String[] device : new String[][]{
                    {"W", "S", "K", "L"}, {"Up", "Down", "X", "C"}, // keyboard, default / left-handed
                    {Msg.LEFT_STICK.t(language) + " " + up, Msg.LEFT_STICK.t(language) + " " + down, "X/B", "Y"},
                    {Msg.RIGHT_STICK.t(language) + " " + up, Msg.RIGHT_STICK.t(language) + " " + down, Msg.DPAD_ACTION.t(language), Msg.DPAD_UP.t(language)},
                    {"", "", "", ""}}) { // touch (D138): no binding, the label says only what happens
                    String[] binding = new String[4];
                    for (int i = 0; i < binding.length; i++) binding[i] = device[i].isEmpty() ? "" : device[i] + ": ";
                    String lever = binding[0] + Msg.TURN_OFF.t(language) + " - " + Msg.LEVER.t(language);
                    String pickup = binding[0] + Msg.PICK_UP.t(language) + " - " + Msg.STONE.t(language);
                    String flower = binding[0] + Msg.LIGHT_UP.t(language) + " - " + Msg.FERN_FLOWER.t(language); // D350
                    String place = binding[1] + Msg.PUT_DOWN.t(language) + " - " + Msg.PLACE_BLOCKED.t(language);
                    String ranged = binding[3] + Msg.THROW.t(language);
                    String ladder = binding[0] + Msg.CLIMB.t(language) + "\n" + binding[1] + Msg.CLIMB_DOWN.t(language);
                    for (String context : new String[]{lever, flower, pickup, ladder, Msg.FIREBALL_STOCK_FULL.t(language),
                        lever + "\n" + place + "\n" + ranged}) {
                        for (Msg message : new Msg[]{Msg.HINT_TUTORIAL_WALK, Msg.HINT_TUTORIAL_WALK_TOUCH, Msg.HINT_LEVER_TORCH, Msg.HINT_LEVER_EXIT,
                            Msg.HINT_LADDER_LEVER, Msg.HINT_LADDER_CLIMB, Msg.HINT_LADDER_EXIT,
                            Msg.HINT_WALL_LEVER, Msg.HINT_WALL_PASS, Msg.HINT_PLATFORM_LEVER, Msg.HINT_PLATFORM_RIDE,
                            Msg.HINT_STONE_THROW, Msg.HINT_STONE_EXIT, Msg.HINT_STONE_ACROSS,
                            Msg.HINT_TRAP_PLATFORM, Msg.HINT_TRAP_STUMP,
                    Msg.HINT_LADDER_ROOT, Msg.HINT_WALL_BRANCH, Msg.HINT_PLATFORM_STONE, Msg.HINT_STONE_STUMP}) {
                            float contextHeight = height(contextFont, context, Hud.CONTEXT_WIDTH), zoneHeight = height(zone, message.t(language), Hud.ZONE_WIDTH);
                            for (float cameraY : new float[]{0, 8}) for (float contextWorldY : new float[]{284, 284 - 58}) {
                                String where = language.code() + " " + message + " / " + context.replace('\n', '|')
                                    + " cameraY=" + cameraY + " anchor=" + contextWorldY;
                                float zoneAnchor = 360 - (zoneWorldY - cameraY), contextAnchor = 360 - (contextWorldY - cameraY);
                                float zoneTop = HintLayout.top(zoneAnchor, zoneHeight, zoneCap, 360);
                                float contextTop = HintLayout.contextTop(contextAnchor, contextHeight, true, zoneAnchor, zoneHeight, cap, zoneCap, 360);
                                // Rectangles (zone 608 px, label 300 px wide): the message's bottom is above the label's top.
                                assertTrue(zoneTop - zoneHeight - contextTop >= HintLayout.GAP - .001, where);
                                assertTrue(zoneTop <= 360 - HintLayout.TOP_MARGIN, where);
                                assertTrue(contextTop - contextHeight >= 0, "label on screen: " + where);
                            }
                        }
                    }
                }
            }
        } finally { Gdx.files = previous; }
    }
}
