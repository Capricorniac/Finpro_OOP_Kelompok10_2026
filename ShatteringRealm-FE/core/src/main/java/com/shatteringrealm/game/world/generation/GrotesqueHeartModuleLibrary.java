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
import com.shatteringrealm.game.world.levels.GrotesqueHeartWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Library of 7 handcrafted, seam-compatible Grotesque Mire modules (480 units each)
 * preserving difficulty scaling and organic flesh-and-rib platforming.
 */
public final class GrotesqueHeartModuleLibrary {

    public static final float MODULE_WIDTH = 480f;
    private static final float FLOOR_Y = GrotesqueHeartWorld.FLOOR_Y;

    private GrotesqueHeartModuleLibrary() {}

    private static float hpScale(Difficulty d) {
        if (d == Difficulty.EASY) return 0.80f;
        if (d == Difficulty.HARD) return 1.25f;
        return 1.0f;
    }

    private static int dmgOffset(Difficulty d) {
        if (d == Difficulty.EASY) return -2;
        if (d == Difficulty.HARD) return 4;
        return 0;
    }

    public static EnemySpec acidSpitterSpec(Difficulty d) {
        return EnemyType.SPREAD_SHOOTER.toSpec(EntitySprite.ofStrip("textures/enemies/acid_spitter.png", 4))
            .withName("Acid Spitter")
            .withMaxHp(Math.max(20, Math.round(58 * hpScale(d))))
            .withAttackDamage(Math.max(8, 15 + dmgOffset(d)))
            .withAttackCooldown(1.55f)
            .withBodyColor(new Color(0.62f, 0.85f, 0.24f, 1f));
    }

    public static EnemySpec cystOrbSpec(Difficulty d) {
        return EnemyType.RING_DRONE.toSpec(EntitySprite.ofStrip("textures/enemies/cyst_orb.png", 4))
            .withName("Cyst Orb")
            .withMaxHp(Math.max(20, Math.round(48 * hpScale(d))))
            .withAttackDamage(Math.max(8, 14 + dmgOffset(d)))
            .withAttackCooldown(2.05f)
            .withBodyColor(new Color(0.88f, 0.34f, 0.56f, 1f));
    }

    public static EnemySpec fleshCrawlerSpec(Difficulty d) {
        return EnemyType.MELEE_BRUISER.toSpec(EntitySprite.ofStrip("textures/enemies/flesh_crawler.png", 4))
            .withName("Flesh Crawler")
            .withMaxHp(Math.max(25, Math.round(62 * hpScale(d))))
            .withMoveSpeed(92f)
            .withAttackDamage(Math.max(8, 17 + dmgOffset(d)))
            .withBodyColor(new Color(0.78f, 0.24f, 0.34f, 1f));
    }

    public static EnemySpec bileBloaterSpec(Difficulty d) {
        return EnemyType.KAMIKAZE_RUSHER.toSpec(EntitySprite.ofStrip("textures/enemies/bile_bloater.png", 4))
            .withName("Bile Bloater")
            .withMaxHp(Math.max(15, Math.round(32 * hpScale(d))))
            .withMoveSpeed(120f)
            .withAttackDamage(Math.max(8, 17 + dmgOffset(d)))
            .withBodyColor(new Color(0.72f, 0.78f, 0.22f, 1f));
    }

    public static EnemySpec marrowBombardierSpec(Difficulty d) {
        return EnemyType.HEAVY_BOMBARDIER.toSpec(EntitySprite.ofStrip("textures/enemies/marrow_bombardier.png", 4))
            .withName("Marrow Bombardier")
            .withMaxHp(Math.max(40, Math.round(92 * hpScale(d))))
            .withAttackDamage(Math.max(10, 19 + dmgOffset(d)))
            .withAttackCooldown(2.15f)
            .withBodyColor(new Color(0.76f, 0.66f, 0.54f, 1f));
    }

    public static TimedHazardSpec bileGeyserSpec() {
        return TimedHazardSpec.jetEmitter(EntitySprite.ofStrip("textures/hazards/bile_geyser.png", 4))
            .withDamage(16)
            .withAccentColor(new Color(0.68f, 0.90f, 0.22f, 1f));
    }

