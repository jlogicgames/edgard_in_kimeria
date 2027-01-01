package com.jlogicsoftware.kimeria.entity.enemy;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.effects.BossFeedback;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.entity.Hitbox;
import com.jlogicsoftware.kimeria.entity.objects.BossLift;
import com.jlogicsoftware.kimeria.entity.objects.Escalator;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.physics.CollideBody;
import com.jlogicsoftware.kimeria.world.Level;

/** Forest boss. Damage is resolved by Level AFTER the player's sword and movement. */
public final class Boss extends Enemy<Boss.State> implements CollideBody {
    public enum State { THRONE, WALK, IDLE, NORMAL, HURT, WARNING, COUNTER, COUNTER_RECOVERY, RECOVERY, DEAD, ROCKS, ROOTS, BLOW, LIFT, SUMMON, STOMP_TELL }
    public static final int MAX_ENERGY = 12;
    private static final int FIREBALL_DAMAGE = 2;
    public static final float SPEED = 65f, WAKE_DISTANCE = 160f;
    public static final float ATTACK_SPEED = 1.5f * 1.5f;
    /** Blue channel of the orange tint drawn over the counter sequence (red stays 1, green pulses). */
    private static final float COUNTER_TINT_BLUE = .15f;
    public static final float NORMAL_FRAME = .35f / ATTACK_SPEED, NORMAL_DURATION = NORMAL_FRAME * 4;
    /** The sweep's two wind-up poses. With {@link #WARNING_DURATION} the warnings the assist lengthens (D171). */
    public static final float NORMAL_WINDUP = NORMAL_FRAME * 2;
    /** Where the sweep's damaging frame ends, on its base timeline. */
    private static final float NORMAL_STRIKE_END = NORMAL_FRAME * 3;
    public static final float HURT_DURATION = .2f, WARNING_DURATION = 1.15f;
    public static final float COUNTER_DURATION = .3f / ATTACK_SPEED, RECOVERY_DURATION = .3f, DEATH_DURATION = .8f;
    /** A special attack is ready this long after the boss wakes and after the last special ended (#625, D157). */
    public static final float SPECIAL_COOLDOWN = 3f;
    /** The ready special by the hero's place: a blow at most this far (body centres), rocks beyond {@link #ROCKS_DISTANCE}. */
    public static final float BLOW_DISTANCE = 56f, ROCKS_DISTANCE = 160f;
    /**
     * The platform lift (#699, D174): ready this long after the wake and after the platforms are back down (and, as every
     * special, {@link #SPECIAL_COOLDOWN} after the last special); the platforms then stay up {@link #LIFT_HOLD} s.
     */
    public static final float LIFT_COOLDOWN = 10f, LIFT_HOLD = 6f;
    /** After this many specials chosen by the hero's place the next ready one is the beetle summon (#713, D175). */
    public static final int PLACE_SPECIALS_PER_SUMMON = 2;
    /**
     * Poise of the sweep: from the crouch pose to the end of the damaging frame a landed hit does not interrupt it. Times of the
     * sweep's base timeline: with the assist the wind-up poses, and so this window, are stretched (D171).
     */
    public static final float POISE_FROM = NORMAL_FRAME, POISE_TO = NORMAL_STRIKE_END;
    /**
     * The head-stomp blast (D204): after this many stomps in a row on the head the boss tells, and on the fall that would be the next
     * one it goes off instead. The assist doubles the tell and starts it one stomp earlier.
     */
    public static final int STOMPS_TO_BLAST = 3;
    /** A tell the hero never answers (he hangs in the air, say) ends after this long. */
    private static final float STOMP_TELL_LIMIT = 3f;
    /** A fall this far under the head's top, at most one frame at the slowest frame rate played, still counts as the blast's band. */
    private static final float STOMP_BLAST_OVERSHOOT = 24f;
    /** The hero's feet this far above the floor line, or more, is "on a platform". */
    private static final float FLOOR_SLACK = 1f;
    private static final float HALF = .5f;
    private static final float BLOOD_IMPACT_Y_FRACTION = .45f;
    /** The treant's frames (#699, D174): 96 x 96, eight a row on Boss.png (docs/BOSS.md, "Sheet inspection"). */
    public static final int FRAME = 96;
    private static final int SHEET_COLUMNS = 8;
    private static final String SHEET = "images/enemy/Boss.png";
    /** The body (the trunk from the head to the feet; the antlers and arm twigs lie outside it): x 25..48, y 50..95. */
    private static final Hitbox BODY_BOX = Hitbox.rect(25, 50, 24, 46);
    /**
     * The sweep's flat trail at the knees, x 49..64, y 86..91 of the sweep frame (boss.grid): 15 px past the body, as the axe
     * reached, so the hero's sword (22 px) still outreaches it and a press before the sweep can interrupt it.
     */
    private static final Hitbox NORMAL_BOX = Hitbox.rect(48, 84, 17, 10);
    /**
     * The counter's tall crescent, x 25..76, y 37..95 of both counter frames (boss.grid): in front of the body and over its
     * head, where the arc passes (a hero bouncing on the head is caught); never behind the body.
     */
    private static final Hitbox COUNTER_BOX = Hitbox.rect(25, 37, 52, 59);
    /** The Tiled marker is 32 x 32: the body stands centred on it, the feet on its bottom edge. */
    private static final float MARKER_SIZE = 32;
    private static final int THRONE_ROW = 0, WALK_ROW = 1, IDLE_ROW = 2, NORMAL_ROW = 3, COUNTER_ROW = 4, HURT_ROW = 5,
        DEAD_ROW = 6, SPECIALS_ROW = 7, LIFT_ROW = 8, SUMMON_ROW = 9;
    private static final int THRONE_FRAMES = 4, WALK_FRAMES = 8, IDLE_FRAMES = 8, NORMAL_FRAMES = 4, HURT_FRAMES = 4,
        DEAD_FRAMES = 6, ROCKS_FRAMES = 2, ROOTS_FRAMES = 2, BLOW_FRAMES = 3, LIFT_FRAMES = 6, SUMMON_FRAMES = 3, WARNING_FRAMES = 2, COUNTER_FRAMES = 2;
    private static final int COUNTER_COLUMN = 2, ROOTS_COLUMN = 2, BLOW_COLUMN = 4;
    /** Bark chips the husk crumbles into when the dead boss is removed (#699). */
    private static final int HUSK_CHIPS = 14;
    private static final float THRONE_FRAME = .2f, WALK_FRAME = .1f, IDLE_FRAME = .1f, HURT_FRAME = .05f;
    private static final String NORMAL_SOUND = "boss_sweep", COUNTER_SOUND = "boss_sweep_counter";
    private static final String WINDUP_SOUND = "boss_sweep_windup", WINDUP_LONG_SOUND = "boss_sweep_windup_long";
    private static final String LIFT_SOUND = "boss_lift_call";
    private int energy = MAX_ENERGY;
    private final BossFeedback feedback = new BossFeedback();
    private float elapsed;
    /** The sweep's wind-up or the counter warning under way, sampled once at its start (D7): longer with the assist. */
    private float warning;
    private boolean awakened, completedStrike, abandoned, strikeHeard;
    private final BossAttacks attacks;
    /** Fight seconds since the boss woke or the last special ended. */
    private float specialClock;
    /** The one hit a poise window lets through has landed on this attack. */
    private boolean poiseSpent;
    /** Fight seconds the platforms have lain at rest since the wake, and seconds they have stood at full height. */
    private float liftClock, liftHeld;
    /** The lift's wind-up sampled at its start (D7), and whether the platforms have been sent up. */
    private float liftWarning;
    private boolean liftSent;
    /** Specials chosen by the hero's place since the wake (rocks, roots, blow; the lift is not counted). */
    private int placeSpecials;
    /** Of those, the ones since the last summon; and the summon's wind-up sampled at its start (D7). */
    private int placeSinceSummon;
    private float summonWarning;
    private final BossSummon summon;
    /** The fight is the level's: its lifts, its end and its shakes. */
    private final Level level;
    private Escalator escalator;
    /** Head stomps in a row since the hero last stood on something, hit the boss or the boss last began anything (D204). */
    private int stompCount;
    /** The fall that would have been the next stomp met the armed boss this frame: the blast goes off in {@link #resolveCombat}. */
    private boolean stompBlastDue;

