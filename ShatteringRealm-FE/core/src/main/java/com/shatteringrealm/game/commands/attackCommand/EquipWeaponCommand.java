package com.shatteringrealm.game.commands.attackCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.systems.WeaponFactory;
import com.shatteringrealm.game.weapons.WeaponType;

// equip or unequip weapon command
public class EquipWeaponCommand implements Command {
    private final WeaponType weaponType;

    public EquipWeaponCommand(WeaponType weaponType) {
        this.weaponType = weaponType;
    }

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player == null) return;
        if (weaponType == null) {
            player.unequipWeapon();
        } else {
            player.equipWeapon(WeaponFactory.createWeapon(weaponType));
        }
    }
}
