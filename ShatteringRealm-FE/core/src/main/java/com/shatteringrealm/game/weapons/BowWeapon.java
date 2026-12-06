package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.GameObject;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.patterns.projectile.HomingMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.LinearMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.ProjectileMovementStrategy;
import com.shatteringrealm.game.systems.ProjectileManager;

import java.util.List;

// bow weapon
public class BowWeapon implements Weapon {

    public static final float MAX_CHARGE_TIME = 0.5f;
    public static final int MIN_CHARGE_DAMAGE = WeaponType.BOW.getBaseDamage(); // 18
    public static final int MAX_CHARGE_DAMAGE = 30;
    public static final float EMPOWER_DAMAGE_MULT = 1.5f;
    public static final float MAX_CHARGE_SPEED = 480f;

    private float cooldown = WeaponType.BOW.getBaseCooldown();
    private float cooldownTimer = 0f;
    private float drawFlashTimer = 0f;

    // charge & empower state
    private boolean charging = false;
    private float chargeTimer = 0f;
    private boolean empowered = false;
    private boolean pendingEmpowerEvent = false;
    private boolean attackHeld = false;

    private List<? extends GameObject> homingTargets;

    private int bonusDamage = 0;
    private int bonusPierce = 0;
    private int extraArrows = 0;
    private ProjectileEffect effect = ProjectileEffect.NONE;
    private boolean dashUpgradeUnlocked = false;
    private float chargeTimeMultiplier = 1.0f;
    private boolean explosiveChargedArrows = false;
    private boolean cutDestructibleBullets = false;
    private boolean fullChargeHoming = false;
    private boolean plagueArrows = false;

    @Override
    public WeaponType getType() {
        return WeaponType.BOW;
    }

    @Override
    public void update(float dt) {
        if (cooldownTimer > 0f) {
            cooldownTimer = Math.max(0f, cooldownTimer - dt);
        }
        if (drawFlashTimer > 0f) {
            drawFlashTimer = Math.max(0f, drawFlashTimer - dt);
        }
        if (charging) {
            chargeTimer = Math.min(getEffectiveMaxChargeTime(), chargeTimer + dt);
        }
    }

    @Override
    public boolean canAttack() {
        return cooldownTimer <= 0f;
    }

    @Override
    public boolean isAttacking() {
        return charging || drawFlashTimer > 0f;
    }

    @Override
    public int getDamage() {
        if (charging) {
            return getCalculatedDamage();
        }
        return MIN_CHARGE_DAMAGE + bonusDamage;
    }

    @Override
    public void attack(Player player, ProjectileManager projectileManager) {
        if (!charging && canAttack()) {
            startCharge();
        }
    }

    @Override
    public void setAttackHeld(boolean held, Player player, ProjectileManager projectileManager) {
        attackHeld = held;
        if (held) {
            if (!charging && canAttack() && !player.isRolling() && !player.isWallSliding()) {
                startCharge();
            }
        } else if (charging) {
            fireChargedShot(player, projectileManager);
        }
    }

    @Override
    public void setHomingTargets(List<? extends GameObject> targets) {
        this.homingTargets = targets;
    }

    @Override
    public void onUpdateCombat(Player player, ProjectileManager projectileManager) {
        if (player == null || projectileManager == null) return;

        // resume charging if attack is still held when cooldown finishes
        if (attackHeld && !charging && canAttack() && !player.isRolling() && !player.isWallSliding()) {
            startCharge();
        }

        // instant full charge + empower + homing only when dash upgrade is unlocked
        if (!dashUpgradeUnlocked || !charging || empowered) return;
        boolean activelyDodging = player.isDashing() || player.isRolling() || player.getDashIFrameTimer() > 0f;
        if (!activelyDodging || !player.isInvulnerable()) return;

        Rectangle playerBounds = player.getBounds();
        for (Projectile p : projectileManager.getActiveProjectiles()) {
            if (p == null || p.isFromPlayer()) continue;
            if (p.getHitbox().overlaps(playerBounds)) {
                chargeTimer = getEffectiveMaxChargeTime();
                empowered = true;
                pendingEmpowerEvent = true;
                break;
            }
        }
    }

    private void startCharge() {
        charging = true;
        chargeTimer = 0f;
        empowered = false;
    }

