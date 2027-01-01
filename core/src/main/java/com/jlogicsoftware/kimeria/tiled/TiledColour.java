package com.jlogicsoftware.kimeria.tiled;

/** A colour property of a Tiled map: what lies behind the world (D92), the fog of a backdrop (D353). */
public final class TiledColour {
    private static final int RGB = 3, HEX_RGB = 6, HEX_ARGB = 8, OPAQUE = 0xff, BYTE = 0xff, BITS_PER_CHANNEL = 8, HEX_RADIX = 16;

    private TiledColour() { }

    /**
     * Parses a Tiled colour property into {@code rgb}: {@code #RRGGBB}, or {@code #AARRGGBB} with alpha ff. Anything else
     * throws IllegalArgumentException: a mistyped colour must fail the load, never fall back to a default.
     */
    public static void parse(String value, float[] rgb) {
        String hex = value.startsWith("#") ? value.substring(1) : value;
        if (hex.length() != HEX_RGB && hex.length() != HEX_ARGB) throw new IllegalArgumentException("colour: expected #RRGGBB or #AARRGGBB, got '" + value + "'");
        long argb = 0;
        for (int i = 0; i < hex.length(); i++) { // digit by digit: Long.parseLong would accept a sign ("#-4a92b")
            int digit = Character.digit(hex.charAt(i), HEX_RADIX);
            if (digit < 0) throw new IllegalArgumentException("colour: not a hex colour: '" + value + "'");
            argb = argb * HEX_RADIX + digit;
        }
        if (hex.length() == HEX_ARGB && (argb >>> (RGB * BITS_PER_CHANNEL)) != OPAQUE)
            throw new IllegalArgumentException("colour: must be opaque (alpha ff), got '" + value + "'");
        for (int i = 0; i < RGB; i++) rgb[i] = ((argb >>> ((RGB - 1 - i) * BITS_PER_CHANNEL)) & BYTE) / (float) BYTE;
    }
}
