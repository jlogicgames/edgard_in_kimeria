package com.jlogicsoftware.kimeria.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFontCache;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.localization.Language;
import com.jlogicsoftware.kimeria.localization.Msg;

/**
 * The map of Kimeria, a spread of the book (D318): the painted picture over its two leaves, the road, the stops, the child's red
 * pencil on the way walked, Edgard as a paper figure, the bosses' paper figures (D319) and the names. The pictures and the table
 * of places are written by {@code tools/world_map.py} from {@code art/ui/map/}. A stop's index is the index of its level: 0 the healer's camp, 1 to 4 the
 * Forest's levels, then four in each land beyond. Screen coordinates, Y down. Text is cut once, at {@link #open}; a frame allocates
 * nothing.
 */
public final class WorldMap {
    public static final String SPREAD_ART = "images/ui/map/map-spread.png", MARKS_ART = "images/ui/map/map-marks.png",
        EDGARD_ART = "images/ui/map/map-edgard.png", ROAD = "images/ui/map/map-road.txt";
    private static final String BOSS_ART_PREFIX = "images/ui/map/map-", BOSS_ART_SUFFIX = ".png";
    /** Where Edgard goes when the Forest's guardian has fallen: the Swamp's first stop. */
    public static final int AFTER_FOREST = 5;
    /** The painting's place on the book: the two leaves. */
    private static final float SPREAD_X = IntroBook.SPINE_X - IntroBook.LEAF_WIDTH,
        SPREAD_WIDTH = TaleSpreads.LEAVES_PER_SPREAD * IntroBook.LEAF_WIDTH;
    private static final int SPREAD_IMAGE_SCALE = 2, MARK_SCALE = 3;
    /** A point of the table is an x and a y; a mark's line is its left edge, width and height in the sheet, a name's its centre and top. */
    private static final int XY = 2, BOSS_FIELDS = 3, BOSS_X = 1, BOSS_Y = 2, LEFT = 0, WIDTH = 1, HEIGHT = 2;
    private static final int FIRST_WORD = 1, SECOND_WORD = 2, THIRD_WORD = 3, FOURTH_WORD = 4;
    private static final float HALF = 0.5f;
    public static final float FIGURE_WIDTH = 24f, FIGURE_HEIGHT = 36f, BOSS_WIDTH = 48f, BOSS_HEIGHT = 64f;
    /** The paper figure's hop, px up, and its tilt to either side, degrees, at each step from dot to dot. */
    private static final float HOP = 2f, TILT = 4f;
    /** The cross of a stop left behind lies this far above its stone. */
    private static final float CROSS_LIFT = 1f;
    private static final float GLOW_SPEED = 3f, GLOW_MIDDLE = 0.5f, GLOW_SWING = 0.5f;
    /** The picture closes on a stop from a square this far from it on every side: more than the screen. */
    private static final float CLOSE_REACH = IntroBook.SCREEN_WIDTH;
    /** The widths of the empty places the painting leaves for a name and for the title. */
    public static final float NAME_WIDTH = 104f, TITLE_WIDTH = 116f;
    private static final Msg[] NAMES = {Msg.MAP_FOREST, Msg.MAP_SWAMP, Msg.MAP_STEPPE, Msg.MAP_FORTRESS};

    /** The table of places of {@link #ROAD}. */
    public static final class Road {
        private final IntArray stops = new IntArray(), dots = new IntArray(), legStarts = new IntArray();
        /** A stop, x and y for each boss, and its picture's name. */
        private final IntArray bosses = new IntArray();
        private final Array<String> bossNames = new Array<>();
        private final float[] nameX = new float[NAMES.length], nameTop = new float[NAMES.length];
        private float titleX, titleTop, armsX, armsTop, ribbonX, ribbonTop;
        private final int[][] marks = new int[Mark.values().length][];

