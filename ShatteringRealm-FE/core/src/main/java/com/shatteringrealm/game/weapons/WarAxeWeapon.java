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

// war axe weapon
public class WarAxeWeapon implements Weapon {

    public static class ParryEvent {
        public final float x;
        public final float y;
        public final boolean perfect;

        public ParryEvent(float x, float y, boolean perfect) {
            this.x = x;
            this.y = y;
            this.perfect = perfect;
        }
    }

    public static final float DEFAULT_MOVEMENT_LOCK = 0.2f;
    private static final float SWING_DURATION = 0.22f;
    private static final float PARRY_SPEED_MULT = 1.5f;
    private static final float CLEAVE_REACH = 30f;
    private static final float CLEAVE_HEIGHT = 32f;
    private static final float PERFECT_PARRY_W = 10f;
    private static final float PERFECT_PARRY_H = 14f;

    private float cooldown = WeaponType.WAR_AXE.getBaseCooldown();
    private float cooldownTimer = 0f;
    private float swingTimer = 0f;

    private int bonusDamage = 0;
    private ProjectileEffect effect = ProjectileEffect.KNOCKBACK;
    private boolean dashUpgradeUnlocked = false;
    private boolean shockwaveOnSwing = false;
    private float movementLockDuration = DEFAULT_MOVEMENT_LOCK;
    private float cooldownMultiplier = 1.0f;
    private float extraParryWindow = 0f;
    private final Rectangle hitboxRect = new Rectangle();
    private final Rectangle perfectParryRect = new Rectangle();
    private final List<ParryEvent> pendingParryEvents = new ArrayList<>();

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

        cooldownTimer = cooldown * cooldownMultiplier;
        swingTimer = SWING_DURATION;
        player.lockMovement(movementLockDuration);
        parryOverlappingProjectiles(player, projectileManager);

        if (shockwaveOnSwing && projectileManager != null) {
            boolean right = player.isFacingRight();
            float sx = right ? (player.getX() + Player.WIDTH * 0.5f) : (player.getX() - Player.WIDTH * 0.5f - 14f);
            float sy = player.getY() + 2f;
            int waveDmg = Math.max(1, Math.round(getDamage() * 0.7f));
            Projectile wave = projectileManager.spawnCustom(
                sx, sy, 14f, 20f,
                250f, right ? 0f : 180f, 0f, 0f,
                waveDmg, -1, false, 1, 0.9f,
                WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
                true, null, null
            );
            if (wave != null) {
                wave.setColor(Color.CYAN);
            }
        }
    }

    @Override
    public void onUpdateCombat(Player player, ProjectileManager projectileManager) {
        if (isAttacking()) {
            parryOverlappingProjectiles(player, projectileManager);
        }
        if (dashUpgradeUnlocked && player != null && player.isDashing()) {
            deflectOverlappingProjectilesOnDash(player, projectileManager);
        }
    }

    // deflect any enemy projectile while dashing (even unparryable)
    private void deflectOverlappingProjectilesOnDash(Player player, ProjectileManager projectileManager) {
        if (projectileManager == null) return;
        Rectangle bounds = player.getBounds();
        float pad = 4f;
        hitboxRect.set(bounds.x - pad, bounds.y - pad, bounds.width + pad * 2f, bounds.height + pad * 2f);

        for (Projectile p : projectileManager.getActiveProjectiles()) {
            if (!p.isFromPlayer() && hitboxRect.overlaps(p.getHitbox())) {
                if (p.forceDeflect(null, PARRY_SPEED_MULT)) {
                    pendingParryEvents.add(new ParryEvent(p.getCenterX(), p.getCenterY(), false));
                }
            }
        }
    }

    private void parryOverlappingProjectiles(Player player, ProjectileManager projectileManager) {
        if (projectileManager == null) return;
        Rectangle cleave = getMeleeHitbox(player);
        Rectangle perfectBox = getPerfectParryHitbox(player);
        if (cleave == null || perfectBox == null) return;

        for (Projectile p : projectileManager.getActiveProjectiles()) {
            if (!p.isFromPlayer()) {
                Rectangle projBox = p.getHitbox();
                if (p.canBeParried() && perfectBox.overlaps(projBox)) {
                    p.perfectParry(null, PARRY_SPEED_MULT);
                    pendingParryEvents.add(new ParryEvent(p.getCenterX(), p.getCenterY(), true));
                } else if ((p.canBeParried() || p.isDestructible()) && cleave.overlaps(projBox)) {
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

    public Rectangle getPerfectParryHitbox(Player player) {
        Rectangle cleave = getMeleeHitbox(player);
        if (cleave == null) return null;
        float pw = PERFECT_PARRY_W + extraParryWindow;
        float ph = PERFECT_PARRY_H + extraParryWindow;
        perfectParryRect.set(
            cleave.x + (cleave.width - pw) / 2f,
            cleave.y + (cleave.height - ph) / 2f,
            pw,
            ph
        );
        return perfectParryRect;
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

        // dash deflection barrier outline when dash upgrade is unlocked
        if (dashUpgradeUnlocked && player.isDashing()) {
            Rectangle b = player.getBounds();
            sr.begin(ShapeRenderer.ShapeType.Line);
            sr.setColor(Color.ORANGE);
            sr.rect(b.x - 4f, b.y - 4f, b.width + 8f, b.height + 8f);
            sr.end();
        }

        Rectangle cleave = getMeleeHitbox(player);
        if (cleave != null) {
            Rectangle perfectBox = getPerfectParryHitbox(player);
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(Color.CORAL);
            sr.rect(cleave.x, cleave.y, cleave.width, cleave.height);
            if (perfectBox != null) {
                sr.setColor(Color.GOLD);
                sr.rect(perfectBox.x, perfectBox.y, perfectBox.width, perfectBox.height);
            }
            sr.end();
        }
    }

    // buff modifiers

    @Override
    public void addBonusDamage(int amount) { this.bonusDamage += amount; }
    @Override
    public void setBonusDamage(int amount) { this.bonusDamage = Math.max(0, amount); }
    @Override
    public void setDashUpgradeUnlocked(boolean unlocked) { this.dashUpgradeUnlocked = unlocked; }
    @Override
    public boolean isDashUpgradeUnlocked() { return dashUpgradeUnlocked; }
    public void setEffect(ProjectileEffect effect) {
        this.effect = (effect != null) ? effect : ProjectileEffect.KNOCKBACK;
    }
    public ProjectileEffect getEffect() { return effect; }
    public void setShockwaveOnSwing(boolean enabled) { this.shockwaveOnSwing = enabled; }
    public void setMovementLockDuration(float duration) { this.movementLockDuration = Math.max(0.02f, duration); }
    public float getMovementLockDuration() { return movementLockDuration; }
    public void setCooldownMultiplier(float mult) { this.cooldownMultiplier = Math.max(0.25f, mult); }
    public float getCooldownMultiplier() { return cooldownMultiplier; }
    public void setExtraParryWindow(float extraParryWindow) { this.extraParryWindow = Math.max(0f, extraParryWindow); }
    public float getExtraParryWindow() { return extraParryWindow; }
}
