package com.shatteringrealm.game.weapons;

// weapon presets
public enum WeaponType {
    BOW(18, 0.35f),
    DUAL_BLADES(10, 0.18f),
    WAR_AXE(32, 0.65f);

    private final int baseDamage;
    private final float baseCooldown;

    WeaponType(int baseDamage, float baseCooldown) {
        this.baseDamage = baseDamage;
        this.baseCooldown = baseCooldown;
    }

    public int getBaseDamage() { return baseDamage; }
    public float getBaseCooldown() { return baseCooldown; }
}
