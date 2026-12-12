package io.github.suhass3106.civilizations.sim.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.NameGenerator;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DebugActionsTest {
	private final SimConfig config = SimConfig.defaults();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Village village() {
		return new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
	}

	@Test
	void crownWorksWithoutReputation() {
		CivWorldState s = new CivWorldState();
		Village v = village();
		s.villages.add(v);
		Kingdom k = DebugActions.crown(s, v, player, List.of(), config);
		assertEquals(Village.Status.RULED, v.status);
		assertTrue(k.rulers.contains(player));
		assertTrue(v.reputation.get(player) >= config.reputationThreshold());
	}

	@Test
	void crownTwiceThrows() {
		CivWorldState s = new CivWorldState();
		Village v = village();
		s.villages.add(v);
		DebugActions.crown(s, v, player, List.of(), config);
		assertThrows(IllegalStateException.class, () -> DebugActions.crown(s, v, player, List.of(), config));
	}

	@Test
	void refusedCrownLeavesReputationUnchanged() {
		CivWorldState s = new CivWorldState();
		Village ruled = village();
		s.villages.add(ruled);
		DebugActions.crown(s, ruled, player, List.of(), config);
		DebugActions.setReputation(ruled, player, 7, 0);
		assertThrows(IllegalStateException.class, () -> DebugActions.crown(s, ruled, player, List.of(), config));
		assertEquals(7, ruled.reputation.get(player));

		Village other = new Village(2, "Brook", new Pos(500, 64, 0), 4L);
		s.villages.add(other);
		assertThrows(IllegalStateException.class, () -> DebugActions.crown(s, other, player, List.of(), config));
		assertTrue(!other.reputation.containsKey(player));
	}

	@Test
	void negativeTreasuryAddThrows() {
		Village v = village();
		DebugActions.addTreasury(v, 10);
		assertEquals(10, v.treasury.balance());
		assertThrows(IllegalArgumentException.class, () -> DebugActions.addTreasury(v, -1));
	}

	@Test
	void spawnedCitizenKeepsItsJob() {
		Village v = village();
		Citizen c = DebugActions.spawnCitizen(v, Job.BUILDER, new NameGenerator(v.seed));
		assertEquals(Job.BUILDER, c.job);
		assertEquals(Job.BUILDER, c.jobOverride);
		assertTrue(c.livingAdult());
		assertTrue(v.citizens.contains(c));
	}

	@Test
	void reputationAndApprovalSetters() {
		Village v = village();
		DebugActions.setReputation(v, player, 7, 0);
		DebugActions.addReputation(v, player, 3, 0);
		assertEquals(10, v.reputation.get(player));
		DebugActions.setApproval(v, 80);
		assertEquals(80, v.approval.value());
	}
}
