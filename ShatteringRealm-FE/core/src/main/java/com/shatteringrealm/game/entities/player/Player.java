package com.shatteringrealm.game.entities.player;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.managers.AudioManager;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.weapons.BowWeapon;
import com.shatteringrealm.game.weapons.DualBladesWeapon;
import com.shatteringrealm.game.weapons.WarAxeWeapon;
import com.shatteringrealm.game.weapons.Weapon;
import com.shatteringrealm.game.world.GameWorld;

// player entity

public class Player {

    // dimensions
    public static final float WIDTH  = 14f;
    public static final float HEIGHT = 28f;
    public static final int DEFAULT_MAX_HP = 150;
    private static final float POST_HIT_IFRAMES = 1.15f;

    // horizontal movement
    private static final float RUN_SPEED       = 160f;   // max horizontal speed
    private static final float ACCELERATION    = 1200f;  // ground accel
    private static final float DECELERATION    = 1600f;  // ground friction
    private static final float AIR_ACCEL       = 800f;   // air control
    private static final float AIR_DECEL       = 400f;

    // jump
    private static final float JUMP_VELOCITY     = 400f;   // initial upward speed
    private static final float GRAVITY           = 900f;   // downward pull
    private static final float MAX_FALL_SPEED    = 500f;
    private static final float FAST_FALL_SPEED   = 600f;
    private static final float JUMP_CUT_MULT     = 0.4f;   // multiplier when releasing jump early
    private static final float COYOTE_TIME       = 0.08f;  // seconds you can still jump after leaving ground
    private static final float JUMP_BUFFER_TIME  = 0.1f;   // seconds a jump press is remembered

    // wall interaction
    private static final float WALL_SLIDE_SPEED  = 60f;
    private static final float WALL_JUMP_X       = 180f;
    private static final float WALL_JUMP_Y       = 260f;
    private static final float WALL_JUMP_LOCK    = 0.12f;  // seconds of forced horizontal movement

    // dash
    private static final float DASH_SPEED    = 350f;
    private static final float DASH_DURATION = 0.15f;
    private static final float DASH_COOLDOWN = 0.6f;

    // roll
    private static final float ROLL_SPEED    = 200f;
    private static final float ROLL_DURATION = 0.35f;
    private static final float ROLL_COOLDOWN = 2.0f;

    // survivability & hurtbox
    private int maxHp = DEFAULT_MAX_HP;
    private int hp = DEFAULT_MAX_HP;
    private float postHitIFrameTimer = 0f;
    private float dashIFrameTimer = 0f;
    private boolean dashGrantsIFrames = true;
    private boolean godMode = false;
    private float bleedTickTimer = 0f;
    private int bleedTicksRemaining = 0;
    private int bleedRemainingDamage = 0;
    private int pendingBleedDamage = 0;
    private final Rectangle hurtboxRect = new Rectangle();
    private final Rectangle boundsRect = new Rectangle();

    // state
    private float x, y;
    private float vx, vy;
    private boolean grounded;
    private boolean facingRight = true;

    // coyote & jump buffer
    private float coyoteTimer;
    private float jumpBufferTimer;

    // wall
    private boolean touchingWallLeft, touchingWallRight;
    private boolean wallSliding;
    private float wallJumpLockTimer;
    private int wallJumpDir; // -1 or 1

    // dash
    private boolean dashing;
    private float dashTimer;
    private float dashCooldownTimer;
    private int dashDir;

    // roll
    private boolean rolling;
    private float rollTimer;
    private float rollCooldownTimer;
    private int rollDir;

    // weapon (null until chosen)
    private Weapon weapon = null;
    private java.util.List<? extends com.shatteringrealm.game.entities.GameObject> combatTargets = null;

    // movement lock
    private float movementLockTimer;

    // one-way platform drop-through & jump pad launch protect
    private GameWorld.Platform standingPlatform;
    private GameWorld.Platform ignoredPlatform;
    private float dropThroughTimer;
    private boolean dropThroughRequested;
    private float launchProtectTimer = 0f;

    // footstep SFX & sprite animation cadence
    private static final float WALK_SFX_INTERVAL = 0.28f;
    private float walkSfxTimer = 0f;
    private float animTimer = 0f;

    public Player(float startX, float startY) {
        this.x = startX;
        this.y = startY;
    }

