package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.bosses.BattleshipPart;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.ExplosiveBarrel;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.EnemyFactory;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.world.GameWorld;
import java.util.ArrayList;
import java.util.List;

/**
 * Level 1 — Giga Land Battleship (Continuous + Branching Layout + Fixed Full-Screen Boss Arena).
 *
 * <p>Sectors:</p>
 * <ol>
 *   <li>Lower Engine Hold (Steam Vents, Moving Platform, Reactor Side-Alcove, Patrols)</li>
 *   <li>Cargo Lift Shaft &amp; Upper Hangar / Optional Munitions Vault (Laser Grids, Barrels, Crates)</li>
 *   <li>Open Sky Top Deck Gauntlet (Moving Deck Platform, Blast Shields, Battleship Enemies)</li>
 *   <li>Fixed Full-Screen Boss Arena (Centered Command Bridge + 5 Turret Types with Inactive/Firing/Vulnerable cycles)</li>
 * </ol>
 */
public class BattleshipBossWorld extends GameWorld {

    public static final float DECK_Y = 428f;
    public static final float DECK_TOP_Y = 442f;

    // Fixed 480x270 Boss Arena bounds
    public static final float BOSS_ARENA_MIN_X = 3960f;
    public static final float BOSS_ARENA_MAX_X = 4440f;
    public static final float BOSS_CAM_X = 4200f;
    public static final float BOSS_CAM_Y = 563f;

    private enum BossCyclePhase {
        FIRING,
        VULNERABLE_DELAY
    }

    private final List<BattleshipPart> turrets = new ArrayList<>();
    private final BattleshipPart commandBridge;

    private boolean bossArenaLocked = false;
    private BossCyclePhase cyclePhase = BossCyclePhase.FIRING;
    private float cycleTimer = 0f;
    private int roundRobinCursor = 0;
    private final List<BattleshipPart> activeCycleTurrets = new ArrayList<>();

    public BattleshipBossWorld() {
        platforms.clear();
        combatTargets.clear();
        hazards.clear();
        healthOrbs.clear();
        enemies.clear();

        this.worldWidth = 4500f;
        this.worldHeight = 760f;
        this.groundY = 0f;
        this.spawnX = 60f;
        this.spawnY = 14f;

        buildLowerEngineHold();
        buildCargoShaftAndUpperHangar();
        buildTopDeckApproach();
        commandBridge = buildFixedBossArena();
    }

    private void buildLowerEngineHold() {
        // Main hull bottom floor
        platforms.add(new Platform(0f, 0f, worldWidth, 14f, false));
        // Solid bulkhead ceiling separating Lower Engine Hold from Upper Hangar (open shaft at x = 1260..1400)
        platforms.add(new Platform(0f, 228f, 1260f, 14f, false));
        // Right wall closing lower belly at shaft
        platforms.add(new Platform(1400f, 14f, 18f, 228f, false));

        // Cargo blocks & optional lower Reactor Side-Alcove divider
        platforms.add(new Platform(220f, 14f, 36f, 36f, false));
        platforms.add(new Platform(610f, 14f, 24f, 92f, false)); // reactor alcove barrier

        // Engine catwalks (one-way)
        platforms.add(new Platform(155f, 70f, 115f, 10f, true));
        platforms.add(new Platform(330f, 122f, 120f, 10f, true));
        platforms.add(new Platform(510f, 74f, 125f, 10f, true));
        platforms.add(new Platform(660f, 122f, 140f, 10f, true)); // overhead bridge over alcove
        platforms.add(new Platform(835f, 168f, 120f, 10f, true));

        // Horizontal moving platform across cooling pit
        platforms.add(new MovingPlatform(975f, 82f, 1140f, 82f, 90f, 10f, 70f));

        // Exhaust Steam Vents (telegraphed periodic hazards)
        hazards.add(new TimedHazard(305f, 14f, 26f, 68f, TimedHazard.HazardType.STEAM_VENT, 0.0f));
        hazards.add(new TimedHazard(750f, 14f, 26f, 68f, TimedHazard.HazardType.STEAM_VENT, 1.4f));
        hazards.add(new TimedHazard(1060f, 14f, 26f, 72f, TimedHazard.HazardType.STEAM_VENT, 0.7f));

        // Destructible Barrels & Optional Reactor Alcove Loot Crate
        addBarrelOrCrate(new ExplosiveBarrel(390f, 14f, ExplosiveBarrel.CrateType.EXPLOSIVE_BARREL));
        addBarrelOrCrate(new ExplosiveBarrel(795f, 14f, ExplosiveBarrel.CrateType.EXPLOSIVE_BARREL));
        addBarrelOrCrate(new ExplosiveBarrel(880f, 14f, ExplosiveBarrel.CrateType.ORDNANCE_CRATE));

        // Sector 1 Enemies
        addEnemy(EnemyFactory.createDeckTrooper(355f, 132f, 330f, 450f));
        addEnemy(EnemyFactory.createBoardingBruiser(685f, 14f, 636f, 890f));
        addEnemy(EnemyFactory.createSentryDrone(535f, 165f, 470f, 640f));
        addEnemy(EnemyFactory.createKamikazeBot(1120f, 14f, 940f, 1250f));
    }

