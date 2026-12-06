package com.shatteringrealm.game.ui.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shatteringrealm.game.ShatteringRealmGame;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.managers.SaveManager;
import com.shatteringrealm.game.network.PlayerProgressDTO;
import com.shatteringrealm.game.network.ProgressApiClient;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.weapons.WeaponType;

/**
 * Indie RPG-style Title Screen with keyboard-only navigation.
 * Includes Main Menu (Play, Settings, Help, Exit), Settings (Volume bar,
 * Brightness bar, Controls keybinding popup), and Help placeholder panel.
 */
public class TitleScreen extends ScreenAdapter {

    private static final float UI_WIDTH = 1280f;
    private static final float UI_HEIGHT = 720f;

    private enum MenuState {
        MAIN,
        LEADERBOARD,
        SETTINGS,
        CONTROLS,
        HELP
    }

    private static final String[] MAIN_OPTIONS = { "Play", "Leaderboard", "Settings", "Help", "Exit" };
    private static final String[] SETTINGS_OPTIONS = { "Audio Volume", "Brightness", "Controls", "Back" };
    private static final String[] CONTROL_LABELS = {
        "Move Left",
        "Move Right",
        "Jump",
        "Down / Fast Fall",
        "Dash",
        "Roll",
        "Attack",
        "Interact",
        "Reset Defaults",
        "Back"
    };

    private final ShatteringRealmGame game;
    private OrthographicCamera camera;
    private Viewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private BitmapFont titleFont;
    private BitmapFont headerFont;
    private BitmapFont menuFont;
    private BitmapFont bodyFont;
    private BitmapFont fallbackFont;
    private boolean ownsFallbackFont = false;
    private Texture stoneTileTexture;
    private TextureRegion warAxeEmblem;
    private TextureRegion bowEmblem;
    private TextureRegion dualBladesEmblem;
    private final GlyphLayout layout = new GlyphLayout();

    private MenuState state = MenuState.MAIN;
    private int mainIndex = 0;
    private int settingsIndex = 0;
    private int controlsIndex = 0;

    private boolean waitingForKey = false;
    private int pendingControlSlot = -1;
    private int capturedKey = -1;
    private boolean disposed = false;

    private Array<PlayerProgressDTO> leaderboardEntries = new Array<>();
    private boolean leaderboardLoading = false;
    private boolean leaderboardOffline = false;
    private String leaderboardStatus = null;
    private PlayerProgressDTO localProfile = null;

