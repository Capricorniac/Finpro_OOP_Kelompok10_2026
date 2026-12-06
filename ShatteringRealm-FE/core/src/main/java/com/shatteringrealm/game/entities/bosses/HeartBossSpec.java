package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.systems.Difficulty;

// immutable external configuration for The Heart final boss
public class HeartBossSpec {
    private final EntitySprite sprite;
    private final EntitySprite chunkSprite;
    private final EntitySprite summonSprite;

    private final String displayName;
    private final float width;
    private final float height;
    private final int maxHp;

    private final float modeDuration;
    private final float phase2Threshold;

    private final float p1FireInterval;
    private final float p2FireInterval;
    private final int bulletDamage;
    private final int p1SpiralArms;
    private final int p2SpiralArms;
    private final int p1RingCount;
    private final int p2RingCount;

    private final float laserTelegraphDuration;
    private final float laserActiveDuration;
    private final float laserAngularSpeedDeg;
    private final int laserDamage;
    private final float laserLength;
    private final float laserHalfWidth;

    private final int p1SummonCount;
    private final int p2SummonCount;
    private final int maxActiveSummons;
    private final float p1ChunkInterval;
    private final float p2ChunkInterval;
    private final int chunkDamage;
    private final float chunkBlastRadius;

    private final Color primaryColor;
    private final Color accentColor;

    public HeartBossSpec(EntitySprite sprite, EntitySprite chunkSprite, EntitySprite summonSprite,
                         String displayName, float width, float height, int maxHp,
                         float modeDuration, float phase2Threshold,
                         float p1FireInterval, float p2FireInterval, int bulletDamage,
                         int p1SpiralArms, int p2SpiralArms, int p1RingCount, int p2RingCount,
                         float laserTelegraphDuration, float laserActiveDuration, float laserAngularSpeedDeg,
                         int laserDamage, float laserLength, float laserHalfWidth,
                         int p1SummonCount, int p2SummonCount, int maxActiveSummons,
                         float p1ChunkInterval, float p2ChunkInterval, int chunkDamage, float chunkBlastRadius,
                         Color primaryColor, Color accentColor) {
        this.sprite = (sprite != null) ? sprite : EntitySprite.none();
        this.chunkSprite = (chunkSprite != null) ? chunkSprite : EntitySprite.none();
        this.summonSprite = (summonSprite != null) ? summonSprite : EntitySprite.none();
        this.displayName = (displayName != null) ? displayName : "The Heart";
        this.width = Math.max(12f, width);
        this.height = Math.max(12f, height);
        this.maxHp = Math.max(1, maxHp);
        this.modeDuration = Math.max(1.0f, modeDuration);
        this.phase2Threshold = Math.max(0.05f, Math.min(0.95f, phase2Threshold));

        this.p1FireInterval = Math.max(0.12f, p1FireInterval);
        this.p2FireInterval = Math.max(0.10f, p2FireInterval);
        this.bulletDamage = Math.max(1, bulletDamage);
        this.p1SpiralArms = Math.max(2, p1SpiralArms);
        this.p2SpiralArms = Math.max(2, p2SpiralArms);
        this.p1RingCount = Math.max(4, p1RingCount);
        this.p2RingCount = Math.max(4, p2RingCount);

        this.laserTelegraphDuration = Math.max(0.2f, laserTelegraphDuration);
        this.laserActiveDuration = Math.max(0.5f, laserActiveDuration);
        this.laserAngularSpeedDeg = laserAngularSpeedDeg;
        this.laserDamage = Math.max(1, laserDamage);
        this.laserLength = Math.max(40f, laserLength);
        this.laserHalfWidth = Math.max(2f, laserHalfWidth);

        this.p1SummonCount = Math.max(1, p1SummonCount);
        this.p2SummonCount = Math.max(1, p2SummonCount);
        this.maxActiveSummons = Math.max(1, maxActiveSummons);
        this.p1ChunkInterval = Math.max(0.2f, p1ChunkInterval);
        this.p2ChunkInterval = Math.max(0.18f, p2ChunkInterval);
        this.chunkDamage = Math.max(1, chunkDamage);
        this.chunkBlastRadius = Math.max(8f, chunkBlastRadius);

        this.primaryColor = (primaryColor != null) ? primaryColor : new Color(0.68f, 0.10f, 0.16f, 1f);
        this.accentColor = (accentColor != null) ? accentColor : new Color(1.0f, 0.28f, 0.36f, 1f);
    }

    public static HeartBossSpec theHeart(Difficulty difficulty, EntitySprite sprite) {
        Difficulty d = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        int maxHp = switch (d) {
            case EASY -> 720;
            case HARD -> 1180;
            default -> 920;
        };
        float p1Fire = switch (d) {
            case EASY -> 0.62f;
            case HARD -> 0.40f;
            default -> 0.50f;
        };
        float p2Fire = switch (d) {
            case EASY -> 0.45f;
            case HARD -> 0.28f;
            default -> 0.36f;
        };
        int bulletDmg = switch (d) {
            case EASY -> 14;
            case HARD -> 20;
            default -> 16;
        };
        int p1Summons = (d == Difficulty.HARD) ? 3 : 2;
        int p2Summons = switch (d) {
            case EASY -> 3;
            case HARD -> 5;
            default -> 4;
        };
        float p1Chunk = switch (d) {
            case EASY -> 1.15f;
            case HARD -> 0.72f;
            default -> 0.90f;
        };
        float p2Chunk = switch (d) {
            case EASY -> 0.78f;
            case HARD -> 0.46f;
            default -> 0.60f;
        };
        int chunkDmg = switch (d) {
            case EASY -> 18;
            case HARD -> 26;
            default -> 22;
        };

        return new HeartBossSpec(
            sprite, EntitySprite.none(), EntitySprite.none(),
            "The Heart", 48f, 56f, maxHp,
            10.0f, 0.50f,
            p1Fire, p2Fire, bulletDmg,
            4, 6, 10, 14,
            1.15f, 3.2f, 38f, 22, 380f, 7f,
            p1Summons, p2Summons, 6,
            p1Chunk, p2Chunk, chunkDmg, 32f,
            new Color(0.68f, 0.10f, 0.16f, 1f),
            new Color(1.0f, 0.28f, 0.36f, 1f)
        );
    }