    // command receivers

    public void setMoveInput(int inputX) {
        this.inputX = inputX;
        if (inputX != 0 && wallJumpLockTimer <= 0 && movementLockTimer <= 0 && !dashing && !rolling) {
            facingRight = inputX > 0;
        }
    }

    public void requestJump() {
        if (movementLockTimer <= 0f) {
            jumpBufferTimer = JUMP_BUFFER_TIME;
        }
    }

    public void setJumpHeld(boolean jumpHeld) {
        this.jumpHeld = jumpHeld;
    }

    public void setFastFall(boolean fastFallPressed) {
        this.fastFallPressed = fastFallPressed;
    }

    public void requestDash() {
        if (dashCooldownTimer <= 0 && movementLockTimer <= 0f && !rolling) {
            dashRequested = true;
        }
    }

    public void requestRoll() {
        if (rollCooldownTimer <= 0 && movementLockTimer <= 0f && grounded && !dashing) {
            rollRequested = true;
        }
    }

    public void requestDropThrough() {
        if (grounded && standingPlatform != null && standingPlatform.oneWay && movementLockTimer <= 0f && !dashing) {
            dropThroughRequested = true;
        }
    }

    public void launchUpward(float velocity) {
        this.vy = velocity;
        this.grounded = false;
        this.standingPlatform = null;
        this.dashing = false;
        this.rolling = false;
        this.coyoteTimer = 0f;
        this.launchProtectTimer = 0.35f;
    }

    public void attack(ProjectileManager projectileManager) {
        if (weapon != null && !rolling && !dashing && !wallSliding) {
            weapon.attack(this, projectileManager);
        }
    }

    public void setAttackHeld(boolean held, ProjectileManager projectileManager) {
        if (weapon != null) {
            weapon.setAttackHeld(held, this, projectileManager);
        }
    }

    public void setCombatTargets(java.util.List<? extends com.shatteringrealm.game.entities.GameObject> targets) {
        this.combatTargets = targets;
        if (weapon != null) {
            weapon.setHomingTargets(targets);
        }
    }

    public void updateWeaponCombat(ProjectileManager projectileManager) {
        if (weapon != null) {
            weapon.onUpdateCombat(this, projectileManager);
        }
    }

    public void lockMovement(float duration) {
        if (duration > movementLockTimer) {
            movementLockTimer = duration;
        }
    }

    public void equipWeapon(Weapon weapon) {
        this.weapon = weapon;
        if (this.weapon != null && combatTargets != null) {
            this.weapon.setHomingTargets(combatTargets);
        }
    }

    public void unequipWeapon() {
        this.weapon = null;
    }

    // raw command state
    private int inputX;
    private boolean jumpHeld;
    private boolean fastFallPressed;
    private boolean dashRequested;
    private boolean rollRequested;

    // update

