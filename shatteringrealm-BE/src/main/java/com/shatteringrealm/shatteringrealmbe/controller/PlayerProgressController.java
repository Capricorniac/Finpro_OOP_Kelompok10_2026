package com.shatteringrealm.shatteringrealmbe.controller;
import com.shatteringrealm.shatteringrealmbe.model.PlayerProgress;
import com.shatteringrealm.shatteringrealmbe.service.PlayerProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/progress")
public class PlayerProgressController {
    private final PlayerProgressService service;

    public PlayerProgressController(PlayerProgressService service) {
        this.service = service;
    }

    @PostMapping("/save")
    public ResponseEntity<PlayerProgress> saveProgress(@RequestBody PlayerProgress progress) {
        if (progress.getPlayerId() == null || progress.getPlayerId().isBlank()) {
            return ResponseEntity.badRequest().build();
        }
        return ResponseEntity.ok(service.saveOrUpdateProgress(progress));
    }

    @GetMapping("/{playerId}")
    public ResponseEntity<PlayerProgress> loadProgress(@PathVariable String playerId) {
        return service.getProgressByPlayerId(playerId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<List<PlayerProgress>> getLeaderboard() {
        return ResponseEntity.ok(service.getTop10Leaderboard());
    }
}
