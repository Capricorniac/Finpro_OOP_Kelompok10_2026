package com.shatteringrealm.game.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shatteringrealm.game.network.PlayerProgressDTO;
import com.shatteringrealm.game.network.ProgressApiClient;
import com.shatteringrealm.game.systems.DevConfig;
import com.shatteringrealm.game.systems.GameSettings;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class SaveManager {
    private static final String PREFS_NAME = "shattering_realm_save";
    private static final Pattern LEGACY_UUID_PATTERN = Pattern.compile(
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
    );

    private final Preferences prefs;
    private final ProgressApiClient apiClient;
    private volatile boolean syncInFlight = false;
    private PlayerProgressDTO cachedProgress;

    public SaveManager(ProgressApiClient apiClient) {
        this(Gdx.app.getPreferences(PREFS_NAME), apiClient);
    }

    public SaveManager(Preferences prefs, ProgressApiClient apiClient) {
        this.prefs = prefs;
        this.apiClient = apiClient;
        if (hasNamedProfile()) {
            String storedId = prefs.getString("playerId", "").trim();
            GameSettings.getInstance().setPlayerUsername(storedId);
        }
        this.cachedProgress = getLocalProgress();
    }

    public static boolean isLegacyUuid(String id) {
        return id != null && LEGACY_UUID_PATTERN.matcher(id.trim()).matches();
    }

    public boolean hasNamedProfile() {
        if (prefs == null) return false;
        String id = prefs.getString("playerId", null);
        return id != null && !id.isBlank() && !isLegacyUuid(id);
    }

    public void startNewRun() {
        // Keep stored player profile, best score, and unlocked level intact across runs.
        cachedProgress = getLocalProgress();
    }

    public boolean hasSelectedWeapon() {
        if (prefs == null) return false;
        String weapon = prefs.getString("selectedWeapon", null);
        return weapon != null && !weapon.isBlank();
    }

    public PlayerProgressDTO getLocalProgress() {
        if (prefs == null) {
            return new PlayerProgressDTO("", null, 0, 1, 1);
        }
        String playerId = prefs.getString("playerId", "");
        String weapon = prefs.getString("selectedWeapon", null);
        int score = prefs.getInteger("score", 0);
        int level = prefs.getInteger("level", 1);
        int stage = prefs.getInteger("stage", 1);
        return new PlayerProgressDTO(playerId, weapon, score, level, stage);
    }

    public PlayerProgressDTO getCachedProgress() {
        return cachedProgress != null ? cachedProgress : getLocalProgress();
    }

    public void selectProfile(String username, Consumer<PlayerProgressDTO> onReady) {
        String trimmed = (username != null) ? username.trim() : "";
        if (trimmed.isEmpty()) {
            if (onReady != null) {
                onReady.accept(getLocalProgress());
            }
            return;
        }

        if (prefs != null) {
            String currentId = prefs.getString("playerId", "");
            if (!trimmed.equals(currentId)) {
                prefs.putString("playerId", trimmed);
                prefs.remove("selectedWeapon");
                prefs.putInteger("score", 0);
                prefs.putInteger("level", 1);
                prefs.putInteger("stage", 1);
                prefs.putBoolean("isSynced", true);
                prefs.flush();
            }
        }

        GameSettings.getInstance().setPlayerUsername(trimmed);
        cachedProgress = getLocalProgress();
        loadAndSync(onReady);
    }

    public void saveProgress(String selectedWeapon, int score, int level, int stage) {
        saveProgress(selectedWeapon, score, level, stage, null);
    }

    public void saveProgress(String selectedWeapon, int score, int level, int stage, Runnable onComplete) {
        if (!hasNamedProfile()) {
            if (onComplete != null) onComplete.run();
            return;
        }

        PlayerProgressDTO current = getLocalProgress();
        int bestScore = Math.max(current.score, Math.max(0, score));
        int bestLevel = Math.max(current.level, Math.max(1, level));
        int bestStage = Math.max(current.stage, Math.max(1, stage));
        String activeWeapon = (selectedWeapon != null && !selectedWeapon.isBlank())
            ? selectedWeapon
            : current.selectedWeapon;

        if (activeWeapon != null && !activeWeapon.isBlank()) {
            prefs.putString("selectedWeapon", activeWeapon);
        } else {
            prefs.remove("selectedWeapon");
        }

        prefs.putInteger("score", bestScore);
        prefs.putInteger("level", bestLevel);
        prefs.putInteger("stage", bestStage);
        prefs.putBoolean("isSynced", false);
        prefs.flush();

        PlayerProgressDTO updated = new PlayerProgressDTO(
            current.playerId, activeWeapon, bestScore, bestLevel, bestStage
        );
        cachedProgress = updated;

        if (apiClient == null) {
            if (onComplete != null) onComplete.run();
            return;
        }

        syncInFlight = true;
        apiClient.saveProgress(updated,
            saved -> {
                syncInFlight = false;
                writeMergedToPrefs(updated, saved, true);
                if (onComplete != null) onComplete.run();
            },
            err -> {
                syncInFlight = false;
                if (onComplete != null) onComplete.run();
            }
        );
    }

    public void loadAndSync(Consumer<PlayerProgressDTO> onReady) {
        PlayerProgressDTO local = getLocalProgress();
        cachedProgress = local;
        if (onReady != null) {
            onReady.accept(local);
        }

        if (!hasNamedProfile() || apiClient == null) {
            return;
        }

        if (prefs != null && !prefs.getBoolean("isSynced", true)) {
            syncInFlight = true;
            apiClient.saveProgress(local,
                saved -> {
                    syncInFlight = false;
                    PlayerProgressDTO merged = writeMergedToPrefs(local, saved, true);
                    if (onReady != null) {
                        onReady.accept(merged);
                    }
                },
                err -> {
                    syncInFlight = false;
                    if (onReady != null) {
                        onReady.accept(local);
                    }
                }
            );
            return;
        }

        syncInFlight = true;
        apiClient.loadProgress(local.playerId,
            remote -> {
                syncInFlight = false;
                PlayerProgressDTO merged = writeMergedToPrefs(local, remote, true);
                if (onReady != null) {
                    onReady.accept(merged);
                }
            },
            () -> {
                syncInFlight = false;
                cachedProgress = local;
                if (onReady != null) {
                    onReady.accept(local);
                }
            },
            err -> {
                syncInFlight = false;
                if (onReady != null) {
                    onReady.accept(local);
                }
            }
        );
    }

    public void checkServerConnectivity(Runnable onDone) {
        if (hasNamedProfile()) {
            loadAndSync(progress -> {
                if (onDone != null) {
                    onDone.run();
                }
            });
            return;
        }
        if (apiClient == null) {
            if (onDone != null) onDone.run();
            return;
        }
        apiClient.loadLeaderboard(
            list -> {
                if (onDone != null) onDone.run();
            },
            err -> {
                if (onDone != null) onDone.run();
            }
        );
    }

    private PlayerProgressDTO writeMergedToPrefs(PlayerProgressDTO local, PlayerProgressDTO remote, boolean synced) {
        if (remote == null) return local;
        int mergedScore = Math.max(local.score, remote.score);
        int mergedLevel = Math.max(local.level, remote.level);
        int mergedStage = Math.max(local.stage, remote.stage);
        String activeWeapon = (remote.selectedWeapon != null && !remote.selectedWeapon.isBlank())
            ? remote.selectedWeapon
            : local.selectedWeapon;

        if (prefs != null) {
            if (activeWeapon != null && !activeWeapon.isBlank()) {
                prefs.putString("selectedWeapon", activeWeapon);
            } else {
                prefs.remove("selectedWeapon");
            }
            prefs.putInteger("score", mergedScore);
            prefs.putInteger("level", mergedLevel);
            prefs.putInteger("stage", mergedStage);
            prefs.putBoolean("isSynced", synced);
            prefs.flush();
        }

        PlayerProgressDTO merged = new PlayerProgressDTO(
            local.playerId, activeWeapon, mergedScore, mergedLevel, mergedStage
        );
        cachedProgress = merged;
        return merged;
    }

    public boolean isHardDifficultyUnlocked() {
        if (DevConfig.isDevUnlocked()) {
            return true;
        }
        PlayerProgressDTO p = getLocalProgress();
        return p.level >= 2 || p.stage >= 2;
    }

    public ProgressApiClient.ConnectionStatus getConnectionStatus() {
        return (apiClient != null) ? apiClient.getConnectionStatus() : ProgressApiClient.ConnectionStatus.OFFLINE;
    }

    public boolean isSyncInFlight() {
        return syncInFlight;
    }

    public boolean isLocallyUnsynced() {
        return prefs != null && !prefs.getBoolean("isSynced", true);
    }

    public String getStatusNotice() {
        if (syncInFlight) {
            return "Syncing with server...";
        }
        ProgressApiClient.ConnectionStatus status = getConnectionStatus();
        if (status == ProgressApiClient.ConnectionStatus.ONLINE) {
            return isLocallyUnsynced()
                ? "Server Online — Pending Local Sync"
                : "Server Online — Progress Synced";
        }
        if (status == ProgressApiClient.ConnectionStatus.OFFLINE) {
            return isLocallyUnsynced()
                ? "Server Offline — Saved Locally (Pending Sync)"
                : "Server Offline — Local Mode";
        }
        return "Connecting to server...";
    }
}