    /** @param arena where the special attacks may reach ({@code RoomChecks.bossArena}) */
    public Boss(Assets assets, GameContext game, Level level, float x, float y, BossArena arena) {
        super(assets, game, "Boss", x + MARKER_SIZE * HALF - (BODY_BOX.offsetX + BODY_BOX.width * HALF),
            y + MARKER_SIZE - FRAME, FRAME, FRAME, 0, 0, State.class);
        this.level = level;
        attacks = arena != null ? new BossAttacks(assets, game, level.fx, arena) : null;
        summon = arena != null ? new BossSummon(assets, game, level.ground, level.fx, arena, this) : null;
        // The trunk is drawn in BODY_BOX on every live frame; the trails fill NORMAL_BOX on the sweep and COUNTER_BOX on both
        // counter frames, and lie nowhere else outside the body (tools/test_enemy_sprites.py, D10).
        hitbox = BODY_BOX;
        putAnimation(State.THRONE, row(THRONE_FRAMES, THRONE_FRAME, 0, THRONE_ROW), true);
        putAnimation(State.WALK, row(WALK_FRAMES, WALK_FRAME, 0, WALK_ROW), true);
        putAnimation(State.IDLE, row(IDLE_FRAMES, IDLE_FRAME, 0, IDLE_ROW), true);
        putAnimation(State.NORMAL, row(NORMAL_FRAMES, NORMAL_FRAME, 0, NORMAL_ROW), false);
        putAnimation(State.HURT, row(HURT_FRAMES, HURT_FRAME, 0, HURT_ROW), false);
        // The counter row: the two warning poses (the arm drawn back, the eyes white), then the two crescent poses, the
        // last held through COUNTER_RECOVERY.
        putAnimation(State.WARNING, row(WARNING_FRAMES, WARNING_DURATION / WARNING_FRAMES, 0, COUNTER_ROW), false);
        putAnimation(State.COUNTER, row(COUNTER_FRAMES, COUNTER_DURATION / COUNTER_FRAMES, COUNTER_COLUMN, COUNTER_ROW), false);
        putAnimation(State.COUNTER_RECOVERY, row(1, RECOVERY_DURATION, COUNTER_COLUMN + 1, COUNTER_ROW), false);
        putAnimation(State.RECOVERY, row(IDLE_FRAMES, IDLE_FRAME, 0, IDLE_ROW), true);
        putAnimation(State.DEAD, row(DEAD_FRAMES, DEATH_DURATION / DEAD_FRAMES, 0, DEAD_ROW), false);
        // The specials (#699): two stamps a rock, the arm twigs into the soil, the core flaring; the lift rears up.
        putAnimation(State.ROCKS, row(ROCKS_FRAMES, BossAttacks.ROCK_INTERVAL / ROCKS_FRAMES, 0, SPECIALS_ROW), true);
        putAnimation(State.ROOTS, row(ROOTS_FRAMES, TrapWarnings.BOSS_ROOTS_WARNING_SECONDS, ROOTS_COLUMN, SPECIALS_ROW), false);
        putAnimation(State.BLOW, row(BLOW_FRAMES, TrapWarnings.BOSS_BLOW_WARNING_SECONDS / BLOW_FRAMES, BLOW_COLUMN, SPECIALS_ROW), false);
        putAnimation(State.LIFT, row(LIFT_FRAMES, (TrapWarnings.BOSS_LIFT_WARNING_SECONDS + BossLift.MOVE_SECONDS) / LIFT_FRAMES, 0, LIFT_ROW), false);
        putAnimation(State.SUMMON, row(SUMMON_FRAMES, TrapWarnings.BOSS_SUMMON_WARNING_SECONDS / SUMMON_FRAMES, 0, SUMMON_ROW), false);
        // The head-stomp tell is the blow's pose: the core flares white (D204).
        putAnimation(State.STOMP_TELL, row(BLOW_FRAMES, TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS / BLOW_FRAMES, BLOW_COLUMN, SPECIALS_ROW), false);
        facingRight = false;
        change(State.THRONE);
    }

