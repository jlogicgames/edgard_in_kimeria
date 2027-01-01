package com.jlogicsoftware.kimeria.world;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.effects.ScreenShake;
import com.jlogicsoftware.kimeria.entity.objects.BrambleChase;
import com.jlogicsoftware.kimeria.entity.objects.Crystal;
import com.jlogicsoftware.kimeria.entity.objects.DeadfallTrap;
import com.jlogicsoftware.kimeria.entity.objects.DripStalactite;
import com.jlogicsoftware.kimeria.entity.objects.FallingPlatform;
import com.jlogicsoftware.kimeria.entity.objects.HangingVine;
import com.jlogicsoftware.kimeria.entity.objects.RisingWater;
import com.jlogicsoftware.kimeria.entity.objects.RollingTrunk;
import com.jlogicsoftware.kimeria.entity.objects.ThornTrap;
import com.jlogicsoftware.kimeria.entity.player.Player;

import java.util.List;

/**
 * What a trap that acts is heard and seen doing, hit or miss (D93, #977); {@link Spawner} ties the traps' callbacks to it. A trap that runs on a clock or acts far
 * from the hero is {@link #heard} only on the screen; one his own step sets off right there always sounds ({@link #play}). Traps that do the same in one frame, a comb of
 * lance roots, are heard as one through {@link FrameSounds}: copies of one sound that start together do not tell more, they only add up and are much louder than all else (#1099).
 */
public final class TrapCues implements DeadfallTrap.Listener, RollingTrunk.Listener, BrambleChase.Listener, Crystal.Listener, DripStalactite.Listener, RisingWater.Listener {
    private static final String STONE_IMPACT_SOUND = "stone_impact", BRANCH_IMPACT_SOUND = "branch_impact";
    private static final String DEADFALL_CREAK_SOUND = "deadfall_creak", DEADFALL_KNOCK_SOUND = "deadfall_knock";
    /** The rolling trunk's rumble while it rolls and its crack at the break (#951, D221); its creak is the deadfall's and its stake's snap the platform's. */
    private static final String TRUNK_RUMBLE_SOUND = "trunk_rumble", TRUNK_BREAK_SOUND = "trunk_break";
    /** The bramble's warning rustle and its grow lash (#364, D89). */
    static final String BRAMBLE_RUSTLE_SOUND = "bramble_rustle", BRAMBLE_LASH_SOUND = "bramble_lash";
    /** Both honey fungi's burst (#445, D63: it must not tell which one kills). */
    static final String SPORE_PUFF_SOUND = "spore_puff";
    /** The puffball's release (#558): its own, harsher sound; it is no look-alike of the honey fungi. */
    static final String PUFFBALL_BURST_SOUND = "puffball_burst";
    /** The thorn root's and tuft's spring (#446): one sound for the family. */
    private static final String THORN_SPRING_SOUND = "thorn_spring";
    /** The falling platform, rotten log and rotten branch give way (#444): one crack, all are wood. */
    private static final String PLATFORM_CRACK_SOUND = "platform_crack";
    /** A piece of the Swamp's crust begins to crack under him, and it breaks (#1267): peat and water, no wood. */
    private static final String CRUST_CRACK_SOUND = "crust_crack", CRUST_BREAK_SOUND = "crust_break";
    /** The breaks behind a runner come every 0.12 s: one is heard at most this often (s), so they make no rattle. */
    private static final float CRUST_BREAK_GAP = .3f;
    /** His feet lie at most this far (px) from the top of the piece he stands on. */
    private static final float CRUST_FEET_REACH = 2;
    /** Where the break shows in the platform's frame: this share of its height under its top edge. */
    private static final float PLATFORM_CRACK_DEPTH = .4f, CRUST_BREAK_DEPTH = .2f;
    /** The hanging hive's sounds (#365): the warning buzz, the stinger patter of a release, the knock-down. */
    static final String HIVE_BUZZ_SOUND = "hive_buzz", STINGER_RAIN_SOUND = "stinger_rain", HIVE_FALL_SOUND = "hive_fall";
    /** The ember fissure's sounds (#366): the warning rumble and the jet's roar. */
    static final String FISSURE_RUMBLE_SOUND = "fissure_rumble", EMBER_JET_SOUND = "ember_jet";
    /** The lance root's sounds (#562, D129): the warning creak and the thrust. */
    static final String ROOT_CREAK_SOUND = "root_creak", ROOT_THRUST_SOUND = "root_thrust";
    /** The leg-hold's sounds (#561, D128): the warning rattle and the snap. */
    static final String LEGHOLD_RATTLE_SOUND = "leghold_rattle", LEGHOLD_SNAP_SOUND = "leghold_snap";
    /** The snare's sounds (#956, D251): the tree whipping up, the cord fraying in its last half second, the cord parting. */
    static final String SNARE_WHIP_SOUND = "snare_whip", SNARE_FRAY_SOUND = "snare_fray", SNARE_CUT_SOUND = "snare_cut";
    /** The bramble chase's sounds (#957, D252): the warning's rustle (and the assist's), its creep as it comes, the lash that takes the hero. */
    private static final String CHASE_RUSTLE_SOUND = "chase_rustle", CHASE_RUSTLE_LONG_SOUND = "chase_rustle_long", CHASE_CREEP_SOUND = "chase_creep", CHASE_LASH_SOUND = "chase_lash";

