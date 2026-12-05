package com.shatteringrealm.game.commands.attackCommand;

import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;

// held attack command
public class AttackHoldCommand implements Command {
    private final boolean held;

    public AttackHoldCommand(boolean held) {
        this.held = held;
    }

    @Override
    public void execute(Player player, ProjectileManager projectileManager) {
        if (player != null) {
            player.setAttackHeld(held, projectileManager);
        }
    }
}
