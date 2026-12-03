package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;

/**
 * Destructible battleship containers:
 * <ul>
 *   <li>EXPLOSIVE_BARREL — explodes in an AoE on destruction, damaging nearby enemies and chaining barrels.</li>
 *   <li>ORDNANCE_CRATE — drops a Health Orb (+25 HP) on destruction.</li>
 * </ul>
 */
public class ExplosiveBarrel extends CombatTarget {

    public enum CrateType {
        EXPLOSIVE_BARREL,
        ORDNANCE_CRATE
    }

    public static final float BLAST_RADIUS = 72f;
    public static final int BLAST_DAMAGE = 55;
    public static final int ORB_HEAL_AMOUNT = 25;

    private final CrateType crateType;
    private boolean pendingExplosion = false;
    private boolean pendingDropOrb = false;

    public ExplosiveBarrel(float x, float y, CrateType crateType) {
        super(
            x, y,
            crateType == CrateType.EXPLOSIVE_BARREL ? 16f : 20f,
            crateType == CrateType.EXPLOSIVE_BARREL ? 24f : 20f,
            crateType == CrateType.EXPLOSIVE_BARREL ? 25 : 30,
            crateType == CrateType.EXPLOSIVE_BARREL ? "Explosive Barrel" : "Ordnance Crate"
        );
        this.crateType = crateType;
    }

    @Override
    public void destroy() {
        if (!active) return;
        super.destroy();
        if (crateType == CrateType.EXPLOSIVE_BARREL) {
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

    public CrateType getCrateType() {
        return crateType;
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;

        if (crateType == CrateType.EXPLOSIVE_BARREL) {
            sr.setColor(flash ? Color.WHITE : new Color(0.82f, 0.22f, 0.18f, 1f));
            sr.rect(dx, y, width, height);
            // Steel barrel bands
            sr.setColor(flash ? Color.WHITE : new Color(0.28f, 0.30f, 0.35f, 1f));
            sr.rect(dx, y + 4f, width, 3f);
            sr.rect(dx, y + height - 7f, width, 3f);
            // Hazard stripe
            sr.setColor(flash ? Color.WHITE : Color.GOLD);
            sr.rect(dx + 4f, y + height * 0.45f, width - 8f, 4f);
        } else {
            sr.setColor(flash ? Color.WHITE : new Color(0.36f, 0.44f, 0.28f, 1f));
            sr.rect(dx, y, width, height);
            sr.setColor(flash ? Color.WHITE : new Color(0.55f, 0.65f, 0.42f, 1f));
            sr.rect(dx + 2f, y + 2f, width - 4f, height - 4f);
            // Medical / supply cross
            sr.setColor(flash ? Color.WHITE : new Color(0.35f, 0.95f, 0.55f, 1f));
            sr.rect(dx + width / 2f - 1.5f, y + 4f, 3f, height - 8f);
            sr.rect(dx + 4f, y + height / 2f - 1.5f, width - 8f, 3f);
        }
    }
}
