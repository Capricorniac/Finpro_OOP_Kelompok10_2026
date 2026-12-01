package com.shatteringrealm.game.commands;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.shatteringrealm.game.commands.attackCommand.AttackCommand;
import com.shatteringrealm.game.commands.attackCommand.EquipWeaponCommand;
import com.shatteringrealm.game.commands.attackCommand.FireProjectileCommand;
import com.shatteringrealm.game.commands.movementCommand.*;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.weapons.WeaponType;

import java.util.ArrayList;
import java.util.List;

// input handler
public class InputHandler {

    // key bindings
    private int keyLeft     = Input.Keys.A;
    private int keyRight    = Input.Keys.D;
    private int keyJump     = Input.Keys.SPACE;
    private int keyFastFall = Input.Keys.S;
    private int keyDash     = Input.Keys.SHIFT_LEFT;
    private int keyRoll     = Input.Keys.CONTROL_LEFT;
    private int keyAttack   = Input.Keys.J;

    // pre-allocated commands
    private final MoveCommand moveCommand = new MoveCommand(0);
    private final JumpCommand jumpCommand = new JumpCommand();
    private final JumpHoldCommand jumpHoldOn  = new JumpHoldCommand(true);
    private final JumpHoldCommand jumpHoldOff = new JumpHoldCommand(false);
    private final FastFallCommand fastFallOn  = new FastFallCommand(true);
    private final FastFallCommand fastFallOff = new FastFallCommand(false);
    private final DashCommand dashCommand = new DashCommand();
    private final RollCommand rollCommand = new RollCommand();
    private final AttackCommand attackCommand = new AttackCommand();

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

        // fast fall
        boolean fastFall = Gdx.input.isKeyPressed(keyFastFall) || Gdx.input.isKeyPressed(Input.Keys.DOWN);
        activeCommands.add(fastFall ? fastFallOn : fastFallOff);

        // dash & roll
        if (Gdx.input.isKeyJustPressed(keyDash)) {
            activeCommands.add(dashCommand);
        }
        if (Gdx.input.isKeyJustPressed(keyRoll)) {
            activeCommands.add(rollCommand);
        }

        // weapon attack
        if (Gdx.input.isKeyJustPressed(keyAttack) || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            activeCommands.add(attackCommand);
        }

        // debug weapon equip hotkeys
        if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_6)) {
            activeCommands.add(equipBowCommand);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_7)) {
            activeCommands.add(equipDualBladesCommand);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_8)) {
            activeCommands.add(equipWarAxeCommand);
        } else if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0)) {
            activeCommands.add(unequipWeaponCommand);
        }

        // debug projectile hotkeys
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
        }

        return activeCommands;
    }

    // key rebind getters & setters

    public int getKeyLeft() { return keyLeft; }
    public void setKeyLeft(int keyLeft) { this.keyLeft = keyLeft; }

    public int getKeyRight() { return keyRight; }
    public void setKeyRight(int keyRight) { this.keyRight = keyRight; }

    public int getKeyJump() { return keyJump; }
    public void setKeyJump(int keyJump) { this.keyJump = keyJump; }

    public int getKeyFastFall() { return keyFastFall; }
    public void setKeyFastFall(int keyFastFall) { this.keyFastFall = keyFastFall; }

    public int getKeyDash() { return keyDash; }
    public void setKeyDash(int keyDash) { this.keyDash = keyDash; }

    public int getKeyRoll() { return keyRoll; }
    public void setKeyRoll(int keyRoll) { this.keyRoll = keyRoll; }

    public int getKeyAttack() { return keyAttack; }
    public void setKeyAttack(int keyAttack) { this.keyAttack = keyAttack; }
}
