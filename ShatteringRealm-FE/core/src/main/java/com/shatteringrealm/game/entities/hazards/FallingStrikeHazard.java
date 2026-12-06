package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.EntitySprite;

// reusable telegraphed overhead strike hazard
public class FallingStrikeHazard {

    public enum State {
        TELEGRAPH,
        FALLING,
        DETONATED
    }

    private final FallingStrikeSpec spec;
    private final EntitySprite entitySprite;
    private final float targetX;
    private final float impactY;
    private final float blastRadius;
    private final int damage;
    private final float telegraphDuration;
    private final float startY;
    private final float fallSpeed;

    private float projectileY;
    private float timer = 0f;
    private State state = State.TELEGRAPH;
    private boolean impactPending = false;

    public FallingStrikeHazard(float targetX, float impactY) {
        this(FallingStrikeSpec.defaultStrike(EntitySprite.none()), targetX, impactY);
    }

    public FallingStrikeHazard(float targetX, float impactY, float blastRadius, int damage, EntitySprite sprite) {
        this(FallingStrikeSpec.defaultStrike(sprite).withBlastRadius(blastRadius).withDamage(damage), targetX, impactY);
    }

    public FallingStrikeHazard(FallingStrikeSpec spec, float targetX, float impactY) {
        FallingStrikeSpec s = (spec != null) ? spec : FallingStrikeSpec.defaultStrike(EntitySprite.none());
        this.spec = s;
        this.entitySprite = s.getSprite();
        this.targetX = targetX;
        this.impactY = impactY;
        this.blastRadius = s.getBlastRadius();
        this.damage = s.getDamage();
        this.telegraphDuration = s.getTelegraphDuration();
        this.startY = s.getStartY();
        this.fallSpeed = s.getFallSpeed();
        this.projectileY = this.startY;
    }

    public void update(float dt) {
        if (state == State.DETONATED) return;

        timer += dt;
        if (state == State.TELEGRAPH) {
            if (timer >= telegraphDuration) {
                state = State.FALLING;
                projectileY = startY;
            }
        } else if (state == State.FALLING) {
            projectileY -= fallSpeed * dt;
            if (projectileY <= impactY) {
                projectileY = impactY;
                state = State.DETONATED;
                impactPending = true;
            }
        }
    }

    public boolean consumeImpact() {
        if (!impactPending) return false;
        impactPending = false;
        return true;
    }

    public boolean isFinished() {
        return state == State.DETONATED && !impactPending;
    }

    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    public void renderSprite(SpriteBatch batch) {
        if (batch == null || state != State.FALLING) return;
        TextureRegion region = entitySprite.resolveAnimated(timer, 12f);
        if (region == null) return;

        float w = spec.getProjectileWidth() * 1.4f;
        float h = spec.getProjectileHeight() * 1.4f;
        batch.draw(region, targetX - w * 0.5f, projectileY, w, h);
    }

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || state == State.DETONATED) return;

        if (state == State.TELEGRAPH) {
            boolean urgent = timer >= telegraphDuration * 0.65f;
            boolean blink = !urgent || ((int) (timer * 18f)) % 2 == 0;

            sr.begin(ShapeRenderer.ShapeType.Line);
            sr.setColor(blink ? Color.RED : spec.getColor());
            sr.line(targetX, impactY, targetX, startY);
            sr.line(targetX - 10f, impactY + 2f, targetX + 10f, impactY + 2f);
            sr.end();

            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(urgent ? Color.YELLOW : Color.RED);
            sr.rect(targetX - blastRadius * 0.5f, impactY, blastRadius, 3f);
            sr.end();
        } else if (state == State.FALLING && !hasSprite()) {
            float w = spec.getProjectileWidth();
            float h = spec.getProjectileHeight();
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(spec.getColor());
            sr.rect(targetX - w * 0.5f, projectileY, w, h);
            sr.setColor(Color.WHITE);
            sr.rect(targetX - w * 0.25f, projectileY + 2f, w * 0.5f, Math.max(2f, h * 0.45f));
            sr.end();
        }
    }

    public float getTargetX() { return targetX; }
    public float getImpactY() { return impactY; }
    public float getBlastRadius() { return blastRadius; }
    public int getDamage() { return damage; }
    public EntitySprite getEntitySprite() { return entitySprite; }
    public FallingStrikeSpec getSpec() { return spec; }
}
