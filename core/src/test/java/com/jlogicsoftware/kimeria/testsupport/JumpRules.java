package com.jlogicsoftware.kimeria.testsupport;

import com.badlogic.gdx.math.Rectangle;
import com.jlogicsoftware.kimeria.tiled.TiledObject;
import com.jlogicsoftware.kimeria.world.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The one counter of D271's jumps for the scripted routes of {@link RouteHero}: {required jumps, longest chain beside a threat} of the
 * jumps a {@link RouteJumps} saw, read against the room's own map. The levels' route tests were written apart and do not read the
 * rule in one way; each difference is a named option here, and the numbers on the room cards are counted with their level's option.
 * {@code floorTraps} are the objects a jump over which is required; {@code threats} the lethal objects a chain may stand beside;
 * {@code notGround} the collision type that is no floor or block; {@code chain} which of the two chain readings counts.
 */
public record JumpRules(Set<String> floorTraps, Set<String> threats, String notGround, Chain chain) {
    public enum Chain {
        /** Beside a threat, or a floor trap that the chain does not jump ({@link JumpChains}). */
        BESIDE_THREAT_OR_OTHER_TRAP,
        /** Beside a threat only: no floor trap counts, jumped or not ({@link RouteJumps#longestChain}). */
        BESIDE_THREAT
    }

    /** Walls are not ground; the Owl, the ThornVine and the Snare are not listed. */
    public static final JumpRules FOREST_3 = new JumpRules(
        Set.of("ThornRoot", "ThornTuft", "LegHold", "LanceRoot", "Puffball", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus"),
        Set.of("Magpie", "Snail", "Wolf", "Spider", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Hedgehog", "RedMob", "YellowMob", "FallingStone", "HangingHive", "Bramble", "RollingTrunk"),
        "Wall", Chain.BESIDE_THREAT_OR_OTHER_TRAP);

    /**
     * Walls are not ground; a floor trap is no threat of a chain, but the thorn root is (D310, #1004, the author's choice of 2026-12-18): it is a
     * proximity thorn that kills a hero who is near it when it strikes and must be jumped, so a run of required jumps that stands beside it
     * is a chain beside a lethal object, as one beside a monster is. No other floor trap changes, and the Bramble and the RollingTrunk are not listed.
     */
    public static final JumpRules FOREST_2 = new JumpRules(
        Set.of("LegHold", "ThornRoot", "ThornTuft", "LanceRoot", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus", "Puffball", "Snare"),
        Set.of("Bat", "RedMob", "YellowMob", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Snail", "Spider", "Wolf", "Hedgehog", "Owl", "FallingStone", "ThornVine", "HangingHive", "Magpie", "ThornRoot"),
        "Wall", Chain.BESIDE_THREAT);

    /** Walls count as blocks and quicksand does not; four trap types only; a floor trap is no threat of a chain. */
    public static final JumpRules FOREST_4 = new JumpRules(
        Set.of("ThornRoot", "LanceRoot", "LegHold", "Snare"),
        Set.of("Snail", "Hedgehog", "Beetle", "YellowMob", "RedMob", "MosquitoSwarm", "Bat", "Owl", "FallingStone", "HangingHive",
            "Wolf", "Spider", "ThornVine", "Bramble", "Puffball", "RollingTrunk", "Magpie", "FlyingBeetle"),
        "QuickSand", Chain.BESIDE_THREAT);

    /** Neither mire nor black water is ground, and a hummock is a post in a pit: every hop from one to the next, and out of the mire, is required. */
    public static final JumpRules SWAMP_1 = new JumpRules(Set.of("ThornRoot"), Set.of("RedMob", "YellowMob", "MosquitoSwarm"), "QuickSand", Chain.BESIDE_THREAT);

    /** The option of {@code levelName}; a level without one has to name its own before its jumps are counted. */
    public static JumpRules of(String levelName) {
        return switch (levelName) {
            case "forest-2" -> FOREST_2;
            case "forest-4" -> FOREST_4;
            case "forest-3" -> FOREST_3;
            case "swamp-1" -> SWAMP_1;
            default -> throw new IllegalArgumentException(levelName + " has no JumpRules");
        };
    }

    /** {required jumps, longest chain} that {@code made} holds, in the current room of {@code level}. */
    public int[] count(Level level, RouteJumps made) {
        Rectangle bounds = level.ground.bounds();
        List<Rectangle> solids = new ArrayList<>();
        for (TiledObject c : level.map().layer("Collisions"))
            if (!notGround.equals(c.type) && c.x + c.width > bounds.x && c.x < bounds.x + bounds.width) solids.add(new Rectangle(c.x, c.y, c.width, c.height));
        List<Rectangle> traps = RouteJumps.boxes(level.map().layer("SpawnPoints"), floorTraps, bounds.x, bounds.x + bounds.width);
        List<Rectangle> near = RouteJumps.boxes(level.map().layer("SpawnPoints"), threats, bounds.x, bounds.x + bounds.width);
        int longest = chain == Chain.BESIDE_THREAT_OR_OTHER_TRAP ? JumpChains.longest(made.jumps(), solids, traps, near) : made.longestChain(solids, traps, near);
        return new int[]{made.required(solids, traps), longest};
    }
}
