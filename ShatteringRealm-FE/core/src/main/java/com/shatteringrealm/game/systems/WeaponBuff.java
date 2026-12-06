package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.weapons.WeaponType;

// realm-themed weapon upgrade choices with uniform realm max hp and damage scaling
public enum WeaponBuff {

    // level 1: chinese temple (+25 max hp, +4 atk)
    BOW_L1_CLOUDSTEP_DRAW(
        1, WeaponType.BOW, "Cloudstep Draw",
        "Dash during bow charge for an instant 1.5x homing arrow (+25 HP, +4 ATK)",
        25, 4
    ),
    BOW_L1_TWIN_ARROWS(
        1, WeaponType.BOW, "Hou Yi's Twin Arrows",
        "Fire +1 extra arrow with every volley (+25 HP, +4 ATK)",
        25, 4
    ),
    BOW_L1_JADE_PIERCE(
        1, WeaponType.BOW, "Piercing Jade Shaft",
        "Arrows pierce +2 enemies before breaking (+25 HP, +4 ATK)",
        25, 4
    ),

    BLADES_L1_PHANTOM_STEP(
        1, WeaponType.DUAL_BLADES, "Phantom Mist Step",
        "Extend dash invulnerability frames by +0.25s (+25 HP, +4 ATK)",
        25, 4
    ),
    BLADES_L1_THIRD_EYE_FINISHER(
        1, WeaponType.DUAL_BLADES, "Third-Eye Finisher",
        "3rd combo hit unleashes a piercing jade shockwave (+25 HP, +4 ATK)",
        25, 4
    ),
    BLADES_L1_LOTUS_DEFLECTION(
        1, WeaponType.DUAL_BLADES, "Lotus Deflection",
        "Parrying an enemy projectile restores +10 HP (+25 HP, +4 ATK)",
        25, 4
    ),

    AXE_L1_AEGIS_DASH(
        1, WeaponType.WAR_AXE, "Heavenly Aegis Dash",
        "Dashing deflects any overlapping enemy projectile (+25 HP, +4 ATK)",
        25, 4
    ),
    AXE_L1_MOUNTAIN_WAVE(
        1, WeaponType.WAR_AXE, "Mountain-Cleaver Wave",
        "Every axe cleave launches a forward shockwave (+25 HP, +4 ATK)",
        25, 4
    ),
    AXE_L1_CELESTIAL_POISE(
        1, WeaponType.WAR_AXE, "Celestial Poise",
        "Halves axe swing movement lock from 0.20s to 0.10s (+25 HP, +4 ATK)",
        25, 4
    ),

    // level 2: plague street (+30 max hp, +5 atk)
    BOW_L3_PLAGUE_ARROWS(
        2, WeaponType.BOW, "Plague-Tipped Arrows",
        "Arrows inflict Plague DOT: 3 dmg/s over 4s (+30 HP, +5 ATK)",
        30, 5
    ),
    BOW_L3_SHADOW_VOLLEY(
        2, WeaponType.BOW, "Shadow Volley",
        "Fire +1 extra arrow & light homing on max-charge shots (+30 HP, +5 ATK)",
        30, 5
    ),
    BOW_L3_LEECH_TINCTURE(
        2, WeaponType.BOW, "Leech Tincture",
        "Killing an enemy restores +12 HP (+30 HP, +5 ATK)",
        30, 5
    ),

    BLADES_L3_PLAGUE_FANG(
        2, WeaponType.DUAL_BLADES, "Serrated Plague Fang",
        "Hits stack Plague DOT up to 5x: 2 to 10 dmg/s (+30 HP, +5 ATK)",
        30, 5
    ),
    BLADES_L3_SHADOW_TWIN(
        2, WeaponType.DUAL_BLADES, "Shadow Twin",
        "Strikes summon a phantom echo for +35% bonus damage (+30 HP, +5 ATK)",
        30, 5
    ),
    BLADES_L3_SANGUINE_DRAUGHT(
        2, WeaponType.DUAL_BLADES, "Sanguine Draught",
        "Killing an enemy restores +15 HP (+30 HP, +5 ATK)",
        30, 5
    ),

    AXE_L3_ROTTING_CLEAVER(
        2, WeaponType.WAR_AXE, "Rotting Cleaver",
        "Cleaves inflict heavy Plague DOT: 8 dmg/s over 4s (+30 HP, +5 ATK)",
        30, 5
    ),
    AXE_L3_REAPERS_EXECUTION(
        2, WeaponType.WAR_AXE, "Reaper's Execution",
        "Deal +40% melee damage to targets below 50% HP (+30 HP, +5 ATK)",
        30, 5
    ),
    AXE_L3_BLOODLETTING_EDGE(
        2, WeaponType.WAR_AXE, "Bloodletting Edge",
        "Every axe strike restores +6 HP (+30 HP, +5 ATK)",
        30, 5
    ),

