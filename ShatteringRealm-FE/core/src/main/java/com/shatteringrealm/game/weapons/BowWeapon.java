package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.ProjectileManager;

// bow weapon
public class BowWeapon implements Weapon {

    private float cooldown = WeaponType.BOW.getBaseCooldown();
    private float cooldownTimer = 0f;
    private float drawFlashTimer = 0f;

    // buff modifiers
    private int bonusDamage = 0;
    private int bonusPierce = 0;
    private int extraArrows = 0;
    private ProjectileEffect effect = ProjectileEffect.NONE;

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
    }

    @Override
    public boolean canAttack() {
        return cooldownTimer <= 0f;
    }

    @Override
    public boolean isAttacking() {
        return drawFlashTimer > 0f;
    }

    @Override
    public int getDamage() {
        return WeaponType.BOW.getBaseDamage() + bonusDamage;
    }

    @Override
    public void attack(Player player, ProjectileManager projectileManager) {
        if (player == null || projectileManager == null || !canAttack()) return;

        cooldownTimer = cooldown;
        drawFlashTimer = 0.08f;

        AudioManager.getInstance().playSound(
            AssetsManager.SFX_PLAYER_BOW_SHOOT,
            0.85f,
            MathUtils.random(0.95f, 1.05f),
            0f
        );

        boolean right = player.isFacingRight();
        float spawnX = player.getX() + (right ? 8f : -14f);
        float spawnY = player.getY() + Player.HEIGHT * 0.55f;
        float baseAngle = right ? 10f : 170f;

        int totalArrows = 1 + extraArrows;
        float spreadStep = 6f;
        float startAngle = baseAngle - ((totalArrows - 1) * spreadStep / 2f);
        boolean buffed = bonusDamage != 0 || bonusPierce != 0 || effect != ProjectileEffect.NONE;

        for (int i = 0; i < totalArrows; i++) {
            float angle = startAngle + i * spreadStep;
            if (!buffed) {
                projectileManager.spawn(spawnX, spawnY, angle, ProjectileType.ARROW, true);
            } else {
                ProjectileType preset = ProjectileType.ARROW;
                projectileManager.spawnCustom(
                    spawnX, spawnY, preset.getWidth(), preset.getHeight(),
                    preset.getSpeed(), angle, preset.getGravity(), preset.getAcceleration(),
                    getDamage(), preset.getPierceCount() + bonusPierce,
                    preset.isParryable(), preset.getHp(),
                    preset.getLifetime(), preset.getWallBehavior(),
                    effect, preset, true, null, null
                );
            }
        }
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
    }

    @Override
    public void renderDebug(ShapeRenderer sr, Player player) {
        if (sr == null || player == null) return;

        float bowX = player.getX() + (player.isFacingRight() ? 6f : -9f);
        float bowY = player.getY() + Player.HEIGHT * 0.25f;

        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(isAttacking() ? Color.GOLD : new Color(0.65f, 0.45f, 0.25f, 1f));
        sr.rect(bowX, bowY, 3f, 14f);
        sr.end();
    }

    // buff modifiers

    public void addBonusDamage(int amount) { this.bonusDamage += amount; }
    public void addBonusPierce(int amount) { this.bonusPierce += amount; }
    public void addExtraArrows(int amount) { this.extraArrows = Math.max(0, this.extraArrows + amount); }
    public void setEffect(ProjectileEffect effect) {
        this.effect = (effect != null) ? effect : ProjectileEffect.NONE;
    }
    public void setCooldown(float cooldown) { this.cooldown = Math.max(0.05f, cooldown); }
    public ProjectileEffect getEffect() { return effect; }
}
