package io.github.suhass3106.civilizations.sim.reputation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrowningTest {
	private final SimConfig config = SimConfig.defaults();
	private final PlayerRef player = new PlayerRef(new UUID(0, 1));
	private final CivWorldState state = new CivWorldState();

	private Kingdom kingdom(int... villageIds) {
		Kingdom kingdom = Kingdoms.create(state, "Arden", 1);
		for (int id : villageIds) {
			Village v = new Village(id, "V" + id, new Pos(id * 1000, 65, 0), id);
			v.citizens.add(new Citizen(v.newId(), "Alda", false, false));
			state.villages.add(v);
			Kingdoms.addVillage(state, kingdom, v);
		}
		kingdom.npcKingId = 1;
		return kingdom;
	}

	private Village village(int id) {
		return state.villages.stream().filter(v -> v.id == id).findFirst().orElseThrow();
	}

	@Test
	void crownChangesOnlyTheRuler() {
		Kingdom kingdom = kingdom(1, 2);
		kingdom.heroes.add(player);
		CivWorldState expected = state.copy();
		expected.kingdoms.get(0).rulers.add(player);
		expected.kingdoms.get(0).npcKingId = null;
		expected.villages.get(0).treasury.deposit(config.coronationGrant());

		Crowning.crown(state, kingdom, player, config);

		assertEquals(expected, state);
		assertNull(kingdom.npcKingId);
		assertEquals(List.of(player), kingdom.rulers);
	}

	@Test
	void notEligibleCannotBeCrowned() {
		Kingdom kingdom = kingdom(1, 2);
		assertThrows(IllegalStateException.class, () -> Crowning.crown(state, kingdom, player, config));
		assertFalse(kingdom.playerRuled());
	}

	@Test
	void oneCrownPerPlayer() {
		Kingdom first = kingdom(1);
		Kingdom second = kingdom(2);
		first.heroes.add(player);
		second.heroes.add(player);
		Crowning.crown(state, first, player, config);
		assertThrows(IllegalStateException.class, () -> Crowning.crown(state, second, player, config));
		assertFalse(second.playerRuled());
	}

	@Test
	void ruledKingdomCannotBeCrownedAgain() {
		Kingdom kingdom = kingdom(1);
		PlayerRef other = new PlayerRef(new UUID(0, 2));
		kingdom.heroes.add(player);
		kingdom.heroes.add(other);
		Crowning.crown(state, kingdom, player, config);
		assertThrows(IllegalStateException.class, () -> Crowning.crown(state, kingdom, other, config));
		assertEquals(List.of(player), kingdom.rulers);
	}

	@Test
	void crownTakesAllSettlements() {
		Kingdom kingdom = kingdom(1, 2, 3);
		kingdom.heroes.add(player);

		Crowning.crown(state, kingdom, player, config);

		assertTrue(Kingdoms.playerRules(state, village(1)));
		assertTrue(Kingdoms.playerRules(state, village(2)));
		assertTrue(Kingdoms.playerRules(state, village(3)));
		assertEquals(kingdom, Kingdoms.ruledBy(state, player).orElseThrow());
	}

	@Test
	void oldKingBecomesACitizen() {
		Kingdom kingdom = kingdom(1, 2);
		Citizen king = village(1).citizens.get(0);
		kingdom.npcKingId = king.id;
		kingdom.heroes.add(player);

		Crowning.crown(state, kingdom, player, config);

		assertNull(kingdom.npcKingId);
		assertTrue(village(1).citizens.contains(king));
		assertFalse(king.dead);
	}

	@Test
	void rulerWithAKingdomGetsReputationOnly() {
		Kingdom owned = kingdom(1);
		Kingdom other = kingdom(2);
		owned.reputation.put(player, config.reputationThreshold());
		Crowning.crown(state, owned, player, config);
		KingdomSettings settings = KingdomSettings.defaults();

		boolean changed = Crowning.grantHero(state, other, player, settings, 5L);

		assertTrue(changed);
		assertFalse(other.heroes.contains(player));
		assertEquals(settings.raidReputation(), other.reputation.get(player));
		assertFalse(Crowning.grantHero(state, owned, player, settings, 5L));
		assertFalse(owned.heroes.contains(player));
	}

	@Test
	void secondHeroIsRefused() {
		Kingdom kingdom = kingdom(1, 2);
		PlayerRef second = new PlayerRef(new UUID(0, 2));
		kingdom.heroes.add(player);
		kingdom.heroes.add(second);
		Crowning.crown(state, kingdom, player, config);

		assertThrows(IllegalStateException.class, () -> Crowning.crown(state, kingdom, second, config));
		assertEquals(List.of(player), kingdom.rulers);
	}
}
