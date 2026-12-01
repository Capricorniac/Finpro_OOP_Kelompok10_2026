package com.shatteringrealm.game.patterns.projectile;

import com.shatteringrealm.game.entities.projectiles.Projectile;

// projectile movement strategy
public interface ProjectileMovementStrategy {
    void move(Projectile projectile, float delta);
}
