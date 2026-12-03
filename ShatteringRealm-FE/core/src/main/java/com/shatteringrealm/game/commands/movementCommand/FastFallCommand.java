package com.shatteringrealm.game.commands.movementCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// fast fall command
public class FastFallCommand implements Command {
    private final boolean active;

    public FastFallCommand(boolean active) {
        this.active = active;
    }

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.setFastFall(active);
        }
    }
}
