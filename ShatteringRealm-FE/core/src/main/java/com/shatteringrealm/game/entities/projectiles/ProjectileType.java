package com.shatteringrealm.game.entities.projectiles;

import com.badlogic.gdx.graphics.Color;

// projectile presets
public enum ProjectileType {
    ARROW(
        14f, 4f,
        18, 320f, 340f, 0f,
        0, true, 1, 3.0f,
        WallBehavior.STICK, ProjectileEffect.NONE,
        new Color(0.90f, 0.78f, 0.55f, 1f), "projectile_arrow"
    ),
    BULLET(
        6f, 6f,
        12, 420f, 0f, 0f,
        0, true, 1, 2.5f,
        WallBehavior.DESTROY, ProjectileEffect.NONE,
        new Color(1.0f, 0.85f, 0.25f, 1f), "projectile_bullet"
    ),
    MAGIC_PARTICLE(
        8f, 8f,
        15, 180f, 0f, 70f,
        0, true, 1, 4.0f,
        WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE,
        new Color(0.75f, 0.40f, 1.0f, 1f), "projectile_magic"
    ),
    SHOCKWAVE(
        14f, 20f,
        24, 230f, 0f, -40f,
        -1, false, 2, 1.4f,
        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK,
        new Color(0.30f, 0.90f, 1.0f, 1f), "projectile_shockwave"
    );

    private final float width;
    private final float height;
    private final int damage;
    private final float speed;
    private final float gravity;
    private final float acceleration;
    private final int pierceCount; // 0 = no pierce, >0 = N extra hits, -1 = infinite pierce
    private final boolean parryable;
    private final int hp;
    private final float lifetime;
    private final WallBehavior wallBehavior;
    private final ProjectileEffect effect;
    private final Color color;
    private final String spriteKey;

    ProjectileType(float width, float height,
                   int damage, float speed, float gravity, float acceleration,
                   int pierceCount, boolean parryable, int hp, float lifetime,
                   WallBehavior wallBehavior, ProjectileEffect effect,
                   Color color, String spriteKey) {
        this.width = width;
        this.height = height;
        this.damage = damage;
        this.speed = speed;
        this.gravity = gravity;
        this.acceleration = acceleration;
        this.pierceCount = pierceCount;
        this.parryable = parryable;
        this.hp = hp;
        this.lifetime = lifetime;
        this.wallBehavior = wallBehavior;
        this.effect = effect;
        this.color = color;
        this.spriteKey = spriteKey;
    }

    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getDamage() { return damage; }
    public float getSpeed() { return speed; }
    public float getGravity() { return gravity; }
    public float getAcceleration() { return acceleration; }
    public int getPierceCount() { return pierceCount; }
    public boolean isParryable() { return parryable; }
    public int getHp() { return hp; }
    public float getLifetime() { return lifetime; }
    public WallBehavior getWallBehavior() { return wallBehavior; }
    public ProjectileEffect getEffect() { return effect; }
    public Color getColor() { return color; }
    public String getSpriteKey() { return spriteKey; }
}
