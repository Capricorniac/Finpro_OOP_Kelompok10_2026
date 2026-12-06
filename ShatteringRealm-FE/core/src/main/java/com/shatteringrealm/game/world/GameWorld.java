package com.shatteringrealm.game.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.HealthOrb;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.managers.AssetsManager;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Base world stage supporting solid walls/floors, one-way jump-through platforms,
 * moving platforms, telegraphed hazards, collectible health orbs, enemies, and combat targets.
 */
public class GameWorld {

    public static final float PLATFORM_HEIGHT = 12f;

    protected float worldWidth;
    protected float worldHeight;
    protected float groundY;
    protected float spawnX;
    protected float spawnY;

    protected final List<Platform> platforms = new ArrayList<>();
    protected final List<CombatTarget> combatTargets = new ArrayList<>();
    protected final List<TimedHazard> hazards = new ArrayList<>();
    protected final List<JumpPad> jumpPads = new ArrayList<>();
    protected final List<HealthOrb> healthOrbs = new ArrayList<>();
    protected final List<Enemy> enemies = new ArrayList<>();

    public GameWorld() {
        worldWidth = 1200f;
        worldHeight = 270f;
        groundY = 0f;
        spawnX = 100f;
        spawnY = groundY + PLATFORM_HEIGHT;

        platforms.add(new Platform(0, groundY, worldWidth, PLATFORM_HEIGHT, false));
        platforms.add(new Platform(120, 50, 80, PLATFORM_HEIGHT, true));
        platforms.add(new Platform(240, 90, 80, PLATFORM_HEIGHT, true));
        platforms.add(new Platform(360, 130, 80, PLATFORM_HEIGHT, true));
    }

    public void update(float dt) {
        for (Platform p : platforms) {
            p.update(dt);
        }
        for (TimedHazard hazard : hazards) {
            hazard.update(dt);
        }
        for (JumpPad pad : jumpPads) {
            pad.update(dt);
        }
        Iterator<HealthOrb> orbIter = healthOrbs.iterator();
        while (orbIter.hasNext()) {
            HealthOrb orb = orbIter.next();
            orb.update(dt);
            if (!orb.isActive()) {
                orbIter.remove();
            }
        }
        for (CombatTarget target : combatTargets) {
            if (target.isActive()) {
                target.update(dt);
            }
        }
    }

