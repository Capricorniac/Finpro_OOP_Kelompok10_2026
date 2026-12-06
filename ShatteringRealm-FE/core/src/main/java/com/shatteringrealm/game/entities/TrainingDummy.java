package com.shatteringrealm.game.entities;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.managers.AssetsManager;

/**
 * Infinite-HP training dummy placed in the Training Room to test
 * melee combos, bow arrows, hitboxes, and damage output.
 */
public class TrainingDummy extends CombatTarget {

    public TrainingDummy(float x, float y) {
        super(x, y, 18f, 34f, 9999, "Training Dummy");
        this.infiniteHp = true;
    }

    @Override
    public boolean hasSprite() {
        return AssetsManager.getInstance().getSingleRegion(AssetsManager.TEX_TRAINING_DUMMY) != null;
    }

    @Override
    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion region = AssetsManager.getInstance().getSingleRegion(AssetsManager.TEX_TRAINING_DUMMY);
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        float drawW = 24f;
        float drawH = 36f;
        batch.setColor(hitFlashTimer > 0f ? new Color(1f, 0.55f, 0.55f, 1f) : Color.WHITE);
        batch.draw(region, dx + (width - drawW) * 0.5f, y, drawW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;

        // Base stand & post
        sr.setColor(flash ? Color.WHITE : new Color(0.45f, 0.30f, 0.18f, 1f));
        sr.rect(dx + 3f, y, width - 6f, 3f);
        sr.rect(dx + width / 2f - 2f, y + 3f, 4f, height - 3f);

        // Crossbar arms
        sr.setColor(flash ? Color.WHITE : new Color(0.58f, 0.40f, 0.24f, 1f));
        sr.rect(dx, y + height * 0.56f, width, 4f);

        // Straw/padded torso
        sr.setColor(flash ? Color.WHITE : new Color(0.76f, 0.62f, 0.38f, 1f));
        sr.rect(dx + 3f, y + 11f, width - 6f, 14f);

        // Target band on torso
        sr.setColor(flash ? Color.WHITE : new Color(0.85f, 0.28f, 0.22f, 1f));
        sr.rect(dx + 3f, y + 16f, width - 6f, 4f);

        // Dummy head
        sr.setColor(flash ? Color.WHITE : new Color(0.82f, 0.70f, 0.46f, 1f));
        sr.rect(dx + 4f, y + 26f, width - 8f, 8f);
    }
}
