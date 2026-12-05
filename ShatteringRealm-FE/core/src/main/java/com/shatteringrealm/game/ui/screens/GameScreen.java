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
import com.badlogic.gdx.graphics.g2d.TextureRegion;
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
import com.shatteringrealm.game.entities.hazards.DeckArtilleryStrike;
import com.shatteringrealm.game.entities.hazards.ExplosiveBarrel;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.managers.AssetsManager;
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
import java.util.Random;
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
    private BitmapFont headerFont;
    private BitmapFont menuFont;
    private BitmapFont bodyFont;
    private BitmapFont fallbackFont;
    private boolean ownsFallbackFont = false;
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

    // Camera zoom, hitstop & screen shake
    private float camBaseX;
    private float camBaseY;
    private float hitstopTimer = 0f;
    private float shakeTimer = 0f;
    private float shakeDuration = 0f;
    private float shakeIntensity = 0f;
    private final Random shakeRng = new Random();

    // Non-blocking lore speech banner & horn onomatopoeia popup
    private String bannerSpeaker = null;
    private String bannerText = null;
    private float bannerTimer = 0f;
    private String sfxPopupText = null;
    private float sfxPopupTimer = 0f;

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

        AssetsManager assets = game.getAssetsManager();
        if (assets != null) {
            assets.initializeCustomAssets();
            headerFont = assets.getHeaderFont();
            menuFont = assets.getMenuFont();
            bodyFont = assets.getBodyFont();
        }
        if (headerFont == null || menuFont == null || bodyFont == null) {
            fallbackFont = new BitmapFont();
            ownsFallbackFont = true;
            if (headerFont == null) headerFont = fallbackFont;
            if (menuFont == null) menuFont = fallbackFont;
            if (bodyFont == null) bodyFont = fallbackFont;
        }

        floatingText = new FloatingDamageText();

        world = (levelType == LevelType.BATTLESHIP_BOSS)
            ? new BattleshipBossWorld(GameSettings.getInstance().getDifficulty())
            : new TrainingRoomWorld();

        player = new Player(world.getSpawnX(), world.getSpawnY());
        if (startingWeapon != null) {
            player.equipWeapon(WeaponFactory.createWeapon(startingWeapon));
        }

        projectileManager = new ProjectileManager(64);
        inputHandler = new InputHandler();

        camBaseX = Math.max(WORLD_WIDTH / 2f, world.getSpawnX());
        camBaseY = Math.max(WORLD_HEIGHT / 2f, world.getSpawnY() + 34f);
        worldCamera.zoom = 1.0f;
        updateCamera(0f, 1f);

        if (game.getAudioManager() != null) {
            game.getAudioManager().fadeMusicTo(AssetsManager.MUSIC_PHASE1, 0.7f, true);
        }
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
        batch.setProjectionMatrix(worldCamera.combined);
        world.renderBackground(shapeRenderer, batch, worldCamera.position.x, worldCamera.position.y, WORLD_WIDTH, WORLD_HEIGHT);
        world.render(shapeRenderer, batch);
        world.renderTelegraphs(shapeRenderer);
        renderBlastVisuals();
        player.render(shapeRenderer, batch);
        projectileManager.renderDebug(shapeRenderer);

        // --- UI & PROJECTED WORLD TEXT PASS ---
        uiViewport.apply();
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        batch.setProjectionMatrix(uiCamera.combined);

        renderDarkHallwayAmbiance();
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

            if (world instanceof BattleshipBossWorld bossWorld && bossWorld.isCutsceneActive()) {
                if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_MONOLOGUE
                    && (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE))) {
                    bossWorld.advanceCutscene();
                }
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

    private void triggerHitstop(float duration) {
        if (duration > this.hitstopTimer) {
            this.hitstopTimer = duration;
        }
    }

    private void updateGameplay(float dt) {
        if (bannerTimer > 0f) bannerTimer = Math.max(0f, bannerTimer - dt);
        if (sfxPopupTimer > 0f) sfxPopupTimer = Math.max(0f, sfxPopupTimer - dt);

        // 0. Hitstop freeze-frame juice (keeps screen shake & camera alive)
        if (hitstopTimer > 0f) {
            hitstopTimer = Math.max(0f, hitstopTimer - dt);
            updateCamera(dt, Math.min(1f, dt * 8f));
            return;
        }

        // 1. Update world (moving platforms compute dx/dy first!)
        world.update(dt);

        // 1b. Cutscene freeze (camera zooms out, Captain talks, turrets rise with shake)
        if (world instanceof BattleshipBossWorld bossWorld && bossWorld.isCutsceneActive()) {
            bossWorld.updateBossEncounter(dt, player, projectileManager, GameSettings.getInstance().getDifficulty());
            if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_TURRETS_RISING) {
                triggerScreenShake(0.18f, 3.8f);
            }
            floatingText.update(dt);
            updateCamera(dt, Math.min(1f, dt * 6f));
            return;
        }

        // 1c. Intro hallway lore speech & ship horn triggers
        if (world instanceof BattleshipBossWorld bossWorld) {
            BattleshipBossWorld.StoryEvent storyEvent = bossWorld.pollStoryEvent(player);
            if (storyEvent != null) {
                bannerSpeaker = storyEvent.speaker;
                bannerText = storyEvent.text;
                bannerTimer = 4.4f;
                if (storyEvent.onomatopoeia != null) {
                    sfxPopupText = storyEvent.onomatopoeia;
                    sfxPopupTimer = 2.4f;
                }
                if (storyEvent.shakeDuration > 0f) {
                    triggerScreenShake(storyEvent.shakeDuration, storyEvent.shakeIntensity);
                }
            }
        }

        // 2. Update player, hydraulic jump pads, & weapon combat
        player.update(dt, world);
        for (JumpPad pad : world.getJumpPads()) {
            if (pad.tryLaunch(player)) {
                floatingText.spawn(pad.getCenterX(), pad.getTopY() + 12f, "BOOST!", Color.CYAN);
            }
        }
        projectileManager.update(dt, world);
        player.updateWeaponCombat(projectileManager);

        if (player.getWeapon() instanceof WarAxeWeapon axe) {
            for (WarAxeWeapon.ParryEvent ev : axe.consumeParryEvents()) {
                if (ev.perfect) {
                    floatingText.spawn(ev.x, ev.y + 10f, "PERFECT PARRY!", Color.GOLD);
                    triggerHitstop(0.045f);
                    triggerScreenShake(0.14f, 2.6f);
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

        // 4. Update Top Deck Mortar Rain, Boss Arena cycle, Phase 2 Bridge & Death Sequence
        if (world instanceof BattleshipBossWorld bossWorld) {
            bossWorld.updateTopDeckArtillery(dt, player, GameSettings.getInstance().getDifficulty());
            bossWorld.updateBossEncounter(dt, player, projectileManager, GameSettings.getInstance().getDifficulty());

            if (bossWorld.consumePendingClearProjectiles()) {
                projectileManager.clear();
                bannerSpeaker = "CAPTAIN (COMMAND BRIDGE)";
                bannerText = "[Placeholder] Tch—this isn't over! We'll meet in the next realm!!";
                bannerTimer = 3.2f;
            }
            float[] blastPt = bossWorld.pollBridgeExplosionPoint(dt);
            if (blastPt != null) {
                activeBlasts.add(new BlastVisual(blastPt[0], blastPt[1], 42f));
                triggerScreenShake(0.24f, 4.8f);
            }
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

        // 8. Update camera (locks & zooms out in Boss Arena + applies screen shake)
        updateCamera(dt, Math.min(1f, dt * 8f));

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
                if (target instanceof BattleshipPart part && part.getPartType() == BattleshipPart.PartType.TURRET) {
                    activeBlasts.add(new BlastVisual(target.getCenterX(), target.getCenterY(), 34f));
                    triggerHitstop(0.055f);
                    triggerScreenShake(0.28f, 4.2f);
                }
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
            if (enemy.consumePendingEliteOrbDrop()) {
                world.spawnHealthOrb(enemy.getCenterX() - HealthOrb.SIZE / 2f,
                    enemy.getY() + 4f, 35);
            }
        }
    }

    private void triggerBarrelExplosion(ExplosiveBarrel source) {
        float cx = source.getCenterX();
        float cy = source.getCenterY();
        activeBlasts.add(new BlastVisual(cx, cy, ExplosiveBarrel.BLAST_RADIUS));
        triggerHitstop(0.035f);
        triggerScreenShake(0.22f, 3.5f);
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

        // 4. Top Deck Mortar Rain impacts
        if (world instanceof BattleshipBossWorld bossWorld) {
            float pCenterX = hurtbox.x + hurtbox.width / 2f;
            float pCenterY = hurtbox.y + hurtbox.height / 2f;
            for (DeckArtilleryStrike strike : bossWorld.getDeckStrikes()) {
                if (strike.consumeImpact()) {
                    activeBlasts.add(new BlastVisual(strike.getTargetX(), strike.getImpactY(), strike.getBlastRadius()));
                    triggerScreenShake(0.22f, 3.4f);
                    float dist = (float) Math.hypot(pCenterX - strike.getTargetX(), pCenterY - strike.getImpactY());
                    if (dist <= strike.getBlastRadius()) {
                        int dealt = player.takeDamage(strike.getDamage());
                        if (dealt > 0) {
                            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 10f,
                                "-" + dealt, Color.SALMON);
                        }
                    }
                }
            }
        }

        // 5. Health Orbs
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

    private void triggerScreenShake(float duration, float intensity) {
        if (intensity >= this.shakeIntensity || this.shakeTimer <= 0f) {
            this.shakeDuration = Math.max(0.01f, duration);
            this.shakeTimer = duration;
            this.shakeIntensity = intensity;
        }
    }

    private void updateCamera(float dt, float lerp) {
        float targetX;
        float targetY;
        float targetZoom = 1.0f;

        if (world instanceof BattleshipBossWorld bossWorld && bossWorld.isBossArenaLocked()) {
            targetX = bossWorld.getBossCamX();
            targetY = bossWorld.getBossCamY();
            targetZoom = bossWorld.getBossZoom();
        } else {
            float minX = WORLD_WIDTH / 2f;
            float maxX = Math.max(minX, world.getWorldWidth() - WORLD_WIDTH / 2f);
            targetX = Math.max(minX, Math.min(player.getX(), maxX));

            float minY = WORLD_HEIGHT / 2f;
            float maxY = Math.max(minY, world.getWorldHeight() - WORLD_HEIGHT / 2f);
            targetY = Math.max(minY, Math.min(player.getY() + 34f, maxY));
        }

        camBaseX += (targetX - camBaseX) * lerp;
        camBaseY += (targetY - camBaseY) * lerp;
        worldCamera.zoom += (targetZoom - worldCamera.zoom) * lerp;

        float offsetX = 0f;
        float offsetY = 0f;
        if (shakeTimer > 0f) {
            shakeTimer = Math.max(0f, shakeTimer - dt);
            float amp = shakeIntensity * (shakeTimer / Math.max(0.01f, shakeDuration));
            offsetX = (shakeRng.nextFloat() * 2f - 1f) * amp;
            offsetY = (shakeRng.nextFloat() * 2f - 1f) * amp;
        }

        worldCamera.position.set(camBaseX + offsetX, camBaseY + offsetY, 0f);
        worldCamera.update();
    }

    private void renderDarkHallwayAmbiance() {
        if (!(world instanceof BattleshipBossWorld bossWorld)) return;
        float hallEnd = bossWorld.getIntroHallwayEndX();
        if (player.getX() >= hallEnd || player.getY() >= 220f) return;

        float fade = Math.max(0f, Math.min(1f, (hallEnd - player.getX()) / 240f));
        float alpha = 0.36f * fade;
        if (alpha <= 0.01f) return;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0f, 0f, 0.03f, alpha);
        shapeRenderer.rect(0f, 0f, UI_WIDTH, UI_HEIGHT);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);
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
        shapeRenderer.setColor(0.05f, 0.06f, 0.10f, 0.80f);
        shapeRenderer.rect(18f, UI_HEIGHT - 154f, 490f, 136f);

        // Player HP bar
        float hpBarX = 32f;
        float hpBarY = UI_HEIGHT - 48f;
        float hpBarW = 240f;
        float hpBarH = 22f;
        shapeRenderer.setColor(0.22f, 0.10f, 0.12f, 1f);
        shapeRenderer.rect(hpBarX, hpBarY, hpBarW, hpBarH);
        shapeRenderer.setColor(player.isInvulnerable() ? Color.GOLD : new Color(0.22f, 0.85f, 0.42f, 1f));
        shapeRenderer.rect(hpBarX, hpBarY, hpBarW * player.getHpPercent(), hpBarH);

        // Roll cooldown bar
        float rollBarX = hpBarX + hpBarW + 18f;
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
        String hpText = "HP: " + player.getHp() + " / " + player.getMaxHp();
        drawLeftText(bodyFont, hpText, hpBarX + 8f, getBarCenteredY(bodyFont, hpText, 0.85f, hpBarY, hpBarH),
            0.85f, Color.WHITE);
        String rollText = player.getRollCooldownRatio() >= 1f ? "Roll Ready" : "Cooldown";
        drawLeftText(bodyFont, rollText, rollBarX + 8f, getBarCenteredY(bodyFont, rollText, 0.85f, hpBarY, hpBarH),
            0.85f, Color.WHITE);

        String zone = world.getZoneName(player.getX(), player.getY());
        String weaponName = player.hasWeapon() ? formatWeaponName(player.getWeapon().getType()) : "None";
        String runInfo = (world instanceof BattleshipBossWorld bw)
            ? "   |   " + settings.getDifficulty().getDisplayName() + "   |   Seed: " + bw.getSeedLabel()
            : "";
        drawLeftText(bodyFont, zone, 30f, UI_HEIGHT - 64f, 1.0f, Color.WHITE);
        drawLeftText(bodyFont, "Weapon: " + weaponName + runInfo,
            30f, UI_HEIGHT - 92f, 0.92f, player.hasWeapon() ? Color.GOLD : Color.SALMON);
        drawLeftText(bodyFont, interactKey + ": Interact   |   Ctrl+Down: Drop   |   ESC: Pause",
            30f, UI_HEIGHT - 122f, 0.85f, Color.LIGHT_GRAY);

        // Equipped weapon icon inside HUD box
        if (player.hasWeapon()) {
            WeaponType wType = player.getWeapon().getType();
            TextureRegion wIcon = AssetsManager.getInstance().getWeaponRegion(wType);
            if (wIcon != null) {
                float iconH = 38f;
                float aspect = (float) wIcon.getRegionWidth() / Math.max(1f, wIcon.getRegionHeight());
                float iconW = Math.min(38f, iconH * aspect);
                float ix = 492f - iconW;
                float iy = UI_HEIGHT - 134f;
                if (wType == WeaponType.BOW) {
                    batch.draw(wIcon, ix, iy, iconW / 2f, iconH / 2f, iconW, iconH, -1f, 1f, 0f);
                } else {
                    batch.draw(wIcon, ix, iy, iconW, iconH);
                }
            }
        }

        // Training room world-projected labels & interact prompts
        if (world instanceof TrainingRoomWorld trainingWorld) {
            for (TrainingRoomWorld.WeaponPedestal ped : trainingWorld.getPedestals()) {
                drawWorldText(bodyFont, ped.label, ped.getCenterX(), ped.getTopY() + 40f, 0.85f, ped.accentColor);
            }
            drawWorldText(bodyFont, "PORTAL", trainingWorld.getPortal().getCenterX(),
                trainingWorld.getPortal().getTopY() + 12f, 0.85f, new Color(0.85f, 0.55f, 1f, 1f));

            TrainingRoomWorld.WeaponPedestal nearPed = trainingWorld.getNearbyPedestal(player);
            if (nearPed != null) {
                drawWorldText(menuFont, "[" + interactKey + "] Equip " + nearPed.label,
                    nearPed.getCenterX(), nearPed.getTopY() + 60f, 0.90f, Color.WHITE);
            } else if (trainingWorld.isNearPortal(player)) {
                String prompt = player.hasWeapon()
                    ? "[" + interactKey + "] Enter Portal"
                    : "Equip a weapon first!";
                drawWorldText(menuFont, prompt, trainingWorld.getPortal().getCenterX(),
                    trainingWorld.getPortal().getTopY() + 34f, 0.90f,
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
            drawCenteredText(bodyFont, bridgeStatus, UI_WIDTH / 2f + 160f, UI_HEIGHT - 22f, 0.95f, statusColor);

            if (bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.PHASE_1_TURRETS) {
                for (BattleshipPart turret : bossWorld.getTurrets()) {
                    if (turret.isActive() && turret.getTurretState() == BattleshipPart.TurretState.VULNERABLE) {
                        drawWorldText(menuFont, "VULNERABLE!", turret.getCenterX(),
                            turret.getY() + turret.getHeight() + 20f, 0.85f, Color.GOLD);
                    }
                }
            }
        }

        // Ship horn onomatopoeia or Captain maniacal laugh popup
        String activeSfx = null;
        Color sfxColor = Color.GOLD;
        if (world instanceof BattleshipBossWorld bossWorld && bossWorld.getActiveLaughText() != null) {
            activeSfx = bossWorld.getActiveLaughText();
            sfxColor = Color.SALMON;
        } else if (sfxPopupTimer > 0f && sfxPopupText != null) {
            activeSfx = sfxPopupText;
            sfxColor = Color.YELLOW;
        }
        if (activeSfx != null) {
            float jx = (shakeRng.nextFloat() * 2f - 1f) * 6f;
            float jy = (shakeRng.nextFloat() * 2f - 1f) * 4f;
            drawCenteredText(headerFont, activeSfx, UI_WIDTH / 2f + jx, UI_HEIGHT - 165f + jy, 1.25f, Color.BLACK);
            drawCenteredText(headerFont, activeSfx, UI_WIDTH / 2f + jx - 2f, UI_HEIGHT - 163f + jy, 1.25f, sfxColor);
        }

        // Floating damage numbers
        floatingText.render(batch, menuFont, worldViewport, uiViewport, 0.95f);

        batch.end();

        // Bottom RPG Dialogue Banner (Cutscene Monologue or Intro Hallway Lore)
        String activeSpeaker = null;
        String activeLine = null;
        String promptHint = null;
        if (world instanceof BattleshipBossWorld bossWorld
            && bossWorld.getBossPhase() == BattleshipBossWorld.BossPhase.CUTSCENE_MONOLOGUE) {
            activeSpeaker = bossWorld.getCurrentMonologueSpeaker();
            activeLine = bossWorld.getCurrentMonologueText();
            promptHint = "ENTER / SPACE: Next";
        } else if (bannerTimer > 0f && bannerText != null) {
            activeSpeaker = bannerSpeaker;
            activeLine = bannerText;
        }
        if (activeLine != null) {
            renderDialogueBanner(activeSpeaker, activeLine, promptHint);
        }
    }

    private void renderDialogueBanner(String speaker, String text, String hint) {
        float boxW = 920f;
        float boxH = 112f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = 26f;

        Gdx.gl.glEnable(GL20.GL_BLEND);
        Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.05f, 0.06f, 0.11f, 0.88f);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.end();
        Gdx.gl.glDisable(GL20.GL_BLEND);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.rect(boxX + 3f, boxY + 3f, boxW - 6f, boxH - 6f);
        shapeRenderer.end();

        batch.begin();
        if (speaker != null) {
            drawLeftText(menuFont, speaker, boxX + 24f, boxY + boxH - 16f, 0.85f, Color.GOLD);
        }
        drawLeftText(bodyFont, text, boxX + 24f, boxY + boxH - 56f, 1.0f, Color.WHITE);
        if (hint != null) {
            drawLeftText(bodyFont, hint, boxX + boxW - 210f, boxY + 26f, 0.88f, Color.LIGHT_GRAY);
        }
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
                title = "Paused";
                options = PAUSE_OPTIONS;
            }
            case DIFFICULTY_SELECT -> {
                title = "Select Difficulty";
                options = DIFFICULTY_OPTIONS;
            }
            case STAGE_CLEAR -> {
                title = "Battleship Destroyed!";
                subtitle = "The Captain fled to another realm! [Boss Buff Slot: TBD]";
                options = CLEAR_OPTIONS;
            }
            case GAME_OVER -> {
                title = "Game Over";
                subtitle = "Your run ended aboard the Land Battleship.";
                titleColor = Color.SALMON;
                options = GAME_OVER_OPTIONS;
            }
            default -> {
                return;
            }
        }

        batch.begin();
        drawCenteredText(headerFont, title, UI_WIDTH / 2f, boxY + boxH - 28f, 0.88f, titleColor);
        if (subtitle != null) {
            drawCenteredText(bodyFont, subtitle, UI_WIDTH / 2f, boxY + boxH - 76f, 0.92f, Color.LIGHT_GRAY);
        }

        float startY = boxY + boxH - (subtitle != null ? 130f : 108f);
        float step = 48f;
        for (int i = 0; i < options.length; i++) {
            boolean selected = (i == menuIndex);
            String label = selected ? "> " + options[i] + " <" : options[i];
            drawCenteredText(menuFont, label, UI_WIDTH / 2f, startY - i * step, 0.95f, selected ? Color.GOLD : Color.WHITE);
        }

        drawCenteredText(bodyFont, "W/S or Arrows: Move   |   ENTER / SPACE: Confirm",
            UI_WIDTH / 2f, boxY + 30f, 0.88f, Color.GRAY);
        batch.end();
    }

    private float getBarCenteredY(BitmapFont f, String text, float scale, float barY, float barH) {
        f.getData().setScale(scale);
        layout.setText(f, text);
        float textY = barY + (barH + layout.height) / 2f;
        f.getData().setScale(1f);
        return textY;
    }

    private void drawWorldText(BitmapFont f, String text, float worldX, float worldY, float scale, Color color) {
        tmpProj.set(worldX, worldY, 0f);
        worldViewport.project(tmpProj);
        float normX = (tmpProj.x - worldViewport.getScreenX()) / Math.max(1f, worldViewport.getScreenWidth());
        float normY = (tmpProj.y - worldViewport.getScreenY()) / Math.max(1f, worldViewport.getScreenHeight());
        float uiX = normX * UI_WIDTH;
        float uiY = normY * UI_HEIGHT;

        if (uiX < -120f || uiX > UI_WIDTH + 120f || uiY < -50f || uiY > UI_HEIGHT + 50f) {
            return;
        }

        f.getData().setScale(scale);
        layout.setText(f, text);

        f.setColor(0f, 0f, 0f, 0.85f);
        f.draw(batch, text, uiX - layout.width / 2f + 1.5f, uiY - 1.5f);

        f.setColor(color);
        f.draw(batch, text, uiX - layout.width / 2f, uiY);
        f.getData().setScale(1f);
    }

    private void drawCenteredText(BitmapFont f, String text, float cx, float y, float scale, Color color) {
        f.getData().setScale(scale);
        f.setColor(color);
        layout.setText(f, text);
        f.draw(batch, text, cx - layout.width / 2f, y);
        f.getData().setScale(1f);
    }

    private void drawLeftText(BitmapFont f, String text, float x, float y, float scale, Color color) {
        f.getData().setScale(scale);
        f.setColor(color);
        f.draw(batch, text, x, y);
        f.getData().setScale(1f);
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
        if (ownsFallbackFont && fallbackFont != null) fallbackFont.dispose();
    }
}
