package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.bosses.BossPart;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.levels.BattleshipBossWorld;

// land battleship boss level state (level 3)
public class BattleshipBossState implements LevelState {
    private final Difficulty initialDifficulty;
    private BattleshipBossWorld bossWorld;
    private boolean upgradeOffered = false;

    public BattleshipBossState() {
        this(GameSettings.getInstance().getDifficulty());
    }

    public BattleshipBossState(Difficulty difficulty) {
        this.initialDifficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
    }

    @Override
    public GameWorld createWorld() {
        bossWorld = new BattleshipBossWorld(initialDifficulty);
        return bossWorld;
    }

    @Override
    public GameWorld getWorld() {
        return bossWorld;
    }

    @Override
    public String getDesiredMusicTrack() {
        if (bossWorld == null || !bossWorld.isBossArenaLocked() || bossWorld.isBossDefeated()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        BattleshipBossWorld.BossPhase phase = bossWorld.getBossPhase();
        if (phase == BattleshipBossWorld.BossPhase.PHASE_2_BRIDGE
            || phase == BattleshipBossWorld.BossPhase.BRIDGE_DESTROYING) {
            return AssetsManager.MUSIC_PHASE3;
        }
        if (phase != BattleshipBossWorld.BossPhase.NOT_STARTED) {
            return AssetsManager.MUSIC_PHASE2;
        }
        return AssetsManager.MUSIC_PHASE1;
    }

    @Override
    public float[] getBossWarpPoint() {
        return bossWorld != null ? new float[] { bossWorld.getBossArenaMinX() + 44f, BattleshipBossWorld.DECK_TOP_Y } : null;
    }

    @Override
    public boolean handleCutsceneInput(LevelContext ctx) {
        if (bossWorld == null || !bossWorld.isCutsceneActive()) return false;
        if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_MONOLOGUE
            && (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE))) {
            bossWorld.advanceCutscene();
        }
        return true;
    }

    @Override
    public boolean updateCutscene(LevelContext ctx, float dt) {
        if (bossWorld == null || !bossWorld.isCutsceneActive()) return false;
        bossWorld.updateBossEncounter(dt, ctx.getPlayer(), ctx.getProjectileManager(),
            GameSettings.getInstance().getDifficulty());
        if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_TURRETS_RISING) {
            ctx.triggerScreenShake(0.18f, 3.8f);
        }
        return true;
    }

    @Override
    public void updateBeforeCombat(LevelContext ctx, float dt) {
        if (bossWorld == null) return;
        BattleshipBossWorld.StoryEvent storyEvent = bossWorld.pollStoryEvent(ctx.getPlayer());
        if (storyEvent != null) {
            ctx.showBanner(storyEvent.speaker, storyEvent.text, 4.4f, storyEvent.onomatopoeia, 2.4f);
            if (storyEvent.onomatopoeia != null) {
                AudioManager.getInstance().playSound(AssetsManager.SFX_SHIP_HORN, 0.90f, 1.0f, 0f);
            }
            if (storyEvent.shakeDuration > 0f) {
                ctx.triggerScreenShake(storyEvent.shakeDuration, storyEvent.shakeIntensity);
            }
        }
    }

    @Override
    public void onInteract(LevelContext ctx) {
        if (bossWorld == null || ctx == null) return;
        if (bossWorld.isExitPortalActive() && bossWorld.isNearExitPortal(ctx.getPlayer())) {
            ctx.transitionToNextLevel(new GrotesqueHeartState(GameSettings.getInstance().getDifficulty()));
        }
    }

    @Override
    public void updateAfterCombat(LevelContext ctx, float dt) {
        if (bossWorld == null) return;
        Difficulty difficulty = GameSettings.getInstance().getDifficulty();
        bossWorld.updateTopDeckArtillery(dt, ctx.getPlayer(), difficulty);
        bossWorld.updateBossEncounter(dt, ctx.getPlayer(), ctx.getProjectileManager(), difficulty);

        if (bossWorld.consumePendingClearProjectiles()) {
            ctx.getProjectileManager().clear();
            ctx.showBanner("CAPTAIN (COMMAND BRIDGE)",
                "Tch—this isn't over! We'll meet in the next realm!!",
                3.2f, null, 0f);
        }

        float[] blastPt = bossWorld.pollBridgeExplosionPoint(dt);
        if (blastPt != null) {
            ctx.spawnBlast(blastPt[0], blastPt[1], 42f);
            ctx.triggerScreenShake(0.24f, 4.8f);
        }

        if (bossWorld.isBossDefeated() && !upgradeOffered) {
            upgradeOffered = true;
            ctx.showBanner("VICTORY",
                "Command Bridge destroyed! Choose your upgrade, then enter the portal to Level 4.",
                4.2f, null, 0f);
            ctx.openUpgradeSelect(3);
        }
    }

    @Override
    public void resolveLevelHazards(LevelContext ctx, Rectangle playerHurtbox) {
        if (bossWorld == null) return;
        Player player = ctx.getPlayer();
        float pCenterX = playerHurtbox.x + playerHurtbox.width / 2f;
        float pCenterY = playerHurtbox.y + playerHurtbox.height / 2f;
        for (FallingStrikeHazard strike : bossWorld.getDeckStrikes()) {
            if (strike.consumeImpact()) {
                ctx.spawnBlast(strike.getTargetX(), strike.getImpactY(), strike.getBlastRadius());
                ctx.triggerScreenShake(0.22f, 3.4f);
                float dist = (float) Math.hypot(pCenterX - strike.getTargetX(), pCenterY - strike.getImpactY());
                if (dist <= strike.getBlastRadius()) {
                    int dealt = player.takeDamage(strike.getDamage());
                    if (dealt > 0) {
                        ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                            "-" + dealt, Color.SALMON);
                    }
                }
            }
        }
    }

    @Override
    public boolean isStageClear() {
        return false;
    }

    @Override
    public boolean applyCameraOverride(float[] outTargetXYZ) {
        if (bossWorld != null && bossWorld.isBossArenaLocked()) {
            outTargetXYZ[0] = bossWorld.getBossCamX();
            outTargetXYZ[1] = bossWorld.getBossCamY();
            outTargetXYZ[2] = bossWorld.getBossZoom();
            return true;
        }
        return false;
    }

    @Override
    public void renderAmbiance(LevelContext ctx, ShapeRenderer sr) {
        if (bossWorld == null) return;
        Player player = ctx.getPlayer();
        float hallEnd = bossWorld.getIntroHallwayEndX();
        if (player.getX() >= hallEnd || player.getY() >= 220f) return;

        float fade = Math.max(0f, Math.min(1f, (hallEnd - player.getX()) / 240f));
        float alpha = 0.36f * fade;
        if (alpha <= 0.01f) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0f, 0f, 0.03f, alpha);
        sr.rect(0f, 0f, ctx.getUiWidth(), ctx.getUiHeight());
        sr.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    @Override
    public void renderHudShapes(LevelContext ctx, ShapeRenderer sr) {
        if (bossWorld == null) return;
        float barW = 460f;
        float barH = 14f;
        float barX = (ctx.getUiWidth() - barW) / 2f + 160f;
        float barY = ctx.getUiHeight() - 64f;

        BossPart bridge = bossWorld.getCommandBridge();
        float hpPct = bridge.getHpPercent();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        sr.begin(ShapeRenderer.ShapeType.Filled);
        sr.setColor(0.05f, 0.06f, 0.10f, 0.80f);
        sr.rect(barX - 18f, barY - 10f, barW + 36f, 64f);

        sr.setColor(0.20f, 0.22f, 0.28f, 1f);
        sr.rect(barX, barY, barW, barH);

        sr.setColor(bridge.isInvulnerable() ? Color.CYAN : new Color(0.92f, 0.22f, 0.22f, 1f));
        sr.rect(barX, barY, barW * hpPct, barH);
        sr.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        sr.begin(ShapeRenderer.ShapeType.Line);
        sr.setColor(Color.WHITE);
        sr.rect(barX, barY, barW, barH);
        sr.end();
    }

    @Override
    public String getRunInfoText(GameSettings settings) {
        if (bossWorld == null) return "";
        return "  -  Level 3  -  " + settings.getDifficulty().getDisplayName() + "  -  Seed: " + bossWorld.getSeedLabel();
    }

    @Override
    public void renderHudText(LevelContext ctx, String interactKey) {
        if (bossWorld == null) return;
        int rem = bossWorld.getRemainingTurretCount();
        int total = bossWorld.getTotalTurretCount();
        BossPart bridge = bossWorld.getCommandBridge();
        String bridgeStatus;
        Color statusColor;

        if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_MONOLOGUE) {
            bridgeStatus = "CAPTAIN DETECTED — COMMAND BRIDGE LOCKED";
            statusColor = Color.ORANGE;
        } else if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_TURRETS_RISING) {
            bridgeStatus = "ALERT: DEPLOYING ALL " + total + " BATTERIES!";
            statusColor = Color.SALMON;
        } else if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.BRIDGE_DESTROYING) {
            bridgeStatus = "COMMAND BRIDGE CRITICAL — CAPTAIN ESCAPING!";
            statusColor = Color.GOLD;
        } else if (rem > 0) {
            if (bossWorld.isBossArenaLocked() && bossWorld.isVulnerablePhase()) {
                bridgeStatus = "TURRETS VULNERABLE! (" + rem + "/" + total + " LEFT) — ATTACK GOLD TURRETS!";
                statusColor = Color.GOLD;
            } else {
                bridgeStatus = "COMMAND BRIDGE: SHIELDED (Turrets Left: " + rem + "/" + total + ")";
                statusColor = Color.CYAN;
            }
        } else {
            bridgeStatus = "PHASE 2 — CAPTAIN'S COMMAND BRIDGE (" + bridge.getHp() + "/" + bridge.getMaxHp() + ")";
            statusColor = Color.ORANGE;
        }
        ctx.drawCenteredText(bridgeStatus, ctx.getUiWidth() / 2f + 160f, ctx.getUiHeight() - 24f, 1.2f, statusColor);

        if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.PHASE_1_TURRETS) {
            for (BossPart turret : bossWorld.getTurrets()) {
                if (turret.isActive() && turret.getPartState() == BossPart.PartState.VULNERABLE) {
                    ctx.drawWorldText("VULNERABLE!", turret.getCenterX(),
                        turret.getY() + turret.getHeight() + 18f, 1.1f, Color.GOLD);
                }
            }
        }

        if (bossWorld.isExitPortalActive()) {
            Rectangle p = bossWorld.getExitPortalBounds();
            ctx.drawWorldText("LEVEL 4 PORTAL", p.x + p.width * 0.5f, p.y + p.height + 16f, 1.15f, Color.VIOLET);
            if (bossWorld.isNearExitPortal(ctx.getPlayer())) {
                ctx.drawWorldText("[" + interactKey + "] Enter Grotesque Heart (Level 4)",
                    p.x + p.width * 0.5f, p.y + p.height + 36f, 1.35f, Color.WHITE);
            }
        }
    }

    @Override
    public String getActiveSfxPopup() {
        return bossWorld != null ? bossWorld.getActiveLaughText() : null;
    }

    @Override
    public boolean fillCutsceneDialogue(String[] outSpeakerTextHint) {
        if (bossWorld != null
            && bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_MONOLOGUE) {
            outSpeakerTextHint[0] = bossWorld.getCurrentMonologueSpeaker();
            outSpeakerTextHint[1] = bossWorld.getCurrentMonologueText();
            outSpeakerTextHint[2] = "ENTER / SPACE: Next";
            return true;
        }
        return false;
    }
}
