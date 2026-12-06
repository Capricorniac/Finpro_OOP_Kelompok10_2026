package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.managers.AssetsManager;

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

    public boolean hasSprite() {
        return AssetsManager.getInstance().getStripFrames(AssetsManager.TEX_PLAGUE_SIGIL, 4) != null;
    }

    public void renderSprite(SpriteBatch batch) {
        if (batch == null || detonated) return;
        TextureRegion[] frames = AssetsManager.getInstance().getStripFrames(AssetsManager.TEX_PLAGUE_SIGIL, 4);
        if (frames == null || frames.length == 0) return;

        int fIdx = Math.floorMod((int) (elapsed * 10f), frames.length);
        TextureRegion frame = frames[fIdx];

        float ratio = Math.max(0f, Math.min(1f, elapsed / delay));
        boolean urgent = ratio >= 0.7f;
        boolean blink = !urgent || ((int) (elapsed * 18f)) % 2 == 0;

        if (spawnsShadowOnHit) {
            if (urgent && !blink) {
                batch.setColor(1f, 0.35f, 0.30f, 0.95f);
            } else {
                batch.setColor(0.58f, 1f, 0.35f, 0.86f);
            }
        } else {
            batch.setColor(0.78f, 0.45f, 1f, 0.80f);
        }

        float size = radius * 2.15f;
        float half = size * 0.5f;
        batch.draw(frame, cx - half, cy - half, half, half, size, size, 1f, 1f, elapsed * 75f);

        float innerScale = Math.max(0.20f, 1f - ratio);
        float innerSize = size * innerScale;
        float innerHalf = innerSize * 0.5f;
        batch.draw(frame, cx - innerHalf, cy - innerHalf, innerHalf, innerHalf,
            innerSize, innerSize, 1f, 1f, -elapsed * 130f);

        batch.setColor(Color.WHITE);
    }

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || detonated || hasSprite()) return;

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
