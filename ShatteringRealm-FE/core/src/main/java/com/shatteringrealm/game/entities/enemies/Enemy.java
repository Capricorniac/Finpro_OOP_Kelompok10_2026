package com.shatteringrealm.game.entities.enemies;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.ProjectileManager;

// reusable enemy driven by EnemySpec (sprite + custom stats + behavior archetype)
public class Enemy extends CombatTarget {

    private final EnemySpec spec;
    private final EnemyType type;
    private final EntitySprite entitySprite;
    private final float minX;
    private final float maxX;
    private final float baseHoverY;

    private float attackTimer;
    private float attackAnimTimer = 0f;
    private float telegraphTimer = 0f;
    private float meleeActiveTimer = 0f;
    private float aimAngleDeg = 180f;
    private float ringRotationOffset = 0f;
    private boolean bombardToggle = false;
    private boolean meleeHitDealt = false;
    private boolean detonated = false;
    private boolean pendingDeathBurst = false;
    private boolean elite = false;
    private boolean pendingEliteOrbDrop = false;

    private final Rectangle meleeHitbox = new Rectangle();

    public Enemy(EnemyType type, float x, float y, float minX, float maxX) {
        this(type, EntitySprite.none(), x, y, minX, maxX);
    }

    public Enemy(EnemyType type, EntitySprite sprite, float x, float y, float minX, float maxX) {
        this((type != null ? type : EnemyType.SPREAD_SHOOTER).toSpec(sprite), x, y, minX, maxX);
    }

    public Enemy(EnemySpec spec, float x, float y, float minX, float maxX) {
        super(
            x, y,
            (spec != null ? spec : EnemyType.SPREAD_SHOOTER.toSpec()).getWidth(),
            (spec != null ? spec : EnemyType.SPREAD_SHOOTER.toSpec()).getHeight(),
            (spec != null ? spec : EnemyType.SPREAD_SHOOTER.toSpec()).getMaxHp(),
            (spec != null ? spec : EnemyType.SPREAD_SHOOTER.toSpec()).getDisplayName()
        );
        this.spec = (spec != null) ? spec : EnemyType.SPREAD_SHOOTER.toSpec();
        this.type = this.spec.getArchetype();
        this.entitySprite = this.spec.getSprite();
        this.minX = minX;
        this.maxX = Math.max(minX + width, maxX);
        this.baseHoverY = y;
        this.speed = this.spec.getMoveSpeed();
        this.facingRight = false;
        this.attackTimer = 0.7f + (x % 0.8f);
    }

    public Enemy configureAsElite(String eliteName, int eliteHp, float scale) {
        this.elite = true;
        this.displayName = eliteName;
        this.width = spec.getWidth() * scale;
        this.height = spec.getHeight() * scale;
        setMaxHp(eliteHp);
        setHp(eliteHp);
        return this;
    }

    public void updateAI(float dt, Player player, ProjectileManager pm) {
        if (!active || player == null) return;

        float dxToPlayer = player.getX() - getCenterX();
        float dyToPlayer = (player.getY() + Player.HEIGHT * 0.5f) - getCenterY();
        float dist = (float) Math.hypot(dxToPlayer, dyToPlayer);
        boolean inAggro = dist <= spec.getAggroRange();
        boolean sameDeck = Math.abs(dyToPlayer) < 52f;

        if (attackTimer > 0f) {
            attackTimer = Math.max(0f, attackTimer - dt);
        }
        if (attackAnimTimer > 0f) {
            attackAnimTimer = Math.max(0f, attackAnimTimer - dt);
        }

        switch (type) {
            case SPREAD_SHOOTER -> updateSpreadShooter(dt, dxToPlayer, dyToPlayer, inAggro, pm);
            case RING_DRONE -> updateRingDrone(dt, inAggro, pm);
            case HEAVY_BOMBARDIER -> updateHeavyBombardier(dt, dxToPlayer, inAggro, pm);
            case SNIPER -> updateSniper(dt, dxToPlayer, dyToPlayer, inAggro, pm);
            case KAMIKAZE_RUSHER -> updateKamikazeRusher(dt, dxToPlayer, dist, inAggro && sameDeck, pm);
            case MELEE_BRUISER -> updateMeleeBruiser(dt, dxToPlayer, dist, inAggro && sameDeck);
        }
    }