    public void update(float dt, GameWorld world) {
        dt = Math.min(dt, 1f / 30f);
        animTimer += dt;

        // tick cooldowns
        if (dashCooldownTimer > 0) dashCooldownTimer -= dt;
        if (rollCooldownTimer > 0) rollCooldownTimer -= dt;
        if (jumpBufferTimer > 0)   jumpBufferTimer -= dt;
        if (wallJumpLockTimer > 0) wallJumpLockTimer -= dt;
        if (movementLockTimer > 0) movementLockTimer = Math.max(0f, movementLockTimer - dt);
        if (postHitIFrameTimer > 0) postHitIFrameTimer = Math.max(0f, postHitIFrameTimer - dt);
        if (dashIFrameTimer > 0) dashIFrameTimer = Math.max(0f, dashIFrameTimer - dt);
        if (launchProtectTimer > 0) launchProtectTimer = Math.max(0f, launchProtectTimer - dt);
        if (dropThroughTimer > 0) {
            dropThroughTimer = Math.max(0f, dropThroughTimer - dt);
            if (dropThroughTimer <= 0f) {
                ignoredPlatform = null;
            }
        }
        if (weapon != null)        weapon.update(dt);

        // tick bleed DOT (bypasses i-frames without granting post-hit i-frames)
        if (godMode) {
            bleedTicksRemaining = 0;
            bleedRemainingDamage = 0;
        } else if (bleedTicksRemaining > 0 && hp > 0) {
            bleedTickTimer -= dt;
            if (bleedTickTimer <= 0f) {
                int tickDmg = Math.max(1, (int) Math.ceil((double) bleedRemainingDamage / bleedTicksRemaining));
                tickDmg = Math.min(bleedRemainingDamage, tickDmg);
                hp = Math.max(0, hp - tickDmg);
                bleedRemainingDamage -= tickDmg;
                bleedTicksRemaining--;
                pendingBleedDamage += tickDmg;
                bleedTickTimer += 1.0f;
            }
        }

        // carry player with moving platform
        if (grounded && standingPlatform != null) {
            x += standingPlatform.dx;
            y += standingPlatform.dy;
        }

        // drop-through one-way platform
        if (dropThroughRequested) {
            dropThroughRequested = false;
            if (grounded && standingPlatform != null && standingPlatform.oneWay) {
                ignoredPlatform = standingPlatform;
                dropThroughTimer = 0.24f;
                grounded = false;
                standingPlatform = null;
                rolling = false;
                y -= 2f;
                vy = -45f;
            }
        }

        // dash
        if (dashRequested && !dashing) {
            dashing = true;
            dashTimer = DASH_DURATION;
            dashCooldownTimer = DASH_COOLDOWN;
            dashDir = facingRight ? 1 : -1;
            vy = 0; // freeze vertical
            if (dashGrantsIFrames) {
                float extra = (weapon != null) ? weapon.getExtraDashIFrames() : 0f;
                dashIFrameTimer = DASH_DURATION + Math.max(0f, extra);
            }
            dashRequested = false;
        }

        if (dashing) {
            dashTimer -= dt;
            vx = dashDir * DASH_SPEED;
            vy = 0; // no gravity during dash
            if (dashTimer <= 0) {
                dashing = false;
                vx = dashDir * RUN_SPEED * getMovementSpeedMultiplier(); // carry momentum
            }
        }

        // roll
        if (rollRequested && !rolling && grounded) {
            rolling = true;
            rollTimer = ROLL_DURATION;
            rollCooldownTimer = ROLL_COOLDOWN;
            rollDir = facingRight ? 1 : -1;
            rollRequested = false;
        }

        if (rolling) {
            rollTimer -= dt;
            vx = rollDir * ROLL_SPEED;
            if (rollTimer <= 0 || !grounded) {
                rolling = false;
            }
        }

        // horizontal movement
        if (!dashing && !rolling) {
            float speedMult = getMovementSpeedMultiplier();
            float maxRunSpeed = RUN_SPEED * speedMult;
            float accel = (grounded ? ACCELERATION : AIR_ACCEL) * (speedMult < 1f ? 0.7f : 1f);
            float decel = grounded ? DECELERATION : AIR_DECEL;
            if (speedMult < 1f && Math.abs(vx) > maxRunSpeed) {
                decel = Math.max(decel, DECELERATION);
            }

            if (movementLockTimer > 0f) {
                vx = 0f;
            } else if (wallJumpLockTimer > 0) {
                // during wall jump lock, force horizontal direction
                vx = wallJumpDir * WALL_JUMP_X;
            } else if (inputX != 0) {
                if (Math.abs(vx) > maxRunSpeed && Math.signum(vx) == inputX) {
                    float brake = DECELERATION * 1.5f * dt;
                    if (vx > 0f) {
                        vx = Math.max(maxRunSpeed, vx - brake);
                    } else {
                        vx = Math.min(-maxRunSpeed, vx + brake);
                    }
                } else {
                    vx += inputX * accel * dt;
                    if (Math.signum(vx) == inputX && Math.abs(vx) > maxRunSpeed) {
                        vx = inputX * maxRunSpeed;
                    }
                }
            } else {
                // Decelerate to zero
                if (vx > 0) {
                    vx -= decel * dt;
                    if (vx < 0) vx = 0;
                } else if (vx < 0) {
                    vx += decel * dt;
                    if (vx > 0) vx = 0;
                }
            }
        }

        // wall detection
        touchingWallLeft  = world.collidesLeft(x, y, WIDTH, HEIGHT);
        touchingWallRight = world.collidesRight(x, y, WIDTH, HEIGHT);
        wallSliding = !grounded && ((touchingWallLeft && inputX < 0) || (touchingWallRight && inputX > 0));

        // gravity & vertical
        if (!dashing) {
            if (wallSliding) {
                // Slow slide down walls
                if (vy < 0) {
                    vy = Math.max(vy, -WALL_SLIDE_SPEED);
                } else {
                    vy -= GRAVITY * dt;
                    if (vy < -WALL_SLIDE_SPEED) vy = -WALL_SLIDE_SPEED;
                }
            } else {
                vy -= GRAVITY * dt;

                // fast fall
                float maxFall = fastFallPressed ? FAST_FALL_SPEED : MAX_FALL_SPEED;
                if (vy < -maxFall) vy = -maxFall;
            }

            // jump cut: if player releases jump while ascending, reduce upward velocity
            if (!jumpHeld && vy > 0 && launchProtectTimer <= 0f) {
                vy *= JUMP_CUT_MULT;
            }
        }

        // coyote time
        if (grounded) {
            coyoteTimer = COYOTE_TIME;
        } else {
            coyoteTimer -= dt;
        }

        // jump
        if (jumpBufferTimer > 0 && movementLockTimer <= 0f) {
            if (coyoteTimer > 0) {
                // Normal jump
                vy = JUMP_VELOCITY;
                grounded = false;
                coyoteTimer = 0;
                jumpBufferTimer = 0;
            } else if (wallSliding || touchingWallLeft || touchingWallRight) {
                // Wall jump
                vy = WALL_JUMP_Y;
                wallJumpDir = touchingWallLeft ? 1 : -1;
                wallJumpLockTimer = WALL_JUMP_LOCK;
                facingRight = wallJumpDir > 0;
                grounded = false;
                jumpBufferTimer = 0;

                // Play wall jump SFX only on wall jump
                AudioManager.getInstance().playSound(AssetsManager.SFX_WALL_JUMP);
            }
        }

        // collision with world
        // horizontal sweep
        float prevX = x;
        x += vx * dt;

        for (GameWorld.Platform p : world.getPlatforms()) {
            if (p.oneWay) continue;
            if (y + HEIGHT <= p.y + 0.01f || y >= p.y + p.height - 0.01f) continue;

            if (vx > 0f && prevX + WIDTH <= p.x + 0.5f && x + WIDTH > p.x) {
                x = p.x - WIDTH;
                vx = 0f;
            } else if (vx < 0f && prevX >= p.x + p.width - 0.5f && x < p.x + p.width) {
                x = p.x + p.width;
                vx = 0f;
            } else if (x + WIDTH > p.x && x < p.x + p.width) {
                float pushLeft = (x + WIDTH) - p.x;
                float pushRight = (p.x + p.width) - x;
                if (pushLeft < pushRight) {
                    x = p.x - WIDTH;
                } else {
                    x = p.x + p.width;
                }
                vx = 0f;
            }
        }

        // world & boss-arena bounds
        float minPlayerX = world.getMinPlayerX();
        float maxPlayerX = world.getMaxPlayerX() - WIDTH;
        if (x < minPlayerX) { x = minPlayerX; vx = 0; }
        if (x > maxPlayerX) { x = maxPlayerX; vx = 0; }

        // vertical sweep
        float prevY = y;
        y += vy * dt;
        grounded = false;
        standingPlatform = null;

        for (GameWorld.Platform p : world.getPlatforms()) {
            if (x + WIDTH <= p.x + 0.01f || x >= p.x + p.width - 0.01f) continue;

            float top = p.y + p.height;
            float bottom = p.y;

            if (p.oneWay) {
                if (p == ignoredPlatform && dropThroughTimer > 0f) {
                    continue;
                }
                if (vy <= 0f && prevY >= top - 1.5f && y <= top) {
                    y = top;
                    vy = 0f;
                    grounded = true;
                    standingPlatform = p;
                }
                continue;
            }

            if (vy <= 0f) {
                if ((prevY >= top - 0.5f && y <= top) || (y < top && y + HEIGHT > bottom)) {
                    y = top;
                    vy = 0f;
                    grounded = true;
                    standingPlatform = p;
                }
            } else {
                if ((prevY + HEIGHT <= bottom + 0.5f && y + HEIGHT >= bottom) || (y < top && y + HEIGHT > bottom)) {
                    y = bottom - HEIGHT;
                    vy = 0f;
                }
            }
        }

        // footstep SFX while running on ground
        if (grounded && !dashing && !rolling && Math.abs(vx) > 25f) {
            walkSfxTimer -= dt;
            if (walkSfxTimer <= 0f) {
                AudioManager.getInstance().playSound(
                    AssetsManager.SFX_PLAYER_WALK,
                    0.52f,
                    MathUtils.random(0.92f, 1.08f),
                    0f
                );
                walkSfxTimer = WALK_SFX_INTERVAL;
            }
        } else {
            walkSfxTimer = Math.min(walkSfxTimer, 0.06f);
        }

        // fall reset
        if (y < -90) {
            x = world.getSpawnX();
            y = world.getSpawnY() + 10f;
            vx = 0;
            vy = 0;
        }
    }

