package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;

// immutable sprite and stat configuration for falling strike hazards
public class FallingStrikeSpec {
    private final EntitySprite sprite;
    private final float blastRadius;
    private final int damage;
    private final float telegraphDuration;
    private final float startY;
    private final float fallSpeed;
    private final float projectileWidth;
    private final float projectileHeight;
    private final Color color;

    public FallingStrikeSpec(EntitySprite sprite, float blastRadius, int damage,
                             float telegraphDuration, float startY, float fallSpeed,
                             float projectileWidth, float projectileHeight, Color color) {
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.blastRadius = Math.max(4f, blastRadius);
        this.damage = Math.max(1, damage);
        this.telegraphDuration = Math.max(0.1f, telegraphDuration);
        this.startY = startY;
        this.fallSpeed = Math.max(40f, fallSpeed);
        this.projectileWidth = Math.max(2f, projectileWidth);
        this.projectileHeight = Math.max(2f, projectileHeight);
        this.color = (color != null) ? color : Color.ORANGE;
    }

    public static FallingStrikeSpec defaultStrike(EntitySprite sprite) {
        return new FallingStrikeSpec(sprite, 38f, 22, 1.25f, 810f, 680f, 10f, 18f, Color.ORANGE);
    }

    public FallingStrikeSpec withSprite(EntitySprite sprite) {
        return new FallingStrikeSpec(sprite, blastRadius, damage, telegraphDuration, startY, fallSpeed,
            projectileWidth, projectileHeight, color);
    }

    public FallingStrikeSpec withSpriteKey(String spriteKey) {
        return withSprite(EntitySprite.ofKey(spriteKey));
    }

    public FallingStrikeSpec withBlastRadius(float blastRadius) {
        return new FallingStrikeSpec(sprite, blastRadius, damage, telegraphDuration, startY, fallSpeed,
            projectileWidth, projectileHeight, color);
    }

    public FallingStrikeSpec withDamage(int damage) {
        return new FallingStrikeSpec(sprite, blastRadius, damage, telegraphDuration, startY, fallSpeed,
            projectileWidth, projectileHeight, color);
    }

    public FallingStrikeSpec withTiming(float telegraphDuration, float fallSpeed, float startY) {
        return new FallingStrikeSpec(sprite, blastRadius, damage, telegraphDuration, startY, fallSpeed,
            projectileWidth, projectileHeight, color);
    }

    public FallingStrikeSpec withSize(float width, float height) {
        return new FallingStrikeSpec(sprite, blastRadius, damage, telegraphDuration, startY, fallSpeed,
            width, height, color);
    }

    public FallingStrikeSpec withColor(Color color) {
        return new FallingStrikeSpec(sprite, blastRadius, damage, telegraphDuration, startY, fallSpeed,
            projectileWidth, projectileHeight, color);
    }

    public EntitySprite getSprite() { return sprite; }
    public float getBlastRadius() { return blastRadius; }
    public int getDamage() { return damage; }
    public float getTelegraphDuration() { return telegraphDuration; }
    public float getStartY() { return startY; }
    public float getFallSpeed() { return fallSpeed; }
    public float getProjectileWidth() { return projectileWidth; }
    public float getProjectileHeight() { return projectileHeight; }
    public Color getColor() { return color; }
}
