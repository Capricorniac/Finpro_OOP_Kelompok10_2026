package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.TrainingDummy;
import com.shatteringrealm.game.entities.bosses.BossSpec;
import com.shatteringrealm.game.entities.bosses.ErlangShenBoss;
import com.shatteringrealm.game.entities.bosses.ShadowClone;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.enemies.EnemySpec;
import com.shatteringrealm.game.entities.enemies.EnemyType;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.DestructiblePropSpec;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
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

// level 1: chinese temple awakening courtyard, controls tutorial, mythology enemies, and Erlang Shen boss
public class ChineseTempleWorld extends GameWorld {

    public static final float FLOOR_Y = PLATFORM_HEIGHT;
    private static final float TUTORIAL_END_X = 920f;
    private static final float BOSS_ARENA_MIN_X = 1920f;
    private static final float BOSS_ARENA_MAX_X = 2540f;

    private final Difficulty difficulty;
    private final ErlangShenBoss boss;
    private final TrainingDummy tutorialDummy;
    private final List<ShadowClone> shadowClones = new ArrayList<>();
    private final List<FallingStrikeHazard> fallingStones = new ArrayList<>();
    private final Rectangle exitPortalBounds;

    private boolean bossArenaLocked = false;
    private boolean exitPortalActive = false;
    private float exitPortalAnimTimer = 0f;
    private float bgTime = 0f;

    // tutorial milestone tracking
    private boolean tutorialMoved = false;
    private boolean tutorialDashed = false;
    private boolean tutorialRolled = false;
    private boolean tutorialAttacked = false;
    private boolean tutorialWallJumped = false;

