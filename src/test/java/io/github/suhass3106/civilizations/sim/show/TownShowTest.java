package io.github.suhass3106.civilizations.sim.show;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.persist.StateCodecs;
import io.github.suhass3106.civilizations.persist.TestCatalogs;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Staffing;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.CampStep;
import io.github.suhass3106.civilizations.sim.economy.FactoryStep;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.CraftOrder;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.Siege;
import io.github.suhass3106.civilizations.sim.military.Alarm;
import io.github.suhass3106.civilizations.sim.military.ArmyScene;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.news.Radar;
import io.github.suhass3106.civilizations.sim.military.siege.StructureHealth;
import io.github.suhass3106.civilizations.sim.military.siege.StructureId;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Domain;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TownShowTest {
	private static final MilitaryCatalog CATALOG = TestCatalogs.real();
	private static final long NOON = 6000;
	private static final long NIGHT = 18000;
	private static final long EVENING = 12500;
	private static final int PLACE = 50;
	private static final Effects REFINERY = new Effects(0, 4, 0, 0, false, 0, 4, null, 0, 24);

	private final ArmyScene scene = new ArmyScene();
	private final CivWorldState state = scene.state;
	private final Kingdom kingdom = scene.kingdom("Own", 8);
	private final Village town = scene.capital(kingdom);

	private Building build(String name, Effects effects) {
		Pos origin = new Pos(town.centre.x(), 64, town.centre.z());
		Building building = new Building(PLACE + town.buildings.size(), "civilizations:" + name, 1, origin, 0,
			Set.of(origin), 0, effects.workers());
		town.buildRadius = 64;
		town.buildings.add(building);
		town.buildingEffects.put(building.id(), effects);
		return building;
	}

	private void staff(int count) {
		town.citizens.stream().filter(Citizen::civilianAdult).limit(count).forEach(c -> c.job = Job.STAFF);
		Staffing.assign(town);
	}

	private Building workingRefinery(int staff) {
		Building refinery = build("refinery", REFINERY);
		staff(staff);
		town.stockpile.setCapacity(1000);
		town.stockpile.add(Goods.ORE, 100);
		town.stockpile.add(Goods.WOOD, 200);
		FactoryStep.run(town, 0);
		return refinery;
	}

	private BuildingShow show(Building building, long time) {
		return new TownShow(state, CATALOG, town, time).of(building);
	}

	@Test
	void emptyFactoryIsIdle() {
		Building refinery = build("refinery", REFINERY);
		staff(4);
		FactoryStep.run(town, 0);
		assertEquals(BuildingShow.IDLE, show(refinery, NOON));
	}

	@Test
	void factoryThatMadeMetalWorksInTheDayOnly() {
		Building refinery = workingRefinery(4);
		assertEquals(new BuildingShow(Activity.WORKING, 4, 0), show(refinery, NOON));
		assertEquals(Activity.IDLE, show(refinery, NIGHT).activity());
	}

	@Test
	void onlyTheFactoryThatMadeGoodsWorks() {
		workingRefinery(4);
		Building empty = build("gunpowder_factory", REFINERY);
		assertEquals(Activity.IDLE, show(empty, NOON).activity());
	}

	@Test
	void paceFollowsTheStaff() {
		assertEquals(2, show(workingRefinery(2), NOON).pace());
	}

	@Test
	void strikeStopsTheMachines() {
		Building refinery = workingRefinery(4);
		town.citizens.forEach(citizen -> citizen.striking = true);
		assertEquals(Activity.IDLE, show(refinery, NOON).activity());
	}

	@Test
	void alarmWinsOverWork() {
		Building refinery = workingRefinery(4);
		Alarm.raise(state, town.id);
		assertEquals(new BuildingShow(Activity.ALARM, 0, 0), show(refinery, NOON));
	}

	@Test
	void airDefencesWorkInAnAlarm() {
		Building post = build("anti_air_post", Effects.NONE);
		Building radar = build("radar_station", Effects.NONE);
		Alarm.raise(state, town.id);
		assertFalse(show(post, NOON).works());
		Vec3d near = new Vec3d(town.centre.x() + 100, 100, town.centre.z());
		state.military.radarTracks.add(new Radar.Track(kingdom.id, 1, near, Domain.AIR, 0));
		assertTrue(show(post, NOON).works());
		assertTrue(show(radar, NIGHT).works());
	}

	@Test
	void coastBatteryWorksInAnAlarm() {
		Building battery = build("coast_battery", Effects.NONE);
		Alarm.raise(state, town.id);
		Vec3d near = new Vec3d(town.centre.x() + 100, 64, town.centre.z());
		state.military.radarTracks.add(new Radar.Track(kingdom.id, 1, near, Domain.SEA, 0));
		assertTrue(show(battery, NOON).works());
	}

	@Test
	void damageWinsOverTheAlarm() {
		Building radar = build("radar_station", Effects.NONE);
		Alarm.raise(state, town.id);
		StructureId id = StructureId.building(town.id, radar.id());
		StructureHealth.damage(state, id, StructureHealth.BUILDING_HEALTH_FOR_A_COLUMN * 0.3);
		assertEquals(BuildingShow.DAMAGED, show(radar, NOON));
		StructureHealth.damage(state, id, Double.MAX_VALUE);
		assertTrue(show(radar, NOON).isGone());
	}

	@Test
	void factoriesStartOneAfterTheOther() {
		assertFalse(WorkHours.staffWorks(WorkHours.START, 1));
		assertTrue(WorkHours.staffWorks(WorkHours.START + WorkHours.delay(1), 1));
		assertTrue(WorkHours.delay(1) != WorkHours.delay(2));
	}

	@Test
	void emptyHouseHasNoSmoke() {
		Building house = build("house", Effects.NONE);
		assertEquals(Activity.IDLE, show(house, EVENING).activity());
		town.citizens.getFirst().homeBuildingId = house.id();
		assertEquals(Activity.WORKING, show(house, EVENING).activity());
		assertEquals(Activity.IDLE, show(house, NOON).activity());
	}

	@Test
	void campWorksWhileItHasWorkers() {
		Building camp = build("coal_mine", new Effects(0, 4, 0, 0, false, 0, 0, Goods.COAL, 24));
		town.kind = VillageKind.OUTPOST;
		town.resource = ResourceLands.Resource.COAL;
		town.citizens.stream().limit(2).forEach(citizen -> {
			citizen.job = Job.CAMP_WORKER;
			citizen.workplaceOverride = camp.id();
		});
		CampStep.run(town);
		assertEquals(2, show(camp, NOON).pace());
		town.citizens.forEach(citizen -> citizen.job = Job.IDLE);
		assertEquals(0, show(camp, NOON).pace());
	}

	@Test
	void craneMovesOnlyForAnOrderOfItsWorkshop() {
		Building dock = build("dock", Effects.workshop(4, 2));
		staff(4);
		assertEquals(Activity.IDLE, show(dock, NOON).activity());
		state.military.records.craftOrders.add(new CraftOrder(1, town.id, dock.id(), "civilizations:cog", 40));
		assertEquals(Activity.WORKING, show(dock, NOON).activity());
	}

	@Test
	void hospitalWorksForWoundedSoldiers() {
		Building hospital = build("hospital", Effects.NONE);
		Soldier soldier = scene.squad(kingdom, 1).members.getFirst();
		soldier.position = new Vec3d(town.centre.x(), 64, town.centre.z());
		assertEquals(BuildingShow.IDLE, show(hospital, NIGHT));
		soldier.state = SoldierState.WOUNDED;
		assertEquals(new BuildingShow(Activity.WORKING, 4, 1), show(hospital, NIGHT));
	}

	@Test
	void libraryIsDarkWhenResearchWaits() {
		Building library = build("library", Effects.NONE);
		ResearchState research = new ResearchState();
		research.active = "civilizations:steel";
		state.military.research.put(kingdom.id, research);
		assertEquals(Activity.WORKING, show(library, NIGHT).activity());
		research.waitingFor = Goods.METAL;
		assertEquals(Activity.IDLE, show(library, NIGHT).activity());
	}

	@Test
	void siegeClosesTheMarket() {
		Building square = build("town_square", Effects.NONE);
		assertEquals(Activity.WORKING, show(square, NOON).activity());
		state.military.records.sieges.put(town.id, new Siege(town.id, 9, 0, 5));
		assertEquals(new BuildingShow(Activity.IDLE, 0, 1), show(square, NOON));
	}

	@Test
	void firesFollowTheShow() {
		BuildingShow works = new BuildingShow(Activity.WORKING, 4, 0);
		assertTrue(LitRule.wanted("refinery", "minecraft:campfire", works).orElseThrow());
		assertFalse(LitRule.wanted("refinery", "minecraft:campfire", BuildingShow.IDLE).orElseThrow());
		assertTrue(LitRule.wanted("outpost", "minecraft:campfire", BuildingShow.IDLE).orElseThrow());
		assertFalse(LitRule.wanted("outpost", "minecraft:campfire", BuildingShow.DAMAGED).orElseThrow());
		assertTrue(LitRule.wanted("airfield", "minecraft:redstone_lamp", works).isEmpty());
	}

	@Test
	void workOfTheDayIsSaved() {
		Building refinery = workingRefinery(4);
		Village loaded = StateCodecs.VILLAGE.parse(JsonOps.INSTANCE,
			StateCodecs.VILLAGE.encodeStart(JsonOps.INSTANCE, town).getOrThrow()).getOrThrow();
		assertEquals(Set.of(refinery.id()), loaded.workedBuildings);
	}
}
