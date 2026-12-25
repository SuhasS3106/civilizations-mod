package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class KingdomKnowledgeTest {
	private static WorldPlanView plan(long seed, WorldSampler sampler) {
		SettlementSites sites = new SettlementSites(seed, sampler);
		ResourceLands lands = new ResourceLands(seed, sampler, sites);
		FirstOwners owners = new FirstOwners(seed, sites, lands, true, KingdomSettings.defaults());
		return new WorldPlanView() {
			@Override
			public SettlementSites sites() {
				return sites;
			}

			@Override
			public ResourceLands lands() {
				return lands;
			}

			@Override
			public Deposits deposits() {
				return new Deposits(seed, sampler, sites);
			}

			@Override
			public FirstOwners firstOwners() {
				return owners;
			}

			@Override
			public WorldSampler sampler() {
				return sampler;
			}
		};
	}

	private static WorldSampler plains() {
		return new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				return Land.FARMLAND;
			}

			@Override
			public String biome(int x, int z) {
				return "minecraft:plains";
			}

			@Override
			public int naturalY(int x, int z) {
				return 64;
			}

			@Override
			public int roughY(int x, int z) {
				return 64;
			}

			@Override
			public int seaLevel() {
				return 63;
			}
		};
	}

	@Test
	void unknownTerritoryIsNotSent() {
		CivWorldState state = new CivWorldState();
		Territory territory = new Territory(plan(1L, plains()), state);
		PlayerRef player = new PlayerRef(new UUID(0, 1));

		assertFalse(KingdomKnowledge.knows(state, territory, player, "s:5:5:0"));
		assertFalse(KingdomKnowledge.knows(state, territory, player, "r:5:5:0"));

		KingdomKnowledge.markExplored(state, player, "s:5:5:0");
		assertTrue(KingdomKnowledge.knows(state, territory, player, "s:5:5:0"));
		assertFalse(KingdomKnowledge.knows(state, territory, player, "s:6:6:0"));
	}

	@Test
	void neighbourDistrictsAreKnown() {
		CivWorldState state = new CivWorldState();
		WorldPlanView plainsPlan = plan(1L, plains());
		SettlementSite capital = plainsPlan.sites().inCell(0, 0).get(0);
		int capCx = Math.floorDiv(capital.x(), 16);
		int capCz = Math.floorDiv(capital.z(), 16);
		WorldSampler forestNeighbour = new WorldSampler() {
			@Override
			public Land land(int x, int z) {
				int cx = Math.floorDiv(x, 16);
				int cz = Math.floorDiv(z, 16);
				if (cx > capCx + 2 && cx <= capCx + 10 && cz >= capCz - 4 && cz < capCz + 4) {
					return Land.FOREST;
				}
				return Land.FARMLAND;
			}

			@Override
			public String biome(int x, int z) {
				return Math.floorDiv(x, 16) > capCx + 2 ? "minecraft:forest" : "minecraft:plains";
			}

			@Override
			public int naturalY(int x, int z) {
				return 64;
			}

			@Override
			public int roughY(int x, int z) {
				return 64;
			}

			@Override
			public int seaLevel() {
				return 63;
			}
		};
		WorldPlanView plan = plan(1L, forestNeighbour);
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
