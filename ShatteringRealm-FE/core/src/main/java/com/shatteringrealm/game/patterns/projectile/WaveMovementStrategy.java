package com.shatteringrealm.game.patterns.projectile;

import com.shatteringrealm.game.entities.projectiles.Projectile;

// wave movement
public class WaveMovementStrategy implements ProjectileMovementStrategy {
    private final float amplitudeSpeed; // perpendicular oscillation speed
    private final float frequencyHz;
    private final float maxSpeed;

    public WaveMovementStrategy() {
        this(85f, 3.5f, 500f);
    }

    public WaveMovementStrategy(float amplitudeSpeed, float frequencyHz, float maxSpeed) {
        this.amplitudeSpeed = amplitudeSpeed;
        this.frequencyHz = frequencyHz;
        this.maxSpeed = maxSpeed;
    }

    @Override
    public void move(Projectile projectile, float delta) {
        if (projectile == null) return;

        float speed = Math.max(0f, Math.min(maxSpeed, projectile.getSpeed() + projectile.getAcceleration() * delta));
        projectile.setSpeed(speed);

        float rad = (float) Math.toRadians(projectile.getAngle());
        float fwdX = (float) Math.cos(rad);
        float fwdY = (float) Math.sin(rad);

        // perpendicular axis
        float perpX = -fwdY;
        float perpY = fwdX;

        float waveVel = (float) Math.cos(projectile.getStateTime() * frequencyHz * Math.PI * 2.0) * amplitudeSpeed;
        float vx = fwdX * speed + perpX * waveVel;
        float vy = fwdY * speed + perpY * waveVel;
        projectile.setVelocity(vx, vy);

        projectile.setX(projectile.getX() + vx * delta);
        projectile.setY(projectile.getY() + vy * delta);
    }
}
