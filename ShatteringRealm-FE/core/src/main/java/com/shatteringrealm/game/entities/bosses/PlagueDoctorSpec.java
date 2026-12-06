package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.systems.Difficulty;

// immutable external configuration for The Doctor and future plague-type teleporting bosses
public class PlagueDoctorSpec {
    private final EntitySprite sprite;
    private final EntitySprite shadowSprite;
    private final EntitySprite dragonSprite;
    private final EntitySprite villagerSprite;

    private final String displayName;
    private final float width;
    private final float height;
    private final int maxHp;

    private final float outerAttackCooldown;
    private final int outerAttacksPerCycle;
    private final int centerBurstsPerCycle;
    private final float centerBurstInterval;
    private final float centerPunishDuration;

    private final int p1VolleyCount;
    private final int p2VolleyCount;
    private final int volleyDamage;
    private final float sigilDelay;
    private final float sigilRadius;
    private final int sigilDamage;
    private final int dragonDamage;
    private final int villagerHp;
    private final int villagerDamage;
    private final float bleedFraction;
    private final float bleedDuration;
    private final int maxShadows;

    private final Color primaryColor;
    private final Color accentColor;

    public PlagueDoctorSpec(EntitySprite sprite, EntitySprite shadowSprite,
                            EntitySprite dragonSprite, EntitySprite villagerSprite,
                            String displayName, float width, float height, int maxHp,
                            float outerAttackCooldown, int outerAttacksPerCycle,
                            int centerBurstsPerCycle, float centerBurstInterval, float centerPunishDuration,
                            int p1VolleyCount, int p2VolleyCount, int volleyDamage,
                            float sigilDelay, float sigilRadius, int sigilDamage,
                            int dragonDamage, int villagerHp, int villagerDamage,
                            float bleedFraction, float bleedDuration, int maxShadows,
                            Color primaryColor, Color accentColor) {
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.shadowSprite = (shadowSprite != null) ? shadowSprite : EntitySprite.none();
        this.dragonSprite = (dragonSprite != null) ? dragonSprite : EntitySprite.none();
        this.villagerSprite = (villagerSprite != null) ? villagerSprite : EntitySprite.none();
        this.displayName = (displayName != null) ? displayName : "The Doctor";
        this.width = Math.max(8f, width);
        this.height = Math.max(8f, height);
        this.maxHp = Math.max(1, maxHp);

        this.outerAttackCooldown = Math.max(0.2f, outerAttackCooldown);
        this.outerAttacksPerCycle = Math.max(1, outerAttacksPerCycle);
        this.centerBurstsPerCycle = Math.max(1, centerBurstsPerCycle);
        this.centerBurstInterval = Math.max(0.2f, centerBurstInterval);
        this.centerPunishDuration = Math.max(0.5f, centerPunishDuration);

        this.p1VolleyCount = Math.max(2, p1VolleyCount);
        this.p2VolleyCount = Math.max(this.p1VolleyCount, p2VolleyCount);
        this.volleyDamage = Math.max(1, volleyDamage);
        this.sigilDelay = Math.max(0.2f, sigilDelay);
        this.sigilRadius = Math.max(8f, sigilRadius);
        this.sigilDamage = Math.max(1, sigilDamage);
        this.dragonDamage = Math.max(1, dragonDamage);
        this.villagerHp = Math.max(1, villagerHp);
        this.villagerDamage = Math.max(1, villagerDamage);
        this.bleedFraction = Math.max(0.01f, bleedFraction);
        this.bleedDuration = Math.max(1f, bleedDuration);
        this.maxShadows = Math.max(1, maxShadows);

        this.primaryColor = (primaryColor != null) ? primaryColor : new Color(0.16f, 0.16f, 0.22f, 1f);
        this.accentColor = (accentColor != null) ? accentColor : new Color(0.45f, 0.88f, 0.35f, 1f);
    }

    public static PlagueDoctorSpec theDoctor(Difficulty difficulty, EntitySprite sprite) {
        Difficulty d = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        int hp = switch (d) {
            case EASY -> 600;
            case HARD -> 960;
            default -> 760;
        };
        float outerCd = switch (d) {
            case EASY -> 1.65f;
            case HARD -> 1.15f;
            default -> 1.40f;
        };
        return new PlagueDoctorSpec(
            sprite, EntitySprite.none(), EntitySprite.none(), EntitySprite.none(),
            "The Doctor", 24f, 42f, hp,
            outerCd, 5, 5, 1.0f, 3.0f,
            5, 8, 16,
            1.0f, 38f, 18,
            22, 30, 14,
            0.10f, 4.0f, 3,
            new Color(0.16f, 0.16f, 0.22f, 1f), new Color(0.45f, 0.88f, 0.35f, 1f)
        );
    }

