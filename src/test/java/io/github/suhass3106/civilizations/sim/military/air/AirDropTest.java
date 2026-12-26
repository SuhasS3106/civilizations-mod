package io.github.suhass3106.civilizations.sim.military.air;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyLife;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.Encounters;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Wrecks;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.type.EraType;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;

class AirDropTest {
	private static final MilitaryCatalog CATALOG = BattleScene.RULES.catalog();
	private static final String PARATROOPER = "civilizations:paratrooper";
	private static final String TRANSPORT = "civilizations:transport_plane";
	private static final int FIELD = 7;
	private static final int STEP = 20;
	private static final int LONGEST = 600;
	private static final double BRIDGE = 3;
	private static final AirDrop.Ground LAND = (x, z) -> OptionalDouble.of(64);
	private static final AirDrop.Ground RIVER_WITH_A_BRIDGE = (x, z) ->
		Math.abs(z) > 20 || Math.abs(x - 1500) < BRIDGE ? OptionalDouble.of(64) : OptionalDouble.empty();
	private static final Vec3d TARGET = new Vec3d(1500, 64, 0);
	private static final RunwayPlan RUNWAY = new RunwayPlan(new Vec3d(9, 1, 8), new Vec3d(86, 1, 8),
		List.of(new Vec3d(15, 1, 29), new Vec3d(28, 1, 29)));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom own = scene.kingdom("Own", 40);
	private final Kingdom enemy = scene.kingdom("Enemy", 20);
	private final Village home = scene.capital(own);
	private final Army army = army(own, home, 2, 10, PARATROOPER, middle(home));
	private long tick;

	AirDropTest() {
		Pos origin = new Pos(home.centre.x() + FIELD, 64, 20);
		home.buildings.add(new Building(FIELD, "civilizations:house", 1, origin, 0, Set.of(origin), 0, 0));
		home.buildingEffects.put(FIELD, Effects.NONE.with(Works.airfield(RUNWAY)));
		Citizen pilot = home.citizens.getLast();
		pilot.job = Job.STAFF;
		pilot.workplaceId = FIELD;
		home.stockpile = new Stockpile(100_000);
		home.stockpile.add(Goods.FUEL, 1000);
		home.stockpile.add(Goods.LIGHT_AMMUNITION, 1000);
		home.food = 500;
		Wars.declare(state, own, enemy, "test", 0);
	}

	private static Vec3d middle(Village village) {
		return new Vec3d(village.centre.x(), 64, 0);
	}

	private Army army(Kingdom kingdom, Village from, int squads, int soldiers, String unit, Vec3d place) {
		Army made = Armies.create(state, kingdom.id, "Army of " + kingdom.name);
		made.homeVillageId = from.id;
		made.supplyDays = 1;
		for (int i = 0; i < squads; i++) {
			Squad squad = Armies.addSquad(state, made, unit, place);
			from.citizens.stream().filter(Citizen::civilianAdult).filter(c -> c.job != Job.STAFF).limit(soldiers).toList()
				.forEach(c -> Armies.enlist(state, squad.id, new SoldierId(from.id, c.id), unit).orElseThrow());
			squad.members.forEach(soldier -> {
				soldier.position = place;
				soldier.combat = CATALOG.combat(unit);
				soldier.ammunition = 160;
			});
		}
		return made;
	}

	private Craft plane() {
		Craft craft = new Craft(state.military.newId(), TRANSPORT, TRANSPORT, own.id, CraftMotion.at(middle(home), 0));
		craft.homeVillageId = home.id;
		state.military.crafts.add(craft);
		return craft;
	}

	private Optional<String> drop(AirDrop.Ground ground) {
		return AirDrop.order(state, CATALOG, army, TARGET, ground, tick);
	}

	private void step() {
		tick += STEP;
		state.lastTick = tick;
		ArmyLife.step(state, BattleScene.RULES, tick, STEP);
		Encounters.step(state, BattleScene.RULES, CATALOG.era(EraType.START).garrison(), tick / STEP);
		Battles.advance(state, BattleScene.RULES, tick / STEP);
	}

	private void stepUntil(BooleanSupplier done) {
		for (int i = 0; i < LONGEST && !done.getAsBoolean(); i++) {
			step();
		}
		assertTrue(done.getAsBoolean());
	}

	private List<Soldier> soldiers() {
		return army.squads.stream().flatMap(squad -> squad.members.stream()).toList();
	}

	private boolean falls() {
		return army.squads.stream().anyMatch(Squad::falls);
	}

	private double highest() {
		return soldiers().stream().mapToDouble(soldier -> soldier.position.y()).max().orElseThrow();
	}

	@Test
	void soldiersFallSlowly() {
		plane();
		assertEquals(Optional.empty(), drop(LAND));
		step();
		assertTrue(army.squads.stream().allMatch(squad -> squad.aboard));
		stepUntil(this::falls);
		int steps = 0;
		while (falls()) {
			double before = highest();
			step();
			steps++;
			assertTrue(before - highest() <= Fall.SPEED * STEP + 0.01, "falls " + (before - highest()));
		}
		assertEquals(Fall.HEIGHT / Fall.SPEED / STEP, steps, 1);
		assertEquals(64, highest(), 0.01);
	}

	@Test
	void noSoldierLandsInWaterOrLava() {
		List<Vec3d> places = AirDrop.places(RIVER_WITH_A_BRIDGE, TARGET, 40);
		assertEquals(40, places.size());
		assertTrue(places.stream().allMatch(place -> RIVER_WITH_A_BRIDGE.dry(place.x(), place.z()).isPresent()));
		assertEquals(40, Set.copyOf(places).size());
		plane();
		assertEquals(Optional.of(AirDrop.NO_DRY_PLACE), drop((x, z) -> OptionalDouble.empty()));
		assertTrue(state.military.crafts.stream().allMatch(craft -> craft.mission == null));
	}

