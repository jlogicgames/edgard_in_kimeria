package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.testsupport.RouteHero;
import com.jlogicsoftware.kimeria.entity.enemy.Snail;
import com.jlogicsoftware.kimeria.entity.objects.FallingStone;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;

import java.util.Set;

/**
 * How the scripted (mastered) hero of the forest-1 route tests answers the snail (D106) and a thorn tuft (D44) while he walks
 * right: he jumps a gob flying at him when it is {@link #GOB_JUMP_GAP} px from his body, swings at a live snail just ahead,
 * and jumps a tuft from {@link #TUFT_TAKE_OFF} px before it. Shared by the three spider rooms of #500 (D105).
 */
final class ScriptedAnswers {
    /** Gap from the gob's core to the hero's body at which he jumps it (closing at up to 220 px/s, a jump clears the line in 0.04 s). */
    static final float GOB_JUMP_GAP = 24;
    /** Gap from the hero's body to a live snail's at which he swings (the blade reaches from closer than 22 px). */
    static final float SWORD_GAP = 8;
    /**
     * Gap at which a hero walking on starts his swing at a snail: since D169 the blade is out only 0.2 s after the press, so he
     * presses earlier than {@link #SWORD_GAP}. At 8 and 12 px the gob he meets in the wind-up hits him in forest-1-route with the
     * assist; at 16 and 20 px he passes at every start (measured 2026-11-30). The route room's own finishing blow
     * ({@code Forest1RouteTest}) starts from the same gap.
     */
    static final float WALK_SWING_GAP = 16;
    /** Take-off distance before a tuft (its measured window is 3 to 83 px since D166, 2 to 61 before). */
    static final float TUFT_TAKE_OFF = 30;

    private static final Rectangle ME = new Rectangle(), IT = new Rectangle();

    private ScriptedAnswers() { }

    static Snail snail(Level l, float fromX, float toX) {
        for (int i = 0; i < l.objects.size(); i++)
            if (l.objects.get(i) instanceof Snail s && s.getX() >= fromX && s.getX() < toX) return s;
        return null;
    }

    static ThornTrap tuft(Level l) {
        for (int i = 0; i < l.objects.size(); i++) if (l.objects.get(i) instanceof ThornTrap t) return t;
        return null;
    }

    /** How far short of an ahead stone's shards the hero stops (body edge to their edge). */
    static final float SHARDS_STOP = RouteHero.SHARDS_STOP;

    /** True while a stone that strikes ahead (#945) hangs or falls over the shards just before the hero: he stands still until it has landed. */
    static boolean shardsAhead(Level l) {
        for (int i = 0; i < l.objects.size(); i++) if (l.objects.get(i) instanceof FallingStone s && s.ahead() && !s.isSpent()) {
            float gap = s.shardBounds().x - (l.player.hitboxBoundsInto(ME).x + ME.width);
            if (gap >= 0 && gap <= SHARDS_STOP) return true;
        }
        return false;
    }

    static void jump(Set<Integer> held, Set<Integer> pressed) { held.add(Input.Keys.J); pressed.add(Input.Keys.J); }

    /** True when a gob is in flight towards the grounded hero and within {@link #GOB_JUMP_GAP} of his body. */
    static boolean gobClose(Level l, Snail s) {
        if (s == null || !s.gobActive() || !l.player.isOnGround()) return false;
        Rectangle me = l.player.hitboxBoundsInto(ME);
        float gob = s.gobX(), half = Snail.GOB_CORE / 2;
        float gap = gob < me.x ? me.x - (gob + half) : gob - half - (me.x + me.width);
        return gap <= GOB_JUMP_GAP && s.gobY() > me.y && s.gobY() < me.y + me.height;
    }

    /** True when a live snail is just ahead of the grounded hero, at most {@link #WALK_SWING_GAP} from him. */
    static boolean snailInReach(Level l, Snail s) {
        if (s == null || s.isDefeated() || !l.player.isOnGround()) return false;
        Rectangle me = l.player.hitboxBoundsInto(ME), it = s.hitboxBoundsInto(IT);
        return it.x >= me.x && it.x - (me.x + me.width) < WALK_SWING_GAP && it.y < me.y + me.height && it.y + it.height > me.y;
    }

    /** True when the tuft is {@link #TUFT_TAKE_OFF} px or closer ahead of the grounded hero. */
    static boolean tuftAhead(Level l, ThornTrap t) {
        if (t == null || !l.player.isOnGround()) return false;
        Rectangle me = l.player.hitboxBoundsInto(ME);
        float gap = t.getX() - (me.x + me.width);
        return gap >= 0 && gap <= TUFT_TAKE_OFF;
    }

    /**
     * One frame of going to finish a live snail on the hero's floor, either side of him: jump a close gob, else walk towards it and,
     * facing it inside the sword's reach, swing (once per swing: {@code swinging} holds the last frame's decision). Returns whether it swings.
     */
    static boolean finish(Level l, Snail s, boolean swinging, Set<Integer> held, Set<Integer> pressed) {
        return finish(l, s, SWORD_GAP, swinging, held, pressed);
    }

    /** {@link #finish} swinging from {@code swingGap} px. */
    static boolean finish(Level l, Snail s, float swingGap, boolean swinging, Set<Integer> held, Set<Integer> pressed) {
        Rectangle me = l.player.hitboxBoundsInto(ME), it = s.hitboxBoundsInto(IT);
        boolean left = it.x + it.width / 2 < me.x + me.width / 2;
        float gap = left ? me.x - (it.x + it.width) : it.x - (me.x + me.width);
        if (gobClose(l, s)) { held.add(left ? Input.Keys.A : Input.Keys.D); jump(held, pressed); return false; }
        boolean facing = l.player.facingRight != left;
        boolean swing = l.player.isOnGround() && facing && gap < swingGap;
        if (!swing) held.add(left ? Input.Keys.A : Input.Keys.D);
        else if (!swinging) pressed.add(Input.Keys.K);
        return swing;
    }

    /**
     * One frame of the walk right through a snail (and a tuft, when {@code tuft} is not null): jump a close gob, swing at a snail in
     * reach (once per swing: {@code swinging} holds the last frame's decision), else walk on. Returns whether it swings.
     */
    static boolean walkRight(Level l, Snail s, ThornTrap tuft, boolean swinging, Set<Integer> held, Set<Integer> pressed) {
        held.add(Input.Keys.D);
        if (gobClose(l, s) || tuftAhead(l, tuft)) jump(held, pressed);
        boolean swing = snailInReach(l, s);
        if (swing && !swinging) pressed.add(Input.Keys.K);
        return swing;
    }
}
