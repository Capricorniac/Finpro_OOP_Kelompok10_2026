package com.shatteringrealm.game.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Disposable;

public class AssetsManager implements Disposable {

    private static final String TAG = "AssetsManager";
    private static AssetsManager instance;

    private final AssetManager manager;

    public static final String MUSIC_PATH = "audio/music/";
    public static final String SFX_PATH   = "audio/sfx/";
    public static final String TEXTURE_PATH = "textures/";
    public static final String FONT_PATH    = "fonts/";


    public AssetsManager() {
        this.manager = new AssetManager();
        if (instance == null) {
            instance = this;
        }
    }
    public static synchronized AssetsManager getInstance() {
        if (instance == null) {
            instance = new AssetsManager();
        }
        return instance;
    }

    public AssetManager getInternalManager() {
        return manager;
    }

    // ── Enqueue Methods ────────────────────────────────────────────────────────


    public void loadTexture(String filePath) {
        manager.load(filePath, Texture.class);
    }

    public void loadAtlas(String filePath) {
        manager.load(filePath, TextureAtlas.class);
    }


    public void loadSound(String filePath) {
        manager.load(filePath, Sound.class);
    }

    public void loadMusic(String filePath) {
        manager.load(filePath, Music.class);
    }


    public void loadFont(String filePath) {
        manager.load(filePath, BitmapFont.class);
    }

    public void loadSkin(String filePath) {
        manager.load(filePath, Skin.class);
    }

    public <T> void load(String filePath, Class<T> type) {
        manager.load(filePath, type);
    }

    // ── Loading Execution & Progress ───────────────────────────────────────────


    public boolean update() {
        return manager.update();
    }

    public void finishLoading() {
        manager.finishLoading();
    }


    public void finishLoadingAsset(String filePath) {
        manager.finishLoadingAsset(filePath);
    }


    public float getProgress() {
        return manager.getProgress();
    }


    public boolean isLoaded(String filePath) {
        return manager.isLoaded(filePath);
    }

    public boolean isLoaded(String filePath, Class<?> type) {
        return manager.isLoaded(filePath, type);
    }

    // ── Retrieval Methods ──────────────────────────────────────────────────────

    public Texture getTexture(String filePath) {
        if (!manager.isLoaded(filePath, Texture.class)) {
            Gdx.app.error(TAG, "Texture not loaded yet: " + filePath);
            return null;
        }
        return manager.get(filePath, Texture.class);
    }


    public TextureAtlas getAtlas(String filePath) {
        if (!manager.isLoaded(filePath, TextureAtlas.class)) {
            Gdx.app.error(TAG, "TextureAtlas not loaded yet: " + filePath);
            return null;
        }
        return manager.get(filePath, TextureAtlas.class);
    }


    public Sound getSound(String filePath) {
        if (!manager.isLoaded(filePath, Sound.class)) {
            Gdx.app.error(TAG, "Sound not loaded yet: " + filePath);
            return null;
        }
        return manager.get(filePath, Sound.class);
    }


    public Music getMusic(String filePath) {
        if (!manager.isLoaded(filePath, Music.class)) {
            Gdx.app.error(TAG, "Music not loaded yet: " + filePath);
            return null;
        }
        return manager.get(filePath, Music.class);
    }


    public BitmapFont getFont(String filePath) {
        if (!manager.isLoaded(filePath, BitmapFont.class)) {
            Gdx.app.error(TAG, "Font not loaded yet: " + filePath);
            return null;
        }
        return manager.get(filePath, BitmapFont.class);
    }

    public Skin getSkin(String filePath) {
        if (!manager.isLoaded(filePath, Skin.class)) {
            Gdx.app.error(TAG, "Skin not loaded yet: " + filePath);
            return null;
        }
        return manager.get(filePath, Skin.class);
    }

    public <T> T get(String filePath, Class<T> type) {
        if (!manager.isLoaded(filePath, type)) {
            Gdx.app.error(TAG, "Asset not loaded yet: " + filePath + " (" + type.getSimpleName() + ")");
            return null;
        }
        return manager.get(filePath, type);
    }

    // ── Unloading & Lifecycle ──────────────────────────────────────────────────


    public void unload(String filePath) {
        if (manager.isLoaded(filePath)) {
            manager.unload(filePath);
        }
    }

    public void clear() {
        manager.clear();
    }


    @Override
    public void dispose() {
        manager.dispose();
        if (instance == this) {
            instance = null;
        }
    }
}
