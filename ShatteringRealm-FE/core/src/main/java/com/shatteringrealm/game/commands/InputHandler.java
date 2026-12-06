package com.shatteringrealm.game.commands;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.shatteringrealm.game.commands.attackCommand.AttackCommand;
import com.shatteringrealm.game.commands.attackCommand.AttackHoldCommand;
import com.shatteringrealm.game.commands.attackCommand.EquipWeaponCommand;
import com.shatteringrealm.game.commands.attackCommand.FireProjectileCommand;
import com.shatteringrealm.game.commands.movementCommand.*;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.systems.DevConfig;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.weapons.WeaponType;

import java.util.ArrayList;
import java.util.List;

// input handler (keyboard-only, synced with GameSettings)
public class InputHandler {

    // pre-allocated commands
    private final MoveCommand moveCommand = new MoveCommand(0);
    private final JumpCommand jumpCommand = new JumpCommand();
    private final JumpHoldCommand jumpHoldOn  = new JumpHoldCommand(true);
    private final JumpHoldCommand jumpHoldOff = new JumpHoldCommand(false);
    private final FastFallCommand fastFallOn  = new FastFallCommand(true);
    private final FastFallCommand fastFallOff = new FastFallCommand(false);
    private final DashCommand dashCommand = new DashCommand();
    private final RollCommand rollCommand = new RollCommand();
    private final DropThroughCommand dropThroughCommand = new DropThroughCommand();
    private final AttackCommand attackCommand = new AttackCommand();
    private final AttackHoldCommand attackHoldOn  = new AttackHoldCommand(true);
    private final AttackHoldCommand attackHoldOff = new AttackHoldCommand(false);

    private final EquipWeaponCommand equipBowCommand        = new EquipWeaponCommand(WeaponType.BOW);
    private final EquipWeaponCommand equipDualBladesCommand = new EquipWeaponCommand(WeaponType.DUAL_BLADES);
    private final EquipWeaponCommand equipWarAxeCommand     = new EquipWeaponCommand(WeaponType.WAR_AXE);
    private final EquipWeaponCommand unequipWeaponCommand   = new EquipWeaponCommand(null);

    private final FireProjectileCommand fireArrowCommand     = new FireProjectileCommand(ProjectileType.ARROW, false);
    private final FireProjectileCommand fireBulletCommand    = new FireProjectileCommand(ProjectileType.BULLET, false);
    private final FireProjectileCommand fireMagicCommand     = new FireProjectileCommand(ProjectileType.MAGIC_PARTICLE, false);
    private final FireProjectileCommand fireShockwaveCommand = new FireProjectileCommand(ProjectileType.SHOCKWAVE, false);
    private final FireProjectileCommand fireCustomCommand    = new FireProjectileCommand(ProjectileType.BULLET, true);

    private final List<Command> activeCommands = new ArrayList<>();

    // input polling

    public List<Command> handleInput(float delta) {
        activeCommands.clear();
        if (Gdx.input == null) return activeCommands;

        GameSettings settings = GameSettings.getInstance();
        int keyLeft     = settings.getKeyLeft();
        int keyRight    = settings.getKeyRight();
        int keyJump     = settings.getKeyJump();
        int keyFastFall = settings.getKeyFastFall();
        int keyDash     = settings.getKeyDash();
        int keyRoll     = settings.getKeyRoll();
        int keyAttack   = settings.getKeyAttack();

        // horizontal movement
        int inputX = 0;
        if (Gdx.input.isKeyPressed(keyLeft)  || Gdx.input.isKeyPressed(Input.Keys.LEFT))  inputX -= 1;
        if (Gdx.input.isKeyPressed(keyRight) || Gdx.input.isKeyPressed(Input.Keys.RIGHT)) inputX += 1;
        moveCommand.set(inputX);
        activeCommands.add(moveCommand);

        // jump & hold
        boolean jumpJustPressed = Gdx.input.isKeyJustPressed(keyJump)
            || Gdx.input.isKeyJustPressed(Input.Keys.W)
            || Gdx.input.isKeyJustPressed(Input.Keys.UP);
        if (jumpJustPressed) {
            activeCommands.add(jumpCommand);
        }

        boolean jumpHeld = Gdx.input.isKeyPressed(keyJump)
            || Gdx.input.isKeyPressed(Input.Keys.W)
            || Gdx.input.isKeyPressed(Input.Keys.UP);
        activeCommands.add(jumpHeld ? jumpHoldOn : jumpHoldOff);

        // down / fast fall
        boolean downHeld = Gdx.input.isKeyPressed(keyFastFall) || Gdx.input.isKeyPressed(Input.Keys.DOWN);
        activeCommands.add(downHeld ? fastFallOn : fastFallOff);

        // drop-through one-way platform: Ctrl + Down held simultaneously
        boolean ctrlHeld = Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
            || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT)
            || Gdx.input.isKeyPressed(keyRoll);
        if (ctrlHeld && downHeld) {
            activeCommands.add(dropThroughCommand);
        } else if (Gdx.input.isKeyJustPressed(keyRoll)) {
            activeCommands.add(rollCommand);
        }

