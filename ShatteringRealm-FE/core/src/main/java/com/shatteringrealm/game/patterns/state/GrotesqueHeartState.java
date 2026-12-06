package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.bosses.HeartBoss;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.levels.GrotesqueHeartWorld;

// level 4 state: grotesque flesh corridor and The Heart final boss
public class GrotesqueHeartState implements LevelState {
    private final Difficulty initialDifficulty;
    private final Long seedOverride;
    private GrotesqueHeartWorld heartWorld;
    private boolean phase2BannerShown = false;

    public GrotesqueHeartState() {
        this(GameSettings.getInstance().getDifficulty(), null);
    }

    public GrotesqueHeartState(Difficulty difficulty) {
        this(difficulty, null);
    }

    public GrotesqueHeartState(Difficulty difficulty, Long seedOverride) {
        this.initialDifficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.seedOverride = seedOverride;
    }

    @Override
    public GameWorld createWorld() {
        heartWorld = (seedOverride != null)
            ? new GrotesqueHeartWorld(initialDifficulty, seedOverride)
            : new GrotesqueHeartWorld(initialDifficulty);
        return heartWorld;
    }

    @Override
    public GameWorld getWorld() {
        return heartWorld;
    }

    @Override
    public String getDesiredMusicTrack() {
        if (heartWorld == null || !heartWorld.isBossArenaLocked()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        HeartBoss boss = heartWorld.getBoss();
        if (boss == null || boss.isDefeated()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        return boss.isPhase2() ? AssetsManager.MUSIC_PHASE3 : AssetsManager.MUSIC_PHASE2;
    }

    @Override
    public float[] getBossWarpPoint() {
        return heartWorld != null ? new float[] { heartWorld.getBossArenaMinX() + 40f, GrotesqueHeartWorld.FLOOR_Y } : null;
    }

    @Override
    public void updateAfterCombat(LevelContext ctx, float dt) {
        if (heartWorld == null || ctx == null) return;
        heartWorld.updateEncounter(dt, ctx.getPlayer(), ctx.getProjectileManager());

        HeartBoss boss = heartWorld.getBoss();
        if (boss.consumePendingPhase2Transition() && !phase2BannerShown) {
            phase2BannerShown = true;
            ctx.showBanner("THE HEART",
                "The pulse accelerates! Dodge the rotating crimson beams!",
                4.0f, "HEARTBEAT OVERDRIVE!", 2.2f);
            ctx.triggerScreenShake(0.32f, 4.6f);
        }
    }

    @Override
    public void resolveLevelHazards(LevelContext ctx, Rectangle playerHurtbox) {
        if (heartWorld == null || ctx == null) return;
        Player player = ctx.getPlayer();

        // falling fleshy chunks
        float pCenterX = playerHurtbox.x + playerHurtbox.width * 0.5f;
        float pCenterY = playerHurtbox.y + playerHurtbox.height * 0.5f;
        for (FallingStrikeHazard chunk : heartWorld.getFleshyChunks()) {
            if (chunk.consumeImpact()) {
                ctx.spawnBlast(chunk.getTargetX(), chunk.getImpactY(), chunk.getBlastRadius());
                ctx.triggerScreenShake(0.18f, 2.8f);
                float dist = (float) Math.hypot(pCenterX - chunk.getTargetX(), pCenterY - chunk.getImpactY());
                if (dist <= chunk.getBlastRadius()) {
                    int dealt = player.takeDamage(chunk.getDamage());
                    if (dealt > 0) {
                        ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                            "-" + dealt, Color.SALMON);
                    }
                }
            }
        }

        // phase 2 rotating 4-way crimson laser cross
        int laserDmg = heartWorld.getBoss().checkLaserHit(playerHurtbox);
        if (laserDmg > 0) {
            int dealt = player.takeDamage(laserDmg);
            if (dealt > 0) {
                ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                    "-" + dealt, Color.SCARLET);
            }
        }
    }

    @Override
    public boolean isStageClear() {
        return heartWorld != null && heartWorld.getBoss().isDefeated();
    }

    @Override
    public boolean applyCameraOverride(float[] outTargetXYZ) {
        if (heartWorld != null && heartWorld.isBossArenaLocked()) {
            outTargetXYZ[0] = heartWorld.getBossCamX();
            outTargetXYZ[1] = heartWorld.getBossCamY();
            outTargetXYZ[2] = heartWorld.getBossZoom();
            return true;
        }
        return false;
    }

    @Override
    public void renderHudShapes(LevelContext ctx, ShapeRenderer sr) {
        if (heartWorld == null || !heartWorld.isBossArenaLocked()) return;
        HeartBoss boss = heartWorld.getBoss();
        if (!boss.isActive()) return;

        float barW = 460f;
        float barH = 14f;
        float barX = (ctx.getUiWidth() - barW) / 2f + 160f;
        float barY = ctx.getUiHeight() - 64f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.05f, 0.06f, 0.10f, 0.80f);
        sr.rect(barX - 18f, barY - 10f, barW + 36f, 64f);

        sr.setColor(0.20f, 0.22f, 0.28f, 1f);
        sr.rect(barX, barY, barW, barH);

        Color fill = boss.getMode() == HeartBoss.BossMode.RETRACTED_SUMMON
            ? Color.GRAY
            : (boss.isPhase2() ? new Color(0.95f, 0.15f, 0.30f, 1f) : Color.GOLD);
        sr.setColor(fill);
        sr.rect(barX, barY, barW * boss.getHpPercent(), barH);
        sr.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(Color.WHITE);
        sr.rect(barX, barY, barW, barH);
        sr.end();
    }

    @Override
    public String getRunInfoText(GameSettings settings) {
        String seedStr = (heartWorld != null) ? "  -  Seed: " + heartWorld.getSeedLabel() : "";
        return "  -  Level 4  -  " + settings.getDifficulty().getDisplayName() + seedStr;
    }

    @Override
    public void renderHudText(LevelContext ctx, String interactKey) {
        if (heartWorld == null || !heartWorld.isBossArenaLocked()) return;
        HeartBoss boss = heartWorld.getBoss();
        if (!boss.isActive()) return;

        String pLabel = boss.isPhase2() ? " [PHASE 2]" : "";
        String timerStr = String.format("%.1fs", Math.max(0f, boss.getModeTimer()));
        String status;
        Color color;
        if (boss.getMode() == HeartBoss.BossMode.RETRACTED_SUMMON) {
            status = "THE HEART" + pLabel + " RETRACTED — INVULNERABLE (" + timerStr + ")";
            color = Color.LIGHT_GRAY;
        } else {
            status = "THE HEART" + pLabel + " — ATTACK NOW! (" + boss.getHp() + "/" + boss.getMaxHp() + ") [" + timerStr + "]";
            color = boss.isPhase2() ? Color.SCARLET : Color.GOLD;
        }
        ctx.drawCenteredText(status, ctx.getUiWidth() / 2f + 160f, ctx.getUiHeight() - 24f, 1.15f, color);
    }
}
