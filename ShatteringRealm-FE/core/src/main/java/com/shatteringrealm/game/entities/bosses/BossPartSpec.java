package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;

// immutable sprite and stat configuration for reusable boss parts
public class BossPartSpec {
    private final EntitySprite sprite;
    private final String displayName;
    private final BossPart.PartType partType;
    private final BossPart.AttackPattern attackPattern;
    private final float width;
    private final float height;
    private final int maxHp;
    private final float damageMultiplier;
    private final float vulnerableDamageMult;
    private final float shockwaveFloorY;
    private final Color primaryColor;

    public BossPartSpec(EntitySprite sprite, String displayName,
                        BossPart.PartType partType, BossPart.AttackPattern attackPattern,
                        float width, float height, int maxHp,
                        float damageMultiplier, float vulnerableDamageMult,
                        float shockwaveFloorY, Color primaryColor) {
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.displayName = (displayName != null) ? displayName : "Boss Part";
        this.partType = (partType != null) ? partType : BossPart.PartType.TURRET;
        this.attackPattern = (attackPattern != null) ? attackPattern : BossPart.AttackPattern.TWIN_SPREAD;
        this.width = Math.max(8f, width);
        this.height = Math.max(8f, height);
        this.maxHp = Math.max(1, maxHp);
        this.damageMultiplier = Math.max(0.1f, damageMultiplier);
        this.vulnerableDamageMult = Math.max(0.5f, vulnerableDamageMult);
        this.shockwaveFloorY = shockwaveFloorY;
        this.primaryColor = (primaryColor != null) ? primaryColor : new Color(0.55f, 0.44f, 0.48f, 1f);
    }

    public static BossPartSpec turret(String displayName, BossPart.AttackPattern pattern,
                                      float width, float height, int maxHp, EntitySprite sprite) {
        return new BossPartSpec(
            sprite, displayName, BossPart.PartType.TURRET, pattern,
            width, height, maxHp, 1.0f, 1.5f, 444f,
            new Color(0.55f, 0.44f, 0.48f, 1f)
        );
    }

    public static BossPartSpec core(String displayName, float width, float height, int maxHp, EntitySprite sprite) {
        return new BossPartSpec(
            sprite, displayName, BossPart.PartType.CORE, BossPart.AttackPattern.CORE_PHASE,
            width, height, maxHp, 1.0f, 1.5f, 444f,
            new Color(0.36f, 0.40f, 0.48f, 1f)
        );
    }

    public BossPartSpec withSprite(EntitySprite sprite) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withSpriteKey(String spriteKey) {
        return withSprite(EntitySprite.ofKey(spriteKey));
    }

    public BossPartSpec withName(String displayName) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withSize(float width, float height) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withMaxHp(int maxHp) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withDamageMultiplier(float damageMultiplier) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withVulnerableDamageMult(float vulnerableDamageMult) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withShockwaveFloorY(float shockwaveFloorY) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public BossPartSpec withPrimaryColor(Color primaryColor) {
        return new BossPartSpec(sprite, displayName, partType, attackPattern, width, height, maxHp,
            damageMultiplier, vulnerableDamageMult, shockwaveFloorY, primaryColor);
    }

    public EntitySprite getSprite() { return sprite; }
    public String getDisplayName() { return displayName; }
    public BossPart.PartType getPartType() { return partType; }
    public BossPart.AttackPattern getAttackPattern() { return attackPattern; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getMaxHp() { return maxHp; }
    public float getDamageMultiplier() { return damageMultiplier; }
    public float getVulnerableDamageMult() { return vulnerableDamageMult; }
    public float getShockwaveFloorY() { return shockwaveFloorY; }
    public Color getPrimaryColor() { return primaryColor; }
}