    // render

    public void render(ShapeRenderer sr) {
        render(sr, null);
    }

    public void render(ShapeRenderer sr, SpriteBatch batch) {
        boolean blinkOff = postHitIFrameTimer > 0f && ((int) (postHitIFrameTimer * 18f) % 2 == 0);
        float drawHeight = rolling ? HEIGHT * 0.5f : HEIGHT;
        float drawY = y;

        AssetsManager assets = AssetsManager.getInstance();
        boolean integratedWeapon = (batch != null && weapon != null && assets.hasIntegratedPlayerSprites(weapon.getType()));
        TextureRegion spriteFrame = (batch != null) ? resolvePlayerSpriteFrame(assets, integratedWeapon) : null;

        if (spriteFrame != null) {
            if (!blinkOff) {
                float spriteW;
                float spriteH;
                float spriteDrawY;
                if (integratedWeapon) {
                    spriteW = rolling ? 28f : 41f;
                    spriteH = rolling ? 28f : 41f;
                    spriteDrawY = rolling ? (drawY + drawHeight * 0.5f - spriteH * 0.5f) : (drawY - 2.5f);
                } else {
                    spriteW = rolling ? 22f : 26f;
                    spriteH = rolling ? 20f : 30f;
                    spriteDrawY = drawY;
                }
                boolean faceRight = facingRight;
                if (wallSliding) {
                    faceRight = touchingWallLeft;
                }
                float drawX = (x + WIDTH * 0.5f) - spriteW * 0.5f;
                float scaleX = faceRight ? 1f : -1f;

                batch.begin();
                if (dashing) {
                    batch.setColor(0.55f, 0.95f, 1f, 1f);
                } else if (rolling) {
                    batch.setColor(1f, 0.94f, 0.55f, 1f);
                } else if (isBleeding() && ((int) (animTimer * 8f) % 2 == 0)) {
                    batch.setColor(1f, 0.55f, 0.55f, 1f);
                } else if (weapon instanceof DualBladesWeapon dual && dual.isAttacking() && dual.getComboStep() == 3) {
                    batch.setColor(1f, 0.95f, 0.72f, 1f);
                } else if (weapon instanceof BowWeapon bow && bow.isCharging()) {
                    if (bow.isEmpowered()) {
                        batch.setColor(0.72f, 0.96f, 1f, 1f);
                    } else if (bow.isFullyCharged()) {
                        batch.setColor(1f, 0.95f, 0.72f, 1f);
                    } else {
                        batch.setColor(Color.WHITE);
                    }
                } else {
                    batch.setColor(Color.WHITE);
                }
                batch.draw(
                    spriteFrame,
                    drawX, spriteDrawY,
                    spriteW * 0.5f, spriteH * 0.5f,
                    spriteW, spriteH,
                    scaleX, 1f,
                    rolling ? (facingRight ? -animTimer * 720f : animTimer * 720f) : 0f
                );
                batch.setColor(Color.WHITE);
                batch.end();
            }
        } else {
            sr.begin(ShapeRenderer.ShapeType.Filled);

            if (!blinkOff) {
                // state color
                if (dashing) {
                    sr.setColor(Color.CYAN);
                } else if (rolling) {
                    sr.setColor(Color.YELLOW);
                } else if (wallSliding) {
                    sr.setColor(Color.ORANGE);
                } else if (!grounded) {
                    sr.setColor(Color.SKY);
                } else {
                    sr.setColor(Color.WHITE);
                }

                sr.rect(x, drawY, WIDTH, drawHeight);

                // facing eyes
                sr.setColor(Color.RED);
                float eyeX = facingRight ? x + WIDTH - 4f : x + 1f;
                float eyeY = drawY + drawHeight - 6f;
                sr.rect(eyeX, eyeY, 3f, 3f);
            }

            sr.end();
        }

        // weapon visual / bow charge aim overlay
        if (weapon != null) {
            weapon.render(sr, batch, this);
        }
    }

