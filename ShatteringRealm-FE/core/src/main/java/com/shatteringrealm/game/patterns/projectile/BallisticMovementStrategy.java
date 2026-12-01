package com.shatteringrealm.game.patterns.projectile;

import com.shatteringrealm.game.entities.projectiles.Projectile;

// gravity arc movement
public class BallisticMovementStrategy implements ProjectileMovementStrategy {
    private final float maxFallSpeed;

    public BallisticMovementStrategy() {
        this(600f);
    }

    public BallisticMovementStrategy(float maxFallSpeed) {
        this.maxFallSpeed = Math.max(50f, maxFallSpeed);
    }

    @Override
    public void move(Projectile projectile, float delta) {
        if (projectile == null) return;

        float vx = projectile.getVx();
        float vy = projectile.getVy();

        // tangential acceleration
        float accel = projectile.getAcceleration();
        if (accel != 0f) {
            float currentSpeed = (float) Math.hypot(vx, vy);
            if (currentSpeed > 0.001f) {
                float nextSpeed = Math.max(0f, currentSpeed + accel * delta);
                float scale = nextSpeed / currentSpeed;
                vx *= scale;
                vy *= scale;
            }
        }

        // gravity
        vy -= projectile.getGravity() * delta;
        if (vy < -maxFallSpeed) {
            vy = -maxFallSpeed;
        }

        projectile.setVelocity(vx, vy);
        projectile.setSpeed((float) Math.hypot(vx, vy));
        if (Math.abs(vx) > 0.01f || Math.abs(vy) > 0.01f) {
            projectile.setAngle((float) Math.toDegrees(Math.atan2(vy, vx)));
        }

        projectile.setX(projectile.getX() + vx * delta);
        projectile.setY(projectile.getY() + vy * delta);
    }
}
