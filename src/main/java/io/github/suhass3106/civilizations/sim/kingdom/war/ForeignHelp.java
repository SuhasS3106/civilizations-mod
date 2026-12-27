package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.military.Upgrades;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.research.TopicTree;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

final class ForeignHelp {
	static final long GIFT = 200;
	static final long PRICE_OF_METAL = 25;
	static final long PRICE_OF_AMMUNITION = 5;
	static final int METAL_IN_A_DAY = 10;
	static final int AMMUNITION_IN_A_DAY = 40;
	private static final String GIFT_EVENT = "alliance_seek";
	private static final int THANKS = 20;

	private ForeignHelp() {
	}

	static void daily(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom king) {
		boolean facesALaterEra = state.kingdoms.stream()
			.anyMatch(enemy -> Wars.atWar(state, king.id, enemy.id) && KingWar.isOfALaterEra(catalog, enemy, king));
		Optional<Village> capital = Villages.byId(state, king.capitalId);
		if (!facesALaterEra || capital.isEmpty()) {
			return;
		}
		other(state, king, relation -> relation == RelationState.NEUTRAL || relation == RelationState.TRADE,
			friend -> true).ifPresent(friend -> sendAGift(state, king, capital.get(), friend));
		other(state, king, relation -> relation != RelationState.HOSTILE,
			seller -> KingWar.isOfALaterEra(catalog, seller, king))
			.flatMap(seller -> Villages.byId(state, seller.capitalId))
			.ifPresent(seller -> {
				buy(capital.get(), seller, Goods.METAL, METAL_IN_A_DAY, PRICE_OF_METAL);
				buy(capital.get(), seller, Goods.LIGHT_AMMUNITION, AMMUNITION_IN_A_DAY, PRICE_OF_AMMUNITION);
			});
		other(state, king, ForeignHelp::sellsWeapons, seller -> KingWar.isOfALaterEra(catalog, seller, king))
			.ifPresent(seller -> buyWeapons(state, catalog, topics, king, seller));
	}

	private static Optional<Kingdom> other(CivWorldState state, Kingdom king, Predicate<RelationState> relation,
			Predicate<Kingdom> wanted) {
		return state.kingdoms.stream()
			.filter(other -> other.id != king.id && !Wars.atWar(state, king.id, other.id))
			.filter(other -> relation.test(Relations.state(king, other)) && wanted.test(other))
			.min(Comparator.comparingInt(other -> other.id));
	}

	private static boolean sellsWeapons(RelationState relation) {
		return relation == RelationState.TRADE || relation == RelationState.ALLIANCE;
	}

	private static void sendAGift(CivWorldState state, Kingdom king, Village capital, Kingdom friend) {
		if (capital.treasury.balance() < GIFT * 2) {
			return;
		}
		long gift = capital.treasury.withdrawUpTo(GIFT);
		Villages.byId(state, friend.capitalId).ifPresent(village -> village.treasury.deposit(gift));
		Relations.event(king, friend.id, GIFT_EVENT, THANKS);
		Relations.event(friend, king.id, GIFT_EVENT, THANKS);
	}

	private static void buy(Village capital, Village seller, String good, int most, long price) {
		long wanted = Math.min(most, seller.stockpile.count(good) / 2);
		if (wanted == 0 || capital.treasury.balance() < wanted * price) {
			return;
		}
		long withoutRoom = capital.stockpile.add(good, wanted);
		long bought = wanted - withoutRoom;
		seller.stockpile.remove(good, bought);
		seller.treasury.deposit(capital.treasury.withdrawUpTo(bought * price));
	}

	private static void buyWeapons(CivWorldState state, MilitaryCatalog catalog, TopicTree topics, Kingdom king,
			Kingdom seller) {
		List<Integer> squads = state.military.armies.stream()
			.filter(army -> army.kingdomId == king.id && !army.garrison && army.march == null)
			.flatMap(army -> army.squads.stream()).filter(squad -> squad.crafts.isEmpty())
			.map(squad -> squad.id).sorted().toList();
		for (int squad : squads) {
			if (Upgrades.buy(state, topics, catalog, squad, seller, PRICE_OF_METAL) == Upgrades.Result.STARTED) {
				return;
			}
		}
	}
}
