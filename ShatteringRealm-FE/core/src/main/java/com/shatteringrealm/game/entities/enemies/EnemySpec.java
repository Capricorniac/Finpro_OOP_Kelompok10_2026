package com.shatteringrealm.game.entities.enemies;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;

// immutable sprite and stat configuration for reusable enemies
public class EnemySpec {
    private final EnemyType archetype;
    private final EntitySprite sprite;
    private final String displayName;
    private final int maxHp;
    private final float width;
    private final float height;
    private final float moveSpeed;
    private final float aggroRange;
    private final float attackCooldown;
    private final int attackDamage;
    private final float projectileSpeedScale;
    private final Color bodyColor;

    public EnemySpec(EnemyType archetype, EntitySprite sprite, String displayName,
                     int maxHp, float width, float height,
                     float moveSpeed, float aggroRange, float attackCooldown,
                     int attackDamage, float projectileSpeedScale, Color bodyColor) {
        this.archetype = (archetype != null) ? archetype : EnemyType.SPREAD_SHOOTER;
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.displayName = (displayName != null) ? displayName : this.archetype.getDisplayName();
        this.maxHp = Math.max(1, maxHp);
        this.width = Math.max(4f, width);
        this.height = Math.max(4f, height);
        this.moveSpeed = Math.max(0f, moveSpeed);
        this.aggroRange = Math.max(0f, aggroRange);
        this.attackCooldown = Math.max(0.05f, attackCooldown);
        this.attackDamage = Math.max(1, attackDamage);
        this.projectileSpeedScale = Math.max(0.1f, projectileSpeedScale);
        this.bodyColor = (bodyColor != null) ? bodyColor : this.archetype.getBodyColor();
    }

    public EnemySpec withSprite(EntitySprite sprite) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withSpriteKey(String spriteKey) {
        return withSprite(EntitySprite.ofKey(spriteKey));
    }

    public EnemySpec withName(String displayName) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withMaxHp(int maxHp) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withSize(float width, float height) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withMoveSpeed(float moveSpeed) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withAggroRange(float aggroRange) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withAttackCooldown(float attackCooldown) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withAttackDamage(int attackDamage) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withProjectileSpeedScale(float projectileSpeedScale) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemySpec withBodyColor(Color bodyColor) {
        return new EnemySpec(archetype, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, attackDamage, projectileSpeedScale, bodyColor);
    }

    public EnemyType getArchetype() { return archetype; }
    public EntitySprite getSprite() { return sprite; }
    public String getDisplayName() { return displayName; }
    public int getMaxHp() { return maxHp; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public float getMoveSpeed() { return moveSpeed; }
    public float getAggroRange() { return aggroRange; }
    public float getAttackCooldown() { return attackCooldown; }
    public int getAttackDamage() { return attackDamage; }
    public float getProjectileSpeedScale() { return projectileSpeedScale; }
    public Color getBodyColor() { return bodyColor; }
}
