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
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class DebugActionsTest {
	private final SimConfig config = SimConfig.defaults();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Village village() {
		return new Village(1, "Ashford", new Pos(0, 64, 0), 3L);
	}

	private static Kingdom kingdomWith(CivWorldState s, Village v) {
		s.villages.add(v);
		Kingdom kingdom = Kingdoms.create(s, v.name, 0);
		Kingdoms.addVillage(s, kingdom, v);
		return kingdom;
	}

	@Test
	void crownWorksWithoutReputation() {
		CivWorldState s = new CivWorldState();
		Village v = village();
		Kingdom k = kingdomWith(s, v);
		DebugActions.crown(s, v, player, config);
		assertTrue(k.rulers.contains(player));
		assertTrue(k.reputation.get(player) >= config.reputationThreshold());
	}

	@Test
	void crownTwiceThrows() {
		CivWorldState s = new CivWorldState();
		Village v = village();
		kingdomWith(s, v);
		DebugActions.crown(s, v, player, config);
		assertThrows(IllegalStateException.class, () -> DebugActions.crown(s, v, player, config));
	}

	@Test
	void refusedCrownLeavesReputationUnchanged() {
		CivWorldState s = new CivWorldState();
		Village ruled = village();
		Kingdom ruledKingdom = kingdomWith(s, ruled);
		DebugActions.crown(s, ruled, player, config);
		DebugActions.setReputation(ruledKingdom, player, 7, 0);
		assertThrows(IllegalStateException.class, () -> DebugActions.crown(s, ruled, player, config));
		assertEquals(7, ruledKingdom.reputation.get(player));

		Village other = new Village(2, "Brook", new Pos(500, 64, 0), 4L);
		Kingdom otherKingdom = kingdomWith(s, other);
		assertThrows(IllegalStateException.class, () -> DebugActions.crown(s, other, player, config));
		assertTrue(!otherKingdom.reputation.containsKey(player));
	}

	@Test
	void negativeTreasuryAddThrows() {
		Village v = village();
		DebugActions.addTreasury(v, 10);
		assertEquals(10, v.treasury.balance());
		assertThrows(IllegalArgumentException.class, () -> DebugActions.addTreasury(v, -1));
	}

	@Test
	void woodAddStopsAtTheStockpileCapacity() {
		Village v = village();
		v.stockpile.setCapacity(100);
		assertEquals(60, DebugActions.addWood(v, 60));
		assertEquals(40, DebugActions.addWood(v, 60));
		assertEquals(0, DebugActions.addWood(v, 60));
		assertEquals(100, v.stockpile.count(Goods.WOOD));
		assertThrows(IllegalArgumentException.class, () -> DebugActions.addWood(v, -1));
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
		Kingdom k = new Kingdom(1);
		DebugActions.setReputation(k, player, 7, 0);
		DebugActions.addReputation(k, player, 3, 0);
		assertEquals(10, k.reputation.get(player));
		DebugActions.setApproval(v, 80);
		assertEquals(80, v.approval.value());
	}
}
