package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.enemies.EnemySpec;
import com.shatteringrealm.game.entities.enemies.EnemyType;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.hazards.FallingStrikeSpec;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.patterns.projectile.LinearMovementStrategy;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.systems.ProjectileManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// final boss: suspended grotesque heart alternating 10s vulnerable bullet-hell and 10s invulnerable summon/chunk phases
public class HeartBoss extends CombatTarget {

    public enum BossMode {
        IDLE,
        ATTACK_VULNERABLE,
        RETRACTED_SUMMON
    }

    private final HeartBossSpec spec;
    private final EntitySprite entitySprite;
    private final float floorY;
    private final float arenaMinX;
    private final float arenaMaxX;
    private final float activeY;
    private final float retractedY;
    private final float ceilingY;
    private final Random rng;

    private BossMode mode = BossMode.IDLE;
    private float modeTimer = 0f;
    private float pulseTime = 0f;
    private boolean phase2 = false;
    private boolean pendingPhase2Transition = false;

    // attack mode bullet-hell state
    private float fireTimer = 0.45f;
    private float patternSwitchTimer = 3.3f;
    private int patternKind = 0;
    private float spiralAngle = 0f;
    private int spiralVolleyCount = 0;
    private boolean ringToggle = false;

    // phase 2 rotating 4-way crimson laser cross
    private boolean laserUsedThisCycle = false;
    private float laserTelegraphTimer = 0f;
    private float laserActiveTimer = 0f;
    private float laserAngle = 0f;

    // retracted summon & fleshy chunk rain state
    private int summonsSpawnedThisCycle = 0;
    private float summonTimer = 0.45f;
    private float chunkTimer = 0.35f;

    private final List<Enemy> pendingEnemies = new ArrayList<>();
    private final List<FallingStrikeHazard> pendingChunks = new ArrayList<>();

    public HeartBoss(HeartBossSpec spec, float floorY, float arenaMinX, float arenaMaxX) {
        super(
            (arenaMinX + arenaMaxX) * 0.5f - ((spec != null) ? spec.getWidth() : 48f) * 0.5f,
            floorY + 265f,
            (spec != null) ? spec.getWidth() : 48f,
            (spec != null) ? spec.getHeight() : 56f,
            (spec != null) ? spec.getMaxHp() : 540,
            (spec != null) ? spec.getDisplayName() : "The Heart"
        );
        this.spec = (spec != null) ? spec : HeartBossSpec.theHeart(null, EntitySprite.none());
        this.entitySprite = this.spec.getSprite();
        this.floorY = floorY;
        this.arenaMinX = arenaMinX;
        this.arenaMaxX = arenaMaxX;
        this.activeY = floorY + 116f;
        this.retractedY = floorY + 265f;
        this.ceilingY = floorY + 355f;
        this.rng = new Random(0x4845415254L);
        this.invulnerable = true;
    }

    public void activate() {
        if (!active || mode != BossMode.IDLE) return;
        enterAttackMode();
    }

    private void enterAttackMode() {
        mode = BossMode.ATTACK_VULNERABLE;
        invulnerable = false;
        modeTimer = spec.getModeDuration();
        fireTimer = 0.35f;
        patternSwitchTimer = 3.3f;
        patternKind = 0;
        laserUsedThisCycle = false;
        laserTelegraphTimer = 0f;
        laserActiveTimer = 0f;
    }

    private void enterRetractedMode() {
        mode = BossMode.RETRACTED_SUMMON;
        invulnerable = true;
        modeTimer = spec.getModeDuration();
        laserTelegraphTimer = 0f;
        laserActiveTimer = 0f;
        summonsSpawnedThisCycle = 0;
        summonTimer = 0.45f;
        chunkTimer = 0.35f;
    }

    @Override
    public HitResult receiveHit(int damage) {
        HitResult res = super.receiveHit(damage);
        if (!phase2 && active && getHpPercent() <= spec.getPhase2Threshold()) {
            phase2 = true;
            pendingPhase2Transition = true;
        }
        return res;
    }

