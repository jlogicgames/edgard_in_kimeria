package com.jlogicsoftware.kimeria.entity.objects;

import com.jlogicsoftware.kimeria.tiled.TiledObject;

/** Strict reading of the rhythmic traps' map properties: a typo must fail the load, never fall back to a default. */
public final class RhythmProps {
    private RhythmProps() { }

    /** The property as a finite number, {@code fallback} when absent; "1,5", "NaN" and "Infinity" throw. */
    static float number(TiledObject o, String key, float fallback) {
        String raw = o.properties.get(key);
        if (raw == null || raw.isBlank()) return fallback;
        float value;
        try {
            value = Float.parseFloat(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("property " + key + " = '" + raw + "' is not a number");
        }
        if (!Float.isFinite(value)) throw new IllegalArgumentException("property " + key + " = '" + raw + "' is not finite");
        return value;
    }

    /** Position in the cycle of a trap on the level clock {@code (elapsed + phase) mod period}, in [0, period), a negative phase too. */
    static float cycle(float elapsed, float phase, float period) {
        float c = (elapsed + phase) % period;
        return c < 0f ? c + period : c;
    }

    /**
     * The load failure for a moving or switchable solid (an {@code Actionable}, an {@code Escalator} or a {@code FallingPlatform}) whose box
     * overlaps the open area {@code (left, right) x (top, bottom)} a trap's reach depends on, naming it and {@code where}; null when none does.
     */
    public static String movingSolid(Iterable<TiledObject> spawn, float left, float right, float top, float bottom, String where) {
        for (TiledObject m : spawn) {
            if (!("Actionable".equals(m.type) || "Escalator".equals(m.type) || "FallingPlatform".equals(m.type))) continue;
            if (m.x < right && m.x + m.width > left && m.y < bottom && m.y + m.height > top)
                return "a moving or switchable " + m.type + " [" + m.id + "] stands in " + where;
        }
        return null;
    }
}
