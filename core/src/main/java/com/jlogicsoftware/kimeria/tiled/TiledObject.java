package com.jlogicsoftware.kimeria.tiled;

import java.util.HashMap;
import java.util.Map;

/** One <object> entry from an object-group layer. */
public class TiledObject {
    public int id;
    public String name = "";
    /** Tiled calls this "type" (or "class" in 1.9+); we accept either attribute. */
    public String type = "";
    public float x, y, width, height;
    /** A Tiled polyline's points in world space, x0, y0, x1, y1, ... (the layer offset included), or null for a box or a point. */
    public float[] polyline;
    public final Map<String, String> properties = new HashMap<>();

    /** An object of the same values, its own properties (#1119). */
    public TiledObject copy() {
        TiledObject copy = new TiledObject();
        copy.id = id;
        copy.name = name;
        copy.type = type;
        copy.x = x;
        copy.y = y;
        copy.width = width;
        copy.height = height;
        copy.polyline = polyline == null ? null : polyline.clone();
        copy.properties.putAll(properties);
        return copy;
    }

    /** "'Name' [id] at (x, y)": enough to find the object in Tiled without guessing. */
    public String describe() { return "'" + name + "' [" + id + "] at (" + (int) x + ", " + (int) y + ")"; }

    public String prop(String key, String fallback) {
        return properties.getOrDefault(key, fallback);
    }

    public float propFloat(String key, float fallback) {
        String v = properties.get(key);
        if (v == null || v.isEmpty()) return fallback;
        try {
            return Float.parseFloat(v);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public boolean propBool(String key, boolean fallback) {
        String v = properties.get(key);
        if (v == null || v.isEmpty()) return fallback;
        return Boolean.parseBoolean(v);
    }
}
