package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;

// reusable destructible boss module supporting custom sprites, stats, and attack patterns
public class BossPart extends CombatTarget {

    public enum PartType {
        TURRET,
        CORE
    }

    public enum AttackPattern {
        TWIN_SPREAD,
        SPIRAL_RING,
        RAILGUN,
        ARTILLERY_MORTAR,
        FLAK_WAVE,
        CORE_PHASE
    }

    public enum PartState {
        INACTIVE,
        FIRING,
        VULNERABLE
    }

    private final BossPartSpec spec;
    private final EntitySprite entitySprite;
    private final PartType partType;
    private final AttackPattern attackPattern;
    private final boolean faceLeft;

    private PartState partState = PartState.INACTIVE;
    private float riseProgress = 1.0f;
    private float shotTimer = 0.4f;
    private float shotFlashTimer = 0f;
    private float telegraphTimer = 0f;
    private float aimAngleDeg = 180f;
    private float spiralAngle = 0f;

    private int corePatternIndex = 0;
    private float corePatternTimer = 0f;

    public BossPart(float x, float y, float width, float height, int hp,
                    String displayName, PartType partType, AttackPattern attackPattern, boolean faceLeft) {
        this(x, y, width, height, hp, displayName, partType, attackPattern, faceLeft, EntitySprite.none());
    }

