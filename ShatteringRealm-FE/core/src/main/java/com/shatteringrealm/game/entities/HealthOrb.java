package com.shatteringrealm.game.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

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

    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null) return;
        sr.setColor(new Color(0.20f, 0.90f, 0.45f, 1f));
        sr.rect(x, y, SIZE, SIZE);
        sr.setColor(Color.WHITE);
        sr.rect(x + 3f, y + 3f, SIZE - 6f, SIZE - 6f);
    }
}
