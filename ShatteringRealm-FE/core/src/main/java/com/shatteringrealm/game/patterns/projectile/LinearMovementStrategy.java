package com.shatteringrealm.game.patterns.projectile;

import com.shatteringrealm.game.entities.projectiles.Projectile;

// linear movement
public class LinearMovementStrategy implements ProjectileMovementStrategy {
    private final float minSpeed;
    private final float maxSpeed;

    public LinearMovementStrategy() {
        this(0f, 1200f);
    }

    public LinearMovementStrategy(float minSpeed, float maxSpeed) {
        this.minSpeed = Math.max(0f, minSpeed);
        this.maxSpeed = Math.max(this.minSpeed, maxSpeed);
    }

    @Override
    public void move(Projectile projectile, float delta) {
        if (projectile == null) return;

        float speed = projectile.getSpeed() + projectile.getAcceleration() * delta;
        speed = Math.max(minSpeed, Math.min(maxSpeed, speed));
        projectile.setSpeed(speed);

        float rad = (float) Math.toRadians(projectile.getAngle());
        float vx = (float) Math.cos(rad) * speed;
        float vy = (float) Math.sin(rad) * speed;
        projectile.setVelocity(vx, vy);

        projectile.setX(projectile.getX() + vx * delta);
        projectile.setY(projectile.getY() + vy * delta);
    }
}
