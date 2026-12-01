package com.shatteringrealm.game.commands.movementCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// roll command
public class RollCommand implements Command {
    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.requestRoll();
        }
    }
}
