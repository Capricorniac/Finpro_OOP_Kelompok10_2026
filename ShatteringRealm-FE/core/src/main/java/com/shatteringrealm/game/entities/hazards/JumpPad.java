package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;

/**
 * Hydraulic Jump Pad / Steam Launcher that rockets the player vertically
 * to high ship tiers and upper Boss Arena turret catwalks.
 */
public class JumpPad {

    private static final float COOLDOWN = 0.25f;

    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private final float launchVelocity;

    private float cooldownTimer = 0f;
    private float animTimer = 0f;
    private final Rectangle bounds = new Rectangle();

    public JumpPad(float x, float y) {
        this(x, y, 26f, 8f, 580f);
    }

    public JumpPad(float x, float y, float launchVelocity) {
        this(x, y, 26f, 8f, launchVelocity);
    }

    public JumpPad(float x, float y, float width, float height, float launchVelocity) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.launchVelocity = launchVelocity;
    }

    public void update(float dt) {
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

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null) return;

        float pistonLift = (animTimer > 0f) ? 6f * (animTimer / COOLDOWN) : 0f;

        // Heavy steel base plate
        sr.setColor(0.24f, 0.27f, 0.34f, 1f);
        sr.rect(x, y, width, height * 0.55f);

        // Hydraulic strut
        sr.setColor(0.55f, 0.60f, 0.68f, 1f);
        sr.rect(x + width * 0.3f, y + height * 0.5f, width * 0.4f, pistonLift + 3f);

        // Glowing launch plate
        sr.setColor(animTimer > 0f ? Color.GOLD : Color.CYAN);
        sr.rect(x + 2f, y + height * 0.55f + pistonLift, width - 4f, height * 0.45f);
    }

    public float getCenterX() { return x + width / 2f; }
    public float getTopY() { return y + height; }
}
