package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.effects.Shaders;
import com.jlogicsoftware.kimeria.effects.SoftDot;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * No landing in a wolf den traps the hero (#995, a playtest of 2026-12-18: a hero who walked off the right lip of the pit, moving left, fell left of the landing ledge into a pocket
 * 96 px under it that he could not jump out of, and only a death, the portal or Restart Level freed him). In both real dens, on the real maps, the hero is dropped in as the game does it at
 * several places across the pit and moving left, still and right, keeping his key down through the fall or letting it go; from where he comes to rest he then walks and jumps
 * (jumps of at most the hero's 77 px) and must reach the floor past the landing ledge, where the escape begins. {@code tools/check_tiled_links.py} (the {@code den landing})
 * asks the same of the map alone.
 */
class DenLandingReachTest {
    private static final String[][] REAL = {{"forest-3", "forest-teeth", "forest-teeth-den"}, {"forest-4", "forest-midges", "forest-midges-den"}};
    private static final float STEP = HeadlessLevelHarness.STEP, BEGINS = 300;
    private static final int FALL = 90, SETTLE = 60, WALK = 60 * 12;
    private final HeadlessLevelHarness h = new HeadlessLevelHarness();

    @BeforeEach void setUp() { h.setUp(); h.invulnerable = true; }
    @AfterEach void tearDown() { Shaders.dispose(); SoftDot.dispose(); h.restoreGlobals(); }

    private Player fresh() { return new Player(h.assets(), h.game(), 0, 0); }

    private static Rectangle body(Level level) { return level.player.hitboxBoundsInto(new Rectangle()); }

    private void frames(Level level, int count) { for (int i = 0; i < count; i++) level.update(STEP); }

    /** The hero in the host room at {@code x} (his middle), a little above the floor line, then falls or walks until the game takes him in. {@code key} is held on the way (0: none). */
    private Level fallen(String[] real, float offset, int key, float walkFrom) {
        Level level = h.room(real[0], real[1]);
        Rectangle pit = level.roomLayout.decoyNamed(real[2]).rect();
        float middle = walkFrom != 0 ? pit.x + pit.width / 2 + walkFrom : pit.x + pit.width / 2 + offset;
        level.player.position.set(middle - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, walkFrom != 0 ? pit.y - 40 : pit.y + 16);
        level.player.velocity.set(0, 0);
        if (key != 0) h.held.add(key);
        for (int i = 0; i < 600 && !level.denDropDue(); i++) level.update(STEP);
        assertTrue(level.denDropDue(), real[2] + ": the hero did not fall into the pit (from " + walkFrom + ", offset " + offset + ", key " + key + ")");
        level.dropIntoDen(fresh());
        assertEquals(real[2], level.currentRoomName());
        return level;
    }

    /** From where he lies he walks right and jumps every half second: the floor past the landing ledge is reached. */
    private void leaves(Level level, String what) {
        h.held.clear();
        h.pressed.clear();
        frames(level, SETTLE);
        float where = body(level).x + body(level).width / 2;
        h.held.add(Input.Keys.D);
        for (int f = 0; f < WALK; f++) {
            h.pressed.clear();
            if (f % 30 == 0) { h.held.add(Input.Keys.J); h.pressed.add(Input.Keys.J); } else h.held.remove(Input.Keys.J);
            level.update(STEP);
            if (body(level).x + body(level).width / 2 >= BEGINS && level.player.isOnGround()) { h.held.clear(); return; }
        }
        h.held.clear();
        fail(what + ": from x " + where + " he walks and jumps 12 s and is at x " + (body(level).x + body(level).width / 2) + ", short of the floor where the escape begins (x " + BEGINS + "): a pocket he cannot climb out of");
    }

    @Test void fromAnyPlaceAcrossThePitAndInAnyMotionTheHeroReachesWhereTheEscapeBegins() {
        int[] keys = {0, Input.Keys.A, Input.Keys.D};
        for (String[] real : REAL)
            for (int key : keys)
                for (boolean keeps : new boolean[]{true, false})
                    for (float offset : new float[]{-22, -12, 0, 12, 22}) {
                        Level level = fallen(real, offset, key, 0);
                        if (!keeps) h.held.clear();
                        frames(level, FALL);
                        leaves(level, real[2] + ", over the pit at " + offset + (key == 0 ? " still" : key == Input.Keys.A ? " moving left" : " moving right") + (keeps ? ", key kept" : ", key let go"));
                        h.held.clear();
                    }
    }

    @Test void walkingOffEitherLipOfThePitReachesWhereTheEscapeBegins() {
        for (String[] real : REAL)
            for (boolean fromRight : new boolean[]{true, false})
                for (boolean keeps : new boolean[]{true, false}) {
                    Level level = fallen(real, 0, fromRight ? Input.Keys.A : Input.Keys.D, fromRight ? 44 : -44);
                    if (!keeps) h.held.clear();
                    frames(level, FALL);
                    leaves(level, real[2] + ", walking off the " + (fromRight ? "right" : "left") + " lip" + (keeps ? ", key kept" : ", key let go"));
                    h.held.clear();
                }
    }
}
