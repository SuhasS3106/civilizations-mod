package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.FakePlan;
import io.github.suhass3106.civilizations.sim.world.FakeSampler;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingdomKnowledgeTest {
	private static WorldPlanView plains() {
		return new FakePlan(1L, new FakeSampler());
	}

	@Test
	void unknownTerritoryIsNotSent() {
		CivWorldState state = new CivWorldState();
		Territory territory = new Territory(plains(), state);
		PlayerRef player = new PlayerRef(new UUID(0, 1));

		assertFalse(KingdomKnowledge.knows(state, territory, player, "s:5:5:0"));
		assertFalse(KingdomKnowledge.knows(state, territory, player, "r:5:5:0"));

		KingdomKnowledge.markExplored(state, player, "s:5:5:0");
		assertTrue(KingdomKnowledge.knows(state, territory, player, "s:5:5:0"));
		assertFalse(KingdomKnowledge.knows(state, territory, player, "s:6:6:0"));
	}

	@Test
	void aFlagTownIsKnownLand() {
		CivWorldState state = new CivWorldState();
		PlayerRef player = new PlayerRef(new UUID(0, 1));
		Kingdom kingdom = Kingdoms.create(state, "Arden", 0x2E86C1);
		kingdom.rulers.add(player);
		Village village = new Village(1, "Alden", new Pos(0, 64, 0), 1L);
		state.villages.add(village);
		Kingdoms.addVillage(state, kingdom, village);

		assertTrue(KingdomKnowledge.ownedDistricts(state, player).contains("v:" + village.id));
	}

	@Test
	void neighbourDistrictsAreKnown() {
		CivWorldState state = new CivWorldState();
		SettlementSite capital = plains().sites().inCell(0, 0).get(0);
		int capCx = Math.floorDiv(capital.x(), 16);
		int capCz = Math.floorDiv(capital.z(), 16);
		FakeSampler forestNeighbour = new FakeSampler()
			.land((x, z) -> {
				int cx = Math.floorDiv(x, 16);
				int cz = Math.floorDiv(z, 16);
				if (cx > capCx + 2 && cx <= capCx + 10 && cz >= capCz - 4 && cz < capCz + 4) {
					return Land.FOREST;
				}
				return Land.FARMLAND;
			})
			.biome((x, z) -> Math.floorDiv(x, 16) > capCx + 2 ? "minecraft:forest" : "minecraft:plains");
		WorldPlanView plan = new FakePlan(1L, forestNeighbour);
		Territory territory = new Territory(plan, state);
		PlayerRef player = new PlayerRef(new UUID(0, 1));
		String neighbourKey = territory.at(capCx + 3, capCz).orElseThrow().key();

		Kingdom kingdom = Kingdoms.create(state, "Arden", 0x2E86C1);
		kingdom.siteCell = "0:0";
		kingdom.rulers.add(player);
		Village v = new Village(1, "Alden", new Pos(capital.x(), 64, capital.z()), 1L);
		v.siteKey = capital.key().text();
		state.villages.add(v);
		Kingdoms.addVillage(state, kingdom, v);

		assertTrue(KingdomKnowledge.knows(state, territory, player, capital.key().text()));
		assertTrue(KingdomKnowledge.knows(state, territory, player, neighbourKey));
		assertFalse(KingdomKnowledge.knows(state, territory, player, "s:10:10:0"));
	}
}
