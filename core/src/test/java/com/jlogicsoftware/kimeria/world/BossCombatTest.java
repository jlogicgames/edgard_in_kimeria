package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.Application;
import com.jlogicsoftware.kimeria.testsupport.FixtureFiles;
import com.jlogicsoftware.kimeria.testsupport.HeroBody;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.KimeriaGame;
import com.jlogicsoftware.kimeria.entity.Actor;
import com.badlogic.gdx.graphics.g2d.Animation;
import java.util.IdentityHashMap;
import java.util.Map;
import com.jlogicsoftware.kimeria.ArtifactInventory;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.TrapWarnings;
import com.jlogicsoftware.kimeria.entity.enemy.Enemy;
import com.jlogicsoftware.kimeria.entity.enemy.Boss;
import com.jlogicsoftware.kimeria.entity.items.Bomb;
import com.jlogicsoftware.kimeria.entity.objects.TabletPiece;
import com.jlogicsoftware.kimeria.entity.items.Collectable;
import com.jlogicsoftware.kimeria.entity.items.ItemType;
import com.jlogicsoftware.kimeria.entity.player.Player;
import com.jlogicsoftware.kimeria.input.GamepadInput;
import com.jlogicsoftware.kimeria.ui.TouchControls;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import com.jlogicsoftware.kimeria.testsupport.RoomEdge;

import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Full player/boss integration with the authored room and real movement/input. */
class BossCombatTest {
    private static final float BOSS_ROOM_X = RoomEdge.x("forest-4", "forest-boss");
    private static final float REAL_STEP = 1f / 60f;

    private final Set<Integer> held = new HashSet<>(), pressed = new HashSet<>();
    private float timeScale = 1f;
    private int coins, completions, resets;
    private boolean soundsEnabled;
    private final List<String> playedSounds = new ArrayList<>();
    private final ArtifactInventory artifacts = new ArtifactInventory();
    private TouchControls touch;
    private final GamepadInput pad = new GamepadInput();
    private final TrapWarnings warnings = new TrapWarnings(); // assist stays off
    private final Assets assets = new Assets() {
        @Override public TextureRegion region(String path, com.badlogic.gdx.graphics.Texture.TextureFilter filter) { return new TextureRegion(); }
        @Override public TextureRegion region(String path, float x, float y, float w, float h) {
            return new TextureRegion();
        }
        @Override public BitmapFont font(int size) { return null; } // no rendering
    };
    private final GameContext game = (GameContext) Proxy.newProxyInstance(
        GameContext.class.getClassLoader(), new Class<?>[]{GameContext.class}, (proxy, method, args) -> switch (method.getName()) {
            case "logicalResolution" -> new Vector2(640, 360);
            case "trapWarnings" -> warnings;
            case "gamepad" -> pad;
            case "touch" -> touch;
            case "isGameStarted" -> true;
            case "setNormalTime" -> { timeScale = 1f; yield null; }
            case "setTimeScale" -> { timeScale = (float) args[0]; yield null; }
            case "addCoin" -> { coins++; yield null; }
            case "coinsCollected" -> coins;
            case "artifacts" -> artifacts;
            case "playSounds" -> soundsEnabled;
            case "playSound" -> { playedSounds.add((String) args[0]); yield null; }
            case "loadNextLevel" -> { completions++; yield null; }
            case "resetRoom" -> { resets++; yield null; }
            // Invulnerability and sound are off; camera callbacks do not affect physics.
            default -> method.getReturnType() == boolean.class ? false : null;
        });

    private Application previousApp;
    private Graphics previousGraphics;
    private Input previousInput;
    private Files previousFiles;

