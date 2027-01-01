package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.LoadMargin;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.FallingTrap;
import com.jlogicsoftware.kimeria.entity.objects.GroundShadow;
import com.jlogicsoftware.kimeria.entity.objects.RhythmProps;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.tiled.TiledMapData;
import com.jlogicsoftware.kimeria.tiled.TiledObject;

/**
 * Authoring checks and geometry of the {@code FallingBranch} / {@code FallingStone} Tiled objects (D45).
 * {@link RoomChecks} runs {@link #validate} for every such object of every room when the level is constructed, so
 * a broken trap fails the load, never mid-play. Raw property strings are parsed here (NaN, infinity and
 * unparsable numbers are rejected); the shared {@code TiledObject.propFloat} silently falls back to 0.
 * tools/check_tiled_links.py mirrors these rules for maps.
 */
final class FallingTrapLayout {
    /** A validated trap: where it hangs, its trigger zone, the y its bottom lands on; a stone also the top of its lip (#360, #792), whether it strikes ahead (#945) and the stretch its shadow is drawn on; {@code offFloor}: the column's centre hangs past the floor's edge (D323). */
    record Spec(Rectangle body, Rectangle zone, float landing, boolean stone, FallingStone.Skin skin, float lipTop, boolean ahead, float shadowFrom, float shadowTo, boolean offFloor, boolean trunkRight) {
        boolean wood() { return stone && skin.wood(); }
    }

    /** Removed stone property (#360, #792): the stone's own y is where its lip hangs; a map that still carries it fails the load. */
    static final String LIP_TOP = "lipTop";
    /** The most a stone may start above its lip (#792): the off-screen band of a room 8 px taller than the view; beyond it the stone would not leave from the lip. */
    static final float MAX_START_ABOVE_LIP = 8f;
    /** Stone property (#945, D220): it strikes ahead of a hero who runs in from the left, and looks it. */
    static final String AHEAD = "ahead";
    /** A stone whose zone starts this far (px) or more before its column strikes ahead; nearer, it lands behind a runner. */
    static final float AHEAD_LEAD = 96f;
    /** Property of a stone whose skin hangs on a trunk, the rotten bough (D348): the side its tree stands on, {@code left} or {@code right}. */
    static final String TRUNK = "trunk";
    /** A bough's bottom hangs this far (px) or more over the floor: a full jump lifts the hero's head 105 px, so he never meets it at rest. */
    static final float BOUGH_CLEARANCE = 112f;
    /** Every property a falling trap reads; any other key (a misspelling such as {@code liptop}) fails the load. */
    static final java.util.Set<String> PROPERTIES = java.util.Set.of("zoneX", "zoneY", "zoneWidth", "zoneHeight", "skin", AHEAD, TRUNK);

    /**
     * The camera's top edge while the hero stands on the floor of {@code room}: {@code Player.cameraTarget} clamps it to the room's
     * bottom, so a room taller than the view hides its top rows (#360). A room no taller than the view is centred.
     */
    static float floorCameraTop(Rectangle room, float viewHeight) {
        return room.height <= viewHeight ? room.y + (room.height - viewHeight) / 2f : room.y + room.height - viewHeight;
    }

    /** A room this much taller than the view or less has one floor camera: every forest room is 8 px taller (D154). */
    static final float ONE_SCREEN_SLACK = 16f;

    /**
     * The highest row of {@code room} the hero can see. In a room of one screen it is the floor camera's top: the rows over it are never shown while he
     * stands on the floor, and what a monster or a stone does up there is out of the picture. In a tall cave (D309, #981: a cave more than
     * {@link #ONE_SCREEN_SLACK} taller than the view) the camera follows him up and down, so every row can be on screen and the highest is the room's top.
     * A room that is not a cave is never tall: the forest has no room taller than one screen.
     */
    static float seenTop(Rectangle room, boolean cave, float viewHeight) {
        return tall(room, cave, viewHeight) ? room.y : floorCameraTop(room, viewHeight);
    }

    /** A tall cave (D309, #981): a cave more than {@link #ONE_SCREEN_SLACK} taller than the view. */
    static boolean tall(Rectangle room, boolean cave, float viewHeight) { return cave && room.height > viewHeight + ONE_SCREEN_SLACK; }