    /** {@code count} frames of one sheet row from {@code column} on. */
    private com.badlogic.gdx.graphics.g2d.Animation<com.badlogic.gdx.graphics.g2d.TextureRegion> row(int count, float seconds, int column, int row) {
        return assets.animation(SHEET, count, seconds, FRAME, FRAME, column * FRAME, row * FRAME, SHEET_COLUMNS);
    }

    /** One cue per sweep, at the start of its active frame, hit or miss (D93, #447); never after an abandon. */
    private void sweepSound(String name) {
        if (strikeHeard) return;
        strikeHeard = true;
        if (game.playSounds()) game.playSound(name);
    }

    @Override public void setPlayer(Player player) {
        super.setPlayer(player);
        if (summon != null) summon.setPlayer(player);
    }

    /** The beetle summon, for tests; null for a boss built without an arena. */
    public BossSummon summon() { return summon; }
    /** True while a summoned beetle may start a dive: the boss walks, stands or recovers, and the fight is on (D175). */
    boolean leavesTheDive() {
        return !abandoned && !isDefeated() && player.canFight()
            && (current == State.WALK || current == State.IDLE || current == State.RECOVERY);
    }

    public int energy() { return energy; }
    public BossFeedback feedback() { return feedback; }
    public void updatePresentation(float realDt) { feedback.update(realDt); }