    @BeforeEach void setUp() {
        previousApp = Gdx.app; previousGraphics = Gdx.graphics;
        previousInput = Gdx.input; previousFiles = Gdx.files;
        GdxNativesLoader.load();
        Gdx.files = new FixtureFiles(new HeadlessFiles());
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> switch (method.getName()) {
            case "isKeyPressed" -> held.contains((int) args[0]);
            case "isKeyJustPressed" -> pressed.contains((int) args[0]);
            default -> method.getReturnType() == boolean.class ? false : method.getReturnType() == int.class ? 0 : null;
        });
        Gdx.graphics = (Graphics) Proxy.newProxyInstance(Graphics.class.getClassLoader(), new Class<?>[]{Graphics.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "getDeltaTime" -> REAL_STEP;
                case "getWidth" -> 640;
                case "getHeight" -> 360;
                default -> null;
            });
        Gdx.app = (Application) Proxy.newProxyInstance(Application.class.getClassLoader(), new Class<?>[]{Application.class},
            (proxy, method, args) -> method.getName().equals("getType") ? Application.ApplicationType.HeadlessDesktop : null);
        touch = new TouchControls(assets, game, null, 640, 360);
    }

    @AfterEach void restoreGlobals() {
        Gdx.app = previousApp; Gdx.graphics = previousGraphics;
        Gdx.input = previousInput; Gdx.files = previousFiles;
    }

    private Player player() { return new Player(assets, game, 0, 0); }

    private Level level;
    private Boss boss;

    private void encounter() {
        level = new Level(assets, game, player(), "forest-4", Rectangle::new);
        while (level.hasNextRoom()) level.enterNextRoom(player()); // the boss is the last linear room
        level.roomRipple().clear(); // the test walks past the game's room change: the entrance ripple (#553) is not part of the fight
        boss = level.objects.stream().filter(Boss.class::isInstance).map(Boss.class::cast).findFirst().orElseThrow();
        frames(20);
        assertEquals(Boss.State.THRONE, boss.getState());
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) { level.update(REAL_STEP); pressed.clear(); }
    }

    private void untilState(Boss.State state) {
        for (int frame = 0; frame < 180 && boss.getState() != state; frame++) frames(1);
        assertEquals(state, boss.getState(), "Boss failed to reach " + state);
    }

    /**
     * Where the boss's frame would start if its body lay 7 px in, as in the 48 px frame these distances were written for: the
     * treant's 96 px frame (D174) holds its body 25 px in, and its sweep reaches as far past the body as the axe did.
     */
    private float frameX() { return boss.hitboxBounds().x - 7; }
    private void outsideSwing() { level.player.position.set(frameX() - 90, 256); }
    // Facing left boss: body at frameX()+7..31, mirrored sweep frameX()-9..8. Sword hits from safe spacing.
    private void inSwordRange() {
        level.player.position.set(frameX() - 36, 256);
        level.player.facingRight = true;
        level.player.setOnGround(true);
    }
    private void startNormal() {
        inSwordRange(); frames(2);
        assertEquals(Boss.State.NORMAL, boss.getState());
    }
    /** The frames of the wind-up at the test's step (#729, D169): the swing started on one frame strikes this many frames later. */
    private static final int WINDUP_FRAMES = Math.round(Player.ATTACK_WINDUP_SECONDS / REAL_STEP);
    /**
     * Swings clear of the boss and runs that swing's wind-up but its last {@code left} frames, so the blade goes live on the
     * frame after those: {@link #strike()}, or another {@code left} frames of the test's own set-up and then {@code strike()}.
     */
    private void windUp(int left) { outsideSwing(); pressed.add(Input.Keys.K); frames(WINDUP_FRAMES - left); }
    /** Brings the blade, out of its wind-up, into sword range: it acts on this frame. */
    private void strike() {
        inSwordRange(); frames(1);
        assertTrue(level.player.isBladeLive(), "the swing is past its wind-up");
    }
    /** A swing begun before the sweep that lands in its first, interruptible pose: the boss recoils into its counter. */
    private void interrupt() { windUp(2); startNormal(); strike(); }
    /** Restarts the special attacks' cooldown, for a test about the sweep and the counter alone. */
    private void holdSpecials() {
        try {
            var field = Boss.class.getDeclaredField("specialClock");
            field.setAccessible(true);
            field.setFloat(boss, 0);
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private void vulnerableAgain() {
        for (int frame = 0; frame < 180 && boss.isCounterSequence(); frame++) frames(1);
        assertFalse(boss.isCounterSequence(), "The counter should finish before the next accepted hit");
    }
    private void vulnerableSwordHits(int count) {
        for (int hit = 0; hit < count; hit++) {
            vulnerableAgain();
            boss.collidedWithActor(true);
        }
    }
    private void framesAt(int fps, int count) {
        for (int i = 0; i < count; i++) { boss.update(1f / fps); boss.resolveCombat(); }
    }
    private Rectangle playerAttackHitbox() throws Exception {
        var field = Player.class.getDeclaredField("attackHitbox"); field.setAccessible(true);
        return (Rectangle) field.get(level.player);
    }
    private Vector2 shake() { return level.cameraShakeOffset(new Rectangle(1856, 0, 640, 360)); }

    private void fireball(boolean right) {
        Rectangle body = boss.hitboxBounds();
        float x = right ? body.x - com.jlogicsoftware.kimeria.entity.items.Fireball.BODY_SIZE
            : body.x + body.width;
        var fireball = new com.jlogicsoftware.kimeria.entity.items.Fireball(assets, game, level.player, level.ground, level.fx, x, body.y, right);
        level.objects.add(fireball);
        fireball.update(REAL_STEP);
        assertTrue(fireball.isRemoved());
    }

    private static void gameField(KimeriaGame target, String name, Object value) throws Exception {
        var field = KimeriaGame.class.getDeclaredField(name);
        field.setAccessible(true); field.set(target, value);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void gameState(KimeriaGame target, String name) throws Exception {
        var field = KimeriaGame.class.getDeclaredField("uiState"); field.setAccessible(true);
        field.set(target, Enum.valueOf((Class) field.getType(), name));
    }

    @Test void f6UsesTheRoomFadeAndStopsForHealerBeforeTheBoss() throws Exception {
        level = new Level(assets, game, player(), "forest-4", Rectangle::new);
        KimeriaGame running = new KimeriaGame(false, true);
        gameField(running, "assets", assets); gameField(running, "level", level);
        gameField(running, "player", level.player); running.setGameStarted(true);
        var hotkeys = KimeriaGame.class.getDeclaredMethod("handleDevHotkeys"); hotkeys.setAccessible(true);
        var enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        var fadeField = KimeriaGame.class.getDeclaredField("roomFade"); fadeField.setAccessible(true);
        RoomFade fade = (RoomFade) fadeField.get(running);
        pressed.add(Input.Keys.F6);
        gameState(running, "PAUSED"); hotkeys.invoke(running);
        assertFalse(fade.active(), "Pause must ignore the shortcut");
        gameState(running, "PLAYING");
        for (int room = 1; room < level.roomLayout.linearCount; room++) { // every room before the boss, then the healer before it
            hotkeys.invoke(running); assertTrue(fade.active());
            hotkeys.invoke(running); // The same/held event must not restart an active transition.
            for (int frame = 0; frame < 4; frame++) fade.update(.25f, () -> {
                try { enter.invoke(running); } catch (Exception e) { throw new RuntimeException(e); }
            });
            assertFalse(fade.active());
        }
        assertEquals(level.roomLayout.rooms.get(level.roomLayout.linearCount - 2).id(), level.currentRoomName(), "the healer stands at the exit of the last room before the boss");
        assertNull(level.boss(), "Healer opens before entering the boss room");
        assertFalse(running.isGameStarted());
        var state = KimeriaGame.class.getDeclaredField("uiState"); state.setAccessible(true);
        assertEquals("HEALER", state.get(running).toString());
        var choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.class);
        choose.setAccessible(true);
        choose.invoke(running, com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.FIGHT);
        for (int frame = 0; frame < 4; frame++) fade.update(.25f, () -> {
            try { enter.invoke(running); } catch (Exception e) { throw new RuntimeException(e); }
        });
        assertEquals(96, level.ground.bounds().x); // #261 (D59): the boss room moved +448 px, nothing in it changed; #977: it has its own map now, from x 96 (a 448 px room keeps 96 px of view on its left)
        assertEquals(new Vector2(BOSS_ROOM_X + 80, 256), level.player.position);
        assertNotNull(level.boss());
        assertFalse(level.healerAhead());
        hotkeys.invoke(running);
        assertFalse(fade.active(), "F6 at the last room must be a no-op");
        assertEquals(0, completions);
        pressed.clear();
    }

    @Test void developerHotkeysRequireAnExplicitDebugLaunch() throws Exception {
        var hotkeys = KimeriaGame.class.getDeclaredMethod("handleDevHotkeys");
        hotkeys.setAccessible(true);

        KimeriaGame release = new KimeriaGame(false, false);
        pressed.add(Input.Keys.F1);
        pressed.add(Input.Keys.F2);
        hotkeys.invoke(release);
        assertFalse(release.debugDraw(), "Release launch must ignore debug drawing shortcuts");
        assertFalse(release.invulnerable(), "Release launch must ignore the invulnerability cheat");

        KimeriaGame development = new KimeriaGame(false, true);
        hotkeys.invoke(development);
        assertTrue(development.debugDraw(), "Explicit debug launch must retain the debug drawing shortcut");
        assertTrue(development.invulnerable(), "Explicit debug launch must retain the invulnerability cheat");
        pressed.clear();
    }

    @Test void aDebugLaunchKeepsItsKeysFromTheBrowser() throws Exception {
        var catchKeys = KimeriaGame.class.getDeclaredMethod("catchDevKeys");
        catchKeys.setAccessible(true);
        Input previous = Gdx.input;
        Set<Integer> caught = new HashSet<>();
        Gdx.input = (Input) Proxy.newProxyInstance(Input.class.getClassLoader(), new Class<?>[]{Input.class}, (proxy, method, args) -> {
            if (method.getName().equals("setCatchKey")) caught.add((Integer) args[0]);
            return null;
        });
        try {
            catchKeys.invoke(new KimeriaGame(false, false));
            assertEquals(Set.of(), caught, "Without the tools the browser keeps its keys");
            catchKeys.invoke(new KimeriaGame(false, true));
        } finally {
            Gdx.input = previous;
        }
        assertEquals(Set.of(Input.Keys.GRAVE, Input.Keys.F1, Input.Keys.F2, Input.Keys.F3, Input.Keys.F4, Input.Keys.F5, Input.Keys.F6,
            Input.Keys.F8, Input.Keys.F9, Input.Keys.F10), caught);
    }

    @Test void nextLevelAfterBossVictoryGetsAFreshControllablePlayer() throws Exception {
        encounter();
        artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        frames(700); // the piece of the tablet adds its scene before the walk to the portal (#994)
        assertEquals(1, completions);
        Player exiting = level.player;
        assertFalse(exiting.canFight());

        KimeriaGame running = new KimeriaGame();
        gameField(running, "assets", assets); gameField(running, "level", level);
        gameField(running, "player", exiting); gameField(running, "currentLevelIndex", 0);
        gameField(running, "touchControls", touch); gameField(running, "playSounds", false);
        int[] saveWrites = {0};
        var preferences = (com.badlogic.gdx.Preferences) Proxy.newProxyInstance(
            com.badlogic.gdx.Preferences.class.getClassLoader(), new Class<?>[]{com.badlogic.gdx.Preferences.class},
            (proxy, method, args) -> switch (method.getName()) {
                case "contains" -> false;
                case "putInteger" -> proxy;
                case "flush" -> { saveWrites[0]++; yield null; }
                default -> null;
            });
        var progress = new com.jlogicsoftware.kimeria.SavedProgress(preferences, 2);
        gameField(running, "savedProgress", progress);
        gameField(running, "overlay", new com.jlogicsoftware.kimeria.testsupport.WordlessOverlay(assets));
        held.add(Input.Keys.K); held.add(Input.Keys.D);
        running.loadNextLevel();
        var healerField = KimeriaGame.class.getDeclaredField("healer"); healerField.setAccessible(true);
        var dialogue = (com.jlogicsoftware.kimeria.ui.HealerDialogue) healerField.get(running);
        assertTrue(dialogue.postVictory());
        assertFalse(progress.exists(), "Dialogue entry must not write a save");
        assertEquals(0, saveWrites[0]);
        assertSame(exiting, getGamePlayer(running));
        running.loadNextLevel();
        assertSame(dialogue, healerField.get(running), "Duplicate completion cannot reopen the scene");
        gameField(running, "uiViewport", new com.badlogic.gdx.utils.viewport.FitViewport(640, 360));
        gameField(running, "healerView", new com.jlogicsoftware.kimeria.ui.HealerDialogueView(assets));
        var update = KimeriaGame.class.getDeclaredMethod("updateHealer", float.class); update.setAccessible(true);
        // The first frame opens the screen (D78: input is ignored until it is open), with the inputs still held.
        update.invoke(running, com.jlogicsoftware.kimeria.ui.HealerDialogue.OPEN_SECONDS);
        assertEquals("", dialogue.text(com.jlogicsoftware.kimeria.localization.Language.ENGLISH),
            "Held fight and movement inputs cannot reveal the opening line");
        held.clear(); update.invoke(running, 0f);
        int presses = 8; // four pages, each revealed and then turned: the victory, Edgard's answer, the parting words' two (D340)
        for (int i = 0; i < presses; i++) {
            assertSame(dialogue, healerField.get(running), "the scene stays open until the last press");
            held.add(Input.Keys.K); update.invoke(running, 0f);
            held.clear();
            if (i < presses - 1) update.invoke(running, 0f);
        }
        assertNull(healerField.get(running));
        assertEquals(1, progress.nextLevelIndex(), "First-level boss must lead to the single-room second level");
        var choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.class);
        choose.setAccessible(true);
        choose.invoke(running, com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.CONTINUE);
        assertEquals(1, progress.nextLevelIndex(), "Repeated final advance cannot complete another level");
        assertEquals(1, saveWrites[0], "The entire post-boss flow writes exactly one save");
        assertFalse(running.isGameStarted(), "The loading screen still owns the transition");
        var playerField = KimeriaGame.class.getDeclaredField("player"); playerField.setAccessible(true);
        Player arriving = (Player) playerField.get(running);
        assertNotSame(exiting, arriving, "Scripted victory state must not survive into the new level");
        // The shipped second-level map, loaded headless.
        Level next = new Level(assets, running, arriving, "forest-1", Rectangle::new);
        gameField(running, "level", next);
        assertTrue(next.player.canFight());
        running.setGameStarted(true);
        for (int frame = 0; frame < 30; frame++) next.update(REAL_STEP);
        float start = next.player.getX();
        held.add(Input.Keys.D);
        for (int frame = 0; frame < 3; frame++) next.update(REAL_STEP);
        held.clear();
        assertTrue(next.player.getX() > start, "Movement input must work after victory");
        assertEquals(Player.State.RUNNING, next.player.getState());
        pressed.add(Input.Keys.K); next.update(REAL_STEP); pressed.clear();
        assertEquals(Player.State.ATTACKING, next.player.getState());
        for (int frame = 0; frame < 50; frame++) next.update(REAL_STEP);
        held.add(Input.Keys.J); next.update(REAL_STEP); held.clear();
        assertTrue(next.player.velocity.y < 0, "Jump input must work after victory");
    }

    /** Campaign index of the boss level; the campaign order is production data, not a test constant. */
    @SuppressWarnings("unchecked")
    private static int bossLevelIndex() throws Exception {
        var names = KimeriaGame.class.getDeclaredField("LEVEL_NAMES"); names.setAccessible(true);
        int index = ((java.util.List<String>) names.get(null)).indexOf("forest-4");
        assertTrue(index >= 0, "KimeriaGame.LEVEL_NAMES has no \"forest-4\" level; update bossLevelIndex()");
        return index;
    }

    private Player getGamePlayer(KimeriaGame running) throws Exception {
        var field = KimeriaGame.class.getDeclaredField("player"); field.setAccessible(true);
        return (Player) field.get(running);
    }

    @Test void realBossExitOpensGuideOnlyAfterDeathAndWalk() throws Exception {
        KimeriaGame running = new KimeriaGame();
        gameField(running, "assets", assets); gameField(running, "touchControls", touch);
        gameField(running, "currentLevelIndex", bossLevelIndex()); gameField(running, "playSounds", false);
        gameField(running, "player", new Player(assets, running, 0, 0));
        var progress = new com.jlogicsoftware.kimeria.SavedProgress(null, KimeriaGame.levelNames().size());
        gameField(running, "savedProgress", progress);
        var load = KimeriaGame.class.getDeclaredMethod("loadLevel"); load.setAccessible(true); load.invoke(running);
        var field = KimeriaGame.class.getDeclaredField("level"); field.setAccessible(true);
        Level world = (Level) field.get(running);
        while (world.hasNextRoom()) world.enterNextRoom(new Player(assets, running, 0, 0)); // the boss is the last linear room
        gameField(running, "player", world.player);
        running.setGameStarted(true); gameState(running, "PLAYING");
        assertFalse(world.victoryExitComplete());
        world.player.collidedWithActor(false);
        assertFalse(world.victoryExitComplete(), "Damage cannot open the guide scene");
        Player retry = new Player(assets, running, 0, 0);
        world.resetCurrentRoom(retry); gameField(running, "player", retry);
        running.artifacts().drinkBossElixir("forest-4");
        Boss retryBoss = world.boss();
        retryBoss.collidedWithActor(true);
        retry.position.set(retryBoss.getX() - 90, 256);
        for (int i = 0; i < 140; i++) world.update(REAL_STEP);
        retryBoss.collidedWithActor(true);
        assertEquals(6, retryBoss.energy(), "two elixir hits leave 6");
        // the other two elixir hits land at the next open windows (D317): a hit in a protected state is rejected
        for (int i = 0; i < 600 && !retryBoss.isDefeated(); i++) { world.update(REAL_STEP); retryBoss.collidedWithActor(true); }
        assertTrue(retryBoss.isDefeated(), "energy " + retryBoss.energy() + " " + retryBoss.getState());
        for (int i = 0; i < 30; i++) world.update(REAL_STEP);
        assertFalse(world.victoryExitComplete(), "Death presentation must finish first");
        assertTrue(running.isGameStarted());
        for (int i = 0; i < 550 && world.roomRipple().distortion() == null; i++) world.update(REAL_STEP);
        assertNotNull(world.roomRipple().distortion(), "The portal leave starts before the dialogue");
        assertTrue(running.isGameStarted());
        assertFalse(world.heroLeft());
        for (int i = 0; i < 10 && !world.heroLeft(); i++) world.update(REAL_STEP);
        assertTrue(world.heroLeft());
        assertFalse(world.victoryExitComplete(), "The guide waits until the full leave hold has played");
        assertTrue(running.isGameStarted());
        for (int i = 0; i < 10; i++) world.update(REAL_STEP);
        assertTrue(world.victoryExitComplete());
        var healerField = KimeriaGame.class.getDeclaredField("healer"); healerField.setAccessible(true);
        var dialogue = (com.jlogicsoftware.kimeria.ui.HealerDialogue) healerField.get(running);
        assertTrue(dialogue.postVictory()); assertFalse(running.isGameStarted());
        assertEquals(bossLevelIndex(), progress.nextLevelIndex(), "the run still stands in the boss level");
        for (int i = 0; i < 100; i++) world.update(REAL_STEP);
        assertSame(dialogue, healerField.get(running), "The completed exit sends only one callback");
    }

    /** The treant's sheet (D174): the sweep on the fourth row (one-based), the whole counter sequence on the fifth. */
    @Test void normalUsesTheSweepRowAndEveryCounterPoseUsesTheCounterRow() throws Exception {
        Map<TextureRegion, Integer> rows = new IdentityHashMap<>();
        Assets tagged = new Assets() {
            @Override public TextureRegion region(String path, float x, float y, float w, float h) {
                TextureRegion region = new TextureRegion();
                rows.put(region, (int) y / Boss.FRAME + 1); return region;
            }
        };
        Boss actor = new Boss(tagged, game, null, 0, 0, null);
        var field = Actor.class.getDeclaredField("animations"); field.setAccessible(true);
        Map<?, ?> animations = (Map<?, ?>) field.get(actor);
        Animation<?> normal = (Animation<?>) animations.get(Boss.State.NORMAL);
        assertEquals(1.4f / 2.25f, normal.getAnimationDuration(), .00001f);
        for (Object frame : normal.getKeyFrames()) assertEquals(4, rows.get(frame));
        for (Boss.State state : new Boss.State[]{Boss.State.WARNING, Boss.State.COUNTER, Boss.State.COUNTER_RECOVERY}) {
            Animation<?> animation = (Animation<?>) animations.get(state);
            for (Object frame : animation.getKeyFrames()) assertEquals(5, rows.get(frame));
        }
        Animation<?> counter = (Animation<?>) animations.get(Boss.State.COUNTER);
        assertEquals(.3f / 2.25f, counter.getAnimationDuration(), .00001f);
    }

    @Test void nextRoomShortcutCanReachTheBossAndCannotAdvancePastTheLastRoom() {
        level = new Level(assets, game, player(), "forest-4", Rectangle::new);
        for (int room = 1; room < level.roomLayout.linearCount; room++) { // to the boss
            assertTrue(level.hasNextRoom());
            level.enterNextRoom(player());
        }
        assertNotNull(level.boss());
        assertEquals(new Vector2(BOSS_ROOM_X + 80, 256), level.player.position);
        assertFalse(level.hasNextRoom());
        assertEquals(0, completions, "Room skipping must not write level completion");
    }

    @Test void damageAndRetryFeedbackPreserveCombatAndArrivalTiming() {
        soundsEnabled = true;
        encounter();
        assertFalse(playedSounds.contains("boss_restore"), "Entering a fresh room is not a retry");
        interrupt();
        assertEquals(1, playedSounds.stream().filter("boss_hit"::equals).count());
        assertEquals(32, level.fx.blood.count(), "one ordinary hit sprays one 32-drop burst");
        assertEquals(1f, boss.feedback().lostSegmentAlpha(11));
        outsideSwing(); frames(30);
        assertEquals(1, playedSounds.stream().filter("boss_hit"::equals).count());
        level.player.collidedWithActor(false);
        level.resetCurrentRoom(player());
        level.player.arriveAfterReset();
        Boss retry = level.boss();
        assertEquals(12, retry.energy(), "Gameplay health resets immediately");
        assertEquals(11f, retry.feedback().displayedEnergy(retry.energy()));
        assertEquals(1, playedSounds.stream().filter("boss_restore"::equals).count());
        level.updatePresentation(.125f);
        assertEquals(11.5f, retry.feedback().displayedEnergy(retry.energy()));
        level.updatePresentation(.125f);
        assertEquals(12f, retry.feedback().displayedEnergy(retry.energy()));
        // D81 (#341): after a pit the hero lands (respawn phase ARRIVING, the landing pose over the idle state) where the
        // APPEARING clip used to play; the arrival keeps the clip's 0.40 s, so the same 26 frames end it.
        assertEquals(Player.RespawnPhase.ARRIVING, level.player.respawnPhase());
        assertEquals(Player.State.IDLE, level.player.getState());
        assertTrue(level.player.drawsLandingPose());
        assertFalse(level.player.canFight());
        frames(26);
        assertEquals(Player.RespawnPhase.NONE, level.player.respawnPhase());
        assertFalse(level.player.drawsLandingPose());
        assertTrue(level.player.canFight(), "Feedback never extends the existing arrival");
        assertEquals(Boss.State.THRONE, retry.getState());
    }

    @Test void orangeCounterSequenceRejectsSwordAndFireballWithoutNewFeedbackOrTimerChanges() throws Exception {
        soundsEnabled = true;
        encounter(); artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        assertEquals(9, boss.energy());
        level.clearCameraEffects(); outsideSwing();
        for (Boss.State protectedState : new Boss.State[]{Boss.State.HURT, Boss.State.WARNING,
            Boss.State.COUNTER, Boss.State.COUNTER_RECOVERY}) {
            for (int frame = 0; frame < 180 && boss.getState() != protectedState; frame++) frames(1);
            assertEquals(protectedState, boss.getState());
            var elapsed = Boss.class.getDeclaredField("elapsed"); elapsed.setAccessible(true);
            float timer = elapsed.getFloat(boss);
            int blood = level.fx.blood.count();
            int hitSounds = (int) playedSounds.stream().filter("boss_hit"::equals).count();
            float lostSegment = boss.feedback().lostSegmentAlpha(9);
            boss.collidedWithActor(true);
            fireball(true);
            assertEquals(9, boss.energy(), protectedState.toString());
            assertEquals(timer, elapsed.getFloat(boss), 0f, "A rejected hit cannot reset the timer");
            assertEquals(blood, level.fx.blood.count());
            assertEquals(hitSounds, playedSounds.stream().filter("boss_hit"::equals).count());
            assertEquals(lostSegment, boss.feedback().lostSegmentAlpha(9));
            assertEquals(Vector2.Zero, shake(), "Rejected empowered hits have no impact shake");
        }
        vulnerableAgain();
        assertEquals(Boss.State.WALK, boss.getState());
    }

    @Test void throneWakeAndPursuitNeverReseatAndRetryRestoresFullBossWithElixir() {
        encounter();
        level.player.position.x = boss.hitboxBounds().x + boss.hitbox.width / 2 - HeroBody.CENTRE - Boss.WAKE_DISTANCE - 1;
        frames(1); assertFalse(boss.awakened());
        level.player.position.x += 3;
        frames(2); assertTrue(boss.awakened());
        float x = boss.getX(); outsideSwing(); frames(10);
        assertTrue(boss.getX() < x);
        assertNotEquals(Boss.State.THRONE, boss.getState());
        artifacts.drinkBossElixir("forest-4"); boss.collidedWithActor(true);
        assertEquals(9, boss.energy());
        level.player.collidedWithActor(false);
        assertTrue(level.player.isGotHit()); assertEquals(Vector2.Zero, shake());
        level.resetCurrentRoom(player());
        Boss retry = (Boss) level.objects.stream().filter(Boss.class::isInstance).findFirst().orElseThrow();
        assertEquals(12, retry.energy()); assertEquals(Boss.State.THRONE, retry.getState());
        assertEquals(new Vector2(BOSS_ROOM_X + 80, 256), level.player.position);
        assertEquals(3f, artifacts.bossWeaponDamageMultiplier("forest-4"));
        level.player.arriveAfterReset(); frames(30);
        assertEquals(Boss.State.THRONE, retry.getState());
        boss = retry;
        fireball(true);
        assertEquals(10, retry.energy(), "Magical damage remains 2 after a retry with the elixir retained");
    }

    @Test void aSwordSwingDealsOneHitAndNormalAndElixirNeedTwelveOrFourSwings() {
        encounter(); windUp(0); strike();
        assertEquals(11, boss.energy()); frames(35);
        assertEquals(11, boss.energy(), "Overlap frames cannot repeat a sword hit");
        outsideSwing(); frames(90);
        vulnerableSwordHits(10);
        assertEquals(1, boss.energy()); vulnerableSwordHits(1);
        assertTrue(boss.isDefeated());
        level.resetCurrentRoom(player());
        boss = (Boss) level.objects.stream().filter(Boss.class::isInstance).findFirst().orElseThrow();
        artifacts.drinkBossElixir("forest-4");
        assertEquals(12, boss.energy());
        boss.collidedWithActor(true);
        assertEquals(9, boss.energy(), "the elixir takes 3 (D317)");
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        assertEquals(6, boss.energy());
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        assertEquals(3, boss.energy()); assertFalse(boss.isDefeated(), "three elixir hits leave the boss standing");
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        assertTrue(boss.isDefeated(), "the fourth elixir hit kills");
    }

    @Test void aFireballHitSpraysNoBloodASwordHitSpraysAsBefore() {
        soundsEnabled = true;
        encounter();
        fireball(true);
        assertEquals(10, boss.energy(), "the fireball landed");
        assertEquals(0, level.fx.blood.count(), "a fireball hit sprays no blood: blood comes only from the sword");
        assertEquals(1, playedSounds.stream().filter("boss_hit"::equals).count(), "the impact sound stays");
        assertEquals(1f, boss.feedback().lostSegmentAlpha(11), "the lost-slot glow stays");
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true);
        assertEquals(32, level.fx.blood.count(), "a sword hit sprays one 32-drop burst as before");
    }

    /**
     * The elixir never touches the fireball (author's rule): with and without it a boss fireball hit removes the same 2
     * energy, sprays no blood, plays the same sounds, does not shake and spawns the same burst. The ball starts touching the
     * boss, so it flies less than one trail spacing and the pools hold only the burst.
     */
    @Test void theElixirChangesNothingInABossFireballHit() {
        int[] soft = new int[2], hard = new int[2], rings = new int[2];
        float[] halo = new float[2], ring = new float[2];
        java.util.List<java.util.List<String>> sounds = new java.util.ArrayList<>();
        for (int run = 0; run < 2; run++) {
            soundsEnabled = true;
            encounter();
            if (run == 1) artifacts.drinkBossElixir("forest-4");
            playedSounds.clear();
            fireball(true);
            assertEquals(10, boss.energy(), "two energy, elixir=" + (run == 1));
            assertEquals(0, level.fx.blood.count(), "no blood, elixir=" + (run == 1));
            assertEquals(Vector2.Zero, shake(), "no shake, elixir=" + (run == 1));
            soft[run] = level.fx.fireball.soft().count();
            hard[run] = level.fx.fireball.hard().count();
            halo[run] = level.fx.fireball.soft().drawSize(0);
            rings[run] = level.fx.fireball.ringCount();
            ring[run] = level.fx.fireball.ringRadius(0);
            assertNull(level.activeRipple(), "a ring only, no screen distortion, elixir=" + (run == 1));
            sounds.add(new java.util.ArrayList<>(playedSounds));
        }
        assertTrue(hard[0] > 0, "the burst is there");
        assertEquals(soft[0], soft[1], "the same halo count");
        assertEquals(hard[0], hard[1], "the same flame and spark count");
        assertEquals(halo[0], halo[1], 0f, "the same halo size");
        assertEquals(1, rings[0], "one ring");
        assertEquals(rings[0], rings[1], "the same ring count");
        assertEquals(ring[0], ring[1], 0f, "the same ring size");
        assertEquals(sounds.get(0), sounds.get(1), "the same sounds");
    }

    /**
     * A fireball the orange counter sequence rejects still bursts, but lightly, like a wall or mob hit, with no landed-hit
     * feedback; a vulnerable boss takes the heavy burst. The same with and without the elixir.
     */
    @Test void aRejectedFireballBurstsLightlyALandedOneHeavily() {
        int[][] counts = new int[2][];
        for (int run = 0; run < 2; run++) {
            soundsEnabled = true;
            encounter();
            if (run == 1) artifacts.drinkBossElixir("forest-4");
            fireball(true);
            assertEquals(10, boss.energy(), "a vulnerable boss takes the fireball");
            int heavyHard = level.fx.fireball.hard().count();
            float heavyRing = level.fx.fireball.ringRadius(0);
            assertTrue(boss.isCounterSequence(), "the landed hit starts the counter sequence");
            level.fx.fireball.clear();
            playedSounds.clear();
            float glow = boss.feedback().lostSegmentAlpha(9);
            fireball(true);
            assertEquals(10, boss.energy(), "the counter sequence rejects the second fireball");
            assertEquals(0, level.fx.blood.count(), "no blood");
            assertFalse(playedSounds.contains("boss_hit"), "no impact sound");
            assertEquals(glow, boss.feedback().lostSegmentAlpha(9), 0f, "no new slot glow");
            int lightHard = level.fx.fireball.hard().count();
            assertEquals(1, level.fx.fireball.ringCount(), "the ball still bursts with a ring");
            assertTrue(level.fx.fireball.ringRadius(0) < heavyRing, "the light ring, not the boss ring");
            assertTrue(lightHard < heavyHard, "the light burst, not the heavy one");
            counts[run] = new int[]{heavyHard, lightHard, (int) heavyRing, (int) level.fx.fireball.ringRadius(0)};
        }
        assertArrayEquals(counts[0], counts[1], "the same with and without the elixir");
    }

    @Test void fireballsAlwaysDealTwoDamageFromEitherSideWithOrWithoutElixir() {
        for (boolean elixir : new boolean[]{false, true}) for (boolean right : new boolean[]{false, true}) {
            encounter();
            if (elixir) artifacts.drinkBossElixir("forest-4");
            fireball(right);
            assertEquals(10, boss.energy(), "elixir=" + elixir + ", right=" + right);
            outsideSwing(); vulnerableAgain();
            fireball(right);
            assertEquals(8, boss.energy(), "One projectile must hit only once");
            assertEquals(Vector2.Zero, shake(), "Fireballs never use empowered-sword impact shake");
        }
    }

    @Test void fireballDamageClampsAnOddRemainingEnergyToZero() {
        encounter();
        outsideSwing(); vulnerableSwordHits(11);
        assertEquals(1, boss.energy());
        vulnerableAgain();
        fireball(true);
        assertEquals(0, boss.energy());
        assertTrue(boss.isDefeated());
    }

    @Test void sixLandedFireballsDefeatTheBossAndADeadOrAbandonedBossTakesNoMoreDamage() {
        encounter();
        outsideSwing();
        for (int hit = 0; hit < 6; hit++) { vulnerableAgain(); fireball(true); }
        assertEquals(0, boss.energy());
        assertTrue(boss.isDefeated());
        assertFalse(level.player.canFight(), "Lethal projectile hit starts protected victory");
        assertFalse(boss.isAttackActive());
        fireball(true);
        assertEquals(0, boss.energy());

        encounter();
        boss.abandonAttack();
        fireball(true);
        assertEquals(12, boss.energy(), "An abandoned boss cannot take projectile damage");
    }

    @Test void protectedFireballDuringActiveCounterDoesNotCancelItsAxeHit() {
        encounter(); interrupt(); outsideSwing(); frames(20);
        assertEquals(Boss.State.WARNING, boss.getState());
        frames(63);
        assertEquals(Boss.State.COUNTER, boss.getState());
        assertTrue(boss.isAttackActive());
        Rectangle axe = boss.attackBounds();
        level.player.position.set(axe.x - level.player.hitbox.offsetX, axe.y - level.player.hitbox.offsetY);
        assertTrue(axe.overlaps(level.player.hitboxBounds()), "Place the hero inside the active counter box");
        assertTrue(level.player.canFight());
        for (int hit = 0; hit < 6; hit++) fireball(true);
        boss.resolveCombat();
        assertFalse(boss.isDefeated(), "Protected fireballs cannot cancel an active counter");
        assertEquals(11, boss.energy());
        assertEquals(Boss.State.COUNTER, boss.getState());
        assertTrue(level.player.isGotHit(), "The active axe still hits an overlapping hero");
    }

    @Test void fireballHitDuringProtectedCounterIsConsumedWithoutDamageOrTimerReset() {
        encounter(); interrupt(); outsideSwing(); frames(20);
        assertEquals(Boss.State.WARNING, boss.getState());
        fireball(true);
        assertEquals(11, boss.energy());
        assertEquals(Boss.State.WARNING, boss.getState());
    }

    @Test void hitAndRetreatCanInterruptAgainWhenTheNextHitArrivesDuringApproach() {
        encounter(); interrupt();
        assertEquals(Boss.State.HURT, boss.getState());
        outsideSwing(); frames(125);
        assertEquals(Boss.State.WALK, boss.getState());
        // The sword reaches slightly farther than the boss's attack trigger. The hit lands
        // during WALK; on the following frame the old AI starts NORMAL inside the same
        // already-counted player swing, so no second collision can cancel that strike.
        windUp(0);
        level.player.position.set(frameX() - 38, 256);
        level.player.facingRight = true;
        level.player.setOnGround(true);
        frames(1);
        assertEquals(10, boss.energy());
        assertEquals(Boss.State.HURT, boss.getState(), "A later ordinary hit must not be ignored during approach");
        assertFalse(boss.isAttackActive());
        assertFalse(level.player.isGotHit());
    }

    /** Since D157 the strike itself is poised ({@code BossSpecialsTest}): the first pose and the end of the sweep stay open. */
    @Test void interruptionOnWindupAndCompletionFrameCancelsOldDamageAndShake() {
        for (int delay : new int[]{0, (int) Math.ceil(Boss.NORMAL_DURATION / REAL_STEP) - 1}) {
            encounter();
            if (delay < WINDUP_FRAMES) { windUp(2); startNormal(); outsideSwing(); frames(delay); }
            else { startNormal(); outsideSwing(); frames(delay - WINDUP_FRAMES); windUp(0); }
            strike();
            assertEquals(Boss.State.HURT, boss.getState(), "Delay=" + delay);
            assertFalse(level.player.isGotHit()); assertFalse(boss.isAttackActive());
            outsideSwing(); frames(65);
            assertEquals(Vector2.Zero, shake());
            frames(60); assertFalse(level.player.isGotHit());
            assertEquals(Vector2.Zero, shake());
        }
    }

    @Test void counterRejectsHitsUntilRecoveryEndsThenAcceptsANewHit() {
        encounter(); interrupt(); outsideSwing(); frames(20);
        assertEquals(Boss.State.WARNING, boss.getState());
        boss.collidedWithActor(true); assertEquals(11, boss.energy());
        assertEquals(Boss.State.WARNING, boss.getState());
        frames(63); assertEquals(Boss.State.COUNTER, boss.getState());
        boss.collidedWithActor(true); assertEquals(11, boss.energy());
        assertEquals(Boss.State.COUNTER, boss.getState());
        frames(40); assertEquals(Boss.State.WALK, boss.getState());
        boss.collidedWithActor(true); assertEquals(10, boss.energy());
        assertEquals(Boss.State.HURT, boss.getState());
        assertFalse(level.player.isGotHit());
    }

    @Test void everyOrangeStateRejectsBothDamageSourcesAtFirstAndLastFramesAtThirtySixtyAndOneTwentyFps() throws Exception {
        for (int fps : new int[]{30, 60, 120}) for (boolean heroOnRight : new boolean[]{false, true}) {
            encounter();
            boss.facingRight = heroOnRight;
            level.player.facingRight = !heroOnRight;
            level.player.position.x = frameX() + (heroOnRight ? 120 : -120);
            boss.collidedWithActor(true);
            assertEquals(heroOnRight, boss.facingRight, "The initial hit locks the selected boss facing");
            assertEquals(11, boss.energy());
            for (Boss.State protectedState : new Boss.State[]{Boss.State.HURT, Boss.State.WARNING,
                Boss.State.COUNTER, Boss.State.COUNTER_RECOVERY}) {
                for (int frame = 0; frame < fps * 3 && boss.getState() != protectedState; frame++) framesAt(fps, 1);
                assertEquals(protectedState, boss.getState(), "fps=" + fps + ", heroOnRight=" + heroOnRight);
                assertEquals(heroOnRight, boss.facingRight, "Facing remains locked in " + protectedState);
                boss.collidedWithActor(true);
                fireball(heroOnRight);
                assertEquals(11, boss.energy(), "fps=" + fps + ", side=" + heroOnRight + ", state=" + protectedState);
                assertEquals(protectedState, boss.getState());
                var elapsedField = Boss.class.getDeclaredField("elapsed"); elapsedField.setAccessible(true);
                float elapsed = elapsedField.getFloat(boss);
                float duration = switch (protectedState) {
                    case HURT -> Boss.HURT_DURATION;
                    case WARNING -> Boss.WARNING_DURATION;
                    case COUNTER -> Boss.COUNTER_DURATION;
                    case COUNTER_RECOVERY -> Boss.RECOVERY_DURATION;
                    default -> throw new AssertionError(protectedState);
                };
                int framesToLast = Math.max(0, (int) Math.ceil((duration - elapsed) * fps) - 1);
                framesAt(fps, framesToLast);
                assertEquals(protectedState, boss.getState(), "Last protected frame: " + protectedState + ", fps=" + fps);
                boss.collidedWithActor(true);
                fireball(heroOnRight);
                assertEquals(11, boss.energy(), "Last protected frame: " + protectedState + ", fps=" + fps);
                framesAt(fps, 1);
            }
            assertEquals(Boss.State.WALK, boss.getState(), "The first frame after recovery is vulnerable");
            boss.collidedWithActor(true);
            assertEquals(10, boss.energy(), "A fresh hit is accepted after recovery");
            assertEquals(Boss.State.HURT, boss.getState());
        }
    }

    @Test void swordSwingOverlappingLastCounterRecoveryFramesStaysConsumedAfterProtectionEnds() throws Exception {
        encounter(); interrupt();
        assertEquals(11, boss.energy());
        outsideSwing();
        // The wind-up runs through the counter strike, so the blade goes live a few frames before protection ends (D169).
        untilState(Boss.State.COUNTER);
        windUp(0);
        assertEquals(Boss.State.COUNTER_RECOVERY, boss.getState());
        strike();
        assertEquals(Boss.State.COUNTER_RECOVERY, boss.getState());
        assertTrue(playerAttackHitbox().overlaps(boss.hitboxBounds()), "The active sword box overlaps while protected");
        assertEquals(11, boss.energy(), "This fresh swing is registered while the boss is protected");
        for (int frame = 0; frame < 30 && boss.isCounterSequence(); frame++) frames(1);
        assertEquals(Boss.State.WALK, boss.getState());
        assertEquals(Player.State.ATTACKING, level.player.getState(), "The same swing remains active after protection ends");
        assertTrue(level.player.isBladeLive());
        assertTrue(playerAttackHitbox().overlaps(boss.hitboxBounds()), "The same sword box still overlaps on the first vulnerable frames");
        assertEquals(11, boss.energy(), "The same active swing cannot become a delayed hit on the first vulnerable frame");
        outsideSwing(); frames(45);
        assertEquals(11, boss.energy(), "The rejected swing remains consumed through its active duration");
        windUp(0); strike();
        assertEquals(10, boss.energy(), "A subsequent fresh swing is accepted");
    }

    /** D169: a swing still in its wind-up when protection ends has touched nothing, so its strike lands. */
    @Test void aSwingStillWindingUpWhenProtectionEndsLandsOnItsStrike() {
        encounter(); interrupt(); outsideSwing();
        untilState(Boss.State.COUNTER_RECOVERY);
        frames(Math.round(Boss.RECOVERY_DURATION / REAL_STEP) - WINDUP_FRAMES / 2);
        assertEquals(Boss.State.COUNTER_RECOVERY, boss.getState());
        inSwordRange(); pressed.add(Input.Keys.K);
        for (int frame = 0; frame < WINDUP_FRAMES; frame++) {
            frames(1); inSwordRange();
            assertEquals(11, boss.energy(), "nothing in the wind-up, frame " + frame);
        }
        assertFalse(boss.isCounterSequence(), "protection ended inside the wind-up");
        strike();
        assertEquals(10, boss.energy());
    }

    /** D169: the boss takes nothing from a swing before its strike, 0.2 s after the press. */
    @Test void aSwingTakesNoEnergyBeforeItsStrike() {
        encounter();
        inSwordRange(); pressed.add(Input.Keys.K);
        for (int frame = 0; frame < WINDUP_FRAMES; frame++) {
            inSwordRange(); frames(1);
            assertEquals(12, boss.energy(), "nothing in the wind-up, frame " + frame);
            assertEquals(0, level.fx.blood.count());
        }
        strike();
        assertEquals(11, boss.energy());
    }

    @Test void everyLaterNormalAttackCanBeInterruptedAfterTheCounterHasRecovered() {
        encounter(); windUp(2); startNormal();
        for (int round = 0; round < 3; round++) {
            assertEquals(Boss.State.NORMAL, boss.getState());
            strike();
            assertEquals(Boss.State.HURT, boss.getState(), "Interruption round " + round);
            assertEquals(11 - round, boss.energy());
            outsideSwing(); frames(125);
            assertEquals(Boss.State.WALK, boss.getState());
            assertFalse(boss.isCounterSequence());
            holdSpecials(); // D157: three rounds outlast the special cooldown, and a ready blow would come before the sweep
            windUp(2); inSwordRange(); frames(2);
        }
        assertFalse(level.player.isGotHit());
    }

    @Test void hitsDuringCounterRecoveryDoNotQueueAnotherCounter() {
        encounter(); interrupt(); outsideSwing(); frames(102);
        assertEquals(Boss.State.COUNTER_RECOVERY, boss.getState());
        boss.collidedWithActor(true);
        assertEquals(11, boss.energy());
        assertEquals(Boss.State.COUNTER_RECOVERY, boss.getState());
        frames(22);
        assertEquals(Boss.State.WALK, boss.getState());
        windUp(2); inSwordRange(); frames(2); strike();
        assertEquals(Boss.State.HURT, boss.getState());
    }

    @Test void ordinaryRecoveryCanBeInterruptedInsteadOfStartingAnUncancelledStrikeInTheSameSwing() {
        encounter(); startNormal(); outsideSwing(); untilState(Boss.State.RECOVERY);
        assertEquals(Boss.State.RECOVERY, boss.getState());
        windUp(0);
        assertEquals(Boss.State.RECOVERY, boss.getState());
        strike();
        assertEquals(Boss.State.HURT, boss.getState());
        assertFalse(boss.isAttackActive());
    }

    @Test void jumpAwayAfterFullSwordRecoveryEscapesCounterAtThirtySixtyAndOneTwentyFps() {
        for (int fps : new int[]{30, 60, 120}) {
            encounter(); interrupt();
            // The swing is over 0.3 s after its strike (D169); the hero still waits 43 frames, as before it, which only
            // leaves the counter less time to be escaped in.
            frames(43);
            assertFalse(level.player.isGotHit());
            held.add(Input.Keys.J); held.add(Input.Keys.A);
            for (int frame = 0; frame < fps * 2; frame++) {
                level.update(1f / fps); pressed.clear();
                if (frame == 0) held.remove(Input.Keys.J);
                assertFalse(level.player.isGotHit(), "Escape at " + fps + " fps, frame " + frame);
            }
            held.clear();
        }
    }

    @Test void stompBouncesAndBodyBlocksWithoutDamageEvenWhileSwinging() {
        encounter();
        level.player.position.set(frameX() - 10, boss.hitboxBounds().y - 48 - 1);
        level.player.velocity.y = 150;
        frames(1);
        assertTrue(level.player.velocity.y < 0); assertEquals(12, boss.energy());
        assertFalse(level.player.isGotHit());
        level.player.position.set(frameX() - 9, 256);
        level.player.velocity.setZero(); // the bounce above must not carry him off during the wind-up
        level.player.setOnGround(true); pressed.add(Input.Keys.K); frames(1 + WINDUP_FRAMES);
        assertFalse(level.player.isGotHit());
        assertFalse(boss.hitboxOverlaps(level.player.hitboxBounds()));
        assertEquals(11, boss.energy());
    }

    @Test void solidBodyStopsHeldMovementFromEitherSideWithoutContactDamageOrBlood() {
        encounter();
        for (boolean fromLeft : new boolean[]{true, false}) {
            boss.collidedWithActor(true); // Warned counter keeps the boss stationary during this check.
            frames(1);
            Rectangle body = boss.hitboxBounds();
            level.player.position.set((fromLeft ? body.x - level.player.hitbox.width - 1 : body.x + body.width + 1)
                - level.player.hitbox.offsetX, 256);
            level.player.velocity.setZero();
            level.player.setOnGround(true);
            held.add(fromLeft ? Input.Keys.D : Input.Keys.A);
            int drops = level.fx.blood.count();
            for (int frame = 0; frame < 20; frame++) {
                frames(1);
                assertFalse(level.player.isGotHit());
                assertFalse(boss.hitboxOverlaps(level.player.hitboxBounds()));
                if (fromLeft) assertTrue(level.player.hitboxBounds().x < body.x);
                else assertTrue(level.player.hitboxBounds().x > body.x);
            }
            held.clear();
            // Drops only ever expire between sprays; a new spray would add at least 32.
            assertTrue(level.fx.blood.count() <= drops,
                "Solid contact must not emit blood");
        }
    }

    private long sweeps(String name) { return playedSounds.stream().filter(name::equals).count(); }

    /** #447, D93: one cue per sweep at the start of its active frame, hit or miss, none after an abandon. */
    @Test void eachSweepIsHeardOnceHitOrMissAndNeverAfterAnAbandon() {
        soundsEnabled = true;
        encounter(); startNormal(); outsideSwing();
        frames((int) (Boss.NORMAL_FRAME * 2 / REAL_STEP) - 1);
        assertEquals(0, sweeps("boss_sweep"), "silent during the wind-up");
        untilState(Boss.State.RECOVERY);
        assertEquals(1, sweeps("boss_sweep"), "a missed normal sweep is heard");
        assertEquals(0, sweeps("boss_sweep_counter"));
        frames(60);
        assertEquals(1, sweeps("boss_sweep"));

        playedSounds.clear();
        encounter(); interrupt(); outsideSwing();
        assertEquals(0, sweeps("boss_sweep"), "a cancelled normal sweep never struck");
        untilState(Boss.State.COUNTER);
        frames(1);
        assertEquals(1, sweeps("boss_sweep_counter"), "the counter sweep");
        untilState(Boss.State.COUNTER_RECOVERY);
        frames(30);
        assertEquals(1, sweeps("boss_sweep_counter"), "one cue per counter");
        assertEquals(0, sweeps("boss_sweep"));

        playedSounds.clear();
        encounter(); startNormal(); boss.abandonAttack(); frames(60);
        assertEquals(0, sweeps("boss_sweep") + sweeps("boss_sweep_counter"), "nothing after abandonAttack");
    }

    /** Puts the hero's hitbox on the boss's current axe box. */
    private void intoAxe() {
        Rectangle axe = boss.attackBounds(), hero = level.player.hitboxBoundsInto(new Rectangle());
        level.player.position.add(axe.x - hero.x, axe.y - hero.y);
    }

    @Test void aSweepThatLandsIsHeardOnceToo() {
        soundsEnabled = true;
        encounter(); startNormal();
        for (int f = 0; f < 90 && !level.player.isGotHit(); f++) { if (boss.isAttackActive()) intoAxe(); frames(1); }
        assertTrue(level.player.isGotHit(), "the normal sweep landed");
        assertEquals(1, sweeps("boss_sweep"), "a landed normal sweep is heard once");

        playedSounds.clear();
        encounter(); interrupt(); outsideSwing();
        untilState(Boss.State.COUNTER);
        for (int f = 0; f < 30 && !level.player.isGotHit(); f++) { intoAxe(); frames(1); }
        assertTrue(level.player.isGotHit(), "the counter landed");
        assertEquals(1, sweeps("boss_sweep_counter"), "a landed counter is heard once");
        assertEquals(0, sweeps("boss_sweep"));
    }

    @Test void completedMissShakesOnceAndClearingOrDeathLeavesNoResidualEffect() {
        encounter(); startNormal(); outsideSwing(); untilState(Boss.State.RECOVERY);
        assertEquals(Boss.State.RECOVERY, boss.getState());
        frames(1); assertTrue(shake().len() > 0);
        assertEquals(0, shake().x, "Small room keeps its centred horizontal framing");
        assertTrue(shake().y >= 0 && shake().y <= 1.25f);
        frames(15); assertEquals(Vector2.Zero, shake()); frames(30); assertEquals(Vector2.Zero, shake());
        level.shakeAfterBossAttack(); level.clearCameraEffects(); assertEquals(Vector2.Zero, shake());
        level.shakeAfterBossAttack(); frames(1); level.player.collidedWithActor(false);
        assertEquals(Vector2.Zero, shake()); frames(30); assertEquals(Vector2.Zero, shake());
    }

    @Test void victoryKeepsFirefliesFireAndHazardsRunningWithoutHarmingTheHero() throws Exception {
        encounter();
        artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain(); boss.collidedWithActor(true);
        assertTrue(boss.isDefeated());
        var ambienceField = Level.class.getDeclaredField("ambience"); ambienceField.setAccessible(true);
        List<?> ambience = (List<?>) ambienceField.get(level);
        assertFalse(ambience.stream().anyMatch(com.jlogicsoftware.kimeria.effects.FogEffect.class::isInstance));
        Object firefly = ambience.stream().filter(com.jlogicsoftware.kimeria.effects.Firefly.class::isInstance)
            .findFirst().orElseThrow();
        var timer = com.jlogicsoftware.kimeria.effects.Firefly.class.getDeclaredField("timer");
        timer.setAccessible(true);
        // A firefly restarts its timer on every change between hiding and flying, after random times: hold it in one long
        // flight, so that its timer only grows while the world updates it.
        var flying = com.jlogicsoftware.kimeria.effects.Firefly.class.getDeclaredField("flying");
        var flyTime = com.jlogicsoftware.kimeria.effects.Firefly.class.getDeclaredField("flyTime");
        flying.setAccessible(true); flyTime.setAccessible(true);
        flying.setBoolean(firefly, true); flyTime.setFloat(firefly, Float.MAX_VALUE);
        float before = timer.getFloat(firefly);
        int[] fireUpdates = {0};
        level.objects.add(new com.jlogicsoftware.kimeria.effects.Torch(2100, 284, 16, 16, 284, "") {
            @Override public void update(float dt) { fireUpdates[0]++; super.update(dt); }
        });
        Bomb bomb = new Bomb(assets, game, level::queueSpawn, blast -> {
            if (blast.overlaps(level.player.hitboxBounds())) level.player.collidedWithActor(false);
        }, level.player.getX() + 16, 272, 16, 16);
        level.objects.add(bomb); bomb.collideWithPlayer();
        float start = level.player.getX();
        frames(30);
        assertEquals(start, level.player.getX(), "Wait for the existing death presentation");
        assertTrue(timer.getFloat(firefly) > before);
        assertEquals(30, fireUpdates[0]);
        float pausedFirefly = timer.getFloat(firefly);
        pressed.add(Input.Keys.ESCAPE); frames(1);
        assertEquals(pausedFirefly, timer.getFloat(firefly), "The real pause action still freezes the world");
        assertEquals(30, fireUpdates[0]);
        frames(100); // the piece fades in for 0.6 s after the guardian is gone (#994), then the hero walks to it
        assertTrue(level.player.getX() != start);
        assertEquals(130, fireUpdates[0]);
        assertTrue(bomb.isRemoved(), "Hazards continue updating during the exit");
        assertFalse(level.player.isGotHit(), "Even a live hazard cannot kill the scripted hero");
        assertEquals(0, resets);
    }

    /** A kill that lands while the hero is airborne still ends at the portal centre on the floor (#605, #658). */
    @Test void aKillInMidAirBringsTheHeroDownOntoTheFloorOfTheLevelEndPortal() {
        encounter();
        outsideSwing();
        for (int hit = 0; hit < 5; hit++) { vulnerableAgain(); fireball(true); }
        vulnerableAgain();
        holdSpecials(); outsideSwing(); frames(30); // the drop is the subject: no special attack in the set-up (D170's come sooner)
        float floor = level.player.previousFeetY();
        held.add(Input.Keys.J); pressed.add(Input.Keys.J);
        frames(15);
        float airborne = level.player.position.y;
        fireball(true);
        assertTrue(boss.isDefeated());
        assertTrue(floor - level.player.hitboxBounds().y - level.player.hitbox.height > 16, "the hero is well above the floor at the kill");
        float portalBottom = level.portal().centreY() + 24;
        assertEquals(floor, portalBottom, .5f, "the portal stands on the floor, not at the height of the jump");
        float x = level.player.getX();
        frames(40);
        assertTrue(level.player.position.y > airborne, "the hero comes down during the boss's death");
        for (int i = 0; i < 600 && !level.tabletPieceTaken(); i++) frames(1);
        assertTrue(level.tabletPieceTaken(), "the hero walks to the piece of the tablet and takes it (#994)");
        Rectangle body = level.player.hitboxBounds();
        assertEquals(floor, body.y + body.height, .5f, "he walks on the floor");
        assertTrue(level.player.getX() != x, "the victory walk goes to the piece");
        for (int i = 0; i < 700 && !level.victoryExitComplete(); i++) {
            frames(1);
            assertTrue(heroBodyCentre() <= level.portal().centreX(), "the walk must not overshoot the portal");
        }
        assertVictoryAtPortal();
        assertEquals(1, completions);
    }

    /** #605: a kill from one of the chamber's one-way platforms comes down through it to the same floor. */
    @Test void aKillFromAPlatformBringsTheHeroDownToTheFloorToo() {
        encounter();
        outsideSwing();
        for (int hit = 0; hit < 5; hit++) { vulnerableAgain(); fireball(true); }
        vulnerableAgain();
        holdSpecials(); outsideSwing(); frames(30);
        float floor = level.player.previousFeetY();
        Rectangle body = level.player.hitboxBounds();
        level.player.position.x += BOSS_ROOM_X + 144 - (body.x + body.width / 2);
        level.player.position.y -= floor - 256; // standing on the platform at y 256
        level.player.setOnGround(true);
        frames(2);
        assertEquals(256, level.player.previousFeetY(), 1f, "on the platform before the kill");
        fireball(true);
        assertTrue(boss.isDefeated());
        assertEquals(floor, level.portal().centreY() + 24, .5f);
        frames(80);
        body = level.player.hitboxBounds();
        assertEquals(floor, body.y + body.height, .5f);
    }

    @Test void vulnerableLethalHitAfterCounterRecoveryCompletesOnce() {
        encounter(); artifacts.drinkBossElixir("forest-4");
        interrupt(); outsideSwing(); frames(83);
        assertEquals(Boss.State.COUNTER, boss.getState());
        assertEquals(9, boss.energy());
        outsideSwing(); vulnerableAgain(); inSwordRange(); boss.collidedWithActor(true);
        assertEquals(6, boss.energy());
        outsideSwing(); vulnerableAgain(); inSwordRange(); boss.collidedWithActor(true);
        assertEquals(3, boss.energy());
        outsideSwing(); vulnerableAgain(); inSwordRange(); boss.collidedWithActor(true);
        assertTrue(boss.isDefeated()); assertFalse(boss.isAttackActive());
        assertEquals(Vector2.Zero, shake());
        float start = level.player.getX();
        held.add(Input.Keys.A); held.add(Input.Keys.J); pressed.add(Input.Keys.K);
        frames(30); assertEquals(start, level.player.getX(), "Death presentation finishes before walking");
        assertFalse(boss.isRemoved(), "The death animation must finish before removal");
        assertTrue(level.objects.contains(boss));
        frames(20);
        assertTrue(boss.isRemoved(), "The final death frame must not remain on the map");
        assertFalse(level.objects.contains(boss));
        assertNotNull(level.tabletPiece(), "the piece appears where the guardian stood (#994)");
        for (int i = 0; i < 600 && !level.tabletPieceTaken(); i++) frames(1);
        assertTrue(level.tabletPieceTaken(), "Removing the boss must not stop the victory walk: the hero takes the piece");
        level.player.debugTriggerCheckpoint(); assertEquals(0, completions);
        frames(700);
        assertEquals(1, completions); assertEquals(0, resets);
        assertFalse(level.player.isGotHit());
        assertVictoryAtPortal();
        frames(100); assertEquals(1, completions);
    }
    @Test void victoryFromTheRightTurnsAtThePortalAndLeavesThere() {
        encounter();
        artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        Rectangle room = level.ground.bounds();
        float portalX = room.x + room.width - 28; // 16 px margin plus half of the 24 px portal
        Rectangle body = level.player.hitboxBounds();
        level.player.position.x += portalX + 4 - (body.x + body.width / 2f);
        assertFalse(level.ground.blocksObject(level.player.hitboxBounds(), false), "start clear of the right wall");
        level.player.facingRight = true;
        soundsEnabled = true;
        boss.collidedWithActor(true);
        assertTrue(boss.isDefeated());

        for (int i = 0; i < 900 && level.roomRipple().distortion() == null; i++) {
            frames(1);
            if (level.tabletPieceTaken()) assertTrue(heroBodyCentre() <= portalX, "after the piece the walk comes from the piece and must not overshoot the portal");
            assertFalse(level.ground.blocksObject(level.player.hitboxBounds(), false), "stay clear of the right wall");
        }
        assertTrue(level.tabletPieceTaken(), "the piece was taken on the way (#994)");
        assertTrue(level.player.facingRight, "he arrives from the piece, on the portal's left");
        assertEquals(portalX, heroBodyCentre(), 0f);
        assertNotNull(level.roomRipple().distortion());
        assertEquals(0, completions);
        assertEquals(1, Collections.frequency(playedSounds, "disappear"));

        pressed.add(Input.Keys.ESCAPE);
        frames(1);
        assertFalse(level.heroLeft());
        assertEquals(0, completions);
        frames(5);
        assertFalse(level.heroLeft(), "pause did not advance the leave clock");
        frames(20);
        assertVictoryAtPortal();
        assertEquals(1, completions);
        assertEquals(1, Collections.frequency(playedSounds, "disappear"));
    }

    /**
     * #994, D308: the guardian's death leaves a piece of the healer's tablet on the floor where it stood; the hero, scripted and still
     * protected, walks to it and takes it, the {@code RippleEffect} wave runs centred on it with its sound and no spark or ring, and
     * only then does he walk to the portal and leave. {@code heroOffset} is where he stands at the kill, from the guardian's centre.
     */
    private void theHeroTakesThePieceFrom(float heroOffset) {
        encounter();
        artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        Rectangle guardian = boss.hitboxBounds();
        float centre = guardian.x + guardian.width / 2f;
        Rectangle room = level.ground.bounds();
        Rectangle body = level.player.hitboxBounds();
        level.player.position.x += Math.min(centre + heroOffset, room.x + room.width - 40) - (body.x + body.width / 2f);
        soundsEnabled = true;
        boss.collidedWithActor(true);
        assertTrue(boss.isDefeated());
        assertNull(level.tabletPiece(), "nothing lies there while the guardian is still falling");
        frames(Math.round(Boss.DEATH_DURATION * 60) + 2);
        TabletPiece piece = level.tabletPiece();
        assertNotNull(piece, "the piece appears where the guardian stood");
        assertEquals(centre, piece.centerX(), 1f, "at its centre");
        assertEquals(level.portal().centreY() + 24, piece.position.y + piece.size.y, .5f, "on the floor line, not hanging under it (world Y grows down: its bottom edge is the floor)");
        assertFalse(level.tabletPieceTaken());
        assertEquals(0, Collections.frequency(playedSounds, Level.PIECE_SOUND));
        float side = heroOffset > 0 ? 1 : -1;
        float stop = piece.centerX() + side * Level.PIECE_STOP_DISTANCE;
        int stood = 0, stepFrames = 0;
        boolean stepped = false;
        for (int i = 0; i < 600 && !level.tabletPieceTaken(); i++) {
            float before = heroBodyCentre();
            frames(1);
            assertFalse(level.player.isGotHit(), "the scripted hero is protected");
            float now = heroBodyCentre();
            if (level.tabletPieceTaken()) break;
            assertNull(level.activeRipple(), "no wave before he takes it");
            if (stood > 0 && now != before) stepped = true;
            if (stepped) stepFrames++;
            if (!stepped && now == stop && before == stop) {
                stood++;
                assertEquals(side < 0, level.player.facingRight, "he stands facing the piece");
            }
        }
        assertTrue(level.tabletPieceTaken(), "the hero takes the piece by script");
        assertEquals(Level.PIECE_STOP_SECONDS * 60, stood, 2f, "he stopped before it, on his own side, and stood");
        assertTrue(stepped, "and only then stepped up");
        assertEquals(30, stepFrames, 2f, "slowly: half a second for the last 32 px");
        assertEquals(piece.centerX(), heroBodyCentre(), 0f, "standing on it");
        assertTrue(piece.isRemoved(), "the piece is gone");
        com.jlogicsoftware.kimeria.effects.RippleEffect wave = level.activeRipple();
        assertNotNull(wave, "its wave runs");
        assertTrue(wave.isGuarded(), "guarded: no mirrored picture round him and no smeared edge (#1167)");
        assertEquals(piece.centerX(), wave.position.x, 0f, "centred on the piece");
        assertEquals(piece.centerY(), wave.position.y, 0f);
        assertEquals(1, Collections.frequency(playedSounds, Level.PIECE_SOUND), "with its sound, once");
        assertEquals(0, level.pickupSparks().sparks().count() + level.pickupSparks().ringCount(), "and only the wave: no sparks, ring or other particles (#136)");
        assertEquals(0, completions);
        float taken = heroBodyCentre();
        for (int i = 0; i < Math.round(Level.PIECE_RIPPLE_SECONDS * 60) - 2; i++) {
            frames(1);
            assertNotNull(level.activeRipple(), "the wave runs for its whole time");
            assertEquals(taken, heroBodyCentre(), 0f, "he waits for it before the first step to the portal");
        }
        frames(4);
        assertNull(level.activeRipple(), "the wave ends");
        assertTrue(heroBodyCentre() != taken, "then he sets off");
        frames(700);
        assertEquals(1, completions, "then he walks to the portal and leaves");
        assertEquals(1, Collections.frequency(playedSounds, Level.PIECE_SOUND), "the piece is taken once");
        assertVictoryAtPortal();
    }

    @Test void theHeroTakesThePieceWhenTheKillIsLandedFromTheLeft() { theHeroTakesThePieceFrom(-120); }

    @Test void theHeroTakesThePieceWhenTheKillIsLandedFromTheRight() { theHeroTakesThePieceFrom(90); }

    /** Killed right over the place where the piece appears: he steps back to the stop, then comes up to it like from anywhere else. */
    @Test void theHeroStepsBackFirstWhenTheKillIsLandedOverThePiece() { theHeroTakesThePieceFrom(-2); }

    /** A stop that would be past the room's wall goes to the other side of the piece (#1167). */
    @Test void theHeroStopsOnTheOtherSideWhenHisOwnIsPastTheWall() {
        encounter();
        artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        Rectangle room = level.ground.bounds();
        Rectangle guardian = boss.hitboxBounds();
        boss.position.x += room.x + 48 - (guardian.x + guardian.width / 2f); // by the left wall
        Rectangle body = level.player.hitboxBounds();
        level.player.position.x += room.x + 28 - (body.x + body.width / 2f); // between it and the wall
        boss.collidedWithActor(true);
        assertTrue(boss.isDefeated());
        float leftmost = Float.MAX_VALUE;
        for (int i = 0; i < 600 && !level.tabletPieceTaken(); i++) {
            frames(1);
            leftmost = Math.min(leftmost, heroBodyCentre());
        }
        assertTrue(level.tabletPieceTaken());
        assertEquals(room.x + 28, leftmost, 1f, "he does not back into the wall");
        assertFalse(level.player.facingRight, "he came up from the right");
    }

    /** The issue's own numbers (#1167): three to four times the coin ripple's time, radius and strength. */
    @Test void theWaveOfThePieceIsThreeToFourTimesTheCoinRipple() {
        assertEquals(3.5f, Level.PIECE_RIPPLE_SECONDS / com.jlogicsoftware.kimeria.effects.RippleEffect.COIN_SECONDS, .5f);
        assertEquals(3.5f, Level.PIECE_RIPPLE_RADIUS / com.jlogicsoftware.kimeria.effects.RippleEffect.COIN_RADIUS, .5f);
        assertEquals(3.5f, Level.PIECE_RIPPLE_STRENGTH / com.jlogicsoftware.kimeria.effects.RippleEffect.COIN_STRENGTH, .5f);
    }

    /** The pause press during the scene opens the pause and the hero stays where he is (it is read first, as in the rest of the victory). */
    @Test void thePauseStillHoldsTheHeroWalkingToThePiece() {
        encounter();
        artifacts.drinkBossElixir("forest-4");
        boss.collidedWithActor(true);
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); outsideSwing(); vulnerableAgain();
        Rectangle body = level.player.hitboxBounds();
        level.player.position.x += level.ground.bounds().x + 120 - (body.x + body.width / 2f); // far from the piece, so he walks a while
        boss.collidedWithActor(true);
        for (int i = 0; i < 300 && !(level.tabletPiece() != null && level.tabletPiece().ready()); i++) frames(1);
        assertTrue(level.tabletPiece().ready());
        frames(5);
        assertFalse(level.tabletPieceTaken(), "still walking");
        float x = level.player.getX();
        pressed.add(Input.Keys.ESCAPE);
        frames(1);
        assertEquals(x, level.player.getX(), 0f, "the pause press is answered first: he does not move in that frame");
    }

    private float heroBodyCentre() {
        Rectangle body = level.player.hitboxBounds();
        return body.x + body.width / 2f;
    }

    private void assertVictoryAtPortal() {
        assertEquals(level.portal().centreX(), heroBodyCentre(), 0f);
        assertTrue(level.heroLeft());
        assertTrue(level.victoryExitComplete());
    }

    private int empoweredDrops() {
        int empowered = 0;
        for (int i = 0; i < level.fx.blood.count(); i++) if (level.fx.blood.empowered(i)) empowered++;
        return empowered;
    }

    @Test void elixirThickensBloodAndShakesOnlyOnLandedEmpoweredSwordHits() {
        encounter();
        boss.collidedWithActor(true);
        frames(0); level.update(0);
        assertEquals(32, level.fx.blood.count());
        assertEquals(0, empoweredDrops(), "an ordinary hit sprays no empowered drops");
        assertEquals(Vector2.Zero, shake(), "Ordinary hit has no empowered impact shake");
        artifacts.drinkBossElixir("forest-4");
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); level.update(.01f);
        assertEquals(8, boss.energy(), "11 minus the elixir's 3");
        assertEquals(48, empoweredDrops(), "the elixir hit sprays one 48-drop empowered burst");
        assertTrue(shake().len() > 0);
        level.clearCameraEffects();
        boss.collidedWithActor(false);
        assertEquals(Vector2.Zero, shake(), "Body contact cannot trigger sword-impact shake");
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); level.update(.01f);
        assertEquals(5, boss.energy());
        outsideSwing(); vulnerableAgain();
        boss.collidedWithActor(true); level.update(.01f);
        assertEquals(2, boss.energy());
        outsideSwing(); vulnerableAgain();
        level.clearCameraEffects();
        boss.collidedWithActor(true); level.update(.01f);
        assertTrue(boss.isDefeated());
        assertEquals(1, artifacts.bossWeaponDamageMultiplier("forest-4"));
        assertTrue(shake().len() > 0, "The killing empowered hit still has its own impact shake");
        frames(20);
        assertEquals(Vector2.Zero, shake());
    }

    /** Walks on, securing each room, to {@code room}. */
    private static void walkTo(Level world, KimeriaGame running, String room) throws Exception {
        var enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        while (!world.currentRoomName().equals(room)) enter.invoke(running);
    }

    private static void stand(Level world, Rectangle r) {
        world.player.position.set(r.x + r.width / 2 - Player.BODY_OFFSET_X - Player.BODY_WIDTH / 2f, r.y + r.height / 2 - Player.BODY_OFFSET_Y - Player.BODY_HEIGHT / 2f);
    }

    @Test void healerReturnDeathAndPaymentUseRealGameCoinBoundariesAndRestartClearsEffect() throws Exception {
        KimeriaGame running = new KimeriaGame();
        gameField(running, "playSounds", false);
        gameField(running, "assets", assets);
        gameField(running, "touchControls", touch);
        gameField(running, "currentLevelIndex", bossLevelIndex());
        gameField(running, "coinsCollected", 20);
        gameField(running, "player", new Player(assets, running, 0, 0));
        var load = KimeriaGame.class.getDeclaredMethod("loadLevel"); load.setAccessible(true);
        var enter = KimeriaGame.class.getDeclaredMethod("enterNextRoom"); enter.setAccessible(true);
        var rebuild = KimeriaGame.class.getDeclaredMethod("rebuildRoom", boolean.class); rebuild.setAccessible(true);
        var levelField = KimeriaGame.class.getDeclaredField("level"); levelField.setAccessible(true);
        var healerField = KimeriaGame.class.getDeclaredField("healer"); healerField.setAccessible(true);
        var choose = KimeriaGame.class.getDeclaredMethod("chooseHealer", com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.class);
        choose.setAccessible(true);
        load.invoke(running);
        Level world = (Level) levelField.get(running);
        walkTo(world, running, "forest-roots"); // the Mushroom lies on a high ledge here
        world.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(c -> c.type() == ItemType.MUSHROOM).forEach(Collectable::collideWithPlayer);
        walkTo(world, running, "forest-gorge"); // the Bat, the other ingredient, lies here, many rooms before the healer: it is missed
        while (!world.healerAhead()) enter.invoke(running); // on to the room before the boss, each room secured as it is left
        enter.invoke(running); // the healer opens at its exit
        var firstMeeting = (com.jlogicsoftware.kimeria.ui.HealerDialogue) healerField.get(running);
        assertEquals(com.jlogicsoftware.kimeria.localization.Msg.HEALER_GREETING.t(com.jlogicsoftware.kimeria.localization.Language.ENGLISH),
            firstMeeting.completeText(com.jlogicsoftware.kimeria.localization.Language.ENGLISH));
        assertEquals(20, running.coinsCollected());
        choose.invoke(running, com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.RETURN);
        assertEquals("forest-gorge", world.currentRoomName(), "the way back (#959): the Bat is all that is lacking, and the price is held");
        world.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(c -> c.type() == ItemType.BAT).forEach(Collectable::collideWithPlayer);
        assertTrue(running.artifacts().items().stream().anyMatch(p -> p.type() == ItemType.BAT), "taken, provisionally");
        rebuild.invoke(running, false);
        assertEquals(20, running.coinsCollected());
        assertTrue(running.artifacts().items().stream().noneMatch(p -> p.type() == ItemType.BAT), "Only this revisit's provisional Bat rolls back");
        assertTrue(running.artifacts().items().stream().anyMatch(p -> p.type() == ItemType.MUSHROOM), "the secured Mushroom stays");
        world.resetCurrentRoom(new Player(assets, running, 0, 0)); // the arrival after the reset is not played out here
        world.objects.stream().filter(Collectable.class::isInstance).map(Collectable.class::cast)
            .filter(c -> c.type() == ItemType.BAT).forEach(Collectable::collideWithPlayer);
        while (!world.healerAhead()) enter.invoke(running); // on from the gorge to the room before the boss, the Bat secured as the gorge is left
        enter.invoke(running); // the healer opens at its exit
        assertTrue(running.artifacts().hasFullSet("forest-4"));
        var returningMeeting = (com.jlogicsoftware.kimeria.ui.HealerDialogue) healerField.get(running);
        var language = com.jlogicsoftware.kimeria.localization.Language.ENGLISH;
        assertEquals(com.jlogicsoftware.kimeria.localization.Msg.HEALER_RETURN_GREETING.t(language), returningMeeting.completeText(language));
        returningMeeting.advance(language); returningMeeting.advance(language);
        assertEquals(com.jlogicsoftware.kimeria.localization.Msg.HEALER_RETURN_CHECK.t(language), returningMeeting.completeText(language));
        returningMeeting.advance(language); returningMeeting.advance(language);
        assertEquals(com.jlogicsoftware.kimeria.localization.Msg.HEALER_READY.t(language), returningMeeting.completeText(language),
            "The repeat visit checks the newly secured ingredients and coins");
        choose.invoke(running, com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.BREW);
        var paidMeeting = (com.jlogicsoftware.kimeria.ui.HealerDialogue) healerField.get(running);
        assertEquals(com.jlogicsoftware.kimeria.localization.Msg.HEALER_PAID.t(language), paidMeeting.completeText(language),
            "Paid acknowledgement stays separate from repeat recognition");
        assertEquals(14, running.coinsCollected());
        assertEquals(3, running.artifacts().bossWeaponDamageMultiplier("forest-4"));
        choose.invoke(running, com.jlogicsoftware.kimeria.ui.HealerDialogue.Choice.FIGHT);
        enter.invoke(running);
        rebuild.invoke(running, false);
        assertEquals(14, running.coinsCollected(), "Boss death must not refund payment");
        assertEquals(3, running.artifacts().bossWeaponDamageMultiplier("forest-4"));
        assertFalse(world.healerAhead());
        gameField(running, "pauseMenu", new com.jlogicsoftware.kimeria.ui.Menu(null, null,
            List.of(new com.jlogicsoftware.kimeria.ui.MenuItem(() -> "Resume", () -> {})), null));
        var restart = KimeriaGame.class.getDeclaredMethod("restartLevel"); restart.setAccessible(true);
        restart.invoke(running); load.invoke(running);
        assertEquals(20, running.coinsCollected());
        assertEquals(1, running.artifacts().bossWeaponDamageMultiplier("forest-4"));
        assertTrue(running.artifacts().items().isEmpty());
        Level restarted = (Level) levelField.get(running);
        assertEquals(0, restarted.forestCoinsSecured());
        assertEquals(0, restarted.objects.stream().filter(Collectable.class::isInstance).count(), "the first room holds nothing; the ingredients lie in the roots and the gorge");
        walkTo(restarted, running, "forest-roots");
        assertEquals(1, restarted.objects.stream().filter(o -> o instanceof Collectable c && c.type() == ItemType.MUSHROOM).count(), "the Mushroom is back on its ledge");
    }

    @Test void escapePausesTheDialogueWithoutAdvancingTextAndResumeKeepsItsState() throws Exception {
        for (int scene = 0; scene < 3; scene++) {
            boolean choices = scene == 1;
            KimeriaGame running = new KimeriaGame();
            var dialogue = scene == 2 ? com.jlogicsoftware.kimeria.ui.HealerDialogue.afterVictory(true)
                : new com.jlogicsoftware.kimeria.ui.HealerDialogue(false, false, false, false, false, false, true);
            if (choices) {
                for (int i = 0; i < 8; i++) dialogue.advance(com.jlogicsoftware.kimeria.localization.Language.ENGLISH);
                dialogue.select(1);
            } else dialogue.update(.2f);
            gameField(running, "healer", dialogue);
            gameState(running, "HEALER");
            String text = dialogue.text(com.jlogicsoftware.kimeria.localization.Language.ENGLISH);
            int selected = dialogue.selected();
            pressed.add(Input.Keys.ESCAPE);
            var update = KimeriaGame.class.getDeclaredMethod("updateHealer", float.class); update.setAccessible(true);
            update.invoke(running, 1f);
            var origin = KimeriaGame.class.getDeclaredField("pausedHealer"); origin.setAccessible(true);
            var state = KimeriaGame.class.getDeclaredField("uiState"); state.setAccessible(true);
            assertEquals("PAUSED", state.get(running).toString());
            assertTrue(origin.getBoolean(running), "The pause background must be dialogue, not the level");
            assertEquals(text, dialogue.text(com.jlogicsoftware.kimeria.localization.Language.ENGLISH));
            assertEquals(selected, dialogue.selected());
            var resume = KimeriaGame.class.getDeclaredMethod("resumeGame"); resume.setAccessible(true);
            resume.invoke(running);
            assertEquals("PAUSED", state.get(running).toString(), "the page turns back into the conversation first (D326)");
            var play = KimeriaGame.class.getDeclaredMethod("updatePlay", float.class, state.getType(), boolean.class); play.setAccessible(true);
            play.invoke(running, com.jlogicsoftware.kimeria.ui.PauseBook.SECONDS, state.get(running), false);
            assertEquals("HEALER", state.get(running).toString());
            assertFalse(running.isGameStarted(), "Resume dialogue must not start the world simulation");
            assertFalse(origin.getBoolean(running));
            assertEquals(text, dialogue.text(com.jlogicsoftware.kimeria.localization.Language.ENGLISH));
            assertEquals(selected, dialogue.selected());
            pressed.clear();
        }
    }

    @Test void batProximityKeepsNormalSpeedAndDeathStillSlowsTime() {
        level = new Level(assets, game, player(), "forest-2", Rectangle::new);
        var bat = level.objects.stream().filter(com.jlogicsoftware.kimeria.entity.enemy.Bat.class::isInstance)
            .map(com.jlogicsoftware.kimeria.entity.enemy.Bat.class::cast).findFirst().orElseThrow();
        level.player.position.set(bat.getX() - 60, bat.getY() - 26);
        level.player.update(REAL_STEP);
        assertFalse(level.player.isGotHit());
        assertEquals(1f, timeScale, "A nearby bat must not change gameplay speed");
        level.player.collidedWithActor(false);
        assertEquals(.2f, timeScale, "Death still has its intentional slow-motion presentation");
        level.player.update(REAL_STEP);
        assertEquals(.2f, timeScale);
    }

}
