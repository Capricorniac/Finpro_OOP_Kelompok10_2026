package com.shatteringrealm.game;

import com.badlogic.gdx.Game;
import com.shatteringrealm.game.ui.screens.TitleScreen;

/**
 * Main entry point for Shattering Realm. Starts on the Title Screen.
 */
public class ShatteringRealmGame extends Game {

    @Override
    public void create() {
        setScreen(new TitleScreen(this));
    }

    @Override
    public void dispose() {
        if (getScreen() != null) {
            getScreen().dispose();
        }
        super.dispose();
    }
}
