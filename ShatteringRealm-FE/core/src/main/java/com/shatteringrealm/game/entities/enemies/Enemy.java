package com.shatteringrealm.game.entities.enemies;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.ProjectileEffect;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.entities.projectiles.WallBehavior;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.ProjectileManager;

/**
 * Unique Land Battleship enemy implementing patrol, aggro, bullet-hell firing,
 * telegraphed rail shots, kamikaze death bursts, and melee bruiser cleaves.
 */
public class Enemy extends CombatTarget {

    private static final int MELEE_DAMAGE = 22;

    private final EnemyType type;
    private final float minX;
    private final float maxX;
    private final float baseHoverY;

    private float attackTimer;
    private float telegraphTimer = 0f;
    private float meleeActiveTimer = 0f;
    private float aimAngleDeg = 180f;
    private float ringRotationOffset = 0f;
    private boolean bombardToggle = false;
    private boolean meleeHitDealt = false;
    private boolean detonated = false;
    private boolean pendingDeathBurst = false;
    private boolean elite = false;
    private boolean pendingEliteOrbDrop = false;

    private final Rectangle meleeHitbox = new Rectangle();

    public Enemy(EnemyType type, float x, float y, float minX, float maxX) {
        super(x, y, type.getWidth(), type.getHeight(), type.getMaxHp(), type.getDisplayName());
        this.type = type;
        this.minX = minX;
        this.maxX = Math.max(minX + width, maxX);
        this.baseHoverY = y;
        this.speed = type.getMoveSpeed();
        this.facingRight = false;
        this.attackTimer = 0.7f + (x % 0.8f);
    }

    public Enemy configureAsElite(String eliteName, int eliteHp, float scale) {
        this.elite = true;
        this.displayName = eliteName;
        this.width = type.getWidth() * scale;
        this.height = type.getHeight() * scale;
        setMaxHp(eliteHp);
        setHp(eliteHp);
        return this;
    }

    public void updateAI(float dt, Player player, ProjectileManager pm) {
        if (!active || player == null) return;

        float dxToPlayer = player.getX() - getCenterX();
        float dyToPlayer = (player.getY() + Player.HEIGHT * 0.5f) - getCenterY();
        float dist = (float) Math.hypot(dxToPlayer, dyToPlayer);
        boolean inAggro = dist <= type.getAggroRange();
        boolean sameDeck = Math.abs(dyToPlayer) < 52f;

        if (attackTimer > 0f) {
            attackTimer = Math.max(0f, attackTimer - dt);
        }

        switch (type) {
            case DECK_TROOPER -> updateDeckTrooper(dt, dxToPlayer, dyToPlayer, inAggro, pm);
            case SENTRY_DRONE -> updateSentryDrone(dt, inAggro, pm);
            case BOMBARDIER_MECH -> updateBombardierMech(dt, dxToPlayer, inAggro, pm);
            case RAIL_SNIPER -> updateRailSniper(dt, dxToPlayer, dyToPlayer, inAggro, pm);
            case KAMIKAZE_BOT -> updateKamikazeBot(dt, dxToPlayer, dist, inAggro && sameDeck, pm);
            case BOARDING_BRUISER -> updateBoardingBruiser(dt, dxToPlayer, dist, inAggro && sameDeck);
        }
    }

