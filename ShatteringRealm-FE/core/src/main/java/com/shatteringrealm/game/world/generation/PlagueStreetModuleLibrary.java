package com.shatteringrealm.game.world.generation;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.enemies.EnemySpec;
import com.shatteringrealm.game.entities.enemies.EnemyType;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.DestructiblePropSpec;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.hazards.TimedHazardSpec;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.world.GameWorld.MovingPlatform;
import com.shatteringrealm.game.world.GameWorld.Platform;
import com.shatteringrealm.game.world.levels.PlagueStreetWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Library of 7 handcrafted, seam-compatible Plague Quarter modules (480 units each)
 * with safe vertical spacing and entry/exit floor transitions.
 */
public final class PlagueStreetModuleLibrary {

    public static final float MODULE_WIDTH = 480f;
    private static final float FLOOR_Y = PlagueStreetWorld.FLOOR_Y;

    private PlagueStreetModuleLibrary() {}

    public static EnemySpec villagerSpec(Difficulty difficulty) {
        float hpScale = difficulty == Difficulty.HARD ? 1.25f : (difficulty == Difficulty.EASY ? 0.85f : 1.0f);
        int dmgOffset = difficulty == Difficulty.HARD ? 3 : (difficulty == Difficulty.EASY ? -2 : 0);
        return EnemyType.MELEE_BRUISER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/infected_villager.png", 4))
            .withName("Infected Villager")
            .withMaxHp(Math.max(20, Math.round(48 * hpScale)))
            .withMoveSpeed(88f)
            .withAttackDamage(Math.max(8, 14 + dmgOffset))
            .withInflictsBleed(true)
            .withBodyColor(new Color(0.42f, 0.50f, 0.36f, 1f));
    }

    public static EnemySpec cultistSpec(Difficulty difficulty) {
        float hpScale = difficulty == Difficulty.HARD ? 1.25f : (difficulty == Difficulty.EASY ? 0.85f : 1.0f);
        int dmgOffset = difficulty == Difficulty.HARD ? 3 : (difficulty == Difficulty.EASY ? -2 : 0);
        return EnemyType.SPREAD_SHOOTER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/plague_cultist.png", 4))
            .withName("Plague Cultist")
            .withMaxHp(Math.max(24, Math.round(60 * hpScale)))
            .withAttackDamage(Math.max(8, 16 + dmgOffset))
            .withBodyColor(new Color(0.24f, 0.34f, 0.28f, 1f));
    }

    public static EnemySpec carrionSpec(Difficulty difficulty) {
        float hpScale = difficulty == Difficulty.HARD ? 1.25f : (difficulty == Difficulty.EASY ? 0.85f : 1.0f);
        int dmgOffset = difficulty == Difficulty.HARD ? 3 : (difficulty == Difficulty.EASY ? -2 : 0);
        return EnemyType.RING_DRONE.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/carrion_wisp.png", 4))
            .withName("Carrion Miasma")
            .withMaxHp(Math.max(20, Math.round(50 * hpScale)))
            .withAttackDamage(Math.max(8, 14 + dmgOffset))
            .withBodyColor(new Color(0.55f, 0.78f, 0.30f, 1f));
    }

    public static EnemySpec bruteSpec(Difficulty difficulty) {
        float hpScale = difficulty == Difficulty.HARD ? 1.25f : (difficulty == Difficulty.EASY ? 0.85f : 1.0f);
        int dmgOffset = difficulty == Difficulty.HARD ? 4 : (difficulty == Difficulty.EASY ? -2 : 0);
        return EnemyType.HEAVY_BOMBARDIER.toSpec()
            .withSprite(EntitySprite.ofStrip("textures/enemies/plague_brute.png", 4))
            .withName("Plague Apothecary")
            .withMaxHp(Math.max(45, Math.round(120 * hpScale)))
            .withAttackDamage(Math.max(10, 22 + dmgOffset))
            .withBodyColor(new Color(0.32f, 0.26f, 0.36f, 1f));
    }

    public static TimedHazardSpec miasmaVentSpec() {
        return TimedHazardSpec.jetEmitter(EntitySprite.ofStrip("textures/hazards/miasma_vent.png", 4))
            .withSize(26f, 68f)
            .withDamage(18)
            .withAccentColor(Color.LIME);
    }

    public static DestructiblePropSpec plagueCaskSpec() {
        return DestructiblePropSpec.explosive(EntitySprite.ofStrip("textures/props/plague_cask.png", 3))
            .withName("Alchemical Cask")
            .withBlast(76f, 60)
            .withBodyColor(new Color(0.32f, 0.56f, 0.28f, 1f));
    }

    public static DestructiblePropSpec tonicChestSpec() {
        return DestructiblePropSpec.supplyDrop(EntitySprite.ofStrip("textures/props/apothecary_chest.png", 3))
            .withName("Apothecary Chest")
            .withHealAmount(35);
    }

    private static JumpPad cobbleSpring(float x) {
        return new JumpPad(x, FLOOR_Y, 26f, 8f, 470f, EntitySprite.ofStrip("textures/props/cobble_spring.png", 3));
    }

