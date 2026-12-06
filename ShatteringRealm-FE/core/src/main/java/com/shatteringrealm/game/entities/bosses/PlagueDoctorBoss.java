package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.GameObject;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.patterns.projectile.HomingMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.LinearMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.ProjectileMovementStrategy;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// level 3 plague doctor boss: 5-spot teleporter, shadow mirrors, geometric center bursts, 2 phases
public class PlagueDoctorBoss extends CombatTarget {

    public enum AnchorSpot {
        GROUND_LEFT,
        GROUND_RIGHT,
        FLOAT_LEFT,
        FLOAT_RIGHT,
        CENTER
    }

    public enum BossState {
        IDLE,
        OUTER_ATTACKING,
        CENTER_BURST,
        CENTER_PUNISH,
        DEFEATED
    }

    public enum GeometricPattern {
        CIRCLE,
        TRIANGLE,
        SQUARE
    }

    private static final AnchorSpot[] OUTER_SPOTS = {
        AnchorSpot.GROUND_LEFT,
        AnchorSpot.GROUND_RIGHT,
        AnchorSpot.FLOAT_LEFT,
        AnchorSpot.FLOAT_RIGHT
    };

    // lightweight GameObject tracking the player center for Phase 2 homing projectiles
    private static class PlayerTracker extends GameObject {
        PlayerTracker(float x, float y) {
            super(x, y, 2f, 2f);
        }
        void sync(Player player) {
            if (player != null) {
                this.x = player.getX() - 1f;
                this.y = player.getY() + Player.HEIGHT * 0.5f - 1f;
                this.active = !player.isDead();
            }
        }
    }

    private final PlagueDoctorSpec spec;
    private final EntitySprite entitySprite;
    private final float arenaMinX;
    private final float arenaMaxX;
    private final float floorY;
    private final Random rng;
    private final PlayerTracker playerAnchor;

    private BossState bossState = BossState.IDLE;
    private AnchorSpot currentSpot = AnchorSpot.GROUND_RIGHT;
    private boolean phase2 = false;
    private boolean pendingPhase2Transition = false;

    private int outerAttackCursor = 0;
    private int outerAttacksDone = 0;
    private float outerCooldownTimer = 0.6f;

    private int centerBurstsDone = 0;
    private float burstTimer = 0f;
    private float punishTimer = 0f;
    private float castAnimTimer = 0f;

    private final List<PlagueMinion> pendingMinions = new ArrayList<>();
    private final List<PlagueSigil> pendingSigils = new ArrayList<>();
    private final List<DoctorShadow> pendingShadows = new ArrayList<>();

    public PlagueDoctorBoss(EntitySprite sprite, float floorY,
                            float arenaMinX, float arenaMaxX, Difficulty difficulty) {
        this(PlagueDoctorSpec.theDoctor(difficulty, sprite), floorY, arenaMinX, arenaMaxX);
    }

    public PlagueDoctorBoss(PlagueDoctorSpec spec, float floorY,
                            float arenaMinX, float arenaMaxX) {
        super(
            spotX(AnchorSpot.GROUND_RIGHT, arenaMinX, arenaMaxX,
                (spec != null ? spec : PlagueDoctorSpec.theDoctor(Difficulty.NORMAL, EntitySprite.none())).getWidth()),
            spotY(AnchorSpot.GROUND_RIGHT, floorY),
            (spec != null ? spec : PlagueDoctorSpec.theDoctor(Difficulty.NORMAL, EntitySprite.none())).getWidth(),
            (spec != null ? spec : PlagueDoctorSpec.theDoctor(Difficulty.NORMAL, EntitySprite.none())).getHeight(),
            (spec != null ? spec : PlagueDoctorSpec.theDoctor(Difficulty.NORMAL, EntitySprite.none())).getMaxHp(),
            (spec != null ? spec : PlagueDoctorSpec.theDoctor(Difficulty.NORMAL, EntitySprite.none())).getDisplayName()
        );
        this.spec = (spec != null) ? spec : PlagueDoctorSpec.theDoctor(Difficulty.NORMAL, EntitySprite.none());
        this.entitySprite = this.spec.getSprite();
        this.arenaMinX = arenaMinX;
        this.arenaMaxX = Math.max(arenaMinX + width + 80f, arenaMaxX);
        this.floorY = floorY;
        this.rng = new Random();
        this.playerAnchor = new PlayerTracker((arenaMinX + arenaMaxX) * 0.5f, floorY + 20f);
        this.facingRight = false;
    }

