package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.JobAssigner;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingWorkTest {
	private static final SimConfig CONFIG = SimConfig.defaults();
	private static final long PLENTY = 10_000;
	private static final int FIELD_SLOTS = 4;
	private static final int FIELD_FOOD = 40;

	private static Village town(int adults, long food) {
		Village village = new Village(1, "Town", new Pos(0, 64, 0), 1);
		village.food = food;
		for (int i = 0; i < adults; i++) {
			int id = village.newId();
			village.citizens.add(new Citizen(id, "c" + id, false, false));
		}
		return village;
	}

	private static Village townWithField(int adults, long food) {
		Village village = town(adults, food);
		int id = village.newId();
		village.buildings.add(new Building(id, Building.WHEAT_FIELD, 1, village.centre, 0, Set.of(), 0, FIELD_SLOTS));
		village.buildingEffects.put(id, new Effects(0, FIELD_SLOTS, FIELD_FOOD, 0, false, 0));
		return village;
	}

	private static CivWorldState kingdomOf(Village village) {
		CivWorldState state = new CivWorldState();
		state.villages.add(village);
		Kingdom kingdom = new Kingdom(1);
		kingdom.villageIds.add(village.id);
		kingdom.capitalId = village.id;
		state.kingdoms.add(kingdom);
		return state;
	}

	private static void nextDay(CivWorldState state, long day) {
		KingOrders.daily(state, day, CONFIG, KingdomSettings.defaults());
	}

	private static int total(Map<Job, Integer> targets) {
		return targets.values().stream().mapToInt(Integer::intValue).sum();
	}

	private static long working(Village village, Job job) {
		return village.citizens.stream().filter(c -> c.livingAdult() && c.job == job).count();
	}

	@Test
	void farmersFirstWhenFoodIsShort() {
		Map<Job, Integer> targets = KingWork.targets(townWithField(4, 0), CONFIG, true);
		assertEquals(4, targets.get(Job.FARMER));
		assertEquals(0, targets.get(Job.GUARD));
		assertEquals(0, targets.get(Job.BUILDER));
	}

	@Test
	void onlyTheNecessaryFarmersWhenFoodIsPlentiful() {
		assertEquals(1, KingWork.targets(townWithField(4, PLENTY), CONFIG, false).get(Job.FARMER));
	}

	@Test
	void townWithoutAFieldGetsNoFarmers() {
		assertEquals(0, KingWork.targets(town(12, 0), CONFIG, false).get(Job.FARMER));
	}

	@Test
	void farmersNeverExceedTheFieldSlots() {
		assertEquals(FIELD_SLOTS, KingWork.targets(townWithField(60, 0), CONFIG, false).get(Job.FARMER));
	}

	@Test
	void targetsNeverExceedAdults() {
		assertTrue(total(KingWork.targets(townWithField(4, 0), CONFIG, true)) <= 4);
		assertTrue(total(KingWork.targets(townWithField(4, PLENTY), CONFIG, true)) <= 4);
		assertEquals(0, total(KingWork.targets(townWithField(0, 0), CONFIG, true)));
	}

	@Test
	void tradersKeepTheirWork() {
		Village village = townWithField(4, 0);
		village.citizens.getFirst().profession = "minecraft:farmer";
		village.jobTargets.put(Job.TRADER, 1);
		CivWorldState state = kingdomOf(village);
		nextDay(state, 1);
		assertEquals(1, village.jobTargets.get(Job.TRADER));
		assertEquals(Job.TRADER, village.citizens.getFirst().job);
		assertEquals(3, working(village, Job.FARMER));
	}

	@Test
	void guardForEachTenCitizens() {
		assertEquals(2, KingWork.targets(townWithField(20, PLENTY), CONFIG, false).get(Job.GUARD));
		assertEquals(3, KingWork.targets(townWithField(21, PLENTY), CONFIG, false).get(Job.GUARD));
	}

	@Test
	void capitalGetsMoreBuilders() {
		assertEquals(2, KingWork.targets(townWithField(20, PLENTY), CONFIG, false).get(Job.BUILDER));
		assertEquals(6, KingWork.targets(townWithField(20, PLENTY), CONFIG, true).get(Job.BUILDER));
	}

	@Test
	void openCampPlacesComeBeforeTheOtherBuilders() {
		Village village = townWithField(8, PLENTY);
		Map<Job, Integer> withoutCamp = KingWork.targets(village, CONFIG, true, 0);
		Map<Job, Integer> withCamp = KingWork.targets(village, CONFIG, true, 4);
		assertEquals(withoutCamp.get(Job.FARMER), withCamp.get(Job.FARMER));
		assertEquals(withoutCamp.get(Job.GUARD), withCamp.get(Job.GUARD));
		assertEquals(5, withoutCamp.get(Job.BUILDER));
		assertEquals(2, withCamp.get(Job.BUILDER));
	}

	@Test
	void twoBuildersComeBeforeGuardsAndCampPlaces() {
		Village small = townWithField(3, PLENTY);
		assertEquals(Map.of(Job.FARMER, 1, Job.BUILDER, 2, Job.GUARD, 0, Job.STAFF, 0),
			KingWork.targets(small, CONFIG, true));
		assertEquals(2, KingWork.targets(townWithField(20, PLENTY), CONFIG, true, 20).get(Job.BUILDER));
	}

	@Test
	void playerKingdomGetsNoTargets() {
		Village village = townWithField(12, 0);
		CivWorldState state = kingdomOf(village);
		state.kingdoms.getFirst().rulers.add(new PlayerRef(UUID.fromString("00000000-0000-0000-0000-000000000009")));
		village.jobTargets.put(Job.BUILDER, 5);
		nextDay(state, 1);
		assertEquals(Map.of(Job.BUILDER, 5), village.jobTargets);
	}

	@Test
	void outpostKeepsItsTargets() {
		Village village = townWithField(12, 0);
		village.kind = VillageKind.OUTPOST;
		village.jobTargets.put(Job.BUILDER, 5);
		nextDay(kingdomOf(village), 1);
		assertEquals(Map.of(Job.BUILDER, 5), village.jobTargets);
	}

	@Test
	void lostFarmerIsReplacedTheNextDay() {
		Village village = townWithField(12, PLENTY);
		CivWorldState state = kingdomOf(village);
		nextDay(state, 1);
		long before = working(village, Job.FARMER);
		village.citizens.stream().filter(c -> c.job == Job.FARMER).forEach(c -> c.dead = true);
		JobAssigner.assign(village);
		nextDay(state, 2);
		assertTrue(before > 0);
		assertEquals(before, working(village, Job.FARMER));
	}

	@Test
	void strikingFarmersGetReplacements() {
		Village village = townWithField(12, PLENTY);
		CivWorldState state = kingdomOf(village);
		nextDay(state, 1);
		int before = village.jobTargets.get(Job.FARMER);
		village.citizens.stream().filter(c -> c.job == Job.FARMER).forEach(c -> c.striking = true);
		assertEquals(2 * before, KingWork.targets(village, CONFIG, true).get(Job.FARMER));
	}

	@Test
	void settledTownGetsNoNewOrder() {
		Village village = townWithField(12, PLENTY);
		CivWorldState state = kingdomOf(village);
		nextDay(state, 1);
		KingView view = new KingView(Optional.empty(), CONFIG);
		assertFalse(KingAi.decide(state, state.kingdoms.getFirst(), view, 2).stream()
			.anyMatch(order -> order instanceof KingOrder.SetTargets));
	}
}
