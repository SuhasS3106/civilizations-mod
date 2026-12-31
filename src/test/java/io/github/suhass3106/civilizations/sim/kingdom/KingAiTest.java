package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingAiTest {
	private static final Pos CENTRE = new Pos(0, 64, 0);
	private static final KingView SPOT = new KingView(Optional.of(new Pos(401, 64, 0)), SimConfig.defaults());
	private static final KingView NO_SPOT = new KingView(Optional.empty(), SimConfig.defaults());

	private static CivWorldState kingdomWith(double approval, long treasury) {
		CivWorldState state = new CivWorldState();
		Village v = new Village(1, "Town", CENTRE, 1);
		v.approval.set(approval);
		v.treasury.deposit(treasury);
		state.villages.add(v);
		Kingdom k = new Kingdom(1);
		k.villageIds.add(1);
		k.capitalId = 1;
		state.kingdoms.add(k);
		return state;
	}

	private static void dayWithASpot(CivWorldState state, long day, KingdomSettings settings) {
		LandNews news = new LandReport(Relations.Borders.none(), Map.of(1, SPOT.flagSpot().orElseThrow()));
		KingOrders.daily(state, day, SimConfig.defaults(), settings, TopicTree.EMPTY, news);
	}

	private static Kingdom kingdom(CivWorldState state) {
		return state.kingdoms.get(0);
	}

	private static double taxOf(List<KingOrder> orders) {
		return orders.stream()
			.filter(o -> o instanceof KingOrder.SetTax)
			.map(o -> ((KingOrder.SetTax) o).rate())
			.findFirst()
			.orElseThrow();
	}

	@Test
	void lowApprovalLowersTheTax() {
		CivWorldState state = kingdomWith(30, 0);
		assertEquals(KingAi.TAX_LOW, taxOf(KingAi.decide(state, kingdom(state), NO_SPOT, 0)));
	}

	@Test
	void highApprovalWithAPoorTreasuryRaisesTheTax() {
		CivWorldState state = kingdomWith(80, 50);
		assertEquals(KingAi.TAX_HIGH, taxOf(KingAi.decide(state, kingdom(state), NO_SPOT, 0)));
	}

	@Test
	void highApprovalWithARichTreasuryKeepsTheTax() {
		CivWorldState state = kingdomWith(80, 500);
		assertEquals(KingAi.TAX_NORMAL, taxOf(KingAi.decide(state, kingdom(state), NO_SPOT, 0)));
	}

	@Test
	void flagNeedsMoreThanEightHundredCoins() {
		CivWorldState state = kingdomWith(50, KingAi.FLAG_TREASURY);
		assertFalse(hasFlag(KingAi.decide(state, kingdom(state), SPOT, 100)));
		state.villages.get(0).treasury.deposit(1);
		assertTrue(hasFlag(KingAi.decide(state, kingdom(state), SPOT, 100)));
	}

	@Test
	void aKingWhoCannotPayTheFlagPlantsNoFlag() {
		CivWorldState state = kingdomWith(50, 900);
		Village capital = state.villages.getFirst();
		for (int i = 0; i < 40; i++) {
			int id = capital.newId();
			capital.citizens.add(new Citizen(id, "Settler " + id, false, false));
		}
		KingdomSettings settings = new KingdomSettings(4000, 80, 3, 100, -30, -60, 2, 100, 100, 64);
		dayWithASpot(state, 100, settings);
		assertEquals(1, state.villages.size());
		assertEquals(900, capital.treasury.balance());
		dayWithASpot(state, 100, KingdomSettings.defaults());
		assertEquals(2, state.villages.size());
		assertEquals(740, capital.treasury.balance());
	}

	@Test
	void flagNeedsAGapOfFortyDays() {
		CivWorldState state = kingdomWith(50, 900);
		kingdom(state).lastFlagDay = 100;
		assertFalse(hasFlag(KingAi.decide(state, kingdom(state), SPOT, 139)));
		assertTrue(hasFlag(KingAi.decide(state, kingdom(state), SPOT, 140)));
	}

	@Test
	void flagNeedsFewerThanEightSettlements() {
		CivWorldState state = kingdomWith(50, 900);
		Kingdom k = kingdom(state);
		for (int id = 2; id <= 8; id++) {
			state.villages.add(new Village(id, "V" + id, CENTRE, id));
			k.villageIds.add(id);
		}
		assertFalse(hasFlag(KingAi.decide(state, k, SPOT, 0)));
	}

	@Test
	void decisionIsDeterministic() {
		CivWorldState state = kingdomWith(50, 900);
		assertEquals(KingAi.decide(state, kingdom(state), SPOT, 0), KingAi.decide(state, kingdom(state), SPOT, 0));
	}

	@Test
	void kingPaysForItsFlagFromTheCapital() {
		CivWorldState state = kingdomWith(50, 1000);
		for (int i = 0; i < 10; i++) {
			state.villages.get(0).citizens.add(new Citizen(i + 1, "c" + i, false, false));
		}
		dayWithASpot(state, 50, KingdomSettings.defaults());
		assertEquals(50, kingdom(state).lastFlagDay);
		assertEquals(840, state.villages.get(0).treasury.balance());
		assertEquals(2, state.villages.size());
	}

	@Test
	void playerRuledKingdomGetsNoOrders() {
		CivWorldState state = kingdomWith(50, 1000);
		kingdom(state).rulers.add(new PlayerRef(UUID.fromString("00000000-0000-0000-0000-000000000009")));
		dayWithASpot(state, 50, KingdomSettings.defaults());
		assertEquals(1, state.villages.size());
		assertEquals(Long.MIN_VALUE / 2, kingdom(state).lastFlagDay);
	}

	private static boolean hasFlag(List<KingOrder> orders) {
		return orders.stream().anyMatch(o -> o instanceof KingOrder.PlantFlag);
	}
}
