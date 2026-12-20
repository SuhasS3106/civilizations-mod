package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DailyStepTest {
	private final SimConfig config = SimConfig.defaults();

	private static Village village() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		return v;
	}

	private static Citizen citizen(Village v, Job job) {
		Citizen c = new Citizen(v.newId(), "C", false, false);
		c.jobOverride = job;
		c.job = job;
		v.citizens.add(c);
		return c;
	}

	private static void house(Village v, int beds) {
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), beds, 0));
	}

	private static final Effects FIELD_EFFECTS = new Effects(0, 2, 12, 0, false, 0);

	private static Building field(Village v) {
		Building b = new Building(v.newId(), Building.WHEAT_FIELD, 1, new Pos(9, 64, 9), 0, Set.of(), 0, 2);
		v.buildings.add(b);
		v.buildingEffects.put(b.id(), FIELD_EFFECTS);
		return b;
	}

	private static void farmers(Village v, int count) {
		for (int i = 0; i < count; i++) {
			citizen(v, Job.FARMER);
		}
	}

	@Test
	void oneFarmerHalfField() {
		Village v = village();
		farmers(v, 1);
		field(v);
		assertEquals(6, DailyStep.foodProduction(v, config));
	}

	@Test
	void twoFarmersFullField() {
		Village v = village();
		farmers(v, 2);
		field(v);
		assertEquals(12, DailyStep.foodProduction(v, config));
	}

	@Test
	void extraFarmerGivesNothing() {
		Village v = village();
		farmers(v, 3);
		field(v);
		assertEquals(12, DailyStep.foodProduction(v, config));
	}

	@Test
	void farmersFillLowestIdFirst() {
		Village v = village();
		farmers(v, 3);
		field(v);
		field(v);
		assertEquals(18, DailyStep.foodProduction(v, config));
	}

	@Test
	void buildingWithoutFoodGivesNothing() {
		Village v = village();
		farmers(v, 2);
		house(v, 4);
		assertEquals(0, DailyStep.foodProduction(v, config));
	}

	@Test
	void strikingFarmerGivesNothing() {
		Village v = village();
		farmers(v, 2);
		v.citizens.get(0).striking = true;
		field(v);
		assertEquals(6, DailyStep.foodProduction(v, config));
	}

	private static long living(Village v) {
		return v.citizens.stream().filter(c -> !c.dead).count();
	}

	private void run(Village v) {
		DailyStep.run(v, config, new NameGenerator(v.seed), 1);
	}

	@Test
	void outpostPaysThroughItsParent() {
		Village parent = village();
		parent.treasury.deposit(10000);
		Village outpost = new Village(2, "Outpost", new Pos(500, 64, 0), 7L);
		outpost.kind = VillageKind.OUTPOST;
		citizen(outpost, Job.BUILDER);
		citizen(outpost, Job.BUILDER);
		house(outpost, 10);
		DayAccount account = DailyAccount.compute(outpost, config, 1);
		DailyStep.run(outpost, parent, config, new NameGenerator(outpost.seed), 1);
		assertEquals(0, outpost.treasury.balance());
		assertEquals(10000 + account.taxes() + account.levy() - account.paid(), parent.treasury.balance());
	}

	@Test
	void outpostHasNoArrivalsAndInheritsApproval() {
		Village parent = village();
		parent.approval.set(60);
		Village outpost = new Village(2, "Outpost", new Pos(500, 64, 0), 7L);
		outpost.kind = VillageKind.OUTPOST;
		citizen(outpost, Job.BUILDER);
		house(outpost, 10);
		DailyStep.run(outpost, parent, config, new NameGenerator(outpost.seed), 1);
		assertEquals(1, living(outpost));
		assertEquals(60, outpost.approval.value());
		assertEquals(null, outpost.need);
	}

	@Test
	void strikesBelow40() {
		Village v = village();
		for (int i = 0; i < 4; i++) {
			citizen(v, Job.BUILDER);
		}
		house(v, 10);
		v.approval.set(39);
		run(v);
		assertEquals(1, v.citizens.stream().filter(c -> c.striking).count());

		v.approval.set(41);
		run(v);
		assertEquals(0, v.citizens.stream().filter(c -> c.striking).count());
	}

	@Test
	void emigrationBelow20() {
		Village v = village();
		citizen(v, Job.IDLE);
		citizen(v, Job.IDLE);
		citizen(v, Job.IDLE);
		v.approval.set(19);
		run(v);
		assertEquals(2, living(v));
	}

	@Test
	void growthNeedsBedsAndSurplus() {
		Village v = village();
		citizen(v, Job.FARMER);
		field(v);
		house(v, 2);
		run(v);
		assertEquals(2, living(v));
	}

	private Village surplusVillage() {
		Village v = village();
		citizen(v, Job.FARMER);
		citizen(v, Job.IDLE);
		field(v);
		house(v, 10);
		return v;
	}

	@Test
	void noGrowthBelowEmigrationThreshold() {
		Village v = surplusVillage();
		v.approval.set(config.emigrationThreshold() - 1);
		run(v);
		assertEquals(1, living(v));
	}

	@Test
	void growthAtThreshold() {
		Village v = surplusVillage();
		v.approval.set(config.emigrationThreshold());
		run(v);
		assertEquals(3, living(v));
	}

	@Test
	void emigrantIsLogged() {
		Village v = village();
		citizen(v, Job.IDLE);
		Citizen last = citizen(v, Job.IDLE);
		v.approval.set(config.emigrationThreshold() - 1);
		run(v);
		assertEquals(last.name + " left", v.chronicle.getLast());
	}

	@Test
	void arrivalIsLogged() {
		Village v = surplusVillage();
		v.approval.set(config.emigrationThreshold());
		run(v);
		Citizen arrived = v.citizens.getLast();
		assertTrue(v.chronicle.contains(arrived.name + " arrived"));
	}

	@Test
	void strikeStartAndEndAreLogged() {
		Village v = village();
		for (int i = 0; i < 4; i++) {
			citizen(v, Job.BUILDER);
		}
		house(v, 10);
		v.approval.set(39);
		run(v);
		assertEquals(List.of("strike: 1 citizens"), List.copyOf(v.chronicle));

		v.approval.set(41);
		run(v);
		assertEquals(List.of("strike: 1 citizens", "strike ended"), List.copyOf(v.chronicle));

		v.approval.set(41);
		run(v);
		assertEquals(2, v.chronicle.size());
	}

	@Test
	void noGrowthWithoutFreeBeds() {
		Village v = village();
		citizen(v, Job.FARMER);
		field(v);
		house(v, 1);
		run(v);
		assertEquals(1, living(v));
	}

	@Test
	void noGrowthWithFoodDeficit() {
		Village v = village();
		citizen(v, Job.IDLE);
		house(v, 5);
		v.food = 100;
		run(v);
		assertEquals(1, living(v));
	}

	@Test
	void emptyVillageDailyStepDoesNotThrow() {
		Village v = village();
		v.treasury.deposit(10);
		run(v);
		assertEquals(10, v.treasury.balance());
		assertEquals(0, v.food);
	}

	@Test
	void foodNeverNegativeAndNobodyStarves() {
		Village v = village();
		citizen(v, Job.IDLE);
		citizen(v, Job.IDLE);
		run(v);
		assertEquals(0, v.food);
		assertEquals(2, living(v));
	}

	@Test
	void taxesWagesAndUpkeep() {
		Village v = village();
		citizen(v, Job.BUILDER);
		house(v, 1);
		run(v);
		assertEquals(3 - 1 - 1, v.treasury.balance());
	}

	@Test
	void treasuryNeverGoesNegative() {
		Village v = village();
		v.taxRate = 0;
		citizen(v, Job.BUILDER);
		house(v, 1);
		run(v);
		assertEquals(0, v.treasury.balance());
	}

	@Test
	void negativeTaxRateDoesNotBreakTheStep() {
		Village v = village();
		v.taxRate = -1;
		citizen(v, Job.IDLE);
		run(v);
		assertEquals(0, v.treasury.balance());
	}

	@Test
	void tradersPayTheLevy() {
		Village v = village();
		v.taxRate = 0;
		citizen(v, Job.TRADER);
		citizen(v, Job.TRADER);
		v.approval.set(50);
		run(v);
		assertEquals(6 - 2, v.treasury.balance());
	}

	@Test
	void sameSeedSameNames() {
		assertEquals(new NameGenerator(9L).forCitizen(3), new NameGenerator(9L).forCitizen(3));
		assertFalse(new NameGenerator(9L).forCitizen(3).isBlank());
	}

	@Test
	void childGrowsUpAfterGrowthDays() {
		Village v = village();
		Citizen kid = new Citizen(v.newId(), "Kid", true, false);
		kid.childDaysLeft = 1;
		v.citizens.add(kid);
		v.jobTargets.put(Job.BUILDER, 1);
		run(v);
		assertFalse(kid.child);
		assertEquals(Job.BUILDER, kid.job);
	}
}
