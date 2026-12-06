package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.player.Player;

// reusable jump pad supporting custom sprite and launch velocity
public class JumpPad {

    private static final float COOLDOWN = 0.25f;

    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private final float launchVelocity;
    private EntitySprite entitySprite;

    private float cooldownTimer = 0f;
    private float animTimer = 0f;
    private float idleTime = 0f;
    private final Rectangle bounds = new Rectangle();

    public JumpPad(float x, float y) {
        this(x, y, 26f, 8f, 580f, EntitySprite.none());
    }

    public JumpPad(float x, float y, float launchVelocity) {
        this(x, y, 26f, 8f, launchVelocity, EntitySprite.none());
    }

    public JumpPad(float x, float y, float width, float height, float launchVelocity) {
        this(x, y, width, height, launchVelocity, EntitySprite.none());
    }

    public JumpPad(float x, float y, float width, float height, float launchVelocity, EntitySprite sprite) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.launchVelocity = launchVelocity;
        this.entitySprite = (sprite != null) ? sprite : EntitySprite.none();
    }

    public void update(float dt) {
        idleTime += dt;
        if (cooldownTimer > 0f) cooldownTimer = Math.max(0f, cooldownTimer - dt);
        if (animTimer > 0f) animTimer = Math.max(0f, animTimer - dt);
    }

    public boolean tryLaunch(Player player) {
        if (player == null || cooldownTimer > 0f || player.getVy() > 80f) {
            return false;
        }
        bounds.set(x, y, width, height + 4f);
        if (player.getBounds().overlaps(bounds)) {
            player.launchUpward(launchVelocity);
            cooldownTimer = COOLDOWN;
            animTimer = COOLDOWN;
            return true;
        }
        return false;
    }

    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    public EntitySprite getEntitySprite() {
        return entitySprite;
    }

    public void setSpriteIfNone(EntitySprite sprite) {
        if ((entitySprite == null || entitySprite.getSpriteKey() == null) && sprite != null) {
            this.entitySprite = sprite;
        }
    }

    public void renderSprite(SpriteBatch batch) {
        if (batch == null) return;
        TextureRegion region;
        if (entitySprite.getFrameCount() >= 3) {
            int frameIdx = (animTimer > 0f) ? 2 : (((int) (idleTime * 4.5f)) % 2);
            region = entitySprite.resolveFrame(frameIdx);
        } else {
            region = entitySprite.resolve();
        }
        if (region == null) return;

        float lift = (animTimer > 0f) ? 4f * (animTimer / COOLDOWN) : 0f;
        float drawW = width + 6f;
        float drawH = Math.max(height + 6f, 15f) + lift;
        batch.draw(region, x - (drawW - width) * 0.5f, y, drawW, drawH);
    }

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || hasSprite()) return;

        float pistonLift = (animTimer > 0f) ? 6f * (animTimer / COOLDOWN) : 0f;

        sr.setColor(0.24f, 0.27f, 0.34f, 1f);
        sr.rect(x, y, width, height * 0.55f);

        sr.setColor(0.55f, 0.60f, 0.68f, 1f);
        sr.rect(x + width * 0.3f, y + height * 0.5f, width * 0.4f, pistonLift + 3f);

        sr.setColor(animTimer > 0f ? Color.GOLD : Color.CYAN);
        sr.rect(x + 2f, y + height * 0.55f + pistonLift, width - 4f, height * 0.45f);
    }

    public float getCenterX() { return x + width / 2f; }
    public float getTopY() { return y + height; }
}
