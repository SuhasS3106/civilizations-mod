package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class KingTrade {
	public static final long PRICE_OF_METAL = 20;
	public static final int METAL_IN_A_DAY = 10;
	public static final int METAL_FOR_RESEARCH_IN_A_DAY = 50;
	public static final long ENOUGH_METAL = 200;
	public static final long RESERVE = 1000;
	public static final long ENOUGH_GOOD = 100;
	public static final long GOOD_IN_A_DAY = 10;
	public static final long PRICE_OF_GOOD = 20;
	private static final int TRADE_RELATION = 3;
	private static final List<String> TRADED_GOODS = List.of(
		Goods.WOOD, Goods.FABRIC, Goods.POWDER, Goods.COAL, Goods.STEEL, Goods.FUEL, Goods.ELECTRONICS);

	private KingTrade() {
	}

	static Optional<KingOrder> order(Village capital) {
		boolean needsMetal = capital.stockpile.count(Goods.METAL) < ENOUGH_METAL;
		boolean isRich = capital.treasury.balance() >= RESERVE + PRICE_OF_METAL * METAL_IN_A_DAY;
		return needsMetal && isRich ? Optional.of(new KingOrder.BuyMetal(capital.id, METAL_IN_A_DAY)) : Optional.empty();
	}

	static Optional<KingOrder> order(Village capital, long metalOfTheResearch) {
		if (metalOfTheResearch == 0) {
			return order(capital);
		}
		long missing = ENOUGH_METAL + metalOfTheResearch - capital.stockpile.count(Goods.METAL);
		long payable = (capital.treasury.balance() - RESERVE) / PRICE_OF_METAL;
		long amount = Math.min(METAL_FOR_RESEARCH_IN_A_DAY, Math.min(missing, payable));
		return amount > 0 ? Optional.of(new KingOrder.BuyMetal(capital.id, (int) amount)) : Optional.empty();
	}

	static List<KingOrder> goodOrders(Village capital) {
		long budget = capital.treasury.balance() - RESERVE;
		long stepCost = PRICE_OF_GOOD * GOOD_IN_A_DAY;
		if (budget < stepCost) {
			return List.of();
		}
		List<KingOrder> orders = new ArrayList<>();
		for (String good : TRADED_GOODS) {
			if (capital.stockpile.count(good) < ENOUGH_GOOD && budget >= stepCost) {
				orders.add(new KingOrder.BuyGood(capital.id, good, GOOD_IN_A_DAY, PRICE_OF_GOOD));
				budget -= stepCost;
			}
		}
		return orders;
	}

	public static long marketPrice(String good) {
		return Goods.METAL.equals(good) ? PRICE_OF_METAL : PRICE_OF_GOOD;
	}

	static boolean canSupply(Village from, Village to) {
		return from.stockpile.counts().keySet().stream().anyMatch(good -> !Goods.WATER.equals(good)
			&& from.stockpile.count(good) > KingSupply.enough(from) && KingSupply.shortfall(to, good) > 0);
	}

	static void buy(Village village, int amount) {
		long payable = payable(village, amount, PRICE_OF_METAL);
		long withoutRoom = village.stockpile.add(Goods.METAL, payable);
		village.treasury.withdrawUpTo((payable - withoutRoom) * PRICE_OF_METAL);
	}

	private static long payable(Village buyer, long amount, long unitPrice) {
		return Math.min(amount, buyer.treasury.balance() / unitPrice);
	}

	public static void buyFromMarket(CivWorldState state, Kingdom buyer, Village capital, int amount) {
		Optional<Kingdom> seller = state.kingdoms.stream()
			.filter(other -> other.id != buyer.id && !Wars.atWar(state, buyer.id, other.id))
			.filter(other -> Relations.state(buyer, other) != RelationState.HOSTILE)
			.filter(other -> buyer.personality != Personality.AGGRESSIVE || Relations.state(buyer, other) == RelationState.ALLIANCE || Relations.state(buyer, other) == RelationState.TRADE)
			.filter(other -> Villages.byId(state, other.capitalId)
				.filter(v -> v.stockpile.count(Goods.METAL) >= ENOUGH_METAL + amount).isPresent())
			.sorted(Comparator.comparingInt(k -> k.id))
			.findFirst();
		if (seller.isEmpty()) {
			buy(capital, amount);
			return;
		}
		Villages.byId(state, seller.get().capitalId).ifPresent(sellerCapital -> {
			long taken = sellerCapital.stockpile.remove(Goods.METAL, payable(capital, amount, PRICE_OF_METAL));
			long withoutRoom = capital.stockpile.add(Goods.METAL, taken);
			if (withoutRoom > 0) {
				sellerCapital.stockpile.add(Goods.METAL, withoutRoom);
			}
			long bought = taken - withoutRoom;
			if (bought > 0) {
				long paid = capital.treasury.withdrawUpTo(bought * PRICE_OF_METAL);
				sellerCapital.treasury.deposit(paid);
				if (buyer.personality != Personality.AGGRESSIVE && seller.get().personality != Personality.AGGRESSIVE) {
					Relations.event(buyer, seller.get().id, "trade", TRADE_RELATION);
					Relations.event(seller.get(), buyer.id, "trade", TRADE_RELATION);
				}
			}
		});
	}

	public static long tradeGood(CivWorldState state, Kingdom buyer, Village capital, String good, long amount,
			long unitPrice) {
		if (amount <= 0 || unitPrice <= 0 || capital.treasury.balance() < unitPrice) {
			return 0;
		}
		Optional<Kingdom> seller = state.kingdoms.stream()
			.filter(other -> other.id != buyer.id && !Wars.atWar(state, buyer.id, other.id))
			.filter(other -> Relations.state(buyer, other) != RelationState.HOSTILE)
			.filter(other -> buyer.personality != Personality.AGGRESSIVE
				|| Relations.state(buyer, other) == RelationState.ALLIANCE
				|| Relations.state(buyer, other) == RelationState.TRADE)
			.filter(other -> Villages.byId(state, other.capitalId)
				.filter(v -> v.stockpile.count(good) >= amount * 2).isPresent())
			.sorted(Comparator.comparingInt(k -> k.id))
			.findFirst();
		if (seller.isEmpty()) {
			return 0;
		}
		Optional<Village> sellerCapital = Villages.byId(state, seller.get().capitalId);
		if (sellerCapital.isEmpty()) {
			return 0;
		}
		long taken = sellerCapital.get().stockpile.remove(good, payable(capital, amount, unitPrice));
		long withoutRoom = capital.stockpile.add(good, taken);
		if (withoutRoom > 0) {
			sellerCapital.get().stockpile.add(good, withoutRoom);
		}
		long bought = taken - withoutRoom;
		if (bought > 0) {
			long paid = capital.treasury.withdrawUpTo(bought * unitPrice);
			sellerCapital.get().treasury.deposit(paid);
			if (buyer.personality != Personality.AGGRESSIVE && seller.get().personality != Personality.AGGRESSIVE) {
				Relations.event(buyer, seller.get().id, "trade", TRADE_RELATION);
				Relations.event(seller.get(), buyer.id, "trade", TRADE_RELATION);
			}
		}
		return bought;
	}
}
