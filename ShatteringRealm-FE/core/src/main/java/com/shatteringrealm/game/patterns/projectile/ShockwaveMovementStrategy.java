package com.shatteringrealm.game.patterns.projectile;

import com.shatteringrealm.game.entities.projectiles.Projectile;

// shockwave movement
public class ShockwaveMovementStrategy implements ProjectileMovementStrategy {
    private final float growthRateW;
    private final float growthRateH;
    private final float maxWidth;
    private final float maxHeight;
    private final float minSpeed;

    public ShockwaveMovementStrategy() {
        this(8f, 18f, 32f, 44f, 60f);
    }

    public ShockwaveMovementStrategy(float growthRateW, float growthRateH,
                                     float maxWidth, float maxHeight, float minSpeed) {
        this.growthRateW = growthRateW;
        this.growthRateH = growthRateH;
        this.maxWidth = maxWidth;
        this.maxHeight = maxHeight;
        this.minSpeed = Math.max(0f, minSpeed);
    }

    @Override
    public void move(Projectile projectile, float delta) {
        if (projectile == null) return;

        float speed = Math.max(minSpeed, projectile.getSpeed() + projectile.getAcceleration() * delta);
        projectile.setSpeed(speed);

        float rad = (float) Math.toRadians(projectile.getAngle());
        float vx = (float) Math.cos(rad) * speed;
        float vy = (float) Math.sin(rad) * speed;
        projectile.setVelocity(vx, vy);

        projectile.setX(projectile.getX() + vx * delta);
        projectile.setY(projectile.getY() + vy * delta);

        // expand wave size
        if (growthRateW > 0f && projectile.getWidth() < maxWidth) {
            projectile.setWidth(Math.min(maxWidth, projectile.getWidth() + growthRateW * delta));
        }
        if (growthRateH > 0f && projectile.getHeight() < maxHeight) {
            projectile.setHeight(Math.min(maxHeight, projectile.getHeight() + growthRateH * delta));
        }
    }
}
