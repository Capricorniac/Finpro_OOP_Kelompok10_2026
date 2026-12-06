package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.shatteringrealm.game.entities.EntitySprite;
import com.shatteringrealm.game.entities.bosses.BossPart;
import com.shatteringrealm.game.entities.bosses.BossPart.AttackPattern;
import com.shatteringrealm.game.entities.enemies.Enemy;
import com.shatteringrealm.game.entities.hazards.DestructibleProp;
import com.shatteringrealm.game.entities.hazards.FallingStrikeHazard;
import com.shatteringrealm.game.entities.hazards.JumpPad;
import com.shatteringrealm.game.entities.hazards.TimedHazard;
import com.shatteringrealm.game.entities.player.Player;
import com.shatteringrealm.game.managers.AnimatedGif;
import com.shatteringrealm.game.managers.AssetsManager;
import com.shatteringrealm.game.systems.Difficulty;
import com.shatteringrealm.game.systems.ProjectileManager;
import com.shatteringrealm.game.world.GameWorld;
import com.shatteringrealm.game.world.generation.BattleshipLevelGenerator;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Level 2 — Giga Land Battleship (Dark Intro Hallway, Procedurally Randomized
 * 760-unit Modules, Hydraulic Jump Pads, Chief Engineer Gatekeeper, Top Deck
 * Mortar Rain, Captain Cutscene, and Zoomed-Out 9-Turret Boss Arena).
 */
public class BattleshipBossWorld extends GameWorld {

    public static final float DECK_Y = 428f;
    public static final float DECK_TOP_Y = 442f;
    public static final float BRIDGE_PEDESTAL_TOP_Y = DECK_TOP_Y + 62f;
    private static final float TURRET_RISE_DURATION = 2.8f;
    private static final float MONOLOGUE_LINE_DURATION = 4.0f;
    private static final float BRIDGE_DESTROY_DURATION = 1.9f;

    public enum BossPhase {
        NOT_STARTED,
        CUTSCENE_MONOLOGUE,
        CUTSCENE_TURRETS_RISING,
        PHASE_1_TURRETS,
        PHASE_2_BRIDGE,
        BRIDGE_DESTROYING,
        DEFEATED
    }

    private enum BossCyclePhase {
        FIRING,
        VULNERABLE_DELAY
    }

    public static class StoryEvent {
        public final String speaker;
        public final String text;
        public final String onomatopoeia;
        public final float shakeDuration;
        public final float shakeIntensity;

        public StoryEvent(String speaker, String text, String onomatopoeia,
                          float shakeDuration, float shakeIntensity) {
            this.speaker = speaker;
            this.text = text;
            this.onomatopoeia = onomatopoeia;
            this.shakeDuration = shakeDuration;
            this.shakeIntensity = shakeIntensity;
        }
    }

    private static final String[] CAPTAIN_MONOLOGUE = {
        "Well, well... a stowaway crawled all the way out of my ship's belly.",
        "Look around you! You're standing on the deck of the Iron Sovereign.",
        "Raise ALL batteries! Let's see how you dance in a storm of iron!"
    };

    private final List<BossPart> turrets = new ArrayList<>();
    private BossPart commandBridge;

    private final BattleshipLevelGenerator.GeneratedLayout layout;
    private final Random runtimeRng;

    // Intro hallway story milestones
    private int storyStage = 0;
    private float bgAnimTime = 0f;

    // Top Deck Mortar Rain
    private final List<FallingStrikeHazard> deckStrikes = new ArrayList<>();
    private float artilleryTimer = 2.5f;

    // Boss arena, cutscene & death sequence state
    private boolean bossArenaLocked = false;
    private boolean exitPortalActive = false;
    private float exitPortalAnimTimer = 0f;
    private final Rectangle exitPortalBounds;
    private BossPhase bossPhase = BossPhase.NOT_STARTED;
    private int monologueIndex = 0;
    private float monologueTimer = 0f;
    private float riseTimer = 0f;
    private float destroyTimer = 0f;
    private float blastEmitCooldown = 0f;
    private boolean pendingClearProjectiles = false;

    // Turret firing / vulnerable cycle
    private BossCyclePhase cyclePhase = BossCyclePhase.FIRING;
    private float cycleTimer = 0f;
    private int kindCursor = 0;
    private final List<BossPart> activeCycleTurrets = new ArrayList<>();

    public BattleshipBossWorld() {
        this(Difficulty.NORMAL, new Random().nextLong());
    }

