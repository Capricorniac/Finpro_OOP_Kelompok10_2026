package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.bosses.HeartBoss;
import com.shatteringrealm.game.entities.bosses.HeartBossSpec;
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
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.world.GameWorld;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

// level 4: grotesque organic flesh-and-rib corridor and The Heart bullet-hell final boss
public class GrotesqueHeartWorld extends GameWorld {

    public static final float FLOOR_Y = PLATFORM_HEIGHT;
    private static final float BOSS_ARENA_MIN_X = 1860f;
    private static final float BOSS_ARENA_MAX_X = 2520f;

    private final Difficulty difficulty;
    private final HeartBoss boss;
    private final List<Enemy> summonedEnemies = new ArrayList<>();
    private final List<FallingStrikeHazard> fleshyChunks = new ArrayList<>();

    private boolean bossArenaLocked = false;
    private float bgTime = 0f;

    public GrotesqueHeartWorld(Difficulty difficulty) {
        platforms.clear();
        combatTargets.clear();
        hazards.clear();
        jumpPads.clear();
        healthOrbs.clear();
        enemies.clear();

        this.difficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.worldWidth = 2560f;
        this.worldHeight = 420f;
        this.groundY = 0f;
        this.spawnX = 52f;
        this.spawnY = FLOOR_Y;

        // flesh floor + right chamber wall
        platforms.add(new Platform(0f, 0f, worldWidth, FLOOR_Y, false));
        platforms.add(new Platform(BOSS_ARENA_MAX_X, FLOOR_Y, 24f, 380f, false));

        // zone 1: grotesque bullet-hell corridor (x: 0..1860)
        float hpScale = switch (this.difficulty) {
            case EASY -> 0.80f;
            case HARD -> 1.25f;
            default -> 1.0f;
        };
        int dmgOffset = switch (this.difficulty) {
            case EASY -> -2;
            case HARD -> 4;
            default -> 0;
        };

        EnemySpec acidSpitter = EnemyType.SPREAD_SHOOTER.toSpec(EntitySprite.ofKey("textures/enemies/acid_spitter.png"))
            .withName("Acid Spitter")
            .withMaxHp(Math.max(20, Math.round(58 * hpScale)))
            .withAttackDamage(Math.max(8, 15 + dmgOffset))
            .withAttackCooldown(1.55f)
            .withBodyColor(new Color(0.62f, 0.85f, 0.24f, 1f));

        EnemySpec cystOrb = EnemyType.RING_DRONE.toSpec(EntitySprite.ofKey("textures/enemies/cyst_orb.png"))
            .withName("Cyst Orb")
            .withMaxHp(Math.max(20, Math.round(48 * hpScale)))
            .withAttackDamage(Math.max(8, 14 + dmgOffset))
            .withAttackCooldown(2.05f)
            .withBodyColor(new Color(0.88f, 0.34f, 0.56f, 1f));

        EnemySpec fleshCrawler = EnemyType.MELEE_BRUISER.toSpec(EntitySprite.ofKey("textures/enemies/flesh_crawler.png"))
            .withName("Flesh Crawler")
            .withMaxHp(Math.max(25, Math.round(62 * hpScale)))
            .withMoveSpeed(92f)
            .withAttackDamage(Math.max(8, 17 + dmgOffset))
            .withBodyColor(new Color(0.78f, 0.24f, 0.34f, 1f));

        EnemySpec bileBloater = EnemyType.KAMIKAZE_RUSHER.toSpec(EntitySprite.ofKey("textures/enemies/bile_bloater.png"))
            .withName("Bile Bloater")
            .withMaxHp(Math.max(15, Math.round(32 * hpScale)))
            .withMoveSpeed(120f)
            .withAttackDamage(Math.max(8, 17 + dmgOffset))
            .withBodyColor(new Color(0.72f, 0.78f, 0.22f, 1f));

        EnemySpec marrowBombardier = EnemyType.HEAVY_BOMBARDIER.toSpec(EntitySprite.ofKey("textures/enemies/marrow_bombardier.png"))
            .withName("Marrow Bombardier")
            .withMaxHp(Math.max(40, Math.round(92 * hpScale)))
            .withAttackDamage(Math.max(10, 19 + dmgOffset))
            .withAttackCooldown(2.15f)
            .withBodyColor(new Color(0.76f, 0.66f, 0.54f, 1f));

        // rib-bone one-way platforms through corridor
        platforms.add(new Platform(240f, 62f, 110f, 10f, true));
        platforms.add(new Platform(520f, 78f, 130f, 10f, true));
        platforms.add(new Platform(820f, 64f, 125f, 10f, true));
        platforms.add(new Platform(1120f, 84f, 140f, 10f, true));
        platforms.add(new Platform(1440f, 68f, 130f, 10f, true));
        platforms.add(new Platform(1660f, 94f, 105f, 10f, true));

        addEnemy(EnemyFactory.createEnemy(acidSpitter, 310f, FLOOR_Y, 200f, 430f));
        addEnemy(EnemyFactory.createEnemy(cystOrb, 580f, 90f, 480f, 740f));
        addEnemy(EnemyFactory.createEnemy(fleshCrawler, 690f, FLOOR_Y, 560f, 840f));
        addEnemy(EnemyFactory.createEnemy(bileBloater, 940f, FLOOR_Y, 820f, 1120f));
        addEnemy(EnemyFactory.createEnemy(acidSpitter, 1170f, 94f, 1100f, 1320f));
        addEnemy(EnemyFactory.createEnemy(cystOrb, 1380f, FLOOR_Y, 1240f, 1520f));
        addEnemy(EnemyFactory.createEnemy(marrowBombardier, 1590f, FLOOR_Y, 1440f, 1780f));
        addEnemy(EnemyFactory.createEnemy(fleshCrawler, 1700f, FLOOR_Y, 1540f, 1820f));

        TimedHazardSpec bileGeyser = TimedHazardSpec.jetEmitter(EntitySprite.ofKey("textures/hazards/bile_geyser.png"))
            .withDamage(16)
            .withAccentColor(new Color(0.68f, 0.90f, 0.22f, 1f));
        TimedHazardSpec tendrilBarrier = TimedHazardSpec.beamBarrier(EntitySprite.ofKey("textures/hazards/tendril_barrier.png"))
            .withDamage(20)
            .withAccentColor(new Color(0.88f, 0.18f, 0.28f, 1f));
        hazards.add(new TimedHazard(bileGeyser, 430f, FLOOR_Y, 0.2f));
        hazards.add(new TimedHazard(tendrilBarrier, 980f, FLOOR_Y, 1.0f));
        hazards.add(new TimedHazard(bileGeyser, 1320f, FLOOR_Y, 0.5f));

        DestructiblePropSpec pustule = DestructiblePropSpec.explosive(EntitySprite.ofKey("textures/props/volatile_pustule.png"))
            .withName("Volatile Pustule")
            .withBodyColor(new Color(0.84f, 0.24f, 0.32f, 1f));
        DestructiblePropSpec marrowSac = DestructiblePropSpec.supplyDrop(EntitySprite.ofKey("textures/props/marrow_sac.png"))
            .withName("Marrow Sac")
            .withHealAmount(40)
            .withBodyColor(new Color(0.82f, 0.68f, 0.54f, 1f));
        combatTargets.add(new DestructibleProp(pustule, 495f, FLOOR_Y));
        combatTargets.add(new DestructibleProp(pustule, 1370f, FLOOR_Y));
        combatTargets.add(new DestructibleProp(marrowSac, 1790f, FLOOR_Y));

        jumpPads.add(new JumpPad(1040f, FLOOR_Y, 26f, 8f, 470f, EntitySprite.ofKey("textures/props/flesh_spring.png")));

        // zone 2: sanctum of The Heart (two tiers of rib platforms + mobility pads around center heart)
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 60f, 66f, 110f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 490f, 66f, 110f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 265f, 74f, 130f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 145f, 122f, 110f, 10f, true));
        platforms.add(new Platform(BOSS_ARENA_MIN_X + 405f, 122f, 110f, 10f, true));

        jumpPads.add(new JumpPad(BOSS_ARENA_MIN_X + 36f, FLOOR_Y, 24f, 8f, 430f, EntitySprite.ofKey("textures/props/flesh_spring.png")));
        jumpPads.add(new JumpPad(BOSS_ARENA_MIN_X + 598f, FLOOR_Y, 24f, 8f, 430f, EntitySprite.ofKey("textures/props/flesh_spring.png")));

        HeartBossSpec heartSpec = HeartBossSpec.theHeart(
            this.difficulty, EntitySprite.ofKey("textures/bosses/the_heart.png")
        ).withMinionSprites(
            EntitySprite.ofKey("textures/hazards/fleshy_chunk.png"),
            EntitySprite.ofKey("textures/enemies/flesh_crawler.png")
        );
        this.boss = new HeartBoss(heartSpec, FLOOR_Y, BOSS_ARENA_MIN_X, BOSS_ARENA_MAX_X);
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
    }

    public void updateEncounter(float dt, Player player, ProjectileManager pm) {
        if (!bossArenaLocked && player != null && player.getX() >= BOSS_ARENA_MIN_X + 28f) {
            bossArenaLocked = true;
            boss.activate();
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
        return bossArenaLocked ? (BOSS_ARENA_MIN_X + 2f) : 0f;
    }

    @Override
    public float getMaxPlayerX() {
        return bossArenaLocked ? (BOSS_ARENA_MAX_X - 2f) : worldWidth;
    }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (bossArenaLocked || playerX >= BOSS_ARENA_MIN_X) {
            return "Viscera Sanctum - Core of The Heart";
        }
        return "Grotesque Mire - Fleshy Corridor";
    }

    public HeartBoss getBoss() { return boss; }
    public List<Enemy> getSummonedEnemies() { return summonedEnemies; }
    public List<FallingStrikeHazard> getFleshyChunks() { return fleshyChunks; }
    public boolean isBossArenaLocked() { return bossArenaLocked; }
    public float getBossCamX() { return (BOSS_ARENA_MIN_X + BOSS_ARENA_MAX_X) * 0.5f; }
    public float getBossCamY() { return 195f; }
    public float getBossZoom() { return 1.32f; }
}
