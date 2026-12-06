package com.shatteringrealm.game.entities.enemies;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;

// reusable enemy archetypes with default stats
public enum EnemyType {
    SPREAD_SHOOTER(
        "Spread Shooter", 55, 16f, 28f, 48f, 230f, 1.9f, 14,
        new Color(0.28f, 0.52f, 0.85f, 1f)
    ),
    RING_DRONE(
        "Ring Drone", 45, 18f, 16f, 42f, 270f, 2.5f, 12,
        new Color(0.75f, 0.40f, 0.92f, 1f)
    ),
    HEAVY_BOMBARDIER(
        "Heavy Bombardier", 95, 24f, 34f, 28f, 260f, 2.7f, 18,
        new Color(0.85f, 0.48f, 0.18f, 1f)
    ),
    SNIPER(
        "Sniper", 50, 15f, 28f, 34f, 310f, 3.1f, 26,
        new Color(0.90f, 0.22f, 0.35f, 1f)
    ),
    KAMIKAZE_RUSHER(
        "Kamikaze Rusher", 30, 16f, 16f, 118f, 220f, 1.5f, 15,
        new Color(0.95f, 0.72f, 0.18f, 1f)
    ),
    MELEE_BRUISER(
        "Melee Bruiser", 85, 20f, 30f, 78f, 220f, 1.3f, 22,
        new Color(0.72f, 0.22f, 0.24f, 1f)
    );

    private final String displayName;
    private final int maxHp;
    private final float width;
    private final float height;
    private final float moveSpeed;
    private final float aggroRange;
    private final float attackCooldown;
    private final int baseDamage;
    private final Color bodyColor;

    EnemyType(String displayName, int maxHp, float width, float height,
              float moveSpeed, float aggroRange, float attackCooldown,
              int baseDamage, Color bodyColor) {
        this.displayName = displayName;
        this.maxHp = maxHp;
        this.width = width;
        this.height = height;
        this.moveSpeed = moveSpeed;
        this.aggroRange = aggroRange;
        this.attackCooldown = attackCooldown;
        this.baseDamage = baseDamage;
        this.bodyColor = bodyColor;
    }

    public EnemySpec toSpec() {
        return toSpec(EntitySprite.none());
    }

    public EnemySpec toSpec(EntitySprite sprite) {
        return new EnemySpec(
            this, sprite, displayName, maxHp, width, height,
            moveSpeed, aggroRange, attackCooldown, baseDamage, 1.0f, bodyColor
        );
    }

    public String getDisplayName() { return displayName; }
    public int getMaxHp() { return maxHp; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public float getMoveSpeed() { return moveSpeed; }
    public float getAggroRange() { return aggroRange; }
    public float getAttackCooldown() { return attackCooldown; }
    public int getBaseDamage() { return baseDamage; }
    public Color getBodyColor() { return bodyColor; }
}
