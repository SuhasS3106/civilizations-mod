package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.SimConfig;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Cost;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import java.util.List;

public final class KingSupply {
	static final long WOOD_KEPT_BY_A_TOWN = 100;
	static final long WOOD_OF_A_TOWN_IN_A_DAY = 32;
	static final long CROWNS_KEPT_BY_A_TOWN = KingTrade.RESERVE;
	private static final int FULL_ENOUGH_DIVISOR = 2;
	private static final int CAMP_GOOD_DIVISOR = 8;

	private KingSupply() {
	}

	static void daily(CivWorldState state, Kingdom kingdom) {
		Villages.byId(state, kingdom.capitalId).ifPresent(capital ->
			towns(state, kingdom).stream().filter(town -> town.id != capital.id).forEach(town -> {
				sendWood(town, capital);
				sendCrowns(town, capital);
			}));
	}

	public static void payForTheWishOfTheKing(CivWorldState state, Village town, List<Cost> costs, SimConfig config) {
		if (town.need == null || !town.need.fromTheKing) {
			return;
		}
		Kingdoms.of(state, town.id).filter(kingdom -> !kingdom.playerRuled() && kingdom.capitalId != town.id)
			.flatMap(kingdom -> Villages.byId(state, kingdom.capitalId))
			.ifPresent(capital -> sendWhatIsMissing(capital, town, costs, config.growthReserve()));
	}

	public static long wantsFromACamp(CivWorldState state, Village parent, String good) {
		boolean ofAKing = Kingdoms.of(state, parent.id).filter(kingdom -> !kingdom.playerRuled()).isPresent();
		if (!ofAKing || Goods.WOOD.equals(good)) {
			return Long.MAX_VALUE;
		}
		long enough = Math.max(KingTrade.ENOUGH_GOOD, parent.stockpile.capacity() / CAMP_GOOD_DIVISOR);
		return Math.max(0, enough - parent.stockpile.count(good));
	}

	static List<Village> towns(CivWorldState state, Kingdom kingdom) {
		return kingdom.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream())
			.filter(town -> town.kind != VillageKind.OUTPOST).toList();
	}

	private static void sendWhatIsMissing(Village capital, Village town, List<Cost> costs, long reserve) {
		boolean capitalHasAll = costs.stream()
			.allMatch(cost -> cost.available(capital) >= missing(town, cost, reserve));
		long goods = costs.stream().filter(cost -> !isCrowns(cost)).mapToLong(cost -> missing(town, cost, reserve)).sum();
		if (!capitalHasAll || goods > town.stockpile.capacity() - town.stockpile.total()) {
			return;
		}
		for (Cost cost : costs) {
			long amount = missing(town, cost, reserve);
			if (isCrowns(cost)) {
				town.treasury.deposit(capital.treasury.withdrawUpTo(amount));
			} else {
				town.stockpile.add(cost.good(), capital.stockpile.remove(cost.good(), amount));
			}
		}
	}

	private static long missing(Village town, Cost cost, long reserve) {
		return Math.max(0, cost.amount() + (isCrowns(cost) ? reserve : 0) - cost.available(town));
	}

	private static boolean isCrowns(Cost cost) {
		return Goods.COINS.equals(cost.good());
	}

	private static void sendCrowns(Village town, Village capital) {
		long surplus = town.treasury.balance() - CROWNS_KEPT_BY_A_TOWN;
		if (surplus > 0) {
			capital.treasury.deposit(town.treasury.withdrawUpTo(surplus));
		}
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
