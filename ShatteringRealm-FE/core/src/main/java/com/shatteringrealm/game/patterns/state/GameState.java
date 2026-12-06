package com.shatteringrealm.game.patterns.state;

// top-level game state contract
public interface GameState {
    void enter();
    void update(float dt);
    void render(float dt);
    void resize(int width, int height);
    void exit();
    void dispose();
}
