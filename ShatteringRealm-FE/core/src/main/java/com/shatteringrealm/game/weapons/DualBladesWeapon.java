package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.ProjectileManager;

import java.util.ArrayList;
import java.util.List;

// dual blades weapon
public class DualBladesWeapon implements Weapon {

    public static class ParryEvent {
        public final float x;
        public final float y;
        public final boolean parried;

        public ParryEvent(float x, float y, boolean parried) {
            this.x = x;
            this.y = y;
            this.parried = parried;
        }
    }

    private static final float SWING_DURATION = 0.10f;
    private static final float COMBO_RESET_TIME = 0.75f;

    private float cooldown = WeaponType.DUAL_BLADES.getBaseCooldown();
    private float cooldownTimer = 0f;
    private float swingTimer = 0f;
    private float comboResetTimer = 0f;
    private int comboStep = 0; // 1, 2, 3 (3 = finisher)

    private int bonusDamage = 0;
    private ProjectileEffect effect = ProjectileEffect.NONE;
    private boolean dashUpgradeUnlocked = false;
    private boolean shockwaveOnFinisher = false;
    private float cooldownMultiplier = 1.0f;
    private float extraReach = 0f;
    private final Rectangle hitboxRect = new Rectangle();
    private final List<ParryEvent> pendingParryEvents = new ArrayList<>();

    @Override
    public WeaponType getType() {
        return WeaponType.DUAL_BLADES;
    }

    @Override
    public void update(float dt) {
        if (cooldownTimer > 0f) {
            cooldownTimer = Math.max(0f, cooldownTimer - dt);
        }
        if (swingTimer > 0f) {
            swingTimer = Math.max(0f, swingTimer - dt);
        }
        if (comboResetTimer > 0f) {
            comboResetTimer -= dt;
            if (comboResetTimer <= 0f) {
                comboResetTimer = 0f;
                comboStep = 0;
            }
        }
    }

    @Override
    public boolean canAttack() {
        return cooldownTimer <= 0f;
    }

    @Override
    public boolean isAttacking() {
        return swingTimer > 0f;
    }

    @Override
    public int getDamage() {
        int base = WeaponType.DUAL_BLADES.getBaseDamage();
        return (comboStep == 3 ? base * 2 : base) + bonusDamage;
    }

    @Override
    public void attack(Player player, ProjectileManager projectileManager) {
        if (player == null || !canAttack()) return;

        comboStep = (comboStep % 3) + 1;
        cooldownTimer = cooldown * cooldownMultiplier;
        swingTimer = SWING_DURATION;
        comboResetTimer = COMBO_RESET_TIME;

        String daggerSfx = switch (comboStep) {
            case 2 -> AssetsManager.SFX_DAGGER_HIT_2;
            case 3 -> AssetsManager.SFX_DAGGER_DOUBLE_HIT;
            default -> AssetsManager.SFX_DAGGER_HIT_1;
        };
        float pitch = (comboStep == 3) ? 1.04f : MathUtils.random(0.96f, 1.05f);
        AudioManager.getInstance().playSound(daggerSfx, 0.80f, pitch, 0f);
        handleProjectileSlash(player, projectileManager);

        if (shockwaveOnFinisher && comboStep == 3 && projectileManager != null) {
            boolean right = player.isFacingRight();
            float sx = right ? (player.getX() + Player.WIDTH * 0.5f) : (player.getX() - Player.WIDTH * 0.5f - 14f);
            float sy = player.getY() + 4f;
            Projectile wave = projectileManager.spawnCustom(
                sx, sy, 14f, 20f,
                280f, right ? 0f : 180f, 0f, 0f,
                getDamage(), -1, false, 1, 0.9f,
                WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
                true, null, null
            );
            if (wave != null) {
                wave.setColor(Color.GOLD);
            }
        }
    }

    @Override
    public void onUpdateCombat(Player player, ProjectileManager projectileManager) {
        handleProjectileSlash(player, projectileManager);
    }

    private void handleProjectileSlash(Player player, ProjectileManager pm) {
        if (pm == null || player == null || !isAttacking()) return;
        Rectangle slash = getMeleeHitbox(player);
        if (slash == null) return;

        for (Projectile p : pm.getActiveProjectiles()) {
            if (!p.isFromPlayer() && slash.overlaps(p.getHitbox())) {
                if (p.canBeParried()) {
                    p.perfectParry(null, 1.4f);
                    pendingParryEvents.add(new ParryEvent(p.getCenterX(), p.getCenterY(), true));
                } else if (p.isDestructible()) {
                    pendingParryEvents.add(new ParryEvent(p.getCenterX(), p.getCenterY(), false));
                    p.destroy();
                }
            }
        }
    }

