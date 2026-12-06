package com.shatteringrealm.game.systems;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.managers.AudioManager;

/**
 * Shared Singleton holding global game settings: audio volume, brightness,
 * selected difficulty, and rebindable keyboard controls.
 */
public final class GameSettings {

    private static GameSettings instance;

    private float audioVolume = 0.8f;
    private float brightness = 1.0f;
    private Difficulty difficulty = Difficulty.NORMAL;
    private String playerUsername = "";

    // Rebindable keyboard controls
    private int keyLeft = Input.Keys.A;
    private int keyRight = Input.Keys.D;
    private int keyJump = Input.Keys.SPACE;
    private int keyFastFall = Input.Keys.S;
    private int keyDash = Input.Keys.SHIFT_LEFT;
    private int keyRoll = Input.Keys.CONTROL_LEFT;
    private int keyAttack = Input.Keys.J;
    private int keyInteract = Input.Keys.E;

    private GameSettings() {}

    public static GameSettings getInstance() {
        if (instance == null) {
            instance = new GameSettings();
        }
        return instance;
    }

    public float getAudioVolume() {
        return audioVolume;
    }

    public void syncAudioVolume(float audioVolume) {
        this.audioVolume = Math.max(0.0f, Math.min(1.0f, audioVolume));
    }

    public void setAudioVolume(float audioVolume) {
        this.audioVolume = Math.max(0.0f, Math.min(1.0f, audioVolume));
        if (Gdx.app != null) {
            AudioManager.getInstance().setMasterVolume(this.audioVolume);
        }
    }

    public float getBrightness() {
        return brightness;
    }

    public void setBrightness(float brightness) {
        this.brightness = Math.max(0.3f, Math.min(1.3f, brightness));
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
    }

    public String getPlayerUsername() {
        return playerUsername;
    }

    public void setPlayerUsername(String playerUsername) {
        this.playerUsername = (playerUsername != null) ? playerUsername.trim() : "";
    }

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

    public int getKeyInteract() { return keyInteract; }
    public void setKeyInteract(int keyInteract) { this.keyInteract = keyInteract; }

    public void resetControlsToDefault() {
        keyLeft = Input.Keys.A;
        keyRight = Input.Keys.D;
        keyJump = Input.Keys.SPACE;
        keyFastFall = Input.Keys.S;
        keyDash = Input.Keys.SHIFT_LEFT;
        keyRoll = Input.Keys.CONTROL_LEFT;
        keyAttack = Input.Keys.J;
        keyInteract = Input.Keys.E;
    }

    /**
     * Renders a full-screen brightness adjustment overlay in the active UI projection.
     */
    public void renderBrightnessOverlay(ShapeRenderer sr, float width, float height) {
        if (sr == null || Math.abs(brightness - 1.0f) < 0.01f) {
            return;
        }

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);

        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (brightness < 1.0f) {
            float alpha = (1.0f - brightness) * 0.85f;
            sr.setColor(0f, 0f, 0f, alpha);
        } else {
            float alpha = (brightness - 1.0f) * 0.45f;
            sr.setColor(1f, 1f, 1f, alpha);
        }
        sr.rect(0f, 0f, width, height);
        sr.end();

        Gdx.gl.glDisable(GL20.GL_BLEND);
    }
}
