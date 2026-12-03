package com.shatteringrealm.game.commands;

import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// command interface
public interface Command {
    void execute(Player player, ProjectileManager projectileManager);
}
