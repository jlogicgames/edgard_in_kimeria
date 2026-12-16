package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.player.Player;

/** Port of Dart's {@code RedMob}: like {@link YellowMob} but attacks in melee range instead of just charging. Its calm walk and
 * notice are {@link WalkingMob}'s (D173). */
public class RedMob extends WalkingMob<RedMob.State> {
    public enum State {IDLE, RUN, HIT, ATTACK, WALK, NOTICE}

    private static final float STEP_TIME = 0.1f;
    /** The lying body in the 48x32 frame, the death clip's last (D101): what a weapon or a stomp reaches. */
    private static final Hitbox BODY = Hitbox.rect(3, 25, 26, 7);
    /** The body's crumble chips, its live palette (D117): wine tunic, scarlet lights, its folds and the bone whip. */
    private static final float[][] CHIPS = {{.424f, 0, .078f}, {.973f, .016f, .251f}, {.227f, 0, .063f}, {.722f, .659f, .596f}};
    // The attack animation has 4 frames of STEP_TIME * 2 each: two wind-up frames (raised arm),
    // one strike frame (whip out) and one recovery frame. Only the strike frame is dangerous. The times below are the
    // attack's base timeline: the longer-warnings assist plays the wind-up slower, the rest keeps its length (D171).
    private static final float ATTACK_FRAME_TIME = STEP_TIME * 2;
    private static final float WINDUP_TIME = ATTACK_FRAME_TIME * 2;
    private static final float ATTACK_TIME = ATTACK_FRAME_TIME * 4;
    private static final String WHIP_SOUND = "whip_crack", WINDUP_SOUND = "whip_windup", WINDUP_LONG_SOUND = "whip_windup_long";
    private static final String NOTICE_SOUND = "red_mob_notice";

    private final Hitbox attackHitbox;
    private boolean isAttacking = false, whipHeard;
    private float attackElapsed = 0f;
    /** The wind-up of the attack under way, sampled once at its start (D7): longer with the assist. */
    private float windup = WINDUP_TIME;

    public RedMob(Assets assets, GameContext game, float x, float y, float w, float h,
                  float offNeg, float offPos) {
        super(assets, game, "Mobs", x, y, w, h, offNeg, offPos, State.class, State.HIT, BODY, CHIPS,
            State.IDLE, State.RUN, State.WALK, State.NOTICE, STEP_TIME, NOTICE_SOUND);
        // The art body is x 5..25, y 3..32 of the 48x32 frame (red-mob.grid; the run's back foot reaches
        // x 2). The hitbox (bottom on the feet) keeps enemies easy to hit and stomp (D10).
        hitbox = Hitbox.rect(6, 4, 20, 28);
        // What kills on touch stays inside the art, as it was originally.
        hurtbox = Hitbox.rect(10, 6, 14, 26);
        // The whip as drawn in the strike frame: from the body's front edge to its tip at x=32.
        attackHitbox = Hitbox.rect(26, 4, 6, 28);

        putAnimation(State.IDLE, spriteAnimation(4, STEP_TIME, 48, 32, 0, 32 * 5), true);
        putAnimation(State.RUN, spriteAnimation(4, STEP_TIME, 48, 32, 0, 32), true);
        putAnimation(State.HIT, spriteAnimation(4, STEP_TIME, 48, 32, 0, 32 * 4), false);
        putAnimation(State.ATTACK, spriteAnimation(4, STEP_TIME * 2, 48, 32, 0, 32 * 2), false);
        setState(State.IDLE);
    }

    @Override
    public void updateEnemy(float dt) {
        if (isAttacking) {
            attackElapsed += dt;
            if (attackTime() >= ATTACK_TIME) {
                isAttacking = false;
                setState(State.IDLE);
                afterAttack();
            }
        } else {
            turnToHeading();
            velocity.x = 0;
            // The mob winds up as soon as the whip, where it will land, reaches the player: from any mood (D173).
            if (attackTouchesPlayer()) performAttack();
            else live(dt);
        }
        checkHorizontalCollisions(ground);
        applyGravity(dt);
        checkVerticalCollisions(ground, dt);
        checkAttackCollision();
    }

    @Override
    public Rectangle attackBounds() {
        return boundsOf(attackHitbox);
    }

    @Override
    protected Rectangle attackBoundsInto(Rectangle out) {
        return boundsInto(attackHitbox, out);
    }

    @Override
    public boolean isAttackActive() {
        float t = attackTime();
        return isAttacking && t >= WINDUP_TIME && t < WINDUP_TIME + ATTACK_FRAME_TIME;
    }

    /** The attack's place on its base timeline: the sampled wind-up is spread evenly over the base one, then second for second. */
    private float attackTime() {
        return attackElapsed < windup ? attackElapsed / (windup / WINDUP_TIME) : attackElapsed - (windup - WINDUP_TIME);
    }

    /** The whip's frames follow the attack's own clock, so a longer wind-up is drawn longer and the strike frame is the harmful one. */
    @Override
    protected void tickAnimation(float dt) {
        if (isAttacking) stateTime = attackTime();
        else super.tickAnimation(dt);
    }

    private void performAttack() {
        if (isAttacking || player.isGotHit()) return;
        isAttacking = true;
        attackElapsed = 0f;
        TrapWarnings warnings = game.trapWarnings();
        windup = warnings != null ? warnings.unhalvedDuration(WINDUP_TIME) : WINDUP_TIME;
        whipHeard = false;
        setState(State.ATTACK);
        if (game.playSounds()) game.playSound(windup > WINDUP_TIME ? WINDUP_LONG_SOUND : WINDUP_SOUND);
    }

    private void checkAttackCollision() {
        if (isAttackActive() && !whipHeard) {  // one crack per whip, hit or miss (D93, #447)
            whipHeard = true;
            if (game.playSounds()) game.playSound(WHIP_SOUND);
        }
        if (isAttackActive() && attackTouchesPlayer()) {
            player.collidedWithActor(false);
        }
    }

    @Override
    public void revisit(Player nextPlayer) {
        super.revisit(nextPlayer);
        isAttacking = false; // back calm at its spawn, with no attack left over
    }

    @Override
    protected void setDefeated() {
        super.setDefeated();
        isAttacking = false; // a mob killed mid-whip leaves no live attack behind
    }
}
