package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

/**
 * Top-Deck signature hazard: telegraphed off-screen artillery shell that
 * paints a vertical targeting beam before slamming onto the battleship deck.
 */
public class DeckArtilleryStrike {

    public enum State {
        TELEGRAPH,
        FALLING,
        DETONATED
    }

    private static final float TELEGRAPH_DURATION = 1.25f;
    private static final float START_SHELL_Y = 810f;
    private static final float FALL_SPEED = 680f;

    private final float targetX;
    private final float impactY;
    private final float blastRadius;
    private final int damage;

    private float shellY = START_SHELL_Y;
    private float timer = 0f;
    private State state = State.TELEGRAPH;
    private boolean impactPending = false;

    public DeckArtilleryStrike(float targetX, float impactY) {
        this(targetX, impactY, 38f, 22);
    }

    public DeckArtilleryStrike(float targetX, float impactY, float blastRadius, int damage) {
        this.targetX = targetX;
        this.impactY = impactY;
        this.blastRadius = blastRadius;
        this.damage = damage;
    }

    public void update(float dt) {
        if (state == State.DETONATED) return;

        timer += dt;
        if (state == State.TELEGRAPH) {
            if (timer >= TELEGRAPH_DURATION) {
                state = State.FALLING;
                shellY = START_SHELL_Y;
            }
        } else if (state == State.FALLING) {
            shellY -= FALL_SPEED * dt;
            if (shellY <= impactY) {
                shellY = impactY;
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

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || state == State.DETONATED) return;

        if (state == State.TELEGRAPH) {
            boolean urgent = timer >= TELEGRAPH_DURATION * 0.65f;
            boolean blink = !urgent || ((int) (timer * 18f)) % 2 == 0;

            sr.begin(ShapeRenderer.ShapeType.Line);
            sr.setColor(blink ? Color.RED : Color.ORANGE);
            sr.line(targetX, impactY, targetX, START_SHELL_Y);
            sr.line(targetX - 10f, impactY + 2f, targetX + 10f, impactY + 2f);
            sr.end();

            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(urgent ? Color.YELLOW : Color.RED);
            sr.rect(targetX - blastRadius * 0.5f, impactY, blastRadius, 3f);
            sr.end();
        } else if (state == State.FALLING) {
            sr.begin(ShapeRenderer.ShapeType.Filled);
            sr.setColor(Color.ORANGE);
            sr.rect(targetX - 5f, shellY, 10f, 18f);
            sr.setColor(Color.WHITE);
            sr.rect(targetX - 2.5f, shellY + 2f, 5f, 8f);
            sr.end();
        }
    }

    public float getTargetX() { return targetX; }
    public float getImpactY() { return impactY; }
    public float getBlastRadius() { return blastRadius; }
    public int getDamage() { return damage; }
}
