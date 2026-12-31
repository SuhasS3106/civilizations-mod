package io.github.suhass3106.civilizations.sim.kingdom;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Time;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RelationsTest {
	private static Kingdom kingdom(CivWorldState state, int id, Personality personality) {
		Kingdom k = new Kingdom(id);
		k.personality = personality;
		state.kingdoms.add(k);
		return k;
	}

	private static CivWorldState pair(Personality a, Personality b, Kingdom[] out) {
		CivWorldState state = new CivWorldState();
		out[0] = kingdom(state, 1, a);
		out[1] = kingdom(state, 2, b);
		return state;
	}

	@Test
	void baseOfTwoDefensiveKingdomsIsTen() {
		Kingdom[] k = new Kingdom[2];
		pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		assertEquals(10, Relations.base(k[0], k[1], Relations.Borders.none()));
	}

	@Test
	void neighboursLikeEachOtherLess() {
		Kingdom[] k = new Kingdom[2];
		pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		assertEquals(0, Relations.base(k[0], k[1], new Relations.Borders(Map.of(Relations.key(1, 2), 80), Map.of())));
	}

	@Test
	void aForestBetweenTwoKingdomsCostsTenPoints() {
		Kingdom[] k = new Kingdom[2];
		pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		assertEquals(0, Relations.base(k[0], k[1], new Relations.Borders(Map.of(), Map.of(Relations.key(1, 2), 1))));
	}

	@Test
	void theDailyStepUsesTheNewsOfTheLand() {
		Kingdom[] k = new Kingdom[2];
		CivWorldState state = pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		Relations.Borders longBorder = new Relations.Borders(Map.of(Relations.key(1, 2), 800), Map.of());
		Simulation simulation = new Simulation(SimConfig.defaults());
		simulation.setLandNews(() -> new LandReport(longBorder, Map.of()));
		simulation.advance(state, Time.DAY);
		assertEquals(-Relations.STEP, k[0].relations.get(k[1].id));
	}

	@Test
	void relationMovesOneStepPerDay() {
		Kingdom[] k = new Kingdom[2];
		CivWorldState state = pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		Relations.daily(state, Relations.Borders.none());
		assertEquals(Relations.STEP, k[0].relations.get(k[1].id));
	}

	@Test
	void eventPullsRelationDown() {
		Kingdom[] k = new Kingdom[2];
		CivWorldState state = pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		Relations.event(k[0], k[1].id, Relations.LAND_TAKEN, Relations.LAND_TAKEN_POINTS);
		Relations.daily(state, Relations.Borders.none());
		assertEquals(-Relations.STEP, k[0].relations.get(k[1].id));
	}

	@Test
	void eventDecaysOnePointPerDay() {
		Kingdom[] k = new Kingdom[2];
		CivWorldState state = pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		Relations.event(k[0], k[1].id, "trade", 3);
		Relations.daily(state, Relations.Borders.none());
		assertEquals(2, k[0].relationEvents.get(k[1].id).get("trade"));
	}

	@Test
	void tradeNeedsBothSides() {
		Kingdom[] k = new Kingdom[2];
		pair(Personality.DEFENSIVE, Personality.DEFENSIVE, k);
		k[0].relations.put(k[1].id, 40);
		k[1].relations.put(k[0].id, 20);
		assertEquals(RelationState.NEUTRAL, Relations.state(k[0], k[1]));
		k[1].relations.put(k[0].id, 40);
		assertEquals(RelationState.TRADE, Relations.state(k[0], k[1]));
	}

	@Test
	void twoAggressiveKingdomsCannotAlly() {
		Kingdom[] k = new Kingdom[2];
		pair(Personality.AGGRESSIVE, Personality.AGGRESSIVE, k);
		k[0].relations.put(k[1].id, 70);
		k[1].relations.put(k[0].id, 70);
		assertEquals(RelationState.TRADE, Relations.state(k[0], k[1]));
	}

	@Test
	void traderAndDefenderCanAlly() {
		Kingdom[] k = new Kingdom[2];
		pair(Personality.TRADER, Personality.DEFENSIVE, k);
		k[0].relations.put(k[1].id, 70);
		k[1].relations.put(k[0].id, 70);
		assertEquals(RelationState.ALLIANCE, Relations.state(k[0], k[1]));
	}
}
