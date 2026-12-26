package io.github.suhass3106.civilizations.sim.kingdom.war;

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
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Stockpile;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.ArmyLife;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Recruitment;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Training;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.air.KingAir;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.battle.BattleRules;
import io.github.suhass3106.civilizations.sim.military.battle.BattleScene;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.TestSea;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.RoutePlanner;
import io.github.suhass3106.civilizations.sim.military.news.PlayerPlaces;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class KingDomainsTest {
	private static final BattleRules RULES = BattleScene.RULES;
	private static final MilitaryCatalog CATALOG = RULES.catalog();
	private static final String RIFLEMAN = "civilizations:rifleman";
	private static final String PARATROOPER = "civilizations:paratrooper";
	private static final String TANK = "civilizations:tank";
	private static final String CRUISER = "civilizations:cruiser";
	private static final String LANDING_SHIP = "civilizations:landing_ship";
	private static final String FIGHTER = "civilizations:fighter";
	private static final String BOMBER = "civilizations:bomber";
	private static final String TRANSPORT = "civilizations:transport_plane";
	private static final TestSea TWO_COASTS = new TestSea((x, z) -> x > 1400 && x < 1800 ? 40 : 70);
	private static final Vec3d SHIP = new Vec3d(1430, 63, 8);
	private static final int FIELD = 7;
	private static final int STEP = 20;
	private static final long DAY = 24_000;
	private static final RunwayPlan RUNWAY = new RunwayPlan(new Vec3d(9, 1, 8), new Vec3d(86, 1, 8),
		List.of(new Vec3d(15, 1, 29), new Vec3d(28, 1, 29)));

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom arden = scene.kingdom("Arden", 200);
	private final Kingdom brenn = scene.kingdom("Brenn", 60);
	private final Village home = scene.capital(arden);
	private final Village target = scene.capital(brenn);
	private long tick;

	static final class LandAndSea implements RoutePlanner {
		@Override
		public void plan(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<March> then) {
			then.accept(March.straight(from, to, 1));
		}

		@Override
		public void planAttack(CivWorldState state, Army army, Vec3d from, Vec3d to, Village town, Consumer<March> byLand,
				Consumer<Optional<Landing>> bySea) {
			boolean hasShips = army.squads.stream().anyMatch(squad -> squad.unitId.equals(CRUISER));
			if (hasShips) {
				bySea.accept(Landing.plan(state, CATALOG, TWO_COASTS, army.id, town));
			} else {
				plan(state, army, from, to, byLand);
			}
		}

		@Override
		public Optional<AirDrop.Ground> ground() {
			return Optional.of((x, z) -> OptionalDouble.of(64));
		}
	}

	private Army army(String unit, int soldiers) {
		Army army = Armies.create(state, arden.id, unit);
		army.homeVillageId = home.id;
		for (int left = soldiers; left > 0; left -= Squad.MAX_SOLDIERS) {
			squad(army, unit, Math.min(left, Squad.MAX_SOLDIERS));
		}
		return army;
	}

	private Squad squad(Army army, String unit, int soldiers) {
		Squad squad = Armies.addSquad(state, army, unit, TownHallClock.hallPlace(home));
		for (Citizen citizen : home.citizens.stream().filter(Citizen::civilianAdult).filter(c -> c.job != Job.STAFF)
				.limit(soldiers).toList()) {
			Armies.enlist(state, squad.id, new SoldierId(home.id, citizen.id), unit).orElseThrow().position =
				TownHallClock.hallPlace(home);
		}
		return squad;
	}

	private Craft craft(Kingdom kingdom, String unit, Vec3d place) {
		Craft craft = new Craft(state.military.newId(), unit, unit, kingdom.id, CraftMotion.at(place, 0));
		craft.homeVillageId = kingdom.capitalId;
		craft.heavyAmmunition = 40;
		craft.fuel = CATALOG.unit(unit).orElseThrow().supply().tank();
		state.military.crafts.add(craft);
		return craft;
	}

	private Craft aircraft(Kingdom kingdom, String unit) {
		return craft(kingdom, unit, TownHallClock.hallPlace(scene.capital(kingdom)));
	}

	private void ship(Army army, String unit) {
		squad(army, unit, CATALOG.unit(unit).orElseThrow().crew().seats().size());
		craft(arden, unit, SHIP);
	}

	static void airfield(Village village) {
		Pos origin = new Pos(village.centre.x() + FIELD, 64, 20);
		village.buildings.add(new Building(FIELD, "civilizations:house", 1, origin, 0, Set.of(origin), 0, 0));
		village.buildingEffects.put(FIELD, Effects.workshop(1, 0).with(Works.airfield(RUNWAY)));
		Citizen pilot = village.citizens.getLast();
		pilot.job = Job.STAFF;
		pilot.workplaceId = FIELD;
		village.stockpile = new Stockpile(100_000);
		village.stockpile.add(Goods.FUEL, 5000);
		village.stockpile.add(Goods.LIGHT_AMMUNITION, 5000);
		village.stockpile.add(Goods.HEAVY_AMMUNITION, 5000);
		village.food = 500;
	}

	private void day() {
		ArmyLife.daily(state, RULES, tick);
		KingWar.daily(state, SimConfig.defaults(), CATALOG, TopicTree.EMPTY, PlayerPlaces.NOBODY, new LandAndSea(),
			tick / DAY);
	}

	private void step() {
		tick += STEP;
		state.lastTick = tick;
		ArmyLife.step(state, RULES, tick, STEP);
	}

	private void war() {
		Wars.declare(state, arden, brenn, "test", 0);
	}

	@Test
	void kingUsesAllItsDomains() {
		airfield(home);
		war();
		Army land = army(RIFLEMAN, 36);
		Craft tank = craft(arden, TANK, TownHallClock.hallPlace(home));
		squad(land, TANK, 3).members.forEach(soldier -> Crew.board(state, CATALOG, tank.id, soldier.id));
		Army paratroopers = army(PARATROOPER, 12);
		Army fleet = army(RIFLEMAN, 24);
		ship(fleet, CRUISER);
		ship(fleet, LANDING_SHIP);
		Craft fighter = aircraft(arden, FIGHTER);
		Craft bomber = aircraft(arden, BOMBER);
		Craft transport = aircraft(arden, TRANSPORT);
		day();
		assertNotNull(land.march, "the soldiers and the tank march");
		assertNotNull(fleet.landing, "the fleet starts a landing");
		assertEquals(Mission.Kind.DROP, transport.mission.kind());
		assertEquals(paratroopers.id, transport.mission.drop().armyId());
		assertEquals(Mission.Kind.PATROL, fighter.mission.kind());
		assertNull(bomber.mission, "the bomber waits for the fighter");
	}

	@Test
	void kingWinsTheAirBeforeABombing() {
		airfield(home);
		airfield(target);
		war();
		Craft fighter = aircraft(arden, FIGHTER);
		Craft bomber = aircraft(arden, BOMBER);
		Craft defender = aircraft(brenn, FIGHTER);
		day();
		assertEquals(Mission.Kind.PATROL, fighter.mission.kind());
		assertNull(bomber.mission);
		fliesOverTheTarget(fighter);
		fliesOverTheTarget(defender);
		KingAir.step(state, CATALOG, 0, STEP);
		assertNull(bomber.mission, "an enemy fighter is near the target");
		state.military.crafts.remove(defender);
		KingAir.step(state, CATALOG, 0, STEP);
		assertEquals(Mission.Kind.STRIKE, bomber.mission.kind());
	}

	@Test
	void bomberFollowsTheFighterInARealFlight() {
		airfield(home);
		war();
		aircraft(arden, FIGHTER);
		Craft bomber = aircraft(arden, BOMBER);
		day();
		for (int i = 0; i < 1200 && bomber.mission == null; i++) {
			step();
		}
		assertNotNull(bomber.mission);
	}

	private void fliesOverTheTarget(Craft craft) {
		craft.mission = craft.mission.now(Manoeuvre.CRUISE);
		craft.motion = CraftMotion.at(TownHallClock.hallPlace(target).add(new Vec3d(0, 90, 0)), 0);
	}

	@Test
	void kingWithoutFightersBombsAtOnce() {
		airfield(home);
		war();
		Craft bomber = aircraft(arden, BOMBER);
		day();
		assertEquals(Mission.Kind.STRIKE, bomber.mission.kind());
	}

	@Test
	void eraTwoKingAvoidsOpenBattle() {
		arden.era = "gunpowder";
		brenn.era = "gunpowder";
		Army army = army(RIFLEMAN, 24);
		Army enemy = Armies.create(state, brenn.id, "Defenders");
		Squad defenders = Armies.addSquad(state, enemy, RIFLEMAN, TownHallClock.hallPlace(target));
		target.citizens.stream().filter(Citizen::civilianAdult).limit(12).toList().forEach(citizen ->
			Armies.enlist(state, defenders.id, new SoldierId(target.id, citizen.id), RIFLEMAN).orElseThrow().position =
				TownHallClock.hallPlace(target));
		war();
		day();
		assertNotNull(army.march, "it attacks a kingdom of its own era");
		army.march = null;
		brenn.era = "machine";
		day();
		assertNull(army.march, "it stays at home against a kingdom of a later era");
	}

	@Test
	void eraTwoKingStartsNoWarAgainstALaterEra() {
		arden.era = "gunpowder";
		brenn.era = "machine";
		army(RIFLEMAN, 24);
		Army enemy = Armies.create(state, brenn.id, "Defenders");
		Squad defenders = Armies.addSquad(state, enemy, RIFLEMAN, TownHallClock.hallPlace(target));
		target.citizens.stream().filter(Citizen::civilianAdult).limit(12).toList().forEach(citizen ->
			Armies.enlist(state, defenders.id, new SoldierId(target.id, citizen.id), RIFLEMAN).orElseThrow());
		Relations.event(arden, brenn.id, "attack", WarReason.REVENGE_AT);
		day();
		assertFalse(Wars.atWar(state, arden.id, brenn.id));
		brenn.era = "gunpowder";
		day();
		assertTrue(Wars.atWar(state, arden.id, brenn.id));
	}

	@Test
	void paratroopersGetTheirOwnArmy() {
		String camp = CATALOG.unit(PARATROOPER).orElseThrow().cost().madeIn();
		home.buildings.add(new Building(900, camp, 1, home.centre, 0, Set.of(), 0, 0));
		home.buildingEffects.put(900, Effects.camp(60, 60, 0));
		home.buildRadius = 60;
		for (String unit : List.of(RIFLEMAN, PARATROOPER, RIFLEMAN)) {
			List<Integer> recruits = home.citizens.stream().filter(Citizen::civilianAdult).limit(5).map(c -> c.id).toList();
			home.citizens.stream().filter(c -> recruits.contains(c.id)).forEach(c -> c.job = Job.SOLDIER);
			state.military.training.add(new Training(state.military.newId(), home.id, unit, recruits, 1));
			Recruitment.daily(state, CATALOG);
		}
		assertEquals(2, state.military.armies.size());
		assertEquals(1, state.military.armies.stream().filter(army -> AirDrop.jumps(CATALOG, army)).count());
	}
}
