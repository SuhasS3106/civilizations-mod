package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.ComplexSettings;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DailyAccountTest {
	private final SimConfig config = SimConfig.defaults();

	private Village village() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		for (int i = 0; i < 2; i++) {
			Citizen builder = new Citizen(v.newId(), "B" + i, false, false);
			builder.job = Job.BUILDER;
			v.citizens.add(builder);
		}
		Citizen trader = new Citizen(v.newId(), "T", false, false);
		trader.job = Job.TRADER;
		v.citizens.add(trader);
		v.buildings.add(new Building(v.newId(), Building.HOUSE, 1, new Pos(5, 64, 5), 0, Set.of(), 8, 0));
		v.buildingEffects.put(1, Effects.NONE);
		v.treasury.deposit(50);
		return v;
	}

	@Test
	void forecastEqualsTheDay() {
		Village v = village();
		DayAccount forecast = DailyAccount.compute(v, config, 3);
		long before = v.treasury.balance();
		DailyStep.run(v, config, new NameGenerator(v.seed), 3);
		assertEquals(forecast, v.ledger.getLast());
		assertEquals(before + forecast.net(), v.treasury.balance());
	}

	@Test
	void paysOnlyWhatItHas() {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		Citizen worker = new Citizen(v.newId(), "W", false, false);
		worker.job = Job.BUILDER;
		worker.striking = false;
		v.citizens.add(worker);
		SimConfig noTax = new SimConfig(0, 1.5, 5, 1, 2, 1.0, 40, 20, 0.25, 0.05,
			config.approvalWeights(), 5, 0.25, 5, 100, 100, 10, 10, 256, 64, 0, 32, 10, 5, -10, 1, 15, 60, 15, 10, 15, 2, 0.9, 3, 50, 2000, 64, 96, ComplexSettings.defaults());
		DayAccount account = DailyAccount.compute(v, noTax, 1);
		assertEquals(5, account.wagesOwed());
		assertEquals(0, account.paid());
		DailyStep.run(v, noTax, new NameGenerator(v.seed), 1);
		assertEquals(0, v.treasury.balance());
	}

	@Test
	void computeChangesNothing() {
		Village v = village();
		Village before = v.copy();
		DailyAccount.compute(v, config, 3);
		assertTrue(before.sameContent(v));
	}

	@Test
	void ledgerKeepsSevenDays() {
		Village v = village();
		for (long day = 1; day <= 9; day++) {
			DailyStep.run(v, config, new NameGenerator(v.seed), day);
		}
		assertEquals(7, v.ledger.size());
		assertEquals(List.of(3L, 4L, 5L, 6L, 7L, 8L, 9L), v.ledger.stream().map(DayAccount::day).toList());
	}

	@Test
	void outpostDrawsWagesFromParentFundsTreasury() {
		Village parent = new Village(1, "Parent", new Pos(0, 64, 0), 1L);
		parent.treasury.deposit(100);
		Village outpost = new Village(2, "Outpost", new Pos(200, 64, 0), 2L);
		outpost.kind = VillageKind.OUTPOST;
		Citizen builder = new Citizen(outpost.newId(), "B", false, false);
		builder.job = Job.BUILDER;
		outpost.citizens.add(builder);
		SimConfig noTax = new SimConfig(0, 1.5, 5, 1, 2, 1.0, 40, 20, 0.25, 0.05,
			config.approvalWeights(), 5, 0.25, 5, 100, 100, 10, 10, 256, 64, 0, 32, 10, 5, -10, 1, 15, 60, 15, 10, 15, 2, 0.9, 3, 50, 2000, 64, 96, ComplexSettings.defaults());

		DailyStep.run(outpost, parent, noTax, new NameGenerator(outpost.seed), 1);

		assertEquals(5, outpost.ledger.getLast().paid());
		assertEquals(95, parent.treasury.balance());
		assertEquals(0, outpost.treasury.balance());
	}
}
