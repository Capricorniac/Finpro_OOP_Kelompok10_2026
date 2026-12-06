package com.shatteringrealm.game.entities.projectiles;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.GameObject;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.patterns.projectile.HomingMovementStrategy;
import com.shatteringrealm.game.patterns.projectile.ProjectileMovementStrategy;
import com.shatteringrealm.game.world.GameWorld;

import java.util.HashSet;
import java.util.Set;

// unified projectile
public class Projectile extends GameObject {

    private static final float DEFAULT_STICK_DURATION = 1.2f;
    private static final int DEFAULT_MAX_BOUNCES = 3;

    // identity & owner
    private ProjectileType type;
    private boolean fromPlayer;
    private GameObject owner;
    private String spriteKey;

    // flight & physics
    private float angle;        // degrees (0 = right, 90 = up)
    private float gravity;      // downward pull
    private float acceleration; // speed change along angle

    // combat & interaction
    private int damage;
    private int pierceCount;    // 0 = single hit, >0 = extra hits, -1 = infinite
    private boolean parryable;
    private boolean destructible;
    private boolean reflected;
    private ProjectileEffect effect;
    private WallBehavior wallBehavior;

    // lifecycle & terrain
    private float lifetime;
    private float elapsed;
    private boolean stuck;
    private float stuckTimer;
    private float stickDuration = DEFAULT_STICK_DURATION;
    private int bouncesRemaining = DEFAULT_MAX_BOUNCES;

    // movement strategy
    private ProjectileMovementStrategy movementStrategy;

    // collision helpers
    private final Rectangle hitboxRect = new Rectangle();
    private final Set<GameObject> hitTargets = new HashSet<>();

    // constructors

    // pool blank constructor
    public Projectile() {
        super(0f, 0f, 8f, 8f, 1);
        this.active = false;
        this.type = ProjectileType.BULLET;
        this.effect = ProjectileEffect.NONE;
        this.wallBehavior = WallBehavior.DESTROY;
        this.color = Color.WHITE;
    }

    // preset constructor
    public Projectile(float x, float y, ProjectileType type, boolean fromPlayer) {
        this(x, y, 0f, type, fromPlayer);
    }

    // angled preset constructor
    public Projectile(float x, float y, float angleDeg, ProjectileType type, boolean fromPlayer) {
        super(x, y,
            type != null ? type.getWidth() : 8f,
            type != null ? type.getHeight() : 8f,
            type != null ? type.getHp() : 1);
        initFromType(x, y, angleDeg, type, fromPlayer, null, null);
    }

    // custom size & damage constructor
    public Projectile(float x, float y, float width, float height,
                      float speed, float angleDeg, int damage,
                      ProjectileType type, boolean fromPlayer) {
        super(x, y, width, height, type != null ? type.getHp() : 1);
        ProjectileType preset = (type != null) ? type : ProjectileType.BULLET;
        init(
            x, y, width, height,
            speed, angleDeg,
            preset.getGravity(), preset.getAcceleration(),
            damage, preset.getPierceCount(),
            preset.isParryable(), preset.getHp(),
            preset.getLifetime(), preset.getWallBehavior(),
            preset.getEffect(), preset,
            fromPlayer, null, null
        );
    }

    // combat & physics constructor
    public Projectile(float x, float y, float width, float height,
                      float speed, float angleDeg, float gravity, float acceleration,
                      int damage, int pierceCount, boolean parryable,
                      ProjectileEffect effect, ProjectileType type, boolean fromPlayer) {
        super(x, y, width, height, type != null ? type.getHp() : 1);
        ProjectileType preset = (type != null) ? type : ProjectileType.BULLET;
        init(
            x, y, width, height,
            speed, angleDeg, gravity, acceleration,
            damage, pierceCount, parryable, preset.getHp(),
            preset.getLifetime(), preset.getWallBehavior(),
            effect != null ? effect : preset.getEffect(), preset,
            fromPlayer, null, null
        );
    }

