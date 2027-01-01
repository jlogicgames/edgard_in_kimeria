package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.environment.CollisionBlock;
import com.jlogicsoftware.kimeria.entity.player.Player;

/**
 * What the Swamp's mire is heard and seen doing to the hero (#782, D93): his feet go in, it draws him down, his time runs out, he tears free, or he goes under. Each depth
 * sounds once on the way down and a jump begins anew, so it counts for him and is no drone. Nothing in play reads it. World Y grows downward.
 */
public final class MireCues {
    static final String STEP_SOUND = "mire_step", PULL_SOUND = "mire_pull", DEEP_SOUND = "mire_deep", FREE_SOUND = "mire_free", DROWN_SOUND = "mire_drown";
    /** How deep his feet are (px) at the gulp, 0.5 s in, and at the warning, 1.0 s in: that one comes half a second before the last jump that frees him ({@link Player#QUICKSAND_FREE_DEPTH}). */
    static final float PULL_DEPTH = 8, DEEP_DEPTH = 16;
    private static final int STEP_DROPS = 4, FREE_DROPS = 7, PULL_BUBBLES = 2, DEEP_BUBBLES = 3, DROWN_BUBBLES = 5;

    /** What has sounded since he last went in. */
    private enum Told { NOTHING, STEP, PULL, DEEP, DROWN }

    private final GameContext game;
    private final RoomFx fx;
    private final RoomGround ground;
    private final Rectangle body = new Rectangle();
    private Told told = Told.NOTHING;

    MireCues(GameContext game, RoomFx fx, RoomGround ground) {
        this.game = game;
        this.fx = fx;
        this.ground = ground;
    }

    /** A room is entered or begun again. */
    void clear() { told = Told.NOTHING; }

    /** Are his feet in mire? Dust does not rise from it. */
    public boolean holds(Player hero) { return pool(hero) != null; }

    private CollisionBlock pool(Player hero) { return ground.quickSandAt(hero.hitboxBoundsInto(body)); }

    /** After the hero has moved. */
    void update(Player hero) {
        CollisionBlock pool = hero.isOnGround() && !hero.isGotHit() ? pool(hero) : null;
        if (pool == null) { told = Told.NOTHING; return; }
        float depth = body.y + body.height - pool.getY(), x = body.x + body.width / 2f;
        if (told == Told.NOTHING) {
            told = Told.STEP;
            fx.environment.mireDrops(x, pool.getY(), STEP_DROPS);
            fx.sounds.play(game, STEP_SOUND);
        } else if (told == Told.STEP && depth >= PULL_DEPTH) sink(Told.PULL, PULL_SOUND, x, pool, PULL_BUBBLES);
        else if (told == Told.PULL && depth >= DEEP_DEPTH) sink(Told.DEEP, DEEP_SOUND, x, pool, DEEP_BUBBLES);
        else if (told == Told.DEEP && depth > Player.QUICKSAND_FREE_DEPTH) sink(Told.DROWN, DROWN_SOUND, x, pool, DROWN_BUBBLES);
    }

    private void sink(Told now, String sound, float x, CollisionBlock pool, int bubbles) {
        told = now;
        fx.environment.mireBubbles(x, pool.getY(), bubbles);
        fx.sounds.play(game, sound);
    }

    /** He jumps out of it: called as he leaves, in place of the dust of a jump from dry ground. */
    public void tornFree(Player hero) {
        CollisionBlock pool = pool(hero);
        if (pool == null) return;
        fx.environment.mireDrops(body.x + body.width / 2f, pool.getY(), FREE_DROPS);
        fx.sounds.play(game, FREE_SOUND);
    }
}