	@Test
	void soldiersMeetAfterTheLanding() {
		plane();
		drop(LAND);
		stepUntil(this::falls);
		stepUntil(() -> army.squads.stream().allMatch(squad -> squad.fall == null));
		assertTrue(soldiers().stream()
			.allMatch(soldier -> soldier.position.subtract(TARGET).horizontalLength() <= AirDrop.MEETING + 6));
		assertTrue(army.squads.stream().allMatch(squad -> squad.order.type().equals(Order.HOLD)));
		assertFalse(army.isInTheAir());
	}

	@Test
	void dropOverAnAllyIsRefused() {
		plane();
		Kingdom friend = scene.kingdom("Friend", 4);
		Village town = scene.capital(friend);
		town.centre = new Pos(1500, 64, 0);
		town.buildRadius = 48;
		assertEquals(Optional.of(AirDrop.OVER_AN_ALLY), drop(LAND));
		Wars.declare(state, own, friend, "test", 0);
		assertEquals(Optional.empty(), drop(LAND));
	}

	@Test
	void onlyParatroopersJump() {
		plane();
		army.squads.getFirst().unitId = "civilizations:assault_infantry";
		assertEquals(Optional.of(AirDrop.NOT_PARATROOPERS), drop(LAND));
	}

	@Test
	void eachSoldierNeedsASeat() {
		Squad third = Armies.addSquad(state, army, PARATROOPER, middle(home));
		home.citizens.stream().filter(Citizen::civilianAdult).filter(c -> c.job != Job.STAFF).limit(10).toList()
			.forEach(c -> Armies.enlist(state, third.id, new SoldierId(home.id, c.id), PARATROOPER).orElseThrow());
		third.members.forEach(soldier -> soldier.position = middle(home));
		plane();
		assertEquals(Optional.of(AirDrop.NO_PLANE), drop(LAND));
		plane();
		assertEquals(Optional.empty(), drop(LAND));
	}

	@Test
	void armyInTheAirTakesNoOtherOrder() {
		plane();
		drop(LAND);
		step();
		assertEquals(Optional.of(AirDrop.BUSY), drop(LAND));
		March march = March.straight(middle(home), TARGET, 1);
		assertFalse(Marches.start(state, army.id, march, Order.Giver.king(own.id)));
	}

	@Test
	void lostAircraftLosesItsSoldiers() {
		Craft plane = plane();
		drop(LAND);
		step();
		Wrecks.destroy(state, CATALOG.unit(TRANSPORT).orElseThrow(), plane, () -> true);
		assertTrue(soldiers().stream().allMatch(soldier -> soldier.state == SoldierState.DEAD));
		assertEquals(20, home.citizens.stream().filter(citizen -> citizen.dead).count());
	}

	@Test
	void damagedRunwayStopsTheDrop() {
		plane();
		home.buildingEffects.remove(FIELD);
		assertEquals(Optional.of(AirDrop.NO_PLANE), drop(LAND));
	}

	@Test
	void paratroopersTakeABridge() {
		Army guards = army(enemy, scene.capital(enemy), 1, 5, ArmyScene.SWORDSMAN, TARGET);
		guards.squads.getFirst().order = Order.of(Order.HOLD, new OrderTarget.Place(TARGET), Order.Giver.king(enemy.id), 0);
		plane();
		assertEquals(Optional.empty(), drop(RIVER_WITH_A_BRIDGE));
		stepUntil(() -> !state.military.battles.isEmpty());
		stepUntil(() -> state.military.battles.isEmpty());
		List<Soldier> alive = soldiers().stream().filter(soldier -> soldier.state != SoldierState.DEAD).toList();
		assertTrue(alive.size() >= 15, "left " + alive.size());
		assertTrue(alive.stream()
			.allMatch(soldier -> soldier.position.subtract(TARGET).horizontalLength() <= AirDrop.RADIUS));
		long left = state.military.armies.stream().filter(other -> other.kingdomId == enemy.id)
			.flatMap(other -> other.squads.stream()).flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state != SoldierState.DEAD)
			.filter(soldier -> soldier.position.subtract(TARGET).horizontalLength() <= BRIDGE).count();
		assertEquals(0, left);
	}

	@Test
	void supplyDropFeedsThem() {
		Craft plane = plane();
		soldiers().forEach(soldier -> soldier.position = TARGET);
		army.supplyDays = 0;
		army.hungryTicks = 5000;
		assertEquals(Optional.empty(), AirDrop.feed(state, CATALOG, army, tick));
		stepUntil(() -> plane.mission.cargo() == 0);
		assertTrue(army.supplyDays > 0.9, "days " + army.supplyDays);
		assertTrue(army.hungryTicks < 5000);
		stepUntil(() -> plane.mission == null);
		assertTrue(home.food >= 470 && home.food < 500, "food " + home.food);
	}

	@Test
	void dropWorksFarFromAPlayer() {
		Craft plane = plane();
		drop(LAND);
		assertNotNull(plane.mission);
		stepUntil(() -> plane.mission == null);
		assertTrue(state.military.crafts.contains(plane));
		assertEquals(20, soldiers().size());
		assertTrue(soldiers().stream().allMatch(soldier -> soldier.position.subtract(TARGET).length() < 64));
		army.squads.forEach(squad -> assertNull(squad.fall));
	}

	@Test
	void fallSurvivesACopy() {
		plane();
		drop(LAND);
		stepUntil(this::falls);
		assertEquals(army, army.copy());
		assertNotNull(army.copy().squads.getFirst().fall);
	}
}
