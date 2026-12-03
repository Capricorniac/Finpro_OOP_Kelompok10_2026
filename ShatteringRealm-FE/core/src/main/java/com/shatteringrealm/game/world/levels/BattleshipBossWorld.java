package com.shatteringrealm.game.world.levels;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.shatteringrealm.game.entities.bosses.BattleshipPart;
import com.shatteringrealm.game.world.GameWorld;
import java.util.ArrayList;
import java.util.List;

/**
 * Level 1 — Giga Land Battleship (Continuous Layout: Option B).
 *
 * <p>Progression:</p>
 * <ol>
 *   <li>Lower Belly — Engine &amp; Cargo Hold (x = 0..1100, y = 0..228)</li>
 *   <li>Vertical Shaft &amp; Upper Belly Hangar (x = 960..1670, y = 228..428)</li>
 *   <li>Open Sky Top Deck — Side-scrolling approach (x = 1670..2400, y = 428+)</li>
 *   <li>Superstructure Boss Arena — 5 Destructible Turrets + Shielded Command Bridge (x = 2400..3400)</li>
 * </ol>
 *
 * <p>The Command Bridge stays invulnerable until every Turret is destroyed.</p>
 */
public class BattleshipBossWorld extends GameWorld {

    public static final float DECK_Y = 428f;
    public static final float DECK_TOP_Y = 442f;

    private final List<BattleshipPart> turrets = new ArrayList<>();
    private final BattleshipPart commandBridge;

