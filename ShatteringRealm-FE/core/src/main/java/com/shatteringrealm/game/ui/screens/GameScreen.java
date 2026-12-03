package com.shatteringrealm.game.ui.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shatteringrealm.game.ShatteringRealmGame;
import com.shatteringrealm.game.commands.Command;
import com.shatteringrealm.game.commands.InputHandler;
import com.shatteringrealm.game.entities.CombatTarget;
import com.shatteringrealm.game.entities.HealthOrb;
import com.shatteringrealm.game.entities.bosses.BattleshipPart;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.ExplosiveBarrel;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.systems.WeaponFactory;
import com.shatteringrealm.game.ui.FloatingDamageText;
import com.shatteringrealm.game.weapons.DualBladesWeapon;
import com.shatteringrealm.game.weapons.WarAxeWeapon;
import com.shatteringrealm.game.weapons.Weapon;
import com.shatteringrealm.game.weapons.WeaponType;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.levels.BattleshipBossWorld;
import com.shatteringrealm.game.world.levels.TrainingRoomWorld;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Main gameplay screen handling the Training Room, Land Battleship Boss Level,
 * bullet-hell combat, War Axe perfect parry feedback, Boss Arena camera lock,
 * HUD, Pause menu, Difficulty Selection, Stage Clear, and Game Over overlays.
 */
public class GameScreen extends ScreenAdapter {

    public enum LevelType {
        TRAINING_ROOM,
        BATTLESHIP_BOSS
    }

    private enum OverlayState {
        NONE,
        PAUSE,
        DIFFICULTY_SELECT,
        STAGE_CLEAR,
        GAME_OVER
    }

    private static class BlastVisual {
        final float x, y, maxRadius;
        float elapsed = 0f;
        final float duration = 0.28f;

        BlastVisual(float x, float y, float maxRadius) {
            this.x = x;
            this.y = y;
            this.maxRadius = maxRadius;
        }
    }

    public static final float WORLD_WIDTH  = 480f;
    public static final float WORLD_HEIGHT = 270f;
    private static final float UI_WIDTH  = 1280f;
    private static final float UI_HEIGHT = 720f;

    private static final String[] PAUSE_OPTIONS = { "Play", "Exit" };
    private static final String[] DIFFICULTY_OPTIONS = { "Easy", "Normal", "Hard", "Cancel" };
    private static final String[] CLEAR_OPTIONS = { "Return to Training Room", "Return to Title Screen" };
    private static final String[] GAME_OVER_OPTIONS = { "Return to Training Room", "Return to Title Screen" };

    private final ShatteringRealmGame game;
    private final LevelType levelType;
    private final WeaponType startingWeapon;

    private OrthographicCamera worldCamera;
    private Viewport worldViewport;
    private OrthographicCamera uiCamera;
    private Viewport uiViewport;

    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();
    private final Vector3 tmpProj = new Vector3();

    private Player player;
    private GameWorld world;
    private ProjectileManager projectileManager;
    private InputHandler inputHandler;
    private FloatingDamageText floatingText;

    // Melee hit deduplication per swing / combo step
    private boolean wasMeleeAttacking = false;
    private int lastComboStep = -1;
    private final Set<CombatTarget> currentSwingHits = new HashSet<>();
    private final List<BlastVisual> activeBlasts = new ArrayList<>();

    // Overlay modal state
    private OverlayState overlayState = OverlayState.NONE;
    private int menuIndex = 0;

    public GameScreen(ShatteringRealmGame game) {
        this(game, LevelType.TRAINING_ROOM, null);
    }

    public GameScreen(ShatteringRealmGame game, LevelType levelType, WeaponType startingWeapon) {
        this.game = game;
        this.levelType = (levelType != null) ? levelType : LevelType.TRAINING_ROOM;
        this.startingWeapon = startingWeapon;
    }