    // master constructor
    public Projectile(float x, float y, float width, float height,
                      float speed, float angleDeg, float gravity, float acceleration,
                      int damage, int pierceCount, boolean parryable, int hp,
                      float lifetime, WallBehavior wallBehavior, ProjectileEffect effect,
                      ProjectileType type, boolean fromPlayer, GameObject owner,
                      ProjectileMovementStrategy movementStrategy) {
        super(x, y, width, height, hp);
        init(
            x, y, width, height,
            speed, angleDeg, gravity, acceleration,
            damage, pierceCount, parryable, hp,
            lifetime, wallBehavior, effect, type,
            fromPlayer, owner, movementStrategy
        );
    }

    // pool reset

    // init from preset
    public void initFromType(float x, float y, float angleDeg, ProjectileType type,
                             boolean fromPlayer, GameObject owner,
                             ProjectileMovementStrategy movementStrategy) {
        ProjectileType preset = (type != null) ? type : ProjectileType.BULLET;
        init(
            x, y, preset.getWidth(), preset.getHeight(),
            preset.getSpeed(), angleDeg,
            preset.getGravity(), preset.getAcceleration(),
            preset.getDamage(), preset.getPierceCount(),
            preset.isParryable(), preset.getHp(),
            preset.getLifetime(), preset.getWallBehavior(),
            preset.getEffect(), preset,
            fromPlayer, owner, movementStrategy
        );
    }

    // full init
    public void init(float x, float y, float width, float height,
                     float speed, float angleDeg, float gravity, float acceleration,
                     int damage, int pierceCount, boolean parryable, int hp,
                     float lifetime, WallBehavior wallBehavior, ProjectileEffect effect,
                     ProjectileType type, boolean fromPlayer, GameObject owner,
                     ProjectileMovementStrategy movementStrategy) {
        ProjectileType preset = (type != null) ? type : ProjectileType.BULLET;

        this.x = x;
        this.y = y;
        this.width = Math.max(1f, width);
        this.height = Math.max(1f, height);

        this.speed = Math.max(0f, speed);
        this.angle = angleDeg;
        float rad = (float) Math.toRadians(angleDeg);
        this.vx = (float) Math.cos(rad) * this.speed;
        this.vy = (float) Math.sin(rad) * this.speed;
        this.facingRight = this.vx >= 0f;

        this.gravity = gravity;
        this.acceleration = acceleration;
        this.damage = Math.max(0, damage);
        this.pierceCount = pierceCount;
        this.parryable = parryable;

        this.maxHp = Math.max(1, hp);
        this.hp = this.maxHp;

        this.lifetime = Math.max(0.05f, lifetime);
        this.elapsed = 0f;
        this.stuck = false;
        this.stuckTimer = 0f;
        this.stickDuration = DEFAULT_STICK_DURATION;
        this.bouncesRemaining = DEFAULT_MAX_BOUNCES;

        this.wallBehavior = (wallBehavior != null) ? wallBehavior : WallBehavior.DESTROY;
        this.effect = (effect != null) ? effect : ProjectileEffect.NONE;
        this.type = preset;
        this.fromPlayer = fromPlayer;
        this.owner = owner;
        this.movementStrategy = movementStrategy;

        this.color = preset.getColor();
        this.spriteKey = preset.getSpriteKey();
        this.sprite = null;
        this.currentAnimation = null;

        this.hitTargets.clear();
        this.destructible = false;
        this.reflected = false;
        this.stateTime = 0f;
        this.active = true;
    }

    // update & world collision

    @Override
    public void update(float delta) {
        update(delta, null);
    }

    public void update(float delta, GameWorld world) {
        if (!active) return;

        stateTime += delta;
        elapsed += delta;

        if (stuck) {
            stuckTimer += delta;
            if (stuckTimer >= stickDuration) {
                destroy();
            }
            return;
        }

        if (elapsed >= lifetime) {
            destroy();
            return;
        }

        if (movementStrategy != null) {
            movementStrategy.move(this, delta);
        } else {
            // fallback movement
            if (acceleration != 0f) {
                speed = Math.max(0f, speed + acceleration * delta);
                float rad = (float) Math.toRadians(angle);
                vx = (float) Math.cos(rad) * speed;
                vy = (float) Math.sin(rad) * speed;
            }
            if (gravity != 0f) {
                vy -= gravity * delta;
                speed = (float) Math.hypot(vx, vy);
                if (speed > 0.01f) {
                    angle = (float) Math.toDegrees(Math.atan2(vy, vx));
                }
            }
            x += vx * delta;
            y += vy * delta;
        }

        if (Math.abs(vx) > 0.01f) {
            facingRight = vx >= 0f;
        }

        if (world != null) {
            resolveWorldCollision(world);
        }
    }

