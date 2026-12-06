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
        String weapon = (incoming.getSelectedWeapon() == null || incoming.getSelectedWeapon().isBlank())
                ? "DEFAULT_WEAPON"
                : incoming.getSelectedWeapon();
        incoming.setSelectedWeapon(weapon);

        return repository.findByPlayerId(incoming.getPlayerId())
                .map(existing -> {
                    existing.setScore(Math.max(existing.getScore(), incoming.getScore()));
                    existing.setLevel(Math.max(existing.getLevel(), incoming.getLevel()));
                    existing.setStage(Math.max(existing.getStage(), incoming.getStage()));
                    existing.setSelectedWeapon(weapon);
                    return repository.save(existing);
                })
                .orElseGet(() -> repository.save(incoming));
    }

    public Optional<PlayerProgress> getProgressByPlayerId(String playerId) {
        return repository.findByPlayerId(playerId);
    }

    public List<PlayerProgress> getTop10Leaderboard() {
        return repository.findTop10ByOrderByScoreDesc();
    }
}