    /** The crystal's sounds (#1165, D311): its light rising (and the assist's), the chime as it first sees him, its shot, the splinter or the crystal breaking. */
    private static final String CRYSTAL_HUM_SOUND = "crystal_hum", CRYSTAL_HUM_LONG_SOUND = "crystal_hum_long", CRYSTAL_CHIME_SOUND = "crystal_chime",
        CRYSTAL_SHOT_SOUND = "crystal_shot", CRYSTAL_BURST_SOUND = "crystal_burst";
    /** The dripping stalactite's sounds (#1166, D313): the bead swelling (and the assist's), the trickle along the groove, the hissing splash. */
    private static final String DRIP_SWELL_SOUND = "drip_swell", DRIP_SWELL_LONG_SOUND = "drip_swell_long", DRIP_RUN_SOUND = "drip_run", DRIP_SPLASH_SOUND = "drip_splash";

    /** The rising water of a lodge (D355) : the plug bursts, and it gurgles before every later rise. */
    private static final String FLOOD_BURST_SOUND = "flood_burst", FLOOD_GURGLE_SOUND = "flood_gurgle";
    private static final float PLUG_REACH = 24;
    private static final int PLUG_DROPS = 7, BOUGH_DROPS = 7;

    private final GameContext game;
    private final RoomFx fx;
    /** The room's scenery vines, which sway when a stone lands near. */
    private final List<HangingVine> vines;
    private final Rectangle trunkScratch = new Rectangle();
    /** The pieces of crust that were heard to crack and to break last. */
    private FallingPlatform cracking, broken;
    private final Rectangle crustScratch = new Rectangle();

    public TrapCues(GameContext game, RoomFx fx, List<HangingVine> vines) {
        this.game = game;
        this.fx = fx;
        this.vines = vines;
    }

    /** Another room, or the same one again: its crust is whole. */
    void roomBegins() { cracking = broken = null; }

    /** Plays {@code sound}, but not a second time in one frame ({@link FrameSounds}). */
    void play(String sound) { fx.sounds.play(game, sound); }

    /** Plays {@code sound} only while {@code extent}, all that the trap's picture and its reach can cover, is in the camera's view (D93). */
    void heard(Rectangle extent, String sound) { if (fx.inCameraView(extent)) play(sound); }

    /** The thorns turn lethal (#446); the root also throws a few specks from its mound. */
    public void thornSprung(ThornTrap thorn) {
        play(THORN_SPRING_SOUND);
        if (thorn.kind() == ThornTrap.Kind.ROOT)
            fx.environment.thornSpecks(thorn.position.x + thorn.size.x / 2f, thorn.position.y + thorn.size.y);
    }

    /** A stump or a root goes off (D47): its sound, then the jolt for a {@code hero} it did not kill (#448). */
    void explosiveBlast(Player hero) {
        play("explosion");
        fx.shakeAfterBlast(hero, ScreenShake.BLAST_AMPLITUDE_PX, ScreenShake.BLAST_SECONDS);
    }

    /** The crystal's light begins to climb (heard by a hero within its hearing, as the owl's lids). */
    public void crystalLighting(boolean longWarning) { play(longWarning ? CRYSTAL_HUM_LONG_SOUND : CRYSTAL_HUM_SOUND); }

    public void crystalNoticed() { play(CRYSTAL_CHIME_SOUND); }

    public void crystalShot() { play(CRYSTAL_SHOT_SOUND); }

    public void crystalBurst() { play(CRYSTAL_BURST_SOUND); }

    /**
     * He treads on a piece of crust and it will break (D7). A runner treads on eight a second, so while one piece is cracking the next are silent: each crack is heard
     * by itself, and none breaks without one having sounded at most a warning's length before he trod on it.
     */
    public void crustCracked(FallingPlatform piece) {
        if (cracking != null && !cracking.hasDropped()) return;
        cracking = piece;
        play(CRUST_CRACK_SOUND);
    }

    /** A piece of crust breaks: crumbs always, and its sound unless another was heard just before; one under his feet is always heard, for it may drop him. */
    public void crustGaveWay(FallingPlatform piece, Player hero) {
        fx.environment.crumbs(piece.getX() + piece.getWidth() / 2f, piece.getY() + piece.getHeight() * CRUST_BREAK_DEPTH, piece.getY() + piece.getHeight());
        if (broken != null && broken.secondsDropped() < CRUST_BREAK_GAP && !carried(piece, hero)) return;
        broken = piece;
        play(CRUST_BREAK_SOUND);
    }