    private void updateDeckTrooper(float dt, float dx, float dy, boolean inAggro, ProjectileManager pm) {
        patrolHorizontal(dt, speed);
        if (inAggro) {
            facingRight = dx >= 0f;
            if (attackTimer <= 0f && pm != null) {
                attackTimer = type.getAttackCooldown();
                float baseAngle = (float) Math.toDegrees(Math.atan2(dy, dx));
                for (int i = -1; i <= 1; i++) {
                    pm.spawnCustom(
                        getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                        165f, baseAngle + i * 12f, 0f, 0f,
                        14, 0, true, 1, 3.0f,
                        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.50f, 0.09f, 0.95f, 1.10f
                );
            }
        }
    }

    private void updateSentryDrone(float dt, boolean inAggro, ProjectileManager pm) {
        patrolHorizontal(dt, speed);
        y = baseHoverY + (float) Math.sin(stateTime * 2.6f) * 8f;

        if (inAggro && attackTimer <= 0f && pm != null) {
            attackTimer = type.getAttackCooldown();
            int count = 8;
            float step = 360f / count;
            for (int i = 0; i < count; i++) {
                float angle = ringRotationOffset + i * step;
                pm.spawnCustom(
                    getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                    105f, angle, 0f, 0f,
                    12, 0, true, 1, 3.8f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.NONE, ProjectileType.MAGIC_PARTICLE,
                    false, this, null
                );
            }
            ringRotationOffset = (ringRotationOffset + 22.5f) % 360f;
            AudioManager.getInstance().playSoundThrottled(
                AssetsManager.SFX_ENEMY_SHOOT, 0.45f, 0.09f, 1.05f, 1.20f
            );
        }
    }

    private void updateBombardierMech(float dt, float dx, boolean inAggro, ProjectileManager pm) {
        patrolHorizontal(dt, speed);
        if (inAggro) {
            facingRight = dx >= 0f;
            if (attackTimer <= 0f && pm != null) {
                attackTimer = elite ? type.getAttackCooldown() * 0.82f : type.getAttackCooldown();
                bombardToggle = !bombardToggle;
                if (bombardToggle) {
                    // Arcing mortar shells (3 for elite Gatekeeper, 2 for standard)
                    float baseAngle = (dx >= 0f) ? 55f : 125f;
                    int count = elite ? 3 : 2;
                    for (int i = 0; i < count; i++) {
                        float spread = elite ? (i - 1) * 11f : (i == 0 ? -10f : 10f);
                        pm.spawnCustom(
                            getCenterX() - 4f, y + height - 6f, 9f, 9f,
                            215f + i * 28f, baseAngle + spread, 260f, 0f,
                            18, 0, true, 1, 3.4f,
                            WallBehavior.DESTROY, ProjectileEffect.KNOCKBACK, ProjectileType.BULLET,
                            false, this, null
                        );
                    }
                } else {
                    // Ground shockwave
                    float dirAngle = (dx >= 0f) ? 0f : 180f;
                    pm.spawnCustom(
                        getCenterX() - 7f, y + 2f, 14f, 18f,
                        185f, dirAngle, 0f, -20f,
                        20, -1, false, 2, 1.8f,
                        WallBehavior.DESTROY_ON_WALL, ProjectileEffect.KNOCKBACK, ProjectileType.SHOCKWAVE,
                        false, this, null
                    );
                }
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.60f, 0.09f, 0.78f, 0.90f
                );
            }
        }
    }

    private void updateRailSniper(float dt, float dx, float dy, boolean inAggro, ProjectileManager pm) {
        if (telegraphTimer > 0f) {
            telegraphTimer -= dt;
            if (telegraphTimer > 0.25f) {
                aimAngleDeg = (float) Math.toDegrees(Math.atan2(dy, dx));
                facingRight = dx >= 0f;
            }
            if (telegraphTimer <= 0f && pm != null) {
                pm.spawnCustom(
                    getCenterX() - 5f, getCenterY() - 2f, 12f, 5f,
                    310f, aimAngleDeg, 0f, 0f,
                    26, 0, true, 1, 2.6f,
                    WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                    false, this, null
                );
                AudioManager.getInstance().playSoundThrottled(
                    AssetsManager.SFX_ENEMY_SHOOT, 0.72f, 0.08f, 1.15f, 1.30f
                );
                attackTimer = type.getAttackCooldown();
            }
            return;
        }

        patrolHorizontal(dt, speed);
        if (inAggro) {
            facingRight = dx >= 0f;
            if (attackTimer <= 0f) {
                telegraphTimer = 0.95f;
                aimAngleDeg = (float) Math.toDegrees(Math.atan2(dy, dx));
            }
        }
    }