    // level 3: land battleship (+35 max hp, +6 atk)
    BOW_L2_INCENDIARY_WARHEADS(
        3, WeaponType.BOW, "Incendiary Warheads",
        "Charged arrows detonate in an AoE blast on hit (+35 HP, +6 ATK)",
        35, 6
    ),
    BOW_L2_HYDRAULIC_DRAW(
        3, WeaponType.BOW, "Hydraulic Draw",
        "Draw and charge your bow 35% faster (+35 HP, +6 ATK)",
        35, 6
    ),
    BOW_L2_ARMOR_PIERCING(
        3, WeaponType.BOW, "Armor-Piercing Bolts",
        "Max-charge arrows cut through destructible bullets intact (+35 HP, +6 ATK)",
        35, 6
    ),

    BLADES_L2_SPARK_SHREDDER(
        3, WeaponType.DUAL_BLADES, "Spark-Shredder",
        "3rd combo finisher triggers an explosive shock burst (+35 HP, +6 ATK)",
        35, 6
    ),
    BLADES_L2_OVERCLOCKED_EDGE(
        3, WeaponType.DUAL_BLADES, "Overclocked Edge",
        "Slash 25% faster between Dual Blades strikes (+35 HP, +6 ATK)",
        35, 6
    ),
    BLADES_L2_REINFORCED_GUARD(
        3, WeaponType.DUAL_BLADES, "Reinforced Guard",
        "Widen slash reach (+10) for easier melee and parries (+35 HP, +6 ATK)",
        35, 6
    ),

    AXE_L2_ARTILLERY_IMPACT(
        3, WeaponType.WAR_AXE, "Artillery Impact",
        "Axe hits trigger an explosive artillery blast AoE (+35 HP, +6 ATK)",
        35, 6
    ),
    AXE_L2_STEAM_CLEAVE(
        3, WeaponType.WAR_AXE, "Steam-Powered Cleave",
        "Swing cooldown reduced by 25% (+35 HP, +6 ATK)",
        35, 6
    ),
    AXE_L2_BULKHEAD_PARRY(
        3, WeaponType.WAR_AXE, "Bulkhead Parry",
        "Wider perfect-parry sweetspot & +12 HP on perfect parry (+35 HP, +6 ATK)",
        35, 6
    );

    private final int levelIndex;
    private final WeaponType weaponType;
    private final String displayName;
    private final String description;
    private final int bonusMaxHp;
    private final int bonusDamage;

    WeaponBuff(int levelIndex, WeaponType weaponType, String displayName,
               String description, int bonusMaxHp, int bonusDamage) {
        this.levelIndex = levelIndex;
        this.weaponType = weaponType;
        this.displayName = displayName;
        this.description = description;
        this.bonusMaxHp = bonusMaxHp;
        this.bonusDamage = bonusDamage;
    }

    public int getLevelIndex() { return levelIndex; }
    public WeaponType getWeaponType() { return weaponType; }
    public String getDisplayName() { return displayName; }
    public String getDescription() { return description; }
    public int getBonusMaxHp() { return bonusMaxHp; }
    public int getBonusDamage() { return bonusDamage; }

    public boolean isDashUpgrade() {
        return this == BOW_L1_CLOUDSTEP_DRAW
            || this == BLADES_L1_PHANTOM_STEP
            || this == AXE_L1_AEGIS_DASH;
    }

    public static WeaponBuff[] forLevelAndWeapon(int levelIndex, WeaponType weaponType) {
        int clampedLevel = Math.max(1, Math.min(3, levelIndex));
        WeaponType resolvedWeapon = (weaponType != null) ? weaponType : WeaponType.DUAL_BLADES;
        WeaponBuff[] matches = new WeaponBuff[3];
        int count = 0;
        for (WeaponBuff buff : values()) {
            if (buff.levelIndex == clampedLevel && buff.weaponType == resolvedWeapon) {
                matches[count++] = buff;
                if (count == 3) break;
            }
        }
        return matches;
    }

    public static String getRealmTitle(int levelIndex) {
        return switch (Math.max(1, Math.min(3, levelIndex))) {
            case 2 -> "PLAGUE ALCHEMY";
            case 3 -> "BATTLESHIP MODS";
            default -> "TEMPLE BLESSINGS";
        };
    }

    public static int getRealmBonusHp(int levelIndex) {
        return switch (Math.max(1, Math.min(3, levelIndex))) {
            case 2 -> 30;
            case 3 -> 35;
            default -> 25;
        };
    }

    public static int getRealmBonusDamage(int levelIndex) {
        return switch (Math.max(1, Math.min(3, levelIndex))) {
            case 2 -> 5;
            case 3 -> 6;
            default -> 4;
        };
    }
}
