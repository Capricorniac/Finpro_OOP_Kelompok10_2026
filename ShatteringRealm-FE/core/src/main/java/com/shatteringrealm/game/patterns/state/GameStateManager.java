package com.shatteringrealm.game.patterns.state;

// manages active game state transitions and execution
public class GameStateManager {
    private GameState currentState;
    private int lastWidth;
    private int lastHeight;

    public void setState(GameState nextState) {
        if (currentState != null) {
            currentState.exit();
        }
        currentState = nextState;
        if (currentState != null) {
            currentState.enter();
            if (lastWidth > 0 && lastHeight > 0) {
                currentState.resize(lastWidth, lastHeight);
            }
        }
    }

    public void execute(float dt) {
        GameState active = currentState;
        if (active == null) return;

        active.update(dt);
        // skip rendering old state if update transitioned to another state
        if (currentState == active) {
            active.render(dt);
        }
    }

    public void resize(int width, int height) {
        lastWidth = width;
        lastHeight = height;
        if (currentState != null) {
            currentState.resize(width, height);
        }
    }

    public GameState getCurrentState() {
        return currentState;
    }

    public void dispose() {
        if (currentState != null) {
            currentState.exit();
            currentState.dispose();
            currentState = null;
        }
    }
}