    private void updateKamikazeBot(float dt, float dx, float dist, boolean canChase, ProjectileManager pm) {
        if (canChase) {
            facingRight = dx >= 0f;
            float dir = facingRight ? 1f : -1f;
            x = Math.max(minX, Math.min(maxX - width, x + dir * speed * dt));
            if (dist < 22f) {
                detonate(pm);
            }
        } else {
            patrolHorizontal(dt, speed * 0.45f);
        }
    }

    private void updateBoardingBruiser(float dt, float dx, float dist, boolean canChase) {
        if (meleeActiveTimer > 0f) {
            meleeActiveTimer = Math.max(0f, meleeActiveTimer - dt);
            return;
        }

        if (telegraphTimer > 0f) {
            telegraphTimer -= dt;
            if (telegraphTimer <= 0f) {
                meleeActiveTimer = 0.18f;
                meleeHitDealt = false;
                attackTimer = type.getAttackCooldown();
            }
            return;
        }

        if (canChase) {
            facingRight = dx >= 0f;
            if (dist <= 30f && attackTimer <= 0f) {
                telegraphTimer = 0.42f;
            } else if (Math.abs(dx) > 16f) {
                float dir = facingRight ? 1f : -1f;
                x = Math.max(minX, Math.min(maxX - width, x + dir * speed * dt));
            }
        } else {
            patrolHorizontal(dt, speed * 0.55f);
        }
    }

    private void patrolHorizontal(float dt, float moveSpeed) {
        float dir = facingRight ? 1f : -1f;
        x += dir * moveSpeed * dt;
        if (x <= minX) {
            x = minX;
            facingRight = true;
        } else if (x + width >= maxX) {
            x = maxX - width;
            facingRight = false;
        }
    }

    private void detonate(ProjectileManager pm) {
        if (detonated) return;
        detonated = true;
        spawnDeathBurst(pm);
        super.destroy();
    }

    public void spawnDeathBurst(ProjectileManager pm) {
        if (pm == null) return;
        int count = 8;
        float step = 360f / count;
        for (int i = 0; i < count; i++) {
            pm.spawnCustom(
                getCenterX() - 3f, getCenterY() - 3f, 7f, 7f,
                135f, i * step, 0f, 0f,
                15, 0, true, 1, 2.5f,
                WallBehavior.DESTROY_ON_WALL, ProjectileEffect.NONE, ProjectileType.BULLET,
                false, this, null
            );
        }
        AudioManager.getInstance().playSoundThrottled(
            AssetsManager.SFX_ENEMY_SHOOT, 0.65f, 0.08f, 0.72f, 0.86f
        );
    }

    @Override
    public void destroy() {
        if (!active) return;
        if (type == EnemyType.KAMIKAZE_BOT && !detonated) {
            detonated = true;
            pendingDeathBurst = true;
        }
        if (elite) {
            pendingEliteOrbDrop = true;
        }
        super.destroy();
    }

    public boolean consumePendingDeathBurst() {
        if (!pendingDeathBurst) return false;
        pendingDeathBurst = false;
        return true;
    }

    public boolean consumePendingEliteOrbDrop() {
        if (!pendingEliteOrbDrop) return false;
        pendingEliteOrbDrop = false;
        return true;
    }

    public boolean isElite() { return elite; }

    public Rectangle getMeleeHitbox() {
        if (type != EnemyType.BOARDING_BRUISER || meleeActiveTimer <= 0f || meleeHitDealt) {
            return null;
        }
        float reach = 24f;
        float startX = facingRight ? (x + width) : (x - reach);
        meleeHitbox.set(startX, y + 2f, reach, height - 4f);
        return meleeHitbox;
    }

    public int consumeMeleeDamage() {
        meleeHitDealt = true;
        return MELEE_DAMAGE;
    }

