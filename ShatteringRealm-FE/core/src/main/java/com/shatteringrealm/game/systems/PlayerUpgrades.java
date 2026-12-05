package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.weapons.Weapon;

// persistent post-boss run upgrades carried across levels
public class PlayerUpgrades {
    private boolean dashUpgradeUnlocked = false;
    private int bonusDamage = 0;
    private int bonusMaxHp = 0;

    public void unlockDashUpgrade() {
        dashUpgradeUnlocked = true;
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

    public PlayerUpgrades copy() {
        PlayerUpgrades clone = new PlayerUpgrades();
        clone.dashUpgradeUnlocked = this.dashUpgradeUnlocked;
        clone.bonusDamage = this.bonusDamage;
        clone.bonusMaxHp = this.bonusMaxHp;
        return clone;
    }

    public void applyToPlayer(Player player) {
        if (player == null) return;
        int targetMaxHp = Player.DEFAULT_MAX_HP + bonusMaxHp;
        player.setMaxHp(targetMaxHp, true);

        Weapon weapon = player.getWeapon();
        if (weapon != null) {
            weapon.setDashUpgradeUnlocked(dashUpgradeUnlocked);
            weapon.setBonusDamage(bonusDamage);
        }
    }
}
