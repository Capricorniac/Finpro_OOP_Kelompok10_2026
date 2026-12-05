package com.shatteringrealm.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.patterns.state.GameState;
import com.shatteringrealm.game.patterns.state.GameStateManager;
import com.shatteringrealm.game.patterns.state.ScreenState;
import com.shatteringrealm.game.systems.DevConfig;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.systems.PlayerUpgrades;
import com.shatteringrealm.game.ui.screens.GameScreen;
import com.shatteringrealm.game.ui.screens.LoadingScreen;
import com.shatteringrealm.game.weapons.WeaponType;

public class ShatteringRealmGame extends Game {

    private AssetsManager assetsManager;
    private AudioManager audioManager;
    private GameStateManager stateManager;

    @Override
    public void create() {
        assetsManager = new AssetsManager();
        audioManager = new AudioManager(assetsManager);
        GameSettings.getInstance().syncAudioVolume(audioManager.getMasterVolume());
        stateManager = new GameStateManager();

        GameScreen.LevelType devStart = DevConfig.resolveStartLevel();
        if (devStart != null) {
            assetsManager.queueCoreAssets();
            assetsManager.finishLoading();
            assetsManager.initializeCustomAssets();

            Difficulty diff = DevConfig.resolveStartDifficulty();
            GameSettings.getInstance().setDifficulty(diff);
            WeaponType weapon = (devStart == GameScreen.LevelType.TRAINING_ROOM)
                ? null
                : DevConfig.resolveStartWeapon();
            setState(new GameScreen(
                this,
                DevConfig.createLevelState(devStart, diff),
                weapon,
                new PlayerUpgrades(),
                DevConfig.shouldStartAtBoss()
            ));
        } else {
            setState(new ScreenState(new LoadingScreen(this)));
        }
    }

    @Override
    public void render() {
        if (audioManager != null) {
            audioManager.update(Gdx.graphics.getDeltaTime());
        }
        if (stateManager != null) {
            stateManager.execute(Gdx.graphics.getDeltaTime());
        }
    }

    @Override
    public void resize(int width, int height) {
        if (stateManager != null) {
            stateManager.resize(width, height);
        }
    }

    @Override
    public void setScreen(Screen screen) {
        if (screen instanceof GameState gs) {
            setState(gs);
        } else if (screen != null) {
            setState(new ScreenState(screen));
        } else {
            setState(null);
        }
    }

    public void setState(GameState state) {
        if (stateManager == null) {
            stateManager = new GameStateManager();
        }
        stateManager.setState(state);
    }

    public GameStateManager getStateManager() {
        return stateManager;
    }

    public AssetsManager getAssetsManager() {
        return assetsManager;
    }

    public AudioManager getAudioManager() {
        return audioManager;
    }

    @Override
    public void dispose() {
        if (stateManager != null) {
            stateManager.dispose();
        }
        super.dispose();
        if (audioManager != null) {
            audioManager.dispose();
        }
        if (assetsManager != null) {
            assetsManager.dispose();
        }
    }
}
