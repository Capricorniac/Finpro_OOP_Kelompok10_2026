package com.shatteringrealm.game.systems;

import com.shatteringrealm.game.patterns.state.BattleshipBossState;
import com.shatteringrealm.game.patterns.state.ChineseTempleState;
import com.shatteringrealm.game.patterns.state.GrotesqueHeartState;
import com.shatteringrealm.game.patterns.state.LevelState;
import com.shatteringrealm.game.patterns.state.PlagueStreetState;
import com.shatteringrealm.game.patterns.state.TrainingRoomState;
import com.shatteringrealm.game.ui.screens.GameScreen;
import com.shatteringrealm.game.weapons.WeaponType;
import java.util.Locale;

// developer quick-access configuration for instant level/boss warping and direct boot
public final class DevConfig {

    // set to false to disable all dev hotkeys, menu overlays, and boot overrides
    public static boolean ENABLED = true;

    // optional default level to boot into directly, skipping loading and title screens
    public static GameScreen.LevelType START_LEVEL = null;

    // fallback weapon when warping into a combat level while unarmed
    public static WeaponType DEFAULT_WEAPON = WeaponType.DUAL_BLADES;

    // when true and booting directly into a level, spawn inside the boss arena
    public static boolean START_AT_BOSS = false;

    public static final String DEV_PASSWORD = "BETA-TESTER-ONLY";
    private static boolean devUnlocked = false;
    private static boolean godMode = false;

    private DevConfig() {}

    public static boolean isDevUnlocked() {
        return isEnabled() && devUnlocked;
    }

    public static boolean tryUnlock(String password) {
        if (!isEnabled()) return false;
        String candidate = (password != null) ? password.trim() : "";
        if (DEV_PASSWORD.equals(candidate)) {
            devUnlocked = true;
            return true;
        }
        return false;
    }

    public static void lockDevMode() {
        devUnlocked = false;
        godMode = false;
    }

    public static boolean isGodMode() {
        return isDevUnlocked() && godMode;
    }

    public static void setGodMode(boolean enabled) {
        godMode = isDevUnlocked() && enabled;
    }

    public static boolean toggleGodMode() {
        if (!isDevUnlocked()) {
            godMode = false;
            return false;
        }
        godMode = !godMode;
        return godMode;
    }

    public static boolean isEnabled() {
        String prop = System.getProperty("dev.enabled");
        if (prop != null) {
            if ("false".equalsIgnoreCase(prop.trim())) return false;
            if ("true".equalsIgnoreCase(prop.trim())) return true;
        }
        return ENABLED;
    }

    public static GameScreen.LevelType resolveStartLevel() {
        if (!isEnabled()) return null;
        String prop = System.getProperty("dev.level");
        if (prop != null && !prop.isBlank()) {
            return switch (prop.trim().toLowerCase(Locale.ROOT)) {
                case "training", "0" -> GameScreen.LevelType.TRAINING_ROOM;
                case "1", "temple", "chinese", "chinese_temple" -> GameScreen.LevelType.CHINESE_TEMPLE;
                case "2", "plague", "doctor", "plague_street" -> GameScreen.LevelType.PLAGUE_STREET;
                case "3", "battleship", "ship", "battleship_boss" -> GameScreen.LevelType.BATTLESHIP_BOSS;
                case "4", "heart", "grotesque", "grotesque_heart" -> GameScreen.LevelType.GROTESQUE_HEART;
                default -> START_LEVEL;
            };
        }
        return START_LEVEL;
    }

    public static WeaponType resolveStartWeapon() {
        String prop = System.getProperty("dev.weapon");
        if (prop != null && !prop.isBlank()) {
            return switch (prop.trim().toLowerCase(Locale.ROOT)) {
                case "bow" -> WeaponType.BOW;
                case "dual", "dual_blades", "blades" -> WeaponType.DUAL_BLADES;
                case "axe", "war_axe" -> WeaponType.WAR_AXE;
                default -> DEFAULT_WEAPON;
            };
        }
        return DEFAULT_WEAPON;
    }

    public static Difficulty resolveStartDifficulty() {
        String prop = System.getProperty("dev.difficulty");
        if (prop != null && !prop.isBlank()) {
            return switch (prop.trim().toLowerCase(Locale.ROOT)) {
                case "easy" -> Difficulty.EASY;
                case "hard" -> Difficulty.HARD;
                case "normal" -> Difficulty.NORMAL;
                default -> GameSettings.getInstance().getDifficulty();
            };
        }
        return GameSettings.getInstance().getDifficulty();
    }

    public static boolean shouldStartAtBoss() {
        String prop = System.getProperty("dev.boss");
        if (prop != null && !prop.isBlank()) {
            return Boolean.parseBoolean(prop.trim());
        }
        return START_AT_BOSS;
    }

    public static LevelState createLevelState(GameScreen.LevelType type, Difficulty difficulty) {
        Difficulty diff = (difficulty != null) ? difficulty : GameSettings.getInstance().getDifficulty();
        if (type == null) return new TrainingRoomState();
        return switch (type) {
            case CHINESE_TEMPLE -> new ChineseTempleState(diff);
            case BATTLESHIP_BOSS -> new BattleshipBossState(diff);
            case PLAGUE_STREET -> new PlagueStreetState(diff);
            case GROTESQUE_HEART -> new GrotesqueHeartState(diff);
            case TRAINING_ROOM -> new TrainingRoomState();
        };
    }
}
