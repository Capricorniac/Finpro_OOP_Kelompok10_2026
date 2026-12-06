package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.bosses.HeartBoss;
import com.shatteringrealm.game.entities.bosses.HeartBossSpec;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.world.GameWorld.Platform;
import com.shatteringrealm.game.world.levels.GrotesqueHeartWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Seeded modular procedural level generator for Grotesque Heart (Level 4).
 * Builds a safe corridor entry, shuffled 480-unit Grotesque Mire modules,
 * a pre-boss marrow vestibule, and the Viscera Sanctum arena for The Heart.
 */
public final class GrotesqueHeartLevelGenerator {

    private static final float FLOOR_Y = GrotesqueHeartWorld.FLOOR_Y;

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

    private GrotesqueHeartLevelGenerator() {}

    public static GeneratedLayout generate(GrotesqueHeartWorld world, Difficulty difficulty, long seed) {
        Difficulty effDiff = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        Random rng = new Random(seed);
        List<String> chosenModules = new ArrayList<>();

        // 1. Safe Mire entry stretch (x = 0 .. 180)
        float cursorX = 180f;

        // 2. Shuffled Grotesque Mire modules (4 on Easy/Normal, 5 on Hard)
        List<GrotesqueHeartModule> pool = GrotesqueHeartModuleLibrary.getModules();
        Collections.shuffle(pool, rng);
        int moduleCount = (effDiff == Difficulty.HARD) ? 5 : 4;
        for (int i = 0; i < moduleCount; i++) {
            GrotesqueHeartModule mod = pool.get(i);
            mod.build(world, cursorX, effDiff, rng);
            chosenModules.add(mod.getName());
            cursorX += mod.getWidth();
        }

        // 3. Pre-boss Sanctum Vestibule (width = 180)
        world.addPlatform(new Platform(cursorX + 35f, 76f, 105f, 10f, true));
        world.addProp(new DestructibleProp(GrotesqueHeartModuleLibrary.marrowSacSpec(), cursorX + 100f, FLOOR_Y));
        cursorX += 180f;

        // 4. Viscera Sanctum Boss Arena (width = 660, zoom = 1.32)
        float bossArenaMinX = cursorX;
        float bossArenaWidth = 660f;
        float bossArenaMaxX = bossArenaMinX + bossArenaWidth;
        float bossCamX = (bossArenaMinX + bossArenaMaxX) * 0.5f;
        float bossCamY = 195f;
        float bossZoom = 1.32f;
        float worldWidth = bossArenaMaxX + 40f;

        // Continuous flesh floor + right chamber boundary wall
        world.addPlatform(new Platform(0f, 0f, worldWidth, FLOOR_Y, false));
        world.addPlatform(new Platform(bossArenaMaxX, FLOOR_Y, 24f, 380f, false));

        // Two tiers of rib platforms + mobility pads around center Heart
        world.addPlatform(new Platform(bossArenaMinX + 60f, 66f, 110f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 490f, 66f, 110f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 265f, 74f, 130f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 145f, 122f, 110f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 405f, 122f, 110f, 10f, true));

        world.addJumpPad(new com.shatteringrealm.game.entities.hazards.JumpPad(
            bossArenaMinX + 36f, FLOOR_Y, 24f, 8f, 430f,
            EntitySprite.ofStrip("textures/props/flesh_spring.png", 3)));
        world.addJumpPad(new com.shatteringrealm.game.entities.hazards.JumpPad(
            bossArenaMinX + 598f, FLOOR_Y, 24f, 8f, 430f,
            EntitySprite.ofStrip("textures/props/flesh_spring.png", 3)));

        HeartBossSpec heartSpec = HeartBossSpec.theHeart(
            effDiff, EntitySprite.ofStrip("textures/bosses/the_heart.png", 4)
        ).withMinionSprites(
            EntitySprite.ofStrip("textures/hazards/fleshy_chunk.png", 3),
            EntitySprite.ofStrip("textures/enemies/flesh_crawler.png", 4)
        );
        world.setBoss(new HeartBoss(heartSpec, FLOOR_Y, bossArenaMinX, bossArenaMaxX));

        return new GeneratedLayout(
            seed, worldWidth, bossArenaMinX, bossArenaMaxX,
            bossCamX, bossCamY, bossZoom, chosenModules
        );
    }
}
