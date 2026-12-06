package com.shatteringrealm.game.patterns.projectile;

import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.GameObject;
import com.shatteringrealm.game.entities.projectiles.Projectile;

import java.util.List;

// homing movement
public class HomingMovementStrategy implements ProjectileMovementStrategy {
    private GameObject target;
    private List<? extends GameObject> candidates;
    private final float turnSpeedDeg;
    private final float maxHomingDuration;
    private final float maxSpeed;

    public HomingMovementStrategy(GameObject target, float turnSpeedDeg, float maxHomingDuration, float maxSpeed) {
        this.target = target;
        this.turnSpeedDeg = turnSpeedDeg;
        this.maxHomingDuration = maxHomingDuration;
        this.maxSpeed = maxSpeed;
    }

    public HomingMovementStrategy(List<? extends GameObject> candidates, float turnSpeedDeg, float maxHomingDuration, float maxSpeed) {
        this.candidates = candidates;
        this.turnSpeedDeg = turnSpeedDeg;
        this.maxHomingDuration = maxHomingDuration;
        this.maxSpeed = maxSpeed;
    }

    @Override
    public void move(Projectile projectile, float delta) {
        if (projectile == null) return;

        GameObject activeTarget = resolveTarget(projectile);

        if (activeTarget != null && projectile.getStateTime() <= maxHomingDuration) {
            float desiredAngle = (float) Math.toDegrees(Math.atan2(
                activeTarget.getCenterY() - projectile.getCenterY(),
                activeTarget.getCenterX() - projectile.getCenterX()
            ));
            float diff = (desiredAngle - projectile.getAngle()) % 360f;
            if (diff > 180f) diff -= 360f;
            if (diff < -180f) diff += 360f;

            float maxTurn = turnSpeedDeg * delta;
            projectile.setAngle(projectile.getAngle() + Math.signum(diff) * Math.min(Math.abs(diff), maxTurn));
        }

        float speed = Math.max(0f, Math.min(maxSpeed, projectile.getSpeed() + projectile.getAcceleration() * delta));
        projectile.setSpeed(speed);

        float rad = (float) Math.toRadians(projectile.getAngle());
        float vx = (float) Math.cos(rad) * speed;
        float vy = (float) Math.sin(rad) * speed;
        projectile.setVelocity(vx, vy);

        projectile.setX(projectile.getX() + vx * delta);
        projectile.setY(projectile.getY() + vy * delta);
    }

    private GameObject resolveTarget(Projectile projectile) {
        if (target != null && target.isAlive()) {
            return target;
        }
        if (candidates == null || candidates.isEmpty()) return null;

        GameObject nearestVulnerable = null;
        float minVulnDistSq = Float.MAX_VALUE;
        GameObject nearest = null;
        float minDistSq = Float.MAX_VALUE;
        for (GameObject candidate : candidates) {
            if (candidate == null || !candidate.isAlive() || candidate == projectile.getOwner()) continue;
            float dx = candidate.getCenterX() - projectile.getCenterX();
            float dy = candidate.getCenterY() - projectile.getCenterY();
            float distSq = dx * dx + dy * dy;
            if (candidate instanceof CombatTarget ct && !ct.isInvulnerable()) {
                if (distSq < minVulnDistSq) {
                    minVulnDistSq = distSq;
                    nearestVulnerable = candidate;
                }
            }
            if (distSq < minDistSq) {
                minDistSq = distSq;
                nearest = candidate;
            }
        }
        return nearestVulnerable != null ? nearestVulnerable : nearest;
    }

    public void setTarget(GameObject target) { this.target = target; }
    public void setCandidates(List<? extends GameObject> candidates) { this.candidates = candidates; }
}
