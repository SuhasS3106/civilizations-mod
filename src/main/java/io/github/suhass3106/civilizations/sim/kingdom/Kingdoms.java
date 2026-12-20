package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import java.util.Optional;

public final class Kingdoms {
	private Kingdoms() {
	}

	public static Optional<Kingdom> byId(CivWorldState state, int id) {
		return state.kingdoms.stream().filter(k -> k.id == id).findFirst();
	}

	public static Optional<Kingdom> of(CivWorldState state, int villageId) {
		return state.kingdoms.stream().filter(k -> k.villageIds.contains(villageId)).findFirst();
	}

	public static Optional<Kingdom> ruledBy(CivWorldState state, PlayerRef player) {
		return state.kingdoms.stream().filter(k -> k.rulers.contains(player)).findFirst();
	}

	public static boolean playerRules(CivWorldState state, Village village) {
		return of(state, village.id).filter(Kingdom::playerRuled).isPresent();
	}

	public static Kingdom create(CivWorldState state, String name, int colour) {
		Kingdom kingdom = new Kingdom(state.kingdoms.stream().mapToInt(k -> k.id).max().orElse(0) + 1);
		kingdom.name = name;
		kingdom.colour = colour;
		kingdom.personality = Personality.values()[Math.floorMod(kingdom.id, Personality.values().length)];
		state.kingdoms.add(kingdom);
		return kingdom;
	}

	public static int nextVillageId(CivWorldState state) {
		return state.villages.stream().mapToInt(v -> v.id).max().orElse(0) + 1;
	}

	public static void addVillage(CivWorldState state, Kingdom kingdom, Village village) {
		if (kingdom.villageIds.contains(village.id)) {
			return;
		}
		of(state, village.id).ifPresent(old -> leave(old, village.id));
		if (kingdom.villageIds.isEmpty()) {
			kingdom.capitalId = village.id;
		}
		kingdom.villageIds.add(village.id);
	}

	private static void leave(Kingdom kingdom, int villageId) {
		kingdom.villageIds.remove(Integer.valueOf(villageId));
		if (kingdom.capitalId == villageId) {
			kingdom.capitalId = kingdom.villageIds.isEmpty() ? 0 : kingdom.villageIds.get(0);
			kingdom.npcKingId = null;
		}
	}
}