    private void buildCargoShaftAndUpperHangar() {
        // Upper-left wall of climb shaft
        platforms.add(new Platform(1244f, 242f, 16f, 186f, false));
        // Vertical Cargo Lift + backup staggered one-way grates
        platforms.add(new MovingPlatform(1272f, 26f, 1272f, 238f, 70f, 10f, 58f));
        platforms.add(new Platform(1348f, 74f, 50f, 10f, true));
        platforms.add(new Platform(1348f, 134f, 50f, 10f, true));
        platforms.add(new Platform(1348f, 194f, 50f, 10f, true));
        platforms.add(new Platform(1270f, 248f, 120f, 10f, true));

        // Upper Hangar floor & upper armored hull roof (open hatch at x = 2420..2540)
        platforms.add(new Platform(1400f, 228f, 1140f, 14f, false));
        platforms.add(new Platform(0f, DECK_Y, 2420f, 14f, false));
        // Right hull bulkhead closing the belly (forces climbing out Top Deck Hatch)
        platforms.add(new Platform(2540f, 14f, 24f, 428f, false));

        // Hangar obstacles & branching Optional Munitions Vault (upper catwalks x = 1660..2080)
        platforms.add(new Platform(1540f, 242f, 40f, 38f, false));
        platforms.add(new Platform(1910f, 242f, 36f, 44f, false));
        platforms.add(new Platform(1460f, 294f, 115f, 10f, true));
        platforms.add(new Platform(1640f, 304f, 160f, 10f, true));
        platforms.add(new Platform(1840f, 358f, 180f, 10f, true)); // Optional Munitions Vault
        platforms.add(new Platform(2100f, 294f, 125f, 10f, true));
        platforms.add(new Platform(2270f, 344f, 125f, 10f, true));
        platforms.add(new Platform(2380f, 388f, 80f, 10f, true));

        // One-way hatch grating onto Open Sky Top Deck
        platforms.add(new Platform(2420f, DECK_Y + 2f, 120f, 10f, true));
        // Bow bulkhead rail on top deck left of hatch
        platforms.add(new Platform(2240f, DECK_TOP_Y, 20f, 48f, false));

        // Laser Grids in Upper Hangar
        hazards.add(new TimedHazard(1610f, 242f, 10f, 62f, TimedHazard.HazardType.LASER_GRID, 0.3f));
        hazards.add(new TimedHazard(2040f, 242f, 10f, 92f, TimedHazard.HazardType.LASER_GRID, 1.8f));

        // Munitions Vault Crates & Explosive Barrels
        addBarrelOrCrate(new ExplosiveBarrel(1755f, 242f, ExplosiveBarrel.CrateType.EXPLOSIVE_BARREL));
        addBarrelOrCrate(new ExplosiveBarrel(1865f, 368f, ExplosiveBarrel.CrateType.ORDNANCE_CRATE));
        addBarrelOrCrate(new ExplosiveBarrel(1985f, 368f, ExplosiveBarrel.CrateType.ORDNANCE_CRATE));
        addBarrelOrCrate(new ExplosiveBarrel(2220f, 242f, ExplosiveBarrel.CrateType.EXPLOSIVE_BARREL));

        // Sector 2 Enemies
        addEnemy(EnemyFactory.createDeckTrooper(1660f, 314f, 1640f, 1800f));
        addEnemy(EnemyFactory.createBoardingBruiser(1700f, 242f, 1590f, 1900f));
        addEnemy(EnemyFactory.createRailSniper(1945f, 368f, 1850f, 2015f));
        addEnemy(EnemyFactory.createBombardierMech(2180f, 242f, 2060f, 2360f));
        addEnemy(EnemyFactory.createSentryDrone(2160f, 368f, 2080f, 2320f));
    }