    public void renderBackground(ShapeRenderer sr, SpriteBatch batch, float camX, float camY, float viewW, float viewH) {
        renderBackground(sr, camX, camY, viewW, viewH);
    }

    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(0.14f, 0.15f, 0.20f, 1f);
        for (float gx = 0; gx <= worldWidth; gx += 120f) {
            sr.line(gx, 0, gx, worldHeight);
        }
        sr.end();
    }

    protected boolean useStoneTilePlatforms() {
        return false;
    }

    public void render(ShapeRenderer sr) {
        render(sr, null);
    }

    public void render(ShapeRenderer sr, SpriteBatch batch) {
        Texture stoneTex = (batch != null && useStoneTilePlatforms())
            ? AssetsManager.getInstance().getStoneTileTexture()
            : null;

        if (stoneTex != null) {
            float tileSize = 24f;
            batch.begin();
            for (Platform p : platforms) {
                if (p instanceof MovingPlatform) {
                    batch.setColor(0.75f, 0.80f, 0.88f, 1f);
                } else if (p.oneWay) {
                    batch.setColor(0.80f, 0.88f, 1.0f, 1f);
                } else if (p.height > PLATFORM_HEIGHT + 2f && p.width < 120f) {
                    batch.setColor(0.74f, 0.72f, 0.84f, 1f);
                } else {
                    batch.setColor(0.86f, 0.88f, 0.94f, 1f);
                }
                float u = p.x / tileSize;
                float u2 = (p.x + p.width) / tileSize;
                float v = (p.y + p.height) / tileSize;
                float v2 = p.y / tileSize;
                batch.draw(stoneTex, p.x, p.y, p.width, p.height, u, v, u2, v2);
            }
            batch.setColor(Color.WHITE);
            batch.end();

            // Subtle stone rim highlight on platform top edges
            sr.begin(ShapeRenderer.ShapeType.Filled);
            for (Platform p : platforms) {
                if (p instanceof MovingPlatform) {
                    sr.setColor(0.92f, 0.74f, 0.22f, 1f);
                    sr.rect(p.x, p.y + p.height - 2.5f, p.width, 2.5f);
                } else if (p.oneWay) {
                    sr.setColor(0.62f, 0.72f, 0.85f, 1f);
                    sr.rect(p.x, p.y + p.height - 2f, p.width, 2f);
                } else {
                    sr.setColor(0.45f, 0.48f, 0.56f, 1f);
                    sr.rect(p.x, p.y + p.height - 2f, p.width, 2f);
                }
            }
            sr.end();
        } else {
            sr.begin(ShapeRenderer.ShapeType.Filled);

            for (Platform p : platforms) {
                if (p instanceof MovingPlatform) {
                    sr.setColor(0.36f, 0.42f, 0.48f, 1f);
                    sr.rect(p.x, p.y, p.width, p.height);
                    sr.setColor(0.92f, 0.74f, 0.22f, 1f);
                    sr.rect(p.x, p.y + p.height - 2.5f, p.width, 2.5f);
                    sr.setColor(0.20f, 0.22f, 0.26f, 1f);
                    for (float sx = p.x + 6f; sx < p.x + p.width - 8f; sx += 14f) {
                        sr.rect(sx, p.y + 1f, 6f, Math.max(2f, p.height - 5f));
                    }
                } else if (p.oneWay) {
                    sr.setColor(0.32f, 0.39f, 0.48f, 1f);
                    sr.rect(p.x, p.y, p.width, p.height);
                    sr.setColor(0.62f, 0.72f, 0.85f, 1f);
                    sr.rect(p.x, p.y + p.height - 2f, p.width, 2f);
                    sr.setColor(0.18f, 0.22f, 0.28f, 1f);
                    for (float sx = p.x + 6f; sx < p.x + p.width - 8f; sx += 14f) {
                        sr.rect(sx, p.y + 1f, 6f, Math.max(2f, p.height - 5f));
                    }
                } else {
                    if (p.height > PLATFORM_HEIGHT + 2f && p.width < 120f) {
                        sr.setColor(0.30f, 0.27f, 0.36f, 1f);
                    } else {
                        sr.setColor(0.22f, 0.23f, 0.29f, 1f);
                    }
                    sr.rect(p.x, p.y, p.width, p.height);
                    sr.setColor(0.45f, 0.48f, 0.56f, 1f);
                    sr.rect(p.x, p.y + p.height - 2f, p.width, 2f);
                }
            }

            sr.end();
        }

        renderWorldDetails(sr, batch);
    }

    protected void renderWorldDetails(ShapeRenderer sr, SpriteBatch batch) {
        renderWorldDetails(sr);
    }

    // sprite render pass for entities that have loaded sprites
    public void renderSprites(SpriteBatch batch) {
        if (batch == null) return;
        for (TimedHazard hazard : hazards) {
            if (hazard.hasSprite()) {
                hazard.renderSprite(batch);
            }
        }
        for (JumpPad pad : jumpPads) {
            if (pad.hasSprite()) {
                pad.renderSprite(batch);
            }
        }
        for (CombatTarget target : combatTargets) {
            if (target.isActive() && target.hasSprite()) {
                target.renderSprite(batch);
            }
        }
    }

    protected void renderWorldDetails(ShapeRenderer sr) {
        if (!hazards.isEmpty() || !jumpPads.isEmpty() || !healthOrbs.isEmpty() || !combatTargets.isEmpty()) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            for (TimedHazard hazard : hazards) {
                hazard.renderDebug(sr);
            }
            for (JumpPad pad : jumpPads) {
                pad.renderDebug(sr);
            }
            for (HealthOrb orb : healthOrbs) {
                if (orb.isActive()) {
                    orb.renderDebug(sr);
                }
            }
            for (CombatTarget target : combatTargets) {
                if (target.isActive()) {
                    target.renderDebug(sr);
                    target.renderHpBar(sr);
                }
            }
            sr.end();
        }
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        for (Enemy enemy : enemies) {
            if (enemy.isActive()) {
                enemy.renderTelegraphs(sr);
            }
        }
    }

    public void spawnHealthOrb(float x, float y, int healAmount) {
        healthOrbs.add(new HealthOrb(x, y, healAmount));
    }

    // collision queries

    public boolean collidesLeft(float px, float py, float pw, float ph) {
        for (Platform p : platforms) {
            if (p.oneWay || p.height <= PLATFORM_HEIGHT + 1) continue;
            if (px <= p.x + p.width && px >= p.x + p.width - 3f
                && py + ph > p.y && py < p.y + p.height) {
                return true;
            }
        }
        return px <= getMinPlayerX();
    }

    public boolean collidesRight(float px, float py, float pw, float ph) {
        for (Platform p : platforms) {
            if (p.oneWay || p.height <= PLATFORM_HEIGHT + 1) continue;
            if (px + pw >= p.x && px + pw <= p.x + 3f
                && py + ph > p.y && py < p.y + p.height) {
                return true;
            }
        }
        return px + pw >= getMaxPlayerX();
    }

    public String getZoneName(float playerX, float playerY) {
        return "Training Arena";
    }

    // getters

    public List<Platform> getPlatforms() { return platforms; }
    public List<CombatTarget> getCombatTargets() { return combatTargets; }
    public List<TimedHazard> getHazards() { return hazards; }
    public List<JumpPad> getJumpPads() { return jumpPads; }
    public List<HealthOrb> getHealthOrbs() { return healthOrbs; }
    public List<Enemy> getEnemies() { return enemies; }
    public float getWorldWidth() { return worldWidth; }
    public float getWorldHeight() { return worldHeight; }
    public float getGroundY() { return groundY; }
    public float getSpawnX() { return spawnX; }
    public float getSpawnY() { return spawnY; }
    public float getMinPlayerX() { return 0f; }
    public float getMaxPlayerX() { return worldWidth; }

    // platform data

    public static class Platform {
        public float x, y;
        public final float width, height;
        public final boolean oneWay;
        public float dx = 0f;
        public float dy = 0f;

        public Platform(float x, float y, float width, float height) {
            this(x, y, width, height, false);
        }

        public Platform(float x, float y, float width, float height, boolean oneWay) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.oneWay = oneWay;
        }

        public void update(float dt) {}
    }

    /**
     * One-way platform or cargo lift that oscillates between two points.
     */
    public static class MovingPlatform extends Platform {
        private final float startX, startY;
        private final float endX, endY;
        private final float speed;
        private final float travelDist;
        private float progress = 0f;
        private int dir = 1;
        private float pauseTimer = 0f;

        public MovingPlatform(float startX, float startY, float endX, float endY,
                              float width, float height, float speed) {
            super(startX, startY, width, height, true);
            this.startX = startX;
            this.startY = startY;
            this.endX = endX;
            this.endY = endY;
            this.speed = Math.max(1f, speed);
            this.travelDist = Math.max(1f, (float) Math.hypot(endX - startX, endY - startY));
        }

        @Override
        public void update(float dt) {
            float oldX = x;
            float oldY = y;

            if (pauseTimer > 0f) {
                pauseTimer = Math.max(0f, pauseTimer - dt);
                dx = 0f;
                dy = 0f;
                return;
            }

            progress += dir * (speed / travelDist) * dt;
            if (progress >= 1f) {
                progress = 1f;
                dir = -1;
                pauseTimer = 0.4f;
            } else if (progress <= 0f) {
                progress = 0f;
                dir = 1;
                pauseTimer = 0.4f;
            }

            x = startX + (endX - startX) * progress;
            y = startY + (endY - startY) * progress;
            dx = x - oldX;
            dy = y - oldY;
        }
    }
}
