package com.shatteringrealm.game.managers;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shatteringrealm.game.network.PlayerProgressDTO;
import com.shatteringrealm.game.network.ProgressApiClient;
import java.util.UUID;
import java.util.function.Consumer;

public class SaveManager {
    private static final String PREFS_NAME = "shattering_realm_save";
    private final Preferences prefs;
    private final ProgressApiClient apiClient;

    public SaveManager(ProgressApiClient apiClient) {
        this.prefs = Gdx.app.getPreferences(PREFS_NAME);
        this.apiClient = apiClient;
        initPlayerId();
    }

    private void initPlayerId() {
        if (!prefs.contains("playerId")) {
            prefs.putString("playerId", UUID.randomUUID().toString());
            prefs.flush();
        }
    }

    public void startNewRun() {
        prefs.putString("playerId", UUID.randomUUID().toString());
        prefs.remove("selectedWeapon");
        prefs.putInteger("score", 0);
        prefs.putInteger("level", 1);
        prefs.putInteger("stage", 1);
        prefs.putBoolean("isSynced", true);
        prefs.flush();
    }

    public boolean hasSelectedWeapon() {
        String weapon = prefs.getString("selectedWeapon", null);
        return weapon != null && !weapon.isBlank();
    }

    public PlayerProgressDTO getLocalProgress() {
        String playerId = prefs.getString("playerId");
        String weapon = prefs.getString("selectedWeapon", null);
        int score = prefs.getInteger("score", 0);
        int level = prefs.getInteger("level", 1);
        int stage = prefs.getInteger("stage", 1);
        return new PlayerProgressDTO(playerId, weapon, score, level, stage);
    }

    public void saveProgress(String selectedWeapon, int score, int level, int stage) {
        PlayerProgressDTO current = getLocalProgress();

        int bestScore = Math.max(current.score, score);
        int bestLevel = Math.max(current.level, level);
        int bestStage = Math.max(current.stage, stage);

        if (selectedWeapon != null && !selectedWeapon.isBlank()) {
            prefs.putString("selectedWeapon", selectedWeapon);
        } else {
            prefs.remove("selectedWeapon");
        }

        prefs.putInteger("score", bestScore);
        prefs.putInteger("level", bestLevel);
        prefs.putInteger("stage", bestStage);
        prefs.putBoolean("isSynced", false);
        prefs.flush();

        PlayerProgressDTO updated = new PlayerProgressDTO(
            current.playerId, selectedWeapon, bestScore, bestLevel, bestStage
        );

        apiClient.saveProgress(updated, () -> {
            prefs.putBoolean("isSynced", true);
            prefs.flush();
        });
    }

    public void loadAndSync(Consumer<PlayerProgressDTO> onReady) {
        PlayerProgressDTO local = getLocalProgress();
        onReady.accept(local);

        if (!prefs.getBoolean("isSynced", true)) {
            apiClient.saveProgress(local, () -> {
                prefs.putBoolean("isSynced", true);
                prefs.flush();
            });
            return;
        }

        apiClient.loadProgress(local.playerId, remote -> {
            int mergedScore = Math.max(local.score, remote.score);
            int mergedLevel = Math.max(local.level, remote.level);
            int mergedStage = Math.max(local.stage, remote.stage);
            String activeWeapon = (remote.selectedWeapon != null && !remote.selectedWeapon.isBlank())
                ? remote.selectedWeapon
                : local.selectedWeapon;

            if (activeWeapon != null && !activeWeapon.isBlank()) {
                prefs.putString("selectedWeapon", activeWeapon);
            } else {
                prefs.remove("selectedWeapon");
            }

            prefs.putInteger("score", mergedScore);
            prefs.putInteger("level", mergedLevel);
            prefs.putInteger("stage", mergedStage);
            prefs.putBoolean("isSynced", true);
            prefs.flush();

            onReady.accept(new PlayerProgressDTO(
                local.playerId, activeWeapon, mergedScore, mergedLevel, mergedStage
            ));
        });
    }
}
