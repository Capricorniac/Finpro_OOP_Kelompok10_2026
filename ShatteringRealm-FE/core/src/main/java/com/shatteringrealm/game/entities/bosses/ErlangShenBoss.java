package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.hazards.FallingStrikeSpec;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// chinese temple boss Erlang Shen configured via external BossSpec
public class ErlangShenBoss extends CombatTarget {

    public enum Phase {
        IDLE,
        PHASE_1,
        PHASE_2_INVULNERABLE,
        PHASE_2_VULNERABLE,
        DEFEATED
    }

    private enum P1Action {
        CHOOSE,
        MELEE_APPROACH,
        MELEE_TELEGRAPH,
        MELEE_STRIKE,
        RANGED_POSITION,
        RANGED_TELEGRAPH,
        SUMMON_MOVE_CENTER,
        SUMMON_CAST,
        SUMMON_RETREAT,
        RECOVER
    }

    private final BossSpec spec;
    private final EntitySprite entitySprite;
    private final float arenaMinX;
    private final float arenaMaxX;
    private final float floorY;
    private final Random rng;

    private Phase phase = Phase.IDLE;
    private P1Action p1Action = P1Action.CHOOSE;
    private float phase1Elapsed = 0f;
    private float actionTimer = 0f;
    private float targetX;
    private boolean collidable = true;
    private boolean pendingPhase2Transition = false;

    // phase 1 tracking (summon allowed once every summonCooldownMoves)
    private int movesSinceSummon = 3;
    private int p1AttackCursor = 0;
    private boolean meleeHitDealt = false;
    private final Rectangle meleeHitbox = new Rectangle();

    // phase 2 tracking
    private boolean floatMovingRight = true;
    private int p2AttackCursor = 0;
    private int attacksThisCycle = 0;
    private float p2AttackTimer = 0.8f;
    private float vulnerableTimer = 0f;
    private int vulnerableDamageTaken = 0;
    private final int vulnerableDamageCap;

    private final List<ShadowClone> pendingClones = new ArrayList<>();
    private final List<FallingStrikeHazard> pendingStrikes = new ArrayList<>();

    public ErlangShenBoss(EntitySprite sprite, float x, float floorY,
                          float arenaMinX, float arenaMaxX, Difficulty difficulty) {
        this(BossSpec.erlangShen(difficulty, sprite), x, floorY, arenaMinX, arenaMaxX);
    }

    public ErlangShenBoss(BossSpec spec, float x, float floorY,
                          float arenaMinX, float arenaMaxX) {
        super(
            x, floorY,
            (spec != null ? spec : BossSpec.erlangShen(Difficulty.NORMAL, EntitySprite.none())).getWidth(),
            (spec != null ? spec : BossSpec.erlangShen(Difficulty.NORMAL, EntitySprite.none())).getHeight(),
            (spec != null ? spec : BossSpec.erlangShen(Difficulty.NORMAL, EntitySprite.none())).getMaxHp(),
            (spec != null ? spec : BossSpec.erlangShen(Difficulty.NORMAL, EntitySprite.none())).getDisplayName()
        );
        this.spec = (spec != null) ? spec : BossSpec.erlangShen(Difficulty.NORMAL, EntitySprite.none());
        this.entitySprite = this.spec.getSprite();
        this.arenaMinX = arenaMinX;
        this.arenaMaxX = Math.max(arenaMinX + width + 80f, arenaMaxX);
        this.floorY = floorY;
        this.rng = new Random();
        this.vulnerableDamageCap = Math.max(1, Math.round(maxHp * this.spec.getVulnerableDamageFraction()));
        this.facingRight = false;
    }

    public void activate() {
        if (phase == Phase.IDLE) {
            phase = Phase.PHASE_1;
            p1Action = P1Action.CHOOSE;
            actionTimer = 0.5f;
        }
    }

    public void updateBoss(float dt, Player player, ProjectileManager pm) {
        if (!active || phase == Phase.IDLE || phase == Phase.DEFEATED) return;

        if (phase == Phase.PHASE_1) {
            phase1Elapsed += dt;
            if (hp <= maxHp * 0.5f || phase1Elapsed >= spec.getPhase1TimeLimit()) {
                enterPhase2();
                return;
            }
            updatePhase1(dt, player, pm);
        } else if (phase == Phase.PHASE_2_INVULNERABLE) {
            updatePhase2Invulnerable(dt, player, pm);
        } else if (phase == Phase.PHASE_2_VULNERABLE) {
            updatePhase2Vulnerable(dt);
        }
    }

    // phase 1 AI

