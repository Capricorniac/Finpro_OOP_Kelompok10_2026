package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.bosses.DoctorShadow;
import com.shatteringrealm.game.entities.bosses.PlagueDoctorBoss;
import com.shatteringrealm.game.entities.bosses.PlagueMinion;
import com.shatteringrealm.game.entities.bosses.PlagueSigil;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AnimatedGif;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.generation.PlagueStreetLevelGenerator;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

// level 2: seeded medieval black-plague cobblestone street, infected villagers, and The Doctor boss
public class PlagueStreetWorld extends GameWorld {

    public static final float FLOOR_Y = PLATFORM_HEIGHT;

    private final Difficulty difficulty;
    private final PlagueStreetLevelGenerator.GeneratedLayout layout;
    private PlagueDoctorBoss boss;
    private final List<DoctorShadow> shadows = new ArrayList<>();
    private final List<PlagueMinion> minions = new ArrayList<>();
    private final List<PlagueSigil> sigils = new ArrayList<>();
    private final Rectangle exitPortalBounds;

    private boolean bossArenaLocked = false;
    private boolean exitPortalActive = false;
    private float exitPortalAnimTimer = 0f;
    private float bgTime = 0f;

    public PlagueStreetWorld() {
        this(Difficulty.NORMAL, new Random().nextLong());
    }

    public PlagueStreetWorld(Difficulty difficulty) {
        this(difficulty, new Random().nextLong());
    }

