package com.shatteringrealm.game.commands.movementCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// horizontal movement command
public class MoveCommand implements Command {
    private int dirX;

    public MoveCommand(int dirX) {
        this.dirX = dirX;
    }

    public void set(int dirX) {
        this.dirX = dirX;
    }

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.setMoveInput(dirX);
        }
    }
}
