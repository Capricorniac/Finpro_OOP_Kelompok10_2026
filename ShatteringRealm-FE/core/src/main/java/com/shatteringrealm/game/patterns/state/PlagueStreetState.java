package com.shatteringrealm.game.patterns.state;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.bosses.PlagueDoctorBoss;
import com.shatteringrealm.game.entities.bosses.PlagueMinion;
import com.shatteringrealm.game.entities.bosses.PlagueSigil;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.levels.PlagueStreetWorld;

// level 2 state: black plague cobblestone street & The Doctor boss encounter
public class PlagueStreetState implements LevelState {
    private final Difficulty initialDifficulty;
    private final Long seedOverride;
    private PlagueStreetWorld streetWorld;
    private boolean phase2BannerShown = false;
    private boolean upgradeOffered = false;

    public PlagueStreetState() {
        this(GameSettings.getInstance().getDifficulty(), null);
    }

    public PlagueStreetState(Difficulty difficulty) {
        this(difficulty, null);
    }

    public PlagueStreetState(Difficulty difficulty, Long seedOverride) {
        this.initialDifficulty = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.seedOverride = seedOverride;
    }

    @Override
    public GameWorld createWorld() {
        streetWorld = (seedOverride != null)
            ? new PlagueStreetWorld(initialDifficulty, seedOverride)
            : new PlagueStreetWorld(initialDifficulty);
        return streetWorld;
    }

    @Override
    public GameWorld getWorld() {
        return streetWorld;
    }

    @Override
    public String getDesiredMusicTrack() {
        if (streetWorld == null || !streetWorld.isBossArenaLocked()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        PlagueDoctorBoss boss = streetWorld.getBoss();
        if (boss == null || boss.isDefeated()) {
            return AssetsManager.MUSIC_PHASE1;
        }
        return boss.isPhase2() ? AssetsManager.MUSIC_PHASE3 : AssetsManager.MUSIC_PHASE2;
    }

    @Override
    public float[] getBossWarpPoint() {
        return streetWorld != null ? new float[] { streetWorld.getBossArenaMinX() + 40f, PlagueStreetWorld.FLOOR_Y } : null;
    }

    @Override
    public void onInteract(LevelContext ctx) {
        if (streetWorld == null || ctx == null) return;
        if (streetWorld.isExitPortalActive() && streetWorld.isNearExitPortal(ctx.getPlayer())) {
            ctx.transitionToNextLevel(new BattleshipBossState(GameSettings.getInstance().getDifficulty()));
        }
    }

    @Override
    public void updateAfterCombat(LevelContext ctx, float dt) {
        if (streetWorld == null || ctx == null) return;
        streetWorld.updateEncounter(dt, ctx.getPlayer(), ctx.getProjectileManager());

        PlagueDoctorBoss boss = streetWorld.getBoss();
        if (boss.consumePendingPhase2Transition() && !phase2BannerShown) {
            phase2BannerShown = true;
            ctx.showBanner("THE DOCTOR",
                "The Plague consumes all! Flee the shadows if you can!",
                4.0f, "PLAGUE ASCENDANT!", 2.2f);
            ctx.triggerScreenShake(0.30f, 4.4f);
        }

        if (boss.isDefeated() && !upgradeOffered) {
            upgradeOffered = true;
            ctx.showBanner("VICTORY",
                "The Doctor defeated! Choose your blessing, then enter the portal to Level 3.",
                4.2f, null, 0f);
            ctx.openUpgradeSelect(2);
        }
    }

    @Override
    public void resolveLevelHazards(LevelContext ctx, Rectangle playerHurtbox) {
        if (streetWorld == null || ctx == null) return;
        Player player = ctx.getPlayer();
        PlagueDoctorBoss boss = streetWorld.getBoss();

        // sigil detonations -> damage & shadow conjuration if player is hit
        float pCenterX = playerHurtbox.x + playerHurtbox.width * 0.5f;
        float pCenterY = playerHurtbox.y + playerHurtbox.height * 0.5f;
        for (PlagueSigil sigil : streetWorld.getSigils()) {
            if (sigil.consumeDetonation()) {
                ctx.spawnBlast(sigil.getCx(), sigil.getCy(), sigil.getRadius());
                ctx.triggerScreenShake(0.20f, 3.0f);
                float dist = (float) Math.hypot(pCenterX - sigil.getCx(), pCenterY - sigil.getCy());
                if (dist <= sigil.getRadius()) {
                    int dealt = player.takeDamage(sigil.getDamage());
                    if (dealt > 0) {
                        ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                            "-" + dealt, Color.SALMON);
                        if (sigil.spawnsShadowOnHit()) {
                            boss.onSigilHitPlayer(streetWorld.getShadows());
                            ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 24f,
                                "SHADOW CONJURED!", Color.VIOLET);
                        }
                    }
                }
            }
        }

