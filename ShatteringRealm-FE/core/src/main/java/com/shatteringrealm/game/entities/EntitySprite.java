package com.shatteringrealm.game.entities;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shatteringrealm.game.managers.AssetsManager;

// optional sprite reference resolved lazily from AssetsManager
public class EntitySprite {
    private static final EntitySprite NONE = new EntitySprite(null, null);

    private final String spriteKey;
    private TextureRegion region;

    private EntitySprite(String spriteKey, TextureRegion region) {
        this.spriteKey = spriteKey;
        this.region = region;
    }

    public static EntitySprite none() {
        return NONE;
    }

    public static EntitySprite of(TextureRegion region) {
        if (region == null) return NONE;
        return new EntitySprite(null, region);
    }

    public static EntitySprite ofKey(String spriteKey) {
        if (spriteKey == null || spriteKey.isEmpty()) return NONE;
        return new EntitySprite(spriteKey, null);
    }

    public TextureRegion resolve() {
        if (region != null) return region;
        if (spriteKey != null && !spriteKey.isEmpty() && Gdx.app != null) {
            AssetsManager assets = AssetsManager.getInstance();
            if (assets.isLoaded(spriteKey, Texture.class)) {
                Texture tex = assets.getTexture(spriteKey);
                if (tex != null) {
                    region = new TextureRegion(tex);
                }
            }
        }
        return region;
    }

    public boolean hasSprite() {
        return resolve() != null;
    }

    public String getSpriteKey() {
        return spriteKey;
    }
}
