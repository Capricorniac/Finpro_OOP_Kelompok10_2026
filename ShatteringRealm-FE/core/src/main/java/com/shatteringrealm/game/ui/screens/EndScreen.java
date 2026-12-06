package com.shatteringrealm.game.ui.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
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
import com.shatteringrealm.game.patterns.state.GameState;
import com.shatteringrealm.game.patterns.state.ScreenState;
import com.shatteringrealm.game.patterns.state.TrainingRoomState;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.systems.RunStats;
import com.shatteringrealm.game.weapons.WeaponType;
import java.util.List;

// dedicated run summary screen shown on victory or defeat
public class EndScreen extends ScreenAdapter implements GameState {

    private static final float UI_WIDTH = 1280f;
    private static final float UI_HEIGHT = 720f;
    private static final int MAX_VISIBLE_BUFF_LINES = 6;
    private static final String[] OPTIONS = {
        "View Leaderboard",
        "Return to Training Room",
        "Return to Title Screen"
    };

    private final ShatteringRealmGame game;
    private final RunStats stats;

    private OrthographicCamera camera;
    private Viewport viewport;
    private ShapeRenderer shapeRenderer;
    private SpriteBatch batch;
    private BitmapFont headerFont;
    private BitmapFont menuFont;
    private BitmapFont bodyFont;
    private BitmapFont fallbackFont;
    private boolean ownsFallbackFont = false;
    private Texture stoneTileTexture;
    private TextureRegion weaponIcon;
    private final GlyphLayout layout = new GlyphLayout();

    private int menuIndex = 0;
    private boolean disposed = false;

    private boolean showingLeaderboard = false;
    private boolean leaderboardLoading = false;
    private boolean leaderboardOffline = false;
    private String leaderboardStatus = null;
    private Array<PlayerProgressDTO> leaderboardEntries = new Array<>();

    public EndScreen(ShatteringRealmGame game, RunStats stats) {
        this.game = game;
        this.stats = (stats != null) ? stats.copy() : new RunStats();
    }

    public RunStats getRunStats() {
        return stats.copy();
    }

    @Override
    public void enter() {
        show();
    }

    @Override
    public void show() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(UI_WIDTH, UI_HEIGHT, camera);
        camera.position.set(UI_WIDTH / 2f, UI_HEIGHT / 2f, 0f);
        camera.update();

        shapeRenderer = new ShapeRenderer();
        batch = new SpriteBatch();

        AssetsManager assets = (game != null) ? game.getAssetsManager() : null;
        if (assets != null) {
            assets.initializeCustomAssets();
            headerFont = assets.getHeaderFont();
            menuFont = assets.getMenuFont();
            bodyFont = assets.getBodyFont();
            stoneTileTexture = assets.getStoneTileTexture();
            weaponIcon = assets.getWeaponRegion(stats.getWeaponUsed());
        }
        if (headerFont == null || menuFont == null || bodyFont == null) {
            fallbackFont = new BitmapFont();
            ownsFallbackFont = true;
            if (headerFont == null) headerFont = fallbackFont;
            if (menuFont == null) menuFont = fallbackFont;
            if (bodyFont == null) bodyFont = fallbackFont;
        }

