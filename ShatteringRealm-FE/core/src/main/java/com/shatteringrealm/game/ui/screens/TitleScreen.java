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
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shatteringrealm.game.ShatteringRealmGame;
import com.shatteringrealm.game.systems.GameSettings;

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
        SETTINGS,
        CONTROLS,
        HELP
    }

    private static final String[] MAIN_OPTIONS = { "Play", "Settings", "Help", "Exit" };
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
    private BitmapFont font;
    private final GlyphLayout layout = new GlyphLayout();

    private MenuState state = MenuState.MAIN;
    private int mainIndex = 0;
    private int settingsIndex = 0;
    private int controlsIndex = 0;

    private boolean waitingForKey = false;
    private int pendingControlSlot = -1;
    private int capturedKey = -1;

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
        font = new BitmapFont();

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

        switch (state) {
            case MAIN -> renderMainMenu();
            case SETTINGS -> renderSettingsMenu();
            case CONTROLS -> renderControlsMenu();
            case HELP -> renderHelpPanel();
        }

        GameSettings.getInstance().renderBrightnessOverlay(shapeRenderer, UI_WIDTH, UI_HEIGHT);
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
                if (up) mainIndex = (mainIndex - 1 + MAIN_OPTIONS.length) % MAIN_OPTIONS.length;
                if (down) mainIndex = (mainIndex + 1) % MAIN_OPTIONS.length;
                if (confirm) {
                    switch (mainIndex) {
                        case 0 -> {
                            game.setScreen(new GameScreen(game, GameScreen.LevelType.TRAINING_ROOM, null));
                            dispose();
                            return true;
                        }
                        case 1 -> {
                            settingsIndex = 0;
                            state = MenuState.SETTINGS;
                        }
                        case 2 -> state = MenuState.HELP;
                        case 3 -> Gdx.app.exit();
                    }
                }
            }
            case SETTINGS -> {
                if (up) settingsIndex = (settingsIndex - 1 + SETTINGS_OPTIONS.length) % SETTINGS_OPTIONS.length;
                if (down) settingsIndex = (settingsIndex + 1) % SETTINGS_OPTIONS.length;

                GameSettings settings = GameSettings.getInstance();
                if (settingsIndex == 0) {
                    if (left) settings.setAudioVolume(settings.getAudioVolume() - 0.05f);
                    if (right) settings.setAudioVolume(settings.getAudioVolume() + 0.05f);
                } else if (settingsIndex == 1) {
                    if (left) settings.setBrightness(settings.getBrightness() - 0.05f);
                    if (right) settings.setBrightness(settings.getBrightness() + 0.05f);
                }

                if (confirm) {
                    if (settingsIndex == 2) {
                        controlsIndex = 0;
                        state = MenuState.CONTROLS;
                    } else if (settingsIndex == 3) {
                        state = MenuState.MAIN;
                    }
                } else if (back) {
                    state = MenuState.MAIN;
                }
            }
            case CONTROLS -> {
                if (up) controlsIndex = (controlsIndex - 1 + CONTROL_LABELS.length) % CONTROL_LABELS.length;
                if (down) controlsIndex = (controlsIndex + 1) % CONTROL_LABELS.length;
                if (confirm) {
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
                    state = MenuState.SETTINGS;
                }
            }
            case HELP -> {
                if (back || confirm) {
                    state = MenuState.MAIN;
                }
            }
        }
        return false;
    }

    // ══════════════════════════════════════════════════════════════
    //  RENDERING
    // ══════════════════════════════════════════════════════════════

    private void renderMainMenu() {
        // Subtle RPG decorative grid background
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.11f, 0.12f, 0.18f, 1f);
        for (float gx = 0; gx <= UI_WIDTH; gx += 64f) {
            shapeRenderer.line(gx, 0f, gx, UI_HEIGHT);
        }
        for (float gy = 0; gy <= UI_HEIGHT; gy += 64f) {
            shapeRenderer.line(0f, gy, UI_WIDTH, gy);
        }
        shapeRenderer.end();

        // Top Title Box
        float titleBoxW = 760f;
        float titleBoxH = 140f;
        float titleBoxX = (UI_WIDTH - titleBoxW) / 2f;
        float titleBoxY = UI_HEIGHT - 210f;
        drawFramedBox(titleBoxX, titleBoxY, titleBoxW, titleBoxH, false);

        // Stacked 4 buttons (1: Play, 2: Settings, 3: Help, 4: Exit)
        float[] widths = { 340f, 340f, 300f, 220f };
        float btnH = 56f;
        float startY = 395f;
        float gap = 18f;

        for (int i = 0; i < MAIN_OPTIONS.length; i++) {
            float bw = widths[i];
            float bx = (UI_WIDTH - bw) / 2f;
            float by = startY - i * (btnH + gap);
            drawFramedBox(bx, by, bw, btnH, i == mainIndex);
        }

        // Text pass
        batch.begin();
        drawCenteredText("SHATTERING REALM", UI_WIDTH / 2f, titleBoxY + 95f, 3.2f, Color.WHITE);
        drawCenteredText("A Roguelike Action Platformer", UI_WIDTH / 2f, titleBoxY + 38f, 1.3f, new Color(0.72f, 0.76f, 0.88f, 1f));

        for (int i = 0; i < MAIN_OPTIONS.length; i++) {
            float by = startY - i * (btnH + gap);
            boolean selected = (i == mainIndex);
            String label = selected ? "> " + MAIN_OPTIONS[i] + " <" : MAIN_OPTIONS[i];
            drawCenteredText(label, UI_WIDTH / 2f, by + 37f, 1.65f, selected ? Color.GOLD : Color.WHITE);
        }

        drawCenteredText("W/S or Arrows: Navigate   |   ENTER / SPACE: Select",
            UI_WIDTH / 2f, 44f, 1.2f, Color.GRAY);
        batch.end();
    }

    private void renderSettingsMenu() {
        float boxW = 680f;
        float boxH = 440f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        GameSettings settings = GameSettings.getInstance();

        // Draw Volume and Brightness slider bars
        float barX = boxX + 290f;
        float barW = 280f;
        float barH = 20f;

        float volBarY = boxY + 290f;
        drawSliderBar(barX, volBarY, barW, barH, settings.getAudioVolume(), settingsIndex == 0);

        float brightBarY = boxY + 220f;
        float brightNorm = (settings.getBrightness() - 0.3f) / 1.0f;
        drawSliderBar(barX, brightBarY, barW, barH, brightNorm, settingsIndex == 1);

        // Text pass
        batch.begin();
        drawCenteredText("SETTINGS", UI_WIDTH / 2f, boxY + boxH - 36f, 2.2f, Color.GOLD);

        float rowLabelX = boxX + 60f;
        drawLeftText("Audio Volume", rowLabelX, volBarY + 18f, 1.45f,
            settingsIndex == 0 ? Color.GOLD : Color.WHITE);
        drawLeftText(Math.round(settings.getAudioVolume() * 100) + "%", barX + barW + 18f, volBarY + 18f, 1.35f,
            settingsIndex == 0 ? Color.GOLD : Color.LIGHT_GRAY);

        drawLeftText("Brightness", rowLabelX, brightBarY + 18f, 1.45f,
            settingsIndex == 1 ? Color.GOLD : Color.WHITE);
        drawLeftText(Math.round(settings.getBrightness() * 100) + "%", barX + barW + 18f, brightBarY + 18f, 1.35f,
            settingsIndex == 1 ? Color.GOLD : Color.LIGHT_GRAY);

        String controlsText = (settingsIndex == 2 ? "> Controls <" : "Controls");
        drawCenteredText(controlsText, UI_WIDTH / 2f, boxY + 150f, 1.55f,
            settingsIndex == 2 ? Color.GOLD : Color.WHITE);

        String backText = (settingsIndex == 3 ? "> Back <" : "Back");
        drawCenteredText(backText, UI_WIDTH / 2f, boxY + 90f, 1.55f,
            settingsIndex == 3 ? Color.GOLD : Color.WHITE);

        drawCenteredText("LEFT / RIGHT: Adjust Bars   |   ENTER: Open   |   ESC: Back",
            UI_WIDTH / 2f, boxY + 34f, 1.15f, Color.GRAY);
        batch.end();
    }

    private void renderControlsMenu() {
        float boxW = 720f;
        float boxH = 560f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        // Highlight selected row background
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);
        float rowStartY = boxY + boxH - 110f;
        float rowStep = 40f;
        float highlightY = rowStartY - controlsIndex * rowStep - 24f;
        shapeRenderer.setColor(0.20f, 0.22f, 0.34f, 1f);
        shapeRenderer.rect(boxX + 36f, highlightY, boxW - 72f, 32f);
        shapeRenderer.end();

        batch.begin();
        drawCenteredText("CONTROLS", UI_WIDTH / 2f, boxY + boxH - 32f, 2.0f, Color.GOLD);

        for (int i = 0; i < CONTROL_LABELS.length; i++) {
            float ry = rowStartY - i * rowStep;
            boolean selected = (i == controlsIndex);
            Color rowColor = selected ? Color.GOLD : Color.WHITE;

            if (i < 8) {
                drawLeftText((selected ? "> " : "  ") + CONTROL_LABELS[i], boxX + 60f, ry, 1.35f, rowColor);
                String keyText = (waitingForKey && pendingControlSlot == i)
                    ? "[ Press any key... ]"
                    : "[ " + Input.Keys.toString(getControlBinding(i)) + " ]";
                Color keyColor = (waitingForKey && pendingControlSlot == i) ? Color.CYAN : rowColor;
                drawRightText(keyText, boxX + boxW - 60f, ry, 1.35f, keyColor);
            } else {
                String label = selected ? "> " + CONTROL_LABELS[i] + " <" : CONTROL_LABELS[i];
                drawCenteredText(label, UI_WIDTH / 2f, ry, 1.4f, rowColor);
            }
        }

        drawCenteredText("ENTER: Rebind Key   |   ESC: Cancel / Back",
            UI_WIDTH / 2f, boxY + 32f, 1.15f, Color.GRAY);
        batch.end();
    }

    private void renderHelpPanel() {
        float boxW = 860f;
        float boxH = 520f;
        float boxX = (UI_WIDTH - boxW) / 2f;
        float boxY = (UI_HEIGHT - boxH) / 2f;

        drawFramedBox(boxX, boxY, boxW, boxH, false);

        // Blank inner frame reserved for the full Help asset image
        shapeRenderer.begin(ShapeRenderer.ShapeType.Line);
        shapeRenderer.setColor(0.32f, 0.36f, 0.48f, 1f);
        shapeRenderer.rect(boxX + 42f, boxY + 70f, boxW - 84f, boxH - 150f);
        shapeRenderer.end();

        batch.begin();
        drawCenteredText("HELP", UI_WIDTH / 2f, boxY + boxH - 30f, 2.0f, Color.GOLD);
        drawCenteredText("[ Help Guide Image Placeholder ]",
            UI_WIDTH / 2f, UI_HEIGHT / 2f + 12f, 1.5f, new Color(0.55f, 0.60f, 0.72f, 1f));
        drawCenteredText("Press ESC or ENTER to return",
            UI_WIDTH / 2f, boxY + 38f, 1.25f, Color.GRAY);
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

    private void drawRightText(String text, float rightX, float y, float scale, Color color) {
        font.getData().setScale(scale);
        font.setColor(color);
        layout.setText(font, text);
        font.draw(batch, text, rightX - layout.width, y);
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
        if (shapeRenderer != null) shapeRenderer.dispose();
        if (batch != null) batch.dispose();
        if (font != null) font.dispose();
    }
}
