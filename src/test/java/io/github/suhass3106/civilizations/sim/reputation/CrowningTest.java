package io.github.suhass3106.civilizations.sim.reputation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CrowningTest {
	private final SimConfig config = SimConfig.defaults();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));

	private static Village village(CivWorldState s, int id) {
		Village v = new Village(id, "V" + id, new Pos(id * 1000, 65, 0), id);
		s.villages.add(v);
		return v;
	}

	@Test
	void stockpileCapacityFromConfig() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		v.heroes.add(player);
		SimConfig custom = new SimConfig(2, 1.5, 1, 1, 2, 1.0, 40, 20, 0.25, 0.05,
			config.approvalWeights(), 5, 0.25, 5, 100, 100, 10, 10, 999, 64, 3, 32, 10, 5, -10, 1, 15, 60, 15, 10, 15, 2, 0.9, 3, 50, 2000);
		Crowning.crown(s, v, player, List.of(), custom);
		assertEquals(999, v.stockpile.capacity());
	}

	@Test
	void crowningCreatesKingdomAndGrant() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		v.heroes.add(player);
		Citizen alda = new Citizen(v.newId(), "Alda", false, false);
		Kingdom k = Crowning.crown(s, v, player, List.of(alda), config);

		assertEquals(Village.Status.RULED, v.status);
		assertEquals(List.of(k), s.kingdoms);
		assertEquals(List.of(player), k.rulers);
		assertEquals(List.of(1), k.villageIds);
		assertEquals("medieval", k.era);
		assertEquals(100, v.treasury.balance());
		assertEquals(List.of(alda), v.citizens);
		assertTrue(v.chronicle.contains("build the town hall"));
		assertEquals(config.initialBuildRadius(), v.buildRadius);
	}

	@Test
	void crownTurnsGrowthOn() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		v.heroes.add(player);
		Crowning.crown(s, v, player, List.of(), config);
		assertTrue(v.autoGrowth);
	}

	@Test
	void tradersKeepTheirJobAfterFirstDawn() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		v.heroes.add(player);
		Citizen trader = new Citizen(5, "Ivo", false, false);
		trader.job = io.github.suhass3106.civilizations.sim.Job.TRADER;
		trader.tradeData = "{xp:3}";
		Crowning.crown(s, v, player, List.of(trader), config);
		new io.github.suhass3106.civilizations.sim.Simulation(config).advance(s, 24000);
		assertEquals(io.github.suhass3106.civilizations.sim.Job.TRADER, v.citizens.get(0).job);
	}

	@Test
	void crowningMovesNextIdPastConverted() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		v.heroes.add(player);
		Crowning.crown(s, v, player, List.of(new Citizen(9, "Odo", false, false)), config);
		assertTrue(v.newId() > 9);
	}

	@Test
	void notEligibleCannotBeCrowned() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		assertThrows(IllegalStateException.class, () -> Crowning.crown(s, v, player, List.of(), config));
		assertEquals(Village.Status.UNCLAIMED, v.status);
	}

	@Test
	void oneCrownPerPlayer() {
		CivWorldState s = new CivWorldState();
		Village first = village(s, 1);
		Village second = village(s, 2);
		first.heroes.add(player);
		second.heroes.add(player);
		Crowning.crown(s, first, player, List.of(), config);
		assertThrows(IllegalStateException.class, () -> Crowning.crown(s, second, player, List.of(), config));
		assertEquals(Village.Status.UNCLAIMED, second.status);
	}

	@Test
	void ruledVillageCannotBeCrownedAgain() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		PlayerRef other = new PlayerRef(new UUID(0, 2));
		v.heroes.add(player);
		v.heroes.add(other);
		Crowning.crown(s, v, player, List.of(), config);
		assertThrows(IllegalStateException.class, () -> Crowning.crown(s, v, other, List.of(), config));
	}

	@Test
	void annexAddsTheVillageToTheRulersKingdom() {
		CivWorldState s = new CivWorldState();
		Village first = village(s, 1);
		first.heroes.add(player);
		Kingdom k = Crowning.crown(s, first, player, List.of(), config);
		Village second = village(s, 2);
		assertEquals(k, Crowning.annex(s, second, player, List.of(), config));
		assertEquals(List.of(1, 2), k.villageIds);
		assertEquals(Village.Status.RULED, second.status);
		assertEquals(1, s.kingdoms.size());
	}

	@Test
	void annexRefusesWithoutAKingdom() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		assertThrows(IllegalStateException.class, () -> Crowning.annex(s, v, player, List.of(), config));
		assertEquals(Village.Status.UNCLAIMED, v.status);
	}

	@Test
	void annexRefusesARuledVillage() {
		CivWorldState s = new CivWorldState();
		Village v = village(s, 1);
		v.heroes.add(player);
		Crowning.crown(s, v, player, List.of(), config);
		assertThrows(IllegalStateException.class, () -> Crowning.annex(s, v, player, List.of(), config));
	}
}
