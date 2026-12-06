package com.shatteringrealm.game.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.managers.AssetsManager;

/**
 * Collectible emerald health orb dropped by destructible Ordnance Crates.
 */
public class HealthOrb {

    public static final float SIZE = 10f;

    private final float x;
    private final float baseY;
    private float y;
    private final int healAmount;
    private float timer = 0f;
    private boolean active = true;
    private final Rectangle bounds = new Rectangle();

    public HealthOrb(float x, float y, int healAmount) {
        this.x = x;
        this.baseY = y;
        this.y = y;
        this.healAmount = healAmount;
    }

    public void update(float dt) {
        if (!active) return;
        timer += dt;
        y = baseY + (float) Math.sin(timer * 5f) * 2.5f;
    }

    public Rectangle getBounds() {
        bounds.set(x, y, SIZE, SIZE);
        return bounds;
    }

    public boolean isActive() { return active; }
    public int getHealAmount() { return healAmount; }
    public float getCenterX() { return x + SIZE / 2f; }
    public float getCenterY() { return y + SIZE / 2f; }

    public void collect() {
        active = false;
    }

    public boolean hasSprite() {
        return AssetsManager.getInstance().getStripFrames(AssetsManager.TEX_HEALTH_ORB, 4) != null;
    }

    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion[] frames = AssetsManager.getInstance().getStripFrames(AssetsManager.TEX_HEALTH_ORB, 4);
        if (frames == null || frames.length == 0) return;

        int idx = ((int) (timer * 8f)) % frames.length;
        float drawSize = 14f;
        float drawX = x + (SIZE - drawSize) * 0.5f;
        float drawY = y + (SIZE - drawSize) * 0.5f;
        batch.draw(frames[idx], drawX, drawY, drawSize, drawSize);
    }

    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;
        sr.setColor(new Color(0.20f, 0.90f, 0.45f, 1f));
        sr.rect(x, y, SIZE, SIZE);
        sr.setColor(Color.WHITE);
        sr.rect(x + 3f, y + 3f, SIZE - 6f, SIZE - 6f);
    }
}
