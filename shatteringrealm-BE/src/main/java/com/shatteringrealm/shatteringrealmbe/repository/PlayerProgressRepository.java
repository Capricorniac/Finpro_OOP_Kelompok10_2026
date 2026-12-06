package com.shatteringrealm.shatteringrealmbe.repository;
import com.shatteringrealm.shatteringrealmbe.model.PlayerProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

public interface PlayerProgressRepository extends JpaRepository<PlayerProgress, Long>{
    Optional<PlayerProgress> findByPlayerId(String playerId);
    List<PlayerProgress> findTop10ByOrderByScoreDesc();
}
