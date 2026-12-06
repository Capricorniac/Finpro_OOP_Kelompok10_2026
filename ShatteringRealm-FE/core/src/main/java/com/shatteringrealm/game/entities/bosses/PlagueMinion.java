package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.player.Player;

// plague minion summoned by The Doctor (infected dragon charge or infected villager lunge + bleed)
public class PlagueMinion extends CombatTarget {

    public enum Kind {
        INFECTED_DRAGON,
        INFECTED_VILLAGER
    }

    private final Kind kind;
    private final EntitySprite entitySprite;
    private final float arenaMinX;
    private final float arenaMaxX;
    private final float floorY;
    private final int damage;
    private final float bleedFraction;
    private final float bleedDuration;

    // dragon charge state
    private final boolean movingRight;
    private float contactCooldownTimer = 0f;

    // villager lunge state
    private float lungeCooldownTimer = 0.4f;
    private float telegraphTimer = 0f;
    private float lungeTimer = 0f;
    private boolean biteHitDealt = false;
    private float lifetimeTimer = 0f;

    public PlagueMinion(Kind kind, EntitySprite sprite, float x, float y,
                        float arenaMinX, float arenaMaxX, float floorY,
                        int hp, int damage, float bleedFraction, float bleedDuration,
                        boolean movingRight) {
        super(
            x, y,
            kind == Kind.INFECTED_DRAGON ? 34f : 16f,
            kind == Kind.INFECTED_DRAGON ? 20f : 26f,
            hp,
            kind == Kind.INFECTED_DRAGON ? "Infected Dragon" : "Infected Villager"
        );
        this.kind = (kind != null) ? kind : Kind.INFECTED_VILLAGER;
        this.entitySprite = (sprite != null) ? sprite : EntitySprite.none();
        this.arenaMinX = arenaMinX;
        this.arenaMaxX = Math.max(arenaMinX + width + 10f, arenaMaxX);
        this.floorY = floorY;
        this.damage = Math.max(1, damage);
        this.bleedFraction = bleedFraction;
        this.bleedDuration = bleedDuration;
        this.movingRight = movingRight;
        this.facingRight = movingRight;
        this.speed = (this.kind == Kind.INFECTED_DRAGON) ? 195f : 72f;
    }

    public void updateMinion(float dt, Player player) {
        if (!active) return;

        lifetimeTimer += dt;
        if (contactCooldownTimer > 0f) {
            contactCooldownTimer = Math.max(0f, contactCooldownTimer - dt);
        }

        if (kind == Kind.INFECTED_DRAGON) {
            updateDragon(dt, player);
        } else {
            updateVillager(dt, player);
        }
    }

    private void updateDragon(float dt, Player player) {
        float dir = movingRight ? 1f : -1f;
        x += dir * speed * dt;

        // minor vertical tracking toward player height
        if (player != null) {
            float targetY = player.getY() + 4f;
            float dy = targetY - y;
            float maxTrack = 52f * dt;
            if (Math.abs(dy) <= maxTrack) {
                y = targetY;
            } else {
                y += Math.signum(dy) * maxTrack;
            }
            y = Math.max(floorY + 2f, Math.min(floorY + 200f, y));
        }

        if ((movingRight && x > arenaMaxX + 24f) || (!movingRight && x + width < arenaMinX - 24f)) {
            destroy();
        }
    }

