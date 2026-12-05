package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;

// immutable sprite and stat configuration for destructible props
public class DestructiblePropSpec {
    private final DestructibleProp.PropType propType;
    private final EntitySprite sprite;
    private final String displayName;
    private final float width;
    private final float height;
    private final int maxHp;
    private final float blastRadius;
    private final int blastDamage;
    private final int healAmount;
    private final Color bodyColor;

    public DestructiblePropSpec(DestructibleProp.PropType propType, EntitySprite sprite, String displayName,
                                float width, float height, int maxHp,
                                float blastRadius, int blastDamage, int healAmount, Color bodyColor) {
        this.propType = (propType != null) ? propType : DestructibleProp.PropType.EXPLOSIVE;
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.displayName = (displayName != null) ? displayName : "Destructible Prop";
        this.width = Math.max(4f, width);
        this.height = Math.max(4f, height);
        this.maxHp = Math.max(1, maxHp);
        this.blastRadius = Math.max(0f, blastRadius);
        this.blastDamage = Math.max(0, blastDamage);
        this.healAmount = Math.max(0, healAmount);
        this.bodyColor = (bodyColor != null) ? bodyColor : Color.WHITE;
    }

    public static DestructiblePropSpec explosive(EntitySprite sprite) {
        return new DestructiblePropSpec(
            DestructibleProp.PropType.EXPLOSIVE, sprite, "Explosive Prop",
            16f, 24f, 25, 72f, 55, 0,
            new Color(0.82f, 0.22f, 0.18f, 1f)
        );
    }

    public static DestructiblePropSpec supplyDrop(EntitySprite sprite) {
        return new DestructiblePropSpec(
            DestructibleProp.PropType.SUPPLY_DROP, sprite, "Supply Crate",
            20f, 20f, 30, 0f, 0, 25,
            new Color(0.36f, 0.44f, 0.28f, 1f)
        );
    }

    public DestructiblePropSpec withSprite(EntitySprite sprite) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructiblePropSpec withSpriteKey(String spriteKey) {
        return withSprite(EntitySprite.ofKey(spriteKey));
    }

    public DestructiblePropSpec withName(String displayName) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructiblePropSpec withSize(float width, float height) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructiblePropSpec withMaxHp(int maxHp) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructiblePropSpec withBlast(float blastRadius, int blastDamage) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructiblePropSpec withHealAmount(int healAmount) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructiblePropSpec withBodyColor(Color bodyColor) {
        return new DestructiblePropSpec(propType, sprite, displayName, width, height, maxHp,
            blastRadius, blastDamage, healAmount, bodyColor);
    }

    public DestructibleProp.PropType getPropType() { return propType; }
    public EntitySprite getSprite() { return sprite; }
    public String getDisplayName() { return displayName; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getMaxHp() { return maxHp; }
    public float getBlastRadius() { return blastRadius; }
    public int getBlastDamage() { return blastDamage; }
    public int getHealAmount() { return healAmount; }
    public Color getBodyColor() { return bodyColor; }
}
