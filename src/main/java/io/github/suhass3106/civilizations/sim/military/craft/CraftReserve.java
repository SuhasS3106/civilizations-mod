package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;

public final class CraftReserve {
	private CraftReserve() {
	}

	public static boolean put(CivWorldState state, Craft craft) {
		if (craft.care.inReserve() || isAtWar(state, craft.kingdomId)) {
			return false;
		}
		Crew.leaveAll(craft);
		Crew.unlink(state, craft);
		craft.care = craft.care.reserve();
		return true;
	}

	public static boolean wake(Craft craft) {
		if (!craft.care.inReserve()) {
			return false;
		}
		craft.care = craft.care.wake();
		return true;
	}

	static void daily(CivWorldState state, Craft craft) {
		if (Kingdoms.byId(state, craft.kingdomId).filter(kingdom -> !kingdom.playerRuled()).isEmpty()) {
			return;
		}
		if (isAtWar(state, craft.kingdomId)) {
			wake(craft);
		} else if (craft.crew.isEmpty()) {
			put(state, craft);
		}
	}

	private static boolean isAtWar(CivWorldState state, int kingdomId) {
		return state.military.wars.stream()
			.anyMatch(war -> war.attackers.contains(kingdomId) || war.defenders.contains(kingdomId));
	}
}
