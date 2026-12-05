package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;

/**
 * Destructible part of the Land Battleship boss (5 Turret types + centered Command Bridge).
 *
 * <p>Turrets cycle through INACTIVE (invulnerable), FIRING (bullet-hell active),
 * and VULNERABLE (open exposed window taking 1.5x damage before the next turret cycle).</p>
 */
public class BattleshipPart extends CombatTarget {

    public enum PartType {
        TURRET,
        COMMAND_BRIDGE
    }

    public enum TurretKind {
        TWIN_SPREAD,
        SPIRAL_RING,
        RAILGUN,
        ARTILLERY_MORTAR,
        FLAK_WAVE,
        BRIDGE
    }

    public enum TurretState {
        INACTIVE,
        FIRING,
        VULNERABLE
    }

    private final PartType partType;
    private final TurretKind kind;
    private final boolean faceLeft;

    private TurretState turretState = TurretState.INACTIVE;
    private float riseProgress = 1.0f;
    private float shotTimer = 0.4f;
    private float telegraphTimer = 0f;
    private float aimAngleDeg = 180f;
    private float spiralAngle = 0f;

    // Phase 2 Command Bridge attack cycle
    private int bridgePatternIndex = 0;
    private float bridgePatternTimer = 0f;

    public BattleshipPart(float x, float y, float width, float height, int hp,
                          String displayName, PartType partType, TurretKind kind, boolean faceLeft) {
        super(x, y, width, height, hp, displayName);
        this.partType = partType;
        this.kind = kind;
        this.faceLeft = faceLeft;
        this.invulnerable = true;
    }

    public float getRiseProgress() {
        return riseProgress;
    }

    public void setRiseProgress(float riseProgress) {
        this.riseProgress = Math.max(0f, Math.min(1f, riseProgress));
    }

    public void setTurretState(TurretState newState) {
        if (this.turretState == newState) return;
        this.turretState = newState;
        this.invulnerable = (newState == TurretState.INACTIVE);
        if (newState == TurretState.FIRING) {
            this.shotTimer = 0.35f;
            this.telegraphTimer = 0f;
        } else if (newState == TurretState.VULNERABLE || newState == TurretState.INACTIVE) {
            this.telegraphTimer = 0f;
        }
    }

    @Override
    public HitResult receiveHit(int damage) {
        if (!active || damage <= 0) {
            return new HitResult(false, false, 0, false);
        }
        int effectiveDamage = damage;
        if (partType == PartType.TURRET && turretState == TurretState.VULNERABLE) {
            effectiveDamage = Math.round(damage * 1.5f);
        }
        return super.receiveHit(effectiveDamage);
    }

    // ══════════════════════════════════════════════════════════════
    //  TURRET ATTACK PATTERNS (PHASE 1)
    // ══════════════════════════════════════════════════════════════

