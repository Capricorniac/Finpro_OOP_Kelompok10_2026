package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.weapons.BowWeapon;
import com.shatteringrealm.game.weapons.DualBladesWeapon;
import com.shatteringrealm.game.weapons.WarAxeWeapon;
import com.shatteringrealm.game.weapons.Weapon;
import com.shatteringrealm.game.weapons.WeaponType;

// weapon factory
public final class WeaponFactory {

    private WeaponFactory() {}

    public static Weapon createWeapon(WeaponType type) {
        if (type == null) return null;
        return switch (type) {
            case BOW -> new BowWeapon();
            case DUAL_BLADES -> new DualBladesWeapon();
            case WAR_AXE -> new WarAxeWeapon();
        };
    }
}
