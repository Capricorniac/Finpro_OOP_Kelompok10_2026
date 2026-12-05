package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.systems.Difficulty;

// immutable external configuration for multi-phase bosses (sprites + combat/phase stats)
public class BossSpec {
    private final EntitySprite sprite;
    private final EntitySprite summonSprite;
    private final EntitySprite strikeSprite;
    private final String displayName;
    private final float width;
    private final float height;
    private final int maxHp;

    private final float moveSpeed;
    private final float floatSpeed;
    private final float phase2FloatOffset;

    private final int meleeDamage;
    private final int rangedDamage;
    private final int phase2SlashDamage;
    private final int fallingStrikeDamage;
    private final int summonDamage;

    private final float phase1TimeLimit;
    private final float vulnerableTimeLimit;
    private final float vulnerableDamageFraction;

    private final int summonCooldownMoves;
    private final int summonsPerSide;
    private final int phase2AttacksPerCycle;
    private final float phase2AttackCadence;
    private final int fallingStoneCount;

    private final Color primaryColor;
    private final Color accentColor;

    public BossSpec(EntitySprite sprite, EntitySprite summonSprite, EntitySprite strikeSprite,
                    String displayName, float width, float height, int maxHp,
                    float moveSpeed, float floatSpeed, float phase2FloatOffset,
                    int meleeDamage, int rangedDamage, int phase2SlashDamage,
                    int fallingStrikeDamage, int summonDamage,
                    float phase1TimeLimit, float vulnerableTimeLimit, float vulnerableDamageFraction,
                    int summonCooldownMoves, int summonsPerSide,
                    int phase2AttacksPerCycle, float phase2AttackCadence, int fallingStoneCount,
                    Color primaryColor, Color accentColor) {
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.summonSprite = (summonSprite != null) ? summonSprite : EntitySprite.none();
        this.strikeSprite = (strikeSprite != null) ? strikeSprite : EntitySprite.none();
        this.displayName = (displayName != null) ? displayName : "Boss";
        this.width = Math.max(8f, width);
        this.height = Math.max(8f, height);
        this.maxHp = Math.max(1, maxHp);

        this.moveSpeed = Math.max(0f, moveSpeed);
        this.floatSpeed = Math.max(0f, floatSpeed);
        this.phase2FloatOffset = Math.max(0f, phase2FloatOffset);

        this.meleeDamage = Math.max(1, meleeDamage);
        this.rangedDamage = Math.max(1, rangedDamage);
        this.phase2SlashDamage = Math.max(1, phase2SlashDamage);
        this.fallingStrikeDamage = Math.max(1, fallingStrikeDamage);
        this.summonDamage = Math.max(1, summonDamage);

        this.phase1TimeLimit = Math.max(1f, phase1TimeLimit);
        this.vulnerableTimeLimit = Math.max(0.2f, vulnerableTimeLimit);
        this.vulnerableDamageFraction = Math.max(0.01f, Math.min(1f, vulnerableDamageFraction));

        this.summonCooldownMoves = Math.max(1, summonCooldownMoves);
        this.summonsPerSide = Math.max(1, summonsPerSide);
        this.phase2AttacksPerCycle = Math.max(1, phase2AttacksPerCycle);
        this.phase2AttackCadence = Math.max(0.1f, phase2AttackCadence);
        this.fallingStoneCount = Math.max(1, fallingStoneCount);

        this.primaryColor = (primaryColor != null) ? primaryColor : new Color(0.68f, 0.14f, 0.18f, 1f);
        this.accentColor = (accentColor != null) ? accentColor : Color.GOLD;
    }

