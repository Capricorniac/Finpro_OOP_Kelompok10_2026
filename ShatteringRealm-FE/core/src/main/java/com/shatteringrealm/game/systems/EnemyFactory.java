package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.enemies.EnemyType;

/**
 * Factory for creating Land Battleship enemy archetypes with patrol bounds.
 */
public final class EnemyFactory {

    private EnemyFactory() {}

    public static Enemy createEnemy(EnemyType type, float x, float y, float minX, float maxX) {
        return new Enemy(type, x, y, minX, maxX);
    }

    public static Enemy createDeckTrooper(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.DECK_TROOPER, x, y, minX, maxX);
    }

    public static Enemy createSentryDrone(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.SENTRY_DRONE, x, y, minX, maxX);
    }

    public static Enemy createBombardierMech(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.BOMBARDIER_MECH, x, y, minX, maxX);
    }

    public static Enemy createRailSniper(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.RAIL_SNIPER, x, y, minX, maxX);
    }

    public static Enemy createKamikazeBot(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.KAMIKAZE_BOT, x, y, minX, maxX);
    }

    public static Enemy createBoardingBruiser(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.BOARDING_BRUISER, x, y, minX, maxX);
    }

    public static Enemy createChiefEngineerGatekeeper(float x, float y, float minX, float maxX) {
        return new Enemy(EnemyType.BOMBARDIER_MECH, x, y, minX, maxX)
            .configureAsElite("Chief Engineer (Gatekeeper)", 210, 1.35f);
    }
}
