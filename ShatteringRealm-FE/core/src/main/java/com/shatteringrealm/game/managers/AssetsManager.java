package com.shatteringrealm.game.managers;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.assets.loaders.FileHandleResolver;
import com.badlogic.gdx.assets.loaders.resolvers.InternalFileHandleResolver;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGeneratorLoader;
import com.badlogic.gdx.graphics.g2d.freetype.FreetypeFontLoader;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Disposable;
import com.shatteringrealm.game.weapons.WeaponType;

public class AssetsManager implements Disposable {

    private static final String TAG = "AssetsManager";
    private static AssetsManager instance;

    private final AssetManager manager;

    public static final String MUSIC_PATH   = "audio/music/";
    public static final String SFX_PATH     = "audio/sfx/";
    public static final String TEXTURE_PATH = "textures/";
    public static final String FONT_PATH    = "fonts/";

    // Music
    public static final String MUSIC_STARTUP = MUSIC_PATH + "startup.mp3";
    public static final String MUSIC_PHASE1  = MUSIC_PATH + "phase1.mp3";

    // Sound effects
    public static final String SFX_WALL_JUMP        = SFX_PATH + "wall_jump.mp3";
    public static final String SFX_PLAYER_WALK      = SFX_PATH + "player_walk.mp3";
    public static final String SFX_PLAYER_BOW_SHOOT = SFX_PATH + "player_bow_shoot.mp3";
    public static final String SFX_ENEMY_SHOOT      = SFX_PATH + "enemy_shoot.mp3";

    // Textures & animations
    public static final String TEX_STONE_TILES = TEXTURE_PATH + "stone tiles 2.png";
    public static final String TEX_BOW         = TEXTURE_PATH + "bow.jpg";
    public static final String TEX_WARAXE      = TEXTURE_PATH + "waraxe.jpg";
    public static final String TEX_PORTAL_GIF  = TEXTURE_PATH + "portal.gif";

    // Source TTF fonts & virtual FreeType keys
    public static final String FONT_CLASSIC_PATH = FONT_PATH + "FetteClassicUNZFraktur.ttf";
    public static final String FONT_REGULAR_PATH = FONT_PATH + "FetteUNZFraktur.ttf";
    public static final String FONT_TITLE        = "fette_classic_64.ttf";
    public static final String FONT_HEADER       = "fette_classic_42.ttf";
    public static final String FONT_MENU         = "fette_regular_28.ttf";
    public static final String FONT_BODY         = "fette_regular_20.ttf";

    private boolean customAssetsInitialized = false;
    private Texture bowTexture;
    private TextureRegion bowRegion;
    private Texture warAxeTexture;
    private TextureRegion warAxeRegion;
    private AnimatedGif portalAnimation;

    private static final class CutoutResult {
        final Texture texture;
        final TextureRegion region;

        CutoutResult(Texture texture, TextureRegion region) {
            this.texture = texture;
            this.region = region;
        }
    }