    public PlagueDoctorSpec withSprite(EntitySprite sprite) {
        return new PlagueDoctorSpec(sprite, shadowSprite, dragonSprite, villagerSprite,
            displayName, width, height, maxHp, outerAttackCooldown, outerAttacksPerCycle,
            centerBurstsPerCycle, centerBurstInterval, centerPunishDuration,
            p1VolleyCount, p2VolleyCount, volleyDamage, sigilDelay, sigilRadius, sigilDamage,
            dragonDamage, villagerHp, villagerDamage, bleedFraction, bleedDuration, maxShadows,
            primaryColor, accentColor);
    }

    public PlagueDoctorSpec withMinionSprites(EntitySprite shadowSprite, EntitySprite dragonSprite,
                                              EntitySprite villagerSprite) {
        return new PlagueDoctorSpec(sprite, shadowSprite, dragonSprite, villagerSprite,
            displayName, width, height, maxHp, outerAttackCooldown, outerAttacksPerCycle,
            centerBurstsPerCycle, centerBurstInterval, centerPunishDuration,
            p1VolleyCount, p2VolleyCount, volleyDamage, sigilDelay, sigilRadius, sigilDamage,
            dragonDamage, villagerHp, villagerDamage, bleedFraction, bleedDuration, maxShadows,
            primaryColor, accentColor);
    }

    public PlagueDoctorSpec withMaxHp(int maxHp) {
        return new PlagueDoctorSpec(sprite, shadowSprite, dragonSprite, villagerSprite,
            displayName, width, height, maxHp, outerAttackCooldown, outerAttacksPerCycle,
            centerBurstsPerCycle, centerBurstInterval, centerPunishDuration,
            p1VolleyCount, p2VolleyCount, volleyDamage, sigilDelay, sigilRadius, sigilDamage,
            dragonDamage, villagerHp, villagerDamage, bleedFraction, bleedDuration, maxShadows,
            primaryColor, accentColor);
    }

    public PlagueDoctorSpec withTimings(float outerAttackCooldown, int outerAttacksPerCycle,
                                      int centerBurstsPerCycle, float centerBurstInterval,
                                      float centerPunishDuration) {
        return new PlagueDoctorSpec(sprite, shadowSprite, dragonSprite, villagerSprite,
            displayName, width, height, maxHp, outerAttackCooldown, outerAttacksPerCycle,
            centerBurstsPerCycle, centerBurstInterval, centerPunishDuration,
            p1VolleyCount, p2VolleyCount, volleyDamage, sigilDelay, sigilRadius, sigilDamage,
            dragonDamage, villagerHp, villagerDamage, bleedFraction, bleedDuration, maxShadows,
            primaryColor, accentColor);
    }

    public EntitySprite getSprite() { return sprite; }
    public EntitySprite getShadowSprite() { return shadowSprite; }
    public EntitySprite getDragonSprite() { return dragonSprite; }
    public EntitySprite getVillagerSprite() { return villagerSprite; }
    public String getDisplayName() { return displayName; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getMaxHp() { return maxHp; }
    public float getOuterAttackCooldown() { return outerAttackCooldown; }
    public int getOuterAttacksPerCycle() { return outerAttacksPerCycle; }
    public int getCenterBurstsPerCycle() { return centerBurstsPerCycle; }
    public float getCenterBurstInterval() { return centerBurstInterval; }
    public float getCenterPunishDuration() { return centerPunishDuration; }
    public int getP1VolleyCount() { return p1VolleyCount; }
    public int getP2VolleyCount() { return p2VolleyCount; }
    public int getVolleyDamage() { return volleyDamage; }
    public float getSigilDelay() { return sigilDelay; }
    public float getSigilRadius() { return sigilRadius; }
    public int getSigilDamage() { return sigilDamage; }
    public int getDragonDamage() { return dragonDamage; }
    public int getVillagerHp() { return villagerHp; }
    public int getVillagerDamage() { return villagerDamage; }
    public float getBleedFraction() { return bleedFraction; }
    public float getBleedDuration() { return bleedDuration; }
    public int getMaxShadows() { return maxShadows; }
    public Color getPrimaryColor() { return primaryColor; }
    public Color getAccentColor() { return accentColor; }
}