        // summoned dragon charges & villager bleed bites
        for (PlagueMinion minion : streetWorld.getMinions()) {
            if (!minion.isActive()) continue;
            int dealt = minion.tryConsumePlayerHit(playerHurtbox);
            if (dealt > 0) {
                int actual = player.takeDamage(dealt);
                if (actual > 0) {
                    ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + actual, Color.SALMON);
                    if (minion.inflictsBleed()) {
                        player.applyBleed(minion.getBleedFraction(), minion.getBleedDuration());
                        ctx.getFloatingText().spawn(player.getX(), player.getY() + Player.HEIGHT + 24f,
                            "BLEED!", Color.SCARLET);
                    }
                    break;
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
        if (streetWorld != null && streetWorld.isBossArenaLocked()) {
            outTargetXYZ[0] = streetWorld.getBossCamX();
            outTargetXYZ[1] = streetWorld.getBossCamY();
            outTargetXYZ[2] = streetWorld.getBossZoom();
            return true;
        }
        return false;
    }

    @Override
    public void renderHudShapes(LevelContext ctx, ShapeRenderer sr) {
        if (streetWorld == null || !streetWorld.isBossArenaLocked()) return;
        PlagueDoctorBoss boss = streetWorld.getBoss();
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

        Color fill = switch (boss.getBossState()) {
            case CENTER_PUNISH -> Color.GOLD;
            case CENTER_BURST -> Color.LIME;
            default -> boss.isPhase2() ? Color.VIOLET : new Color(0.75f, 0.22f, 0.30f, 1f);
        };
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
        String seedStr = (streetWorld != null) ? "  -  Seed: " + streetWorld.getSeedLabel() : "";
        return "  -  Level 2  -  " + settings.getDifficulty().getDisplayName() + seedStr;
    }

    @Override
    public void renderHudText(LevelContext ctx, String interactKey) {
        if (streetWorld == null || !streetWorld.isBossArenaLocked()) return;
        PlagueDoctorBoss boss = streetWorld.getBoss();

        if (boss.isActive()) {
            String status;
            Color color;
            switch (boss.getBossState()) {
                case CENTER_PUNISH -> {
                    status = "THE DOCTOR STAGGERED! ATTACK NOW! (" + String.format("%.1fs", boss.getPunishTimer()) + ")";
                    color = Color.GOLD;
                }
                case CENTER_BURST -> {
                    status = "THE DOCTOR — CENTER GEOMETRIC BURST (" + boss.getHp() + "/" + boss.getMaxHp() + ")";
                    color = Color.LIME;
                }
                default -> {
                    String pLabel = boss.isPhase2() ? " [PHASE 2]" : "";
                    int sc = streetWorld.getShadows().size();
                    String sLabel = sc > 0 ? "  -  Shadows: " + sc : "";
                    status = "THE DOCTOR" + pLabel + " (" + boss.getHp() + "/" + boss.getMaxHp() + ")" + sLabel;
                    color = boss.isPhase2() ? Color.VIOLET : Color.SALMON;
                }
            }
            ctx.drawCenteredText(status, ctx.getUiWidth() / 2f + 160f, ctx.getUiHeight() - 24f, 1.15f, color);
        } else {
            ctx.drawCenteredText("THE DOCTOR DEFEATED — ENTER PORTAL TO LEVEL 3",
                ctx.getUiWidth() / 2f + 160f, ctx.getUiHeight() - 24f, 1.15f, Color.GOLD);
        }

        if (streetWorld.isExitPortalActive()) {
            Rectangle p = streetWorld.getExitPortalBounds();
            ctx.drawWorldText("LEVEL 3 PORTAL", p.x + p.width * 0.5f, p.y + p.height + 16f, 1.15f, Color.SCARLET);
            if (streetWorld.isNearExitPortal(ctx.getPlayer())) {
                ctx.drawWorldText("[" + interactKey + "] Enter Land Battleship (Level 3)",
                    p.x + p.width * 0.5f, p.y + p.height + 34f, 1.05f, Color.GOLD);
            }
        }
    }
}