    private void buildTopDeckApproach() {
        // Main Top Deck floor (extends through Boss Arena)
        platforms.add(new Platform(2540f, DECK_Y, worldWidth - 2540f, 14f, false));

        // Blast shields on deck
        platforms.add(new Platform(2760f, DECK_TOP_Y, 22f, 34f, false));
        platforms.add(new Platform(3040f, DECK_TOP_Y, 24f, 40f, false));
        platforms.add(new Platform(3520f, DECK_TOP_Y, 24f, 36f, false));

        // Radar & deck gantries (one-way + horizontal moving deck platform)
        platforms.add(new Platform(2670f, 496f, 120f, 10f, true));
        platforms.add(new Platform(2850f, 548f, 130f, 10f, true));
        platforms.add(new MovingPlatform(3090f, 506f, 3300f, 506f, 95f, 10f, 75f));
        platforms.add(new Platform(3440f, 554f, 125f, 10f, true));
        platforms.add(new Platform(3630f, 500f, 130f, 10f, true));

        // Deck Laser Grid + Barrels + Pre-Boss Health Crate
        hazards.add(new TimedHazard(3395f, DECK_TOP_Y, 10f, 84f, TimedHazard.HazardType.LASER_GRID, 1.0f));
        addBarrelOrCrate(new ExplosiveBarrel(2940f, DECK_TOP_Y, ExplosiveBarrel.CrateType.EXPLOSIVE_BARREL));
        addBarrelOrCrate(new ExplosiveBarrel(3600f, DECK_TOP_Y, ExplosiveBarrel.CrateType.EXPLOSIVE_BARREL));
        addBarrelOrCrate(new ExplosiveBarrel(3875f, DECK_TOP_Y, ExplosiveBarrel.CrateType.ORDNANCE_CRATE));

        // Sector 3 Enemies (all 6 types represented across top deck gauntlet)
        addEnemy(EnemyFactory.createDeckTrooper(2870f, 558f, 2850f, 2980f));
        addEnemy(EnemyFactory.createKamikazeBot(2960f, DECK_TOP_Y, 2790f, 3035f));
        addEnemy(EnemyFactory.createRailSniper(3490f, 564f, 3440f, 3565f));
        addEnemy(EnemyFactory.createBombardierMech(3310f, DECK_TOP_Y, 3120f, 3510f));
        addEnemy(EnemyFactory.createBoardingBruiser(3680f, DECK_TOP_Y, 3555f, 3840f));
        addEnemy(EnemyFactory.createSentryDrone(3680f, 578f, 3580f, 3820f));
    }

    private BattleshipPart buildFixedBossArena() {
        // Right stern bulkhead wall closing the 480-unit fixed arena
        platforms.add(new Platform(BOSS_ARENA_MAX_X, DECK_TOP_Y, 24f, 260f, false));

        // Centered Command Bridge armored pedestal (x = 4166..4234, y = 442..500)
        platforms.add(new Platform(4166f, DECK_TOP_Y, 68f, 58f, false));

        // Accessible symmetrical one-way catwalks (melee & ranged reach to every turret + bridge)
        platforms.add(new Platform(4075f, 496f, 75f, 10f, true));
        platforms.add(new Platform(4250f, 496f, 75f, 10f, true));
        platforms.add(new Platform(3974f, 548f, 96f, 10f, true)); // Port Spiral Ring catwalk
        platforms.add(new Platform(4330f, 548f, 96f, 10f, true)); // Starboard Flak Wave catwalk
        platforms.add(new Platform(4085f, 594f, 75f, 10f, true));
        platforms.add(new Platform(4240f, 594f, 75f, 10f, true));
        platforms.add(new Platform(4145f, 626f, 110f, 10f, true)); // Crown Railgun catwalk

        // 5 Distinct Turret Types placed around the centered Bridge
        addTurret(new BattleshipPart(3990f, DECK_TOP_Y, 36f, 24f, 85,
            "Bow Twin-Spread", BattleshipPart.PartType.TURRET, BattleshipPart.TurretKind.TWIN_SPREAD, false));
        addTurret(new BattleshipPart(4374f, DECK_TOP_Y, 36f, 24f, 85,
            "Aft Artillery Mortar", BattleshipPart.PartType.TURRET, BattleshipPart.TurretKind.ARTILLERY_MORTAR, true));
        addTurret(new BattleshipPart(4006f, 558f, 34f, 24f, 80,
            "Port Spiral Ring", BattleshipPart.PartType.TURRET, BattleshipPart.TurretKind.SPIRAL_RING, false));
        addTurret(new BattleshipPart(4360f, 558f, 34f, 24f, 80,
            "Starboard Flak Wave", BattleshipPart.PartType.TURRET, BattleshipPart.TurretKind.FLAK_WAVE, true));
        addTurret(new BattleshipPart(4181f, 636f, 38f, 24f, 95,
            "Crown Railgun", BattleshipPart.PartType.TURRET, BattleshipPart.TurretKind.RAILGUN, true));

        // Centered Command Bridge
        BattleshipPart bridge = new BattleshipPart(4166f, 500f, 68f, 78f, 260,
            "Captain's Command Bridge", BattleshipPart.PartType.COMMAND_BRIDGE, BattleshipPart.TurretKind.BRIDGE, true);
        combatTargets.add(bridge);
        return bridge;
    }