    /** A retry already has full real energy; only its display animates during the existing arrival. */
    public void showRestoration(int previousEnergy) {
        feedback.restored(previousEnergy, MAX_ENERGY);
        if (game.playSounds()) game.playSound("boss_restore");
    }
    public boolean isDefeated() { return energy == 0; }
    public boolean deathFinished() { return isDefeated() && elapsed >= DEATH_DURATION; }
    public boolean awakened() { return awakened; }
    /** The special attacks, for the room's load check and tests; null for a boss built without an arena. */
    public BossAttacks attacks() { return attacks; }
    public boolean specialReady() { return attacks != null && specialClock >= SPECIAL_COOLDOWN; }
    /** True during a special attack, its whole wind-up included. */
    public boolean isSpecial() {
        return current == State.ROCKS || current == State.ROOTS || current == State.BLOW || current == State.LIFT
            || current == State.SUMMON;
    }
    /** Head stomps in a row, for tests (D204). */
    public int stompCount() { return stompCount; }
    /** True while the boss tells a head-stomp blast. */
    public boolean isStompTell() { return current == State.STOMP_TELL; }
    /** True once the lift's own clock has run (the shared special clock is checked apart). */
    public boolean liftReady() { return liftClock >= LIFT_COOLDOWN; }
    /** Specials chosen by the hero's place since the wake, for tests; the lift and the summon are not counted. */
    public int placeSpecials() { return placeSpecials; }
    /** True while a landed hit takes its energy but cannot interrupt: a special attack, or the committed part of the sweep. */
    public boolean isPoised() { return isSpecial() || (current == State.NORMAL && attackTime() >= POISE_FROM && attackTime() < POISE_TO); }
    /** True while a hit changes nothing: the orange sequence, and a poised attack that has already taken its one hit. */
    public boolean rejectsHits() { return isCounterSequence() || (isPoised() && poiseSpent); }

    private void change(State state) {
        setState(state);
        elapsed = stateTime = 0;
        strikeHeard = poiseSpent = false;
        // Anything the boss begins but walking, standing, recovering and the tell ends the run of head stomps (D204).
        if (state != State.WALK && state != State.IDLE && state != State.RECOVERY && state != State.STOMP_TELL) endStomps();
        velocity.x = 0;
        float base = baseWarning();
        TrapWarnings warnings = game.trapWarnings();
        warning = warnings != null ? warnings.unhalvedDuration(base) : base;
        // The sweep's wind-up is heard as it starts (D93, #240), the long cue with the assist.
        if (state == State.NORMAL && game.playSounds()) game.playSound(warning > NORMAL_WINDUP ? WINDUP_LONG_SOUND : WINDUP_SOUND);
    }

    /** The base length of the current state's assisted warning; 0 for a state without one. */
    private float baseWarning() {
        return current == State.NORMAL ? NORMAL_WINDUP : current == State.WARNING ? WARNING_DURATION : 0;
    }

    /**
     * {@link #elapsed} on the state's base timeline: a sampled warning is spread evenly over its base length (drawn poses,
     * poise, strike and sound follow it), and what comes after runs second for second. Without a warning, {@code elapsed}.
     */
    private float attackTime() {
        float base = baseWarning();
        if (base == 0) return elapsed;
        return elapsed < warning ? elapsed / (warning / base) : elapsed - (warning - base);
    }

    /**
     * Starts the ready special chosen by where the hero stands (D7, no chance): the lift first when its clock has run and the
     * hero is on the floor (D174), else the beetle summon after two specials chosen by place (D175), else rocks when on a
     * platform or far, the blow when close, else the roots. False, the boss fighting on and the special staying ready, while
     * the hero is in the air or swinging or the chosen attack cannot be placed off the protected spans; and no special at all
     * while a summoned beetle is alive.
     */
    private boolean startSpecial() {
        // A jump delays the choice until the landing, and a swing until it ends (D174): a hero locked in his 0.5 s swing could
        // not leave a special that started under it.
        if (!specialReady() || !player.isOnGround() || player.isSwinging() || summon.anyAlive()) return false;
        Rectangle me = hitboxBoundsInto(bodyScratch), hero = player.hitboxBoundsInto(otherScratch);
        float heroX = hero.x + hero.width * HALF, bossX = me.x + me.width * HALF, distance = Math.abs(heroX - bossX);
        boolean onPlatform = hero.y + hero.height < attacks.arena().floor() - FLOOR_SLACK;
        // The lift comes first, on its own clock, when the hero stands on the floor: it takes the platforms from him (D174).
        if (!onPlatform && liftReady() && level.bossLiftsAtRest()) {
            attacks.clear();
            change(State.LIFT);
            liftClock = 0;
            liftSent = false;
            TrapWarnings warnings = game.trapWarnings();
            liftWarning = warnings != null ? warnings.duration(TrapWarnings.BOSS_LIFT_WARNING_SECONDS) : TrapWarnings.BOSS_LIFT_WARNING_SECONDS;
            if (game.playSounds()) game.playSound(LIFT_SOUND);
            return true;
        }
        if (placeSinceSummon >= PLACE_SPECIALS_PER_SUMMON) {
            attacks.clear();
            change(State.SUMMON);
            TrapWarnings warnings = game.trapWarnings();
            summonWarning = warnings != null ? warnings.duration(TrapWarnings.BOSS_SUMMON_WARNING_SECONDS)
                : TrapWarnings.BOSS_SUMMON_WARNING_SECONDS;
            summon.call();
            return true;
        }
        State state = onPlatform || distance > ROCKS_DISTANCE ? State.ROCKS : distance <= BLOW_DISTANCE ? State.BLOW : State.ROOTS;
        BossAttacks.Kind kind = state == State.ROCKS ? BossAttacks.Kind.ROCKS
            : state == State.BLOW ? BossAttacks.Kind.BLOW : BossAttacks.Kind.ROOTS;
        if (!attacks.start(kind, heroX, bossX)) return false;
        placeSpecials++;
        placeSinceSummon++;
        change(state);
        return true;
    }

