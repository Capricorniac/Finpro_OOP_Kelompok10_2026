package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;

// reusable destructible environmental prop (explosive hazard or supply drop)
public class DestructibleProp extends CombatTarget {

    public enum PropType {
        EXPLOSIVE,
        SUPPLY_DROP
    }

    private final DestructiblePropSpec spec;
    private final PropType propType;
    private EntitySprite entitySprite;
    private boolean pendingExplosion = false;
    private boolean pendingDropOrb = false;

    public DestructibleProp(float x, float y, PropType propType) {
        this(x, y, propType, EntitySprite.none());
    }

    public DestructibleProp(float x, float y, PropType propType, EntitySprite sprite) {
        this(propType == PropType.SUPPLY_DROP
                ? DestructiblePropSpec.supplyDrop(sprite)
                : DestructiblePropSpec.explosive(sprite),
            x, y);
    }

    public DestructibleProp(DestructiblePropSpec spec, float x, float y) {
        super(
            x, y,
            (spec != null ? spec : DestructiblePropSpec.explosive(EntitySprite.none())).getWidth(),
            (spec != null ? spec : DestructiblePropSpec.explosive(EntitySprite.none())).getHeight(),
            (spec != null ? spec : DestructiblePropSpec.explosive(EntitySprite.none())).getMaxHp(),
            (spec != null ? spec : DestructiblePropSpec.explosive(EntitySprite.none())).getDisplayName()
        );
        this.spec = (spec != null) ? spec : DestructiblePropSpec.explosive(EntitySprite.none());
        this.propType = this.spec.getPropType();
        this.entitySprite = this.spec.getSprite();
    }

    @Override
    public void destroy() {
        if (!active) return;
        super.destroy();
        if (propType == PropType.EXPLOSIVE) {
            pendingExplosion = true;
        } else {
            pendingDropOrb = true;
        }
    }

    public boolean consumePendingExplosion() {
        if (!pendingExplosion) return false;
        pendingExplosion = false;
        return true;
    }

    public boolean consumePendingDropOrb() {
        if (!pendingDropOrb) return false;
        pendingDropOrb = false;
        return true;
    }

    public PropType getPropType() { return propType; }
    public float getBlastRadius() { return spec.getBlastRadius(); }
    public int getBlastDamage() { return spec.getBlastDamage(); }
    public int getHealAmount() { return spec.getHealAmount(); }
    public DestructiblePropSpec getSpec() { return spec; }
    public EntitySprite getEntitySprite() { return entitySprite; }

    public void setSpriteIfNone(EntitySprite sprite) {
        if ((entitySprite == null || entitySprite.getSpriteKey() == null) && sprite != null) {
            this.entitySprite = sprite;
        }
    }

    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion region = entitySprite.resolveAnimated(stateTime, 5f);
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        float drawW = width + 4f;
        float drawH = height + 4f;
        float drawX = dx + (width - drawW) * 0.5f;
        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }
        batch.draw(region, drawX, y, drawW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;

        if (propType == PropType.EXPLOSIVE) {
            sr.setColor(flash ? Color.WHITE : spec.getBodyColor());
            sr.rect(dx, y, width, height);
            sr.setColor(flash ? Color.WHITE : new Color(0.28f, 0.30f, 0.35f, 1f));
            sr.rect(dx, y + 4f, width, 3f);
            sr.rect(dx, y + height - 7f, width, 3f);
            sr.setColor(flash ? Color.WHITE : Color.GOLD);
            sr.rect(dx + 4f, y + height * 0.45f, width - 8f, 4f);
        } else {
            sr.setColor(flash ? Color.WHITE : spec.getBodyColor());
            sr.rect(dx, y, width, height);
            sr.setColor(flash ? Color.WHITE : new Color(0.55f, 0.65f, 0.42f, 1f));
            sr.rect(dx + 2f, y + 2f, width - 4f, height - 4f);
            sr.setColor(flash ? Color.WHITE : new Color(0.35f, 0.95f, 0.55f, 1f));
            sr.rect(dx + width / 2f - 1.5f, y + 4f, 3f, height - 8f);
            sr.rect(dx + 4f, y + height / 2f - 1.5f, width - 8f, 3f);
        }
    }
}
