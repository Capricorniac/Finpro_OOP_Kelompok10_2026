package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.world.levels.BattleshipBossWorld;
import java.util.Random;

/**
 * Modular room chunk used by {@link BattleshipLevelGenerator} to assemble
 * randomized, seam-safe Land Battleship sectors.
 */
public interface ShipModule {
    String getName();
    float getWidth();
    void build(BattleshipBossWorld world, float originX, Random rng);
}
