package com.shatteringrealm.game.ui.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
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
import com.shatteringrealm.game.entities.bosses.DoctorShadow;
import com.shatteringrealm.game.entities.bosses.ErlangShenBoss;
import com.shatteringrealm.game.entities.bosses.PlagueMinion;
import com.shatteringrealm.game.entities.bosses.ShadowClone;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.entities.projectiles.Projectile;
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.patterns.state.BattleshipBossState;
import com.shatteringrealm.game.patterns.state.ChineseTempleState;
import com.shatteringrealm.game.patterns.state.GameState;
import com.shatteringrealm.game.patterns.state.GrotesqueHeartState;
import com.shatteringrealm.game.patterns.state.LevelContext;
import com.shatteringrealm.game.patterns.state.LevelState;
import com.shatteringrealm.game.patterns.state.PlagueStreetState;
import com.shatteringrealm.game.patterns.state.ScreenState;
import com.shatteringrealm.game.patterns.state.TrainingRoomState;
import com.shatteringrealm.game.systems.DevConfig;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.systems.PlayerUpgrades;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.systems.RunStats;
import com.shatteringrealm.game.systems.WeaponBuff;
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
import com.shatteringrealm.game.network.PlayerProgressDTO;
import com.shatteringrealm.game.network.ProgressApiClient;

/**
 * Main gameplay screen handling the Training Room, Land Battleship Boss Level,
 * bullet-hell combat, War Axe perfect parry feedback, Boss Arena camera lock,
 * HUD, Pause menu, Difficulty Selection, Stage Clear, and Game Over overlays.
 */
public class GameScreen extends ScreenAdapter implements GameState, LevelContext {

    public enum LevelType {
        TRAINING_ROOM,
        CHINESE_TEMPLE,
        PLAGUE_STREET,
        BATTLESHIP_BOSS,
        GROTESQUE_HEART
    }

    private enum OverlayState {
        NONE,
        PAUSE,
        USERNAME_INPUT,
        DEV_PASSWORD_INPUT,
        DIFFICULTY_SELECT,
        UPGRADE_SELECT,
        DEV_WARP
    }

    private enum HitSource {
        MELEE,
        PLAYER_PROJ,
        REFLECTED,
        AOE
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
    private static final int BOSS_ARENA_HEALTH_PACK_HEAL = 20;
    private static final int MAX_USERNAME_LENGTH = 16;
    private static final int MAX_PASSWORD_LENGTH = 32;

    private static final String[] PAUSE_OPTIONS = { "Play", "Exit" };
    private static final String[] DIFFICULTY_OPTIONS = { "Easy", "Normal", "Hard", "Cancel" };

    private final ShatteringRealmGame game;
    private final LevelState levelState;
    private final WeaponType startingWeapon;
    private WeaponType lastSavedWeapon = null;
    private final PlayerUpgrades upgrades;
    private final boolean startAtBoss;
    private final RunStats runStats;
    private int upgradeModalLevel = 1;
    private WeaponBuff[] currentUpgradeChoices = WeaponBuff.forLevelAndWeapon(1, WeaponType.DUAL_BLADES);
    private boolean disposed = false;
    private final float[] camOverrideBuf = new float[3];
    private final String[] dialogueBuf = new String[3];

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
    private final StringBuilder usernameBuffer = new StringBuilder();
    private String playerUsername = "";
    private String usernameError = null;
    private final StringBuilder devPasswordBuffer = new StringBuilder();
    private String devPasswordError = null;
    private float cursorBlinkTimer = 0f;
    private InputAdapter activeTextInputAdapter;
    private boolean profileLookupInFlight = false;
    private String difficultyWarning = null;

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
                case PLAGUE_STREET -> new PlagueStreetState(GameSettings.getInstance().getDifficulty());
                case GROTESQUE_HEART -> new GrotesqueHeartState(GameSettings.getInstance().getDifficulty());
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
        this(game, levelState, startingWeapon, upgrades, false);
    }

    public GameScreen(ShatteringRealmGame game, LevelState levelState, WeaponType startingWeapon,
                      PlayerUpgrades upgrades, boolean startAtBoss) {
        this(game, levelState, startingWeapon, upgrades, startAtBoss, new RunStats());
    }

    public GameScreen(ShatteringRealmGame game, LevelState levelState, WeaponType startingWeapon,
                      PlayerUpgrades upgrades, boolean startAtBoss, RunStats runStats) {
        this.game = game;
        this.levelState = (levelState != null) ? levelState : new TrainingRoomState();
        this.startingWeapon = startingWeapon;
        this.upgrades = (upgrades != null) ? upgrades.copy() : new PlayerUpgrades();
        this.startAtBoss = startAtBoss;
        this.runStats = (runStats != null) ? runStats.copy() : new RunStats();
        String savedName = GameSettings.getInstance().getPlayerUsername();
        if (this.runStats.getPlayerUsername().isBlank() && savedName != null && !savedName.isBlank()) {
            this.runStats.setPlayerUsername(savedName);
        }
        this.playerUsername = this.runStats.getPlayerUsername();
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

        world = levelState.createWorld();

        if (levelState instanceof TrainingRoomState && game.getSaveManager() != null) {
            game.getSaveManager().startNewRun();
        }

        player = new Player(world.getSpawnX(), world.getSpawnY());
        if (startingWeapon != null) {
            player.equipWeapon(WeaponFactory.createWeapon(startingWeapon));
        }
        upgrades.applyToPlayer(player);
        player.setGodMode(DevConfig.isGodMode());

        projectileManager = new ProjectileManager(64);
        inputHandler = new InputHandler();

        float initCamX = world.getSpawnX();
        float initCamY = world.getSpawnY();
        if (startAtBoss) {
            float[] bossPt = levelState.getBossWarpPoint();
            if (bossPt != null) {
                player.teleportTo(bossPt[0], bossPt[1]);
                initCamX = bossPt[0];
                initCamY = bossPt[1];
            }
        }

        camBaseX = Math.max(WORLD_WIDTH / 2f, initCamX);
        camBaseY = Math.max(WORLD_HEIGHT / 2f, initCamY + 34f);
        worldCamera.zoom = 1.0f;
        updateCamera(0f, 1f);

        if (game.getAudioManager() != null) {
            game.getAudioManager().fadeMusicTo(levelState.getDesiredMusicTrack(), 0.7f, true);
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
        batch.setProjectionMatrix(worldCamera.combined);
        world.renderBackground(shapeRenderer, batch, worldCamera.position.x, worldCamera.position.y, WORLD_WIDTH, WORLD_HEIGHT);
        world.render(shapeRenderer, batch);
        batch.begin();
        world.renderSprites(batch);
        batch.end();
        world.renderTelegraphs(shapeRenderer);
        renderBlastVisuals();
        player.render(shapeRenderer, batch);
        batch.begin();
        projectileManager.render(batch);
        batch.end();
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
            if (DevConfig.isEnabled() && Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
                if (DevConfig.isDevUnlocked()) {
                    overlayState = OverlayState.DEV_WARP;
                    menuIndex = 0;
                } else {
                    openDevPasswordPrompt();
                }
                return false;
            }
            if (DevConfig.isDevUnlocked()) {
                if (Gdx.input.isKeyJustPressed(Input.Keys.F2)) {
                    warpToCurrentBoss();
                    return false;
                }
                if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) return warpToLevel(LevelType.TRAINING_ROOM);
                if (Gdx.input.isKeyJustPressed(Input.Keys.F6)) return warpToLevel(LevelType.CHINESE_TEMPLE);
                if (Gdx.input.isKeyJustPressed(Input.Keys.F7)) return warpToLevel(LevelType.PLAGUE_STREET);
                if (Gdx.input.isKeyJustPressed(Input.Keys.F8)) return warpToLevel(LevelType.BATTLESHIP_BOSS);
                if (Gdx.input.isKeyJustPressed(Input.Keys.F9)) return warpToLevel(LevelType.GROTESQUE_HEART);
            }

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

        if (overlayState == OverlayState.USERNAME_INPUT) {
            cursorBlinkTimer += dt;
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
                clearTextInputProcessor();
                overlayState = OverlayState.NONE;
                playUiTick(0.85f);
                return false;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                String trimmed = usernameBuffer.toString().trim();
                if (trimmed.isEmpty()) {
                    usernameError = "Please enter a username!";
                    playUiTick(0.70f);
                } else {
                    playerUsername = trimmed;
                    GameSettings.getInstance().setPlayerUsername(trimmed);
                    runStats.setPlayerUsername(trimmed);
                    if (game.getSaveManager() != null) {
                        profileLookupInFlight = true;
                        game.getSaveManager().selectProfile(trimmed, loaded -> {
                            if (!disposed) {
                                profileLookupInFlight = false;
                            }
                        });
                    }
                    clearTextInputProcessor();
                    difficultyWarning = null;
                    playUiTick(1.18f);
                    openDifficultySelect();
                }
            }
            return false;
        }

