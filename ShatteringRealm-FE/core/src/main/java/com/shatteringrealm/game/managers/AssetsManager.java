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
import com.shatteringrealm.game.entities.projectiles.ProjectileType;
import com.shatteringrealm.game.weapons.WeaponType;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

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
    public static final String MUSIC_PHASE2  = MUSIC_PATH + "phase2.mp3";
    public static final String MUSIC_PHASE3  = MUSIC_PATH + "phase3.mp3";

    // Sound effects
    public static final String SFX_WALL_JUMP        = SFX_PATH + "wall_jump.mp3";
    public static final String SFX_PLAYER_WALK      = SFX_PATH + "player_walk.mp3";
    public static final String SFX_PLAYER_BOW_SHOOT = SFX_PATH + "player_bow_shoot.mp3";
    public static final String SFX_ENEMY_SHOOT      = SFX_PATH + "enemy_shoot.mp3";
    public static final String SFX_DAGGER_HIT_1     = SFX_PATH + "dagger_hit_1.mp3";
    public static final String SFX_DAGGER_HIT_2     = SFX_PATH + "dagger_hit_2.mp3";
    public static final String SFX_DAGGER_DOUBLE_HIT = SFX_PATH + "dagger_double_hit.mp3";
    public static final String SFX_NORMAL_PARRY     = SFX_PATH + "normal_parry.mp3";
    public static final String SFX_PERFECT_PARRY    = SFX_PATH + "perfect_parry.mp3";
    public static final String SFX_EXPLOSION        = SFX_PATH + "explosion_barrel.mp3";
    public static final String SFX_HEAL_PICKUP      = SFX_PATH + "heal_item_pickup.mp3";
    public static final String SFX_CRATE_BREAK      = SFX_PATH + "crate_break.mp3";
    public static final String SFX_AXE_CLEAVE       = SFX_PATH + "axe_cleave.wav";
    public static final String SFX_PLAYER_HURT      = SFX_PATH + "player_hurt.wav";
    public static final String SFX_ENEMY_HIT        = SFX_PATH + "enemy_hit.wav";
    public static final String SFX_SHIP_HORN        = SFX_PATH + "ship_horn.wav";
    public static final String SFX_JUMP_PAD         = SFX_PATH + "jump_pad.wav";
    public static final String SFX_UI_SELECT        = SFX_PATH + "ui_select.wav";

    // Textures & animations
    public static final String TEX_STONE_TILES     = TEXTURE_PATH + "stone tiles 2.png";
    public static final String TEX_BOW             = TEXTURE_PATH + "bow.jpg";
    public static final String TEX_WARAXE          = TEXTURE_PATH + "waraxe.jpg";
    public static final String TEX_PORTAL_GIF      = TEXTURE_PATH + "portal.gif";
    public static final String TEX_DUAL_BLADES     = TEXTURE_PATH + "weapons/dual_blades.png";
    public static final String TEX_PLAYER_IDLE     = TEXTURE_PATH + "player/player_idle.png";
    public static final String TEX_PLAYER_RUN      = TEXTURE_PATH + "player/player_run.png";
    public static final String TEX_PLAYER_JUMP     = TEXTURE_PATH + "player/player_jump.png";
    public static final String TEX_PLAYER_DASH     = TEXTURE_PATH + "player/player_dash.png";
    public static final String TEX_PLAYER_ROLL     = TEXTURE_PATH + "player/player_roll.png";
    public static final String TEX_PLAYER_WALL     = TEXTURE_PATH + "player/player_wall.png";

    public static final String TEX_PLAYER_DUAL_PREFIX = TEXTURE_PATH + "player/dual/";
    public static final String TEX_PLAYER_AXE_PREFIX  = TEXTURE_PATH + "player/axe/";
    public static final String TEX_PLAYER_BOW_PREFIX  = TEXTURE_PATH + "player/bow/";
    private static final String[] PLAYER_STATE_FILES  = {
        "idle.png", "run.png", "jump.png", "dash.png", "roll.png", "wall.png", "attack.png"
    };

    public static final String TEX_TRAINING_DUMMY  = TEXTURE_PATH + "props/training_dummy.png";
    public static final String TEX_PEDESTAL_PLINTH = TEXTURE_PATH + "props/pedestal_plinth.png";
    public static final String TEX_HEALTH_ORB      = TEXTURE_PATH + "props/health_orb.png";
    public static final String TEX_WALL_TORCH      = TEXTURE_PATH + "decorations/wall_torch.png";
    public static final String TEX_PROJ_ARROW      = TEXTURE_PATH + "projectiles/projectile_arrow.png";
    public static final String TEX_PROJ_BULLET     = TEXTURE_PATH + "projectiles/projectile_bullet.png";
    public static final String TEX_PROJ_MAGIC      = TEXTURE_PATH + "projectiles/projectile_magic.png";
    public static final String TEX_PROJ_SHOCKWAVE  = TEXTURE_PATH + "projectiles/projectile_shockwave.png";

    // Level 1: Chinese Temple environment
    public static final String TEX_TEMPLE_FLOOR    = TEXTURE_PATH + "tiles/temple_floor.png";
    public static final String TEX_TEMPLE_WALL     = TEXTURE_PATH + "tiles/temple_wall.png";
    public static final String TEX_TEMPLE_PLATFORM = TEXTURE_PATH + "tiles/temple_platform.png";
    public static final String TEX_TEMPLE_BG       = TEXTURE_PATH + "backgrounds/temple_sky_bg.png";
    public static final String TEX_TEMPLE_PILLAR   = TEXTURE_PATH + "decorations/temple_pillar.png";
    public static final String TEX_TEMPLE_LANTERN  = TEXTURE_PATH + "decorations/temple_lantern.png";
    public static final String TEX_TEMPLE_SIGNPOST = TEXTURE_PATH + "decorations/temple_signpost.png";
    public static final String TEX_INCENSE_SMOKE   = TEXTURE_PATH + "decorations/incense_smoke.png";

    // Level 2: Land Battleship environment
    public static final String TEX_SHIP_FLOOR      = TEXTURE_PATH + "tiles/battleship_floor.png";
    public static final String TEX_SHIP_WALL       = TEXTURE_PATH + "tiles/battleship_wall.png";
    public static final String TEX_SHIP_CATWALK    = TEXTURE_PATH + "tiles/battleship_catwalk.png";
    public static final String TEX_SHIP_LIFT       = TEXTURE_PATH + "tiles/battleship_lift.png";
    public static final String TEX_SHIP_SKY_BG     = TEXTURE_PATH + "backgrounds/battleship_sky_bg.png";
    public static final String TEX_SHIP_HULL_RIB   = TEXTURE_PATH + "decorations/ship_hull_rib.png";
    public static final String TEX_SHIP_REACTOR    = TEXTURE_PATH + "decorations/reactor_core.png";
    public static final String TEX_SHIP_LAMP       = TEXTURE_PATH + "decorations/hallway_lamp.png";
    public static final String TEX_SHIP_BEACON     = TEXTURE_PATH + "decorations/deck_beacon.png";
    public static final String TEX_SHIP_SMOKE      = TEXTURE_PATH + "decorations/smokestack_plume.png";

    // Level 3: Plague Street environment
    public static final String TEX_PLAGUE_COBBLE   = TEXTURE_PATH + "tiles/plague_cobble.png";
    public static final String TEX_PLAGUE_WALL     = TEXTURE_PATH + "tiles/plague_wall.png";
    public static final String TEX_PLAGUE_BALCONY  = TEXTURE_PATH + "tiles/plague_balcony.png";
    public static final String TEX_PLAGUE_SKY_BG   = TEXTURE_PATH + "backgrounds/plague_sky_bg.png";
    public static final String TEX_PLAGUE_HOUSE    = TEXTURE_PATH + "decorations/plague_house.png";
    public static final String TEX_PLAGUE_LAMP     = TEXTURE_PATH + "decorations/plague_streetlamp.png";
    public static final String TEX_MIASMA_WISP     = TEXTURE_PATH + "decorations/miasma_wisp.png";
    public static final String TEX_PLAGUE_SIGIL    = TEXTURE_PATH + "hazards/plague_sigil.png";

    // Level 4: Grotesque Heart environment
    public static final String TEX_HEART_FLOOR       = TEXTURE_PATH + "tiles/heart_flesh_floor.png";
    public static final String TEX_HEART_WALL        = TEXTURE_PATH + "tiles/heart_sinew_wall.png";
    public static final String TEX_HEART_RIB_PLAT    = TEXTURE_PATH + "tiles/heart_rib_platform.png";
    public static final String TEX_HEART_CAVERN_BG   = TEXTURE_PATH + "backgrounds/heart_cavern_bg.png";
    public static final String TEX_HEART_TENDRIL     = TEXTURE_PATH + "decorations/heart_tendril.png";
    public static final String TEX_HEART_VEIN        = TEXTURE_PATH + "decorations/heart_artery_vein.png";
    public static final String TEX_HEART_PUSTULE_DEC = TEXTURE_PATH + "decorations/heart_pustule_cluster.png";
    public static final String TEX_HEART_TETHER      = TEXTURE_PATH + "bosses/heart_tether.png";

    // Source TTF fonts & virtual FreeType keys
    public static final String FONT_CLASSIC_PATH = FONT_PATH + "FetteClassicUNZFraktur.ttf";
    public static final String FONT_REGULAR_PATH = FONT_PATH + "FetteUNZFraktur.ttf";
    public static final String FONT_PIXELTA_PATH = FONT_PATH + "Pixelta.ttf";
    public static final String FONT_TITLE        = "fette_classic_64.ttf";
    public static final String FONT_HEADER       = "pixelta_40.ttf";
    public static final String FONT_MENU         = "pixelta_28.ttf";
    public static final String FONT_BODY         = "pixelta_20.ttf";

    private boolean customAssetsInitialized = false;
    private Texture bowTexture;
    private TextureRegion bowRegion;
    private Texture warAxeTexture;
    private TextureRegion warAxeRegion;
    private TextureRegion dualBladesRegion;
    private AnimatedGif portalAnimation;
    private final Set<String> autoQueuedTextures = new HashSet<>();
    private final Map<String, TextureRegion[]> stripCache = new HashMap<>();
    private final Map<String, TextureRegion> singleRegionCache = new HashMap<>();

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
        loadTrueTypeFont(virtualKey, ttfPath, size, borderWidth, shadowOffset, false);
    }

    public void loadTrueTypeFont(String virtualKey, String ttfPath, int size, float borderWidth, int shadowOffset, boolean pixelCrisp) {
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
        Texture.TextureFilter filter = pixelCrisp ? Texture.TextureFilter.Nearest : Texture.TextureFilter.Linear;
        param.fontParameters.minFilter = filter;
        param.fontParameters.magFilter = filter;
        manager.load(virtualKey, BitmapFont.class, param);
    }

    private <T> void loadIfExists(String filePath, Class<T> type) {
        if (filePath == null) return;
        if (Gdx.files != null && !Gdx.files.internal(filePath).exists()) return;
        if (!manager.isLoaded(filePath, type)) {
            manager.load(filePath, type);
        }
    }

    private void queueDiscoveredTexture(String path) {
        if (path == null || TEX_STONE_TILES.equals(path)) return;
        if (autoQueuedTextures.contains(path)) return;
        if (Gdx.files != null && !Gdx.files.internal(path).exists()) return;
        if (!manager.isLoaded(path, Texture.class)) {
            manager.load(path, Texture.class);
        }
        autoQueuedTextures.add(path);
    }

    /**
     * Enqueues all core music tracks, SFX, discovered PNG textures, and gothic Fraktur fonts.
     */
    public void queueCoreAssets() {
        loadIfExists(MUSIC_STARTUP, Music.class);
        loadIfExists(MUSIC_PHASE1, Music.class);
        loadIfExists(MUSIC_PHASE2, Music.class);
        loadIfExists(MUSIC_PHASE3, Music.class);

        loadIfExists(SFX_WALL_JUMP, Sound.class);
        loadIfExists(SFX_PLAYER_WALK, Sound.class);
        loadIfExists(SFX_PLAYER_BOW_SHOOT, Sound.class);
        loadIfExists(SFX_ENEMY_SHOOT, Sound.class);
        loadIfExists(SFX_DAGGER_HIT_1, Sound.class);
        loadIfExists(SFX_DAGGER_HIT_2, Sound.class);
        loadIfExists(SFX_DAGGER_DOUBLE_HIT, Sound.class);
        loadIfExists(SFX_NORMAL_PARRY, Sound.class);
        loadIfExists(SFX_PERFECT_PARRY, Sound.class);
        loadIfExists(SFX_EXPLOSION, Sound.class);
        loadIfExists(SFX_HEAL_PICKUP, Sound.class);
        loadIfExists(SFX_CRATE_BREAK, Sound.class);
        loadIfExists(SFX_AXE_CLEAVE, Sound.class);
        loadIfExists(SFX_PLAYER_HURT, Sound.class);
        loadIfExists(SFX_ENEMY_HIT, Sound.class);
        loadIfExists(SFX_SHIP_HORN, Sound.class);
        loadIfExists(SFX_JUMP_PAD, Sound.class);
        loadIfExists(SFX_UI_SELECT, Sound.class);

        loadIfExists(TEX_STONE_TILES, Texture.class);

        // Explicit M1 core PNGs + automatic discovery of all PNGs in textures/ via assets.txt
        String[] explicitPngs = {
            TEX_DUAL_BLADES,
            TEX_PLAYER_IDLE, TEX_PLAYER_RUN, TEX_PLAYER_JUMP,
            TEX_PLAYER_DASH, TEX_PLAYER_ROLL, TEX_PLAYER_WALL,
            TEX_TRAINING_DUMMY, TEX_PEDESTAL_PLINTH, TEX_HEALTH_ORB, TEX_WALL_TORCH,
            TEX_PROJ_ARROW, TEX_PROJ_BULLET, TEX_PROJ_MAGIC, TEX_PROJ_SHOCKWAVE,
            TEX_TEMPLE_FLOOR, TEX_TEMPLE_WALL, TEX_TEMPLE_PLATFORM, TEX_TEMPLE_BG,
            TEX_TEMPLE_PILLAR, TEX_TEMPLE_LANTERN, TEX_TEMPLE_SIGNPOST, TEX_INCENSE_SMOKE,
            TEX_SHIP_FLOOR, TEX_SHIP_WALL, TEX_SHIP_CATWALK, TEX_SHIP_LIFT, TEX_SHIP_SKY_BG,
            TEX_SHIP_HULL_RIB, TEX_SHIP_REACTOR, TEX_SHIP_LAMP, TEX_SHIP_BEACON, TEX_SHIP_SMOKE,
            TEX_PLAGUE_COBBLE, TEX_PLAGUE_WALL, TEX_PLAGUE_BALCONY, TEX_PLAGUE_SKY_BG,
            TEX_PLAGUE_HOUSE, TEX_PLAGUE_LAMP, TEX_MIASMA_WISP, TEX_PLAGUE_SIGIL,
            TEX_HEART_FLOOR, TEX_HEART_WALL, TEX_HEART_RIB_PLAT, TEX_HEART_CAVERN_BG,
            TEX_HEART_TENDRIL, TEX_HEART_VEIN, TEX_HEART_PUSTULE_DEC, TEX_HEART_TETHER
        };
        for (String p : explicitPngs) {
            queueDiscoveredTexture(p);
        }
        String[] weaponPrefixes = { TEX_PLAYER_DUAL_PREFIX, TEX_PLAYER_AXE_PREFIX, TEX_PLAYER_BOW_PREFIX };
        for (String prefix : weaponPrefixes) {
            for (String stateFile : PLAYER_STATE_FILES) {
                queueDiscoveredTexture(prefix + stateFile);
            }
        }
        if (Gdx.files != null) {
            FileHandle listFile = Gdx.files.internal("assets.txt");
            if (listFile.exists()) {
                String[] lines = listFile.readString("UTF-8").split("\\r?\\n");
                for (String raw : lines) {
                    String rel = raw.trim();
                    if (rel.startsWith(TEXTURE_PATH) && rel.endsWith(".png")) {
                        queueDiscoveredTexture(rel);
                    }
                }
            }
        }

        // Main title keeps Gothic Fraktur; all other fonts use Pixelta.ttf
        loadTrueTypeFont(FONT_TITLE, FONT_CLASSIC_PATH, 64, 2.0f, 3, false);
        loadTrueTypeFont(FONT_HEADER, FONT_PIXELTA_PATH, 40, 1.5f, 2, true);
        loadTrueTypeFont(FONT_MENU, FONT_PIXELTA_PATH, 28, 1.2f, 1, true);
        loadTrueTypeFont(FONT_BODY, FONT_PIXELTA_PATH, 20, 1.0f, 1, true);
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

        for (String texPath : autoQueuedTextures) {
            if (manager.isLoaded(texPath, Texture.class)) {
                Texture tex = manager.get(texPath, Texture.class);
                tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
                if (texPath.startsWith("textures/tiles/")) {
                    tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.Repeat);
                } else if (texPath.startsWith("textures/backgrounds/")) {
                    tex.setWrap(Texture.TextureWrap.Repeat, Texture.TextureWrap.ClampToEdge);
                }
            }
        }

        if (manager.isLoaded(TEX_DUAL_BLADES, Texture.class)) {
            dualBladesRegion = new TextureRegion(manager.get(TEX_DUAL_BLADES, Texture.class));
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

        patchMissingPixeltaGlyphs(getHeaderFont());
        patchMissingPixeltaGlyphs(getMenuFont());
        patchMissingPixeltaGlyphs(getBodyFont());
    }

    /**
     * Pixelta.ttf omits apostrophe, double-quote, em-dash, and pipe. Clone clean
     * native glyphs from the same font atlas so contractions and dashes never drop.
     */
    private static void patchMissingPixeltaGlyphs(BitmapFont font) {
        if (font == null) return;
        BitmapFont.BitmapFontData data = font.getData();
        BitmapFont.Glyph capA = data.getGlyph('A');
        BitmapFont.Glyph comma = data.getGlyph(',');
        BitmapFont.Glyph hyphen = data.getGlyph('-');
        BitmapFont.Glyph colon = data.getGlyph(':');

        if (data.getGlyph('\'') == null && comma != null) {
            BitmapFont.Glyph apos = cloneGlyph(comma, '\'');
            if (capA != null) {
                apos.yoffset = (capA.yoffset + capA.height) - apos.height;
            }
            data.setGlyph('\'', apos);
        }
        BitmapFont.Glyph apos = data.getGlyph('\'');
        if (data.getGlyph('"') == null && apos != null) {
            BitmapFont.Glyph quote = cloneGlyph(apos, '"');
            data.setGlyph('"', quote);
        }
        if (data.getGlyph('\u2014') == null && hyphen != null) {
            data.setGlyph('\u2014', cloneGlyph(hyphen, '\u2014'));
        }
        if (data.getGlyph('|') == null && colon != null) {
            data.setGlyph('|', cloneGlyph(colon, '|'));
        }
    }

    private static BitmapFont.Glyph cloneGlyph(BitmapFont.Glyph src, int targetId) {
        BitmapFont.Glyph g = new BitmapFont.Glyph();
        g.id = targetId;
        g.srcX = src.srcX;
        g.srcY = src.srcY;
        g.width = src.width;
        g.height = src.height;
        g.u = src.u;
        g.v = src.v;
        g.u2 = src.u2;
        g.v2 = src.v2;
        g.xoffset = src.xoffset;
        g.yoffset = src.yoffset;
        g.xadvance = src.xadvance;
        g.fixedWidth = src.fixedWidth;
        g.page = src.page;
        return g;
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

    public TextureRegion getSingleRegion(String texturePath) {
        if (texturePath == null) return null;
        TextureRegion cached = singleRegionCache.get(texturePath);
        if (cached != null) return cached;
        if (!manager.isLoaded(texturePath, Texture.class)) return null;
        Texture tex = manager.get(texturePath, Texture.class);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        cached = new TextureRegion(tex);
        singleRegionCache.put(texturePath, cached);
        return cached;
    }

    public TextureRegion[] getStripFrames(String texturePath, int frameCount) {
        if (texturePath == null || frameCount <= 0) return null;
        String key = texturePath + "#" + frameCount;
        TextureRegion[] cached = stripCache.get(key);
        if (cached != null) return cached;
        if (!manager.isLoaded(texturePath, Texture.class)) return null;
        Texture tex = manager.get(texturePath, Texture.class);
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        int frameW = Math.max(1, tex.getWidth() / frameCount);
        int frameH = tex.getHeight();
        TextureRegion[] frames = new TextureRegion[frameCount];
        for (int i = 0; i < frameCount; i++) {
            frames[i] = new TextureRegion(tex, i * frameW, 0, frameW, frameH);
        }
        stripCache.put(key, frames);
        return frames;
    }

    public TextureRegion getProjectileRegion(ProjectileType type) {
        if (type == null) return null;
        return switch (type) {
            case ARROW -> getSingleRegion(TEX_PROJ_ARROW);
            case BULLET -> getSingleRegion(TEX_PROJ_BULLET);
            case MAGIC_PARTICLE -> getSingleRegion(TEX_PROJ_MAGIC);
            case SHOCKWAVE -> getSingleRegion(TEX_PROJ_SHOCKWAVE);
        };
    }

    public TextureRegion getWeaponRegion(WeaponType type) {
        if (type == null) return null;
        return switch (type) {
            case BOW -> bowRegion;
            case WAR_AXE -> warAxeRegion;
            case DUAL_BLADES -> dualBladesRegion;
        };
    }

    public String getPlayerWeaponPrefix(WeaponType type) {
        if (type == null) return null;
        return switch (type) {
            case DUAL_BLADES -> TEX_PLAYER_DUAL_PREFIX;
            case WAR_AXE -> TEX_PLAYER_AXE_PREFIX;
            case BOW -> TEX_PLAYER_BOW_PREFIX;
        };
    }

    public boolean hasIntegratedPlayerSprites(WeaponType type) {
        String prefix = getPlayerWeaponPrefix(type);
        return prefix != null && manager.isLoaded(prefix + "idle.png", Texture.class);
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
        dualBladesRegion = null;
        stripCache.clear();
        singleRegionCache.clear();
        autoQueuedTextures.clear();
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
