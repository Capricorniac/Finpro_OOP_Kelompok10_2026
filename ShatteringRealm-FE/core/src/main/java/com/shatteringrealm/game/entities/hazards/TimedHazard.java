package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;

/**
 * Periodic telegraphed environmental hazard unique to the Land Battleship
 * (Exhaust Steam Vents in the Engine Hold, Laser Grids in the Hangar/Upper Decks).
 */
public class TimedHazard {

    public enum HazardType {
        STEAM_VENT,
        LASER_GRID
    }

    public enum State {
        IDLE,
        TELEGRAPH,
        ACTIVE
    }

    private final float x;
    private final float y;
    private final float width;
    private final float height;
    private final HazardType type;
    private final int damage;

    private final float idleDuration;
    private final float telegraphDuration;
    private final float activeDuration;

    private float timer;
    private State state = State.IDLE;
    private final Rectangle bounds = new Rectangle();

    public TimedHazard(float x, float y, float width, float height,
                       HazardType type, float phaseOffset) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.type = type;
        this.damage = (type == HazardType.STEAM_VENT) ? 18 : 22;
        this.idleDuration = 2.2f;
        this.telegraphDuration = 0.9f;
        this.activeDuration = 1.1f;

        float cycle = idleDuration + telegraphDuration + activeDuration;
        float t = ((phaseOffset % cycle) + cycle) % cycle;
        if (t < idleDuration) {
            state = State.IDLE;
            timer = t;
        } else if (t < idleDuration + telegraphDuration) {
            state = State.TELEGRAPH;
            timer = t - idleDuration;
        } else {
            state = State.ACTIVE;
            timer = t - idleDuration - telegraphDuration;
        }
    }

    public void update(float dt) {
        timer += dt;
        switch (state) {
            case IDLE -> {
                if (timer >= idleDuration) {
                    timer -= idleDuration;
                    state = State.TELEGRAPH;
                }
            }
            case TELEGRAPH -> {
                if (timer >= telegraphDuration) {
                    timer -= telegraphDuration;
                    state = State.ACTIVE;
                }
            }
            case ACTIVE -> {
                if (timer >= activeDuration) {
                    timer -= activeDuration;
                    state = State.IDLE;
                }
            }
        }
    }

    public boolean isActiveHazard() {
        return state == State.ACTIVE;
    }

    public int getDamage() {
        return damage;
    }

    public Rectangle getBounds() {
        bounds.set(x, y, width, height);
        return bounds;
    }

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null) return;

        if (type == HazardType.STEAM_VENT) {
            // Base vent grate
            sr.setColor(0.28f, 0.30f, 0.36f, 1f);
            sr.rect(x, y, width, 6f);
            sr.setColor(0.16f, 0.18f, 0.22f, 1f);
            sr.rect(x + 2f, y + 1f, Math.max(2f, width - 4f), 3f);

            if (state == State.TELEGRAPH) {
                boolean pulse = ((int) (timer * 14f)) % 2 == 0;
                sr.setColor(pulse ? Color.ORANGE : new Color(0.8f, 0.4f, 0.1f, 1f));
                sr.rect(x + 3f, y + 6f, Math.max(2f, width - 6f), 4f);
            } else if (state == State.ACTIVE) {
                float wobble = (float) Math.sin(timer * 32f) * 2f;
                sr.setColor(new Color(0.86f, 0.92f, 0.98f, 1f));
                sr.rect(x + 1f + wobble * 0.4f, y + 6f, Math.max(4f, width - 2f), height - 6f);
                sr.setColor(Color.WHITE);
                sr.rect(x + 4f - wobble * 0.3f, y + 6f, Math.max(2f, width - 8f), height - 10f);
            }
        } else {
            // Laser emitter caps at top and bottom (or left/right)
            sr.setColor(0.32f, 0.26f, 0.34f, 1f);
            if (height >= width) {
                sr.rect(x - 2f, y, width + 4f, 5f);
                sr.rect(x - 2f, y + height - 5f, width + 4f, 5f);
            } else {
                sr.rect(x, y - 2f, 5f, height + 4f);
                sr.rect(x + width - 5f, y - 2f, 5f, height + 4f);
            }

            if (state == State.TELEGRAPH) {
                boolean pulse = ((int) (timer * 16f)) % 2 == 0;
                sr.setColor(pulse ? Color.YELLOW : Color.RED);
                if (height >= width) {
                    sr.rect(x + width / 2f - 1f, y + 5f, 2f, Math.max(2f, height - 10f));
                } else {
                    sr.rect(x + 5f, y + height / 2f - 1f, Math.max(2f, width - 10f), 2f);
                }
            } else if (state == State.ACTIVE) {
                sr.setColor(Color.RED);
                sr.rect(x, y, width, height);
                sr.setColor(Color.WHITE);
                if (height >= width) {
                    sr.rect(x + width * 0.25f, y, Math.max(1.5f, width * 0.5f), height);
                } else {
                    sr.rect(x, y + height * 0.25f, width, Math.max(1.5f, height * 0.5f));
                }
            }
        }
    }
}
