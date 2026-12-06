package com.shatteringrealm.game.entities.bosses;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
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
import com.shatteringrealm.game.patterns.projectile.ProjectileMovementStrategy;
import com.shatteringrealm.game.systems.ProjectileManager;

import java.util.List;
import java.util.Random;

// 1-hp semi-transparent shadow of The Doctor whose attacks cannot be parried (only destroyed or dodged)
public class DoctorShadow extends CombatTarget {

    private final EntitySprite entitySprite;
    private final float arenaMinX;
    private final float arenaMaxX;
    private final float floorY;
    private PlagueDoctorBoss.AnchorSpot anchorSpot;
    private float castAnimTimer = 0f;

    public DoctorShadow(EntitySprite sprite, PlagueDoctorBoss.AnchorSpot spot,
                        float arenaMinX, float arenaMaxX, float floorY, float width, float height) {
        super(
            PlagueDoctorBoss.spotX(spot, arenaMinX, arenaMaxX, width),
            PlagueDoctorBoss.spotY(spot, floorY),
            width, height, 1, "Doctor Shadow"
        );
        this.entitySprite = (sprite != null) ? sprite : EntitySprite.none();
        this.anchorSpot = (spot != null) ? spot : PlagueDoctorBoss.AnchorSpot.GROUND_RIGHT;
        this.arenaMinX = arenaMinX;
        this.arenaMaxX = arenaMaxX;
        this.floorY = floorY;
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        if (castAnimTimer > 0f) {
            castAnimTimer = Math.max(0f, castAnimTimer - dt);
        }
    }

    public void moveToSpot(PlagueDoctorBoss.AnchorSpot spot) {
        if (spot == null) return;
        this.anchorSpot = spot;
        this.x = PlagueDoctorBoss.spotX(spot, arenaMinX, arenaMaxX, width);
        this.y = PlagueDoctorBoss.spotY(spot, floorY);
        this.facingRight = x < (arenaMinX + arenaMaxX) * 0.5f;
    }

