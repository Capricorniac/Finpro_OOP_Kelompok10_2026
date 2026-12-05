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
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shatteringrealm.game.ShatteringRealmGame;
import com.shatteringrealm.game.patterns.state.GameState;
import com.shatteringrealm.game.patterns.state.ScreenState;
import com.shatteringrealm.game.patterns.state.TrainingRoomState;
import com.shatteringrealm.game.systems.GameSettings;
import com.shatteringrealm.game.systems.RunStats;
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
    private BitmapFont font;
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
        font = new BitmapFont();
    }

    @Override
    public void update(float dt) {
        if (disposed || Gdx.input == null) return;

        boolean up = Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W);
        boolean down = Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S);
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);

        if (up) menuIndex = (menuIndex - 1 + OPTIONS.length) % OPTIONS.length;
        if (down) menuIndex = (menuIndex + 1) % OPTIONS.length;

        if (confirm) {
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

        float boxW = 720f;
        float boxH = 540f;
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
        shapeRenderer.line(boxX + 36f, boxY + boxH - 102f, boxX + boxW - 36f, boxY + boxH - 102f);
        shapeRenderer.line(boxX + 36f, boxY + 132f, boxX + boxW - 36f, boxY + 132f);
        shapeRenderer.end();

        batch.begin();
        String title = stats.isVictory() ? "VICTORY!" : "GAME OVER";
        String subtitle = stats.isVictory()
            ? "You conquered all realms!"
            : "Your run has ended.";
        drawCenteredText(title, UI_WIDTH / 2f, boxY + boxH - 30f, 2.2f, accentColor);
        drawCenteredText(subtitle, UI_WIDTH / 2f, boxY + boxH - 72f, 1.15f, Color.LIGHT_GRAY);

        float labelX = boxX + 54f;
        float valueX = boxX + 260f;
        float rowY = boxY + boxH - 130f;

        drawLeftText("Enemies Killed:", labelX, rowY, 1.25f, Color.LIGHT_GRAY);
        drawLeftText(String.valueOf(stats.getEnemiesKilled()), valueX, rowY, 1.25f, Color.GOLD);

        rowY -= 36f;
        drawLeftText("Weapon Used:", labelX, rowY, 1.25f, Color.LIGHT_GRAY);
        drawLeftText(stats.getWeaponDisplayName(), valueX, rowY, 1.25f, Color.CYAN);

        rowY -= 36f;
        drawLeftText("Difficulty:", labelX, rowY, 1.25f, Color.LIGHT_GRAY);
        drawLeftText(stats.getDifficulty().getDisplayName(), valueX, rowY, 1.25f, Color.WHITE);

        rowY -= 40f;
        drawLeftText("Buffs Chosen:", labelX, rowY, 1.25f, Color.LIGHT_GRAY);

        List<String> buffLines = stats.getGroupedBuffLines();
        int visibleCount = Math.min(buffLines.size(), MAX_VISIBLE_BUFF_LINES);
        boolean overflow = buffLines.size() > MAX_VISIBLE_BUFF_LINES;
        int drawnRows = overflow ? (MAX_VISIBLE_BUFF_LINES - 1) : visibleCount;

        for (int i = 0; i < drawnRows; i++) {
            Color buffColor = "None".equals(buffLines.get(i)) ? Color.GRAY : Color.GREEN;
            drawLeftText("- " + buffLines.get(i), valueX, rowY - i * 28f, 1.15f, buffColor);
        }
        if (overflow) {
            int remaining = buffLines.size() - drawnRows;
            drawLeftText("+ " + remaining + " more", valueX, rowY - drawnRows * 28f, 1.1f, Color.LIGHT_GRAY);
        }

        float optionY = boxY + 104f;
        for (int i = 0; i < OPTIONS.length; i++) {
            boolean selected = (i == menuIndex);
            String label = selected ? "> " + OPTIONS[i] + " <" : OPTIONS[i];
            drawCenteredText(label, UI_WIDTH / 2f, optionY - i * 36f, 1.35f, selected ? Color.GOLD : Color.WHITE);
        }

        drawCenteredText("W/S or Arrows: Move   |   ENTER / SPACE: Confirm",
            UI_WIDTH / 2f, boxY + 26f, 1.05f, Color.GRAY);
        batch.end();

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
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
        if (font != null) font.dispose();
    }
}
