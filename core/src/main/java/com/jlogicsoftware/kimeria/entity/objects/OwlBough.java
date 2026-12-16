package com.jlogicsoftware.kimeria.entity.objects;

import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.SpriteSheets;

/**
 * The bough an owl sits on (#955, D250, D122): scenery the {@code Level} adds beside each {@code Owl}, so that it stays when the bird is
 * killed or its body crumbles. Not solid and never read by gameplay. Its root lies over the bark of a {@code Decor} trunk on the side the
 * owl's {@code trunk} property names; {@code tools/check_tiled_links.py} ({@code check_branch_roots}) checks it. World Y grows downward:
 * the bough's top row lies {@link #RISE} px above the bird's feet line, so the talons stand on it.
 */
public final class OwlBough extends PerchBough {
    /** @param birdX the bird frame's left edge; @param birdFeetY the bird frame's bottom, its floor line. */
    public OwlBough(Assets assets, float birdX, float birdFeetY, float birdWidth, boolean trunkLeft) {
        super(SpriteSheets.TRAP_OWL_BOUGH.frame(assets), birdX, birdFeetY, birdWidth, trunkLeft);
    }
}
