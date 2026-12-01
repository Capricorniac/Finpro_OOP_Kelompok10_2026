package com.shatteringrealm.game;

import com.badlogic.gdx.Game;
import com.shatteringrealm.game.ui.screens.GameScreen;

// main file

public class ShatteringRealmGame extends Game {

    @Override
    public void create() {
        // menu & screens
        setScreen(new GameScreen(this));
    }

    @Override
    public void dispose() {
        super.dispose();
    }
}