    private void updateAttacks(float dt) {
        if (attacks == null) return;
        Rectangle me = hitboxBoundsInto(bodyScratch), hero = player.hitboxBoundsInto(otherScratch);
        attacks.update(dt, hero.x + hero.width * HALF, me.x + me.width * HALF, me.y + me.height * HALF);
    }

    /** The run of head stomps is over: the count is zero, a pending blast is dropped and a tell is taken back (D204). */
    private void endStomps() {
        stompCount = 0;
        stompBlastDue = false;
        if (attacks != null && attacks.kind() == BossAttacks.Kind.STOMP_BLAST) attacks.clear();
    }

    /** Stomps after which the boss tells: {@link #STOMPS_TO_BLAST}, one less with the assist, whose tell lasts two bounces. */
    private int stompsToTell() {
        TrapWarnings warnings = game.trapWarnings();
        float base = TrapWarnings.BOSS_STOMP_BLAST_WARNING_SECONDS;
        int bounces = warnings != null ? Math.max(1, Math.round(warnings.duration(base) / base)) : 1;
        return STOMPS_TO_BLAST - bounces + 1;
    }

    /** True while the next fall onto the head sets the blast off: the tell is on and the third stomp has been made. */
    private boolean stompBlastArmed() { return current == State.STOMP_TELL && stompCount >= STOMPS_TO_BLAST; }

    /** One stomp has bounced the hero; the third (the second with the assist) starts the tell, wherever the boss stands (D204). */
    private void countStomp() {
        if (!awakened || attacks == null || (current != State.WALK && current != State.IDLE && current != State.RECOVERY
            && current != State.STOMP_TELL)) { stompCount = 0; return; }
        stompCount++;
        if (current == State.STOMP_TELL || stompCount < stompsToTell()) return;
        Rectangle me = hitboxBoundsInto(bodyScratch);
        attacks.start(BossAttacks.Kind.STOMP_BLAST, 0, me.x + me.width * HALF);
        int count = stompCount;
        change(State.STOMP_TELL);
        stompCount = count;
    }

    /** True once a death or transition abandoned this boss: it takes no more hits ({@link #hitByFireball} returns at once). */
    public boolean isAbandoned() { return abandoned; }

    /** Death/transition abandons the attack without emitting damage or a completion event. */
    public void abandonAttack() {
        abandoned = true;
        completedStrike = false;
        velocity.setZero();
        endStomps();
        if (attacks != null) attacks.settle();
    }

    @Override public boolean touchesDuringSwing() { return true; }

    /** After the hero's death: the attack under way finishes, harmless, since resolveCombat is closed to an abandoned boss. */
    private void playOutAttacks(float dt) {
        updateAttacks(dt);
        if (attacks != null && attacks.blowDue()) {
            Rectangle me = hitboxBoundsInto(bodyScratch);
            attacks.detonate(me.x + me.width * HALF, player.hitboxBoundsInto(otherScratch));
        }
    }