    public void mirrorOuterAttack(int attackKind, boolean phase2, Player player, GameObject playerAnchor,
                                  ProjectileManager pm, List<PlagueMinion> outMinions,
                                  List<PlagueSigil> outSigils, PlagueDoctorSpec spec, Random rng) {
        if (!active) return;
        castAnimTimer = 0.40f;

        float tx = (player != null) ? player.getX() : (arenaMinX + arenaMaxX) * 0.5f;
        float ty = (player != null) ? (player.getY() + Player.HEIGHT * 0.5f) : (floorY + 20f);
        facingRight = tx >= getCenterX();

        if (attackKind == 0) {
            if (pm == null) return;
            int count = phase2 ? spec.getP2VolleyCount() : spec.getP1VolleyCount();
            float baseAngle = (float) Math.toDegrees(Math.atan2(ty - getCenterY(), tx - getCenterX()));
            float step = 14f;
            float start = baseAngle - ((count - 1) * step * 0.5f);
            float pSpeed = 145f;

            for (int i = 0; i < count; i++) {
                float angle = start + i * step;
                ProjectileMovementStrategy strat = (phase2 && playerAnchor != null)
                    ? new HomingMovementStrategy(playerAnchor, 100f, 2.8f, pSpeed)
                    : null;
                // shadow projectiles are never parryable, only destructible or dodged
                Projectile p = pm.spawnCustom(
                    getCenterX() - 4f, getCenterY() - 4f, 8f, 8f,
                    pSpeed, angle, 0f, 0f,
                    spec.getVolleyDamage(), 0, false, 1, 4.2f,
                    WallBehavior.PASS_THROUGH, ProjectileEffect.ARCANE, ProjectileType.MAGIC_PARTICLE,
                    false, this, strat
                );
                if (p != null) {
                    p.setDestructible(true);
                    p.setColor(new Color(0.65f, 0.45f, 0.90f, 0.78f));
                }
            }
            AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_SHOOT, 0.36f, 0.12f, 1.12f, 1.26f);
        } else if (attackKind == 1) {
            if (outMinions == null) return;
            boolean spawnDragon = phase2 || rng.nextBoolean();
            boolean spawnVillager = phase2 || !spawnDragon;
            if (spawnDragon) {
                boolean fromLeft = rng.nextBoolean();
                float sx = fromLeft ? (arenaMinX - 24f) : (arenaMaxX + 24f);
                float sy = (player != null) ? Math.max(floorY + 6f, player.getY() + 6f) : (floorY + 28f);
                outMinions.add(new PlagueMinion(
                    PlagueMinion.Kind.INFECTED_DRAGON, spec.getDragonSprite(),
                    sx, sy, arenaMinX, arenaMaxX, floorY,
                    1, spec.getDragonDamage(), spec.getBleedFraction(), spec.getBleedDuration(), fromLeft
                ));
            }
            if (spawnVillager) {
                boolean fromLeft = anchorSpot == PlagueDoctorBoss.AnchorSpot.GROUND_LEFT
                    || anchorSpot == PlagueDoctorBoss.AnchorSpot.FLOAT_LEFT;
                float sx = fromLeft ? (arenaMinX + 20f) : (arenaMaxX - 36f);
                outMinions.add(new PlagueMinion(
                    PlagueMinion.Kind.INFECTED_VILLAGER, spec.getVillagerSprite(),
                    sx, floorY, arenaMinX, arenaMaxX, floorY,
                    1, spec.getVillagerDamage(), spec.getBleedFraction(), spec.getBleedDuration(), fromLeft
                ));
            }
        } else {
            if (outSigils == null || player == null) return;
            // shadow sigils explode without spawning extra shadows
            outSigils.add(new PlagueSigil(
                player.getX(), player.getY() + Player.HEIGHT * 0.5f,
                spec.getSigilRadius() * 0.85f, spec.getSigilDamage(), spec.getSigilDelay(), false
            ));
        }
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
        TextureRegion region = (castAnimTimer > 0f)
            ? entitySprite.resolveVariantAnimated("_cast", 2, stateTime, 8f)
            : entitySprite.resolveAnimated(stateTime, 4f);
        if (region == null) {
            region = entitySprite.resolveAnimated(stateTime, 4f);
        }
        if (region == null) return;

        float dx = x + getShakeOffsetX();
        boolean floating = anchorSpot == PlagueDoctorBoss.AnchorSpot.FLOAT_LEFT
            || anchorSpot == PlagueDoctorBoss.AnchorSpot.FLOAT_RIGHT;
        float hoverBob = floating ? (float) Math.sin(stateTime * 4.6f) * 3f : 0f;
        float drawW = 64f;
        float drawH = 64f;
        float centerX = dx + width * 0.5f;
        float drawX = facingRight ? (centerX - drawW * 0.5f) : (centerX + drawW * 0.5f);
        float flipW = facingRight ? drawW : -drawW;
        float drawY = y - 2f + hoverBob;
        float alpha = 0.60f + 0.08f * (float) Math.sin(stateTime * 6f);
        batch.setColor(0.86f, 0.72f, 1.0f, alpha);
        batch.draw(region, drawX, drawY, flipW, drawH);
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null || hasSprite()) return;

        float dx = x + getShakeOffsetX();
        if (Gdx.gl != null) {
            sr.flush();
            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        }

        // translucent violet-grey plague doctor silhouette
        sr.setColor(0.45f, 0.38f, 0.62f, 0.45f);
        sr.rect(dx, y, width, height * 0.78f);
        sr.rect(dx + 4f, y + height * 0.78f, width - 8f, height * 0.14f);
        sr.setColor(0.75f, 0.55f, 0.95f, 0.55f);
        float beakX = facingRight ? (dx + width - 2f) : (dx - 8f);
        sr.rect(beakX, y + height * 0.62f, 10f, 5f);

        if (Gdx.gl != null) {
            sr.flush();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }

    @Override
    public void renderHpBar(ShapeRenderer sr) {
        // 1-hp shadow dies in one hit so no hp bar clutter needed
    }

    public PlagueDoctorBoss.AnchorSpot getAnchorSpot() { return anchorSpot; }
}
