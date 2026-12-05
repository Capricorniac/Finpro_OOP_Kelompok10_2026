package com.shatteringrealm.game.weapons;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// weapon strategy interface
public interface Weapon {
    WeaponType getType();
    void update(float dt);
    boolean canAttack();
    boolean isAttacking();
    int getDamage();
    void attack(Player player, ProjectileManager projectileManager);
    default void onUpdateCombat(Player player, ProjectileManager projectileManager) {}
    Rectangle getMeleeHitbox(Player player);
    default void render(ShapeRenderer sr, SpriteBatch batch, Player player) {
        renderDebug(sr, player);
    }
    void renderDebug(ShapeRenderer sr, Player player);
}
