package com.shatteringrealm.shatteringrealmbe.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "Player_Progress")
public class PlayerProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "player_id", unique = true, nullable = false)
    private String playerId;

    @Column(name = "selected_weapon")
    private String selectedWeapon;

    @Column(nullable = false)
    private Integer score = 0;

    @Column(nullable = false)
    private Integer level = 1;

    @Column(nullable = false)
    private Integer stage = 1;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public PlayerProgress() {}

    public PlayerProgress(String playerId, String selectedWeapon, int score, int level, int stage) {
        this.playerId = playerId;
        this.selectedWeapon = selectedWeapon;
        this.score = score;
        this.level = level;
        this.stage = stage;
    }

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.score == null) this.score = 0;
        if (this.level == null) this.level = 1;
        if (this.stage == null) this.stage = 1;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPlayerId() { return playerId; }
    public void setPlayerId(String playerId) { this.playerId = playerId; }

    public String getSelectedWeapon() { return selectedWeapon; }
    public void setSelectedWeapon(String selectedWeapon) { this.selectedWeapon = selectedWeapon; }

    public Integer getScore() { return score != null ? score : 0; }
    public void setScore(Integer score) { this.score = score != null ? score : 0; }

    public Integer getLevel() { return level != null ? level : 1; }
    public void setLevel(Integer level) { this.level = level != null ? level : 1; }

    public Integer getStage() { return stage != null ? stage : 1; }
    public void setStage(Integer stage) { this.stage = stage != null ? stage : 1; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
