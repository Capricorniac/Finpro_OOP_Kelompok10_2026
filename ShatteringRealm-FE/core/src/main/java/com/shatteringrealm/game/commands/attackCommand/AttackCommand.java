package com.shatteringrealm.game.commands.attackCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// attack command
public class AttackCommand implements Command {
    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.attack(projectileManager);
        }
    }
}