    private void resolveWorldCollision(GameWorld world) {
        // out of bounds
        if (x + width < -40f || x > world.getWorldWidth() + 40f
            || y < -80f || y > world.getWorldHeight() + 140f) {
            destroy();
            return;
        }

        if (wallBehavior == WallBehavior.PASS_THROUGH) {
            return;
        }

        Rectangle box = getHitbox();
        for (GameWorld.Platform p : world.getPlatforms()) {
            if (p.oneWay) {
                continue;
            }

            boolean overlaps = box.x < p.x + p.width
                && box.x + box.width > p.x
                && box.y < p.y + p.height
                && box.y + box.height > p.y;

            if (!overlaps) continue;

            boolean isTallWall = p.height > 20f;

            switch (wallBehavior) {
                case DESTROY -> {
                    destroy();
                    return;
                }
                case DESTROY_ON_WALL -> {
                    if (isTallWall) {
                        destroy();
                        return;
                    }
                }
                case STICK -> {
                    stuck = true;
                    stuckTimer = 0f;
                    vx = 0f;
                    vy = 0f;
                    speed = 0f;
                    return;
                }
                case BOUNCE -> {
                    if (bouncesRemaining <= 0) {
                        destroy();
                        return;
                    }
                    bouncesRemaining--;
                    // bounce axis
                    float overlapLeft = (box.x + box.width) - p.x;
                    float overlapRight = (p.x + p.width) - box.x;
                    float overlapBottom = (box.y + box.height) - p.y;
                    float overlapTop = (p.y + p.height) - box.y;
                    float minOverlapX = Math.min(overlapLeft, overlapRight);
                    float minOverlapY = Math.min(overlapBottom, overlapTop);

                    if (minOverlapX < minOverlapY) {
                        vx = -vx;
                        x += (overlapLeft < overlapRight) ? -overlapLeft : overlapRight;
                    } else {
                        vy = -vy;
                        y += (overlapBottom < overlapTop) ? -overlapBottom : overlapTop;
                    }
                    speed = (float) Math.hypot(vx, vy);
                    angle = (float) Math.toDegrees(Math.atan2(vy, vx));
                    return;
                }
                case PASS_THROUGH -> {
                    return;
                }
            }
        }
    }

    // combat & pierce

    // damage hitbox
    public Rectangle getHitbox() {
        hitboxRect.set(x, y, width, height);
        return hitboxRect;
    }

    // hit & pierce check
    public boolean onHitTarget(GameObject target) {
        if (!active || stuck || target == null || target == owner) return false;
        if (!hitTargets.add(target)) return false; // already pierced

        if (pierceCount == 0) {
            destroy();
        } else if (pierceCount > 0) {
            pierceCount--;
        }
        // infinite pierce when negative
        return true;
    }

    public boolean canBeParried() {
        return active && !stuck && parryable;
    }

    // parry reflection
    public boolean parry(GameObject parrier, float speedMultiplier) {
        if (!canBeParried()) return false;

        if (!this.reflected) {
            this.damage *= 2;
        }
        this.reflected = true;
        this.fromPlayer = !this.fromPlayer;
        this.owner = parrier;
        this.vx = -this.vx * speedMultiplier;
        this.vy = -this.vy * speedMultiplier;
        this.speed = (float) Math.hypot(this.vx, this.vy);
        this.angle = (float) Math.toDegrees(Math.atan2(this.vy, this.vx));
        this.facingRight = this.vx >= 0f;
        this.elapsed = 0f;
        this.hitTargets.clear();
        return true;
    }

    // perfect parry: reflects projectile back at its sender for 2x damage
    public boolean perfectParry(GameObject parrier, float speedMultiplier) {
        if (!canBeParried()) return false;
        return reflectAtSender(parrier, speedMultiplier, Color.GOLD);
    }

