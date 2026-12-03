package com.shatteringrealm.game.commands.movementCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

/**
 * Command to drop downward through a one-way platform (Ctrl + Down).
 */
public class DropThroughCommand implements Command {

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.requestDropThrough();
        }
    }
}