    /**
     * In a tall cave a stone's lip lies within {@link #MAX_START_ABOVE_LIP} px of the picture's top for a hero whose feet stand on the floor of its zone (the bottom of the
     * zone), the rise slack included: a stone is seen at rest before it warns (D71, D194). Any other room has one floor camera and {@code lipTop} was already lowered to it.
     */
    static boolean lipInView(Rectangle room, boolean cave, float viewHeight, float lipTop, Rectangle zone) {
        return !tall(room, cave, viewHeight) || lipTop >= tallCameraTop(room, viewHeight, zone.y + zone.height) - MAX_START_ABOVE_LIP;
    }

    /**
     * The camera's top for a hero whose feet stand at {@code feetY} in a tall cave, by the load rule: the steady target, with the full rise slack of the follow added (the
     * focus lags a rise by up to {@link Player#RISE_SLACK}, so a hero who has just climbed is framed that much lower). It is the steady camera, not the real one, which eases
     * toward it; what the real camera does on the learned routes is measured by {@code TallCaveCameraTest}, which fails a stone that hangs more than 8 px over the picture.
     */
    static float tallCameraTop(Rectangle room, float viewHeight, float feetY) {
        float heroY = feetY - FallingTrap.HERO_BODY_OFFSET_Y - FallingTrap.HERO_BODY_HEIGHT;
        return Math.max(room.y, Math.min(room.y + room.height - viewHeight, heroY + Player.RISE_SLACK - Player.UP_FOLLOW));
    }

    private FallingTrapLayout() { }

    static boolean isFallingTrap(String type) { return "FallingBranch".equals(type) || "FallingStone".equals(type); }

    private static IllegalArgumentException bad(TiledObject o, String why) {
        return new IllegalArgumentException(o.type + " " + o.describe() + ": " + why);
    }

    private static float number(TiledObject o, String key) {
        String raw = o.properties.get(key);
        if (raw == null || raw.isBlank()) throw bad(o, "needs property " + key);
        float v;
        try {
            v = Float.parseFloat(raw.trim());
        } catch (NumberFormatException e) {
            throw bad(o, "property " + key + " '" + raw + "' is not a number");
        }
        if (Float.isNaN(v) || Float.isInfinite(v)) throw bad(o, "property " + key + " '" + raw + "' is not a finite number");
        return v;
    }

    /** A true or false property, absent meaning false; anything else fails (a flag read as false would hide the mistake). */
    private static boolean flag(TiledObject o, String key) {
        String raw = o.properties.get(key);
        if (raw == null || "false".equals(raw)) return false;
        if (!"true".equals(raw)) throw bad(o, "property " + key + " '" + raw + "' is not true or false");
        return true;
    }

    /** A collision block (not a one-way platform or quicksand) of the room ends at {@code top} over the stone's column. */
    private static boolean underCollision(float top, Rectangle body, RoomMap map) {
        for (Rectangle c : map.solids()) if (c.y + c.height == top && xOverlap(c.x, c.width, body.x, body.width)) return true;
        return false;
    }

    /**
     * {@code top} is the bottom face of a drawn background tile row over the stone's column: every tile cell the column covers in
     * the row above is drawn and every cell in the row below is empty (the lip hangs in open air). Forest-2's block over its stone
     * is scenery tiles with no collision, so the collision rule alone could not find it.
     */
    private static boolean underTiles(float top, Rectangle body, TiledMapData map) {
        int th = map.tileHeight, tw = map.tileWidth;
        if (map.backgroundGrid == null || th <= 0 || tw <= 0 || top % th != 0) return false;
        int below = (int) (top / th), above = below - 1;
        int first = (int) (body.x / tw), last = (int) ((body.x + body.width - 1) / tw);
        if (above < 0 || below >= map.heightTiles || first < 0 || last >= map.widthTiles) return false;
        for (int c = first; c <= last; c++)
            if (map.backgroundGrid[above][c] == 0 || map.backgroundGrid[below][c] != 0) return false;
        return true;
    }

    private static boolean xOverlap(float ax, float aw, float bx, float bw) { return ax < bx + bw && ax + aw > bx; }

    /** A fall of exactly the minimum (40.5 px) passes, whichever way the square root rounds ({@link LoadMargin}). */
    static boolean tooShort(float flight) { return LoadMargin.shorter(flight, FallingTrap.MIN_FLIGHT_SECONDS); }

