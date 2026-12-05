package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;

// immutable sprite and stat configuration for periodic hazards
public class TimedHazardSpec {
    private final TimedHazard.HazardType type;
    private final EntitySprite sprite;
    private final float width;
    private final float height;
    private final int damage;
    private final float idleDuration;
    private final float telegraphDuration;
    private final float activeDuration;
    private final Color accentColor;

    public TimedHazardSpec(TimedHazard.HazardType type, EntitySprite sprite,
                           float width, float height, int damage,
                           float idleDuration, float telegraphDuration, float activeDuration,
                           Color accentColor) {
        this.type = (type != null) ? type : TimedHazard.HazardType.JET_EMITTER;
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.width = Math.max(2f, width);
        this.height = Math.max(2f, height);
        this.damage = Math.max(1, damage);
        this.idleDuration = Math.max(0.1f, idleDuration);
        this.telegraphDuration = Math.max(0.1f, telegraphDuration);
        this.activeDuration = Math.max(0.1f, activeDuration);
        this.accentColor = (accentColor != null) ? accentColor : Color.WHITE;
    }

    public static TimedHazardSpec jetEmitter(EntitySprite sprite) {
        return new TimedHazardSpec(
            TimedHazard.HazardType.JET_EMITTER, sprite,
            26f, 70f, 18, 2.2f, 0.9f, 1.1f, Color.ORANGE
        );
    }

    public static TimedHazardSpec beamBarrier(EntitySprite sprite) {
        return new TimedHazardSpec(
            TimedHazard.HazardType.BEAM_BARRIER, sprite,
            10f, 84f, 22, 2.2f, 0.9f, 1.1f, Color.RED
        );
    }

    public TimedHazardSpec withSprite(EntitySprite sprite) {
        return new TimedHazardSpec(type, sprite, width, height, damage, idleDuration, telegraphDuration, activeDuration, accentColor);
    }

    public TimedHazardSpec withSpriteKey(String spriteKey) {
        return withSprite(EntitySprite.ofKey(spriteKey));
    }

    public TimedHazardSpec withSize(float width, float height) {
        return new TimedHazardSpec(type, sprite, width, height, damage, idleDuration, telegraphDuration, activeDuration, accentColor);
    }

    public TimedHazardSpec withDamage(int damage) {
        return new TimedHazardSpec(type, sprite, width, height, damage, idleDuration, telegraphDuration, activeDuration, accentColor);
    }

    public TimedHazardSpec withTiming(float idleDuration, float telegraphDuration, float activeDuration) {
        return new TimedHazardSpec(type, sprite, width, height, damage, idleDuration, telegraphDuration, activeDuration, accentColor);
    }

    public TimedHazardSpec withAccentColor(Color accentColor) {
        return new TimedHazardSpec(type, sprite, width, height, damage, idleDuration, telegraphDuration, activeDuration, accentColor);
    }

    public TimedHazard.HazardType getType() { return type; }
    public EntitySprite getSprite() { return sprite; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getDamage() { return damage; }
    public float getIdleDuration() { return idleDuration; }
    public float getTelegraphDuration() { return telegraphDuration; }
    public float getActiveDuration() { return activeDuration; }
    public Color getAccentColor() { return accentColor; }
}
