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
import com.shatteringrealm.game.entities.bosses.PlagueDoctorSpec;
import com.shatteringrealm.game.entities.bosses.PlagueMinion;
import com.shatteringrealm.game.entities.bosses.PlagueSigil;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.enemies.EnemySpec;
import com.shatteringrealm.game.entities.enemies.EnemyType;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.DestructiblePropSpec;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.hazards.TimedHazardSpec;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AnimatedGif;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.world.GameWorld;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// level 3: medieval black-plague cobblestone street, infected villagers, and The Doctor boss
public class PlagueStreetWorld extends GameWorld {

    public static final float FLOOR_Y = PLATFORM_HEIGHT;
    private static final float BOSS_ARENA_MIN_X = 1840f;
    private static final float BOSS_ARENA_MAX_X = 2480f;

    private final Difficulty difficulty;
    private final PlagueDoctorBoss boss;
    private final List<DoctorShadow> shadows = new ArrayList<>();
    private final List<PlagueMinion> minions = new ArrayList<>();
    private final List<PlagueSigil> sigils = new ArrayList<>();
    private final Rectangle exitPortalBounds;

    private boolean bossArenaLocked = false;
    private boolean exitPortalActive = false;
    private float exitPortalAnimTimer = 0f;
    private float bgTime = 0f;

