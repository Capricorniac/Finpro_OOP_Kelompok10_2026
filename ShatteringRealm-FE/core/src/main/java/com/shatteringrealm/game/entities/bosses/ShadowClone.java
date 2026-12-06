package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.player.Player;

// 1-hp shadow clone summoned by Erlang Shen in phase 1 (ground melee) and phase 2 (w-pattern sweep)
public class ShadowClone extends CombatTarget {

    public enum Mode {
        GROUND_MELEE,
        W_SWEEP
    }

    private final Mode mode;
    private final EntitySprite entitySprite;
    private final int meleeDamage;
    private final int sweepDamage;
    private final float arenaMinX;
    private final float arenaMaxX;
    private final float floorY;

    // phase 1 ground melee state
    private float attackCooldownTimer = 0.4f;
    private float telegraphTimer = 0f;
    private float meleeActiveTimer = 0f;
    private boolean meleeHitDealt = false;
    private final Rectangle meleeHitbox = new Rectangle();

    // phase 2 w-sweep state
    private final boolean sweepFromLeft;
    private final float peakY;
    private final float valleyY;
    private final float midPeakY;
    private float contactCooldownTimer = 0f;

    public ShadowClone(Mode mode, EntitySprite sprite, float x, float y,
                       float arenaMinX, float arenaMaxX, float floorY, boolean sweepFromLeft) {
        this(mode, sprite, x, y, arenaMinX, arenaMaxX, floorY, sweepFromLeft, 14, 16);
    }

    public ShadowClone(Mode mode, EntitySprite sprite, float x, float y,
                       float arenaMinX, float arenaMaxX, float floorY, boolean sweepFromLeft,
                       int meleeDamage, int sweepDamage) {
        super(x, y, 16f, 26f, 1, "Shadow Clone");
        this.mode = (mode != null) ? mode : Mode.GROUND_MELEE;
        this.entitySprite = (sprite != null) ? sprite : EntitySprite.none();
        this.meleeDamage = Math.max(1, meleeDamage);
        this.sweepDamage = Math.max(1, sweepDamage);
        this.arenaMinX = arenaMinX;
        this.arenaMaxX = Math.max(arenaMinX + width + 10f, arenaMaxX);
        this.floorY = floorY;
        this.sweepFromLeft = sweepFromLeft;
        this.facingRight = sweepFromLeft;
        this.speed = (this.mode == Mode.W_SWEEP) ? 165f : 86f;
        this.valleyY = floorY + 8f;
        this.peakY = floorY + 125f;
        this.midPeakY = floorY + 100f;
    }

    public void updateClone(float dt, Player player) {
        if (!active) return;

        if (contactCooldownTimer > 0f) {
            contactCooldownTimer = Math.max(0f, contactCooldownTimer - dt);
        }

        if (mode == Mode.W_SWEEP) {
            updateWSweep(dt);
        } else {
            updateGroundMelee(dt, player);
        }
    }

    private void updateGroundMelee(float dt, Player player) {
        if (attackCooldownTimer > 0f) {
            attackCooldownTimer = Math.max(0f, attackCooldownTimer - dt);
        }

        if (meleeActiveTimer > 0f) {
            meleeActiveTimer = Math.max(0f, meleeActiveTimer - dt);
            return;
        }

        if (telegraphTimer > 0f) {
            telegraphTimer -= dt;
            if (telegraphTimer <= 0f) {
                meleeActiveTimer = 0.16f;
                meleeHitDealt = false;
                attackCooldownTimer = 1.15f;
            }
            return;
        }

        if (player == null) return;
        float dx = player.getX() - getCenterX();
        facingRight = dx >= 0f;
        if (Math.abs(dx) <= 24f && attackCooldownTimer <= 0f) {
            telegraphTimer = 0.35f;
        } else if (Math.abs(dx) > 14f) {
            float dir = facingRight ? 1f : -1f;
            x = Math.max(arenaMinX + 4f, Math.min(arenaMaxX - width - 4f, x + dir * speed * dt));
        }
    }