        if (game != null && game.getAudioManager() != null) {
            game.getAudioManager().fadeMusicTo(AssetsManager.MUSIC_STARTUP, 0.6f, true);
        }
    }

    @Override
    public void update(float dt) {
        if (disposed || Gdx.input == null) return;

        if (showingLeaderboard) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
                AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.55f, 1.05f, 0f);
                fetchLeaderboard();
            } else if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)
                || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.BACKSPACE)) {
                AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.55f, 0.85f, 0f);
                showingLeaderboard = false;
            }
            return;
        }

        boolean up = Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W);
        boolean down = Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S);
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);

        if (up) {
            menuIndex = (menuIndex - 1 + OPTIONS.length) % OPTIONS.length;
            AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.55f, 1.0f, 0f);
        }
        if (down) {
            menuIndex = (menuIndex + 1) % OPTIONS.length;
            AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.55f, 0.95f, 0f);
        }

        if (confirm) {
            AudioManager.getInstance().playSound(AssetsManager.SFX_UI_SELECT, 0.60f, 1.18f, 0f);
            if (menuIndex == 0) {
                showingLeaderboard = true;
                fetchLeaderboard();
            } else if (menuIndex == 1) {
                game.setState(new GameScreen(game, new TrainingRoomState(), null));
                dispose();
            } else {
                game.setState(new ScreenState(new TitleScreen(game)));
                dispose();
            }
        }
    }

    @Override
    public void render(float delta) {
        if (disposed) return;

        Gdx.gl.glClearColor(0.05f, 0.06f, 0.10f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        shapeRenderer.setProjectionMatrix(camera.combined);
        batch.setProjectionMatrix(camera.combined);

        if (stoneTileTexture != null) {
            float tileSize = 96f;
            batch.begin();
            batch.setColor(0.20f, 0.22f, 0.30f, 1f);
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
            shapeRenderer.setColor(0.03f, 0.04f, 0.08f, 0.36f);
            shapeRenderer.rect(0f, 0f, UI_WIDTH, UI_HEIGHT);
            shapeRenderer.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }

        if (showingLeaderboard) {
            renderLeaderboardPanel();
            GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
            return;
        }

        float boxW = 760f;
        float boxH = 590f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        Color accentColor = stats.isVictory() ? Color.GOLD : Color.SALMON;

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.09f, 0.14f, 1f);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.setColor(accentColor);
        shapeRenderer.rect(boxX + 4f, boxY + 4f, boxW - 8f, boxH - 8f);
        shapeRenderer.line(boxX + 36f, boxY + boxH - 106f, boxX + boxW - 36f, boxY + boxH - 106f);
        shapeRenderer.line(boxX + 36f, boxY + 144f, boxX + boxW - 36f, boxY + 144f);
        shapeRenderer.end();

        batch.begin();
        String title = stats.isVictory() ? "Victory!" : "Game Over";
        String baseSubtitle = stats.isVictory()
            ? "You conquered all realms!"
            : "Your run has ended.";
        String user = stats.getPlayerUsername();
        String subtitle = (user != null && !user.isBlank()) ? (user + " — " + baseSubtitle) : baseSubtitle;
        drawCenteredText(headerFont, title, UI_WIDTH / 2f, boxY + boxH - 28f, 1.05f, accentColor);
        drawCenteredText(bodyFont, subtitle, UI_WIDTH / 2f, boxY + boxH - 76f, 1.0f, Color.LIGHT_GRAY);

        float labelX = boxX + 52f;
        float valueX = boxX + 270f;
        float rowY = boxY + boxH - 134f;

        if (weaponIcon != null) {
            float iconH = 48f;
            float aspect = (float) weaponIcon.getRegionWidth() / Math.max(1f, weaponIcon.getRegionHeight());
            float iconW = Math.min(64f, iconH * aspect);
            float ix = boxX + boxW - 56f - iconW;
            float iy = rowY - 54f;
            if (stats.getWeaponUsed() == WeaponType.BOW) {
                batch.draw(weaponIcon, ix, iy, iconW / 2f, iconH / 2f, iconW, iconH, -1f, 1f, 0f);
            } else {
                batch.draw(weaponIcon, ix, iy, iconW, iconH);
            }
        }

        drawLeftText(menuFont, "Enemies Killed:", labelX, rowY, 0.86f, Color.LIGHT_GRAY);
        drawLeftText(menuFont, String.valueOf(stats.getEnemiesKilled()), valueX, rowY, 0.86f, Color.GOLD);

        rowY -= 36f;
        drawLeftText(menuFont, "Weapon Used:", labelX, rowY, 0.86f, Color.LIGHT_GRAY);
        drawLeftText(menuFont, stats.getWeaponDisplayName(), valueX, rowY, 0.86f, Color.CYAN);

        rowY -= 36f;
        drawLeftText(menuFont, "Difficulty:", labelX, rowY, 0.86f, Color.LIGHT_GRAY);
        drawLeftText(menuFont, stats.getDifficulty().getDisplayName(), valueX, rowY, 0.86f, Color.WHITE);

        rowY -= 40f;
        drawLeftText(menuFont, "Buffs Chosen:", labelX, rowY, 0.86f, Color.LIGHT_GRAY);

        List<String> buffLines = stats.getGroupedBuffLines();
        int visibleCount = Math.min(buffLines.size(), MAX_VISIBLE_BUFF_LINES);
        boolean overflow = buffLines.size() > MAX_VISIBLE_BUFF_LINES;
        int drawnRows = overflow ? (MAX_VISIBLE_BUFF_LINES - 1) : visibleCount;

        for (int i = 0; i < drawnRows; i++) {
            Color buffColor = "None".equals(buffLines.get(i)) ? Color.GRAY : Color.GREEN;
            drawLeftText(bodyFont, "- " + buffLines.get(i), valueX, rowY - i * 26f, 0.95f, buffColor);
        }
        if (overflow) {
            int remaining = buffLines.size() - drawnRows;
            drawLeftText(bodyFont, "+ " + remaining + " more", valueX, rowY - drawnRows * 26f, 0.92f, Color.LIGHT_GRAY);
        }

        SaveManager sm = (game != null) ? game.getSaveManager() : null;
        if (sm != null) {
            ProgressApiClient.ConnectionStatus conn = sm.getConnectionStatus();
            Color statusColor = sm.isSyncInFlight()
                ? Color.CYAN
                : (conn == ProgressApiClient.ConnectionStatus.ONLINE
                    ? Color.LIME
                    : (conn == ProgressApiClient.ConnectionStatus.OFFLINE ? Color.SALMON : Color.LIGHT_GRAY));
            drawCenteredText(bodyFont, sm.getStatusNotice(), UI_WIDTH / 2f, boxY + 168f, 0.88f, statusColor);
        }

        float optionY = boxY + 124f;
        for (int i = 0; i < OPTIONS.length; i++) {
            boolean selected = (i == menuIndex);
            String label = selected ? "> " + OPTIONS[i] + " <" : OPTIONS[i];
            drawCenteredText(menuFont, label, UI_WIDTH / 2f, optionY - i * 30f, 0.94f, selected ? Color.GOLD : Color.WHITE);
        }

        drawCenteredText(bodyFont, "W/S or Arrows: Move  -  ENTER / SPACE: Confirm",
            UI_WIDTH / 2f, boxY + 24f, 0.90f, Color.GRAY);
        batch.end();

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
    }

    private void fetchLeaderboard() {
        if (game == null || game.getApiClient() == null) {
            leaderboardLoading = false;
            leaderboardOffline = true;
            leaderboardStatus = "Backend API unavailable — showing local run summary";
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

        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        shapeRenderer.setColor(0.08f, 0.09f, 0.14f, 1f);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.end();

        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(Color.WHITE);
        shapeRenderer.rect(boxX, boxY, boxW, boxH);
        shapeRenderer.rect(boxX + 3f, boxY + 3f, boxW - 6f, boxH - 6f);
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

        String activeUser = (stats.getPlayerUsername() != null && !stats.getPlayerUsername().isBlank())
            ? stats.getPlayerUsername()
            : GameSettings.getInstance().getPlayerUsername();
        float rowStartY = boxY + boxH - 154f;
        float rowStep = 32f;

        if (leaderboardLoading) {
            drawCenteredText(menuFont, "Connecting to localhost:8081...", UI_WIDTH / 2f, boxY + boxH * 0.46f, 0.90f, Color.CYAN);
        } else if (leaderboardOffline) {
            drawCenteredText(menuFont, "Could not reach backend server.", UI_WIDTH / 2f, boxY + boxH * 0.56f, 0.92f, Color.SALMON);
            SaveManager sm = (game != null) ? game.getSaveManager() : null;
            if (sm != null && sm.hasNamedProfile()) {
                PlayerProgressDTO local = sm.getLocalProgress();
                drawLeftText(bodyFont, "Local", colRankX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, truncate(local.playerId, 18), colPlayerX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, String.valueOf(local.score), colScoreX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, "Lvl " + local.level, colLvlX, rowStartY - 120f, 0.90f, Color.GOLD);
                drawLeftText(bodyFont, formatWeaponLabel(local.selectedWeapon), colWeaponX, rowStartY - 120f, 0.90f, Color.CYAN);
            } else {
                drawCenteredText(bodyFont, "Offline mode — local progress retained on this device.",
                    UI_WIDTH / 2f, boxY + boxH * 0.44f, 0.90f, Color.LIGHT_GRAY);
            }
        } else if (leaderboardEntries.size == 0) {
            drawCenteredText(bodyFont, "No leaderboard entries yet.", UI_WIDTH / 2f, boxY + boxH * 0.46f, 0.95f, Color.LIGHT_GRAY);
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

    @Override
    public void exit() {
        hide();
    }

    @Override
    public void resize(int width, int height) {
        if (disposed || viewport == null) return;
        viewport.update(width, height, true);
    }

    @Override
    public void dispose() {
        if (disposed) return;
        disposed = true;
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (ownsFallbackFont && fallbackFont != null) fallbackFont.dispose();
    }
}
