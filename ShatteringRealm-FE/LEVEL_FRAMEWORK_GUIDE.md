# Shattering Realm — Level & Boss Framework Guide

> **For Teammates & AI Assistants (Antigravity, Cursor, Copilot, Claude, etc.):**  
> Use **`BattleshipBossWorld`** (`world/levels/BattleshipBossWorld.java`) as the **reference implementation** whenever building a new Realm, Boss Arena, Enemy, or Hazard. Follow the architecture below so every level plugs seamlessly into `GameScreen`, `Player`, `ProjectileManager`, and `GameSettings`.

---

## 1. Architecture Overview (Core Classes)

All frontend code lives under `ShatteringRealm-FE/core/src/main/java/com/shatteringrealm/game/`:

| Package / Class | Role |
|---|---|
| `world/GameWorld.java` | Base class for all levels. Owns `platforms` (`Platform` & `MovingPlatform`), `combatTargets`, `hazards`, `jumpPads`, `healthOrbs`, and `enemies`. |
| `world/levels/TrainingRoomWorld.java` | Starter hub: Weapon Selection pedestals + Training Dummies + Portal (opens Difficulty select → enters Level 1). |
| `world/levels/BattleshipBossWorld.java` | **Reference Boss Realm**: Dark intro hallway, modular randomized sectors, mid-boss Gatekeeper, Top Deck artillery, Captain cutscene, and zoomed-out Boss Arena. |
| `world/generation/` | `ShipModule` + `BattleshipModuleLibrary` + `BattleshipLevelGenerator`: modular room-chunk pattern for replayable layouts without altering sprites. |
| `entities/CombatTarget.java` | Base class for any hittable entity (`Enemy`, `BattleshipPart`, `ExplosiveBarrel`, `TrainingDummy`). Handles `receiveHit(int)`, hit flash, shake, invulnerability, and HP bars. |
| `entities/enemies/Enemy.java` & `EnemyFactory.java` | Standard & Elite enemy behavior + Factory instantiation. |
| `entities/bosses/BattleshipPart.java` | Example multi-part boss structure with `INACTIVE` (invulnerable), `FIRING`, and `VULNERABLE` (`1.5x` damage) states + Phase 2 attacks. |
| `entities/hazards/` | Reusable `TimedHazard` (steam/laser), `JumpPad`, `ExplosiveBarrel` (barrel / `+25 HP` ordnance crate), `DeckArtilleryStrike`. |
| `systems/ProjectileManager.java` | Object Pool for all player & enemy projectiles. **Always pass `owner = this`** on enemy projectiles so the War Axe's **Perfect Parry** reflects shots straight back at the sender! |
| `systems/GameSettings.java` | Shared Singleton (`audioVolume`, `brightness`, `Difficulty`, keybindings). |
| `ui/screens/GameScreen.java` | Main game loop, camera follow/lock/zoom/shake, hitstop, combat hit resolution, HUD, Pause, Game Over, and Stage Clear overlays. |

---

## 2. How to Create a New Realm / Level

1. **Create a new class** in `world/levels/`, e.g. `MyRealmWorld extends GameWorld`.
2. **Initialize bounds & spawn** in the constructor:
   - Clear `platforms`, `combatTargets`, `hazards`, `jumpPads`, `healthOrbs`, `enemies`.
   - Set `worldWidth`, `worldHeight`, `groundY`, `spawnX`, `spawnY`.
3. **Add geometry & entities** (either directly or using a modular generator like `BattleshipLevelGenerator`):
   - **Solid floor/wall:** `platforms.add(new Platform(x, y, w, h, false))`
   - **One-way jump-through platform (`Ctrl + Down` drops through):** `platforms.add(new Platform(x, y, w, h, true))`
   - **Moving platform / lift:** `platforms.add(new MovingPlatform(x1, y1, x2, y2, w, h, speed))`
   - **Jump pad:** `jumpPads.add(new JumpPad(x, y, launchVelocity))`
   - **Timed hazard:** `hazards.add(new TimedHazard(x, y, w, h, HazardType.LASER_GRID, phaseOffset))`
   - **Destructibles:** `combatTargets.add(new ExplosiveBarrel(x, y, CrateType.ORDNANCE_CRATE))`
   - **Enemies:** register in **both** `enemies` and `combatTargets` so AI updates AND player weapons can hit them!
4. **Override `renderBackground(...)` and `getZoneName(playerX, playerY)`** to give your realm its own color palette, sky/cave/castle backdrop, and zone labels.
5. **Register the level in `GameScreen.LevelType`** (and hook up portal / next-level transition in `GameScreen.java`).

---

## 3. Recommended Pattern: Modular Procedural Rooms (Like `BattleshipModuleLibrary`)

Instead of hardcoding one static 10,000-unit map, split your realm into **fixed-width room chunks** (e.g., `760f` wide) implementing a module interface like `ShipModule`:
- Keep `x + 0..35` and `x + width - 35..width` clear so any two modules connect cleanly without blocking the player.
- Keep vertical jumps `<= 62` world units (Player max jump is `~88` units), or place a `JumpPad` / `MovingPlatform`.
- Shuffle modules with a seeded `Random` per run and stitch them between fixed anchor rooms (Entry Hall → Sector 1 → Mid-Boss → Sector 2 → Boss Arena).
- **Textures stay 100% compatible:** when Piskel sprites are added later, tiles and entities draw relative to their own coordinates, so shuffling rooms never breaks art assets.

---

## 4. Built-in Combat & Boss Mechanics to Reuse

- **Player Survivability:** `150 HP`, centered `8x16` bullet-hell hurtbox, `1.15s` post-hit i-frames, `2.5s` cooldown Roll with i-frames, and Dash (`dashGrantsIFrames` flag ready for buffs).
- **War Axe Perfect Parry:** Always set `owner = this` and `parryable = true` on enemy projectiles when spawning via `projectileManager.spawnCustom(...)` so Perfect Parry reflects 100% of projectile damage back at that enemy/boss part.
- **Difficulty Scaling:** Read `GameSettings.getInstance().getDifficulty()` (`EASY`, `NORMAL`, `HARD`) to adjust enemy/boss attack speed, pattern density, or active boss phase count.
- **Boss Arena Lock & Cutscene:** Override `getMinPlayerX()` / `getMaxPlayerX()` to lock the player inside a fixed arena, expose camera target + zoom to `GameScreen`, and use an intro/death phase enum before setting `isBossDefeated() == true` so `GameScreen` plays your cutscene & escape sequence cleanly before showing `STAGE_CLEAR`.

---

## 5. Collaboration Rules (Avoiding Merge Conflicts)

- **Safe to create without conflicts:** New classes inside `world/levels/`, `world/generation/`, `entities/enemies/`, `entities/bosses/`.
- **Coordinate before editing:** `GameScreen.java`, `Player.java`, `GameWorld.java`, `InputHandler.java`, `GameSettings.java`.

### Quick Prompt Template for Teammates' AI Assistants
> *"Read `ShatteringRealm-FE/LEVEL_FRAMEWORK_GUIDE.md` and use `BattleshipBossWorld.java`, `BattleshipLevelGenerator.java`, and `BattleshipModuleLibrary.java` as the reference architecture. Help me build a new Realm called `[Realm Name]` with `[biome theme]`, `[unique enemies/hazards]`, and `[boss mechanics]`, keeping all shared `GameWorld` / `CombatTarget` / `ProjectileManager` contracts intact."*