    private void updatePhase1(float dt, Player player, ProjectileManager pm) {
        float moveSpeed = spec.getMoveSpeed();
        switch (p1Action) {
            case CHOOSE -> {
                actionTimer -= dt;
                if (actionTimer > 0f) return;
                chooseNextP1Action(player);
            }
            case MELEE_APPROACH -> {
                if (player == null) { p1Action = P1Action.CHOOSE; return; }
                float dx = player.getX() - getCenterX();
                facingRight = dx >= 0f;
                if (Math.abs(dx) <= 36f) {
                    p1Action = P1Action.MELEE_TELEGRAPH;
                    actionTimer = 0.38f;
                } else {
                    moveHorizontallyToward(player.getX() - width * 0.5f, moveSpeed, dt);
                }
            }
            case MELEE_TELEGRAPH -> {
                actionTimer -= dt;
                if (actionTimer <= 0f) {
                    p1Action = P1Action.MELEE_STRIKE;
                    actionTimer = 0.18f;
                    meleeHitDealt = false;
                }
            }
            case MELEE_STRIKE -> {
                actionTimer -= dt;
                if (actionTimer <= 0f) {
                    movesSinceSummon++;
                    p1Action = P1Action.RECOVER;
                    actionTimer = 0.55f;
                }
            }
            case RANGED_POSITION -> {
                if (moveHorizontallyToward(targetX, moveSpeed * 1.15f, dt)) {
                    if (player != null) {
                        facingRight = player.getX() >= getCenterX();
                    }
                    p1Action = P1Action.RANGED_TELEGRAPH;
                    actionTimer = 0.55f;
                }
            }
            case RANGED_TELEGRAPH -> {
                if (player != null) {
                    facingRight = player.getX() >= getCenterX();
                }
                actionTimer -= dt;
                if (actionTimer <= 0f) {
                    firePhase1Shockwave(pm);
                    movesSinceSummon++;
                    p1Action = P1Action.RECOVER;
                    actionTimer = 0.65f;
                }
            }
            case SUMMON_MOVE_CENTER -> {
                invulnerable = true;
                collidable = false;
                if (moveHorizontallyToward(targetX, moveSpeed * 1.25f, dt)) {
                    p1Action = P1Action.SUMMON_CAST;
                    actionTimer = 0.55f;
                }
            }
            case SUMMON_CAST -> {
                actionTimer -= dt;
                if (actionTimer <= 0f) {
                    spawnPhase1Shadows();
                    movesSinceSummon = 0;
                    targetX = chooseEdgeX(rng.nextBoolean());
                    p1Action = P1Action.SUMMON_RETREAT;
                }
            }
            case SUMMON_RETREAT -> {
                if (moveHorizontallyToward(targetX, moveSpeed * 1.25f, dt)) {
                    invulnerable = false;
                    collidable = true;
                    if (player != null) {
                        facingRight = player.getX() >= getCenterX();
                    }
                    p1Action = P1Action.RECOVER;
                    actionTimer = 0.60f;
                }
            }
            case RECOVER -> {
                actionTimer -= dt;
                if (actionTimer <= 0f) {
                    p1Action = P1Action.CHOOSE;
                }
            }
        }
    }

    private void chooseNextP1Action(Player player) {
        if (movesSinceSummon >= spec.getSummonCooldownMoves()) {
            targetX = (arenaMinX + arenaMaxX) * 0.5f - width * 0.5f;
            invulnerable = true;
            collidable = false;
            p1Action = P1Action.SUMMON_MOVE_CENTER;
            return;
        }

        boolean chooseRanged = (p1AttackCursor % 2 == 1);
        p1AttackCursor++;

        if (chooseRanged) {
            boolean goLeft = (player != null) ? (player.getX() > (arenaMinX + arenaMaxX) * 0.5f) : rng.nextBoolean();
            targetX = chooseEdgeX(goLeft);
            p1Action = P1Action.RANGED_POSITION;
        } else {
            p1Action = P1Action.MELEE_APPROACH;
        }
    }

    private float chooseEdgeX(boolean leftSide) {
        return leftSide ? (arenaMinX + 26f) : (arenaMaxX - width - 26f);
    }

    private boolean moveHorizontallyToward(float destX, float moveSpeed, float dt) {
        float clampedDest = Math.max(arenaMinX + 12f, Math.min(arenaMaxX - width - 12f, destX));
        float diff = clampedDest - x;
        if (Math.abs(diff) <= moveSpeed * dt) {
            x = clampedDest;
            return true;
        }
        float dir = Math.signum(diff);
        facingRight = dir > 0f;
        x += dir * moveSpeed * dt;
        return false;
    }