    public BattleshipBossWorld() {
        platforms.clear();
        combatTargets.clear();

        this.worldWidth = 3400f;
        this.worldHeight = 760f;
        this.groundY = 0f;
        this.spawnX = 60f;
        this.spawnY = 14f;

        // ── 1. LOWER BELLY — ENGINE & CARGO HOLD (x = 0..1100) ───────
        // Main hull bottom floor
        platforms.add(new Platform(0f, 0f, worldWidth, 14f, false));
        // Solid bulkhead ceiling separating Lower Belly from Upper Belly (open shaft at x = 960..1100)
        platforms.add(new Platform(0f, 228f, 960f, 14f, false));
        // Solid right wall at end of Lower Belly (stops at y = 242 so shaft opens into Upper Belly)
        platforms.add(new Platform(1100f, 14f, 18f, 228f, false));

        // Cargo crates & reactor blocks (solid obstacles)
        platforms.add(new Platform(220f, 14f, 36f, 36f, false));
        platforms.add(new Platform(470f, 14f, 42f, 46f, false));
        platforms.add(new Platform(740f, 14f, 36f, 36f, false));

        // Engine room catwalks (one-way jump-through)
        platforms.add(new Platform(155f, 72f, 115f, 10f, true));
        platforms.add(new Platform(330f, 126f, 120f, 10f, true));
        platforms.add(new Platform(520f, 78f, 110f, 10f, true));
        platforms.add(new Platform(650f, 140f, 130f, 10f, true));
        platforms.add(new Platform(815f, 182f, 115f, 10f, true));

        // ── 2. VERTICAL SHAFT & UPPER BELLY HANGAR (x = 960..1670) ───
        // Solid left wall of upper hangar (forces climbing upward in shaft)
        platforms.add(new Platform(944f, 242f, 16f, 186f, false));
        // Climb shaft staggered steel grates (one-way)
        platforms.add(new Platform(985f, 68f, 95f, 10f, true));
        platforms.add(new Platform(985f, 128f, 95f, 10f, true));
        platforms.add(new Platform(985f, 188f, 95f, 10f, true));
        platforms.add(new Platform(985f, 248f, 115f, 10f, true));

        // Upper Belly floor & armored hull roof (open hatch at x = 1550..1670)
        platforms.add(new Platform(1100f, 228f, 570f, 14f, false));
        platforms.add(new Platform(0f, DECK_Y, 1550f, 14f, false));
        // Right bulkhead closing the belly (forces exiting upward through Top Deck Hatch)
        platforms.add(new Platform(1670f, 14f, 24f, 428f, false));

        // Upper Belly crates & catwalks leading to hatch
        platforms.add(new Platform(1260f, 242f, 40f, 38f, false));
        platforms.add(new Platform(1450f, 242f, 44f, 44f, false));
        platforms.add(new Platform(1160f, 294f, 120f, 10f, true));
        platforms.add(new Platform(1330f, 344f, 130f, 10f, true));
        platforms.add(new Platform(1490f, 388f, 95f, 10f, true));

        // One-way hatch grating onto the Open Sky Top Deck
        platforms.add(new Platform(1550f, DECK_Y + 2f, 120f, 10f, true));
        // Bow bulkhead stop on top deck (left of hatch) so focus stays eastward
        platforms.add(new Platform(1360f, DECK_TOP_Y, 20f, 48f, false));

        // ── 3. OPEN SKY TOP DECK — APPROACH (x = 1670..2400) ──────────
        platforms.add(new Platform(1670f, DECK_Y, 1730f, 14f, false));

        // Blast shields on deck (solid)
        platforms.add(new Platform(1840f, DECK_TOP_Y, 22f, 32f, false));
        platforms.add(new Platform(2080f, DECK_TOP_Y, 22f, 38f, false));
        platforms.add(new Platform(2290f, DECK_TOP_Y, 24f, 34f, false));

        // Radar & deck gantries (one-way)
        platforms.add(new Platform(1760f, 496f, 120f, 10f, true));
        platforms.add(new Platform(1940f, 548f, 130f, 10f, true));
        platforms.add(new Platform(2140f, 496f, 120f, 10f, true));
        platforms.add(new Platform(2270f, 554f, 110f, 10f, true));

        // ── 4. SUPERSTRUCTURE & BOSS ARENA (x = 2400..3400) ──────────
        // Accessible one-way superstructure catwalks around turrets & bridge
        platforms.add(new Platform(2500f, 498f, 90f, 10f, true));
        platforms.add(new Platform(2615f, 498f, 110f, 10f, true));   // holds Forward AA Battery
        platforms.add(new Platform(2745f, 498f, 105f, 10f, true));
        platforms.add(new Platform(2780f, 556f, 115f, 10f, true));   // holds Upper Railgun Turret
        platforms.add(new Platform(2935f, 498f, 115f, 10f, true));   // holds Aft Heavy Cannon
        platforms.add(new Platform(3065f, 556f, 105f, 10f, true));   // holds Bridge Flak Turret

        // Command Bridge armored base + melee attack balconies right in front of the bridge
        platforms.add(new Platform(3225f, DECK_TOP_Y, 165f, 68f, false));
        platforms.add(new Platform(3145f, 510f, 80f, 10f, true));
        platforms.add(new Platform(3160f, 566f, 70f, 10f, true));

        // 5 Destructible Turrets
        addTurret(new BattleshipPart(2470f, DECK_TOP_Y, 38f, 24f, 80,
            "Bow Twin Turret", BattleshipPart.PartType.TURRET, true));
        addTurret(new BattleshipPart(2645f, 508f, 34f, 22f, 70,
            "Forward AA Battery", BattleshipPart.PartType.TURRET, true));
        addTurret(new BattleshipPart(2810f, 566f, 42f, 26f, 100,
            "Upper Railgun Turret", BattleshipPart.PartType.TURRET, true));
        addTurret(new BattleshipPart(2965f, 508f, 38f, 24f, 90,
            "Aft Heavy Cannon", BattleshipPart.PartType.TURRET, true));
        addTurret(new BattleshipPart(3095f, 566f, 34f, 22f, 80,
            "Bridge Flak Turret", BattleshipPart.PartType.TURRET, true));

        // Command Bridge (invulnerable until all 5 turrets are destroyed)
        commandBridge = new BattleshipPart(3255f, 510f, 76f, 96f, 200,
            "Command Bridge", BattleshipPart.PartType.COMMAND_BRIDGE, true);
        combatTargets.add(commandBridge);
    }

    private void addTurret(BattleshipPart turret) {
        turrets.add(turret);
        combatTargets.add(turret);
    }

