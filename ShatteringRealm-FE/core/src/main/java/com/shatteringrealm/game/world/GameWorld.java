package com.shatteringrealm.game.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import java.util.ArrayList;
import java.util.List;

/**
 * Base world stage supporting solid walls/floors, one-way jump-through platforms,
 * background rendering, and combat targets.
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

    public GameWorld() {
        worldWidth = 1200f;
        worldHeight = 270f;
        groundY = 0f;
        spawnX = 100f;
        spawnY = groundY + PLATFORM_HEIGHT;

        // Ground
        platforms.add(new Platform(0, groundY, worldWidth, PLATFORM_HEIGHT, false));

        // Default platforms (one-way)
        platforms.add(new Platform(120, 50, 80, PLATFORM_HEIGHT, true));
        platforms.add(new Platform(240, 90, 80, PLATFORM_HEIGHT, true));
        platforms.add(new Platform(360, 130, 80, PLATFORM_HEIGHT, true));
    }

    public void update(float dt) {
        for (CombatTarget target : combatTargets) {
            if (target.isActive()) {
                target.update(dt);
            }
        }
    }

    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(0.14f, 0.15f, 0.20f, 1f);
        for (float gx = 0; gx <= worldWidth; gx += 120f) {
            sr.line(gx, 0, gx, worldHeight);
        }
        sr.end();
    }

    public void render(ShapeRenderer sr) {
        sr.begin(ShapeRenderer.ShapeType.Filled);

        for (Platform p : platforms) {
            if (p.oneWay) {
                // One-way platform (steel catwalk)
                sr.setColor(0.32f, 0.39f, 0.48f, 1f);
                sr.rect(p.x, p.y, p.width, p.height);
                // Top highlight
                sr.setColor(0.62f, 0.72f, 0.85f, 1f);
                sr.rect(p.x, p.y + p.height - 2f, p.width, 2f);
                // Grate cutouts along the underside to visually cue pass-through
                sr.setColor(0.18f, 0.22f, 0.28f, 1f);
                for (float sx = p.x + 6f; sx < p.x + p.width - 8f; sx += 14f) {
                    sr.rect(sx, p.y + 1f, 6f, Math.max(2f, p.height - 5f));
                }
            } else {
                if (p.height > PLATFORM_HEIGHT + 2f && p.width < 120f) {
                    // Solid vertical wall / pillar
                    sr.setColor(0.30f, 0.27f, 0.36f, 1f);
                } else {
                    // Solid floor / ceiling / deck slab
                    sr.setColor(0.22f, 0.23f, 0.29f, 1f);
                }
                sr.rect(p.x, p.y, p.width, p.height);

                // Solid edge trim
                sr.setColor(0.45f, 0.48f, 0.56f, 1f);
                sr.rect(p.x, p.y + p.height - 2f, p.width, 2f);
            }
        }

        sr.end();

        renderWorldDetails(sr);
    }

    protected void renderWorldDetails(ShapeRenderer sr) {
        if (!combatTargets.isEmpty()) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            for (CombatTarget target : combatTargets) {
                if (target.isActive()) {
                    target.renderDebug(sr);
                    target.renderHpBar(sr);
                }
            }
            sr.end();
        }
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
        return px <= 0;
    }

    public boolean collidesRight(float px, float py, float pw, float ph) {
        for (Platform p : platforms) {
            if (p.oneWay || p.height <= PLATFORM_HEIGHT + 1) continue;
            if (px + pw >= p.x && px + pw <= p.x + 3f
                && py + ph > p.y && py < p.y + p.height) {
                return true;
            }
        }
        return px + pw >= worldWidth;
    }

    public String getZoneName(float playerX, float playerY) {
        return "Training Arena";
    }

    // getters

    public List<Platform> getPlatforms() { return platforms; }
    public List<CombatTarget> getCombatTargets() { return combatTargets; }
    public float getWorldWidth() { return worldWidth; }
    public float getWorldHeight() { return worldHeight; }
    public float getGroundY() { return groundY; }
    public float getSpawnX() { return spawnX; }
    public float getSpawnY() { return spawnY; }

    // platform data

    public static class Platform {
        public final float x, y, width, height;
        public final boolean oneWay;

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
    }
}
