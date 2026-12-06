package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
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
    public void renderDebug(ShapeRenderer sr, Player player) {
        if (sr == null || player == null) return;

        // extended dash phase aura while upgraded dash i-frames are active
        if (dashUpgradeUnlocked && player.isDashGrantsIFrames() && player.getDashIFrameTimer() > 0f) {
            Rectangle b = player.getBounds();
            sr.begin(ShapeRenderer.ShapeType.Line);
            sr.setColor(Color.CYAN);
            sr.rect(b.x - 2f, b.y - 2f, b.width + 4f, b.height + 4f);
            sr.end();
        }

        Rectangle slash = getMeleeHitbox(player);
        if (slash != null) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(comboStep == 3 ? Color.GOLD : Color.CYAN);
            sr.rect(slash.x, slash.y, slash.width, slash.height);
            sr.end();
        }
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
