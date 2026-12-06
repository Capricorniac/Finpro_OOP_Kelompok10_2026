package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.world.levels.GrotesqueHeartWorld;
import java.util.Random;

/**
 * Modular room chunk used by {@link GrotesqueHeartLevelGenerator} to assemble
 * randomized, seam-safe Grotesque Mire corridor sectors.
 */
public interface GrotesqueHeartModule {
    String getName();
    float getWidth();
    void build(GrotesqueHeartWorld world, float originX, Difficulty difficulty, Random rng);
}