    @Override public void update(float dt) {
        if (!game.isGameStarted() || isRemoved()) return;
        dt = Math.min(dt, .05f);
        if (abandoned) {
            playOutAttacks(dt);
            return;
        }
        elapsed += dt;
        if (isDefeated()) {
            stateTime = elapsed;
            if (deathFinished()) {
                // The husk crumbles into bark chips as it goes (D174), the roots' chips over the whole body.
                Rectangle body = hitboxBoundsInto(bodyScratch);
                fx.boss.bark(body.x + body.width * HALF, body.y + body.height, body.height, body.width, HUSK_CHIPS);
                removeFromParent();
            }
            return;
        }
        if (!player.canFight()) { if (player.isGotHit()) abandonAttack(); return; }
        if (summon != null) summon.update(dt);
        // The special clock stands still while a summoned beetle is alive (D175).
        if (awakened && !isSpecial() && (summon == null || !summon.anyAlive())) specialClock += dt;
        if (awakened) updateLiftClocks(dt);
        // Standing on anything but the boss ends the run of stomps, and a tell with it (D204).
        if ((stompCount > 0 || current == State.STOMP_TELL) && player.isOnGround()) {
            boolean tell = current == State.STOMP_TELL;
            endStomps();
            if (tell) change(State.WALK);
        }
        updateAttacks(dt);
        switch (current) {
            case THRONE -> {
                Rectangle me = hitboxBoundsInto(bodyScratch), p = player.hitboxBoundsInto(otherScratch);
                if (Math.abs(p.x + p.width / 2 - me.x - me.width / 2) <= WAKE_DISTANCE
                    && p.y + p.height > me.y && p.y < me.y + me.height) {
                    awakened = true;
                    specialClock = 0;
                    change(State.WALK);
                }
            }
            case WALK, IDLE -> {
                facingRight = directionToPlayer(facingRight ? 1 : -1) > 0;
                // While a summoned beetle winds up or dives, the boss stands and starts no sweep (D175).
                if (summon != null && summon.committed()) { setState(State.IDLE); break; }
                if (startSpecial()) break;
                if (attackTouchesPlayer()) change(State.NORMAL);
                else {
                    setState(State.WALK);
                    velocity.x = (facingRight ? 1 : -1) * SPEED;
                    position.x += velocity.x * dt;
                }
            }
            case NORMAL -> {
                if (attackTime() >= NORMAL_WINDUP) sweepSound(NORMAL_SOUND);
                if (attackTime() >= NORMAL_DURATION) {
                    // Commit only in resolveCombat, after this frame's sword hit can cancel it.
                    completedStrike = true;
                }
            }
            case HURT -> { if (elapsed >= HURT_DURATION) change(State.WARNING); }
            case WARNING -> {
                if (attackTime() >= WARNING_DURATION) {
                    change(State.COUNTER);
                    sweepSound(COUNTER_SOUND); // harmful from this frame: a kill in resolveCombat abandons the boss before the next
                }
            }
            case COUNTER -> { if (elapsed >= COUNTER_DURATION) completedStrike = true; }
            case RECOVERY, COUNTER_RECOVERY -> { if (elapsed >= RECOVERY_DURATION) change(State.WALK); }
            case ROCKS, ROOTS, BLOW -> {
                if (!attacks.holdsBoss()) {
                    specialClock = 0;
                    change(State.RECOVERY);
                }
            }
            case LIFT -> {
                if (!liftSent && elapsed >= liftWarning) {
                    liftSent = true;
                    level.raiseBossLifts();
                }
                if (elapsed >= liftWarning + BossLift.MOVE_SECONDS) {
                    specialClock = 0;
                    change(State.RECOVERY);
                }
            }
            case STOMP_TELL -> { if (elapsed >= STOMP_TELL_LIMIT) { endStomps(); change(State.WALK); } }
            case SUMMON -> summon.gather(dt, summonWarning); // the beetles come out in resolveCombat, after the sword
            default -> { }
        }
        checkHorizontalCollisions(ground);
        applyGravity(dt);
        checkVerticalCollisions(ground, dt);
        Rectangle room = ground.bounds();
        position.x = Math.max(room.x - hitbox.offsetX,
            Math.min(room.x + room.width - hitbox.offsetX - hitbox.width, position.x));
        if (current == State.WALK) tickAnimation(dt);
        else stateTime = attackTime();
    }

    /** The lift's clocks: its readiness runs while the platforms lie at rest; once fully up they hold, then come down. */
    private void updateLiftClocks(float dt) {
        if (level.bossLiftsAtRest()) { liftClock += dt; liftHeld = 0; return; }
        if (!level.bossLiftsFullyRaised()) return;
        liftHeld += dt;
        if (liftHeld >= LIFT_HOLD) {
            liftHeld = 0;
            level.lowerBossLifts();
        }
    }

    @Override public void updateEnemy(float dt) { update(dt); }

    /** Called once per player swing by Player, never once per overlapping frame. */
    @Override public void collidedWithActor(boolean weapon) {
        if (isDefeated() || abandoned || !player.canFight()) return;
        if (weapon) {
            boolean empowered = game.artifacts().bossWeaponDamageMultiplier(level.name) > 1;
            int damage = (int) game.artifacts().bossWeaponDamageMultiplier(level.name);
            resolveLandedHit(damage, empowered, true);
            return;
        }
        resolveSolidContact();
    }

    /**
     * A landed magical fireball always removes two energy, regardless of the sword elixir. It sprays no blood: blood comes
     * only from the sword; the fireball's own burst ({@code FireballFx.heavyHit}) is its impact.
     */
    public void hitByFireball() {
        if (isDefeated() || abandoned || !player.canFight()) return;
        resolveLandedHit(FIREBALL_DAMAGE, false, false);
    }