    public PlagueStreetWorld(Difficulty difficulty, long seed) {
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

        this.layout = PlagueStreetLevelGenerator.generate(this, this.difficulty, seed);
        this.worldWidth = layout.worldWidth;
        this.exitPortalBounds = new Rectangle(layout.bossArenaMinX + 300f, FLOOR_Y, 36f, 54f);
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

    public void setBoss(PlagueDoctorBoss boss) {
        if (boss != null) {
            this.boss = boss;
            combatTargets.add(boss);
        }
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        bgTime += dt;
        if (exitPortalActive) {
            exitPortalAnimTimer += dt;
        }
    }

    public void updateEncounter(float dt, Player player, ProjectileManager pm) {
        if (!bossArenaLocked && player != null && player.getX() >= layout.bossArenaMinX + 28f) {
            bossArenaLocked = true;
            boss.activate();
            destroyEnemiesOutsideBossArena();
        }

        boss.updateBoss(dt, player, pm, shadows);

        for (DoctorShadow s : boss.drainSpawnedShadows()) {
            shadows.add(s);
            combatTargets.add(s);
        }
        for (PlagueMinion m : boss.drainSpawnedMinions()) {
            minions.add(m);
            combatTargets.add(m);
        }
        for (PlagueSigil sigil : boss.drainSpawnedSigils()) {
            sigils.add(sigil);
        }

        Iterator<DoctorShadow> shadowIt = shadows.iterator();
        while (shadowIt.hasNext()) {
            DoctorShadow s = shadowIt.next();
            if (!s.isActive()) {
                combatTargets.remove(s);
                shadowIt.remove();
            }
        }

        Iterator<PlagueMinion> minionIt = minions.iterator();
        while (minionIt.hasNext()) {
            PlagueMinion m = minionIt.next();
            if (!m.isActive()) {
                combatTargets.remove(m);
                minionIt.remove();
                continue;
            }
            m.updateMinion(dt, player);
            if (!m.isActive()) {
                combatTargets.remove(m);
                minionIt.remove();
            }
        }

        Iterator<PlagueSigil> sigilIt = sigils.iterator();
        while (sigilIt.hasNext()) {
            PlagueSigil sigil = sigilIt.next();
            sigil.update(dt);
            if (sigil.isFinished()) {
                sigilIt.remove();
            }
        }

        if (boss.isDefeated()) {
            exitPortalActive = true;
            for (DoctorShadow s : shadows) s.destroy();
            shadows.clear();
            for (PlagueMinion m : minions) m.destroy();
            minions.clear();
            sigils.clear();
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
        if (assets.isLoaded(AssetsManager.TEX_PLAGUE_COBBLE, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_PLAGUE_COBBLE);
        }
        return super.getFloorTileTexture();
    }

    @Override
    protected Texture getOneWayPlatformTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_PLAGUE_BALCONY, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_PLAGUE_BALCONY);
        }
        return super.getOneWayPlatformTexture();
    }

    @Override
    protected Texture getWallTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_PLAGUE_WALL, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_PLAGUE_WALL);
        }
        return super.getWallTileTexture();
    }

    @Override
    protected Color getFloorRimColor() {
        return new Color(0.36f, 0.48f, 0.38f, 1f);
    }

    @Override
    protected Color getOneWayRimColor() {
        return new Color(0.52f, 0.56f, 0.64f, 1f);
    }

    @Override
    protected Color getWallRimColor() {
        return new Color(0.42f, 0.44f, 0.52f, 1f);
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr, SpriteBatch batch) {
        super.renderWorldDetails(sr);
        if (!exitPortalActive) return;

        AnimatedGif portalAnim = (batch != null) ? AssetsManager.getInstance().getPortalAnimation() : null;
        TextureRegion frame = (portalAnim != null)
            ? portalAnim.getOpeningAndLoopFrame(exitPortalAnimTimer, 9)
            : null;
        if (frame != null) {
            float drawW = 64f;
            float drawH = 64f;
            float drawX = exitPortalBounds.x + (exitPortalBounds.width - drawW) * 0.5f;
            float drawY = exitPortalBounds.y - 1f;
            batch.begin();
            batch.setColor(1f, 0.52f, 0.62f, 1f);
            batch.draw(frame, drawX, drawY, drawW, drawH);
            batch.setColor(Color.WHITE);
            batch.end();
        } else if (sr != null) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            float pulse = 0.78f + 0.22f * (float) Math.sin(bgTime * 5f);
            sr.setColor(0.65f * pulse, 0.12f, 0.22f * pulse, 1f);
            sr.rect(exitPortalBounds.x, exitPortalBounds.y, exitPortalBounds.width, exitPortalBounds.height);
            sr.setColor(1f, 0.45f, 0.55f, 1f);
            sr.rect(exitPortalBounds.x + 8f, exitPortalBounds.y + 8f,
                exitPortalBounds.width - 16f, exitPortalBounds.height - 16f);
            sr.end();
        }
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr) {
        renderWorldDetails(sr, null);
    }

    @Override
    public void renderSprites(SpriteBatch batch) {
        super.renderSprites(batch);
        if (batch == null) return;
        for (PlagueSigil sigil : sigils) {
            if (sigil.hasSprite()) {
                sigil.renderSprite(batch);
            }
        }
    }

    @Override
    public void renderTelegraphs(ShapeRenderer sr) {
        super.renderTelegraphs(sr);
        for (PlagueMinion m : minions) {
            if (m.isActive()) m.renderTelegraphs(sr);
        }
        for (PlagueSigil sigil : sigils) {
            sigil.renderDebug(sr);
        }
    }

    @Override
    public void renderBackground(ShapeRenderer sr, SpriteBatch batch, float camX, float camY, float viewW, float viewH) {
        AssetsManager assets = AssetsManager.getInstance();
        Texture skyTex = (batch != null && assets.isLoaded(AssetsManager.TEX_PLAGUE_SKY_BG, Texture.class))
            ? assets.getTexture(AssetsManager.TEX_PLAGUE_SKY_BG)
            : null;
        TextureRegion houseTex = (batch != null) ? assets.getSingleRegion(AssetsManager.TEX_PLAGUE_HOUSE) : null;
        TextureRegion[] lampFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_PLAGUE_LAMP, 4) : null;
        TextureRegion[] wispFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_MIASMA_WISP, 4) : null;

        if (batch != null && (skyTex != null || houseTex != null || lampFrames != null)) {
            batch.begin();
            if (skyTex != null) {
                // Seamless horizontal parallax sized generously so boss zoom-out (1.28x) stays edge-to-edge
                float drawW = viewW * 1.45f;
                float drawH = viewH * 1.45f;
                float left = camX - drawW * 0.5f;
                float bottom = Math.max(0f, camY - drawH * 0.5f);
                float parallaxOffset = (camX * 0.14f) / 960f;
                float uSpan = drawW / 960f;
                batch.setColor(0.92f, 0.94f, 0.96f, 1f);
                batch.draw(skyTex, left, bottom, drawW, drawH,
                    parallaxOffset, 1f, parallaxOffset + uSpan, 0f);
                batch.setColor(Color.WHITE);
            }

            // Gothic half-timbered street townhouses & flickering streetlamps
            for (float sx = 90f; sx < worldWidth - 100f; sx += 250f) {
                if (houseTex != null) {
                    batch.setColor(0.78f, 0.78f, 0.85f, 1f);
                    batch.draw(houseTex, sx, FLOOR_Y, 80f, 120f);
                    batch.setColor(Color.WHITE);
                }
                if (lampFrames != null && lampFrames.length > 0) {
                    int lIdx = Math.floorMod((int) (bgTime * 5f + sx * 0.04f), lampFrames.length);
                    batch.draw(lampFrames[lIdx], sx + 98f, FLOOR_Y, 18f, 54f);
                }
            }

            // Low creeping green ground miasma fog wisps around street & Cathedral Square
            if (wispFrames != null && wispFrames.length > 0) {
                for (float wx = 320f; wx < layout.bossArenaMinX - 80f; wx += 370f) {
                    int wIdx = Math.floorMod((int) (bgTime * 5f + wx * 0.05f), wispFrames.length);
                    batch.setColor(0.85f, 1f, 0.82f, 0.68f);
                    batch.draw(wispFrames[wIdx], wx, FLOOR_Y + 1f, 22f, 40f);
                }
                float[] arenaWisps = { layout.bossArenaMinX + 75f, layout.bossArenaMaxX - 85f };
                for (float wx : arenaWisps) {
                    int wIdx = Math.floorMod((int) (bgTime * 5f + wx * 0.05f), wispFrames.length);
                    batch.setColor(0.85f, 1f, 0.82f, 0.68f);
                    batch.draw(wispFrames[wIdx], wx, FLOOR_Y + 1f, 22f, 40f);
                }
                batch.setColor(Color.WHITE);
            }
            batch.end();
            if (skyTex != null) {
                return;
            }
        }

        renderBackground(sr, camX, camY, viewW, viewH);
    }

    @Override
    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // dark medieval plague night sky
        sr.setColor(0.06f, 0.07f, 0.10f, 1f);
        sr.rect(0f, 0f, worldWidth, worldHeight);

        // distant gothic rooftops & cathedral spires
        sr.setColor(0.10f, 0.11f, 0.15f, 1f);
        for (float bx = 0f; bx < worldWidth; bx += 220f) {
            sr.rect(bx, FLOOR_Y, 130f, 130f);
            sr.rect(bx + 25f, FLOOR_Y + 130f, 70f, 44f);
            sr.rect(bx + 150f, FLOOR_Y, 60f, 175f);
        }

        // medieval timber houses, amber plague windows & streetlamps
        for (float sx = 120f; sx < worldWidth; sx += 260f) {
            sr.setColor(0.16f, 0.14f, 0.16f, 1f);
            sr.rect(sx, FLOOR_Y, 96f, 105f);

            // warm candlelit window
            float flicker = 0.80f + 0.20f * (float) Math.sin(bgTime * 4.5f + sx);
            sr.setColor(0.90f * flicker, 0.62f * flicker, 0.22f * flicker, 1f);
            sr.rect(sx + 18f, FLOOR_Y + 52f, 14f, 18f);
            sr.rect(sx + 62f, FLOOR_Y + 52f, 14f, 18f);

            // iron streetlamp with green-amber miasma glow
            sr.setColor(0.24f, 0.25f, 0.28f, 1f);
            sr.rect(sx + 128f, FLOOR_Y, 4f, 64f);
            sr.setColor(0.65f * flicker, 0.85f * flicker, 0.35f * flicker, 1f);
            sr.rect(sx + 125f, FLOOR_Y + 64f, 10f, 10f);
        }

        // cobblestone street pattern along the ground
        sr.setColor(0.28f, 0.28f, 0.32f, 1f);
        for (float cx = 0f; cx < worldWidth; cx += 22f) {
            sr.rect(cx + 2f, 2f, 16f, 7f);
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
            return "Cathedral Square - Sanctum of The Doctor";
        }
        return "Plague Quarter - Cobblestone Street";
    }

    public PlagueDoctorBoss getBoss() { return boss; }
    public List<DoctorShadow> getShadows() { return shadows; }
    public List<PlagueMinion> getMinions() { return minions; }
    public List<PlagueSigil> getSigils() { return sigils; }
    @Override
    public boolean isBossArenaLocked() { return bossArenaLocked; }
    @Override
    public boolean isInsideBossArena(float x, float y) {
        return x >= layout.bossArenaMinX && x <= layout.bossArenaMaxX;
    }
    public boolean isExitPortalActive() { return exitPortalActive; }
    public Rectangle getExitPortalBounds() { return exitPortalBounds; }
    public boolean isNearExitPortal(Player player) {
        return exitPortalActive && player != null && player.getBounds().overlaps(exitPortalBounds);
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
