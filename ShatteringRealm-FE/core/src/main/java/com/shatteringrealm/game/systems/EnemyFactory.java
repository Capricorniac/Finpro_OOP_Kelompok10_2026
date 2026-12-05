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

    public static Enemy createEnemy(EnemyType type, float x, float y, float minX, float maxX) {
        return new Enemy(type, x, y, minX, maxX);
    }

    public static Enemy createSpreadShooter(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.SPREAD_SHOOTER, x, y, minX, maxX);
    }

    public static Enemy createRingDrone(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.RING_DRONE, x, y, minX, maxX);
    }

    public static Enemy createHeavyBombardier(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.HEAVY_BOMBARDIER, x, y, minX, maxX);
    }

    public static Enemy createSniper(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.SNIPER, x, y, minX, maxX);
    }

    public static Enemy createKamikazeRusher(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.KAMIKAZE_RUSHER, x, y, minX, maxX);
    }

    public static Enemy createMeleeBruiser(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.MELEE_BRUISER, x, y, minX, maxX);
    }

    public static Enemy createElite(EnemySpec spec, String eliteName, int eliteHp, float scale,
                                    float x, float y, float minX, float maxX) {
        return new Enemy(spec, x, y, minX, maxX).configureAsElite(eliteName, eliteHp, scale);
    }

    public static Enemy createChiefEngineerGatekeeper(float x, float y, float minX, float maxX) {
        return createElite(
            EnemyType.HEAVY_BOMBARDIER.toSpec(EntitySprite.none()),
            "Chief Engineer (Gatekeeper)", 210, 1.35f,
            x, y, minX, maxX
        );
    }
}
