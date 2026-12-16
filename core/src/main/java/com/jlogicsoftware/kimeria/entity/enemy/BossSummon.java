package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.world.RoomFx;
import com.jlogicsoftware.kimeria.world.RoomGround;

/**
 * The forest boss's beetle summon (#713, D175; the card is in docs/BOSS.md): {@value #BEETLES} flying beetles that come out of
 * three fixed places under the ceiling ({@link BossArena#entryCentreX}) and then hunt the hero ({@link FlyingBeetle}, summoned).
 * Only one of them dives at a time, only while the boss walks, stands or recovers, and never where its burst would reach a
 * protected span (D59). The beetles are made with the boss and reused by every summon: nothing is allocated after the
 * constructor. The clocks advance only in {@link #update}, so pause freezes them. World Y grows downward.
 */
public final class BossSummon {
    public static final int BEETLES = 3;
    /** No beetle commits sooner than this after one burst or was killed. */
    public static final float QUIET_SECONDS = 1f;
    /** Each hovers this far beside the hero's middle (left, over him, right), inside its commit reach. */
    public static final float HOVER_SPACING = 32;
    /** The wind-up's specks per place and second, at its start and at its end, as the beetle's own wind-up. */
    private static final float SPECKS_START = 30, SPECKS_END = 90;
    private static final float HALF = .5f;
    private static final String CALL_SOUND = "boss_summon_call", ARRIVE_SOUND = "boss_summon_arrive";

    private final GameContext game;
    private final RoomGround ground;
    private final RoomFx fx;
    private final BossArena arena;
    private final Boss boss;
    private final FlyingBeetle[] beetles = new FlyingBeetle[BEETLES];
    private final Rectangle placeScratch = new Rectangle();
    private float quiet = QUIET_SECONDS, windup, speckDue;

    BossSummon(Assets assets, GameContext game, RoomGround ground, RoomFx fx, BossArena arena, Boss boss) {
        this.game = game;
        this.ground = ground;
        this.fx = fx;
        this.arena = arena;
        this.boss = boss;
        for (int i = 0; i < BEETLES; i++) {
            beetles[i] = new FlyingBeetle(assets, game, 0, 0, FlyingBeetle.FRAME_WIDTH, FlyingBeetle.FRAME_HEIGHT, 0, 0);
            beetles[i].setRoom(ground, fx);
            beetles[i].join(this, (i - BEETLES / 2) * HOVER_SPACING);
        }
    }

    void setPlayer(Player player) {
        for (int i = 0; i < BEETLES; i++) beetles[i].setPlayer(player);
    }

    /** The beetle of entry place {@code i}, in the commit order, for tests. */
    public FlyingBeetle beetle(int i) { return beetles[i]; }

    /** True while a summoned beetle is in play and alive: no special attack starts then, and the special clock stands still. */
    public boolean anyAlive() {
        for (int i = 0; i < BEETLES; i++) if (beetles[i].isLiveSummon()) return true;
        return false;
    }

    /** True while one of them winds up or dives: the boss then stands and starts no sweep. */
    public boolean committed() {
        for (int i = 0; i < BEETLES; i++) if (beetles[i].isLiveSummon() && beetles[i].isCommitted()) return true;
        return false;
    }

    /** The wind-up begins: the call is heard. */
    void call() {
        windup = speckDue = 0;
        if (game.playSounds()) game.playSound(CALL_SOUND);
    }

    /** The wind-up under way, {@code seconds} long: specks gather at the three places, thicker toward its end. */
    void gather(float dt, float seconds) {
        windup += dt;
        float progress = Math.min(1f, windup / seconds);
        speckDue += (SPECKS_START + (SPECKS_END - SPECKS_START) * progress) * dt;
        while (speckDue >= 1) {
            speckDue -= 1;
            for (int i = 0; i < BEETLES; i++) fx.beetle.gather(arena.entryCentreX(i), arena.entryCentreY());
        }
    }

    /** True when the hero stands in none of the three places: a beetle never appears on the hero. */
    boolean placesClear(Rectangle heroBody) {
        for (int i = 0; i < BEETLES; i++) if (arena.entryBoundsInto(i, placeScratch).overlaps(heroBody)) return false;
        return true;
    }

    /**
     * The three come out of their places, before the boss in the room's objects, so a sword or a fireball that reaches both
     * meets the beetle first. A body still lying from the last summon crumbles, since its storage is used again.
     */
    void release() {
        quiet = QUIET_SECONDS;
        for (int i = 0; i < BEETLES; i++) {
            FlyingBeetle beetle = beetles[i];
            beetle.crumble(); // nothing when no body lies here
            ground.objects.remove(beetle); // its body may still lie there
            ground.objects.add(ground.objects.indexOf(boss), beetle);
            beetle.arrive(arena.entryCentreX(i), arena.entryCentreY());
            fx.beetle.arrive(arena.entryCentreX(i), arena.entryCentreY());
        }
        if (game.playSounds()) game.playSound(ARRIVE_SOUND);
    }

    void update(float dt) { quiet += dt; }

    /** One of them burst or was killed: the others wait {@value #QUIET_SECONDS} s. */
    void quietFromNow() { quiet = 0; }

    /**
     * Whether {@code beetle} may commit to a dive that starts with its middle at {@code fromX} and ends at {@code toX}: the hero
     * can fight, the boss walks, stands or recovers, no other one is winding up or diving, the quiet time has passed, and its
     * burst, anywhere along that line, stays off the entrance and the exit (D59).
     */
    boolean mayCommit(FlyingBeetle beetle, float fromX, float toX, float blastHalfWidth) {
        if (quiet < QUIET_SECONDS || !boss.leavesTheDive()) return false;
        for (int i = 0; i < BEETLES; i++)
            if (beetles[i] != beetle && beetles[i].isLiveSummon() && beetles[i].isCommitted()) return false;
        return arena.offSpans(Math.min(fromX, toX) - blastHalfWidth, Math.max(fromX, toX) + blastHalfWidth);
    }

    /**
     * Whether the hero is under a platform at {@code heroX}: any surface between the arena's ceiling over him and {@code heroTop}
     * is shelter, and no beetle commits.
     */
    boolean sheltered(float heroX, float heroTop) {
        float ceiling = arena.ceilingOver(heroX - HALF, heroX + HALF) + HALF;
        return !Float.isNaN(ground.surfaceUnder(heroX, ceiling, heroTop));
    }

    /** The beetle's body middle kept between the arena's walls. */
    float withinWalls(float centreX, float halfBody) {
        return Math.max(arena.left() + halfBody, Math.min(arena.right() - halfBody, centreX));
    }

    float floor() { return arena.floor(); }

    /** The boss is beaten: every live beetle drops out of the air in a puff, without a burst; lying bodies stay. */
    void dismiss() {
        for (int i = 0; i < BEETLES; i++) beetles[i].vanish();
    }

    /** The live ones, drawn in front of the treant, whose antlers would else hide them. */
    void render(Batch batch) {
        for (int i = 0; i < BEETLES; i++) if (beetles[i].isLiveSummon()) beetles[i].draw(batch);
    }
}