    /** @param viewHeight the camera's height in world px (the stone's lip must be on screen while the hero stands on the floor) */
    static Spec validate(TiledObject o, RoomMap map, float viewHeight) {
        boolean stone = "FallingStone".equals(o.type);
        if (o.properties.containsKey(LIP_TOP)) throw bad(o, LIP_TOP + " was removed (#792): the stone's y is where its lip hangs");
        for (String key : o.properties.keySet())
            if (!PROPERTIES.contains(key)) throw bad(o, "unknown property '" + key + "' (a falling trap reads " + new java.util.TreeSet<>(PROPERTIES) + ")");
        Rectangle room = map.room.bounds();
        if (!(o.width > 0) || !(o.height > 0)) throw bad(o, "needs a positive size");
        Rectangle body = new Rectangle(o.x, o.y, o.width, o.height);
        if (body.x < room.x || body.y < room.y || body.x + body.width > room.x + room.width
            || body.y + body.height > room.y + room.height)
            throw bad(o, "must start inside its room (never in the D38 ceiling slab)");

        float zx = number(o, "zoneX"), zy = number(o, "zoneY");
        float zw = number(o, "zoneWidth"), zh = number(o, "zoneHeight");
        if (zw <= 0 || zh <= 0) throw bad(o, "zone needs a positive width and height");
        Rectangle zone = new Rectangle(zx, zy, zw, zh);
        if (zone.x < room.x || zone.y < room.y || zone.x + zone.width > room.x + room.width
            || zone.y + zone.height > room.y + room.height) throw bad(o, "zone must lie inside its room");

        boolean ahead = flag(o, AHEAD);
        if (ahead && !stone) throw bad(o, "only a stone can strike " + AHEAD);
        float lead = body.x - zone.x;
        if (stone && ahead != (lead >= AHEAD_LEAD))
            throw bad(o, "its zone starts " + lead + " px before its column, so " + (ahead
                ? "it cannot carry '" + AHEAD + "': a stone that strikes ahead starts " + AHEAD_LEAD + " px before it or more"
                : "it strikes ahead of a runner and must say so and look so: '" + AHEAD + "' (from " + AHEAD_LEAD + " px, #945)"));
        FallingStone.Skin skin = null;
        if (stone) skin = FallingStone.skin(o.prop("skin", FallingStone.DEFAULT_SKIN)); // Unknown skin fails loudly.
        boolean bough = stone && skin.onTrunk(), inRoof = stone && skin.wood() && !bough;
        String trunk = o.prop(TRUNK, "");
        if (bough ? !"left".equals(trunk) && !"right".equals(trunk) : o.properties.containsKey(TRUNK))
            throw bad(o, bough ? "a bough needs property " + TRUNK + ", left or right (the side its tree stands on)" : "only a bough has a " + TRUNK);

        float bottom = body.y + body.height;
        float landing = Float.MAX_VALUE;
        for (Rectangle c : map.floors()) if (xOverlap(c.x, c.width, body.x, body.width) && c.y >= bottom) landing = Math.min(landing, c.y);
        if (landing == Float.MAX_VALUE) throw bad(o, "has no solid floor below it in its room");
        float flight = FallingTrap.flightSeconds(landing - bottom);
        if (tooShort(flight))
            throw bad(o, "drop is too short (flight " + flight + " s, minimum " + FallingTrap.MIN_FLIGHT_SECONDS + " s)");
        // Mechanisms move or toggle (a lever-raised Wall, an Escalator, a FallingPlatform): the landing could not be fixed.
        String moving = RhythmProps.movingSolid(map.layer(RoomMap.SPAWN_POINTS), body.x, body.x + body.width, bottom, landing, "its fall; its landing could not be fixed");
        if (moving != null) throw bad(o, moving);
        // A walking hero must be able to enter the zone, and it must be under the trap.
        if (!xOverlap(zone.x, zone.width, body.x, body.width))
            throw bad(o, "zone must overlap the lethal column (the trap's x-range)");
        if (zone.y + zone.height <= landing - FallingTrap.HERO_BODY_HEIGHT || zone.y >= landing)
            throw bad(o, "zone must overlap the hero's body standing on the floor (the " + FallingTrap.HERO_BODY_HEIGHT
                + " px above y " + landing + "), or a walking hero can never trigger it");
        // Entering the room must not arm the trap with the hero already in its lethal column.
        Rectangle hero = new Rectangle(map.room.entrance().x + FallingTrap.HERO_BODY_OFFSET_X,
            map.room.entrance().y + FallingTrap.HERO_BODY_OFFSET_Y, FallingTrap.HERO_BODY_WIDTH, FallingTrap.HERO_BODY_HEIGHT);
        if (hero.overlaps(zone) && xOverlap(hero.x, hero.width, body.x, body.width))
            throw bad(o, "the room entrance starts the hero inside the zone and the lethal column");
        float lipTop = Float.NaN;
        if (stone) {
            if (bough && landing - bottom < BOUGH_CLEARANCE)
                throw bad(o, "a bough hangs " + BOUGH_CLEARANCE + " px over the floor or more (now " + (landing - bottom) + "), out of a full jump's reach");
            if (inRoof && landing - bottom < BOUGH_CLEARANCE && !(zone.x <= body.x && zone.x + zone.width >= body.x + body.width && zone.y <= bottom))
                throw bad(o, "a bough in a roof this low (" + (landing - bottom) + " px over the floor, " + BOUGH_CLEARANCE + " or more is out of reach) needs a zone over its whole column, up to its tip: a jump must set it off before he meets it");
            // The stone leaves from where its trap is drawn (#792): its y is the lip's top, so it hangs from the room top (the
            // off-screen band, the lip then drawn at the camera's top edge), from a solid block or from a drawn tile row over it.
            if (!bough && body.y != room.y && !underCollision(body.y, body, map) && !underTiles(body.y, body, map.map))
                throw bad(o, "a stone must start at the room top, directly under a solid block or under a drawn tile row, or it pops into view in mid-air");
            lipTop = Math.max(body.y, seenTop(room, map.room.cave(), viewHeight));
            if (lipTop - body.y > MAX_START_ABOVE_LIP)
                throw bad(o, "starts " + (lipTop - body.y) + " px above its lip (y " + lipTop + "): the stone would fall out of view, not from its lip; start it at the lip");
            if (!lipInView(room, map.room.cave(), viewHeight, lipTop, zone))
                throw bad(o, "its lip (y " + lipTop + ") hangs " + (tallCameraTop(room, viewHeight, zone.y + zone.height) - lipTop)
                    + " px over the picture's top for a hero who stands in its zone (more than " + MAX_START_ABOVE_LIP + " px): lower the rock it hangs from");
            if (lipTop + skin.lipReach(ahead) > landing)
                throw bad(o, "the lip (y " + lipTop + ", " + skin.lipReach(ahead) + " px) reaches below the floor it lands on (y " + landing + ")");
        }
        float left = body.x + (body.width - GroundShadow.WIDTH) / 2f, right = left + GroundShadow.WIDTH;
        float from = shadowFrom(left, right, body, landing, map), to = shadowTo(left, right, body, landing, map), centre = body.x + body.width / 2f;
        // At a pit's lip the floor holds only a sliver of it, and none of the small frame: there it is drawn whole, over the edge too (as AimedThrow does).
        boolean offFloor = centre <= from || centre >= to;
        return new Spec(body, zone, landing, stone, skin, lipTop, ahead, offFloor ? left : from, offFloor ? right : to, offFloor, "right".equals(trunk));
    }

    /** Where the floor at {@code landing} begins under a shadow from {@code left} to {@code right}, right of a wall that stands on it: a shadow never hangs in the air (D323). */
    private static float shadowFrom(float left, float right, Rectangle body, float landing, RoomMap map) {
        float from = right;
        for (Rectangle c : map.floors()) if (c.y == landing && xOverlap(c.x, c.width, left, right - left)) from = Math.min(from, Math.max(left, c.x));
        for (Rectangle c : map.solids()) if (wallAt(landing, c) && c.x + c.width <= body.x) from = Math.max(from, c.x + c.width);
        return from;
    }

    /** Where that floor ends, or a wall on it begins. */
    private static float shadowTo(float left, float right, Rectangle body, float landing, RoomMap map) {
        float to = left;
        for (Rectangle c : map.floors()) if (c.y == landing && xOverlap(c.x, c.width, left, right - left)) to = Math.max(to, Math.min(right, c.x + c.width));
        for (Rectangle c : map.solids()) if (wallAt(landing, c) && c.x >= body.x + body.width) to = Math.min(to, c.x);
        return to;
    }

    private static boolean wallAt(float landing, Rectangle c) { return c.y < landing && c.y + c.height >= landing; }
}
