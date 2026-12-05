package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.WeaponFactory;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.levels.TrainingRoomWorld;

// training hub level state
public class TrainingRoomState implements LevelState {
    private TrainingRoomWorld trainingWorld;

    @Override
    public GameWorld createWorld() {
        trainingWorld = new TrainingRoomWorld();
        return trainingWorld;
    }

    @Override
    public GameWorld getWorld() {
        return trainingWorld;
    }

    @Override
    public void onInteract(LevelContext ctx) {
        if (trainingWorld == null || ctx == null) return;
        Player player = ctx.getPlayer();

        TrainingRoomWorld.WeaponPedestal pedestal = trainingWorld.getNearbyPedestal(player);
        if (pedestal != null) {
            player.equipWeapon(WeaponFactory.createWeapon(pedestal.weaponType));
            ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                "Equipped " + pedestal.label + "!", pedestal.accentColor);
            return;
        }

        if (trainingWorld.isNearPortal(player)) {
            if (!player.hasWeapon()) {
                ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                    "Equip a weapon first!", Color.SALMON);
            } else {
                ctx.openDifficultySelect();
            }
        }
    }

    @Override
    public void renderHudText(LevelContext ctx, String interactKey) {
        if (trainingWorld == null || ctx == null) return;
        Player player = ctx.getPlayer();

        for (TrainingRoomWorld.WeaponPedestal ped : trainingWorld.getPedestals()) {
            ctx.drawWorldText(ped.label, ped.getCenterX(), ped.getTopY() + 38f, 1.1f, ped.accentColor);
        }
        ctx.drawWorldText("PORTAL", trainingWorld.getPortal().getCenterX(),
            trainingWorld.getPortal().getTopY() + 12f, 1.1f, new Color(0.85f, 0.55f, 1f, 1f));

        TrainingRoomWorld.WeaponPedestal nearPed = trainingWorld.getNearbyPedestal(player);
        if (nearPed != null) {
            ctx.drawWorldText("[" + interactKey + "] Equip " + nearPed.label,
                nearPed.getCenterX(), nearPed.getTopY() + 56f, 1.35f, Color.WHITE);
        } else if (trainingWorld.isNearPortal(player)) {
            String prompt = player.hasWeapon()
                ? "[" + interactKey + "] Enter Portal"
                : "Equip a weapon first!";
            ctx.drawWorldText(prompt, trainingWorld.getPortal().getCenterX(),
                trainingWorld.getPortal().getTopY() + 30f, 1.35f,
                player.hasWeapon() ? Color.WHITE : Color.SALMON);
        }
    }
}