    public static float spotX(AnchorSpot spot, float arenaMinX, float arenaMaxX, float width) {
        if (spot == null) spot = AnchorSpot.GROUND_RIGHT;
        return switch (spot) {
            case GROUND_LEFT -> arenaMinX + 42f;
            case GROUND_RIGHT -> arenaMaxX - width - 42f;
            case FLOAT_LEFT -> arenaMinX + 75f;
            case FLOAT_RIGHT -> arenaMaxX - width - 75f;
            case CENTER -> (arenaMinX + arenaMaxX) * 0.5f - width * 0.5f;
        };
    }

    public static float spotY(AnchorSpot spot, float floorY) {
        if (spot == null) return floorY;
        return switch (spot) {
            case FLOAT_LEFT, FLOAT_RIGHT -> floorY + 88f;
            case CENTER -> floorY + 12f;
            default -> floorY;
        };
    }

    public void activate() {
        if (bossState == BossState.IDLE) {
            bossState = BossState.OUTER_ATTACKING;
            outerAttacksDone = 0;
            outerCooldownTimer = 0.75f;
        }
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        if (castAnimTimer > 0f) {
            castAnimTimer = Math.max(0f, castAnimTimer - dt);
        }
    }

    public void updateBoss(float dt, Player player, ProjectileManager pm, List<DoctorShadow> activeShadows) {
        if (!active || bossState == BossState.IDLE || bossState == BossState.DEFEATED) return;

        playerAnchor.sync(player);
        if (player != null) {
            facingRight = player.getX() >= getCenterX();
        }

        if (!phase2 && hp < maxHp * 0.5f) {
            enterPhase2();
        }

        switch (bossState) {
            case OUTER_ATTACKING -> updateOuterAttacking(dt, player, pm, activeShadows);
            case CENTER_BURST -> updateCenterBurst(dt, pm);
            case CENTER_PUNISH -> updateCenterPunish(dt, activeShadows);
            default -> {}
        }
    }

    private void enterPhase2() {
        phase2 = true;
        pendingPhase2Transition = true;
    }

    private void updateOuterAttacking(float dt, Player player, ProjectileManager pm,
                                      List<DoctorShadow> activeShadows) {
        outerCooldownTimer -= dt;
        if (outerCooldownTimer > 0f) return;

        int attackKind = outerAttackCursor % 3;
        outerAttackCursor++;
        executeOuterAttack(attackKind, player, pm);

        if (activeShadows != null) {
            for (DoctorShadow shadow : activeShadows) {
                if (shadow.isActive()) {
                    shadow.mirrorOuterAttack(
                        attackKind, phase2, player, playerAnchor, pm,
                        pendingMinions, pendingSigils, spec, rng
                    );
                }
            }
        }

        outerAttacksDone++;
        if (outerAttacksDone >= spec.getOuterAttacksPerCycle()) {
            teleportToCenter();
        } else {
            outerCooldownTimer = spec.getOuterAttackCooldown();
        }
    }