    // force deflect any active projectile (ignores parryable)
    public boolean forceDeflect(GameObject deflector, float speedMultiplier) {
        if (!active || stuck) return false;
        return reflectAtSender(deflector, speedMultiplier, Color.ORANGE);
    }

    // shared reflection helper toward original sender
    private boolean reflectAtSender(GameObject reflector, float speedMultiplier, Color reflectColor) {
        GameObject originalSender = this.owner;
        if (!this.reflected) {
            this.damage *= 2;
        }
        this.reflected = true;
        this.fromPlayer = !this.fromPlayer;
        this.owner = reflector;
        this.elapsed = 0f;
        this.hitTargets.clear();
        this.gravity = 0f;
        this.acceleration = 0f;
        this.wallBehavior = WallBehavior.PASS_THROUGH;
        this.color = reflectColor;

        float reflectedSpeed = Math.max(280f, this.speed * speedMultiplier);
        if (originalSender != null && originalSender.isActive()) {
            float dx = originalSender.getCenterX() - getCenterX();
            float dy = originalSender.getCenterY() - getCenterY();
            double rad = Math.atan2(dy, dx);
            this.vx = (float) Math.cos(rad) * reflectedSpeed;
            this.vy = (float) Math.sin(rad) * reflectedSpeed;
            this.movementStrategy = new HomingMovementStrategy(originalSender, 540f, 4.0f, reflectedSpeed);
        } else {
            this.movementStrategy = null;
            this.vx = -this.vx * speedMultiplier;
            this.vy = -this.vy * speedMultiplier;
        }

        this.speed = (float) Math.hypot(this.vx, this.vy);
        this.angle = (float) Math.toDegrees(Math.atan2(this.vy, this.vx));
        this.facingRight = this.vx >= 0f;
        return true;
    }

    // render

    @Override
    public void render(SpriteBatch batch) {
        if (!active || batch == null) return;

        TextureRegion frame = getCurrentFrame();
        if (frame == null) {
            frame = AssetsManager.getInstance().getProjectileRegion(type);
        }
        if (frame == null) return;

        float drawW = width;
        float drawH = height;
        if (type == ProjectileType.BULLET || type == ProjectileType.MAGIC_PARTICLE) {
            drawW = Math.max(width, 8f);
            drawH = Math.max(height, 8f);
        }

        Color tint = Color.WHITE;
        if (reflected) {
            tint = Color.GOLD;
        } else if (type == ProjectileType.SHOCKWAVE && color != null && !color.equals(type.getColor())) {
            tint = color;
        } else if (type == ProjectileType.MAGIC_PARTICLE && color != null && !color.equals(type.getColor())) {
            tint = color;
        }

        batch.setColor(tint);
        batch.draw(
            frame,
            x + (width - drawW) * 0.5f, y + (height - drawH) * 0.5f,
            drawW / 2f, drawH / 2f,
            drawW, drawH,
            1f, 1f,
            angle
        );
        batch.setColor(Color.WHITE);
    }

