package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import java.util.Optional;

public final class CraftReserve {
	public static final String IN_RESERVE = "in_reserve";
	public static final String AT_WAR = "at_war";
	public static final String IN_USE = "in_use";

	private CraftReserve() {
	}

	public static Optional<String> refusal(CivWorldState state, Craft craft) {
		if (craft.care.inReserve()) {
			return Optional.of(IN_RESERVE);
		}
		if (isAtWar(state, craft.kingdomId)) {
			return Optional.of(AT_WAR);
		}
		boolean travels = state.military.armies.stream()
			.anyMatch(army -> army.march != null && army.squads.stream().anyMatch(squad -> squad.crafts.contains(craft.id)));
		return craft.steered || travels ? Optional.of(IN_USE) : Optional.empty();
	}

	public static boolean put(CivWorldState state, Craft craft) {
		if (refusal(state, craft).isPresent()) {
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