    private TextureRegion resolvePlayerSpriteFrame(AssetsManager assets, boolean integratedWeapon) {
        if (assets == null) return null;
        if (integratedWeapon && weapon != null) {
            String prefix = assets.getPlayerWeaponPrefix(weapon.getType());
            if (prefix != null) {
                if (rolling) {
                    TextureRegion r = assets.getSingleRegion(prefix + "roll.png");
                    if (r != null) return r;
                }
                if (dashing) {
                    TextureRegion d = assets.getSingleRegion(prefix + "dash.png");
                    if (d != null) return d;
                }
                if (weapon.isAttacking()) {
                    TextureRegion[] atkFrames = assets.getStripFrames(prefix + "attack.png", 2);
                    if (atkFrames != null && atkFrames.length >= 2) {
                        int frameIdx = 0;
                        if (weapon instanceof DualBladesWeapon dual) {
                            if (dual.getComboStep() == 3) {
                                frameIdx = 1;
                            } else if (dual.getComboStep() == 2) {
                                frameIdx = (dual.getSwingProgress() > 0.35f) ? 1 : 0;
                            }
                        } else if (weapon instanceof WarAxeWeapon axe) {
                            frameIdx = (axe.getSwingProgress() < 0.35f) ? 0 : 1;
                        } else if (weapon instanceof BowWeapon bow) {
                            frameIdx = bow.isReleaseFlashActive() ? 1 : 0;
                        }
                        return atkFrames[frameIdx];
                    }
                }
                if (wallSliding) {
                    TextureRegion w = assets.getSingleRegion(prefix + "wall.png");
                    if (w != null) return w;
                }
                if (!grounded) {
                    TextureRegion j = assets.getSingleRegion(prefix + "jump.png");
                    if (j != null) return j;
                }
                if (Math.abs(vx) > 20f) {
                    TextureRegion[] runFrames = assets.getStripFrames(prefix + "run.png", 4);
                    if (runFrames != null && runFrames.length > 0) {
                        int idx = ((int) (animTimer * 10f)) % runFrames.length;
                        return runFrames[idx];
                    }
                }
                TextureRegion[] idleFrames = assets.getStripFrames(prefix + "idle.png", 2);
                if (idleFrames != null && idleFrames.length > 0) {
                    int idx = ((int) (animTimer * 3f)) % idleFrames.length;
                    return idleFrames[idx];
                }
            }
        }

        if (rolling) {
            TextureRegion r = assets.getSingleRegion(AssetsManager.TEX_PLAYER_ROLL);
            if (r != null) return r;
        }
        if (dashing) {
            TextureRegion d = assets.getSingleRegion(AssetsManager.TEX_PLAYER_DASH);
            if (d != null) return d;
        }
        if (wallSliding) {
            TextureRegion w = assets.getSingleRegion(AssetsManager.TEX_PLAYER_WALL);
            if (w != null) return w;
        }
        if (!grounded) {
            TextureRegion j = assets.getSingleRegion(AssetsManager.TEX_PLAYER_JUMP);
            if (j != null) return j;
        }
        if (Math.abs(vx) > 20f) {
            TextureRegion[] runFrames = assets.getStripFrames(AssetsManager.TEX_PLAYER_RUN, 4);
            if (runFrames != null && runFrames.length > 0) {
                int idx = ((int) (animTimer * 10f)) % runFrames.length;
                return runFrames[idx];
            }
        }
        TextureRegion[] idleFrames = assets.getStripFrames(AssetsManager.TEX_PLAYER_IDLE, 2);
        if (idleFrames != null && idleFrames.length > 0) {
            int idx = ((int) (animTimer * 3f)) % idleFrames.length;
            return idleFrames[idx];
        }
        return null;
    }