    @Override
    public void renderDebug(ShapeRenderer sr) {
        if (!active || sr == null) return;
        if (getCurrentFrame() != null || AssetsManager.getInstance().getProjectileRegion(type) != null) {
            return;
        }

        Color drawColor = (color != null) ? color : Color.WHITE;
        float cx = getCenterX();
        float cy = getCenterY();

        switch (type) {
            case ARROW -> {
                float rad = (float) Math.toRadians(angle);
                float halfLen = width / 2f;
                float dx = (float) Math.cos(rad) * halfLen;
                float dy = (float) Math.sin(rad) * halfLen;
                float px = -(float) Math.sin(rad) * (height * 0.6f);
                float py = (float) Math.cos(rad) * (height * 0.6f);

                // arrow shaft
                sr.setColor(drawColor);
                sr.rectLine(cx - dx, cy - dy, cx + dx * 0.7f, cy + dy * 0.7f, 1.5f);
                // arrowhead
                sr.setColor(Color.WHITE);
                sr.triangle(
                    cx + dx * 1.15f, cy + dy * 1.15f,
                    cx + dx * 0.4f + px, cy + dy * 0.4f + py,
                    cx + dx * 0.4f - px, cy + dy * 0.4f - py
                );
            }
            case BULLET -> {
                sr.setColor(drawColor);
                sr.circle(cx, cy, Math.max(width, height) * 0.5f, 10);
                sr.setColor(Color.WHITE);
                sr.circle(cx, cy, Math.max(width, height) * 0.25f, 8);
            }
            case MAGIC_PARTICLE -> {
                float pulse = 1f + 0.2f * (float) Math.sin(stateTime * 12f);
                float rx = (width * 0.55f) * pulse;
                float ry = (height * 0.55f) * pulse;
                sr.setColor(drawColor);
                sr.triangle(cx, cy + ry, cx + rx, cy, cx, cy - ry);
                sr.triangle(cx, cy + ry, cx - rx, cy, cx, cy - ry);
                sr.setColor(Color.WHITE);
                sr.circle(cx, cy, Math.min(rx, ry) * 0.4f, 8);
            }
            case SHOCKWAVE -> {
                // energy wave
                float dir = facingRight ? 1f : -1f;
                sr.setColor(drawColor);
                sr.rect(x, y, width * 0.65f, height);
                sr.setColor(Color.WHITE);
                float leadX = (dir > 0f) ? (x + width * 0.65f) : x;
                sr.rect(leadX, y + 2f, width * 0.35f, Math.max(2f, height - 4f));
            }
        }
    }

    // getters & setters

    public ProjectileType getType() { return type; }
    public void setType(ProjectileType type) { this.type = type; }

    public boolean isFromPlayer() { return fromPlayer; }
    public void setFromPlayer(boolean fromPlayer) { this.fromPlayer = fromPlayer; }

    public GameObject getOwner() { return owner; }
    public void setOwner(GameObject owner) { this.owner = owner; }

    public String getSpriteKey() { return spriteKey; }
    public void setSpriteKey(String spriteKey) { this.spriteKey = spriteKey; }

    public float getSpeed() { return speed; }
    public void setSpeed(float speed) { this.speed = Math.max(0f, speed); }

    public float getAngle() { return angle; }
    public void setAngle(float angle) { this.angle = angle; }

    public float getGravity() { return gravity; }
    public void setGravity(float gravity) { this.gravity = gravity; }

    public float getAcceleration() { return acceleration; }
    public void setAcceleration(float acceleration) { this.acceleration = acceleration; }

    public int getDamage() { return damage; }
    public void setDamage(int damage) { this.damage = Math.max(0, damage); }

    public int getPierceCount() { return pierceCount; }
    public void setPierceCount(int pierceCount) { this.pierceCount = pierceCount; }

    public boolean isParryable() { return parryable; }
    public void setParryable(boolean parryable) { this.parryable = parryable; }
    public boolean isDestructible() { return destructible; }
    public void setDestructible(boolean destructible) { this.destructible = destructible; }
    public boolean isReflected() { return reflected; }

    public ProjectileEffect getEffect() { return effect; }
    public void setEffect(ProjectileEffect effect) { this.effect = (effect != null) ? effect : ProjectileEffect.NONE; }

    public WallBehavior getWallBehavior() { return wallBehavior; }
    public void setWallBehavior(WallBehavior wallBehavior) { this.wallBehavior = (wallBehavior != null) ? wallBehavior : WallBehavior.DESTROY; }

    public float getLifetime() { return lifetime; }
    public void setLifetime(float lifetime) { this.lifetime = Math.max(0.05f, lifetime); }

    public float getElapsed() { return elapsed; }
    public boolean isStuck() { return stuck; }

    public float getStickDuration() { return stickDuration; }
    public void setStickDuration(float stickDuration) { this.stickDuration = Math.max(0f, stickDuration); }

    public int getBouncesRemaining() { return bouncesRemaining; }
    public void setBouncesRemaining(int bouncesRemaining) { this.bouncesRemaining = Math.max(0, bouncesRemaining); }

    public Color getColor() { return color; }
    public void setColor(Color color) { this.color = color; }

    public ProjectileMovementStrategy getMovementStrategy() { return movementStrategy; }
    public void setMovementStrategy(ProjectileMovementStrategy movementStrategy) { this.movementStrategy = movementStrategy; }
}
