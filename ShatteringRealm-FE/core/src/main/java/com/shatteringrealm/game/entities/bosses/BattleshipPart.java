package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;

/**
 * Destructible part of the Land Battleship boss (Turrets and the Command Bridge).
 * The Command Bridge starts invulnerable until all Turrets are destroyed.
 */
public class BattleshipPart extends CombatTarget {

    public enum PartType {
        TURRET,
        COMMAND_BRIDGE
    }

    private final PartType partType;
    private final boolean faceLeft;

    public BattleshipPart(float x, float y, float width, float height, int hp,
                          String displayName, PartType partType, boolean faceLeft) {
        super(x, y, width, height, hp, displayName);
        this.partType = partType;
        this.faceLeft = faceLeft;
        this.invulnerable = (partType == PartType.COMMAND_BRIDGE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        boolean shieldFlash = immuneFlashTimer > 0f;

        if (partType == PartType.TURRET) {
            renderTurret(sr, dx, flash);
        } else {
            renderCommandBridge(sr, dx, flash, shieldFlash);
        }
    }

    private void renderTurret(ShapeRenderer sr, float dx, boolean flash) {
        // Armored mounting base
        sr.setColor(flash ? Color.WHITE : new Color(0.32f, 0.35f, 0.42f, 1f));
        sr.rect(dx, y, width, height * 0.45f);

        // Turret housing dome
        sr.setColor(flash ? Color.WHITE : new Color(0.46f, 0.50f, 0.58f, 1f));
        sr.rect(dx + 4f, y + height * 0.40f, width - 8f, height * 0.52f);

        // Twin gun barrels protruding horizontally
        float barrelLen = width * 0.45f;
        float barrelX = faceLeft ? dx - barrelLen + 6f : dx + width - 6f;
        sr.setColor(flash ? Color.WHITE : new Color(0.22f, 0.24f, 0.28f, 1f));
        sr.rect(barrelX, y + height * 0.52f, barrelLen, 3.5f);
        sr.rect(barrelX, y + height * 0.72f, barrelLen, 3.5f);

        // Glowing weapon core
        sr.setColor(flash ? Color.WHITE : new Color(0.95f, 0.35f, 0.20f, 1f));
        sr.rect(dx + width * 0.5f - 3f, y + height * 0.55f, 6f, 5f);
    }

    private void renderCommandBridge(ShapeRenderer sr, float dx, boolean flash, boolean shieldFlash) {
        // Outer shield aura when turrets are still active
        if (invulnerable) {
            float pulse = 0.55f + 0.35f * (float) Math.sin(stateTime * 6f);
            sr.setColor(shieldFlash ? Color.WHITE : new Color(0.25f, 0.85f * pulse, 1f, 1f));
            sr.rect(dx - 4f, y - 2f, width + 8f, height + 6f);
        }

        // Main armored bridge tower
        sr.setColor(flash ? Color.WHITE : new Color(0.26f, 0.29f, 0.36f, 1f));
        sr.rect(dx, y, width, height * 0.65f);

        // Upper command deck tier
        sr.setColor(flash ? Color.WHITE : new Color(0.36f, 0.40f, 0.48f, 1f));
        sr.rect(dx + 8f, y + height * 0.58f, width - 16f, height * 0.28f);

        // Radar / antenna mast
        sr.setColor(flash ? Color.WHITE : new Color(0.50f, 0.54f, 0.62f, 1f));
        sr.rect(dx + width * 0.5f - 2f, y + height * 0.86f, 4f, height * 0.14f);

        // Bridge viewport windows (cyan while shielded, crimson when vulnerable)
        if (flash) {
            sr.setColor(Color.WHITE);
        } else if (invulnerable) {
            sr.setColor(Color.CYAN);
        } else {
            sr.setColor(new Color(1f, 0.22f, 0.22f, 1f));
        }
        sr.rect(dx + 12f, y + height * 0.68f, width - 24f, 7f);
        sr.rect(dx + 6f, y + height * 0.38f, width - 12f, 5f);
    }

    public PartType getPartType() {
        return partType;
    }
}
