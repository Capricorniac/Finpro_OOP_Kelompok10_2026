package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.weapons.WeaponType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// tracks per-run summary stats displayed on the end screen
public class RunStats {
    private String playerUsername = "";
    private int enemiesKilled = 0;
    private WeaponType weaponUsed = null;
    private Difficulty difficulty = Difficulty.NORMAL;
    private final List<String> chosenBuffs = new ArrayList<>();
    private boolean victory = false;

    public String getPlayerUsername() {
        return playerUsername;
    }

    public void setPlayerUsername(String playerUsername) {
        this.playerUsername = (playerUsername != null) ? playerUsername.trim() : "";
    }

    public void incrementEnemiesKilled() {
        enemiesKilled++;
    }

    public int getEnemiesKilled() {
        return enemiesKilled;
    }

    public void setWeaponUsed(WeaponType weaponUsed) {
        this.weaponUsed = weaponUsed;
    }

    public WeaponType getWeaponUsed() {
        return weaponUsed;
    }

    public String getWeaponDisplayName() {
        if (weaponUsed == null) return "None";
        return switch (weaponUsed) {
            case BOW -> "Bow & Arrows";
            case DUAL_BLADES -> "Dual Blades";
            case WAR_AXE -> "War Axe";
        };
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void recordBuff(String buffName) {
        if (buffName == null || buffName.isBlank()) return;
        chosenBuffs.add(buffName.trim());
    }

    public List<String> getChosenBuffs() {
        return Collections.unmodifiableList(chosenBuffs);
    }

    public List<String> getGroupedBuffLines() {
        if (chosenBuffs.isEmpty()) {
            return Collections.singletonList("None");
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String buff : chosenBuffs) {
            counts.put(buff, counts.getOrDefault(buff, 0) + 1);
        }
        List<String> lines = new ArrayList<>(counts.size());
        for (Map.Entry<String, Integer> entry : counts.entrySet()) {
            if (entry.getValue() > 1) {
                lines.add(entry.getKey() + " x" + entry.getValue());
            } else {
                lines.add(entry.getKey());
            }
        }
        return lines;
    }

    public void setVictory(boolean victory) {
        this.victory = victory;
    }

    public boolean isVictory() {
        return victory;
    }

    public RunStats copy() {
        RunStats clone = new RunStats();
        clone.playerUsername = this.playerUsername;
        clone.enemiesKilled = this.enemiesKilled;
        clone.weaponUsed = this.weaponUsed;
        clone.difficulty = this.difficulty;
        clone.chosenBuffs.addAll(this.chosenBuffs);
        clone.victory = this.victory;
        return clone;
    }
}
