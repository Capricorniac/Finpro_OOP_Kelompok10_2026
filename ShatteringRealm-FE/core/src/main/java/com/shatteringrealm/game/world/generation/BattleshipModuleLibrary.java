package com.shatteringrealm.game.world.generation;

import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.world.GameWorld.MovingPlatform;
import com.shatteringrealm.game.world.GameWorld.Platform;
import com.shatteringrealm.game.world.levels.BattleshipBossWorld;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Library of 18 handcrafted, seam-compatible room modules (6 per ship sector).
 * Every module is 760 world units wide with clear entry/exit seams and jumpable
 * vertical spacing (&lt;= 62 units per tier).
 */
public final class BattleshipModuleLibrary {

    public static final float MODULE_WIDTH = 760f;
    private static final float LOWER_FLOOR = 14f;
    private static final float UPPER_FLOOR = 242f;
    private static final float DECK_FLOOR = BattleshipBossWorld.DECK_TOP_Y;

    private BattleshipModuleLibrary() {}

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    //  LOWER ENGINE HOLD MODULES (y = 14 .. 228, width = 760)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static List<ShipModule> getLowerBellyModules() {
        List<ShipModule> list = new ArrayList<>();

        // 1. Steam Furnace Gauntlet
        list.add(new ShipModule() {
            @Override public String getName() { return "Steam Furnace Gauntlet"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addHazard(new TimedHazard(x + 115f, LOWER_FLOOR, 26f, 70f, TimedHazard.HazardType.JET_EMITTER, 0.0f));
                w.addHazard(new TimedHazard(x + 285f, LOWER_FLOOR, 26f, 70f, TimedHazard.HazardType.JET_EMITTER, 1.3f));
                w.addHazard(new TimedHazard(x + 465f, LOWER_FLOOR, 26f, 70f, TimedHazard.HazardType.JET_EMITTER, 2.1f));
                w.addHazard(new TimedHazard(x + 635f, LOWER_FLOOR, 26f, 70f, TimedHazard.HazardType.JET_EMITTER, 0.8f));

                w.addPlatform(new Platform(x + 70f, 74f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 225f, 128f, 145f, 10f, true));
                w.addPlatform(new Platform(x + 395f, 76f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 545f, 132f, 140f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 205f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 555f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));

                w.addEnemy(EnemyFactory.createSpreadShooter(x + 250f, 138f, x + 225f, x + 370f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 360f, LOWER_FLOOR, x + 150f, x + 455f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 155f, 165f, x + 70f, x + 275f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 580f, 142f, x + 545f, x + 685f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 590f, LOWER_FLOOR, x + 498f, x + 628f));
            }
        });

