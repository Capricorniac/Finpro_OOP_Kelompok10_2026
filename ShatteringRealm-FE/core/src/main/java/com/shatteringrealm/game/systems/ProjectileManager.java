package com.shatteringrealm.game.systems;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.GameObject;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.patterns.projectile.ProjectileMovementStrategy;
import com.shatteringrealm.game.world.GameWorld;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

// projectile object pool
public class ProjectileManager {

    private static final int DEFAULT_INITIAL_POOL_SIZE = 32;

    private final Queue<Projectile> pool = new LinkedList<>();
    private final List<Projectile> activeProjectiles = new ArrayList<>();

    public ProjectileManager() {
        this(DEFAULT_INITIAL_POOL_SIZE);
    }

    public ProjectileManager(int initialPoolSize) {
        for (int i = 0; i < Math.max(0, initialPoolSize); i++) {
            pool.offer(new Projectile());
        }
    }

    // spawn & pool

    // spawn preset
    public Projectile spawn(float x, float y, float angleDeg, ProjectileType type, boolean fromPlayer) {
        return spawn(x, y, angleDeg, type, fromPlayer, null, null);
    }

    public Projectile spawn(float x, float y, float angleDeg, ProjectileType type,
                            boolean fromPlayer, GameObject owner,
                            ProjectileMovementStrategy strategyOverride) {
        Projectile projectile = obtain();
        ProjectileFactory.configureProjectile(
            projectile, x, y, angleDeg, type, fromPlayer, owner, strategyOverride
        );
        activeProjectiles.add(projectile);
        return projectile;
    }

    // spawn custom
    public Projectile spawnCustom(float x, float y, float width, float height,
                                  float speed, float angleDeg, float gravity, float acceleration,
                                  int damage, int pierceCount, boolean parryable, int hp,
                                  float lifetime, WallBehavior wallBehavior,
                                  ProjectileEffect effect, ProjectileType type,
                                  boolean fromPlayer, GameObject owner,
                                  ProjectileMovementStrategy strategyOverride) {
        Projectile projectile = obtain();
        ProjectileFactory.configureCustomProjectile(
            projectile, x, y, width, height,
            speed, angleDeg, gravity, acceleration,
            damage, pierceCount, parryable, hp,
            lifetime, wallBehavior, effect, type,
            fromPlayer, owner, strategyOverride
        );
        activeProjectiles.add(projectile);
        return projectile;
    }

    private Projectile obtain() {
        return pool.isEmpty() ? new Projectile() : pool.poll();
    }

    // update & render

    // update active projectiles
    public void update(float delta, GameWorld world) {
        Iterator<Projectile> iter = activeProjectiles.iterator();
        while (iter.hasNext()) {
            Projectile projectile = iter.next();
            if (projectile.isDestroyed()) {
                iter.remove();
                pool.offer(projectile);
                continue;
            }

            projectile.update(delta, world);

            if (projectile.isDestroyed()) {
                iter.remove();
                pool.offer(projectile);
            }
        }
    }

    // sprite render
    public void render(SpriteBatch batch) {
        if (batch == null) return;
        for (Projectile projectile : activeProjectiles) {
            if (projectile.isActive()) {
                projectile.render(batch);
            }
        }
    }

    // debug render
    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || activeProjectiles.isEmpty()) return;
        sr.begin(ShapeRenderer.ShapeType.Filled);
        for (Projectile projectile : activeProjectiles) {
            if (projectile.isActive()) {
                projectile.renderDebug(sr);
            }
        }
        sr.end();
    }

    // clear pool
    public void clear() {
        Iterator<Projectile> iter = activeProjectiles.iterator();
        while (iter.hasNext()) {
            Projectile projectile = iter.next();
            projectile.destroy();
            iter.remove();
            pool.offer(projectile);
        }
    }

    public List<Projectile> getActiveProjectiles() {
        return Collections.unmodifiableList(activeProjectiles);
    }

    public int getActiveCount() { return activeProjectiles.size(); }
    public int getPoolSize() { return pool.size(); }
}
