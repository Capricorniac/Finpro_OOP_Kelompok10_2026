package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.bosses.HeartBoss;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.generation.GrotesqueHeartLevelGenerator;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

// level 4: seeded grotesque organic flesh-and-rib corridor and The Heart bullet-hell final boss
public class GrotesqueHeartWorld extends GameWorld {

    public static final float FLOOR_Y = PLATFORM_HEIGHT;

    private final Difficulty difficulty;
    private final GrotesqueHeartLevelGenerator.GeneratedLayout layout;
    private HeartBoss boss;
    private final List<Enemy> summonedEnemies = new ArrayList<>();
    private final List<FallingStrikeHazard> fleshyChunks = new ArrayList<>();

    private boolean bossArenaLocked = false;
    private float bgTime = 0f;

    public GrotesqueHeartWorld() {
        this(Difficulty.NORMAL, new Random().nextLong());
    }

    public GrotesqueHeartWorld(Difficulty difficulty) {
        this(difficulty, new Random().nextLong());
    }

    public GrotesqueHeartWorld(Difficulty difficulty, long seed) {
        platforms.clear();
        combatTargets.clear();
        hazards.clear();
        jumpPads.clear();
        healthOrbs.clear();
        enemies.clear();

        this.difficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.worldHeight = 420f;
        this.groundY = 0f;
        this.spawnX = 52f;
        this.spawnY = FLOOR_Y;

        this.layout = GrotesqueHeartLevelGenerator.generate(this, this.difficulty, seed);
        this.worldWidth = layout.worldWidth;
    }

    public void addPlatform(Platform platform) {
        if (platform != null) platforms.add(platform);
    }

    public void addHazard(TimedHazard hazard) {
        if (hazard != null) hazards.add(hazard);
    }

    public void addJumpPad(JumpPad jumpPad) {
        if (jumpPad != null) jumpPads.add(jumpPad);
    }

    public void addProp(DestructibleProp prop) {
        if (prop != null) combatTargets.add(prop);
    }

    public void addEnemy(Enemy enemy) {
        if (enemy != null) {
            enemies.add(enemy);
            combatTargets.add(enemy);
        }
    }

    public void setBoss(HeartBoss boss) {
        if (boss != null) {
            this.boss = boss;
            combatTargets.add(boss);
        }
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        bgTime += dt;
    }

    public void updateEncounter(float dt, Player player, ProjectileManager pm) {
        if (!bossArenaLocked && player != null && player.getX() >= layout.bossArenaMinX + 28f) {
            bossArenaLocked = true;
            boss.activate();
            destroyEnemiesOutsideBossArena();
        }

        // prune defeated summons first so active summon cap only tracks living threats
        Iterator<Enemy> sumIt = summonedEnemies.iterator();
        while (sumIt.hasNext()) {
            Enemy summoned = sumIt.next();
            if (!summoned.isActive()) {
                enemies.remove(summoned);
                combatTargets.remove(summoned);
                sumIt.remove();
            }
        }

        boss.updateBoss(dt, player, pm, summonedEnemies.size());

        for (Enemy spawned : boss.drainSpawnedEnemies()) {
            summonedEnemies.add(spawned);
            addEnemy(spawned);
        }
        for (FallingStrikeHazard chunk : boss.drainSpawnedChunks()) {
            fleshyChunks.add(chunk);
        }

        Iterator<FallingStrikeHazard> chunkIt = fleshyChunks.iterator();
        while (chunkIt.hasNext()) {
            FallingStrikeHazard chunk = chunkIt.next();
            chunk.update(dt);
            if (chunk.isFinished()) {
                chunkIt.remove();
            }
        }

        if (boss.isDefeated()) {
            for (Enemy summoned : summonedEnemies) {
                summoned.destroy();
                enemies.remove(summoned);
                combatTargets.remove(summoned);
            }
            summonedEnemies.clear();
            fleshyChunks.clear();
            if (pm != null) pm.clear();
        }
    }

    @Override
    protected boolean useStoneTilePlatforms() {
        return true;
    }

