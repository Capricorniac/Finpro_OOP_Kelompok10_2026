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
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shatteringrealm.game.ShatteringRealmGame;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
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
                game.setState(new GameScreen(game, new TrainingRoomState(), null));
            } else {
                game.setState(new ScreenState(new TitleScreen(game)));
            }
            dispose();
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

        float boxW = 760f;
        float boxH = 560f;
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
        shapeRenderer.line(boxX + 36f, boxY + 132f, boxX + boxW - 36f, boxY + 132f);
        shapeRenderer.end();

        batch.begin();
        String title = stats.isVictory() ? "Victory!" : "Game Over";
        String subtitle = stats.isVictory()
            ? "You conquered all realms!"
            : "Your run has ended.";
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

        float optionY = boxY + 106f;
        for (int i = 0; i < OPTIONS.length; i++) {
            boolean selected = (i == menuIndex);
            String label = selected ? "> " + OPTIONS[i] + " <" : OPTIONS[i];
            drawCenteredText(menuFont, label, UI_WIDTH / 2f, optionY - i * 36f, 1.0f, selected ? Color.GOLD : Color.WHITE);
        }

        drawCenteredText(bodyFont, "W/S or Arrows: Move  -  ENTER / SPACE: Confirm",
            UI_WIDTH / 2f, boxY + 26f, 0.90f, Color.GRAY);
        batch.end();

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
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
