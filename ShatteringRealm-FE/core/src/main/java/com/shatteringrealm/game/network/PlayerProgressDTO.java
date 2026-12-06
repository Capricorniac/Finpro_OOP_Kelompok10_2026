package com.shatteringrealm.game.network;

public class PlayerProgressDTO {
    public String playerId;
    public String selectedWeapon;
    public int score;
    public int level;
    public int stage;

    public PlayerProgressDTO() {}

    public PlayerProgressDTO(String playerId, String selectedWeapon, int score, int level, int stage) {
        this.playerId = playerId;
        this.selectedWeapon = selectedWeapon;
        this.score = score;
        this.level = level;
        this.stage = stage;
    }
}