    // survivability & hurtbox

    public Rectangle getHurtbox() {
        if (rolling) {
            hurtboxRect.set(x + 3f, y + 2f, 8f, 10f);
        } else {
            hurtboxRect.set(x + 3f, y + 6f, 8f, 16f);
        }
        return hurtboxRect;
    }

    public Rectangle getBounds() {
        boundsRect.set(x, y, WIDTH, rolling ? HEIGHT * 0.5f : HEIGHT);
        return boundsRect;
    }

    public boolean isInvulnerable() {
        return godMode || postHitIFrameTimer > 0f || rolling || (dashGrantsIFrames && (dashing || dashIFrameTimer > 0f));
    }

    public boolean isGodMode() {
        return godMode;
    }

    public void setGodMode(boolean godMode) {
        this.godMode = godMode;
        if (godMode) {
            this.bleedTicksRemaining = 0;
            this.bleedRemainingDamage = 0;
            this.hp = this.maxHp;
        }
    }

    public void applyBleed(float maxHpFraction, float durationSeconds) {
        if (godMode || hp <= 0 || maxHpFraction <= 0f) return;
        int total = Math.max(1, Math.round(maxHp * maxHpFraction));
        int ticks = Math.max(1, Math.round(durationSeconds));
        this.bleedRemainingDamage = total;
        this.bleedTicksRemaining = ticks;
        this.bleedTickTimer = Math.max(0.1f, durationSeconds / ticks);
    }