    private void addBarrelOrCrate(ExplosiveBarrel item) {
        combatTargets.add(item);
    }

    private void addEnemy(Enemy enemy) {
        enemies.add(enemy);
        combatTargets.add(enemy);
    }

    private void addTurret(BattleshipPart turret) {
        turrets.add(turret);
        combatTargets.add(turret);
    }

    // ══════════════════════════════════════════════════════════════
    //  BOSS ARENA LOCK & TURRET CYCLE COORDINATOR
    // ══════════════════════════════════════════════════════════════

    public void updateBossEncounter(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
        if (player == null) return;

        if (!bossArenaLocked && player.getX() >= BOSS_ARENA_MIN_X + 26f && player.getY() >= DECK_Y) {
            bossArenaLocked = true;
            startNextTurretCycle(difficulty);
        }

        if (!bossArenaLocked) return;

        int remaining = getRemainingTurretCount();
        commandBridge.setInvulnerable(remaining > 0);

        if (remaining > 0) {
            updateTurretCycle(dt, player, pm, difficulty);
        } else if (commandBridge.isActive()) {
            commandBridge.updateBridgePhaseAttack(dt, player, pm, difficulty);
        }
    }

    private void updateTurretCycle(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
        // Check if all turrets selected for this cycle were destroyed early
        boolean anyActiveAlive = false;
        for (BattleshipPart t : activeCycleTurrets) {
            if (t.isActive() && t.isAlive()) {
                anyActiveAlive = true;
                break;
            }
        }
        if (!anyActiveAlive) {
            startNextTurretCycle(difficulty);
            return;
        }

        float fireRateMult = switch (difficulty) {
            case EASY -> 1.0f;
            case NORMAL -> 0.78f;
            case HARD -> 1.25f;
        };

        cycleTimer -= dt;

        if (cyclePhase == BossCyclePhase.FIRING) {
            for (BattleshipPart t : activeCycleTurrets) {
                if (t.isActive()) {
                    t.updateTurretAttack(dt, player, pm, fireRateMult);
                }
            }
            if (cycleTimer <= 0f) {
                // Enter convenience Vulnerable cooldown delay before switching turrets
                cyclePhase = BossCyclePhase.VULNERABLE_DELAY;
                cycleTimer = switch (difficulty) {
                    case EASY -> 3.2f;
                    case NORMAL -> 2.8f;
                    case HARD -> 2.2f;
                };
                for (BattleshipPart t : activeCycleTurrets) {
                    if (t.isActive()) {
                        t.setTurretState(BattleshipPart.TurretState.VULNERABLE);
                    }
                }
            }
        } else {
            // VULNERABLE_DELAY
            if (cycleTimer <= 0f) {
                startNextTurretCycle(difficulty);
            }
        }
    }

    private void startNextTurretCycle(Difficulty difficulty) {
        activeCycleTurrets.clear();
        for (BattleshipPart t : turrets) {
            t.setTurretState(BattleshipPart.TurretState.INACTIVE);
        }

        List<BattleshipPart> alive = new ArrayList<>();
        for (BattleshipPart t : turrets) {
            if (t.isActive() && t.isAlive()) {
                alive.add(t);
            }
        }
        if (alive.isEmpty()) return;

        int turretsPerCycle = (difficulty == Difficulty.EASY) ? 1 : Math.min(2, alive.size());
        for (int i = 0; i < turretsPerCycle; i++) {
            int idx = (roundRobinCursor + i) % alive.size();
            BattleshipPart chosen = alive.get(idx);
            chosen.setTurretState(BattleshipPart.TurretState.FIRING);
            activeCycleTurrets.add(chosen);
        }
        roundRobinCursor = (roundRobinCursor + turretsPerCycle) % alive.size();

        cyclePhase = BossCyclePhase.FIRING;
        cycleTimer = switch (difficulty) {
            case EASY -> 3.6f;
            case NORMAL -> 4.2f;
            case HARD -> 3.2f;
        };
    }

