package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.weapons.BowWeapon;
import com.shatteringrealm.game.weapons.DualBladesWeapon;
import com.shatteringrealm.game.weapons.WarAxeWeapon;
import com.shatteringrealm.game.weapons.Weapon;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

// persistent post-boss run upgrades carried across levels
public class PlayerUpgrades {
    private boolean dashUpgradeUnlocked = false;
    private int bonusDamage = 0;
    private int bonusMaxHp = 0;
    private final Set<WeaponBuff> activeBuffs = new LinkedHashSet<>();

    public void unlockDashUpgrade() {
        dashUpgradeUnlocked = true;
    }

    public void setDashUpgradeUnlocked(boolean unlocked) {
        dashUpgradeUnlocked = unlocked;
    }

    public boolean isDashUpgradeUnlocked() {
        return dashUpgradeUnlocked;
    }

    public void addBonusDamage(int amount) {
        bonusDamage = Math.max(0, bonusDamage + amount);
    }

    public int getBonusDamage() {
        return bonusDamage;
    }

    public void addBonusMaxHp(int amount) {
        bonusMaxHp = Math.max(0, bonusMaxHp + amount);
    }

    public int getBonusMaxHp() {
        return bonusMaxHp;
    }

    public void addBuff(WeaponBuff buff) {
        if (buff == null) return;
        activeBuffs.add(buff);
        bonusMaxHp = Math.max(0, bonusMaxHp + buff.getBonusMaxHp());
        bonusDamage = Math.max(0, bonusDamage + buff.getBonusDamage());
        if (buff.isDashUpgrade()) {
            dashUpgradeUnlocked = true;
        }
    }

    public boolean hasBuff(WeaponBuff buff) {
        return buff != null && activeBuffs.contains(buff);
    }

    public Set<WeaponBuff> getActiveBuffs() {
        return Collections.unmodifiableSet(activeBuffs);
    }

    public PlayerUpgrades copy() {
        PlayerUpgrades clone = new PlayerUpgrades();
        clone.dashUpgradeUnlocked = this.dashUpgradeUnlocked;
        clone.bonusDamage = this.bonusDamage;
        clone.bonusMaxHp = this.bonusMaxHp;
        clone.activeBuffs.addAll(this.activeBuffs);
        return clone;
    }

    public void applyToPlayer(Player player) {
        if (player == null) return;
        int targetMaxHp = Player.DEFAULT_MAX_HP + bonusMaxHp;
        player.setMaxHp(targetMaxHp, true);

        Weapon weapon = player.getWeapon();
        if (weapon == null) return;

        weapon.setDashUpgradeUnlocked(dashUpgradeUnlocked);
        weapon.setBonusDamage(bonusDamage);

        if (activeBuffs.isEmpty()) return;

        if (weapon instanceof BowWeapon bow) {
            int extra = (hasBuff(WeaponBuff.BOW_L1_TWIN_ARROWS) ? 1 : 0)
                + (hasBuff(WeaponBuff.BOW_L3_SHADOW_VOLLEY) ? 1 : 0);
            bow.setExtraArrows(extra);
            bow.setBonusPierce(hasBuff(WeaponBuff.BOW_L1_JADE_PIERCE) ? 2 : 0);
            bow.setChargeTimeMultiplier(hasBuff(WeaponBuff.BOW_L2_HYDRAULIC_DRAW) ? 0.65f : 1.0f);
            bow.setExplosiveChargedArrows(hasBuff(WeaponBuff.BOW_L2_INCENDIARY_WARHEADS));
            bow.setCutDestructibleBullets(hasBuff(WeaponBuff.BOW_L2_ARMOR_PIERCING));
            bow.setFullChargeHoming(hasBuff(WeaponBuff.BOW_L3_SHADOW_VOLLEY));
            bow.setPlagueArrows(hasBuff(WeaponBuff.BOW_L3_PLAGUE_ARROWS));
        } else if (weapon instanceof DualBladesWeapon blades) {
            blades.setShockwaveOnFinisher(hasBuff(WeaponBuff.BLADES_L1_THIRD_EYE_FINISHER));
            blades.setCooldownMultiplier(hasBuff(WeaponBuff.BLADES_L2_OVERCLOCKED_EDGE) ? 0.75f : 1.0f);
            blades.setExtraReach(hasBuff(WeaponBuff.BLADES_L2_REINFORCED_GUARD) ? 10f : 0f);
        } else if (weapon instanceof WarAxeWeapon axe) {
            axe.setShockwaveOnSwing(hasBuff(WeaponBuff.AXE_L1_MOUNTAIN_WAVE));
            axe.setMovementLockDuration(hasBuff(WeaponBuff.AXE_L1_CELESTIAL_POISE) ? 0.10f : WarAxeWeapon.DEFAULT_MOVEMENT_LOCK);
            axe.setCooldownMultiplier(hasBuff(WeaponBuff.AXE_L2_STEAM_CLEAVE) ? 0.75f : 1.0f);
            axe.setExtraParryWindow(hasBuff(WeaponBuff.AXE_L2_BULKHEAD_PARRY) ? 12f : 0f);
        }
    }
}
