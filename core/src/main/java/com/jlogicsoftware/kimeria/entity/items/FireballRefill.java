package com.jlogicsoftware.kimeria.entity.items;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.jlogicsoftware.kimeria.Assets;
import com.jlogicsoftware.kimeria.GameContext;
import com.jlogicsoftware.kimeria.RangedStock;
import com.jlogicsoftware.kimeria.SpriteSheets;
import com.jlogicsoftware.kimeria.entity.Entity;

/** An authored, room-owned single charge; a full inventory leaves it available. */
public final class FireballRefill extends Entity {
    private final GameContext game;
    private final RangedStock stock;
    private final Runnable onTaken;
    private final TextureRegion sprite;

    public FireballRefill(Assets assets, GameContext game, RangedStock stock, Runnable onTaken, float x, float y) {
        super(x, y, SpriteSheets.FIREBALL.width(), SpriteSheets.FIREBALL.height());
        this.game = game;
        this.stock = stock;
        this.onTaken = onTaken;
        sprite = SpriteSheets.FIREBALL.frame(assets);
    }

    public boolean inventoryFull() { return stock.isFull(); }

    public void collideWithPlayer() {
        if (isRemoved() || !stock.refill()) return;
        onTaken.run();
        if (game.playSounds()) game.playSound("collect");
        removeFromParent();
    }

    @Override public void update(float dt) { }

    @Override public void render(Batch batch) {
        batch.draw(sprite, getX(), getY(), size.x, size.y);
    }
}
