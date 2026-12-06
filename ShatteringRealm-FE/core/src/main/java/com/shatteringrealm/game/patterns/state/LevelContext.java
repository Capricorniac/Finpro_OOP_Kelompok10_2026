package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.ui.FloatingDamageText;

// narrow gameplay host contract exposed to level states
public interface LevelContext {
    Player getPlayer();
    ProjectileManager getProjectileManager();
    FloatingDamageText getFloatingText();
    float getUiWidth();
    float getUiHeight();
    void triggerScreenShake(float duration, float intensity);
    void spawnBlast(float x, float y, float maxRadius);
    void showBanner(String speaker, String text, float duration, String sfxPopup, float sfxDuration);
    default void openUsernamePrompt() { openDifficultySelect(); }
    void openDifficultySelect();
    void openUpgradeSelect(int levelIndex);
    default void openUpgradeSelect() { openUpgradeSelect(1); }
    void transitionToNextLevel(LevelState nextLevel);
    void drawLeftText(String text, float x, float y, float scale, Color color);
    void drawCenteredText(String text, float cx, float y, float scale, Color color);
    void drawWorldText(String text, float worldX, float worldY, float scale, Color color);
}
