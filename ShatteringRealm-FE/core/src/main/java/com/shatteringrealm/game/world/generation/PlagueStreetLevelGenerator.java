package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.bosses.PlagueDoctorBoss;
import com.shatteringrealm.game.entities.bosses.PlagueDoctorSpec;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.world.GameWorld.Platform;
import com.shatteringrealm.game.world.levels.PlagueStreetWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Seeded modular procedural level generator for Plague Street (Level 2).
 * Builds a safe intro alley, shuffled 480-unit Plague Quarter street modules,
 * a pre-boss apothecary vestibule, and the Cathedral Square arena for The Doctor.
 */
public final class PlagueStreetLevelGenerator {

    private static final float FLOOR_Y = PlagueStreetWorld.FLOOR_Y;

    public static class GeneratedLayout {
        public final long seed;
        public final float worldWidth;
        public final float bossArenaMinX;
        public final float bossArenaMaxX;
        public final float bossCamX;
        public final float bossCamY;
        public final float bossZoom;
        public final List<String> chosenModules;

        public GeneratedLayout(long seed, float worldWidth, float bossArenaMinX, float bossArenaMaxX,
                               float bossCamX, float bossCamY, float bossZoom, List<String> chosenModules) {
            this.seed = seed;
            this.worldWidth = worldWidth;
            this.bossArenaMinX = bossArenaMinX;
            this.bossArenaMaxX = bossArenaMaxX;
            this.bossCamX = bossCamX;
            this.bossCamY = bossCamY;
            this.bossZoom = bossZoom;
            this.chosenModules = Collections.unmodifiableList(chosenModules);
        }
    }

    private PlagueStreetLevelGenerator() {}

    public static GeneratedLayout generate(PlagueStreetWorld world, Difficulty difficulty, long seed) {
        Difficulty effDiff = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        Random rng = new Random(seed);
        List<String> chosenModules = new ArrayList<>();

        // 1. Safe cobblestone street entry (x = 0 .. 180)
        float cursorX = 180f;

        // 2. Shuffled Plague Quarter street modules (4 on Easy/Normal, 5 on Hard)
        List<PlagueStreetModule> pool = PlagueStreetModuleLibrary.getModules();
        Collections.shuffle(pool, rng);
        int moduleCount = (effDiff == Difficulty.HARD) ? 5 : 4;
        for (int i = 0; i < moduleCount; i++) {
            PlagueStreetModule mod = pool.get(i);
            mod.build(world, cursorX, effDiff, rng);
            chosenModules.add(mod.getName());
            cursorX += mod.getWidth();
        }

        // 3. Pre-boss Cathedral Gate staging (width = 180)
        world.addPlatform(new Platform(cursorX + 35f, 64f, 105f, 10f, true));
        world.addProp(new DestructibleProp(PlagueStreetModuleLibrary.tonicChestSpec(), cursorX + 100f, FLOOR_Y));
        cursorX += 180f;

        // 4. Cathedral Square Boss Arena (width = 640, zoom = 1.28)
        float bossArenaMinX = cursorX;
        float bossArenaWidth = 640f;
        float bossArenaMaxX = bossArenaMinX + bossArenaWidth;
        float bossCamX = (bossArenaMinX + bossArenaMaxX) * 0.5f;
        float bossCamY = 185f;
        float bossZoom = 1.28f;
        float worldWidth = bossArenaMaxX + 40f;

        // Continuous cobblestone floor + Cathedral Square right boundary
        world.addPlatform(new Platform(0f, 0f, worldWidth, FLOOR_Y, false));
        world.addPlatform(new Platform(bossArenaMaxX, FLOOR_Y, 24f, 340f, false));

        // Arena elevated balconies (matching boss FLOAT_LEFT / FLOAT_RIGHT anchors)
        world.addPlatform(new Platform(bossArenaMinX + 55f, 64f, 105f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 480f, 64f, 105f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 245f, 106f, 150f, 10f, true));

        PlagueDoctorSpec doctorSpec = PlagueDoctorSpec.theDoctor(
            effDiff, EntitySprite.ofStrip("textures/bosses/plague_doctor.png", 2)
        ).withMinionSprites(
            EntitySprite.ofStrip("textures/bosses/doctor_shadow.png", 2),
            EntitySprite.ofStrip("textures/bosses/infected_dragon.png", 4),
            EntitySprite.ofStrip("textures/enemies/infected_villager.png", 4)
        );
        world.setBoss(new PlagueDoctorBoss(doctorSpec, FLOOR_Y, bossArenaMinX, bossArenaMaxX));

        return new GeneratedLayout(
            seed, worldWidth, bossArenaMinX, bossArenaMaxX,
            bossCamX, bossCamY, bossZoom, chosenModules
        );
    }
}
