package com.shatteringrealm.shatteringrealmbe.service;
import com.shatteringrealm.shatteringrealmbe.model.PlayerProgress;
import com.shatteringrealm.shatteringrealmbe.repository.PlayerProgressRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PlayerProgressService {
    private final PlayerProgressRepository repository;

    public PlayerProgressService(PlayerProgressRepository repository) {
        this.repository = repository;
    }

    public PlayerProgress saveOrUpdateProgress(PlayerProgress incoming) {
        String weapon = (incoming.getSelectedWeapon() != null && !incoming.getSelectedWeapon().isBlank())
                ? incoming.getSelectedWeapon()
                : null;

        return repository.upsertProgress(
                incoming.getPlayerId(),
                weapon,
                incoming.getScore(),
                incoming.getLevel(),
                incoming.getStage()
        );
    }

    public Optional<PlayerProgress> getProgressByPlayerId(String playerId) {
        return repository.findByPlayerId(playerId);
    }

    public List<PlayerProgress> getTop10Leaderboard() {
        return repository.findTop10ByOrderByScoreDesc();
    }
}
