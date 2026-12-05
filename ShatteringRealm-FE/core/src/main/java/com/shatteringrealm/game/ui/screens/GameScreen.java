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
import com.shatteringrealm.game.entities.bosses.BossPart;
import com.shatteringrealm.game.entities.bosses.ErlangShenBoss;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.patterns.state.BattleshipBossState;
import com.shatteringrealm.game.patterns.state.ChineseTempleState;
import com.shatteringrealm.game.patterns.state.GameState;
import com.shatteringrealm.game.patterns.state.LevelContext;
import com.shatteringrealm.game.patterns.state.LevelState;
import com.shatteringrealm.game.patterns.state.ScreenState;
import com.shatteringrealm.game.patterns.state.TrainingRoomState;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.systems.PlayerUpgrades;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.systems.WeaponFactory;
import com.shatteringrealm.game.ui.FloatingDamageText;
import com.shatteringrealm.game.weapons.BowWeapon;
import com.shatteringrealm.game.weapons.DualBladesWeapon;
import com.shatteringrealm.game.weapons.WarAxeWeapon;
import com.shatteringrealm.game.weapons.Weapon;
import com.shatteringrealm.game.weapons.WeaponType;
import com.shatteringrealm.game.world.GameWorld;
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
public class GameScreen extends ScreenAdapter implements GameState, LevelContext {

    public enum LevelType {
        TRAINING_ROOM,
        CHINESE_TEMPLE,
        BATTLESHIP_BOSS
    }

    private enum OverlayState {
        NONE,
        PAUSE,
        DIFFICULTY_SELECT,
        UPGRADE_SELECT,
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
    private static final String[] UPGRADE_OPTIONS = {
        "Weapon Dash Upgrade",
        "Extra Damage (+8 ATK)",
        "Extra Health (+40 Max HP)"
    };
    private static final String[] CLEAR_OPTIONS = { "Return to Training Room", "Return to Title Screen" };
    private static final String[] GAME_OVER_OPTIONS = { "Return to Training Room", "Return to Title Screen" };

    private final ShatteringRealmGame game;
    private final LevelState levelState;
    private final WeaponType startingWeapon;
    private final PlayerUpgrades upgrades;
    private boolean disposed = false;
    private final float[] camOverrideBuf = new float[3];
    private final String[] dialogueBuf = new String[3];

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
        this(game,
            switch (levelType != null ? levelType : LevelType.TRAINING_ROOM) {
                case CHINESE_TEMPLE -> new ChineseTempleState(GameSettings.getInstance().getDifficulty());
                case BATTLESHIP_BOSS -> new BattleshipBossState(GameSettings.getInstance().getDifficulty());
                default -> new TrainingRoomState();
            },
            startingWeapon,
            new PlayerUpgrades());
    }

    public GameScreen(ShatteringRealmGame game, LevelState levelState, WeaponType startingWeapon) {
        this(game, levelState, startingWeapon, new PlayerUpgrades());
    }

    public GameScreen(ShatteringRealmGame game, LevelState levelState, WeaponType startingWeapon,
                      PlayerUpgrades upgrades) {
        this.game = game;
        this.levelState = (levelState != null) ? levelState : new TrainingRoomState();
        this.startingWeapon = startingWeapon;
        this.upgrades = (upgrades != null) ? upgrades.copy() : new PlayerUpgrades();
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

        world = levelState.createWorld();

        player = new Player(world.getSpawnX(), world.getSpawnY());
        if (startingWeapon != null) {
            player.equipWeapon(WeaponFactory.createWeapon(startingWeapon));
        }
        upgrades.applyToPlayer(player);

        projectileManager = new ProjectileManager(64);
        inputHandler = new InputHandler();

        camBaseX = Math.max(WORLD_WIDTH / 2f, world.getSpawnX());
        camBaseY = Math.max(WORLD_HEIGHT / 2f, world.getSpawnY() + 34f);
        worldCamera.zoom = 1.0f;
        updateCamera(0f, 1f);

        if (game.getAudioManager() != null) {
            game.getAudioManager().playMusic("audio/music/phase1.mp3", true);
        }
    }

    @Override
    public void enter() {
        show();
    }

