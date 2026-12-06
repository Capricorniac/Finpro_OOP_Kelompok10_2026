package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.TrainingDummy;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AnimatedGif;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.weapons.WeaponType;
import com.shatteringrealm.game.world.GameWorld;
import java.util.ArrayList;
import java.util.List;

/**
 * Training Room and Weapon Selection area.
 *
 * <p>Layout (left to right):</p>
 * <ul>
 *   <li>0..460: Weapon Selection Chamber (3 triangular pedestals + purple portal)</li>
 *   <li>460..880: Combat Testing Arena with infinite-HP Training Dummies</li>
 *   <li>880..1800: Expanded Dead Cells movement &amp; wall-jump course</li>
 * </ul>
 */
public class TrainingRoomWorld extends GameWorld {

    public static class WeaponPedestal {
        public final float x, y, width, height;
        public final WeaponType weaponType;
        public final String label;
        public final Color accentColor;
        public final Rectangle interactBounds;

        public WeaponPedestal(float x, float y, float width, float height,
                              WeaponType weaponType, String label, Color accentColor) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.weaponType = weaponType;
            this.label = label;
            this.accentColor = accentColor;
            this.interactBounds = new Rectangle(x + 10f, y, width - 20f, 38f);
        }

        public float getCenterX() { return x + width / 2f; }
        public float getTopY() { return y + height; }
    }

    public static class Portal {
        public final float x, y, width, height;
        public final Rectangle interactBounds;

        public Portal(float x, float y, float width, float height) {
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.interactBounds = new Rectangle(x - 10f, y, width + 20f, height + 10f);
        }

        public float getCenterX() { return x + width / 2f; }
        public float getTopY() { return y + height; }
    }

    private final List<WeaponPedestal> pedestals = new ArrayList<>();
    private final Portal portal;
    private float animTimer = 0f;

    public TrainingRoomWorld() {
        platforms.clear();
        combatTargets.clear();

        this.worldWidth = 1800f;
        this.worldHeight = 320f;
        this.groundY = 0f;
        this.spawnX = 125f;
        this.spawnY = PLATFORM_HEIGHT;

        // Continuous solid floor
        platforms.add(new Platform(0f, groundY, worldWidth, PLATFORM_HEIGHT, false));

        // ── 1. WEAPON SELECTION CHAMBER (x = 0..460) ─────────────────
        // Triangular 1 / 2 / 3 one-way pedestals + purple portal at bottom center
        Platform p1 = new Platform(185f, 112f, 90f, 10f, true);
        Platform p2 = new Platform(65f, 60f, 90f, 10f, true);
        Platform p3 = new Platform(305f, 60f, 90f, 10f, true);
        platforms.add(p1);
        platforms.add(p2);
        platforms.add(p3);

        pedestals.add(new WeaponPedestal(p1.x, p1.y, p1.width, p1.height,
            WeaponType.DUAL_BLADES, "Dual Blades", Color.CYAN));
        pedestals.add(new WeaponPedestal(p2.x, p2.y, p2.width, p2.height,
            WeaponType.WAR_AXE, "War Axe", Color.CORAL));
        pedestals.add(new WeaponPedestal(p3.x, p3.y, p3.width, p3.height,
            WeaponType.BOW, "Bow & Arrows", Color.GOLD));

        portal = new Portal(205f, PLATFORM_HEIGHT, 50f, 62f);

        // ── 2. COMBAT TESTING ARENA (x = 460..880) ───────────────────
        // Low divider pillar separating weapon chamber from combat range
        platforms.add(new Platform(455f, PLATFORM_HEIGHT, 16f, 24f, false));

        // One-way firing balcony and elevated dummy perch
        platforms.add(new Platform(520f, 66f, 100f, 10f, true));
        platforms.add(new Platform(700f, 74f, 100f, 10f, true));

        // Infinite-HP Training Dummies (ground + elevated)
        combatTargets.add(new TrainingDummy(645f, PLATFORM_HEIGHT));
        combatTargets.add(new TrainingDummy(742f, 84f));

        // ── 3. EXPANDED MOVEMENT COURSE (x = 880..1800) ──────────────
        // Ascending one-way stepping stones (jump & Ctrl+Down drop-through practice)
        platforms.add(new Platform(900f, 58f, 85f, 10f, true));
        platforms.add(new Platform(1015f, 106f, 85f, 10f, true));
        platforms.add(new Platform(1130f, 154f, 85f, 10f, true));

        // Wall-jump corridor (two tall solid walls + top one-way exit)
        platforms.add(new Platform(1250f, PLATFORM_HEIGHT, 16f, 175f, false));
        platforms.add(new Platform(1335f, PLATFORM_HEIGHT, 16f, 175f, false));
        platforms.add(new Platform(1250f, 187f, 101f, 10f, true));

        // Roll / dash low obstacle + stacked multi-tier one-way catwalks
        platforms.add(new Platform(1450f, PLATFORM_HEIGHT, 24f, 34f, false));
        platforms.add(new Platform(1390f, 64f, 110f, 10f, true));
        platforms.add(new Platform(1540f, 64f, 120f, 10f, true));
        platforms.add(new Platform(1465f, 122f, 125f, 10f, true));
        platforms.add(new Platform(1620f, 122f, 120f, 10f, true));
        platforms.add(new Platform(1660f, 180f, 110f, 10f, true));

        // High parkour target dummy
        combatTargets.add(new TrainingDummy(1710f, 190f));
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        animTimer += dt;
    }

    @Override
    protected boolean useStoneTilePlatforms() {
        return true;
    }

    @Override
    public void renderBackground(ShapeRenderer sr, SpriteBatch batch, float camX, float camY, float viewW, float viewH) {
        Texture stoneTex = (batch != null) ? AssetsManager.getInstance().getStoneTileTexture() : null;
        if (stoneTex != null) {
            float tileSize = 32f;
            batch.begin();
            // Deep stone back wall
            batch.setColor(0.16f, 0.17f, 0.24f, 1f);
            batch.draw(
                stoneTex,
                0f, PLATFORM_HEIGHT,
                worldWidth, worldHeight - PLATFORM_HEIGHT,
                0f, (worldHeight - PLATFORM_HEIGHT) / tileSize,
                worldWidth / tileSize, 0f
            );

            // Recessed stone chamber panels
            batch.setColor(0.24f, 0.26f, 0.34f, 1f);
            for (float bx = 0f; bx < worldWidth; bx += 160f) {
                float px = bx + 20f;
                float py = PLATFORM_HEIGHT + 18f;
                float pw = 120f;
                float ph = 204f;
                batch.draw(
                    stoneTex,
                    px, py, pw, ph,
                    px / tileSize, (py + ph) / tileSize,
                    (px + pw) / tileSize, py / tileSize
                );
            }
            batch.setColor(Color.WHITE);
            batch.end();

            sr.begin(ShapeRenderer.ShapeType.Line);
            sr.setColor(0.20f, 0.22f, 0.30f, 1f);
            for (float bx = 0f; bx < worldWidth; bx += 160f) {
                sr.rect(bx + 20f, PLATFORM_HEIGHT + 18f, 120f, 204f);
            }
            sr.setColor(0.28f, 0.30f, 0.42f, 1f);
            sr.line(460f, PLATFORM_HEIGHT, 460f, worldHeight);
            sr.line(880f, PLATFORM_HEIGHT, 880f, worldHeight);
            sr.end();
        } else {
            renderBackground(sr, camX, camY, viewW, viewH);
        }
    }

    @Override
    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Filled);
        // Subtle stone chamber panels
        for (float bx = 0f; bx < worldWidth; bx += 160f) {
            sr.setColor(0.10f, 0.11f, 0.16f, 1f);
            sr.rect(bx + 12f, PLATFORM_HEIGHT + 10f, 136f, 220f);
            sr.setColor(0.12f, 0.13f, 0.19f, 1f);
            sr.rect(bx + 20f, PLATFORM_HEIGHT + 18f, 120f, 204f);
        }
        sr.end();

        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(0.18f, 0.20f, 0.28f, 1f);
        sr.line(460f, PLATFORM_HEIGHT, 460f, worldHeight);
        sr.line(880f, PLATFORM_HEIGHT, 880f, worldHeight);
        sr.end();
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr, SpriteBatch batch) {
        AssetsManager assets = AssetsManager.getInstance();
        AnimatedGif portalAnim = (batch != null) ? assets.getPortalAnimation() : null;
        TextureRegion plinthTex = (batch != null) ? assets.getSingleRegion(AssetsManager.TEX_PEDESTAL_PLINTH) : null;
        TextureRegion[] torchFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_WALL_TORCH, 4) : null;

        sr.begin(ShapeRenderer.ShapeType.Filled);

        // Fallback procedural portal when GIF isn't decoded
        if (portalAnim == null) {
            float pulse = 0.78f + 0.22f * (float) Math.sin(animTimer * 4.5f);
            sr.setColor(0.28f, 0.12f, 0.42f, 1f);
            sr.rect(portal.x - 4f, portal.y, portal.width + 8f, portal.height + 4f);

            sr.setColor(0.55f * pulse, 0.18f, 0.85f * pulse, 1f);
            sr.rect(portal.x, portal.y, portal.width, portal.height);

            sr.setColor(0.82f * pulse, 0.48f, 1f, 1f);
            sr.rect(portal.x + 8f, portal.y + 6f, portal.width - 16f, portal.height - 14f);

            sr.setColor(0.95f, 0.82f, 1f, 1f);
            sr.rect(portal.x + 16f, portal.y + 14f, portal.width - 32f, portal.height - 30f);
        }

        // Render Weapon Pedestal Stands + fallback vector icon (when texture missing)
        for (WeaponPedestal ped : pedestals) {
            float cx = ped.getCenterX();
            float topY = ped.getTopY();
            float bob = (float) Math.sin(animTimer * 3f + cx * 0.05f) * 2.5f;

            if (plinthTex == null) {
                sr.setColor(0.28f, 0.30f, 0.36f, 1f);
                sr.rect(cx - 14f, topY, 28f, 6f);
                sr.setColor(ped.accentColor);
                sr.rect(cx - 12f, topY + 5f, 24f, 2f);
            }

            TextureRegion tex = (batch != null) ? assets.getWeaponRegion(ped.weaponType) : null;
            if (tex == null) {
                float iconY = topY + 12f + bob;
                renderWeaponIcon(sr, ped.weaponType, cx, iconY, ped.accentColor);
            }
        }

        sr.end();

        // Textured pass: Wall Torches, Pedestal Plinths, Animated portal.gif & Weapon cutouts
        if (batch != null) {
            boolean anyTextured = (portalAnim != null || plinthTex != null || torchFrames != null);
            if (!anyTextured) {
                for (WeaponPedestal ped : pedestals) {
                    if (assets.getWeaponRegion(ped.weaponType) != null) {
                        anyTextured = true;
                        break;
                    }
                }
            }

            if (anyTextured) {
                batch.begin();
                if (torchFrames != null && torchFrames.length > 0) {
                    for (float bx = 0f; bx < worldWidth; bx += 160f) {
                        int idx = ((int) ((animTimer + bx * 0.013f) * 8f)) % torchFrames.length;
                        batch.draw(torchFrames[idx], bx + 72f, 148f, 16f, 32f);
                    }
                }

                if (portalAnim != null) {
                    TextureRegion portalFrame = portalAnim.getOpeningAndLoopFrame(animTimer, 9);
                    if (portalFrame != null) {
                        float drawW = 64f;
                        float drawH = 64f;
                        batch.draw(portalFrame, portal.getCenterX() - drawW / 2f, portal.y - 1f, drawW, drawH);
                    }
                }

                for (WeaponPedestal ped : pedestals) {
                    float cx = ped.getCenterX();
                    float topY = ped.getTopY();
                    if (plinthTex != null) {
                        batch.draw(plinthTex, cx - 15f, topY, 30f, 14f);
                    }

                    TextureRegion tex = assets.getWeaponRegion(ped.weaponType);
                    if (tex == null) continue;

                    float bob = (float) Math.sin(animTimer * 3f + cx * 0.05f) * 2.5f;
                    float iconY = topY + (plinthTex != null ? 14f : 10f) + bob;

                    if (ped.weaponType == WeaponType.WAR_AXE) {
                        float iconH = 24f;
                        float aspect = (float) tex.getRegionWidth() / Math.max(1f, tex.getRegionHeight());
                        float iconW = iconH * aspect;
                        batch.draw(tex, cx - iconW / 2f, iconY, iconW, iconH);
                    } else if (ped.weaponType == WeaponType.BOW) {
                        float iconH = 22f;
                        float aspect = (float) tex.getRegionWidth() / Math.max(1f, tex.getRegionHeight());
                        float iconW = Math.max(12f, iconH * aspect);
                        batch.draw(
                            tex,
                            cx - iconW / 2f, iconY,
                            iconW / 2f, iconH / 2f,
                            iconW, iconH,
                            -1f, 1f, 0f
                        );
                    } else if (ped.weaponType == WeaponType.DUAL_BLADES) {
                        float iconH = 22f;
                        float aspect = (float) tex.getRegionWidth() / Math.max(1f, tex.getRegionHeight());
                        float iconW = iconH * aspect;
                        batch.draw(tex, cx - iconW / 2f, iconY, iconW, iconH);
                    }
                }
                batch.end();
            }
        }

        // Render Training Dummies & HP bars
        super.renderWorldDetails(sr);
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr) {
        renderWorldDetails(sr, null);
    }

    private void renderWeaponIcon(ShapeRenderer sr, WeaponType type, float cx, float y, Color color) {
        sr.setColor(color);
        switch (type) {
            case DUAL_BLADES -> {
                // Twin crossed daggers
                sr.rect(cx - 9f, y, 3f, 16f);
                sr.rect(cx + 6f, y, 3f, 16f);
                sr.setColor(Color.WHITE);
                sr.rect(cx - 11f, y + 3f, 7f, 2f);
                sr.rect(cx + 4f, y + 3f, 7f, 2f);
            }
            case WAR_AXE -> {
                // Heavy axe haft + wide crescent head
                sr.setColor(new Color(0.55f, 0.35f, 0.20f, 1f));
                sr.rect(cx - 1.5f, y, 3f, 20f);
                sr.setColor(color);
                sr.rect(cx - 9f, y + 10f, 18f, 8f);
                sr.setColor(Color.WHITE);
                sr.rect(cx - 10f, y + 11f, 3f, 6f);
                sr.rect(cx + 7f, y + 11f, 3f, 6f);
            }
            case BOW -> {
                // Curved bow limbs + bowstring + arrow
                sr.rect(cx - 4f, y, 3f, 18f);
                sr.rect(cx - 1f, y, 4f, 3f);
                sr.rect(cx - 1f, y + 15f, 4f, 3f);
                sr.setColor(Color.LIGHT_GRAY);
                sr.rect(cx + 2f, y + 2f, 1f, 14f);
                sr.setColor(Color.WHITE);
                sr.rect(cx - 5f, y + 8f, 14f, 2f);
            }
        }
    }

    public WeaponPedestal getNearbyPedestal(Player player) {
        if (player == null) return null;
        Rectangle pRect = new Rectangle(player.getX() - Player.WIDTH / 2f, player.getY(),
            Player.WIDTH, Player.HEIGHT);
        for (WeaponPedestal ped : pedestals) {
            if (pRect.overlaps(ped.interactBounds)) {
                return ped;
            }
        }
        return null;
    }

    public boolean isNearPortal(Player player) {
        if (player == null) return false;
        Rectangle pRect = new Rectangle(player.getX() - Player.WIDTH / 2f, player.getY(),
            Player.WIDTH, Player.HEIGHT);
        return pRect.overlaps(portal.interactBounds);
    }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (playerX < 460f) return "Weapon Selection Chamber";
        if (playerX < 880f) return "Combat Training Range";
        return "Movement Course";
    }

    public List<WeaponPedestal> getPedestals() { return pedestals; }
    public Portal getPortal() { return portal; }
}
