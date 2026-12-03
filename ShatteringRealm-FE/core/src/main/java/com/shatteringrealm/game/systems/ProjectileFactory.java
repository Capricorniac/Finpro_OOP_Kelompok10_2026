package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.entities.GameObject;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.patterns.projectile.BallisticMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.LinearMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.ProjectileMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.ShockwaveMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.WaveMovementStrategy;

// projectile factory
public final class ProjectileFactory {

    // shared strategies
    private static final ProjectileMovementStrategy DEFAULT_LINEAR = new LinearMovementStrategy();
    private static final ProjectileMovementStrategy DEFAULT_BALLISTIC = new BallisticMovementStrategy();
    private static final ProjectileMovementStrategy DEFAULT_WAVE = new WaveMovementStrategy();
    private static final ProjectileMovementStrategy DEFAULT_SHOCKWAVE = new ShockwaveMovementStrategy();

    private ProjectileFactory() {}

    public static ProjectileMovementStrategy defaultStrategyFor(ProjectileType type) {
        if (type == null) return DEFAULT_LINEAR;
        return switch (type) {
            case ARROW -> DEFAULT_BALLISTIC;
            case BULLET -> DEFAULT_LINEAR;
            case MAGIC_PARTICLE -> DEFAULT_WAVE;
            case SHOCKWAVE -> DEFAULT_SHOCKWAVE;
        };
    }

    // factory methods

    public static Projectile createProjectile(float x, float y, float angleDeg,
                                              ProjectileType type, boolean fromPlayer) {
        return createProjectile(x, y, angleDeg, type, fromPlayer, null, null);
    }

    public static Projectile createProjectile(float x, float y, float angleDeg,
                                              ProjectileType type, boolean fromPlayer,
                                              GameObject owner, ProjectileMovementStrategy strategyOverride) {
        Projectile projectile = new Projectile();
        configureProjectile(projectile, x, y, angleDeg, type, fromPlayer, owner, strategyOverride);
        return projectile;
    }

    // preset config
    public static Projectile configureProjectile(Projectile target, float x, float y, float angleDeg,
                                                 ProjectileType type, boolean fromPlayer,
                                                 GameObject owner, ProjectileMovementStrategy strategyOverride) {
        ProjectileType preset = (type != null) ? type : ProjectileType.BULLET;
        ProjectileMovementStrategy strategy = (strategyOverride != null)
            ? strategyOverride
            : defaultStrategyFor(preset);

        target.initFromType(x, y, angleDeg, preset, fromPlayer, owner, strategy);
        return target;
    }

    // custom config
    public static Projectile configureCustomProjectile(Projectile target,
                                                       float x, float y, float width, float height,
                                                       float speed, float angleDeg, float gravity, float acceleration,
                                                       int damage, int pierceCount, boolean parryable, int hp,
                                                       float lifetime, WallBehavior wallBehavior,
                                                       ProjectileEffect effect, ProjectileType type,
                                                       boolean fromPlayer, GameObject owner,
                                                       ProjectileMovementStrategy strategyOverride) {
        ProjectileType preset = (type != null) ? type : ProjectileType.BULLET;
        ProjectileMovementStrategy strategy;
        if (strategyOverride != null) {
            strategy = strategyOverride;
        } else if (gravity != 0f) {
            strategy = DEFAULT_BALLISTIC;
        } else {
            strategy = defaultStrategyFor(preset);
        }

        target.init(
            x, y, width, height,
            speed, angleDeg, gravity, acceleration,
            damage, pierceCount, parryable, hp,
            lifetime, wallBehavior, effect, preset,
            fromPlayer, owner, strategy
        );
        return target;
    }

    // typed helpers
    public static Projectile createArrow(float x, float y, float angleDeg, boolean fromPlayer) {
        return createProjectile(x, y, angleDeg, ProjectileType.ARROW, fromPlayer);
    }

    public static Projectile createBullet(float x, float y, float angleDeg, boolean fromPlayer) {
        return createProjectile(x, y, angleDeg, ProjectileType.BULLET, fromPlayer);
    }

    public static Projectile createMagicParticle(float x, float y, float angleDeg, boolean fromPlayer) {
        return createProjectile(x, y, angleDeg, ProjectileType.MAGIC_PARTICLE, fromPlayer);
    }

    public static Projectile createShockwave(float x, float y, boolean facingRight, boolean fromPlayer) {
        return createProjectile(x, y, facingRight ? 0f : 180f, ProjectileType.SHOCKWAVE, fromPlayer);
    }
}
