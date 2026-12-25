package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import java.util.Map;
import java.util.Optional;

public final class CraftHome {
	private CraftHome() {
	}

	static Optional<Village> of(CivWorldState state, Craft craft) {
		Optional<Kingdom> kingdom = Kingdoms.byId(state, craft.kingdomId);
		return kingdom.flatMap(k -> Villages.byId(state,
			craft.homeVillageId != null && k.villageIds.contains(craft.homeVillageId) ? craft.homeVillageId : k.capitalId));
	}

	public static boolean has(Village village, Map<String, Integer> goods) {
		return goods.entrySet().stream().allMatch(good -> village.stockpile.count(good.getKey()) >= good.getValue());
	}

	public static void take(Village village, Map<String, Integer> goods) {
		goods.forEach((good, amount) -> village.stockpile.remove(good, (long) amount));
	}
}