        // 2. Reactor Pit Crossing
        list.add(new ShipModule() {
            @Override public String getName() { return "Reactor Pit Crossing"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 48f, 68f, 95f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 165f, 82f, x + 315f, 82f, 85f, 10f, 70f));
                w.addPlatform(new MovingPlatform(x + 385f, 132f, x + 530f, 132f, 85f, 10f, 68f));
                w.addPlatform(new Platform(x + 595f, 78f, 115f, 10f, true));

                w.addHazard(new TimedHazard(x + 215f, LOWER_FLOOR, 28f, 72f, TimedHazard.HazardType.JET_EMITTER, 0.5f));
                w.addHazard(new TimedHazard(x + 355f, LOWER_FLOOR, 28f, 72f, TimedHazard.HazardType.JET_EMITTER, 1.9f));
                w.addHazard(new TimedHazard(x + 505f, LOWER_FLOOR, 28f, 72f, TimedHazard.HazardType.JET_EMITTER, 0.9f));

                w.addBarrelOrCrate(new DestructibleProp(x + 285f, LOWER_FLOOR, DestructibleProp.PropType.SUPPLY_DROP));
                w.addBarrelOrCrate(new DestructibleProp(x + 440f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));

                w.addEnemy(EnemyFactory.createSniper(x + 645f, 88f, x + 595f, x + 710f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 150f, LOWER_FLOOR, x + 55f, x + 205f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 425f, 175f, x + 260f, x + 560f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 610f, LOWER_FLOOR, x + 540f, x + 725f));
            }
        });

        // 3. Twin-Deck Cargo Vault (Extended branching upper/lower route)
        list.add(new ShipModule() {
            @Override public String getName() { return "Twin-Deck Cargo Vault"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 145f, 110f, 470f, 12f, false));
                w.addPlatform(new Platform(x + 52f, 66f, 80f, 10f, true));
                w.addPlatform(new Platform(x + 628f, 66f, 80f, 10f, true));
                w.addPlatform(new Platform(x + 210f, 168f, 140f, 10f, true));
                w.addPlatform(new Platform(x + 425f, 168f, 140f, 10f, true));

                // Lower vault rewards & heavy close-quarters guards
                w.addBarrelOrCrate(new DestructibleProp(x + 365f, LOWER_FLOOR, DestructibleProp.PropType.SUPPLY_DROP));
                w.addBarrelOrCrate(new DestructibleProp(x + 225f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 510f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 275f, LOWER_FLOOR, x + 155f, x + 360f));
                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 465f, LOWER_FLOOR, x + 385f, x + 605f));

                // Upper route bullet-hell
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 245f, 122f, x + 155f, x + 385f));
                w.addEnemy(EnemyFactory.createSniper(x + 490f, 122f, x + 395f, x + 605f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 365f, 178f, x + 190f, x + 560f));
            }
        });

        // 4. Piston Machinery Bay
        list.add(new ShipModule() {
            @Override public String getName() { return "Piston Machinery Bay"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 95f, LOWER_FLOOR, 38f, 38f, false));
                w.addPlatform(new Platform(x + 375f, LOWER_FLOOR, 38f, 44f, false));
                w.addPlatform(new Platform(x + 625f, LOWER_FLOOR, 38f, 38f, false));

                w.addPlatform(new MovingPlatform(x + 220f, 44f, x + 220f, 168f, 75f, 10f, 56f));
                w.addPlatform(new MovingPlatform(x + 495f, 168f, x + 495f, 44f, 75f, 10f, 56f));
                w.addPlatform(new Platform(x + 65f, 104f, 120f, 10f, true));
                w.addPlatform(new Platform(x + 325f, 122f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 595f, 104f, 115f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 170f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 445f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));

                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 285f, LOWER_FLOOR, x + 145f, x + 365f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 90f, 114f, x + 65f, x + 185f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 620f, 114f, x + 595f, x + 710f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 545f, LOWER_FLOOR, x + 425f, x + 615f));
            }
        });

        // 5. Laser Bulkhead Corridor
        list.add(new ShipModule() {
            @Override public String getName() { return "Laser Bulkhead Corridor"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addHazard(new TimedHazard(x + 135f, LOWER_FLOOR, 10f, 76f, TimedHazard.HazardType.BEAM_BARRIER, 0.0f));
                w.addHazard(new TimedHazard(x + 285f, LOWER_FLOOR, 10f, 76f, TimedHazard.HazardType.BEAM_BARRIER, 1.5f));
                w.addHazard(new TimedHazard(x + 445f, LOWER_FLOOR, 10f, 76f, TimedHazard.HazardType.BEAM_BARRIER, 0.7f));
                w.addHazard(new TimedHazard(x + 605f, LOWER_FLOOR, 10f, 76f, TimedHazard.HazardType.BEAM_BARRIER, 2.0f));

                w.addPlatform(new Platform(x + 70f, 92f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 225f, 140f, 135f, 10f, true));
                w.addPlatform(new Platform(x + 385f, 92f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 540f, 140f, 135f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 205f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 225f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 520f, LOWER_FLOOR, DestructibleProp.PropType.SUPPLY_DROP));

                w.addEnemy(EnemyFactory.createSpreadShooter(x + 255f, 150f, x + 225f, x + 360f));
                w.addEnemy(EnemyFactory.createSniper(x + 595f, 150f, x + 540f, x + 675f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 345f, LOWER_FLOOR, x + 300f, x + 435f));
            }
        });

        // 6. Boiler Room Ambush
        list.add(new ShipModule() {
            @Override public String getName() { return "Boiler Room Ambush"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 70f, 68f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 220f, 124f, 140f, 10f, true));
                w.addPlatform(new Platform(x + 395f, 68f, 135f, 10f, true));
                w.addPlatform(new Platform(x + 555f, 124f, 135f, 10f, true));
                w.addPlatform(new Platform(x + 395f, 174f, 125f, 10f, true));
                w.addJumpPad(new JumpPad(x + 345f, LOWER_FLOOR, 560f));

                w.addBarrelOrCrate(new DestructibleProp(x + 275f, LOWER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 455f, 184f, DestructibleProp.PropType.SUPPLY_DROP));

                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 215f, LOWER_FLOOR, x + 90f, x + 390f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 560f, LOWER_FLOOR, x + 430f, x + 700f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 140f, 165f, x + 65f, x + 270f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 540f, 165f, x + 430f, x + 695f));
            }
        });

        return list;
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    //  UPPER HANGAR MODULES (y = 242 .. 428, width = 760)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static List<ShipModule> getUpperHangarModules() {
        List<ShipModule> list = new ArrayList<>();

        // 1. Munitions Vault Alcove
        list.add(new ShipModule() {
            @Override public String getName() { return "Munitions Vault Alcove"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 175f, UPPER_FLOOR, 36f, 40f, false));
                w.addPlatform(new Platform(x + 550f, UPPER_FLOOR, 36f, 40f, false));

                w.addPlatform(new Platform(x + 65f, 298f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 225f, 352f, 240f, 10f, true));
                w.addPlatform(new Platform(x + 510f, 298f, 145f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 255f, 362f, DestructibleProp.PropType.SUPPLY_DROP));
                w.addBarrelOrCrate(new DestructibleProp(x + 425f, 362f, DestructibleProp.PropType.SUPPLY_DROP));
                w.addBarrelOrCrate(new DestructibleProp(x + 335f, UPPER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));

                w.addEnemy(EnemyFactory.createSniper(x + 345f, 362f, x + 235f, x + 455f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 295f, UPPER_FLOOR, x + 220f, x + 535f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 95f, 308f, x + 65f, x + 190f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 560f, 308f, x + 510f, x + 655f));
            }
        });

        // 2. Laser Security Deck
        list.add(new ShipModule() {
            @Override public String getName() { return "Laser Security Deck"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addHazard(new TimedHazard(x + 125f, UPPER_FLOOR, 10f, 68f, TimedHazard.HazardType.BEAM_BARRIER, 0.2f));
                w.addHazard(new TimedHazard(x + 305f, UPPER_FLOOR, 10f, 88f, TimedHazard.HazardType.BEAM_BARRIER, 1.7f));
                w.addHazard(new TimedHazard(x + 485f, UPPER_FLOOR, 10f, 88f, TimedHazard.HazardType.BEAM_BARRIER, 0.9f));
                w.addHazard(new TimedHazard(x + 645f, UPPER_FLOOR, 10f, 68f, TimedHazard.HazardType.BEAM_BARRIER, 2.2f));

                w.addPlatform(new Platform(x + 55f, 298f, 105f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 185f, 336f, x + 360f, 336f, 90f, 10f, 70f));
                w.addPlatform(new MovingPlatform(x + 520f, 336f, x + 390f, 336f, 90f, 10f, 70f));
                w.addPlatform(new Platform(x + 610f, 298f, 105f, 10f, true));

                w.addEnemy(EnemyFactory.createSpreadShooter(x + 215f, UPPER_FLOOR, x + 145f, x + 295f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 385f, 376f, x + 240f, x + 550f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 575f, UPPER_FLOOR, x + 505f, x + 635f));
            }
        });

        // 3. Artillery Loading Bay
        list.add(new ShipModule() {
            @Override public String getName() { return "Artillery Loading Bay"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 140f, UPPER_FLOOR, 36f, 38f, false));
                w.addPlatform(new Platform(x + 575f, UPPER_FLOOR, 36f, 38f, false));
                w.addPlatform(new Platform(x + 195f, 312f, 165f, 10f, true));
                w.addPlatform(new Platform(x + 410f, 344f, 140f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 235f, UPPER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 255f, UPPER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 465f, UPPER_FLOOR, DestructibleProp.PropType.SUPPLY_DROP));

                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 320f, UPPER_FLOOR, x + 185f, x + 440f));
                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 515f, UPPER_FLOOR, x + 460f, x + 565f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 245f, 322f, x + 195f, x + 360f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 655f, UPPER_FLOOR, x + 615f, x + 735f));
            }
        });

        // 4. Drone Hangar Catwalks
        list.add(new ShipModule() {
            @Override public String getName() { return "Drone Hangar Catwalks"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 65f, 294f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 225f, 344f, 145f, 10f, true));
                w.addPlatform(new Platform(x + 405f, 294f, 135f, 10f, true));
                w.addPlatform(new Platform(x + 545f, 348f, 140f, 10f, true));
                w.addJumpPad(new JumpPad(x + 175f, UPPER_FLOOR, 520f));

                w.addBarrelOrCrate(new DestructibleProp(x + 615f, UPPER_FLOOR, DestructibleProp.PropType.SUPPLY_DROP));
                w.addEnemy(EnemyFactory.createRingDrone(x + 150f, 368f, x + 65f, x + 305f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 445f, 368f, x + 315f, x + 595f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 255f, UPPER_FLOOR, x + 85f, x + 485f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 590f, 358f, x + 545f, x + 685f));
            }
        });

        // 5. Sniper Gallery Run
        list.add(new ShipModule() {
            @Override public String getName() { return "Sniper Gallery Run"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 135f, UPPER_FLOOR, 26f, 36f, false));
                w.addPlatform(new Platform(x + 345f, UPPER_FLOOR, 26f, 36f, false));
                w.addPlatform(new Platform(x + 545f, UPPER_FLOOR, 26f, 36f, false));

                w.addPlatform(new Platform(x + 185f, 302f, 135f, 10f, true));
                w.addPlatform(new Platform(x + 385f, 352f, 145f, 10f, true));
                w.addPlatform(new Platform(x + 585f, 302f, 125f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 220f, 312f, DestructibleProp.PropType.SUPPLY_DROP));
                w.addEnemy(EnemyFactory.createSniper(x + 255f, 312f, x + 185f, x + 320f));
                w.addEnemy(EnemyFactory.createSniper(x + 455f, 362f, x + 385f, x + 530f));
                w.addEnemy(EnemyFactory.createSniper(x + 645f, 312f, x + 585f, x + 710f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 425f, UPPER_FLOOR, x + 375f, x + 535f));
            }
        });

        // 6. Crossfire Conveyor Deck
        list.add(new ShipModule() {
            @Override public String getName() { return "Crossfire Conveyor Deck"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new MovingPlatform(x + 60f, 300f, x + 205f, 300f, 85f, 10f, 74f));
                w.addPlatform(new MovingPlatform(x + 445f, 336f, x + 285f, 336f, 85f, 10f, 74f));
                w.addPlatform(new MovingPlatform(x + 520f, 300f, x + 645f, 300f, 85f, 10f, 74f));

                w.addHazard(new TimedHazard(x + 175f, UPPER_FLOOR, 26f, 64f, TimedHazard.HazardType.JET_EMITTER, 0.4f));
                w.addHazard(new TimedHazard(x + 385f, UPPER_FLOOR, 26f, 64f, TimedHazard.HazardType.JET_EMITTER, 1.8f));
                w.addHazard(new TimedHazard(x + 585f, UPPER_FLOOR, 26f, 64f, TimedHazard.HazardType.JET_EMITTER, 1.0f));

                w.addBarrelOrCrate(new DestructibleProp(x + 275f, UPPER_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 295f, UPPER_FLOOR, x + 210f, x + 375f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 485f, UPPER_FLOOR, x + 420f, x + 575f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 365f, 376f, x + 190f, x + 590f));
            }
        });

        return list;
    }

    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•
    //  OPEN SKY TOP DECK MODULES (y = 442 .. 760, width = 760)
    // â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•

    public static List<ShipModule> getTopDeckModules() {
        List<ShipModule> list = new ArrayList<>();

        // 1. Radar Tower Gauntlet
        list.add(new ShipModule() {
            @Override public String getName() { return "Radar Tower Gauntlet"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 135f, DECK_FLOOR, 24f, 38f, false));
                w.addPlatform(new Platform(x + 575f, DECK_FLOOR, 24f, 38f, false));

                w.addPlatform(new Platform(x + 195f, 496f, 165f, 10f, true));
                w.addPlatform(new Platform(x + 235f, 550f, 155f, 10f, true));
                w.addPlatform(new Platform(x + 265f, 604f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 455f, 520f, 125f, 10f, true));
                w.addJumpPad(new JumpPad(x + 215f, DECK_FLOOR, 560f));

                w.addBarrelOrCrate(new DestructibleProp(x + 315f, 614f, DestructibleProp.PropType.SUPPLY_DROP));
                w.addBarrelOrCrate(new DestructibleProp(x + 415f, DECK_FLOOR, DestructibleProp.PropType.EXPLOSIVE));

                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 285f, DECK_FLOOR, x + 165f, x + 565f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 245f, 506f, x + 195f, x + 360f));
                w.addEnemy(EnemyFactory.createSniper(x + 345f, 614f, x + 265f, x + 390f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 495f, 530f, x + 455f, x + 580f));
            }
        });

        // 2. Flak Deck Crossfire
        list.add(new ShipModule() {
            @Override public String getName() { return "Flak Deck Crossfire"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 115f, DECK_FLOOR, 26f, 34f, false));
                w.addPlatform(new Platform(x + 615f, DECK_FLOOR, 26f, 34f, false));
                w.addPlatform(new Platform(x + 185f, 498f, 175f, 10f, true));
                w.addPlatform(new Platform(x + 415f, 498f, 175f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 375f, DECK_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addEnemy(EnemyFactory.createRingDrone(x + 175f, 572f, x + 75f, x + 365f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 545f, 572f, x + 375f, x + 685f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 315f, DECK_FLOOR, x + 145f, x + 605f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 505f, DECK_FLOOR, x + 145f, x + 605f));
            }
        });

        // 3. Sky Lift Bridge
        list.add(new ShipModule() {
            @Override public String getName() { return "Sky Lift Bridge"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addHazard(new TimedHazard(x + 195f, DECK_FLOOR, 10f, 84f, TimedHazard.HazardType.BEAM_BARRIER, 0.0f));
                w.addHazard(new TimedHazard(x + 385f, DECK_FLOOR, 10f, 84f, TimedHazard.HazardType.BEAM_BARRIER, 1.4f));
                w.addHazard(new TimedHazard(x + 575f, DECK_FLOOR, 10f, 84f, TimedHazard.HazardType.BEAM_BARRIER, 0.7f));

                w.addPlatform(new Platform(x + 55f, 496f, 105f, 10f, true));
                w.addPlatform(new MovingPlatform(x + 185f, 520f, x + 365f, 520f, 95f, 10f, 78f));
                w.addPlatform(new MovingPlatform(x + 545f, 558f, x + 395f, 558f, 95f, 10f, 78f));
                w.addPlatform(new Platform(x + 615f, 496f, 100f, 10f, true));

                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 285f, DECK_FLOOR, x + 210f, x + 375f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 645f, 506f, x + 615f, x + 715f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 385f, 610f, x + 185f, x + 595f));
            }
        });

        // 4. Armored Convoy Deck
        list.add(new ShipModule() {
            @Override public String getName() { return "Armored Convoy Deck"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 150f, DECK_FLOOR, 30f, 38f, false));
                w.addPlatform(new Platform(x + 375f, DECK_FLOOR, 30f, 38f, false));
                w.addPlatform(new Platform(x + 590f, DECK_FLOOR, 30f, 38f, false));

                w.addPlatform(new Platform(x + 195f, 500f, 145f, 10f, true));
                w.addPlatform(new Platform(x + 415f, 554f, 155f, 10f, true));

                w.addBarrelOrCrate(new DestructibleProp(x + 235f, DECK_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 255f, DECK_FLOOR, DestructibleProp.PropType.EXPLOSIVE));
                w.addBarrelOrCrate(new DestructibleProp(x + 485f, DECK_FLOOR, DestructibleProp.PropType.SUPPLY_DROP));

                w.addEnemy(EnemyFactory.createSpreadShooter(x + 235f, 510f, x + 195f, x + 340f));
                w.addEnemy(EnemyFactory.createSniper(x + 485f, 564f, x + 415f, x + 570f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 305f, DECK_FLOOR, x + 185f, x + 365f));
                w.addEnemy(EnemyFactory.createMeleeBruiser(x + 515f, DECK_FLOOR, x + 410f, x + 585f));
            }
        });

        // 5. Mortar Battery Runway
        list.add(new ShipModule() {
            @Override public String getName() { return "Mortar Battery Runway"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addHazard(new TimedHazard(x + 255f, DECK_FLOOR, 26f, 70f, TimedHazard.HazardType.JET_EMITTER, 0.8f));
                w.addHazard(new TimedHazard(x + 495f, DECK_FLOOR, 26f, 70f, TimedHazard.HazardType.JET_EMITTER, 2.0f));

                w.addPlatform(new Platform(x + 95f, 502f, 130f, 10f, true));
                w.addPlatform(new Platform(x + 295f, 558f, 155f, 10f, true));
                w.addPlatform(new Platform(x + 525f, 502f, 130f, 10f, true));

                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 165f, DECK_FLOOR, x + 65f, x + 245f));
                w.addEnemy(EnemyFactory.createHeavyBombardier(x + 395f, DECK_FLOOR, x + 295f, x + 485f));
                w.addEnemy(EnemyFactory.createSpreadShooter(x + 355f, 568f, x + 295f, x + 450f));
                w.addEnemy(EnemyFactory.createSniper(x + 585f, 512f, x + 525f, x + 655f));
            }
        });

        // 6. Sniper Overwatch Deck
        list.add(new ShipModule() {
            @Override public String getName() { return "Sniper Overwatch Deck"; }
            @Override public float getWidth() { return MODULE_WIDTH; }
            @Override public void build(BattleshipBossWorld w, float x, Random rng) {
                w.addPlatform(new Platform(x + 105f, 496f, 125f, 10f, true));
                w.addPlatform(new Platform(x + 305f, 550f, 145f, 10f, true));
                w.addPlatform(new Platform(x + 525f, 496f, 125f, 10f, true));
                w.addJumpPad(new JumpPad(x + 255f, DECK_FLOOR, 540f));

                w.addBarrelOrCrate(new DestructibleProp(x + 365f, 560f, DestructibleProp.PropType.SUPPLY_DROP));
                w.addEnemy(EnemyFactory.createSniper(x + 165f, 506f, x + 105f, x + 230f));
                w.addEnemy(EnemyFactory.createSniper(x + 585f, 506f, x + 525f, x + 650f));
                w.addEnemy(EnemyFactory.createRingDrone(x + 375f, 615f, x + 180f, x + 560f));
                w.addEnemy(EnemyFactory.createKamikazeRusher(x + 375f, DECK_FLOOR, x + 85f, x + 675f));
            }
        });

        return list;
    }
}
