package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;

// delayed arcane sigil conjured by The Doctor or a shadow
public class PlagueSigil {
    private final float cx;
    private final float cy;
    private final float radius;
    private final int damage;
    private final float delay;
    private final boolean spawnsShadowOnHit;

    private float elapsed = 0f;
    private boolean detonated = false;
    private boolean detonationPending = false;

    public PlagueSigil(float cx, float cy, float radius, int damage, float delay, boolean spawnsShadowOnHit) {
        this.cx = cx;
        this.cy = cy;
        this.radius = Math.max(8f, radius);
        this.damage = Math.max(1, damage);
        this.delay = Math.max(0.1f, delay);
        this.spawnsShadowOnHit = spawnsShadowOnHit;
    }

    public void update(float dt) {
        if (detonated) return;
        elapsed += dt;
        if (elapsed >= delay) {
            detonated = true;
            detonationPending = true;
        }
    }

    public boolean consumeDetonation() {
        if (!detonationPending) return false;
        detonationPending = false;
        return true;
    }

    public boolean isFinished() {
        return detonated && !detonationPending;
    }

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || detonated) return;

        float ratio = Math.max(0f, Math.min(1f, elapsed / delay));
        boolean urgent = ratio >= 0.7f;
        boolean blink = !urgent || ((int) (elapsed * 18f)) % 2 == 0;

        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(spawnsShadowOnHit ? (blink ? Color.LIME : Color.RED) : Color.VIOLET);
        sr.circle(cx, cy, radius, 20);
        sr.circle(cx, cy, Math.max(3f, radius * (1f - ratio)), 16);
        sr.end();
    }

    public float getCx() { return cx; }
    public float getCy() { return cy; }
    public float getRadius() { return radius; }
    public int getDamage() { return damage; }
    public boolean spawnsShadowOnHit() { return spawnsShadowOnHit; }
}