    public static TimedHazardSpec tendrilBarrierSpec() {
        return TimedHazardSpec.beamBarrier(EntitySprite.ofStrip("textures/hazards/tendril_barrier.png", 4))
            .withDamage(20)
            .withAccentColor(new Color(0.88f, 0.18f, 0.28f, 1f));
    }

    public static DestructiblePropSpec pustuleSpec() {
        return DestructiblePropSpec.explosive(EntitySprite.ofStrip("textures/props/volatile_pustule.png", 3))
            .withName("Volatile Pustule")
            .withBodyColor(new Color(0.84f, 0.24f, 0.32f, 1f));
    }

    public static DestructiblePropSpec marrowSacSpec() {
        return DestructiblePropSpec.supplyDrop(EntitySprite.ofStrip("textures/props/marrow_sac.png", 3))
            .withName("Marrow Sac")
            .withHealAmount(40)
            .withBodyColor(new Color(0.82f, 0.68f, 0.54f, 1f));
    }

    public static JumpPad fleshSpring(float x) {
        return new JumpPad(x, FLOOR_Y, 26f, 8f, 470f, EntitySprite.ofStrip("textures/props/flesh_spring.png", 3));
    }

    public static List<GrotesqueHeartModule> getModules() {
        List<GrotesqueHeartModule> list = new ArrayList<>();

        // 1. Acidic Ribcage
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Acidic Ribcage"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 65f, 64f, 115f, 10f, true));
                w.addPlatform(new Platform(x + 225f, 108f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 355f, 64f, 105f, 10f, true));

                w.addProp(new DestructibleProp(pustuleSpec(), x + 235f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(acidSpitterSpec(d), x + 115f, 74f, x + 65f, x + 180f));
                w.addEnemy(EnemyFactory.createEnemy(fleshCrawlerSpec(d), x + 250f, FLOOR_Y, x + 80f, x + 410f));
                if (rng.nextBoolean()) {
                    w.addEnemy(EnemyFactory.createEnemy(cystOrbSpec(d), x + 280f, 146f, x + 150f, x + 430f));
                }
            }
        });

        // 2. Tendril Gauntlet
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Tendril Gauntlet"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                TimedHazardSpec barrier = tendrilBarrierSpec();
                float phase = rng.nextBoolean() ? 0.2f : 1.0f;
                w.addHazard(new TimedHazard(barrier, x + 145f, FLOOR_Y, phase));
                w.addHazard(new TimedHazard(barrier, x + 345f, FLOOR_Y, phase + 1.3f));

                w.addPlatform(new Platform(x + 70f, 74f, 120f, 10f, true));
                w.addPlatform(new Platform(x + 215f, 116f, 120f, 10f, true));
                w.addPlatform(new Platform(x + 305f, 74f, 120f, 10f, true));

                w.addProp(new DestructibleProp(pustuleSpec(), x + 205f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(bileBloaterSpec(d), x + 245f, FLOOR_Y, x + 165f, x + 335f));
                w.addEnemy(EnemyFactory.createEnemy(acidSpitterSpec(d), x + 355f, 84f, x + 305f, x + 425f));
            }
        });

        // 3. Marrow Ossuary
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Marrow Ossuary"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 145f, FLOOR_Y, 28f, 34f, false));
                w.addPlatform(new Platform(x + 205f, 72f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 325f, 122f, 120f, 10f, true));
                w.addJumpPad(fleshSpring(x + 185f));

                w.addProp(new DestructibleProp(marrowSacSpec(), x + 375f, 132f));
                if (rng.nextBoolean()) {
                    w.addProp(new DestructibleProp(pustuleSpec(), x + 110f, FLOOR_Y));
                }
                w.addEnemy(EnemyFactory.createEnemy(marrowBombardierSpec(d), x + 280f, FLOOR_Y, x + 185f, x + 455f));
                w.addEnemy(EnemyFactory.createEnemy(acidSpitterSpec(d), x + 255f, 82f, x + 205f, x + 335f));
            }
        });

        // 4. Bloat Chamber
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Bloat Chamber"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                w.addHazard(new TimedHazard(bileGeyserSpec(), x + 235f, FLOOR_Y, 0.4f));

                w.addPlatform(new Platform(x + 60f, 64f, 115f, 10f, true));
                w.addPlatform(new Platform(x + 195f, 114f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 340f, 64f, 115f, 10f, true));

                w.addProp(new DestructibleProp(pustuleSpec(), x + 175f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(bileBloaterSpec(d), x + 135f, FLOOR_Y, x + 40f, x + 225f));
                w.addEnemy(EnemyFactory.createEnemy(cystOrbSpec(d), x + 255f, 152f, x + 115f, x + 405f));
                if (rng.nextBoolean()) {
                    w.addEnemy(EnemyFactory.createEnemy(bileBloaterSpec(d), x + 355f, FLOOR_Y, x + 265f, x + 455f));
                } else {
                    w.addEnemy(EnemyFactory.createEnemy(fleshCrawlerSpec(d), x + 355f, FLOOR_Y, x + 265f, x + 455f));
                }
            }
        });

        // 5. Arterial Chasm
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Arterial Chasm"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                TimedHazardSpec geyser = bileGeyserSpec();
                w.addHazard(new TimedHazard(geyser, x + 135f, FLOOR_Y, 0.0f));
                w.addHazard(new TimedHazard(geyser, x + 335f, FLOOR_Y, 1.2f));

                w.addPlatform(new Platform(x + 55f, 68f, 100f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 175f, 92f, x + 315f, 92f, 85f, 10f, 68f));
                w.addPlatform(new Platform(x + 365f, 68f, 100f, 10f, true));

                w.addProp(new DestructibleProp(pustuleSpec(), x + 245f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(cystOrbSpec(d), x + 235f, 146f, x + 85f, x + 405f));
                w.addEnemy(EnemyFactory.createEnemy(fleshCrawlerSpec(d), x + 235f, FLOOR_Y, x + 165f, x + 325f));
            }
        });

        // 6. Viscera Trench
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Viscera Trench"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                w.addPlatform(new Platform(x + 240f, FLOOR_Y, 28f, 34f, false));
                w.addPlatform(new Platform(x + 65f, 68f, 115f, 10f, true));
                w.addPlatform(new Platform(x + 305f, 68f, 120f, 10f, true));
                w.addPlatform(new Platform(x + 185f, 120f, 125f, 10f, true));
                w.addJumpPad(fleshSpring(x + 150f));

                w.addProp(new DestructibleProp(marrowSacSpec(), x + 270f, 130f));
                w.addEnemy(EnemyFactory.createEnemy(fleshCrawlerSpec(d), x + 115f, FLOOR_Y, x + 45f, x + 230f));
                w.addEnemy(EnemyFactory.createEnemy(marrowBombardierSpec(d), x + 345f, FLOOR_Y, x + 275f, x + 455f));
                w.addEnemy(EnemyFactory.createEnemy(acidSpitterSpec(d), x + 235f, 130f, x + 185f, x + 310f));
            }
        });

        // 7. Peristalsis Corridor
        list.add(new GrotesqueHeartModule() {
            @Override public String getName() { return "Peristalsis Corridor"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(GrotesqueHeartWorld w, float x, Difficulty d, Random rng) {
                w.addHazard(new TimedHazard(tendrilBarrierSpec(), x + 240f, FLOOR_Y, 0.9f));

                w.addPlatform(new Platform(x + 60f, 64f, 110f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 230f, 56f, x + 230f, 128f, 82f, 10f, 58f));
                w.addPlatform(new Platform(x + 340f, 74f, 115f, 10f, true));

                w.addProp(new DestructibleProp(pustuleSpec(), x + 300f, FLOOR_Y));
                w.addEnemy(EnemyFactory.createEnemy(acidSpitterSpec(d), x + 110f, 74f, x + 60f, x + 170f));
                w.addEnemy(EnemyFactory.createEnemy(cystOrbSpec(d), x + 260f, 162f, x + 110f, x + 410f));
                w.addEnemy(EnemyFactory.createEnemy(fleshCrawlerSpec(d), x + 365f, FLOOR_Y, x + 255f, x + 455f));
            }
        });

        return list;
    }
}
