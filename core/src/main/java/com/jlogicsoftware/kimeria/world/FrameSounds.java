package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.utils.Array;
import com.jlogicsoftware.kimeria.GameContext;

/**
 * What a room has sounded in this frame (#1099, #1103, D299): copies of one sound that start together do not tell more, they only add up and are much louder than
 * one. The traps ({@link TrapCues}) and the swarms of mosquitoes sound through it, so a comb of roots, two swarms struck by one swing and two swarms killed by one
 * fireball are each heard once. One per level, in {@link RoomFx}; {@link Level} opens each frame with {@link #nextFrame}.
 */
public final class FrameSounds {
    /** More different sounds than the traps and monsters of one room can start in one frame. */
    private static final int SOUNDS_AT_ONCE = 16;

    /** The names are constants, so it is asked by identity; it holds one entry per sound, so it does not grow. */
    private final Array<String> sounded = new Array<>(false, SOUNDS_AT_ONCE);

    /** The level's next frame begins: every sound may start again. */
    void nextFrame() { sounded.clear(); }

    /** Plays {@code sound}, but not a second time in one frame. */
    public void play(GameContext game, String sound) {
        if (!game.playSounds() || sounded.contains(sound, true)) return;
        sounded.add(sound);
        game.playSound(sound);
    }
}