    public void updateBoss(float dt, Player player, ProjectileManager pm, int currentActiveSummons) {
        super.update(dt);
        pulseTime += dt;
        if (!active || mode == BossMode.IDLE) return;

        float targetY = (mode == BossMode.ATTACK_VULNERABLE) ? activeY : retractedY;
        y += (targetY - y) * Math.min(1f, dt * 5.5f);

        modeTimer -= dt;
        if (modeTimer <= 0f) {
            if (mode == BossMode.ATTACK_VULNERABLE) {
                enterRetractedMode();
            } else {
                enterAttackMode();
            }
            return;
        }

        if (mode == BossMode.ATTACK_VULNERABLE) {
            updateAttackMode(dt, player, pm);
        } else if (mode == BossMode.RETRACTED_SUMMON) {
            updateRetractedMode(dt, player, currentActiveSummons);
        }
    }

    private void updateAttackMode(float dt, Player player, ProjectileManager pm) {
        patternSwitchTimer -= dt;
        if (patternSwitchTimer <= 0f) {
            patternSwitchTimer = 3.3f;
            patternKind = (patternKind + 1) % 3;
        }

        fireTimer -= dt;
        if (fireTimer <= 0f) {
            fireTimer = phase2 ? spec.getP2FireInterval() : spec.getP1FireInterval();
            if (pm != null) {
                fireBulletHellPattern(player, pm);
            }
        }

        if (phase2 && !laserUsedThisCycle && modeTimer <= spec.getModeDuration() - 1.5f) {
            laserUsedThisCycle = true;
            laserAngle = rng.nextFloat() * 45f;
            laserTelegraphTimer = spec.getLaserTelegraphDuration();
        }

        if (laserTelegraphTimer > 0f) {
            laserTelegraphTimer = Math.max(0f, laserTelegraphTimer - dt);
            if (laserTelegraphTimer == 0f) {
                laserActiveTimer = spec.getLaserActiveDuration();
            }
        } else if (laserActiveTimer > 0f) {
            laserActiveTimer = Math.max(0f, laserActiveTimer - dt);
            laserAngle = (laserAngle + spec.getLaserAngularSpeedDeg() * dt) % 360f;
        }
    }