        // dash
        if (Gdx.input.isKeyJustPressed(keyDash)) {
            activeCommands.add(dashCommand);
        }

        // weapon attack (keyboard-only)
        if (Gdx.input.isKeyJustPressed(keyAttack)) {
            activeCommands.add(attackCommand);
        }
        activeCommands.add(Gdx.input.isKeyPressed(keyAttack) ? attackHoldOn : attackHoldOff);

        // debug hotkeys (only active when dev mode has been unlocked)
        if (DevConfig.isDevUnlocked()) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1)) {
                activeCommands.add(fireArrowCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_2)) {
                activeCommands.add(fireBulletCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_3)) {
                activeCommands.add(fireMagicCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_4)) {
                activeCommands.add(fireShockwaveCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_5)) {
                activeCommands.add(fireCustomCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_6)) {
                activeCommands.add(equipBowCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_7)) {
                activeCommands.add(equipDualBladesCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_8)) {
                activeCommands.add(equipWarAxeCommand);
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0)) {
                activeCommands.add(unequipWeaponCommand);
            }
        }

        return activeCommands;
    }

    public boolean isInteractJustPressed() {
        return Gdx.input != null && Gdx.input.isKeyJustPressed(GameSettings.getInstance().getKeyInteract());
    }

    // key rebind getters & setters (delegated to GameSettings)

    public int getKeyLeft() { return GameSettings.getInstance().getKeyLeft(); }
    public void setKeyLeft(int keyLeft) { GameSettings.getInstance().setKeyLeft(keyLeft); }

    public int getKeyRight() { return GameSettings.getInstance().getKeyRight(); }
    public void setKeyRight(int keyRight) { GameSettings.getInstance().setKeyRight(keyRight); }

    public int getKeyJump() { return GameSettings.getInstance().getKeyJump(); }
    public void setKeyJump(int keyJump) { GameSettings.getInstance().setKeyJump(keyJump); }

    public int getKeyFastFall() { return GameSettings.getInstance().getKeyFastFall(); }
    public void setKeyFastFall(int keyFastFall) { GameSettings.getInstance().setKeyFastFall(keyFastFall); }

    public int getKeyDash() { return GameSettings.getInstance().getKeyDash(); }
    public void setKeyDash(int keyDash) { GameSettings.getInstance().setKeyDash(keyDash); }

    public int getKeyRoll() { return GameSettings.getInstance().getKeyRoll(); }
    public void setKeyRoll(int keyRoll) { GameSettings.getInstance().setKeyRoll(keyRoll); }

    public int getKeyAttack() { return GameSettings.getInstance().getKeyAttack(); }
    public void setKeyAttack(int keyAttack) { GameSettings.getInstance().setKeyAttack(keyAttack); }

    public int getKeyInteract() { return GameSettings.getInstance().getKeyInteract(); }
    public void setKeyInteract(int keyInteract) { GameSettings.getInstance().setKeyInteract(keyInteract); }
}
