package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.systems.ProjectileManager;

// war axe weapon
public class WarAxeWeapon implements Weapon {

    private static final float SWING_DURATION = 0.22f;
    private static final float MOVEMENT_LOCK_DURATION = 0.2f;
    private static final float PARRY_SPEED_MULT = 1.5f;
    private static final float CLEAVE_REACH = 30f;
    private static final float CLEAVE_HEIGHT = 32f;

    private float cooldown = WeaponType.WAR_AXE.getBaseCooldown();
    private float cooldownTimer = 0f;
    private float swingTimer = 0f;

    private int bonusDamage = 0;
    private ProjectileEffect effect = ProjectileEffect.KNOCKBACK;
    private final Rectangle hitboxRect = new Rectangle();

    @Override
    public WeaponType getType() {
        return WeaponType.WAR_AXE;
    }

    @Override
    public void update(float dt) {
        if (cooldownTimer > 0f) {
            cooldownTimer = Math.max(0f, cooldownTimer - dt);
        }
        if (swingTimer > 0f) {
            swingTimer = Math.max(0f, swingTimer - dt);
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
        return WeaponType.WAR_AXE.getBaseDamage() + bonusDamage;
    }

    @Override
    public void attack(Player player, ProjectileManager projectileManager) {
        if (player == null || !canAttack()) return;

        cooldownTimer = cooldown;
        swingTimer = SWING_DURATION;
        player.lockMovement(MOVEMENT_LOCK_DURATION);
        parryOverlappingProjectiles(player, projectileManager);
    }

    @Override
    public void onUpdateCombat(Player player, ProjectileManager projectileManager) {
        if (isAttacking()) {
            parryOverlappingProjectiles(player, projectileManager);
        }
    }

    private void parryOverlappingProjectiles(Player player, ProjectileManager projectileManager) {
        if (projectileManager == null) return;
        Rectangle cleave = getMeleeHitbox(player);
        if (cleave == null) return;

        for (Projectile p : projectileManager.getActiveProjectiles()) {
            if (!p.isFromPlayer() && p.canBeParried() && cleave.overlaps(p.getHitbox())) {
                p.parry(null, PARRY_SPEED_MULT);
            }
        }
    }

    @Override
    public Rectangle getMeleeHitbox(Player player) {
        if (!isAttacking() || player == null) return null;

        float halfW = Player.WIDTH / 2f;
        float startX = player.isFacingRight() ? (player.getX() + halfW) : (player.getX() - halfW - CLEAVE_REACH);
        float startY = player.getY();

        hitboxRect.set(startX, startY, CLEAVE_REACH, CLEAVE_HEIGHT);
        return hitboxRect;
    }

    @Override
    public void renderDebug(ShapeRenderer sr, Player player) {
        if (sr == null || player == null) return;

        Rectangle cleave = getMeleeHitbox(player);
        if (cleave != null) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(Color.CORAL);
            sr.rect(cleave.x, cleave.y, cleave.width, cleave.height);
            sr.end();
        }
    }

    // buff modifiers

    public void addBonusDamage(int amount) { this.bonusDamage += amount; }
    public void setEffect(ProjectileEffect effect) {
        this.effect = (effect != null) ? effect : ProjectileEffect.KNOCKBACK;
    }
    public ProjectileEffect getEffect() { return effect; }
}
