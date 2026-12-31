package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.ExploredChunks;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.Member;
import io.github.suhass3106.civilizations.sim.kingdom.Members;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class KingdomKnowledge {
	private KingdomKnowledge() {
	}

	public static boolean markExplored(CivWorldState state, PlayerRef player, String districtKey) {
		if (districtKey == null || districtKey.isEmpty()) {
			return false;
		}
		return state.explored.computeIfAbsent(player, ignored -> new HashSet<>()).add(districtKey);
	}

	public static boolean revealAround(CivWorldState state, PlayerRef player, int chunkX, int chunkZ) {
		return state.exploredChunks.computeIfAbsent(player, ignored -> exploredChunks(state, player))
			.revealAround(chunkX, chunkZ);
	}

	public static ExploredChunks exploredChunks(CivWorldState state, PlayerRef player) {
		ExploredChunks explored = state.exploredChunks.get(player);
		return explored != null ? explored : new ExploredChunks(state.explored.getOrDefault(player, Set.of()));
	}

	public static Set<String> ownedDistricts(CivWorldState state, PlayerRef player) {
		Optional<Kingdom> owned = Roles.kingdomOf(state, player);
		if (owned.isEmpty()) {
			return Set.of();
		}
		int kingdomId = owned.get().id;
		Set<String> keys = new HashSet<>();
		for (int villageId : owned.get().villageIds) {
			Villages.byId(state, villageId)
				.flatMap(Village::landKey)
				.ifPresent(keys::add);
		}
		for (Map.Entry<String, Integer> entry : state.claimedLands.entrySet()) {
			if (entry.getValue() == kingdomId) {
				keys.add(entry.getKey());
			}
		}
		return keys;
	}

	public static Set<String> knownDistricts(CivWorldState state, Territory territory, PlayerRef player) {
		Set<String> owned = ownedDistricts(state, player);
		return knownDistricts(state, player, owned, owned.isEmpty() ? Set.of() : territory.neighboursOf(owned));
	}

	static Set<String> knownDistricts(CivWorldState state, PlayerRef player, Set<String> owned,
			Set<String> neighbours) {
		Set<String> known = new HashSet<>(state.explored.getOrDefault(player, Set.of()));
		known.addAll(owned);
		known.addAll(neighbours);
		return known;
	}

	public static boolean knows(CivWorldState state, Territory territory, PlayerRef player, String districtKey) {
		if (districtKey == null || districtKey.isEmpty()) {
			return false;
		}
		return knownDistricts(state, territory, player).contains(districtKey);
	}

	public static Set<Integer> metKingdomIds(CivWorldState state, Kingdom own) {
		Set<Integer> met = new HashSet<>();
		for (Member member : Members.of(state, own.id)) {
			met.addAll(knownKingdomIds(state, member.player(), Set.of()));
			Set<String> explored = state.explored.getOrDefault(member.player(), Set.of());
			state.villages.stream()
				.filter(village -> village.landKey().filter(explored::contains).isPresent())
				.forEach(village -> Kingdoms.of(state, village.id).ifPresent(kingdom -> met.add(kingdom.id)));
			explored.stream().map(state.claimedLands::get).filter(Objects::nonNull).forEach(met::add);
		}
		met.remove(own.id);
		return met;
	}

	static Set<Integer> knownKingdomIds(CivWorldState state, PlayerRef player,
			Collection<Optional<Territory.Holder>> knownHolders) {
		Set<Integer> ids = new HashSet<>();
		for (Kingdom k : state.kingdoms) {
			if (Members.isMember(state, k.id, player) || k.heroes.contains(player) || k.exiles.contains(player)
					|| k.reputation.containsKey(player)) {
				ids.add(k.id);
			}
		}
		knownHolders.forEach(holder -> holder.map(Territory.Holder::kingdomId).ifPresent(ids::add));
		return ids;
	}
}
