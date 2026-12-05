package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.systems.ProjectileManager;

// dual blades weapon
public class DualBladesWeapon implements Weapon {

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
    private final Rectangle hitboxRect = new Rectangle();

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
        cooldownTimer = cooldown;
        swingTimer = SWING_DURATION;
        comboResetTimer = COMBO_RESET_TIME;
    }

    @Override
    public Rectangle getMeleeHitbox(Player player) {
        if (!isAttacking() || player == null) return null;

        float reach = (comboStep == 3) ? 26f : 18f;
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
}
