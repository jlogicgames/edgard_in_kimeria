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
        /** A floor trap the chain itself jumps is no threat ({@link JumpChains}). */
        BESIDE_ANOTHER_THING,
        /** Every trap and threat near the chain counts, a jumped one too ({@link RouteJumps#longestChain}). */
        BESIDE_ANY_THREAT
    }

    /** Walls are not ground; the Owl, the ThornVine and the Snare are not listed. */
    public static final JumpRules FOREST_3 = new JumpRules(
        Set.of("ThornRoot", "ThornTuft", "LegHold", "LanceRoot", "Puffball", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus"),
        Set.of("Magpie", "Snail", "Wolf", "Spider", "Bat", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Hedgehog", "RedMob", "YellowMob", "FallingStone", "HangingHive", "Bramble", "RollingTrunk"),
        "Wall", Chain.BESIDE_ANOTHER_THING);

    /** Walls are not ground; a jumped trap may be the chain's threat. */
    public static final JumpRules FOREST_2 = new JumpRules(
        Set.of("LegHold", "ThornRoot", "ThornTuft", "LanceRoot", "Deadfall", "ExplosiveRoot", "ExplosiveStump", "FalseHoneyFungus", "Puffball", "Snare"),
        Set.of("Bat", "RedMob", "YellowMob", "Beetle", "FlyingBeetle", "MosquitoSwarm", "Snail", "Spider", "Wolf", "Hedgehog", "Owl", "FallingStone", "ThornVine", "HangingHive", "Magpie"),
        "Wall", Chain.BESIDE_ANY_THREAT);

    /** Walls count as blocks and quicksand does not; four trap types only; a jumped trap may be the chain's threat. */
    public static final JumpRules FOREST_4 = new JumpRules(
        Set.of("ThornRoot", "LanceRoot", "LegHold", "Snare"),
        Set.of("Snail", "Hedgehog", "Beetle", "YellowMob", "RedMob", "MosquitoSwarm", "Bat", "Owl", "FallingStone", "HangingHive",
            "Wolf", "Spider", "ThornVine", "Bramble", "Puffball", "RollingTrunk", "Magpie", "FlyingBeetle"),
        "QuickSand", Chain.BESIDE_ANY_THREAT);

    /** The option of {@code levelName}; a level with no option of its own reads the rule as forest-3 does. */
    public static JumpRules of(String levelName) {
        return switch (levelName) {
            case "forest-2" -> FOREST_2;
            case "forest-4" -> FOREST_4;
            default -> FOREST_3;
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
        int longest = chain == Chain.BESIDE_ANOTHER_THING ? JumpChains.longest(made.jumps(), solids, traps, near) : made.longestChain(solids, traps, near);
        return new int[]{made.required(solids, traps), longest};
    }
}