    public boolean isBleeding() { return bleedTicksRemaining > 0 && bleedRemainingDamage > 0; }
    public int getBleedRemainingDamage() { return bleedRemainingDamage; }
    public int consumePendingBleedDamage() {
        int dmg = pendingBleedDamage;
        pendingBleedDamage = 0;
        return dmg;
    }

    public int takeDamage(int amount) {
        if (godMode || amount <= 0 || hp <= 0 || isInvulnerable()) {
            return 0;
        }
        hp = Math.max(0, hp - amount);
        postHitIFrameTimer = POST_HIT_IFRAMES;
        AudioManager.getInstance().playSound(
            AssetsManager.SFX_PLAYER_HURT, 0.85f, MathUtils.random(0.94f, 1.06f), 0f
        );
        return amount;
    }

    public int heal(int amount) {
        if (amount <= 0 || hp <= 0) return 0;
        int prev = hp;
        hp = Math.min(maxHp, hp + amount);
        return hp - prev;
    }

    public boolean isDead() {
        return hp <= 0;
    }

    // getters

    public float getX() { return x + WIDTH / 2f; }
    public float getY() { return y; }

    public void teleportTo(float targetX, float targetY) {
        this.x = targetX - WIDTH / 2f;
        this.y = targetY;
        this.vx = 0f;
        this.vy = 0f;
        this.dashing = false;
        this.rolling = false;
        this.wallSliding = false;
        this.wallJumpLockTimer = 0f;
        this.movementLockTimer = 0f;
    }
    public float getMovementSpeedMultiplier() {
        return (weapon != null) ? weapon.getMovementSpeedMultiplier() : 1.0f;
    }

    public float getVx() { return vx; }
    public float getVy() { return vy; }
    public int getHp() { return hp; }
    public int getMaxHp() { return maxHp; }
    public void setMaxHp(int newMaxHp, boolean healDelta) {
        int clamped = Math.max(1, newMaxHp);
        int delta = clamped - maxHp;
        maxHp = clamped;
        if (healDelta && delta > 0) {
            hp = Math.min(maxHp, hp + delta);
        } else {
            hp = Math.min(hp, maxHp);
        }
    }
    public float getHpPercent() { return maxHp > 0 ? (float) hp / maxHp : 0f; }
    public float getRollCooldownRatio() {
        return Math.max(0f, Math.min(1f, 1f - (rollCooldownTimer / ROLL_COOLDOWN)));
    }
    public float getDashIFrameTimer() { return dashIFrameTimer; }
    public boolean isDashGrantsIFrames() { return dashGrantsIFrames; }
    public void setDashGrantsIFrames(boolean dashGrantsIFrames) { this.dashGrantsIFrames = dashGrantsIFrames; }
    public boolean isFacingRight() { return facingRight; }
    public boolean isGrounded() { return grounded; }
    public boolean isDashing() { return dashing; }
    public boolean isRolling() { return rolling; }
    public boolean isWallSliding() { return wallSliding; }
    public boolean isMovementLocked() { return movementLockTimer > 0f; }
    public boolean hasWeapon() { return weapon != null; }
    public Weapon getWeapon() { return weapon; }
}
