package com.shatteringrealm.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.ui.screens.LoadingScreen;

public class ShatteringRealmGame extends Game {

    private AssetsManager assetsManager;
    private AudioManager audioManager;

    @Override
    public void create() {
        assetsManager = new AssetsManager();
        audioManager = new AudioManager(assetsManager);
        GameSettings.getInstance().syncAudioVolume(audioManager.getMasterVolume());
        setScreen(new LoadingScreen(this));
    }

    @Override
    public void render() {
        if (audioManager != null) {
            audioManager.update(Gdx.graphics.getDeltaTime());
        }
        super.render();
    }

    public AssetsManager getAssetsManager() {
        return assetsManager;
    }

    public AudioManager getAudioManager() {
        return audioManager;
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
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
