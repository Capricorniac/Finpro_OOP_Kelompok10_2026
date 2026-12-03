package com.shatteringrealm.game.entities.enemies;

import com.badlogic.gdx.graphics.Color;

/**
 * Six unique Land Battleship enemy archetypes (5 bullet-hell ranged/rushers + 1 melee bruiser).
 */
public enum EnemyType {
    DECK_TROOPER(
        "Deck Trooper", 55, 16f, 28f, 48f, 230f, 1.9f,
        new Color(0.28f, 0.52f, 0.85f, 1f)
    ),
    SENTRY_DRONE(
        "Sentry Drone", 45, 18f, 16f, 42f, 270f, 2.5f,
        new Color(0.75f, 0.40f, 0.92f, 1f)
    ),
    BOMBARDIER_MECH(
        "Bombardier Mech", 95, 24f, 34f, 28f, 260f, 2.7f,
        new Color(0.85f, 0.48f, 0.18f, 1f)
    ),
    RAIL_SNIPER(
        "Rail-Sniper", 50, 15f, 28f, 34f, 310f, 3.1f,
        new Color(0.90f, 0.22f, 0.35f, 1f)
    ),
    KAMIKAZE_BOT(
        "Kamikaze Repair Bot", 30, 16f, 16f, 118f, 220f, 1.5f,
        new Color(0.95f, 0.72f, 0.18f, 1f)
    ),
    BOARDING_BRUISER(
        "Boarding Bruiser", 85, 20f, 30f, 78f, 220f, 1.3f,
        new Color(0.72f, 0.22f, 0.24f, 1f)
    );

    private final String displayName;
    private final int maxHp;
    private final float width;
    private final float height;
    private final float moveSpeed;
    private final float aggroRange;
    private final float attackCooldown;
    private final Color bodyColor;

    EnemyType(String displayName, int maxHp, float width, float height,
              float moveSpeed, float aggroRange, float attackCooldown, Color bodyColor) {
        this.displayName = displayName;
        this.maxHp = maxHp;
        this.width = width;
        this.height = height;
        this.moveSpeed = moveSpeed;
        this.aggroRange = aggroRange;
        this.attackCooldown = attackCooldown;
        this.bodyColor = bodyColor;
    }

    public String getDisplayName() { return displayName; }
    public int getMaxHp() { return maxHp; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public float getMoveSpeed() { return moveSpeed; }
    public float getAggroRange() { return aggroRange; }
    public float getAttackCooldown() { return attackCooldown; }
    public Color getBodyColor() { return bodyColor; }
}