    public TitleScreen(ShatteringRealmGame game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(UI_WIDTH, UI_HEIGHT, camera);
        camera.position.set(UI_WIDTH / 2f, UI_HEIGHT / 2f, 0f);
        camera.update();

        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();

        if (game.getSaveManager() != null) {
            localProfile = game.getSaveManager().getLocalProgress();
            game.getSaveManager().checkServerConnectivity(() -> {
                if (!disposed) {
                    localProfile = game.getSaveManager().getLocalProgress();
                }
            });
        }

        AssetsManager assets = game.getAssetsManager();
        if (assets != null) {
            assets.initializeCustomAssets();
            titleFont = assets.getTitleFont();
            headerFont = assets.getHeaderFont();
            menuFont = assets.getMenuFont();
            bodyFont = assets.getBodyFont();
            stoneTileTexture = assets.getStoneTileTexture();
            warAxeEmblem = assets.getWeaponRegion(WeaponType.WAR_AXE);
            bowEmblem = assets.getWeaponRegion(WeaponType.BOW);
            dualBladesEmblem = assets.getWeaponRegion(WeaponType.DUAL_BLADES);
        }

        if (titleFont == null || headerFont == null || menuFont == null || bodyFont == null) {
            fallbackFont = new BitmapFont();
            ownsFallbackFont = true;
            if (titleFont == null) titleFont = fallbackFont;
            if (headerFont == null) headerFont = fallbackFont;
            if (menuFont == null) menuFont = fallbackFont;
            if (bodyFont == null) bodyFont = fallbackFont;
        }

        if (game.getAudioManager() != null) {
            game.getAudioManager().fadeMusicTo(AssetsManager.MUSIC_STARTUP, 0.4f, true);
        }

        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override
            public boolean keyDown(int keycode) {
                if (waitingForKey) {
                    capturedKey = keycode;
                    return true;
                }
                return false;
            }
        });
    }

    @Override
    public void render(float delta) {
        if (handleInput()) {
            return;
        }

        Gdx.gl.glClearColor(0.06f, 0.06f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        renderGothicBackdrop();

        switch (state) {
            case MAIN -> renderMainMenu();
            case LEADERBOARD -> renderLeaderboardPanel();
            case SETTINGS -> renderSettingsMenu();
            case CONTROLS -> renderControlsMenu();
            case HELP -> renderHelpPanel();
        }

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
    }

    private void renderGothicBackdrop() {
        if (stoneTileTexture != null) {
            float tileSize = 96f;
            batch.begin();
            batch.setColor(0.22f, 0.24f, 0.32f, 1f);
            batch.draw(
                stoneTileTexture,
                0f, 0f,
                UI_WIDTH, UI_HEIGHT,
                0f, UI_HEIGHT / tileSize,
                UI_WIDTH / tileSize, 0f
            );
            batch.setColor(Color.WHITE);
            batch.end();

            Gdx.gl.glEnable(GL20.GL_BLEND);
            Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
            shapeRenderer.setColor(0.03f, 0.04f, 0.08f, 0.30f);
            shapeRenderer.rect(0f, 0f, UI_WIDTH, UI_HEIGHT);
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  INPUT (KEYBOARD-ONLY)
    // ══════════════════════════════════════════════════════════════

    private boolean handleInput() {
        if (Gdx.input == null) return false;

        if (waitingForKey) {
            if (capturedKey != -1) {
                int key = capturedKey;
                capturedKey = -1;
                waitingForKey = false;
                if (key != Input.Keys.ESCAPE) {
                    applyControlBinding(pendingControlSlot, key);
                }
                pendingControlSlot = -1;
            }
            return false;
        }

        boolean up = Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W);
        boolean down = Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S);
        boolean left = Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A);
        boolean right = Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D);
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        boolean back = Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE);

        switch (state) {
            case MAIN -> {
                if (up) {
                    mainIndex = (mainIndex - 1 + MAIN_OPTIONS.length) % MAIN_OPTIONS.length;
                    playMenuTick(1.0f);
                }
                if (down) {
                    mainIndex = (mainIndex + 1) % MAIN_OPTIONS.length;
                    playMenuTick(0.95f);
                }
                if (confirm) {
                    playMenuTick(1.18f);
                    switch (mainIndex) {
                        case 0 -> {
                            game.setScreen(new GameScreen(game, GameScreen.LevelType.TRAINING_ROOM, null));
                            dispose();
                            return true;
                        }
                        case 1 -> openLeaderboard();
                        case 2 -> {
                            settingsIndex = 0;
                            state = MenuState.SETTINGS;
                        }
                        case 3 -> state = MenuState.HELP;
                        case 4 -> Gdx.app.exit();
                    }
                }
            }
            case LEADERBOARD -> {
                if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                    playMenuTick(1.05f);
                    fetchLeaderboard();
                } else if (back || confirm) {
                    playMenuTick(0.85f);
                    state = MenuState.MAIN;
                }
            }
            case SETTINGS -> {
                if (up) {
                    settingsIndex = (settingsIndex - 1 + SETTINGS_OPTIONS.length) % SETTINGS_OPTIONS.length;
                    playMenuTick(1.0f);
                }
                if (down) {
                    settingsIndex = (settingsIndex + 1) % SETTINGS_OPTIONS.length;
                    playMenuTick(0.95f);
                }

                GameSettings settings = GameSettings.getInstance();
                if (settingsIndex == 0) {
                    if (left) { settings.setAudioVolume(settings.getAudioVolume() - 0.05f); playMenuTick(0.90f); }
                    if (right) { settings.setAudioVolume(settings.getAudioVolume() + 0.05f); playMenuTick(1.10f); }
                } else if (settingsIndex == 1) {
                    if (left) { settings.setBrightness(settings.getBrightness() - 0.05f); playMenuTick(0.90f); }
                    if (right) { settings.setBrightness(settings.getBrightness() + 0.05f); playMenuTick(1.10f); }
                }

                if (confirm) {
                    playMenuTick(1.18f);
                    if (settingsIndex == 2) {
                        controlsIndex = 0;
                        state = MenuState.CONTROLS;
                    } else if (settingsIndex == 3) {
                        state = MenuState.MAIN;
                    }
                } else if (back) {
                    playMenuTick(0.85f);
                    state = MenuState.MAIN;
                }
            }
            case CONTROLS -> {
                if (up) {
                    controlsIndex = (controlsIndex - 1 + CONTROL_LABELS.length) % CONTROL_LABELS.length;
                    playMenuTick(1.0f);
                }
                if (down) {
                    controlsIndex = (controlsIndex + 1) % CONTROL_LABELS.length;
                    playMenuTick(0.95f);
                }
                if (confirm) {
                    playMenuTick(1.18f);
                    if (controlsIndex < 8) {
                        waitingForKey = true;
                        pendingControlSlot = controlsIndex;
                        capturedKey = -1;
                    } else if (controlsIndex == 8) {
                        GameSettings.getInstance().resetControlsToDefault();
                    } else {
                        state = MenuState.SETTINGS;
                    }
                } else if (back) {
                    playMenuTick(0.85f);
                    state = MenuState.SETTINGS;
                }
            }
            case HELP -> {
                if (back || confirm) {
                    playMenuTick(0.85f);
                    state = MenuState.MAIN;
                }
            }
        }
        return false;
    }

    private void playMenuTick(float pitch) {
        AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.55f, pitch, 0f);
    }

    // ══════════════════════════════════════════════════════════════
    //  RENDERING
    // ══════════════════════════════════════════════════════════════

    private void renderMainMenu() {
        // Subtle grid accent only when stone tiles aren't loaded
        if (stoneTileTexture == null) {
            shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
            shapeRenderer.setColor(0.11f, 0.12f, 0.18f, 1f);
            for (float gx = 0; gx <= UI_WIDTH; gx += 64f) {
                shapeRenderer.line(gx, 0f, gx, UI_HEIGHT);
            }
            for (float gy = 0; gy <= UI_HEIGHT; gy += 64f) {
                shapeRenderer.line(0f, gy, UI_WIDTH, gy);
            }
            shapeRenderer.end();
        }

        // Top Title Box
        float titleBoxW = 780f;
        float titleBoxH = 148f;
        float titleBoxX = (UI_WIDTH - titleBoxW) / 2f;
        float titleBoxY = UI_HEIGHT - 210f;
        drawFramedBox(titleBoxX, titleBoxY, titleBoxW, titleBoxH, false);

        // Stacked 5 buttons (Play, Leaderboard, Settings, Help, Exit)
        float[] widths = { 340f, 340f, 340f, 300f, 220f };
        float btnH = 50f;
        float startY = 420f;
        float gap = 12f;

        for (int i = 0; i < MAIN_OPTIONS.length; i++) {
            float bw = widths[i];
            float bx = (UI_WIDTH - bw) / 2f;
            float by = startY - i * (btnH + gap);
            drawFramedBox(bx, by, bw, btnH, i == mainIndex);
        }

        // Text & Emblem pass
        batch.begin();
        if (warAxeEmblem != null) {
            float eh = 72f;
            float aspect = (float) warAxeEmblem.getRegionWidth() / Math.max(1f, warAxeEmblem.getRegionHeight());
            float ew = eh * aspect;
            batch.draw(warAxeEmblem, titleBoxX + 34f, titleBoxY + (titleBoxH - eh) / 2f, ew, eh);
        }
        if (bowEmblem != null) {
            float eh = 72f;
            float aspect = (float) bowEmblem.getRegionWidth() / Math.max(1f, bowEmblem.getRegionHeight());
            float ew = Math.max(36f, eh * aspect);
            float bx = titleBoxX + titleBoxW - 34f - ew;
            float by = titleBoxY + (titleBoxH - eh) / 2f;
            batch.draw(bowEmblem, bx, by, ew / 2f, eh / 2f, ew, eh, -1f, 1f, 0f);
        }

        drawCenteredText(titleFont, "Shattering Realm", UI_WIDTH / 2f, titleBoxY + 114f, 1.0f,
            new Color(1f, 0.88f, 0.42f, 1f));
        drawCenteredText(bodyFont, "A Roguelike Action Platformer", UI_WIDTH / 2f, titleBoxY + 42f, 1.05f,
            new Color(0.80f, 0.84f, 0.94f, 1f));

        for (int i = 0; i < MAIN_OPTIONS.length; i++) {
            float by = startY - i * (btnH + gap);
            boolean selected = (i == mainIndex);
            String label = selected ? "> " + MAIN_OPTIONS[i] + " <" : MAIN_OPTIONS[i];
            float textY = getVerticallyCenteredTextY(menuFont, label, 1.0f, by, btnH);
            drawCenteredText(menuFont, label, UI_WIDTH / 2f, textY, 1.0f, selected ? Color.GOLD : Color.WHITE);
        }

        SaveManager sm = game.getSaveManager();
        if (sm != null) {
            if (sm.hasNamedProfile()) {
                PlayerProgressDTO p = (localProfile != null) ? localProfile : sm.getLocalProgress();
                drawCenteredText(bodyFont,
                    "Profile: " + p.playerId + "  -  Best Score: " + p.score + "  -  Best Lvl: " + p.level,
                    UI_WIDTH / 2f, 114f, 0.92f, Color.GOLD);
            }
            ProgressApiClient.ConnectionStatus conn = sm.getConnectionStatus();
            String connLabel = switch (conn) {
                case ONLINE -> "Server: Online (localhost:8081)";
                case OFFLINE -> "Server: Offline — Using Local Save";
                default -> "Server: Checking connection...";
            };
            Color connColor = switch (conn) {
                case ONLINE -> Color.LIME;
                case OFFLINE -> Color.SALMON;
                default -> Color.LIGHT_GRAY;
            };
            drawCenteredText(bodyFont, connLabel, UI_WIDTH / 2f, 86f, 0.88f, connColor);
        }

        drawCenteredText(bodyFont, "W/S or Arrows: Navigate  -  ENTER / SPACE: Select",
            UI_WIDTH / 2f, 44f, 0.95f, Color.LIGHT_GRAY);
        batch.end();
    }

    private void openLeaderboard() {
        state = MenuState.LEADERBOARD;
        fetchLeaderboard();
    }

    private void fetchLeaderboard() {
        if (game.getApiClient() == null) {
            leaderboardLoading = false;
            leaderboardOffline = true;
            leaderboardStatus = "Backend API unavailable — showing local profile";
            return;
        }
        leaderboardLoading = true;
        leaderboardOffline = false;
        leaderboardStatus = "Loading top 10 from server...";
        game.getApiClient().loadLeaderboard(
            list -> {
                if (disposed) return;
                leaderboardEntries = (list != null) ? list : new Array<>();
                leaderboardLoading = false;
                leaderboardOffline = false;
                leaderboardStatus = leaderboardEntries.size == 0
                    ? "Server Online — No runs recorded yet."
                    : "Live Top 10 Leaderboard (localhost:8081)";
            },
            err -> {
                if (disposed) return;
                leaderboardLoading = false;
                leaderboardOffline = true;
                leaderboardStatus = "Backend server offline (localhost:8081) — showing local profile";
            }
        );
    }

    private void renderLeaderboardPanel() {
        float boxW = 900f;
        float boxH = 540f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.32f, 0.36f, 0.48f, 1f);
        shapeRenderer.rect(boxX + 36f, boxY + 68f, boxW - 72f, boxH - 166f);
        shapeRenderer.line(boxX + 36f, boxY + boxH - 134f, boxX + boxW - 36f, boxY + boxH - 134f);
        shapeRenderer.end();

        batch.begin();
        drawCenteredText(headerFont, "Leaderboard", UI_WIDTH / 2f, boxY + boxH - 26f, 0.95f, Color.GOLD);

        Color statusCol = leaderboardLoading ? Color.CYAN : (leaderboardOffline ? Color.SALMON : Color.LIME);
        drawCenteredText(bodyFont, leaderboardStatus != null ? leaderboardStatus : "",
            UI_WIDTH / 2f, boxY + boxH - 74f, 0.88f, statusCol);

        float colRankX = boxX + 58f;
        float colPlayerX = boxX + 125f;
        float colScoreX = boxX + 430f;
        float colLvlX = boxX + 575f;
        float colWeaponX = boxX + 690f;
        float headerY = boxY + boxH - 108f;

        drawLeftText(menuFont, "#", colRankX, headerY, 0.80f, Color.GOLD);
        drawLeftText(menuFont, "Player", colPlayerX, headerY, 0.80f, Color.GOLD);
        drawLeftText(menuFont, "Score", colScoreX, headerY, 0.80f, Color.GOLD);
        drawLeftText(menuFont, "Best Lvl", colLvlX, headerY, 0.80f, Color.GOLD);
        drawLeftText(menuFont, "Weapon", colWeaponX, headerY, 0.80f, Color.GOLD);

        String activeUser = GameSettings.getInstance().getPlayerUsername();
        float rowStartY = boxY + boxH - 154f;
        float rowStep = 32f;

        if (leaderboardLoading) {
            drawCenteredText(menuFont, "Connecting to localhost:8081...", UI_WIDTH / 2f, boxY + boxH * 0.46f, 0.90f, Color.CYAN);
        } else if (leaderboardOffline) {
            drawCenteredText(menuFont, "Could not reach backend server.", UI_WIDTH / 2f, boxY + boxH * 0.56f, 0.92f, Color.SALMON);
            SaveManager sm = game.getSaveManager();
            if (sm != null && sm.hasNamedProfile()) {
                PlayerProgressDTO local = sm.getLocalProgress();
                drawLeftText(bodyFont, "Local", colRankX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, truncate(local.playerId, 18), colPlayerX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, String.valueOf(local.score), colScoreX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, "Lvl " + local.level, colLvlX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, formatWeaponLabel(local.selectedWeapon), colWeaponX, rowStartY - 120f, 0.90f, Color.CYAN);
            } else {
                drawCenteredText(bodyFont, "Start a run to save local progress while offline.",
                    UI_WIDTH / 2f, boxY + boxH * 0.44f, 0.90f, Color.LIGHT_GRAY);
            }
        } else if (leaderboardEntries.size == 0) {
            drawCenteredText(bodyFont, "No leaderboard entries yet. Be the first adventurer!",
                UI_WIDTH / 2f, boxY + boxH * 0.46f, 0.95f, Color.LIGHT_GRAY);
        } else {
            int maxRows = Math.min(10, leaderboardEntries.size);
            for (int i = 0; i < maxRows; i++) {
                PlayerProgressDTO entry = leaderboardEntries.get(i);
                float ry = rowStartY - i * rowStep;
                boolean isSelf = activeUser != null && !activeUser.isBlank()
                    && activeUser.equals(entry.playerId);
                Color rowColor = isSelf ? Color.GOLD : (i == 0 ? Color.CYAN : Color.WHITE);
                drawLeftText(bodyFont, (i + 1) + ".", colRankX, ry, 0.88f, rowColor);
                drawLeftText(bodyFont, truncate(entry.playerId, 18), colPlayerX, ry, 0.88f, rowColor);
                drawLeftText(bodyFont, String.valueOf(entry.score), colScoreX, ry, 0.88f, rowColor);
                drawLeftText(bodyFont, "Lvl " + entry.level, colLvlX, ry, 0.88f, rowColor);
                drawLeftText(bodyFont, formatWeaponLabel(entry.selectedWeapon), colWeaponX, ry, 0.88f,
                    isSelf ? Color.GOLD : Color.LIGHT_GRAY);
            }
        }

        drawCenteredText(bodyFont, "R: Refresh  -  ESC / ENTER: Return",
            UI_WIDTH / 2f, boxY + 38f, 0.95f, Color.GRAY);
        batch.end();
    }

    private String formatWeaponLabel(String weaponName) {
        if (weaponName == null || weaponName.isBlank()) return "-";
        return switch (weaponName.trim()) {
            case "BOW" -> "Bow & Arrows";
            case "DUAL_BLADES" -> "Dual Blades";
            case "WAR_AXE" -> "War Axe";
            default -> weaponName;
        };
    }

    private String truncate(String s, int maxLen) {
        if (s == null) return "-";
        return (s.length() <= maxLen) ? s : s.substring(0, Math.max(1, maxLen - 3)) + "...";
    }

    private void renderSettingsMenu() {
        float boxW = 700f;
        float boxH = 440f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        GameSettings settings = GameSettings.getInstance();

        // Draw Volume and Brightness slider bars
        float barX = boxX + 290f;
        float barW = 280f;
        float barH = 20f;

        float volBarY = boxY + 286f;
        drawSliderBar(barX, volBarY, barW, barH, settings.getAudioVolume(), settingsIndex == 0);

        float brightBarY = boxY + 216f;
        float brightNorm = (settings.getBrightness() - 0.3f) / 1.0f;
        drawSliderBar(barX, brightBarY, barW, barH, brightNorm, settingsIndex == 1);

        // Text pass
        batch.begin();
        drawCenteredText(headerFont, "Settings", UI_WIDTH / 2f, boxY + boxH - 30f, 1.0f, Color.GOLD);

        float rowLabelX = boxX + 56f;
        drawLeftText(menuFont, "Audio Volume", rowLabelX, volBarY + 22f, 0.90f,
            settingsIndex == 0 ? Color.GOLD : Color.WHITE);
        drawLeftText(menuFont, Math.round(settings.getAudioVolume() * 100) + "%", barX + barW + 18f, volBarY + 22f, 0.85f,
            settingsIndex == 0 ? Color.GOLD : Color.LIGHT_GRAY);

        drawLeftText(menuFont, "Brightness", rowLabelX, brightBarY + 22f, 0.90f,
            settingsIndex == 1 ? Color.GOLD : Color.WHITE);
        drawLeftText(menuFont, Math.round(settings.getBrightness() * 100) + "%", barX + barW + 18f, brightBarY + 22f, 0.85f,
            settingsIndex == 1 ? Color.GOLD : Color.LIGHT_GRAY);

        String controlsText = (settingsIndex == 2 ? "> Controls <" : "Controls");
        drawCenteredText(menuFont, controlsText, UI_WIDTH / 2f, boxY + 150f, 1.0f,
            settingsIndex == 2 ? Color.GOLD : Color.WHITE);

        String backText = (settingsIndex == 3 ? "> Back <" : "Back");
        drawCenteredText(menuFont, backText, UI_WIDTH / 2f, boxY + 92f, 1.0f,
            settingsIndex == 3 ? Color.GOLD : Color.WHITE);

        drawCenteredText(bodyFont, "LEFT / RIGHT: Adjust Bars  -  ENTER: Open  -  ESC: Back",
            UI_WIDTH / 2f, boxY + 34f, 0.90f, Color.GRAY);
        batch.end();
    }

    private void renderControlsMenu() {
        float boxW = 740f;
        float boxH = 560f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        // Highlight selected row background
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float rowStartY = boxY + boxH - 104f;
        float rowStep = 40f;
        float highlightY = rowStartY - controlsIndex * rowStep - 24f;
        shapeRenderer.setColor(0.20f, 0.22f, 0.34f, 1f);
        shapeRenderer.rect(boxX + 36f, highlightY, boxW - 72f, 32f);
        shapeRenderer.end();

        batch.begin();
        drawCenteredText(headerFont, "Controls", UI_WIDTH / 2f, boxY + boxH - 28f, 0.95f, Color.GOLD);

        for (int i = 0; i < CONTROL_LABELS.length; i++) {
            float ry = rowStartY - i * rowStep;
            boolean selected = (i == controlsIndex);
            Color rowColor = selected ? Color.GOLD : Color.WHITE;

            if (i < 8) {
                drawLeftText(menuFont, (selected ? "> " : "  ") + CONTROL_LABELS[i], boxX + 56f, ry, 0.85f, rowColor);
                String keyText = (waitingForKey && pendingControlSlot == i)
                    ? "[ Press any key... ]"
                    : "[ " + Input.Keys.toString(getControlBinding(i)) + " ]";
                Color keyColor = (waitingForKey && pendingControlSlot == i) ? Color.CYAN : rowColor;
                drawRightText(menuFont, keyText, boxX + boxW - 56f, ry, 0.85f, keyColor);
            } else {
                String label = selected ? "> " + CONTROL_LABELS[i] + " <" : CONTROL_LABELS[i];
                drawCenteredText(menuFont, label, UI_WIDTH / 2f, ry, 0.90f, rowColor);
            }
        }

        drawCenteredText(bodyFont, "ENTER: Rebind Key  -  ESC: Cancel / Back",
            UI_WIDTH / 2f, boxY + 32f, 0.90f, Color.GRAY);
        batch.end();
    }

    private void renderHelpPanel() {
        float boxW = 900f;
        float boxH = 540f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.32f, 0.36f, 0.48f, 1f);
        shapeRenderer.rect(boxX + 36f, boxY + 68f, boxW - 72f, boxH - 146f);
        shapeRenderer.line(boxX + 36f, boxY + 236f, boxX + boxW - 36f, boxY + 236f);
        shapeRenderer.end();

        GameSettings s = GameSettings.getInstance();
        String moveKeys = Input.Keys.toString(s.getKeyLeft()) + " / " + Input.Keys.toString(s.getKeyRight());
        String jumpKey = Input.Keys.toString(s.getKeyJump());
        String dashKey = Input.Keys.toString(s.getKeyDash());
        String rollKey = Input.Keys.toString(s.getKeyRoll());
        String atkKey = Input.Keys.toString(s.getKeyAttack());
        String intKey = Input.Keys.toString(s.getKeyInteract());

        batch.begin();
        drawCenteredText(headerFont, "Adventurer's Guide", UI_WIDTH / 2f, boxY + boxH - 26f, 0.95f, Color.GOLD);

        float leftX = boxX + 58f;
        float rightX = boxX + 470f;
        float topY = boxY + boxH - 102f;

        drawLeftText(menuFont, "Controls", leftX, topY, 0.88f, Color.GOLD);
        drawLeftText(bodyFont, "Move: " + moveKeys + "  -  Jump / Wall Jump: " + jumpKey, leftX, topY - 34f, 0.92f, Color.WHITE);
        drawLeftText(bodyFont, "Dash: " + dashKey + "  -  Roll (i-frames): " + rollKey, leftX, topY - 62f, 0.92f, Color.WHITE);
        drawLeftText(bodyFont, "Attack: " + atkKey + "  -  Interact: " + intKey + "  -  Drop: Ctrl+Down", leftX, topY - 90f, 0.92f, Color.WHITE);

        drawLeftText(menuFont, "Realms & Survival", rightX, topY, 0.88f, Color.GOLD);
        drawLeftText(bodyFont, "1. Equip a weapon & enter the portal in Training Room.", rightX, topY - 34f, 0.90f, Color.WHITE);
        drawLeftText(bodyFont, "2. Battle across 4 Realms (Temple, Plague, Battleship, Heart).", rightX, topY - 62f, 0.90f, Color.WHITE);
        drawLeftText(bodyFont, "3. Parry bright shots & claim weapon blessings after each boss!", rightX, topY - 90f, 0.90f, Color.CYAN);

        drawCenteredText(menuFont, "Arsenal", UI_WIDTH / 2f, boxY + 216f, 0.88f, Color.GOLD);

        float colW = (boxW - 96f) / 3f;
        float baseRowY = boxY + 130f;

        if (dualBladesEmblem != null) {
            batch.draw(dualBladesEmblem, boxX + 48f + colW * 0.5f - 22f, baseRowY + 14f, 44f, 44f);
        }
        drawCenteredText(bodyFont, "Dual Blades", boxX + 48f + colW * 0.5f, baseRowY + 6f, 0.95f, Color.CYAN);
        drawCenteredText(bodyFont, "3-hit combo + fast slash parry", boxX + 48f + colW * 0.5f, baseRowY - 20f, 0.82f, Color.LIGHT_GRAY);

        if (warAxeEmblem != null) {
            batch.draw(warAxeEmblem, boxX + 48f + colW * 1.5f - 22f, baseRowY + 14f, 44f, 44f);
        }
        drawCenteredText(bodyFont, "War Axe", boxX + 48f + colW * 1.5f, baseRowY + 6f, 0.95f, Color.CORAL);
        drawCenteredText(bodyFont, "Heavy cleave + Perfect Parry!", boxX + 48f + colW * 1.5f, baseRowY - 20f, 0.82f, Color.LIGHT_GRAY);

        if (bowEmblem != null) {
            float bw = 34f;
            float bh = 44f;
            float bx = boxX + 48f + colW * 2.5f - bw * 0.5f;
            batch.draw(bowEmblem, bx, baseRowY + 14f, bw * 0.5f, bh * 0.5f, bw, bh, -1f, 1f, 0f);
        }
        drawCenteredText(bodyFont, "Bow & Arrows", boxX + 48f + colW * 2.5f, baseRowY + 6f, 0.95f, Color.GOLD);
        drawCenteredText(bodyFont, "Arcing bolts & charged shots", boxX + 48f + colW * 2.5f, baseRowY - 20f, 0.82f, Color.LIGHT_GRAY);

        drawCenteredText(bodyFont, "Press ESC or ENTER to return",
            UI_WIDTH / 2f, boxY + 38f, 0.95f, Color.GRAY);
        batch.end();
    }

    // ══════════════════════════════════════════════════════════════
    //  DRAW HELPERS
    // ══════════════════════════════════════════════════════════════

    private void drawFramedBox(float x, float y, float w, float h, boolean selected) {
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        // RPG-style dark navy fill
        shapeRenderer.setColor(selected ? new Color(0.16f, 0.19f, 0.30f, 1f) : new Color(0.08f, 0.09f, 0.14f, 1f));
        shapeRenderer.rect(x, y, w, h);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(selected ? Color.GOLD : new Color(0.78f, 0.82f, 0.92f, 1f));
        shapeRenderer.rect(x, y, w, h);
        shapeRenderer.rect(x + 3f, y + 3f, w - 6f, h - 6f);
        shapeRenderer.end();
    }

    private void drawSliderBar(float x, float y, float w, float h, float ratio, boolean selected) {
        float clamped = Math.max(0f, Math.min(1f, ratio));
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.16f, 0.18f, 0.24f, 1f);
        shapeRenderer.rect(x, y, w, h);

        shapeRenderer.setColor(selected ? Color.GOLD : new Color(0.45f, 0.68f, 0.95f, 1f));
        shapeRenderer.rect(x + 2f, y + 2f, Math.max(0f, (w - 4f) * clamped), h - 4f);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(selected ? Color.WHITE : Color.GRAY);
        shapeRenderer.rect(x, y, w, h);
        shapeRenderer.end();
    }

    private float getVerticallyCenteredTextY(BitmapFont f, String text, float scale, float boxY, float boxH) {
        f.getData().setScale(scale);
        layout.setText(f, text);
        float textY = boxY + (boxH + layout.height) / 2f;
        f.getData().setScale(1f);
        return textY;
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

    private void drawRightText(BitmapFont f, String text, float rightX, float y, float scale, Color color) {
        f.getData().setScale(scale);
        f.setColor(color);
        layout.setText(f, text);
        f.draw(batch, text, rightX - layout.width, y);
        f.getData().setScale(1f);
    }

    private int getControlBinding(int slot) {
        GameSettings s = GameSettings.getInstance();
        return switch (slot) {
            case 0 -> s.getKeyLeft();
            case 1 -> s.getKeyRight();
            case 2 -> s.getKeyJump();
            case 3 -> s.getKeyFastFall();
            case 4 -> s.getKeyDash();
            case 5 -> s.getKeyRoll();
            case 6 -> s.getKeyAttack();
            case 7 -> s.getKeyInteract();
            default -> Input.Keys.UNKNOWN;
        };
    }

    private void applyControlBinding(int slot, int keycode) {
        GameSettings s = GameSettings.getInstance();
        switch (slot) {
            case 0 -> s.setKeyLeft(keycode);
            case 1 -> s.setKeyRight(keycode);
            case 2 -> s.setKeyJump(keycode);
            case 3 -> s.setKeyFastFall(keycode);
            case 4 -> s.setKeyDash(keycode);
            case 5 -> s.setKeyRoll(keycode);
            case 6 -> s.setKeyAttack(keycode);
            case 7 -> s.setKeyInteract(keycode);
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void hide() {
        if (Gdx.input != null) {
            Gdx.input.setInputProcessor(null);
        }
    }

    @Override
    public void dispose() {
        disposed = true;
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (ownsFallbackFont && fallbackFont != null) fallbackFont.dispose();
    }
}
