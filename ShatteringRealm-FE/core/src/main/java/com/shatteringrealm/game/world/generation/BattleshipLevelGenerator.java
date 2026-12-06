package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.bosses.BossPart;
import com.shatteringrealm.game.entities.bosses.BossPart.AttackPattern;
import com.shatteringrealm.game.entities.bosses.BossPartSpec;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.world.GameWorld.MovingPlatform;
import com.shatteringrealm.game.world.GameWorld.Platform;
import com.shatteringrealm.game.world.levels.BattleshipBossWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Dead Cells-style modular procedural level generator for the Land Battleship.
 *
 * <p>Builds a long dark intro hallway at the ship's lowest belly, followed by
 * expanded 760-unit randomized room modules across all 3 ship sectors, ending
 * in a zoomed-out fixed Boss Arena featuring 9 varied-size turrets.</p>
 */
public final class BattleshipLevelGenerator {

    private static final float DECK_Y = BattleshipBossWorld.DECK_Y;
    private static final float DECK_TOP_Y = BattleshipBossWorld.DECK_TOP_Y;

    public static class GeneratedLayout {
        public final long seed;
        public final float worldWidth;
        public final float introHallwayEndX;
        public final float lowerBellyEndX;
        public final float upperHangarEndX;
        public final float topDeckStartX;
        public final float bossArenaMinX;
        public final float bossArenaMaxX;
        public final float bossCamX;
        public final float bossCamY;
        public final float bossZoom;
        public final List<String> chosenModules;

        public GeneratedLayout(long seed, float worldWidth, float introHallwayEndX,
                               float lowerBellyEndX, float upperHangarEndX, float topDeckStartX,
                               float bossArenaMinX, float bossArenaMaxX,
                               float bossCamX, float bossCamY, float bossZoom,
                               List<String> chosenModules) {
            this.seed = seed;
            this.worldWidth = worldWidth;
            this.introHallwayEndX = introHallwayEndX;
            this.lowerBellyEndX = lowerBellyEndX;
            this.upperHangarEndX = upperHangarEndX;
            this.topDeckStartX = topDeckStartX;
            this.bossArenaMinX = bossArenaMinX;
            this.bossArenaMaxX = bossArenaMaxX;
            this.bossCamX = bossCamX;
            this.bossCamY = bossCamY;
            this.bossZoom = bossZoom;
            this.chosenModules = Collections.unmodifiableList(chosenModules);
        }
    }

    private BattleshipLevelGenerator() {}

