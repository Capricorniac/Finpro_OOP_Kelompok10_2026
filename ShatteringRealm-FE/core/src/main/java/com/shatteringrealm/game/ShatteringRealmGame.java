package com.shatteringrealm.game;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.ui.screens.LoadingScreen;

// main file

public class ShatteringRealmGame extends Game {

    private AssetsManager assetsManager;
    private AudioManager audioManager;

    @Override
    public void create() {
<<<<<<< HEAD
        // Initialize Core Managers
        assetsManager = new AssetsManager();
        audioManager = new AudioManager(assetsManager);

        // Start with the LoadingScreen to asynchronously load assets
        setScreen(new LoadingScreen(this));
    }

    @Override
    public void render() {
        // Update audio transitions (cross-fade, volume smoothing)
        if (audioManager != null) {
            audioManager.update(Gdx.graphics.getDeltaTime());
        }

        // Delegate to active screen render
        super.render();
    }

    public AssetsManager getAssetsManager() {
        return assetsManager;
    }

    public AudioManager getAudioManager() {
        return audioManager;
=======
        // menu & screens
        setScreen(new GameScreen(this));
>>>>>>> 552599974a06d9223ee6c36f9edd0af14aad0ece
    }

    @Override
    public void dispose() {
        super.dispose();
        if (audioManager != null) {
            audioManager.dispose();
        }
        if (assetsManager != null) {
            assetsManager.dispose();
        }
    }
}
