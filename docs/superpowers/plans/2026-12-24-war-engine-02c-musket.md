# Step 2c: Musket Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player crafts a musket, aims, fires a bullet that flies and falls, and reloads.

**Architecture:** Ballistics are plain Java in `sim/`. `Bullets` holds the bullets of a level and tests one ray for each bullet in each tick. The client sends "fire" and "reload", and the server decides. The numbers come from a weapon data file.

**Tech Stack:** Java 25, Fabric networking, JUnit, game tests.

**Spec:** D 13.1 to 13.3 and 13.8, M 2.4.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Musket: damage 14, 1 shot, good range 60 blocks, slow reload, smoke cloud.
- Right mouse button aims, left mouse button fires, `R` reloads. No jams.
- A bullet is a record, not an entity. It hits friends. It breaks glass, but no walls.
- Hits in the protection time add together. The damage type has the tag `is_projectile` and not `bypasses_cooldown`.
- Recipes: barrel = 3 iron ingots in a line; flintlock = 1 flint, 1 iron ingot, 1 redstone; stock = 3 planks; musket = 2 barrels, 1 flintlock, 1 stock; 4 paper cartridges = 1 paper, 1 gunpowder, 1 iron nugget.

## Review Focus

- The player changes the slot, drops the musket or dies during a reload: no cartridge is lost, and the gun stays empty.
- A client sends "fire" 20 times each second: only shots of a loaded gun count.
- The bullet goes into a chunk that is not loaded: it disappears, and no chunk loads.
- `R` is also a key of a different mod or of Minecraft: the player can change it in the controls.
- The left mouse button with a musket must not break a block or hit an entity by hand.

---

### Task 1: Ballistics and weapon file

**Files:** Create `M/sim/military/gun/GunStats.java`, `Bullet.java`, `Ballistics.java`, `BulletTotals.java` (same package), `M/data/WeaponDefinitions.java`, `M/persist/WeaponCodecs.java`, `src/main/resources/data/civilizations/civ_weapon/musket.json`; tests `T/sim/military/gun/BallisticsTest.java`, `BulletTotalsTest.java`, `T/persist/WeaponCodecsTest.java`.

**Produces:**
- `record GunStats(String id, double damage, int pellets, int shots, int reloadTicks, int fireIntervalTicks, double goodRange, double speed, double gravity, double spreadAimed, double spreadHip, double recoil, double push, String ammunition, List<String> slots)`
- `record Bullet(int id, int shooterEntity, String weaponId, Vec3d position, Vec3d velocity, double travelled, int age)`
- `Ballistics.fire(GunStats, Vec3d eye, Vec3d look, boolean aimed, SplittableRandom) -> List<Bullet>`, `step(Bullet, GunStats) -> Bullet`, `damageAt(GunStats, double travelled) -> double`
- `BulletTotals.add(int targetEntity, double damage, long tick) -> double` (the total to send)
- `WeaponDefinitions.get(String) -> Optional<GunStats>`, held as `CivilizationsMod.WEAPONS`

First values for the musket file: `reloadTicks` 60, `fireIntervalTicks` 10, `speed` 6.0, `gravity` 0.03, `spreadAimed` 0.6 degrees, `spreadHip` 4 degrees, `recoil` 6, `slots` barrel, sight, stock.

- [ ] Tests: `fullDamageInTheGoodRange` (14 at 60 blocks), `halfDamageAtTwoTimesTheRange` (7 at 120, linear between), `bulletFallsAtALongDistance` (drop below 0.5 blocks at 30 blocks, above 1.5 at 60), `sameSeedGivesTheSameSpread`, `spreadStaysInItsCone`, `bulletEndsAfterFourTimesTheRange`; `twoHitsInTenTicksGiveTheTotal` (3 then 3 gives 3 then 6), `totalStartsAgainAfterTenTicks`; `musketFileLoads`, `negativeDamageIsRefused`.
- [ ] Correct the first values if a drop test fails, not the test. Commit.

### Task 2: Bullets in the world

**Files:** Create `M/military/gun/Bullets.java`, `M/military/gun/CivDamage.java`, `src/main/resources/data/civilizations/damage_type/bullet.json`, `src/main/resources/data/minecraft/tags/damage_type/is_projectile.json`, `G/military/BulletsGameTest.java`, `docs/adr/0066-bullets-are-records.md`. Modify `CivilizationsMod.java`.

**Consumes:** Task 1. **Produces:** `Bullets.of(ServerLevel)`, `void fire(LivingEntity shooter, GunStats, boolean aimed)`, `int inFlight()`; `CivDamage.bullet(ServerLevel, Entity shooter)`.

- [ ] Game tests: `bulletHitsATargetAtThirtyBlocks`; `bulletTakesTime` (no damage in the tick of the shot at 30 blocks); `bulletHitsAFriendInTheWay`; `armourDecreasesTheDamage` (full armour of 20 points, toughness 0: 6.7 within 0.1); `shieldStopsTheBullet`; `twoBulletsInOneTickBothCount`; `glassBreaksAndStoneStops`; `glassInAProtectedSettlementCostsTheUsualReputation`; `bulletEndsAtAnUnloadedChunk`.
- [ ] Each tick, test one ray from the old to the new position against blocks, then entities. Limit: 20 rays in one tick. Other bullets wait one tick. Commit.

### Task 3: The musket

**Files:** Create `M/military/gun/GunItem.java`, `GunState.java`, `GunActions.java`, `M/network/GunPayloads.java`, `C/gun/GunControls.java`, `C/gun/BulletTrails.java`, `C/gun/GunHud.java`, `C/mixin/MinecraftAttackMixin.java`, recipes in `src/main/resources/data/civilizations/recipe/`, item models, `G/military/MusketGameTest.java`. Modify `CivItems.java`, `CivKeys.java`, `CivPayloads.java`, `en_us.json`.

**Produces:**
- `record GunState(int loaded, long reloadEnds)` as a data component `civilizations:gun`
- serverbound `GunFire(boolean aimed)`, `GunReload()`; clientbound `BulletFired(Vec3 from, Vec3 velocity, float gravity, int life)`
- `GunActions.fire(ServerPlayer, boolean aimed) -> boolean`, `startReload(ServerPlayer) -> boolean`, `tick(MinecraftServer)`

- [ ] Game tests: `loadedMusketFiresOneTime`, `emptyMusketDoesNotFire`, `reloadTakesSixtyTicksAndOneCartridge`, `slotChangeStopsTheReload`, `dropStopsTheReload` and `deathStopsTheReload` (no cartridge used), `twentyFireRequestsGiveOneShot`, `reloadNeedsACartridge`, `creativeNeedsNoCartridge`, `musketDoesNotBreakBlocks`, `recipesGiveTheParts` (all five recipes).
- [ ] The cartridge goes at the end of the reload. The client shows a trail, flash, smoke cloud, sound, recoil of the camera and slower movement while it aims. Commit.

### Task 4: Feel

- [ ] Add to `docs/to-be-tested.md`: hit a target at 20, 60 and 100 blocks; see the bullet; reload; change the reload key in the controls; two players shoot at each other; the delay at 100 ms. The author decides speed, recoil and reload time. They are only in `musket.json`.
- [ ] Add `battleBullets` to the bench of plan 2a if it is merged: 20 real bullets each tick. Commit.

**Proof:** all named tests pass, and the author accepts the feel of the musket.