    private void updateWSweep(float dt) {
        float startX = sweepFromLeft ? arenaMinX : (arenaMaxX - width);
        float endX = sweepFromLeft ? (arenaMaxX - width) : arenaMinX;
        float span = Math.max(1f, Math.abs(endX - startX));

        float dir = sweepFromLeft ? 1f : -1f;
        x += dir * speed * dt;

        float u = Math.max(0f, Math.min(1f, Math.abs(x - startX) / span));
        y = evaluateWHeight(u);

        if ((sweepFromLeft && x >= endX) || (!sweepFromLeft && x <= endX)) {
            destroy();
        }
    }

    // piecewise linear W trajectory across normalized horizontal progress u in [0, 1]
    private float evaluateWHeight(float u) {
        if (u < 0.25f) {
            float t = u / 0.25f;
            return peakY + (valleyY - peakY) * t;
        } else if (u < 0.50f) {
            float t = (u - 0.25f) / 0.25f;
            return valleyY + (midPeakY - valleyY) * t;
        } else if (u < 0.75f) {
            float t = (u - 0.50f) / 0.25f;
            return midPeakY + (valleyY - midPeakY) * t;
        } else {
            float t = (u - 0.75f) / 0.25f;
            return valleyY + (peakY - valleyY) * t;
        }
    }

    public Rectangle getMeleeHitbox() {
        if (!active || mode != Mode.GROUND_MELEE || meleeActiveTimer <= 0f || meleeHitDealt) {
            return null;
        }
        float reach = 20f;
        float sx = facingRight ? (x + width) : (x - reach);
        meleeHitbox.set(sx, y + 2f, reach, height - 4f);
        return meleeHitbox;
    }

    public int consumeMeleeDamage() {
        meleeHitDealt = true;
        return meleeDamage;
    }

    public int tryConsumeSweepContactDamage(Rectangle playerHurtbox) {
        if (!active || mode != Mode.W_SWEEP || contactCooldownTimer > 0f || playerHurtbox == null) {
            return 0;
        }
        if (getBounds().overlaps(playerHurtbox)) {
            contactCooldownTimer = 0.55f;
            return sweepDamage;
        }
        return 0;
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        // Colored melee hitbox debug boxes intentionally removed
    }

    @Override
    public boolean countsAsEnemyKill() { return true; }

    @Override
    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    @Override
    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion region = null;
        if (mode == Mode.W_SWEEP || meleeActiveTimer > 0f) {
            region = entitySprite.resolveVariant("_attack", 2, 1);
        } else if (telegraphTimer > 0f) {
            region = entitySprite.resolveVariant("_attack", 2, 0);
        }
        if (region == null) {
            region = entitySprite.resolveAnimated(stateTime, 8f);
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        float drawW = 38f;
        float drawH = 38f;
        float centerX = dx + width * 0.5f;
        float drawX = facingRight ? (centerX - drawW * 0.5f) : (centerX + drawW * 0.5f);
        float flipW = facingRight ? drawW : -drawW;
        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.55f, 0.85f, 1f);
        } else {
            batch.setColor(0.95f, 0.90f, 1f, 0.90f);
        }
        batch.draw(region, drawX, y - 2f, flipW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        sr.setColor(flash ? Color.WHITE : new Color(0.22f, 0.14f, 0.34f, 1f));
        sr.rect(dx, y, width, height);

        sr.setColor(flash ? Color.WHITE : new Color(0.85f, 0.25f, 0.65f, 1f));
        float eyeX = facingRight ? dx + width - 6f : dx + 2f;
        sr.rect(eyeX, y + height - 7f, 4f, 3f);

        sr.setColor(flash ? Color.WHITE : Color.LIGHT_GRAY);
        float bladeX = facingRight ? dx + width - 1f : dx - 4f;
        sr.rect(bladeX, y + 6f, 5f, 12f);
    }

    public Mode getMode() { return mode; }
    public float getFloorY() { return floorY; }
}