    public BossPart(float x, float y, float width, float height, int hp,
                    String displayName, PartType partType, AttackPattern attackPattern,
                    boolean faceLeft, EntitySprite sprite) {
        this(
            new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, hp,
                1.0f, 1.5f, 444f, null),
            x, y, faceLeft
        );
    }

    public BossPart(BossPartSpec spec, float x, float y, boolean faceLeft) {
        super(
            x, y,
            (spec != null ? spec : BossPartSpec.core("Boss Core", 80f, 94f, 300, EntitySprite.none())).getWidth(),
            (spec != null ? spec : BossPartSpec.core("Boss Core", 80f, 94f, 300, EntitySprite.none())).getHeight(),
            (spec != null ? spec : BossPartSpec.core("Boss Core", 80f, 94f, 300, EntitySprite.none())).getMaxHp(),
            (spec != null ? spec : BossPartSpec.core("Boss Core", 80f, 94f, 300, EntitySprite.none())).getDisplayName()
        );
        this.spec = (spec != null) ? spec : BossPartSpec.core("Boss Core", 80f, 94f, 300, EntitySprite.none());
        this.entitySprite = this.spec.getSprite();
        this.partType = this.spec.getPartType();
        this.attackPattern = this.spec.getAttackPattern();
        this.faceLeft = faceLeft;
        this.invulnerable = true;
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        if (shotFlashTimer > 0f) {
            shotFlashTimer = Math.max(0f, shotFlashTimer - dt);
        }
    }

    public float getRiseProgress() {
        return riseProgress;
    }

    public void setRiseProgress(float riseProgress) {
        this.riseProgress = Math.max(0f, Math.min(1f, riseProgress));
    }

    public void setPartState(PartState newState) {
        if (this.partState == newState) return;
        this.partState = newState;
        this.invulnerable = (newState == PartState.INACTIVE);
        if (newState == PartState.FIRING) {
            this.shotTimer = 0.35f;
            this.telegraphTimer = 0f;
        } else if (newState == PartState.VULNERABLE || newState == PartState.INACTIVE) {
            this.telegraphTimer = 0f;
        }
    }

    @Override
    public HitResult receiveHit(int damage) {
        if (!active || damage <= 0) {
            return new HitResult(false, false, 0, false);
        }
        int effectiveDamage = damage;
        if (partType == PartType.TURRET && partState == PartState.VULNERABLE) {
            effectiveDamage = Math.round(damage * spec.getVulnerableDamageMult());
        }
        return super.receiveHit(effectiveDamage);
    }

    private int scaleDamage(int baseDamage) {
        return Math.max(1, Math.round(baseDamage * spec.getDamageMultiplier()));
    }

    // phase 1 turret patterns

    public void updateTurretAttack(float dt, Player player, ProjectileManager pm, float fireRateMult) {
        if (!active || player == null || pm == null
            || partState != PartState.FIRING || riseProgress < 0.99f) return;

        float dx = player.getX() - getCenterX();
        float dy = (player.getY() + Player.HEIGHT * 0.5f) - getCenterY();
        float aimed = (float) Math.toDegrees(Math.atan2(dy, dx));

        if (attackPattern == AttackPattern.RAILGUN) {
            if (telegraphTimer > 0f) {
                telegraphTimer -= dt;
                if (telegraphTimer > 0.25f) {
                    aimAngleDeg = aimed;
                }
                if (telegraphTimer <= 0f) {
                    int dmg = scaleDamage(26);
                    for (int i = -1; i <= 1; i++) {
                        pm.spawnCustom(
                            getCenterX() - 5f, getCenterY() - 3f, 13f, 6f,
                            310f, aimAngleDeg + i * 7f, 0f, 0f,
                            dmg, 0, true, 1, 2.6f,
                            WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                            false, this, null
                        );
                    }
                    AudioManager.getInstance().playSoundThrottled(
                        AssetsManager.SFX_ENEMY_SHOOT, 0.72f, 0.08f, 1.15f, 1.26f
                    );
                    shotFlashTimer = 0.16f;
                    shotTimer = 1.55f / fireRateMult;
                }
                return;
            }
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                telegraphTimer = 0.90f / Math.max(0.8f, fireRateMult);
                aimAngleDeg = aimed;
            }
            return;
        }

        shotTimer -= dt;
        if (shotTimer > 0f) return;

        switch (attackPattern) {
            case TWIN_SPREAD -> {
                int dmg = scaleDamage(10);
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 2.5f, getCenterY() - 2.5f, 5.5f, 5.5f,
                        170f, aimed + i * 11f, 0f, 0f,
                        dmg, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.42f, 0.11f, 0.95f, 1.12f
                );
                shotFlashTimer = 0.16f;
                shotTimer = 0.72f / fireRateMult;
            }
            case SPIRAL_RING -> {
                int dmg = scaleDamage(12);
                int count = 10;
                float step = 360f / count;
                for (int i = 0; i < count; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        108f, spiralAngle + i * step, 0f, 0f,
                        dmg, 0, true, 1, 4.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                spiralAngle = (spiralAngle + 18f) % 360f;
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.46f, 0.12f, 1.02f, 1.16f
                );
                shotFlashTimer = 0.16f;
                shotTimer = 0.88f / fireRateMult;
            }
            case ARTILLERY_MORTAR -> {
                int dmg = scaleDamage(20);
                float baseDir = (dx >= 0f) ? 60f : 120f;
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 5f, y + height, 11f, 11f,
                        230f + i * 30f, baseDir + i * 11f, 250f, 0f,
                        dmg, 0, true, 1, 3.8f,
                        WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.65f, 0.10f, 0.72f, 0.84f
                );
                shotFlashTimer = 0.18f;
                shotTimer = 1.25f / fireRateMult;
            }
            case FLAK_WAVE -> {
                int dmg = scaleDamage(11);
                for (int i = -2; i <= 2; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 6.5f, 6.5f,
                        145f + Math.abs(i) * 14f, aimed + i * 14f, 0f, 35f,
                        dmg, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.50f, 0.10f, 0.88f, 1.02f
                );
                shotFlashTimer = 0.16f;
                shotTimer = 0.84f / fireRateMult;
            }
            default -> shotTimer = 1.0f;
        }
    }

    // phase 2 core patterns

    public void updateCorePhaseAttack(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
        if (!active || invulnerable || player == null || pm == null) return;

        float speedMult;
        float rateMult;
        switch (difficulty) {
            case EASY -> {
                speedMult = 0.74f;
                rateMult = 0.75f;
            }
            case HARD -> {
                speedMult = 1.32f;
                rateMult = 1.38f;
            }
            default -> {
                speedMult = 1.0f;
                rateMult = 1.0f;
            }
        }

        corePatternTimer += dt;
        if (corePatternTimer >= 4.2f) {
            corePatternTimer = 0f;
            corePatternIndex = (corePatternIndex + 1) % 3;
            telegraphTimer = 0f;
            shotTimer = 0.25f;
        }

        float dx = player.getX() - getCenterX();
        float dy = (player.getY() + Player.HEIGHT * 0.5f) - getCenterY();
        float aimed = (float) Math.toDegrees(Math.atan2(dy, dx));

        if (corePatternIndex == 0) {
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                int dmg = scaleDamage(15);
                int arms = 8;
                float step = 360f / arms;
                for (int i = 0; i < arms; i++) {
                    pm.spawnCustom(
                        getCenterX() - 4f, getCenterY() - 4f, 8f, 8f,
                        115f * speedMult, spiralAngle + i * step, 0f, 0f,
                        dmg, 0, true, 1, 4.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                spiralAngle = (spiralAngle + 19f) % 360f;
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.56f, 0.12f, 0.80f, 1.05f
                );
                shotFlashTimer = 0.18f;
                shotTimer = 0.52f / rateMult;
            }
        } else if (corePatternIndex == 1) {
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                int fanDmg = scaleDamage(16);
                for (int i = -2; i <= 2; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        165f * speedMult, aimed + i * 14f, 0f, 0f,
                        fanDmg, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                pm.spawnCustom(
                    getCenterX() - 5f, getCenterY() - 2f, 12f, 5f,
                    260f * speedMult, aimed, 0f, 0f,
                    scaleDamage(24), 0, true, 1, 2.8f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                    false, this, null
                );
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.56f, 0.12f, 0.80f, 1.05f
                );
                shotFlashTimer = 0.18f;
                shotTimer = 0.92f / rateMult;
            }
        } else {
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                int mortarDmg = scaleDamage(18);
                int waveDmg = scaleDamage(20);
                float floorY = spec.getShockwaveFloorY();
                for (int side = -1; side <= 1; side += 2) {
                    float mortarAngle = (side < 0) ? 122f : 58f;
                    pm.spawnCustom(
                        getCenterX() - 4f, y + height - 8f, 9f, 9f,
                        220f * speedMult, mortarAngle, 250f, 0f,
                        mortarDmg, 0, true, 1, 3.5f,
                        WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                        false, this, null
                    );
                    pm.spawnCustom(
                        getCenterX() - 7f, floorY, 14f, 18f,
                        165f * speedMult, side < 0 ? 180f : 0f, 0f, 0f,
                        waveDmg, -1, false, 2, 2.4f,
                        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.56f, 0.12f, 0.80f, 1.05f
                );
                shotFlashTimer = 0.18f;
                shotTimer = 1.15f / rateMult;
            }
        }
    }

    // telegraphs and rendering

    public void renderTelegraphs(ShapeRenderer sr) {
        if (!active || sr == null) return;
        if (attackPattern == AttackPattern.RAILGUN && partState == PartState.FIRING && telegraphTimer > 0f) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            boolean urgent = telegraphTimer <= 0.25f;
            sr.setColor(urgent ? Color.WHITE : Color.RED);
            float rad = (float) Math.toRadians(aimAngleDeg);
            float sx = getCenterX();
            float sy = getCenterY();
            sr.line(sx, sy, sx + (float) Math.cos(rad) * 420f, sy + (float) Math.sin(rad) * 420f);
            sr.end();
        }
    }

    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        if (partType == PartType.TURRET && riseProgress <= 0.02f) return;

        TextureRegion region;
        if (partType == PartType.TURRET && entitySprite.getFrameCount() >= 6) {
            int frameIdx = switch (partState) {
                case INACTIVE -> ((int) (stateTime * 3f)) % 2;
                case FIRING -> {
                    if (shotFlashTimer > 0f) yield 3;
                    if (attackPattern == AttackPattern.RAILGUN && telegraphTimer > 0f) {
                        yield (((int) (stateTime * 14f)) % 2 == 0) ? 2 : 3;
                    }
                    yield 2;
                }
                case VULNERABLE -> 4 + (((int) (stateTime * 8f)) % 2);
            };
            region = entitySprite.resolveFrame(frameIdx);
        } else if (partType == PartType.CORE && entitySprite.getFrameCount() >= 4) {
            int frameIdx = invulnerable
                ? (((int) (stateTime * 4f)) % 2)
                : (shotFlashTimer > 0f ? 3 : 2);
            region = entitySprite.resolveFrame(frameIdx);
        } else {
            region = entitySprite.resolve();
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        float visibleH = (partType == PartType.TURRET) ? height * riseProgress : height;

        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else if (immuneFlashTimer > 0f) {
            batch.setColor(0.65f, 0.96f, 1f, 1f);
        } else if (partType == PartType.TURRET && partState == PartState.VULNERABLE) {
            float pulse = 0.88f + 0.12f * (float) Math.sin(stateTime * 12f);
            batch.setColor(1f, 0.94f * pulse + 0.06f, 0.72f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }

        if (partType == PartType.TURRET && riseProgress < 0.99f) {
            int srcH = Math.max(1, Math.round(region.getRegionHeight() * riseProgress));
            TextureRegion clipped = new TextureRegion(
                region.getTexture(),
                region.getRegionX(),
                region.getRegionY(),
                region.getRegionWidth(),
                srcH
            );
            float drawX = faceLeft ? (dx + width) : dx;
            float drawW = faceLeft ? -width : width;
            batch.draw(clipped, drawX, y, drawW, visibleH);
        } else {
            float drawX = faceLeft ? (dx + width) : dx;
            float drawW = faceLeft ? -width : width;
            batch.draw(region, drawX, y, drawW, visibleH);
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        boolean shieldFlash = immuneFlashTimer > 0f;

        if (partType == PartType.TURRET) {
            renderTurret(sr, dx, flash, shieldFlash);
        } else {
            renderCore(sr, dx, flash, shieldFlash);
        }
    }

    private void renderTurret(ShapeRenderer sr, float dx, boolean flash, boolean shieldFlash) {
        if (riseProgress <= 0.02f) {
            sr.setColor(new Color(0.24f, 0.27f, 0.34f, 1f));
            sr.rect(dx - 3f, y - 2f, width + 6f, 5f);
            return;
        }

        float visibleH = height * riseProgress;
        float drawY = y;

        if (riseProgress >= 0.99f) {
            if (partState == PartState.INACTIVE) {
                sr.setColor(shieldFlash ? Color.WHITE : new Color(0.24f, 0.42f, 0.56f, 1f));
                sr.rect(dx - 2f, drawY - 1f, width + 4f, visibleH + 3f);
            } else if (partState == PartState.VULNERABLE) {
                float pulse = 0.72f + 0.28f * (float) Math.sin(stateTime * 14f);
                sr.setColor(new Color(1f, 0.85f * pulse, 0.15f, 1f));
                sr.rect(dx - 3f, drawY - 1f, width + 6f, visibleH + 4f);
            }
        }

        sr.setColor(flash ? Color.WHITE : new Color(0.30f, 0.33f, 0.40f, 1f));
        sr.rect(dx, drawY, width, visibleH * 0.45f);

        Color housingColor = switch (partState) {
            case INACTIVE -> new Color(0.32f, 0.36f, 0.42f, 1f);
            case FIRING -> spec.getPrimaryColor();
            case VULNERABLE -> new Color(0.68f, 0.58f, 0.30f, 1f);
        };
        sr.setColor(flash ? Color.WHITE : housingColor);
        sr.rect(dx + 4f, drawY + visibleH * 0.40f, Math.max(4f, width - 8f), visibleH * 0.52f);

        float barrelLen = width * 0.42f;
        float barrelX = faceLeft ? dx - barrelLen + 6f : dx + width - 6f;
        sr.setColor(flash ? Color.WHITE : new Color(0.20f, 0.22f, 0.26f, 1f));
        if (attackPattern == AttackPattern.RAILGUN || attackPattern == AttackPattern.ARTILLERY_MORTAR) {
            sr.rect(barrelX, drawY + visibleH * 0.56f, barrelLen + 4f, Math.max(3f, visibleH * 0.24f));
        } else {
            sr.rect(barrelX, drawY + visibleH * 0.50f, barrelLen, 3f);
            sr.rect(barrelX, drawY + visibleH * 0.72f, barrelLen, 3f);
        }

        Color coreColor = switch (partState) {
            case INACTIVE -> Color.CYAN;
            case FIRING -> Color.RED;
            case VULNERABLE -> Color.GOLD;
        };
        sr.setColor(flash ? Color.WHITE : coreColor);
        sr.rect(dx + width * 0.5f - 3.5f, drawY + visibleH * 0.54f, 7f, Math.max(3f, visibleH * 0.22f));

        if (riseProgress < 0.99f) {
            sr.setColor(new Color(0.20f, 0.22f, 0.28f, 1f));
            sr.rect(dx - 3f, y - 2f, width + 6f, 4f);
        }
    }

    @Override
    public void renderHpBar(ShapeRenderer sr) {
        if (partType == PartType.TURRET && riseProgress < 0.99f) return;
        super.renderHpBar(sr);
    }

    private void renderCore(ShapeRenderer sr, float dx, boolean flash, boolean shieldFlash) {
        if (invulnerable) {
            float pulse = 0.55f + 0.35f * (float) Math.sin(stateTime * 6f);
            sr.setColor(shieldFlash ? Color.WHITE : new Color(0.25f, 0.85f * pulse, 1f, 1f));
            sr.rect(dx - 4f, y - 2f, width + 8f, height + 6f);
        }

        sr.setColor(flash ? Color.WHITE : new Color(0.26f, 0.29f, 0.36f, 1f));
        sr.rect(dx, y, width, height * 0.65f);

        sr.setColor(flash ? Color.WHITE : spec.getPrimaryColor());
        sr.rect(dx + 8f, y + height * 0.58f, width - 16f, height * 0.28f);

        sr.setColor(flash ? Color.WHITE : new Color(0.50f, 0.54f, 0.62f, 1f));
        sr.rect(dx + width * 0.5f - 2f, y + height * 0.86f, 4f, height * 0.14f);

        if (flash) {
            sr.setColor(Color.WHITE);
        } else if (invulnerable) {
            sr.setColor(Color.CYAN);
        } else {
            sr.setColor(new Color(1f, 0.22f, 0.22f, 1f));
        }
        sr.rect(dx + 10f, y + height * 0.68f, width - 20f, 6f);
        sr.rect(dx + 6f, y + height * 0.38f, width - 12f, 5f);
    }

    public PartType getPartType() { return partType; }
    @Override
    public boolean countsAsEnemyKill() { return partType == PartType.CORE; }
    public AttackPattern getAttackPattern() { return attackPattern; }
    public PartState getPartState() { return partState; }
    public BossPartSpec getSpec() { return spec; }
    public EntitySprite getEntitySprite() { return entitySprite; }
}