    /** Shared landed-hit feedback and state handling; damage, empowered visuals and blood stay source-specific. */
    private void resolveLandedHit(int damage, boolean empowered, boolean bleeds) {
        // The orange retaliation sequence is a single protected interval. Keep this before
        // energy, feedback, death, and shake mutations so every damage source shares the rule.
        // A poised attack lets one hit through (#625, D157); later ones are rejected like hits on the orange boss.
        if (rejectsHits()) return;
        endStomps(); // a landed hit ends the run of head stomps and takes a tell back (D204)
        boolean poised = isPoised();
        if (poised) poiseSpent = true;
        int before = energy;
        energy = Math.max(0, energy - damage);
        feedback.damaged(before, energy);
        if (bleeds) {
            Rectangle body = hitboxBounds();
            float direction = player.hitboxBounds().x + player.hitbox.width / 2 < body.x + body.width / 2 ? 1 : -1;
            fx.blood.spray(direction > 0 ? body.x : body.x + body.width,
                body.y + body.height * BLOOD_IMPACT_Y_FRACTION, direction, body.y + body.height, empowered);
        }
        if (game.playSounds()) game.playSound("boss_hit");
        if (energy == 0) {
            completedStrike = false;
            if (attacks != null) attacks.clear();
            change(State.DEAD);
            level.lowerBossLifts(); // raised platforms come down with their descent (D174)
            if (summon != null) summon.dismiss();
            level.bossDefeated();
        } else if (poised) {
            awakened = true; // the attack goes on: no recoil, no counter, its pending strike stands
        } else {
            awakened = true;
            completedStrike = false;
            change(State.HURT);
            if (game.playSounds()) game.playSound("bounce");
        }
        if (empowered) level.shakeAfterEmpoweredHit();
    }

    /** Living body contact blocks movement but never deals damage. Axe strikes remain lethal. */
    private void resolveSolidContact() {
        Rectangle body = hitboxBoundsInto(bodyScratch), hero = player.hitboxBoundsInto(otherScratch);
        if (!body.overlaps(hero)) return;
        if (isStomp(player.velocity.y, player.previousFeetY(), body.y)) {
            // The fall after the third stomp is no stomp: the blast goes off in resolveCombat instead of the bounce (D204).
            if (stompBlastArmed()) { stompBlastDue = true; return; }
            bounceHero(body);
            countStomp();
        } else if (player.velocity.y < 0 && player.previousFeetY() - hero.height >= body.y + body.height - 2f) {
            // Jumping into the underside cannot pass through the boss either.
            player.position.y = body.y + body.height - player.hitbox.offsetY;
            player.velocity.y = 0;
        } else {
            boolean fromLeft = player.previousBodyX() + hero.width / 2 < body.x + body.width / 2;
            player.position.x = (fromLeft ? body.x - hero.width : body.x + body.width) - player.hitbox.offsetX;
            float incoming = player.velocity.x;
            // Respect terrain if the moving boss has crowded the hero against a wall.
            player.velocity.x = fromLeft ? -1 : 1;
            player.checkHorizontalCollisions(ground);
            player.velocity.x = fromLeft ? Math.min(0, incoming) : Math.max(0, incoming);
            hero = player.hitboxBoundsInto(otherScratch);
            if (body.overlaps(hero)) {
                position.x = (fromLeft ? hero.x + hero.width : hero.x - body.width) - hitbox.offsetX;
                velocity.x = 0;
            }
        }
    }

    /** The hero is put on the head and thrown up: the bounce of a stomp. */
    private void bounceHero(Rectangle body) {
        player.position.y = body.y - player.hitbox.offsetY - player.hitbox.height;
        player.velocity.y = -BOUNCE_HEIGHT;
        player.setOnGround(false);
        if (game.playSounds()) game.playSound("bounce");
    }

    public void resolveCombat() {
        if (!game.isGameStarted()) { stompBlastDue = false; return; }
        if (isDefeated() || abandoned || !player.canFight()) { completedStrike = false; return; }
        if (isAttackActive() && attackTouchesPlayer()) player.collidedWithActor(false);
        if (player.canFight()) resolveSpecial();
        if (player.canFight()) resolveStompBlast();
        if (!player.canFight()) { abandonAttack(); return; }
        releaseSummon();
        if (completedStrike) {
            completedStrike = false;
            level.shakeAfterBossAttack();
            change(current == State.COUNTER ? State.COUNTER_RECOVERY : State.RECOVERY);
        }
    }

