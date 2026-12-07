package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TaxesTest {
	private static Village village(double taxRate) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 1L);
		v.taxRate = taxRate;
		return v;
	}

	private static Citizen citizen(int id, Job job) {
		Citizen c = new Citizen(id, "C" + id, false, false);
		c.job = job;
		return c;
	}

	@Test
	void employedCitizensPayMore() {
		Village v = village(1.0);
		v.citizens.add(citizen(1, Job.BUILDER));
		v.citizens.add(citizen(2, Job.IDLE));
		assertEquals(5, Taxes.daily(v, SimConfig.defaults()));
	}

	@Test
	void zeroTaxRatePaysNothing() {
		Village v = village(0.0);
		v.citizens.add(citizen(1, Job.BUILDER));
		assertEquals(0, Taxes.daily(v, SimConfig.defaults()));
	}

	@Test
	void childrenAndDeadPayNothing() {
		Village v = village(1.0);
		Citizen child = new Citizen(1, "Kid", true, false);
		Citizen dead = citizen(2, Job.FARMER);
		dead.dead = true;
		v.citizens.add(child);
		v.citizens.add(dead);
		assertEquals(0, Taxes.daily(v, SimConfig.defaults()));
	}

	@Test
	void strikersPayTheUnemployedRate() {
		Village v = village(1.0);
		Citizen striker = citizen(1, Job.BUILDER);
		striker.striking = true;
		v.citizens.add(striker);
		assertEquals(2, Taxes.daily(v, SimConfig.defaults()));
	}

	@Test
	void propertyValueIsOneInTheSlice() {
		assertEquals(1.0, Taxes.propertyValue(village(1.0), citizen(1, Job.IDLE)));
	}
}