    @Override
    public void show() {
        worldCamera = new OrthographicCamera();
        worldViewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, worldCamera);

        uiCamera = new OrthographicCamera();
        uiViewport = new FitViewport(UI_WIDTH, UI_HEIGHT, uiCamera);
        uiCamera.position.set(UI_WIDTH / 2f, UI_HEIGHT / 2f, 0f);
        uiCamera.update();

        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();
        font = new BitmapFont();
        floatingText = new FloatingDamageText();

        world = (levelType == LevelType.BATTLESHIP_BOSS)
            ? new BattleshipBossWorld()
            : new TrainingRoomWorld();

        player = new Player(world.getSpawnX(), world.getSpawnY());
        if (startingWeapon != null) {
            player.equipWeapon(WeaponFactory.createWeapon(startingWeapon));
        }

        projectileManager = new ProjectileManager(64);
        inputHandler = new InputHandler();

        updateCamera(1f);
    }

    @Override
    public void render(float delta) {
        float dt = Math.min(delta, 1f / 30f);

        if (handleOverlayOrGameplayInput(dt)) {
            return;
        }

        if (overlayState == OverlayState.NONE) {
            updateGameplay(dt);
        }

        // --- CLEAR ---
        Gdx.gl.glClearColor(0.07f, 0.08f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // --- WORLD RENDER PASS ---
        worldViewport.apply();
        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        world.renderBackground(shapeRenderer, worldCamera.position.x, worldCamera.position.y, WORLD_WIDTH, WORLD_HEIGHT);
        world.render(shapeRenderer);
        world.renderTelegraphs(shapeRenderer);
        renderBlastVisuals();
        player.render(shapeRenderer);
        projectileManager.renderDebug(shapeRenderer);

        // --- UI & PROJECTED WORLD TEXT PASS ---
        uiViewport.apply();
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        batch.setProjectionMatrix(uiCamera.combined);

        renderHudAndPrompts();

        if (overlayState != OverlayState.NONE) {
            renderOverlayModal();
        }

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
    }

    // ══════════════════════════════════════════════════════════════
    //  INPUT & GAMEPLAY UPDATE
    // ══════════════════════════════════════════════════════════════

    private boolean handleOverlayOrGameplayInput(float dt) {
        if (Gdx.input == null) return false;

        if (overlayState == OverlayState.NONE) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                overlayState = OverlayState.PAUSE;
                menuIndex = 0;
                return false;
            }

            for (Command command : inputHandler.handleInput(dt)) {
                command.execute(player, projectileManager);
            }

            if (world instanceof TrainingRoomWorld trainingWorld && inputHandler.isInteractJustPressed()) {
                handleTrainingInteractions(trainingWorld);
            }
            return false;
        }

        // Keyboard-only modal navigation
        boolean up = Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W);
        boolean down = Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S);
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        boolean esc = Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE);

        switch (overlayState) {
            case PAUSE -> {
                if (up) menuIndex = (menuIndex - 1 + PAUSE_OPTIONS.length) % PAUSE_OPTIONS.length;
                if (down) menuIndex = (menuIndex + 1) % PAUSE_OPTIONS.length;
                if (esc) {
                    overlayState = OverlayState.NONE;
                } else if (confirm) {
                    if (menuIndex == 0) {
                        overlayState = OverlayState.NONE;
                    } else {
                        game.setScreen(new TitleScreen(game));
                        dispose();
                        return true;
                    }
                }
            }
            case DIFFICULTY_SELECT -> {
                if (up) menuIndex = (menuIndex - 1 + DIFFICULTY_OPTIONS.length) % DIFFICULTY_OPTIONS.length;
                if (down) menuIndex = (menuIndex + 1) % DIFFICULTY_OPTIONS.length;
                if (esc) {
                    overlayState = OverlayState.NONE;
                } else if (confirm) {
                    if (menuIndex < 3) {
                        Difficulty chosen = switch (menuIndex) {
                            case 0 -> Difficulty.EASY;
                            case 2 -> Difficulty.HARD;
                            default -> Difficulty.NORMAL;
                        };
                        GameSettings.getInstance().setDifficulty(chosen);
                        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : null;
                        game.setScreen(new GameScreen(game, LevelType.BATTLESHIP_BOSS, equipped));
                        dispose();
                        return true;
                    } else {
                        overlayState = OverlayState.NONE;
                    }
                }
            }
            case STAGE_CLEAR -> {
                if (up) menuIndex = (menuIndex - 1 + CLEAR_OPTIONS.length) % CLEAR_OPTIONS.length;
                if (down) menuIndex = (menuIndex + 1) % CLEAR_OPTIONS.length;
                if (confirm) {
                    if (menuIndex == 0) {
                        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : null;
                        game.setScreen(new GameScreen(game, LevelType.TRAINING_ROOM, equipped));
                    } else {
                        game.setScreen(new TitleScreen(game));
                    }
                    dispose();
                    return true;
                }
            }
            case GAME_OVER -> {
                if (up) menuIndex = (menuIndex - 1 + GAME_OVER_OPTIONS.length) % GAME_OVER_OPTIONS.length;
                if (down) menuIndex = (menuIndex + 1) % GAME_OVER_OPTIONS.length;
                if (confirm) {
                    if (menuIndex == 0) {
                        // Fresh roguelike reset back to Training Room
                        game.setScreen(new GameScreen(game, LevelType.TRAINING_ROOM, null));
                    } else {
                        game.setScreen(new TitleScreen(game));
                    }
                    dispose();
                    return true;
                }
            }
            default -> {}
        }
        return false;
    }

    private void handleTrainingInteractions(TrainingRoomWorld trainingWorld) {
        TrainingRoomWorld.WeaponPedestal pedestal = trainingWorld.getNearbyPedestal(player);
        if (pedestal != null) {
            player.equipWeapon(WeaponFactory.createWeapon(pedestal.weaponType));
            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                "Equipped " + pedestal.label + "!", pedestal.accentColor);
            return;
        }

        if (trainingWorld.isNearPortal(player)) {
            if (!player.hasWeapon()) {
                floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                    "Equip a weapon first!", Color.SALMON);
            } else {
                overlayState = OverlayState.DIFFICULTY_SELECT;
                menuIndex = GameSettings.getInstance().getDifficulty().ordinal();
            }
        }
    }

    private void updateGameplay(float dt) {
        // 1. Update world (moving platforms compute dx/dy first!)
        world.update(dt);

        // 2. Update player & weapon combat
        player.update(dt, world);
        projectileManager.update(dt, world);
        player.updateWeaponCombat(projectileManager);

        if (player.getWeapon() instanceof WarAxeWeapon axe) {
            for (WarAxeWeapon.ParryEvent ev : axe.consumeParryEvents()) {
                if (ev.perfect) {
                    floatingText.spawn(ev.x, ev.y + 10f, "PERFECT PARRY!", Color.GOLD);
                } else {
                    floatingText.spawn(ev.x, ev.y + 10f, "DEFLECT", Color.LIGHT_GRAY);
                }
            }
        }

        // 3. Update Enemies & Kamikaze death bursts
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive()) {
                enemy.updateAI(dt, player, projectileManager);
            }
            if (enemy.consumePendingDeathBurst()) {
                enemy.spawnDeathBurst(projectileManager);
            }
        }

        // 4. Update Boss Arena cycle & Phase 2 Bridge
        if (world instanceof BattleshipBossWorld bossWorld) {
            bossWorld.updateBossEncounter(dt, player, projectileManager, GameSettings.getInstance().getDifficulty());
        }

        // 5. Resolve player weapon/projectile hits vs targets & barrel explosions
        resolveCombatHits();

        // 6. Resolve enemy bullets, hazards, enemy melee, and health orbs vs player
        resolvePlayerDamageAndPickups();

        // 7. Update floating text & blast visuals
        floatingText.update(dt);
        Iterator<BlastVisual> blastIt = activeBlasts.iterator();
        while (blastIt.hasNext()) {
            BlastVisual bv = blastIt.next();
            bv.elapsed += dt;
            if (bv.elapsed >= bv.duration) {
                blastIt.remove();
            }
        }

        // 8. Update camera (locks to fixed screen in Boss Arena)
        updateCamera(Math.min(1f, dt * 10f));

        // 9. Check Game Over / Stage Clear
        if (player.isDead()) {
            overlayState = OverlayState.GAME_OVER;
            menuIndex = 0;
        } else if (world instanceof BattleshipBossWorld bossWorld && bossWorld.isBossDefeated()) {
            overlayState = OverlayState.STAGE_CLEAR;
            menuIndex = 0;
        }
    }

    private void resolveCombatHits() {
        Weapon weapon = player.getWeapon();

        // Melee weapon hitbox resolution
        if (weapon != null) {
            boolean attacking = weapon.isAttacking();
            int comboStep = (weapon instanceof DualBladesWeapon dual) ? dual.getComboStep() : -1;

            if (!attacking) {
                wasMeleeAttacking = false;
                lastComboStep = -1;
                currentSwingHits.clear();
            } else {
                if (!wasMeleeAttacking || comboStep != lastComboStep) {
                    currentSwingHits.clear();
                    wasMeleeAttacking = true;
                    lastComboStep = comboStep;
                }

                Rectangle meleeBox = weapon.getMeleeHitbox(player);
                if (meleeBox != null) {
                    for (CombatTarget target : world.getCombatTargets()) {
                        if (!target.isActive()) continue;
                        if (meleeBox.overlaps(target.getHurtbox()) && currentSwingHits.add(target)) {
                            applyHitToTarget(target, weapon.getDamage());
                        }
                    }
                }
            }
        } else {
            wasMeleeAttacking = false;
            currentSwingHits.clear();
        }

        // Player (and parried) projectile hitbox resolution
        for (Projectile proj : projectileManager.getActiveProjectiles()) {
            if (!proj.isActive() || !proj.isFromPlayer() || proj.isStuck()) continue;

            Rectangle projBox = proj.getHitbox();
            for (CombatTarget target : world.getCombatTargets()) {
                if (!target.isActive()) continue;
                if (projBox.overlaps(target.getHurtbox()) && proj.onHitTarget(target)) {
                    applyHitToTarget(target, proj.getDamage());
                    if (proj.isDestroyed()) break;
                }
            }
        }

        // Handle destroyed Kamikaze bots, Explosive Barrels, and Ordnance Crates
        processDestroyedSideEffects();
    }

    private void applyHitToTarget(CombatTarget target, int damage) {
        CombatTarget.HitResult result = target.receiveHit(damage);
        if (!result.hit) return;

        float textX = target.getCenterX();
        float textY = target.getY() + target.getHeight() + 8f;
        if (result.immune) {
            floatingText.spawnImmune(textX, textY);
        } else {
            floatingText.spawnDamage(textX, textY, result.damageDealt);
            if (result.destroyed) {
                floatingText.spawn(textX, textY + 14f, "DESTROYED!", Color.ORANGE);
            }
        }
    }

    private void processDestroyedSideEffects() {
        boolean triggeredExplosion;
        do {
            triggeredExplosion = false;
            for (CombatTarget target : world.getCombatTargets()) {
                if (target instanceof ExplosiveBarrel barrel) {
                    if (barrel.consumePendingDropOrb()) {
                        world.spawnHealthOrb(barrel.getCenterX() - HealthOrb.SIZE / 2f,
                            barrel.getY() + 4f, ExplosiveBarrel.ORB_HEAL_AMOUNT);
                    }
                    if (barrel.consumePendingExplosion()) {
                        triggeredExplosion = true;
                        triggerBarrelExplosion(barrel);
                    }
                }
            }
        } while (triggeredExplosion);

        for (Enemy enemy : world.getEnemies()) {
            if (enemy.consumePendingDeathBurst()) {
                enemy.spawnDeathBurst(projectileManager);
            }
        }
    }

    private void triggerBarrelExplosion(ExplosiveBarrel source) {
        float cx = source.getCenterX();
        float cy = source.getCenterY();
        activeBlasts.add(new BlastVisual(cx, cy, ExplosiveBarrel.BLAST_RADIUS));
        floatingText.spawn(cx, cy + 16f, "BOOM!", Color.ORANGE);

        for (CombatTarget other : world.getCombatTargets()) {
            if (!other.isActive() || other == source) continue;
            float dist = (float) Math.hypot(other.getCenterX() - cx, other.getCenterY() - cy);
            if (dist <= ExplosiveBarrel.BLAST_RADIUS) {
                applyHitToTarget(other, ExplosiveBarrel.BLAST_DAMAGE);
            }
        }
    }

    private void resolvePlayerDamageAndPickups() {
        Rectangle hurtbox = player.getHurtbox();

        // 1. Enemy projectiles
        for (Projectile proj : projectileManager.getActiveProjectiles()) {
            if (!proj.isActive() || proj.isFromPlayer() || proj.isStuck()) continue;
            if (proj.getHitbox().overlaps(hurtbox)) {
                int dealt = player.takeDamage(proj.getDamage());
                if (dealt > 0) {
                    proj.destroy();
                    floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + dealt, Color.SALMON);
                    break;
                }
            }
        }

        // 2. Telegraphed hazards (Steam Vents & Laser Grids)
        for (TimedHazard hazard : world.getHazards()) {
            if (hazard.isActiveHazard() && hazard.getBounds().overlaps(hurtbox)) {
                int dealt = player.takeDamage(hazard.getDamage());
                if (dealt > 0) {
                    floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + dealt, Color.SALMON);
                    break;
                }
            }
        }

        // 3. Boarding Bruiser melee cleaves
        for (Enemy enemy : world.getEnemies()) {
            if (!enemy.isActive()) continue;
            Rectangle enemyMelee = enemy.getMeleeHitbox();
            if (enemyMelee != null && enemyMelee.overlaps(hurtbox)) {
                int dealt = player.takeDamage(enemy.consumeMeleeDamage());
                if (dealt > 0) {
                    floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                        "-" + dealt, Color.SALMON);
                    break;
                }
            }
        }

        // 4. Health Orbs
        Rectangle playerBounds = player.getBounds();
        for (HealthOrb orb : world.getHealthOrbs()) {
            if (orb.isActive() && orb.getBounds().overlaps(playerBounds)) {
                int healed = player.heal(orb.getHealAmount());
                orb.collect();
                floatingText.spawn(orb.getCenterX(), orb.getCenterY() + 12f,
                    "+" + (healed > 0 ? healed : orb.getHealAmount()) + " HP", Color.GREEN);
            }
        }
    }

    private void updateCamera(float lerp) {
        float targetX;
        float targetY;

        if (world instanceof BattleshipBossWorld bossWorld && bossWorld.isBossArenaLocked()) {
            targetX = bossWorld.getBossCamX();
            targetY = bossWorld.getBossCamY();
        } else {
            float minX = WORLD_WIDTH / 2f;
            float maxX = Math.max(minX, world.getWorldWidth() - WORLD_WIDTH / 2f);
            targetX = Math.max(minX, Math.min(player.getX(), maxX));

            float minY = WORLD_HEIGHT / 2f;
            float maxY = Math.max(minY, world.getWorldHeight() - WORLD_HEIGHT / 2f);
            targetY = Math.max(minY, Math.min(player.getY() + 34f, maxY));
        }

        worldCamera.position.x += (targetX - worldCamera.position.x) * lerp;
        worldCamera.position.y += (targetY - worldCamera.position.y) * lerp;
        worldCamera.update();
    }

    private void renderBlastVisuals() {
        if (activeBlasts.isEmpty()) return;
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        for (BlastVisual bv : activeBlasts) {
            float progress = bv.elapsed / bv.duration;
            float radius = bv.maxRadius * (0.35f + 0.65f * progress);
            float alpha = Math.max(0f, 1f - progress);
            shapeRenderer.setColor(1f, 0.55f, 0.12f, alpha * 0.55f);
            shapeRenderer.circle(bv.x, bv.y, radius, 20);
            shapeRenderer.setColor(1f, 0.92f, 0.35f, alpha * 0.75f);
            shapeRenderer.circle(bv.x, bv.y, radius * 0.55f, 16);
        }
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
    }

    // ══════════════════════════════════════════════════════════════
    //  HUD, PROMPTS & MODALS
    // ══════════════════════════════════════════════════════════════

    private void renderHudAndPrompts() {
        GameSettings settings = GameSettings.getInstance();
        String interactKey = Input.Keys.toString(settings.getKeyInteract());

        // Top-left HUD panel backdrop + Player HP & Roll bars
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.05f, 0.06f, 0.10f, 0.78f);
        shapeRenderer.rect(18f, UI_HEIGHT - 146f, 455f, 128f);

        // Player HP bar
        float hpBarX = 32f;
        float hpBarY = UI_HEIGHT - 44f;
        float hpBarW = 240f;
        float hpBarH = 16f;
        shapeRenderer.setColor(0.22f, 0.10f, 0.12f, 1f);
        shapeRenderer.rect(hpBarX, hpBarY, hpBarW, hpBarH);
        shapeRenderer.setColor(player.isInvulnerable() ? Color.GOLD : new Color(0.22f, 0.85f, 0.42f, 1f));
        shapeRenderer.rect(hpBarX, hpBarY, hpBarW * player.getHpPercent(), hpBarH);

        // Roll cooldown bar
        float rollBarX = hpBarX + hpBarW + 22f;
        float rollBarW = 160f;
        shapeRenderer.setColor(0.18f, 0.20f, 0.26f, 1f);
        shapeRenderer.rect(rollBarX, hpBarY, rollBarW, hpBarH);
        float rollRatio = player.getRollCooldownRatio();
        shapeRenderer.setColor(rollRatio >= 1f ? Color.YELLOW : Color.GRAY);
        shapeRenderer.rect(rollBarX, hpBarY, rollBarW * rollRatio, hpBarH);

        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(hpBarX, hpBarY, hpBarW, hpBarH);
        shapeRenderer.rect(rollBarX, hpBarY, rollBarW, hpBarH);
        shapeRenderer.end();

        // Battleship Boss Status Bar (top-center)
        if (world instanceof BattleshipBossWorld bossWorld) {
            renderBossHudBar(bossWorld);
        }

        batch.begin();

        // Top-left HUD text
        drawLeftText("HP: " + player.getHp() + " / " + player.getMaxHp(),
            hpBarX + 8f, hpBarY + 14f, 1.05f, Color.WHITE);
        drawLeftText(player.getRollCooldownRatio() >= 1f ? "ROLL READY" : "ROLL COOLDOWN",
            rollBarX + 8f, hpBarY + 14f, 0.95f, Color.WHITE);

        String zone = world.getZoneName(player.getX(), player.getY());
        String weaponName = player.hasWeapon() ? formatWeaponName(player.getWeapon().getType()) : "None";
        drawLeftText(zone, 30f, UI_HEIGHT - 64f, 1.25f, Color.WHITE);
        drawLeftText("Weapon: " + weaponName
            + (levelType == LevelType.BATTLESHIP_BOSS ? "   |   Difficulty: " + settings.getDifficulty().getDisplayName() : ""),
            30f, UI_HEIGHT - 92f, 1.15f, player.hasWeapon() ? Color.GOLD : Color.SALMON);
        drawLeftText(interactKey + ": Interact   |   Ctrl+Down: Drop   |   ESC: Pause",
            30f, UI_HEIGHT - 118f, 1.0f, Color.LIGHT_GRAY);

        // Training room world-projected labels & interact prompts
        if (world instanceof TrainingRoomWorld trainingWorld) {
            for (TrainingRoomWorld.WeaponPedestal ped : trainingWorld.getPedestals()) {
                drawWorldText(ped.label, ped.getCenterX(), ped.getTopY() + 38f, 1.1f, ped.accentColor);
            }
            drawWorldText("PORTAL", trainingWorld.getPortal().getCenterX(),
                trainingWorld.getPortal().getTopY() + 12f, 1.1f, new Color(0.85f, 0.55f, 1f, 1f));

            TrainingRoomWorld.WeaponPedestal nearPed = trainingWorld.getNearbyPedestal(player);
            if (nearPed != null) {
                drawWorldText("[" + interactKey + "] Equip " + nearPed.label,
                    nearPed.getCenterX(), nearPed.getTopY() + 56f, 1.35f, Color.WHITE);
            } else if (trainingWorld.isNearPortal(player)) {
                String prompt = player.hasWeapon()
                    ? "[" + interactKey + "] Enter Portal"
                    : "Equip a weapon first!";
                drawWorldText(prompt, trainingWorld.getPortal().getCenterX(),
                    trainingWorld.getPortal().getTopY() + 30f, 1.35f,
                    player.hasWeapon() ? Color.WHITE : Color.SALMON);
            }
        }

        // Boss HUD text & Turret VULNERABLE! callouts
        if (world instanceof BattleshipBossWorld bossWorld) {
            int rem = bossWorld.getRemainingTurretCount();
            int total = bossWorld.getTotalTurretCount();
            BattleshipPart bridge = bossWorld.getCommandBridge();
            String bridgeStatus;
            Color statusColor;
            if (rem > 0) {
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
            drawCenteredText(bridgeStatus, UI_WIDTH / 2f + 160f, UI_HEIGHT - 24f, 1.2f, statusColor);

            if (bossWorld.isBossArenaLocked()) {
                for (BattleshipPart turret : bossWorld.getTurrets()) {
                    if (turret.isActive() && turret.getTurretState() == BattleshipPart.TurretState.VULNERABLE) {
                        drawWorldText("VULNERABLE!", turret.getCenterX(),
                            turret.getY() + turret.getHeight() + 18f, 1.1f, Color.GOLD);
                    }
                }
            }
        }

        // Floating damage numbers
        floatingText.render(batch, font, worldViewport, uiViewport);

        batch.end();
    }

    private void renderBossHudBar(BattleshipBossWorld bossWorld) {
        float barW = 460f;
        float barH = 14f;
        float barX = (UI_WIDTH - barW) / 2f + 160f;
        float barY = UI_HEIGHT - 64f;

        BattleshipPart bridge = bossWorld.getCommandBridge();
        float hpPct = bridge.getHpPercent();

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.05f, 0.06f, 0.10f, 0.80f);
        shapeRenderer.rect(barX - 18f, barY - 10f, barW + 36f, 64f);

        shapeRenderer.setColor(0.20f, 0.22f, 0.28f, 1f);
        shapeRenderer.rect(barX, barY, barW, barH);

        shapeRenderer.setColor(bridge.isInvulnerable() ? Color.CYAN : new Color(0.92f, 0.22f, 0.22f, 1f));
        shapeRenderer.rect(barX, barY, barW * hpPct, barH);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(barX, barY, barW, barH);
        shapeRenderer.end();
    }

    private void renderOverlayModal() {
        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0f, 0.65f);
        shapeRenderer.rect(0f, 0f, UI_WIDTH, UI_HEIGHT);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        float boxW = 540f;
        float boxH = (overlayState == OverlayState.DIFFICULTY_SELECT) ? 350f : 300f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.09f, 0.14f, 1f);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.rect(boxX + 3f, boxY + 3f, boxW - 6f, boxH - 6f);
        shapeRenderer.end();

        String title;
        String subtitle = null;
        Color titleColor = Color.GOLD;
        String[] options;
        switch (overlayState) {
            case PAUSE -> {
                title = "PAUSED";
                options = PAUSE_OPTIONS;
            }
            case DIFFICULTY_SELECT -> {
                title = "SELECT DIFFICULTY";
                options = DIFFICULTY_OPTIONS;
            }
            case STAGE_CLEAR -> {
                title = "BATTLESHIP BRIDGE DESTROYED!";
                subtitle = "The Captain fled to another realm! [Boss Buff Slot: TBD]";
                options = CLEAR_OPTIONS;
            }
            case GAME_OVER -> {
                title = "GAME OVER";
                subtitle = "Your run ended aboard the Land Battleship.";
                titleColor = Color.SALMON;
                options = GAME_OVER_OPTIONS;
            }
            default -> {
                return;
            }
        }

        batch.begin();
        drawCenteredText(title, UI_WIDTH / 2f, boxY + boxH - 36f, 1.75f, titleColor);
        if (subtitle != null) {
            drawCenteredText(subtitle, UI_WIDTH / 2f, boxY + boxH - 72f, 1.1f, Color.LIGHT_GRAY);
        }

        float startY = boxY + boxH - (subtitle != null ? 130f : 105f);
        float step = 48f;
        for (int i = 0; i < options.length; i++) {
            boolean selected = (i == menuIndex);
            String label = selected ? "> " + options[i] + " <" : options[i];
            drawCenteredText(label, UI_WIDTH / 2f, startY - i * step, 1.45f, selected ? Color.GOLD : Color.WHITE);
        }

        drawCenteredText("W/S or Arrows: Move   |   ENTER / SPACE: Confirm",
            UI_WIDTH / 2f, boxY + 28f, 1.1f, Color.GRAY);
        batch.end();
    }

    private void drawWorldText(String text, float worldX, float worldY, float scale, Color color) {
        tmpProj.set(worldX, worldY, 0f);
        worldViewport.project(tmpProj);
        float normX = (tmpProj.x - worldViewport.getScreenX()) / Math.max(1f, worldViewport.getScreenWidth());
        float normY = (tmpProj.y - worldViewport.getScreenY()) / Math.max(1f, worldViewport.getScreenHeight());
        float uiX = normX * UI_WIDTH;
        float uiY = normY * UI_HEIGHT;

        if (uiX < -120f || uiX > UI_WIDTH + 120f || uiY < -50f || uiY > UI_HEIGHT + 50f) {
            return;
        }

        font.getData().setScale(scale);
        layout.setText(font, text);

        font.setColor(0f, 0f, 0f, 0.85f);
        font.draw(batch, text, uiX - layout.width / 2f + 1.5f, uiY - 1.5f);

        font.setColor(color);
        font.draw(batch, text, uiX - layout.width / 2f, uiY);
    }

    private void drawCenteredText(String text, float cx, float y, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, cx - layout.width / 2f, y);
    }

    private void drawLeftText(String text, float x, float y, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        font.draw(batch, text, x, y);
    }

    private String formatWeaponName(WeaponType type) {
        if (type == null) return "None";
        return switch (type) {
            case BOW -> "Bow & Arrows";
            case DUAL_BLADES -> "Dual Blades";
            case WAR_AXE -> "War Axe";
        };
    }

    @Override
    public void resize(int width, int height) {
        worldViewport.update(width, height);
        uiViewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
    }
}