        /** Reads the table; a line it does not know, or a name or mark it lacks, fails. */
        public static Road parse(String text) {
            Road road = new Road();
            int named = 0;
            for (String line : text.split("\n")) {
                String[] words = line.trim().split(" ");
                switch (words[0]) {
                    case "", "#" -> { }
                    case "stop" -> road.stops.add(number(words[FIRST_WORD]), number(words[SECOND_WORD]));
                    case "leg" -> {
                        road.legStarts.add(road.dots.size / XY);
                        for (int i = FIRST_WORD; i < words.length; i++) road.dots.add(number(words[i]));
                    }
                    case "name" -> {
                        int name = land(words[FIRST_WORD]);
                        road.nameX[name] = number(words[SECOND_WORD]);
                        road.nameTop[name] = number(words[THIRD_WORD]);
                        named++;
                    }
                    case "boss" -> {
                        road.bosses.add(number(words[FIRST_WORD]), number(words[THIRD_WORD]), number(words[FOURTH_WORD]));
                        road.bossNames.add(words[SECOND_WORD]);
                    }
                    case "title" -> { road.titleX = number(words[FIRST_WORD]); road.titleTop = number(words[SECOND_WORD]); }
                    case "arms" -> { road.armsX = number(words[FIRST_WORD]); road.armsTop = number(words[SECOND_WORD]); }
                    case "ribbon" -> { road.ribbonX = number(words[FIRST_WORD]); road.ribbonTop = number(words[SECOND_WORD]); }
                    case "mark" -> road.marks[Mark.named(words[FIRST_WORD]).ordinal()] =
                        new int[]{number(words[SECOND_WORD]), number(words[THIRD_WORD]), number(words[FOURTH_WORD])};
                    default -> throw new IllegalArgumentException("Unknown line in " + ROAD + ": " + line);
                }
            }
            road.legStarts.add(road.dots.size / XY);
            if (named != NAMES.length || road.legStarts.size != road.stopCount()) throw new IllegalArgumentException("Incomplete " + ROAD);
            for (int[] mark : road.marks) if (mark == null) throw new IllegalArgumentException("A mark is missing in " + ROAD);
            return road;
        }

        private static int number(String word) { return Integer.parseInt(word); }

        private static int land(String key) {
            for (int land = 0; land < NAMES.length; land++) if (NAMES[land].name().equals(key)) return land;
            throw new IllegalArgumentException("Unknown name " + key + " in " + ROAD);
        }

        public int stopCount() { return stops.size / XY; }
        public int stopX(int stop) { return stops.get(XY * stop); }
        public int stopY(int stop) { return stops.get(XY * stop + 1); }
        /** How many dots the leg from stop {@code leg} to the next one has. */
        public int dotCount(int leg) { return legStarts.get(leg + 1) - legStarts.get(leg); }
        public int dotX(int leg, int dot) { return dots.get(XY * (legStarts.get(leg) + dot)); }
        public int dotY(int leg, int dot) { return dots.get(XY * (legStarts.get(leg) + dot) + 1); }
        public int bossCount() { return bossNames.size; }
        public int bossStop(int boss) { return bosses.get(BOSS_FIELDS * boss); }
        public int bossX(int boss) { return bosses.get(BOSS_FIELDS * boss + BOSS_X); }
        public int bossY(int boss) { return bosses.get(BOSS_FIELDS * boss + BOSS_Y); }
        public float nameX(int land) { return nameX[land]; }
        public float nameTop(int land) { return nameTop[land]; }
        public float titleX() { return titleX; }
        public float titleTop() { return titleTop; }
        public float armsX() { return armsX; }
        public float armsTop() { return armsTop; }
        public float ribbonX() { return ribbonX; }
        public float ribbonTop() { return ribbonTop; }
    }

    /** The cells of {@link #MARKS_ART}, by their names in the table. */
    private enum Mark {
        STONE("stone"), STONE_GLOW("stone-glow"), CROSS("cross"), DOT_RED("dot-red"), DOT_INK("dot-ink"), ARMS("arms"), RIBBON("ribbon");

        private final String name;

        Mark(String name) { this.name = name; }

        static Mark named(String name) {
            for (Mark mark : values()) if (mark.name.equals(name)) return mark;
            throw new IllegalArgumentException("Unknown mark " + name);
        }
    }

    private static final Mark[] MARKS = Mark.values();

    private final Road road;
    private final IntroBook book;
    private final TextureRegion arrow;
    private final TextureRegion spread, figure;
    private final TextureRegion[] marks = new TextureRegion[MARKS.length];
    private final BitmapFontCache[] names = new BitmapFontCache[NAMES.length + 1];
    private final TextureRegion[] bosses;
    /** The one move of a boss's figure, booked from the walk's clock. */
    private final PaperMoves bossMoves = new PaperMoves(HOP, TILT);
    private boolean bossFallen;
    /** Where Edgard is drawn: his feet, and the lift and lean of a step. */
    private float feetX, feetY, tilt, hop;
    /** How wide the paper figure stands: 1 facing right, -1 facing left, between the two while it turns over. */
    private float turn = PaperMoves.RIGHT;

