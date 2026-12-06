package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.world.GameWorld;

// level state contract for playable worlds
public interface LevelState {
    GameWorld createWorld();
    GameWorld getWorld();

    default String getDesiredMusicTrack() { return AssetsManager.MUSIC_PHASE1; }
    default boolean handleCutsceneInput(LevelContext ctx) { return false; }
    default void onInteract(LevelContext ctx) {}
    default boolean updateCutscene(LevelContext ctx, float dt) { return false; }
    default void updateBeforeCombat(LevelContext ctx, float dt) {}
    default void updateAfterCombat(LevelContext ctx, float dt) {}
    default void resolveLevelHazards(LevelContext ctx, Rectangle playerHurtbox) {}
    default boolean isStageClear() { return false; }
    default boolean applyCameraOverride(float[] outTargetXYZ) { return false; }
    default void renderAmbiance(LevelContext ctx, ShapeRenderer sr) {}
    default void renderHudShapes(LevelContext ctx, ShapeRenderer sr) {}
    default String getRunInfoText(GameSettings settings) { return ""; }
    default void renderHudText(LevelContext ctx, String interactKey) {}
    default String getActiveSfxPopup() { return null; }
    default boolean fillCutsceneDialogue(String[] outSpeakerTextHint) { return false; }
    default float[] getBossWarpPoint() { return null; }
}
