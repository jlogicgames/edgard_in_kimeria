package com.jlogicsoftware.kimeria.ui;

/**
 * Vertical placement of the two hint channels (#211): the map-authored zone message and the immediate
 * contextual label are drawn together and must not overlap. All values are in Y-up screen/text coordinates:
 * a label's {@code top} is the y its first line is drawn at, and it extends down by its height.
 * <p>
 * The zone message never moves: it sits at its own anchor (see {@link #top}). The contextual label keeps
 * its anchor unless that would put it closer than {@link #GAP} below the message; then it is lowered to
 * {@code GAP} under it (and stays on screen). The reservation depends only on whether a message is present
 * (shown, pending or lingering), not on its momentary opacity, so the label does not jump when it
 * crossfades or the message fades.
 */
public final class HintLayout {
    /**
     * Smallest clear space between the zone message's bottom and the contextual label's top, in px. Larger
     * than the message's slide-in (22 px at zero opacity, see {@code HintTransition}), so even its faint
     * start cannot reach an already shown label; the label's own 12 px slide moves away from the message.
     */
    public static final float GAP = 24;
    public static final float SIDE_MARGIN = 8, BOTTOM_MARGIN = 40, TOP_MARGIN = 52;
    /**
     * D185: the zone message's anchor is lifted by this much. A line is drawn with its top at the anchor and hangs one capital below it, so the 24 px
     * face (capital 20) reaches 10 px lower than the 20 px one (capital 10) did, and the contextual label, kept {@link #GAP} under the message,
     * sits 10 px lower with it: it crossed a hero hanging under the message by 10 where the ladder lesson's bound is 8 (and was 8 before D185).
     * Lifting by the 10 makes the message grow upward only: its bottom edge, which the label follows, stays where it was, so every placement
     * measured against the label, the hero and the ledges keeps its old value.
     */
    public static final float ZONE_LIFT = 10;

    /** The space kept between a box and the zone message above or below it: more than an accent or a descender of the 24 px face. */
    private static final float BOX_GAP = 8;

    private HintLayout() { }

    /**
     * Where a box {@code height} px high that wants its top at {@code top} goes so that it covers no line of a message between
     * {@code messageTop} and {@code messageBottom}: there, or under the message. In px from the top of the screen, unlike the rest of this class.
     */
    public static float clearTop(float top, float height, float messageTop, float messageBottom) {
        return top + height + BOX_GAP > messageTop && top < messageBottom + BOX_GAP ? messageBottom + BOX_GAP : top;
    }

    /**
     * Top edge of a label whose anchor projects to {@code anchorY} on a screen {@code screenHeight} high: the
     * anchor clamped on screen, grown upward so a second line never covers the hero's head below the label.
     */
    public static float top(float anchorY, float height, float capHeight, float screenHeight) {
        float y = Math.max(BOTTOM_MARGIN, Math.min(screenHeight - TOP_MARGIN, anchorY));
        return Math.min(screenHeight - TOP_MARGIN, y + Math.max(0, height - capHeight));
    }

    /**
     * Top edge of the contextual label for the given anchors (screen y, Y-up). {@code zoneHeight} is the height of
     * the zone message that is present (or about to be); it is ignored when {@code zonePresent} is false.
     */
    public static float contextTop(float contextAnchorY, float contextHeight, boolean zonePresent,
                                   float zoneAnchorY, float zoneHeight, float capHeight, float screenHeight) {
        return contextTop(contextAnchorY, contextHeight, zonePresent, zoneAnchorY, zoneHeight, capHeight, capHeight, screenHeight);
    }

    /** As above, with each label's own cap height: the two channels use different font sizes (#249). */
    public static float contextTop(float contextAnchorY, float contextHeight, boolean zonePresent,
                                   float zoneAnchorY, float zoneHeight, float capHeight, float zoneCapHeight, float screenHeight) {
        float zoneBottom = top(zoneAnchorY, zoneHeight, zoneCapHeight, screenHeight) - zoneHeight;
        return contextTop(top(contextAnchorY, contextHeight, capHeight, screenHeight), contextHeight, zonePresent, zoneBottom);
    }

    /** Top of the contextual label: its own top, lowered if needed to stay {@link #GAP} under the zone message. */
    public static float contextTop(float top, float height, boolean zonePresent, float zoneBottom) {
        if (!zonePresent) return top;
        return Math.max(height, Math.min(top, zoneBottom - GAP));
    }
}
