package io.github.suhass3106.civilizations.sim.growth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.BuildingCountRequirement;
import io.github.suhass3106.civilizations.sim.construction.BuildingDefinition;
import io.github.suhass3106.civilizations.sim.construction.CoinsCost;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.LevelDefinition;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GrowthNeedsTest {
	private final SimConfig config = SimConfig.defaults();

	private Village ruledVillage() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		v.status = Village.Status.RULED;
		v.autoGrowth = true;
		v.buildings.add(new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), false, 0, 0));
		return v;
	}

	private void addCitizens(Village v, int count) {
		for (int i = 0; i < count; i++) {
			v.citizens.add(new Citizen(v.newId(), "C" + i, false, false));
		}
	}

	private void addBeds(Village v, int beds) {
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), false, beds, 0));
	}

	private void addField(Village v, int foodPerDay) {
		Building field = new Building(v.newId(), Building.WHEAT_FIELD, 1, new Pos(9, 64, 9), 0, Set.of(), false, 0, 2);
		v.buildings.add(field);
		v.buildingEffects.put(field.id(), new Effects(0, 2, foodPerDay, 0, false, 0));
	}

	private Village fedVillage(int freeBeds) {
		Village v = ruledVillage();
		addCitizens(v, 2);
		addField(v, 100);
		for (Citizen c : v.citizens) {
			c.job = Job.FARMER;
		}
		addBeds(v, 2 + freeBeds);
		return v;
	}

	@Test
	void foodFirst() {
		Village v = ruledVillage();
		addCitizens(v, 4);
		assertEquals(Optional.of(Need.FOOD), GrowthNeeds.need(v, config));
	}

	@Test
	void noFoodNeedWhenNobodyCanFarm() {
		Village v = ruledVillage();
		addCitizens(v, 2);
		v.citizens.get(0).job = Job.TRADER;
		v.citizens.get(1).child = true;
		addBeds(v, 10);
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
	}

	@Test
	void bedsWhenFed() {
		Village v = fedVillage(1);
		assertEquals(Optional.of(Need.BEDS), GrowthNeeds.need(v, config));
	}

	@Test
	void storageWhenFull() {
		Village v = fedVillage(5);
		v.stockpile.add("minecraft:oak_log", 240);
		assertEquals(Optional.of(Need.STORAGE), GrowthNeeds.need(v, config));
	}

	@Test
	void nothingNeeded() {
		Village v = fedVillage(5);
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
	}

	@Test
	void foodBufferHoldsNeedBack() {
		Village v = ruledVillage();
		addCitizens(v, 2);
		addBeds(v, 10);
		addField(v, 4);
		for (Citizen c : v.citizens) {
			c.job = Job.FARMER;
		}
		long consumption = 2 * config.foodPerCitizen();
		assertEquals(consumption, io.github.suhass3106.civilizations.sim.DailyStep.foodProduction(v, config));
		v.food = config.growthFoodBufferDays() * consumption;
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
		v.food = config.growthFoodBufferDays() * consumption - 1;
		assertEquals(Optional.of(Need.FOOD), GrowthNeeds.need(v, config));
	}

	@Test
	void noGrowthWithoutTownHall() {
		Village v = fedVillage(0);
		v.buildings.removeIf(b -> b.definitionId().equals(Building.TOWN_HALL));
		assertFalse(GrowthNeeds.allowed(v, config));
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
	}

	@Test
	void legacyTownHallDoesNotCount() {
		Village v = fedVillage(0);
		v.buildings.removeIf(b -> b.definitionId().equals(Building.TOWN_HALL));
		v.buildings.add(new Building(v.newId(), Building.TOWN_HALL, 1, new Pos(0, 64, 0), 0, Set.of(), true, 0, 0));
		assertFalse(GrowthNeeds.allowed(v, config));
	}

	@Test
	void noGrowthWhenOff() {
		Village v = fedVillage(0);
		v.autoGrowth = false;
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
	}

	@Test
	void noGrowthBelowStrikeThreshold() {
		Village v = fedVillage(0);
		v.approval.set(config.strikeThreshold() - 1);
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
		v.approval.set(config.strikeThreshold());
		assertTrue(GrowthNeeds.need(v, config).isPresent());
	}

	@Test
	void oneGrowthJobAtATime() {
		Village v = fedVillage(0);
		Building target = new Building(v.newId(), Building.HOUSE, 1, new Pos(20, 64, 20), 0, Set.of(), false, 4, 0);
		ConstructionJob job = new ConstructionJob(v.newId(), ConstructionJob.Type.BUILD, target, Effects.NONE, List.of());
		v.constructionQueue.add(job);
		v.growthJobId = job.id;
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
		v.constructionQueue.clear();
		assertTrue(GrowthNeeds.need(v, config).isPresent());
	}

	private static BuildingDefinition definition(String id, long coins, Effects effects) {
		return new BuildingDefinition(id, "test",
			List.of(new LevelDefinition("t/" + id, List.of(new CoinsCost(coins)), List.of(), effects)), 2);
	}

	@Test
	void definitionForBedsPicksCheapestHouse() {
		BuildingDefinition dear = definition("civilizations:big_house", 40, new Effects(6, 0, 0, 0, false, 0));
		BuildingDefinition cheap = definition("civilizations:hut", 30, new Effects(2, 0, 0, 0, false, 0));
		assertEquals(Optional.of(cheap), GrowthNeeds.definitionFor(ruledVillage(), Need.BEDS, List.of(dear, cheap)));
	}

	@Test
	void definitionTieBreaksById() {
		BuildingDefinition b = definition("civilizations:b_house", 30, new Effects(2, 0, 0, 0, false, 0));
		BuildingDefinition a = definition("civilizations:a_house", 30, new Effects(2, 0, 0, 0, false, 0));
		assertEquals(Optional.of(a), GrowthNeeds.definitionFor(ruledVillage(), Need.BEDS, List.of(b, a)));
	}

	@Test
	void noDefinitionForNeed() {
		BuildingDefinition house = definition("civilizations:hut", 30, new Effects(2, 0, 0, 0, false, 0));
		assertEquals(Optional.empty(), GrowthNeeds.definitionFor(ruledVillage(), Need.STORAGE, List.of(house)));
	}

	@Test
	void definitionForFoodUsesFoodPerDay() {
		BuildingDefinition field = definition("civilizations:field", 20, new Effects(0, 2, 6, 0, false, 0));
		assertEquals(Optional.of(field), GrowthNeeds.definitionFor(ruledVillage(), Need.FOOD, List.of(field)));
	}

	@Test
	void definitionWithUnmetRequirementIsSkipped() {
		LevelDefinition gated = new LevelDefinition("t/gated", List.of(new CoinsCost(10)),
			List.of(new BuildingCountRequirement(Building.HOUSE, 1)), new Effects(2, 0, 0, 0, false, 0));
		BuildingDefinition cheapButGated = new BuildingDefinition("civilizations:gated", "test", List.of(gated), 2);
		BuildingDefinition open = definition("civilizations:hut", 30, new Effects(2, 0, 0, 0, false, 0));
		Village v = ruledVillage();
		assertEquals(Optional.of(open), GrowthNeeds.definitionFor(v, Need.BEDS, List.of(cheapButGated, open)));
		addBeds(v, 2);
		assertEquals(Optional.of(cheapButGated),
			GrowthNeeds.definitionFor(v, Need.BEDS, List.of(cheapButGated, open)));
	}

	@Test
	void reserveBlocksOrder() {
		LevelDefinition level = definition("civilizations:hut", 30, new Effects(2, 0, 0, 0, false, 0)).levels().get(0);
		Village v = ruledVillage();
		v.treasury.deposit(70);
		assertFalse(GrowthNeeds.affordable(v, level, config));
		v.treasury.deposit(10);
		assertTrue(GrowthNeeds.affordable(v, level, config));
	}

	@Test
	void unclaimedNeverGrows() {
		Village v = fedVillage(0);
		v.status = Village.Status.UNCLAIMED;
		assertEquals(Optional.empty(), GrowthNeeds.need(v, config));
	}
}