    public BattleshipBossWorld(Difficulty difficulty) {
        this(difficulty, new Random().nextLong());
    }

    public BattleshipBossWorld(Difficulty difficulty, long seed) {
        platforms.clear();
        combatTargets.clear();
        hazards.clear();
        jumpPads.clear();
        healthOrbs.clear();
        enemies.clear();
        turrets.clear();

        this.worldHeight = 840f;
        this.groundY = 0f;
        this.spawnX = 48f;
        this.spawnY = 14f;

        Difficulty effDiff = (difficulty != null) ? difficulty : Difficulty.NORMAL;
        this.layout = BattleshipLevelGenerator.generate(this, effDiff, seed);
        this.worldWidth = layout.worldWidth;
        this.runtimeRng = new Random(seed ^ 0x9E3779B97F4A7C15L);
        this.exitPortalBounds = new Rectangle(layout.bossArenaMinX + 306f, BRIDGE_PEDESTAL_TOP_Y, 36f, 54f);
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        bgAnimTime += dt;
        if (exitPortalActive) {
            exitPortalAnimTimer += dt;
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  GENERATOR REGISTRATION HELPERS
    // ══════════════════════════════════════════════════════════════

    public void addPlatform(Platform platform) {
        if (platform != null) platforms.add(platform);
    }

    public void addHazard(TimedHazard hazard) {
        if (hazard != null) {
            if (hazard.getType() == TimedHazard.HazardType.BEAM_BARRIER) {
                hazard.setSpriteIfNone(EntitySprite.ofStrip("textures/hazards/laser_grid.png", 4));
            } else {
                hazard.setSpriteIfNone(EntitySprite.ofStrip("textures/hazards/steam_vent.png", 4));
            }
            hazards.add(hazard);
        }
    }

    public void addJumpPad(JumpPad jumpPad) {
        if (jumpPad != null) {
            jumpPad.setSpriteIfNone(EntitySprite.ofStrip("textures/props/deck_jump_pad.png", 3));
            jumpPads.add(jumpPad);
        }
    }

    public void addBarrelOrCrate(DestructibleProp item) {
        if (item != null) {
            if (item.getPropType() == DestructibleProp.PropType.SUPPLY_DROP) {
                item.setSpriteIfNone(EntitySprite.ofStrip("textures/props/ordnance_crate.png", 3));
            } else {
                item.setSpriteIfNone(EntitySprite.ofStrip("textures/props/explosive_barrel.png", 3));
            }
            combatTargets.add(item);
        }
    }

    public void addEnemy(Enemy enemy) {
        if (enemy != null) {
            enemies.add(enemy);
            combatTargets.add(enemy);
        }
    }

    public void addTurret(BossPart turret) {
        if (turret != null) {
            turrets.add(turret);
            combatTargets.add(turret);
        }
    }

    public void setCommandBridge(BossPart bridge) {
        if (bridge != null) {
            this.commandBridge = bridge;
            combatTargets.add(bridge);
        }
    }

    // ══════════════════════════════════════════════════════════════
    //  INTRO HALLWAY LORE & TOP DECK MORTAR RAIN
    // ══════════════════════════════════════════════════════════════

    public StoryEvent pollStoryEvent(Player player) {
        if (player == null || player.getY() >= 220f) return null;
        float px = player.getX();

        if (storyStage == 0 && px >= 75f) {
            storyStage = 1;
            return new StoryEvent(
                "PLAYER",
                "Where did that portal drop me? It's pitch black down here...",
                null, 0f, 0f
            );
        }
        if (storyStage == 1 && px >= 355f) {
            storyStage = 2;
            return new StoryEvent(
                "PLAYER",
                "Wait—the floor is shaking! What was that sound?!",
                "BWOOOOOOOOOOOM!!", 1.0f, 4.5f
            );
        }
        if (storyStage == 2 && px >= 685f) {
            storyStage = 3;
            return new StoryEvent(
                "PLAYER",
                "That massive horn... I'm trapped inside the belly of a giant ship!",
                "BRRRRRRROOOOOOOM!!", 1.15f, 5.2f
            );
        }
        if (storyStage == 3 && px >= 980f) {
            storyStage = 4;
            return new StoryEvent(
                "PLAYER",
                "Engine heat ahead... I need to climb all the way up to the deck.",
                null, 0f, 0f
            );
        }
        return null;
    }

    public void updateTopDeckArtillery(float dt, Player player, Difficulty difficulty) {
        Iterator<FallingStrikeHazard> it = deckStrikes.iterator();
        while (it.hasNext()) {
            FallingStrikeHazard strike = it.next();
            strike.update(dt);
            if (strike.isFinished()) {
                it.remove();
            }
        }

        if (player == null || bossArenaLocked) return;
        boolean onTopDeckApproach = player.getY() >= DECK_Y
            && player.getX() >= layout.topDeckStartX + 120f
            && player.getX() < layout.bossArenaMinX - 180f;
        if (!onTopDeckApproach) return;

        artilleryTimer -= dt;
        if (artilleryTimer <= 0f) {
            float offset = (runtimeRng.nextFloat() * 2f - 1f) * 38f;
            float strikeX = Math.max(layout.topDeckStartX + 80f,
                Math.min(layout.bossArenaMinX - 80f, player.getX() + offset));
            deckStrikes.add(new FallingStrikeHazard(
                strikeX, DECK_TOP_Y, 32f, 22,
                EntitySprite.ofStrip("textures/hazards/mortar_shell.png", 3)
            ));

            artilleryTimer = switch (difficulty) {
                case EASY -> 5.2f;
                case HARD -> 3.2f;
                default -> 4.2f;
            };
        }
    }

    public List<FallingStrikeHazard> getDeckStrikes() {
        return deckStrikes;
    }

    // ══════════════════════════════════════════════════════════════
    //  BOSS INTRO CUTSCENE, TURRET CYCLING & DEATH SEQUENCE
    // ══════════════════════════════════════════════════════════════

    public void updateBossEncounter(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
        if (player == null) return;

        if (bossPhase == BossPhase.NOT_STARTED
            && player.getX() >= layout.bossArenaMinX + 28f
            && player.getY() >= DECK_Y) {
            bossArenaLocked = true;
            bossPhase = BossPhase.CUTSCENE_MONOLOGUE;
            monologueIndex = 0;
            monologueTimer = 0f;
            deckStrikes.clear();
            for (BossPart t : turrets) {
                t.setRiseProgress(0f);
                t.setPartState(BossPart.PartState.INACTIVE);
            }
            destroyEnemiesOutsideBossArena();
            return;
        }

        switch (bossPhase) {
            case CUTSCENE_MONOLOGUE -> {
                monologueTimer += dt;
                if (monologueTimer >= MONOLOGUE_LINE_DURATION) {
                    advanceCutscene();
                }
            }
            case CUTSCENE_TURRETS_RISING -> {
                riseTimer += dt;
                float progress = Math.min(1f, riseTimer / TURRET_RISE_DURATION);
                for (BossPart t : turrets) {
                    t.setRiseProgress(progress);
                }
                if (riseTimer >= TURRET_RISE_DURATION) {
                    for (BossPart t : turrets) {
                        t.setRiseProgress(1f);
                    }
                    bossPhase = BossPhase.PHASE_1_TURRETS;
                    startNextTurretCycle(difficulty);
                }
            }
            case PHASE_1_TURRETS -> {
                int remaining = getRemainingTurretCount();
                if (commandBridge != null) {
                    commandBridge.setInvulnerable(remaining > 0);
                }
                if (remaining > 0) {
                    updateTurretCycle(dt, player, pm, difficulty);
                } else {
                    bossPhase = BossPhase.PHASE_2_BRIDGE;
                    if (commandBridge != null) {
                        commandBridge.setInvulnerable(false);
                    }
                }
            }
            case PHASE_2_BRIDGE -> {
                if (commandBridge != null && commandBridge.isActive()) {
                    commandBridge.setInvulnerable(false);
                    commandBridge.updateCorePhaseAttack(dt, player, pm, difficulty);
                } else {
                    bossPhase = BossPhase.BRIDGE_DESTROYING;
                    destroyTimer = 0f;
                    blastEmitCooldown = 0f;
                    pendingClearProjectiles = true;
                }
            }
            case BRIDGE_DESTROYING -> {
                destroyTimer += dt;
                if (destroyTimer >= BRIDGE_DESTROY_DURATION) {
                    bossPhase = BossPhase.DEFEATED;
                    exitPortalActive = true;
                }
            }
            default -> {}
        }
    }

    public boolean consumePendingClearProjectiles() {
        if (!pendingClearProjectiles) return false;
        pendingClearProjectiles = false;
        return true;
    }

    public float[] pollBridgeExplosionPoint(float dt) {
        if (bossPhase != BossPhase.BRIDGE_DESTROYING || commandBridge == null) return null;
        blastEmitCooldown -= dt;
        if (blastEmitCooldown > 0f) return null;
        blastEmitCooldown = 0.22f;
        float ex = commandBridge.getX() + runtimeRng.nextFloat() * commandBridge.getWidth();
        float ey = commandBridge.getY() + runtimeRng.nextFloat() * commandBridge.getHeight();
        return new float[] { ex, ey };
    }

    public float getBridgeEscapePortalProgress() {
        if (bossPhase != BossPhase.BRIDGE_DESTROYING || destroyTimer < 0.60f) return 0f;
        return Math.min(1f, (destroyTimer - 0.60f) / (BRIDGE_DESTROY_DURATION - 0.60f));
    }

    public void advanceCutscene() {
        if (bossPhase != BossPhase.CUTSCENE_MONOLOGUE) return;
        monologueTimer = 0f;
        monologueIndex++;
        if (monologueIndex >= CAPTAIN_MONOLOGUE.length) {
            bossPhase = BossPhase.CUTSCENE_TURRETS_RISING;
            riseTimer = 0f;
        }
    }

    private void updateTurretCycle(float dt, Player player, ProjectileManager pm, Difficulty difficulty) {
        boolean anyActiveAlive = false;
        for (BossPart t : activeCycleTurrets) {
            if (t.isActive() && t.isAlive()) {
                anyActiveAlive = true;
                break;
            }
        }
        if (!anyActiveAlive) {
            startNextTurretCycle(difficulty);
            return;
        }

        float fireRateMult = switch (difficulty) {
            case EASY -> 1.0f;
            case NORMAL -> 0.78f;
            case HARD -> 1.25f;
        };

        cycleTimer -= dt;

        if (cyclePhase == BossCyclePhase.FIRING) {
            for (BossPart t : activeCycleTurrets) {
                if (t.isActive()) {
                    t.updateTurretAttack(dt, player, pm, fireRateMult);
                }
            }
            if (cycleTimer <= 0f) {
                cyclePhase = BossCyclePhase.VULNERABLE_DELAY;
                cycleTimer = switch (difficulty) {
                    case EASY -> 3.2f;
                    case NORMAL -> 2.8f;
                    case HARD -> 2.2f;
                };
                for (BossPart t : activeCycleTurrets) {
                    if (t.isActive()) {
                        t.setPartState(BossPart.PartState.VULNERABLE);
                    }
                }
            }
        } else {
            if (cycleTimer <= 0f) {
                startNextTurretCycle(difficulty);
            }
        }
    }

    private void startNextTurretCycle(Difficulty difficulty) {
        activeCycleTurrets.clear();
        List<BossPart> alive = new ArrayList<>();
        for (BossPart t : turrets) {
            t.setPartState(BossPart.PartState.INACTIVE);
            if (t.isActive() && t.isAlive()) {
                alive.add(t);
            }
        }
        if (alive.isEmpty()) return;

        int desiredCount = switch (difficulty) {
            case EASY -> 1;
            case HARD -> 3;
            default -> 2;
        };
        int maxNonAdjacent = Math.max(1, alive.size() / 2);
        int count = Math.min(desiredCount, maxNonAdjacent);
        int startIdx = runtimeRng.nextInt(alive.size());

        // activate every other alive turret starting from a random index
        for (int i = 0; i < count; i++) {
            BossPart chosen = alive.get((startIdx + i * 2) % alive.size());
            chosen.setPartState(BossPart.PartState.FIRING);
            activeCycleTurrets.add(chosen);
        }

        cyclePhase = BossCyclePhase.FIRING;
        cycleTimer = switch (difficulty) {
            case EASY -> 3.6f;
            case NORMAL -> 4.2f;
            case HARD -> 3.2f;
        };
    }

    public List<BossPart> getActiveCycleTurrets() {
        return activeCycleTurrets;
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr, SpriteBatch batch) {
        super.renderWorldDetails(sr);

        float portalProg = getBridgeEscapePortalProgress();
        if (portalProg > 0f && commandBridge != null) {
            AnimatedGif portalAnim = (batch != null) ? AssetsManager.getInstance().getPortalAnimation() : null;
            TextureRegion frame = (portalAnim != null)
                ? portalAnim.getProgressAndLoopFrame(portalProg, bgAnimTime, 9)
                : null;
            if (frame != null) {
                float cx = commandBridge.getCenterX();
                float cy = commandBridge.getCenterY();
                float size = 64f;
                batch.begin();
                batch.draw(frame, cx - size / 2f, cy - size / 2f, size, size);
                batch.end();
            } else {
                sr.begin(ShapeRenderer.ShapeType.Filled);
                float cx = commandBridge.getCenterX();
                float cy = commandBridge.getCenterY();
                float rw = 34f * portalProg;
                float rh = 54f * portalProg;
                sr.setColor(0.55f, 0.18f, 0.90f, 1f);
                sr.rect(cx - rw / 2f, cy - rh / 2f, rw, rh);
                sr.setColor(0.92f, 0.72f, 1f, 1f);
                sr.rect(cx - rw * 0.25f, cy - rh * 0.25f, rw * 0.5f, rh * 0.5f);
                sr.end();
            }
        }
        if (exitPortalActive) {
            AnimatedGif portalAnim = (batch != null) ? AssetsManager.getInstance().getPortalAnimation() : null;
            TextureRegion frame = (portalAnim != null)
                ? portalAnim.getOpeningAndLoopFrame(exitPortalAnimTimer, 9)
                : null;
            if (frame != null) {
                float drawW = 64f;
                float drawH = 64f;
                float drawX = exitPortalBounds.x + (exitPortalBounds.width - drawW) * 0.5f;
                float drawY = exitPortalBounds.y - 1f;
                batch.begin();
                batch.draw(frame, drawX, drawY, drawW, drawH);
                batch.end();
            } else {
                float pulse = 0.78f + 0.22f * (float) Math.sin(bgAnimTime * 5f);
                sr.begin(ShapeRenderer.ShapeType.Filled);
                sr.setColor(0.45f * pulse, 0.15f, 0.85f * pulse, 1f);
                sr.rect(exitPortalBounds.x, exitPortalBounds.y, exitPortalBounds.width, exitPortalBounds.height);
                sr.setColor(0.85f, 0.65f, 1f, 1f);
                sr.rect(exitPortalBounds.x + 8f, exitPortalBounds.y + 8f,
                    exitPortalBounds.width - 16f, exitPortalBounds.height - 16f);
                sr.end();
            }
        }
    }

    @Override
    public void renderSprites(SpriteBatch batch) {
        super.renderSprites(batch);
        if (batch == null) return;
        for (FallingStrikeHazard strike : deckStrikes) {
            if (strike.hasSprite()) {
                strike.renderSprite(batch);
            }
        }
    }

    @Override
    protected void renderWorldDetails(ShapeRenderer sr) {
        renderWorldDetails(sr, null);
    }

    @Override
    public void renderTelegraphs(ShapeRenderer sr) {
        super.renderTelegraphs(sr);
        for (BossPart turret : turrets) {
            if (turret.isActive()) {
                turret.renderTelegraphs(sr);
            }
        }
        for (FallingStrikeHazard strike : deckStrikes) {
            strike.renderDebug(sr);
        }
    }

    @Override
    protected Texture getFloorTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_SHIP_FLOOR, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_SHIP_FLOOR);
        }
        return super.getFloorTileTexture();
    }

    @Override
    protected Texture getOneWayPlatformTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_SHIP_CATWALK, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_SHIP_CATWALK);
        }
        return super.getOneWayPlatformTexture();
    }

    @Override
    protected Texture getWallTileTexture() {
        AssetsManager assets = AssetsManager.getInstance();
        if (assets.isLoaded(AssetsManager.TEX_SHIP_WALL, Texture.class)) {
            return assets.getTexture(AssetsManager.TEX_SHIP_WALL);
        }
        return super.getWallTileTexture();
    }

    @Override
    protected TextureRegion[] getMovingPlatformFrames() {
        return AssetsManager.getInstance().getStripFrames(AssetsManager.TEX_SHIP_LIFT, 2);
    }

    @Override
    protected Color getFloorRimColor() {
        return new Color(0.42f, 0.48f, 0.58f, 1f);
    }

    @Override
    protected Color getOneWayRimColor() {
        return new Color(0.85f, 0.72f, 0.20f, 1f);
    }

    @Override
    protected Color getWallRimColor() {
        return new Color(0.32f, 0.36f, 0.44f, 1f);
    }

    @Override
    public void renderBackground(ShapeRenderer sr, SpriteBatch batch, float camX, float camY, float viewW, float viewH) {
        AssetsManager assets = AssetsManager.getInstance();
        Texture skyTex = (batch != null && assets.isLoaded(AssetsManager.TEX_SHIP_SKY_BG, Texture.class))
            ? assets.getTexture(AssetsManager.TEX_SHIP_SKY_BG)
            : null;
        TextureRegion ribTex = (batch != null) ? assets.getSingleRegion(AssetsManager.TEX_SHIP_HULL_RIB) : null;
        TextureRegion[] reactorFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_SHIP_REACTOR, 4) : null;
        TextureRegion[] lampFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_SHIP_LAMP, 4) : null;
        TextureRegion[] beaconFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_SHIP_BEACON, 4) : null;
        TextureRegion[] smokeFrames = (batch != null) ? assets.getStripFrames(AssetsManager.TEX_SHIP_SMOKE, 4) : null;

        float hallEnd = layout.introHallwayEndX;
        float bellyWidth = layout.upperHangarEndX;

        // Layer 1: Dark Interior Hallway, Hull Compartments & Base Steel Plates
        sr.begin(ShapeRenderer.ShapeType.Filled);
        if (skyTex == null) {
            sr.setColor(0.24f, 0.34f, 0.48f, 1f);
            sr.rect(0f, DECK_Y, worldWidth, worldHeight - DECK_Y);
            sr.setColor(0.32f, 0.44f, 0.60f, 1f);
            sr.rect(0f, DECK_Y + 95f, worldWidth, worldHeight - (DECK_Y + 95f));
            sr.setColor(0.45f, 0.54f, 0.68f, 1f);
            for (float cx = Math.max(0f, layout.topDeckStartX - 300f); cx < worldWidth; cx += 260f) {
                sr.rect(cx, DECK_Y + 145f, 120f, 18f);
                sr.rect(cx + 45f, DECK_Y + 162f, 75f, 14f);
            }
        }
        // Dark Intro Hallway backdrop
        sr.setColor(0.03f, 0.035f, 0.055f, 1f);
        sr.rect(0f, 0f, hallEnd, DECK_Y);
        // Main battleship interior hull
        sr.setColor(0.11f, 0.12f, 0.16f, 1f);
        sr.rect(hallEnd, 0f, bellyWidth - hallEnd, DECK_Y);
        // Exterior armored hull below top deck
        sr.setColor(0.16f, 0.18f, 0.23f, 1f);
        sr.rect(bellyWidth, 0f, worldWidth - bellyWidth, DECK_Y);
        sr.end();

        // Layer 2: Textured Stormy Parallax Sky + Animated Interior/Deck Machinery
        if (batch != null && (skyTex != null || ribTex != null || reactorFrames != null || lampFrames != null || smokeFrames != null)) {
            batch.begin();
            if (skyTex != null) {
                float drawW = viewW * 1.55f;
                float drawH = Math.max(viewH * 1.55f, worldHeight - DECK_Y + 60f);
                float left = camX - drawW * 0.5f;
                float bottom = DECK_Y;
                float parallaxOffset = (camX * 0.18f) / 960f;
                float uSpan = drawW / 960f;
                batch.setColor(Color.WHITE);
                batch.draw(skyTex, left, bottom, drawW, drawH,
                    parallaxOffset, 1f, parallaxOffset + uSpan, 0f);
            }

            // Rising industrial smokestack plumes on Top Deck & Boss Arena
            if (smokeFrames != null && smokeFrames.length > 0) {
                for (float sx = layout.topDeckStartX + 420f; sx < layout.bossArenaMinX; sx += 640f) {
                    int sIdx = Math.floorMod((int) (bgAnimTime * 6f + sx * 0.02f), smokeFrames.length);
                    batch.draw(smokeFrames[sIdx], sx, DECK_TOP_Y, 44f, 180f);
                }
                int bIdx1 = Math.floorMod((int) (bgAnimTime * 6f), smokeFrames.length);
                int bIdx2 = Math.floorMod((int) (bgAnimTime * 6f + 2f), smokeFrames.length);
                batch.draw(smokeFrames[bIdx1], layout.bossArenaMinX + 95f, DECK_TOP_Y, 46f, 210f);
                batch.draw(smokeFrames[bIdx2], layout.bossArenaMinX + 510f, DECK_TOP_Y, 46f, 210f);
            }

            // Flickering caged hallway lamps in Dark Sub-Belly Corridor
            if (lampFrames != null && lampFrames.length > 0) {
                for (float lx = 180f; lx < hallEnd - 80f; lx += 260f) {
                    int lIdx = Math.floorMod((int) (bgAnimTime * 5f + lx * 0.03f), lampFrames.length);
                    batch.draw(lampFrames[lIdx], lx - 16f, 92f, 32f, 68f);
                }
            }

            // Structural hull girder ribs, pulsing engine reactor cores & hangar beacons
            for (float rx = hallEnd + 80f; rx < bellyWidth - 40f; rx += 140f) {
                if (ribTex != null) {
                    batch.draw(ribTex, rx - 4f, 14f, 22f, 214f);
                    if (rx >= layout.lowerBellyEndX + 20f) {
                        batch.draw(ribTex, rx - 4f, 242f, 22f, 186f);
                    }
                }
                if (rx < layout.lowerBellyEndX - 180f && reactorFrames != null && reactorFrames.length > 0) {
                    int rIdx = Math.floorMod((int) (bgAnimTime * 5f + rx * 0.02f), reactorFrames.length);
                    batch.draw(reactorFrames[rIdx], rx + 26f, 46f, 24f, 32f);
                }
                if (rx >= layout.lowerBellyEndX + 20f && beaconFrames != null && beaconFrames.length > 0 && ((int) rx % 280 == 0)) {
                    int kIdx = Math.floorMod((int) (bgAnimTime * 6f + rx * 0.02f), beaconFrames.length);
                    batch.draw(beaconFrames[kIdx], rx + 26f, 242f, 16f, 24f);
                }
            }

            // Exterior hull support girders below Top Deck
            if (ribTex != null) {
                for (float ax = bellyWidth + 60f; ax < worldWidth; ax += 180f) {
                    batch.draw(ribTex, ax, 0f, 26f, DECK_Y);
                }
            }
            batch.end();
        }
    }

    @Override
    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // Open Sky above DECK_Y
        sr.setColor(0.24f, 0.34f, 0.48f, 1f);
        sr.rect(0f, DECK_Y, worldWidth, worldHeight - DECK_Y);

        sr.setColor(0.32f, 0.44f, 0.60f, 1f);
        sr.rect(0f, DECK_Y + 95f, worldWidth, worldHeight - (DECK_Y + 95f));

        // Overcast clouds along Top Deck & Boss Arena
        sr.setColor(0.45f, 0.54f, 0.68f, 1f);
        for (float cx = Math.max(0f, layout.topDeckStartX - 300f); cx < worldWidth; cx += 260f) {
            sr.rect(cx, DECK_Y + 145f, 120f, 18f);
            sr.rect(cx + 45f, DECK_Y + 162f, 75f, 14f);
        }

        // Rising smoke plumes near deck & boss arena
        sr.setColor(0.18f, 0.20f, 0.25f, 1f);
        for (float sx = layout.topDeckStartX + 420f; sx < layout.bossArenaMinX; sx += 640f) {
            sr.rect(sx, DECK_TOP_Y, 44f, 200f);
        }
        sr.rect(layout.bossArenaMinX + 95f, DECK_TOP_Y, 46f, 240f);
        sr.rect(layout.bossArenaMinX + 510f, DECK_TOP_Y, 46f, 240f);

        // Dark Intro Hallway backdrop (x = 0 .. introHallwayEndX)
        float hallEnd = layout.introHallwayEndX;
        sr.setColor(0.03f, 0.035f, 0.055f, 1f);
        sr.rect(0f, 0f, hallEnd, DECK_Y);

        // Dim flickering overhead ceiling lights in dark hallway
        for (float lx = 180f; lx < hallEnd - 80f; lx += 260f) {
            float flicker = 0.55f + 0.35f * (float) Math.sin(bgAnimTime * 5f + lx);
            sr.setColor(0.10f * flicker, 0.09f * flicker, 0.06f * flicker, 1f);
            sr.rect(lx - 26f, 14f, 52f, 146f);
            sr.setColor(0.85f * flicker, 0.68f * flicker, 0.28f * flicker, 1f);
            sr.rect(lx - 10f, 155f, 20f, 5f);
        }

        // Main battleship interior hull
        float bellyWidth = layout.upperHangarEndX;
        sr.setColor(0.11f, 0.12f, 0.16f, 1f);
        sr.rect(hallEnd, 0f, bellyWidth - hallEnd, DECK_Y);

        // Exterior armored hull below top deck
        sr.setColor(0.16f, 0.18f, 0.23f, 1f);
        sr.rect(bellyWidth, 0f, worldWidth - bellyWidth, DECK_Y);

        // Interior structural ribs & glowing amber reactor cores
        for (float rx = hallEnd + 80f; rx < bellyWidth - 40f; rx += 140f) {
            sr.setColor(0.16f, 0.18f, 0.23f, 1f);
            sr.rect(rx, 14f, 14f, 214f);
            if (rx < layout.lowerBellyEndX - 180f) {
                sr.setColor(0.75f, 0.42f, 0.14f, 1f);
                sr.rect(rx + 28f, 48f, 18f, 28f);
            }
            if (rx >= layout.lowerBellyEndX + 20f) {
                sr.setColor(0.18f, 0.21f, 0.27f, 1f);
                sr.rect(rx, 242f, 14f, 186f);
            }
        }

        // Exterior armor plating ribs below top deck
        sr.setColor(0.22f, 0.24f, 0.30f, 1f);
        for (float ax = bellyWidth + 60f; ax < worldWidth; ax += 180f) {
            sr.rect(ax, 0f, 22f, DECK_Y);
        }

        sr.end();
    }

    @Override
    public float getMinPlayerX() {
        return bossArenaLocked ? (layout.bossArenaMinX + 2f) : 0f;
    }

    @Override
    public float getMaxPlayerX() {
        return bossArenaLocked ? (layout.bossArenaMaxX - 2f) : worldWidth;
    }

    @Override
    public boolean isBossArenaLocked() { return bossArenaLocked; }
    @Override
    public boolean isInsideBossArena(float x, float y) {
        return x >= layout.bossArenaMinX && x <= layout.bossArenaMaxX && y >= DECK_Y;
    }
    public float getBossArenaMinX() { return layout.bossArenaMinX; }
    public float getBossCamX() { return layout.bossCamX; }
    public float getBossCamY() { return layout.bossCamY; }
    public float getBossZoom() { return layout.bossZoom; }
    public float getIntroHallwayEndX() { return layout.introHallwayEndX; }
    public BossPhase getBossPhase() { return bossPhase; }
    public boolean isCutsceneActive() {
        return bossPhase == BossPhase.CUTSCENE_MONOLOGUE || bossPhase == BossPhase.CUTSCENE_TURRETS_RISING;
    }
    public String getCurrentMonologueSpeaker() { return "CAPTAIN (COMMAND BRIDGE)"; }
    public String getCurrentMonologueText() {
        if (monologueIndex >= 0 && monologueIndex < CAPTAIN_MONOLOGUE.length) {
            return CAPTAIN_MONOLOGUE[monologueIndex];
        }
        return "";
    }
    public String getActiveLaughText() {
        return (bossPhase == BossPhase.CUTSCENE_TURRETS_RISING) ? "BWAAAAHAHAHA!! HAHAHAHA!!" : null;
    }
    public boolean isVulnerablePhase() { return cyclePhase == BossCyclePhase.VULNERABLE_DELAY; }
    public List<BossPart> getTurrets() { return turrets; }
    public long getRunSeed() { return layout.seed; }

    public String getSeedLabel() {
        return String.format("#%06X", layout.seed & 0xFFFFFFL);
    }

    public int getRemainingTurretCount() {
        int alive = 0;
        for (BossPart turret : turrets) {
            if (turret.isActive() && turret.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    public int getTotalTurretCount() { return turrets.size(); }
    public BossPart getCommandBridge() { return commandBridge; }
    public boolean isBossDefeated() { return bossPhase == BossPhase.DEFEATED; }
    public boolean isExitPortalActive() { return exitPortalActive; }
    public Rectangle getExitPortalBounds() { return exitPortalBounds; }
    public boolean isNearExitPortal(Player player) {
        return exitPortalActive && player != null && player.getBounds().overlaps(exitPortalBounds);
    }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (bossArenaLocked || playerX >= layout.bossArenaMinX) {
            return "Land Battleship - Bridge Boss Arena";
        }
        if (playerX < layout.introHallwayEndX && playerY < 228f) {
            return "Land Battleship - Dark Sub-Belly Corridor";
        }
        if (playerY < 228f && playerX < layout.lowerBellyEndX + 18f) {
            return "Land Battleship - Lower Engine Hold";
        } else if (playerY < DECK_Y && playerX < layout.upperHangarEndX) {
            return "Land Battleship - Upper Hangar";
        } else {
            return "Land Battleship - Open Sky Top Deck";
        }
    }
}