    private void fireChargedShot(Player player, ProjectileManager projectileManager) {
        float ratio = getChargeRatio();
        boolean fullCharge = isFullyCharged();
        boolean wasEmpowered = empowered;

        int damage = getCalculatedDamage();
        float speed = getArrowSpeed(ratio);
        float gravity = getArrowGravity(ratio);
        float baseAngle = getAimAngle(player.isFacingRight(), ratio);

        charging = false;
        chargeTimer = 0f;
        empowered = false;
        cooldownTimer = cooldown;
        drawFlashTimer = 0.10f;

        if (projectileManager == null) return;

        ProjectileType preset = ProjectileType.ARROW;
        AudioManager.getInstance().playSound(
            AssetsManager.SFX_PLAYER_BOW_SHOOT,
            0.85f,
            MathUtils.random(0.95f, 1.05f),
            0f
        );
        boolean right = player.isFacingRight();
        float spawnX = player.getX() + (right ? 8f : -14f);
        float spawnY = player.getY() + Player.HEIGHT * 0.55f;

        int totalArrows = 1 + extraArrows;
        float spreadStep = 8f;
        float startAngle = baseAngle - ((totalArrows - 1) * spreadStep / 2f);
        int pierce = preset.getPierceCount() + bonusPierce;

        WallBehavior wallBehavior = WallBehavior.DESTROY_ON_WALL;
        ProjectileEffect shotEffect = effect;
        if (plagueArrows && shotEffect == ProjectileEffect.NONE) {
            shotEffect = ProjectileEffect.POISON;
        } else if (explosiveChargedArrows && ratio >= 0.5f && shotEffect == ProjectileEffect.NONE) {
            shotEffect = ProjectileEffect.BURN;
        }

        for (int i = 0; i < totalArrows; i++) {
            float angle = startAngle + i * spreadStep;
            ProjectileMovementStrategy strategy = null;
            if (wasEmpowered && homingTargets != null && !homingTargets.isEmpty()) {
                strategy = new HomingMovementStrategy(homingTargets, 540f, 3.0f, speed * 1.15f);
            } else if (fullCharge && fullChargeHoming && homingTargets != null && !homingTargets.isEmpty()) {
                strategy = new HomingMovementStrategy(homingTargets, 280f, 3.0f, speed * 1.10f);
            } else if (fullCharge) {
                strategy = new LinearMovementStrategy(speed, speed * 1.15f);
            }

            Projectile spawned = projectileManager.spawnCustom(
                spawnX, spawnY, preset.getWidth(), preset.getHeight(),
                speed, angle, gravity, preset.getAcceleration(),
                damage, pierce, preset.isParryable(),
                preset.getHp(), preset.getLifetime(),
                wallBehavior, shotEffect,
                preset, true, null, strategy
            );
            if (spawned != null) {
                if (wasEmpowered) {
                    spawned.setColor(Color.CYAN);
                } else if (fullCharge) {
                    spawned.setColor(Color.GOLD);
                }
            }
        }
    }

    public float getEffectiveMaxChargeTime() {
        return MAX_CHARGE_TIME * chargeTimeMultiplier;
    }

    public float getChargeRatio() {
        return Math.max(0f, Math.min(1f, chargeTimer / getEffectiveMaxChargeTime()));
    }

    public boolean isCharging() {
        return charging;
    }

    public boolean isFullyCharged() {
        return charging && chargeTimer >= getEffectiveMaxChargeTime() - 0.0001f;
    }

    public boolean isEmpowered() {
        return empowered;
    }

    public float getChargeTimer() {
        return chargeTimer;
    }

    public boolean consumePendingEmpowerEvent() {
        boolean result = pendingEmpowerEvent;
        pendingEmpowerEvent = false;
        return result;
    }

    public int getCalculatedDamage() {
        float ratio = getChargeRatio();
        int scaled = MIN_CHARGE_DAMAGE + Math.round((MAX_CHARGE_DAMAGE - MIN_CHARGE_DAMAGE) * ratio);
        if (empowered) {
            scaled = Math.round(MAX_CHARGE_DAMAGE * EMPOWER_DAMAGE_MULT);
        }
        return scaled + bonusDamage;
    }

    private float getArrowSpeed(float ratio) {
        float baseSpeed = ProjectileType.ARROW.getSpeed();
        return baseSpeed + (MAX_CHARGE_SPEED - baseSpeed) * ratio;
    }

    private float getArrowGravity(float ratio) {
        if (ratio >= 1f || empowered) return 0f;
        return ProjectileType.ARROW.getGravity() * (1f - ratio);
    }

    private float getAimAngle(boolean facingRight, float ratio) {
        float tilt = 10f * (1f - ratio);
        return facingRight ? tilt : (180f - tilt);
    }

    @Override
    public Rectangle getMeleeHitbox(Player player) {
        return null;
    }

