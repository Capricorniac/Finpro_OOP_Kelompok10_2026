package com.shatteringrealm.shatteringrealmbe.repository;
import com.shatteringrealm.shatteringrealmbe.model.PlayerProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlayerProgressRepository extends JpaRepository<PlayerProgress, Long>{
    Optional<PlayerProgress> findByPlayerId(String playerId);
    List<PlayerProgress> findTop10ByOrderByScoreDesc();

    @Query(value = """
            INSERT INTO player_progress (player_id, selected_weapon, score, level, stage, updated_at)
            VALUES (:playerId, :selectedWeapon, :score, :level, :stage, NOW())
            ON CONFLICT (player_id) DO UPDATE SET
                selected_weapon = COALESCE(EXCLUDED.selected_weapon, player_progress.selected_weapon),
                score = GREATEST(player_progress.score, EXCLUDED.score),
                level = GREATEST(player_progress.level, EXCLUDED.level),
                stage = GREATEST(player_progress.stage, EXCLUDED.stage),
                updated_at = NOW()
            RETURNING *
            """, nativeQuery = true)
    PlayerProgress upsertProgress(
            @Param("playerId") String playerId,
            @Param("selectedWeapon") String selectedWeapon,
            @Param("score") int score,
            @Param("level") int level,
            @Param("stage") int stage
    );
}
