package com.shatteringrealm.game.entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shatteringrealm.game.managers.AssetsManager;
import java.util.HashMap;
import java.util.Map;

// optional single or animated strip sprite reference resolved lazily from AssetsManager
public class EntitySprite {
    private static final EntitySprite NONE = new EntitySprite(null, null, 1);

    private final String spriteKey;
    private final int frameCount;
    private TextureRegion region;
    private TextureRegion[] stripFrames;
    private Map<String, TextureRegion[]> variantCache;

    private EntitySprite(String spriteKey, TextureRegion region, int frameCount) {
        this.spriteKey = spriteKey;
        this.region = region;
        this.frameCount = Math.max(1, frameCount);
    }

    public static EntitySprite none() {
        return NONE;
    }

    public static EntitySprite of(TextureRegion region) {
        if (region == null) return NONE;
        return new EntitySprite(null, region, 1);
    }

    public static EntitySprite ofKey(String spriteKey) {
        return ofStrip(spriteKey, 1);
    }

    public static EntitySprite ofStrip(String spriteKey, int frameCount) {
        if (spriteKey == null || spriteKey.isEmpty()) return NONE;
        return new EntitySprite(spriteKey, null, frameCount);
    }

    public TextureRegion resolve() {
        TextureRegion[] frames = resolveStrip();
        return (frames != null && frames.length > 0) ? frames[0] : region;
    }

    public TextureRegion[] resolveStrip() {
        if (stripFrames != null) return stripFrames;
        if (region != null) {
            stripFrames = new TextureRegion[] { region };
            return stripFrames;
        }
        if (spriteKey != null && !spriteKey.isEmpty() && Gdx.app != null) {
            AssetsManager assets = AssetsManager.getInstance();
            if (assets.isLoaded(spriteKey, Texture.class)) {
                if (frameCount > 1) {
                    TextureRegion[] frames = assets.getStripFrames(spriteKey, frameCount);
                    if (frames != null && frames.length > 0) {
                        stripFrames = frames;
                        region = frames[0];
                        return stripFrames;
                    }
                } else {
                    TextureRegion single = assets.getSingleRegion(spriteKey);
                    if (single != null) {
                        region = single;
                        stripFrames = new TextureRegion[] { single };
                        return stripFrames;
                    }
                }
            }
        }
        return null;
    }

    public TextureRegion resolveFrame(int index) {
        TextureRegion[] frames = resolveStrip();
        if (frames == null || frames.length == 0) return null;
        int clamped = Math.max(0, Math.min(index, frames.length - 1));
        return frames[clamped];
    }

    public TextureRegion resolveAnimated(float stateTime, float fps) {
        TextureRegion[] frames = resolveStrip();
        if (frames == null || frames.length == 0) return null;
        if (frames.length == 1) return frames[0];
        int idx = Math.floorMod((int) Math.floor(Math.max(0f, stateTime) * fps), frames.length);
        return frames[idx];
    }

    public TextureRegion resolveVariant(String suffix, int variantFrames, int frameIndex) {
        TextureRegion[] frames = resolveVariantStrip(suffix, variantFrames);
        if (frames == null || frames.length == 0) return null;
        int clamped = Math.max(0, Math.min(frameIndex, frames.length - 1));
        return frames[clamped];
    }

    public TextureRegion resolveVariantAnimated(String suffix, int variantFrames, float stateTime, float fps) {
        TextureRegion[] frames = resolveVariantStrip(suffix, variantFrames);
        if (frames == null || frames.length == 0) return null;
        if (frames.length == 1) return frames[0];
        int idx = Math.floorMod((int) Math.floor(Math.max(0f, stateTime) * fps), frames.length);
        return frames[idx];
    }

    private TextureRegion[] resolveVariantStrip(String suffix, int variantFrames) {
        if (spriteKey == null || suffix == null || suffix.isEmpty() || Gdx.app == null) return null;
        String cacheKey = suffix + "#" + Math.max(1, variantFrames);
        if (variantCache != null && variantCache.containsKey(cacheKey)) {
            return variantCache.get(cacheKey);
        }
        int dot = spriteKey.lastIndexOf('.');
        String variantPath = (dot > 0)
            ? spriteKey.substring(0, dot) + suffix + spriteKey.substring(dot)
            : spriteKey + suffix;
        TextureRegion[] loaded = null;
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(variantPath, Texture.class)) {
            loaded = (variantFrames > 1)
                ? assets.getStripFrames(variantPath, variantFrames)
                : new TextureRegion[] { assets.getSingleRegion(variantPath) };
        }
        if (variantCache == null) {
            variantCache = new HashMap<>();
        }
        variantCache.put(cacheKey, loaded);
        return loaded;
    }

    public boolean hasSprite() {
        return resolve() != null;
    }

    public String getSpriteKey() {
        return spriteKey;
    }

    public int getFrameCount() {
        return frameCount;
    }
}