    private boolean carried(FallingPlatform piece, Player hero) {
        Rectangle body = hero.hitboxBoundsInto(crustScratch);
        return body.x < piece.getX() + piece.getWidth() && body.x + body.width > piece.getX()
            && Math.abs(body.y + body.height - piece.getY()) <= CRUST_FEET_REACH;
    }

    /** A falling platform starts to drop (#444): the crack and splinters from the break. */
    public void platformGaveWay(FallingPlatform platform) {
        play(PLATFORM_CRACK_SOUND);
        fx.environment.splinters(platform.getX() + platform.getWidth() / 2f, platform.getY() + platform.getHeight() * PLATFORM_CRACK_DEPTH,
            platform.getY() + platform.getHeight(), platform.skin() == FallingPlatform.Skin.BRANCH);
    }

    /** A falling stone lands at {@code x}: the ground shakes, dust and chips fly, and the vines within reach sway unless the Screen shake option is off. */
    void stoneLanded(float x, float floor, float width) {
        if (fx.environment.shake().enabled()) for (int i = 0; i < vines.size(); i++) vines.get(i).shake(x, HangingVine.STONE_STRENGTH);
        fx.environment.stoneImpact(x, floor, width);
        fx.environment.shake().start(ScreenShake.STONE_AMPLITUDE_PX, ScreenShake.STONE_SECONDS);
        play(STONE_IMPACT_SOUND);
    }

    /** A falling branch lands at {@code x}: lighter than the stone (D155), with no shake and no swaying vines. */
    void branchLanded(float x, float floor, float width) {
        fx.environment.branchImpact(x, floor, width);
        play(BRANCH_IMPACT_SOUND);
    }

    /** A rotten bough gives way (D348): the crack of its warning. It lands as {@link #branchLanded}: both are wood. */
    void boughCracked() { play(PLATFORM_CRACK_SOUND); }

    /** A rotten bough falls on ground the water has taken: it goes under at ({@code x}, {@code surface}) with a splash and is gone. */
    void branchSank(float x, float surface) {
        fx.environment.waterDrops(x, surface, BOUGH_DROPS);
        play(MireCues.STEP_SOUND);
    }

    @Override public void plugBurst(float x, float y) {
        fx.environment.splinters(x, y, y + PLUG_REACH, true);
        fx.environment.waterDrops(x, y, PLUG_DROPS);
        play(FLOOD_BURST_SOUND);
    }
    @Override public void waterStirs() { play(FLOOD_GURGLE_SOUND); }
    @Override public void bubble(float x, float surface) { fx.environment.waterBubble(x, surface); }

    @Override public void tripped(DeadfallTrap trap) { play(DEADFALL_CREAK_SOUND); }
    @Override public void caught(DeadfallTrap trap) {
        fx.environment.barkChips(trap.snagX(), trap.snagY());
        play(DEADFALL_KNOCK_SOUND);
    }

    @Override public void warned(RollingTrunk trunk) { heard(trunk.extentInto(trunkScratch), DEADFALL_CREAK_SOUND); }
    @Override public void released(RollingTrunk trunk) { heard(trunk.extentInto(trunkScratch), PLATFORM_CRACK_SOUND); }
    @Override public void rumbled(RollingTrunk trunk) { heard(trunk.extentInto(trunkScratch), TRUNK_RUMBLE_SOUND); }
    @Override public void broke(RollingTrunk trunk) {
        if (!fx.inCameraView(trunk.extentInto(trunkScratch))) return; // off the screen it does not shake the picture either
        fx.environment.shake().start(ScreenShake.TRUNK_AMPLITUDE_PX, ScreenShake.TRUNK_SECONDS);
        play(TRUNK_BREAK_SOUND);
    }

    @Override public void warned(boolean assisted) { play(assisted ? CHASE_RUSTLE_LONG_SOUND : CHASE_RUSTLE_SOUND); }
    @Override public void crept(float volume) { if (game.playSounds()) game.playSound(CHASE_CREEP_SOUND, volume); }
    @Override public void lashed() { play(CHASE_LASH_SOUND); }

    @Override public void swelling(boolean assisted) { play(assisted ? DRIP_SWELL_LONG_SOUND : DRIP_SWELL_SOUND); }
    @Override public void running() { play(DRIP_RUN_SOUND); }
    @Override public void splashed(float x, float y) {
        fx.drip.splash(x, y);
        play(DRIP_SPLASH_SOUND);
    }
    @Override public void cut(float x, float y, boolean fire) {
        if (fire) fx.drip.steam(x, y);
        else fx.drip.cut(x, y);
        play(DRIP_SPLASH_SOUND);
    }
}