    @Override
    public void update(float dt) {
        super.update(dt);
        // Shield rule: Command Bridge can only be damaged after all turrets are destroyed
        commandBridge.setInvulnerable(getRemainingTurretCount() > 0);
    }

    @Override
    public void renderBackground(ShapeRenderer sr, float camX, float camY, float viewW, float viewH) {
        sr.begin(ShapeRenderer.ShapeType.Filled);

        // 1. Open Sky backdrop above DECK_Y (visible once climbing to Top Deck)
        sr.setColor(0.24f, 0.34f, 0.48f, 1f);
        sr.rect(0f, DECK_Y, worldWidth, worldHeight - DECK_Y);

        sr.setColor(0.32f, 0.44f, 0.60f, 1f);
        sr.rect(0f, DECK_Y + 95f, worldWidth, worldHeight - (DECK_Y + 95f));

        // Distant overcast cloud bands
        sr.setColor(0.45f, 0.54f, 0.68f, 1f);
        for (float cx = 1350f; cx < worldWidth; cx += 260f) {
            sr.rect(cx, DECK_Y + 145f, 120f, 18f);
            sr.rect(cx + 45f, DECK_Y + 162f, 75f, 14f);
        }

        // Rising smoke plumes behind superstructure
        sr.setColor(0.18f, 0.20f, 0.25f, 1f);
        sr.rect(2540f, DECK_TOP_Y, 44f, 190f);
        sr.rect(2565f, DECK_TOP_Y + 160f, 75f, 45f);
        sr.rect(3010f, DECK_TOP_Y, 52f, 220f);
        sr.rect(3045f, DECK_TOP_Y + 185f, 90f, 50f);

        // 2. Massive battleship armored hull interior backdrop (below DECK_Y)
        sr.setColor(0.11f, 0.12f, 0.16f, 1f);
        sr.rect(0f, 0f, 1694f, DECK_Y);

        // Sloped exterior armored hull below top deck (x = 1694..3400)
        sr.setColor(0.16f, 0.18f, 0.23f, 1f);
        sr.rect(1694f, 0f, worldWidth - 1694f, DECK_Y);

        // Interior structural ribs and glowing amber engine cores inside the ship belly
        for (float rx = 80f; rx < 1640f; rx += 140f) {
            sr.setColor(0.16f, 0.18f, 0.23f, 1f);
            sr.rect(rx, 14f, 14f, 214f);
            if (rx < 920f) {
                sr.setColor(0.75f, 0.42f, 0.14f, 1f);
                sr.rect(rx + 28f, 48f, 18f, 28f);
            }
            if (rx >= 1120f && rx < 1560f) {
                sr.setColor(0.18f, 0.21f, 0.27f, 1f);
                sr.rect(rx, 242f, 14f, 186f);
            }
        }

        // Exterior armor plating ribs below the top deck
        sr.setColor(0.22f, 0.24f, 0.30f, 1f);
        for (float ax = 1750f; ax < worldWidth; ax += 180f) {
            sr.rect(ax, 0f, 22f, DECK_Y);
        }

        sr.end();
    }

    public int getRemainingTurretCount() {
        int alive = 0;
        for (BattleshipPart turret : turrets) {
            if (turret.isActive() && turret.isAlive()) {
                alive++;
            }
        }
        return alive;
    }

    public int getTotalTurretCount() {
        return turrets.size();
    }

    public BattleshipPart getCommandBridge() {
        return commandBridge;
    }

    public boolean isBossDefeated() {
        return commandBridge != null && commandBridge.isDestroyed();
    }

    @Override
    public String getZoneName(float playerX, float playerY) {
        if (playerY < 228f) {
            return "Land Battleship - Lower Belly";
        } else if (playerY < DECK_Y && playerX < 1675f) {
            return "Land Battleship - Upper Hangar";
        } else if (playerX < 2400f) {
            return "Land Battleship - Top Deck";
        } else {
            return "Land Battleship - Boss Superstructure";
        }
    }
}