    public static BossSpec erlangShen(Difficulty difficulty, EntitySprite sprite) {
        Difficulty d = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        int hp = switch (d) {
            case EASY -> 480;
            case HARD -> 760;
            default -> 600;
        };
        int summonsPerSide = switch (d) {
            case EASY -> 1;
            case HARD -> 3;
            default -> 2;
        };
        int attacksPerCycle = switch (d) {
            case HARD -> 6;
            case NORMAL -> 5;
            default -> 4;
        };
        float cadence = switch (d) {
            case EASY -> 1.85f;
            case HARD -> 1.35f;
            default -> 1.60f;
        };
        int stoneCount = switch (d) {
            case EASY -> 3;
            case HARD -> 5;
            default -> 4;
        };
        return new BossSpec(
            sprite, EntitySprite.none(), EntitySprite.none(),
            "Erlang Shen", 26f, 44f, hp,
            110f, 54f, 135f,
            20, 20, 18, 20, 14,
            600f, 5.0f, 0.125f,
            5, summonsPerSide,
            attacksPerCycle, cadence, stoneCount,
            new Color(0.68f, 0.14f, 0.18f, 1f), Color.GOLD
        );
    }

    public BossSpec withSprite(EntitySprite sprite) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withSpriteKey(String spriteKey) {
        return withSprite(EntitySprite.ofKey(spriteKey));
    }

    public BossSpec withSummonSprite(EntitySprite summonSprite) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withStrikeSprite(EntitySprite strikeSprite) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withName(String displayName) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withSize(float width, float height) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withMaxHp(int maxHp) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withSpeeds(float moveSpeed, float floatSpeed, float phase2FloatOffset) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withDamages(int meleeDamage, int rangedDamage, int phase2SlashDamage,
                                int fallingStrikeDamage, int summonDamage) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withPhase1TimeLimit(float phase1TimeLimit) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withVulnerableWindow(float vulnerableTimeLimit, float vulnerableDamageFraction) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withSummonRules(int summonCooldownMoves, int summonsPerSide) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withPhase2Cycle(int phase2AttacksPerCycle, float phase2AttackCadence, int fallingStoneCount) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public BossSpec withColors(Color primaryColor, Color accentColor) {
        return new BossSpec(sprite, summonSprite, strikeSprite, displayName, width, height, maxHp,
            moveSpeed, floatSpeed, phase2FloatOffset, meleeDamage, rangedDamage, phase2SlashDamage,
            fallingStrikeDamage, summonDamage, phase1TimeLimit, vulnerableTimeLimit, vulnerableDamageFraction,
            summonCooldownMoves, summonsPerSide, phase2AttacksPerCycle, phase2AttackCadence, fallingStoneCount,
            primaryColor, accentColor);
    }

    public EntitySprite getSprite() { return sprite; }
    public EntitySprite getSummonSprite() { return summonSprite; }
    public EntitySprite getStrikeSprite() { return strikeSprite; }
    public String getDisplayName() { return displayName; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getMaxHp() { return maxHp; }
    public float getMoveSpeed() { return moveSpeed; }
    public float getFloatSpeed() { return floatSpeed; }
    public float getPhase2FloatOffset() { return phase2FloatOffset; }
    public int getMeleeDamage() { return meleeDamage; }
    public int getRangedDamage() { return rangedDamage; }
    public int getPhase2SlashDamage() { return phase2SlashDamage; }
    public int getFallingStrikeDamage() { return fallingStrikeDamage; }
    public int getSummonDamage() { return summonDamage; }
    public float getPhase1TimeLimit() { return phase1TimeLimit; }
    public float getVulnerableTimeLimit() { return vulnerableTimeLimit; }
    public float getVulnerableDamageFraction() { return vulnerableDamageFraction; }
    public int getSummonCooldownMoves() { return summonCooldownMoves; }
    public int getSummonsPerSide() { return summonsPerSide; }
    public int getPhase2AttacksPerCycle() { return phase2AttacksPerCycle; }
    public float getPhase2AttackCadence() { return phase2AttackCadence; }
    public int getFallingStoneCount() { return fallingStoneCount; }
    public Color getPrimaryColor() { return primaryColor; }
    public Color getAccentColor() { return accentColor; }
}
