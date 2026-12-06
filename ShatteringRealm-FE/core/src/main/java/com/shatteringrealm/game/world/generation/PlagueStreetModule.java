package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.world.levels.PlagueStreetWorld;
import java.util.Random;

/**
 * Modular room chunk used by {@link PlagueStreetLevelGenerator} to assemble
 * randomized, seam-safe Plague Quarter street sectors.
 */
public interface PlagueStreetModule {
    String getName();
    float getWidth();
    void build(PlagueStreetWorld world, float originX, Difficulty difficulty, Random rng);
}