    public HeartBossSpec withSprite(EntitySprite sprite) {
        return new HeartBossSpec(sprite, chunkSprite, summonSprite, displayName, width, height, maxHp,
            modeDuration, phase2Threshold, p1FireInterval, p2FireInterval, bulletDamage,
            p1SpiralArms, p2SpiralArms, p1RingCount, p2RingCount,
            laserTelegraphDuration, laserActiveDuration, laserAngularSpeedDeg,
            laserDamage, laserLength, laserHalfWidth,
            p1SummonCount, p2SummonCount, maxActiveSummons,
            p1ChunkInterval, p2ChunkInterval, chunkDamage, chunkBlastRadius, primaryColor, accentColor);
    }

    public HeartBossSpec withMinionSprites(EntitySprite chunkSprite, EntitySprite summonSprite) {
        return new HeartBossSpec(sprite, chunkSprite, summonSprite, displayName, width, height, maxHp,
            modeDuration, phase2Threshold, p1FireInterval, p2FireInterval, bulletDamage,
            p1SpiralArms, p2SpiralArms, p1RingCount, p2RingCount,
            laserTelegraphDuration, laserActiveDuration, laserAngularSpeedDeg,
            laserDamage, laserLength, laserHalfWidth,
            p1SummonCount, p2SummonCount, maxActiveSummons,
            p1ChunkInterval, p2ChunkInterval, chunkDamage, chunkBlastRadius, primaryColor, accentColor);
    }

    public HeartBossSpec withMaxHp(int maxHp) {
        return new HeartBossSpec(sprite, chunkSprite, summonSprite, displayName, width, height, maxHp,
            modeDuration, phase2Threshold, p1FireInterval, p2FireInterval, bulletDamage,
            p1SpiralArms, p2SpiralArms, p1RingCount, p2RingCount,
            laserTelegraphDuration, laserActiveDuration, laserAngularSpeedDeg,
            laserDamage, laserLength, laserHalfWidth,
            p1SummonCount, p2SummonCount, maxActiveSummons,
            p1ChunkInterval, p2ChunkInterval, chunkDamage, chunkBlastRadius, primaryColor, accentColor);
    }

    public HeartBossSpec withModeDuration(float modeDuration) {
        return new HeartBossSpec(sprite, chunkSprite, summonSprite, displayName, width, height, maxHp,
            modeDuration, phase2Threshold, p1FireInterval, p2FireInterval, bulletDamage,
            p1SpiralArms, p2SpiralArms, p1RingCount, p2RingCount,
            laserTelegraphDuration, laserActiveDuration, laserAngularSpeedDeg,
            laserDamage, laserLength, laserHalfWidth,
            p1SummonCount, p2SummonCount, maxActiveSummons,
            p1ChunkInterval, p2ChunkInterval, chunkDamage, chunkBlastRadius, primaryColor, accentColor);
    }

    public EntitySprite getSprite() { return sprite; }
    public EntitySprite getChunkSprite() { return chunkSprite; }
    public EntitySprite getSummonSprite() { return summonSprite; }
    public String getDisplayName() { return displayName; }
    public float getWidth() { return width; }
    public float getHeight() { return height; }
    public int getMaxHp() { return maxHp; }
    public float getModeDuration() { return modeDuration; }
    public float getPhase2Threshold() { return phase2Threshold; }
    public float getP1FireInterval() { return p1FireInterval; }
    public float getP2FireInterval() { return p2FireInterval; }
    public int getBulletDamage() { return bulletDamage; }
    public int getP1SpiralArms() { return p1SpiralArms; }
    public int getP2SpiralArms() { return p2SpiralArms; }
    public int getP1RingCount() { return p1RingCount; }
    public int getP2RingCount() { return p2RingCount; }
    public float getLaserTelegraphDuration() { return laserTelegraphDuration; }
    public float getLaserActiveDuration() { return laserActiveDuration; }
    public float getLaserAngularSpeedDeg() { return laserAngularSpeedDeg; }
    public int getLaserDamage() { return laserDamage; }
    public float getLaserLength() { return laserLength; }
    public float getLaserHalfWidth() { return laserHalfWidth; }
    public int getP1SummonCount() { return p1SummonCount; }
    public int getP2SummonCount() { return p2SummonCount; }
    public int getMaxActiveSummons() { return maxActiveSummons; }
    public float getP1ChunkInterval() { return p1ChunkInterval; }
    public float getP2ChunkInterval() { return p2ChunkInterval; }
    public int getChunkDamage() { return chunkDamage; }
    public float getChunkBlastRadius() { return chunkBlastRadius; }
    public Color getPrimaryColor() { return primaryColor; }
    public Color getAccentColor() { return accentColor; }
}