    @Override
    public void renderTelegraphs(ShapeRenderer sr) {
        super.renderTelegraphs(sr);
        for (BattleshipPart turret : turrets) {
            if (turret.isActive()) {
                turret.renderTelegraphs(sr);
            }
        }
    }

    @Override
    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // Open Sky above DECK_Y
        sr.setColor(0.24f, 0.34f, 0.48f, 1f);
        sr.rect(0f, DECK_Y, worldWidth, worldHeight - DECK_Y);

        sr.setColor(0.32f, 0.44f, 0.60f, 1f);
        sr.rect(0f, DECK_Y + 95f, worldWidth, worldHeight - (DECK_Y + 95f));

        // Overcast clouds
        sr.setColor(0.45f, 0.54f, 0.68f, 1f);
        for (float cx = 2250f; cx < worldWidth; cx += 260f) {
            sr.rect(cx, DECK_Y + 145f, 120f, 18f);
            sr.rect(cx + 45f, DECK_Y + 162f, 75f, 14f);
        }

        // Rising smoke plumes near deck & boss arena
        sr.setColor(0.18f, 0.20f, 0.25f, 1f);
        sr.rect(3180f, DECK_TOP_Y, 44f, 190f);
        sr.rect(3760f, DECK_TOP_Y, 52f, 220f);
        sr.rect(4040f, DECK_TOP_Y, 46f, 210f);
        sr.rect(4310f, DECK_TOP_Y, 46f, 210f);

        // Massive battleship armored hull interior (below DECK_Y)
        sr.setColor(0.11f, 0.12f, 0.16f, 1f);
        sr.rect(0f, 0f, 2564f, DECK_Y);

        // Exterior armored hull below top deck (x = 2564..4500)
        sr.setColor(0.16f, 0.18f, 0.23f, 1f);
        sr.rect(2564f, 0f, worldWidth - 2564f, DECK_Y);

        // Interior structural ribs & glowing amber reactor cores
        for (float rx = 80f; rx < 2520f; rx += 140f) {
            sr.setColor(0.16f, 0.18f, 0.23f, 1f);
            sr.rect(rx, 14f, 14f, 214f);
            if (rx < 1220f) {
                sr.setColor(0.75f, 0.42f, 0.14f, 1f);
                sr.rect(rx + 28f, 48f, 18f, 28f);
            }
            if (rx >= 1420f && rx < 2440f) {
                sr.setColor(0.18f, 0.21f, 0.27f, 1f);
                sr.rect(rx, 242f, 14f, 186f);
            }
        }

        // Exterior armor plating ribs below top deck
        sr.setColor(0.22f, 0.24f, 0.30f, 1f);
        for (float ax = 2620f; ax < worldWidth; ax += 180f) {
            sr.rect(ax, 0f, 22f, DECK_Y);
        }

        sr.end();
    }

    @Override
    public float getMinPlayerX() {
        return bossArenaLocked ? (BOSS_ARENA_MIN_X + 2f) : 0f;
    }

    @Override
    public float getMaxPlayerX() {
        return bossArenaLocked ? (BOSS_ARENA_MAX_X - 2f) : worldWidth;
    }

    public boolean isBossArenaLocked() { return bossArenaLocked; }
    public float getBossCamX() { return BOSS_CAM_X; }
    public float getBossCamY() { return BOSS_CAM_Y; }
    public boolean isVulnerablePhase() { return cyclePhase == BossCyclePhase.VULNERABLE_DELAY; }
    public List<BattleshipPart> getTurrets() { return turrets; }

    public int getRemainingTurretCount() {
        int alive = 0;
        for (BattleshipPart turret : turrets) {
            if (turret.isActive() && turret.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    public int getTotalTurretCount() { return turrets.size(); }
    public BattleshipPart getCommandBridge() { return commandBridge; }
    public boolean isBossDefeated() { return commandBridge != null && commandBridge.isDestroyed(); }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (bossArenaLocked || playerX >= BOSS_ARENA_MIN_X) {
            return "Land Battleship - Bridge Boss Arena";
        }
        if (playerY < 228f && playerX < 1418f) {
            return "Land Battleship - Lower Engine Hold";
        } else if (playerY < DECK_Y && playerX < 2564f) {
            return "Land Battleship - Upper Hangar";
        } else {
            return "Land Battleship - Open Sky Top Deck";
        }
    }
}