    public PlagueStreetWorld(Difficulty difficulty) {
        platforms.clear();
        combatTargets.clear();
        hazards.clear();
        jumpPads.clear();
        healthOrbs.clear();
        enemies.clear();

        this.difficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.worldWidth = 2520f;
        this.worldHeight = 420f;
        this.groundY = 0f;
        this.spawnX = 52f;
        this.spawnY = FLOOR_Y;
        this.exitPortalBounds = new Rectangle(BOSS_ARENA_MIN_X + 300f, FLOOR_Y, 36f, 54f);

        // cobblestone floor + cathedral square right boundary
        platforms.add(new Platform(0f, 0f, worldWidth, FLOOR_Y, false));
        platforms.add(new Platform(BOSS_ARENA_MAX_X, FLOOR_Y, 24f, 340f, false));

        // zone 1: cobblestone street (rooftops, gallows balconies, infected villagers & plague cultists)
        EnemySpec infectedVillager = EnemyType.MELEE_BRUISER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/infected_villager.png", 4))
            .withName("Infected Villager")
            .withMaxHp(48)
            .withMoveSpeed(88f)
            .withAttackDamage(14)
            .withInflictsBleed(true)
            .withBodyColor(new Color(0.42f, 0.50f, 0.36f, 1f));

        EnemySpec plagueAcolyte = EnemyType.SPREAD_SHOOTER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/plague_cultist.png", 4))
            .withName("Plague Cultist")
            .withMaxHp(60)
            .withAttackDamage(16)
            .withBodyColor(new Color(0.24f, 0.34f, 0.28f, 1f));

        EnemySpec carrionWisp = EnemyType.RING_DRONE.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/carrion_wisp.png", 4))
            .withName("Carrion Miasma")
            .withMaxHp(50)
            .withAttackDamage(14)
            .withBodyColor(new Color(0.55f, 0.78f, 0.30f, 1f));

        EnemySpec plagueBrute = EnemyType.HEAVY_BOMBARDIER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/plague_brute.png", 4))
            .withName("Plague Apothecary")
            .withMaxHp(120)
            .withAttackDamage(22)
            .withBodyColor(new Color(0.32f, 0.26f, 0.36f, 1f));

        platforms.add(new Platform(260f, 58f, 110f, 10f, true));
        platforms.add(new Platform(520f, 74f, 130f, 10f, true));
        platforms.add(new Platform(820f, 62f, 120f, 10f, true));
        platforms.add(new Platform(1120f, 82f, 140f, 10f, true));
        platforms.add(new Platform(1460f, 66f, 130f, 10f, true));

        addEnemy(EnemyFactory.createEnemy(infectedVillager, 220f, FLOOR_Y, 130f, 380f));
        addEnemy(EnemyFactory.createEnemy(infectedVillager, 420f, FLOOR_Y, 310f, 560f));
        addEnemy(EnemyFactory.createEnemy(plagueAcolyte, 565f, 84f, 520f, 650f));
        addEnemy(EnemyFactory.createEnemy(infectedVillager, 740f, FLOOR_Y, 620f, 900f));
        addEnemy(EnemyFactory.createEnemy(carrionWisp, 860f, 132f, 720f, 1020f));
        addEnemy(EnemyFactory.createEnemy(plagueAcolyte, 1165f, 92f, 1120f, 1260f));
        addEnemy(EnemyFactory.createEnemy(plagueBrute, 1320f, FLOOR_Y, 1200f, 1520f));
        addEnemy(EnemyFactory.createEnemy(infectedVillager, 1560f, FLOOR_Y, 1440f, 1740f));
        addEnemy(EnemyFactory.createEnemy(carrionWisp, 1660f, 138f, 1520f, 1790f));

        TimedHazardSpec miasmaVent = TimedHazardSpec.jetEmitter(EntitySprite.ofStrip("textures/hazards/miasma_vent.png", 4))
            .withSize(26f, 68f)
            .withDamage(18)
            .withAccentColor(Color.LIME);
        hazards.add(new TimedHazard(miasmaVent, 660f, FLOOR_Y, 0.0f));
        hazards.add(new TimedHazard(miasmaVent, 1040f, FLOOR_Y, 1.3f));

        DestructiblePropSpec plagueCask = DestructiblePropSpec.explosive(EntitySprite.ofStrip("textures/props/plague_cask.png", 3))
            .withName("Alchemical Cask")
            .withBlast(76f, 60)
            .withBodyColor(new Color(0.32f, 0.56f, 0.28f, 1f));
        DestructiblePropSpec tonicChest = DestructiblePropSpec.supplyDrop(EntitySprite.ofStrip("textures/props/apothecary_chest.png", 3))
            .withName("Apothecary Chest")
            .withHealAmount(35);
        combatTargets.add(new DestructibleProp(plagueCask, 490f, FLOOR_Y));
        combatTargets.add(new DestructibleProp(plagueCask, 1380f, FLOOR_Y));
        combatTargets.add(new DestructibleProp(tonicChest, 1760f, FLOOR_Y));

        jumpPads.add(new JumpPad(1080f, FLOOR_Y, 26f, 8f, 470f, EntitySprite.ofStrip("textures/props/cobble_spring.png", 3)));

        // zone 2: cathedral square arena for The Doctor (side platforms reach FLOAT_LEFT/FLOAT_RIGHT)
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 55f, 64f, 105f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 480f, 64f, 105f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 245f, 106f, 150f, 10f, true));

        PlagueDoctorSpec doctorSpec = PlagueDoctorSpec.theDoctor(
            this.difficulty, EntitySprite.ofStrip("textures/bosses/plague_doctor.png", 2)
        ).withMinionSprites(
            EntitySprite.ofStrip("textures/bosses/doctor_shadow.png", 2),
            EntitySprite.ofStrip("textures/bosses/infected_dragon.png", 4),
            EntitySprite.ofStrip("textures/enemies/infected_villager.png", 4)
        );
        this.boss = new PlagueDoctorBoss(doctorSpec, FLOOR_Y, BOSS_ARENA_MIN_X, BOSS_ARENA_MAX_X);
        combatTargets.add(this.boss);
    }

    private void addEnemy(Enemy enemy) {
        if (enemy != null) {
            enemies.add(enemy);
            combatTargets.add(enemy);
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
        if (!bossArenaLocked && player != null && player.getX() >= BOSS_ARENA_MIN_X + 28f) {
            bossArenaLocked = true;
            boss.activate();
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

            // Low creeping green ground miasma fog wisps around vents & Cathedral Square
            if (wispFrames != null && wispFrames.length > 0) {
                float[] wispXs = { 340f, 650f, 1030f, 1410f, 1850f, BOSS_ARENA_MIN_X + 75f, BOSS_ARENA_MAX_X - 85f };
                for (float wx : wispXs) {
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
        return bossArenaLocked ? (BOSS_ARENA_MIN_X + 2f) : 0f;
    }

    @Override
    public float getMaxPlayerX() {
        return bossArenaLocked ? (BOSS_ARENA_MAX_X - 2f) : worldWidth;
    }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (bossArenaLocked || playerX >= BOSS_ARENA_MIN_X) {
            return "Cathedral Square - Sanctum of The Doctor";
        }
        return "Plague Quarter - Cobblestone Street";
    }

    public PlagueDoctorBoss getBoss() { return boss; }
    public List<DoctorShadow> getShadows() { return shadows; }
    public List<PlagueMinion> getMinions() { return minions; }
    public List<PlagueSigil> getSigils() { return sigils; }
    public boolean isBossArenaLocked() { return bossArenaLocked; }
    public boolean isExitPortalActive() { return exitPortalActive; }
    public Rectangle getExitPortalBounds() { return exitPortalBounds; }
    public boolean isNearExitPortal(Player player) {
        return exitPortalActive && player != null && player.getBounds().overlaps(exitPortalBounds);
    }
    public float getBossCamX() { return (BOSS_ARENA_MIN_X + BOSS_ARENA_MAX_X) * 0.5f; }
    public float getBossCamY() { return 185f; }
    public float getBossZoom() { return 1.28f; }
}
