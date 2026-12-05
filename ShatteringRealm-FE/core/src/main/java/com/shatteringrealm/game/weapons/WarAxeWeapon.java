package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.managers.AssetsManager;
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

    private static final float SWING_DURATION = 0.22f;
    private static final float MOVEMENT_LOCK_DURATION = 0.2f;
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
        Rectangle perfectBox = getPerfectParryHitbox(player);
        if (cleave == null || perfectBox == null) return;

        for (Projectile p : projectileManager.getActiveProjectiles()) {
            if (!p.isFromPlayer() && p.canBeParried()) {
                Rectangle projBox = p.getHitbox();
                if (perfectBox.overlaps(projBox)) {
                    p.perfectParry(null, PARRY_SPEED_MULT);
                    pendingParryEvents.add(new ParryEvent(p.getCenterX(), p.getCenterY(), true));
                } else if (cleave.overlaps(projBox)) {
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
        perfectParryRect.set(
            cleave.x + (cleave.width - PERFECT_PARRY_W) / 2f,
            cleave.y + (cleave.height - PERFECT_PARRY_H) / 2f,
            PERFECT_PARRY_W,
            PERFECT_PARRY_H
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
    public void render(ShapeRenderer sr, SpriteBatch batch, Player player) {
        TextureRegion axeTex = AssetsManager.getInstance().getWeaponRegion(WeaponType.WAR_AXE);
        if (batch == null || axeTex == null || player == null) {
            renderDebug(sr, player);
            return;
        }

        // Translucent cleave + gold perfect-parry window indicator while swinging
        Rectangle cleave = getMeleeHitbox(player);
        if (cleave != null && sr != null) {
            Rectangle perfectBox = getPerfectParryHitbox(player);
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(1f, 0.50f, 0.31f, 0.26f);
            sr.rect(cleave.x, cleave.y, cleave.width, cleave.height);
            if (perfectBox != null) {
                sr.setColor(1f, 0.84f, 0f, 0.55f);
                sr.rect(perfectBox.x, perfectBox.y, perfectBox.width, perfectBox.height);
            }
            sr.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        boolean facingRight = player.isFacingRight();
        float h = 24f;
        float aspect = (float) axeTex.getRegionWidth() / Math.max(1f, axeTex.getRegionHeight());
        float w = h * aspect;
        float originX = w * 0.16f;
        float originY = h * 0.16f;

        float scaleX = facingRight ? 1f : -1f;
        float handX = player.getX() + (facingRight ? 2f : -2f);
        float handY = player.getY() + 11f;
        float rotation;
        if (swingTimer > 0f) {
            float t = 1f - (swingTimer / SWING_DURATION);
            float eased = 1f - (1f - t) * (1f - t);
            float swingDeg = 58f - 130f * eased;
            rotation = facingRight ? swingDeg : -swingDeg;
            handX += (facingRight ? 5f : -5f) * eased;
        } else {
            rotation = facingRight ? 14f : -14f;
        }

        batch.begin();
        batch.setColor(isAttacking() ? new Color(1f, 0.96f, 0.80f, 1f) : Color.WHITE);
        batch.draw(
            axeTex,
            handX - originX, handY - originY,
            originX, originY,
            w, h,
            scaleX, 1f,
            rotation
        );
        batch.setColor(Color.WHITE);
        batch.end();
    }

    @Override
    public void renderDebug(ShapeRenderer sr, Player player) {
        if (sr == null || player == null) return;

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

    public void addBonusDamage(int amount) { this.bonusDamage += amount; }
    public void setEffect(ProjectileEffect effect) {
        this.effect = (effect != null) ? effect : ProjectileEffect.KNOCKBACK;
    }
    public ProjectileEffect getEffect() { return effect; }
}
