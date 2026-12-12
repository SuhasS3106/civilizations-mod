package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MoodTest {
	private final SimConfig config = SimConfig.defaults();

	private Village village(double approval) {
		Village v = new Village(1, "Ashford", new Pos(0, 64, 0), 42L);
		v.food = 100;
		v.approval = Approval.restore(approval, java.util.Map.of(), java.util.Map.of());
		return v;
	}

	private Citizen citizen(Village v, boolean home, Job job) {
		Citizen c = new Citizen(v.newId(), "C", false, false);
		c.homeBuildingId = home ? 1 : null;
		c.job = job;
		v.citizens.add(c);
		return c;
	}

	@Test
	void strikerIsAngry() {
		Village v = village(90);
		Citizen c = citizen(v, true, Job.BUILDER);
		c.striking = true;
		assertEquals(Mood.ANGRY, Mood.of(c, v, config));
	}

	@Test
	void homelessLowersMood() {
		Village v = village(70);
		assertEquals(Mood.HAPPY, Mood.of(citizen(v, true, Job.BUILDER), v, config));
		assertEquals(Mood.CONTENT, Mood.of(citizen(v, false, Job.BUILDER), v, config));
	}

	@Test
	void idleAdultLowersMood() {
		Village v = village(65);
		assertEquals(Mood.HAPPY, Mood.of(citizen(v, true, Job.BUILDER), v, config));
		assertEquals(Mood.CONTENT, Mood.of(citizen(v, true, Job.IDLE), v, config));
	}

	@Test
	void childIsNotIdle() {
		Village v = village(65);
		Citizen child = new Citizen(v.newId(), "K", true, false);
		child.homeBuildingId = 1;
		v.citizens.add(child);
		assertEquals(Mood.HAPPY, Mood.of(child, v, config));
	}

	@Test
	void belowEmigrationIsAngry() {
		Village v = village(10);
		assertEquals(Mood.ANGRY, Mood.of(citizen(v, true, Job.BUILDER), v, config));
	}
}