    private WorldMap(Road road, Language language, Overlay overlay, Assets assets) {
        this.road = road;
        this.book = new IntroBook(assets);
        this.arrow = BookNav.arrow(assets);
        this.spread = painted(assets, SPREAD_ART, 0, (int) SPREAD_WIDTH * SPREAD_IMAGE_SCALE, IntroBook.LEAF_HEIGHT * SPREAD_IMAGE_SCALE);
        this.figure = painted(assets, EDGARD_ART, 0, (int) FIGURE_WIDTH * MARK_SCALE, (int) FIGURE_HEIGHT * MARK_SCALE);
        for (Mark mark : MARKS) {
            int[] cell = road.marks[mark.ordinal()];
            marks[mark.ordinal()] = painted(assets, MARKS_ART, cell[LEFT], cell[WIDTH], cell[HEIGHT]);
        }
        this.bosses = new TextureRegion[road.bossCount()];
        for (int boss = 0; boss < bosses.length; boss++)
            bosses[boss] = painted(assets, BOSS_ART_PREFIX + road.bossNames.get(boss) + BOSS_ART_SUFFIX, 0, (int) BOSS_WIDTH * MARK_SCALE,
                (int) BOSS_HEIGHT * MARK_SCALE);
        for (int land = 0; land < NAMES.length; land++)
            names[land] = overlay.textBlock(NAMES[land].t(language), road.nameX(land) - NAME_WIDTH * HALF, road.nameTop(land), NAME_WIDTH,
                Align.center, BookPage.INK);
        names[NAMES.length] = overlay.headingBlock(Msg.MAP_TITLE.t(language), road.titleX() - TITLE_WIDTH * HALF, road.titleTop(), TITLE_WIDTH,
            BookPage.INK);
    }

    /** The map in {@code language}; its pictures are loaded on the first opening, with Linear filtering, as painted art is drawn. */
    public static WorldMap open(Language language, Overlay overlay, Assets assets) {
        return new WorldMap(Road.parse(Gdx.files.internal(ROAD).readString("UTF-8")), language, overlay, assets);
    }