        if (overlayState == OverlayState.DEV_PASSWORD_INPUT) {
            cursorBlinkTimer += dt;
            if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
                clearTextInputProcessor();
                devPasswordBuffer.setLength(0);
                devPasswordError = null;
                overlayState = OverlayState.NONE;
                playUiTick(0.85f);
                return false;
            }
            if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
                if (DevConfig.tryUnlock(devPasswordBuffer.toString())) {
                    clearTextInputProcessor();
                    devPasswordBuffer.setLength(0);
                    devPasswordError = null;
                    playUiTick(1.22f);
                    overlayState = OverlayState.DEV_WARP;
                    menuIndex = 0;
                } else {
                    devPasswordError = "Incorrect password! Access denied.";
                    devPasswordBuffer.setLength(0);
                    playUiTick(0.70f);
                }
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
                if (up) { menuIndex = (menuIndex - 1 + PAUSE_OPTIONS.length) % PAUSE_OPTIONS.length; playUiTick(1.0f); }
                if (down) { menuIndex = (menuIndex + 1) % PAUSE_OPTIONS.length; playUiTick(0.95f); }
                if (esc) {
                    playUiTick(0.85f);
                    overlayState = OverlayState.NONE;
                } else if (confirm) {
                    playUiTick(1.18f);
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
                if (up) { menuIndex = (menuIndex - 1 + DIFFICULTY_OPTIONS.length) % DIFFICULTY_OPTIONS.length; difficultyWarning = null; playUiTick(1.0f); }
                if (down) { menuIndex = (menuIndex + 1) % DIFFICULTY_OPTIONS.length; difficultyWarning = null; playUiTick(0.95f); }
                if (esc) {
                    playUiTick(0.85f);
                    difficultyWarning = null;
                    overlayState = OverlayState.NONE;
                } else if (confirm) {
                    if (menuIndex < 3) {
                        if (menuIndex == 2 && game.getSaveManager() != null
                            && !game.getSaveManager().isHardDifficultyUnlocked()) {
                            playUiTick(0.70f);
                            difficultyWarning = "Clear Level 1 to unlock Hard difficulty!";
                            return false;
                        }
                        playUiTick(1.18f);
                        Difficulty chosen = switch (menuIndex) {
                            case 0 -> Difficulty.EASY;
                            case 2 -> Difficulty.HARD;
                            default -> Difficulty.NORMAL;
                        };
                        GameSettings.getInstance().setDifficulty(chosen);
                        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : null;
                        RunStats initialStats = new RunStats();
                        initialStats.setPlayerUsername(GameSettings.getInstance().getPlayerUsername());
                        game.setState(new GameScreen(game, new ChineseTempleState(chosen), equipped, new PlayerUpgrades(), false, initialStats));
                        dispose();
                        return true;
                    } else {
                        playUiTick(1.18f);
                        difficultyWarning = null;
                        overlayState = OverlayState.NONE;
                    }
                }
            }
            case UPGRADE_SELECT -> {
                int len = Math.max(1, currentUpgradeChoices.length);
                if (up) { menuIndex = (menuIndex - 1 + len) % len; playUiTick(1.0f); }
                if (down) { menuIndex = (menuIndex + 1) % len; playUiTick(0.95f); }
                if (confirm) {
                    playUiTick(1.22f);
                    WeaponBuff chosen = currentUpgradeChoices[menuIndex];
                    if (chosen != null) {
                        upgrades.addBuff(chosen);
                        runStats.recordBuff(chosen.getDisplayName()
                            + " (+" + chosen.getBonusMaxHp() + " HP, +" + chosen.getBonusDamage() + " ATK)");
                        upgrades.applyToPlayer(player);
                        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                            chosen.getDisplayName().toUpperCase() + "!", Color.GOLD);
                    }
                    overlayState = OverlayState.NONE;
                }
            }
            case DEV_WARP -> {
                String[] opts = buildDevMenuOptions();
                if (up) { menuIndex = (menuIndex - 1 + opts.length) % opts.length; playUiTick(1.0f); }
                if (down) { menuIndex = (menuIndex + 1) % opts.length; playUiTick(0.95f); }
                if (esc || Gdx.input.isKeyJustPressed(Input.Keys.F1)) {
                    playUiTick(0.85f);
                    overlayState = OverlayState.NONE;
                } else if (confirm) {
                    playUiTick(1.15f);
                    switch (menuIndex) {
                        case 0 -> { return warpToLevel(LevelType.TRAINING_ROOM); }
                        case 1 -> { return warpToLevel(LevelType.CHINESE_TEMPLE); }
                        case 2 -> { return warpToLevel(LevelType.PLAGUE_STREET); }
                        case 3 -> { return warpToLevel(LevelType.BATTLESHIP_BOSS); }
                        case 4 -> { return warpToLevel(LevelType.GROTESQUE_HEART); }
                        case 5 -> {
                            overlayState = OverlayState.NONE;
                            warpToCurrentBoss();
                        }
                        case 6 -> cycleDevWeapon();
                        case 7 -> {
                            upgrades.setDashUpgradeUnlocked(!upgrades.isDashUpgradeUnlocked());
                            upgrades.applyToPlayer(player);
                        }
                        case 8 -> cycleDevDifficulty();
                        case 9 -> {
                            boolean on = DevConfig.toggleGodMode();
                            player.setGodMode(on);
                            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                                on ? "GOD MODE: ON" : "GOD MODE: OFF", on ? Color.GOLD : Color.LIGHT_GRAY);
                        }
                        case 10 -> {
                            openEndScreen(true);
                            return true;
                        }
                        default -> {}
                    }
                }
            }
            default -> {}
        }
        return false;
    }

    private void playUiTick(float pitch) {
        AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.55f, pitch, 0f);
    }

    private boolean warpToLevel(LevelType target) {
        Difficulty diff = GameSettings.getInstance().getDifficulty();
        WeaponType weapon;
        if (player.hasWeapon()) {
            weapon = player.getWeapon().getType();
        } else if (target == LevelType.TRAINING_ROOM) {
            weapon = null;
        } else {
            weapon = DevConfig.DEFAULT_WEAPON;
        }
        RunStats nextStats = (target == LevelType.TRAINING_ROOM) ? new RunStats() : runStats.copy();
        game.setState(new GameScreen(game, DevConfig.createLevelState(target, diff), weapon, upgrades.copy(), false, nextStats));
        dispose();
        return true;
    }

    private void warpToCurrentBoss() {
        float[] pt = levelState.getBossWarpPoint();
        if (pt == null) {
            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f, "NO BOSS IN THIS LEVEL", Color.SALMON);
            return;
        }
        player.teleportTo(pt[0], pt[1]);
        projectileManager.clear();
        camBaseX = pt[0];
        camBaseY = pt[1] + 34f;
        updateCamera(0f, 1f);
        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f, "WARPED TO BOSS", Color.CYAN);
    }

    private void cycleDevWeapon() {
        WeaponType[] types = WeaponType.values();
        WeaponType next;
        if (!player.hasWeapon()) {
            next = types[0];
        } else {
            int idx = player.getWeapon().getType().ordinal();
            next = types[(idx + 1) % types.length];
        }
        player.equipWeapon(WeaponFactory.createWeapon(next));
        upgrades.applyToPlayer(player);
    }

    private void cycleDevDifficulty() {
        Difficulty curr = GameSettings.getInstance().getDifficulty();
        Difficulty next = switch (curr) {
            case EASY -> Difficulty.NORMAL;
            case NORMAL -> Difficulty.HARD;
            case HARD -> Difficulty.EASY;
        };
        GameSettings.getInstance().setDifficulty(next);
    }

    private String[] buildDevMenuOptions() {
        String weaponLabel = player.hasWeapon() ? formatWeaponName(player.getWeapon().getType()) : "None";
        return new String[] {
            "Training Room",
            "Level 1: Chinese Temple (Erlang Shen)",
            "Level 2: Plague Street (The Doctor)",
            "Level 3: Land Battleship",
            "Level 4: Grotesque Heart (The Heart)",
            "Warp to Current Boss Arena",
            "Cycle Weapon: " + weaponLabel,
            "Dash Upgrade: " + (upgrades.isDashUpgradeUnlocked() ? "ON" : "OFF"),
            "Difficulty: " + GameSettings.getInstance().getDifficulty().getDisplayName(),
            "God Mode: " + (DevConfig.isGodMode() ? "ON" : "OFF"),
            "Preview End Screen"
        };
    }

    private void openEndScreen(boolean victory) {
        WeaponType finalWeapon = player.hasWeapon() ? player.getWeapon().getType() : startingWeapon;
        saveRunData(finalWeapon, Math.max(1, getLevelNumber(levelState)), victory);
        RunStats snapshot = runStats.copy();
        if (snapshot.getPlayerUsername().isBlank()) {
            snapshot.setPlayerUsername(GameSettings.getInstance().getPlayerUsername());
        }
        snapshot.setVictory(victory);
        snapshot.setDifficulty(GameSettings.getInstance().getDifficulty());
        snapshot.setWeaponUsed(player.hasWeapon() ? player.getWeapon().getType() : startingWeapon);
        game.setState(new EndScreen(game, snapshot));
        dispose();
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
                AudioManager.getInstance().playSound(AssetsManager.SFX_JUMP_PAD, 0.72f, 1.0f, 0f);
            }
        }
        projectileManager.update(dt, world);
        player.updateWeaponCombat(projectileManager);

        if (player.hasWeapon() && getLevelNumber(levelState) > 0) {
            WeaponType equippedNow = player.getWeapon().getType();
            if (equippedNow != lastSavedWeapon) {
                lastSavedWeapon = equippedNow;
                saveRunData(equippedNow, getLevelNumber(levelState), false);
            }
        }

        if (player.getWeapon() instanceof WarAxeWeapon axe) {
            for (WarAxeWeapon.ParryEvent ev : axe.consumeParryEvents()) {
                if (ev.perfect) {
                    floatingText.spawn(ev.x, ev.y + 10f, "PERFECT PARRY!", Color.GOLD);
                    AudioManager.getInstance().playSound(AssetsManager.SFX_PERFECT_PARRY, 0.90f, 1.04f, 0f);
                    triggerHitstop(0.045f);
                    triggerScreenShake(0.14f, 2.6f);
                    if (upgrades.hasBuff(WeaponBuff.AXE_L2_BULKHEAD_PARRY)) {
                        int healed = player.heal(12);
                        if (healed > 0) {
                            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 14f,
                                "+" + healed + " HP", Color.GREEN);
                        }
                    }
                } else {
                    floatingText.spawn(ev.x, ev.y + 10f, "DEFLECT", Color.LIGHT_GRAY);
                    AudioManager.getInstance().playSound(AssetsManager.SFX_NORMAL_PARRY, 0.72f, 0.96f, 0f);
                }
            }
        } else if (player.getWeapon() instanceof DualBladesWeapon blades) {
            for (DualBladesWeapon.ParryEvent ev : blades.consumeParryEvents()) {
                if (ev.parried) {
                    floatingText.spawn(ev.x, ev.y + 10f, "PARRY!", Color.GOLD);
                    AudioManager.getInstance().playSound(AssetsManager.SFX_NORMAL_PARRY, 0.85f, 1.06f, 0f);
                    triggerHitstop(0.03f);
                    if (upgrades.hasBuff(WeaponBuff.BLADES_L1_LOTUS_DEFLECTION)) {
                        int healed = player.heal(10);
                        if (healed > 0) {
                            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 14f,
                                "+" + healed + " HP", Color.GREEN);
                        }
                    }
                } else {
                    floatingText.spawn(ev.x, ev.y + 10f, "DESTROYED", Color.LIGHT_GRAY);
                }
            }
        } else if (player.getWeapon() instanceof BowWeapon bow && bow.consumePendingEmpowerEvent()) {
            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f, "EMPOWERED! +50%", Color.CYAN);
            triggerHitstop(0.03f);
            triggerScreenShake(0.10f, 1.8f);
        }

        int bleedTick = player.consumePendingBleedDamage();
        if (bleedTick > 0) {
            floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 14f,
                "-" + bleedTick + " BLEED", Color.SCARLET);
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

        // 5b. Tick Plague DOT and other status effects on active combat targets
        tickTargetStatusEffects(dt);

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

        // 8. Update camera & dynamic combat music escalation
        updateCamera(dt, Math.min(1f, dt * 8f));
        if (game.getAudioManager() != null) {
            game.getAudioManager().fadeMusicTo(levelState.getDesiredMusicTrack(), 0.85f, true);
        }

        // 9. Check Game Over / Stage Clear
        if (player.isDead()) {
            openEndScreen(false);
            return;
        } else if (levelState.isStageClear()) {
            openEndScreen(true);
            return;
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
                            applyHitToTarget(target, weapon.getDamage(), HitSource.MELEE, weapon.getType(), comboStep);
                        }
                    }
                }
            }
        } else {
            wasMeleeAttacking = false;
            currentSwingHits.clear();
        }

        // Player (and parried) projectile hitbox resolution
        boolean armorPiercingBolts = upgrades.hasBuff(WeaponBuff.BOW_L2_ARMOR_PIERCING);
        for (Projectile proj : projectileManager.getActiveProjectiles()) {
            if (!proj.isActive() || !proj.isFromPlayer() || proj.isStuck()) continue;

            Rectangle projBox = proj.getHitbox();
            // player projectiles destroy destructible enemy projectiles without parrying
            if (!proj.isReflected()) {
                boolean cutsWithoutBreaking = armorPiercingBolts
                    && proj.getType() == ProjectileType.ARROW && proj.getGravity() == 0f;
                for (Projectile enemyProj : projectileManager.getActiveProjectiles()) {
                    if (!enemyProj.isActive() || enemyProj.isFromPlayer() || enemyProj.isStuck()
                        || !enemyProj.isDestructible()) {
                        continue;
                    }
                    if (projBox.overlaps(enemyProj.getHitbox())) {
                        enemyProj.destroy();
                        floatingText.spawn(enemyProj.getCenterX(), enemyProj.getCenterY() + 8f,
                            "DESTROYED", Color.LIGHT_GRAY);
                        if (!cutsWithoutBreaking) {
                            if (proj.getPierceCount() == 0) {
                                proj.destroy();
                                break;
                            } else if (proj.getPierceCount() > 0) {
                                proj.setPierceCount(proj.getPierceCount() - 1);
                            }
                        }
                    }
                }
            }
            if (proj.isDestroyed()) continue;

            for (CombatTarget target : world.getCombatTargets()) {
                if (!target.isActive()) continue;
                if (projBox.overlaps(target.getHurtbox()) && proj.onHitTarget(target)) {
                    HitSource src = proj.isReflected() ? HitSource.REFLECTED : HitSource.PLAYER_PROJ;
                    applyHitToTarget(target, proj.getDamage(), src,
                        proj.getType() == ProjectileType.ARROW ? WeaponType.BOW : null, -1);
                    if (proj.isDestroyed()) break;
                }
            }
        }

        // Handle destroyed Kamikaze bots, Explosive Barrels, and Ordnance Crates
        processDestroyedSideEffects();
    }

    private void tickTargetStatusEffects(float dt) {
        List<CombatTarget> snapshot = new ArrayList<>(world.getCombatTargets());
        for (CombatTarget target : snapshot) {
            CombatTarget.HitResult dotRes = target.tickStatusEffects(dt);
            if (dotRes == null || !dotRes.hit || dotRes.immune) continue;

            float textX = target.getCenterX();
            float textY = target.getY() + target.getHeight() + 8f;
            floatingText.spawn(textX, textY, "-" + dotRes.damageDealt + " PLAGUE", Color.LIME);
            if (dotRes.destroyed) {
                onTargetDestroyed(target, textX, textY);
            }
        }
    }

    private void applyHitToTarget(CombatTarget target, int damage) {
        applyHitToTarget(target, damage, HitSource.AOE, null, -1);
    }

    private void applyHitToTarget(CombatTarget target, int damage, HitSource source,
                                  WeaponType weaponType, int comboStep) {
        int adjustedDamage = damage;
        if (source == HitSource.MELEE && weaponType == WeaponType.WAR_AXE
            && upgrades.hasBuff(WeaponBuff.AXE_L3_REAPERS_EXECUTION)
            && !target.isInfiniteHp() && target.getHpPercent() < 0.50f) {
            adjustedDamage = Math.max(1, Math.round(adjustedDamage * 1.4f));
        }

        boolean reflected = (source == HitSource.REFLECTED);
        CombatTarget.HitResult result = (reflected && target instanceof ErlangShenBoss boss)
            ? boss.receiveReflectedHit(adjustedDamage)
            : target.receiveHit(adjustedDamage);
        if (!result.hit) return;

        float textX = target.getCenterX();
        float textY = target.getY() + target.getHeight() + 8f;
        if (result.immune) {
            floatingText.spawnImmune(textX, textY);
            return;
        }

        floatingText.spawnDamage(textX, textY, result.damageDealt);
        AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_ENEMY_HIT, 0.55f, 0.06f, 0.92f, 1.10f);
        if (result.destroyed) {
            onTargetDestroyed(target, textX, textY);
        }

        // apply non-recursive weapon buff effects after hit lands
        if (source == HitSource.MELEE) {
            if (weaponType == WeaponType.DUAL_BLADES) {
                if (target.isActive() && upgrades.hasBuff(WeaponBuff.BLADES_L3_PLAGUE_FANG)) {
                    target.applyStackingPlagueDot(2, 5, 4.0f);
                    floatingText.spawn(textX, textY + 22f, "PLAGUE x" + target.getPlagueStacks(), Color.LIME);
                }
                if (comboStep == 3 && upgrades.hasBuff(WeaponBuff.BLADES_L2_SPARK_SHREDDER)) {
                    triggerWeaponAoeBlast(target, 36f, Math.max(8, result.damageDealt / 2));
                }
                if (target.isActive() && upgrades.hasBuff(WeaponBuff.BLADES_L3_SHADOW_TWIN)) {
                    int echoDmg = Math.max(1, Math.round(result.damageDealt * 0.35f));
                    applyHitToTarget(target, echoDmg, HitSource.AOE, null, -1);
                }
            } else if (weaponType == WeaponType.WAR_AXE) {
                if (target.isActive() && upgrades.hasBuff(WeaponBuff.AXE_L3_ROTTING_CLEAVER)) {
                    target.applyPlagueDot(8, 4.0f);
                    floatingText.spawn(textX, textY + 22f, "PLAGUE!", Color.LIME);
                }
                if (upgrades.hasBuff(WeaponBuff.AXE_L2_ARTILLERY_IMPACT)) {
                    triggerWeaponAoeBlast(target, 48f, Math.max(10, result.damageDealt / 2));
                }
                if (upgrades.hasBuff(WeaponBuff.AXE_L3_BLOODLETTING_EDGE)) {
                    int healed = player.heal(6);
                    if (healed > 0) {
                        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                            "+" + healed + " HP", Color.GREEN);
                    }
                }
            }
        } else if (source == HitSource.PLAYER_PROJ && weaponType == WeaponType.BOW) {
            if (target.isActive() && upgrades.hasBuff(WeaponBuff.BOW_L3_PLAGUE_ARROWS)) {
                target.applyPlagueDot(3, 4.0f);
            }
            if (upgrades.hasBuff(WeaponBuff.BOW_L2_INCENDIARY_WARHEADS) && result.damageDealt >= 24) {
                triggerWeaponAoeBlast(target, 42f, Math.max(8, result.damageDealt / 2));
            }
        }
    }

    private void onTargetDestroyed(CombatTarget target, float textX, float textY) {
        if (target.countsAsEnemyKill()) {
            runStats.incrementEnemiesKilled();
            int killHeal = 0;
            if (upgrades.hasBuff(WeaponBuff.BOW_L3_LEECH_TINCTURE)) {
                killHeal = Math.max(killHeal, 12);
            }
            if (upgrades.hasBuff(WeaponBuff.BLADES_L3_SANGUINE_DRAUGHT)) {
                killHeal = Math.max(killHeal, 15);
            }
            if (killHeal > 0) {
                int healed = player.heal(killHeal);
                if (healed > 0) {
                    floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 12f,
                        "+" + healed + " HP", Color.GREEN);
                }
            }
        }
        floatingText.spawn(textX, textY + 14f, "DESTROYED!", Color.ORANGE);
        if (target instanceof DestructibleProp prop && prop.getPropType() == DestructibleProp.PropType.SUPPLY_DROP) {
            AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_CRATE_BREAK, 0.78f, 0.06f, 0.95f, 1.05f);
        }
        if (target instanceof BossPart part && part.getPartType() == BossPart.PartType.TURRET) {
            spawnBlast(target.getCenterX(), target.getCenterY(), 34f);
            triggerHitstop(0.055f);
            triggerScreenShake(0.28f, 4.2f);
        }
        if (shouldDropBossArenaHealthPack(target)) {
            int healAmount = BOSS_ARENA_HEALTH_PACK_HEAL;
            if (target instanceof Enemy enemy && enemy.consumePendingEliteOrbDrop()) {
                healAmount = 35;
            }
            float orbX = MathUtils.clamp(
                target.getCenterX() - HealthOrb.SIZE * 0.5f,
                world.getMinPlayerX() + 8f,
                world.getMaxPlayerX() - HealthOrb.SIZE - 8f
            );
            float orbY = world.findSurfaceYBelow(orbX + HealthOrb.SIZE * 0.5f, target.getY() + 2f) + 4f;
            world.spawnHealthOrb(orbX, orbY, healAmount);
        }
    }

    private boolean shouldDropBossArenaHealthPack(CombatTarget target) {
        if (world == null || !world.isBossArenaLocked()) {
            return false;
        }
        return target instanceof Enemy
            || target instanceof ShadowClone
            || target instanceof DoctorShadow
            || target instanceof PlagueMinion
            || (target instanceof BossPart part && part.getPartType() == BossPart.PartType.TURRET);
    }

    private void triggerWeaponAoeBlast(CombatTarget epicenter, float radius, int blastDamage) {
        float cx = epicenter.getCenterX();
        float cy = epicenter.getCenterY();
        spawnBlast(cx, cy, radius);
        List<CombatTarget> targets = new ArrayList<>(world.getCombatTargets());
        for (CombatTarget other : targets) {
            if (!other.isActive() || other == epicenter) continue;
            float dist = (float) Math.hypot(other.getCenterX() - cx, other.getCenterY() - cy);
            if (dist <= radius) {
                applyHitToTarget(other, blastDamage, HitSource.AOE, null, -1);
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
        spawnBlast(cx, cy, blastRadius);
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
                    if (enemy.inflictsBleed()) {
                        player.applyBleed(0.10f, 4.0f);
                        floatingText.spawn(player.getX(), player.getY() + Player.HEIGHT + 24f,
                            "BLEED!", Color.SCARLET);
                    }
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
                AudioManager.getInstance().playSound(AssetsManager.SFX_HEAL_PICKUP, 0.80f, 1.0f, 0f);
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
        shapeRenderer.setColor(0.05f, 0.06f, 0.10f, 0.80f);
        shapeRenderer.rect(18f, UI_HEIGHT - 154f, 490f, 136f);

        // Player HP bar
        float hpBarX = 32f;
        float hpBarY = UI_HEIGHT - 48f;
        float hpBarW = 240f;
        float hpBarH = 22f;
        shapeRenderer.setColor(0.22f, 0.10f, 0.12f, 1f);
        shapeRenderer.rect(hpBarX, hpBarY, hpBarW, hpBarH);
        Color hpFill = player.isInvulnerable()
            ? Color.GOLD
            : (player.isBleeding() ? new Color(0.88f, 0.22f, 0.28f, 1f) : new Color(0.22f, 0.85f, 0.42f, 1f));
        shapeRenderer.setColor(hpFill);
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

        // Level HUD shapes
        levelState.renderHudShapes(this, shapeRenderer);

        batch.begin();

        // Top-left HUD text
        String hpText = "HP: " + player.getHp() + " / " + player.getMaxHp()
            + (player.isGodMode() ? " [GOD]" : "")
            + (player.isBleeding() ? " [BLEED]" : "");
        drawLeftText(bodyFont, hpText, hpBarX + 8f, getBarCenteredY(bodyFont, hpText, 0.85f, hpBarY, hpBarH),
            0.85f, player.isGodMode() ? Color.GOLD : (player.isBleeding() ? Color.SALMON : Color.WHITE));
        String rollText = player.getRollCooldownRatio() >= 1f ? "Roll Ready" : "Cooldown";
        drawLeftText(bodyFont, rollText, rollBarX + 8f, getBarCenteredY(bodyFont, rollText, 0.85f, hpBarY, hpBarH),
            0.85f, Color.WHITE);

        String zone = world.getZoneName(player.getX(), player.getY());
        String weaponName = player.hasWeapon() ? formatWeaponName(player.getWeapon().getType()) : "None";
        String runInfo = levelState.getRunInfoText(settings);
        drawLeftText(bodyFont, zone, 30f, UI_HEIGHT - 64f, 1.0f, Color.WHITE);
        drawLeftText(bodyFont, "Weapon: " + weaponName + runInfo,
            30f, UI_HEIGHT - 92f, 0.92f, player.hasWeapon() ? Color.GOLD : Color.SALMON);
        drawLeftText(bodyFont, interactKey + ": Interact  -  Ctrl+Down: Drop  -  ESC: Pause",
            30f, UI_HEIGHT - 122f, 0.85f, Color.LIGHT_GRAY);

        // equipped weapon icon inside HUD box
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

        // level HUD labels and prompts
        levelState.renderHudText(this, interactKey);

        // level SFX popup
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
            drawCenteredText(headerFont, activeSfx, UI_WIDTH / 2f + jx, UI_HEIGHT - 165f + jy, 1.25f, Color.BLACK);
            drawCenteredText(headerFont, activeSfx, UI_WIDTH / 2f + jx - 2f, UI_HEIGHT - 163f + jy, 1.25f, sfxColor);
        }

        // Floating damage numbers
        floatingText.render(batch, menuFont, worldViewport, uiViewport, 0.95f);

        if (DevConfig.isDevUnlocked()) {
            String devHint = "[DEV] F1: Dev Menu  -  F2: Boss  -  F5-F9: Levels"
                + (DevConfig.isGodMode() ? "  -  GOD MODE" : "");
            drawLeftText(devHint,
                UI_WIDTH - (DevConfig.isGodMode() ? 520f : 420f), 22f, 0.95f,
                DevConfig.isGodMode() ? Color.GOLD : Color.CYAN);
        }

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
            drawLeftText(menuFont, speaker, boxX + 24f, boxY + boxH - 16f, 0.85f, Color.GOLD);
        }
        drawLeftText(bodyFont, text, boxX + 24f, boxY + boxH - 56f, 1.0f, Color.WHITE);
        if (hint != null) {
            drawLeftText(bodyFont, hint, boxX + boxW - 210f, boxY + 26f, 0.88f, Color.LIGHT_GRAY);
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
        AudioManager.getInstance().playSoundThrottled(AssetsManager.SFX_EXPLOSION, 0.72f, 0.09f, 0.85f, 1.05f);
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
    public void openUsernamePrompt() {
        usernameBuffer.setLength(0);
        String existing = GameSettings.getInstance().getPlayerUsername();
        if (existing != null && !existing.isEmpty()) {
            usernameBuffer.append(existing, 0, Math.min(existing.length(), MAX_USERNAME_LENGTH));
        }
        usernameError = null;
        cursorBlinkTimer = 0f;
        overlayState = OverlayState.USERNAME_INPUT;
        installTextInputProcessor();
    }

    private void openDevPasswordPrompt() {
        devPasswordBuffer.setLength(0);
        devPasswordError = null;
        cursorBlinkTimer = 0f;
        overlayState = OverlayState.DEV_PASSWORD_INPUT;
        installTextInputProcessor();
    }

    private void installTextInputProcessor() {
        if (Gdx.input == null) return;
        if (activeTextInputAdapter == null) {
            activeTextInputAdapter = new InputAdapter() {
                @Override
                public boolean keyTyped(char character) {
                    if (overlayState == OverlayState.USERNAME_INPUT) {
                        if (character == '\b') {
                            if (usernameBuffer.length() > 0) {
                                usernameBuffer.deleteCharAt(usernameBuffer.length() - 1);
                                usernameError = null;
                            }
                            return true;
                        }
                        if ((character >= 'A' && character <= 'Z')
                            || (character >= 'a' && character <= 'z')
                            || (character >= '0' && character <= '9')
                            || character == '_'
                            || character == '-'
                            || character == ' ') {
                            if (usernameBuffer.length() < MAX_USERNAME_LENGTH) {
                                if (character == ' ' && usernameBuffer.length() == 0) {
                                    return true;
                                }
                                usernameBuffer.append(character);
                                usernameError = null;
                            }
                            return true;
                        }
                        return false;
                    }
                    if (overlayState == OverlayState.DEV_PASSWORD_INPUT) {
                        if (character == '\b') {
                            if (devPasswordBuffer.length() > 0) {
                                devPasswordBuffer.deleteCharAt(devPasswordBuffer.length() - 1);
                                devPasswordError = null;
                            }
                            return true;
                        }
                        if (character >= 33 && character <= 126) {
                            if (devPasswordBuffer.length() < MAX_PASSWORD_LENGTH) {
                                devPasswordBuffer.append(character);
                                devPasswordError = null;
                            }
                            return true;
                        }
                        return false;
                    }
                    return false;
                }
            };
        }
        Gdx.input.setInputProcessor(activeTextInputAdapter);
    }

    private void clearTextInputProcessor() {
        if (Gdx.input != null && activeTextInputAdapter != null
            && Gdx.input.getInputProcessor() == activeTextInputAdapter) {
            Gdx.input.setInputProcessor(null);
        }
    }

    public String getPlayerUsername() {
        return (playerUsername != null && !playerUsername.isBlank())
            ? playerUsername
            : GameSettings.getInstance().getPlayerUsername();
    }

    @Override
    public void openDifficultySelect() {
        difficultyWarning = null;
        overlayState = OverlayState.DIFFICULTY_SELECT;
        int idx = GameSettings.getInstance().getDifficulty().ordinal();
        if (idx == 2 && game.getSaveManager() != null && !game.getSaveManager().isHardDifficultyUnlocked()) {
            idx = 1;
        }
        menuIndex = idx;
    }

    @Override
    public void openUpgradeSelect(int levelIndex) {
        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : startingWeapon;
        this.upgradeModalLevel = Math.max(1, Math.min(3, levelIndex));
        this.currentUpgradeChoices = WeaponBuff.forLevelAndWeapon(this.upgradeModalLevel, equipped);
        saveRunData(equipped, Math.min(4, this.upgradeModalLevel + 1), false);
        overlayState = OverlayState.UPGRADE_SELECT;
        menuIndex = 0;
    }

    @Override
    public void transitionToNextLevel(LevelState nextLevel) {
        WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : startingWeapon;
        saveRunData(equipped, getLevelNumber(nextLevel), false);
        game.setState(new GameScreen(game, nextLevel, equipped, upgrades.copy(), false, runStats.copy()));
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

        float boxW = switch (overlayState) {
            case UPGRADE_SELECT -> 760f;
            case DEV_WARP, DIFFICULTY_SELECT -> 620f;
            case USERNAME_INPUT, DEV_PASSWORD_INPUT -> 600f;
            default -> 540f;
        };
        float boxH = switch (overlayState) {
            case DEV_WARP -> 625f;
            case UPGRADE_SELECT, DIFFICULTY_SELECT -> 420f;
            case USERNAME_INPUT, DEV_PASSWORD_INPUT -> 320f;
            default -> 300f;
        };
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        boolean hasTextInput = (overlayState == OverlayState.USERNAME_INPUT || overlayState == OverlayState.DEV_PASSWORD_INPUT);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.09f, 0.14f, 1f);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        if (hasTextInput) {
            float inputBoxW = 440f;
            float inputBoxH = 52f;
            float inputBoxX = (UI_WIDTH - inputBoxW) / 2f;
            float inputBoxY = boxY + 132f;
            shapeRenderer.setColor(0.04f, 0.05f, 0.09f, 1f);
            shapeRenderer.rect(inputBoxX, inputBoxY, inputBoxW, inputBoxH);
        }
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.rect(boxX + 3f, boxY + 3f, boxW - 6f, boxH - 6f);
        if (hasTextInput) {
            float inputBoxW = 440f;
            float inputBoxH = 52f;
            float inputBoxX = (UI_WIDTH - inputBoxW) / 2f;
            float inputBoxY = boxY + 132f;
            shapeRenderer.setColor(overlayState == OverlayState.DEV_PASSWORD_INPUT ? Color.CYAN : Color.GOLD);
            shapeRenderer.rect(inputBoxX, inputBoxY, inputBoxW, inputBoxH);
        }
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
            case USERNAME_INPUT -> {
                title = "Enter Username";
                subtitle = "Enter your adventurer name to begin:";
                options = new String[0];
            }
            case DEV_PASSWORD_INPUT -> {
                title = "Developer Mode";
                subtitle = "Enter password to access Dev Window:";
                titleColor = Color.CYAN;
                options = new String[0];
            }
            case DIFFICULTY_SELECT -> {
                title = "Select Difficulty";
                String activeUser = GameSettings.getInstance().getPlayerUsername();
                if (!activeUser.isBlank()) {
                    subtitle = "Player: " + activeUser;
                }
                options = DIFFICULTY_OPTIONS;
            }
            case UPGRADE_SELECT -> {
                title = WeaponBuff.getRealmTitle(upgradeModalLevel);
                subtitle = "Every choice grants +" + WeaponBuff.getRealmBonusHp(upgradeModalLevel)
                    + " Max HP & +" + WeaponBuff.getRealmBonusDamage(upgradeModalLevel) + " ATK:";
                options = new String[currentUpgradeChoices.length];
                for (int i = 0; i < currentUpgradeChoices.length; i++) {
                    options[i] = currentUpgradeChoices[i].getDisplayName();
                }
            }
            case DEV_WARP -> {
                title = "DEV LEVEL WARP";
                subtitle = "F5: Train  -  F6-F9: Lvl 1-4  -  F2: Boss";
                titleColor = Color.CYAN;
                options = buildDevMenuOptions();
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

        if (overlayState == OverlayState.UPGRADE_SELECT) {
            WeaponType equipped = player.hasWeapon() ? player.getWeapon().getType() : startingWeapon;
            TextureRegion icon = AssetsManager.getInstance().getWeaponRegion(equipped);
            if (icon != null) {
                float iconH = 44f;
                float aspect = (float) icon.getRegionWidth() / Math.max(1f, icon.getRegionHeight());
                float iconW = Math.min(48f, iconH * aspect);
                float ix = boxX + 34f;
                float iy = boxY + boxH - 68f;
                if (equipped == WeaponType.BOW) {
                    batch.draw(icon, ix, iy, iconW / 2f, iconH / 2f, iconW, iconH, -1f, 1f, 0f);
                } else {
                    batch.draw(icon, ix, iy, iconW, iconH);
                }
            }

            float startY = boxY + boxH - 122f;
            float rowStep = 82f;
            for (int i = 0; i < currentUpgradeChoices.length; i++) {
                boolean selected = (i == menuIndex);
                WeaponBuff buff = currentUpgradeChoices[i];
                String label = selected ? "> " + buff.getDisplayName() + " <" : buff.getDisplayName();
                drawCenteredText(menuFont, label, UI_WIDTH / 2f, startY - i * rowStep, 0.95f,
                    selected ? Color.GOLD : Color.WHITE);
                drawCenteredText(bodyFont, buff.getDescription(), UI_WIDTH / 2f, startY - i * rowStep - 26f, 0.84f,
                    selected ? Color.CYAN : Color.LIGHT_GRAY);
            }
        } else if (overlayState == OverlayState.USERNAME_INPUT) {
            float inputBoxH = 52f;
            float inputBoxY = boxY + 132f;
            String typed = usernameBuffer.toString();
            boolean showCursor = ((int) (cursorBlinkTimer * 2f) % 2) == 0;
            if (typed.isEmpty()) {
                String placeholder = "Type your name...";
                float textY = getBarCenteredY(menuFont, placeholder, 0.92f, inputBoxY, inputBoxH);
                drawCenteredText(menuFont, placeholder, UI_WIDTH / 2f, textY, 0.92f, Color.GRAY);
            } else {
                String shown = typed + (showCursor ? "_" : "");
                float textY = getBarCenteredY(menuFont, shown, 0.95f, inputBoxY, inputBoxH);
                drawCenteredText(menuFont, shown, UI_WIDTH / 2f, textY, 0.95f, Color.WHITE);
            }
            if (usernameError != null) {
                drawCenteredText(bodyFont, usernameError, UI_WIDTH / 2f, inputBoxY - 22f, 0.90f, Color.SALMON);
            }
        } else if (overlayState == OverlayState.DEV_PASSWORD_INPUT) {
            float inputBoxH = 52f;
            float inputBoxY = boxY + 132f;
            int len = devPasswordBuffer.length();
            boolean showCursor = ((int) (cursorBlinkTimer * 2f) % 2) == 0;
            if (len == 0) {
                String placeholder = "Enter password...";
                float textY = getBarCenteredY(menuFont, placeholder, 0.92f, inputBoxY, inputBoxH);
                drawCenteredText(menuFont, placeholder, UI_WIDTH / 2f, textY, 0.92f, Color.GRAY);
            } else {
                String masked = "*".repeat(len) + (showCursor ? "_" : "");
                float textY = getBarCenteredY(menuFont, masked, 0.95f, inputBoxY, inputBoxH);
                drawCenteredText(menuFont, masked, UI_WIDTH / 2f, textY, 0.95f, Color.CYAN);
            }
            if (devPasswordError != null) {
                drawCenteredText(bodyFont, devPasswordError, UI_WIDTH / 2f, inputBoxY - 22f, 0.90f, Color.SALMON);
            }
        } else if (overlayState == OverlayState.DIFFICULTY_SELECT) {
            if (profileLookupInFlight) {
                drawCenteredText(bodyFont, "Looking up profile on server...",
                    UI_WIDTH / 2f, boxY + boxH - 104f, 0.86f, Color.CYAN);
            } else if (game.getSaveManager() != null) {
                PlayerProgressDTO prof = game.getSaveManager().getLocalProgress();
                ProgressApiClient.ConnectionStatus conn = game.getSaveManager().getConnectionStatus();
                Color statusColor = conn == ProgressApiClient.ConnectionStatus.ONLINE
                    ? Color.LIME
                    : (conn == ProgressApiClient.ConnectionStatus.OFFLINE ? Color.SALMON : Color.LIGHT_GRAY);
                String profileInfo = "Best Score: " + prof.score
                    + "  |  Best Level: " + prof.level
                    + "  |  " + game.getSaveManager().getStatusNotice();
                drawCenteredText(bodyFont, profileInfo, UI_WIDTH / 2f, boxY + boxH - 104f, 0.82f, statusColor);
            }

            boolean hardUnlocked = (game.getSaveManager() == null) || game.getSaveManager().isHardDifficultyUnlocked();
            float startY = boxY + boxH - 156f;
            float step = 44f;
            for (int i = 0; i < options.length; i++) {
                boolean selected = (i == menuIndex);
                boolean lockedHard = (i == 2 && !hardUnlocked);
                String textOpt = lockedHard ? "Hard [LOCKED - Clear Lvl 1]" : options[i];
                String label = selected ? "> " + textOpt + " <" : textOpt;
                Color optColor = selected ? Color.GOLD : (lockedHard ? Color.GRAY : Color.WHITE);
                drawCenteredText(menuFont, label, UI_WIDTH / 2f, startY - i * step, 0.92f, optColor);
            }
            if (difficultyWarning != null) {
                drawCenteredText(bodyFont, difficultyWarning, UI_WIDTH / 2f, boxY + 68f, 0.88f, Color.SALMON);
            }
        } else {
            boolean isDev = (overlayState == OverlayState.DEV_WARP);
            float startY = boxY + boxH - (isDev ? 104f : (subtitle != null ? 130f : 108f));
            float step = isDev ? 38f : 48f;
            float optionScale = isDev ? 0.82f : 0.95f;
            for (int i = 0; i < options.length; i++) {
                boolean selected = (i == menuIndex);
                String label = selected ? "> " + options[i] + " <" : options[i];
                drawCenteredText(menuFont, label, UI_WIDTH / 2f, startY - i * step, optionScale,
                    selected ? Color.GOLD : Color.WHITE);
            }
        }

        String footer = switch (overlayState) {
            case USERNAME_INPUT -> "Type Name  -  ENTER: Continue  -  ESC: Cancel";
            case DEV_PASSWORD_INPUT -> "Type Password  -  ENTER: Unlock  -  ESC: Cancel";
            default -> "W/S or Arrows: Move  -  ENTER / SPACE: Confirm";
        };
        drawCenteredText(bodyFont, footer,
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

    @Override
    public void drawWorldText(String text, float worldX, float worldY, float scale, Color color) {
        drawWorldText(bodyFont, text, worldX, worldY, scale * 0.82f, color);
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

    @Override
    public void drawCenteredText(String text, float cx, float y, float scale, Color color) {
        drawCenteredText(bodyFont, text, cx, y, scale * 0.85f, color);
    }

    private void drawCenteredText(BitmapFont f, String text, float cx, float y, float scale, Color color) {
        f.getData().setScale(scale);
        f.setColor(color);
        layout.setText(f, text);
        f.draw(batch, text, cx - layout.width / 2f, y);
        f.getData().setScale(1f);
    }

    @Override
    public void drawLeftText(String text, float x, float y, float scale, Color color) {
        drawLeftText(bodyFont, text, x, y, scale * 0.85f, color);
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
        if (disposed) return;
        worldViewport.update(width, height);
        uiViewport.update(width, height, true);
    }

    @Override
    public void hide() {
        clearTextInputProcessor();
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        clearTextInputProcessor();
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (ownsFallbackFont && fallbackFont != null) fallbackFont.dispose();
    }

    private int getLevelNumber(LevelState state) {
        if (state instanceof ChineseTempleState) return 1;
        if (state instanceof PlagueStreetState) return 2;
        if (state instanceof BattleshipBossState) return 3;
        if (state instanceof GrotesqueHeartState) return 4;
        return 0;
    }

    private void saveRunData(WeaponType weapon, int reachedLevel, boolean victory) {
        if (game.getSaveManager() == null || !game.getSaveManager().hasNamedProfile()) return;
        String weaponName = (weapon != null) ? weapon.name() : null;
        int safeLevel = Math.max(1, reachedLevel);
        int currentScore = runStats.getEnemiesKilled() * 100
            + Math.max(0, safeLevel - 1) * 250
            + (victory ? 1000 : 0);
        game.getSaveManager().saveProgress(weaponName, currentScore, safeLevel, safeLevel);
    }
}
