package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.Screen;

// adapter wrapping a libgdx screen as a GameState
public class ScreenState implements GameState {
    private final Screen screen;
    private boolean disposed = false;

    public ScreenState(Screen screen) {
        this.screen = screen;
    }

    @Override
    public void enter() {
        if (screen != null) {
            screen.show();
        }
    }

    @Override
    public void update(float dt) {
        // libgdx Screen handles update and render together inside render(dt)
    }

    @Override
    public void render(float dt) {
        if (screen != null && !disposed) {
            screen.render(dt);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (screen != null && !disposed) {
            screen.resize(width, height);
        }
    }

    @Override
    public void exit() {
        if (screen != null && !disposed) {
            screen.hide();
        }
    }

    @Override
    public void dispose() {
        if (screen != null && !disposed) {
            disposed = true;
            screen.dispose();
        }
    }

    public Screen getScreen() {
        return screen;
    }
}