    public AssetsManager() {
        this.manager = new AssetManager();
        FileHandleResolver resolver = new InternalFileHandleResolver();
        this.manager.setLoader(FreeTypeFontGenerator.class, new FreeTypeFontGeneratorLoader(resolver));
        this.manager.setLoader(BitmapFont.class, ".ttf", new FreetypeFontLoader(resolver));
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

    public void loadTrueTypeFont(String virtualKey, String ttfPath, int size, float borderWidth, int shadowOffset) {
        FreetypeFontLoader.FreeTypeFontLoaderParameter param = new FreetypeFontLoader.FreeTypeFontLoaderParameter();
        param.fontFileName = ttfPath;
        param.fontParameters.size = size;
        param.fontParameters.color = Color.WHITE;
        param.fontParameters.characters = FreeTypeFontGenerator.DEFAULT_CHARS + "\u2014";
        param.fontParameters.borderWidth = borderWidth;
        param.fontParameters.borderColor = new Color(0.04f, 0.04f, 0.08f, 0.90f);
        param.fontParameters.shadowOffsetX = shadowOffset;
        param.fontParameters.shadowOffsetY = shadowOffset;
        param.fontParameters.shadowColor = new Color(0f, 0f, 0f, 0.65f);
        param.fontParameters.minFilter = Texture.TextureFilter.Linear;
        param.fontParameters.magFilter = Texture.TextureFilter.Linear;
        manager.load(virtualKey, BitmapFont.class, param);
    }

    /**
     * Enqueues all core music tracks, SFX, textures, and gothic Fraktur fonts.
     */
    public void queueCoreAssets() {
        loadMusic(MUSIC_STARTUP);
        loadMusic(MUSIC_PHASE1);

        loadSound(SFX_WALL_JUMP);
        loadSound(SFX_PLAYER_WALK);
        loadSound(SFX_PLAYER_BOW_SHOOT);
        loadSound(SFX_ENEMY_SHOOT);

        loadTexture(TEX_STONE_TILES);

        loadTrueTypeFont(FONT_TITLE, FONT_CLASSIC_PATH, 64, 2.0f, 3);
        loadTrueTypeFont(FONT_HEADER, FONT_CLASSIC_PATH, 42, 1.5f, 2);
        loadTrueTypeFont(FONT_MENU, FONT_REGULAR_PATH, 28, 1.2f, 1);
        loadTrueTypeFont(FONT_BODY, FONT_REGULAR_PATH, 20, 1.0f, 1);
    }

    /**
     * Configures loaded textures, generates transparent weapon cutouts, and decodes the portal GIF.
     * Safe to call repeatedly (idempotent).
     */
    public void initializeCustomAssets() {
        if (customAssetsInitialized) return;
        customAssetsInitialized = true;

        if (manager.isLoaded(TEX_STONE_TILES, Texture.class)) {
            Texture stone = manager.get(TEX_STONE_TILES, Texture.class);
            stone.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
            stone.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        }

        CutoutResult bowCutout = buildTransparentCutout(TEX_BOW, true);
        if (bowCutout != null) {
            bowTexture = bowCutout.texture;
            bowRegion = bowCutout.region;
        }

        CutoutResult axeCutout = buildTransparentCutout(TEX_WARAXE, false);
        if (axeCutout != null) {
            warAxeTexture = axeCutout.texture;
            warAxeRegion = axeCutout.region;
        }

        try {
            FileHandle portalFile = Gdx.files.internal(TEX_PORTAL_GIF);
            if (portalFile.exists()) {
                portalAnimation = AnimatedGif.load(portalFile);
            }
        } catch (Exception e) {
            Gdx.app.error(TAG, "Failed to decode animated GIF: " + TEX_PORTAL_GIF, e);
        }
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

    // ── Typed Convenience Getters ──────────────────────────────────────────────

    public BitmapFont getTitleFont() {
        return manager.isLoaded(FONT_TITLE, BitmapFont.class) ? manager.get(FONT_TITLE, BitmapFont.class) : null;
    }

    public BitmapFont getHeaderFont() {
        return manager.isLoaded(FONT_HEADER, BitmapFont.class) ? manager.get(FONT_HEADER, BitmapFont.class) : null;
    }

    public BitmapFont getMenuFont() {
        return manager.isLoaded(FONT_MENU, BitmapFont.class) ? manager.get(FONT_MENU, BitmapFont.class) : null;
    }

    public BitmapFont getBodyFont() {
        return manager.isLoaded(FONT_BODY, BitmapFont.class) ? manager.get(FONT_BODY, BitmapFont.class) : null;
    }

    public Texture getStoneTileTexture() {
        return manager.isLoaded(TEX_STONE_TILES, Texture.class) ? manager.get(TEX_STONE_TILES, Texture.class) : null;
    }

    public TextureRegion getWeaponRegion(WeaponType type) {
        if (type == null) return null;
        return switch (type) {
            case BOW -> bowRegion;
            case WAR_AXE -> warAxeRegion;
            case DUAL_BLADES -> null;
        };
    }

    public AnimatedGif getPortalAnimation() {
        return portalAnimation;
    }

    // ── Chroma-Key Cutout Builder ──────────────────────────────────────────────

    private static boolean isWhiteish(int r, int g, int b, int minRgbThreshold, int maxChromaDelta) {
        int min = Math.min(r, Math.min(g, b));
        int max = Math.max(r, Math.max(g, b));
        return min >= minRgbThreshold && (max - min) <= maxChromaDelta;
    }

    private CutoutResult buildTransparentCutout(String filePath, boolean removeEnclosedBackground) {
        Pixmap src = null;
        try {
            FileHandle handle = Gdx.files.internal(filePath);
            if (!handle.exists()) {
                Gdx.app.error(TAG, "Cutout source missing: " + filePath);
                return null;
            }
            src = new Pixmap(handle);
            int w = src.getWidth();
            int h = src.getHeight();
            if (w <= 0 || h <= 0) {
                src.dispose();
                return null;
            }

            int total = w * h;
            boolean[] bg = new boolean[total];

            if (removeEnclosedBackground) {
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        int pixel = src.getPixel(x, y);
                        int r = (pixel >>> 24) & 0xFF;
                        int g = (pixel >>> 16) & 0xFF;
                        int b = (pixel >>> 8) & 0xFF;
                        if (isWhiteish(r, g, b, 210, 28)) {
                            bg[y * w + x] = true;
                        }
                    }
                }
            } else {
                boolean[] visited = new boolean[total];
                int[] queue = new int[total];
                int head = 0;
                int tail = 0;

                for (int x = 0; x < w; x++) {
                    tail = tryEnqueueWhiteishPixel(src, w, x, 0, visited, queue, tail);
                    tail = tryEnqueueWhiteishPixel(src, w, x, h - 1, visited, queue, tail);
                }
                for (int y = 1; y < h - 1; y++) {
                    tail = tryEnqueueWhiteishPixel(src, w, 0, y, visited, queue, tail);
                    tail = tryEnqueueWhiteishPixel(src, w, w - 1, y, visited, queue, tail);
                }

                while (head < tail) {
                    int idx = queue[head++];
                    bg[idx] = true;
                    int cx = idx % w;
                    int cy = idx / w;

                    if (cx > 0) tail = tryEnqueueWhiteishPixel(src, w, cx - 1, cy, visited, queue, tail);
                    if (cx + 1 < w) tail = tryEnqueueWhiteishPixel(src, w, cx + 1, cy, visited, queue, tail);
                    if (cy > 0) tail = tryEnqueueWhiteishPixel(src, w, cx, cy - 1, visited, queue, tail);
                    if (cy + 1 < h) tail = tryEnqueueWhiteishPixel(src, w, cx, cy + 1, visited, queue, tail);
                }
            }

            // Single 1-pixel defringe pass to clean JPEG anti-aliasing halos along the outline
            boolean[] defringe = new boolean[total];
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int idx = y * w + x;
                    if (bg[idx]) continue;

                    boolean touchesBg = (x > 0 && bg[idx - 1])
                        || (x + 1 < w && bg[idx + 1])
                        || (y > 0 && bg[idx - w])
                        || (y + 1 < h && bg[idx + w]);
                    if (!touchesBg) continue;

                    int pixel = src.getPixel(x, y);
                    int r = (pixel >>> 24) & 0xFF;
                    int g = (pixel >>> 16) & 0xFF;
                    int b = (pixel >>> 8) & 0xFF;
                    if (isWhiteish(r, g, b, 185, 34)) {
                        defringe[idx] = true;
                    }
                }
            }