    public static GeneratedLayout generate(BattleshipBossWorld world, Difficulty difficulty, long seed) {
        Random rng = new Random(seed);
        List<String> chosenModules = new ArrayList<>();

        // ── 1. LONG DARK INTRO HALLWAY (x = 0 .. 1100, low ceiling y = 160) ──
        float introHallwayEndX = 1100f;
        world.addPlatform(new Platform(0f, 160f, introHallwayEndX - 20f, 68f, false));
        float cursorX = introHallwayEndX;

        // ── 2. SHUFFLED LOWER ENGINE HOLD (5 of 6 modules = 3,800 units) ─────
        List<ShipModule> lowerPool = BattleshipModuleLibrary.getLowerBellyModules();
        Collections.shuffle(lowerPool, rng);
        for (int i = 0; i < 5; i++) {
            ShipModule mod = lowerPool.get(i);
            mod.build(world, cursorX, rng);
            chosenModules.add(mod.getName());
            cursorX += mod.getWidth();
        }

        // ── 3. CARGO LIFT SHAFT ANCHOR (width = 180) ─────────────────────────
        float shaftX = cursorX;
        world.addPlatform(new Platform(0f, 228f, shaftX, 14f, false));
        world.addPlatform(new Platform(shaftX + 180f, 14f, 18f, 228f, false));
        world.addPlatform(new Platform(shaftX - 16f, 242f, 16f, 186f, false));

        // Vertical Cargo Lift + backup staggered grates
        world.addPlatform(new MovingPlatform(shaftX + 16f, 26f, shaftX + 16f, 238f, 75f, 10f, 62f));
        world.addPlatform(new Platform(shaftX + 102f, 74f, 56f, 10f, true));
        world.addPlatform(new Platform(shaftX + 102f, 134f, 56f, 10f, true));
        world.addPlatform(new Platform(shaftX + 102f, 194f, 56f, 10f, true));
        world.addPlatform(new Platform(shaftX + 14f, 248f, 162f, 10f, true));

        float lowerBellyEndX = shaftX + 180f;
        cursorX = lowerBellyEndX;

        // ── 4. SHUFFLED UPPER HANGAR (5 of 6 modules = 3,800 units) ──────────
        List<ShipModule> upperPool = BattleshipModuleLibrary.getUpperHangarModules();
        Collections.shuffle(upperPool, rng);
        for (int i = 0; i < 5; i++) {
            ShipModule mod = upperPool.get(i);
            mod.build(world, cursorX, rng);
            chosenModules.add(mod.getName());
            cursorX += mod.getWidth();
        }

        // ── 5. TOP DECK HATCH ANCHOR (width = 180) ───────────────────────────
        float hatchX = cursorX;
        world.addPlatform(new Platform(lowerBellyEndX, 228f, (hatchX + 156f) - lowerBellyEndX, 14f, false));
        world.addPlatform(new Platform(0f, DECK_Y, hatchX + 20f, 14f, false));
        world.addPlatform(new Platform(hatchX + 156f, 14f, 24f, 428f, false));

        world.addPlatform(new Platform(hatchX - 10f, 294f, 95f, 10f, true));
        world.addPlatform(new Platform(hatchX + 55f, 344f, 95f, 10f, true));
        world.addPlatform(new Platform(hatchX - 5f, 388f, 85f, 10f, true));

        // One-way hatch grate & top-deck left bow stop
        world.addPlatform(new Platform(hatchX + 20f, DECK_Y + 2f, 136f, 10f, true));
        world.addPlatform(new Platform(hatchX - 150f, DECK_TOP_Y, 20f, 48f, false));

        // Mid-boss Gatekeeper guarding the Top Deck Hatch
        world.addEnemy(EnemyFactory.createChiefEngineerGatekeeper(
            hatchX - 85f, 242f, hatchX - 210f, hatchX + 130f
        ));

        float upperHangarEndX = hatchX + 180f;
        float topDeckStartX = upperHangarEndX;
        cursorX = topDeckStartX;

        // ── 6. SHUFFLED OPEN SKY TOP DECK (4 modules, 5 on Hard) ─────────────
        List<ShipModule> deckPool = BattleshipModuleLibrary.getTopDeckModules();
        Collections.shuffle(deckPool, rng);
        int deckModuleCount = (difficulty == Difficulty.HARD) ? 5 : 4;
        for (int i = 0; i < deckModuleCount; i++) {
            ShipModule mod = deckPool.get(i);
            mod.build(world, cursorX, rng);
            chosenModules.add(mod.getName());
            cursorX += mod.getWidth();
        }

        // ── 7. PRE-BOSS STAGING DECK (width = 240) ───────────────────────────
        world.addPlatform(new Platform(cursorX + 50f, 496f, 120f, 10f, true));
        world.addBarrelOrCrate(new DestructibleProp(cursorX + 155f, DECK_TOP_Y, DestructibleProp.PropType.SUPPLY_DROP));
        cursorX += 240f;

        // ── 8. ZOOMED-OUT FIXED BOSS ARENA (zoom 1.35 -> 648 x 364.5) ────────
        float bossZoom = 1.35f;
        float bossArenaWidth = 648f;
        float bossArenaMinX = cursorX;
        float bossArenaMaxX = bossArenaMinX + bossArenaWidth;
        float bossCamX = bossArenaMinX + bossArenaWidth / 2f;
        float bossCamY = 610f;
        float worldWidth = bossArenaMaxX + 60f;

        // Continuous hull bottom floor & Top Deck floor
        world.addPlatform(new Platform(0f, 0f, worldWidth, 14f, false));
        world.addPlatform(new Platform(hatchX + 156f, DECK_Y, worldWidth - (hatchX + 156f), 14f, false));

        // Right stern bulkhead wall closing the arena
        world.addPlatform(new Platform(bossArenaMaxX, DECK_TOP_Y, 24f, 360f, false));

        // Centered Command Bridge armored pedestal (x + 284 .. x + 364, y = 442..504)
        world.addPlatform(new Platform(bossArenaMinX + 284f, DECK_TOP_Y, 80f, 62f, false));

        // Multi-tier symmetrical one-way catwalks across the 648-unit arena
        world.addPlatform(new Platform(bossArenaMinX + 145f, 498f, 95f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 408f, 498f, 95f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 12f,  554f, 96f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 122f, 554f, 115f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 411f, 554f, 115f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 540f, 554f, 96f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 205f, 610f, 80f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 363f, 610f, 80f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 116f, 666f, 100f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 432f, 666f, 100f, 10f, true));
        world.addPlatform(new Platform(bossArenaMinX + 260f, 710f, 128f, 10f, true));

        // Symmetrical Hydraulic Jump Pads on Boss Arena deck for melee access to upper turrets
        world.addJumpPad(new JumpPad(bossArenaMinX + 92f, DECK_TOP_Y, 620f));
        world.addJumpPad(new JumpPad(bossArenaMinX + 528f, DECK_TOP_Y, 620f));

        // ── 9 VARIED TURRETS (Smaller & numerous for light/rapid, bigger & fewer for heavy) ──
        // 3 Small Twin-Spread (26x18), 2 Small-Med Flak Wave (28x19), 2 Medium Spiral Ring (34x24),
        // 1 Big Heavy Artillery Mortar (48x32), 1 Huge Super-Heavy Railgun (54x32)
        Difficulty effDiff = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        float hpMult = switch (effDiff) {
            case EASY -> 1.25f;
            case HARD -> 1.85f;
            default -> 1.50f;
        };
        int bridgeHp = switch (effDiff) {
            case EASY -> 450;
            case HARD -> 720;
            default -> 560;
        };

        boolean mirrorMidWings = rng.nextBoolean();
        EntitySprite twinSprite = EntitySprite.ofStrip("textures/bosses/turret_twin.png", 6);
        EntitySprite flakSprite = EntitySprite.ofStrip("textures/bosses/turret_flak.png", 6);
        EntitySprite mortarSprite = EntitySprite.ofStrip("textures/bosses/turret_mortar.png", 6);
        EntitySprite spiralSprite = EntitySprite.ofStrip("textures/bosses/turret_spiral.png", 6);
        EntitySprite railgunSprite = EntitySprite.ofStrip("textures/bosses/turret_railgun.png", 6);

        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Bow Twin-Spread A", AttackPattern.TWIN_SPREAD, 26f, 18f, Math.round(55 * hpMult), twinSprite),
            bossArenaMinX + 28f, DECK_TOP_Y, false
        ));
        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Aft Twin-Spread B", AttackPattern.TWIN_SPREAD, 26f, 18f, Math.round(55 * hpMult), twinSprite),
            bossArenaMinX + 594f, DECK_TOP_Y, true
        ));

        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Port Flak Battery", AttackPattern.FLAK_WAVE, 28f, 19f, Math.round(65 * hpMult), flakSprite),
            bossArenaMinX + 28f, 564f, false
        ));
        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Starboard Flak Battery", AttackPattern.FLAK_WAVE, 28f, 19f, Math.round(65 * hpMult), flakSprite),
            bossArenaMinX + 592f, 564f, true
        ));

        if (mirrorMidWings) {
            addRisingTurret(world, new BossPart(
                BossPartSpec.turret("Heavy Artillery Mortar", AttackPattern.ARTILLERY_MORTAR, 48f, 32f, Math.round(140 * hpMult), mortarSprite),
                bossArenaMinX + 148f, 564f, false
            ));
            addRisingTurret(world, new BossPart(
                BossPartSpec.turret("Wing Twin-Spread C", AttackPattern.TWIN_SPREAD, 26f, 18f, Math.round(55 * hpMult), twinSprite),
                bossArenaMinX + 455f, 564f, true
            ));
        } else {
            addRisingTurret(world, new BossPart(
                BossPartSpec.turret("Wing Twin-Spread C", AttackPattern.TWIN_SPREAD, 26f, 18f, Math.round(55 * hpMult), twinSprite),
                bossArenaMinX + 165f, 564f, false
            ));
            addRisingTurret(world, new BossPart(
                BossPartSpec.turret("Heavy Artillery Mortar", AttackPattern.ARTILLERY_MORTAR, 48f, 32f, Math.round(140 * hpMult), mortarSprite),
                bossArenaMinX + 444f, 564f, true
            ));
        }

        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Port Spiral Ring", AttackPattern.SPIRAL_RING, 34f, 24f, Math.round(85 * hpMult), spiralSprite),
            bossArenaMinX + 142f, 676f, false
        ));
        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Starboard Spiral Ring", AttackPattern.SPIRAL_RING, 34f, 24f, Math.round(85 * hpMult), spiralSprite),
            bossArenaMinX + 472f, 676f, true
        ));

        addRisingTurret(world, new BossPart(
            BossPartSpec.turret("Crown Heavy Railgun", AttackPattern.RAILGUN, 54f, 32f, Math.round(155 * hpMult), railgunSprite),
            bossArenaMinX + 297f, 720f, true
        ));

        // centered core encounter
        BossPartSpec bridgeSpec = BossPartSpec.core(
            "Captain's Command Bridge", 80f, 94f, bridgeHp,
            EntitySprite.ofStrip("textures/bosses/command_bridge.png", 4)
        ).withShockwaveFloorY(DECK_TOP_Y);
        BossPart bridge = new BossPart(bridgeSpec, bossArenaMinX + 284f, 504f, true);
        world.setCommandBridge(bridge);

        return new GeneratedLayout(
            seed, worldWidth, introHallwayEndX,
            lowerBellyEndX, upperHangarEndX, topDeckStartX,
            bossArenaMinX, bossArenaMaxX, bossCamX, bossCamY, bossZoom,
            chosenModules
        );
    }

    private static void addRisingTurret(BattleshipBossWorld world, BossPart turret) {
        turret.setRiseProgress(0f);
        world.addTurret(turret);
    }
}
