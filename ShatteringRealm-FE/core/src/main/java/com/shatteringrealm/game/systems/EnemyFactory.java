package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.enemies.EnemySpec;
import com.shatteringrealm.game.entities.enemies.EnemyType;

// factory for reusable enemies with sprite and stat overrides
public final class EnemyFactory {

    private EnemyFactory() {}

    public static Enemy createEnemy(EnemySpec spec, float x, float y, float minX, float maxX) {
        return new Enemy(spec, x, y, minX, maxX);
    }

    public static Enemy createEnemy(EnemyType type, EntitySprite sprite, float x, float y, float minX, float maxX) {
        return new Enemy(type, sprite, x, y, minX, maxX);
    }

    public static EntitySprite defaultSpriteFor(EnemyType type) {
        if (type == null) return EntitySprite.none();
        return switch (type) {
            case SPREAD_SHOOTER -> EntitySprite.ofStrip("textures/enemies/deck_trooper.png", 4);
            case RING_DRONE -> EntitySprite.ofStrip("textures/enemies/sentry_drone.png", 4);
            case HEAVY_BOMBARDIER -> EntitySprite.ofStrip("textures/enemies/bombardier_mech.png", 4);
            case SNIPER -> EntitySprite.ofStrip("textures/enemies/rail_sniper.png", 4);
            case KAMIKAZE_RUSHER -> EntitySprite.ofStrip("textures/enemies/kamikaze_bot.png", 4);
            case MELEE_BRUISER -> EntitySprite.ofStrip("textures/enemies/boarding_bruiser.png", 4);
        };
    }

    public static Enemy createEnemy(EnemyType type, float x, float y, float minX, float maxX) {
        return new Enemy(type, defaultSpriteFor(type), x, y, minX, maxX);
    }

    public static Enemy createSpreadShooter(float x, float y, float minX, float maxX) {
        return createEnemy(EnemyType.SPREAD_SHOOTER, x, y, minX, maxX);
    }

    public static Enemy createRingDrone(float x, float y, float minX, float maxX) {
        return createEnemy(EnemyType.RING_DRONE, x, y, minX, maxX);
    }

    public static Enemy createHeavyBombardier(float x, float y, float minX, float maxX) {
        return createEnemy(EnemyType.HEAVY_BOMBARDIER, x, y, minX, maxX);
    }

    public static Enemy createSniper(float x, float y, float minX, float maxX) {
        return createEnemy(EnemyType.SNIPER, x, y, minX, maxX);
    }

    public static Enemy createKamikazeRusher(float x, float y, float minX, float maxX) {
        return createEnemy(EnemyType.KAMIKAZE_RUSHER, x, y, minX, maxX);
    }

    public static Enemy createMeleeBruiser(float x, float y, float minX, float maxX) {
        return createEnemy(EnemyType.MELEE_BRUISER, x, y, minX, maxX);
    }

    public static Enemy createElite(EnemySpec spec, String eliteName, int eliteHp, float scale,
                                    float x, float y, float minX, float maxX) {
        return new Enemy(spec, x, y, minX, maxX).configureAsElite(eliteName, eliteHp, scale);
    }

    public static Enemy createChiefEngineerGatekeeper(float x, float y, float minX, float maxX) {
        return createElite(
            EnemyType.HEAVY_BOMBARDIER.toSpec(EntitySprite.ofStrip("textures/enemies/chief_engineer.png", 4)),
            "Chief Engineer (Gatekeeper)", 210, 1.35f,
            x, y, minX, maxX
        );
    }
}