    @Override
    protected Texture getFloorTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_HEART_FLOOR, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_HEART_FLOOR);
        }
        return super.getFloorTileTexture();
    }

    @Override
    protected Texture getOneWayPlatformTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_HEART_RIB_PLAT, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_HEART_RIB_PLAT);
        }
        return super.getOneWayPlatformTexture();
    }

    @Override
    protected Texture getWallTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_HEART_WALL, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_HEART_WALL);
        }
        return super.getWallTileTexture();
    }

    @Override
    protected Color getFloorRimColor() {
        return new Color(0.74f, 0.22f, 0.30f, 1f);
    }

    @Override
    protected Color getOneWayRimColor() {
        return new Color(0.86f, 0.80f, 0.70f, 1f);
    }

    @Override
    protected Color getWallRimColor() {
        return new Color(0.58f, 0.16f, 0.24f, 1f);
    }

    @Override
    public void renderSprites(SpriteBatch batch) {
        super.renderSprites(batch);
        if (batch == null) return;
        for (FallingStrikeHazard chunk : fleshyChunks) {
            if (chunk.hasSprite()) {
                chunk.renderSprite(batch);
            }
        }
    }

    @Override
    public void renderTelegraphs(ShapeRenderer sr) {
        super.renderTelegraphs(sr);
        if (boss.isActive()) {
            boss.renderTelegraphs(sr);
        }
        for (FallingStrikeHazard chunk : fleshyChunks) {
            chunk.renderDebug(sr);
        }
    }

    @Override
    public void renderBackground(ShapeRenderer sr, SpriteBatch batch, float camX, float camY, float viewW, float viewH) {
        AssetsManager assets = AssetsManager.getInstance();
        Texture cavernTex = (batch != null && assets.isLoaded(AssetsManager.TEX_HEART_CAVERN_BG, Texture.class))
            ? assets.getTexture(AssetsManager.TEX_HEART_CAVERN_BG)
            : null;
        TextureRegion[] veinFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_HEART_VEIN, 4) : null;
        TextureRegion[] tendrilFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_HEART_TENDRIL, 4) : null;
        TextureRegion[] pustuleFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_HEART_PUSTULE_DEC, 4) : null;

        if (batch != null && (cavernTex != null || veinFrames != null || tendrilFrames != null)) {
            batch.begin();
            if (cavernTex != null) {
                // Seamless horizontal parallax sized generously so boss zoom-out (1.32x) stays edge-to-edge
                float drawW = viewW * 1.50f;
                float drawH = viewH * 1.50f;
                float left = camX - drawW * 0.5f;
                float bottom = Math.max(0f, camY - drawH * 0.5f);
                float parallaxOffset = (camX * 0.14f) / 960f;
                float uSpan = drawW / 960f;
                batch.setColor(0.95f, 0.90f, 0.92f, 1f);
                batch.draw(cavernTex, left, bottom, drawW, drawH,
                    parallaxOffset, 1f, parallaxOffset + uSpan, 0f);
                batch.setColor(Color.WHITE);
            }

            // Pulsing vertical bioluminescent artery vein pillars
            if (veinFrames != null && veinFrames.length > 0) {
                for (float vx = 110f; vx < worldWidth - 80f; vx += 230f) {
                    int vIdx = Math.floorMod((int) (bgTime * 4.5f + vx * 0.02f), veinFrames.length);
                    batch.setColor(0.88f, 0.78f, 0.85f, 0.85f);
                    batch.draw(veinFrames[vIdx], vx, FLOOR_Y, 22f, 195f);
                }
                batch.setColor(Color.WHITE);
            }

            // Swaying ceiling sinew tendrils
            if (tendrilFrames != null && tendrilFrames.length > 0) {
                for (float tx = 60f; tx < worldWidth - 60f; tx += 155f) {
                    int tIdx = Math.floorMod((int) (bgTime * 5f + tx * 0.03f), tendrilFrames.length);
                    float yOff = (tx >= layout.bossArenaMinX) ? 318f : 236f;
                    batch.draw(tendrilFrames[tIdx], tx, yOff, 20f, 60f);
                }
            }

            // Throbbing organic ground pustule clusters along FLOOR_Y
            if (pustuleFrames != null && pustuleFrames.length > 0) {
                for (float px = 175f; px < worldWidth - 90f; px += 195f) {
                    int pIdx = Math.floorMod((int) (bgTime * 4f + px * 0.04f), pustuleFrames.length);
                    batch.draw(pustuleFrames[pIdx], px, FLOOR_Y, 20f, 28f);
                }
            }
            batch.end();
            if (cavernTex != null) {
                return;
            }
        }

        renderBackground(sr, camX, camY, viewW, viewH);
    }

    @Override
    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // deep grotesque crimson cavern backdrop
        sr.setColor(0.11f, 0.03f, 0.05f, 1f);
        sr.rect(0f, 0f, worldWidth, worldHeight);

        // pulsing organic wall membranes & rib arches
        float pulse = 0.85f + 0.15f * (float) Math.sin(bgTime * 3.4f);
        for (float rx = 0f; rx < worldWidth; rx += 180f) {
            sr.setColor(0.20f * pulse, 0.05f, 0.08f, 1f);
            sr.rect(rx + 18f, FLOOR_Y, 22f, 290f);
            sr.rect(rx + 110f, FLOOR_Y, 18f, 260f);

            // hanging veins & glowing pustule sacs
            sr.setColor(0.32f, 0.06f, 0.10f, 1f);
            sr.rect(rx + 64f, 175f, 6f, 195f);
            sr.setColor(0.86f * pulse, 0.24f * pulse, 0.30f * pulse, 1f);
            sr.circle(rx + 67f, 172f, 10f, 12);
        }

        // fleshy organic nodules along floor
        sr.setColor(0.38f, 0.10f, 0.14f, 1f);
        for (float fx = 0f; fx < worldWidth; fx += 28f) {
            sr.rect(fx + 3f, 2f, 18f, 7f);
        }

        sr.end();
    }

    @Override
    public float getMinPlayerX() {
        return bossArenaLocked ? (layout.bossArenaMinX + 2f) : 0f;
    }

    @Override
    public float getMaxPlayerX() {
        return bossArenaLocked ? (layout.bossArenaMaxX - 2f) : worldWidth;
    }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (bossArenaLocked || playerX >= layout.bossArenaMinX) {
            return "Viscera Sanctum - Core of The Heart";
        }
        return "Grotesque Mire - Fleshy Corridor";
    }

    public HeartBoss getBoss() { return boss; }
    public List<Enemy> getSummonedEnemies() { return summonedEnemies; }
    public List<FallingStrikeHazard> getFleshyChunks() { return fleshyChunks; }
    @Override
    public boolean isBossArenaLocked() { return bossArenaLocked; }
    @Override
    public boolean isInsideBossArena(float x, float y) {
        return x >= layout.bossArenaMinX && x <= layout.bossArenaMaxX;
    }
    public long getRunSeed() { return layout.seed; }
    public String getSeedLabel() { return String.format("#%06X", layout.seed & 0xFFFFFFL); }
    public List<String> getChosenModules() { return layout.chosenModules; }
    public float getBossArenaMinX() { return layout.bossArenaMinX; }
    public float getBossArenaMaxX() { return layout.bossArenaMaxX; }
    public float getBossCamX() { return layout.bossCamX; }
    public float getBossCamY() { return layout.bossCamY; }
    public float getBossZoom() { return layout.bossZoom; }
}
