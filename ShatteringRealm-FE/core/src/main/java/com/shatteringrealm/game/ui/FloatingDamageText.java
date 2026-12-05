package com.shatteringrealm.game.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Manages floating damage numbers and status popups in world coordinates,
 * projected cleanly into the UI viewport for crisp bitmap text rendering.
 */
public class FloatingDamageText {

    private static class Entry {
        float x;
        float y;
        float vy;
        float elapsed;
        float lifetime;
        String text;
        Color color;

        Entry(float x, float y, String text, Color color) {
            this.x = x;
            this.y = y;
            this.vy = 28f;
            this.elapsed = 0f;
            this.lifetime = 0.78f;
            this.text = text;
            this.color = new Color(color);
        }
    }

    private final List<Entry> entries = new ArrayList<>();
    private final Vector3 tmp = new Vector3();
    private final GlyphLayout layout = new GlyphLayout();

    public void spawn(float worldX, float worldY, String text, Color color) {
        entries.add(new Entry(worldX, worldY, text, color));
    }

    public void spawnDamage(float worldX, float worldY, int damage) {
        spawn(worldX, worldY, "-" + damage, new Color(1f, 0.88f, 0.25f, 1f));
    }

    public void spawnImmune(float worldX, float worldY) {
        spawn(worldX, worldY, "SHIELDED!", Color.CYAN);
    }

    public void update(float dt) {
        Iterator<Entry> it = entries.iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            e.elapsed += dt;
            e.y += e.vy * dt;
            e.vy *= 0.96f;
            if (e.elapsed >= e.lifetime) {
                it.remove();
            }
        }
    }

    public void render(SpriteBatch batch, BitmapFont font, Viewport worldViewport, Viewport uiViewport) {
        render(batch, font, worldViewport, uiViewport, 1.0f);
    }

    public void render(SpriteBatch batch, BitmapFont font, Viewport worldViewport, Viewport uiViewport, float scale) {
        if (batch == null || font == null || entries.isEmpty()) return;

        float prevScaleX = font.getData().scaleX;
        float prevScaleY = font.getData().scaleY;
        Color prevColor = new Color(font.getColor());

        font.getData().setScale(scale);

        for (Entry e : entries) {
            tmp.set(e.x, e.y, 0f);
            worldViewport.project(tmp);
            // Map from screen-space viewport rectangle into UI viewport coordinates
            float normX = (tmp.x - worldViewport.getScreenX()) / Math.max(1f, worldViewport.getScreenWidth());
            float normY = (tmp.y - worldViewport.getScreenY()) / Math.max(1f, worldViewport.getScreenHeight());
            float uiX = normX * uiViewport.getWorldWidth();
            float uiY = normY * uiViewport.getWorldHeight();

            float alpha = Math.max(0f, 1f - (e.elapsed / e.lifetime));
            layout.setText(font, e.text);

            // Subtle dark shadow for readability
            font.setColor(0f, 0f, 0f, alpha * 0.85f);
            font.draw(batch, e.text, uiX - layout.width / 2f + 1.5f, uiY - 1.5f);

            font.setColor(e.color.r, e.color.g, e.color.b, alpha);
            font.draw(batch, e.text, uiX - layout.width / 2f, uiY);
        }

        font.getData().setScale(prevScaleX, prevScaleY);
        font.setColor(prevColor);
    }

    public void clear() {
        entries.clear();
    }
}