    private static TextureRegion painted(Assets assets, String path, int left, int width, int height) {
        TextureRegion region = assets.region(path, left, 0, width, height);
        Texture texture = region.getTexture();
        if (texture != null) texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear); // null headless
        return region;
    }

    public Road road() { return road; }

    /** The map on the open book while Edgard is moved on from stop {@code walk.from()}. */
    public void draw(Batch batch, WorldMapWalk walk) {
        book.draw(batch, 0f);
        int from = walk.from(), to = walk.to();
        float walked = walk.walked();
        int crossed = walked > 0f ? from + 1 : from;
        place(from, walked);
        painting(batch, 1f);
        road(batch, from, (int) (walk.road() * road.dotCount(from)));
        stops(batch, crossed);
        batch.setColor(1f, 1f, 1f, walked < 1f ? GLOW_MIDDLE + GLOW_SWING * MathUtils.sin(walk.time() * GLOW_SPEED) : 1f);
        mark(batch, Mark.STONE_GLOW, road.stopX(to), road.stopY(to)); // the next stop glows slowly until he stands on it
        batch.setColor(Color.WHITE);
        bossesInWalk(batch, walk);
        figureAndArms(batch);
        BookNav.arrows(batch, arrow, false, walk.waiting()); // the map waits for a press: "next" (#1212, #1220)
    }

    /** Whether the boss of the stop that {@link #drawStill} shows has been beaten, so that its figure is off the map. */
    void bossFallen(boolean fallen) { bossFallen = fallen; }

    /**
     * A boss's figure (D319) on the walk that comes to its stop, put down once Edgard stands there, and on the walk that leaves it,
     * the boss beaten, taken off before he sets out. It comes from and goes over the nearer side of the picture, hopping as a paper
     * figure does; with Instant text it is where the move would end.
     */
    private void bossesInWalk(Batch batch, WorldMapWalk walk) {
        for (int boss = 0; boss < bosses.length; boss++) {
            int stop = road.bossStop(boss);
            boolean coming = walk.to() == stop;
            if (!coming && walk.from() != stop) continue;
            float x = road.bossX(boss), y = road.bossY(boss);
            float off = x < IntroBook.SCREEN_WIDTH * HALF ? -BOSS_WIDTH : IntroBook.SCREEN_WIDTH + BOSS_WIDTH;
            bossMoves.clear();
            if (coming) bossMoves.add(off, y, x, y, WorldMapWalk.BOSS_ON_FROM, WorldMapWalk.BOSS_MOVE_SECONDS);
            else bossMoves.add(x, y, off, y, WorldMapWalk.BOSS_OFF_FROM, WorldMapWalk.BOSS_MOVE_SECONDS);
            if (walk.instant()) bossMoves.finish();
            else bossMoves.seek(walk.time());
            if (coming ? bossMoves.waiting(0) : bossMoves.progress(0) >= 1f) continue; // still in the reader's box, or back in it
            boss(batch, boss, bossMoves.x(0), bossMoves.y(0), bossMoves.tilt(0));
        }
    }

    /** A boss's figure with its feet at ({@code x}, {@code y}), Y down, facing the way it is drawn. */
    private void boss(Batch batch, int boss, float x, float y, float lean) {
        batch.draw(bosses[boss], x - BOSS_WIDTH * HALF, y - BOSS_HEIGHT, BOSS_WIDTH * HALF, BOSS_HEIGHT, BOSS_WIDTH, BOSS_HEIGHT, 1f, 1f, lean);
    }

    /** The map as the book holds it, with Edgard standing on {@code stop}; {@code shade} under 1 on the leaf in flight. */
    public void drawStill(Batch batch, int stop, float shade) {
        feetX = road.stopX(stop);
        feetY = road.stopY(stop);
        tilt = hop = 0f;
        turn = arrivalFacing(stop);
        painting(batch, shade);
        road(batch, stop, 0); // the batch keeps the shade for all that follows
        stops(batch, stop);
        for (int boss = 0; boss < bosses.length; boss++)
            if (road.bossStop(boss) == stop && !bossFallen) boss(batch, boss, road.bossX(boss), road.bossY(boss), 0f);
        figureAndArms(batch);
        batch.setColor(Color.WHITE);
    }

    /** Queues the four names and the title (Y-up pass). */
    public void queueNames(Overlay overlay) {
        for (int i = 0; i < names.length; i++) overlay.queueBlock(names[i], 1f);
    }

    /** What covers the picture and its words: the black it comes up from, then the square that closes on the new stop. */
    public void drawCurtain(Batch batch, Overlay overlay, WorldMapWalk walk) {
        float width = IntroBook.SCREEN_WIDTH, height = IntroBook.SCREEN_HEIGHT;
        if (walk.fade() > 0f) overlay.panel(batch, 0f, 0f, width, height, walk.fade());
        if (walk.close() <= 0f) return;
        float reach = CLOSE_REACH * (1f - walk.close()), x = road.stopX(walk.to()), y = road.stopY(walk.to());
        float left = Math.max(0f, x - reach), right = Math.min(width, x + reach);
        float top = Math.max(0f, y - reach), bottom = Math.min(height, y + reach);
        overlay.panel(batch, 0f, 0f, width, top, 1f);
        overlay.panel(batch, 0f, bottom, width, height - bottom, 1f);
        overlay.panel(batch, 0f, top, left, bottom - top, 1f);
        overlay.panel(batch, right, top, width - right, bottom - top, 1f);
    }

    /** Where Edgard's feet are {@code walked} of the way from stop {@code from} to the next, through the leg's dots. */
    void place(int from, float walked) {
        int steps = road.dotCount(from) + 1;
        float at = walked * steps;
        int step = Math.min((int) at, steps - 1);
        float part = at - step;
        float x0 = step == 0 ? road.stopX(from) : road.dotX(from, step - 1), y0 = step == 0 ? road.stopY(from) : road.dotY(from, step - 1);
        float x1 = step == steps - 1 ? road.stopX(from + 1) : road.dotX(from, step), y1 = step == steps - 1 ? road.stopY(from + 1) : road.dotY(from, step);
        feetX = x0 + (x1 - x0) * part;
        feetY = y0 + (y1 - y0) * part;
        boolean moving = walked > 0f && walked < 1f;
        hop = moving ? PaperMoves.hop(part, HOP) : 0f;
        tilt = moving ? PaperMoves.lean(step, TILT) : 0f;
        float before = arrivalFacing(from), facing = before;
        for (int i = 0; i <= step; i++) {
            before = facing;
            facing = stepFacing(from, i, before);
        }
        float into = part * (WorldMapWalk.STAND_FROM - WorldMapWalk.WALK_FROM) / steps; // seconds since this step began
        turn = walked > 0f ? PaperMoves.turn(before, facing, into) : before;
    }

    /** The way Edgard looks once he has come to {@code stop}: that of the last step on the road which had a side to it. */
    float arrivalFacing(int stop) {
        float facing = PaperMoves.RIGHT;
        for (int leg = 0; leg < stop; leg++)
            for (int step = 0; step <= road.dotCount(leg); step++) facing = stepFacing(leg, step, facing);
        return facing;
    }

    /** The way he looks on step {@code step} of the leg from stop {@code leg}: from a stop to a dot, a dot to a dot, a dot to a stop. */
    private float stepFacing(int leg, int step, float before) {
        boolean first = step == 0, last = step == road.dotCount(leg);
        float dx = (last ? road.stopX(leg + 1) : road.dotX(leg, step)) - (first ? road.stopX(leg) : road.dotX(leg, step - 1));
        float dy = (last ? road.stopY(leg + 1) : road.dotY(leg, step)) - (first ? road.stopY(leg) : road.dotY(leg, step - 1));
        return PaperMoves.facing(dx, dy, before);
    }

    float feetX() { return feetX; }
    float feetY() { return feetY; }
    float turn() { return turn; }

    private void painting(Batch batch, float shade) {
        batch.setColor(shade, shade, shade, 1f);
        batch.draw(spread, SPREAD_X, IntroBook.LEAF_TOP, SPREAD_WIDTH, IntroBook.LEAF_HEIGHT);
        book.drawBookmark(batch);
        placed(batch, Mark.RIBBON, road.ribbonX(), road.ribbonTop()); // the title is written on it in the text pass
    }

    /** The whole road: red up to stop {@code walkedTo} and for {@code red} dots of the leg after it, ink beyond. */
    private void road(Batch batch, int walkedTo, int red) {
        for (int leg = 0; leg < road.stopCount() - 1; leg++)
            for (int dot = 0; dot < road.dotCount(leg); dot++)
                mark(batch, leg < walkedTo || leg == walkedTo && dot < red ? Mark.DOT_RED : Mark.DOT_INK, road.dotX(leg, dot), road.dotY(leg, dot));
    }

    private void stops(Batch batch, int crossed) {
        for (int stop = 0; stop < road.stopCount(); stop++) {
            mark(batch, Mark.STONE, road.stopX(stop), road.stopY(stop));
            if (stop < crossed) mark(batch, Mark.CROSS, road.stopX(stop), road.stopY(stop) - CROSS_LIFT);
        }
    }

    /** One mark centred on ({@code x}, {@code y}), at the size it is drawn. */
    private void mark(Batch batch, Mark mark, float x, float y) {
        TextureRegion region = marks[mark.ordinal()];
        int[] cell = road.marks[mark.ordinal()];
        float width = cell[WIDTH] / (float) MARK_SCALE, height = cell[HEIGHT] / (float) MARK_SCALE;
        batch.draw(region, x - width * HALF, y - height * HALF, width, height);
    }

    private void figureAndArms(Batch batch) {
        // Y down: the figure's top is its height above its feet, and a hop takes it further up.
        batch.draw(figure, feetX - FIGURE_WIDTH * HALF, feetY - FIGURE_HEIGHT - hop, FIGURE_WIDTH * HALF, FIGURE_HEIGHT, FIGURE_WIDTH,
            FIGURE_HEIGHT, turn, 1f, tilt);
        placed(batch, Mark.ARMS, road.armsX(), road.armsTop());
    }

    /** One mark with its top left corner at ({@code left}, {@code top}), at the size it is drawn. */
    private void placed(Batch batch, Mark mark, float left, float top) {
        int[] cell = road.marks[mark.ordinal()];
        batch.draw(marks[mark.ordinal()], left, top, cell[WIDTH] / (float) MARK_SCALE, cell[HEIGHT] / (float) MARK_SCALE);
    }
}