    private void updateVillager(float dt, Player player) {
        if (lifetimeTimer >= 14f) {
            destroy();
            return;
        }
        if (lungeCooldownTimer > 0f) {
            lungeCooldownTimer = Math.max(0f, lungeCooldownTimer - dt);
        }

        if (lungeTimer > 0f) {
            lungeTimer = Math.max(0f, lungeTimer - dt);
            float dir = facingRight ? 1f : -1f;
            x = Math.max(arenaMinX + 4f, Math.min(arenaMaxX - width - 4f, x + dir * 215f * dt));
            return;
        }

        if (telegraphTimer > 0f) {
            telegraphTimer -= dt;
            if (telegraphTimer <= 0f) {
                lungeTimer = 0.24f;
                biteHitDealt = false;
                lungeCooldownTimer = 1.35f;
            }
            return;
        }

        if (player == null) return;
        float dx = player.getX() - getCenterX();
        facingRight = dx >= 0f;
        if (Math.abs(dx) <= 68f && lungeCooldownTimer <= 0f) {
            telegraphTimer = 0.35f;
        } else if (Math.abs(dx) > 12f) {
            float dir = facingRight ? 1f : -1f;
            x = Math.max(arenaMinX + 4f, Math.min(arenaMaxX - width - 4f, x + dir * speed * dt));
        }
    }

    public int tryConsumePlayerHit(Rectangle playerHurtbox) {
        if (!active || playerHurtbox == null) return 0;

        if (kind == Kind.INFECTED_DRAGON) {
            if (contactCooldownTimer <= 0f && getBounds().overlaps(playerHurtbox)) {
                contactCooldownTimer = 0.65f;
                return damage;
            }
        } else {
            if (lungeTimer > 0f && !biteHitDealt && getBounds().overlaps(playerHurtbox)) {
                biteHitDealt = true;
                return damage;
            }
        }
        return 0;
    }

    public boolean inflictsBleed() {
        return kind == Kind.INFECTED_VILLAGER;
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        // Colored melee lunge hitbox debug boxes intentionally removed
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
        TextureRegion region;
        float drawW;
        float drawH;
        float drawY;
        if (kind == Kind.INFECTED_DRAGON) {
            region = entitySprite.resolveAnimated(stateTime, 10f);
            drawW = 44f;
            drawH = 28f;
            drawY = y + (height - drawH) * 0.5f;
        } else {
            if (lungeTimer > 0f) {
                region = entitySprite.resolveVariant("_attack", 2, 1);
            } else if (telegraphTimer > 0f) {
                region = entitySprite.resolveVariant("_attack", 2, 0);
            } else {
                region = entitySprite.resolveAnimated(stateTime, 8f);
            }
            if (region == null) {
                region = entitySprite.resolveAnimated(stateTime, 8f);
            }
            drawW = 32f;
            drawH = 32f;
            drawY = y - 2f;
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        float centerX = dx + width * 0.5f;
        float drawX = facingRight ? (centerX - drawW * 0.5f) : (centerX + drawW * 0.5f);
        float flipW = facingRight ? drawW : -drawW;

        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else if (kind == Kind.INFECTED_VILLAGER && telegraphTimer > 0f) {
            batch.setColor(1f, 0.72f, 0.65f, 1f);
        }
        batch.draw(region, drawX, drawY, flipW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;

        if (kind == Kind.INFECTED_DRAGON) {
            sr.setColor(flash ? Color.WHITE : new Color(0.28f, 0.45f, 0.22f, 1f));
            sr.rect(dx, y, width, height);
            sr.setColor(flash ? Color.WHITE : new Color(0.45f, 0.20f, 0.35f, 1f));
            sr.rect(dx + 6f, y + height - 4f, width - 12f, 7f);
            sr.setColor(Color.LIME);
            float eyeX = facingRight ? dx + width - 6f : dx + 2f;
            sr.rect(eyeX, y + height - 8f, 4f, 4f);
        } else {
            sr.setColor(flash ? Color.WHITE : new Color(0.42f, 0.50f, 0.36f, 1f));
            sr.rect(dx, y, width, height);
            sr.setColor(flash ? Color.WHITE : (lungeTimer > 0f ? Color.RED : Color.SCARLET));
            float eyeX = facingRight ? dx + width - 5f : dx + 1f;
            sr.rect(eyeX, y + height - 7f, 4f, 3f);
        }
    }

    public Kind getKind() { return kind; }
    public float getBleedFraction() { return bleedFraction; }
    public float getBleedDuration() { return bleedDuration; }
}
