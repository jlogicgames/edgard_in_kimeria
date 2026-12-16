package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.localization.Msg;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.ui.KeyCoach;
import com.jlogicsoftware.kimeria.ui.TouchCoach;

import java.util.ArrayList;
import java.util.List;

/**
 * The hint zones of one room, its {@code Hints} layer, and what they say to the hero where he stands. They are stateless: they apply again on every retry and
 * return. A room without zones never shows tutorial hints. Read at load, where a bad zone fails; every question is asked each frame and allocates nothing.
 */
public final class RoomHints {
    /**
     * A map-authored hint zone (object type {@code Hint}). The hero's body
     * inside the zone shows {@code message} (a {@link Msg} name) and/or, when {@code controls} is
     * set, the contextual pickup/lever/ladder instructions.
     *
     * <p>{@code touchMessage} (a {@link Msg} name, optional) replaces {@code message} while the player is guided by touch
     * ({@code TouchControls.touchGuided}, D139); {@code coach} (optional) names the touch tutorial step this zone arms
     * ({@link TouchCoach.Step}, D139). Both default to null.
     *
     * <p>{@code textY} (float, optional, the Tiled property of the same name) is the world y of the message's top edge; without it the
     * message hangs 45 % down the zone (D33). A zone keeps covering the whole room height so every standing place is inside it, so
     * a message that would hide a ledge, wall or lever takes its own {@code textY} above the object (D181, #726).
     */
    public record Zone(String id, Rectangle bounds, Msg message, boolean controls, Msg touchMessage, TouchCoach.Step coach, KeyCoach.Step keyCoach, float textY) {
        /** The world y of the message's top edge: the authored {@code textY}, or 45 % down the zone (D33) when none is set (#726). */
        public float anchorY(float defaultFraction) { return Float.isNaN(textY) ? bounds.y + bounds.height * defaultFraction : textY; }

        private boolean holds(Rectangle body) { return bounds.contains(body.x + body.width / 2, body.y + body.height / 2); }
    }

    private final List<Zone> zones = new ArrayList<>();
    private final Rectangle bodyScratch = new Rectangle();

    RoomHints(RoomMap room) {
        for (TiledObject o : room.layer(RoomMap.HINTS)) {
            if (!"Hint".equals(o.type))
                throw new IllegalArgumentException("Hints layer holds only Hint objects: " + o.describe());
            if (o.width <= 0 || o.height <= 0)
                throw new IllegalArgumentException("Hint needs positive bounds: " + o.describe());
            Rectangle zone = RoomLayout.rect(o);
            if (!room.holds(zone)) // A zone belongs to exactly one room.
                throw new IllegalArgumentException("Hint crosses a room boundary: " + o.describe());
            String message = o.prop("message", "");
            boolean controls = o.propBool("controls", false);
            String coach = o.prop("coach", ""), touchMessage = o.prop("touchMessage", "");
            if (message.isEmpty() && !controls && coach.isEmpty())
                throw new IllegalArgumentException("Hint needs a message, controls or a coach step: " + o.describe());
            if (!touchMessage.isEmpty() && message.isEmpty())
                throw new IllegalArgumentException("Hint touchMessage needs a message to replace: " + o.describe());
            KeyCoach.Step keyStep = KeyCoach.Step.find(coach); // key-move, key-jump, key-throw, key-sword (#979); other values are touch steps
            Msg msg = message.isEmpty() ? null : Msg.valueOf(message); // A mistyped key fails loudly.
            Msg touchMsg = touchMessage.isEmpty() ? null : Msg.valueOf(touchMessage);
            zones.add(new Zone(o.name, zone, msg, controls, touchMsg, keyStep != null || coach.isEmpty() ? null : TouchCoach.Step.parse(coach), keyStep,
                o.properties.containsKey("textY") ? o.propFloat("textY", Float.NaN) : Float.NaN));
        }
    }

    public List<Zone> zones() { return zones; }

    /** True while the hero stands in a zone that teaches the contextual controls. */
    public boolean controls(Player hero) {
        Rectangle body = hero.hitboxBoundsInto(bodyScratch);
        for (int i = 0; i < zones.size(); i++) if (zones.get(i).controls && zones.get(i).holds(body)) return true;
        return false;
    }

    /** The authored message zone holding the hero, or null. */
    public Zone message(Player hero) {
        Rectangle body = hero.hitboxBoundsInto(bodyScratch);
        for (int i = 0; i < zones.size(); i++) if (zones.get(i).message != null && zones.get(i).holds(body)) return zones.get(i);
        return null;
    }

    /** Sets the bit of every touch coach step whose zone holds the hero (D139). */
    public void coach(Player hero, TouchCoach.Signals out) {
        Rectangle body = hero.hitboxBoundsInto(bodyScratch);
        for (int i = 0; i < zones.size(); i++) if (zones.get(i).coach != null && zones.get(i).holds(body)) out.zone(zones.get(i).coach);
    }

    /** One bit per keyboard tutorial step whose zone holds the hero (#979, D282). */
    public int keyCoach(Player hero) {
        Rectangle body = hero.hitboxBoundsInto(bodyScratch);
        int steps = 0;
        for (int i = 0; i < zones.size(); i++) if (zones.get(i).keyCoach != null && zones.get(i).holds(body)) steps |= KeyCoach.zoneBit(zones.get(i).keyCoach);
        return steps;
    }
}