    public ChineseTempleWorld(Difficulty difficulty) {
        platforms.clear();
        combatTargets.clear();
        hazards.clear();
        jumpPads.clear();
        healthOrbs.clear();
        enemies.clear();

        this.difficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.worldWidth = 2600f;
        this.worldHeight = 420f;
        this.groundY = 0f;
        this.spawnX = 56f;
        this.spawnY = FLOOR_Y;

        // continuous temple stone floor + right sanctum boundary wall
        platforms.add(new Platform(0f, 0f, worldWidth, FLOOR_Y, false));
        platforms.add(new Platform(BOSS_ARENA_MAX_X, FLOOR_Y, 24f, 340f, false));

        // zone 1: tutorial stations (move, dash, roll, attack dummy, wall jump shaft)
        platforms.add(new Platform(250f, FLOOR_Y, 36f, 20f, false)); // dash hurdle step
        platforms.add(new Platform(395f, 52f, 84f, 14f, true)); // decorative temple beam above roll zone
        tutorialDummy = new TrainingDummy(555f, FLOOR_Y);
        combatTargets.add(tutorialDummy);

        // wall-jump shaft leading to Zone 2
        platforms.add(new Platform(745f, 44f, 16f, 102f, false));
        platforms.add(new Platform(825f, FLOOR_Y, 16f, 142f, false));
        platforms.add(new Platform(825f, 154f, 95f, 12f, true));
        platforms.add(new Platform(945f, 104f, 70f, 10f, true));
        platforms.add(new Platform(1035f, 56f, 70f, 10f, true));

        // zone 2: spirit courtyard with reusable mythology EnemySpec variants
        EnemySpec terracottaGuard = EnemyType.MELEE_BRUISER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/terracotta_guard.png", 4))
            .withName("Terracotta Guard")
            .withMaxHp(90)
            .withAttackDamage(20)
            .withBodyColor(new Color(0.62f, 0.36f, 0.24f, 1f));

        EnemySpec talismanAcolyte = EnemyType.SPREAD_SHOOTER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/talisman_acolyte.png", 4))
            .withName("Talisman Acolyte")
            .withMaxHp(55)
            .withAttackDamage(14)
            .withBodyColor(new Color(0.24f, 0.68f, 0.54f, 1f));

        EnemySpec lanternWisp = EnemyType.RING_DRONE.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/lantern_wisp.png", 4))
            .withName("Lantern Wisp")
            .withMaxHp(48)
            .withAttackDamage(12)
            .withBodyColor(new Color(0.92f, 0.34f, 0.22f, 1f));

        EnemySpec stoneLion = EnemyType.HEAVY_BOMBARDIER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/stone_lion.png", 4))
            .withName("Stone Lion Guardian")
            .withMaxHp(110)
            .withAttackDamage(20)
            .withBodyColor(new Color(0.46f, 0.54f, 0.50f, 1f));

        platforms.add(new Platform(1180f, 64f, 110f, 10f, true));
        platforms.add(new Platform(1420f, 82f, 120f, 10f, true));
        platforms.add(new Platform(1650f, 64f, 110f, 10f, true));

        addEnemy(EnemyFactory.createEnemy(terracottaGuard, 1130f, FLOOR_Y, 1040f, 1340f));
        addEnemy(EnemyFactory.createEnemy(talismanAcolyte, 1220f, 74f, 1180f, 1290f));
        addEnemy(EnemyFactory.createEnemy(lanternWisp, 1460f, 145f, 1320f, 1620f));
        addEnemy(EnemyFactory.createEnemy(stoneLion, 1660f, FLOOR_Y, 1520f, 1820f));
        addEnemy(EnemyFactory.createEnemy(talismanAcolyte, 1690f, 74f, 1650f, 1760f));

        TimedHazardSpec spiritFlame = TimedHazardSpec.jetEmitter(EntitySprite.ofStrip("textures/hazards/spirit_flame.png", 4))
            .withSize(24f, 64f)
            .withDamage(16)
            .withAccentColor(Color.SCARLET);
        hazards.add(new TimedHazard(spiritFlame, 1360f, FLOOR_Y, 0.0f));
        hazards.add(new TimedHazard(spiritFlame, 1560f, FLOOR_Y, 1.4f));

        DestructiblePropSpec incenseUrn = DestructiblePropSpec.explosive(EntitySprite.ofStrip("textures/props/incense_urn.png", 3))
            .withName("Incense Urn")
            .withBlast(74f, 55)
            .withBodyColor(new Color(0.75f, 0.25f, 0.18f, 1f));
        DestructiblePropSpec jadeOffering = DestructiblePropSpec.supplyDrop(EntitySprite.ofStrip("textures/props/jade_offering.png", 3))
            .withName("Jade Offering")
            .withHealAmount(30)
            .withBodyColor(new Color(0.25f, 0.65f, 0.45f, 1f));
        combatTargets.add(new DestructibleProp(incenseUrn, 1280f, FLOOR_Y));
        combatTargets.add(new DestructibleProp(jadeOffering, 1850f, FLOOR_Y));

        jumpPads.add(new JumpPad(1395f, FLOOR_Y, 26f, 8f, 460f, EntitySprite.ofStrip("textures/props/wind_talisman_pad.png", 3)));

        // zone 3: sanctum of Erlang Shen
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 70f, 64f, 96f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 454f, 64f, 96f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 230f, 110f, 160f, 10f, true));

        BossSpec erlangSpec = BossSpec.erlangShen(this.difficulty, EntitySprite.ofStrip("textures/bosses/erlang_shen.png", 2))
            .withSummonSprite(EntitySprite.ofStrip("textures/bosses/erlang_shadow.png", 4))
            .withStrikeSprite(EntitySprite.ofStrip("textures/hazards/heavenly_stone.png", 3));
        this.boss = new ErlangShenBoss(
            erlangSpec,
            BOSS_ARENA_MIN_X + 510f, FLOOR_Y,
            BOSS_ARENA_MIN_X, BOSS_ARENA_MAX_X
        );
        combatTargets.add(this.boss);

        float portalX = (BOSS_ARENA_MIN_X + BOSS_ARENA_MAX_X) * 0.5f - 18f;
        this.exitPortalBounds = new Rectangle(portalX, FLOOR_Y, 36f, 54f);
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

    public void updateTutorialProgress(Player player) {
        if (player == null) return;
        if (Math.abs(player.getX() - spawnX) > 28f) tutorialMoved = true;
        if (player.isDashing()) tutorialDashed = true;
        if (player.isRolling()) tutorialRolled = true;
        if (player.hasWeapon() && player.getWeapon().isAttacking()) {
            tutorialAttacked = true;
        }
        if (player.isWallSliding() || (player.getX() >= 820f && player.getY() >= 140f)) {
            tutorialWallJumped = true;
        }
    }

    public void updateEncounter(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
        // lock boss arena once player steps into the sanctum
        if (!bossArenaLocked && player != null && player.getX() >= BOSS_ARENA_MIN_X + 28f) {
            bossArenaLocked = true;
            boss.activate();
            destroyEnemiesOutsideBossArena();
        }

        boss.updateBoss(dt, player, pm);

        if (boss.consumePendingPhase2Transition()) {
            // clear lingering phase 1 clones and projectiles on phase transition
            for (ShadowClone clone : shadowClones) {
                clone.destroy();
            }
            shadowClones.clear();
            if (pm != null) {
                pm.clear();
            }
        }

        for (ShadowClone newClone : boss.drainSpawnedClones()) {
            shadowClones.add(newClone);
            combatTargets.add(newClone);
        }
        for (FallingStrikeHazard newStrike : boss.drainSpawnedStrikes()) {
            fallingStones.add(newStrike);
        }

        Iterator<ShadowClone> cloneIt = shadowClones.iterator();
        while (cloneIt.hasNext()) {
            ShadowClone clone = cloneIt.next();
            if (!clone.isActive()) {
                combatTargets.remove(clone);
                cloneIt.remove();
                continue;
            }
            clone.updateClone(dt, player);
            if (!clone.isActive()) {
                combatTargets.remove(clone);
                cloneIt.remove();
            }
        }

        Iterator<FallingStrikeHazard> strikeIt = fallingStones.iterator();
        while (strikeIt.hasNext()) {
            FallingStrikeHazard strike = strikeIt.next();
            strike.update(dt);
            if (strike.isFinished()) {
                strikeIt.remove();
            }
        }

        if (boss.isDefeated() && !exitPortalActive) {
            exitPortalActive = true;
            for (ShadowClone clone : shadowClones) {
                clone.destroy();
            }
            shadowClones.clear();
            fallingStones.clear();
            if (pm != null) {
                pm.clear();
            }
        }
    }

    @Override
    protected boolean useStoneTilePlatforms() {
        return true;
    }

    @Override
    protected Texture getFloorTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_TEMPLE_FLOOR, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_TEMPLE_FLOOR);
        }
        return super.getFloorTileTexture();
    }

    @Override
    protected Texture getOneWayPlatformTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_TEMPLE_PLATFORM, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_TEMPLE_PLATFORM);
        }
        return super.getOneWayPlatformTexture();
    }

    @Override
    protected Texture getWallTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_TEMPLE_WALL, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_TEMPLE_WALL);
        }
        return super.getWallTileTexture();
    }

    @Override
    protected Color getFloorRimColor() {
        return new Color(0.28f, 0.52f, 0.44f, 1f);
    }

    @Override
    protected Color getOneWayRimColor() {
        return new Color(0.85f, 0.65f, 0.22f, 1f);
    }

    @Override
    protected Color getWallRimColor() {
        return new Color(0.75f, 0.55f, 0.20f, 1f);
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr, SpriteBatch batch) {
        super.renderWorldDetails(sr);

        AssetsManager assets = AssetsManager.getInstance();
        AnimatedGif portalAnim = (batch != null) ? assets.getPortalAnimation() : null;
        TextureRegion portalFrame = (exitPortalActive && portalAnim != null)
            ? portalAnim.getOpeningAndLoopFrame(exitPortalAnimTimer, 9)
            : null;
        TextureRegion signpostRegion = (batch != null)
            ? assets.getSingleRegion(AssetsManager.TEX_TEMPLE_SIGNPOST)
            : null;

        float[] signXs = { 80f, 220f, 385f, 520f, 705f };

        // fallback wooden tutorial signposts & fallback Level 2 exit portal
        if (signpostRegion == null || (exitPortalActive && portalFrame == null)) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            if (signpostRegion == null) {
                for (float sx : signXs) {
                    sr.setColor(0.32f, 0.20f, 0.12f, 1f);
                    sr.rect(sx - 2f, FLOOR_Y, 4f, 24f);
                    sr.setColor(0.54f, 0.34f, 0.18f, 1f);
                    sr.rect(sx - 12f, FLOOR_Y + 20f, 24f, 12f);
                }
            }
            if (exitPortalActive && portalFrame == null) {
                float pulse = 0.78f + 0.22f * (float) Math.sin(bgTime * 5f);
                sr.setColor(0.45f * pulse, 0.15f, 0.85f * pulse, 1f);
                sr.rect(exitPortalBounds.x, exitPortalBounds.y, exitPortalBounds.width, exitPortalBounds.height);
                sr.setColor(0.85f, 0.65f, 1f, 1f);
                sr.rect(exitPortalBounds.x + 8f, exitPortalBounds.y + 8f,
                    exitPortalBounds.width - 16f, exitPortalBounds.height - 16f);
            }
            sr.end();
        }

        if (batch != null && (signpostRegion != null || portalFrame != null)) {
            batch.begin();
            if (signpostRegion != null) {
                for (float sx : signXs) {
                    batch.draw(signpostRegion, sx - 14f, FLOOR_Y, 28f, 28f);
                }
            }
            if (portalFrame != null) {
                float drawW = 64f;
                float drawH = 64f;
                float drawX = exitPortalBounds.x + (exitPortalBounds.width - drawW) * 0.5f;
                float drawY = exitPortalBounds.y - 1f;
                batch.draw(portalFrame, drawX, drawY, drawW, drawH);
            }
            batch.end();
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
        for (FallingStrikeHazard strike : fallingStones) {
            if (strike.hasSprite()) {
                strike.renderSprite(batch);
            }
        }
    }

    @Override
    public void renderTelegraphs(ShapeRenderer sr) {
        super.renderTelegraphs(sr);
        if (boss.isActive()) {
            boss.renderTelegraphs(sr);
        }
        for (ShadowClone clone : shadowClones) {
            if (clone.isActive()) {
                clone.renderTelegraphs(sr);
            }
        }
        for (FallingStrikeHazard strike : fallingStones) {
            strike.renderDebug(sr);
        }
    }

    @Override
    public void renderBackground(ShapeRenderer sr, SpriteBatch batch, float camX, float camY, float viewW, float viewH) {
        AssetsManager assets = AssetsManager.getInstance();
        Texture skyTex = (batch != null && assets.isLoaded(AssetsManager.TEX_TEMPLE_BG, Texture.class))
            ? assets.getTexture(AssetsManager.TEX_TEMPLE_BG)
            : null;
        TextureRegion pillarTex = (batch != null) ? assets.getSingleRegion(AssetsManager.TEX_TEMPLE_PILLAR) : null;
        TextureRegion[] lanternFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_TEMPLE_LANTERN, 4) : null;
        TextureRegion[] smokeFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_INCENSE_SMOKE, 4) : null;

        if (batch != null && (skyTex != null || pillarTex != null || lanternFrames != null)) {
            batch.begin();
            if (skyTex != null) {
                // Seamless horizontal parallax sized generously so boss zoom-out (1.28x) stays edge-to-edge
                float drawW = viewW * 1.45f;
                float drawH = viewH * 1.45f;
                float left = camX - drawW * 0.5f;
                float bottom = Math.max(0f, camY - drawH * 0.5f);
                float parallaxOffset = (camX * 0.15f) / 960f;
                float uSpan = drawW / 960f;
                batch.setColor(0.88f, 0.88f, 0.94f, 1f);
                batch.draw(skyTex, left, bottom, drawW, drawH,
                    parallaxOffset, 1f, parallaxOffset + uSpan, 0f);
                batch.setColor(Color.WHITE);
            }

            // Courtyard & Sanctum pillars + swaying lit lanterns
            for (float px = 140f; px < worldWidth; px += 220f) {
                if (pillarTex != null) {
                    batch.setColor(0.84f, 0.84f, 0.88f, 1f);
                    batch.draw(pillarTex, px - 6f, FLOOR_Y, 28f, 212f);
                    batch.setColor(Color.WHITE);
                }
                if (lanternFrames != null && lanternFrames.length > 0) {
                    int lIdx = Math.floorMod((int) (bgTime * 5f + px * 0.03f), lanternFrames.length);
                    batch.draw(lanternFrames[lIdx], px + 32f, 178f, 16f, 24f);
                }
            }

            // Animated rising incense smoke wisps at tutorial altar, spirit courtyard & boss sanctum
            if (smokeFrames != null && smokeFrames.length > 0) {
                float[] smokeXs = { 120f, 1110f, 1848f, BOSS_ARENA_MIN_X + 60f, BOSS_ARENA_MAX_X - 75f };
                for (float sx : smokeXs) {
                    int sIdx = Math.floorMod((int) (bgTime * 6f + sx * 0.05f), smokeFrames.length);
                    batch.setColor(0.85f, 1f, 0.95f, 0.72f);
                    batch.draw(smokeFrames[sIdx], sx, FLOOR_Y + 4f, 18f, 38f);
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

        // warm temple twilight sky
        sr.setColor(0.11f, 0.08f, 0.14f, 1f);
        sr.rect(0f, 0f, worldWidth, worldHeight);

        // distant mountain silhouettes
        sr.setColor(0.16f, 0.12f, 0.20f, 1f);
        for (float mx = 0f; mx < worldWidth; mx += 280f) {
            sr.rect(mx, FLOOR_Y, 160f, 140f);
            sr.rect(mx + 60f, FLOOR_Y + 140f, 90f, 65f);
        }

        // crimson lacquered temple pillars & gold roof eaves
        for (float px = 140f; px < worldWidth; px += 220f) {
            sr.setColor(0.44f, 0.10f, 0.12f, 1f);
            sr.rect(px, FLOOR_Y, 16f, 220f);
            sr.setColor(0.76f, 0.56f, 0.18f, 1f);
            sr.rect(px - 10f, 212f, 36f, 8f);

            // warm hanging paper lantern
            float glow = 0.85f + 0.15f * (float) Math.sin(bgTime * 4f + px);
            sr.setColor(0.95f * glow, 0.42f * glow, 0.12f * glow, 1f);
            sr.rect(px + 34f, 182f, 12f, 16f);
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
            return "Jade Sanctum - Altar of Erlang Shen";
        }
        if (playerX < TUTORIAL_END_X) {
            return "Jade Temple - Awakening Courtyard";
        }
        return "Jade Temple - Spirit Courtyard";
    }

    public boolean isNearExitPortal(Player player) {
        if (!exitPortalActive || player == null) return false;
        return player.getBounds().overlaps(exitPortalBounds);
    }

    public ErlangShenBoss getBoss() { return boss; }
    public List<ShadowClone> getShadowClones() { return shadowClones; }
    public List<FallingStrikeHazard> getFallingStones() { return fallingStones; }
    @Override
    public boolean isBossArenaLocked() { return bossArenaLocked; }
    @Override
    public boolean isInsideBossArena(float x, float y) {
        return x >= BOSS_ARENA_MIN_X && x <= BOSS_ARENA_MAX_X;
    }
    public boolean isExitPortalActive() { return exitPortalActive; }
    public Rectangle getExitPortalBounds() { return exitPortalBounds; }
    public float getBossCamX() { return (BOSS_ARENA_MIN_X + BOSS_ARENA_MAX_X) * 0.5f; }
    public float getBossCamY() { return 185f; }
    public float getBossZoom() { return 1.28f; }
    public boolean isTutorialMoved() { return tutorialMoved; }
    public boolean isTutorialDashed() { return tutorialDashed; }
    public boolean isTutorialRolled() { return tutorialRolled; }
    public boolean isTutorialAttacked() { return tutorialAttacked; }
    public boolean isTutorialWallJumped() { return tutorialWallJumped; }
}
