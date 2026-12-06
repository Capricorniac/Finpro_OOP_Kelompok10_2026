package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.bosses.ErlangShenBoss;
import com.shatteringrealm.game.entities.bosses.ShadowClone;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.levels.ChineseTempleWorld;

// level 1 state: chinese temple tutorial, mythology courtyard, Erlang Shen boss, upgrade & portal to level 2
public class ChineseTempleState implements LevelState {
    private final Difficulty initialDifficulty;
    private ChineseTempleWorld templeWorld;
    private boolean upgradeOffered = false;
    private boolean phase2BannerShown = false;

    public ChineseTempleState() {
        this(GameSettings.getInstance().getDifficulty());
    }

    public ChineseTempleState(Difficulty difficulty) {
        this.initialDifficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
    }

    @Override
    public GameWorld createWorld() {
        templeWorld = new ChineseTempleWorld(initialDifficulty);
        return templeWorld;
    }

    @Override
    public GameWorld getWorld() {
        return templeWorld;
    }

    @Override
    public String getDesiredMusicTrack() {
        if (templeWorld == null || !templeWorld.isBossArenaLocked()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        ErlangShenBoss boss = templeWorld.getBoss();
        if (boss == null || boss.isDefeated()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        ErlangShenBoss.Phase phase = boss.getPhase();
        if (phase == ErlangShenBoss.Phase.PHASE_2_INVULNERABLE
            || phase == ErlangShenBoss.Phase.PHASE_2_VULNERABLE) {
            return AssetsManager.MUSIC_PHASE3;
        }
        return AssetsManager.MUSIC_PHASE2;
    }

    @Override
    public float[] getBossWarpPoint() {
        return templeWorld != null ? new float[] { 1960f, ChineseTempleWorld.FLOOR_Y } : null;
    }

    @Override
    public void onInteract(LevelContext ctx) {
        if (templeWorld == null || ctx == null) return;
        if (templeWorld.isExitPortalActive() && templeWorld.isNearExitPortal(ctx.getPlayer())) {
            ctx.transitionToNextLevel(new BattleshipBossState(GameSettings.getInstance().getDifficulty()));
        }
    }

    @Override
    public void updateBeforeCombat(LevelContext ctx, float dt) {
        if (templeWorld == null || ctx == null) return;
        templeWorld.updateTutorialProgress(ctx.getPlayer());
    }

    @Override
    public void updateAfterCombat(LevelContext ctx, float dt) {
        if (templeWorld == null || ctx == null) return;
        Difficulty difficulty = GameSettings.getInstance().getDifficulty();
        templeWorld.updateEncounter(dt, ctx.getPlayer(), ctx.getProjectileManager(), difficulty);

        ErlangShenBoss boss = templeWorld.getBoss();
        if (!phase2BannerShown
            && (boss.getPhase() == ErlangShenBoss.Phase.PHASE_2_INVULNERABLE
                || boss.getPhase() == ErlangShenBoss.Phase.PHASE_2_VULNERABLE)) {
            phase2BannerShown = true;
            ctx.showBanner("ERLANG SHEN",
                "Face the Third Eye! Only parried strikes reach me now!",
                4.0f, "THE HEAVENS OPEN!", 2.2f);
            ctx.triggerScreenShake(0.28f, 4.2f);
        }

        if (boss.isDefeated() && !upgradeOffered) {
            upgradeOffered = true;
            ctx.showBanner("VICTORY",
                "Erlang Shen defeated! Choose your blessing, then enter the portal.",
                4.2f, null, 0f);
            ctx.openUpgradeSelect(1);
        }
    }

    @Override
    public void resolveLevelHazards(LevelContext ctx, Rectangle playerHurtbox) {
        if (templeWorld == null || ctx == null) return;
        Player player = ctx.getPlayer();

        // falling stone strikes
        float pCenterX = playerHurtbox.x + playerHurtbox.width / 2f;
        float pCenterY = playerHurtbox.y + playerHurtbox.height / 2f;
        for (FallingStrikeHazard stone : templeWorld.getFallingStones()) {
            if (stone.consumeImpact()) {
                ctx.spawnBlast(stone.getTargetX(), stone.getImpactY(), stone.getBlastRadius());
                ctx.triggerScreenShake(0.20f, 3.0f);
                float dist = (float) Math.hypot(pCenterX - stone.getTargetX(), pCenterY - stone.getImpactY());
                if (dist <= stone.getBlastRadius()) {
                    int dealt = player.takeDamage(stone.getDamage());
                    if (dealt > 0) {
                        ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                            "-" + dealt, Color.SALMON);
                    }
                }
            }
        }

        // Erlang Shen melee cleave
        ErlangShenBoss boss = templeWorld.getBoss();
        if (boss.isActive()) {
            Rectangle bossMelee = boss.getMeleeHitbox();
            if (bossMelee != null && bossMelee.overlaps(playerHurtbox)) {
                int dealt = player.takeDamage(boss.consumeMeleeDamage());
                if (dealt > 0) {
                    ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + dealt, Color.SALMON);
                }
            }
        }

        // Shadow clone melee & W-sweep contact damage
        for (ShadowClone clone : templeWorld.getShadowClones()) {
            if (!clone.isActive()) continue;
            Rectangle cloneMelee = clone.getMeleeHitbox();
            if (cloneMelee != null && cloneMelee.overlaps(playerHurtbox)) {
                int dealt = player.takeDamage(clone.consumeMeleeDamage());
                if (dealt > 0) {
                    ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + dealt, Color.SALMON);
                    break;
                }
            }
            int sweepDmg = clone.tryConsumeSweepContactDamage(playerHurtbox);
            if (sweepDmg > 0) {
                int dealt = player.takeDamage(sweepDmg);
                if (dealt > 0) {
                    ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + dealt, Color.SALMON);
                    break;
                }
            }
        }
    }

    @Override
    public boolean applyCameraOverride(float[] outTargetXYZ) {
        if (templeWorld != null && templeWorld.isBossArenaLocked()) {
            outTargetXYZ[0] = templeWorld.getBossCamX();
            outTargetXYZ[1] = templeWorld.getBossCamY();
            outTargetXYZ[2] = templeWorld.getBossZoom();
            return true;
        }
        return false;
    }

    @Override
    public void renderHudShapes(LevelContext ctx, ShapeRenderer sr) {
        if (templeWorld == null || !templeWorld.isBossArenaLocked()) return;
        ErlangShenBoss boss = templeWorld.getBoss();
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

        Color fill = boss.isInvulnerable()
            ? Color.CYAN
            : (boss.getPhase() == ErlangShenBoss.Phase.PHASE_2_VULNERABLE
                ? Color.GOLD
                : new Color(0.88f, 0.22f, 0.22f, 1f));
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
        return "  -  Level 1  -  " + settings.getDifficulty().getDisplayName();
    }

    @Override
    public void renderHudText(LevelContext ctx, String interactKey) {
        if (templeWorld == null || ctx == null) return;
        GameSettings s = GameSettings.getInstance();
        String dashKey = Input.Keys.toString(s.getKeyDash());
        String rollKey = Input.Keys.toString(s.getKeyRoll());
        String atkKey = Input.Keys.toString(s.getKeyAttack());
        String jumpKey = Input.Keys.toString(s.getKeyJump());

        // tutorial prompts in Zone 1
        if (!templeWorld.isBossArenaLocked()) {
            ctx.drawWorldText("Move [A / D]" + (templeWorld.isTutorialMoved() ? " [OK]" : ""),
                90f, 66f, 1.05f, templeWorld.isTutorialMoved() ? Color.GREEN : Color.WHITE);
            ctx.drawWorldText("Dash [" + dashKey + "]" + (templeWorld.isTutorialDashed() ? " [OK]" : ""),
                225f, 66f, 1.05f, templeWorld.isTutorialDashed() ? Color.GREEN : Color.CYAN);
            ctx.drawWorldText("Roll [" + rollKey + "]" + (templeWorld.isTutorialRolled() ? " [OK]" : ""),
                390f, 82f, 1.05f, templeWorld.isTutorialRolled() ? Color.GREEN : Color.YELLOW);
            ctx.drawWorldText("Attack [" + atkKey + "]" + (templeWorld.isTutorialAttacked() ? " [OK]" : ""),
                555f, 68f, 1.05f, templeWorld.isTutorialAttacked() ? Color.GREEN : Color.ORANGE);
            ctx.drawWorldText("Wall Jump [" + jumpKey + "]" + (templeWorld.isTutorialWallJumped() ? " [OK]" : ""),
                785f, 184f, 1.05f, templeWorld.isTutorialWallJumped() ? Color.GREEN : Color.GOLD);
        }

        // boss status text
        ErlangShenBoss boss = templeWorld.getBoss();
        if (templeWorld.isBossArenaLocked()) {
            String status;
            Color color;
            if (boss.isDefeated()) {
                status = "ERLANG SHEN DEFEATED — ENTER PORTAL TO LEVEL 2";
                color = Color.GOLD;
            } else if (boss.getPhase() == ErlangShenBoss.Phase.PHASE_2_INVULNERABLE) {
                status = "ERLANG SHEN [PHASE 2] — PARRY PROJECTILES TO STRIKE (" + boss.getHp() + "/" + boss.getMaxHp() + ")";
                color = Color.CYAN;
            } else if (boss.getPhase() == ErlangShenBoss.Phase.PHASE_2_VULNERABLE) {
                status = "ERLANG SHEN VULNERABLE! ATTACK NOW! (" + boss.getHp() + "/" + boss.getMaxHp() + ")";
                color = Color.GOLD;
            } else if (boss.isInvulnerable()) {
                status = "ERLANG SHEN — SUMMONING SHADOWS! (" + boss.getHp() + "/" + boss.getMaxHp() + ")";
                color = Color.CYAN;
            } else {
                status = "ERLANG SHEN — THIRD-EYE WARLORD (" + boss.getHp() + "/" + boss.getMaxHp() + ")";
                color = Color.ORANGE;
            }
            ctx.drawCenteredText(status, ctx.getUiWidth() / 2f + 160f, ctx.getUiHeight() - 24f, 1.15f, color);
        }

        if (templeWorld.isExitPortalActive()) {
            Rectangle p = templeWorld.getExitPortalBounds();
            ctx.drawWorldText("LEVEL 2 PORTAL", p.x + p.width * 0.5f, p.y + p.height + 16f, 1.15f, Color.VIOLET);
            if (templeWorld.isNearExitPortal(ctx.getPlayer())) {
                ctx.drawWorldText("[" + interactKey + "] Enter Land Battleship (Level 2)",
                    p.x + p.width * 0.5f, p.y + p.height + 36f, 1.35f, Color.WHITE);
            }
        }
    }
}