    private void executeOuterAttack(int attackKind, Player player, ProjectileManager pm) {
        castAnimTimer = 0.42f;
        float tx = (player != null) ? player.getX() : (arenaMinX + arenaMaxX) * 0.5f;
        float ty = (player != null) ? (player.getY() + Player.HEIGHT * 0.5f) : (floorY + 20f);

        if (attackKind == 0) {
            // Attack 1: magic volley passing through walls; only 1 projectile is parryable
            if (pm == null) return;
            int count = phase2 ? spec.getP2VolleyCount() : spec.getP1VolleyCount();
            int parryIdx = count / 2;
            float baseAngle = (float) Math.toDegrees(Math.atan2(ty - getCenterY(), tx - getCenterX()));
            float step = 14f;
            float start = baseAngle - ((count - 1) * step * 0.5f);
            float pSpeed = 155f;

            for (int i = 0; i < count; i++) {
                boolean canParry = (i == parryIdx);
                float angle = start + i * step;
                ProjectileMovementStrategy strat = phase2
                    ? new HomingMovementStrategy(playerAnchor, 110f, 3.0f, pSpeed)
                    : null;
                Projectile p = pm.spawnCustom(
                    getCenterX() - 4f, getCenterY() - 4f, 8f, 8f,
                    pSpeed, angle, 0f, 0f,
                    spec.getVolleyDamage(), 0, canParry, 1, 4.4f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                    false, this, strat
                );
                if (p != null) {
                    p.setDestructible(true);
                    p.setColor(canParry ? Color.GOLD : new Color(0.50f, 0.90f, 0.30f, 1f));
                }
            }
            AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_SHOOT, 0.60f, 0.10f, 0.96f, 1.12f);
        } else if (attackKind == 1) {
            // Attack 2: P1 summons dragon OR villager; P2 summons BOTH
            boolean spawnDragon = phase2 || rng.nextBoolean();
            boolean spawnVillager = phase2 || !spawnDragon;

            if (spawnDragon) {
                boolean fromLeft = rng.nextBoolean();
                float sx = fromLeft ? (arenaMinX - 24f) : (arenaMaxX + 24f);
                float sy = (player != null) ? Math.max(floorY + 6f, player.getY() + 6f) : (floorY + 28f);
                pendingMinions.add(new PlagueMinion(
                    PlagueMinion.Kind.INFECTED_DRAGON, spec.getDragonSprite(),
                    sx, sy, arenaMinX, arenaMaxX, floorY,
                    45, spec.getDragonDamage(), spec.getBleedFraction(), spec.getBleedDuration(), fromLeft
                ));
            }
            if (spawnVillager) {
                boolean fromLeft = rng.nextBoolean();
                float sx = fromLeft ? (arenaMinX + 18f) : (arenaMaxX - 34f);
                pendingMinions.add(new PlagueMinion(
                    PlagueMinion.Kind.INFECTED_VILLAGER, spec.getVillagerSprite(),
                    sx, floorY, arenaMinX, arenaMaxX, floorY,
                    spec.getVillagerHp(), spec.getVillagerDamage(),
                    spec.getBleedFraction(), spec.getBleedDuration(), fromLeft
                ));
            }
        } else {
            // Attack 3: conjure sigil at player's position
            pendingSigils.add(new PlagueSigil(
                tx, ty, spec.getSigilRadius(), spec.getSigilDamage(), spec.getSigilDelay(), true
            ));
        }
    }

    private void teleportToCenter() {
        moveToSpot(AnchorSpot.CENTER);
        bossState = BossState.CENTER_BURST;
        centerBurstsDone = 0;
        burstTimer = spec.getCenterBurstInterval();
    }

    private void updateCenterBurst(float dt, ProjectileManager pm) {
        burstTimer -= dt;
        if (burstTimer > 0f) return;

        fireGeometricBurst(pm);
        centerBurstsDone++;
        if (centerBurstsDone >= spec.getCenterBurstsPerCycle()) {
            bossState = BossState.CENTER_PUNISH;
            punishTimer = spec.getCenterPunishDuration();
        } else {
            burstTimer = spec.getCenterBurstInterval();
        }
    }

    private void fireGeometricBurst(ProjectileManager pm) {
        if (pm == null) return;
        castAnimTimer = 0.35f;
        GeometricPattern[] patterns = GeometricPattern.values();
        GeometricPattern pattern = patterns[rng.nextInt(patterns.length)];
        float baseRotDeg = rng.nextFloat() * 360f;
        float baseSpeed = 140f;

        if (pattern == GeometricPattern.CIRCLE) {
            int count = 12;
            float step = 360f / count;
            for (int i = 0; i < count; i++) {
                float angle = baseRotDeg + i * step;
                spawnCenterProjectile(pm, angle, baseSpeed, 10f);
            }
        } else {
            int sides = (pattern == GeometricPattern.TRIANGLE) ? 3 : 4;
            int perSide = 4;
            float sectorDeg = 360f / sides;
            for (int s = 0; s < sides; s++) {
                float a0 = (float) Math.toRadians(baseRotDeg + s * sectorDeg);
                float a1 = (float) Math.toRadians(baseRotDeg + (s + 1) * sectorDeg);
                float vx0 = (float) Math.cos(a0);
                float vy0 = (float) Math.sin(a0);
                float vx1 = (float) Math.cos(a1);
                float vy1 = (float) Math.sin(a1);

                for (int k = 0; k < perSide; k++) {
                    float t = (float) k / perSide;
                    float ex = vx0 + (vx1 - vx0) * t;
                    float ey = vy0 + (vy1 - vy0) * t;
                    float len = Math.max(0.25f, (float) Math.hypot(ex, ey));
                    float angle = (float) Math.toDegrees(Math.atan2(ey, ex));
                    spawnCenterProjectile(pm, angle, baseSpeed * len, 10f * len);
                }
            }
        }
        AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_SHOOT, 0.66f, 0.12f, 0.82f, 0.96f);
    }

    private void spawnCenterProjectile(ProjectileManager pm, float angleDeg, float speed, float offsetRadius) {
        float rad = (float) Math.toRadians(angleDeg);
        float sx = getCenterX() + (float) Math.cos(rad) * offsetRadius - 3.5f;
        float sy = getCenterY() + (float) Math.sin(rad) * offsetRadius - 3.5f;
        ProjectileMovementStrategy strat = phase2
            ? new HomingMovementStrategy(playerAnchor, 85f, 2.2f, Math.max(155f, speed))
            : new LinearMovementStrategy();
        Projectile p = pm.spawnCustom(
            sx, sy, 7f, 7f,
            speed, angleDeg, 0f, 0f,
            spec.getVolleyDamage(), 0, false, 1, 4.2f,
            WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
            false, this, strat
        );
        if (p != null) {
            p.setDestructible(true);
            p.setColor(phase2 ? new Color(0.85f, 0.30f, 0.90f, 1f) : new Color(0.50f, 0.90f, 0.30f, 1f));
        }
    }

    private void updateCenterPunish(float dt, List<DoctorShadow> activeShadows) {
        punishTimer -= dt;
        if (punishTimer <= 0f) {
            AnchorSpot nextSpot = pickNextOuterSpot(currentSpot);
            moveToSpot(nextSpot);
            repositionShadows(activeShadows);
            bossState = BossState.OUTER_ATTACKING;
            outerAttacksDone = 0;
            outerCooldownTimer = spec.getOuterAttackCooldown();
        }
    }

    private AnchorSpot pickNextOuterSpot(AnchorSpot avoid) {
        List<AnchorSpot> choices = new ArrayList<>();
        for (AnchorSpot s : OUTER_SPOTS) {
            if (s != avoid) choices.add(s);
        }
        return choices.get(rng.nextInt(choices.size()));
    }

    private void moveToSpot(AnchorSpot spot) {
        this.currentSpot = spot;
        this.x = spotX(spot, arenaMinX, arenaMaxX, width);
        this.y = spotY(spot, floorY);
    }

    private void repositionShadows(List<DoctorShadow> activeShadows) {
        if (activeShadows == null || activeShadows.isEmpty()) return;
        List<AnchorSpot> available = new ArrayList<>();
        for (AnchorSpot s : OUTER_SPOTS) {
            if (s != currentSpot) available.add(s);
        }
        int idx = 0;
        for (DoctorShadow shadow : activeShadows) {
            if (!shadow.isActive()) continue;
            AnchorSpot spot = available.get(idx % available.size());
            shadow.moveToSpot(spot);
            idx++;
        }
    }

    // called when a real Doctor sigil explodes and hits the player
    public void onSigilHitPlayer(List<DoctorShadow> activeShadows) {
        int currentCount = 0;
        List<AnchorSpot> used = new ArrayList<>();
        used.add(currentSpot);
        if (activeShadows != null) {
            for (DoctorShadow s : activeShadows) {
                if (s.isActive()) {
                    currentCount++;
                    used.add(s.getAnchorSpot());
                }
            }
        }
        for (DoctorShadow s : pendingShadows) {
            currentCount++;
            used.add(s.getAnchorSpot());
        }

        int maxAllowed = spec.getMaxShadows();
        int toSpawn = phase2 ? Math.max(0, maxAllowed - currentCount) : (currentCount < maxAllowed ? 1 : 0);
        for (int i = 0; i < toSpawn; i++) {
            AnchorSpot spot = pickSpotForShadow(used);
            used.add(spot);
            pendingShadows.add(new DoctorShadow(
                spec.getShadowSprite(), spot, arenaMinX, arenaMaxX, floorY, width, height
            ));
        }
    }

    private AnchorSpot pickSpotForShadow(List<AnchorSpot> used) {
        for (AnchorSpot s : OUTER_SPOTS) {
            if (!used.contains(s)) return s;
        }
        for (AnchorSpot s : OUTER_SPOTS) {
            if (s != currentSpot) return s;
        }
        return AnchorSpot.FLOAT_RIGHT;
    }

    @Override
    public HitResult receiveHit(int damage) {
        HitResult res = super.receiveHit(damage);
        if (res.hit && !res.immune) {
            if (res.destroyed) {
                bossState = BossState.DEFEATED;
            } else if (!phase2 && hp < maxHp * 0.5f) {
                enterPhase2();
            }
        }
        return res;
    }

    public boolean consumePendingPhase2Transition() {
        if (!pendingPhase2Transition) return false;
        pendingPhase2Transition = false;
        return true;
    }

    public List<PlagueMinion> drainSpawnedMinions() {
        if (pendingMinions.isEmpty()) return List.of();
        List<PlagueMinion> out = new ArrayList<>(pendingMinions);
        pendingMinions.clear();
        return out;
    }

    public List<PlagueSigil> drainSpawnedSigils() {
        if (pendingSigils.isEmpty()) return List.of();
        List<PlagueSigil> out = new ArrayList<>(pendingSigils);
        pendingSigils.clear();
        return out;
    }

    public List<DoctorShadow> drainSpawnedShadows() {
        if (pendingShadows.isEmpty()) return List.of();
        List<DoctorShadow> out = new ArrayList<>(pendingShadows);
        pendingShadows.clear();
        return out;
    }

    @Override
    public boolean countsAsEnemyKill() { return true; }

    @Override
    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    @Override
    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion region;
        if (bossState == BossState.CENTER_PUNISH) {
            region = entitySprite.resolveVariantAnimated("_punish", 2, stateTime, 4.5f);
        } else if (bossState == BossState.CENTER_BURST) {
            region = entitySprite.resolveVariantAnimated("_burst", 2, stateTime, 7.5f);
        } else if (castAnimTimer > 0f) {
            region = entitySprite.resolveVariantAnimated("_cast", 2, stateTime, 8f);
        } else {
            region = entitySprite.resolveAnimated(stateTime, 4f);
        }
        if (region == null) {
            region = entitySprite.resolveAnimated(stateTime, 4f);
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        boolean floating = bossState == BossState.CENTER_BURST
            || currentSpot == AnchorSpot.FLOAT_LEFT
            || currentSpot == AnchorSpot.FLOAT_RIGHT;
        float hoverBob = floating ? (float) Math.sin(stateTime * 4.2f) * 3f : 0f;
        float drawW = 66f;
        float drawH = 66f;
        float centerX = dx + width * 0.5f;
        float drawX = facingRight ? (centerX - drawW * 0.5f) : (centerX + drawW * 0.5f);
        float flipW = facingRight ? drawW : -drawW;
        float drawY = y - 2f + hoverBob;

        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else if (bossState == BossState.CENTER_PUNISH) {
            float gPulse = 0.92f + 0.08f * (float) Math.sin(stateTime * 8f);
            batch.setColor(1f, gPulse, 0.62f, 1f);
        } else if (phase2) {
            batch.setColor(1f, 0.80f, 1f, 1f);
        }
        batch.draw(region, drawX, drawY, flipW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;

        if (bossState == BossState.CENTER_PUNISH) {
            sr.setColor(Color.GOLD);
            sr.rect(dx - 3f, y - 2f, width + 6f, height + 5f);
        } else if (phase2) {
            sr.setColor(spec.getAccentColor());
            sr.rect(dx - 2f, y - 1f, width + 4f, height + 3f);
        }

        // dark plague cloak & brimmed hat + beaked mask
        sr.setColor(flash ? Color.WHITE : spec.getPrimaryColor());
        sr.rect(dx, y, width, height * 0.78f);
        sr.setColor(flash ? Color.WHITE : new Color(0.10f, 0.10f, 0.14f, 1f));
        sr.rect(dx - 4f, y + height * 0.76f, width + 8f, 4f);
        sr.rect(dx + 4f, y + height * 0.80f, width - 8f, height * 0.16f);

        // white plague doctor beak mask & glowing green eyes
        sr.setColor(flash ? Color.WHITE : new Color(0.88f, 0.86f, 0.78f, 1f));
        float beakX = facingRight ? (dx + width - 2f) : (dx - 9f);
        sr.rect(beakX, y + height * 0.62f, 11f, 5f);
        sr.setColor(flash ? Color.WHITE : spec.getAccentColor());
        float eyeX = facingRight ? (dx + width - 6f) : (dx + 2f);
        sr.rect(eyeX, y + height * 0.65f, 4f, 3f);
    }

    public BossState getBossState() { return bossState; }
    public AnchorSpot getCurrentSpot() { return currentSpot; }
    public boolean isPhase2() { return phase2; }
    public boolean isDefeated() { return bossState == BossState.DEFEATED; }
    public float getPunishTimer() { return punishTimer; }
    public int getOuterAttacksDone() { return outerAttacksDone; }
    public int getCenterBurstsDone() { return centerBurstsDone; }
    public PlagueDoctorSpec getSpec() { return spec; }
    public EntitySprite getEntitySprite() { return entitySprite; }
}
