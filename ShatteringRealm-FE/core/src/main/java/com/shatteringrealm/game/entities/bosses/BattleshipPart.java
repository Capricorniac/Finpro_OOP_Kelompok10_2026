package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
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
        if (!active || player == null || pm == null || turretState != TurretState.FIRING) return;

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
                            getCenterX() - 4f, getCenterY() - 2f, 11f, 5f,
                            295f, aimAngleDeg + i * 7f, 0f, 0f,
                            22, 0, true, 1, 2.5f,
                            WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                            false, this, null
                        );
                    }
                    shotTimer = 1.45f / fireRateMult;
                }
                return;
            }
            shotTimer -= dt;
            if (shotTimer <= 0f) {
                telegraphTimer = 0.85f / Math.max(0.8f, fireRateMult);
                aimAngleDeg = aimed;
            }
            return;
        }

        shotTimer -= dt;
        if (shotTimer > 0f) return;

        switch (kind) {
            case TWIN_SPREAD -> {
                for (int i = -2; i <= 2; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        155f, aimed + i * 11f, 0f, 0f,
                        14, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                shotTimer = 0.95f / fireRateMult;
            }
            case SPIRAL_RING -> {
                int count = 10;
                float step = 360f / count;
                for (int i = 0; i < count; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        108f, spiralAngle + i * step, 0f, 0f,
                        12, 0, true, 1, 4.0f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                spiralAngle = (spiralAngle + 18f) % 360f;
                shotTimer = 0.85f / fireRateMult;
            }
            case ARTILLERY_MORTAR -> {
                float baseDir = (dx >= 0f) ? 62f : 118f;
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 4f, y + height, 9f, 9f,
                        215f + i * 28f, baseDir + i * 10f, 250f, 0f,
                        18, 0, true, 1, 3.6f,
                        WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                shotTimer = 1.15f / fireRateMult;
            }
            case FLAK_WAVE -> {
                for (int i = -3; i <= 3; i++) {
                    pm.spawnCustom(
                        getCenterX() - 4f, getCenterY() - 4f, 8f, 8f,
                        130f + Math.abs(i) * 14f, aimed + i * 15f, 0f, 35f,
                        14, 0, true, 1, 3.2f,
                        WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                        false, this, null
                    );
                }
                shotTimer = 1.05f / fireRateMult;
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
        // Closed armored lock frame when INACTIVE, gold glow frame when VULNERABLE
        if (turretState == TurretState.INACTIVE) {
            sr.setColor(shieldFlash ? Color.WHITE : new Color(0.24f, 0.42f, 0.56f, 1f));
            sr.rect(dx - 2f, y - 1f, width + 4f, height + 3f);
        } else if (turretState == TurretState.VULNERABLE) {
            float pulse = 0.72f + 0.28f * (float) Math.sin(stateTime * 14f);
            sr.setColor(new Color(1f, 0.85f * pulse, 0.15f, 1f));
            sr.rect(dx - 3f, y - 1f, width + 6f, height + 4f);
        }

        // Mounting base
        sr.setColor(flash ? Color.WHITE : new Color(0.30f, 0.33f, 0.40f, 1f));
        sr.rect(dx, y, width, height * 0.45f);

        // Housing dome
        Color housingColor = switch (turretState) {
            case INACTIVE -> new Color(0.32f, 0.36f, 0.42f, 1f);
            case FIRING -> new Color(0.55f, 0.44f, 0.48f, 1f);
            case VULNERABLE -> new Color(0.68f, 0.58f, 0.30f, 1f);
        };
        sr.setColor(flash ? Color.WHITE : housingColor);
        sr.rect(dx + 4f, y + height * 0.40f, width - 8f, height * 0.52f);

        // Twin gun barrels
        float barrelLen = width * 0.42f;
        float barrelX = faceLeft ? dx - barrelLen + 6f : dx + width - 6f;
        sr.setColor(flash ? Color.WHITE : new Color(0.20f, 0.22f, 0.26f, 1f));
        sr.rect(barrelX, y + height * 0.52f, barrelLen, 3.5f);
        sr.rect(barrelX, y + height * 0.72f, barrelLen, 3.5f);

        // Core indicator
        Color coreColor = switch (turretState) {
            case INACTIVE -> Color.CYAN;
            case FIRING -> Color.RED;
            case VULNERABLE -> Color.GOLD;
        };
        sr.setColor(flash ? Color.WHITE : coreColor);
        sr.rect(dx + width * 0.5f - 4f, y + height * 0.54f, 8f, 6f);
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