    public void renderTelegraphs(ShapeRenderer sr) {
        if (!active || sr == null) return;

        if (type == EnemyType.RAIL_SNIPER && telegraphTimer > 0f) {
            sr.begin(ShapeRenderer.ShapeType.Line);
            boolean urgent = telegraphTimer <= 0.25f;
            sr.setColor(urgent ? Color.WHITE : Color.RED);
            float rad = (float) Math.toRadians(aimAngleDeg);
            float sx = getCenterX();
            float sy = getCenterY();
            sr.line(sx, sy, sx + (float) Math.cos(rad) * 360f, sy + (float) Math.sin(rad) * 360f);
            sr.end();
        } else if (type == EnemyType.BOARDING_BRUISER) {
            if (telegraphTimer > 0f) {
                sr.begin(ShapeRenderer.ShapeType.Line);
                sr.setColor(Color.ORANGE);
                float reach = 24f;
                float sx = facingRight ? (x + width) : (x - reach);
                sr.rect(sx, y + 2f, reach, height - 4f);
                sr.end();
            } else if (meleeActiveTimer > 0f) {
                sr.begin(ShapeRenderer.ShapeType.Filled);
                sr.setColor(Color.RED);
                float reach = 24f;
                float sx = facingRight ? (x + width) : (x - reach);
                sr.rect(sx, y + 2f, reach, height - 4f);
                sr.end();
            }
        }
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null) return;

        float dx = x + getShakeOffsetX();
        boolean flash = hitFlashTimer > 0f;
        if (elite) {
            sr.setColor(flash ? Color.WHITE : Color.GOLD);
            sr.rect(dx - 2f, y - 1f, width + 4f, height + 3f);
        }
        sr.setColor(flash ? Color.WHITE : type.getBodyColor());
        sr.rect(dx, y, width, height);

        // Distinctive silhouette details per enemy type
        switch (type) {
            case DECK_TROOPER -> {
                sr.setColor(flash ? Color.WHITE : Color.CYAN);
                float vx = facingRight ? dx + width - 6f : dx + 1f;
                sr.rect(vx, y + height - 8f, 5f, 4f);
            }
            case SENTRY_DRONE -> {
                sr.setColor(flash ? Color.WHITE : Color.LIGHT_GRAY);
                sr.rect(dx - 3f, y + height - 3f, 6f, 2f);
                sr.rect(dx + width - 3f, y + height - 3f, 6f, 2f);
                sr.setColor(flash ? Color.WHITE : Color.MAGENTA);
                sr.rect(dx + width / 2f - 2f, y + 4f, 4f, 4f);
            }
            case BOMBARDIER_MECH -> {
                sr.setColor(flash ? Color.WHITE : Color.DARK_GRAY);
                sr.rect(dx - 2f, y + height - 10f, width + 4f, 8f);
                sr.setColor(flash ? Color.WHITE : Color.ORANGE);
                sr.rect(dx + width / 2f - 3f, y + height * 0.45f, 6f, 5f);
            }
            case RAIL_SNIPER -> {
                sr.setColor(flash ? Color.WHITE : Color.DARK_GRAY);
                float bx = facingRight ? dx + width - 2f : dx - 10f;
                sr.rect(bx, y + height * 0.55f, 12f, 3f);
                sr.setColor(flash ? Color.WHITE : Color.RED);
                sr.rect(dx + (facingRight ? width - 5f : 1f), y + height - 7f, 4f, 3f);
            }
            case KAMIKAZE_BOT -> {
                boolean blink = ((int) (stateTime * 10f)) % 2 == 0;
                sr.setColor(flash ? Color.WHITE : (blink ? Color.RED : Color.YELLOW));
                sr.rect(dx + 4f, y + 4f, width - 8f, height - 8f);
            }
            case BOARDING_BRUISER -> {
                sr.setColor(flash ? Color.WHITE : Color.LIGHT_GRAY);
                float bladeX = facingRight ? dx + width - 1f : dx - 5f;
                sr.rect(bladeX, y + 6f, 6f, 14f);
                sr.setColor(flash ? Color.WHITE : Color.YELLOW);
                sr.rect(dx + (facingRight ? width - 6f : 1f), y + height - 8f, 5f, 3f);
            }
        }
    }

    public EnemyType getType() { return type; }
}
