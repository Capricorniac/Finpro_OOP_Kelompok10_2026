package com.shatteringrealm.game.entities.hazards;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.EntitySprite;

// reusable periodic telegraphed environmental hazard
public class TimedHazard {

    public enum HazardType {
        JET_EMITTER,
        BEAM_BARRIER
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
    private final TimedHazardSpec spec;
    private final HazardType type;
    private EntitySprite entitySprite;
    private final int damage;

    private final float idleDuration;
    private final float telegraphDuration;
    private final float activeDuration;

    private float timer;
    private State state = State.IDLE;
    private final Rectangle bounds = new Rectangle();

    public TimedHazard(float x, float y, float width, float height,
                       HazardType type, float phaseOffset) {
        this(x, y, width, height, type, EntitySprite.none(), phaseOffset);
    }

    public TimedHazard(float x, float y, float width, float height,
                       HazardType type, EntitySprite sprite, float phaseOffset) {
        this(
            (type == HazardType.BEAM_BARRIER ? TimedHazardSpec.beamBarrier(sprite) : TimedHazardSpec.jetEmitter(sprite))
                .withSize(width, height),
            x, y, phaseOffset
        );
    }

    public TimedHazard(TimedHazardSpec spec, float x, float y, float phaseOffset) {
        TimedHazardSpec s = (spec != null) ? spec : TimedHazardSpec.jetEmitter(EntitySprite.none());
        this.spec = s;
        this.x = x;
        this.y = y;
        this.width = s.getWidth();
        this.height = s.getHeight();
        this.type = s.getType();
        this.entitySprite = s.getSprite();
        this.damage = s.getDamage();
        this.idleDuration = s.getIdleDuration();
        this.telegraphDuration = s.getTelegraphDuration();
        this.activeDuration = s.getActiveDuration();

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

    public boolean hasSprite() {
        return entitySprite != null && entitySprite.hasSprite();
    }

    public EntitySprite getEntitySprite() {
        return entitySprite;
    }

    public void setSpriteIfNone(EntitySprite sprite) {
        if ((entitySprite == null || !entitySprite.hasSprite() && entitySprite.getSpriteKey() == null)
            && sprite != null) {
            this.entitySprite = sprite;
        }
    }

    public HazardType getType() {
        return type;
    }

    public TimedHazardSpec getSpec() {
        return spec;
    }

    public void renderSprite(SpriteBatch batch) {
        if (batch == null) return;
        if (entitySprite.getFrameCount() >= 4) {
            TextureRegion region;
            if (state == State.IDLE) {
                region = entitySprite.resolveFrame(0);
                batch.setColor(Color.WHITE);
            } else if (state == State.TELEGRAPH) {
                region = entitySprite.resolveFrame(1);
                float pulse = 0.88f + 0.12f * (float) Math.sin(timer * 18f);
                batch.setColor(1f, pulse, pulse, 1f);
            } else {
                int flameIdx = (((int) (timer * 12f)) % 2 == 0) ? 2 : 3;
                region = entitySprite.resolveFrame(flameIdx);
                batch.setColor(Color.WHITE);
            }
            if (region != null) {
                batch.draw(region, x, y, width, height);
                batch.setColor(Color.WHITE);
                return;
            }
        }

        TextureRegion region = entitySprite.resolve();
        if (region == null) return;

        if (state == State.IDLE) {
            batch.setColor(0.55f, 0.55f, 0.55f, 0.65f);
        } else if (state == State.TELEGRAPH) {
            batch.setColor(spec.getAccentColor());
        } else {
            batch.setColor(Color.WHITE);
        }
        batch.draw(region, x, y, width, height);
        batch.setColor(Color.WHITE);
    }

    public void renderDebug(ShapeRenderer sr) {
        if (sr == null || hasSprite()) return;

        if (type == HazardType.JET_EMITTER) {
            // base emitter grate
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
            // barrier emitter caps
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