    private void firePhase1Shockwave(ProjectileManager pm) {
        if (pm == null) return;
        float dirAngle = facingRight ? 0f : 180f;
        float spawnX = facingRight ? (x + width) : (x - 14f);
        pm.spawnCustom(
            spawnX, floorY + 2f, 14f, 18f,
            195f, dirAngle, 0f, -15f,
            spec.getRangedDamage(), -1, false, 2, 2.4f,
            WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
            false, this, null
        );
        AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_SHOOT, 0.68f, 0.10f, 0.78f, 0.90f);
    }

    private void spawnPhase1Shadows() {
        int countPerSide = spec.getSummonsPerSide();
        int dmg = spec.getSummonDamage();
        EntitySprite cloneSprite = spec.getSummonSprite();
        for (int i = 0; i < countPerSide; i++) {
            float offset = i * 18f;
            pendingClones.add(new ShadowClone(
                ShadowClone.Mode.GROUND_MELEE, cloneSprite,
                arenaMinX + 12f + offset, floorY, arenaMinX, arenaMaxX, floorY, true, dmg, dmg
            ));
            pendingClones.add(new ShadowClone(
                ShadowClone.Mode.GROUND_MELEE, cloneSprite,
                arenaMaxX - 28f - offset, floorY, arenaMinX, arenaMaxX, floorY, false, dmg, dmg
            ));
        }
    }

    // phase 2 transition & AI

    public void forceEnterPhase2ForTest() {
        enterPhase2();
    }

    private void enterPhase2() {
        phase = Phase.PHASE_2_INVULNERABLE;
        invulnerable = true;
        collidable = true;
        telegraphClear();
        pendingPhase2Transition = true;
        attacksThisCycle = 0;
        p2AttackCursor = 0;
        p2AttackTimer = 0.75f;
        y = floorY + spec.getPhase2FloatOffset();
    }

    private void telegraphClear() {
        p1Action = P1Action.CHOOSE;
        actionTimer = 0f;
        meleeHitDealt = false;
    }

    private void updatePhase2Invulnerable(float dt, Player player, ProjectileManager pm) {
        invulnerable = true;
        float leftLimit = arenaMinX + 44f;
        float rightLimit = arenaMaxX - width - 44f;
        float floatSpeed = spec.getFloatSpeed();
        if (floatMovingRight) {
            x += floatSpeed * dt;
            if (x >= rightLimit) {
                x = rightLimit;
                floatMovingRight = false;
            }
        } else {
            x -= floatSpeed * dt;
            if (x <= leftLimit) {
                x = leftLimit;
                floatMovingRight = true;
            }
        }
        float targetFloatY = floorY + spec.getPhase2FloatOffset() + (float) Math.sin(stateTime * 2.2f) * 6f;
        y += (targetFloatY - y) * Math.min(1f, dt * 6f);
        if (player != null) {
            facingRight = player.getX() >= getCenterX();
        }

        p2AttackTimer -= dt;
        if (p2AttackTimer <= 0f) {
            executePhase2Attack(player, pm);
            attacksThisCycle++;
            if (attacksThisCycle >= spec.getPhase2AttacksPerCycle()) {
                enterPhase2Vulnerable();
            } else {
                p2AttackTimer = spec.getPhase2AttackCadence();
            }
        }
    }

    private void executePhase2Attack(Player player, ProjectileManager pm) {
        int kind = p2AttackCursor % 3;
        p2AttackCursor++;

        if (kind == 0) {
            if (pm != null) {
                float slashY = floorY + 14f;
                int slashDmg = spec.getPhase2SlashDamage();
                pm.spawnCustom(
                    arenaMinX + 8f, slashY, 16f, 12f,
                    165f, 0f, 0f, 0f,
                    slashDmg, 0, true, 1, 4.5f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                    false, this, null
                );
                pm.spawnCustom(
                    arenaMaxX - 24f, slashY, 16f, 12f,
                    165f, 180f, 0f, 0f,
                    slashDmg, 0, true, 1, 4.5f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.BULLET,
                    false, this, null
                );
                AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_SHOOT, 0.65f, 0.10f, 0.92f, 1.06f);
            }
        } else if (kind == 1) {
            int dmg = spec.getSummonDamage();
            EntitySprite cloneSprite = spec.getSummonSprite();
            pendingClones.add(new ShadowClone(
                ShadowClone.Mode.W_SWEEP, cloneSprite,
                arenaMinX, floorY + 125f, arenaMinX, arenaMaxX, floorY, true, dmg, dmg
            ));
            pendingClones.add(new ShadowClone(
                ShadowClone.Mode.W_SWEEP, cloneSprite,
                arenaMaxX - 16f, floorY + 125f, arenaMinX, arenaMaxX, floorY, false, dmg, dmg
            ));
        } else {
            int count = spec.getFallingStoneCount();
            float usableW = Math.max(80f, (arenaMaxX - arenaMinX) - 64f);
            for (int i = 0; i < count; i++) {
                float sx;
                if (i == 0 && player != null) {
                    sx = Math.max(arenaMinX + 24f, Math.min(arenaMaxX - 24f, player.getX()));
                } else {
                    float frac = (float) i / Math.max(1, count - 1);
                    sx = arenaMinX + 32f + frac * usableW;
                }
                FallingStrikeSpec stoneSpec = FallingStrikeSpec.defaultStrike(spec.getStrikeSprite())
                    .withTiming(1.1f, 520f, floorY + 340f)
                    .withBlastRadius(34f)
                    .withDamage(spec.getFallingStrikeDamage())
                    .withColor(Color.LIGHT_GRAY);
                pendingStrikes.add(new FallingStrikeHazard(stoneSpec, sx, floorY));
            }
        }
    }

    private void enterPhase2Vulnerable() {
        phase = Phase.PHASE_2_VULNERABLE;
        invulnerable = false;
        vulnerableTimer = 0f;
        vulnerableDamageTaken = 0;
        y = floorY + 8f;
    }

    private void updatePhase2Vulnerable(float dt) {
        y += (floorY - y) * Math.min(1f, dt * 8f);
        vulnerableTimer += dt;
        if (vulnerableDamageTaken >= vulnerableDamageCap || vulnerableTimer >= spec.getVulnerableTimeLimit()) {
            phase = Phase.PHASE_2_INVULNERABLE;
            invulnerable = true;
            attacksThisCycle = 0;
            p2AttackTimer = 0.85f;
        }
    }

    @Override
    public HitResult receiveHit(int damage) {
        HitResult res = super.receiveHit(damage);
        if (res.hit && !res.immune) {
            if (phase == Phase.PHASE_2_VULNERABLE && res.damageDealt > 0) {
                vulnerableDamageTaken += res.damageDealt;
            }
            if (res.destroyed) {
                phase = Phase.DEFEATED;
            } else if (phase == Phase.PHASE_1 && hp <= maxHp * 0.5f) {
                enterPhase2();
            }
        }
        return res;
    }

    // parried/reflected projectiles can harm Erlang Shen during Phase 2 invulnerability
    public HitResult receiveReflectedHit(int damage) {
        if (!active || damage <= 0) {
            return new HitResult(false, false, 0, false);
        }
        boolean wasInvuln = this.invulnerable;
        if (phase == Phase.PHASE_2_INVULNERABLE) {
            this.invulnerable = false;
        }
        HitResult res = super.receiveHit(damage);
        if (phase == Phase.PHASE_2_INVULNERABLE && active) {
            this.invulnerable = wasInvuln;
        }
        if (res.destroyed) {
            phase = Phase.DEFEATED;
        }
        return res;
    }

    public Rectangle getMeleeHitbox() {
        if (!active || phase != Phase.PHASE_1 || p1Action != P1Action.MELEE_STRIKE || meleeHitDealt) {
            return null;
        }
        float reach = 32f;
        float sx = facingRight ? (x + width) : (x - reach);
        meleeHitbox.set(sx, y + 4f, reach, height - 8f);
        return meleeHitbox;
    }

    public int consumeMeleeDamage() {
        meleeHitDealt = true;
        return spec.getMeleeDamage();
    }

    @Override
    public boolean countsAsEnemyKill() { return true; }

    public int getRequiredPhase2Attacks() {
        return spec.getPhase2AttacksPerCycle();
    }

    public boolean consumePendingPhase2Transition() {
        if (!pendingPhase2Transition) return false;
        pendingPhase2Transition = false;
        return true;
    }

    public List<ShadowClone> drainSpawnedClones() {
        if (pendingClones.isEmpty()) return List.of();
        List<ShadowClone> out = new ArrayList<>(pendingClones);
        pendingClones.clear();
        return out;
    }

    public List<FallingStrikeHazard> drainSpawnedStrikes() {
        if (pendingStrikes.isEmpty()) return List.of();
        List<FallingStrikeHazard> out = new ArrayList<>(pendingStrikes);
        pendingStrikes.clear();
        return out;
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        if (!active || sr == null || phase != Phase.PHASE_1) return;

        if (p1Action == P1Action.RANGED_TELEGRAPH) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            boolean urgent = actionTimer <= 0.2f;
            sr.setColor(urgent ? Color.WHITE : spec.getAccentColor());
            float dir = facingRight ? 1f : -1f;
            float sy = floorY + 12f;
            sr.line(getCenterX(), sy, getCenterX() + dir * 280f, sy);
            sr.end();
        }
    }

    @Override
    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    @Override
    public void renderSprite(SpriteBatch batch) {
        if (!active || batch == null) return;
        TextureRegion region = null;
        if (phase == Phase.PHASE_2_VULNERABLE) {
            region = entitySprite.resolveVariantAnimated("_vulnerable", 2, stateTime, 4f);
        } else if (phase == Phase.PHASE_2_INVULNERABLE) {
            region = entitySprite.resolveVariantAnimated("_phase2", 2, stateTime, 6f);
        } else if (phase == Phase.PHASE_1) {
            region = switch (p1Action) {
                case MELEE_TELEGRAPH -> entitySprite.resolveVariant("_melee", 2, 0);
                case MELEE_STRIKE -> entitySprite.resolveVariant("_melee", 2, 1);
                case RANGED_TELEGRAPH, SUMMON_CAST -> entitySprite.resolveVariantAnimated("_cast", 2, stateTime, 7f);
                case MELEE_APPROACH, RANGED_POSITION, SUMMON_MOVE_CENTER, SUMMON_RETREAT ->
                    entitySprite.resolveVariantAnimated("_walk", 4, stateTime, 8f);
                default -> entitySprite.resolveAnimated(stateTime, 3.5f);
            };
        }
        if (region == null) {
            region = entitySprite.resolveAnimated(stateTime, 3.5f);
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        float drawW = 66f;
        float drawH = 66f;
        float centerX = dx + width * 0.5f;
        float drawX = facingRight ? (centerX - drawW * 0.5f) : (centerX + drawW * 0.5f);
        float flipW = facingRight ? drawW : -drawW;
        float drawY = y - 3f;

        if (hitFlashTimer > 0f) {
            batch.setColor(1f, 0.45f, 0.45f, 1f);
        } else if (immuneFlashTimer > 0f) {
            batch.setColor(0.65f, 0.95f, 1f, 1f);
        } else if (!collidable) {
            batch.setColor(0.65f, 0.85f, 1f, 0.68f);
        } else if (phase == Phase.PHASE_2_VULNERABLE) {
            float pulse = 0.88f + 0.12f * (float) Math.sin(stateTime * 10f);
            batch.setColor(1f, 0.94f * pulse + 0.06f, 0.68f, 1f);
        } else {
            batch.setColor(Color.WHITE);
        }
        batch.draw(region, drawX, drawY, flipW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        boolean shieldFlash = immuneFlashTimer > 0f;

        if (!collidable) {
            sr.setColor(Color.CYAN);
            sr.rect(dx - 3f, y - 2f, width + 6f, height + 6f);
        } else if (invulnerable) {
            sr.setColor(shieldFlash ? Color.WHITE : Color.CYAN);
            sr.rect(dx - 2f, y - 2f, width + 4f, height + 4f);
        } else if (phase == Phase.PHASE_2_VULNERABLE) {
            sr.setColor(spec.getAccentColor());
            sr.rect(dx - 3f, y - 2f, width + 6f, height + 5f);
        }

        sr.setColor(flash ? Color.WHITE : spec.getPrimaryColor());
        sr.rect(dx, y, width, height);

        sr.setColor(flash ? Color.WHITE : spec.getAccentColor());
        sr.rect(dx + 3f, y + height - 10f, width - 6f, 6f);
        sr.rect(dx + 2f, y + height * 0.45f, width - 4f, 4f);

        sr.setColor(phase == Phase.PHASE_2_INVULNERABLE ? Color.CYAN : spec.getAccentColor());
        sr.rect(dx + width * 0.5f - 2f, y + height - 14f, 4f, 4f);

        sr.setColor(Color.LIGHT_GRAY);
        float weaponX = facingRight ? dx + width + 1f : dx - 4f;
        sr.rect(weaponX, y + 6f, 3f, height - 6f);
    }

    public Phase getPhase() { return phase; }
    public boolean isCollidable() { return collidable; }
    public boolean isDefeated() { return phase == Phase.DEFEATED; }
    public float getPhase1Elapsed() { return phase1Elapsed; }
    public float getVulnerableTimer() { return vulnerableTimer; }
    public int getVulnerableDamageTaken() { return vulnerableDamageTaken; }
    public int getVulnerableDamageCap() { return vulnerableDamageCap; }
    public int getMovesSinceSummon() { return movesSinceSummon; }
    public EntitySprite getEntitySprite() { return entitySprite; }
    public BossSpec getSpec() { return spec; }
}
