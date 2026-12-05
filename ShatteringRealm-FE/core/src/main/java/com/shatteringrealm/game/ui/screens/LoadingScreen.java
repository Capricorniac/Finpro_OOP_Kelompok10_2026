package com.shatteringrealm.game.ui.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.shatteringrealm.game.ShatteringRealmGame;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;

/**
 * LoadingScreen queues assets via {@link AssetsManager}, renders an animated
 * progress bar with {@link ShapeRenderer}, and smoothly transitions to the next screen.
 */
public class LoadingScreen extends ScreenAdapter {

    private static final float WORLD_WIDTH  = 480f;
    private static final float WORLD_HEIGHT = 270f;

    private static final float BAR_WIDTH  = 240f;
    private static final float BAR_HEIGHT = 14f;

    private final ShatteringRealmGame game;
    private OrthographicCamera camera;
    private Viewport viewport;
    private ShapeRenderer shapeRenderer;

    public LoadingScreen(ShatteringRealmGame game) {
        this.game = game;
    }

    @Override
    public void show() {
        camera = new OrthographicCamera();
        viewport = new FitViewport(WORLD_WIDTH, WORLD_HEIGHT, camera);
        camera.position.set(WORLD_WIDTH / 2f, WORLD_HEIGHT / 2f, 0);
        camera.update();

        shapeRenderer = new ShapeRenderer();

        // 1. Queue all assets to be loaded here
        queueAssets();
    }

    /**
     * Enqueue all initial game assets (textures, sounds, music, fonts).
     */
    private void queueAssets() {
        game.getAssetsManager().queueCoreAssets();
    }

    @Override
    public void render(float delta) {
        // Clear screen with a dark background matching GameScreen
        Gdx.gl.glClearColor(0.08f, 0.08f, 0.12f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        // 2. Advance asset loading asynchronously
        AssetsManager assets = game.getAssetsManager();
        boolean finished = assets.update();
        float progress = assets.getProgress();

        // start startup song as soon as it finishes streaming during loading
        AudioManager audio = game.getAudioManager();
        if (audio != null && !audio.isMusicPlaying() && assets.isLoaded(AssetsManager.MUSIC_STARTUP, Music.class)) {
            audio.playMusic(AssetsManager.MUSIC_STARTUP, true);
        }

        // 3. Render the progress bar
        shapeRenderer.setProjectionMatrix(camera.combined);
        shapeRenderer.begin(ShapeRenderer.ShapeType.Filled);

        float barX = (WORLD_WIDTH - BAR_WIDTH) / 2f;
        float barY = (WORLD_HEIGHT - BAR_HEIGHT) / 2f;

        // Border / Background outline
        shapeRenderer.setColor(0.25f, 0.25f, 0.35f, 1f);
        shapeRenderer.rect(barX - 2, barY - 2, BAR_WIDTH + 4, BAR_HEIGHT + 4);

        // Bar trough (empty portion)
        shapeRenderer.setColor(0.12f, 0.12f, 0.18f, 1f);
        shapeRenderer.rect(barX, barY, BAR_WIDTH, BAR_HEIGHT);

        // Filled portion (Cyan / accent color)
        shapeRenderer.setColor(0.2f, 0.8f, 0.9f, 1f);
        shapeRenderer.rect(barX, barY, BAR_WIDTH * progress, BAR_HEIGHT);

        shapeRenderer.end();

        // 4. Once 100% loaded, initialize cutouts/GIFs and transition to the title screen
        if (finished) {
            assets.initializeCustomAssets();
            game.setScreen(new TitleScreen(game));
            dispose();
        }
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
    }

    @Override
    public void dispose() {
        if (shapeRenderer != null) {
            shapeRenderer.dispose();
        }
    }
}