    @Override
    public void update(float dt) {
        if (disposed) return;
        float step = Math.min(dt, 1f / 30f);

        if (handleOverlayOrGameplayInput(step)) {
            return;
        }

        if (overlayState == OverlayState.NONE) {
            updateGameplay(step);
        }
    }

    @Override
    public void render(float delta) {
        if (disposed) return;

        // --- CLEAR ---
        Gdx.gl.glClearColor(0.07f, 0.08f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // --- WORLD RENDER PASS ---
        worldViewport.apply();
        shapeRenderer.setProjectionMatrix(worldCamera.combined);
        world.renderBackground(shapeRenderer, worldCamera.position.x, worldCamera.position.y, WORLD_WIDTH, WORLD_HEIGHT);
        world.render(shapeRenderer);
        batch.setProjectionMatrix(worldCamera.combined);
        batch.begin();
        world.renderSprites(batch);
        batch.end();
        world.renderTelegraphs(shapeRenderer);
        renderBlastVisuals();
        player.render(shapeRenderer);
        projectileManager.renderDebug(shapeRenderer);

        // --- UI & PROJECTED WORLD TEXT PASS ---
        uiViewport.apply();
        shapeRenderer.setProjectionMatrix(uiCamera.combined);
        batch.setProjectionMatrix(uiCamera.combined);

        levelState.renderAmbiance(this, shapeRenderer);
        renderHudAndPrompts();

        if (overlayState != OverlayState.NONE) {
            renderOverlayModal();
        }

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
    }

    @Override
    public void exit() {
        hide();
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

            if (levelState.handleCutsceneInput(this)) {
                return false;
            }

            for (Command command : inputHandler.handleInput(dt)) {
                command.execute(player, projectileManager);
            }

            if (inputHandler.isInteractJustPressed()) {
                levelState.onInteract(this);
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
                        game.setState(new ScreenState(new TitleScreen(game)));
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
                        game.setState(new GameScreen(game, new ChineseTempleState(chosen), equipped, new PlayerUpgrades()));
                        dispose();
                        return true;
                    } else {
                        overlayState = OverlayState.NONE;
                    }
                }
            }
            case UPGRADE_SELECT -> {
                if (up) menuIndex = (menuIndex - 1 + UPGRADE_OPTIONS.length) % UPGRADE_OPTIONS.length;
                if (down) menuIndex = (menuIndex + 1) % UPGRADE_OPTIONS.length;
                if (confirm) {
                    if (menuIndex == 0) {
                        upgrades.unlockDashUpgrade();
                        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                            "DASH UPGRADE UNLOCKED!", Color.CYAN);
                    } else if (menuIndex == 1) {
                        upgrades.addBonusDamage(8);
                        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                            "+8 BONUS DAMAGE!", Color.GOLD);
                    } else {
                        upgrades.addBonusMaxHp(40);
                        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                            "+40 MAX HP!", Color.GREEN);
                    }
                    upgrades.applyToPlayer(player);
                    overlayState = OverlayState.NONE;
                }
            }
            case STAGE_CLEAR -> {
                if (up) menuIndex = (menuIndex - 1 + CLEAR_OPTIONS.length) % CLEAR_OPTIONS.length;
                if (down) menuIndex = (menuIndex + 1) % CLEAR_OPTIONS.length;
                if (confirm) {
                    if (menuIndex == 0) {
                        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : null;
                        game.setState(new GameScreen(game, new TrainingRoomState(), equipped));
                    } else {
                        game.setState(new ScreenState(new TitleScreen(game)));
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
                        game.setState(new GameScreen(game, new TrainingRoomState(), null));
                    } else {
                        game.setState(new ScreenState(new TitleScreen(game)));
                    }
                    dispose();
                    return true;
                }
            }
            default -> {}
        }
        return false;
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

        // 1b. Level cutscene freeze
        if (levelState.updateCutscene(this, dt)) {
            floatingText.update(dt);
            updateCamera(dt, Math.min(1f, dt * 6f));
            return;
        }

        // 1c. Level events before combat
        levelState.updateBeforeCombat(this, dt);

        // 2. Update player, hydraulic jump pads, & weapon combat
        player.setCombatTargets(world.getCombatTargets());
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
        } else if (player.getWeapon() instanceof BowWeapon bow && bow.consumePendingEmpowerEvent()) {
            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f, "EMPOWERED! +50%", Color.CYAN);
            triggerHitstop(0.03f);
            triggerScreenShake(0.10f, 1.8f);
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

        // 4. Level-specific post-combat encounter & hazard updates
        levelState.updateAfterCombat(this, dt);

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
        } else if (levelState.isStageClear()) {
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
                    applyHitToTarget(target, proj.getDamage(), proj.isReflected());
                    if (proj.isDestroyed()) break;
                }
            }
        }

        // Handle destroyed Kamikaze bots, Explosive Barrels, and Ordnance Crates
        processDestroyedSideEffects();
    }

    private void applyHitToTarget(CombatTarget target, int damage) {
        applyHitToTarget(target, damage, false);
    }

    private void applyHitToTarget(CombatTarget target, int damage, boolean reflected) {
        CombatTarget.HitResult result = (reflected && target instanceof ErlangShenBoss boss)
            ? boss.receiveReflectedHit(damage)
            : target.receiveHit(damage);
        if (!result.hit) return;

        float textX = target.getCenterX();
        float textY = target.getY() + target.getHeight() + 8f;
        if (result.immune) {
            floatingText.spawnImmune(textX, textY);
        } else {
            floatingText.spawnDamage(textX, textY, result.damageDealt);
            if (result.destroyed) {
                floatingText.spawn(textX, textY + 14f, "DESTROYED!", Color.ORANGE);
                if (target instanceof BossPart part && part.getPartType() == BossPart.PartType.TURRET) {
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
                if (target instanceof DestructibleProp prop) {
                    if (prop.consumePendingDropOrb()) {
                        world.spawnHealthOrb(prop.getCenterX() - HealthOrb.SIZE / 2f,
                            prop.getY() + 4f, prop.getHealAmount());
                    }
                    if (prop.consumePendingExplosion()) {
                        triggeredExplosion = true;
                        triggerBarrelExplosion(prop);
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

    private void triggerBarrelExplosion(DestructibleProp source) {
        float cx = source.getCenterX();
        float cy = source.getCenterY();
        float blastRadius = source.getBlastRadius();
        int blastDamage = source.getBlastDamage();
        activeBlasts.add(new BlastVisual(cx, cy, blastRadius));
        triggerHitstop(0.035f);
        triggerScreenShake(0.22f, 3.5f);
        floatingText.spawn(cx, cy + 16f, "BOOM!", Color.ORANGE);

        for (CombatTarget other : world.getCombatTargets()) {
            if (!other.isActive() || other == source) continue;
            float dist = (float) Math.hypot(other.getCenterX() - cx, other.getCenterY() - cy);
            if (dist <= blastRadius) {
                applyHitToTarget(other, blastDamage);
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

        // 4. Level-specific hazards
        levelState.resolveLevelHazards(this, hurtbox);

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

    @Override
    public void triggerScreenShake(float duration, float intensity) {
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

        if (levelState.applyCameraOverride(camOverrideBuf)) {
            targetX = camOverrideBuf[0];
            targetY = camOverrideBuf[1];
            targetZoom = camOverrideBuf[2];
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

        // Level HUD shapes
        levelState.renderHudShapes(this, shapeRenderer);

        batch.begin();

        // Top-left HUD text
        drawLeftText("HP: " + player.getHp() + " / " + player.getMaxHp(),
            hpBarX + 8f, hpBarY + 14f, 1.05f, Color.WHITE);
        drawLeftText(player.getRollCooldownRatio() >= 1f ? "ROLL READY" : "ROLL COOLDOWN",
            rollBarX + 8f, hpBarY + 14f, 0.95f, Color.WHITE);

        String zone = world.getZoneName(player.getX(), player.getY());
        String weaponName = player.hasWeapon() ? formatWeaponName(player.getWeapon().getType()) : "None";
        String runInfo = levelState.getRunInfoText(settings);
        drawLeftText(zone, 30f, UI_HEIGHT - 64f, 1.25f, Color.WHITE);
        drawLeftText("Weapon: " + weaponName + runInfo,
            30f, UI_HEIGHT - 92f, 1.15f, player.hasWeapon() ? Color.GOLD : Color.SALMON);
        drawLeftText(interactKey + ": Interact   |   Ctrl+Down: Drop   |   ESC: Pause",
            30f, UI_HEIGHT - 118f, 1.0f, Color.LIGHT_GRAY);

        // Level HUD labels and prompts
        levelState.renderHudText(this, interactKey);

        // Level SFX popup
        String activeSfx = null;
        Color sfxColor = Color.GOLD;
        String levelSfx = levelState.getActiveSfxPopup();
        if (levelSfx != null) {
            activeSfx = levelSfx;
            sfxColor = Color.SALMON;
        } else if (sfxPopupTimer > 0f && sfxPopupText != null) {
            activeSfx = sfxPopupText;
            sfxColor = Color.YELLOW;
        }
        if (activeSfx != null) {
            float jx = (shakeRng.nextFloat() * 2f - 1f) * 6f;
            float jy = (shakeRng.nextFloat() * 2f - 1f) * 4f;
            drawCenteredText(activeSfx, UI_WIDTH / 2f + jx, UI_HEIGHT - 165f + jy, 2.7f, Color.BLACK);
            drawCenteredText(activeSfx, UI_WIDTH / 2f + jx - 2f, UI_HEIGHT - 163f + jy, 2.7f, sfxColor);
        }

        // Floating damage numbers
        floatingText.render(batch, font, worldViewport, uiViewport);

        batch.end();

        // Bottom RPG Dialogue Banner
        String activeSpeaker = null;
        String activeLine = null;
        String promptHint = null;
        if (levelState.fillCutsceneDialogue(dialogueBuf)) {
            activeSpeaker = dialogueBuf[0];
            activeLine = dialogueBuf[1];
            promptHint = dialogueBuf[2];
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
            drawLeftText(speaker, boxX + 24f, boxY + boxH - 18f, 1.25f, Color.GOLD);
        }
        drawLeftText(text, boxX + 24f, boxY + boxH - 54f, 1.35f, Color.WHITE);
        if (hint != null) {
            drawLeftText(hint, boxX + boxW - 210f, boxY + 24f, 1.05f, Color.LIGHT_GRAY);
        }
        batch.end();
    }

    // level context implementation

    @Override
    public Player getPlayer() { return player; }

    @Override
    public ProjectileManager getProjectileManager() { return projectileManager; }

    @Override
    public FloatingDamageText getFloatingText() { return floatingText; }

    @Override
    public float getUiWidth() { return UI_WIDTH; }

    @Override
    public float getUiHeight() { return UI_HEIGHT; }

    @Override
    public void spawnBlast(float x, float y, float maxRadius) {
        activeBlasts.add(new BlastVisual(x, y, maxRadius));
    }

    @Override
    public void showBanner(String speaker, String text, float duration, String sfxPopup, float sfxDuration) {
        this.bannerSpeaker = speaker;
        this.bannerText = text;
        this.bannerTimer = duration;
        if (sfxPopup != null) {
            this.sfxPopupText = sfxPopup;
            this.sfxPopupTimer = sfxDuration;
        }
    }

    @Override
    public void openDifficultySelect() {
        overlayState = OverlayState.DIFFICULTY_SELECT;
        menuIndex = GameSettings.getInstance().getDifficulty().ordinal();
    }

    @Override
    public void openUpgradeSelect() {
        overlayState = OverlayState.UPGRADE_SELECT;
        menuIndex = 0;
    }

    @Override
    public void transitionToNextLevel(LevelState nextLevel) {
        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : startingWeapon;
        game.setState(new GameScreen(game, nextLevel, equipped, upgrades.copy()));
        dispose();
    }

    public LevelState getLevelState() {
        return levelState;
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
            case UPGRADE_SELECT -> {
                title = "CHOOSE YOUR BLESSING";
                subtitle = "Erlang Shen defeated! Pick 1 upgrade before entering Level 2:";
                options = UPGRADE_OPTIONS;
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

    @Override
    public void drawWorldText(String text, float worldX, float worldY, float scale, Color color) {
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

    @Override
    public void drawCenteredText(String text, float cx, float y, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, cx - layout.width / 2f, y);
    }

    @Override
    public void drawLeftText(String text, float x, float y, float scale, Color color) {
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
        if (disposed) return;
        worldViewport.update(width, height);
        uiViewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
    }
}
