package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.objects.Decor;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.testsupport.HeadlessLevelHarness;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A level that makes any scripted hero imprecise (#1013), so that an ordinary room and a cave can be measured with one number. Every route script of the
 * tests, whatever its shape, sets the keys of a frame and calls {@link #update}; this level moves the timed actions of that script as {@link CaveHero} moves
 * its own (D173, D277): by {@code shift} frames, early or late.
 * <ul>
 * <li><b>Late</b>: the keys of the frame before are held on for that many frames while the script stands still in time, then its action is played.</li>
 * <li><b>Early</b>: only an action that a run to a place ends in can be early (nobody acts before he sees what he waits for). The try is played again from its
 * start and for the last frames of the run the script is shown the hero as far ahead as he would be, so it acts that much sooner. The room itself is
 * never shown a false place: the hero is put back before each step.</li>
 * </ul>
 * Timed are a jump from the ground, a blow, and setting off again after a stop; with {@link #correcting} also a stop. Steering in the air is by eye,
 * exact. So is a stop at a known spot, as in the caves; the correcting hero is late only with a stop that answers something he sees ({@link #spots} tells the two apart).
 * World Y grows downward.
 */
final class ImpreciseLevel extends Level {
    enum Kind { JUMP, SWING, GO, STOP }
    enum End { OUT, HIT, FELL, STUCK }

    /** One timed action of a try: what, where (room x of the body's centre), its key for the learned centre, the shift played, whether it could have been early. */
    record Action(Kind kind, float x, int key, int shift, boolean place) { }

    /** Thrown out of the script when the try is over. */
    static final class Over extends Error {
        Over() { super(null, null, false, false); }
    }

    /** Thrown out of the script when the try must be played again with an action begun sooner. */
    static final class Again extends Error {
        Again() { super(null, null, false, false); }
    }

    static final int MAX_FRAMES = 60 * 40, MAX_ACTIONS = 400, JITTER = 12;
    /** Frames after which a try is given up; the boss's fight gets more. */
    int limit = MAX_FRAMES;
    /** A stop of this many frames or fewer is the seam between two steps of a script, not a stop. */
    private static final int SEAM = 2;
    /** Frames without progress against a wall after which a correcting hero jumps again. */
    private static final int STALLED = 45;

    private final Set<Integer> held, pressed;
    private final Set<Integer> wantHeld = new HashSet<>(), wantPressed = new HashSet<>(), lastHeld = new HashSet<>();
    private boolean measuring;

    /** Where the script stops whatever the moment, room x in steps of {@link #SPOT} px: a spot it knows, not an answer to what it sees. */
    Set<Integer> spots = Set.of();
    static final float SPOT = 3;

    /** The hero of the second model: his answering stops are timed too, his aim is {@link #centre}, and he jumps again when he is stuck against a step. */
    boolean correcting;
    /** Learned aim: the shift round which the actions at a place are drawn, by {@link Action#key}. */
    Map<Integer, Double> centre = Map.of();

    private int[] noise;
    private final int[] earlyFrom = new int[MAX_ACTIONS], actionKey = new int[MAX_ACTIONS], actionShift = new int[MAX_ACTIONS], actionFrame = new int[MAX_ACTIONS];
    private final float[] earlyPx = new float[MAX_ACTIONS], actionX = new float[MAX_ACTIONS];
    private final Kind[] actionKind = new Kind[MAX_ACTIONS];
    private final boolean[] actionPlace = new boolean[MAX_ACTIONS];
    /** Where the hero stopped on the ground in this try, whatever the model, in steps of {@link #SPOT} px. */
    final List<Integer> stops = new ArrayList<>();
    private int actions, frame, runFrames, idle, lastDir, stalled;
    private boolean setOff, walkedOff;
    private float bias, stalledX;
    private final float[] xs = new float[4 * MAX_FRAMES];

    /** Changes the script's keys for this frame, for things tried in a room that its route does not know; else null. */
    Runnable answers;

    End end;
    float endX, endY;
    String killer = "";

    ImpreciseLevel(HeadlessLevelHarness h, String map) { this(h.assets(), h.game(), h.held, h.pressed, map); }

    ImpreciseLevel(com.jlogicsoftware.kimeria.Assets assets, com.jlogicsoftware.kimeria.GameContext game, Set<Integer> held, Set<Integer> pressed, String map) {
        super(assets, game, new Player(assets, game, 0, 0), map, viewOf());
        this.held = held;
        this.pressed = pressed;
    }

    private static java.util.function.Supplier<Rectangle> viewOf() { Rectangle view = new Rectangle(); return () -> view; }

    /** A new try with {@code noise[k]} for its k-th action; the same try played again keeps what it has learned about its early actions. */
    void begin(int[] noise, boolean again) {
        this.noise = noise;
        if (!again) Arrays.fill(earlyFrom, -1);
        actions = frame = runFrames = idle = lastDir = stalled = 0;
        setOff = walkedOff = false;
        bias = 0;
        stops.clear();
        lastHeld.clear(); held.clear(); pressed.clear();
        end = null;
        killer = "";
        measuring = true;
    }

    void finish() { measuring = false; bias = 0; held.clear(); pressed.clear(); }

    int frames() { return frame; }
    int actions() { return actions; }
    Action action(int k) { return new Action(actionKind[k], actionX[k], actionKey[k], actionShift[k], actionPlace[k]); }
    int frameOf(int k) { return actionFrame[k]; }

    private static int direction(Set<Integer> keys) {
        boolean right = keys.contains(Input.Keys.D), left = keys.contains(Input.Keys.A);
        return right == left ? 0 : right ? 1 : -1;
    }

    @Override public void update(float dt) {
        if (!measuring) { super.update(dt); return; }
        if (answers != null) answers.run();
        if (bias != 0) { player.position.x -= bias; }
        wantHeld.clear(); wantHeld.addAll(held);
        wantPressed.clear(); wantPressed.addAll(pressed);
        Kind kind = kindOf();
        if (kind != null && actions < MAX_ACTIONS) act(kind);
        if (correcting) jumpAgainWhenStuck();
        int dir = direction(wantHeld);
        step(dt, wantHeld, wantPressed);
        boolean ground = player.isOnGround();
        idle = dir == 0 && wantPressed.isEmpty() && ground ? idle + 1 : 0;
        if (dir != 0 && ground && wantPressed.isEmpty() && (dir == lastDir || runFrames == 0)) runFrames++;
        else if (dir != 0 || !ground || idle > SEAM || !wantPressed.isEmpty()) runFrames = 0;
        if (dir != 0 || idle > SEAM) lastDir = dir;
        lastHeld.clear(); lastHeld.addAll(wantHeld);
        lastHeld.remove(Input.Keys.J);
        showAhead();
    }

    /** While an early action is due the script sees the hero ahead of where he is. */
    private void showAhead() {
        bias = actions < MAX_ACTIONS && earlyFrom[actions] >= 0 && frame >= earlyFrom[actions] ? earlyPx[actions] : 0;
        if (bias != 0) player.position.x += bias;
    }

    private Kind kindOf() {
        boolean ground = player.isOnGround();
        int dir = direction(wantHeld);
        if (wantPressed.contains(Input.Keys.J) && ground) { setOff = true; walkedOff = dir != 0; return Kind.JUMP; }
        if (wantPressed.contains(Input.Keys.K)) return Kind.SWING;
        if (!ground) return null;
        boolean climbs = wantHeld.contains(Input.Keys.W) && !lastHeld.contains(Input.Keys.W);
        if (dir != 0 || climbs) {
            boolean first = !setOff;
            setOff = true;
            if (first) return null; // the wait at the entrance has moved it already
            if (idle > SEAM || dir != 0 && dir == -lastDir) return Kind.GO;
        } else if (runFrames > SEAM && idle == 0 && wantPressed.isEmpty()) {
            int spot = Math.round((player.position.x - this.ground.bounds().x) / SPOT);
            stops.add(spot);
            if (correcting && !spots.contains(spot) && !spots.contains(spot - 1) && !spots.contains(spot + 1)) return Kind.STOP;
        }
        return null;
    }

    private void act(Kind kind) {
        int k = actions;
        float x = player.centerX() - ground.bounds().x;
        // an action's place is where the undisturbed script has it, so an early one is filed where it would have been
        float planned = x + bias;
        boolean place = runFrames > 0 && kind != Kind.STOP;
        int key = kind.ordinal() * 100_000 + Math.round(planned / 32);
        int shift = noise[k];
        if (correcting && place) shift += (int) Math.round(centre.getOrDefault(key, 0.0));
        if (place && shift < 0 && earlyFrom[k] < 0) {
            int early = Math.min(-shift, runFrames);
            if (early > 0) {
                earlyFrom[k] = frame - early;
                earlyPx[k] = player.position.x - xs[frame - early];
                throw new Again();
            }
        }
        actionKind[k] = kind; actionX[k] = planned; actionKey[k] = key; actionShift[k] = shift; actionPlace[k] = place; actionFrame[k] = frame;
        actions++;
        bias = 0;
        if (shift > 0) {
            // he runs on past the place, or stands on after the sign; a late stop runs on too
            Set<Integer> before = new HashSet<>(idle > SEAM ? Set.of() : kind == Kind.STOP ? Set.of(lastDir > 0 ? Input.Keys.D : Input.Keys.A) : kind == Kind.JUMP || kind == Kind.SWING && direction(wantHeld) != 0 ? wantHeld : lastHeld);
            before.remove(Input.Keys.J);
            for (int i = 0; i < shift; i++) step(HeadlessLevelHarness.STEP, before, Set.of());
        }
    }

    /** A hero who runs against a step he has missed jumps again, as a person would; the caves' hero runs on against it until his time is up. */
    private void jumpAgainWhenStuck() {
        boolean pushes = direction(wantHeld) != 0 && player.isOnGround();
        if (!pushes || Math.abs(player.position.x - stalledX) > 1.5f) { stalled = 0; stalledX = player.position.x; return; }
        if (++stalled < STALLED) return;
        stalled = 0;
        wantHeld.add(Input.Keys.J);
        wantPressed.add(Input.Keys.J);
    }

    private void step(float dt, Set<Integer> hold, Set<Integer> press) {
        held.clear(); held.addAll(hold);
        pressed.clear(); pressed.addAll(press);
        xs[frame] = player.position.x;
        super.update(dt);
        frame++;
        pressed.clear();
        if (player.isGotHit()) over(End.HIT);
        if (ground.touchesDeadline(player.hitboxBounds()) || player.hitboxBounds().y > ground.bounds().height) over(End.FELL);
        if (atRoomExit() || player.getState() == Player.State.DISAPPEARING) over(End.OUT);
        if (frame >= limit) over(End.STUCK);
    }

    /** For a script that ends before the exit does: the boss is down. */
    void won() { over(End.OUT); }

    private void over(End how) {
        end = how;
        Rectangle me = player.hitboxBounds();
        endX = me.x + me.width / 2 - ground.bounds().x;
        endY = me.y + me.height;
        killer = how == End.HIT ? nearest(me) : how == End.FELL ? "pit" : how == End.STUCK ? "stuck" : "";
        throw new Over();
    }

    /** The thing nearest to the hero when he was hit: an estimate, the game keeps no name of what killed him. */
    private String nearest(Rectangle me) {
        String name = "?";
        float best = Float.MAX_VALUE;
        for (int i = 0; i < objects.size(); i++) {
            Object o = objects.get(i);
            if (o instanceof Player || o instanceof Decor || !(o instanceof com.jlogicsoftware.kimeria.entity.Entity e)) continue;
            String type = o.getClass().getSimpleName();
            if (RoomDifficulty.HARMLESS.contains(type) || o instanceof Enemy<?> enemy && enemy.isDefeated()) continue;
            float dx = Math.max(0, Math.max(e.position.x - (me.x + me.width), me.x - (e.position.x + e.size.x)));
            float dy = Math.max(0, Math.max(e.position.y - (me.y + me.height), me.y - (e.position.y + e.size.y)));
            float d = dx * dx + dy * dy / 9; // what hangs over him or strikes from below counts as near
            if (d < best) { best = d; name = type; }
        }
        return name;
    }
}
