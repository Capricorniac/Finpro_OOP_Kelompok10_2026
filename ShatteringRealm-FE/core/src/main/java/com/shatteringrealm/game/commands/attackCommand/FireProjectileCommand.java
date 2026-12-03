package com.shatteringrealm.game.commands.attackCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.systems.ProjectileManager;

// fire projectile command
public class FireProjectileCommand implements Command {
    private final ProjectileType type;
    private final boolean customBuffed;

    public FireProjectileCommand(ProjectileType type, boolean customBuffed) {
        this.type = type;
        this.customBuffed = customBuffed;
    }

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player == null || projectileManager == null) return;

        boolean right = player.isFacingRight();
        float spawnX = player.getX() + (right ? 8f : -14f);
        float spawnY = (type == ProjectileType.SHOCKWAVE && !customBuffed)
            ? player.getY() + 1f
            : player.getY() + Player.HEIGHT * 0.55f;

        if (customBuffed) {
            float angle = right ? 22f : 158f;
            projectileManager.spawnCustom(
                spawnX, spawnY, 7f, 7f,
                260f, angle, 280f, 30f,
                20, 2, true, 1,
                3.5f, WallBehavior.BOUNCE, ProjectileEffect.BURN,
                ProjectileType.BULLET, true, null, null
            );
            return;
        }

        float angle = switch (type) {
            case ARROW -> right ? 14f : 166f;
            case BULLET, MAGIC_PARTICLE, SHOCKWAVE -> right ? 0f : 180f;
        };
        projectileManager.spawn(spawnX, spawnY, angle, type, true);
    }
}