    private void fireBulletHellPattern(Player player, ProjectileManager pm) {
        float cx = getCenterX();
        float cy = getCenterY();
        int dmg = spec.getBulletDamage();
        float bulletSpeed = phase2 ? 195f : 168f;

        if (patternKind == 0) {
            int arms = phase2 ? spec.getP2SpiralArms() : spec.getP1SpiralArms();
            float step = 360f / arms;
            boolean includeParry = (spiralVolleyCount % 3 == 0);
            for (int i = 0; i < arms; i++) {
                float angle = spiralAngle + i * step;
                boolean parry = includeParry && i == 0;
                spawnHeartBullet(pm, cx, cy, angle, bulletSpeed, dmg, parry);
            }
            spiralAngle = (spiralAngle + (phase2 ? 22f : 16f)) % 360f;
            spiralVolleyCount++;
        } else if (patternKind == 1) {
            int count = phase2 ? spec.getP2RingCount() : spec.getP1RingCount();
            float step = 360f / count;
            float offset = ringToggle ? (step * 0.5f) : 0f;
            int oppositeIdx = count / 2;
            for (int i = 0; i < count; i++) {
                float angle = offset + i * step;
                boolean parry = (i == 0 || i == oppositeIdx);
                spawnHeartBullet(pm, cx, cy, angle, bulletSpeed * 0.92f, dmg, parry);
            }
            ringToggle = !ringToggle;
        } else {
            float targetX = (player != null) ? player.getX() : cx;
            float targetY = (player != null) ? (player.getY() + Player.HEIGHT * 0.5f) : floorY + 20f;
            float baseAngle = (float) Math.toDegrees(Math.atan2(targetY - cy, targetX - cx));
            int fanCount = phase2 ? 7 : 5;
            float spread = 13f;
            float startAngle = baseAngle - ((fanCount - 1) * spread * 0.5f);
            for (int i = 0; i < fanCount; i++) {
                float angle = startAngle + i * spread;
                boolean parry = phase2 ? (i == 1 || i == fanCount - 2) : (i == fanCount / 2);
                spawnHeartBullet(pm, cx, cy, angle, bulletSpeed * 1.08f, dmg, parry);
            }
        }
        AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_SHOOT, 0.58f, 0.12f, 0.72f, 0.88f);
    }

    private void spawnHeartBullet(ProjectileManager pm, float x, float y, float angleDeg,
                                  float speed, int dmg, boolean parryable) {
        Projectile p = pm.spawnCustom(
            x - 4f, y - 4f, 8f, 8f,
            speed, angleDeg, 0f, 0f,
            dmg, 0, parryable, 1, 4.6f,
            WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
            false, this, new LinearMovementStrategy(speed, speed)
        );
        if (p != null) {
            if (parryable) {
                p.setDestructible(true);
                p.setColor(Color.GOLD);
            } else {
                p.setDestructible(false);
                p.setColor(spec.getAccentColor());
            }
        }
    }

    private void updateRetractedMode(float dt, Player player, int currentActiveSummons) {
        int targetSummons = phase2 ? spec.getP2SummonCount() : spec.getP1SummonCount();
        summonTimer -= dt;
        if (summonsSpawnedThisCycle < targetSummons && summonTimer <= 0f) {
            if (currentActiveSummons + pendingEnemies.size() < spec.getMaxActiveSummons()) {
                EnemySpec enemySpec = buildRandomGrotesqueMeleeSpec();
                float minSpawnX = arenaMinX + 44f;
                float maxSpawnX = arenaMaxX - 64f;
                float spawnX = minSpawnX + rng.nextFloat() * Math.max(20f, maxSpawnX - minSpawnX);
                if (player != null && Math.abs(spawnX - player.getX()) < 54f) {
                    spawnX = (player.getX() > (arenaMinX + arenaMaxX) * 0.5f) ? minSpawnX + 18f : maxSpawnX - 18f;
                }
                Enemy minion = EnemyFactory.createEnemy(
                    enemySpec, spawnX, floorY, arenaMinX + 20f, arenaMaxX - 20f
                );
                pendingEnemies.add(minion);
                summonsSpawnedThisCycle++;
            }
            summonTimer = 2.0f;
        }

        chunkTimer -= dt;
        if (chunkTimer <= 0f) {
            chunkTimer = phase2 ? spec.getP2ChunkInterval() : spec.getP1ChunkInterval();
            int count = phase2 ? 2 : 1;
            FallingStrikeSpec chunkSpec = FallingStrikeSpec.defaultStrike(spec.getChunkSprite())
                .withBlastRadius(spec.getChunkBlastRadius())
                .withDamage(spec.getChunkDamage())
                .withTiming(0.85f, 440f, ceilingY + 30f)
                .withSize(16f, 16f)
                .withColor(new Color(0.76f, 0.16f, 0.22f, 1f));

            float minX = arenaMinX + 40f;
            float maxX = arenaMaxX - 40f;
            for (int i = 0; i < count; i++) {
                float targetX;
                if (i == 0 && player != null) {
                    targetX = player.getX() + (rng.nextFloat() * 72f - 36f);
                } else {
                    targetX = minX + rng.nextFloat() * Math.max(20f, maxX - minX);
                }
                targetX = Math.max(minX, Math.min(maxX, targetX));
                pendingChunks.add(new FallingStrikeHazard(chunkSpec, targetX, floorY));
            }
        }
    }

    private EnemySpec buildRandomGrotesqueMeleeSpec() {
        int roll = rng.nextInt(3);
        return switch (roll) {
            case 0 -> EnemyType.MELEE_BRUISER.toSpec(spec.getSummonSprite())
                .withName("Flesh Crawler")
                .withMaxHp(42)
                .withMoveSpeed(96f)
                .withAggroRange(360f)
                .withAttackCooldown(1.1f)
                .withAttackDamage(15)
                .withBodyColor(new Color(0.82f, 0.28f, 0.38f, 1f));
            case 1 -> EnemyType.KAMIKAZE_RUSHER.toSpec(EntitySprite.ofStrip("textures/enemies/bile_bloater.png", 4))
                .withName("Bile Bloater")
                .withMaxHp(28)
                .withMoveSpeed(118f)
                .withAggroRange(360f)
                .withAttackDamage(16)
                .withBodyColor(new Color(0.65f, 0.72f, 0.20f, 1f));
            default -> EnemyType.MELEE_BRUISER.toSpec(EntitySprite.ofStrip("textures/enemies/marrow_bombardier.png", 4))
                .withName("Rib Husk")
                .withMaxHp(65)
                .withMoveSpeed(68f)
                .withAggroRange(360f)
                .withAttackCooldown(1.35f)
                .withAttackDamage(20)
                .withBodyColor(new Color(0.78f, 0.72f, 0.64f, 1f));
        };
    }

    public int checkLaserHit(Rectangle playerHurtbox) {
        if (!active || laserActiveTimer <= 0f || playerHurtbox == null) return 0;

        float ox = getCenterX();
        float oy = getCenterY();
        float px = playerHurtbox.x + playerHurtbox.width * 0.5f;
        float py = playerHurtbox.y + playerHurtbox.height * 0.5f;
        float hitRadius = spec.getLaserHalfWidth() + Math.min(playerHurtbox.width, playerHurtbox.height) * 0.45f;
        float len = spec.getLaserLength();

        for (int k = 0; k < 4; k++) {
            float rad = (float) Math.toRadians(laserAngle + k * 90f);
            float dx = (float) Math.cos(rad);
            float dy = (float) Math.sin(rad);
            float relX = px - ox;
            float relY = py - oy;
            float proj = relX * dx + relY * dy;
            if (proj < 0f || proj > len) continue;
            float perp = Math.abs(relX * (-dy) + relY * dx);
            if (perp <= hitRadius) {
                return spec.getLaserDamage();
            }
        }
        return 0;
    }

    public boolean consumePendingPhase2Transition() {
        if (!pendingPhase2Transition) return false;
        pendingPhase2Transition = false;
        return true;
    }

    public List<Enemy> drainSpawnedEnemies() {
        if (pendingEnemies.isEmpty()) return List.of();
        List<Enemy> out = new ArrayList<>(pendingEnemies);
        pendingEnemies.clear();
        return out;
    }

    public List<FallingStrikeHazard> drainSpawnedChunks() {
        if (pendingChunks.isEmpty()) return List.of();
        List<FallingStrikeHazard> out = new ArrayList<>(pendingChunks);
        pendingChunks.clear();
        return out;
    }

    public void forceModeForTest(BossMode targetMode) {
        if (targetMode == BossMode.RETRACTED_SUMMON) {
            enterRetractedMode();
            y = retractedY;
        } else if (targetMode == BossMode.ATTACK_VULNERABLE) {
            enterAttackMode();
            y = activeY;
        }
    }

    public void forcePhase2ForTest() {
        if (hp > (int) (maxHp * spec.getPhase2Threshold())) {
            hp = Math.max(1, (int) (maxHp * spec.getPhase2Threshold()));
        }
        phase2 = true;
        pendingPhase2Transition = true;
    }

    @Override
    public boolean countsAsEnemyKill() { return true; }

    @Override
    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    @Override
    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;

        // Animated arterial ceiling tethers suspending The Heart from the chamber vault
        TextureRegion[] tetherFrames = AssetsManager.getInstance().getStripFrames(AssetsManager.TEX_HEART_TETHER, 2);
        float dx = x + getShakeOffsetX();
        float centerX = dx + width * 0.5f;
        float topY = y + height - 8f;
        if (tetherFrames != null && tetherFrames.length > 0) {
            int tIdx = Math.floorMod((int) (pulseTime * 4f), tetherFrames.length);
            float tetherSpan = Math.max(8f, (ceilingY + 28f) - topY);
            batch.setColor(phase2 ? new Color(1f, 0.80f, 0.90f, 1f) : Color.WHITE);
            batch.draw(tetherFrames[tIdx], centerX - 18f, topY, 36f, tetherSpan);
            batch.setColor(Color.WHITE);
        }

        TextureRegion region;
        if (invulnerable) {
            region = entitySprite.resolveVariantAnimated("_retracted", 2, pulseTime, 3.5f);
        } else if (phase2) {
            float p2Fps = (laserActiveTimer > 0f || laserTelegraphTimer > 0f) ? 10f : 7.5f;
            region = entitySprite.resolveVariantAnimated("_phase2", 4, pulseTime, p2Fps);
        } else {
            region = entitySprite.resolveAnimated(pulseTime, 5.2f);
        }
        if (region == null) {
            region = entitySprite.resolveAnimated(pulseTime, 5.2f);
        }
        if (region == null) return;

        float beatScale = 1f + (float) Math.abs(Math.sin(pulseTime * (phase2 ? 7.2f : 4.0f)))
            * (invulnerable ? 0.015f : 0.055f);
        float drawW = 64f * beatScale;
        float drawH = 70f * beatScale;
        float drawX = centerX - drawW * 0.5f;
        float drawY = getCenterY() - drawH * 0.5f;

        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.55f, 0.55f, 1f);
        } else if (immuneFlashTimer > 0f) {
            batch.setColor(0.75f, 0.85f, 1f, 1f);
        } else if (laserTelegraphTimer > 0f) {
            float flicker = 0.78f + 0.22f * (float) Math.sin(pulseTime * 22f);
            batch.setColor(1f, flicker, 0.65f, 1f);
        } else if (invulnerable) {
            batch.setColor(0.84f, 0.80f, 0.90f, 1f);
        }
        batch.draw(region, drawX, drawY, drawW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        float cx = dx + width * 0.5f;
        float topY = y + height;

        // organic ceiling arterial tethers
        sr.setColor(0.45f, 0.08f, 0.14f, 1f);
        sr.rect(cx - 12f, topY - 4f, 6f, Math.max(4f, ceilingY - topY + 6f));
        sr.rect(cx - 2f, topY - 4f, 5f, Math.max(4f, ceilingY - topY + 6f));
        sr.rect(cx + 8f, topY - 4f, 6f, Math.max(4f, ceilingY - topY + 6f));

        boolean flash = hitFlashTimer > 0f;
        float beat = (float) Math.abs(Math.sin(pulseTime * (phase2 ? 7.5f : 4.2f))) * 3.0f;

        Color bodyColor;
        if (flash) {
            bodyColor = Color.WHITE;
        } else if (invulnerable) {
            bodyColor = new Color(0.55f, 0.44f, 0.52f, 1f);
        } else if (phase2) {
            bodyColor = new Color(0.84f, 0.10f, 0.22f, 1f);
        } else {
            bodyColor = spec.getPrimaryColor();
        }

        // double-lobed anatomical heart silhouette
        sr.setColor(bodyColor);
        sr.circle(dx + width * 0.32f, y + height * 0.64f, width * 0.30f + beat * 0.45f, 16);
        sr.circle(dx + width * 0.68f, y + height * 0.64f, width * 0.30f + beat * 0.45f, 16);
        sr.rect(dx + width * 0.18f, y + height * 0.16f, width * 0.64f, height * 0.46f);
        sr.circle(cx, y + height * 0.20f, width * 0.24f + beat * 0.3f, 14);

        // inner pulsing ventricle core
        sr.setColor(invulnerable ? Color.LIGHT_GRAY : spec.getAccentColor());
        sr.circle(cx, y + height * 0.46f, 9f + beat * 0.6f, 14);
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        if (!active || sr == null) return;
        float ox = getCenterX();
        float oy = getCenterY();
        float len = spec.getLaserLength();

        if (laserTelegraphTimer > 0f) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            sr.setColor(1f, 0.35f, 0.35f, 0.9f);
            for (int k = 0; k < 4; k++) {
                float rad = (float) Math.toRadians(laserAngle + k * 90f);
                sr.line(ox, oy, ox + (float) Math.cos(rad) * len, oy + (float) Math.sin(rad) * len);
            }
            sr.end();
        } else if (laserActiveTimer > 0f) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            for (int k = 0; k < 4; k++) {
                float rad = (float) Math.toRadians(laserAngle + k * 90f);
                float ex = ox + (float) Math.cos(rad) * len;
                float ey = oy + (float) Math.sin(rad) * len;
                sr.setColor(0.95f, 0.12f, 0.22f, 1f);
                sr.rectLine(ox, oy, ex, ey, spec.getLaserHalfWidth() * 2f);
                sr.setColor(1f, 0.92f, 0.92f, 1f);
                sr.rectLine(ox, oy, ex, ey, Math.max(2f, spec.getLaserHalfWidth() * 0.7f));
            }
            sr.end();
        }
    }

    public BossMode getMode() { return mode; }
    public float getModeTimer() { return modeTimer; }
    public boolean isPhase2() { return phase2; }
    public boolean isDefeated() { return !active; }
    public boolean isLaserTelegraphing() { return laserTelegraphTimer > 0f; }
    public boolean isLaserActive() { return laserActiveTimer > 0f; }
    public float getLaserAngle() { return laserAngle; }
    public HeartBossSpec getSpec() { return spec; }
}
