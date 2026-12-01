package com.shatteringrealm.game.commands.movementCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// jump hold state
public class JumpHoldCommand implements Command {
    private final boolean held;

    public JumpHoldCommand(boolean held) {
        this.held = held;
    }

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.setJumpHeld(held);
        }
    }
}