    public List<ParryEvent> consumeParryEvents() {
        if (pendingParryEvents.isEmpty()) return List.of();
        List<ParryEvent> copy = new ArrayList<>(pendingParryEvents);
        pendingParryEvents.clear();
        return copy;
    }

    @Override
    public Rectangle getMeleeHitbox(Player player) {
        if (!isAttacking() || player == null) return null;

        float reach = ((comboStep == 3) ? 26f : 18f) + extraReach;
        float height = 22f;
        float halfW = Player.WIDTH / 2f;
        float startX = player.isFacingRight() ? (player.getX() + halfW) : (player.getX() - halfW - reach);
        float startY = player.getY() + 3f;

        hitboxRect.set(startX, startY, reach, height);
        return hitboxRect;
    }

    @Override
    public float getExtraDashIFrames() {
        return dashUpgradeUnlocked ? 0.25f : 0f;
    }

    @Override
    public void render(ShapeRenderer sr, SpriteBatch batch, Player player) {
        if (player == null) return;
        AssetsManager assets = AssetsManager.getInstance();
        if (batch != null && assets.hasIntegratedPlayerSprites(WeaponType.DUAL_BLADES)) {
            return;
        }
        TextureRegion bladesTex = assets.getWeaponRegion(WeaponType.DUAL_BLADES);
        if (batch == null || bladesTex == null) {
            return;
        }

        boolean facingRight = player.isFacingRight();
        float size = 18f;
        float origin = size / 2f;
        float scaleX = facingRight ? 1f : -1f;
        float lunge = 0f;
        float rotation;
        if (swingTimer > 0f) {
            float t = 1f - (swingTimer / SWING_DURATION);
            float baseSwing = switch (comboStep) {
                case 2 -> -45f + 115f * t;
                case 3 -> 75f - 165f * t;
                default -> 55f - 125f * t;
            };
            rotation = facingRight ? baseSwing : -baseSwing;
            lunge = (facingRight ? 6f : -6f) * (1f - Math.abs(0.5f - t));
        } else {
            rotation = facingRight ? -18f : 18f;
        }

        float cx = player.getX() + (facingRight ? 6f : -6f) + lunge;
        float cy = player.getY() + Player.HEIGHT * 0.45f;

        batch.begin();
        batch.setColor(isAttacking() && comboStep == 3 ? Color.GOLD : Color.WHITE);
        batch.draw(
            bladesTex,
            cx - origin, cy - origin,
            origin, origin,
            size, size,
            scaleX, 1f,
            rotation
        );
        batch.setColor(Color.WHITE);
        batch.end();
    }

    @Override
    public void renderDebug(ShapeRenderer sr, Player player) {
        // Colored hitbox/hurtbox debug shapes intentionally removed
    }

    public float getSwingProgress() {
        return swingTimer > 0f ? 1f - (swingTimer / SWING_DURATION) : 0f;
    }

    // buff & combo getters

    @Override
    public void addBonusDamage(int amount) { this.bonusDamage += amount; }
    @Override
    public void setBonusDamage(int amount) { this.bonusDamage = Math.max(0, amount); }
    @Override
    public void setDashUpgradeUnlocked(boolean unlocked) { this.dashUpgradeUnlocked = unlocked; }
    @Override
    public boolean isDashUpgradeUnlocked() { return dashUpgradeUnlocked; }
    public void setEffect(ProjectileEffect effect) {
        this.effect = (effect != null) ? effect : ProjectileEffect.NONE;
    }
    public ProjectileEffect getEffect() { return effect; }
    public int getComboStep() { return comboStep; }
    public void setShockwaveOnFinisher(boolean enabled) { this.shockwaveOnFinisher = enabled; }
    public void setCooldownMultiplier(float mult) { this.cooldownMultiplier = Math.max(0.25f, mult); }
    public float getCooldownMultiplier() { return cooldownMultiplier; }
    public void setExtraReach(float extraReach) { this.extraReach = Math.max(0f, extraReach); }
    public float getExtraReach() { return extraReach; }
}