    /**
     * The summon's wind-up has ended and this frame's sword hit did not kill the boss: the beetles come out, as soon as the
     * hero is in none of their places.
     */
    private void releaseSummon() {
        if (current != State.SUMMON || elapsed < summonWarning || !summon.placesClear(player.hitboxBoundsInto(otherScratch))) return;
        summon.release();
        placeSinceSummon = 0;
        specialClock = 0;
        change(State.RECOVERY);
    }

    /** The special attacks' harm, after the frame's sword hit, so a lethal one wins. A blow that misses shakes the screen. */
    private void resolveSpecial() {
        if (attacks == null) return;
        Rectangle hero = player.hitboxBoundsInto(otherScratch);
        if (attacks.strikes(hero)) player.collidedWithActor(false);
        else if (attacks.blowDue()) {
            Rectangle me = hitboxBoundsInto(bodyScratch);
            if (attacks.detonate(me.x + me.width * HALF, hero)) player.collidedWithActor(false);
            if (player.canFight()) level.shakeAfterBossAttack();
        }
    }

    /**
     * The head-stomp blast (D204): with the tell on and the third stomp made, the hero falling with his feet within
     * {@value BossAttacks#STOMP_BLAST_BAND} px of the head's top (or a frame's fall past it) and over the body sets it off, round
     * the body centre. A hero who is not over the body at that moment is not blasted: the tell goes on, the boss standing still,
     * until he stands on something (a landing ends the run) or the sword or the limit takes it back. It goes off wherever the boss
     * stands, a protected span included: its zone ignores the span cut because it fires only at the hero over the body (D59, narrow
     * exception).
     */
    private void resolveStompBlast() {
        if (!stompBlastArmed()) return;
        Rectangle body = hitboxBoundsInto(bodyScratch), hero = player.hitboxBoundsInto(otherScratch);
        float feet = hero.y + hero.height;
        boolean over = hero.x < body.x + body.width && hero.x + hero.width > body.x;
        boolean band = player.velocity.y > 0 && feet >= body.y - BossAttacks.STOMP_BLAST_BAND && feet <= body.y + STOMP_BLAST_OVERSHOOT;
        if (!(stompBlastDue || (over && band))) return;
        float centreX = body.x + body.width * HALF, centreY = body.y + body.height * HALF;
        boolean kills = attacks.detonateStomp(centreX, centreY, hero);
        if (kills) player.collidedWithActor(false);
        fx.shakeAfterBlast(player, ScreenShake.STOMP_BLAST_AMPLITUDE_PX, ScreenShake.STOMP_BLAST_SECONDS);
        endStomps();
        specialClock = 0;
        change(State.RECOVERY);
        if (!kills && player.canFight()) bounceHero(body); // never inside the body
    }

    /** The orange retaliation interval, including recovery, is invulnerable. */
    public boolean isCounterSequence() {
        return current == State.HURT || current == State.WARNING || current == State.COUNTER
            || current == State.COUNTER_RECOVERY;
    }

    @Override public void lethalZones(Zones out) {
        if (isDefeated() || abandoned) return;
        showAttack(out);
        if (attacks == null) return;
        Rectangle body = hitboxBoundsInto(bodyScratch);
        attacks.lethalZones(out, body.x + body.width * HALF, body.y + body.height * HALF);
    }

    @Override public Rectangle attackBounds() {
        return boundsOf(isCounterSequence() ? COUNTER_BOX : NORMAL_BOX);
    }
    @Override protected Rectangle attackBoundsInto(Rectangle out) {
        return boundsInto(isCounterSequence() ? COUNTER_BOX : NORMAL_BOX, out);
    }
    @Override public boolean isAttackActive() {
        return !abandoned && !isDefeated() && ((current == State.NORMAL && attackTime() >= NORMAL_WINDUP
            && attackTime() < NORMAL_STRIKE_END) || (current == State.COUNTER && elapsed < COUNTER_DURATION));
    }
    @Override protected void setDefeated() { change(State.DEAD); }

    @Override public void render(Batch batch) {
        if (isRemoved()) return;
        if (attacks != null) attacks.renderUnder(batch);
        Color tint = batch.getColor();
        float beforeR = tint.r, beforeG = tint.g, beforeB = tint.b, beforeA = tint.a;
        if (isCounterSequence()) {
            float pulse = current == State.HURT || current == State.WARNING
                ? (((int) (elapsed / .12f) % 2 == 0) ? .35f : .75f) : .65f;
            batch.setColor(1f, pulse, COUNTER_TINT_BLUE, beforeA);
        }
        super.render(batch);
        batch.setColor(beforeR, beforeG, beforeB, beforeA);
        if (summon != null) summon.render(batch);
        if (attacks != null) attacks.renderOver(batch);
    }

    @Override public Hitbox hitbox() { return hitbox; }
    @Override public Escalator currentEscalator() { return escalator; }
    @Override public void setCurrentEscalator(Escalator value) { escalator = value; }
}