    public void updateTurretAttack(float dt, Player player, ProjectileManager pm, float fireRateMult) {
        if (!active || player == null || pm == null
            || turretState != TurretState.FIRING || riseProgress < 0.99f) return;

        float dx = player.getX() - getCenterX();
        float dy = (player.getY() + Player.HEIGHT * 0.5f) - getCenterY();
        float aimed = (float) Math.toDegrees(Math.atan2(dy, dx));

        if (kind == TurretKind.RAILGUN) {
            if (telegraphTimer > 0f) {
                telegraphTimer -= dt;
                if (telegraphTimer > 0.25f) {
                    aimAngleDeg = aimed;
                }
                if (telegraphTimer <= 0f) {
                    for (int i = -1; i <= 1; i++) {
                        pm.spawnCustom(
                            getCenterX() - 5f, getCenterY() - 3f, 13f, 6f,
                            310f, aimAngleDeg + i * 7f, 0f, 0f,
                            26, 0, true, 1, 2.6f,
                            WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                            false, this, null
                        );
                    }
                    AudioManager.getInstance().playSoundThrottled(
                        AssetsManager.SFX_ENEMY_SHOOT, 0.72f, 0.08f, 1.15f, 1.26f
                    );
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

        switch (kind) {
            case TWIN_SPREAD -> {
                // Small rapid-fire twin spread (3 turrets share the screen)
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 2.5f, getCenterY() - 2.5f, 5.5f, 5.5f,
                        170f, aimed + i * 11f, 0f, 0f,
                        10, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.42f, 0.11f, 0.95f, 1.12f
                );
                shotTimer = 0.72f / fireRateMult;
            }
            case SPIRAL_RING -> {
                int count = 10;
                float step = 360f / count;
                for (int i = 0; i < count; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        108f, spiralAngle + i * step, 0f, 0f,
                        12, 0, true, 1, 4.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                spiralAngle = (spiralAngle + 18f) % 360f;
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.46f, 0.12f, 1.02f, 1.16f
                );
                shotTimer = 0.88f / fireRateMult;
            }
            case ARTILLERY_MORTAR -> {
                // Heavy singular artillery barrage
                float baseDir = (dx >= 0f) ? 60f : 120f;
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 5f, y + height, 11f, 11f,
                        230f + i * 30f, baseDir + i * 11f, 250f, 0f,
                        20, 0, true, 1, 3.8f,
                        WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.65f, 0.10f, 0.72f, 0.84f
                );
                shotTimer = 1.25f / fireRateMult;
            }
            case FLAK_WAVE -> {
                // Lighter rapid flak fan (2 turrets share the screen)
                for (int i = -2; i <= 2; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 6.5f, 6.5f,
                        145f + Math.abs(i) * 14f, aimed + i * 14f, 0f, 35f,
                        11, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.50f, 0.10f, 0.88f, 1.02f
                );
                shotTimer = 0.84f / fireRateMult;
            }
            default -> shotTimer = 1.0f;
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  COMMAND BRIDGE PHASE 2 ATTACKS (SCALED BY DIFFICULTY)
    // ══════════════════════════════════════════════════════════════

    public void updateBridgePhaseAttack(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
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

        bridgePatternTimer += dt;
        if (bridgePatternTimer >= 4.2f) {
            bridgePatternTimer = 0f;
            bridgePatternIndex = (bridgePatternIndex + 1) % 3;
            telegraphTimer = 0f;
            shotTimer = 0.25f;
        }

        float dx = player.getX() - getCenterX();
        float dy = (player.getY() + Player.HEIGHT * 0.5f) - getCenterY();
        float aimed = (float) Math.toDegrees(Math.atan2(dy, dx));

        if (bridgePatternIndex == 0) {
            // Pattern A: Rotating Dual Spiral Curtain
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                int arms = 8;
                float step = 360f / arms;
                for (int i = 0; i < arms; i++) {
                    pm.spawnCustom(
                        getCenterX() - 4f, getCenterY() - 4f, 8f, 8f,
                        115f * speedMult, spiralAngle + i * step, 0f, 0f,
                        15, 0, true, 1, 4.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                spiralAngle = (spiralAngle + 19f) % 360f;
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.56f, 0.12f, 0.80f, 1.05f
                );
                shotTimer = 0.52f / rateMult;
            }
        } else if (bridgePatternIndex == 1) {
            // Pattern B: Aimed 5-Way Fan + Parryable High-Velocity Rail Bolt
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                for (int i = -2; i <= 2; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        165f * speedMult, aimed + i * 14f, 0f, 0f,
                        16, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                pm.spawnCustom(
                    getCenterX() - 5f, getCenterY() - 2f, 12f, 5f,
                    260f * speedMult, aimed, 0f, 0f,
                    24, 0, true, 1, 2.8f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                    false, this, null
                );
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.56f, 0.12f, 0.80f, 1.05f
                );
                shotTimer = 0.92f / rateMult;
            }
        } else {
            // Pattern C: Cross-Deck Arcing Artillery + Left/Right Shockwaves
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                for (int side = -1; side <= 1; side += 2) {
                    float mortarAngle = (side < 0) ? 122f : 58f;
                    pm.spawnCustom(
                        getCenterX() - 4f, y + height - 8f, 9f, 9f,
                        220f * speedMult, mortarAngle, 250f, 0f,
                        18, 0, true, 1, 3.5f,
                        WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                        false, this, null
                    );
                    pm.spawnCustom(
                        getCenterX() - 7f, 444f, 14f, 18f,
                        165f * speedMult, side < 0 ? 180f : 0f, 0f, 0f,
                        20, -1, false, 2, 2.4f,
                        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.56f, 0.12f, 0.80f, 1.05f
                );
                shotTimer = 1.15f / rateMult;
            }
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  TELEGRAPHS & VISUALS
    // ══════════════════════════════════════════════════════════════

    public void renderTelegraphs(ShapeRenderer sr) {
        if (!active || sr == null) return;
        if (kind == TurretKind.RAILGUN && turretState == TurretState.FIRING && telegraphTimer > 0f) {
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

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        boolean shieldFlash = immuneFlashTimer > 0f;

        if (partType == PartType.TURRET) {
            renderTurret(sr, dx, flash, shieldFlash);
        } else {
            renderCommandBridge(sr, dx, flash, shieldFlash);
        }
    }

    private void renderTurret(ShapeRenderer sr, float dx, boolean flash, boolean shieldFlash) {
        if (riseProgress <= 0.02f) {
            // Draw closed armored deck hatch plate before rising
            sr.setColor(new Color(0.24f, 0.27f, 0.34f, 1f));
            sr.rect(dx - 3f, y - 2f, width + 6f, 5f);
            return;
        }

        float visibleH = height * riseProgress;
        float drawY = y;

        // Closed armored lock frame when INACTIVE, gold glow frame when VULNERABLE
        if (riseProgress >= 0.99f) {
            if (turretState == TurretState.INACTIVE) {
                sr.setColor(shieldFlash ? Color.WHITE : new Color(0.24f, 0.42f, 0.56f, 1f));
                sr.rect(dx - 2f, drawY - 1f, width + 4f, visibleH + 3f);
            } else if (turretState == TurretState.VULNERABLE) {
                float pulse = 0.72f + 0.28f * (float) Math.sin(stateTime * 14f);
                sr.setColor(new Color(1f, 0.85f * pulse, 0.15f, 1f));
                sr.rect(dx - 3f, drawY - 1f, width + 6f, visibleH + 4f);
            }
        }

        // Mounting base
        sr.setColor(flash ? Color.WHITE : new Color(0.30f, 0.33f, 0.40f, 1f));
        sr.rect(dx, drawY, width, visibleH * 0.45f);

        // Housing dome
        Color housingColor = switch (turretState) {
            case INACTIVE -> new Color(0.32f, 0.36f, 0.42f, 1f);
            case FIRING -> new Color(0.55f, 0.44f, 0.48f, 1f);
            case VULNERABLE -> new Color(0.68f, 0.58f, 0.30f, 1f);
        };
        sr.setColor(flash ? Color.WHITE : housingColor);
        sr.rect(dx + 4f, drawY + visibleH * 0.40f, Math.max(4f, width - 8f), visibleH * 0.52f);

        // Gun barrels (larger heavy barrel for Artillery/Railgun, twin lighter barrels for spread/flak)
        float barrelLen = width * 0.42f;
        float barrelX = faceLeft ? dx - barrelLen + 6f : dx + width - 6f;
        sr.setColor(flash ? Color.WHITE : new Color(0.20f, 0.22f, 0.26f, 1f));
        if (kind == TurretKind.RAILGUN || kind == TurretKind.ARTILLERY_MORTAR) {
            sr.rect(barrelX, drawY + visibleH * 0.56f, barrelLen + 4f, Math.max(3f, visibleH * 0.24f));
        } else {
            sr.rect(barrelX, drawY + visibleH * 0.50f, barrelLen, 3f);
            sr.rect(barrelX, drawY + visibleH * 0.72f, barrelLen, 3f);
        }

        // Core indicator
        Color coreColor = switch (turretState) {
            case INACTIVE -> Color.CYAN;
            case FIRING -> Color.RED;
            case VULNERABLE -> Color.GOLD;
        };
        sr.setColor(flash ? Color.WHITE : coreColor);
        sr.rect(dx + width * 0.5f - 3.5f, drawY + visibleH * 0.54f, 7f, Math.max(3f, visibleH * 0.22f));

        // Hatch collar at base while rising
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

    private void renderCommandBridge(ShapeRenderer sr, float dx, boolean flash, boolean shieldFlash) {
        if (invulnerable) {
            float pulse = 0.55f + 0.35f * (float) Math.sin(stateTime * 6f);
            sr.setColor(shieldFlash ? Color.WHITE : new Color(0.25f, 0.85f * pulse, 1f, 1f));
            sr.rect(dx - 4f, y - 2f, width + 8f, height + 6f);
        }

        sr.setColor(flash ? Color.WHITE : new Color(0.26f, 0.29f, 0.36f, 1f));
        sr.rect(dx, y, width, height * 0.65f);

        sr.setColor(flash ? Color.WHITE : new Color(0.36f, 0.40f, 0.48f, 1f));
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
    public TurretKind getKind() { return kind; }
    public TurretState getTurretState() { return turretState; }
}
