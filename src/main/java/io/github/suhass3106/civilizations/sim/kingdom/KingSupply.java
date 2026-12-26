package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.List;

final class KingSupply {
	static final long WOOD_KEPT_BY_A_TOWN = 100;
	static final long WOOD_OF_A_TOWN_IN_A_DAY = 32;
	private static final int FULL_ENOUGH_DIVISOR = 2;

	private KingSupply() {
	}

	static void daily(CivWorldState state, Kingdom kingdom) {
		Villages.byId(state, kingdom.capitalId).ifPresent(capital ->
			towns(state, kingdom).stream().filter(town -> town.id != capital.id)
				.forEach(town -> sendWood(town, capital)));
	}

	static List<Village> towns(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream())
			.filter(town -> town.kind != VillageKind.OUTPOST).toList();
	}

	private static void sendWood(Village town, Village capital) {
		long room = Math.min(capital.stockpile.capacity() / FULL_ENOUGH_DIVISOR - capital.stockpile.count(Goods.WOOD),
			capital.stockpile.capacity() - capital.stockpile.total());
		long surplus = town.stockpile.count(Goods.WOOD) - WOOD_KEPT_BY_A_TOWN;
		long sent = Math.min(WOOD_OF_A_TOWN_IN_A_DAY, Math.min(room, surplus));
		if (sent > 0) {
			town.stockpile.remove(Goods.WOOD, sent);
			capital.stockpile.add(Goods.WOOD, sent);
		}
	}
}
