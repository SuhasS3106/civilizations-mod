package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Hostility.Reaction;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.kingdom.TestDefinitions;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementPlanner;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.List;
import org.junit.jupiter.api.Test;

class HostilityTest {
	private static Citizen citizen(Job job, boolean child, boolean nitwit) {
		Citizen c = new Citizen(1, "A", child, nitwit);
		c.job = job;
		return c;
	}

	@Test
	void guardAttacksHostileAndExile() {
		Citizen guard = citizen(Job.GUARD, false, false);
		assertEquals(Reaction.ATTACK, Hostility.reaction(guard, true, Standing.HOSTILE, false));
		assertEquals(Reaction.ATTACK, Hostility.reaction(guard, false, Standing.HOSTILE, false));
		assertEquals(Reaction.ATTACK, Hostility.reaction(guard, true, Standing.NEUTRAL, true));
		assertEquals(Reaction.IGNORE, Hostility.reaction(guard, true, Standing.WARNED, false));
		assertEquals(Reaction.IGNORE, Hostility.reaction(guard, true, Standing.NEUTRAL, false));
		assertEquals(Reaction.IGNORE, Hostility.reaction(guard, true, Standing.FRIENDLY, false));
	}

	@Test
	void healthyAdultAttacksHostileAndIgnoresExile() {
		Citizen builder = citizen(Job.BUILDER, false, false);
		assertEquals(Reaction.ATTACK, Hostility.reaction(builder, true, Standing.HOSTILE, false));
		assertEquals(Reaction.IGNORE, Hostility.reaction(builder, true, Standing.NEUTRAL, true));
		assertEquals(Reaction.IGNORE, Hostility.reaction(builder, true, Standing.WARNED, false));
	}

	@Test
	void woundedAdultFleesHostileAndIgnoresExile() {
		Citizen farmer = citizen(Job.FARMER, false, false);
		assertEquals(Reaction.FLEE, Hostility.reaction(farmer, false, Standing.HOSTILE, false));
		assertEquals(Reaction.IGNORE, Hostility.reaction(farmer, false, Standing.NEUTRAL, true));
		assertEquals(Reaction.IGNORE, Hostility.reaction(farmer, false, Standing.WARNED, false));
	}

	@Test
	void childAndNitwitFleeHostileAndIgnoreExile() {
		Citizen child = citizen(Job.IDLE, true, false);
		Citizen nitwit = citizen(Job.IDLE, false, true);
		assertEquals(Reaction.FLEE, Hostility.reaction(child, true, Standing.HOSTILE, false));
		assertEquals(Reaction.IGNORE, Hostility.reaction(child, true, Standing.NEUTRAL, true));
		assertEquals(Reaction.FLEE, Hostility.reaction(nitwit, true, Standing.HOSTILE, false));
		assertEquals(Reaction.IGNORE, Hostility.reaction(nitwit, true, Standing.NEUTRAL, true));
	}

	@Test
	void oneGuardForEachTenCitizens() {
		TestShapes shapes = new TestShapes();
		SettlementPlan plan = SettlementPlanner.plan(
			new SettlementSite(new SiteKey(0, 0, 0), false, 0, 0, 70, "minecraft:plains", 1L), shapes);
		CivWorldState state = new CivWorldState();
		Founding.found(state, List.of(plan), shapes, TestDefinitions::level, SimConfig.defaults());
		Village village = state.villages.getFirst();
		int living = (int) village.citizens.stream().filter(c -> !c.dead).count();
		int expected = Math.ceilDiv(living, 10);
		assertEquals(expected, village.jobTargets.get(Job.GUARD));
		assertEquals(expected, village.citizens.stream().filter(c -> c.job == Job.GUARD).count());
	}
}
