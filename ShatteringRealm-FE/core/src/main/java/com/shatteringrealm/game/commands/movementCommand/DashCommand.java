package com.shatteringrealm.game.commands.movementCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// dash command
public class DashCommand implements Command {
    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.requestDash();
        }
    }
}