    private void updateSpreadShooter(float dt, float dx, float dy, boolean inAggro, ProjectileManager pm) {
        patrolHorizontal(dt, speed);
        if (inAggro) {
            facingRight = dx >= 0f;
            if (attackTimer <= 0f && pm != null) {
                attackTimer = spec.getAttackCooldown();
                float baseAngle = (float) Math.toDegrees(Math.atan2(dy, dx));
                float pSpeed = 165f * spec.getProjectileSpeedScale();
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        pSpeed, baseAngle + i * 12f, 0f, 0f,
                        spec.getAttackDamage(), 0, true, 1, 3.0f,
                        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.50f, 0.09f, 0.95f, 1.10f
                );
                attackAnimTimer = 0.30f;
            }
        }
    }

    private void updateRingDrone(float dt, boolean inAggro, ProjectileManager pm) {
        patrolHorizontal(dt, speed);
        y = baseHoverY + (float) Math.sin(stateTime * 2.6f) * 8f;

        if (inAggro && attackTimer <= 0f && pm != null) {
            attackTimer = spec.getAttackCooldown();
            int count = 8;
            float step = 360f / count;
            float pSpeed = 105f * spec.getProjectileSpeedScale();
            for (int i = 0; i < count; i++) {
                float angle = ringRotationOffset + i * step;
                pm.spawnCustom(
                    getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                    pSpeed, angle, 0f, 0f,
                    spec.getAttackDamage(), 0, true, 1, 3.8f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.MAGIC_PARTICLE,
                    false, this, null
                );
            }
            ringRotationOffset = (ringRotationOffset + 22.5f) % 360f;
            AudioManager.getInstance().playSoundThrottled(
                AssetsManager.SFX_ENEMY_SHOOT, 0.45f, 0.09f, 1.05f, 1.20f
            );
            attackAnimTimer = 0.34f;
        }
    }

    private void updateHeavyBombardier(float dt, float dx, boolean inAggro, ProjectileManager pm) {
        patrolHorizontal(dt, speed);
        if (inAggro) {
            facingRight = dx >= 0f;
            if (attackTimer <= 0f && pm != null) {
                attackTimer = elite ? spec.getAttackCooldown() * 0.82f : spec.getAttackCooldown();
                bombardToggle = !bombardToggle;
                float speedScale = spec.getProjectileSpeedScale();
                if (bombardToggle) {
                    float baseAngle = (dx >= 0f) ? 55f : 125f;
                    int count = elite ? 3 : 2;
                    for (int i = 0; i < count; i++) {
                        float spread = elite ? (i - 1) * 11f : (i == 0 ? -10f : 10f);
                        pm.spawnCustom(
                            getCenterX() - 4f, y + height - 6f, 9f, 9f,
                            (215f + i * 28f) * speedScale, baseAngle + spread, 260f, 0f,
                            spec.getAttackDamage(), 0, true, 1, 3.4f,
                            WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                            false, this, null
                        );
                    }
                } else {
                    float dirAngle = (dx >= 0f) ? 0f : 180f;
                    int waveDamage = Math.max(spec.getAttackDamage(), Math.round(spec.getAttackDamage() * 1.1f));
                    pm.spawnCustom(
                        getCenterX() - 7f, y + 2f, 14f, 18f,
                        185f * speedScale, dirAngle, 0f, -20f,
                        waveDamage, -1, false, 2, 1.8f,
                        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.60f, 0.09f, 0.78f, 0.90f
                );
                attackAnimTimer = 0.32f;
            }
        }
    }

    private void updateSniper(float dt, float dx, float dy, boolean inAggro, ProjectileManager pm) {
        if (telegraphTimer > 0f) {
            telegraphTimer -= dt;
            if (telegraphTimer > 0.25f) {
                aimAngleDeg = (float) Math.toDegrees(Math.atan2(dy, dx));
                facingRight = dx >= 0f;
            }
            if (telegraphTimer <= 0f && pm != null) {
                pm.spawnCustom(
                    getCenterX() - 5f, getCenterY() - 2f, 12f, 5f,
                    310f * spec.getProjectileSpeedScale(), aimAngleDeg, 0f, 0f,
                    spec.getAttackDamage(), 0, true, 1, 2.6f,
                    WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                    false, this, null
                );
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.72f, 0.08f, 1.15f, 1.30f
                );
                attackAnimTimer = 0.28f;
                attackTimer = spec.getAttackCooldown();
            }
            return;
        }

        patrolHorizontal(dt, speed);
        if (inAggro) {
            facingRight = dx >= 0f;
            if (attackTimer <= 0f) {
                telegraphTimer = 0.95f;
                aimAngleDeg = (float) Math.toDegrees(Math.atan2(dy, dx));
            }
        }
    }

    private void updateKamikazeRusher(float dt, float dx, float dist, boolean canChase, ProjectileManager pm) {
        if (canChase) {
            facingRight = dx >= 0f;
            float dir = facingRight ? 1f : -1f;
            x = Math.max(minX, Math.min(maxX - width, x + dir * speed * dt));
            if (dist < 72f) {
                attackAnimTimer = 0.20f;
            }
            if (dist < 22f) {
                detonate(pm);
            }
        } else {
            patrolHorizontal(dt, speed * 0.45f);
        }
    }

    private void updateMeleeBruiser(float dt, float dx, float dist, boolean canChase) {
        if (meleeActiveTimer > 0f) {
            meleeActiveTimer = Math.max(0f, meleeActiveTimer - dt);
            return;
        }

        if (telegraphTimer > 0f) {
            telegraphTimer -= dt;
            if (telegraphTimer <= 0f) {
                meleeActiveTimer = 0.18f;
                meleeHitDealt = false;
                attackTimer = spec.getAttackCooldown();
            }
            return;
        }

        if (canChase) {
            facingRight = dx >= 0f;
            if (dist <= 30f && attackTimer <= 0f) {
                telegraphTimer = 0.42f;
            } else if (Math.abs(dx) > 16f) {
                float dir = facingRight ? 1f : -1f;
                x = Math.max(minX, Math.min(maxX - width, x + dir * speed * dt));
            }
        } else {
            patrolHorizontal(dt, speed * 0.55f);
        }
    }

    private void patrolHorizontal(float dt, float moveSpeed) {
        float dir = facingRight ? 1f : -1f;
        x += dir * moveSpeed * dt;
        if (x <= minX) {
            x = minX;
            facingRight = true;
        } else if (x + width >= maxX) {
            x = maxX - width;
            facingRight = false;
        }
    }

    private void detonate(ProjectileManager pm) {
        if (detonated) return;
        detonated = true;
        spawnDeathBurst(pm);
        super.destroy();
    }

    public void spawnDeathBurst(ProjectileManager pm) {
        if (pm == null) return;
        int count = 8;
        float step = 360f / count;
        float pSpeed = 135f * spec.getProjectileSpeedScale();
        for (int i = 0; i < count; i++) {
            pm.spawnCustom(
                getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                pSpeed, i * step, 0f, 0f,
                spec.getAttackDamage(), 0, true, 1, 2.5f,
                WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                false, this, null
            );
        }
        AudioManager.getInstance().playSoundThrottled(
            AssetsManager.SFX_ENEMY_SHOOT, 0.65f, 0.08f, 0.72f, 0.86f
        );
    }

    @Override
    public void destroy() {
        if (!active) return;
        if (type == EnemyType.KAMIKAZE_RUSHER && !detonated) {
            detonated = true;
            pendingDeathBurst = true;
        }
        if (elite) {
            pendingEliteOrbDrop = true;
        }
        super.destroy();
    }

    /**
     * Silently removes this enemy without triggering death bursts or elite drops
     * (used when purging corridor enemies upon locking a boss arena).
     */
    public void destroySilently() {
        detonated = true;
        pendingDeathBurst = false;
        pendingEliteOrbDrop = false;
        super.destroy();
    }

    public boolean consumePendingDeathBurst() {
        if (!pendingDeathBurst) return false;
        pendingDeathBurst = false;
        return true;
    }

    public boolean consumePendingEliteOrbDrop() {
        if (!pendingEliteOrbDrop) return false;
        pendingEliteOrbDrop = false;
        return true;
    }

    public boolean isElite() { return elite; }

    @Override
    public boolean countsAsEnemyKill() { return true; }

    public Rectangle getMeleeHitbox() {
        if (type != EnemyType.MELEE_BRUISER || meleeActiveTimer <= 0f || meleeHitDealt) {
            return null;
        }
        float reach = 24f;
        float startX = facingRight ? (x + width) : (x - reach);
        meleeHitbox.set(startX, y + 2f, reach, height - 4f);
        return meleeHitbox;
    }

    public int consumeMeleeDamage() {
        meleeHitDealt = true;
        return spec.getAttackDamage();
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        if (!active || sr == null) return;

        if (type == EnemyType.SNIPER && telegraphTimer > 0f) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            boolean urgent = telegraphTimer <= 0.25f;
            sr.setColor(urgent ? Color.WHITE : Color.RED);
            float rad = (float) Math.toRadians(aimAngleDeg);
            float sx = getCenterX();
            float sy = getCenterY();
            sr.line(sx, sy, sx + (float) Math.cos(rad) * 360f, sy + (float) Math.sin(rad) * 360f);
            sr.end();
        }
    }

    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion region = null;
        if (meleeActiveTimer > 0f) {
            region = entitySprite.resolveVariant("_attack", 2, 1);
        } else if (telegraphTimer > 0f) {
            region = entitySprite.resolveVariant("_attack", 2, 0);
        } else if (attackAnimTimer > 0f) {
            region = entitySprite.resolveVariant("_attack", 2, attackAnimTimer > 0.16f ? 0 : 1);
        }
        if (region == null) {
            float fps = (type == EnemyType.RING_DRONE) ? 6f : 7f;
            region = entitySprite.resolveAnimated(stateTime, fps);
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        boolean hovering = (type == EnemyType.RING_DRONE || type == EnemyType.SPREAD_SHOOTER);
        float bobY = hovering
            ? (float) Math.sin(stateTime * 4.5f) * 1.4f
            : (float) Math.abs(Math.sin(stateTime * 7.5f)) * 1.0f;

        float drawH = height * 1.25f;
        float aspect = (float) region.getRegionWidth() / Math.max(1f, region.getRegionHeight());
        float drawW = drawH * aspect;
        float centerX = dx + width * 0.5f;

        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.42f, 0.42f, 1f);
        } else if (type == EnemyType.MELEE_BRUISER && telegraphTimer > 0f) {
            batch.setColor(1f, 0.88f, 0.65f, 1f);
        } else if (elite) {
            batch.setColor(1f, 0.94f, 0.72f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }
        float drawX = facingRight ? (centerX - drawW * 0.5f) : (centerX + drawW * 0.5f);
        float flipW = facingRight ? drawW : -drawW;
        float drawY = hovering ? (y + (height - drawH) * 0.5f + bobY) : (y - 1.5f + bobY);
        batch.draw(region, drawX, drawY, flipW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        if (elite) {
            sr.setColor(flash ? Color.WHITE : Color.GOLD);
            sr.rect(dx - 2f, y - 1f, width + 4f, height + 3f);
        }
        sr.setColor(flash ? Color.WHITE : spec.getBodyColor());
        sr.rect(dx, y, width, height);

        // fallback silhouette details per enemy archetype
        switch (type) {
            case SPREAD_SHOOTER -> {
                sr.setColor(flash ? Color.WHITE : Color.CYAN);
                float vx = facingRight ? dx + width - 6f : dx + 1f;
                sr.rect(vx, y + height - 8f, 5f, 4f);
            }
            case RING_DRONE -> {
                sr.setColor(flash ? Color.WHITE : Color.LIGHT_GRAY);
                sr.rect(dx - 3f, y + height - 3f, 6f, 2f);
                sr.rect(dx + width - 3f, y + height - 3f, 6f, 2f);
                sr.setColor(flash ? Color.WHITE : Color.MAGENTA);
                sr.rect(dx + width / 2f - 2f, y + 4f, 4f, 4f);
            }
            case HEAVY_BOMBARDIER -> {
                sr.setColor(flash ? Color.WHITE : Color.DARK_GRAY);
                sr.rect(dx - 2f, y + height - 10f, width + 4f, 8f);
                sr.setColor(flash ? Color.WHITE : Color.ORANGE);
                sr.rect(dx + width / 2f - 3f, y + height * 0.45f, 6f, 5f);
            }
            case SNIPER -> {
                sr.setColor(flash ? Color.WHITE : Color.DARK_GRAY);
                float bx = facingRight ? dx + width - 2f : dx - 10f;
                sr.rect(bx, y + height * 0.55f, 12f, 3f);
                sr.setColor(flash ? Color.WHITE : Color.RED);
                sr.rect(dx + (facingRight ? width - 5f : 1f), y + height - 7f, 4f, 3f);
            }
            case KAMIKAZE_RUSHER -> {
                boolean blink = ((int) (stateTime * 10f)) % 2 == 0;
                sr.setColor(flash ? Color.WHITE : (blink ? Color.RED : Color.YELLOW));
                sr.rect(dx + 4f, y + 4f, width - 8f, height - 8f);
            }
            case MELEE_BRUISER -> {
                sr.setColor(flash ? Color.WHITE : Color.LIGHT_GRAY);
                float bladeX = facingRight ? dx + width - 1f : dx - 5f;
                sr.rect(bladeX, y + 6f, 6f, 14f);
                sr.setColor(flash ? Color.WHITE : Color.YELLOW);
                sr.rect(dx + (facingRight ? width - 6f : 1f), y + height - 8f, 5f, 3f);
            }
        }
    }

    public EnemyType getType() { return type; }
    public EnemySpec getSpec() { return spec; }
    public EntitySprite getEntitySprite() { return entitySprite; }
    public boolean inflictsBleed() { return spec.inflictsBleed(); }
}