    public static List<PlagueStreetModule> getModules() {
        List<PlagueStreetModule> list = new ArrayList<>();

        // 1. Gallows Alley
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Gallows Alley"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 65f, 64f, 115f, 10f, true));
                w.addPlatform(new Platform(x + 245f, 112f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 345f, 62f, 100f, 10f, true));

                w.addProp(new DestructibleProp(plagueCaskSpec(), x + 225f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 120f, FLOOR_Y, x + 30f, x + 250f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 285f, 122f, x + 245f, x + 370f));
                if (rng.nextBoolean()) {
                    w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 370f, FLOOR_Y, x + 250f, x + 455f));
                }
            }
        });

        // 2. Miasma Drain Crossing
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Miasma Drain Crossing"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                TimedHazardSpec vent = miasmaVentSpec();
                float phase = rng.nextBoolean() ? 0.0f : 0.8f;
                w.addHazard(new TimedHazard(vent, x + 135f, FLOOR_Y, phase));
                w.addHazard(new TimedHazard(vent, x + 325f, FLOOR_Y, phase + 1.3f));

                w.addPlatform(new Platform(x + 65f, 68f, 95f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 175f, 92f, x + 315f, 92f, 85f, 10f, 68f));
                w.addPlatform(new Platform(x + 365f, 68f, 95f, 10f, true));

                w.addProp(new DestructibleProp(plagueCaskSpec(), x + 235f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(carrionSpec(d), x + 230f, 146f, x + 90f, x + 390f));
                w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 235f, FLOOR_Y, x + 165f, x + 305f));
            }
        });

        // 3. Apothecary Courtyard
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Apothecary Courtyard"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 150f, FLOOR_Y, 28f, 32f, false));
                w.addPlatform(new Platform(x + 220f, 72f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 335f, 122f, 115f, 10f, true));
                w.addJumpPad(cobbleSpring(x + 195f));

                w.addProp(new DestructibleProp(tonicChestSpec(), x + 380f, 132f));
                if (rng.nextBoolean()) {
                    w.addProp(new DestructibleProp(plagueCaskSpec(), x + 115f, FLOOR_Y));
                }
                w.addEnemy(EnemyFactory.createEnemy(bruteSpec(d), x + 280f, FLOOR_Y, x + 190f, x + 455f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 265f, 82f, x + 220f, x + 345f));
            }
        });

        // 4. Bell Tower Rooftops
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Bell Tower Rooftops"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 55f, 66f, 110f, 10f, true));
                w.addPlatform(new Platform(x + 195f, 116f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 350f, 70f, 105f, 10f, true));
                w.addJumpPad(cobbleSpring(x + 160f));

                w.addProp(new DestructibleProp(plagueCaskSpec(), x + 255f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(carrionSpec(d), x + 150f, 152f, x + 40f, x + 275f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 245f, 126f, x + 195f, x + 325f));
                if (rng.nextBoolean()) {
                    w.addEnemy(EnemyFactory.createEnemy(carrionSpec(d), x + 365f, 144f, x + 250f, x + 465f));
                } else {
                    w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 360f, FLOOR_Y, x + 275f, x + 455f));
                }
            }
        });

        // 5. Quarantine Checkpoint
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Quarantine Checkpoint"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 245f, FLOOR_Y, 28f, 34f, false));
                TimedHazardSpec vent = miasmaVentSpec();
                w.addHazard(new TimedHazard(vent, x + 110f, FLOOR_Y, 0.2f));
                w.addHazard(new TimedHazard(vent, x + 375f, FLOOR_Y, 1.4f));

                w.addPlatform(new Platform(x + 65f, 74f, 115f, 10f, true));
                w.addPlatform(new Platform(x + 315f, 74f, 115f, 10f, true));

                w.addProp(new DestructibleProp(plagueCaskSpec(), x + 205f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 170f, FLOOR_Y, x + 135f, x + 240f));
                w.addEnemy(EnemyFactory.createEnemy(bruteSpec(d), x + 315f, FLOOR_Y, x + 278f, x + 365f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 355f, 84f, x + 315f, x + 430f));
            }
        });

        // 6. Lantern Market Gauntlet
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Lantern Market Gauntlet"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 60f, 62f, 120f, 10f, true));
                w.addPlatform(new Platform(x + 195f, 110f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 335f, 62f, 120f, 10f, true));

                w.addProp(new DestructibleProp(plagueCaskSpec(), x + 260f, FLOOR_Y));
                w.addProp(new DestructibleProp(tonicChestSpec(), x + 245f, 120f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 100f, 72f, x + 60f, x + 180f));
                w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 240f, FLOOR_Y, x + 80f, x + 410f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 375f, 72f, x + 335f, x + 455f));
            }
        });

        // 7. Blighted Sewer Bridge
        list.add(new PlagueStreetModule() {
            @Override public String getName() { return "Blighted Sewer Bridge"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(PlagueStreetWorld w, float x, Difficulty d, Random rng) {
                w.addHazard(new TimedHazard(miasmaVentSpec(), x + 235f, FLOOR_Y, 0.6f));
                w.addPlatform(new Platform(x + 55f, 66f, 105f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 235f, 58f, x + 235f, 128f, 80f, 10f, 56f));
                w.addPlatform(new Platform(x + 330f, 76f, 110f, 10f, true));

                w.addProp(new DestructibleProp(plagueCaskSpec(), x + 310f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(villagerSpec(d), x + 140f, FLOOR_Y, x + 35f, x + 225f));
                w.addEnemy(EnemyFactory.createEnemy(carrionSpec(d), x + 240f, 162f, x + 90f, x + 410f));
                w.addEnemy(EnemyFactory.createEnemy(cultistSpec(d), x + 370f, 86f, x + 330f, x + 440f));
            }
        });

        return list;
    }
}