            int minX = w;
            int minY = h;
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int idx = y * w + x;
                    if (defringe[idx]) {
                        bg[idx] = true;
                    }
                    if (!bg[idx]) {
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                    }
                }
            }

            if (maxX < minX || maxY < minY) {
                src.dispose();
                return null;
            }

            int padMinX = Math.max(0, minX - 2);
            int padMinY = Math.max(0, minY - 2);
            int padMaxX = Math.min(w - 1, maxX + 2);
            int padMaxY = Math.min(h - 1, maxY + 2);
            int cropW = padMaxX - padMinX + 1;
            int cropH = padMaxY - padMinY + 1;

            Pixmap out = new Pixmap(cropW, cropH, Pixmap.Format.RGBA8888);
            out.setBlending(Pixmap.Blending.None);
            for (int cy = 0; cy < cropH; cy++) {
                int sy = padMinY + cy;
                for (int cx = 0; cx < cropW; cx++) {
                    int sx = padMinX + cx;
                    int idx = sy * w + sx;
                    if (bg[idx]) {
                        out.drawPixel(cx, cy, 0x00000000);
                    } else {
                        int pixel = src.getPixel(sx, sy);
                        out.drawPixel(cx, cy, (pixel & 0xFFFFFF00) | 0x000000FF);
                    }
                }
            }

            Texture tex = new Texture(out, true);
            tex.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            out.dispose();
            src.dispose();
            return new CutoutResult(tex, new TextureRegion(tex));
        } catch (Exception e) {
            if (src != null) src.dispose();
            Gdx.app.error(TAG, "Failed to build weapon cutout: " + filePath, e);
            return null;
        }
    }

    private static int tryEnqueueWhiteishPixel(Pixmap src, int w, int x, int y, boolean[] visited, int[] queue, int tail) {
        int idx = y * w + x;
        if (visited[idx]) return tail;
        visited[idx] = true;
        int pixel = src.getPixel(x, y);
        int r = (pixel >>> 24) & 0xFF;
        int g = (pixel >>> 16) & 0xFF;
        int b = (pixel >>> 8) & 0xFF;
        if (isWhiteish(r, g, b, 210, 28)) {
            queue[tail++] = idx;
        }
        return tail;
    }

    // ── Unloading & Lifecycle ──────────────────────────────────────────────────


    public void unload(String filePath) {
        if (manager.isLoaded(filePath)) {
            manager.unload(filePath);
        }
    }

    public void clear() {
        disposeCustomAssets();
        manager.clear();
    }

    private void disposeCustomAssets() {
        if (bowTexture != null) {
            bowTexture.dispose();
            bowTexture = null;
        }
        bowRegion = null;
        if (warAxeTexture != null) {
            warAxeTexture.dispose();
            warAxeTexture = null;
        }
        warAxeRegion = null;
        if (portalAnimation != null) {
            portalAnimation.dispose();
            portalAnimation = null;
        }
        customAssetsInitialized = false;
    }


    @Override
    public void dispose() {
        disposeCustomAssets();
        manager.dispose();
        if (instance == this) {
            instance = null;
        }
    }
}