    @Override
    public void render(ShapeRenderer sr, SpriteBatch batch, Player player) {
        TextureRegion bowTex = AssetsManager.getInstance().getWeaponRegion(WeaponType.BOW);
        if (batch == null || bowTex == null || player == null) {
            renderDebug(sr, player);
            return;
        }

        boolean facingRight = player.isFacingRight();
        float h = 21f;
        float aspect = (float) bowTex.getRegionWidth() / Math.max(1f, bowTex.getRegionHeight());
        float w = Math.max(11f, h * aspect);
        float originX = w / 2f;
        float originY = h / 2f;

        float recoil = isAttacking() ? (facingRight ? -2f : 2f) : 0f;
        float centerX = player.getX() + (facingRight ? 6.5f : -6.5f) + recoil;
        float centerY = player.getY() + Player.HEIGHT * 0.50f;
        // Native bow.jpg curves left "( |", so flip horizontally when facing right "| )".
        float scaleX = facingRight ? -1f : 1f;
        float scaleY = isAttacking() ? 1.08f : 1f;

        batch.begin();
        batch.setColor(isAttacking() ? new Color(1f, 0.96f, 0.72f, 1f) : Color.WHITE);
        batch.draw(
            bowTex,
            centerX - originX, centerY - originY,
            originX, originY,
            w, h,
            scaleX, scaleY,
            0f
        );
        batch.setColor(Color.WHITE);
        batch.end();

        if (charging && sr != null) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            renderChargeOverlay(sr, player, facingRight);
            sr.end();
        }
    }

    @Override
    public void renderDebug(ShapeRenderer sr, Player player) {
        if (sr == null || player == null) return;
        boolean right = player.isFacingRight();
        float bowX = right ? player.getX() + Player.WIDTH * 0.5f : player.getX() - Player.WIDTH * 0.5f - 3f;
        float bowY = player.getY() + Player.HEIGHT * 0.4f;

        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (empowered) {
            sr.setColor(Color.CYAN);
        } else if (isFullyCharged() || drawFlashTimer > 0f) {
            sr.setColor(Color.GOLD);
        } else if (charging) {
            sr.setColor(Color.LIGHT_GRAY);
        } else {
            sr.setColor(new Color(0.65f, 0.45f, 0.25f, 1f));
        }
        sr.rect(bowX, bowY, 3f, 14f);

        if (charging) {
            renderChargeOverlay(sr, player, right);
        }
        sr.end();
    }

    private void renderChargeOverlay(ShapeRenderer sr, Player player, boolean right) {
        float ratio = getChargeRatio();
        float speed = getArrowSpeed(ratio);
        float gravity = getArrowGravity(ratio);
        float angleDeg = getAimAngle(right, ratio);
        float rad = (float) Math.toRadians(angleDeg);

        float px = player.getX() + (right ? 8f : -14f) + ProjectileType.ARROW.getWidth() * 0.5f;
        float py = player.getY() + Player.HEIGHT * 0.55f + ProjectileType.ARROW.getHeight() * 0.5f;
        float pvx = (float) Math.cos(rad) * speed;
        float pvy = (float) Math.sin(rad) * speed;

        sr.setColor(empowered ? Color.CYAN : (isFullyCharged() ? Color.GOLD : new Color(1f, 1f, 1f, 0.75f)));
        float stepDt = 0.045f;
        int steps = 14;
        for (int i = 0; i < steps; i++) {
            float nextVx = pvx;
            float nextVy = pvy - gravity * stepDt;
            float nextX = px + nextVx * stepDt;
            float nextY = py + nextVy * stepDt;
            sr.rectLine(px, py, nextX, nextY, isFullyCharged() ? 2.0f : 1.5f);
            px = nextX;
            py = nextY;
            pvx = nextVx;
            pvy = nextVy;
        }

        float barW = 24f;
        float barH = 3f;
        float barX = player.getX() - barW * 0.5f;
        float barY = player.getY() + Player.HEIGHT + 6f;
        sr.setColor(new Color(0.15f, 0.15f, 0.2f, 0.85f));
        sr.rect(barX, barY, barW, barH);
        sr.setColor(empowered ? Color.CYAN : (isFullyCharged() ? Color.GOLD : Color.WHITE));
        sr.rect(barX, barY, barW * ratio, barH);
    }

    @Override
    public void addBonusDamage(int amount) { this.bonusDamage += amount; }
    @Override
    public void setBonusDamage(int amount) { this.bonusDamage = Math.max(0, amount); }
    @Override
    public void setDashUpgradeUnlocked(boolean unlocked) { this.dashUpgradeUnlocked = unlocked; }
    @Override
    public boolean isDashUpgradeUnlocked() { return dashUpgradeUnlocked; }
    public void addBonusPierce(int amount) { this.bonusPierce += amount; }
    public void setBonusPierce(int bonusPierce) { this.bonusPierce = Math.max(0, bonusPierce); }
    public void addExtraArrows(int amount) { this.extraArrows = Math.max(0, this.extraArrows + amount); }
    public void setExtraArrows(int extraArrows) { this.extraArrows = Math.max(0, extraArrows); }
    public void setChargeTimeMultiplier(float mult) { this.chargeTimeMultiplier = Math.max(0.25f, mult); }
    public void setExplosiveChargedArrows(boolean enabled) { this.explosiveChargedArrows = enabled; }
    public boolean isExplosiveChargedArrows() { return explosiveChargedArrows; }
    public void setCutDestructibleBullets(boolean enabled) { this.cutDestructibleBullets = enabled; }
    public boolean isCutDestructibleBullets() { return cutDestructibleBullets; }
    public void setFullChargeHoming(boolean enabled) { this.fullChargeHoming = enabled; }
    public void setPlagueArrows(boolean enabled) { this.plagueArrows = enabled; }
    public boolean isPlagueArrows() { return plagueArrows; }
    public void setEffect(ProjectileEffect effect) {
        this.effect = (effect != null) ? effect : ProjectileEffect.NONE;
    }
    public void setCooldown(float cooldown) { this.cooldown = Math.max(0.05f, cooldown); }
    public ProjectileEffect getEffect() { return effect; }
}
