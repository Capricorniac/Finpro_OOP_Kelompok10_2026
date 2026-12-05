package com.shatteringrealm.game.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Base class for any hittable entity or structure in the world
 * (e.g., training dummies, battleship turrets, command bridge, enemies).
 */
public abstract class CombatTarget extends GameObject {

    public static class HitResult {
        public final boolean hit;
        public final boolean immune;
        public final int damageDealt;
        public final boolean destroyed;

        public HitResult(boolean hit, boolean immune, int damageDealt, boolean destroyed) {
            this.hit = hit;
            this.immune = immune;
            this.damageDealt = damageDealt;
            this.destroyed = destroyed;
        }
    }

    protected String displayName;
    protected boolean infiniteHp = false;
    protected boolean invulnerable = false;

    protected float hitFlashTimer = 0f;
    protected float immuneFlashTimer = 0f;
    protected float shakeTimer = 0f;

    protected CombatTarget(float x, float y, float width, float height, int hp, String displayName) {
        super(x, y, width, height, hp);
        this.displayName = displayName;
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if (hitFlashTimer > 0f) {
            hitFlashTimer = Math.max(0f, hitFlashTimer - delta);
        }
        if (immuneFlashTimer > 0f) {
            immuneFlashTimer = Math.max(0f, immuneFlashTimer - delta);
        }
        if (shakeTimer > 0f) {
            shakeTimer = Math.max(0f, shakeTimer - delta);
        }
    }

    /**
     * Applies an incoming weapon/projectile hit and returns detailed feedback
     * for floating damage text and audio/visual cues.
     */
    public HitResult receiveHit(int damage) {
        if (!active || damage <= 0) {
            return new HitResult(false, false, 0, false);
        }

        if (invulnerable) {
            immuneFlashTimer = 0.16f;
            return new HitResult(true, true, 0, false);
        }

        hitFlashTimer = 0.12f;
        shakeTimer = 0.12f;

        if (infiniteHp) {
            return new HitResult(true, false, damage, false);
        }

        boolean destroyed = takeDamage(damage);
        return new HitResult(true, false, damage, destroyed);
    }

    protected float getShakeOffsetX() {
        if (shakeTimer <= 0f) return 0f;
        return (float) Math.sin(shakeTimer * 90f) * 2.2f;
    }

    public void renderHpBar(ShapeRenderer sr) {
        if (!active || sr == null || infiniteHp) return;

        float barW = Math.max(26f, width);
        float barH = 4f;
        float barX = getCenterX() - barW / 2f;
        float barY = y + height + 6f;

        sr.setColor(0.12f, 0.12f, 0.16f, 1f);
        sr.rect(barX - 1f, barY - 1f, barW + 2f, barH + 2f);

        sr.setColor(0.28f, 0.10f, 0.12f, 1f);
        sr.rect(barX, barY, barW, barH);

        sr.setColor(invulnerable ? Color.CYAN : new Color(0.92f, 0.24f, 0.24f, 1f));
        sr.rect(barX, barY, barW * getHpPercent(), barH);
    }

    public boolean hasSprite() { return false; }
    public void renderSprite(SpriteBatch batch) {}

    public String getDisplayName() { return displayName; }
    public boolean isInfiniteHp() { return infiniteHp; }
    public boolean isInvulnerable() { return invulnerable; }
    public void setInvulnerable(boolean invulnerable) { this.invulnerable = invulnerable; }
}
